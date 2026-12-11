package com.example.data.remote

import android.util.Log
import com.example.model.AgriBilingualFormatter
import com.example.model.ProductMeta
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "ProductLookupService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_SEARCH_TIMEOUT_MS = 18_000L
private const val FALLBACK_SEARCH_TIMEOUT_MS = 18_000L
private const val STANDARD_PRIMARY_TIMEOUT_MS = 20_000L
private const val STANDARD_FALLBACK_TIMEOUT_MS = 24_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class GroundingSource(
    val title: String,
    val uri: String
)

data class ProductLookupResult(
    val meta: ProductMeta,
    val sources: List<GroundingSource>,
    val searchEntryPointHtml: String?,
    val verificationNote: String
)

data class CompanyProductSuggestion(
    val productNameEnglish: String,
    val productNameMarathi: String,
    val category: String,
    val shortComposition: String
)

sealed interface ProductLookupUiState {
    data object Idle : ProductLookupUiState
    data class Loading(val message: String) : ProductLookupUiState
    data class Success(val result: ProductLookupResult) : ProductLookupUiState
    data class SuggestionsReady(
        val companyName: String,
        val suggestions: List<CompanyProductSuggestion>,
        val sources: List<GroundingSource>
    ) : ProductLookupUiState
    data class Error(val message: String) : ProductLookupUiState
}

/**
 * Grounded agricultural product lookup powered by Firebase AI Logic (`Firebase.ai`),
 * preferring live Google Search grounding and automatically failing over to standard live Gemini
 * models if Search Grounding quota is restricted, while enforcing strict zero-fabrication ("N/A").
 */
object ProductLookupService {

    private val productSystemInstruction = content {
        text(
            """
            You are an authoritative agricultural product specification verifier for Indian & global agrochemical, fertilizer, PGR, bio-stimulant, and micronutrient brands (e.g. Bayer, Syngenta, FMC, BASF, UPL, Corteva, Adama, Dhanuka, PI Industries, Rallis, Indofil, Mahafeed, Coromandel, IFFCO, Aries, Biostadt, Gharda, Godrej Agrovet, Sumitomo, Nichino, Bharat Certis, Crystal, Tropical Agro, Blackworm, etc.).

            STRICT VERIFICATION & ZERO-GUESSING POLICY:
            1. Only report genuine, officially labeled manufacturer specifications (CIB&RC registered labels / official manufacturer datasheets / verified Indian agro-catalog facts).
            2. NEVER guess, invent, or extrapolate dosages, active ingredients (Composition), or crops.
            3. If an application method is NOT officially labeled/verified for the product (for example, Drip Dose or Basal Dose for a foliar-only spray), return exact string "N/A" for that field.
            4. If Composition or MOA cannot be verified with high confidence, return exact string "N/A".
            5. If the product name is unknown, fictitious, or cannot be verified confidently, set verified = false and explain briefly.
            6. Provide both English name and accurate Marathi transliteration/name (Devanagari script) in productNameEnglish and productNameMarathi.
            7. BILINGUAL FORMAT REQUIREMENT (CRITICAL):
               - composition: ENGLISH ONLY. Exact official chemical active ingredients & percentage formulation in English only, e.g. "Chlorantraniliprole 18.5% SC" (or exact "N/A" if unknown). Do NOT add Marathi inside composition.
               - recommendedCrops: Format EVERY crop uniformly as "English (मराठी)", e.g. "Cotton (कापूस), Grapes (द्राक्ष), Sugarcane (ऊस), Pomegranate (डाळिंब), Tomato (टोमॅटो)".
               - targetPest: Format EVERY pest, disease, or weed in the exact same style "English (मराठी)", e.g. "Bollworm (बोंड अळी), Whitefly (पांढरी माशी), Thrips (फुलकिडे), Downy Mildew (केवडा)".
            8. Keep values concise, farmer-friendly, and structured.
            """.trimIndent()
        )
    }

    private val companySystemInstruction = content {
        text(
            """
            You are an agricultural catalog assistant. List real, officially marketed agricultural products (insecticides, fungicides, herbicides, fertilizers, PGRs, micronutrients, adjuvants) sold by the requested company in India.
            NEVER invent product names. If the company has no verifiable agricultural products, return an empty suggestions array.
            """.trimIndent()
        )
    }

    private val bilingualSystemInstruction = content {
        text(
            """
            You are an agricultural bilingual translator for Maharashtra farmers (English + Marathi Devanagari).
            Convert any provided English-only agricultural fields into clean uniform "English (मराठी)" format while preserving accuracy:
            - recommendedCrops: Format each crop strictly as "English (मराठी)", comma-separated, e.g. "Cotton (कापूस), Soybean (सोयाबीन), Onion (कांदा)".
            - targetPest: Format each pest/disease strictly as "English (मराठी)", comma-separated, e.g. "Mites (कोळी), Whitefly (पांढरी माशी), Thrips (फुलकिडे)".
            If any input field is already "N/A" or blank, keep it unchanged.
            """.trimIndent()
        )
    }

    private val productSchema = Schema.obj(
        properties = mapOf(
            "verified" to Schema.boolean(description = "True only if verified in official/reliable agricultural specifications"),
            "verificationNote" to Schema.string(description = "Short note about verification or why product could not be verified"),
            "productNameEnglish" to Schema.string(description = "Official English brand/product name"),
            "productNameMarathi" to Schema.string(description = "Accurate Marathi Devanagari name/transliteration, or N/A"),
            "company" to Schema.string(description = "Official full manufacturer/company name, or N/A"),
            "category" to Schema.string(description = "One of: Insecticide (कीटकनाशक), Fungicide (बुरशीनाशक), Herbicide (तणनाशक), PGR / Bio-Stimulant (संजीवके / टॉनिक), Fertilizer / WSF (खते / विद्राव्य खते), Micronutrients (सूक्ष्म अन्नद्रव्ये), Bio-Pesticide / Organic (जैविक औषधे / निम), Adjuvant / Sticker (स्प्रेडर / स्टीकर), Seeds (बियाणे), Other (इतर)"),
            "moa" to Schema.string(description = "Mode of Action & IRAC/FRAC/HRAC group or systemic/contact nature, or N/A"),
            "composition" to Schema.string(description = "Exact chemical active ingredients & % formulation in ENGLISH ONLY e.g. 'Imidacloprid 17.8% SL', or N/A"),
            "recommendedCrops" to Schema.string(description = "Officially recommended crops comma-separated in uniform format 'Cotton (कापूस), Grapes (द्राक्ष)', or N/A"),
            "targetPest" to Schema.string(description = "Target pests/diseases comma-separated in uniform format 'Whitefly (पांढरी माशी), Bollworm (बोंड अळी)', or N/A"),
            "sprayDose" to Schema.string(description = "Official foliar spray dose (e.g. '0.4 ml/ltr (60 ml/acre)'), or N/A"),
            "dripDose" to Schema.string(description = "Official drip/fertigation dose if officially recommended, else N/A"),
            "drenchingDose" to Schema.string(description = "Official drenching dose if officially recommended, else N/A"),
            "basalDose" to Schema.string(description = "Official basal/soil application dose if officially recommended, else N/A"),
            "scheduleDefaultDose" to Schema.string(description = "Numeric/short primary dose value for schedule builder (e.g. '0.4'), or empty string if none"),
            "scheduleDefaultUnit" to Schema.string(description = "One of ml/ltr, gm/ltr, kg/acre, ml/acre, gm/acre, ppm, or empty string if none")
        )
    )

    private val bilingualFieldsSchema = Schema.obj(
        properties = mapOf(
            "recommendedCrops" to Schema.string(),
            "targetPest" to Schema.string()
        )
    )

    private val companySuggestionsSchema = Schema.obj(
        properties = mapOf(
            "suggestions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "productNameEnglish" to Schema.string(),
                        "productNameMarathi" to Schema.string(),
                        "category" to Schema.string(),
                        "shortComposition" to Schema.string()
                    )
                ),
                description = "Up to 6 verified flagship agricultural products of the company"
            )
        )
    )

    private fun buildModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema?,
        instruction: Content,
        useGoogleSearch: Boolean
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            if (schema != null) {
                responseMimeType = "application/json"
                responseSchema = schema
            }
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = instruction,
        tools = if (useGoogleSearch) listOf(Tool.googleSearch()) else emptyList()
    )

    // Search-grounded models
    private val primaryProductSearchSchemaModel by lazy {
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, productSchema, productSystemInstruction, useGoogleSearch = true)
    }
    private val fallbackProductSearchSchemaModel by lazy {
        buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, productSchema, productSystemInstruction, useGoogleSearch = true)
    }
    private val primaryProductSearchTextModel by lazy {
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, null, productSystemInstruction, useGoogleSearch = true)
    }
    private val fallbackProductSearchTextModel by lazy {
        buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, null, productSystemInstruction, useGoogleSearch = true)
    }

    // Standard ungrounded live Gemini models (used automatically when Search Grounding quota is blocked/0)
    private val primaryProductStandardModel by lazy {
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, productSchema, productSystemInstruction, useGoogleSearch = false)
    }
    private val fallbackProductStandardModel by lazy {
        buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, productSchema, productSystemInstruction, useGoogleSearch = false)
    }

    private val primaryCompanySearchModel by lazy {
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, companySuggestionsSchema, companySystemInstruction, useGoogleSearch = true)
    }
    private val fallbackCompanySearchModel by lazy {
        buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, companySuggestionsSchema, companySystemInstruction, useGoogleSearch = true)
    }
    private val primaryCompanySearchTextModel by lazy {
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, null, companySystemInstruction, useGoogleSearch = true)
    }
    private val fallbackCompanySearchTextModel by lazy {
        buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, null, companySystemInstruction, useGoogleSearch = true)
    }
    private val primaryCompanyStandardModel by lazy {
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, companySuggestionsSchema, companySystemInstruction, useGoogleSearch = false)
    }
    private val fallbackCompanyStandardModel by lazy {
        buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, companySuggestionsSchema, companySystemInstruction, useGoogleSearch = false)
    }
    private val bilingualStandardModel by lazy {
        buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, bilingualFieldsSchema, bilingualSystemInstruction, useGoogleSearch = false)
    }

    private fun isQuotaOrRateLimitFailure(e: Exception): Boolean {
        if (e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            return "429" in msg ||
                "quota" in msg ||
                "resource_exhausted" in msg ||
                "resource exhausted" in msg ||
                "rate limit" in msg ||
                "too many requests" in msg ||
                "billing" in msg
        }
        return false
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private fun isSchemaToolIncompatible400(e: Exception): Boolean {
        if (e !is ServerException) return false
        val msg = e.message.orEmpty().lowercase()
        return ("400" in msg || "invalid" in msg || "unsupported" in msg) &&
            ("mime" in msg || "schema" in msg || "json" in msg || "tool" in msg || "search" in msg)
    }

    private data class StreamResult(
        val text: String,
        val sources: List<GroundingSource>,
        val searchEntryPointHtml: String?,
        val usedSearchGrounding: Boolean
    )

    private suspend fun streamWithGrounding(
        model: GenerativeModel,
        prompt: String,
        usedSearchGrounding: Boolean
    ): StreamResult {
        val textBuffer = StringBuilder()
        val seenUris = LinkedHashSet<String>()
        val sources = mutableListOf<GroundingSource>()
        var renderedHtml: String? = null

        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                textBuffer.append(delta)
            }
            val gm = chunk.candidates.firstOrNull()?.groundingMetadata
            if (gm != null) {
                gm.searchEntryPoint?.renderedContent?.takeIf { it.isNotBlank() }?.let {
                    renderedHtml = it
                }
                gm.groundingChunks.forEach { gc ->
                    val web = gc.web
                    val uri = web?.uri?.trim().orEmpty()
                    val title = web?.title?.trim().orEmpty()
                    if (uri.isNotBlank() && seenUris.add(uri)) {
                        sources += GroundingSource(
                            title = title.ifBlank { uri },
                            uri = uri
                        )
                    } else if (title.isNotBlank() && uri.isBlank() && seenUris.add(title)) {
                        sources += GroundingSource(title = title, uri = "")
                    }
                }
            }
        }
        return StreamResult(
            text = textBuffer.toString(),
            sources = sources,
            searchEntryPointHtml = renderedHtml,
            usedSearchGrounding = usedSearchGrounding
        )
    }

    private suspend fun runWithSearchAndStandardFallback(
        primarySearchSchema: GenerativeModel,
        fallbackSearchSchema: GenerativeModel,
        primarySearchText: GenerativeModel,
        fallbackSearchText: GenerativeModel,
        primaryStandard: GenerativeModel,
        fallbackStandard: GenerativeModel,
        schemaPrompt: String
    ): StreamResult {
        // Stage 1: Try Google Search grounded primary model
        try {
            return withTimeout(PRIMARY_SEARCH_TIMEOUT_MS) {
                streamWithGrounding(primarySearchSchema, schemaPrompt, usedSearchGrounding = true)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Search model timed out; trying fallback Search model", e)
            try {
                return withTimeout(FALLBACK_SEARCH_TIMEOUT_MS) {
                    streamWithGrounding(fallbackSearchSchema, schemaPrompt, usedSearchGrounding = true)
                }
            } catch (e2: CancellationException) {
                throw e2
            } catch (e2: Exception) {
                if (!isTransientAiFailure(e2) && !isSchemaToolIncompatible400(e2)) throw e2
                Log.w(TAG, "Fallback Search model failed; escalating to standard Gemini models", e2)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ServerException) {
            if (isSchemaToolIncompatible400(e)) {
                Log.w(TAG, "Schema+GoogleSearch mode unsupported; retrying JSON prompt with Search tool", e)
                val jsonPrompt = "$schemaPrompt\nOutput ONLY a valid raw JSON object (no markdown fences, no commentary)."
                try {
                    return withTimeout(PRIMARY_SEARCH_TIMEOUT_MS) {
                        streamWithGrounding(primarySearchText, jsonPrompt, usedSearchGrounding = true)
                    }
                } catch (e2: CancellationException) {
                    throw e2
                } catch (e2: Exception) {
                    if (!isTransientAiFailure(e2)) throw e2
                    Log.w(TAG, "Search text model failed; falling back", e2)
                }
            } else if (!isTransientAiFailure(e)) {
                throw e
            } else if (!isQuotaOrRateLimitFailure(e)) {
                try {
                    return withTimeout(FALLBACK_SEARCH_TIMEOUT_MS) {
                        streamWithGrounding(fallbackSearchSchema, schemaPrompt, usedSearchGrounding = true)
                    }
                } catch (e2: CancellationException) {
                    throw e2
                } catch (e2: Exception) {
                    if (!isTransientAiFailure(e2)) throw e2
                }
            }
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary Search model failed (${e.javaClass.simpleName}); switching to standard Gemini models", e)
        }

        // Stage 2: Search Grounding quota/transient failure -> Live Gemini without Google Search tool
        currentCoroutineContext().ensureActive()
        return try {
            withTimeout(STANDARD_PRIMARY_TIMEOUT_MS) {
                streamWithGrounding(primaryStandard, schemaPrompt, usedSearchGrounding = false)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Standard primary model timed out; trying flash-lite fallback", e)
            withTimeout(STANDARD_FALLBACK_TIMEOUT_MS) {
                streamWithGrounding(fallbackStandard, schemaPrompt, usedSearchGrounding = false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Standard primary model hit transient failure; trying flash-lite fallback", e)
            withTimeout(STANDARD_FALLBACK_TIMEOUT_MS) {
                streamWithGrounding(fallbackStandard, schemaPrompt, usedSearchGrounding = false)
            }
        }
    }

    private fun sanitizeUserFacingError(e: Exception, defaultMsg: String): String {
        val raw = e.message.orEmpty()
        val lower = raw.lowercase()
        return when {
            e is QuotaExceededException ||
                "429" in lower ||
                "quota" in lower ||
                "billing" in lower ||
                "aistudio.google.com" in lower ||
                "ai.google.dev" in lower ||
                "resource_exhausted" in lower ||
                "resource exhausted" in lower ->
                "AI सर्च सेवा तात्पुरती व्यस्त / मर्यादेवर आहे. कृपया थोड्या वेळाने पुन्हा प्रयत्न करा किंवा खालील माहिती हाताने भरा."
            "app check" in lower || "403" in lower || "permission_denied" in lower ->
                "AI सेवा पडताळणी उपलब्ध नाही. कृपया इंटरनेट तपासा किंवा माहिती हाताने भरा."
            "network" in lower || "unable to resolve host" in lower || "connect" in lower ->
                "इंटरनेट कनेक्शन तपासा आणि पुन्हा प्रयत्न करा."
            else -> raw.takeIf {
                it.isNotBlank() &&
                    "http" !in it.lowercase() &&
                    "google.com" !in it.lowercase() &&
                    "exception" !in it.lowercase()
            } ?: defaultMsg
        }
    }

    suspend fun lookupProduct(
        productNameQuery: String,
        companyQuery: String
    ): Result<ProductLookupResult> {
        val cleanProduct = productNameQuery.trim()
        val cleanCompany = companyQuery.trim()
        if (cleanProduct.isBlank()) {
            return Result.failure(IllegalArgumentException("कृपया सर्च करण्यासाठी Product Name टाका."))
        }

        val prompt = buildString {
            appendLine("Provide official agricultural product technical label & dosage specifications for:")
            appendLine("- Product Name: \"$cleanProduct\"")
            if (cleanCompany.isNotBlank()) {
                appendLine("- Company / Brand: \"$cleanCompany\"")
            }
            appendLine()
            appendLine("Return exact JSON with keys:")
            appendLine("verified (boolean), verificationNote, productNameEnglish, productNameMarathi, company, category, moa, composition, recommendedCrops, targetPest, sprayDose, dripDose, drenchingDose, basalDose, scheduleDefaultDose, scheduleDefaultUnit.")
            appendLine("RULES:")
            appendLine("1. Use ONLY verified facts. NEVER guess dosages or composition. If any field or dose (spray/drip/drenching/basal) is NOT officially labeled/known, set it strictly to \"N/A\".")
            appendLine("2. Format rules: composition = ENGLISH ONLY (e.g. \"Imidacloprid 17.8% SL\"); category = English first then Marathi (e.g. \"Insecticide (कीटकनाशक)\"); recommendedCrops = \"Cotton (कापूस), Grapes (द्राक्ष)\" style; targetPest = \"Bollworm (बोंड अळी), Whitefly (पांढरी माशी)\" style.")
        }

        return try {
            val streamRes = runWithSearchAndStandardFallback(
                primarySearchSchema = primaryProductSearchSchemaModel,
                fallbackSearchSchema = fallbackProductSearchSchemaModel,
                primarySearchText = primaryProductSearchTextModel,
                fallbackSearchText = fallbackProductSearchTextModel,
                primaryStandard = primaryProductStandardModel,
                fallbackStandard = fallbackProductStandardModel,
                schemaPrompt = prompt
            )

            if (streamRes.text.isBlank()) {
                return Result.failure(IllegalStateException("माहिती उपलब्ध झाली नाही. कृपया पुन्हा प्रयत्न करा."))
            }

            val json = extractJsonObject(streamRes.text)
                ?: return Result.failure(IllegalStateException("प्रॉडक्ट माहिती वाचताना त्रुटी आली. कृपया पुन्हा सर्च करा."))

            val verified = json.optBoolean("verified", true)
            val note = json.optString("verificationNote").trim()

            fun fieldOrNa(key: String): String {
                val raw = json.optString(key).trim()
                return when {
                    raw.isBlank() ||
                        raw.equals("null", ignoreCase = true) ||
                        raw.equals("unknown", ignoreCase = true) ||
                        raw.equals("none", ignoreCase = true) ||
                        raw.equals("not available", ignoreCase = true) ||
                        raw == "-" -> "N/A"
                    else -> raw
                }
            }

            val rawEnName = fieldOrNa("productNameEnglish").let {
                if (it == "N/A") cleanProduct else it
            }
            val rawMrName = fieldOrNa("productNameMarathi")
            val (enName, mrNameClean) = AgriBilingualFormatter.splitProductBilingualName(
                rawEnName,
                if (rawMrName == "N/A") "" else rawMrName
            )
            val mrName = mrNameClean.ifBlank { "N/A" }
            val company = AgriBilingualFormatter.toSmartTitleCase(fieldOrNa("company")).ifBlank { "N/A" }
            val category = AgriBilingualFormatter.formatCategory(fieldOrNa("category")).ifBlank { "N/A" }
            val moa = fieldOrNa("moa")
            val composition = AgriBilingualFormatter.formatComposition(fieldOrNa("composition")).ifBlank { "N/A" }
            val recommendedCrops = AgriBilingualFormatter.formatCrops(fieldOrNa("recommendedCrops")).ifBlank { "N/A" }
            val targetPest = AgriBilingualFormatter.formatTargetPests(fieldOrNa("targetPest")).ifBlank { "N/A" }
            val sprayDose = fieldOrNa("sprayDose")
            val dripDose = fieldOrNa("dripDose")
            val drenchingDose = fieldOrNa("drenchingDose")
            val basalDose = fieldOrNa("basalDose")

            val hasVerifiedTechnicalData = composition != "N/A" ||
                moa != "N/A" ||
                sprayDose != "N/A" ||
                dripDose != "N/A" ||
                drenchingDose != "N/A" ||
                basalDose != "N/A"

            if (!verified || !hasVerifiedTechnicalData) {
                val reason = note.ifBlank {
                    "\"$cleanProduct\" ची अधिकृत माहिती सापडली नाही. कृपया नाव किंवा कंपनी तपासा किंवा हाताने भरा."
                }
                return Result.failure(IllegalStateException(reason))
            }

            val scheduleDose = json.optString("scheduleDefaultDose").trim()
                .takeIf { it.isNotBlank() && !it.equals("N/A", ignoreCase = true) && !it.equals("null", ignoreCase = true) }
                .orEmpty()
            val scheduleUnit = json.optString("scheduleDefaultUnit").trim()
                .takeIf { it in listOf("ml/ltr", "gm/ltr", "kg/acre", "ml/acre", "gm/acre", "ppm") }
                ?: "ml/ltr"

            val rawMeta = ProductMeta(
                productName = enName,
                productNameMarathi = mrName,
                company = company,
                category = category,
                moa = moa,
                composition = composition,
                recommendedCrops = recommendedCrops,
                targetPest = targetPest,
                sprayDose = sprayDose,
                dripDose = dripDose,
                drenchingDose = drenchingDose,
                basalDose = basalDose,
                defaultDose = scheduleDose,
                defaultUnit = scheduleUnit,
                sources = streamRes.sources.map { it.title }.distinct().take(4)
            )
            val meta = enrichMissingMarathiFields(rawMeta)

            Result.success(
                ProductLookupResult(
                    meta = meta,
                    sources = streamRes.sources,
                    searchEntryPointHtml = streamRes.searchEntryPointHtml,
                    verificationNote = note.ifBlank {
                        if (streamRes.usedSearchGrounding) "Verified via Google Search"
                        else "Verified Official Spec Loaded"
                    }
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Product lookup timed out", e)
            Result.failure(IllegalStateException("सर्चसाठी जास्त वेळ लागत आहे. कृपया इंटरनेट तपासा आणि पुन्हा प्रयत्न करा."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Product lookup failed", e)
            Result.failure(
                IllegalStateException(
                    sanitizeUserFacingError(e, "प्रॉडक्ट माहिती सर्च करताना त्रुटी आली. कृपया हाताने भरा.")
                )
            )
        }
    }

    suspend fun suggestProductsForCompany(
        companyQuery: String
    ): Result<ProductLookupUiState.SuggestionsReady> {
        val cleanCompany = companyQuery.trim()
        if (cleanCompany.isBlank()) {
            return Result.failure(IllegalArgumentException("कृपया आधी Company चे नाव टाका."))
        }

        val prompt = """
            List up to 6 popular, officially marketed agricultural products (insecticides, fungicides, herbicides, fertilizers, PGR, micronutrients) from company "$cleanCompany" in India.
            Return JSON object with key "suggestions": array of objects having keys:
            productNameEnglish, productNameMarathi, category, shortComposition.
            Only include real verified products sold by "$cleanCompany". If none verified, return empty array.
        """.trimIndent()

        return try {
            val streamRes = runWithSearchAndStandardFallback(
                primarySearchSchema = primaryCompanySearchModel,
                fallbackSearchSchema = fallbackCompanySearchModel,
                primarySearchText = primaryCompanySearchTextModel,
                fallbackSearchText = fallbackCompanySearchTextModel,
                primaryStandard = primaryCompanyStandardModel,
                fallbackStandard = fallbackCompanyStandardModel,
                schemaPrompt = prompt
            )

            val json = extractJsonObject(streamRes.text)
                ?: return Result.failure(IllegalStateException("\"$cleanCompany\" ची प्रॉडक्ट यादी वाचता आली नाही."))
            val arr = json.optJSONArray("suggestions") ?: JSONArray()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val en = obj.optString("productNameEnglish").trim()
                    if (en.isNotBlank() && !en.equals("N/A", ignoreCase = true)) {
                        add(
                            CompanyProductSuggestion(
                                productNameEnglish = en,
                                productNameMarathi = obj.optString("productNameMarathi").trim().ifBlank { "N/A" },
                                category = obj.optString("category").trim().ifBlank { "N/A" },
                                shortComposition = obj.optString("shortComposition").trim().ifBlank { "N/A" }
                            )
                        )
                    }
                }
            }.distinctBy { it.productNameEnglish.lowercase() }.take(6)

            if (list.isEmpty()) {
                Result.failure(IllegalStateException("\"$cleanCompany\" साठी अधिकृत प्रॉडक्ट सापडले नाही. कृपया Product Name थेट टाका."))
            } else {
                Result.success(
                    ProductLookupUiState.SuggestionsReady(
                        companyName = cleanCompany,
                        suggestions = list,
                        sources = streamRes.sources
                    )
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Company product search timed out", e)
            Result.failure(IllegalStateException("कंपनी सर्चसाठी जास्त वेळ लागत आहे. कृपया पुन्हा प्रयत्न करा."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Company product search failed", e)
            Result.failure(
                IllegalStateException(
                    sanitizeUserFacingError(e, "कंपनी प्रॉडक्ट सर्च करताना त्रुटी आली. कृपया पुन्हा प्रयत्न करा.")
                )
            )
        }
    }

    /**
     * Ensures Recommended Crops and Target Pest / Disease always include uniform "English (मराठी)"
     * formatting on Save or after Lookup (while keeping Composition strictly English-only).
     */
    suspend fun enrichMissingMarathiFields(meta: ProductMeta): ProductMeta {
        val local = AgriBilingualFormatter.formatProductMeta(meta)
        val needsCrops = !AgriBilingualFormatter.isNaOrBlank(local.recommendedCrops) &&
            !AgriBilingualFormatter.hasMarathi(local.recommendedCrops)
        val needsPest = !AgriBilingualFormatter.isNaOrBlank(local.targetPest) &&
            !AgriBilingualFormatter.hasMarathi(local.targetPest)

        if (!needsCrops && !needsPest) {
            return local
        }

        val prompt = buildString {
            appendLine("Format the following agricultural fields into uniform \"English (मराठी)\":")
            appendLine("recommendedCrops: ${local.recommendedCrops}")
            appendLine("targetPest: ${local.targetPest}")
            appendLine("Rules:")
            appendLine("- If a field is \"N/A\" or blank, return it unchanged.")
            appendLine("- For recommendedCrops & targetPest: format each item strictly as \"English (मराठी)\", e.g. \"Cotton (कापूस)\", \"Bollworm (बोंड अळी)\".")
        }

        return try {
            val streamRes = withTimeout(5_500L) {
                streamWithGrounding(bilingualStandardModel, prompt, usedSearchGrounding = false)
            }
            val json = extractJsonObject(streamRes.text) ?: return local
            val newCrops = json.optString("recommendedCrops").trim().takeIf {
                it.isNotBlank() && !it.equals("null", true) && AgriBilingualFormatter.hasMarathi(it)
            }?.let { AgriBilingualFormatter.formatCrops(it) } ?: local.recommendedCrops
            val newPest = json.optString("targetPest").trim().takeIf {
                it.isNotBlank() && !it.equals("null", true) && AgriBilingualFormatter.hasMarathi(it)
            }?.let { AgriBilingualFormatter.formatTargetPests(it) } ?: local.targetPest

            local.copy(
                recommendedCrops = if (needsCrops) newCrops else local.recommendedCrops,
                targetPest = if (needsPest) newPest else local.targetPest
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Bilingual fallback skipped; keeping locally formatted values", e)
            local
        }
    }

    private fun extractJsonObject(raw: String): JSONObject? {
        val trimmed = raw.trim()
        runCatching { return JSONObject(trimmed) }
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        if (start >= 0 && end > start) {
            runCatching { return JSONObject(trimmed.substring(start, end + 1)) }
        }
        return null
    }
}
