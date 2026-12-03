package com.example.presentation.exams.report

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import com.example.domain.model.Exam
import com.example.domain.model.ExamSubmission
import com.example.domain.model.InstitutionSettings
import com.example.domain.model.Question
import com.example.domain.model.QuestionType
import com.example.domain.model.Student
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class QuestionResultStatus {
    CORRECT,
    WRONG,
    UNANSWERED
}

data class QuestionEvaluation(
    val question: Question,
    val studentAnswer: String,
    val isUnanswered: Boolean,
    val isCorrect: Boolean,
    val status: QuestionResultStatus,
    val earnedScore: Int,
    val maxPoints: Int
)

object StudentExamReportExportHelper {

    // Official Dark Luxury Academic Palette
    private val darkBackground = AndroidColor.rgb(11, 19, 43)       // #0B132B Deep Dark Navy
    private val darkCardPanel = AndroidColor.rgb(20, 32, 58)        // #14203A Dark Blue Panel
    private val darkCardInner = AndroidColor.rgb(26, 41, 74)        // #1A294A Elevated Panel
    private val goldAccent = AndroidColor.rgb(234, 179, 8)          // #EAB308 Royal Gold Accent
    private val goldMuted = AndroidColor.rgb(202, 138, 4)           // #CA8A04 Gold Muted
    private val cyanAccent = AndroidColor.rgb(0, 168, 150)          // #00A896 Amjad Teal Accent
    private val borderDark = AndroidColor.rgb(44, 62, 99)           // Slate Navy Border
    private val textWhite = AndroidColor.rgb(255, 255, 255)         // Clean Pure White
    private val textLight = AndroidColor.rgb(226, 232, 240)         // Slate 200 Soft White
    private val textMutedDark = AndroidColor.rgb(148, 163, 184)     // Slate 400 Muted

    // Status Colors
    private val successGreen = AndroidColor.rgb(34, 197, 94)        // Green 500
    private val successGreenBg = AndroidColor.rgb(15, 43, 30)       // Dark Green Tint
    private val successGreenBorder = AndroidColor.rgb(34, 197, 94)  // Green Border
    private val errorRed = AndroidColor.rgb(239, 68, 68)            // Red 500
    private val errorRedBg = AndroidColor.rgb(54, 20, 20)           // Dark Red Tint
    private val errorRedBorder = AndroidColor.rgb(239, 68, 68)      // Red Border
    private val warningAmber = AndroidColor.rgb(245, 158, 11)       // Amber 500
    private val warningAmberBg = AndroidColor.rgb(53, 38, 15)       // Dark Amber Tint
    private val warningAmberBorder = AndroidColor.rgb(245, 158, 11) // Amber Border

    data class ReportGrade(
        val gradeTitle: String,
        val color: Int,
        val evaluationDescription: String
    )

    fun getGrade(percentage: Double): ReportGrade {
        return when {
            percentage >= 90.0 -> ReportGrade("ممتاز", successGreen, "أداء استثنائي ومتميز ينم عن فهم عميق واستيعاب متكامل.")
            percentage >= 80.0 -> ReportGrade("جيد جدًا", cyanAccent, "مستوى متقدم وجيد جداً مع تحصيل علمي متميز.")
            percentage >= 70.0 -> ReportGrade("جيد", AndroidColor.rgb(56, 189, 248), "أداء جيد ومستوى مناسب مع إمكانية تحقيق تقدم أكبر.")
            percentage >= 60.0 -> ReportGrade("مقبول", warningAmber, "تم اجتياز الاختبار بنجاح مع الحاجة لتعزيز المراجعة والمتابعة.")
            else -> ReportGrade("يحتاج إلى تحسين", errorRed, "النتيجة تتطلب خطة دعم ومتابعة مكثفة لتحسين المستوى الأكاديمي.")
        }
    }

    /**
     * Evaluates a single question using the exact same comparison logic as the exam scoring system.
     */
    fun evaluateQuestion(question: Question, submission: ExamSubmission): QuestionEvaluation {
        val rawAnswer = submission.answers[question.id]?.trim() ?: ""
        val isUnanswered = rawAnswer.isBlank()
        val assignedScore = submission.questionScores[question.id]

        val isCorrect = if (assignedScore != null && assignedScore > 0) {
            true
        } else if (isUnanswered) {
            false
        } else {
            when (question.type) {
                QuestionType.MULTIPLE_CHOICE -> {
                    rawAnswer.equals(question.correctAnswer.trim(), ignoreCase = true)
                }
                QuestionType.TRUE_FALSE -> {
                    val normAns = when (rawAnswer.lowercase()) {
                        "صح", "نعم", "true", "t" -> "صح"
                        "خطأ", "لا", "false", "f" -> "خطأ"
                        else -> rawAnswer
                    }
                    val normCorrect = when (question.correctAnswer.trim().lowercase()) {
                        "صح", "نعم", "true", "t" -> "صح"
                        "خطأ", "لا", "false", "f" -> "خطأ"
                        else -> question.correctAnswer.trim()
                    }
                    normAns.equals(normCorrect, ignoreCase = true)
                }
                QuestionType.SHORT_ANSWER -> {
                    rawAnswer.equals(question.correctAnswer.trim(), ignoreCase = true)
                }
                QuestionType.ESSAY -> false
            }
        }

        val status = when {
            isUnanswered -> QuestionResultStatus.UNANSWERED
            isCorrect -> QuestionResultStatus.CORRECT
            else -> QuestionResultStatus.WRONG
        }

        val earnedScore = assignedScore ?: if (isCorrect) question.points else 0

        return QuestionEvaluation(
            question = question,
            studentAnswer = rawAnswer,
            isUnanswered = isUnanswered,
            isCorrect = isCorrect,
            status = status,
            earnedScore = earnedScore,
            maxPoints = question.points
        )
    }

    /**
     * Draws the official school logo on Canvas at the given rectangle bounds.
     */
    fun drawSchoolLogo(context: Context, canvas: Canvas, rect: RectF) {
        try {
            val drawable = ContextCompat.getDrawable(context, R.drawable.school_logo)
            if (drawable != null) {
                val dWidth = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth.toFloat() else 240f
                val dHeight = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight.toFloat() else 240f
                
                val scale = minOf(rect.width() / dWidth, rect.height() / dHeight)
                val newWidth = dWidth * scale
                val newHeight = dHeight * scale
                val left = rect.left + (rect.width() - newWidth) / 2f
                val top = rect.top + (rect.height() - newHeight) / 2f
                drawable.setBounds(left.toInt(), top.toInt(), (left + newWidth).toInt(), (top + newHeight).toInt())
                drawable.draw(canvas)
            }
        } catch (e: Exception) {
            // Fallback drawing if drawable cannot be inflated
            val paint = Paint().apply { isAntiAlias = true }
            paint.color = AndroidColor.WHITE
            canvas.drawRoundRect(rect, 8f, 8f, paint)
            paint.color = cyanAccent
            paint.textSize = 12f
            paint.isFakeBoldText = true
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText("الأستاذ أمجد", rect.centerX(), rect.centerY() + 4f, paint)
        }
    }

    /**
     * Generates a comprehensive, multi-page PDF document for the student's exam result,
     * embedding the school logo, full dark academic styling, and complete review of all questions.
     */
    fun generatePdf(
        context: Context,
        exam: Exam,
        submission: ExamSubmission,
        student: Student?,
        questions: List<Question>,
        settings: InstitutionSettings,
        teacherNote: String
    ): File {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 (595 x 842 pt)

        val maxScore = if (exam.effectiveMaxScore > 0) exam.effectiveMaxScore else if (submission.maxScore > 0) submission.maxScore else 100
        val percentage = if (submission.percentage > 0.0) submission.percentage else if (maxScore > 0) (submission.score.toDouble() / maxScore.toDouble()) * 100.0 else 0.0
        val grade = getGrade(percentage)

        val schoolName = settings.schoolName.ifBlank { "منصات الأستاذ أمجد المحمدي" }
        val teacherName = settings.teacherName.ifBlank { "الأستاذ أمجد المحمدي" }
        val studentName = submission.studentName.ifBlank { student?.name ?: "طالب" }
        val studentId = if (!student?.studentNumber.isNullOrBlank()) student?.studentNumber else student?.id?.take(8)

        val dateFormat = SimpleDateFormat("yyyy/MM/dd", Locale("ar"))
        val timeFormat = SimpleDateFormat("HH:mm", Locale("ar"))
        val submissionDateStr = if (submission.submittedAt > 0) {
            "${dateFormat.format(Date(submission.submittedAt))} - ${timeFormat.format(Date(submission.submittedAt))}"
        } else {
            dateFormat.format(Date())
        }
        val examDateStr = exam.date.ifBlank { dateFormat.format(Date()) }

        val paint = Paint().apply { isAntiAlias = true }
        val linePaint = Paint().apply {
            color = borderDark
            strokeWidth = 1f
            isAntiAlias = true
        }

        var pageNumber = 1
        var currentPage = pdfDocument.startPage(pageInfo)
        var canvas = currentPage.canvas

        // Helper to fill the page background with elegant dark navy
        fun drawPageBackground(c: Canvas) {
            paint.color = darkBackground
            c.drawRect(0f, 0f, 595f, 842f, paint)

            // Top subtle gold accent line
            paint.color = goldAccent
            c.drawRect(0f, 0f, 595f, 4f, paint)

            // Bottom subtle cyan accent line
            paint.color = cyanAccent
            c.drawRect(0f, 838f, 595f, 842f, paint)
        }

        drawPageBackground(canvas)
        var y = 20f

        // Helper to draw footer on any page
        fun drawPageFooter(c: Canvas, pNum: Int) {
            val footerY = 816f
            c.drawLine(25f, footerY - 10f, 570f, footerY - 10f, linePaint)

            val footerTextPaint = Paint().apply {
                color = textMutedDark
                textSize = 8.5f
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }
            c.drawText("تقرير رسمي معتمد • تطبيق الأستاذ أمجد المحمدي التعليمي", 570f, footerY, footerTextPaint)

            footerTextPaint.textAlign = Paint.Align.LEFT
            c.drawText("صفحة $pNum", 25f, footerY, footerTextPaint)
        }

        // Helper to start a new page
        fun startNextPage() {
            drawPageFooter(canvas, pageNumber)
            pdfDocument.finishPage(currentPage)
            pageNumber++
            currentPage = pdfDocument.startPage(pageInfo)
            canvas = currentPage.canvas
            drawPageBackground(canvas)

            // Draw compact header with logo on subsequent pages
            paint.color = darkCardPanel
            val miniHeaderRect = RectF(25f, 16f, 570f, 52f)
            canvas.drawRoundRect(miniHeaderRect, 6f, 6f, paint)
            paint.color = borderDark
            paint.style = Paint.Style.STROKE
            canvas.drawRoundRect(miniHeaderRect, 6f, 6f, paint)
            paint.style = Paint.Style.FILL

            // Embedded Mini School Logo on right
            val miniLogoRect = RectF(534f, 20f, 562f, 48f)
            drawSchoolLogo(context, canvas, miniLogoRect)

            paint.color = textWhite
            paint.textSize = 10f
            paint.isFakeBoldText = true
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText("$schoolName • تقرير نتيجة: $studentName", 524f, 36f, paint)

            paint.textAlign = Paint.Align.LEFT
            paint.textSize = 9f
            paint.isFakeBoldText = false
            paint.color = textMutedDark
            val cleanTitle = if (exam.title.length > 25) exam.title.take(23) + ".." else exam.title
            canvas.drawText("اختبار: $cleanTitle • صفحة $pageNumber", 40f, 36f, paint)

            y = 66f
        }

        // ================= PAGE 1: HEADER WITH LOGO =================

        // 1. TOP HEADER PANEL (DARK LUXURY WITH INTEGRATED SCHOOL LOGO)
        val headerRect = RectF(25f, y, 570f, y + 84f)
        paint.color = darkCardPanel
        canvas.drawRoundRect(headerRect, 10f, 10f, paint)

        paint.color = borderDark
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.2f
        canvas.drawRoundRect(headerRect, 10f, 10f, paint)
        paint.style = Paint.Style.FILL

        // Top Gold Accent Stripe on Header Panel
        paint.color = goldAccent
        canvas.drawRoundRect(RectF(25f, y, 570f, y + 3.5f), 2f, 2f, paint)

        // Draw Embedded School Logo (64x64) on the top right
        val logoRect = RectF(494f, y + 10f, 558f, y + 74f)
        drawSchoolLogo(context, canvas, logoRect)

        // Institution & Teacher Header Details (Right to Left)
        val headerTitlePaint = Paint().apply {
            color = textWhite
            textSize = 13.5f
            isFakeBoldText = true
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }
        val headerSubtitlePaint = Paint().apply {
            color = textMutedDark
            textSize = 9.5f
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }
        val reportTitlePaint = Paint().apply {
            color = goldAccent
            textSize = 14f
            isFakeBoldText = true
            isAntiAlias = true
            textAlign = Paint.Align.LEFT
        }

        canvas.drawText(schoolName, 484f, y + 30f, headerTitlePaint)
        canvas.drawText("المعلم المشرف: $teacherName", 484f, y + 48f, headerSubtitlePaint)
        canvas.drawText("نظام إدارة وتقييم الاختبارات الإلكترونية", 484f, y + 64f, headerSubtitlePaint)

        // Left Side: "تقرير نتيجة الاختبار" in Royal Gold
        canvas.drawText("تقرير نتيجة الاختبار", 40f, y + 36f, reportTitlePaint)

        val dateLabelPaint = Paint().apply {
            color = textMutedDark
            textSize = 8.5f
            isAntiAlias = true
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText("تاريخ الإصدار: ${dateFormat.format(Date())}", 40f, y + 54f, dateLabelPaint)

        y += 94f

        // 2. STUDENT & EXAM PROFILE CARD
        val infoRect = RectF(25f, y, 570f, y + 74f)
        paint.color = darkCardPanel
        canvas.drawRoundRect(infoRect, 8f, 8f, paint)

        paint.color = borderDark
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        canvas.drawRoundRect(infoRect, 8f, 8f, paint)
        paint.style = Paint.Style.FILL

        // Student Column (Right)
        val titlePaint = Paint().apply {
            color = goldAccent
            textSize = 10.5f
            isFakeBoldText = true
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }
        val valuePaint = Paint().apply {
            color = textLight
            textSize = 10f
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }
        val labelMuted = Paint().apply {
            color = textMutedDark
            textSize = 9f
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }

        canvas.drawText("اسم الطالب: $studentName", 555f, y + 20f, titlePaint)
        if (!studentId.isNullOrBlank()) {
            canvas.drawText("الرقم الأكاديمي: $studentId", 555f, y + 38f, labelMuted)
        } else {
            canvas.drawText("الصف: ${exam.grade.ifBlank { "العام" }} • شعبة: ${exam.classRoom.ifBlank { "1" }}", 555f, y + 38f, labelMuted)
        }
        canvas.drawText("المعلم: $teacherName", 555f, y + 56f, valuePaint)

        // Exam Column (Left)
        canvas.drawText("الاختبار: ${exam.title}", 280f, y + 20f, titlePaint)
        canvas.drawText("المادة: ${exam.subject.ifBlank { "عام" }} • التاريخ: $examDateStr", 280f, y + 38f, labelMuted)
        canvas.drawText("وقت التسليم: $submissionDateStr", 280f, y + 56f, valuePaint)

        y += 84f

        // 3. PERFORMANCE & SCORE SUMMARY CARD
        val scoreBoxRect = RectF(25f, y, 570f, y + 90f)
        paint.color = darkCardPanel
        canvas.drawRoundRect(scoreBoxRect, 8f, 8f, paint)
        paint.color = borderDark
        paint.style = Paint.Style.STROKE
        canvas.drawRoundRect(scoreBoxRect, 8f, 8f, paint)
        paint.style = Paint.Style.FILL

        // Left Score Badge (Prominent Percentage)
        paint.color = grade.color
        val badgeRect = RectF(40f, y + 10f, 150f, y + 80f)
        canvas.drawRoundRect(badgeRect, 8f, 8f, paint)

        // Percentage inside Badge
        paint.color = AndroidColor.WHITE
        paint.textSize = 21f
        paint.isFakeBoldText = true
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(String.format(Locale.US, "%.0f%%", percentage), badgeRect.centerX(), y + 40f, paint)

        paint.textSize = 11f
        paint.isFakeBoldText = true
        canvas.drawText(grade.gradeTitle, badgeRect.centerX(), y + 58f, paint)

        paint.textSize = 8f
        paint.isFakeBoldText = false
        canvas.drawText("التقدير العام", badgeRect.centerX(), y + 70f, paint)

        // Right Score Details
        paint.color = textWhite
        paint.textSize = 13.5f
        paint.isFakeBoldText = true
        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText("الدرجة المحصلة: ${submission.score} من إجمالي $maxScore", 555f, y + 24f, paint)

        // Progress Bar
        val barXStart = 170f
        val barXEnd = 555f
        val barWidth = barXEnd - barXStart
        val barY = y + 34f

        paint.color = darkCardInner
        canvas.drawRoundRect(RectF(barXStart, barY, barXEnd, barY + 8f), 4f, 4f, paint)

        val fillWidth = (barWidth * (percentage / 100.0).coerceIn(0.0, 1.0)).toFloat()
        paint.color = grade.color
        if (fillWidth > 0f) {
            canvas.drawRoundRect(RectF(barXEnd - fillWidth, barY, barXEnd, barY + 8f), 4f, 4f, paint)
        }

        // Evaluation Description
        val descPaint = Paint().apply {
            color = textLight
            textSize = 9.5f
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(grade.evaluationDescription, 555f, y + 58f, descPaint)

        val scaleNotePaint = Paint().apply {
            color = textMutedDark
            textSize = 8f
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("سلم التقدير: ممتاز (90-100) • جيد جداً (80-89) • جيد (70-79) • مقبول (60-69) • يحتاج تحسين (أقل من 60)", 555f, y + 74f, scaleNotePaint)

        y += 98f

        // 4. STATS BREAKDOWN GRID (4 BOXES)
        val boxWidth = (545f - (3 * 8f)) / 4f
        val totalQ = if (questions.isNotEmpty()) questions.size else if (exam.totalQuestions > 0) exam.totalQuestions else (submission.correctCount + submission.wrongCount + submission.unansweredCount).coerceAtLeast(1)

        val stats = listOf(
            Triple("عدد الأسئلة", "$totalQ", goldAccent),
            Triple("إجابات صحيحة", "${submission.correctCount}", successGreen),
            Triple("إجابات خاطئة", "${submission.wrongCount}", errorRed),
            Triple("غير مجابة", "${submission.unansweredCount}", warningAmber)
        )

        for (i in stats.indices) {
            val item = stats[i]
            val boxLeft = 570f - ((i + 1) * boxWidth) - (i * 8f)
            val boxRight = boxLeft + boxWidth
            val boxRect = RectF(boxLeft, y, boxRight, y + 42f)

            paint.color = darkCardPanel
            canvas.drawRoundRect(boxRect, 6f, 6f, paint)
            paint.color = borderDark
            paint.style = Paint.Style.STROKE
            canvas.drawRoundRect(boxRect, 6f, 6f, paint)
            paint.style = Paint.Style.FILL

            // Top Label
            paint.color = textMutedDark
            paint.textSize = 8.5f
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(item.first, boxRect.centerX(), y + 16f, paint)

            // Value
            paint.color = item.third
            paint.textSize = 13f
            paint.isFakeBoldText = true
            canvas.drawText(item.second, boxRect.centerX(), y + 33f, paint)
            paint.isFakeBoldText = false
        }

        y += 50f

        // 5. TEACHER NOTES SECTION
        val finalNote = if (teacherNote.isNotBlank()) {
            teacherNote
        } else if (submission.teacherFeedback.isNotBlank()) {
            submission.teacherFeedback
        } else {
            ""
        }

        val noteTextPaint = TextPaint().apply {
            color = textLight
            textSize = 9.5f
            isAntiAlias = true
        }

        val noteSectionRect = RectF(25f, y, 570f, y + 54f)
        paint.color = darkCardPanel
        canvas.drawRoundRect(noteSectionRect, 6f, 6f, paint)
        paint.color = borderDark
        paint.style = Paint.Style.STROKE
        canvas.drawRoundRect(noteSectionRect, 6f, 6f, paint)
        paint.style = Paint.Style.FILL

        paint.color = goldAccent
        paint.textSize = 10f
        paint.isFakeBoldText = true
        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText("📝 ملاحظات وتوجيهات المعلم:", 555f, y + 18f, paint)

        drawMultiLineRtlText(
            canvas = canvas,
            text = finalNote,
            textPaint = noteTextPaint,
            xRight = 555f,
            startY = y + 24f,
            maxWidth = 515,
            maxLines = 2
        )

        y += 64f

        // Section Title: "تفاصيل إجابات الطالب"
        paint.color = textWhite
        paint.textSize = 12f
        paint.isFakeBoldText = true
        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText("📋 تفاصيل إجابات الطالب (${questions.size} سؤال)", 570f, y + 14f, paint)

        // Accent gold line under title
        paint.color = goldAccent
        canvas.drawRect(RectF(450f, y + 20f, 570f, y + 22f), paint)

        y += 30f

        // ================= DETAILED QUESTION CARDS =================
        val qTitlePaint = Paint().apply {
            color = textWhite
            textSize = 10f
            isFakeBoldText = true
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }
        val qBodyPaint = TextPaint().apply {
            color = textLight
            textSize = 9.5f
            isAntiAlias = true
        }
        val ansLabelPaint = Paint().apply {
            textSize = 9f
            isFakeBoldText = true
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }
        val ansValuePaint = Paint().apply {
            textSize = 9f
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }

        for (index in questions.indices) {
            val q = questions[index]
            val eval = evaluateQuestion(q, submission)

            // Calculate question text layout height
            val questionText = q.text.trim()
            val textLayout = createRtlStaticLayout(questionText, qBodyPaint, 510)
            val questionTextHeight = textLayout.height.toFloat()

            // Calculate options height if MULTIPLE_CHOICE
            val hasOptions = q.type == QuestionType.MULTIPLE_CHOICE && q.options.isNotEmpty()
            val optionsHeight = if (hasOptions) {
                (q.options.size * 18f) + 4f
            } else {
                0f
            }

            // Standard answer rows height
            val answerRowsHeight = 36f

            // Bottom status banner height
            val statusBannerHeight = 22f

            // Total required card height
            val cardHeight = 24f + questionTextHeight + 8f + (if (hasOptions) optionsHeight + 6f else 0f) + answerRowsHeight + statusBannerHeight + 14f

            // Check if card fits on the current page
            if (y + cardHeight > 780f) {
                startNextPage()
            }

            // Define card bounds
            val cardRect = RectF(25f, y, 570f, y + cardHeight)

            // Determine colors according to status
            val (statusBg, statusBorder, statusColor, statusTitle, statusIcon) = when (eval.status) {
                QuestionResultStatus.CORRECT -> Tuple5(
                    successGreenBg,
                    successGreenBorder,
                    successGreen,
                    "إجابة صحيحة",
                    "✓"
                )
                QuestionResultStatus.WRONG -> Tuple5(
                    errorRedBg,
                    errorRedBorder,
                    errorRed,
                    "إجابة خاطئة",
                    "✕"
                )
                QuestionResultStatus.UNANSWERED -> Tuple5(
                    warningAmberBg,
                    warningAmberBorder,
                    warningAmber,
                    if (q.type == QuestionType.ESSAY && !eval.isUnanswered) "بانتظار تصحيح المعلم" else "لم تتم الإجابة",
                    if (q.type == QuestionType.ESSAY && !eval.isUnanswered) "⏳" else "⚠"
                )
            }

            // Draw Card Background (dark panel with status accent border)
            paint.color = darkCardPanel
            canvas.drawRoundRect(cardRect, 8f, 8f, paint)

            paint.color = statusBorder
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.2f
            canvas.drawRoundRect(cardRect, 8f, 8f, paint)
            paint.style = Paint.Style.FILL

            // Right accent strip
            paint.color = statusColor
            canvas.drawRoundRect(RectF(564f, y + 4f, 568f, y + cardHeight - 4f), 2f, 2f, paint)

            var cardContentY = y + 16f

            // 1. Question Number & Points Header
            val typeTitle = when (q.type) {
                QuestionType.MULTIPLE_CHOICE -> "اختيار من متعدد"
                QuestionType.TRUE_FALSE -> "صح أو خطأ"
                QuestionType.SHORT_ANSWER -> "إجابة قصيرة"
                QuestionType.ESSAY -> "سؤال مقالي"
            }
            canvas.drawText("السؤال ${index + 1}  •  $typeTitle", 555f, cardContentY, qTitlePaint)

            // Score badge on left
            val scoreBadgePaint = Paint().apply {
                color = statusColor
                textSize = 9.5f
                isFakeBoldText = true
                isAntiAlias = true
                textAlign = Paint.Align.LEFT
            }
            canvas.drawText("الدرجة: ${eval.earnedScore} / ${eval.maxPoints}", 40f, cardContentY, scoreBadgePaint)

            cardContentY += 10f

            // 2. Question Text
            canvas.save()
            canvas.translate(555f - 510f, cardContentY)
            textLayout.draw(canvas)
            canvas.restore()

            cardContentY += questionTextHeight + 8f

            // 3. Options (if Multiple Choice)
            if (hasOptions) {
                val optionPaint = Paint().apply {
                    textSize = 8.5f
                    isAntiAlias = true
                    textAlign = Paint.Align.RIGHT
                }
                for (optIndex in q.options.indices) {
                    val optText = q.options[optIndex].trim()
                    val isStudentChoice = eval.studentAnswer.equals(optText, ignoreCase = true)
                    val isCorrectChoice = q.correctAnswer.trim().equals(optText, ignoreCase = true)

                    val optRect = RectF(40f, cardContentY, 555f, cardContentY + 16f)

                    if (isStudentChoice && isCorrectChoice) {
                        // Student chose correct
                        paint.color = successGreenBg
                        canvas.drawRoundRect(optRect, 4f, 4f, paint)
                        paint.color = successGreen
                        paint.style = Paint.Style.STROKE
                        paint.strokeWidth = 1f
                        canvas.drawRoundRect(optRect, 4f, 4f, paint)
                        paint.style = Paint.Style.FILL

                        optionPaint.color = successGreen
                        optionPaint.isFakeBoldText = true
                        canvas.drawText("✓ $optText  [إجابة الطالب الصحيحة]", 548f, cardContentY + 11.5f, optionPaint)
                    } else if (isStudentChoice) {
                        // Student chose wrong
                        paint.color = errorRedBg
                        canvas.drawRoundRect(optRect, 4f, 4f, paint)
                        paint.color = errorRed
                        paint.style = Paint.Style.STROKE
                        paint.strokeWidth = 1f
                        canvas.drawRoundRect(optRect, 4f, 4f, paint)
                        paint.style = Paint.Style.FILL

                        optionPaint.color = errorRed
                        optionPaint.isFakeBoldText = true
                        canvas.drawText("✕ $optText  [إجابة الطالب]", 548f, cardContentY + 11.5f, optionPaint)
                    } else if (isCorrectChoice) {
                        // Correct answer (not chosen by student)
                        paint.color = successGreenBg
                        canvas.drawRoundRect(optRect, 4f, 4f, paint)
                        paint.color = successGreen
                        paint.style = Paint.Style.STROKE
                        paint.strokeWidth = 1f
                        canvas.drawRoundRect(optRect, 4f, 4f, paint)
                        paint.style = Paint.Style.FILL

                        optionPaint.color = successGreen
                        optionPaint.isFakeBoldText = true
                        canvas.drawText("✓ $optText  [الإجابة النموذجية]", 548f, cardContentY + 11.5f, optionPaint)
                    } else {
                        // Regular option
                        paint.color = darkCardInner
                        canvas.drawRoundRect(optRect, 4f, 4f, paint)
                        optionPaint.color = textMutedDark
                        optionPaint.isFakeBoldText = false
                        canvas.drawText("○ $optText", 548f, cardContentY + 11.5f, optionPaint)
                    }

                    cardContentY += 18f
                }
                cardContentY += 4f
            }

            // 4. Student Answer vs Correct Answer Summary Lines
            // Inner answer box
            val ansBoxRect = RectF(40f, cardContentY, 555f, cardContentY + 32f)
            paint.color = darkCardInner
            canvas.drawRoundRect(ansBoxRect, 4f, 4f, paint)

            // Student Answer Line
            ansLabelPaint.color = if (eval.isCorrect) successGreen else if (eval.isUnanswered) warningAmber else errorRed
            val studentAnsText = if (eval.isUnanswered) "لم تتم الإجابة" else eval.studentAnswer
            canvas.drawText("إجابة الطالب:", 548f, cardContentY + 12f, ansLabelPaint)

            ansValuePaint.color = ansLabelPaint.color
            ansValuePaint.isFakeBoldText = !eval.isUnanswered
            val cleanStudentAns = if (studentAnsText.length > 50) studentAnsText.take(48) + ".." else studentAnsText
            canvas.drawText(cleanStudentAns, 480f, cardContentY + 12f, ansValuePaint)

            // Correct Answer Line or Teacher Grading for Essay
            if (q.type == QuestionType.ESSAY) {
                ansLabelPaint.color = goldAccent
                canvas.drawText("تصحيح المعلم:", 548f, cardContentY + 25f, ansLabelPaint)

                val isGraded = submission.questionScores.containsKey(q.id)
                ansValuePaint.color = if (isGraded) successGreen else warningAmber
                ansValuePaint.isFakeBoldText = true
                val teacherScoreText = if (isGraded) "${eval.earnedScore} / ${eval.maxPoints} درجة" else "لم يتم التصحيح بعد"
                canvas.drawText(teacherScoreText, 480f, cardContentY + 25f, ansValuePaint)
            } else {
                ansLabelPaint.color = goldAccent
                canvas.drawText("الإجابة الصحيحة:", 548f, cardContentY + 25f, ansLabelPaint)

                ansValuePaint.color = textWhite
                ansValuePaint.isFakeBoldText = true
                val cleanCorrectAns = if (q.correctAnswer.length > 50) q.correctAnswer.take(48) + ".." else q.correctAnswer
                canvas.drawText(cleanCorrectAns, 480f, cardContentY + 25f, ansValuePaint)
            }

            cardContentY += 36f

            // 5. Result Status Banner (Bottom of Card)
            val bannerRect = RectF(40f, cardContentY, 555f, cardContentY + 18f)
            paint.color = statusBg
            canvas.drawRoundRect(bannerRect, 4f, 4f, paint)
            paint.color = statusBorder
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1f
            canvas.drawRoundRect(bannerRect, 4f, 4f, paint)
            paint.style = Paint.Style.FILL

            paint.color = statusColor
            paint.textSize = 9.5f
            paint.isFakeBoldText = true
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText("$statusIcon $statusTitle", bannerRect.centerX(), cardContentY + 12.5f, paint)

            // Increment Y for next card
            y += cardHeight + 10f
        }

        // ================= TEACHER ENDORSEMENT FOOTER =================
        if (y + 55f > 780f) {
            startNextPage()
        }

        y += 8f
        val endorsementRect = RectF(25f, y, 570f, y + 46f)
        paint.color = darkCardPanel
        canvas.drawRoundRect(endorsementRect, 6f, 6f, paint)
        paint.color = borderDark
        paint.style = Paint.Style.STROKE
        canvas.drawRoundRect(endorsementRect, 6f, 6f, paint)
        paint.style = Paint.Style.FILL

        val signaturePaint = Paint().apply {
            color = textWhite
            textSize = 9.5f
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
            isFakeBoldText = true
        }
        canvas.drawText("معلم المادة: $teacherName", 555f, y + 18f, signaturePaint)

        val stampPaint = Paint().apply {
            color = textMutedDark
            textSize = 9f
            isAntiAlias = true
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText("التوقيع / الاعتماد الرسمي: _________________", 40f, y + 18f, stampPaint)

        val genDateFormatted = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale("ar")).format(Date())
        val legalPaint = Paint().apply {
            color = textMutedDark
            textSize = 8f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("تقرير معتمد ومحفوظ في سجل درجات الطالب • تاريخ الإصدار: $genDateFormatted", endorsementRect.centerX(), y + 36f, legalPaint)

        // Draw footer on last page
        drawPageFooter(canvas, pageNumber)
        pdfDocument.finishPage(currentPage)

        // Save PDF
        val fileName = "تقرير_نتيجة_${studentName.replace(" ", "_")}_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())}.pdf"
        val storageDir = context.cacheDir
        val pdfFile = File(storageDir, fileName)

        val outputStream = FileOutputStream(pdfFile)
        pdfDocument.writeTo(outputStream)
        outputStream.flush()
        outputStream.close()
        pdfDocument.close()

        return pdfFile
    }

    private data class Tuple5<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E
    )

    /**
     * Creates a StaticLayout configured for right-to-left Arabic text wrapping.
     */
    private fun createRtlStaticLayout(
        text: String,
        paint: TextPaint,
        width: Int
    ): StaticLayout {
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .build()
    }

    /**
     * Helper to draw wrapped RTL text on Canvas using StaticLayout.
     */
    private fun drawMultiLineRtlText(
        canvas: Canvas,
        text: String,
        textPaint: TextPaint,
        xRight: Float,
        startY: Float,
        maxWidth: Int,
        maxLines: Int
    ) {
        try {
            val staticLayout = StaticLayout.Builder
                .obtain(text, 0, text.length, textPaint, maxWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setIncludePad(false)
                .setMaxLines(maxLines)
                .build()

            canvas.save()
            canvas.translate(xRight - maxWidth, startY)
            staticLayout.draw(canvas)
            canvas.restore()
        } catch (e: Exception) {
            canvas.drawText(text.take(80), xRight, startY + 12f, textPaint)
        }
    }

    /**
     * Share PDF file via Android system share sheet.
     */
    fun sharePdf(
        context: Context,
        pdfFile: File,
        studentName: String,
        examTitle: String
    ) {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                pdfFile
            )

            val shareMessage = buildString {
                appendLine("السلام عليكم ورحمة الله وبركاته")
                appendLine()
                appendLine("نرفق لكم تقرير نتيجة الطالب ($studentName) في اختبار ($examTitle).")
                appendLine()
                appendLine("نسأل الله له دوام التوفيق والنجاح.")
            }

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, shareMessage)
                putExtra(Intent.EXTRA_SUBJECT, "تقرير نتيجة اختبار: $studentName")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, "مشاركة تقرير نتيجة الطالب")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "تعذر مشاركة التقرير: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Copy PDF to public Downloads directory and open it.
     */
    fun saveToDownloadsAndOpen(context: Context, sourceFile: File): Boolean {
        return try {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!downloadsDir.exists()) downloadsDir.mkdirs()

            val targetFile = File(downloadsDir, sourceFile.name)
            sourceFile.copyTo(targetFile, overwrite = true)

            Toast.makeText(context, "تم حفظ التقرير في مجلد التنزيلات: ${targetFile.name}", Toast.LENGTH_LONG).show()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                targetFile
            )

            val openIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(openIntent)
            true
        } catch (e: Exception) {
            Toast.makeText(context, "تم حفظ الملف ولكن تعذر فتحه تلقائياً: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            false
        }
    }
}
