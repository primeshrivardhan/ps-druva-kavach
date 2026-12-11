package com.example

import com.example.model.AgriBilingualFormatter
import com.example.model.AgriCatalog
import com.example.model.ConsultantMeta
import com.example.model.ConsultingJsonCodec
import com.example.model.ProductMeta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UiAndCatalogRulesTest {

    @Test
    fun `smart title case enforces first letter capital rest small while preserving codes and units`() {
        assertEquals("Pravin Waghmare", AgriBilingualFormatter.toSmartTitleCase("pravin waghmare"))
        assertEquals("Pravin Waghmare", AgriBilingualFormatter.toSmartTitleCase("PRAVIN WAGHMARE"))
        assertEquals("Shri Ganesh Sheti Seva Kendra", AgriBilingualFormatter.toSmartTitleCase("shri ganesh sheti seva kendra"))

        // Preserve codes, concentrations, units, emails, phone numbers, and Devanagari
        assertEquals("M-45", AgriBilingualFormatter.toSmartTitleCase("M-45"))
        assertEquals("Mahafeed 13:00:45", AgriBilingualFormatter.toSmartTitleCase("mahafeed 13:00:45"))
        assertEquals("Airawat 00 : 33 : 65", AgriBilingualFormatter.toSmartTitleCase("airawat 00 : 33 : 65"))
        assertEquals("Co 86032", AgriBilingualFormatter.toSmartTitleCase("co 86032"))
        assertEquals("CoM 0265", AgriBilingualFormatter.toSmartTitleCase("com 0265"))
        assertEquals("CPPU - Paraakram", AgriBilingualFormatter.toSmartTitleCase("cppu - paraakram"))
        assertEquals("BLOW - B Boron 20%", AgriBilingualFormatter.toSmartTitleCase("blow - b boron 20%"))
        assertEquals("Glo-IT", AgriBilingualFormatter.toSmartTitleCase("glo-it"))
        assertEquals("2.5 ml/ltr", AgriBilingualFormatter.toSmartTitleCase("2.5 ML/LTR"))
        assertEquals("35 ppm", AgriBilingualFormatter.toSmartTitleCase("35 PPM"))
        assertEquals("Imidacloprid 17.8% SL", AgriBilingualFormatter.toSmartTitleCase("imidacloprid 17.8% sl"))
        assertEquals("+91 9876543210", AgriBilingualFormatter.toSmartTitleCase("+91 9876543210"))
        assertEquals("farmer@test.com", AgriBilingualFormatter.toSmartTitleCase("farmer@test.com"))
        assertEquals("प्रविण वाघमारे", AgriBilingualFormatter.toSmartTitleCase("प्रविण वाघमारे"))
        assertEquals("N/A", AgriBilingualFormatter.toSmartTitleCase("n/a"))
    }

    @Test
    fun `product name splits cleanly into English and Marathi parts`() {
        val (en1, mr1) = AgriBilingualFormatter.splitProductBilingualName("Infinito (इन्फिनिटो)")
        assertEquals("Infinito", en1)
        assertEquals("इन्फिनिटो", mr1)

        val (en2, mr2) = AgriBilingualFormatter.splitProductBilingualName("coragen", "कोराजन")
        assertEquals("Coragen", en2)
        assertEquals("कोराजन", mr2)

        val (en3, mr3) = AgriBilingualFormatter.splitProductBilingualName("mahafeed 13:00:45 (महाफीड १३:००:४५)")
        assertEquals("Mahafeed 13:00:45", en3)
        assertEquals("महाफीड १३:००:४५", mr3)
    }

    @Test
    fun `composition strips Devanagari Marathi annotations and stays English only`() {
        val comp1 = AgriBilingualFormatter.formatComposition("Imidacloprid 17.8% SL (इमिडाक्लोप्रिड 17.8% एसएल)")
        assertEquals("Imidacloprid 17.8% SL", comp1)
        assertFalse(AgriBilingualFormatter.hasMarathi(comp1))

        val comp2 = AgriBilingualFormatter.formatComposition("Mancozeb 75% WP मॅन्कोझेब")
        assertEquals("Mancozeb 75% WP", comp2)
        assertFalse(AgriBilingualFormatter.hasMarathi(comp2))
    }

    @Test
    fun `categories put English first and match legacy Marathi filters`() {
        assertEquals("Insecticide (कीटकनाशक)", AgriBilingualFormatter.formatCategory("कीटकनाशक (Insecticide)"))
        assertEquals("Fungicide (बुरशीनाशक)", AgriBilingualFormatter.formatCategory("बुरशीनाशक"))
        assertTrue(AgriBilingualFormatter.categoryMatchesFilter("कीटकनाशक", "Insecticide (कीटकनाशक)"))
        assertTrue(AgriBilingualFormatter.categoryMatchesFilter("Insecticide (कीटकनाशक)", "Insecticide (कीटकनाशक)"))
        assertFalse(AgriBilingualFormatter.categoryMatchesFilter("Fungicide (बुरशीनाशक)", "Insecticide (कीटकनाशक)"))
    }

    @Test
    fun `recommended crops and target pests format uniformly as English (Marathi)`() {
        val crops = AgriBilingualFormatter.formatCrops("Cotton कॉटन कापूस, Red Gram तूर, grapes")
        assertEquals("Cotton (कापूस), Red Gram (तूर), Grapes (द्राक्ष)", crops)

        val pests = AgriBilingualFormatter.formatTargetPests("whitefly व्हाइटफ्लाय पांढरी माशी, thrips, downy mildew")
        assertEquals("Whitefly (पांढरी माशी), Thrips (फुलकिडे), Downy Mildew (केवडा)", pests)

        val formattedMeta = AgriBilingualFormatter.formatProductMeta(
            ProductMeta(
                productName = "coragen (कोराजन)",
                company = "fmc india private limited",
                category = "कीटकनाशक (Insecticide)",
                composition = "Chlorantraniliprole 18.5% SC (क्लोरॅनट्रानिलीप्रोल)",
                recommendedCrops = "Cotton कॉटन कापूस, Sugarcane ऊस",
                targetPest = "fruit borer फळ अळी, stem borer"
            )
        )
        assertEquals("Coragen", formattedMeta.productName)
        assertEquals("कोराजन", formattedMeta.productNameMarathi)
        assertEquals("FMC India Private Limited", formattedMeta.company)
        assertEquals("Insecticide (कीटकनाशक)", formattedMeta.category)
        assertEquals("Chlorantraniliprole 18.5% SC", formattedMeta.composition)
        assertEquals("Cotton (कापूस), Sugarcane (ऊस)", formattedMeta.recommendedCrops)
        assertEquals("Fruit Borer (फळ अळी), Stem Borer (खोड किडा)", formattedMeta.targetPest)
    }

    @Test
    fun `grapes pruning options contain only two deduplicated items and compact crop labels work`() {
        assertEquals("Grapes (द्राक्ष)", AgriCatalog.crops.first())
        assertEquals("Grapes (द्राक्ष)", AgriCatalog.compactCropLabel("🍇 Grapes - ग्रेप्स - द्राक्ष"))
        assertEquals("Grapes (द्राक्ष)", AgriCatalog.compactCropLabel("Grapes (द्राक्ष)"))

        val grapeSeasons = AgriCatalog.seasonsForCrop("Grapes (द्राक्ष)")
        assertEquals(2, grapeSeasons.size)
        assertEquals("October / Fruit Pruning (ऑक्टोबर / फळ छाटणी)", grapeSeasons[0])
        assertEquals("April / Foundation Pruning (एप्रिल / खरड छाटणी)", grapeSeasons[1])
    }

    @Test
    fun `consultant codec round trips multi village working locations and handled acres`() {
        val meta = ConsultantMeta(
            fullName = "sachin patil",
            mobile = "9876543210",
            role = "agronomist",
            experienceYears = "8",
            workingLocations = listOf("tasgaon", "manerajuri", "savalaj", "Tasgaon"),
            handledAcres = "125",
            district = "sangli",
            taluka = "tasgaon"
        )
        val json = ConsultingJsonCodec.encodeConsultantMeta(meta)
        val decoded = ConsultingJsonCodec.decodeConsultantMeta(
            raw = json,
            fallbackName = "sachin patil",
            fallbackSub = "agronomist",
            fallbackLoc = ""
        )

        assertEquals("Sachin Patil", decoded.fullName)
        assertEquals("Agronomist", decoded.role)
        assertEquals("8", decoded.experienceYears)
        assertEquals("125", decoded.handledAcres)
        assertEquals(listOf("Tasgaon", "Manerajuri", "Savalaj"), decoded.workingLocations)
        assertEquals("Tasgaon, Manerajuri, Savalaj", decoded.workingLocationDisplay())
    }

    @Test
    fun `schedule methods use English-first labels and normalize legacy Marathi methods`() {
        assertEquals("Spray (फवारणी)", AgriCatalog.scheduleMethods[0])
        assertEquals("Drip (ड्रीप)", AgriCatalog.scheduleMethods[1])
        assertEquals("Fertilizer (खत)", AgriCatalog.scheduleMethods[2])

        assertEquals("Spray", AgriCatalog.shortScheduleMethodEnglish("फवारणी (Spray)"))
        assertEquals("Drip", AgriCatalog.shortScheduleMethodEnglish("ड्रीप (Drip)"))
        assertEquals("Fertilizer", AgriCatalog.shortScheduleMethodEnglish("Fertilizer (खत)"))
        assertEquals("Drenching", AgriCatalog.shortScheduleMethodEnglish("ड्रिंचिंग / आळवणी (Drenching)"))
        assertEquals("Gap", AgriCatalog.shortScheduleMethodEnglish("गॅप दिवस (Gap Day)"))

        assertEquals("Drip (ड्रीप)", AgriCatalog.formatScheduleMethodEnglishFirst("ड्रीप (Drip)"))
        assertEquals("Spray (फवारणी)", AgriCatalog.formatScheduleMethodEnglishFirst("फवारणी (Spray)"))
    }

    @Test
    fun `advisory and note codec encodes separately, preserves legacy strings, and removes tip word`() {
        val encoded = ConsultingJsonCodec.encodeAdvisoryAndNote(
            advisory = "Apply in cool evening hours",
            note = "Keep 200L water per acre"
        )
        assertTrue(encoded.length <= 1000)
        val decoded = ConsultingJsonCodec.decodeAdvisoryAndNote(encoded)
        assertEquals("Apply in cool evening hours", decoded.advisory)
        assertEquals("Keep 200L water per acre", decoded.note)

        val onlyNote = ConsultingJsonCodec.encodeAdvisoryAndNote(advisory = "", note = "Check pH 6.5")
        val decodedNote = ConsultingJsonCodec.decodeAdvisoryAndNote(onlyNote)
        assertEquals("", decodedNote.advisory)
        assertEquals("Check pH 6.5", decodedNote.note)

        assertEquals("", ConsultingJsonCodec.encodeAdvisoryAndNote("   ", ""))

        val legacyDecoded = ConsultingJsonCodec.decodeAdvisoryAndNote("Legacy spray advice")
        assertEquals("Legacy spray advice", legacyDecoded.advisory)
        assertEquals("", legacyDecoded.note)

        assertFalse(com.example.model.SCHEDULE_ADVISORY_DISCLAIMER_MR.contains("टीप"))
    }
}
