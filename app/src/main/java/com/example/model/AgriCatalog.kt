package com.example.model

data class AgroProductCatalogItem(
    val name: String,
    val company: String,
    val moa: String,
    val category: String,
    val defaultDose: String,
    val defaultUnit: String,
    val nameMarathi: String = ""
)

data class DealerPreset(
    val shopName: String,
    val ownerName: String,
    val phone: String,
    val location: String
)

object AgriCatalog {
    val maharashtraDistricts = listOf(
        "Ahmednagar", "Akola", "Amravati", "Beed", "Bhandara", "Buldhana",
        "Chandrapur", "Chhatrapati Sambhajinagar (Aurangabad)", "Dhule", "Gadchiroli",
        "Gondia", "Hingoli", "Jalgaon", "Jalna", "Kolhapur", "Latur",
        "Mumbai City", "Mumbai Suburban", "Nagpur", "Nanded", "Nandurbar",
        "Nashik", "Osmanabad (Dharashiv)", "Palghar", "Parbhani", "Pune",
        "Raigad", "Ratnagiri", "Sangli", "Satara", "Sindhudurg", "Solapur",
        "Thane", "Wardha", "Washim", "Yavatmal"
    )

    private val talukasByDistrict = mapOf(
        "Ahmednagar" to listOf(
            "Akole", "Jamkhed", "Karjat", "Kopargaon", "Nagar", "Nevasa",
            "Parner", "Pathardi", "Rahata", "Rahuri", "Sangamner", "Shevgaon", "Shrigonda", "Shrirampur"
        ),
        "Chhatrapati Sambhajinagar (Aurangabad)" to listOf(
            "Aurangabad", "Gangapur", "Kannad", "Khuldabad", "Paithan", "Phulambri",
            "Sillod", "Soegaon", "Vaijapur"
        ),
        "Beed" to listOf(
            "Ambejogai", "Ashti", "Beed", "Dharur", "Georai", "Kaij", "Majalgaon",
            "Parli", "Patoda", "Shirur Kasar", "Wadwani"
        ),
        "Jalgaon" to listOf(
            "Amalner", "Bhadgaon", "Bhusawal", "Bodwad", "Chalisgaon", "Chopda", "Dharangaon",
            "Erandol", "Jalgaon", "Jamner", "Muktainagar", "Pachora", "Parola", "Raver", "Yawal"
        ),
        "Kolhapur" to listOf(
            "Ajra", "Bhudargad", "Chandgad", "Gadhinglaj", "Gaganbawada",
            "Hatkanangle", "Kagal", "Karveer", "Panhala", "Radhanagari", "Shahuwadi", "Shirol"
        ),
        "Latur" to listOf(
            "Ahmadpur", "Ausa", "Chakur", "Deoni", "Jalkot", "Latur", "Nilanga", "Renapur", "Shirur Anantpal", "Udgir"
        ),
        "Nashik" to listOf(
            "Baglan", "Chandwad", "Deola", "Dindori", "Igatpuri", "Kalwan",
            "Malegaon", "Nandgaon", "Nashik", "Niphad", "Peint", "Sinnar", "Surgana", "Trimbakeshwar", "Yeola"
        ),
        "Osmanabad (Dharashiv)" to listOf(
            "Bhum", "Kalamb", "Lohara", "Osmanabad", "Paranda", "Tuljapur", "Umarga", "Washi"
        ),
        "Pune" to listOf(
            "Ambegaon", "Baramati", "Bhor", "Daund", "Haveli", "Indapur",
            "Junnar", "Khed", "Maval", "Mulshi", "Pune City", "Purandhar", "Shirur", "Velhe"
        ),
        "Sangli" to listOf(
            "Atpadi", "Jat", "Kadegaon", "Kavathemahankal", "Khanapur (Vita)",
            "Miraj", "Palus", "Shirala", "Tasgaon", "Walwa"
        ),
        "Satara" to listOf(
            "Jaoli", "Karad", "Khandala", "Khatav", "Koregaon", "Mahabaleshwar",
            "Man", "Patan", "Phaltan", "Satara", "Wai"
        ),
        "Solapur" to listOf(
            "Akkalkot", "Barshi", "Karmala", "Madha", "Malshiras", "Mangalvedhe",
            "Mohol", "Pandharpur", "Sangole", "Solapur North", "Solapur South"
        )
    )

    private val villagesByTaluka = mapOf(
        "Miraj" to listOf(
            "Ankali", "Arag", "Bamani", "Bamnoli", "Bedag", "Belanki", "Bhose",
            "Bisur", "Bolwad", "Chabukswarwadi", "Dhavali", "Dongarwadi", "Dudhgav",
            "Karoli (M)", "Kavlapur", "Khanderajuri", "Malgaon", "Manerajuri",
            "Mhaishal", "Miraj", "Narwad", "Salgare", "Soni", "Takali"
        ),
        "Tasgaon" to listOf(
            "Anjani", "Bastawade", "Borgaon", "Chincholi", "Dongarsoni", "Kavathe Ekand",
            "Kumathe", "Manjarde", "Nagaon", "Nimani", "Padali", "Savalaj",
            "Shirgaon", "Tasgaon", "Visapur", "Waifale", "Yelavi"
        ),
        "Kadegaon" to listOf(
            "Ambegaon", "Chikhali", "Devrashtre", "Hingangaon", "Kadegaon",
            "Kadepur", "Shelakbav", "Shivani", "Sonsal", "Tadsar", "Vangi"
        ),
        "Khanapur (Vita)" to listOf(
            "Bhalavani", "Chikhalhol", "Ghanwad", "Karve", "Lengare", "Mahuli",
            "Nagewadi", "Pare", "Revangaon", "Vita"
        ),
        "Palus" to listOf(
            "Andhali", "Ankalkhop", "Audumbar", "Bramhanal", "Burli", "Dudhani",
            "Ghogaon", "Kirloskarwadi", "Kundal", "Palus", "Ramanandnagar", "Tupari"
        ),
        "Walwa" to listOf(
            "Ashta", "Bagani", "Bavchi", "Borgaon", "Islampur", "Kasegaon",
            "Nerle", "Peth", "Rethare Harnaksha", "Takari", "Walwa"
        )
    )

    fun talukasForDistrict(district: String): List<String> =
        talukasByDistrict[district].orEmpty()

    fun villagesForTaluka(taluka: String): List<String> =
        villagesByTaluka[taluka].orEmpty()

    val consultantRoles = listOf(
        "Agronomist",
        "Horticulture Expert",
        "Crop Advisor",
        "Field Officer",
        "Soil & Water Specialist",
        "Plant Pathologist"
    )

    private val districtAliases = mapOf(
        "aurangabad" to "Chhatrapati Sambhajinagar (Aurangabad)",
        "sambhajinagar" to "Chhatrapati Sambhajinagar (Aurangabad)",
        "chhatrapati sambhajinagar" to "Chhatrapati Sambhajinagar (Aurangabad)",
        "osmanabad" to "Osmanabad (Dharashiv)",
        "dharashiv" to "Osmanabad (Dharashiv)",
        "ahmadnagar" to "Ahmednagar",
        "ahilyanagar" to "Ahmednagar",
        "raigarh" to "Raigad",
        "buldana" to "Buldhana",
        "gondiya" to "Gondia",
        "mumbai suburban" to "Mumbai Suburban",
        "mumbai city" to "Mumbai City",
        "pandharpur" to "Solapur",
        "baramati" to "Pune",
        "islampur" to "Sangli",
        "miraj" to "Sangli",
        "tasgaon" to "Sangli",
        "karad" to "Satara"
    )

    fun findDistrictInText(raw: String): String? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        if (cleaned.contains("division", ignoreCase = true)) return null
        val lower = cleaned.lowercase()
        districtAliases.entries.firstOrNull { (alias, _) ->
            Regex("\\b${Regex.escape(alias)}\\b").containsMatchIn(lower)
        }?.let { return it.value }
        return maharashtraDistricts.firstOrNull { dist ->
            val shortName = dist.substringBefore("(").trim().lowercase()
            Regex("\\b${Regex.escape(shortName)}\\b").containsMatchIn(lower)
        }
    }

    fun findTalukaInText(district: String, raw: String): String? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        val lower = cleaned.lowercase()
        val candidates = if (district.isNotBlank()) talukasForDistrict(district)
        else talukasByDistrict.values.flatten()
        return candidates.firstOrNull { tal ->
            val tShort = tal.substringBefore("(").trim().lowercase()
            Regex("\\b${Regex.escape(tShort)}\\b").containsMatchIn(lower)
        }
    }

    fun districtForTaluka(rawTaluka: String): String? {
        val lower = rawTaluka.trim().lowercase()
        if (lower.isEmpty()) return null
        talukasByDistrict.forEach { (dist, talukas) ->
            if (talukas.any { tal ->
                    val tShort = tal.substringBefore("(").trim().lowercase()
                    tal.lowercase() == lower || Regex("\\b${Regex.escape(tShort)}\\b").containsMatchIn(lower)
                }
            ) {
                return dist
            }
        }
        return when {
            Regex("\\b(islampur|ashta|vita|kupwad|sangli)\\b").containsMatchIn(lower) -> "Sangli"
            Regex("\\b(ichalkaranji|jaysingpur)\\b").containsMatchIn(lower) -> "Kolhapur"
            else -> null
        }
    }

    val crops = listOf(
        "Grapes (द्राक्ष)",
        "Sugarcane (ऊस)",
        "Wheat (गहू)",
        "Maize (मका)",
        "Onion (कांदा)",
        "Pomegranate (डाळिंब)",
        "Banana (केळी)",
        "Cotton (कापूस)",
        "Soybean (सोयाबीन)",
        "Tomato (टोमॅटो)",
        "Bajra (बाजरी)",
        "Sorghum (ज्वारी)",
        "Rice (भात)"
    )

    fun stripEmoji(cropLabel: String): String =
        cropLabel.dropWhile { !it.isLetterOrDigit() }.trim()

    fun compactCropLabel(cropLabel: String): String {
        val clean = stripEmoji(cropLabel)
        val found = crops.firstOrNull { item ->
            val en = item.substringBefore("(").trim()
            clean.contains(en, ignoreCase = true)
        }
        if (found != null) return found
        return if (clean.contains("-")) {
            val en = clean.substringBefore("-").trim()
            val mr = clean.substringAfterLast("-").trim()
            if (mr.isNotBlank() && mr != en) "$en ($mr)" else en
        } else {
            clean
        }
    }

    fun varietiesForCrop(cropLabel: String): List<String> {
        val clean = stripEmoji(cropLabel)
        return when {
            clean.contains("Grapes", ignoreCase = true) -> listOf(
                "Thompson Seedless (थॉमसन सीडलेस)",
                "Sonaka (सोनाका)",
                "Sharad Seedless (शरद सीडलेस)",
                "Manik Chaman (माणिक चमन)",
                "Tas-A-Ganesh (तास-ए-गणेश)",
                "Crimson (क्रिमसन)",
                "Super Sonaka (सुपर सोनाका)",
                "Jumbo (जंबो)",
                "Anushka (अनुष्का)"
            )
            clean.contains("Pomegranate", ignoreCase = true) -> listOf(
                "Bhagwa (भगवा)",
                "Mridula (मृदुला)",
                "Ganesh (गणेश)",
                "Arakta (अर्कता)",
                "Super Bhagwa (सुपर भगवा)"
            )
            clean.contains("Sugarcane", ignoreCase = true) -> listOf(
                "Co 86032", "CoM 0265", "Phule 10001", "VSI 8005", "Co 92005"
            )
            clean.contains("Onion", ignoreCase = true) -> listOf(
                "Bhima Shakti (भीमा शक्ती)",
                "Bhima Kiran (भीमा किरण)",
                "Phule Samarth (फुले समर्थ)",
                "Pune Fursungi (पुणे फुरसुंगी)",
                "N-53 (एन-५३)"
            )
            clean.contains("Tomato", ignoreCase = true) -> listOf(
                "Abhinav (अभिनव)",
                "Saho (सहो)",
                "Arka Rakshak (अर्का रक्षक)",
                "Syngenta 6242 (सिजेंटा ६२४२)",
                "Namdhari (नाम्धारी)"
            )
            clean.contains("Banana", ignoreCase = true) -> listOf(
                "G9 (जी-९)",
                "Shrimanti (श्रीमंती)",
                "Basrai (बसरई)",
                "Yelakki (येलक्की)"
            )
            else -> listOf(
                "Local Variety (लोकल वाण)",
                "Improved Variety (सुधारित वाण)",
                "Hybrid Variety (हायब्रिड वाण)"
            )
        }
    }

    fun seasonsForCrop(cropLabel: String): List<String> {
        val clean = stripEmoji(cropLabel)
        return when {
            clean.contains("Grapes", ignoreCase = true) -> listOf(
                "October / Fruit Pruning (ऑक्टोबर / फळ छाटणी)",
                "April / Foundation Pruning (एप्रिल / खरड छाटणी)"
            )
            clean.contains("Pomegranate", ignoreCase = true) -> listOf(
                "Mrig Bahar - Jun-Jul (मृग बहार)",
                "Hasta Bahar - Sep-Oct (हस्त बहार)",
                "Ambe Bahar - Jan-Feb (आंबे बहार)"
            )
            clean.contains("Sugarcane", ignoreCase = true) -> listOf(
                "Adsali - Jul-Aug (आडसाली)",
                "Pre-Seasonal - Oct-Nov (पूर्व हंगामी)",
                "Suru - Jan-Feb (सुरू)",
                "Ratoon (खोडवा)"
            )
            else -> listOf(
                "Kharif - Jun-Oct (खरीप)",
                "Rabi - Nov-Mar (रब्बी)",
                "Summer - Apr-May (उन्हाळी)"
            )
        }
    }

    val scheduleMethods = listOf(
        "Spray (फवारणी)",
        "Drip (ड्रीप)",
        "Fertilizer (खत)",
        "Drenching (आळवणी / ड्रिंचिंग)",
        "Gap Day (गॅप)",
        "Mix Dose",
        "Manual / Other"
    )

    fun formatScheduleMethodEnglishFirst(rawMethod: String): String {
        val clean = rawMethod.trim()
        return when {
            clean.isBlank() -> "Spray (फवारणी)"
            clean.contains("Spray", true) || clean.contains("फवारणी", true) -> "Spray (फवारणी)"
            clean.contains("Drip", true) || clean.contains("ड्रीप", true) -> "Drip (ड्रीप)"
            clean.contains("Fertilizer", true) || clean.contains("खत", true) || clean.contains("Basal", true) -> "Fertilizer (खत)"
            clean.contains("Drench", true) || clean.contains("ड्रिंचिंग", true) || clean.contains("आळवणी", true) -> "Drenching (आळवणी / ड्रिंचिंग)"
            clean.contains("Gap", true) || clean.contains("गॅप", true) || clean.contains("विश्रांती", true) -> "Gap Day (गॅप)"
            clean.contains("Mix", true) -> "Mix Dose"
            clean.contains("Manual", true) || clean.contains("Other", true) || clean.contains("मॅन्युअल", true) -> "Manual / Other"
            else -> clean
        }
    }

    fun shortScheduleMethodEnglish(rawMethod: String): String {
        val clean = rawMethod.trim()
        return when {
            clean.contains("Drip", true) || clean.contains("ड्रीप", true) -> "Drip"
            clean.contains("Spray", true) || clean.contains("फवारणी", true) -> "Spray"
            clean.contains("Fertilizer", true) || clean.contains("खत", true) || clean.contains("Basal", true) -> "Fertilizer"
            clean.contains("Drench", true) || clean.contains("ड्रिंचिंग", true) || clean.contains("आळवणी", true) -> "Drenching"
            clean.contains("Gap", true) || clean.contains("गॅप", true) || clean.contains("विश्रांती", true) -> "Gap"
            clean.contains("Mix", true) -> "Mix"
            else -> clean.substringBefore("(").trim().ifBlank { "Spray" }.take(12)
        }
    }

    val productCategories = listOf(
        "All (सर्व)",
        "Insecticide (कीटकनाशक)",
        "Fungicide (बुरशीनाशक)",
        "Herbicide (तणनाशक)",
        "PGR / Bio-Stimulant (संजीवके / टॉनिक)",
        "Fertilizer / WSF (खते / विद्राव्य खते)",
        "Micronutrients (सूक्ष्म अन्नद्रव्ये)",
        "Bio-Pesticide / Organic (जैविक औषधे / निम)"
    )

    val editorProductCategories = listOf(
        "Insecticide (कीटकनाशक)",
        "Fungicide (बुरशीनाशक)",
        "Herbicide (तणनाशक)",
        "PGR / Bio-Stimulant (संजीवके / टॉनिक)",
        "Fertilizer / WSF (खते / विद्राव्य खते)",
        "Micronutrients (सूक्ष्म अन्नद्रव्ये)",
        "Bio-Pesticide / Organic (जैविक औषधे / निम)",
        "Adjuvant / Sticker (स्प्रेडर / स्टीकर)",
        "Seeds (बियाणे)",
        "Other (इतर)"
    )

    val doseUnits = listOf("ml/ltr", "gm/ltr", "kg/acre", "ml/acre", "gm/acre", "ppm")

    val products = listOf(
        AgroProductCatalogItem("Infinito", "Bayer CropScience Limited", "Systemic + Translaminar", "Fungicide (बुरशीनाशक)", "2.5 - 3", "ml/ltr", "इन्फिनिटो"),
        AgroProductCatalogItem("Calcium Nitrate", "Mahafeed Speciality Fertilizers India Pvt. Ltd.", "Water Soluble Fertilizer", "Fertilizer / WSF (खते / विद्राव्य खते)", "5", "gm/ltr", "कॅल्शियम नायट्रेट"),
        AgroProductCatalogItem("Mahafeed 13:00:45", "Mahafeed Speciality Fertilizers India Pvt. Ltd.", "Water Soluble NPK", "Fertilizer / WSF (खते / विद्राव्य खते)", "5", "kg/acre", "महाफीड १३:००:४५"),
        AgroProductCatalogItem("M-45", "Indofil Industries Limited", "Contact", "Fungicide (बुरशीनाशक)", "2", "gm/ltr", "एम-४५"),
        AgroProductCatalogItem("Acrobat", "BASF India Limited", "Systemic", "Fungicide (बुरशीनाशक)", "200", "gm/acre", "ॲक्रोबॅट"),
        AgroProductCatalogItem("Score", "Syngenta India Limited", "Systemic", "Fungicide (बुरशीनाशक)", "0.5", "ml/ltr", "स्कोअर"),
        AgroProductCatalogItem("Confidor Super", "Bayer CropScience Limited", "Systemic", "Insecticide (कीटकनाशक)", "0.3", "ml/ltr", "कॉन्फिडोर सुपर"),
        AgroProductCatalogItem("Antracol", "Bayer CropScience Limited", "Contact", "Fungicide (बुरशीनाशक)", "2.5", "gm/ltr", "ॲन्ट्राकॉल"),
        AgroProductCatalogItem("Coragen", "FMC India Private Limited", "Systemic", "Insecticide (कीटकनाशक)", "0.4", "ml/ltr", "कोराजन"),
        AgroProductCatalogItem("Airawat 00 : 33 : 65", "Blackworm Agritech Private Limited", "Contact + Systemic", "Fertilizer / WSF (खते / विद्राव्य खते)", "2.5", "kg/acre", "ऐरावत ००:३३:६५"),
        AgroProductCatalogItem("Dormex", "Biostadt India Limited", "Growth Regulator", "PGR / Bio-Stimulant (संजीवके / टॉनिक)", "40", "ml/ltr", "डॉरमेक्स"),
        AgroProductCatalogItem("Curacron", "Syngenta India Limited", "Contact + Stomach", "Insecticide (कीटकनाशक)", "1.25", "ml/ltr", "क्युरॅक्रॉन"),
        AgroProductCatalogItem("Hamia 550", "Gharda Chemicals Limited", "Contact + Systemic", "Insecticide (कीटकनाशक)", "1.25", "ml/ltr", "हमीया ५५०"),
        AgroProductCatalogItem("Ranman", "UPL Limited", "Contact + Systemic", "Fungicide (बुरशीनाशक)", "80", "ml/acre", "रॅनमन"),
        AgroProductCatalogItem("Luna Experience", "Bayer CropScience Limited", "Systemic", "Fungicide (बुरशीनाशक)", "1", "ml/ltr", "लुना एक्सपरियन्स"),
        AgroProductCatalogItem("Vinin", "Phytotron Agrotech Private Limited", "Organic Bio-Stimulant", "PGR / Bio-Stimulant (संजीवके / टॉनिक)", "2", "ml/ltr", "विनिन"),
        AgroProductCatalogItem("Gibberellic Acid", "Standard Plant Growth Regulator", "Growth Regulator", "PGR / Bio-Stimulant (संजीवके / टॉनिक)", "35", "ppm", "जीए"),
        AgroProductCatalogItem("Captaf", "Rallis India Limited (Tata)", "Contact", "Fungicide (बुरशीनाशक)", "0.75", "gm/ltr", "कॅप्टाफ"),
        AgroProductCatalogItem("CPPU - Paraakram", "Aries Agro Limited", "Growth Regulator", "PGR / Bio-Stimulant (संजीवके / टॉनिक)", "0.40", "ml/ltr", "पराक्रम"),
        AgroProductCatalogItem("Solomon", "Bayer CropScience Limited", "Contact + Systemic", "Insecticide (कीटकनाशक)", "0.80", "ml/ltr", "सोलोमन"),
        AgroProductCatalogItem("Curzate", "Corteva Agriscience India Private Limited", "Contact + Translaminar", "Fungicide (बुरशीनाशक)", "2", "gm/ltr", "करझेट"),
        AgroProductCatalogItem("Glo-IT", "Corteva Agriscience India Private Limited", "Micro-Nutrient", "Micronutrients (सूक्ष्म अन्नद्रव्ये)", "0.25", "ml/ltr", "ग्लो-इट"),
        AgroProductCatalogItem("BLOW - B Boron 20%", "Blackworm Agritech Private Limited", "Contact + Systemic", "Micronutrients (सूक्ष्म अन्नद्रव्ये)", "500", "gm/acre", "ब्लो-बी बोरॉन २०%"),
        AgroProductCatalogItem("Polyram", "BASF India Limited", "Contact", "Fungicide (बुरशीनाशक)", "2", "gm/ltr", "पॉलीराम"),
        AgroProductCatalogItem("Imunit", "BASF India Limited", "Contact + Systemic", "PGR / Bio-Stimulant (संजीवके / टॉनिक)", "120", "ml/acre", "इम्युनिट")
    )

    val dealers = listOf(
        DealerPreset(
            shopName = "Shri Ganesh Sheti Seva Kendra Manerajuri",
            ownerName = "Prop. Umesh Todakar",
            phone = "9970758865",
            location = "Manerajuri, Tasgaon"
        ),
        DealerPreset(
            shopName = "Shri Balaji Agro Agency Shirgaon",
            ownerName = "Sambhaji Devkar",
            phone = "9822445511",
            location = "Shirgaon, Kadegaon"
        ),
        DealerPreset(
            shopName = "Shivsai Krushi Seva Kendra Savalaj",
            ownerName = "Sachin Sambhaji Patil",
            phone = "9765332211",
            location = "Savalaj, Tasgaon"
        ),
        DealerPreset(
            shopName = "Revansiddh Agro Vita",
            ownerName = "Shubham Ghadage",
            phone = "9850112233",
            location = "Vita, Khanapur"
        ),
        DealerPreset(
            shopName = "Krishiraj Agro Agency Wangi",
            ownerName = "Kadam Agro Group",
            phone = "9823778899",
            location = "Wangi, Kadegaon"
        )
    )
}
