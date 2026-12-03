package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.R
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Native PDF generator & sharer for student/teacher reports using Android's native
 * PdfDocument and Canvas, compliant with A4 dimensions (595 x 842 pt).
 */
object PdfReportExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_HORIZONTAL = 36f
    private const val MARGIN_VERTICAL = 40f

    // Theme Colors
    private val COLOR_PRIMARY = Color.rgb(8, 37, 69)         // Official Amjad Deep Navy
    private val COLOR_ACCENT = Color.rgb(5, 155, 154)        // Official Amjad Teal
    private val COLOR_CARD_BG = Color.rgb(248, 250, 252)     // Slate-50
    private val COLOR_CARD_BORDER = Color.rgb(226, 232, 240) // Slate-200
    private val COLOR_TEXT_PRIMARY = Color.rgb(15, 23, 42)   // Slate-900
    private val COLOR_TEXT_MUTED = Color.rgb(100, 116, 139)  // Slate-500
    private val COLOR_SUCCESS = Color.rgb(22, 163, 74)       // Green-600
    private val COLOR_ROW_ALT = Color.rgb(241, 245, 249)     // Slate-100

    data class ReportItem(
        val label: String,
        val value: String,
        val note: String = ""
    )

    data class ReportPayload(
        val institutionName: String = "منصات الأستاذ أمجد المحمدي التعليمية",
        val teacherName: String = "الأستاذ أمجد المحمدي",
        val academicYear: String = "1447 / 1448 هـ",
        val studentName: String,
        val gradeOrClass: String,
        val dateOrPeriod: String,
        val summaryMetrics: List<ReportItem> = emptyList(),
        val subjectScores: List<ReportItem> = emptyList(),
        val teacherNotes: String = ""
    )

    /**
     * Generates a clean, professional A4 PDF report and saves it into context.cacheDir/reports/
     */
    fun generateReportPdf(
        context: Context,
        payload: ReportPayload
    ): File? {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)

        // Background
        canvas.drawColor(Color.WHITE)

        var currentY = MARGIN_VERTICAL

        // 1. Header Banner & Institution Name with Official Amjad Logo
        paint.color = COLOR_PRIMARY
        paint.style = Paint.Style.FILL
        val headerRect = RectF(MARGIN_HORIZONTAL, currentY, PAGE_WIDTH - MARGIN_HORIZONTAL, currentY + 76f)
        canvas.drawRoundRect(headerRect, 12f, 12f, paint)

        // Accent strip (Teal + Orange highlight)
        paint.color = COLOR_ACCENT
        val accentRect = RectF(MARGIN_HORIZONTAL, currentY + 71f, PAGE_WIDTH - MARGIN_HORIZONTAL, currentY + 76f)
        canvas.drawRoundRect(accentRect, 4f, 4f, paint)

        paint.color = Color.rgb(232, 111, 28) // Brand orange highlight
        canvas.drawRect(PAGE_WIDTH - MARGIN_HORIZONTAL - 130f, currentY + 71f, PAGE_WIDTH - MARGIN_HORIZONTAL, currentY + 76f, paint)

        // Draw Official Logo Crest on Right
        val logoRight = PAGE_WIDTH - MARGIN_HORIZONTAL - 12f
        val logoSize = 52f
        val logoLeft = logoRight - logoSize
        val logoTop = currentY + 10f
        val logoCrestRect = RectF(logoLeft, logoTop, logoRight, logoTop + logoSize)
        paint.color = Color.WHITE
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(logoCrestRect, 10f, 10f, paint)

        paint.color = COLOR_ACCENT
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.2f
        canvas.drawRoundRect(logoCrestRect, 10f, 10f, paint)
        paint.style = Paint.Style.FILL

        try {
            val bmp = BitmapFactory.decodeResource(context.resources, R.drawable.ic_app_logo)
            if (bmp != null) {
                val src = Rect(0, 0, bmp.width, bmp.height)
                val dst = RectF(logoLeft + 4f, logoTop + 4f, logoRight - 4f, logoTop + logoSize - 4f)
                canvas.drawBitmap(bmp, src, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            }
        } catch (_: Exception) {}

        val textRightX = logoLeft - 12f

        // Header Titles (Arabic RTL aligned)
        paint.color = Color.WHITE
        paint.textSize = 16.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText(payload.institutionName, textRightX, currentY + 30f, paint)

        paint.textSize = 11.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.color = Color.rgb(224, 242, 254)
        canvas.drawText("تقرير الأداء الأكاديمي الشامل والمتابعة الفردية", textRightX, currentY + 52f, paint)

        val dateStr = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault()).format(Date())
        paint.textAlign = Paint.Align.LEFT
        paint.textSize = 10f
        paint.color = Color.rgb(203, 213, 225)
        canvas.drawText("تاريخ الإصدار: $dateStr", MARGIN_HORIZONTAL + 16f, currentY + 42f, paint)

        currentY += 90f

        // 2. Student Info Card
        paint.color = COLOR_CARD_BG
        paint.style = Paint.Style.FILL
        val infoRect = RectF(MARGIN_HORIZONTAL, currentY, PAGE_WIDTH - MARGIN_HORIZONTAL, currentY + 68f)
        canvas.drawRoundRect(infoRect, 10f, 10f, paint)

        paint.color = COLOR_CARD_BORDER
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        canvas.drawRoundRect(infoRect, 10f, 10f, paint)

        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.RIGHT
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 13f
        paint.color = COLOR_PRIMARY
        canvas.drawText("اسم الطالب: ${payload.studentName}", PAGE_WIDTH - MARGIN_HORIZONTAL - 16f, currentY + 28f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 11f
        paint.color = COLOR_TEXT_MUTED
        canvas.drawText("الصف / الحلقة: ${payload.gradeOrClass}", PAGE_WIDTH - MARGIN_HORIZONTAL - 16f, currentY + 50f, paint)

        paint.textAlign = Paint.Align.LEFT
        paint.color = COLOR_ACCENT
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("الفترة: ${payload.dateOrPeriod}", MARGIN_HORIZONTAL + 16f, currentY + 38f, paint)

        currentY += 82f

        // 3. Summary / Attendance Metrics (if present)
        if (payload.summaryMetrics.isNotEmpty()) {
            paint.textAlign = Paint.Align.RIGHT
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 13f
            paint.color = COLOR_PRIMARY
            canvas.drawText("ملخص الحضور والمواظبة", PAGE_WIDTH - MARGIN_HORIZONTAL, currentY + 14f, paint)
            currentY += 24f

            val cardWidth = (PAGE_WIDTH - (2 * MARGIN_HORIZONTAL) - ((payload.summaryMetrics.size - 1) * 8f)) / payload.summaryMetrics.size.coerceAtLeast(1)
            payload.summaryMetrics.forEachIndexed { index, metric ->
                val cardX = MARGIN_HORIZONTAL + (index * (cardWidth + 8f))
                val metricRect = RectF(cardX, currentY, cardX + cardWidth, currentY + 50f)
                
                paint.color = COLOR_CARD_BG
                paint.style = Paint.Style.FILL
                canvas.drawRoundRect(metricRect, 8f, 8f, paint)

                paint.color = COLOR_CARD_BORDER
                paint.style = Paint.Style.STROKE
                canvas.drawRoundRect(metricRect, 8f, 8f, paint)

                paint.style = Paint.Style.FILL
                paint.textAlign = Paint.Align.CENTER
                paint.textSize = 10f
                paint.color = COLOR_TEXT_MUTED
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                canvas.drawText(metric.label, cardX + (cardWidth / 2f), currentY + 20f, paint)

                paint.textSize = 14f
                paint.color = COLOR_PRIMARY
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText(metric.value, cardX + (cardWidth / 2f), currentY + 40f, paint)
            }
            currentY += 66f
        }

        // 4. Subject Scores / Performance Table
        if (payload.subjectScores.isNotEmpty()) {
            paint.textAlign = Paint.Align.RIGHT
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 13f
            paint.color = COLOR_PRIMARY
            canvas.drawText("سجل النتائج والاختبارات", PAGE_WIDTH - MARGIN_HORIZONTAL, currentY + 14f, paint)
            currentY += 24f

            // Table Header
            val tableWidth = PAGE_WIDTH - (2 * MARGIN_HORIZONTAL)
            val headerTableRect = RectF(MARGIN_HORIZONTAL, currentY, PAGE_WIDTH - MARGIN_HORIZONTAL, currentY + 26f)
            paint.color = COLOR_ROW_ALT
            paint.style = Paint.Style.FILL
            canvas.drawRoundRect(headerTableRect, 6f, 6f, paint)

            paint.textSize = 11f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.color = COLOR_PRIMARY
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText("المادة / التقييم", PAGE_WIDTH - MARGIN_HORIZONTAL - 16f, currentY + 18f, paint)

            paint.textAlign = Paint.Align.CENTER
            canvas.drawText("الدرجة / النسبة", MARGIN_HORIZONTAL + (tableWidth * 0.45f), currentY + 18f, paint)

            paint.textAlign = Paint.Align.LEFT
            canvas.drawText("ملاحظات إضافية", MARGIN_HORIZONTAL + 16f, currentY + 18f, paint)

            currentY += 28f

            // Table Rows
            payload.subjectScores.take(10).forEachIndexed { i, item ->
                if (i % 2 == 1) {
                    paint.color = COLOR_CARD_BG
                    paint.style = Paint.Style.FILL
                    canvas.drawRect(MARGIN_HORIZONTAL, currentY, PAGE_WIDTH - MARGIN_HORIZONTAL, currentY + 24f, paint)
                }

                paint.textSize = 10f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                paint.color = COLOR_TEXT_PRIMARY
                paint.textAlign = Paint.Align.RIGHT
                canvas.drawText(item.label, PAGE_WIDTH - MARGIN_HORIZONTAL - 16f, currentY + 16f, paint)

                paint.textAlign = Paint.Align.CENTER
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.color = COLOR_ACCENT
                canvas.drawText(item.value, MARGIN_HORIZONTAL + (tableWidth * 0.45f), currentY + 16f, paint)

                paint.textAlign = Paint.Align.LEFT
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                paint.color = COLOR_TEXT_MUTED
                canvas.drawText(item.note.ifBlank { "—" }, MARGIN_HORIZONTAL + 16f, currentY + 16f, paint)

                // row separator
                paint.color = COLOR_CARD_BORDER
                paint.strokeWidth = 0.5f
                canvas.drawLine(MARGIN_HORIZONTAL, currentY + 24f, PAGE_WIDTH - MARGIN_HORIZONTAL, currentY + 24f, paint)

                currentY += 26f
            }
            currentY += 12f
        }

        // 5. Teacher Notes & Observations
        val effectiveNotes = payload.teacherNotes.ifBlank {
            "طالب متميز ومجتهد، نوصي باستمرار المتابعة اليومية والمواظبة على إنجاز المهام الدراسية أولاً بأول."
        }
        paint.textAlign = Paint.Align.RIGHT
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 13f
        paint.color = COLOR_PRIMARY
        canvas.drawText("ملاحظات وتوجيهات المعلم", PAGE_WIDTH - MARGIN_HORIZONTAL, currentY + 14f, paint)
        currentY += 22f

        val notesBoxHeight = 65f
        val notesRect = RectF(MARGIN_HORIZONTAL, currentY, PAGE_WIDTH - MARGIN_HORIZONTAL, currentY + notesBoxHeight)
        paint.color = COLOR_CARD_BG
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(notesRect, 8f, 8f, paint)

        paint.color = COLOR_CARD_BORDER
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        canvas.drawRoundRect(notesRect, 8f, 8f, paint)

        // Wrap Arabic notes text
        textPaint.color = COLOR_TEXT_PRIMARY
        textPaint.textSize = 10.5f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)

        val layoutWidth = (PAGE_WIDTH - 2 * MARGIN_HORIZONTAL - 24f).toInt()
        val staticLayout = StaticLayout.Builder.obtain(effectiveNotes, 0, effectiveNotes.length, textPaint, layoutWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1f)
            .build()

        canvas.save()
        canvas.translate(MARGIN_HORIZONTAL + 12f, currentY + 10f)
        staticLayout.draw(canvas)
        canvas.restore()

        currentY += notesBoxHeight + 20f

        // 6. Signatures & Footer
        val footerY = PAGE_HEIGHT - MARGIN_VERTICAL
        paint.color = COLOR_CARD_BORDER
        paint.strokeWidth = 1f
        canvas.drawLine(MARGIN_HORIZONTAL, footerY - 24f, PAGE_WIDTH - MARGIN_HORIZONTAL, footerY - 24f, paint)

        paint.style = Paint.Style.FILL
        paint.textSize = 9f
        paint.color = COLOR_TEXT_MUTED
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText("اعتماد المشرف الأكاديمي / ${payload.teacherName}", PAGE_WIDTH - MARGIN_HORIZONTAL, footerY - 8f, paint)

        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("تم استخراج التقرير آلياً عبر ${payload.institutionName}", MARGIN_HORIZONTAL, footerY - 8f, paint)

        pdfDocument.finishPage(page)

        // Save to cacheDir/reports/
        return try {
            val reportsDir = File(context.cacheDir, "reports").apply {
                if (!exists()) mkdirs()
            }
            val sanitizedStudent = payload.studentName.replace("[^a-zA-Z0-9\\u0600-\\u06FF]".toRegex(), "_").take(20)
            val fileName = "Report_${sanitizedStudent}_${System.currentTimeMillis()}.pdf"
            val targetFile = File(reportsDir, fileName)

            FileOutputStream(targetFile).use { out ->
                pdfDocument.writeTo(out)
            }
            pdfDocument.close()
            targetFile
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDocument.close()
            null
        }
    }

    /**
     * Helper function to launch Android's native share sheet for the generated PDF.
     */
    fun sharePdf(
        context: Context,
        file: File,
        title: String = "مشاركة تقرير الطالب"
    ) {
        try {
            val authority = "${context.packageName}.provider"
            val uri: Uri = FileProvider.getUriForFile(context, authority, file)

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, "مرفق تقرير الطالب بصيغة PDF الصادر من منصات الأستاذ أمجد المحمدي.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "تعذر مشاركة ملف PDF: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
