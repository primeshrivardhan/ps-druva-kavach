package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.local.CachedFarmerEntity
import com.example.data.local.CachedScheduleEntity
import com.example.model.AgriBilingualFormatter
import com.example.model.AgriCatalog
import com.example.model.AgroProductCatalogItem
import com.example.model.ConsultingJsonCodec
import com.example.model.SCHEDULE_ADVISORY_DISCLAIMER_MR
import com.example.model.daysBetweenIso
import com.example.model.formatIsoToCompactDateAndShortMarathiDay
import com.example.model.formatShortLocationHierarchy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Generates high-contrast, ultra-sharp, never-faded PNG schedule images optimized for WhatsApp,
 * formats clean copyable WhatsApp text, and opens the selected Farmer's WhatsApp chat directly.
 */
object ScheduleImageGenerator {
    private const val PAGE_WIDTH = 1240
    private const val MAX_PAGE_HEIGHT = 2240
    private const val MARGIN_X = 40f
    private const val CONTENT_WIDTH = PAGE_WIDTH - 80 // 1160px
    private const val HEADER_BANNER_HEIGHT = 122f
    private const val CONT_HEADER_HEIGHT = 76f
    private const val FOOTER_HEIGHT = 64f
    private const val PAGE_BOTTOM_PADDING = 20f

    private data class ResolvedProductRow(
        val doseBadge: String,
        val nameLayout: StaticLayout,
        val metaLayout: StaticLayout?,
        val badgeWidth: Float,
        val rowHeight: Float
    )

    private data class MeasuredStepBlock(
        val gapText: String?,
        val gapPillWidth: Float,
        val gapTotalHeight: Float,
        val schedule: CachedScheduleEntity,
        val dayLabel: String,
        val shortDate: String,
        val shortDay: String,
        val shortMethod: String,
        val productRows: List<ResolvedProductRow>,
        val tipLayout: StaticLayout?,
        val cardHeight: Float,
        val totalHeight: Float
    )

    private fun shortScheduleMethodLabel(rawMethod: String): String =
        AgriCatalog.shortScheduleMethodEnglish(rawMethod)

    suspend fun generateSchedulePngUris(
        context: Context,
        farmer: CachedFarmerEntity,
        schedules: List<CachedScheduleEntity>,
        savedProducts: List<AgroProductCatalogItem>,
        dealerPhone: String,
        dealerOwner: String
    ): List<Uri> = withContext(Dispatchers.Default) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        exportDir.listFiles()?.forEach { file ->
            if (file.name.startsWith("DurvaKavach_SchedImg_") && file.name.endsWith(".png")) {
                runCatching { file.delete() }
            }
        }

        val sortedSchedules = schedules.sortedWith(
            compareBy<CachedScheduleEntity> { it.scheduleDateIso }.thenBy { it.stepNumber }
        )

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.WHITE
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitleGoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.rgb(253, 230, 138)
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val farmerNamePaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.rgb(10, 15, 30)
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val addressPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val contactPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.rgb(30, 58, 138)
            textSize = 25f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val cropSummaryPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.rgb(6, 95, 70)
            textSize = 25f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        val dayPillTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.WHITE
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val stepDatePaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.BLACK
            textSize = 27f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val stepWeekdayPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.rgb(29, 78, 216)
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val stepMethodTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.rgb(29, 78, 216)
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val prodNamePaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.BLACK
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val prodMetaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            textSize = 21f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val doseBadgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val tipPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.rgb(120, 53, 15)
            textSize = 25f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val gapTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.rgb(120, 53, 15)
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        // Farmer Summary Card (Short Location without Country/State, clean Dealer line without "Dealer:" prefix)
        val hierarchyAddress = formatShortLocationHierarchy(
            district = AgriBilingualFormatter.toSmartTitleCase(farmer.district),
            taluka = AgriBilingualFormatter.toSmartTitleCase(farmer.taluka),
            village = AgriBilingualFormatter.toSmartTitleCase(farmer.village),
            pinCode = farmer.pinCode
        )
        val crops = ConsultingJsonCodec.decodeCrops(farmer.cropsJson)
        val cropsLine = if (crops.isNotEmpty()) {
            "Crops: " + crops.joinToString("  •  ") { c ->
                val cleanCrop = AgriCatalog.compactCropLabel(c.cropName)
                buildString {
                    append(cleanCrop)
                    if (c.variety.isNotBlank()) append(" (${c.variety})")
                    if (c.areaAcres.isNotBlank()) append(" ${c.areaAcres}A")
                }
            }
        } else ""

        val cleanDealerName = AgriBilingualFormatter.toSmartTitleCase(farmer.dealerName)
        val cleanDealerOwner = AgriBilingualFormatter.toSmartTitleCase(dealerOwner)
        val contactParts = buildList {
            if (farmer.mobileNumber.isNotBlank()) add("Farmer Mobile: ${farmer.mobileNumber}")
            if (cleanDealerName.isNotBlank()) {
                val dealerLine = buildString {
                    append("🏪 $cleanDealerName")
                    if (cleanDealerOwner.isNotBlank()) append(" ($cleanDealerOwner)")
                    if (dealerPhone.isNotBlank()) append(" • 📞 $dealerPhone")
                }
                add(dealerLine)
            } else if (dealerPhone.isNotBlank()) {
                add("📞 $dealerPhone")
            }
        }

        val infoInnerWidth = CONTENT_WIDTH - 44
        val cleanFarmerName = AgriBilingualFormatter.toSmartTitleCase(farmer.fullName).ifBlank { "Farmer" }
        val farmerTitleText = "Farmer: $cleanFarmerName"
        val farmerNameLayout = staticLayout(farmerTitleText, farmerNamePaint, infoInnerWidth)
        val contactLayout = if (contactParts.isNotEmpty()) {
            staticLayout(contactParts.joinToString("\n"), contactPaint, infoInnerWidth)
        } else null
        val addressLayout = if (hierarchyAddress.isNotBlank()) {
            staticLayout(hierarchyAddress, addressPaint, infoInnerWidth)
        } else null
        val cropLayout = if (cropsLine.isNotBlank()) {
            staticLayout(cropsLine, cropSummaryPaint, infoInnerWidth)
        } else null

        var infoCardHeight = 20f + farmerNameLayout.height
        if (contactLayout != null) infoCardHeight += 10f + contactLayout.height
        if (addressLayout != null) infoCardHeight += 10f + addressLayout.height
        if (cropLayout != null) infoCardHeight += 10f + cropLayout.height
        infoCardHeight += 20f

        val allCatalog = savedProducts + AgriCatalog.products
        val measuredSteps = sortedSchedules.mapIndexed { idx, sched ->
            val gapText = if (idx > 0) {
                val prev = sortedSchedules[idx - 1]
                val gap = daysBetweenIso(prev.scheduleDateIso, sched.scheduleDateIso)
                if (gap > 0L) {
                    val startShort = prev.scheduleDateIso.split("-").let { if (it.size == 3) "${it[2]}/${it[1]}" else prev.scheduleDateIso }
                    val endShort = sched.scheduleDateIso.split("-").let { if (it.size == 3) "${it[2]}/${it[1]}" else sched.scheduleDateIso }
                    "Gap $startShort – $endShort ($gap Days)"
                } else null
            } else null

            val gapPillWidth = if (gapText != null) gapTextPaint.measureText(gapText) + 44f else 0f
            val gapTotalHeight = if (gapText != null) 54f else 0f

            val (shortDate, shortDay) = formatIsoToCompactDateAndShortMarathiDay(sched.scheduleDateIso)
            val dayLabel = "${sched.dayNumber} Days"
            val shortMethod = shortScheduleMethodLabel(sched.method)
            val stepHeaderHeight = 46f

            val products = ConsultingJsonCodec.decodeProducts(sched.productsJson)
            val productRows = products.map { p ->
                val (enTarget, _) = AgriBilingualFormatter.splitProductBilingualName(p.productName)
                val matchedCatalog = allCatalog.firstOrNull {
                    it.name.equals(p.productName.trim(), ignoreCase = true) ||
                        it.name.equals(enTarget, ignoreCase = true) ||
                        (it.nameMarathi.isNotBlank() && it.nameMarathi.equals(p.productName.trim(), ignoreCase = true)) ||
                        "${it.name} (${it.nameMarathi})".equals(p.productName.trim(), ignoreCase = true)
                }
                val (cleanEn, cleanMr) = if (matchedCatalog != null) {
                    AgriBilingualFormatter.toSmartTitleCase(matchedCatalog.name) to matchedCatalog.nameMarathi
                } else {
                    AgriBilingualFormatter.splitProductBilingualName(p.productName)
                }
                val displayName = when {
                    cleanEn.isNotBlank() && cleanMr.isNotBlank() -> "$cleanEn ($cleanMr)"
                    cleanEn.isNotBlank() -> cleanEn
                    else -> p.productName
                }
                val resolvedUnit = p.unit.ifBlank {
                    matchedCatalog?.defaultUnit?.takeIf { it.isNotBlank() } ?: "ml/ltr"
                }
                val doseBadge = "${p.dosage} $resolvedUnit".trim()
                val badgeWidth = max(145f, doseBadgeTextPaint.measureText(doseBadge) + 34f).coerceAtMost(360f)
                // Guarantee clean separation between Product Name (left) and Dose Badge (right) with zero overlap
                val nameAvailWidth = (CONTENT_WIDTH - 44 - badgeWidth.roundToInt() - 28).coerceAtLeast(360)
                val nameLayout = staticLayout(displayName, prodNamePaint, nameAvailWidth)
                val resolvedCompany = AgriBilingualFormatter.toSmartTitleCase(
                    p.company.ifBlank { matchedCatalog?.company.orEmpty() }
                )
                val metaLayout = if (resolvedCompany.isNotBlank()) {
                    staticLayout(resolvedCompany, prodMetaPaint, nameAvailWidth)
                } else null
                val textBlockH = nameLayout.height + (metaLayout?.height?.plus(4) ?: 0)
                val rowHeight = max(56f, textBlockH + 18f)
                ResolvedProductRow(
                    doseBadge = doseBadge,
                    nameLayout = nameLayout,
                    metaLayout = metaLayout,
                    badgeWidth = badgeWidth,
                    rowHeight = rowHeight
                )
            }

            val decodedAdvNote = ConsultingJsonCodec.decodeAdvisoryAndNote(sched.advisoryTip)
            val advLines = buildList {
                if (decodedAdvNote.advisory.isNotBlank()) add("Advisory: ${decodedAdvNote.advisory}")
                if (decodedAdvNote.note.isNotBlank()) add("Note: ${decodedAdvNote.note}")
            }.joinToString("\n")
            val tipLayout = if (advLines.isNotBlank()) {
                staticLayout(advLines, tipPaint, CONTENT_WIDTH - 76)
            } else null

            var cardH = 18f + stepHeaderHeight + 12f
            if (productRows.isNotEmpty()) {
                cardH += 10f
                productRows.forEachIndexed { pIdx, row ->
                    cardH += row.rowHeight
                    if (pIdx < productRows.lastIndex) cardH += 10f
                }
            }
            if (tipLayout != null) {
                cardH += 14f + (tipLayout.height + 24f)
            }
            cardH += 18f

            MeasuredStepBlock(
                gapText = gapText,
                gapPillWidth = gapPillWidth,
                gapTotalHeight = gapTotalHeight,
                schedule = sched,
                dayLabel = dayLabel,
                shortDate = shortDate,
                shortDay = shortDay,
                shortMethod = shortMethod,
                productRows = productRows,
                tipLayout = tipLayout,
                cardHeight = cardH,
                totalHeight = gapTotalHeight + cardH + 16f
            )
        }

        val disclaimerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.rgb(120, 53, 15)
            textSize = 23f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val disclaimerLayout = staticLayout(SCHEDULE_ADVISORY_DISCLAIMER_MR, disclaimerPaint, CONTENT_WIDTH - 52)
        val disclaimerBoxHeight = disclaimerLayout.height + 32f

        val pages = mutableListOf<List<MeasuredStepBlock>>()
        val maxContentBottom = MAX_PAGE_HEIGHT - FOOTER_HEIGHT - PAGE_BOTTOM_PADDING
        var lastPageBottomY: Float
        if (measuredSteps.isEmpty()) {
            pages.add(emptyList())
            lastPageBottomY = HEADER_BANNER_HEIGHT + 22f + infoCardHeight + 20f + 110f
        } else {
            var currentPage = mutableListOf<MeasuredStepBlock>()
            var yCursor = HEADER_BANNER_HEIGHT + 22f + infoCardHeight + 20f

            measuredSteps.forEach { block ->
                if (currentPage.isNotEmpty() && yCursor + block.totalHeight > maxContentBottom) {
                    pages.add(currentPage)
                    currentPage = mutableListOf()
                    yCursor = CONT_HEADER_HEIGHT + 20f
                }
                currentPage.add(block)
                yCursor += block.totalHeight
            }
            if (currentPage.isNotEmpty()) {
                pages.add(currentPage)
            }
            lastPageBottomY = yCursor
        }
        if (lastPageBottomY + disclaimerBoxHeight + 16f > maxContentBottom) {
            pages.add(emptyList())
        }

        val totalPages = pages.size
        val uris = ArrayList<Uri>(totalPages)
        val timestamp = System.currentTimeMillis()

        val whiteBgPaint = Paint().apply { color = Color.WHITE }
        val navyBannerPaint = Paint().apply { color = Color.rgb(22, 37, 82) }
        val goldBarPaint = Paint().apply { color = Color.rgb(212, 175, 55) }
        val infoBgPaint = Paint().apply { color = Color.rgb(248, 250, 252) }
        val infoBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(148, 163, 184)
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
        }
        val cardPendingBg = Paint().apply { color = Color.WHITE }
        val cardDoneBg = Paint().apply { color = Color.rgb(240, 253, 244) }
        val cardPendingBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(148, 163, 184)
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
        }
        val cardDoneBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(22, 163, 74)
            style = Paint.Style.STROKE
            strokeWidth = 2.8f
        }
        val dayPillPendingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(29, 78, 216) }
        val dayPillDonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(22, 163, 74) }
        val methodFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val methodStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val statusDoneBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(22, 163, 74) }
        val statusPendingBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(226, 232, 240) }
        val statusTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val dividerPaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            strokeWidth = 1.8f
        }
        val doseBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(219, 234, 254) }
        val doseBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 64, 175)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val tipBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 251, 235) }
        val tipAccentPaint = Paint().apply { color = Color.rgb(217, 119, 6) }
        val gapBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(254, 243, 199) }
        val gapBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(217, 119, 6)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val footerBgPaint = Paint().apply { color = Color.rgb(241, 245, 249) }
        val footerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        pages.forEachIndexed { pageIndex, pageSteps ->
            val pageNum = pageIndex + 1
            val isFirstPage = pageIndex == 0
            val isLastPage = pageIndex == totalPages - 1

            val stepsHeightSum = pageSteps.sumOf { it.totalHeight.toDouble() }.toFloat()
            val contentStartY = if (isFirstPage) {
                HEADER_BANNER_HEIGHT + 22f + infoCardHeight + 20f
            } else {
                CONT_HEADER_HEIGHT + 20f
            }
            val emptyMsgExtra = if (sortedSchedules.isEmpty() && isFirstPage) 110f else 0f
            val disclaimerExtra = if (isLastPage) disclaimerBoxHeight + 16f else 0f
            val pageHeight = (contentStartY + stepsHeightSum + emptyMsgExtra + disclaimerExtra + PAGE_BOTTOM_PADDING + FOOTER_HEIGHT)
                .roundToInt()
                .coerceIn(720, MAX_PAGE_HEIGHT + 160)

            val bitmap = Bitmap.createBitmap(PAGE_WIDTH, pageHeight, Bitmap.Config.ARGB_8888)
            try {
                val canvas = Canvas(bitmap)
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), pageHeight.toFloat(), whiteBgPaint)

                if (isFirstPage) {
                    canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), HEADER_BANNER_HEIGHT, navyBannerPaint)
                    canvas.drawRect(0f, HEADER_BANNER_HEIGHT - 6f, PAGE_WIDTH.toFloat(), HEADER_BANNER_HEIGHT, goldBarPaint)
                    canvas.drawText("PS Durva Kavach Private Limited", MARGIN_X, 54f, titlePaint)
                    canvas.drawText(
                        "Crop Consulting & Spray Schedule (${sortedSchedules.size} Steps)",
                        MARGIN_X,
                        94f,
                        subtitleGoldPaint
                    )
                    if (totalPages > 1) {
                        val pageTag = "Page 1 / $totalPages"
                        val tagW = subtitleGoldPaint.measureText(pageTag)
                        canvas.drawText(pageTag, PAGE_WIDTH - MARGIN_X - tagW, 94f, subtitleGoldPaint)
                    }

                    val infoTop = HEADER_BANNER_HEIGHT + 22f
                    val infoRect = RectF(MARGIN_X, infoTop, PAGE_WIDTH - MARGIN_X, infoTop + infoCardHeight)
                    canvas.drawRoundRect(infoRect, 18f, 18f, infoBgPaint)
                    canvas.drawRoundRect(infoRect, 18f, 18f, infoBorderPaint)

                    var iy = infoTop + 20f
                    drawLayout(canvas, farmerNameLayout, MARGIN_X + 22f, iy)
                    iy += farmerNameLayout.height
                    if (contactLayout != null) {
                        iy += 10f
                        drawLayout(canvas, contactLayout, MARGIN_X + 22f, iy)
                        iy += contactLayout.height
                    }
                    if (addressLayout != null) {
                        iy += 10f
                        drawLayout(canvas, addressLayout, MARGIN_X + 22f, iy)
                        iy += addressLayout.height
                    }
                    if (cropLayout != null) {
                        iy += 10f
                        drawLayout(canvas, cropLayout, MARGIN_X + 22f, iy)
                    }
                } else {
                    canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), CONT_HEADER_HEIGHT, navyBannerPaint)
                    canvas.drawRect(0f, CONT_HEADER_HEIGHT - 5f, PAGE_WIDTH.toFloat(), CONT_HEADER_HEIGHT, goldBarPaint)
                    val contTitlePaint = Paint(subtitleGoldPaint).apply {
                        color = Color.WHITE
                        textSize = 27f
                    }
                    canvas.drawText("PS Durva Kavach Private Limited  •  $cleanFarmerName", MARGIN_X, 47f, contTitlePaint)
                    val pageLabel = "Page $pageNum / $totalPages"
                    val labelW = subtitleGoldPaint.measureText(pageLabel)
                    canvas.drawText(pageLabel, PAGE_WIDTH - MARGIN_X - labelW, 47f, subtitleGoldPaint)
                }

                var y = contentStartY
                if (sortedSchedules.isEmpty() && isFirstPage) {
                    val emptyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.rgb(51, 65, 85)
                        textSize = 28f
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    }
                    canvas.drawText("No schedule steps recorded for this farmer yet.", MARGIN_X, y + 48f, emptyPaint)
                    y += 110f
                }

                pageSteps.forEach { block ->
                    if (block.gapText != null) {
                        val pillLeft = (PAGE_WIDTH - block.gapPillWidth) / 2f
                        val pillRect = RectF(pillLeft, y + 4f, pillLeft + block.gapPillWidth, y + 44f)
                        canvas.drawRoundRect(pillRect, 20f, 20f, gapBgPaint)
                        canvas.drawRoundRect(pillRect, 20f, 20f, gapBorderPaint)
                        canvas.drawText(block.gapText, pillLeft + 22f, y + 32f, gapTextPaint)
                        y += block.gapTotalHeight
                    }

                    val isDone = block.schedule.isDone
                    val cardRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + block.cardHeight)
                    canvas.drawRoundRect(cardRect, 18f, 18f, if (isDone) cardDoneBg else cardPendingBg)
                    canvas.drawRoundRect(cardRect, 18f, 18f, if (isDone) cardDoneBorder else cardPendingBorder)

                    var cy = y + 18f
                    val stepHeaderHeight = 46f
                    val rowMidY = cy + stepHeaderHeight / 2f
                    var cursorX = MARGIN_X + 20f
                    val accentColor = if (isDone) Color.rgb(22, 163, 74) else Color.rgb(29, 78, 216)

                    // 1. Day pill ("दिवस 65")
                    val dayTextW = dayPillTextPaint.measureText(block.dayLabel)
                    val dayPillW = dayTextW + 28f
                    val dayPillRect = RectF(cursorX, rowMidY - 20f, cursorX + dayPillW, rowMidY + 20f)
                    canvas.drawRoundRect(dayPillRect, 10f, 10f, if (isDone) dayPillDonePaint else dayPillPendingPaint)
                    val dayMetrics = dayPillTextPaint.fontMetrics
                    val dayBaseline = rowMidY - (dayMetrics.ascent + dayMetrics.descent) / 2f
                    canvas.drawText(block.dayLabel, cursorX + 14f, dayBaseline, dayPillTextPaint)
                    cursorX += dayPillW + 16f

                    // 2. Date (dd/MM/yy)
                    val dateMetrics = stepDatePaint.fontMetrics
                    val dateBaseline = rowMidY - (dateMetrics.ascent + dateMetrics.descent) / 2f
                    canvas.drawText(block.shortDate, cursorX, dateBaseline, stepDatePaint)
                    cursorX += stepDatePaint.measureText(block.shortDate) + 14f

                    // 3. Marathi short weekday ("सोम", "मंगळ", ...)
                    if (block.shortDay.isNotBlank()) {
                        stepWeekdayPaint.color = accentColor
                        val wkMetrics = stepWeekdayPaint.fontMetrics
                        val wkBaseline = rowMidY - (wkMetrics.ascent + wkMetrics.descent) / 2f
                        canvas.drawText(block.shortDay, cursorX, wkBaseline, stepWeekdayPaint)
                        cursorX += stepWeekdayPaint.measureText(block.shortDay) + 16f
                    }

                    // 4. Method badge (ड्रीप / स्प्रे / ड्रिंचिंग)
                    val rawMethod = block.schedule.method
                    val methodBaseColor = when {
                        isDone -> Color.rgb(21, 128, 61)
                        rawMethod.contains("ड्रीप", true) || rawMethod.contains("Drip", true) -> Color.rgb(2, 132, 199)
                        rawMethod.contains("फवारणी", true) || rawMethod.contains("Spray", true) -> Color.rgb(217, 119, 6)
                        rawMethod.contains("खत", true) || rawMethod.contains("Fertilizer", true) -> Color.rgb(13, 148, 136)
                        else -> Color.rgb(109, 40, 217)
                    }
                    methodFillPaint.color = Color.argb(38, Color.red(methodBaseColor), Color.green(methodBaseColor), Color.blue(methodBaseColor))
                    methodStrokePaint.color = Color.argb(140, Color.red(methodBaseColor), Color.green(methodBaseColor), Color.blue(methodBaseColor))
                    stepMethodTextPaint.color = methodBaseColor
                    val methodTextW = stepMethodTextPaint.measureText(block.shortMethod)
                    val methodPillW = methodTextW + 30f
                    val badgeW = 140f
                    val badgeLeft = PAGE_WIDTH - MARGIN_X - 20f - badgeW
                    if (cursorX + methodPillW < badgeLeft - 12f) {
                        val methodRect = RectF(cursorX, rowMidY - 20f, cursorX + methodPillW, rowMidY + 20f)
                        canvas.drawRoundRect(methodRect, 12f, 12f, methodFillPaint)
                        canvas.drawRoundRect(methodRect, 12f, 12f, methodStrokePaint)
                        val mMetrics = stepMethodTextPaint.fontMetrics
                        val mBaseline = rowMidY - (mMetrics.ascent + mMetrics.descent) / 2f
                        canvas.drawText(block.shortMethod, cursorX + 15f, mBaseline, stepMethodTextPaint)
                    }

                    // 5. Right Status Badge ("DONE" / "PENDING")
                    val badgeRect = RectF(badgeLeft, rowMidY - 20f, badgeLeft + badgeW, rowMidY + 20f)
                    canvas.drawRoundRect(badgeRect, 18f, 18f, if (isDone) statusDoneBg else statusPendingBg)
                    statusTextPaint.color = if (isDone) Color.WHITE else Color.rgb(15, 23, 42)
                    val stMetrics = statusTextPaint.fontMetrics
                    val stBaseline = badgeRect.centerY() - (stMetrics.ascent + stMetrics.descent) / 2f
                    canvas.drawText(if (isDone) "DONE" else "PENDING", badgeRect.centerX(), stBaseline, statusTextPaint)

                    cy += stepHeaderHeight + 12f

                    if (block.productRows.isNotEmpty()) {
                        canvas.drawLine(MARGIN_X + 20f, cy, PAGE_WIDTH - MARGIN_X - 20f, cy, dividerPaint)
                        cy += 10f

                        block.productRows.forEachIndexed { pIdx, row ->
                            val textBlockH = row.nameLayout.height + (row.metaLayout?.height?.plus(4) ?: 0)
                            val textTop = cy + (row.rowHeight - textBlockH) / 2f
                            drawLayout(canvas, row.nameLayout, MARGIN_X + 22f, textTop)
                            if (row.metaLayout != null) {
                                drawLayout(
                                    canvas,
                                    row.metaLayout,
                                    MARGIN_X + 22f,
                                    textTop + row.nameLayout.height + 4f
                                )
                            }

                            val doseRight = PAGE_WIDTH - MARGIN_X - 20f
                            val doseLeft = doseRight - row.badgeWidth
                            val doseMidY = cy + row.rowHeight / 2f
                            val doseRect = RectF(doseLeft, doseMidY - 22f, doseRight, doseMidY + 22f)
                            canvas.drawRoundRect(doseRect, 12f, 12f, doseBgPaint)
                            canvas.drawRoundRect(doseRect, 12f, 12f, doseBorderPaint)
                            val doseTextX = doseLeft + (row.badgeWidth - doseBadgeTextPaint.measureText(row.doseBadge)) / 2f
                            val dMetrics = doseBadgeTextPaint.fontMetrics
                            val dBaseline = doseRect.centerY() - (dMetrics.ascent + dMetrics.descent) / 2f
                            canvas.drawText(row.doseBadge, doseTextX, dBaseline, doseBadgeTextPaint)

                            cy += row.rowHeight
                            if (pIdx < block.productRows.lastIndex) {
                                canvas.drawLine(MARGIN_X + 22f, cy + 4f, PAGE_WIDTH - MARGIN_X - 22f, cy + 4f, dividerPaint)
                                cy += 10f
                            }
                        }
                    }

                    if (block.tipLayout != null) {
                        cy += 14f
                        val tipBoxH = block.tipLayout.height + 24f
                        val tipRect = RectF(MARGIN_X + 20f, cy, PAGE_WIDTH - MARGIN_X - 20f, cy + tipBoxH)
                        canvas.drawRoundRect(tipRect, 12f, 12f, tipBgPaint)
                        canvas.drawRect(MARGIN_X + 20f, cy + 6f, MARGIN_X + 26f, cy + tipBoxH - 6f, tipAccentPaint)
                        drawLayout(canvas, block.tipLayout, MARGIN_X + 38f, cy + 12f)
                    }

                    y += block.totalHeight
                }

                if (isLastPage) {
                    val boxTop = y + 4f
                    val boxBottom = boxTop + disclaimerBoxHeight
                    val disclaimerRect = RectF(MARGIN_X, boxTop, PAGE_WIDTH - MARGIN_X, boxBottom)
                    canvas.drawRoundRect(disclaimerRect, 14f, 14f, tipBgPaint)
                    canvas.drawRoundRect(disclaimerRect, 14f, 14f, gapBorderPaint)
                    drawLayout(canvas, disclaimerLayout, MARGIN_X + 24f, boxTop + 16f)
                }

                val footerTop = pageHeight - FOOTER_HEIGHT
                canvas.drawRect(0f, footerTop, PAGE_WIDTH.toFloat(), pageHeight.toFloat(), footerBgPaint)
                canvas.drawLine(0f, footerTop, PAGE_WIDTH.toFloat(), footerTop, goldBarPaint)
                canvas.drawText("PS Durva Kavach Private Limited  •  Crop Schedule", MARGIN_X, footerTop + 40f, footerTextPaint)
                val rightFooter = "Page $pageNum / $totalPages  •  Total Steps: ${sortedSchedules.size}"
                val rfW = footerTextPaint.measureText(rightFooter)
                canvas.drawText(rightFooter, PAGE_WIDTH - MARGIN_X - rfW, footerTop + 40f, footerTextPaint)

                val outFile = File(exportDir, "DurvaKavach_SchedImg_${farmer.id}_p${pageNum}_$timestamp.png")
                FileOutputStream(outFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    out.flush()
                }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                uris.add(uri)
            } finally {
                bitmap.recycle()
            }
        }

        uris
    }

    fun formatScheduleCopyText(
        farmer: CachedFarmerEntity,
        schedules: List<CachedScheduleEntity>,
        savedProducts: List<AgroProductCatalogItem>,
        dealerPhone: String,
        dealerOwner: String
    ): String {
        val sortedSchedules = schedules.sortedWith(
            compareBy<CachedScheduleEntity> { it.scheduleDateIso }.thenBy { it.stepNumber }
        )
        val hierarchyAddress = formatShortLocationHierarchy(
            district = AgriBilingualFormatter.toSmartTitleCase(farmer.district),
            taluka = AgriBilingualFormatter.toSmartTitleCase(farmer.taluka),
            village = AgriBilingualFormatter.toSmartTitleCase(farmer.village),
            pinCode = farmer.pinCode
        )
        val crops = ConsultingJsonCodec.decodeCrops(farmer.cropsJson)
        val cropsSummary = crops.joinToString(", ") { c ->
            val cleanCrop = AgriCatalog.compactCropLabel(c.cropName)
            buildString {
                append(cleanCrop)
                if (c.variety.isNotBlank()) append(" (${c.variety})")
                if (c.areaAcres.isNotBlank()) append(" ${c.areaAcres}A")
            }
        }
        val allCatalog = savedProducts + AgriCatalog.products
        val cleanFarmerName = AgriBilingualFormatter.toSmartTitleCase(farmer.fullName)
        val cleanDealerName = AgriBilingualFormatter.toSmartTitleCase(farmer.dealerName)
        val cleanDealerOwner = AgriBilingualFormatter.toSmartTitleCase(dealerOwner)

        return buildString {
            appendLine("*PS Durva Kavach Private Limited*")
            appendLine("*Farmer:* $cleanFarmerName")
            if (farmer.mobileNumber.isNotBlank()) appendLine("*Farmer Mobile:* ${farmer.mobileNumber}")
            if (hierarchyAddress.isNotBlank()) appendLine(hierarchyAddress)
            if (cleanDealerName.isNotBlank() || dealerPhone.isNotBlank()) {
                val dealerText = buildString {
                    if (cleanDealerName.isNotBlank()) append(cleanDealerName)
                    if (cleanDealerOwner.isNotBlank()) append(" ($cleanDealerOwner)")
                    if (dealerPhone.isNotBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append(dealerPhone)
                    }
                }
                appendLine("🏪 $dealerText")
            }
            if (cropsSummary.isNotBlank()) appendLine("*Crops:* $cropsSummary")
            appendLine()

            if (sortedSchedules.isEmpty()) {
                appendLine("No schedule steps recorded yet.")
            } else {
                sortedSchedules.forEachIndexed { idx, sched ->
                    if (idx > 0) {
                        val prev = sortedSchedules[idx - 1]
                        val gap = daysBetweenIso(prev.scheduleDateIso, sched.scheduleDateIso)
                        if (gap > 0L) {
                            val startShort = prev.scheduleDateIso.split("-").let { if (it.size == 3) "${it[2]}/${it[1]}" else prev.scheduleDateIso }
                            val endShort = sched.scheduleDateIso.split("-").let { if (it.size == 3) "${it[2]}/${it[1]}" else sched.scheduleDateIso }
                            appendLine("⏳ Gap $startShort – $endShort ($gap Days)")
                        }
                    }
                    val (shortDate, shortDay) = formatIsoToCompactDateAndShortMarathiDay(sched.scheduleDateIso)
                    val shortMethod = shortScheduleMethodLabel(sched.method)
                    val statusTag = if (sched.isDone) "DONE" else "PENDING"
                    val datePart = if (shortDay.isNotBlank()) "$shortDate ($shortDay)" else shortDate
                    appendLine("*${sched.dayNumber} Days | $datePart | $shortMethod [$statusTag]*")
                    val products = ConsultingJsonCodec.decodeProducts(sched.productsJson)
                    products.forEach { p ->
                        val (enTarget, _) = AgriBilingualFormatter.splitProductBilingualName(p.productName)
                        val matchedCatalog = allCatalog.firstOrNull {
                            it.name.equals(p.productName.trim(), ignoreCase = true) ||
                                it.name.equals(enTarget, ignoreCase = true) ||
                                (it.nameMarathi.isNotBlank() && it.nameMarathi.equals(p.productName.trim(), ignoreCase = true)) ||
                                "${it.name} (${it.nameMarathi})".equals(p.productName.trim(), ignoreCase = true)
                        }
                        val (cleanEn, cleanMr) = if (matchedCatalog != null) {
                            AgriBilingualFormatter.toSmartTitleCase(matchedCatalog.name) to matchedCatalog.nameMarathi
                        } else {
                            AgriBilingualFormatter.splitProductBilingualName(p.productName)
                        }
                        val displayName = when {
                            cleanEn.isNotBlank() && cleanMr.isNotBlank() -> "$cleanEn ($cleanMr)"
                            cleanEn.isNotBlank() -> cleanEn
                            else -> p.productName
                        }
                        val resolvedUnit = p.unit.ifBlank {
                            matchedCatalog?.defaultUnit?.takeIf { it.isNotBlank() } ?: "ml/ltr"
                        }
                        val resolvedCompany = AgriBilingualFormatter.toSmartTitleCase(
                            p.company.ifBlank { matchedCatalog?.company.orEmpty() }
                        )
                        appendLine("• *$displayName* — ${p.dosage} $resolvedUnit")
                        if (resolvedCompany.isNotBlank()) {
                            appendLine("  $resolvedCompany")
                        }
                    }
                    val decodedAdvNote = ConsultingJsonCodec.decodeAdvisoryAndNote(sched.advisoryTip)
                    if (decodedAdvNote.advisory.isNotBlank()) {
                        appendLine("Advisory: ${decodedAdvNote.advisory}")
                    }
                    if (decodedAdvNote.note.isNotBlank()) {
                        appendLine("Note: ${decodedAdvNote.note}")
                    }
                    appendLine()
                }
            }
            appendLine(SCHEDULE_ADVISORY_DISCLAIMER_MR)
        }.trimEnd()
    }

    fun shareScheduleImagesToWhatsApp(
        context: Context,
        uris: List<Uri>,
        farmerName: String,
        farmerPhone: String
    ) {
        if (uris.isEmpty()) return

        val cleanName = AgriBilingualFormatter.toSmartTitleCase(farmerName)
        val caption = "$cleanName — Crop Schedule (PS Durva Kavach Private Limited)"
        val waDigits = normalizeWhatsAppDigits(farmerPhone)
        val baseIntent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uris.first())
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "image/png"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

        val clip = ClipData.newUri(context.contentResolver, "DurvaSchedule", uris.first())
        for (i in 1 until uris.size) {
            clip.addItem(ClipData.Item(uris[i]))
        }
        baseIntent.clipData = clip

        val pm = context.packageManager
        val whatsAppPkg = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
            isPackageInstalled(pm, pkg)
        }

        if (whatsAppPkg != null) {
            val directIntent = Intent(baseIntent).apply {
                `package` = whatsAppPkg
                if (waDigits.isNotBlank()) {
                    putExtra("jid", "$waDigits@s.whatsapp.net")
                }
            }
            if (runCatching { context.startActivity(directIntent) }.isSuccess) {
                return
            }
        }

        val chooser = Intent.createChooser(baseIntent, "Share Schedule Photo via WhatsApp")
        runCatching { context.startActivity(chooser) }
    }

    fun copyAndOpenWhatsAppForFarmer(
        context: Context,
        farmer: CachedFarmerEntity,
        schedules: List<CachedScheduleEntity>,
        savedProducts: List<AgroProductCatalogItem>,
        dealerPhone: String,
        dealerOwner: String
    ) {
        val copyText = formatScheduleCopyText(
            farmer = farmer,
            schedules = schedules,
            savedProducts = savedProducts,
            dealerPhone = dealerPhone,
            dealerOwner = dealerOwner
        )

        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Durva Schedule", copyText))

        val waDigits = normalizeWhatsAppDigits(farmer.mobileNumber)
        val pm = context.packageManager
        val whatsAppPkg = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
            isPackageInstalled(pm, pkg)
        }

        if (waDigits.isNotBlank()) {
            val url = if (copyText.length <= 2200) {
                "https://wa.me/$waDigits?text=${Uri.encode(copyText)}"
            } else {
                "https://wa.me/$waDigits"
            }
            Toast.makeText(
                context,
                if (copyText.length <= 2200) "Schedule copied — opening WhatsApp"
                else "Full schedule copied — paste in WhatsApp chat",
                Toast.LENGTH_SHORT
            ).show()
            val chatIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                if (whatsAppPkg != null) `package` = whatsAppPkg
            }
            if (runCatching { context.startActivity(chatIntent) }.isSuccess) {
                return
            }
        }

        Toast.makeText(context, "Schedule copied", Toast.LENGTH_SHORT).show()
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, copyText)
            if (whatsAppPkg != null) `package` = whatsAppPkg
        }
        if (runCatching { context.startActivity(sendIntent) }.isFailure) {
            runCatching {
                context.startActivity(Intent.createChooser(sendIntent.apply { `package` = null }, "Share Schedule Text"))
            }
        }
    }

    fun normalizeWhatsAppDigits(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        return when {
            digits.length == 10 -> "91$digits"
            digits.length == 11 && digits.startsWith("0") -> "91${digits.drop(1)}"
            digits.length >= 11 -> digits
            else -> ""
        }
    }

    private fun isPackageInstalled(pm: PackageManager, packageName: String): Boolean {
        return runCatching {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(packageName, 0)
            true
        }.getOrDefault(false)
    }

    private fun staticLayout(text: String, paint: TextPaint, width: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(100))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .build()

    private fun drawLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }
}
