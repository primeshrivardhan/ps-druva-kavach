package com.example.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.local.CachedFarmerEntity
import com.example.data.local.CachedRecordEntity
import com.example.data.local.CachedScheduleEntity
import com.example.model.AgriBilingualFormatter
import com.example.model.AgriCatalog
import com.example.model.ConsultingJsonCodec
import com.example.model.VerticalType
import com.example.model.formatIsoToDisplayWithMarathiWeekday
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class GeneratedPdfResult(
    val file: File,
    val footprintTimestamp: String,
    val footprintHash: String
)

object PdfFootprintGenerator {
    private const val PAGE_WIDTH = 595 // A4 points
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val CONTENT_WIDTH = 595 - 72 // 523

    fun generateOperationPdfToCache(
        context: Context,
        record: CachedRecordEntity,
        operatorName: String,
        userId: String
    ): GeneratedPdfResult {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "DurvaKavach_${record.id}.pdf")
        val timestamp = nowTimestamp()
        val hash = sealHash("${record.id}|${record.verticalId}|${record.title}|$userId|$timestamp")

        FileOutputStream(file).use { out ->
            writePdfToStream(out, record, operatorName, userId, timestamp, hash)
        }
        return GeneratedPdfResult(file = file, footprintTimestamp = timestamp, footprintHash = hash)
    }

    fun writePdfToStream(
        outputStream: OutputStream,
        record: CachedRecordEntity,
        operatorName: String,
        userId: String,
        timestamp: String = nowTimestamp(),
        footprintHash: String = "DKV-${record.id.takeLast(6).uppercase(Locale.US)}"
    ) {
        val vertical = VerticalType.fromId(record.verticalId)
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        drawBannerHeader(
            canvas = canvas,
            title = "PS Durva Kavach Private Limited",
            subtitle1 = "Vertical ${vertical.id}: ${vertical.title}  |  ${record.branchName}",
            subtitle2 = "Official ${record.recordType.uppercase(Locale.US)}  •  ID: ${record.id}",
            bgColor = when (vertical) {
                VerticalType.CONSULTING -> Color.rgb(26, 43, 95)
                VerticalType.AGRI_CENTER -> Color.rgb(15, 81, 50)
                VerticalType.LOGISTICS -> Color.rgb(15, 41, 66)
            },
            accentColor = when (vertical) {
                VerticalType.CONSULTING -> Color.rgb(212, 175, 55)
                VerticalType.AGRI_CENTER -> Color.rgb(224, 159, 62)
                VerticalType.LOGISTICS -> Color.rgb(6, 182, 212)
            }
        )

        val labelPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val valuePaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            isAntiAlias = true
        }
        val boldValuePaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 15f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val dividerPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1.2f
        }

        var y = 160f
        fun drawField(label: String, value: String) {
            canvas.drawText(label.uppercase(Locale.US), MARGIN_X, y, labelPaint)
            y += 18f
            canvas.drawText(value, MARGIN_X, y, valuePaint)
            y += 14f
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, dividerPaint)
            y += 22f
        }

        val currency = NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(record.amountInr)
        canvas.drawText(record.title, MARGIN_X, y, boldValuePaint)
        y += 28f

        drawField("Entity / Client / Vehicle", record.subtitle.ifBlank { "N/A" })
        drawField(
            "Hub / Location",
            "${record.locationName.ifBlank { record.branchName }} (${String.format(Locale.US, "%.4f, %.4f", record.latitude, record.longitude)})"
        )
        drawField("Quantity & Financial Value", "${record.quantity} Units  •  $currency")
        drawField("Workflow Status & Sync State", "${record.status}  •  Cloud Sync: ${record.syncStatus}  •  Soft Deleted: ${record.isDeleted}")
        drawField("Authorized Operator", "$operatorName (UID: ${userId.take(12)}...)")
        if (!record.notes.isNullOrBlank()) {
            drawField("Operational Notes", record.notes.take(160))
        }

        drawAuditFooter(canvas, timestamp, record.verticalId, footprintHash, Color.rgb(212, 175, 55))

        pdfDocument.finishPage(page)
        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
    }

    fun generateFarmersPdfToCache(
        context: Context,
        farmers: List<CachedFarmerEntity>,
        operatorName: String,
        userId: String
    ): GeneratedPdfResult {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "DurvaKavach_Farmers_${System.currentTimeMillis()}.pdf")
        val timestamp = nowTimestamp()
        val hash = sealHash("FARMERS|${farmers.size}|$userId|$timestamp")
        FileOutputStream(file).use { out ->
            writeFarmersPdfToStream(out, farmers, operatorName, userId, timestamp, hash)
        }
        return GeneratedPdfResult(file = file, footprintTimestamp = timestamp, footprintHash = hash)
    }

    fun writeFarmersPdfToStream(
        outputStream: OutputStream,
        farmers: List<CachedFarmerEntity>,
        operatorName: String,
        @Suppress("UNUSED_PARAMETER") userId: String,
        timestamp: String = nowTimestamp(),
        footprintHash: String = sealHash("FARMERS|${farmers.size}|$timestamp")
    ) {
        val pdfDocument = PdfDocument()
        val bodyPaint = TextPaint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 11.5f
            isAntiAlias = true
        }
        val titleTextPaint = TextPaint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val dividerPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
        }

        var pageNum = 1
        var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas
        drawBannerHeader(
            canvas = canvas,
            title = "PS Durva Kavach Private Limited",
            subtitle1 = "Consulting Division • Farmer Directory (${farmers.size})",
            subtitle2 = "Prepared by: ${AgriBilingualFormatter.toSmartTitleCase(operatorName)}  •  Generated: $timestamp",
            bgColor = Color.rgb(26, 43, 95),
            accentColor = Color.rgb(212, 175, 55)
        )
        var y = 140f

        fun newPage() {
            drawAuditFooter(canvas, timestamp, 1L, footprintHash, Color.rgb(212, 175, 55))
            pdfDocument.finishPage(page)
            pageNum += 1
            page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            canvas = page.canvas
            y = 48f
        }

        farmers.forEachIndexed { idx, farmer ->
            val crops = ConsultingJsonCodec.decodeCrops(farmer.cropsJson)
            val cropsLine = if (crops.isEmpty()) {
                "पिके: नोंद नाही"
            } else {
                "पिके: " + crops.joinToString(", ") { c ->
                    val name = AgriCatalog.compactCropLabel(c.cropName)
                    "$name (${c.areaAcres}A ${c.variety})".trim()
                }
            }
            val blockText = buildString {
                append("${idx + 1}. ${AgriBilingualFormatter.toSmartTitleCase(farmer.fullName)}")
                if (farmer.mobileNumber.isNotBlank()) append("  |  📞 ${farmer.mobileNumber}")
                append("\n")
                val locParts = com.example.model.formatLocationHierarchy(
                    country = AgriBilingualFormatter.toSmartTitleCase(farmer.country),
                    state = AgriBilingualFormatter.toSmartTitleCase(farmer.state),
                    district = AgriBilingualFormatter.toSmartTitleCase(farmer.district),
                    taluka = AgriBilingualFormatter.toSmartTitleCase(farmer.taluka),
                    village = AgriBilingualFormatter.toSmartTitleCase(farmer.village),
                    pinCode = farmer.pinCode
                )
                if (locParts.isNotBlank()) append("ठिकाण: $locParts")
                if (farmer.dealerName.isNotBlank()) {
                    append("  •  विक्रेता: ${AgriBilingualFormatter.toSmartTitleCase(farmer.dealerName)}")
                }
                append("\n")
                append(cropsLine)
            }
            val layout = StaticLayout.Builder.obtain(
                blockText, 0, blockText.length, bodyPaint, CONTENT_WIDTH
            ).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()

            if (y + layout.height + 24f > PAGE_HEIGHT - 96f) {
                newPage()
            }
            canvas.save()
            canvas.translate(MARGIN_X, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 10f
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, dividerPaint)
            y += 12f
        }

        if (farmers.isEmpty()) {
            val emptyLayout = StaticLayout.Builder.obtain(
                "No farmer records found.", 0, 24, titleTextPaint, CONTENT_WIDTH
            ).build()
            canvas.save()
            canvas.translate(MARGIN_X, y)
            emptyLayout.draw(canvas)
            canvas.restore()
        }

        drawAuditFooter(canvas, timestamp, 1L, footprintHash, Color.rgb(212, 175, 55))
        pdfDocument.finishPage(page)
        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
    }

    fun generateSchedulesPdfToCache(
        context: Context,
        farmer: CachedFarmerEntity,
        schedules: List<CachedScheduleEntity>,
        operatorName: String,
        userId: String
    ): GeneratedPdfResult {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "DurvaKavach_Schedule_${farmer.id}_${System.currentTimeMillis()}.pdf")
        val timestamp = nowTimestamp()
        val hash = sealHash("SCHED|${farmer.id}|${schedules.size}|$userId|$timestamp")
        FileOutputStream(file).use { out ->
            writeSchedulesPdfToStream(out, farmer, schedules, operatorName, userId, timestamp, hash)
        }
        return GeneratedPdfResult(file = file, footprintTimestamp = timestamp, footprintHash = hash)
    }

    fun writeSchedulesPdfToStream(
        outputStream: OutputStream,
        farmer: CachedFarmerEntity,
        schedules: List<CachedScheduleEntity>,
        operatorName: String,
        @Suppress("UNUSED_PARAMETER") userId: String,
        timestamp: String = nowTimestamp(),
        footprintHash: String = sealHash("SCHED|${farmer.id}|${schedules.size}|$timestamp")
    ) {
        val pdfDocument = PdfDocument()
        val bodyPaint = TextPaint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 11f
            isAntiAlias = true
        }
        val stepPaint = TextPaint().apply {
            color = Color.rgb(26, 43, 95)
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val dividerPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
        }

        var pageNum = 1
        var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas
        val farmerHierarchyLoc = com.example.model.formatShortLocationHierarchy(
            district = AgriBilingualFormatter.toSmartTitleCase(farmer.district),
            taluka = AgriBilingualFormatter.toSmartTitleCase(farmer.taluka),
            village = AgriBilingualFormatter.toSmartTitleCase(farmer.village),
            pinCode = farmer.pinCode
        )
        val cleanFarmerName = AgriBilingualFormatter.toSmartTitleCase(farmer.fullName)
        val cleanDealer = AgriBilingualFormatter.toSmartTitleCase(farmer.dealerName)
        val cleanOperator = AgriBilingualFormatter.toSmartTitleCase(operatorName)
        drawBannerHeader(
            canvas = canvas,
            title = "PS Durva Kavach Private Limited",
            subtitle1 = "Farmer: $cleanFarmerName${if (farmerHierarchyLoc.isNotBlank()) "  |  $farmerHierarchyLoc" else ""}",
            subtitle2 = "${cleanDealer.ifBlank { "PS Durva Kavach Private Limited" }}  •  Advisor: $cleanOperator",
            bgColor = Color.rgb(26, 43, 95),
            accentColor = Color.rgb(212, 175, 55)
        )
        var y = 140f

        fun newPage() {
            drawAuditFooter(canvas, timestamp, 1L, footprintHash, Color.rgb(212, 175, 55))
            pdfDocument.finishPage(page)
            pageNum += 1
            page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            canvas = page.canvas
            y = 48f
        }

        schedules.forEachIndexed { idx, sched ->
            val products = ConsultingJsonCodec.decodeProducts(sched.productsJson)
            val dateLabel = formatIsoToDisplayWithMarathiWeekday(sched.scheduleDateIso)
            val statusStr = if (sched.isDone) "DONE" else "PENDING"
            val formattedMethod = AgriCatalog.formatScheduleMethodEnglishFirst(sched.method)
            val header = "Step ${idx + 1}  •  $dateLabel  •  ${sched.dayNumber} Days  •  $formattedMethod  [$statusStr]"
            val headerLayout = StaticLayout.Builder.obtain(
                header, 0, header.length, stepPaint, CONTENT_WIDTH
            ).build()

            val decodedAdvNote = ConsultingJsonCodec.decodeAdvisoryAndNote(sched.advisoryTip)
            val detailText = buildString {
                append("Crop: ${AgriCatalog.compactCropLabel(sched.cropName)}")
                if (sched.season.isNotBlank()) append(" (${sched.season})")
                append("\n")
                if (products.isEmpty()) {
                    append("• No products recorded\n")
                } else {
                    products.forEach { p ->
                        val (enName, mrName) = AgriBilingualFormatter.splitProductBilingualName(p.productName)
                        val pDisplay = if (mrName.isNotBlank()) "$enName ($mrName)" else enName
                        val coDisplay = AgriBilingualFormatter.toSmartTitleCase(p.company)
                        append("• $pDisplay [$coDisplay] — ${p.dosage} ${p.unit}\n")
                    }
                }
                if (decodedAdvNote.advisory.isNotBlank()) {
                    append("Advisory: ${decodedAdvNote.advisory}\n")
                }
                if (decodedAdvNote.note.isNotBlank()) {
                    append("Note: ${decodedAdvNote.note}\n")
                }
            }.trimEnd()

            val bodyLayout = StaticLayout.Builder.obtain(
                detailText, 0, detailText.length, bodyPaint, CONTENT_WIDTH
            ).build()

            val needed = headerLayout.height + bodyLayout.height + 24f
            if (y + needed > PAGE_HEIGHT - 96f) {
                newPage()
            }
            canvas.save()
            canvas.translate(MARGIN_X, y)
            headerLayout.draw(canvas)
            canvas.restore()
            y += headerLayout.height + 4f

            canvas.save()
            canvas.translate(MARGIN_X + 8f, y)
            bodyLayout.draw(canvas)
            canvas.restore()
            y += bodyLayout.height + 10f

            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, dividerPaint)
            y += 12f
        }

        val disclaimerPaint = TextPaint().apply {
            color = Color.rgb(120, 53, 15)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val disclaimerText = com.example.model.SCHEDULE_ADVISORY_DISCLAIMER_MR
        val disclaimerLayout = StaticLayout.Builder.obtain(
            disclaimerText, 0, disclaimerText.length, disclaimerPaint, CONTENT_WIDTH - 16
        ).build()
        if (y + disclaimerLayout.height + 24f > PAGE_HEIGHT - 96f) {
            newPage()
        }
        val boxBgPaint = Paint().apply { color = Color.rgb(255, 251, 235) }
        val boxBorderPaint = Paint().apply {
            color = Color.rgb(245, 158, 11)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val boxRect = android.graphics.RectF(
            MARGIN_X,
            y,
            PAGE_WIDTH - MARGIN_X,
            y + disclaimerLayout.height + 16f
        )
        canvas.drawRoundRect(boxRect, 8f, 8f, boxBgPaint)
        canvas.drawRoundRect(boxRect, 8f, 8f, boxBorderPaint)
        canvas.save()
        canvas.translate(MARGIN_X + 8f, y + 8f)
        disclaimerLayout.draw(canvas)
        canvas.restore()

        drawAuditFooter(canvas, timestamp, 1L, footprintHash, Color.rgb(212, 175, 55))
        pdfDocument.finishPage(page)
        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
    }

    private fun drawBannerHeader(
        canvas: Canvas,
        title: String,
        subtitle1: String,
        subtitle2: String,
        bgColor: Int,
        accentColor: Int
    ) {
        val headerBgPaint = Paint().apply { color = bgColor }
        val accentPaint = Paint().apply { color = accentColor }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 19f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val subHeaderPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            textSize = 11f
            isAntiAlias = true
        }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 118f, headerBgPaint)
        canvas.drawRect(0f, 114f, PAGE_WIDTH.toFloat(), 118f, accentPaint)
        canvas.drawText(title, MARGIN_X, 42f, titlePaint)
        canvas.drawText(subtitle1, MARGIN_X, 68f, subHeaderPaint)
        canvas.drawText(subtitle2, MARGIN_X, 90f, subHeaderPaint)
    }

    private fun drawAuditFooter(
        canvas: Canvas,
        timestamp: String,
        verticalId: Long,
        footprintHash: String,
        accentColor: Int
    ) {
        val footerBgPaint = Paint().apply { color = Color.rgb(241, 245, 249) }
        val accentPaint = Paint().apply { color = accentColor }
        val monoFooterPaint = Paint().apply {
            color = Color.rgb(51, 65, 85)
            textSize = 9.5f
            typeface = Typeface.MONOSPACE
            isAntiAlias = true
        }
        val footerTop = PAGE_HEIGHT - 84f
        canvas.drawRect(0f, footerTop, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), footerBgPaint)
        canvas.drawLine(0f, footerTop, PAGE_WIDTH.toFloat(), footerTop, accentPaint)
        canvas.drawText(
            "SMART DOCUMENT FOOTPRINT  |  GENERATED TIMESTAMP: $timestamp",
            MARGIN_X,
            footerTop + 26f,
            monoFooterPaint
        )
        canvas.drawText(
            "TENANT: PS-DURVA-KAVACH  |  VERTICAL_ID: $verticalId  |  SEAL: $footprintHash",
            MARGIN_X,
            footerTop + 44f,
            monoFooterPaint
        )
        canvas.drawText(
            "IMMUTABLE AUDIT METADATA - AUTO-INJECTED BY PS DURVA KAVACH PRIVATE LIMITED",
            MARGIN_X,
            footerTop + 62f,
            monoFooterPaint
        )
    }

    private fun nowTimestamp(): String =
        SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US).format(Date())

    private fun sealHash(raw: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(raw.toByteArray(Charsets.UTF_8))
            .take(8)
            .joinToString("") { "%02X".format(it) }
}
