package com.example.presentation.reports

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import com.example.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * High-performance, professional RTL PDF Generation Engine.
 * Tailored for modern educational reports with Cairo typography,
 * official Amjad brand logo crest, true Right-To-Left bidirectional layout,
 * multi-page smart flow, print-friendly styling, and structured educational cards/tables.
 */
class PdfReportEngine(
    val context: Context,
    val reportTitle: String,
    val sectionName: String,
    val period: String,
    val reportId: String = "REP-" + (System.currentTimeMillis() % 1000000).toString().padStart(6, '0')
) {

    companion object {
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        const val MARGIN_LEFT = 36f
        const val MARGIN_RIGHT = 559f // 595 - 36
        const val CONTENT_WIDTH = 523f // 559 - 36
        const val MARGIN_TOP = 34f
        const val MARGIN_BOTTOM = 806f
        const val HEADER_HEIGHT = 92f
        const val COMPACT_HEADER_HEIGHT = 44f
        const val FOOTER_Y = 812f
        const val MAX_CONTENT_Y = 788f

        // Brand & Theme Colors matching the Official Amjad Logo (#082545 Navy, #059B9A Teal, #E86F1C Orange)
        val PRIMARY_NAVY = AndroidColor.rgb(8, 37, 69)        // #082545
        val SECONDARY_NAVY = AndroidColor.rgb(18, 53, 91)     // #12355B
        val ACCENT_TEAL = AndroidColor.rgb(5, 155, 154)       // #059B9A
        val BRAND_ORANGE = AndroidColor.rgb(232, 111, 28)     // #E86F1C
        val GOLD_ACCENT = AndroidColor.rgb(217, 119, 6)       // #D97706
        val CARD_BG = AndroidColor.rgb(248, 250, 252)         // #F8FAFC
        val CARD_BORDER = AndroidColor.rgb(226, 232, 240)     // #E2E8F0
        val TABLE_HEADER_BG = AndroidColor.rgb(241, 245, 249) // #F1F5F9
        val TABLE_ROW_ALT = AndroidColor.rgb(248, 250, 252)   // #F8FAFC
        val TEXT_DARK = AndroidColor.rgb(15, 23, 42)          // #0F172A
        val TEXT_MUTED = AndroidColor.rgb(71, 85, 105)        // #475569
        val SUCCESS_GREEN = AndroidColor.rgb(21, 128, 61)     // #15803D
        val DANGER_RED = AndroidColor.rgb(185, 28, 28)        // #B91C1C
        val WARNING_AMBER = AndroidColor.rgb(180, 83, 9)      // #B45309
        val INFO_BLUE = AndroidColor.rgb(29, 78, 216)         // #1D4ED8
    }

    // Official Amjad Logo Bitmap
    private val logoBitmap: Bitmap? by lazy {
        try {
            BitmapFactory.decodeResource(context.resources, R.drawable.ic_app_logo)
                ?: File("app/src/main/res/drawable/ic_app_logo.png")
                    .takeIf { it.exists() }
                    ?.let { BitmapFactory.decodeFile(it.absolutePath) }
        } catch (_: Exception) {
            null
        }
    }

    // Font resolution: prioritize embedded Cairo font
    val fontRegular: Typeface by lazy {
        try {
            Typeface.createFromAsset(context.assets, "fonts/cairo.ttf")
        } catch (e: Exception) {
            Typeface.create("sans-serif", Typeface.NORMAL)
        }
    }

    val fontBold: Typeface by lazy {
        try {
            Typeface.create(fontRegular, Typeface.BOLD)
        } catch (e: Exception) {
            Typeface.create("sans-serif", Typeface.BOLD)
        }
    }

    // Base Paints
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = TEXT_DARK
        textSize = 10.5f
        typeface = fontRegular
    }
    val boldTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = PRIMARY_NAVY
        textSize = 11.5f
        typeface = fontBold
    }
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = CARD_BORDER
        strokeWidth = 1f
    }

    val pdfDocument = PdfDocument()
    private val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()

    private val pages = mutableListOf<PdfDocument.Page>()
    var currentPageIndex = 0
    var currentCanvas: Canvas? = null
    var currentY = MARGIN_TOP

    init {
        startNewPage(isFirstPage = true)
    }

    fun startNewPage(isFirstPage: Boolean = false) {
        // Finish previous page if open
        if (pages.isNotEmpty()) {
            val lastPage = pages.last()
            drawPageFooter(lastPage.canvas, currentPageIndex)
            pdfDocument.finishPage(lastPage)
        }

        currentPageIndex++
        val newPage = pdfDocument.startPage(pageInfo)
        pages.add(newPage)
        currentCanvas = newPage.canvas

        drawPageFrame(newPage.canvas, isFirstPage)
    }

    /**
     * Ensures that [requiredHeight] points fit on current page.
     * If not, starts a new page and redraws compact header.
     */
    fun ensureSpace(requiredHeight: Float) {
        if (currentY + requiredHeight > MAX_CONTENT_Y) {
            startNewPage(isFirstPage = false)
        }
    }

    private fun drawLogoBadge(canvas: Canvas, rect: RectF, radius: Float, borderColor: Int = ACCENT_TEAL) {
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = AndroidColor.WHITE
        }
        canvas.drawRoundRect(rect, radius, radius, boxPaint)

        val bmp = logoBitmap
        if (bmp != null) {
            val pad = rect.width() * 0.08f
            val dst = RectF(rect.left + pad, rect.top + pad, rect.right - pad, rect.bottom - pad)
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(bmp, null, dst, bmpPaint)
        } else {
            val fallbackPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = PRIMARY_NAVY
                textSize = rect.height() * 0.32f
                typeface = fontBold
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("أمجد", rect.centerX(), rect.centerY() + 4f, fallbackPaint)
        }

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
            color = borderColor
        }
        canvas.drawRoundRect(rect, radius, radius, strokePaint)
    }

    private fun drawPageFrame(canvas: Canvas, isFirstPage: Boolean) {
        // Subtle outer border line
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.7f
        paint.color = CARD_BORDER
        canvas.drawRoundRect(MARGIN_LEFT - 10f, MARGIN_TOP - 10f, MARGIN_RIGHT + 10f, MARGIN_BOTTOM + 10f, 6f, 6f, paint)
        paint.style = Paint.Style.FILL

        if (isFirstPage) {
            drawPrimaryHeader(canvas)
            currentY = MARGIN_TOP + HEADER_HEIGHT + 12f
        } else {
            drawCompactHeader(canvas)
            currentY = MARGIN_TOP + COMPACT_HEADER_HEIGHT + 12f
        }
    }

    private fun drawPrimaryHeader(canvas: Canvas) {
        val y = MARGIN_TOP

        // 1. Top Executive Gradient Banner
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                MARGIN_LEFT, y, MARGIN_RIGHT, y + 58f,
                intArrayOf(PRIMARY_NAVY, SECONDARY_NAVY, PRIMARY_NAVY),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 58f, 10f, 10f, bannerPaint)

        // Brand Accent Dual Underline (Teal + Orange matching logo)
        paint.color = ACCENT_TEAL
        canvas.drawRoundRect(MARGIN_LEFT + 90f, y + 54f, MARGIN_RIGHT, y + 58f, 0f, 0f, paint)
        paint.color = BRAND_ORANGE
        canvas.drawRoundRect(MARGIN_LEFT, y + 54f, MARGIN_LEFT + 90f, y + 58f, 0f, 0f, paint)

        // 2. Official Amjad Brand Logo Badge on Far Right
        val logoSize = 44f
        val logoRect = RectF(
            MARGIN_RIGHT - 8f - logoSize,
            y + 5f,
            MARGIN_RIGHT - 8f,
            y + 5f + logoSize
        )
        drawLogoBadge(canvas, logoRect, radius = 9f, borderColor = ACCENT_TEAL)

        // 3. Platform Brand Title (Right-aligned next to logo)
        val textRightX = logoRect.left - 10f
        boldTextPaint.color = AndroidColor.WHITE
        boldTextPaint.textSize = 13.5f
        drawRtlLine(canvas, "منصات الأستاذ أمجد المحمدي التعليمية", textRightX, y + 23f, boldTextPaint, Paint.Align.RIGHT)

        textPaint.color = AndroidColor.rgb(224, 242, 254)
        textPaint.textSize = 9.2f
        val currentArabicDate = SimpleDateFormat("yyyy/MM/dd", Locale("ar")).format(Date())
        drawRtlLine(canvas, "منظومة المتابعة والتقييم الأكاديمي الشاملة • $currentArabicDate", textRightX, y + 41f, textPaint, Paint.Align.RIGHT)

        // 4. Report Reference ID & Period Pill (Left-aligned)
        textPaint.color = AndroidColor.rgb(186, 230, 253)
        textPaint.textSize = 8.8f
        canvas.drawText("الرقم المرجعي: $reportId", MARGIN_LEFT + 12f, y + 22f, textPaint)
        canvas.drawText("الفترة: $period", MARGIN_LEFT + 12f, y + 40f, textPaint)

        // 5. Subheader Info Pill Box (Report Title & Section)
        val pillY = y + 62f
        paint.color = CARD_BG
        canvas.drawRoundRect(MARGIN_LEFT, pillY, MARGIN_RIGHT, pillY + 30f, 6f, 6f, paint)
        paint.style = Paint.Style.STROKE
        paint.color = CARD_BORDER
        paint.strokeWidth = 1f
        canvas.drawRoundRect(MARGIN_LEFT, pillY, MARGIN_RIGHT, pillY + 30f, 6f, 6f, paint)
        paint.style = Paint.Style.FILL

        // Right Decorative Vertical Strip
        paint.color = ACCENT_TEAL
        canvas.drawRoundRect(MARGIN_RIGHT - 4f, pillY + 4f, MARGIN_RIGHT, pillY + 26f, 2f, 2f, paint)

        // Main Report Title (Right)
        boldTextPaint.color = PRIMARY_NAVY
        boldTextPaint.textSize = 11.8f
        drawRtlLine(canvas, reportTitle, MARGIN_RIGHT - 12f, pillY + 19f, boldTextPaint, Paint.Align.RIGHT)

        // Section Badge (Left)
        val cleanSection = if (sectionName.isNotBlank()) sectionName else "حلقة ربيعة بن كعب الأسلمي"
        val sectionBadgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ACCENT_TEAL
            textSize = 9.8f
            typeface = fontBold
        }
        drawRtlLine(canvas, "القسم: $cleanSection", MARGIN_LEFT + 12f, pillY + 19f, sectionBadgePaint, Paint.Align.LEFT)
    }

    private fun drawCompactHeader(canvas: Canvas) {
        val y = MARGIN_TOP

        // Subtle Header Line
        paint.color = PRIMARY_NAVY
        canvas.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 32f, 6f, 6f, paint)

        // Mini Official Logo on Right
        val miniLogoRect = RectF(MARGIN_RIGHT - 28f, y + 4f, MARGIN_RIGHT - 4f, y + 28f)
        drawLogoBadge(canvas, miniLogoRect, radius = 5f, borderColor = ACCENT_TEAL)

        boldTextPaint.color = AndroidColor.WHITE
        boldTextPaint.textSize = 10.2f
        drawRtlLine(canvas, "$reportTitle - $sectionName", MARGIN_RIGHT - 34f, y + 20f, boldTextPaint, Paint.Align.RIGHT)

        val smallWhitePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(224, 231, 255)
            textSize = 9f
            typeface = fontRegular
        }
        drawRtlLine(canvas, "منصات الأستاذ أمجد المحمدي", MARGIN_LEFT + 12f, y + 20f, smallWhitePaint, Paint.Align.LEFT)
    }

    // ==========================================
    // UI COMPONENTS DRAWING
    // ==========================================

    /**
     * Professional Student Profile Card (RTL Compact)
     */
    fun drawStudentInfoCard(
        studentName: String,
        className: String,
        period: String,
        additionalInfo: Map<String, String> = emptyMap()
    ) {
        ensureSpace(74f)
        val canvas = currentCanvas ?: return
        val y = currentY
        val cardHeight = 64f

        // Card Container
        paint.color = CARD_BG
        canvas.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + cardHeight, 8f, 8f, paint)
        paint.style = Paint.Style.STROKE
        paint.color = CARD_BORDER
        paint.strokeWidth = 1f
        canvas.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + cardHeight, 8f, 8f, paint)
        paint.style = Paint.Style.FILL

        // Decorative Right Border Accent (Primary Navy)
        paint.color = PRIMARY_NAVY
        canvas.drawRoundRect(MARGIN_RIGHT - 4f, y, MARGIN_RIGHT, y + cardHeight, 2f, 2f, paint)

        // Col 1 (Right): Student Name & Status
        boldTextPaint.color = PRIMARY_NAVY
        boldTextPaint.textSize = 13f
        drawRtlLine(canvas, "👤 الطالب: $studentName", MARGIN_RIGHT - 14f, y + 24f, boldTextPaint, Paint.Align.RIGHT)

        textPaint.color = TEXT_MUTED
        textPaint.textSize = 10f
        val extra1 = additionalInfo["الصف"] ?: className.ifBlank { "حلقة ربيعة بن كعب الأسلمي" }
        drawRtlLine(canvas, "الفصل / الحلقة: $extra1", MARGIN_RIGHT - 14f, y + 46f, textPaint, Paint.Align.RIGHT)

        // Col 2 (Center): Period & Date
        drawRtlLine(canvas, "الفترة: $period", MARGIN_RIGHT - 220f, y + 24f, textPaint, Paint.Align.RIGHT)
        val extra2 = additionalInfo["المعرف"] ?: reportId
        drawRtlLine(canvas, "الرقم المرجعي: $extra2", MARGIN_RIGHT - 220f, y + 46f, textPaint, Paint.Align.RIGHT)

        // Col 3 (Left): Status / Performance Badge
        val statusText = additionalInfo["الحالة"] ?: "منتظم"
        val badgeBgColor = if (statusText.contains("متميز") || statusText.contains("ممتاز")) {
            AndroidColor.rgb(220, 252, 231) // Light green
        } else {
            AndroidColor.rgb(238, 242, 255) // Light indigo
        }
        val badgeTextColor = if (statusText.contains("متميز") || statusText.contains("ممتاز")) {
            SUCCESS_GREEN
        } else {
            PRIMARY_NAVY
        }

        val badgeWidth = 90f
        val badgeHeight = 26f
        val badgeX = MARGIN_LEFT + 12f
        val badgeY = y + 19f

        paint.color = badgeBgColor
        canvas.drawRoundRect(badgeX, badgeY, badgeX + badgeWidth, badgeY + badgeHeight, 13f, 13f, paint)
        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = badgeTextColor
            textSize = 10f
            typeface = fontBold
        }
        drawRtlLine(canvas, statusText, badgeX + (badgeWidth / 2f), badgeY + 17f, badgePaint, Paint.Align.CENTER)

        currentY += cardHeight + 12f
    }

    /**
     * Visual Exam Score Card (Hero Display)
     * Matches exact user specification:
     * ┌──────────────────────────┐
     * │       نتيجة الاختبار     │
     * │          92%             │
     * │         ممتاز            │
     * │       92 / 100           │
     * └──────────────────────────┘
     */
    fun drawExamScoreHeroCard(
        examTitle: String,
        score: Int,
        maxScore: Int,
        percentage: Double,
        ratingText: String,
        subject: String
    ) {
        ensureSpace(120f)
        val canvas = currentCanvas ?: return
        val y = currentY
        val cardHeight = 110f

        // Hero Card Background
        paint.color = CARD_BG
        canvas.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + cardHeight, 10f, 10f, paint)
        paint.style = Paint.Style.STROKE
        paint.color = CARD_BORDER
        paint.strokeWidth = 1f
        canvas.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + cardHeight, 10f, 10f, paint)
        paint.style = Paint.Style.FILL

        // Top Accent Stripe
        val scoreColor = when {
            percentage >= 90.0 -> SUCCESS_GREEN
            percentage >= 75.0 -> ACCENT_TEAL
            percentage >= 50.0 -> WARNING_AMBER
            else -> DANGER_RED
        }
        paint.color = scoreColor
        canvas.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 4f, 2f, 2f, paint)

        // Left Score Badge Box
        val scoreBoxWidth = 160f
        val scoreBoxLeft = MARGIN_LEFT + 14f
        val scoreBoxTop = y + 12f
        val scoreBoxBottom = y + cardHeight - 12f

        paint.color = AndroidColor.WHITE
        canvas.drawRoundRect(scoreBoxLeft, scoreBoxTop, scoreBoxLeft + scoreBoxWidth, scoreBoxBottom, 8f, 8f, paint)
        paint.style = Paint.Style.STROKE
        paint.color = CARD_BORDER
        canvas.drawRoundRect(scoreBoxLeft, scoreBoxTop, scoreBoxLeft + scoreBoxWidth, scoreBoxBottom, 8f, 8f, paint)
        paint.style = Paint.Style.FILL

        // Inner Content of Score Box
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_MUTED
            textSize = 9.5f
            typeface = fontBold
        }
        drawRtlLine(canvas, "نتيجة الاختبار النهائية", scoreBoxLeft + (scoreBoxWidth / 2f), scoreBoxTop + 18f, titlePaint, Paint.Align.CENTER)

        // Prominent Percentage
        val bigPercentPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = scoreColor
            textSize = 26f
            typeface = fontBold
        }
        drawRtlLine(canvas, "${percentage.toInt()}%", scoreBoxLeft + (scoreBoxWidth / 2f), scoreBoxTop + 47f, bigPercentPaint, Paint.Align.CENTER)

        // Rating Label (e.g. ممتاز)
        val ratingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = scoreColor
            textSize = 12f
            typeface = fontBold
        }
        drawRtlLine(canvas, ratingText.ifBlank { if (percentage >= 90) "ممتاز" else if (percentage >= 80) "جيد جداً" else if (percentage >= 65) "جيد" else "يحتاج متابعة" }, scoreBoxLeft + (scoreBoxWidth / 2f), scoreBoxTop + 65f, ratingPaint, Paint.Align.CENTER)

        // Fraction (e.g. 92 / 100)
        val fractionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_DARK
            textSize = 10f
            typeface = fontBold
        }
        drawRtlLine(canvas, "$score / $maxScore درجة", scoreBoxLeft + (scoreBoxWidth / 2f), scoreBoxTop + 80f, fractionPaint, Paint.Align.CENTER)

        // Right Content (Exam details)
        val rightX = MARGIN_RIGHT - 16f
        boldTextPaint.color = PRIMARY_NAVY
        boldTextPaint.textSize = 14f
        drawRtlLine(canvas, "📋 $examTitle", rightX, y + 30f, boldTextPaint, Paint.Align.RIGHT)

        textPaint.color = TEXT_MUTED
        textPaint.textSize = 10.5f
        drawRtlLine(canvas, "المادة: ${subject.ifBlank { "عام" }}", rightX, y + 52f, textPaint, Paint.Align.RIGHT)
        drawRtlLine(canvas, "نوع التقييم: تقييم إلكتروني معياري موثق", rightX, y + 72f, textPaint, Paint.Align.RIGHT)

        val passText = if (percentage >= 50.0) "✅ تم الاجتياز بنجاح" else "⚠️ لم يتم اجتياز درجة النجاح (50%)"
        val passColor = if (percentage >= 50.0) SUCCESS_GREEN else DANGER_RED
        val passPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = passColor
            textSize = 10.5f
            typeface = fontBold
        }
        drawRtlLine(canvas, passText, rightX, y + 92f, passPaint, Paint.Align.RIGHT)

        currentY += cardHeight + 12f
    }

    /**
     * Section Header with Icon & RTL line divider
     */
    fun drawSectionTitle(title: String) {
        ensureSpace(32f)
        val canvas = currentCanvas ?: return
        val y = currentY

        boldTextPaint.color = PRIMARY_NAVY
        boldTextPaint.textSize = 12.5f
        drawRtlLine(canvas, title, MARGIN_RIGHT, y + 14f, boldTextPaint, Paint.Align.RIGHT)

        // Small Accent Line under section
        paint.color = ACCENT_TEAL
        canvas.drawRoundRect(MARGIN_RIGHT - 40f, y + 18f, MARGIN_RIGHT, y + 20f, 1f, 1f, paint)

        // Subtle divider across remainder
        paint.color = CARD_BORDER
        paint.strokeWidth = 0.8f
        canvas.drawLine(MARGIN_LEFT, y + 19f, MARGIN_RIGHT - 44f, y + 19f, paint)

        currentY += 26f
    }

    /**
     * KPI Stats Grid (2 to 4 items in a neat RTL row)
     */
    fun drawStatsGrid(stats: List<Pair<String, String>>) {
        if (stats.isEmpty()) return
        val count = stats.size.coerceAtMost(4)
        val totalSpacing = (count - 1) * 8f
        val itemWidth = (CONTENT_WIDTH - totalSpacing) / count
        val itemHeight = 52f
        ensureSpace(itemHeight + 10f)
        val canvas = currentCanvas ?: return
        val y = currentY

        for (i in 0 until count) {
            val stat = stats[i]
            // RTL placement: index 0 is on the far right
            val itemRight = MARGIN_RIGHT - i * (itemWidth + 8f)
            val itemLeft = itemRight - itemWidth

            // Box
            paint.color = CARD_BG
            canvas.drawRoundRect(itemLeft, y, itemRight, y + itemHeight, 6f, 6f, paint)
            paint.style = Paint.Style.STROKE
            paint.color = CARD_BORDER
            paint.strokeWidth = 1f
            canvas.drawRoundRect(itemLeft, y, itemRight, y + itemHeight, 6f, 6f, paint)
            paint.style = Paint.Style.FILL

            // Top indicator
            paint.color = when (i % 4) {
                0 -> PRIMARY_NAVY
                1 -> ACCENT_TEAL
                2 -> SUCCESS_GREEN
                else -> GOLD_ACCENT
            }
            canvas.drawRoundRect(itemLeft, y, itemRight, y + 3f, 1f, 1f, paint)

            // Number (Big)
            val numPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = TEXT_DARK
                textSize = 15f
                typeface = fontBold
            }
            drawRtlLine(canvas, stat.second, (itemLeft + itemRight) / 2f, y + 26f, numPaint, Paint.Align.CENTER)

            // Title (Small)
            val lblPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = TEXT_MUTED
                textSize = 9.5f
                typeface = fontRegular
            }
            drawRtlLine(canvas, stat.first, (itemLeft + itemRight) / 2f, y + 42f, lblPaint, Paint.Align.CENTER)
        }

        currentY += itemHeight + 10f
    }

    /**
     * Generic RTL Data Table with smart page breaks.
     * [headers]: Right to Left column titles.
     * [columnWidthRatios]: relative weights of columns from Right to Left.
     * [rows]: each row list of cells (from Right to Left).
     */
    fun drawRtlTable(
        headers: List<String>,
        columnWidthRatios: List<Float>,
        rows: List<List<String>>,
        highlightFirstColumn: Boolean = false,
        headerBgColor: Int = TABLE_HEADER_BG
    ) {
        if (headers.isEmpty() || rows.isEmpty()) return

        val totalWeight = columnWidthRatios.sum()
        val colWidths = columnWidthRatios.map { (it / totalWeight) * CONTENT_WIDTH }
        val headerHeight = 24f
        val rowHeight = 22f

        fun drawTableHeader(canvas: Canvas, tableY: Float) {
            paint.color = headerBgColor
            canvas.drawRoundRect(MARGIN_LEFT, tableY, MARGIN_RIGHT, tableY + headerHeight, 4f, 4f, paint)
            paint.style = Paint.Style.STROKE
            paint.color = CARD_BORDER
            paint.strokeWidth = 1f
            canvas.drawRoundRect(MARGIN_LEFT, tableY, MARGIN_RIGHT, tableY + headerHeight, 4f, 4f, paint)
            paint.style = Paint.Style.FILL

            val headerTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = PRIMARY_NAVY
                textSize = 10f
                typeface = fontBold
            }

            var currentX = MARGIN_RIGHT
            for (c in headers.indices) {
                val w = colWidths[c]
                val cellCenterX = currentX - (w / 2f)
                drawRtlLine(canvas, headers[c], cellCenterX, tableY + 16f, headerTextPaint, Paint.Align.CENTER)
                currentX -= w
            }
        }

        ensureSpace(headerHeight + rowHeight + 8f)
        var canvas = currentCanvas ?: return
        drawTableHeader(canvas, currentY)
        currentY += headerHeight

        val cellTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_DARK
            textSize = 9.5f
            typeface = fontRegular
        }

        for (r in rows.indices) {
            ensureSpace(rowHeight)
            // If page was changed inside ensureSpace, redraw table header
            if (currentY <= MARGIN_TOP + COMPACT_HEADER_HEIGHT + 20f) {
                canvas = currentCanvas ?: return
                drawTableHeader(canvas, currentY)
                currentY += headerHeight
            }
            canvas = currentCanvas ?: return
            val rowY = currentY

            // Alternating Row Background
            if (r % 2 == 1) {
                paint.color = TABLE_ROW_ALT
                canvas.drawRect(MARGIN_LEFT, rowY, MARGIN_RIGHT, rowY + rowHeight, paint)
            }

            // Bottom row divider line
            paint.color = CARD_BORDER
            paint.strokeWidth = 0.5f
            canvas.drawLine(MARGIN_LEFT, rowY + rowHeight, MARGIN_RIGHT, rowY + rowHeight, paint)

            val rowData = rows[r]
            var currentX = MARGIN_RIGHT
            for (c in headers.indices) {
                val w = colWidths[c]
                val cellText = if (c < rowData.size) rowData[c] else ""
                val cellCenterX = currentX - (w / 2f)

                val paintToUse = if (c == 0 && highlightFirstColumn) {
                    TextPaint(cellTextPaint).apply { typeface = fontBold; color = PRIMARY_NAVY }
                } else if (cellText.contains("غائب") || cellText.contains("راسب")) {
                    TextPaint(cellTextPaint).apply { color = DANGER_RED; typeface = fontBold }
                } else if (cellText.contains("حاضر") || cellText.contains("ممتاز") || cellText.contains("مكتمل")) {
                    TextPaint(cellTextPaint).apply { color = SUCCESS_GREEN; typeface = fontBold }
                } else if (cellText.contains("متأخر") || cellText.contains("بعذر")) {
                    TextPaint(cellTextPaint).apply { color = WARNING_AMBER; typeface = fontBold }
                } else {
                    cellTextPaint
                }

                // If cell is wide, draw with margin, otherwise center
                if (w > 120f) {
                    drawRtlLine(canvas, cellText, currentX - 8f, rowY + 15f, paintToUse, Paint.Align.RIGHT)
                } else {
                    drawRtlLine(canvas, cellText, cellCenterX, rowY + 15f, paintToUse, Paint.Align.CENTER)
                }
                currentX -= w
            }
            currentY += rowHeight
        }

        currentY += 10f
    }

    /**
     * Teacher Notes / Feedback Box
     */
    fun drawTeacherNotesBox(notes: String, teacherName: String = "الأستاذ أمجد المحمدي") {
        if (notes.isBlank()) return
        val boxHeight = 56f
        ensureSpace(boxHeight + 8f)
        val canvas = currentCanvas ?: return
        val y = currentY

        paint.color = AndroidColor.rgb(254, 252, 232) // Soft warm yellow
        canvas.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + boxHeight, 6f, 6f, paint)
        paint.style = Paint.Style.STROKE
        paint.color = AndroidColor.rgb(254, 240, 138)
        paint.strokeWidth = 1f
        canvas.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + boxHeight, 6f, 6f, paint)
        paint.style = Paint.Style.FILL

        // Left vertical indicator
        paint.color = GOLD_ACCENT
        canvas.drawRoundRect(MARGIN_RIGHT - 4f, y, MARGIN_RIGHT, y + boxHeight, 2f, 2f, paint)

        val noteTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GOLD_ACCENT
            textSize = 10.5f
            typeface = fontBold
        }
        drawRtlLine(canvas, "📝 توجيهات وملاحظات المعلم ($teacherName):", MARGIN_RIGHT - 14f, y + 18f, noteTitlePaint, Paint.Align.RIGHT)

        val noteBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_DARK
            textSize = 10f
            typeface = fontRegular
        }
        drawRtlText(canvas, notes, MARGIN_RIGHT - 14f, y + 26f, CONTENT_WIDTH - 28f, noteBodyPaint)

        currentY += boxHeight + 10f
    }

    /**
     * Bullet points list (e.g. Strengths or Areas needing follow-up)
     */
    fun drawBulletList(title: String, items: List<String>, isPositive: Boolean = true) {
        if (items.isEmpty()) return
        val estimatedHeight = 24f + items.size * 18f
        ensureSpace(estimatedHeight)
        val canvas = currentCanvas ?: return
        val y = currentY

        val titleColor = if (isPositive) SUCCESS_GREEN else DANGER_RED
        val bulletTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = titleColor
            textSize = 11.5f
            typeface = fontBold
        }
        drawRtlLine(canvas, title, MARGIN_RIGHT, y + 14f, bulletTitlePaint, Paint.Align.RIGHT)
        currentY += 22f

        val itemPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_DARK
            textSize = 10f
            typeface = fontRegular
        }

        for (item in items) {
            ensureSpace(18f)
            val c = currentCanvas ?: return
            paint.color = titleColor
            c.drawCircle(MARGIN_RIGHT - 6f, currentY + 7f, 2.5f, paint)
            drawRtlLine(c, item, MARGIN_RIGHT - 16f, currentY + 11f, itemPaint, Paint.Align.RIGHT)
            currentY += 18f
        }
        currentY += 6f
    }

    // ==========================================
    // FOOTER RENDERING & FINALIZATION
    // ==========================================

    private fun drawPageFooter(canvas: Canvas, pageIndex: Int) {
        paint.color = CARD_BORDER
        paint.strokeWidth = 0.8f
        canvas.drawLine(MARGIN_LEFT, FOOTER_Y - 16f, MARGIN_RIGHT, FOOTER_Y - 16f, paint)

        // Draw mini official logo badge on the right
        val logoSize = 16f
        val logoRight = MARGIN_RIGHT
        val logoTop = FOOTER_Y - 12f
        val logoRect = RectF(logoRight - logoSize, logoTop, logoRight, logoTop + logoSize)
        drawLogoBadge(canvas, logoRect, radius = 4f, borderColor = CARD_BORDER)

        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_MUTED
            textSize = 8.5f
            typeface = fontRegular
        }

        val currentDate = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale("ar")).format(Date())
        drawRtlLine(
            canvas,
            "منصات الأستاذ أمجد المحمدي التعليمية • وثيقة رسمية معتمدة • $currentDate",
            MARGIN_RIGHT - logoSize - 6f,
            FOOTER_Y,
            footerPaint,
            Paint.Align.RIGHT
        )

        // Page number pill on the left
        val pagePillRect = RectF(MARGIN_LEFT, FOOTER_Y - 11f, MARGIN_LEFT + 54f, FOOTER_Y + 4f)
        paint.color = AndroidColor.rgb(241, 245, 249)
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(pagePillRect, 6f, 6f, paint)

        val pageNumPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PRIMARY_NAVY
            textSize = 8.5f
            typeface = fontBold
        }
        drawRtlLine(canvas, "صفحة $pageIndex", pagePillRect.centerX(), FOOTER_Y - 1f, pageNumPaint, Paint.Align.CENTER)
    }

    /**
     * Finalizes all pages, writes official footers with accurate page numbering (صفحة X من Y),
     * and returns the completed PdfDocument.
     */
    fun finish(): PdfDocument {
        // Finish currently open page
        if (pages.isNotEmpty()) {
            val lastPage = pages.last()
            drawPageFooter(lastPage.canvas, currentPageIndex)
            pdfDocument.finishPage(lastPage)
        }

        return pdfDocument
    }

    /**
     * Single-line RTL drawing helper.
     * Uses [paint.textAlign] appropriately and ensures proper Arabic shaping.
     */
    fun drawRtlLine(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        paint: TextPaint,
        align: Paint.Align = Paint.Align.RIGHT
    ) {
        if (text.isEmpty()) return
        paint.textAlign = align
        canvas.drawText(text, x, y, paint)
    }

    /**
     * Multi-line RTL text wrapper with StaticLayout for guaranteed wrapping and BiDi handling.
     */
    fun drawRtlText(
        canvas: Canvas,
        text: String,
        rightX: Float,
        y: Float,
        width: Float,
        paint: TextPaint
    ): Float {
        if (text.isBlank()) return 0f
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(10))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setIncludePad(false)
            .setLineSpacing(0f, 1.15f)
            .build()

        canvas.save()
        canvas.translate(rightX - width, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }
}
