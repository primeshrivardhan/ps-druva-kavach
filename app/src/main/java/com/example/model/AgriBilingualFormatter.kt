package com.example.model

/**
 * Formats names, categories, product compositions, recommended crops, and target pests:
 * - Names: Smart Title Case ("Pravin Waghmare") while preserving codes, emails, phones, units
 * - Product Name: Clean separation into English name & Marathi name
 * - Category: English first, then Marathi ("Insecticide (कीटकनाशक)")
 * - Composition: English only ("Imidacloprid 17.8% SL")
 * - Crops & Target Pests: Uniform "English (मराठी)" format ("Cotton (कापूस)", "Whitefly (पांढरी माशी)")
 */
object AgriBilingualFormatter {

    private val DEVANAGARI_REGEX = Regex("[\\u0900-\\u097F]")
    private val PURE_PHONE_REGEX = Regex("^[+\\d\\s()\\-]{6,}$")
    private val PAREN_WITH_DEVANAGARI_REGEX = Regex("\\(\\s*[^()]*[\\u0900-\\u097F][^()]*\\s*\\)")
    private val DIGIT_REGEX = Regex("\\d")

    private val PRESERVED_LOWERCASE_UNITS = setOf(
        "ml/ltr", "gm/ltr", "kg/acre", "ml/acre", "gm/acre",
        "ppm", "ml", "gm", "kg", "ltr", "km", "cm", "mm", "hr", "hrs"
    )

    private val PRESERVED_CANONICAL_TOKENS = mapOf(
        "ps" to "PS",
        "sl" to "SL",
        "ec" to "EC",
        "wg" to "WG",
        "wp" to "WP",
        "sc" to "SC",
        "sp" to "SP",
        "sg" to "SG",
        "od" to "OD",
        "fs" to "FS",
        "cs" to "CS",
        "se" to "SE",
        "zc" to "ZC",
        "wdg" to "WDG",
        "wsf" to "WSF",
        "pgr" to "PGR",
        "npk" to "NPK",
        "irac" to "IRAC",
        "frac" to "FRAC",
        "hrac" to "HRAC",
        "moa" to "MOA",
        "cppu" to "CPPU",
        "blow" to "BLOW",
        "upl" to "UPL",
        "fmc" to "FMC",
        "basf" to "BASF",
        "iffco" to "IFFCO",
        "vsi" to "VSI",
        "n/a" to "N/A",
        "mrp" to "MRP",
        "inr" to "INR",
        "pin" to "PIN",
        "gps" to "GPS",
        "pdf" to "PDF",
        "com" to "CoM",
        "g9" to "G9",
        "m-45" to "M-45",
        "glo-it" to "Glo-IT",
        "ga" to "GA",
        "ga3" to "GA3"
    )

    fun hasMarathi(text: String): Boolean = DEVANAGARI_REGEX.containsMatchIn(text)

    fun isNaOrBlank(text: String): Boolean {
        val t = text.trim()
        return t.isBlank() || t.equals("N/A", ignoreCase = true) || t == "-"
    }

    /**
     * Enforces "First Letter Capital, Rest Small" (e.g., "Pravin Waghmare") across human/shop/village/product names
     * while safely skipping mobile numbers, emails, Devanagari text, units, ratios, and technical/formulation codes.
     */
    fun toSmartTitleCase(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.equals("N/A", ignoreCase = true)) return "N/A"
        if ("@" in trimmed && " " !in trimmed) return trimmed
        if (PURE_PHONE_REGEX.matches(trimmed)) return trimmed

        val collapsedSpaces = trimmed.replace(Regex("\\s+"), " ")
        return collapsedSpaces.split(" ").joinToString(" ") { word ->
            formatTitleWord(word)
        }
    }

    private fun formatTitleWord(word: String): String {
        if (word.isEmpty()) return ""
        val leading = word.takeWhile { it in "(\"'[{#" }
        val restAndTrailing = word.drop(leading.length)
        val trailing = restAndTrailing.takeLastWhile { it in "),.;:!?\"']}/" }
        val core = restAndTrailing.dropLast(trailing.length)
        if (core.isEmpty()) return word

        if ("@" in core || "://" in core) return word
        if (hasMarathi(core)) return word

        val lowerCore = core.lowercase()
        if (lowerCore in PRESERVED_LOWERCASE_UNITS) return "$leading$lowerCore$trailing"
        PRESERVED_CANONICAL_TOKENS[lowerCore]?.let { canonical ->
            return "$leading$canonical$trailing"
        }
        // Preserve mixed case "Co" for sugarcane codes (e.g. "Co 86032") when uppercase or "co"
        if (lowerCore == "co") return "${leading}Co$trailing"

        // Codes / concentrations / ratios containing digits (e.g., 17.8%, 13:00:45, M-45, N-53, 86032)
        if (DIGIT_REGEX.containsMatchIn(core)) {
            val formattedWithDigits = if (core.none { it.isUpperCase() } && core.any { it.isLetter() }) {
                core.replaceFirstChar { if (it.isLowerCase()) it.titlecaseChar() else it }
            } else {
                core
            }
            return "$leading$formattedWithDigits$trailing"
        }

        // Preserve two-letter uppercase initials or formulation tokens when already uppercase (e.g., "B", "SC", "PS", "IT")
        if (core.length <= 2 && core.all { it.isUpperCase() }) {
            return "$leading$core$trailing"
        }

        // Handle hyphenated/slashed words segment by segment (e.g., "Tas-A-Ganesh", "Cotton/Grapes")
        if ('-' in core || '/' in core) {
            val sb = StringBuilder()
            val seg = StringBuilder()
            fun flushSeg() {
                if (seg.isNotEmpty()) {
                    sb.append(formatSimpleAlphaSegment(seg.toString()))
                    seg.clear()
                }
            }
            for (ch in core) {
                if (ch == '-' || ch == '/') {
                    flushSeg()
                    sb.append(ch)
                } else {
                    seg.append(ch)
                }
            }
            flushSeg()
            return "$leading$sb$trailing"
        }

        return "$leading${formatSimpleAlphaSegment(core)}$trailing"
    }

    private fun formatSimpleAlphaSegment(segment: String): String {
        if (segment.isEmpty()) return ""
        if (hasMarathi(segment)) return segment
        val lower = segment.lowercase()
        if (lower in PRESERVED_LOWERCASE_UNITS) return lower
        PRESERVED_CANONICAL_TOKENS[lower]?.let { return it }
        if (DIGIT_REGEX.containsMatchIn(segment)) return segment
        // Preserve exact 2-letter uppercase tokens (e.g., "IT", "EC", "SL")
        if (segment.length <= 2 && segment.all { it.isUpperCase() }) return segment
        return lower.replaceFirstChar { it.titlecaseChar() }
    }

    /**
     * Cleanly separates a product's English name and Marathi name.
     * Example: ("Infinito (इन्फिनिटो)", "") -> ("Infinito", "इन्फिनिटो")
     */
    fun splitProductBilingualName(rawName: String, rawMarathi: String = ""): Pair<String, String> {
        val cleanRaw = rawName.trim()
        val explicitMr = rawMarathi.trim().takeUnless { isNaOrBlank(it) }.orEmpty()

        val extractedMr = PAREN_WITH_DEVANAGARI_REGEX.findAll(cleanRaw)
            .map { it.value.removePrefix("(").removeSuffix(")").trim() }
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .trim()

        val englishOnly = PAREN_WITH_DEVANAGARI_REGEX.replace(cleanRaw, " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        val finalMr = when {
            explicitMr.isNotBlank() -> explicitMr
            extractedMr.isNotBlank() -> extractedMr
            else -> ""
        }

        val finalEn = when {
            englishOnly.isNotBlank() && !hasMarathi(englishOnly) -> toSmartTitleCase(englishOnly)
            englishOnly.isNotBlank() -> {
                val strippedDev = DEVANAGARI_REGEX.replace(englishOnly, "").replace(Regex("\\s+"), " ").trim()
                if (strippedDev.isNotBlank()) toSmartTitleCase(strippedDev) else cleanRaw
            }
            else -> cleanRaw
        }
        return finalEn to finalMr
    }

    private val cropDictionary: List<Pair<Regex, String>> = listOf(
        Regex("\\bpomegranate\\b|डाळिंब", RegexOption.IGNORE_CASE) to "Pomegranate (डाळिंब)",
        Regex("\\bsugarcane\\b|ऊस", RegexOption.IGNORE_CASE) to "Sugarcane (ऊस)",
        Regex("\\bgrapes?\\b|द्राक्ष", RegexOption.IGNORE_CASE) to "Grapes (द्राक्ष)",
        Regex("\\bcotton\\b|कापूस", RegexOption.IGNORE_CASE) to "Cotton (कापूस)",
        Regex("\\bonion\\b|कांदा", RegexOption.IGNORE_CASE) to "Onion (कांदा)",
        Regex("\\bbanana\\b|केळी", RegexOption.IGNORE_CASE) to "Banana (केळी)",
        Regex("\\bwheat\\b|गहू", RegexOption.IGNORE_CASE) to "Wheat (गहू)",
        Regex("\\b(?:maize|corn)\\b|मका", RegexOption.IGNORE_CASE) to "Maize (मका)",
        Regex("\\bsoy\\s*bean\\b|सोयाबीन", RegexOption.IGNORE_CASE) to "Soybean (सोयाबीन)",
        Regex("\\btomato(?:es)?\\b|टोमॅटो", RegexOption.IGNORE_CASE) to "Tomato (टोमॅटो)",
        Regex("\\b(?:chilli|chili|chillies|hot pepper)\\b|मिरची", RegexOption.IGNORE_CASE) to "Chilli (मिरची)",
        Regex("\\b(?:brinjal|eggplant|aubergine)\\b|वांगी", RegexOption.IGNORE_CASE) to "Brinjal (वांगी)",
        Regex("\\b(?:okra|bhindi|lady\\s*finger)\\b|भेंडी", RegexOption.IGNORE_CASE) to "Okra (भेंडी)",
        Regex("\\bpotato(?:es)?\\b|बटाटा", RegexOption.IGNORE_CASE) to "Potato (बटाटा)",
        Regex("\\b(?:groundnut|peanut)\\b|भुईमूग", RegexOption.IGNORE_CASE) to "Groundnut (भुईमूग)",
        Regex("\\b(?:pigeon\\s*pea|red\\s*gram|tur|arhar)\\b|\\bतूर\\b", RegexOption.IGNORE_CASE) to "Red Gram (तूर)",
        Regex("\\b(?:chickpea|bengal\\s*gram|gram|chana)\\b|हरभरा|चणा", RegexOption.IGNORE_CASE) to "Chickpea (हरभरा)",
        Regex("\\b(?:green\\s*gram|moong)\\b|\\bमूग\\b", RegexOption.IGNORE_CASE) to "Green Gram (मूग)",
        Regex("\\b(?:black\\s*gram|urad)\\b|उडीद", RegexOption.IGNORE_CASE) to "Black Gram (उडीद)",
        Regex("\\b(?:paddy|rice)\\b|भात|धान", RegexOption.IGNORE_CASE) to "Paddy (भात)",
        Regex("\\b(?:sorghum|jowar)\\b|ज्वारी", RegexOption.IGNORE_CASE) to "Sorghum (ज्वारी)",
        Regex("\\b(?:pearl\\s*millet|bajra)\\b|बाजरी", RegexOption.IGNORE_CASE) to "Bajra (बाजरी)",
        Regex("\\bturmeric\\b|हळद", RegexOption.IGNORE_CASE) to "Turmeric (हळद)",
        Regex("\\bginger\\b|आले", RegexOption.IGNORE_CASE) to "Ginger (आले)",
        Regex("\\bwatermelon\\b|कलिंगड", RegexOption.IGNORE_CASE) to "Watermelon (कलिंगड)",
        Regex("\\bmuskmelon\\b|खरबूज", RegexOption.IGNORE_CASE) to "Muskmelon (खरबूज)",
        Regex("\\bpapaya\\b|पपई", RegexOption.IGNORE_CASE) to "Papaya (पपई)",
        Regex("\\bmango\\b|आंबा", RegexOption.IGNORE_CASE) to "Mango (आंबा)",
        Regex("\\b(?:mosambi|sweet\\s*orange)\\b|मोसंबी", RegexOption.IGNORE_CASE) to "Mosambi (मोसंबी)",
        Regex("\\b(?:citrus|orange|mandarin)\\b|संत्रा|लिंबूवर्गीय", RegexOption.IGNORE_CASE) to "Citrus (संत्रा)",
        Regex("\\b(?:acid\\s*lime|lime|lemon)\\b|कागदी\\s*लिंबू", RegexOption.IGNORE_CASE) to "Lime (कागदी लिंबू)",
        Regex("\\b(?:capsicum|bell\\s*pepper)\\b|ढोबळी\\s*मिरची", RegexOption.IGNORE_CASE) to "Capsicum (ढोबळी मिरची)",
        Regex("\\bcauliflower\\b|फ्लॉवर", RegexOption.IGNORE_CASE) to "Cauliflower (फ्लॉवर)",
        Regex("\\bcabbage\\b|कोबी", RegexOption.IGNORE_CASE) to "Cabbage (कोबी)",
        Regex("\\bcucumber\\b|काकडी", RegexOption.IGNORE_CASE) to "Cucumber (काकडी)",
        Regex("\\bbottle\\s*gourd\\b|दुधी\\s*भोपळा", RegexOption.IGNORE_CASE) to "Bottle Gourd (दुधी भोपळा)",
        Regex("\\bbitter\\s*gourd\\b|कारले", RegexOption.IGNORE_CASE) to "Bitter Gourd (कारले)",
        Regex("\\bridge\\s*gourd\\b|दोडका", RegexOption.IGNORE_CASE) to "Ridge Gourd (दोडका)",
        Regex("\\bgarlic\\b|लसूण", RegexOption.IGNORE_CASE) to "Garlic (लसूण)",
        Regex("\\bguava\\b|पेरू", RegexOption.IGNORE_CASE) to "Guava (पेरू)",
        Regex("\\bcustard\\s*apple\\b|सीताफळ", RegexOption.IGNORE_CASE) to "Custard Apple (सीताफळ)",
        Regex("\\bstrawberry\\b|स्ट्रॉबेरी", RegexOption.IGNORE_CASE) to "Strawberry (स्ट्रॉबेरी)",
        Regex("\\brose\\b|गुलाब", RegexOption.IGNORE_CASE) to "Rose (गुलाब)",
        Regex("\\bmarigold\\b|झेंडू", RegexOption.IGNORE_CASE) to "Marigold (झेंडू)",
        Regex("\\bsunflower\\b|सूर्यफूल", RegexOption.IGNORE_CASE) to "Sunflower (सूर्यफूल)",
        Regex("\\bmustard\\b|मोहरी", RegexOption.IGNORE_CASE) to "Mustard (मोहरी)",
        Regex("\\bpeas?\\b|वाटाणा", RegexOption.IGNORE_CASE) to "Peas (वाटाणा)",
        Regex("\\bvegetables?\\b|भाजीपाला", RegexOption.IGNORE_CASE) to "Vegetables (भाजीपाला)",
        Regex("\\bpulses?\\b|कडधान्ये", RegexOption.IGNORE_CASE) to "Pulses (कडधान्ये)",
        Regex("\\b(?:fruit\\s*crops?|fruits?)\\b|फळपिके", RegexOption.IGNORE_CASE) to "Fruits (फळपिके)",
        Regex("\\ball\\s*crops?\\b|सर्व\\s*पिके", RegexOption.IGNORE_CASE) to "All Crops (सर्व पिके)"
    )

    private val pestDictionary: List<Pair<Regex, String>> = listOf(
        Regex("\\bpink\\s*bollworm\\b|शेंदरी\\s*बोंड\\s*अळी", RegexOption.IGNORE_CASE) to "Pink Bollworm (शेंदरी बोंड अळी)",
        Regex("\\bspotted\\s*bollworm\\b|ठिपक्यांची\\s*बोंड\\s*अळी", RegexOption.IGNORE_CASE) to "Spotted Bollworm (ठिपक्यांची बोंड अळी)",
        Regex("\\b(?:american\\s*bollworm|helicoverpa)\\b", RegexOption.IGNORE_CASE) to "American Bollworm (बोंड अळी)",
        Regex("\\b(?:fruit\\s*and\\s*shoot\\s*borer|shoot\\s*and\\s*fruit\\s*borer)\\b|शेंडा\\s*व\\s*फळ", RegexOption.IGNORE_CASE) to "Shoot & Fruit Borer (शेंडा व फळ अळी)",
        Regex("\\bfruit\\s*borer\\b|फळ\\s*अळी", RegexOption.IGNORE_CASE) to "Fruit Borer (फळ अळी)",
        Regex("\\bpod\\s*borer\\b|घाटे\\s*अळी", RegexOption.IGNORE_CASE) to "Pod Borer (घाटे अळी)",
        Regex("\\bstem\\s*borer\\b|खोड\\s*किडा", RegexOption.IGNORE_CASE) to "Stem Borer (खोड किडा)",
        Regex("\\bshoot\\s*borer\\b|शेंडा\\s*अळी", RegexOption.IGNORE_CASE) to "Shoot Borer (शेंडा अळी)",
        Regex("\\bbollworm\\b|बोंड\\s*अळी", RegexOption.IGNORE_CASE) to "Bollworm (बोंड अळी)",
        Regex("\\bborer\\b|पोखरणाऱ्या\\s*अळी", RegexOption.IGNORE_CASE) to "Borer (पोखरणाऱ्या अळी)",
        Regex("\\bfall\\s*armyworm|army\\s*worm\\b|लष्करी\\s*अळी", RegexOption.IGNORE_CASE) to "Fall Armyworm (लष्करी अळी)",
        Regex("\\b(?:diamondback\\s*moth|diamond\\s*back\\s*moth|dbm)\\b|चौकोनी\\s*ठिपक्याचा\\s*पतंग", RegexOption.IGNORE_CASE) to "Diamondback Moth (चौकोनी ठिपक्याचा पतंग)",
        Regex("\\b(?:tobacco\\s*caterpillar|spodoptera|leaf\\s*eating\\s*caterpillar|caterpillar|larvae)\\b|\\bअळी\\b", RegexOption.IGNORE_CASE) to "Caterpillar (अळी)",
        Regex("\\bthrips\\b|फुलकिडे", RegexOption.IGNORE_CASE) to "Thrips (फुलकिडे)",
        Regex("\\baphids?\\b|मावा", RegexOption.IGNORE_CASE) to "Aphids (मावा)",
        Regex("\\bwhite\\s*fl(?:y|ies)\\b|पांढरी\\s*माशी", RegexOption.IGNORE_CASE) to "Whitefly (पांढरी माशी)",
        Regex("\\b(?:jassids?|leaf\\s*hoppers?)\\b|तुडतुडे", RegexOption.IGNORE_CASE) to "Jassids (तुडतुडे)",
        Regex("\\bsucking\\s*(?:pests?|insects?)\\b|रस\\s*शोषक\\s*किडी", RegexOption.IGNORE_CASE) to "Sucking Pests (रस शोषक किडी)",
        Regex("\\bmealy\\s*bugs?\\b|पिठ्या\\s*ढेकूण", RegexOption.IGNORE_CASE) to "Mealybug (पिठ्या ढेकूण)",
        Regex("\\b(?:red\\s*spider\\s*mites?|mites?)\\b|कोळी", RegexOption.IGNORE_CASE) to "Mites (कोळी)",
        Regex("\\bscale\\s*insects?|scales\\b|खवले\\s*कीड", RegexOption.IGNORE_CASE) to "Scale Insects (खवले कीड)",
        Regex("\\bleaf\\s*miner\\b|नागअळी", RegexOption.IGNORE_CASE) to "Leaf Miner (नागअळी)",
        Regex("\\btermites?\\b|वाळवी", RegexOption.IGNORE_CASE) to "Termites (वाळवी)",
        Regex("\\b(?:white\\s*grub|root\\s*grub)\\b|हुमणी", RegexOption.IGNORE_CASE) to "White Grub (हुमणी अळी)",
        Regex("\\bnematodes?\\b|सूत्रकृमी", RegexOption.IGNORE_CASE) to "Nematodes (सूत्रकृमी)",
        Regex("\\bdowny\\s*mildew\\b|केवडा", RegexOption.IGNORE_CASE) to "Downy Mildew (केवडा)",
        Regex("\\bpowdery\\s*mildew\\b|भुरी", RegexOption.IGNORE_CASE) to "Powdery Mildew (भुरी)",
        Regex("\\bearly\\s*blight\\b|लवकर\\s*येणारा\\s*करपा", RegexOption.IGNORE_CASE) to "Early Blight (लवकर येणारा करपा)",
        Regex("\\blate\\s*blight\\b|उशिरा\\s*येणारा\\s*करपा", RegexOption.IGNORE_CASE) to "Late Blight (उशिरा येणारा करपा)",
        Regex("\\bbacterial\\s*(?:leaf\\s*)?blight\\b|जिवाणूजन्य\\s*करपा", RegexOption.IGNORE_CASE) to "Bacterial Blight (तेल्या करपा)",
        Regex("\\b(?:oily\\s*spot|telya)\\b|तेल्या\\s*रोग", RegexOption.IGNORE_CASE) to "Oily Spot (तेल्या रोग)",
        Regex("\\bpurple\\s*blotch\\b|जांभळा\\s*करपा", RegexOption.IGNORE_CASE) to "Purple Blotch (जांभळा करपा)",
        Regex("\\bsigatoka\\b|सिगाटोका", RegexOption.IGNORE_CASE) to "Sigatoka (सिगाटोका करपा)",
        Regex("\\banthracnose\\b|अँथ्रॅक्नोज", RegexOption.IGNORE_CASE) to "Anthracnose (अँथ्रॅक्नोज करपा)",
        Regex("\\bblight\\b|करपा", RegexOption.IGNORE_CASE) to "Blight (करपा)",
        Regex("\\b(?:fusarium\\s*wilt|wilt)\\b|मर\\s*रोग", RegexOption.IGNORE_CASE) to "Wilt (मर रोग)",
        Regex("\\b(?:root\\s*rot|stem\\s*rot|collar\\s*rot|fruit\\s*rot|rot)\\b|कुजवा\\s*रोग", RegexOption.IGNORE_CASE) to "Rot (कुजवा रोग)",
        Regex("\\bdamping\\s*off\\b|रोप\\s*कोलमडणे", RegexOption.IGNORE_CASE) to "Damping Off (रोप कोलमडणे)",
        Regex("\\b(?:leaf\\s*spot|tikka)\\b|पानावरील\\s*ठिपके", RegexOption.IGNORE_CASE) to "Leaf Spot (पानावरील ठिपके)",
        Regex("\\brust\\b|तांबेरा", RegexOption.IGNORE_CASE) to "Rust (तांबेरा)",
        Regex("\\bsmut\\b|काणी\\s*रोग", RegexOption.IGNORE_CASE) to "Smut (काणी रोग)",
        Regex("\\bcanker\\b|देवी\\s*रोग", RegexOption.IGNORE_CASE) to "Canker (देवी रोग)",
        Regex("\\bbroad\\s*leaf\\s*weeds?\\b|रुंद\\s*पानांचे\\s*तण", RegexOption.IGNORE_CASE) to "Broadleaf Weeds (रुंद पानांचे तण)",
        Regex("\\bgrassy\\s*weeds?\\b|गवतवर्गीय\\s*तण", RegexOption.IGNORE_CASE) to "Grassy Weeds (गवतवर्गीय तण)",
        Regex("\\bsedges?\\b|लव्हाळा", RegexOption.IGNORE_CASE) to "Sedges (लव्हाळा तण)",
        Regex("\\bweeds?\\b|तण\\s*नियंत्रण", RegexOption.IGNORE_CASE) to "Weeds (तण नियंत्रण)",
        Regex("\\b(?:flower\\s*drop|fruit\\s*drop)\\b|फुलगळ", RegexOption.IGNORE_CASE) to "Flower/Fruit Drop (फुलगळ व फळगळ)",
        Regex("\\bvegetative\\s*growth\\b|शाखीय\\s*वाढ", RegexOption.IGNORE_CASE) to "Vegetative Growth (शाखीय वाढ)",
        Regex("\\bflowering\\b|फुले\\s*व\\s*फळधारणा", RegexOption.IGNORE_CASE) to "Flowering (फुले व फळधारणा)",
        Regex("\\bchlorosis\\b|पिवळेपणा", RegexOption.IGNORE_CASE) to "Chlorosis (पिवळेपणा)"
    )

    fun formatCategory(raw: String): String {
        val t = raw.trim()
        if (isNaOrBlank(t)) return if (t.equals("N/A", true)) "N/A" else ""
        return when {
            t.equals("All", true) || t.equals("सर्व", true) || (t.contains("All", true) && t.contains("सर्व")) -> "All (सर्व)"
            t.contains("Insecticide", true) || t.contains("कीटकनाशक") -> "Insecticide (कीटकनाशक)"
            t.contains("Fungicide", true) || t.contains("बुरशीनाशक") -> "Fungicide (बुरशीनाशक)"
            t.contains("Herbicide", true) || t.contains("तणनाशक") -> "Herbicide (तणनाशक)"
            t.contains("PGR", true) || t.contains("Bio-Stimulant", true) || t.contains("संजीवके") || t.contains("टॉनिक") -> "PGR / Bio-Stimulant (संजीवके / टॉनिक)"
            t.contains("Micronutrient", true) || t.contains("सूक्ष्म अन्नद्रव्ये") -> "Micronutrients (सूक्ष्म अन्नद्रव्ये)"
            t.contains("Fertilizer", true) || t.contains("WSF", true) || t.contains("खते") -> "Fertilizer / WSF (खते / विद्राव्य खते)"
            t.contains("Bio-Pesticide", true) || t.contains("Organic", true) || t.contains("जैविक") || t.contains("निम") -> "Bio-Pesticide / Organic (जैविक औषधे / निम)"
            t.contains("Adjuvant", true) || t.contains("Sticker", true) || t.contains("स्प्रेडर") || t.contains("स्टीकर") -> "Adjuvant / Sticker (स्प्रेडर / स्टीकर)"
            t.contains("Seeds", true) || t.contains("बियाणे") -> "Seeds (बियाणे)"
            t.contains("Other", true) || t.contains("इतर") -> "Other (इतर)"
            else -> toSmartTitleCase(t)
        }
    }

    fun categoryMatchesFilter(productCategory: String, selectedFilter: String): Boolean {
        val normFilter = formatCategory(selectedFilter)
        if (normFilter.isBlank() || normFilter == "All (सर्व)") return true
        val normProd = formatCategory(productCategory)
        if (normProd == normFilter) return true
        val enFilter = normFilter.substringBefore("(").trim()
        val mrFilter = normFilter.substringAfter("(", "").substringBefore(")").trim()
        return (enFilter.isNotBlank() && productCategory.contains(enFilter, ignoreCase = true)) ||
            (mrFilter.isNotBlank() && productCategory.contains(mrFilter))
    }

    private fun normalizeBilingualToken(
        token: String,
        dictionary: List<Pair<Regex, String>>
    ): String {
        val t = token.trim()
        if (t.isEmpty()) return ""
        dictionary.firstOrNull { (regex, _) -> regex.containsMatchIn(t) }?.let { return it.second }

        // If already formatted as "English (मराठी)", keep structure cleanly with smart Title Case on English
        if ('(' in t && ')' in t && hasMarathi(t)) {
            val en = t.substringBefore("(").trim()
            val mr = t.substringAfter("(").substringBeforeLast(")").trim()
            if (en.isNotBlank() && mr.isNotBlank()) {
                return "${toSmartTitleCase(en)} ($mr)"
            }
        }

        // Convert legacy unparenthesized "English मराठी..." tokens into "English (मराठी)"
        if (hasMarathi(t)) {
            val words = t.split(Regex("\\s+")).filter { it.isNotBlank() }
            val enWords = words.takeWhile { !hasMarathi(it) }
            val mrWords = words.drop(enWords.size)
            return if (enWords.isNotEmpty() && mrWords.isNotEmpty()) {
                "${toSmartTitleCase(enWords.joinToString(" "))} (${mrWords.joinToString(" ")})"
            } else {
                t
            }
        }

        return toSmartTitleCase(t)
    }

    fun formatCrops(raw: String): String {
        val cleaned = raw.trim()
        if (isNaOrBlank(cleaned)) return if (cleaned.equals("N/A", true)) "N/A" else ""
        val tokens = splitTopLevelTokens(cleaned)
        if (tokens.isEmpty()) return cleaned
        return tokens.map { normalizeBilingualToken(it, cropDictionary) }
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
    }

    fun formatTargetPests(raw: String): String {
        val cleaned = raw.trim()
        if (isNaOrBlank(cleaned)) return if (cleaned.equals("N/A", true)) "N/A" else ""
        val tokens = splitTopLevelTokens(cleaned)
        if (tokens.isEmpty()) return cleaned
        return tokens.map { normalizeBilingualToken(it, pestDictionary) }
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
    }

    /**
     * Product Composition must strictly be in English only (strips any legacy Marathi Devanagari annotations).
     */
    fun formatComposition(raw: String): String {
        val cleaned = raw.trim()
        if (isNaOrBlank(cleaned)) return if (cleaned.equals("N/A", true)) "N/A" else ""
        val withoutMarathiParens = PAREN_WITH_DEVANAGARI_REGEX.replace(cleaned, " ")
        val englishOnly = DEVANAGARI_REGEX.replace(withoutMarathiParens, " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trimEnd(',', ';', '+', '-')
            .trim()
        return if (englishOnly.isNotBlank()) englishOnly else cleaned
    }

    fun formatProductMeta(meta: ProductMeta): ProductMeta {
        val (cleanEn, cleanMr) = splitProductBilingualName(meta.productName, meta.productNameMarathi)
        return meta.copy(
            productName = cleanEn.ifBlank { meta.productName },
            productNameMarathi = cleanMr,
            company = toSmartTitleCase(meta.company),
            category = formatCategory(meta.category),
            composition = formatComposition(meta.composition),
            recommendedCrops = formatCrops(meta.recommendedCrops),
            targetPest = formatTargetPests(meta.targetPest)
        )
    }

    private fun splitTopLevelTokens(raw: String): List<String> {
        val result = mutableListOf<String>()
        val buf = StringBuilder()
        var depth = 0
        for (ch in raw) {
            when (ch) {
                '(' -> {
                    depth++
                    buf.append(ch)
                }
                ')' -> {
                    if (depth > 0) depth--
                    buf.append(ch)
                }
                ',', '|', '•', '\n', ';' -> {
                    if (depth == 0) {
                        val item = buf.toString().trim()
                        if (item.isNotBlank()) result += item
                        buf.clear()
                    } else {
                        buf.append(ch)
                    }
                }
                else -> buf.append(ch)
            }
        }
        val tail = buf.toString().trim()
        if (tail.isNotBlank()) result += tail
        return result
    }
}
