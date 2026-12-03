package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.domain.model.Student
import com.example.domain.model.StudentCertificate
import com.example.presentation.performance.StudentDetailedPerformanceState
import com.example.presentation.reports.MonthlyQuranStudentReport
import com.example.presentation.reports.MonthlySchoolStudentReport
import com.example.presentation.reports.StudentPerformance
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * نموذج بيانات بطاقة إنجاز الطالب الأسبوعية / الشهرية الموجهة لولي الأمر (الخطوة 4)
 */
data class ParentAchievementCardData(
    val studentId: String,
    val studentName: String,
    val studentNumber: String,
    val sectionName: String,
    val isQuranStudent: Boolean,
    val periodLabel: String,
    val attendanceRate: Float,
    val presentDays: Int,
    val absentDays: Int,
    val excusedDays: Int = 0,
    val primaryMetricTitle: String,
    val primaryMetricValue: String,
    val secondaryMetricTitle: String,
    val secondaryMetricValue: String,
    val progressFraction: Float,
    val overallScore: Float,
    val badgeTitle: String,
    val strengths: List<String> = emptyList(),
    val teacherNote: String = "",
    val parentPhone: String = "",
    val issueDate: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
) {
    companion object {
        fun fromStudent360(
            student: Student,
            state: StudentDetailedPerformanceState,
            customNote: String = ""
        ): ParentAchievementCardData {
            val isQuran = student.isQuranStudent
            val attRate = (state.attendanceRate?.toFloat() ?: 95f).coerceIn(0f, 100f)
            val score = (state.overallScore?.toFloat() ?: attRate).coerceIn(0f, 100f)
            val defaultNote = when {
                customNote.isNotBlank() -> customNote
                score >= 90f -> "نبارك لكم تميز الطالب والتزامه الرائع خلال هذه الفترة، ونسأل الله له دوام التوفيق والسداد."
                score >= 75f -> "مستوى طيب ومبشر، نأمل استمرار المتابعة المنزلية لتعزيز التفوق والارتقاء بالمستوى."
                else -> "نأمل تكثيف المتابعة المنزلية والتعاون المشترك لرفع مستوى الإنجاز والمواظبة خلال الأسبوع القادم."
            }

            return if (isQuran) {
                ParentAchievementCardData(
                    studentId = student.id,
                    studentName = student.name,
                    studentNumber = student.studentNumber,
                    sectionName = student.classRoom.ifBlank { "حلقة ربيعة بن كعب الأسلمي" },
                    isQuranStudent = true,
                    periodLabel = state.selectedPeriod.displayName,
                    attendanceRate = attRate,
                    presentDays = state.presentCount,
                    absentDays = state.absentCount,
                    excusedDays = state.excusedCount,
                    primaryMetricTitle = "جلسات الحفظ المنجزة",
                    primaryMetricValue = "${state.memorizationCount} جلسة",
                    secondaryMetricTitle = "جلسات المراجعة والإتقان",
                    secondaryMetricValue = "${state.revisionCount} جلسة",
                    progressFraction = (score / 100f).coerceIn(0.1f, 1f),
                    overallScore = score,
                    badgeTitle = state.overallCategory.displayName,
                    strengths = state.strengths.take(3),
                    teacherNote = defaultNote,
                    parentPhone = student.phone
                )
            } else {
                val examAvg = (state.examAvgScore ?: 0.0).toInt()
                val hwRate = (state.assignmentCompletionRate ?: 0.0).toInt()
                ParentAchievementCardData(
                    studentId = student.id,
                    studentName = student.name,
                    studentNumber = student.studentNumber,
                    sectionName = student.classRoom.ifBlank { student.grade.ifBlank { "التعليم العام" } },
                    isQuranStudent = false,
                    periodLabel = state.selectedPeriod.displayName,
                    attendanceRate = attRate,
                    presentDays = state.presentCount,
                    absentDays = state.absentCount,
                    excusedDays = state.excusedCount,
                    primaryMetricTitle = "متوسط الاختبارات",
                    primaryMetricValue = "$examAvg%",
                    secondaryMetricTitle = "إنجاز الواجبات",
                    secondaryMetricValue = "$hwRate%",
                    progressFraction = (score / 100f).coerceIn(0.1f, 1f),
                    overallScore = score,
                    badgeTitle = state.overallCategory.displayName,
                    strengths = state.strengths.take(3),
                    teacherNote = defaultNote,
                    parentPhone = student.phone
                )
            }
        }

        fun fromStudentPerformance(
            student: Student,
            className: String,
            performance: StudentPerformance,
            periodLabel: String,
            customNote: String = ""
        ): ParentAchievementCardData {
            val isQuran = student.isQuranStudent
            val score = performance.compositeScore.coerceIn(0f, 100f)
            val defaultNote = when {
                customNote.isNotBlank() -> customNote
                score >= 90f -> "نبارك لكم تميز الطالب والتزامه الرائع خلال هذه الفترة، ونسأل الله له دوام التوفيق والسداد."
                score >= 75f -> "مستوى طيب ومبشر، نأمل استمرار المتابعة المنزلية لتعزيز التفوق."
                else -> "نأمل تكثيف المتابعة المنزلية والتعاون المشترك لرفع مستوى الإنجاز والمواظبة."
            }

            return if (isQuran) {
                ParentAchievementCardData(
                    studentId = student.id,
                    studentName = student.name,
                    studentNumber = student.studentNumber,
                    sectionName = className.ifBlank { "حلقة ربيعة بن كعب الأسلمي" },
                    isQuranStudent = true,
                    periodLabel = periodLabel,
                    attendanceRate = performance.attendanceRate.coerceIn(0f, 100f),
                    presentDays = performance.presentCount,
                    absentDays = performance.absentCount,
                    excusedDays = performance.excusedCount,
                    primaryMetricTitle = "آيات الحفظ المنجزة",
                    primaryMetricValue = "${performance.quranMemorizedAyahsCount} آية",
                    secondaryMetricTitle = "جودة التسميع والتجويد",
                    secondaryMetricValue = "${performance.quranRecitationAvgScore.toInt()}%",
                    progressFraction = (score / 100f).coerceIn(0.1f, 1f),
                    overallScore = score,
                    badgeTitle = performance.evaluationLevel.title,
                    strengths = performance.strengths.take(3),
                    teacherNote = defaultNote,
                    parentPhone = student.phone
                )
            } else {
                ParentAchievementCardData(
                    studentId = student.id,
                    studentName = student.name,
                    studentNumber = student.studentNumber,
                    sectionName = className.ifBlank { "التعليم العام" },
                    isQuranStudent = false,
                    periodLabel = periodLabel,
                    attendanceRate = performance.attendanceRate.coerceIn(0f, 100f),
                    presentDays = performance.presentCount,
                    absentDays = performance.absentCount,
                    excusedDays = performance.excusedCount,
                    primaryMetricTitle = "متوسط الاختبارات",
                    primaryMetricValue = "${performance.avgExamScore.toInt()}%",
                    secondaryMetricTitle = "إنجاز الواجبات",
                    secondaryMetricValue = "${performance.assignmentRate.toInt()}%",
                    progressFraction = (score / 100f).coerceIn(0.1f, 1f),
                    overallScore = score,
                    badgeTitle = performance.evaluationLevel.title,
                    strengths = performance.strengths.take(3),
                    teacherNote = defaultNote,
                    parentPhone = student.phone
                )
            }
        }

        fun fromMonthlyQuranReport(
            report: MonthlyQuranStudentReport,
            monthLabel: String,
            customNote: String = ""
        ): ParentAchievementCardData {
            val att = report.attendanceRate.toFloat().coerceIn(0f, 100f)
            val badge = when {
                att >= 92f && report.memorizationDaysCount >= 10 -> "ممتاز متفوق"
                att >= 80f -> "جيد جداً"
                else -> "قيد المتابعة"
            }
            return ParentAchievementCardData(
                studentId = report.studentId,
                studentName = report.studentName,
                studentNumber = "",
                sectionName = "حلقة ربيعة بن كعب الأسلمي",
                isQuranStudent = true,
                periodLabel = monthLabel,
                attendanceRate = att,
                presentDays = report.presentCount,
                absentDays = report.absentCount,
                excusedDays = report.excusedCount,
                primaryMetricTitle = "أيام الحفظ (${report.memorizedSurahs.size} سور)",
                primaryMetricValue = "${report.memorizationDaysCount} يوم",
                secondaryMetricTitle = "أيام المراجعة والتثبيت",
                secondaryMetricValue = "${report.revisionDaysCount} يوم",
                progressFraction = (att / 100f).coerceIn(0.15f, 1f),
                overallScore = att,
                badgeTitle = badge,
                strengths = report.achievements.take(3),
                teacherNote = customNote.ifBlank {
                    report.teacherNotes.ifBlank {
                        "طالب متميز يظهر انضباطاً وحرصاً عالياً في حلقة ربيعة بن كعب الأسلمي."
                    }
                }
            )
        }

        fun fromMonthlySchoolReport(
            report: MonthlySchoolStudentReport,
            monthLabel: String,
            customNote: String = ""
        ): ParentAchievementCardData {
            val composite = (((report.attendanceRate + report.avgExamScore + report.avgHomeworkScore) / 3.0).toFloat()).coerceIn(0f, 100f)
            val badge = when {
                composite >= 90f -> "ممتاز متفوق"
                composite >= 80f -> "جيد جداً"
                composite >= 70f -> "جيد"
                else -> "يحتاج متابعة"
            }
            return ParentAchievementCardData(
                studentId = report.studentId,
                studentName = report.studentName,
                studentNumber = "",
                sectionName = "المدرسة الحكومية - التعليم العام",
                isQuranStudent = false,
                periodLabel = monthLabel,
                attendanceRate = report.attendanceRate.toFloat().coerceIn(0f, 100f),
                presentDays = report.presentCount,
                absentDays = report.absentCount,
                excusedDays = report.excusedCount,
                primaryMetricTitle = "معدل الاختبارات",
                primaryMetricValue = "${report.avgExamScore.toInt()}%",
                secondaryMetricTitle = "معدل الواجبات",
                secondaryMetricValue = "${report.avgHomeworkScore.toInt()}%",
                progressFraction = (composite / 100f).coerceIn(0.15f, 1f),
                overallScore = composite,
                badgeTitle = badge,
                strengths = report.achievements.take(3),
                teacherNote = customNote.ifBlank {
                    report.teacherNotes.ifBlank {
                        "أداء طيب ومواظبة مستمرة، نأمل استمرار المتابعة المنزلية لتعزيز التفوق."
                    }
                }
            )
        }
    }
}

/**
 * محرك التصدير والطباعة والمشاركة الاحترافي للشهادات وبطاقات إنجاز ولي الأمر (الخطوتان 1 و 4)
 */
object CertificateAndParentCardExporter {

    // ──────────────────────────────────────────────────────────────────────────────
    // 1. طباعة أي ملف PDF مباشرة عبر Android PrintManager
    // ──────────────────────────────────────────────────────────────────────────────
    fun printPdfFile(
        context: Context,
        pdfFile: File,
        jobName: String,
        isLandscape: Boolean = false
    ) {
        try {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            if (printManager == null) {
                Toast.makeText(context, "خدمة الطباعة غير متوفرة على هذا الجهاز", Toast.LENGTH_SHORT).show()
                return
            }

            val adapter = object : PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes?,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback?,
                    extras: Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback?.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder(pdfFile.name)
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                        .build()
                    callback?.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor?,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback?
                ) {
                    if (destination == null) {
                        callback?.onWriteFailed("وجهة الطباعة غير صالحة")
                        return
                    }
                    try {
                        FileInputStream(pdfFile).use { input ->
                            FileOutputStream(destination.fileDescriptor).use { output ->
                                input.copyTo(output)
                            }
                        }
                        callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback?.onWriteFailed(e.message)
                    }
                }
            }

            val attributes = PrintAttributes.Builder()
                .setMediaSize(
                    if (isLandscape) PrintAttributes.MediaSize.ISO_A4.asLandscape()
                    else PrintAttributes.MediaSize.ISO_A4
                )
                .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                .build()

            printManager.print(jobName, adapter, attributes)
        } catch (e: Exception) {
            Toast.makeText(context, "تعذر تشغيل الطباعة: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadOfficialLogoBitmap(context: Context? = null): Bitmap? {
        try {
            if (context != null) {
                val res = BitmapFactory.decodeResource(context.resources, com.example.R.drawable.ic_app_logo)
                if (res != null) return res
            }
            val fallbackFiles = listOf(
                File("app/src/main/res/drawable/ic_app_logo.png"),
                File("public/assets/aistudio/photo_5886285093746187497_y__1__584fddd8.jpg")
            )
            for (f in fallbackFiles) {
                if (f.exists()) {
                    val bmp = BitmapFactory.decodeFile(f.absolutePath)
                    if (bmp != null) return bmp
                }
            }
        } catch (_: Exception) {}
        return null
    }

    private fun drawLogoInRoundedCrest(
        canvas: Canvas,
        logoBitmap: Bitmap?,
        rect: RectF,
        cornerRadius: Float,
        borderColor: Int,
        borderWidth: Float
    ) {
        val whiteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.WHITE
        }
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, whiteFill)

        if (logoBitmap != null) {
            val pad = rect.width() * 0.08f
            val dst = RectF(rect.left + pad, rect.top + pad, rect.right - pad, rect.bottom - pad)
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(logoBitmap, null, dst, bmpPaint)
        } else {
            val fallbackText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#082545")
                textSize = rect.height() * 0.28f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("أمجد", rect.centerX(), rect.centerY() + rect.height() * 0.1f, fallbackText)
        }

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = borderWidth
            color = borderColor
        }
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint)
    }

    // ──────────────────────────────────────────────────────────────────────────────
    // 2. تصدير ومشاركة وطباعة شهادة التقدير بصيغة PDF رسمية (Landscape A4)
    // ──────────────────────────────────────────────────────────────────────────────
    fun generateCertificatePdfFile(context: Context, cert: StudentCertificate): File? {
        return try {
            val pageWidth = 842  // A4 Landscape width in points
            val pageHeight = 595 // A4 Landscape height in points

            val pdfDocument = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = pdfDocument.startPage(pageInfo)

            drawCertificateOnCanvas(
                canvas = page.canvas,
                width = pageWidth.toFloat(),
                height = pageHeight.toFloat(),
                cert = cert,
                context = context
            )

            pdfDocument.finishPage(page)

            val safeName = cert.studentName.replace(Regex("[^\\p{L}\\p{N}_-]"), "_")
            val file = File(context.cacheDir, "شهادة_تقدير_${safeName}.pdf")
            FileOutputStream(file).use { out ->
                pdfDocument.writeTo(out)
            }
            pdfDocument.close()
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private val exportIoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun exportCertificatePdf(
        context: Context,
        cert: StudentCertificate,
        action: String = Intent.ACTION_SEND,
        directToWhatsApp: Boolean = false
    ) {
        exportIoScope.launch {
            val file = generateCertificatePdfFile(context, cert)
            withContext(Dispatchers.Main) {
                if (file == null) {
                    Toast.makeText(context, "حدث خطأ أثناء إنشاء ملف PDF للشهادة", Toast.LENGTH_SHORT).show()
                    return@withContext
                }
                shareOrViewFile(
                    context = context,
                    file = file,
                    mimeType = "application/pdf",
                    title = "${cert.title} - ${cert.studentName}",
                    caption = "🏅 ${cert.title} للطالب المتميز: ${cert.studentName}\n${cert.badgeTitle} — ${cert.sectionName}",
                    action = action,
                    directToWhatsApp = directToWhatsApp
                )
            }
        }
    }

    fun printCertificatePdf(context: Context, cert: StudentCertificate) {
        exportIoScope.launch {
            val file = generateCertificatePdfFile(context, cert)
            withContext(Dispatchers.Main) {
                if (file == null) {
                    Toast.makeText(context, "تعذر تجهيز ملف الشهادة للطباعة", Toast.LENGTH_SHORT).show()
                    return@withContext
                }
                printPdfFile(
                    context = context,
                    pdfFile = file,
                    jobName = "شهادة_${cert.studentName}",
                    isLandscape = true
                )
            }
        }
    }

    // ──────────────────────────────────────────────────────────────────────────────
    // 3. تصدير ومشاركة شهادة التقدير كصورة عالية الدقة PNG (1600x1120)
    // ──────────────────────────────────────────────────────────────────────────────
    fun generateCertificateBitmap(cert: StudentCertificate, context: Context? = null): Bitmap {
        val width = 1600
        val height = 1120
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawCertificateOnCanvas(
            canvas = canvas,
            width = width.toFloat(),
            height = height.toFloat(),
            cert = cert,
            context = context
        )
        return bitmap
    }

    fun shareCertificateAsImage(
        context: Context,
        cert: StudentCertificate,
        directToWhatsApp: Boolean = false
    ) {
        exportIoScope.launch {
            try {
                val bitmap = generateCertificateBitmap(cert, context)
                val safeName = cert.studentName.replace(Regex("[^\\p{L}\\p{N}_-]"), "_")
                val file = File(context.cacheDir, "بطاقة_شهادة_${safeName}.png")
                try {
                    FileOutputStream(file).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                } finally {
                    bitmap.recycle()
                }
                withContext(Dispatchers.Main) {
                    shareOrViewFile(
                        context = context,
                        file = file,
                        mimeType = "image/png",
                        title = "مشاركة صورة الشهادة - ${cert.studentName}",
                        caption = "🏅 ${cert.title}\n👤 الطالب: ${cert.studentName}\n🏫 ${cert.sectionName}\n✍️ ${cert.teacherName}",
                        action = Intent.ACTION_SEND,
                        directToWhatsApp = directToWhatsApp
                    )
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "تعذر مشاركة صورة الشهادة: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun drawCertificateOnCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        cert: StudentCertificate,
        context: Context? = null
    ) {
        val scale = width / 842f
        val theme = cert.frameTheme
        val primaryColor = theme.primaryColorHex.toInt()
        val borderColor = theme.borderColorHex.toInt()
        val ribbonColor = theme.ribbonColorHex.toInt()
        val logoBitmap = loadOfficialLogoBitmap(context)

        // 1. Deep Royal Luxury Background Gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width, height,
                intArrayOf(
                    Color.parseColor("#081021"),
                    Color.parseColor("#111E38"),
                    Color.parseColor("#0A1222")
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width, height, bgPaint)

        // Subtle Center Radial Aura
        val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width / 2f, height * 0.35f, width * 0.42f,
                Color.argb(38, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor)),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(width / 2f, height * 0.35f, width * 0.42f, auraPaint)

        // 2. Outer & Inner Ornamental Royal Frames
        val outerMargin = 20f * scale
        val innerMargin = 31f * scale

        val outerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f * scale
            color = borderColor
        }
        canvas.drawRoundRect(
            RectF(outerMargin, outerMargin, width - outerMargin, height - outerMargin),
            18f * scale,
            18f * scale,
            outerBorderPaint
        )

        val innerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f * scale
            color = primaryColor
            alpha = 190
        }
        canvas.drawRoundRect(
            RectF(innerMargin, innerMargin, width - innerMargin, height - innerMargin),
            12f * scale,
            12f * scale,
            innerBorderPaint
        )

        // Architectural Corner Ornaments
        val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = primaryColor
        }
        val cornerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f * scale
            color = primaryColor
        }
        val cIn = innerMargin + 8f * scale
        val cLen = 30f * scale
        // Top-Left
        canvas.drawLine(cIn, cIn, cIn + cLen, cIn, cornerStroke)
        canvas.drawLine(cIn, cIn, cIn, cIn + cLen, cornerStroke)
        canvas.drawCircle(innerMargin, innerMargin, 6.5f * scale, cornerPaint)
        // Top-Right
        canvas.drawLine(width - cIn, cIn, width - cIn - cLen, cIn, cornerStroke)
        canvas.drawLine(width - cIn, cIn, width - cIn, cIn + cLen, cornerStroke)
        canvas.drawCircle(width - innerMargin, innerMargin, 6.5f * scale, cornerPaint)
        // Bottom-Left
        canvas.drawLine(cIn, height - cIn, cIn + cLen, height - cIn, cornerStroke)
        canvas.drawLine(cIn, height - cIn, cIn, height - cIn - cLen, cornerStroke)
        canvas.drawCircle(innerMargin, height - innerMargin, 6.5f * scale, cornerPaint)
        // Bottom-Right
        canvas.drawLine(width - cIn, height - cIn, width - cIn - cLen, height - cIn, cornerStroke)
        canvas.drawLine(width - cIn, height - cIn, width - cIn, height - cIn - cLen, cornerStroke)
        canvas.drawCircle(width - innerMargin, height - innerMargin, 6.5f * scale, cornerPaint)

        val centerX = width / 2f

        // 3. Top Header Row: Right Platform Info + Center Official Amjad Logo Crest + Left Serial Info
        val topHeaderY = 58f * scale
        val rightTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 13f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val rightSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 10.5f * scale
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("منصات الأستاذ أمجد المحمدي التعليمية", width - 56f * scale, topHeaderY + 14f * scale, rightTitlePaint)
        canvas.drawText("القسم: ${cert.sectionName}", width - 56f * scale, topHeaderY + 32f * scale, rightSubPaint)

        val leftTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 12f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val leftSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 10.5f * scale
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText("وثيقة تكريم وتقدير رسمية معتمدة", 56f * scale, topHeaderY + 14f * scale, leftTitlePaint)
        canvas.drawText("الرقم المرجعي: #${cert.id.takeLast(5).uppercase()}", 56f * scale, topHeaderY + 32f * scale, leftSubPaint)

        // Official Logo Crest at Top Center
        val logoSize = 68f * scale
        val logoRect = RectF(
            centerX - logoSize / 2f,
            44f * scale,
            centerX + logoSize / 2f,
            44f * scale + logoSize
        )
        drawLogoInRoundedCrest(
            canvas = canvas,
            logoBitmap = logoBitmap,
            rect = logoRect,
            cornerRadius = 15f * scale,
            borderColor = primaryColor,
            borderWidth = 2.5f * scale
        )

        var currentY = 132f * scale

        // 4. Basmala with flanking lines
        val basmalaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 14.5f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", centerX, currentY, basmalaPaint)
        currentY += 32f * scale

        // 5. Certificate Main Title
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 27f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("✦  ${cert.title}  ✦", centerX, currentY, titlePaint)
        currentY += 24f * scale

        // 6. Badge Pill
        val badgeText = "🏅 وسام التكريم: ${cert.badgeTitle}"
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 13f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val badgeWidth = (badgeTextPaint.measureText(badgeText) + 46f * scale).coerceAtLeast(190f * scale)
        val badgeRect = RectF(
            centerX - badgeWidth / 2f,
            currentY - 16f * scale,
            centerX + badgeWidth / 2f,
            currentY + 10f * scale
        )
        val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            alpha = 42
        }
        canvas.drawRoundRect(badgeRect, 14f * scale, 14f * scale, badgeBgPaint)
        canvas.drawRoundRect(badgeRect, 14f * scale, 14f * scale, innerBorderPaint)
        canvas.drawText(badgeText, centerX, currentY + 1f * scale, badgeTextPaint)
        currentY += 32f * scale

        // 7. Intro line
        val introPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 13f * scale
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("يسرّ إدارة المنصة أن تمنح هذه الشهادة بكل فخر واعتزاز إلى الطالب المتميز:", centerX, currentY, introPaint)
        currentY += 14f * scale

        // 8. Student Name Royal Plaque
        val bannerWidth = 500f * scale
        val bannerHeight = 64f * scale
        val bannerRect = RectF(
            centerX - bannerWidth / 2f,
            currentY,
            centerX + bannerWidth / 2f,
            currentY + bannerHeight
        )
        val bannerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                bannerRect.left, bannerRect.top, bannerRect.right, bannerRect.bottom,
                intArrayOf(
                    Color.parseColor("#16233E"),
                    Color.parseColor("#1E3156"),
                    Color.parseColor("#16233E")
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(bannerRect, 14f * scale, 14f * scale, bannerBg)
        canvas.drawRoundRect(bannerRect, 14f * scale, 14f * scale, outerBorderPaint)

        val studentNamePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 24f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(cert.studentName, centerX, currentY + 34f * scale, studentNamePaint)

        val subStudentInfo = if (cert.studentNumber.isNotBlank()) {
            "الرقم الأكاديمي: ${cert.studentNumber} • ${cert.sectionName}"
        } else {
            cert.sectionName
        }
        val studentSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 11.5f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(subStudentInfo, centerX, currentY + 54f * scale, studentSubPaint)
        currentY += bannerHeight + 16f * scale

        // 9. Appreciation Text Box (Multiline RTL)
        val textBoxWidth = (width - 160f * scale).toInt()
        val appreciationPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F1F5F9")
            textSize = 14f * scale
        }
        val quotedText = "❝ ${cert.appreciationText} ❞"
        val staticLayout = StaticLayout.Builder
            .obtain(quotedText, 0, quotedText.length, appreciationPaint, textBoxWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(4f * scale, 1.15f)
            .build()

        val boxHeight = (staticLayout.height + 24f * scale).coerceAtLeast(60f * scale)
        val textBoxRect = RectF(
            centerX - textBoxWidth / 2f - 16f * scale,
            currentY,
            centerX + textBoxWidth / 2f + 16f * scale,
            currentY + boxHeight
        )
        val textBoxBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#080E1C")
            alpha = 200
        }
        canvas.drawRoundRect(textBoxRect, 12f * scale, 12f * scale, textBoxBg)
        canvas.drawRoundRect(textBoxRect, 12f * scale, 12f * scale, innerBorderPaint)

        canvas.save()
        canvas.translate(centerX - textBoxWidth / 2f, currentY + 12f * scale)
        staticLayout.draw(canvas)
        canvas.restore()

        currentY += boxHeight + 18f * scale

        // 10. Rank / Score Note
        if (cert.rankOrScoreNote.isNotBlank()) {
            val rankPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = primaryColor
                textSize = 13f * scale
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("★ ${cert.rankOrScoreNote} ★", centerX, currentY, rankPaint)
        }

        // 11. Footer Signatures & Official Seal with Mini Logo
        val footerY = height - 68f * scale
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            alpha = 100
            strokeWidth = 1f * scale
        }
        canvas.drawLine(70f * scale, footerY - 22f * scale, width - 70f * scale, footerY - 22f * scale, dividerPaint)

        // Right side: Issue Date
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 11f * scale
            textAlign = Paint.Align.RIGHT
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 13f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("تاريخ الإصدار والتكريم", width - 66f * scale, footerY, labelPaint)
        canvas.drawText(cert.issueDate, width - 66f * scale, footerY + 18f * scale, valuePaint)

        // Center: Verified Seal + Mini Logo
        val sealRect = RectF(
            centerX - 92f * scale,
            footerY - 12f * scale,
            centerX + 92f * scale,
            footerY + 22f * scale
        )
        canvas.drawRoundRect(sealRect, 18f * scale, 18f * scale, badgeBgPaint)
        canvas.drawRoundRect(sealRect, 18f * scale, 18f * scale, innerBorderPaint)

        val miniLogoRect = RectF(
            sealRect.right - 28f * scale,
            sealRect.top + 5f * scale,
            sealRect.right - 4f * scale,
            sealRect.bottom - 5f * scale
        )
        drawLogoInRoundedCrest(
            canvas = canvas,
            logoBitmap = logoBitmap,
            rect = miniLogoRect,
            cornerRadius = 6f * scale,
            borderColor = primaryColor,
            borderWidth = 1f * scale
        )

        val sealTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 11.5f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("✓ ختم الاعتماد الرسمي", centerX - 10f * scale, footerY + 9f * scale, sealTextPaint)

        // Left side: Teacher Signature
        val sigLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 11f * scale
            textAlign = Paint.Align.LEFT
        }
        val sigValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 14f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(cert.teacherTitle, 66f * scale, footerY, sigLabelPaint)
        canvas.drawText("✍️ ${cert.teacherName}", 66f * scale, footerY + 18f * scale, sigValuePaint)
    }

    // ──────────────────────────────────────────────────────────────────────────────
    // 4. الخطوة 4: توليد بطاقة إنجاز الطالب الأسبوعية المصورة لولي الأمر (PNG 1080x1380)
    // ──────────────────────────────────────────────────────────────────────────────
    fun generateParentAchievementCardBitmap(
        data: ParentAchievementCardData,
        context: Context? = null
    ): Bitmap {
        val width = 1080
        val height = 1380
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val logoBitmap = loadOfficialLogoBitmap(context)

        val accentColor = if (data.isQuranStudent) {
            Color.parseColor("#10B981") // Emerald
        } else {
            Color.parseColor("#00E5FF") // Cyan
        }
        val brandTeal = Color.parseColor("#059B9A")
        val brandOrange = Color.parseColor("#E86F1C")
        val goldColor = Color.parseColor("#F59E0B")

        // 1. Background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.parseColor("#081020"),
                    Color.parseColor("#111E38"),
                    Color.parseColor("#0B1325")
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Outer Card Border
        val cardMargin = 32f
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = accentColor
            alpha = 190
        }
        canvas.drawRoundRect(
            RectF(cardMargin, cardMargin, width - cardMargin, height - cardMargin),
            32f, 32f, borderPaint
        )

        var y = 64f
        val centerX = width / 2f

        // 2. Top Official Executive Header Banner with Official Amjad Logo
        val headerBannerRect = RectF(64f, y, width - 64f, y + 146f)
        val headerBannerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                headerBannerRect.left, headerBannerRect.top, headerBannerRect.right, headerBannerRect.bottom,
                intArrayOf(
                    Color.parseColor("#0F1D3A"),
                    Color.parseColor("#172B52")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(headerBannerRect, 24f, 24f, headerBannerBg)
        canvas.drawRoundRect(headerBannerRect, 24f, 24f, borderPaint)

        // Official Amjad Logo Crest on the Right of the Header Banner
        val headerLogoRect = RectF(width - 64f - 122f, y + 20f, width - 64f - 16f, y + 126f)
        drawLogoInRoundedCrest(
            canvas = canvas,
            logoBitmap = logoBitmap,
            rect = headerLogoRect,
            cornerRadius = 22f,
            borderColor = brandTeal,
            borderWidth = 3f
        )

        // Header Titles (Right-aligned next to the Logo)
        val textRightX = headerLogoRect.left - 22f
        val headerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 23f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("منصات الأستاذ أمجد المحمدي التعليمية", textRightX, y + 44f, headerTitlePaint)

        val cardTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 33f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("بطاقة إنجاز ومتابعة الطالب", textRightX, y + 86f, cardTitlePaint)

        val periodPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 20f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("الفترة: ${data.periodLabel} • التاريخ: ${data.issueDate}", textRightX, y + 122f, periodPaint)

        // Brand Accent Strip on Left of Header
        val orangeBadgeRect = RectF(88f, y + 44f, 250f, y + 102f)
        val orangeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brandOrange
            alpha = 38
        }
        val orangeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = brandOrange
        }
        canvas.drawRoundRect(orangeBadgeRect, 16f, 16f, orangeBgPaint)
        canvas.drawRoundRect(orangeBadgeRect, 16f, 16f, orangeBorderPaint)
        val officialTagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("تقرير معتمد ✓", orangeBadgeRect.centerX(), orangeBadgeRect.centerY() + 7f, officialTagPaint)

        y += 172f

        // 3. Student Identity Card
        val heroRect = RectF(64f, y, width - 64f, y + 178f)
        val surfacePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
        }
        canvas.drawRoundRect(heroRect, 24f, 24f, surfacePaint)
        canvas.drawRoundRect(heroRect, 24f, 24f, borderPaint)

        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("👤 ${data.studentName}", width - 98f, y + 66f, namePaint)

        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 23f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val sectionLine = if (data.studentNumber.isNotBlank()) {
            "${data.sectionName} • رقم: ${data.studentNumber}"
        } else {
            data.sectionName
        }
        canvas.drawText(sectionLine, width - 98f, y + 112f, sectionPaint)

        // Badge Pill on Left of Hero Card
        val badgeRect = RectF(94f, y + 34f, 336f, y + 144f)
        val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldColor
            alpha = 38
        }
        val badgeStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = goldColor
        }
        canvas.drawRoundRect(badgeRect, 20f, 20f, badgeBgPaint)
        canvas.drawRoundRect(badgeRect, 20f, 20f, badgeStrokePaint)

        val scorePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldColor
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("${data.overallScore.toInt()}%", badgeRect.centerX(), y + 82f, scorePaint)

        val badgeLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(data.badgeTitle, badgeRect.centerX(), y + 122f, badgeLabelPaint)

        y += 204f

        // 4. Four KPI Boxes (2x2 Grid)
        val boxW = (width - 128f - 24f) / 2f
        val boxH = 142f

        drawKpiBox(
            canvas = canvas,
            rect = RectF(64f + boxW + 24f, y, width - 64f, y + boxH),
            title = "نسبة المواظبة والحضور",
            value = "${data.attendanceRate.toInt()}%",
            sub = "حاضر: ${data.presentDays} • غياب: ${data.absentDays}",
            valueColor = Color.parseColor("#10B981")
        )
        drawKpiBox(
            canvas = canvas,
            rect = RectF(64f, y, 64f + boxW, y + boxH),
            title = data.primaryMetricTitle,
            value = data.primaryMetricValue,
            sub = if (data.isQuranStudent) "إنجاز الحلقة" else "التحصيل الدراسي",
            valueColor = accentColor
        )
        y += boxH + 22f

        drawKpiBox(
            canvas = canvas,
            rect = RectF(64f + boxW + 24f, y, width - 64f, y + boxH),
            title = data.secondaryMetricTitle,
            value = data.secondaryMetricValue,
            sub = if (data.isQuranStudent) "تثبيت المحفوظ" else "المتابعة اليومية",
            valueColor = Color.parseColor("#38BDF8")
        )
        drawKpiBox(
            canvas = canvas,
            rect = RectF(64f, y, 64f + boxW, y + boxH),
            title = "التقدير العام للفترة",
            value = data.badgeTitle,
            sub = "الدرجة الموزونة: ${data.overallScore.toInt()}%",
            valueColor = goldColor
        )
        y += boxH + 28f

        // 5. Visual Progress Bar Section
        val progRect = RectF(64f, y, width - 64f, y + 116f)
        canvas.drawRoundRect(progRect, 20f, 20f, surfacePaint)

        val progTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("مؤشر الإنجاز العام للطالب خلال الفترة", width - 96f, y + 42f, progTitlePaint)

        val progPercentPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText("${(data.progressFraction * 100).toInt()}%", 96f, y + 42f, progPercentPaint)

        val barTrack = RectF(96f, y + 66f, width - 96f, y + 92f)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
        }
        canvas.drawRoundRect(barTrack, 13f, 13f, trackPaint)

        val fillWidth = (barTrack.width() * data.progressFraction.coerceIn(0.08f, 1f))
        val barFill = RectF(barTrack.right - fillWidth, barTrack.top, barTrack.right, barTrack.bottom)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
        }
        canvas.drawRoundRect(barFill, 13f, 13f, fillPaint)

        y += 140f

        // 6. Highlights / Strengths
        if (data.strengths.isNotEmpty()) {
            val strRect = RectF(64f, y, width - 64f, y + 134f)
            canvas.drawRoundRect(strRect, 20f, 20f, surfacePaint)
            val strHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = goldColor
                textSize = 22f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText("★ أبرز نقاط التميز والإنجاز:", width - 96f, y + 38f, strHeaderPaint)

            val itemPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E2E8F0")
                textSize = 20f
                textAlign = Paint.Align.RIGHT
            }
            data.strengths.take(2).forEachIndexed { index, s ->
                canvas.drawText("• $s", width - 96f, y + 74f + index * 34f, itemPaint)
            }
            y += 156f
        }

        // 7. Teacher Note to Parent Box
        val noteBoxHeight = 190f
        val noteRect = RectF(64f, y, width - 64f, y + noteBoxHeight)
        val noteBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#172554")
            alpha = 190
        }
        canvas.drawRoundRect(noteRect, 22f, 22f, noteBgPaint)
        canvas.drawRoundRect(noteRect, 22f, 22f, borderPaint)

        val noteTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 23f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("✍️ رسالة وتوجيه الأستاذ أمجد المحمدي لولي الأمر:", width - 96f, y + 42f, noteTitlePaint)

        val noteTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 21f
        }
        val noteWidth = (width - 192).toInt()
        val noteText = data.teacherNote.ifBlank {
            "نشكر لكم متابعتكم الدائمة واهتمامكم بتحصيل ابنكم، ونسأل الله له التوفيق والنجاح."
        }
        val noteLayout = StaticLayout.Builder
            .obtain(noteText, 0, noteText.length, noteTextPaint, noteWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(4f, 1.15f)
            .setMaxLines(3)
            .build()

        canvas.save()
        canvas.translate(96f, y + 64f)
        noteLayout.draw(canvas)
        canvas.restore()

        // 8. Official Footer
        val footerY = height - 64f
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "إشراف واعتماد: الأستاذ أمجد المحمدي • بوابة المتابعة الذكية لولي الأمر",
            centerX,
            footerY,
            footerPaint
        )

        return bitmap
    }

    private fun drawKpiBox(
        canvas: Canvas,
        rect: RectF,
        title: String,
        value: String,
        sub: String,
        valueColor: Int
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.parseColor("#334155")
        }
        canvas.drawRoundRect(rect, 20f, 20f, bgPaint)
        canvas.drawRoundRect(rect, 20f, 20f, strokePaint)

        // Top Colored Accent Stripe on KPI Box
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = valueColor
        }
        canvas.drawRoundRect(
            RectF(rect.left + 20f, rect.top, rect.right - 20f, rect.top + 6f),
            3f, 3f, accentPaint
        )

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 20f
            textAlign = Paint.Align.RIGHT
        }
        val valPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = valueColor
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 18f
            textAlign = Paint.Align.RIGHT
        }

        canvas.drawText(title, rect.right - 24f, rect.top + 42f, titlePaint)
        canvas.drawText(value, rect.right - 24f, rect.top + 90f, valPaint)
        canvas.drawText(sub, rect.right - 24f, rect.top + 124f, subPaint)
    }

    fun shareParentAchievementCardImage(
        context: Context,
        data: ParentAchievementCardData,
        directToWhatsApp: Boolean = false
    ) {
        exportIoScope.launch {
            try {
                val bitmap = generateParentAchievementCardBitmap(data, context)
                val safeName = data.studentName.replace(Regex("[^\\p{L}\\p{N}_-]"), "_")
                val file = File(context.cacheDir, "بطاقة_إنجاز_${safeName}.png")
                try {
                    FileOutputStream(file).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                } finally {
                    bitmap.recycle()
                }

                val caption = buildString {
                    appendLine("🌟 *بطاقة إنجاز ومتابعة الطالب*")
                    appendLine("👤 الطالب: *${data.studentName}*")
                    appendLine("🏫 القسم: ${data.sectionName}")
                    appendLine("📅 الفترة: ${data.periodLabel}")
                    appendLine("📊 المواظبة: ${data.attendanceRate.toInt()}% | التقدير: *${data.badgeTitle}*")
                    appendLine("📌 ${data.primaryMetricTitle}: ${data.primaryMetricValue}")
                    appendLine("📌 ${data.secondaryMetricTitle}: ${data.secondaryMetricValue}")
                    if (data.teacherNote.isNotBlank()) {
                        appendLine()
                        appendLine("📝 *ملاحظة الأستاذ أمجد لولي الأمر:*")
                        appendLine(data.teacherNote)
                    }
                }

                withContext(Dispatchers.Main) {
                    shareOrViewFile(
                        context = context,
                        file = file,
                        mimeType = "image/png",
                        title = "إرسال بطاقة إنجاز الطالب لولي الأمر",
                        caption = caption,
                        action = Intent.ACTION_SEND,
                        directToWhatsApp = directToWhatsApp,
                        phone = data.parentPhone
                    )
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "تعذر إنشاء بطاقة الإنجاز المصورة: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // ──────────────────────────────────────────────────────────────────────────────
    // 5. تصدير وطباعة بطاقة الإنجاز كملف PDF رسمي لولي الأمر
    // ──────────────────────────────────────────────────────────────────────────────
    fun generateParentAchievementPdfFile(
        context: Context,
        data: ParentAchievementCardData
    ): File? {
        val payload = PdfReportExporter.ReportPayload(
            institutionName = "منصات الأستاذ أمجد المحمدي التعليمية",
            studentName = data.studentName,
            gradeOrClass = data.sectionName,
            dateOrPeriod = "${data.periodLabel} (${data.issueDate})",
            summaryMetrics = listOf(
                PdfReportExporter.ReportItem("نسبة الحضور", "${data.attendanceRate.toInt()}%"),
                PdfReportExporter.ReportItem("أيام الحضور / الغياب", "${data.presentDays} حاضر / ${data.absentDays} غائب"),
                PdfReportExporter.ReportItem("التقدير العام", data.badgeTitle),
                PdfReportExporter.ReportItem("الدرجة العامة", "${data.overallScore.toInt()}%")
            ),
            subjectScores = buildList {
                add(PdfReportExporter.ReportItem(data.primaryMetricTitle, data.primaryMetricValue, data.badgeTitle))
                add(PdfReportExporter.ReportItem(data.secondaryMetricTitle, data.secondaryMetricValue, "مكتمل"))
                data.strengths.forEachIndexed { idx, str ->
                    add(PdfReportExporter.ReportItem("نقطة تميز ${idx + 1}", str, "ممتاز"))
                }
            },
            teacherNotes = data.teacherNote.ifBlank {
                "نشكر لولي الأمر حسن المتابعة والتعاون المستمر في دعم مسيرة الطالب التعليمية."
            }
        )
        return PdfReportExporter.generateReportPdf(context, payload)
    }

    fun exportParentAchievementPdf(
        context: Context,
        data: ParentAchievementCardData,
        action: String = Intent.ACTION_SEND,
        directToWhatsApp: Boolean = false
    ) {
        exportIoScope.launch {
            val file = generateParentAchievementPdfFile(context, data)
            withContext(Dispatchers.Main) {
                if (file == null) {
                    Toast.makeText(context, "تعذر إنشاء ملف PDF لولي الأمر", Toast.LENGTH_SHORT).show()
                    return@withContext
                }
                shareOrViewFile(
                    context = context,
                    file = file,
                    mimeType = "application/pdf",
                    title = "تقرير متابعة الطالب - ${data.studentName}",
                    caption = "📄 التقرير الرسمي لمتابعة الطالب: ${data.studentName} (${data.periodLabel})",
                    action = action,
                    directToWhatsApp = directToWhatsApp,
                    phone = data.parentPhone
                )
            }
        }
    }

    fun printParentAchievementPdf(context: Context, data: ParentAchievementCardData) {
        exportIoScope.launch {
            val file = generateParentAchievementPdfFile(context, data)
            withContext(Dispatchers.Main) {
                if (file == null) {
                    Toast.makeText(context, "تعذر تجهيز التقرير للطباعة", Toast.LENGTH_SHORT).show()
                    return@withContext
                }
                printPdfFile(
                    context = context,
                    pdfFile = file,
                    jobName = "تقرير_ولي_الأمر_${data.studentName}",
                    isLandscape = false
                )
            }
        }
    }

    // ──────────────────────────────────────────────────────────────────────────────
    // Helper: المشاركة الذكية عبر FileProvider + دعم واتساب المباشر
    // ──────────────────────────────────────────────────────────────────────────────
    private fun shareOrViewFile(
        context: Context,
        file: File,
        mimeType: String,
        title: String,
        caption: String,
        action: String,
        directToWhatsApp: Boolean = false,
        phone: String = ""
    ) {
        try {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                file
            )

            if (action == Intent.ACTION_VIEW) {
                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, mimeType)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(Intent.createChooser(viewIntent, title))
                return
            }

            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            if (directToWhatsApp) {
                val formattedPhone = phone.replace(Regex("[^0-9]"), "").let {
                    if (it.startsWith("05") && it.length == 10) "966${it.substring(1)}" else it
                }
                if (formattedPhone.isNotBlank()) {
                    sendIntent.putExtra("jid", "$formattedPhone@s.whatsapp.net")
                }
                sendIntent.setPackage("com.whatsapp")
                try {
                    context.startActivity(sendIntent)
                    return
                } catch (_: Exception) {
                    // Try WhatsApp Business if standard WhatsApp is not installed
                    sendIntent.setPackage("com.whatsapp.w4b")
                    try {
                        context.startActivity(sendIntent)
                        return
                    } catch (_: Exception) {
                        sendIntent.setPackage(null)
                    }
                }
            }

            val chooser = Intent.createChooser(sendIntent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "تعذر مشاركة الملف: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
