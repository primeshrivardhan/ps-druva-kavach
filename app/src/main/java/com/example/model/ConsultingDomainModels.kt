package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class FarmerCropItem(
    val cropName: String,
    val variety: String = "",
    val season: String = "",
    val areaAcres: String = "1",
    val pruningDateIso: String = todayIsoDate()
)

enum class FarmerPaymentStatus(
    val key: String,
    val label: String,
    val marathiLabel: String
) {
    PAID("PAID", "Paid", "पूर्ण जमा"),
    PARTLY("PARTLY", "Partly", "अर्धे जमा"),
    UNPAID("UNPAID", "Unpaid", "बाकी");

    companion object {
        fun fromKey(raw: String?): FarmerPaymentStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: UNPAID
    }
}

enum class FarmerScheduleVisibility(
    val key: String,
    val label: String
) {
    SHOW_ALL("SHOW_ALL", "Show All"),
    HIDE_DONE("HIDE_DONE", "Hide Done (Pending)");

    companion object {
        fun fromKey(raw: String?): FarmerScheduleVisibility =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: SHOW_ALL
    }
}

data class FarmerPortalSettings(
    val totalFee: Double = 0.0,
    val paidAmount: Double = 0.0,
    val paymentStatus: String = FarmerPaymentStatus.UNPAID.key,
    val scheduleVisibilityMode: String = FarmerScheduleVisibility.SHOW_ALL.key
) {
    val pendingAmount: Double
        get() = (totalFee - paidAmount).coerceAtLeast(0.0)
}

data class ScheduleProductItem(
    val productName: String,
    val company: String = "",
    val moa: String = "",
    val category: String = "",
    val dosage: String = "1",
    val unit: String = "ml/ltr"
)

data class DealerMeta(
    val shopName: String = "",
    val ownerName: String = "",
    val mobile: String = "",
    val alternateMobile: String = "",
    val responsibleName: String = "",
    val responsibleMobile: String = "",
    val employeeName: String = "",
    val employeeMobile: String = "",
    val photoUri: String = "",
    val country: String = "India",
    val state: String = "Maharashtra",
    val district: String = "",
    val taluka: String = "",
    val village: String = "",
    val pinCode: String = "",
    val licenseNo: String = "",
    val parentDealerId: String = "",
    val parentDealerName: String = ""
)

data class ConsultantMeta(
    val fullName: String = "",
    val mobile: String = "",
    val role: String = "",
    val specialization: String = "",
    val experienceYears: String = "",
    val workingLocations: List<String> = emptyList(),
    val handledAcres: String = "",
    val photoUri: String = "",
    val country: String = "India",
    val state: String = "Maharashtra",
    val district: String = "",
    val taluka: String = "",
    val village: String = "",
    val pinCode: String = ""
) {
    fun workingLocationDisplay(): String {
        val list = workingLocations
            .map { AgriBilingualFormatter.toSmartTitleCase(it) }
            .filter { it.isNotBlank() }
            .distinct()
        return if (list.isNotEmpty()) {
            list.joinToString(", ")
        } else {
            AgriBilingualFormatter.toSmartTitleCase(village.ifBlank { taluka.ifBlank { district } })
        }
    }
}

data class ProductMeta(
    val productName: String = "",
    val productNameMarathi: String = "",
    val company: String = "",
    val category: String = "",
    val moa: String = "",
    val composition: String = "",
    val recommendedCrops: String = "",
    val targetPest: String = "",
    val sprayDose: String = "",
    val dripDose: String = "",
    val drenchingDose: String = "",
    val basalDose: String = "",
    val defaultDose: String = "",
    val defaultUnit: String = "ml/ltr",
    val packSize: String = "",
    val mrpInr: String = "",
    val tip: String = "",
    val sources: List<String> = emptyList()
) {
    fun bilingualName(): String {
        val (en, mr) = AgriBilingualFormatter.splitProductBilingualName(productName, productNameMarathi)
        return when {
            en.isBlank() && mr.isNotBlank() -> mr
            mr.isBlank() -> en
            else -> "$en ($mr)"
        }
    }
}

fun String.orNa(): String = trim().takeIf { it.isNotBlank() } ?: "N/A"

@Keep
@IgnoreExtraProperties
data class FarmerRecord(
    @DocumentId val id: String = "",
    val companyId: String = "",
    val userId: String = "",
    val verticalId: Long = 1L,
    val fullName: String = "",
    val mobileNumber: String = "",
    val portalPin: String = "",
    val photoUri: String = "",
    val country: String = "India",
    val state: String = "Maharashtra",
    val district: String = "",
    val taluka: String = "",
    val village: String = "",
    val pinCode: String = "",
    val latitude: Double = 16.8524,
    val longitude: Double = 74.5815,
    val dealerName: String = "",
    val dealerOwner: String = "",
    val dealerPhone: String = "",
    val cropsJson: String = "[]",
    val deleted: Boolean = false,
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "userId" to userId,
            "verticalId" to verticalId.coerceIn(1L, 1000L),
            "fullName" to fullName.trim().take(120).ifBlank { "Farmer" },
            "mobileNumber" to mobileNumber.trim().take(20),
            "country" to country.trim().take(60).ifBlank { "India" },
            "state" to state.trim().take(60).ifBlank { "Maharashtra" },
            "district" to district.trim().take(80),
            "taluka" to taluka.trim().take(80),
            "village" to village.trim().take(100),
            "pinCode" to pinCode.trim().take(12),
            "latitude" to latitude.coerceIn(-90.0, 90.0),
            "longitude" to longitude.coerceIn(-180.0, 180.0),
            "dealerName" to dealerName.trim().take(120),
            "dealerOwner" to dealerOwner.trim().take(80),
            "dealerPhone" to dealerPhone.trim().take(20),
            "cropsJson" to cropsJson.take(8000).ifBlank { "[]" },
            "deleted" to deleted,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (companyId.isNotBlank()) map["companyId"] = companyId
        if (photoUri.isNotBlank()) map["photoUri"] = photoUri.take(500)
        return map
    }

    fun toUpdateMap(): Map<String, Any> {
        return mapOf(
            "verticalId" to verticalId.coerceIn(1L, 1000L),
            "fullName" to fullName.trim().take(120).ifBlank { "Farmer" },
            "mobileNumber" to mobileNumber.trim().take(20),
            "portalPin" to "",
            "photoUri" to photoUri.trim().take(500),
            "country" to country.trim().take(60).ifBlank { "India" },
            "state" to state.trim().take(60).ifBlank { "Maharashtra" },
            "district" to district.trim().take(80),
            "taluka" to taluka.trim().take(80),
            "village" to village.trim().take(100),
            "pinCode" to pinCode.trim().take(12),
            "latitude" to latitude.coerceIn(-90.0, 90.0),
            "longitude" to longitude.coerceIn(-180.0, 180.0),
            "dealerName" to dealerName.trim().take(120),
            "dealerOwner" to dealerOwner.trim().take(80),
            "dealerPhone" to dealerPhone.trim().take(20),
            "cropsJson" to cropsJson.take(8000).ifBlank { "[]" },
            "deleted" to deleted,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

fun formatLocationHierarchy(
    country: String,
    state: String,
    district: String,
    taluka: String,
    village: String,
    pinCode: String
): String = listOf(country, state, district, taluka, village, pinCode)
    .map { it.trim() }
    .filter { it.isNotBlank() }
    .joinToString(" → ")

fun formatShortLocationHierarchy(
    district: String,
    taluka: String,
    village: String,
    pinCode: String
): String = listOf(district, taluka, village, pinCode)
    .map { it.trim() }
    .filter { it.isNotBlank() }
    .joinToString(" → ")

const val SCHEDULE_ADVISORY_DISCLAIMER_MR: String =
    "सूचना: दिलेला सल्ला हा उपलब्ध परिस्थिती व माहितीनुसार मार्गदर्शनासाठी आहे. औषधांचा योग्य प्रमाणात व काळजीपूर्वक वापर करणे, तसेच बागेतील सर्व कामे योग्य वेळी व योग्य पद्धतीने करणे ही सल्लागार आणि शेतकरी दोघांचीही संयुक्त जबाबदारी आहे."

data class ScheduleAdvisoryAndNote(
    val advisory: String = "",
    val note: String = ""
)

@Keep
@IgnoreExtraProperties
data class ScheduleRecord(
    @DocumentId val id: String = "",
    val companyId: String = "",
    val userId: String = "",
    val verticalId: Long = 1L,
    val farmerId: String = "",
    val farmerName: String = "",
    val cropName: String = "",
    val season: String = "",
    val scheduleDateIso: String = todayIsoDate(),
    val dayNumber: Long = 1L,
    val stepNumber: Long = 1L,
    val method: String = "Spray (फवारणी)",
    val productsJson: String = "[]",
    val advisoryTip: String = "",
    @get:PropertyName("isDone")
    @PropertyName("isDone")
    val isDone: Boolean = false,
    val deleted: Boolean = false,
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "userId" to userId,
            "verticalId" to verticalId.coerceIn(1L, 1000L),
            "farmerId" to farmerId.trim().take(128).ifBlank { "farmer_default" },
            "farmerName" to farmerName.trim().take(120).ifBlank { "Farmer" },
            "cropName" to cropName.trim().take(100).ifBlank { "Grapes" },
            "season" to season.trim().take(80),
            "scheduleDateIso" to scheduleDateIso.trim().take(20).ifBlank { todayIsoDate() },
            "dayNumber" to dayNumber.coerceIn(-365L, 2000L),
            "stepNumber" to stepNumber.coerceIn(1L, 10000L),
            "method" to method.trim().take(80).ifBlank { "Spray (फवारणी)" },
            "productsJson" to productsJson.take(12000).ifBlank { "[]" },
            "advisoryTip" to advisoryTip.trim().take(1000),
            "isDone" to isDone,
            "deleted" to deleted,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (companyId.isNotBlank()) map["companyId"] = companyId
        return map
    }

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "verticalId" to verticalId.coerceIn(1L, 1000L),
        "farmerId" to farmerId.trim().take(128).ifBlank { "farmer_default" },
        "farmerName" to farmerName.trim().take(120).ifBlank { "Farmer" },
        "cropName" to cropName.trim().take(100).ifBlank { "Grapes" },
        "season" to season.trim().take(80),
        "scheduleDateIso" to scheduleDateIso.trim().take(20).ifBlank { todayIsoDate() },
        "dayNumber" to dayNumber.coerceIn(-365L, 2000L),
        "stepNumber" to stepNumber.coerceIn(1L, 10000L),
        "method" to method.trim().take(80).ifBlank { "Spray (फवारणी)" },
        "productsJson" to productsJson.take(12000).ifBlank { "[]" },
        "advisoryTip" to advisoryTip.trim().take(1000),
        "isDone" to isDone,
        "deleted" to deleted,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

object ConsultingJsonCodec {
    fun encodeCrops(items: List<FarmerCropItem>): String =
        encodeCropsWithSettings(items, FarmerPortalSettings())

    fun encodeCropsWithSettings(
        items: List<FarmerCropItem>,
        settings: FarmerPortalSettings
    ): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("c", item.cropName.trim())
                    if (item.variety.isNotBlank()) put("v", item.variety.trim())
                    if (item.season.isNotBlank()) put("s", item.season.trim())
                    if (item.areaAcres.isNotBlank()) put("a", item.areaAcres.trim())
                    if (item.pruningDateIso.isNotBlank()) put("d", item.pruningDateIso.trim())
                }
            )
        }
        val hasCustomSettings = settings.totalFee > 0.0 ||
            settings.paidAmount > 0.0 ||
            settings.paymentStatus != FarmerPaymentStatus.UNPAID.key ||
            settings.scheduleVisibilityMode != FarmerScheduleVisibility.SHOW_ALL.key
        if (hasCustomSettings) {
            arr.put(
                JSONObject().apply {
                    put("_meta", true)
                    put("tf", settings.totalFee.coerceAtLeast(0.0))
                    put("pa", settings.paidAmount.coerceAtLeast(0.0))
                    put("ps", FarmerPaymentStatus.fromKey(settings.paymentStatus).key)
                    put("sv", FarmerScheduleVisibility.fromKey(settings.scheduleVisibilityMode).key)
                }
            )
        }
        return arr.toString().take(8000)
    }

    fun decodeFarmerSettings(raw: String?): FarmerPortalSettings {
        if (raw.isNullOrBlank()) return FarmerPortalSettings()
        return runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optBoolean("_meta", false)) {
                    val total = obj.optDouble("tf", 0.0).takeIf { !it.isNaN() }?.coerceAtLeast(0.0) ?: 0.0
                    val paid = obj.optDouble("pa", 0.0).takeIf { !it.isNaN() }?.coerceAtLeast(0.0) ?: 0.0
                    val status = FarmerPaymentStatus.fromKey(obj.optString("ps")).key
                    val vis = FarmerScheduleVisibility.fromKey(obj.optString("sv")).key
                    return@runCatching FarmerPortalSettings(
                        totalFee = total,
                        paidAmount = paid,
                        paymentStatus = status,
                        scheduleVisibilityMode = vis
                    )
                }
            }
            FarmerPortalSettings()
        }.getOrDefault(FarmerPortalSettings())
    }

    fun decodeCrops(raw: String?): List<FarmerCropItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (obj.optBoolean("_meta", false)) continue
                    val crop = (obj.optString("c").ifBlank { obj.optString("cropName") }).trim()
                    if (crop.isNotBlank()) {
                        add(
                            FarmerCropItem(
                                cropName = crop,
                                variety = obj.optString("v").ifBlank { obj.optString("variety") },
                                season = obj.optString("s").ifBlank { obj.optString("season") },
                                areaAcres = obj.optString("a").ifBlank { obj.optString("areaAcres", "1") },
                                pruningDateIso = obj.optString("d").ifBlank { obj.optString("pruningDateIso", todayIsoDate()) }
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeProducts(items: List<ScheduleProductItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("n", item.productName.trim())
                    if (item.company.isNotBlank()) put("co", item.company.trim())
                    if (item.moa.isNotBlank()) put("m", item.moa.trim())
                    if (item.category.isNotBlank()) put("ct", item.category.trim())
                    if (item.dosage.isNotBlank()) put("d", item.dosage.trim())
                    if (item.unit.isNotBlank()) put("u", item.unit.trim())
                }
            )
        }
        return arr.toString().take(12000)
    }

    fun decodeProducts(raw: String?): List<ScheduleProductItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = (obj.optString("n").ifBlank { obj.optString("productName") }).trim()
                    if (name.isNotBlank()) {
                        add(
                            ScheduleProductItem(
                                productName = name,
                                company = obj.optString("co").ifBlank { obj.optString("company") },
                                moa = obj.optString("m").ifBlank { obj.optString("moa") },
                                category = obj.optString("ct").ifBlank { obj.optString("category") },
                                dosage = obj.optString("d").ifBlank { obj.optString("dosage", "1") },
                                unit = obj.optString("u").ifBlank { obj.optString("unit", "ml/ltr") }
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeDealerMeta(meta: DealerMeta): String {
        fun buildJson(photoLimit: Int, textLimit: Int): String = JSONObject().apply {
            put("t", "D")
            if (meta.ownerName.isNotBlank()) put("o", meta.ownerName.trim().take(textLimit))
            if (meta.mobile.isNotBlank()) put("m", meta.mobile.trim().take(15))
            if (meta.alternateMobile.isNotBlank()) put("am", meta.alternateMobile.trim().take(15))
            if (meta.responsibleName.isNotBlank()) put("rn", meta.responsibleName.trim().take(textLimit))
            if (meta.responsibleMobile.isNotBlank()) put("rm", meta.responsibleMobile.trim().take(15))
            if (meta.employeeName.isNotBlank()) put("en", meta.employeeName.trim().take(textLimit))
            if (meta.employeeMobile.isNotBlank()) put("em", meta.employeeMobile.trim().take(15))
            if (photoLimit > 0 && meta.photoUri.isNotBlank()) put("ph", meta.photoUri.trim().take(photoLimit))
            if (meta.country.isNotBlank()) put("co", meta.country.trim().take(40))
            if (meta.state.isNotBlank()) put("st", meta.state.trim().take(40))
            if (meta.district.isNotBlank()) put("dt", meta.district.trim().take(45))
            if (meta.taluka.isNotBlank()) put("tk", meta.taluka.trim().take(45))
            if (meta.village.isNotBlank()) put("vg", meta.village.trim().take(textLimit))
            if (meta.pinCode.isNotBlank()) put("pin", meta.pinCode.trim().take(10))
            if (meta.licenseNo.isNotBlank()) put("lic", meta.licenseNo.trim().take(40))
            if (meta.parentDealerId.isNotBlank()) put("pId", meta.parentDealerId.trim().take(80))
            if (meta.parentDealerName.isNotBlank()) put("pNm", meta.parentDealerName.trim().take(textLimit))
        }.toString()

        val full = buildJson(photoLimit = 360, textLimit = 50)
        if (full.toByteArray(Charsets.UTF_8).size <= 980) return full
        val compact = buildJson(photoLimit = 220, textLimit = 32)
        if (compact.toByteArray(Charsets.UTF_8).size <= 980) return compact
        return buildJson(photoLimit = 0, textLimit = 24)
    }

    fun decodeDealerMeta(raw: String?, fallbackShop: String, fallbackSub: String, fallbackLoc: String): DealerMeta {
        if (raw.isNullOrBlank() || !raw.trimStart().startsWith("{")) {
            return DealerMeta(
                shopName = fallbackShop,
                ownerName = fallbackSub,
                village = fallbackLoc
            )
        }
        return runCatching {
            val obj = JSONObject(raw)
            val mobileVal = obj.optString("m")
            val hasStructuredLoc = obj.optString("dt").isNotBlank() ||
                obj.optString("tk").isNotBlank() ||
                obj.optString("pin").isNotBlank()
            DealerMeta(
                shopName = fallbackShop,
                ownerName = obj.optString("o").ifBlank {
                    if (fallbackSub == mobileVal) "" else fallbackSub
                },
                mobile = mobileVal,
                alternateMobile = obj.optString("am"),
                responsibleName = obj.optString("rn"),
                responsibleMobile = obj.optString("rm"),
                employeeName = obj.optString("en"),
                employeeMobile = obj.optString("em"),
                photoUri = obj.optString("ph"),
                country = obj.optString("co", "India").ifBlank { "India" },
                state = obj.optString("st", "Maharashtra").ifBlank { "Maharashtra" },
                district = obj.optString("dt"),
                taluka = obj.optString("tk"),
                village = obj.optString("vg").ifBlank {
                    if (!hasStructuredLoc && !fallbackLoc.contains("→")) fallbackLoc else ""
                },
                pinCode = obj.optString("pin"),
                licenseNo = obj.optString("lic"),
                parentDealerId = obj.optString("pId"),
                parentDealerName = obj.optString("pNm")
            )
        }.getOrDefault(DealerMeta(shopName = fallbackShop, ownerName = fallbackSub, village = fallbackLoc))
    }

    fun encodeConsultantMeta(meta: ConsultantMeta): String {
        val cleanLocations = meta.workingLocations
            .map { AgriBilingualFormatter.toSmartTitleCase(it) }
            .filter { it.isNotBlank() }
            .distinct()
        val primaryVillage = cleanLocations.firstOrNull()
            ?: AgriBilingualFormatter.toSmartTitleCase(meta.village)

        fun buildJson(photoLimit: Int, maxLocations: Int): String = JSONObject().apply {
            put("t", "C")
            if (meta.mobile.isNotBlank()) put("m", meta.mobile.trim().take(20))
            if (meta.role.isNotBlank()) put("r", AgriBilingualFormatter.toSmartTitleCase(meta.role).take(80))
            if (meta.specialization.isNotBlank()) put("sp", meta.specialization.trim().take(120))
            if (meta.experienceYears.isNotBlank()) put("ex", meta.experienceYears.trim().take(40))
            val trimmedLocs = cleanLocations.take(maxLocations)
            if (trimmedLocs.isNotEmpty()) put("wl", JSONArray(trimmedLocs))
            if (meta.handledAcres.isNotBlank()) put("ac", meta.handledAcres.trim().take(40))
            if (photoLimit > 0 && meta.photoUri.isNotBlank()) put("ph", meta.photoUri.trim().take(photoLimit))
            if (meta.country.isNotBlank()) put("co", AgriBilingualFormatter.toSmartTitleCase(meta.country).take(40))
            if (meta.state.isNotBlank()) put("st", AgriBilingualFormatter.toSmartTitleCase(meta.state).take(40))
            if (meta.district.isNotBlank()) put("dt", AgriBilingualFormatter.toSmartTitleCase(meta.district).take(60))
            if (meta.taluka.isNotBlank()) put("tk", AgriBilingualFormatter.toSmartTitleCase(meta.taluka).take(60))
            if (primaryVillage.isNotBlank()) put("vg", primaryVillage.take(80))
            if (meta.pinCode.isNotBlank()) put("pin", meta.pinCode.trim().take(12))
        }.toString()

        val full = buildJson(photoLimit = 360, maxLocations = 25)
        if (full.toByteArray(Charsets.UTF_8).size <= 2400) return full
        val medium = buildJson(photoLimit = 180, maxLocations = 15)
        if (medium.toByteArray(Charsets.UTF_8).size <= 2400) return medium
        return buildJson(photoLimit = 0, maxLocations = 10)
    }

    fun decodeConsultantMeta(raw: String?, fallbackName: String, fallbackSub: String, fallbackLoc: String): ConsultantMeta {
        val cleanName = AgriBilingualFormatter.toSmartTitleCase(fallbackName)
        if (raw.isNullOrBlank() || !raw.trimStart().startsWith("{")) {
            val locs = fallbackLoc.split(",").map { AgriBilingualFormatter.toSmartTitleCase(it) }.filter { it.isNotBlank() }.distinct()
            return ConsultantMeta(
                fullName = cleanName,
                role = AgriBilingualFormatter.toSmartTitleCase(fallbackSub),
                workingLocations = locs,
                village = locs.firstOrNull().orEmpty()
            )
        }
        return runCatching {
            val obj = JSONObject(raw)
            val wlArr = obj.optJSONArray("wl")
            val parsedLocations = if (wlArr != null) {
                buildList {
                    for (i in 0 until wlArr.length()) {
                        AgriBilingualFormatter.toSmartTitleCase(wlArr.optString(i))
                            .takeIf { it.isNotBlank() }
                            ?.let { add(it) }
                    }
                }.distinct()
            } else emptyList()
            val rawVillage = AgriBilingualFormatter.toSmartTitleCase(obj.optString("vg").ifBlank { fallbackLoc })
            val finalLocations = parsedLocations.ifEmpty {
                rawVillage.split(",", "→").map { AgriBilingualFormatter.toSmartTitleCase(it) }.filter { it.isNotBlank() }.distinct()
            }
            ConsultantMeta(
                fullName = cleanName,
                mobile = obj.optString("m"),
                role = AgriBilingualFormatter.toSmartTitleCase(obj.optString("r").ifBlank { fallbackSub }),
                specialization = obj.optString("sp"),
                experienceYears = obj.optString("ex"),
                workingLocations = finalLocations,
                handledAcres = obj.optString("ac"),
                photoUri = obj.optString("ph"),
                country = AgriBilingualFormatter.toSmartTitleCase(obj.optString("co", "India").ifBlank { "India" }),
                state = AgriBilingualFormatter.toSmartTitleCase(obj.optString("st", "Maharashtra").ifBlank { "Maharashtra" }),
                district = AgriBilingualFormatter.toSmartTitleCase(obj.optString("dt")),
                taluka = AgriBilingualFormatter.toSmartTitleCase(obj.optString("tk")),
                village = finalLocations.firstOrNull() ?: rawVillage,
                pinCode = obj.optString("pin")
            )
        }.getOrDefault(
            ConsultantMeta(
                fullName = cleanName,
                role = AgriBilingualFormatter.toSmartTitleCase(fallbackSub),
                workingLocations = fallbackLoc.split(",").map { AgriBilingualFormatter.toSmartTitleCase(it) }.filter { it.isNotBlank() },
                village = AgriBilingualFormatter.toSmartTitleCase(fallbackLoc)
            )
        )
    }

    fun encodeProductMeta(meta: ProductMeta): String {
        fun buildJson(fieldLimit: Int, tipLimit: Int, maxSources: Int): String = JSONObject().apply {
            put("t", "P")
            if (meta.productNameMarathi.isNotBlank()) put("nm", meta.productNameMarathi.trim().take(100))
            if (meta.company.isNotBlank()) put("co", meta.company.trim().take(120))
            if (meta.category.isNotBlank()) put("ct", meta.category.trim().take(80))
            if (meta.moa.isNotBlank()) put("moa", meta.moa.trim().take(fieldLimit))
            if (meta.composition.isNotBlank()) put("cmp", meta.composition.trim().take(fieldLimit))
            if (meta.recommendedCrops.isNotBlank()) put("crp", meta.recommendedCrops.trim().take(fieldLimit))
            if (meta.targetPest.isNotBlank()) put("pst", meta.targetPest.trim().take(fieldLimit))
            if (meta.sprayDose.isNotBlank()) put("spd", meta.sprayDose.trim().take(160))
            if (meta.dripDose.isNotBlank()) put("drd", meta.dripDose.trim().take(160))
            if (meta.drenchingDose.isNotBlank()) put("dnd", meta.drenchingDose.trim().take(160))
            if (meta.basalDose.isNotBlank()) put("bsd", meta.basalDose.trim().take(160))
            if (meta.defaultDose.isNotBlank()) put("d", meta.defaultDose.trim().take(30))
            if (meta.defaultUnit.isNotBlank()) put("u", meta.defaultUnit.trim().take(24))
            if (meta.packSize.isNotBlank()) put("pk", meta.packSize.trim().take(40))
            if (meta.mrpInr.isNotBlank()) put("mrp", meta.mrpInr.trim().take(15))
            if (tipLimit > 0 && meta.tip.isNotBlank()) put("tip", meta.tip.trim().take(tipLimit))
            val trimmedSources = meta.sources.map { it.trim().take(80) }.filter { it.isNotBlank() }.take(maxSources)
            if (trimmedSources.isNotEmpty()) {
                put("src", JSONArray(trimmedSources))
            }
        }.toString()

        val full = buildJson(fieldLimit = 480, tipLimit = 220, maxSources = 4)
        if (full.toByteArray(Charsets.UTF_8).size <= 3900) return full
        val medium = buildJson(fieldLimit = 240, tipLimit = 120, maxSources = 2)
        if (medium.toByteArray(Charsets.UTF_8).size <= 3900) return medium
        return buildJson(fieldLimit = 120, tipLimit = 0, maxSources = 0)
    }

    fun decodeProductMeta(raw: String?, fallbackName: String, fallbackSub: String, fallbackMrp: Double): ProductMeta {
        if (raw.isNullOrBlank() || !raw.trimStart().startsWith("{")) {
            return ProductMeta(
                productName = fallbackName,
                company = fallbackSub,
                mrpInr = if (fallbackMrp > 0.0) fallbackMrp.toLong().toString() else ""
            )
        }
        return runCatching {
            val obj = JSONObject(raw)
            val srcArr = obj.optJSONArray("src")
            val sources = if (srcArr != null) {
                buildList {
                    for (i in 0 until srcArr.length()) {
                        srcArr.optString(i).trim().takeIf { it.isNotBlank() }?.let { add(it) }
                    }
                }
            } else emptyList()
            ProductMeta(
                productName = fallbackName,
                productNameMarathi = obj.optString("nm"),
                company = obj.optString("co").ifBlank { fallbackSub },
                category = obj.optString("ct"),
                moa = obj.optString("moa"),
                composition = obj.optString("cmp"),
                recommendedCrops = obj.optString("crp"),
                targetPest = obj.optString("pst"),
                sprayDose = obj.optString("spd"),
                dripDose = obj.optString("drd"),
                drenchingDose = obj.optString("dnd"),
                basalDose = obj.optString("bsd"),
                defaultDose = obj.optString("d"),
                defaultUnit = obj.optString("u", "ml/ltr").ifBlank { "ml/ltr" },
                packSize = obj.optString("pk"),
                mrpInr = obj.optString("mrp").ifBlank { if (fallbackMrp > 0.0) fallbackMrp.toLong().toString() else "" },
                tip = obj.optString("tip"),
                sources = sources
            )
        }.getOrDefault(ProductMeta(productName = fallbackName, company = fallbackSub))
    }

    fun encodeAdvisoryAndNote(advisory: String, note: String): String {
        val cleanAdv = advisory.trim()
        val cleanNote = note.trim()
        if (cleanAdv.isEmpty() && cleanNote.isEmpty()) return ""
        if (cleanNote.isEmpty() && !cleanAdv.startsWith("{")) {
            return cleanAdv.take(1000)
        }
        fun buildJson(advLimit: Int, noteLimit: Int): String = JSONObject().apply {
            if (cleanAdv.isNotEmpty()) put("adv", cleanAdv.take(advLimit))
            if (cleanNote.isNotEmpty()) put("note", cleanNote.take(noteLimit))
        }.toString()

        val full = buildJson(advLimit = 500, noteLimit = 460)
        if (full.length <= 1000) return full
        val medium = buildJson(advLimit = 380, noteLimit = 360)
        if (medium.length <= 1000) return medium
        return buildJson(advLimit = 240, noteLimit = 240).take(1000)
    }

    fun decodeAdvisoryAndNote(raw: String?): ScheduleAdvisoryAndNote {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return ScheduleAdvisoryAndNote()
        if (trimmed.startsWith("{")) {
            val parsed = runCatching {
                val obj = JSONObject(trimmed)
                if (obj.has("adv") || obj.has("note")) {
                    ScheduleAdvisoryAndNote(
                        advisory = obj.optString("adv").trim(),
                        note = obj.optString("note").trim()
                    )
                } else {
                    null
                }
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return ScheduleAdvisoryAndNote(advisory = trimmed, note = "")
    }
}

fun todayIsoDate(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun formatIsoToDisplayWithMarathiWeekday(isoDate: String): String {
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = parser.parse(isoDate) ?: return isoDate
        val cal = Calendar.getInstance().apply { time = date }
        val dmy = SimpleDateFormat("dd/MM/yyyy", Locale.US).format(date)
        val weekday = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SUNDAY -> "रविवार"
            Calendar.MONDAY -> "सोमवार"
            Calendar.TUESDAY -> "मंगळवार"
            Calendar.WEDNESDAY -> "बुधवार"
            Calendar.THURSDAY -> "गुरुवार"
            Calendar.FRIDAY -> "शुक्रवार"
            Calendar.SATURDAY -> "शनिवार"
            else -> ""
        }
        "$dmy ($weekday)"
    }.getOrDefault(isoDate)
}

fun formatIsoToCompactDateAndShortMarathiDay(isoDate: String): Pair<String, String> {
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = parser.parse(isoDate) ?: return isoDate to ""
        val cal = Calendar.getInstance().apply { time = date }
        val dmyShort = SimpleDateFormat("dd/MM/yy", Locale.US).format(date)
        val shortWeekday = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SUNDAY -> "रवि"
            Calendar.MONDAY -> "सोम"
            Calendar.TUESDAY -> "मंगळ"
            Calendar.WEDNESDAY -> "बुध"
            Calendar.THURSDAY -> "गुरु"
            Calendar.FRIDAY -> "शुक्र"
            Calendar.SATURDAY -> "शनि"
            else -> ""
        }
        dmyShort to shortWeekday
    }.getOrDefault(isoDate to "")
}

fun daysBetweenIso(startIso: String, endIso: String): Long {
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val d1 = parser.parse(startIso)?.time ?: return 0L
        val d2 = parser.parse(endIso)?.time ?: return 0L
        ((d2 - d1) / 86_400_000L)
    }.getOrDefault(0L)
}

fun addDaysToIso(isoDate: String, days: Long): String {
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = parser.parse(isoDate) ?: return todayIsoDate()
        val cal = Calendar.getInstance().apply {
            time = date
            add(Calendar.DAY_OF_YEAR, days.toInt())
        }
        parser.format(cal.time)
    }.getOrDefault(todayIsoDate())
}
