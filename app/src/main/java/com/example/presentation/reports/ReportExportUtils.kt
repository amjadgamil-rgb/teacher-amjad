package com.example.presentation.reports

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import com.example.domain.model.Assignment
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.ClassRoom
import com.example.domain.model.Exam
import com.example.domain.model.ExamSubmission
import com.example.domain.model.Question
import com.example.domain.model.QuranRecitationRecord
import com.example.domain.model.Student
import com.example.domain.model.Submission
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object ReportExportUtils {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val primaryColor = AndroidColor.rgb(15, 44, 89)      // Deep Navy / Slate
    private val accentColor = AndroidColor.rgb(0, 188, 212)       // Neon Cyan
    private val headerBgColor = AndroidColor.rgb(240, 244, 248)  // Light Slate
    private val borderColor = AndroidColor.rgb(218, 224, 233)    // Soft Gray Border
    private val darkTextColor = AndroidColor.rgb(33, 37, 41)
    private val mutedTextColor = AndroidColor.rgb(108, 117, 125)

    // ==========================================
    // 1. STUDENT REPORT (PDF & SHARE)
    // ==========================================

    fun shareStudentReport(
        context: Context,
        student: Student,
        className: String,
        performance: StudentPerformance,
        period: String,
        teacherNotes: String = ""
    ) {
        val currentDate = SimpleDateFormat("yyyy/MM/dd", Locale("ar")).format(Date())
        val shareText = buildString {
            appendLine("══════════════════════════════")
            appendLine("📚 تطبيق الأستاذ أمجد التعليمي 📚")
            appendLine("📋 تقرير الأداء الأكاديمي الشامل للطالب")
            appendLine("══════════════════════════════")
            appendLine("👤 اسم الطالب: ${student.name}")
            appendLine("🏫 الفصل: ${className.ifBlank { "غير محدد" }}")
            appendLine("📅 تاريخ الإنشاء: $currentDate")
            appendLine("⏱️ الفترة المحددة: $period")
            appendLine("🎖️ التقييم العام: ${performance.evaluationLevel.title} (${performance.compositeScore.toInt()}%)")
            if (performance.selfComparisonText.isNotBlank()) {
                appendLine("📈 مؤشر التطور: ${performance.selfComparisonText}")
            }
            appendLine("──────────────────────────────")
            appendLine("⚖️ تفصيل المحاور الأكاديمية:")
            appendLine("• درجات الاختبارات (40%): ${performance.avgExamScore.toInt()}% (عدد: ${performance.totalExamsTaken} | نسبة النجاح: ${performance.examPassRate.toInt()}%)")
            appendLine("• درجات الواجبات (25%): ${performance.avgAssignmentScore.toInt()}% (مسلّم: ${performance.totalAssignmentsSubmitted})")
            appendLine("• درجات التسميع والقرآن (25%): ${performance.quranRecitationAvgScore.toInt()}% (جلسات: ${performance.quranRecitationCount})")
            appendLine("• نسبة الحضور والمواظبة (10%): ${performance.attendanceRate.toInt()}% (حضور: ${performance.presentCount} | غياب: ${performance.absentCount} | تأخر: ${performance.lateCount} | بعذر: ${performance.excusedCount})")
            if (performance.quranMemorizedAyahsCount > 0) {
                appendLine("• حفظ القرآن الكريم: ${performance.quranMemorizedAyahsCount} آية (${performance.quranPlansCompletedCount} خطط مكتملة)")
            }
            if (performance.strengths.isNotEmpty()) {
                appendLine("──────────────────────────────")
                appendLine("✨ أبرز نقاط القوة والتميز:")
                performance.strengths.forEach { appendLine("• $it") }
            }
            val allNeeds = (performance.weaknesses + performance.followUpReasons).distinct()
            if (allNeeds.isNotEmpty()) {
                appendLine("──────────────────────────────")
                appendLine("💡 نقاط تحتاج إلى متابعة ودعم:")
                allNeeds.forEach { appendLine("• $it") }
            }
            if (teacherNotes.isNotBlank()) {
                appendLine("──────────────────────────────")
                appendLine("📝 توجيهات وملاحظات الأستاذ أمجد المحمدي:")
                appendLine(teacherNotes)
            }
            appendLine("══════════════════════════════")
            appendLine("✨ تم استخراج التقرير آلياً عبر منصة الأستاذ أمجد")
        }

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "مشاركة تقرير الطالب: ${student.name}"))
    }

    fun exportStudentPdf(
        context: Context,
        student: Student,
        className: String,
        performance: StudentPerformance,
        period: String,
        teacherNotes: String = ""
    ) {
        try {
            val engine = PdfReportEngine(
                context = context,
                reportTitle = "📋 تقرير أداء الطالب الشامل",
                sectionName = className.ifBlank { "الفصل العام" },
                period = period
            )

            // Student Info Card
            engine.drawStudentInfoCard(
                studentName = student.name,
                className = className.ifBlank { "غير محدد" },
                period = period,
                additionalInfo = mapOf(
                    "المعدل العام" to "${performance.compositeScore.toInt()}%",
                    "التقييم" to performance.evaluationLevel.title,
                    "نسبة الحضور" to "${performance.attendanceRate.toInt()}%"
                )
            )

            // Academic Metrics (4 Pillars)
            engine.drawStatsGrid(
                listOf(
                    "المعدل العام" to "${performance.compositeScore.toInt()}%",
                    "الاختبارات (40%)" to "${performance.avgExamScore.toInt()}%",
                    "الواجبات (25%)" to "${performance.avgAssignmentScore.toInt()}%",
                    "التسميع والقرآن (25%)" to "${performance.quranRecitationAvgScore.toInt()}%"
                )
            )

            engine.drawStatsGrid(
                listOf(
                    "المواظبة (10%)" to "${performance.attendanceRate.toInt()}%",
                    "أيام الحضور" to "${performance.presentCount}",
                    "أيام الغياب" to "${performance.absentCount}",
                    "الآيات المحفوظة" to "${performance.quranMemorizedAyahsCount}"
                )
            )

            if (performance.strengths.isNotEmpty()) {
                engine.drawBulletList("✨ نقاط القوة والتميز الملحوظة:", performance.strengths, isPositive = true)
            }

            val allNeeds = (performance.weaknesses + performance.followUpReasons).distinct()
            if (allNeeds.isNotEmpty()) {
                engine.drawBulletList("⚠️ نقاط ومجالات تحتاج إلى تحسين ومتابعة:", allNeeds, isPositive = false)
            }

            // Teacher Remarks
            val noteText = teacherNotes.ifBlank {
                when (performance.evaluationLevel) {
                    StudentEvaluationLevel.EXCELLENT -> "طالب متميز يظهر تفوقاً ملحوظاً وانضباطاً عالياً. نوصي باستمرار تشجيعه ودعمه."
                    StudentEvaluationLevel.VERY_GOOD -> "مستوى جيد جداً ومبشر، مع إمكانية الوصول إلى أعلى درجات التفوق بالمواظبة."
                    StudentEvaluationLevel.GOOD -> "أداء مستقر، ويحتاج إلى التركيز الإضافي في مراجعة الاختبارات والتسميع."
                    StudentEvaluationLevel.ACCEPTABLE -> "أداء مقبول، ويحتاج الطالب إلى مزيد من المذاكرة والمواظبة على تسليم الواجبات."
                    StudentEvaluationLevel.NEEDS_FOLLOW_UP -> "يتطلب الطالب خطة متابعة وتوجيه مباشر لتعويض الفاقد التعليمي وتحسين الأداء."
                }
            }
            engine.drawTeacherNotesBox(noteText)

            saveAndOpenPdf(context, engine.finish(), "تقرير_طالب_${student.name.replace(" ", "_")}.pdf")
        } catch (e: Exception) {
            Toast.makeText(context, "خطأ في إنشاء PDF: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    // ==========================================
    // 1.1 WEEKLY STUDENT REPORT (PDF & PARENT SHARE)
    // ==========================================

    fun generateWeeklyParentMessageText(
        student: Student,
        className: String,
        performance: StudentPerformance,
        weekPeriod: String = "الأسبوع الحالي",
        teacherNotes: String = ""
    ): String {
        val currentDate = SimpleDateFormat("yyyy/MM/dd", Locale("ar")).format(Date())
        return buildString {
            appendLine("السلام عليكم ورحمة الله وبركاته،")
            appendLine("الأفاضل أولياء أمور الطالب/ة: *${student.name}* المحترمين 🌹")
            appendLine("نشارككم تقرير الأداء والمتابعة الأسبوعي:")
            appendLine("━━━━━━━━━━━━━━━━━━━")
            appendLine("🏫 *الفصل/الحلقة:* ${className.ifBlank { "العامة" }}")
            appendLine("🗓️ *الفترة:* $weekPeriod ($currentDate)")
            appendLine("🎖️ *التقييم العام:* ${performance.evaluationLevel.title} (${performance.compositeScore.toInt()}%)")
            appendLine("━━━━━━━━━━━━━━━━━━━")
            appendLine("📊 *ملخص الحضور والدرجات الأسبوعي:*")
            appendLine("• 📅 *نسبة الحضور:* ${performance.attendanceRate.toInt()}% (حضور: ${performance.presentCount} | غياب: ${performance.absentCount} | تأخر: ${performance.lateCount})")
            appendLine("• 📝 *متوسط الاختبارات:* ${performance.avgExamScore.toInt()}%")
            appendLine("• 📚 *متوسط الواجبات:* ${performance.avgAssignmentScore.toInt()}% (${performance.totalAssignmentsSubmitted} منجزة)")
            if (performance.quranRecitationCount > 0 || performance.quranMemorizedAyahsCount > 0) {
                appendLine("• 📖 *القرآن والتسميع:* ${performance.quranRecitationAvgScore.toInt()}% (تم إنجاز ${performance.quranMemorizedAyahsCount} آية في ${performance.quranRecitationCount} جلسات)")
            }
            if (teacherNotes.isNotBlank()) {
                appendLine("━━━━━━━━━━━━━━━━━━━")
                appendLine("💬 *توجيه وملاحظة المعلم:*")
                appendLine(teacherNotes)
            }
            appendLine("━━━━━━━━━━━━━━━━━━━")
            appendLine("شاكرين ومقدرين حسن تعاونكم ومتابعتكم المستمرة لابنكم.")
            appendLine("مع تحيات معلم المادة: *الأستاذ أمجد المحمدي* ✍️")
        }
    }

    fun exportWeeklyStudentPerformancePdf(
        context: Context,
        student: Student,
        className: String,
        performance: StudentPerformance,
        weekPeriod: String = "الأسبوع الحالي",
        teacherNotes: String = "",
        attendanceRecords: List<AttendanceRecord> = emptyList(),
        exams: List<ExamSubmission> = emptyList(),
        examDetails: List<Exam> = emptyList(),
        assignments: List<Submission> = emptyList(),
        assignmentDetails: List<Assignment> = emptyList(),
        recitations: List<QuranRecitationRecord> = emptyList(),
        action: String = Intent.ACTION_VIEW
    ) {
        try {
            val sectionType = if (student.isQuranStudent) "حلقة ربيعة بن كعب الأسلمي" else "المدرسة الحكومية"
            val engine = PdfReportEngine(
                context = context,
                reportTitle = "📅 تقرير الأداء والمتابعة الأسبوعي لولي الأمر",
                sectionName = "$sectionType — ${className.ifBlank { "الفصل العام" }}",
                period = weekPeriod
            )

            // Student Info Card
            engine.drawStudentInfoCard(
                studentName = student.name,
                className = className.ifBlank { "العامة" },
                period = weekPeriod,
                additionalInfo = mapOf(
                    "المعدل العام" to "${performance.compositeScore.toInt()}%",
                    "التقييم" to performance.evaluationLevel.title,
                    "نسبة الحضور" to "${performance.attendanceRate.toInt()}%",
                    "القسم" to if (student.isQuranStudent) "قرآن كريم" else "تعليم عام"
                )
            )

            // Weekly KPIs
            engine.drawStatsGrid(
                listOf(
                    "نسبة الحضور" to "${performance.attendanceRate.toInt()}%",
                    "متوسط الاختبارات" to "${performance.avgExamScore.toInt()}%",
                    "متوسط الواجبات" to "${performance.avgAssignmentScore.toInt()}%",
                    "المعدل الأسبوعي" to "${performance.compositeScore.toInt()}%"
                )
            )

            // Attendance Records Table if available
            if (attendanceRecords.isNotEmpty()) {
                engine.drawSectionTitle("📅 سجل الحضور والانضباط الأسبوعي")
                val attHeaders = listOf("اليوم / التاريخ", "حالة الحضور", "ملاحظات الحضور")
                val attWeights = listOf(0.35f, 0.25f, 0.40f)
                val attRows = attendanceRecords.take(7).map { att ->
                    val formattedDate = try {
                        if (att.createdAt > 0L) SimpleDateFormat("yyyy/MM/dd (EEEE)", Locale("ar")).format(Date(att.createdAt))
                        else att.date.ifBlank { "اليوم" }
                    } catch (e: Exception) {
                        att.date.ifBlank { "اليوم" }
                    }
                    val statusLabel = when (att.status) {
                        AttendanceStatus.PRESENT -> "حاضر"
                        AttendanceStatus.ABSENT -> "غائب"
                        AttendanceStatus.LATE -> "متأخر"
                        AttendanceStatus.EXCUSED -> "بعذر"
                    }
                    listOf(formattedDate, statusLabel, att.note.ifBlank { att.notes.ifBlank { "—" } })
                }
                engine.drawRtlTable(attHeaders, attWeights, attRows, highlightFirstColumn = false)
            }

            // Exams Table if available
            if (exams.isNotEmpty()) {
                engine.drawSectionTitle("📝 نتائج الاختبارات والتقييمات القصيرة")
                val examHeaders = listOf("اسم الاختبار / المادة", "الدرجة", "النسبة", "الملاحظات")
                val examWeights = listOf(0.40f, 0.20f, 0.15f, 0.25f)
                val examRows = exams.take(6).map { sub ->
                    val exam = examDetails.find { it.id == sub.examId }
                    val title = exam?.title ?: "اختبار أسبوعي"
                    val maxScore = exam?.totalScore ?: 100
                    val pct = if (maxScore > 0) (sub.score.toFloat() / maxScore.toFloat() * 100).toInt() else sub.score
                    val feedback = sub.teacherFeedback.ifBlank { if (pct >= 85) "ممتاز" else if (pct >= 65) "جيد" else "يحتاج مراجعة" }
                    listOf(title, "${sub.score} / $maxScore", "$pct%", feedback)
                }
                engine.drawRtlTable(examHeaders, examWeights, examRows, highlightFirstColumn = false)
            }

            // Assignments List if available
            if (assignments.isNotEmpty()) {
                val assignItems = assignments.take(4).map { sub ->
                    val assign = assignmentDetails.find { it.id == sub.assignmentId }
                    val title = assign?.title ?: "واجب أسبوعي"
                    val scoreStr = if (sub.score != null) "${sub.score}/${assign?.effectiveMaxScore ?: 100}" else "تم التسليم"
                    val lateStr = if (sub.isLate) "(متأخر)" else "(في الموعد)"
                    "$title: $scoreStr $lateStr"
                }
                engine.drawBulletList("📚 الواجبات والأنشطة الأسبوعية:", assignItems, isPositive = true)
            }

            // Quran Sessions if available
            if (recitations.isNotEmpty()) {
                val recitationItems = recitations.take(4).map { rec ->
                    val surahInfo = "سورة ${rec.surahName} (الآيات ${rec.fromAyah}-${rec.toAyah})"
                    val typeStr = when (rec.type) {
                        com.example.domain.model.RecitationType.NEW_MEMORIZATION -> "حفظ جديد"
                        com.example.domain.model.RecitationType.REVISION -> "مراجعة"
                        com.example.domain.model.RecitationType.CONSOLIDATION -> "تثبيت"
                    }
                    "$surahInfo [$typeStr] — التقييم: ${rec.score}% (الأخطاء: ${rec.totalErrors})"
                }
                engine.drawBulletList("📖 جلسات تلاوة وحفظ القرآن الكريم:", recitationItems, isPositive = true)
            }

            // Teacher note to parents
            val defaultParentNote = when (performance.evaluationLevel) {
                StudentEvaluationLevel.EXCELLENT -> "نود أن نهنئكم على المستوى الاستثنائي والمتميز الذي أظهره الطالب خلال هذا الأسبوع من حيث الانضباط، التحصيل والدرجات العالية. نرجو استمرار تشجيعه ودعمه لمواصلة التميز."
                StudentEvaluationLevel.VERY_GOOD -> "أداء مبارك وجيد جداً خلال الأسبوع، ويظهر الطالب حرصاً واجتهاداً واضحاً. بالمزيد من التركيز ومراجعة الملاحظات سيصل لأعلى درجات التفوق بإذن الله."
                StudentEvaluationLevel.GOOD -> "مستوى الطالب جيد ومستقر، ونوصي بمتابعة المذاكرة المنزلية اليومية ومراجعة الاختبارات والواجبات لتعزيز التحصيل بشكل أفضل."
                StudentEvaluationLevel.ACCEPTABLE -> "أداء مقبول، ويحتاج الطالب لمزيد من العناية المنزلية المشتركة وتنظيم وقت الاستذكار لرفع درجات الاختبارات وضمان تسليم الواجبات في مواعيدها."
                StudentEvaluationLevel.NEEDS_FOLLOW_UP -> "نأمل من ولي الأمر الكريم التكرم بالتواصل المباشر مع المعلم لمناقشة خطة دعم فردية وتعويض الفاقد وتحسين مستوى الحضور والدرجات."
            }
            val finalParentNote = teacherNotes.ifBlank { defaultParentNote }
            engine.drawTeacherNotesBox(finalParentNote)

            val safeStudentName = student.name.replace(" ", "_").take(20)
            val fileName = "تقرير_أسبوعي_${safeStudentName}_${SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())}.pdf"
            saveAndOpenPdf(context, engine.finish(), fileName, action)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "خطأ في إنشاء تقرير الأداء الأسبوعي: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    fun shareWeeklyStudentPerformanceWithParent(
        context: Context,
        student: Student,
        className: String,
        performance: StudentPerformance,
        weekPeriod: String = "الأسبوع الحالي",
        teacherNotes: String = "",
        attendanceRecords: List<AttendanceRecord> = emptyList(),
        exams: List<ExamSubmission> = emptyList(),
        examDetails: List<Exam> = emptyList(),
        assignments: List<Submission> = emptyList(),
        assignmentDetails: List<Assignment> = emptyList(),
        recitations: List<QuranRecitationRecord> = emptyList()
    ) {
        exportWeeklyStudentPerformancePdf(
            context = context,
            student = student,
            className = className,
            performance = performance,
            weekPeriod = weekPeriod,
            teacherNotes = teacherNotes,
            attendanceRecords = attendanceRecords,
            exams = exams,
            examDetails = examDetails,
            assignments = assignments,
            assignmentDetails = assignmentDetails,
            recitations = recitations,
            action = Intent.ACTION_SEND
        )
    }

    // ==========================================
    // 2. CLASS REPORT (PDF & SHARE)
    // ==========================================

    fun shareClassReport(
        context: Context,
        className: String,
        grade: String,
        academicYear: String,
        totalStudents: Int,
        overallAvg: Float,
        attRate: Float,
        examAvg: Float,
        assignAvg: Float,
        recitationAvg: Float,
        totalAyahs: Int,
        needsSupportNames: List<String>
    ) {
        val currentDate = SimpleDateFormat("yyyy/MM/dd", Locale("ar")).format(Date())
        val shareText = buildString {
            appendLine("══════════════════════════════")
            appendLine("🏫 تطبيق الأستاذ أمجد - تقرير أداء الفصل 🏫")
            appendLine("══════════════════════════════")
            appendLine("📌 الفصل: $className ($grade)")
            appendLine("📅 العام الدراسي: $academicYear")
            appendLine("🗓️ تاريخ الاستخراج: $currentDate")
            appendLine("👥 إجمالي الطلاب: $totalStudents طالب")
            appendLine("──────────────────────────────")
            appendLine("📊 المؤشرات الأكاديمية والتحصيلية للفصل:")
            appendLine("• المعدل الأكاديمي العام: ${overallAvg.toInt()}%")
            appendLine("• نسبة الحضور والمواظبة: ${attRate.toInt()}%")
            appendLine("• متوسط درجات الاختبارات: ${examAvg.toInt()}%")
            appendLine("• متوسط درجات الواجبات: ${assignAvg.toInt()}%")
            appendLine("• متوسط درجات التسميع: ${recitationAvg.toInt()}%")
            appendLine("• إجمالي الآيات المحفوظة: $totalAyahs آية")
            if (needsSupportNames.isNotEmpty()) {
                appendLine("──────────────────────────────")
                appendLine("⚠️ طلاب بحاجة إلى متابعة إضافية (${needsSupportNames.size}):")
                needsSupportNames.forEach { appendLine("• $it") }
            }
            appendLine("══════════════════════════════")
            appendLine("✨ تم استخراج التقرير آلياً عبر تطبيق الأستاذ أمجد")
        }

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "مشاركة تقرير فصل: $className"))
    }

    fun exportClassPdf(
        context: Context,
        className: String,
        grade: String,
        academicYear: String,
        totalStudents: Int,
        overallAvg: Float,
        attRate: Float,
        examAvg: Float,
        assignAvg: Float,
        recitationAvg: Float,
        totalAyahs: Int,
        studentPerformances: List<StudentPerformance> = emptyList(),
        needsSupport: List<Pair<StudentPerformance, List<String>>> = emptyList()
    ) {
        try {
            val engine = PdfReportEngine(
                context = context,
                reportTitle = "🏫 تقرير أداء الفصل الأكاديمي الشامل",
                sectionName = "$className — $grade",
                period = academicYear
            )

            // Info Card
            engine.drawStudentInfoCard(
                studentName = "الفصل: $className ($grade)",
                className = className,
                period = academicYear,
                additionalInfo = mapOf(
                    "العام الدراسي" to academicYear,
                    "عدد الطلاب" to "$totalStudents طالب",
                    "المعدل العام" to "${overallAvg.toInt()}%",
                    "نسبة الحضور" to "${attRate.toInt()}%"
                )
            )

            // Metrics Grid
            engine.drawStatsGrid(
                listOf(
                    "المعدل العام" to "${overallAvg.toInt()}%",
                    "نسبة الحضور" to "${attRate.toInt()}%",
                    "متوسط الاختبارات" to "${examAvg.toInt()}%",
                    "متوسط الواجبات" to "${assignAvg.toInt()}%"
                )
            )
            engine.drawStatsGrid(
                listOf(
                    "متوسط التسميع" to "${recitationAvg.toInt()}%",
                    "الآيات المحفوظة" to "$totalAyahs",
                    "إجمالي الطلاب" to "$totalStudents",
                    "حالات المتابعة" to "${needsSupport.size}"
                )
            )

            // Top Students Table
            val topStudents = studentPerformances.sortedByDescending { it.compositeScore }.take(7)
            if (topStudents.isNotEmpty()) {
                engine.drawSectionTitle("🏆 أوائل الطلاب المتفوقين في الفصل")
                val topHeaders = listOf("م", "اسم الطالب", "المعدل العام", "التقدير")
                val topWeights = listOf(0.12f, 0.48f, 0.20f, 0.20f)
                val topRows = topStudents.mapIndexed { idx, s ->
                    listOf("${idx + 1}", s.student.name, "${s.compositeScore.toInt()}%", s.evaluationLevel.title)
                }
                engine.drawRtlTable(topHeaders, topWeights, topRows, highlightFirstColumn = true)
            }

            // Students needing support
            if (needsSupport.isNotEmpty()) {
                val supportItems = needsSupport.take(6).map { (s, reasons) ->
                    "${s.student.name}: ${reasons.joinToString("، ")}"
                }
                engine.drawBulletList("⚠️ طلاب يحتاجون إلى متابعة ودعم أكاديمي وسلوكي:", supportItems, isPositive = false)
            }

            saveAndOpenPdf(context, engine.finish(), "تقرير_فصل_${className.replace(" ", "_")}.pdf")
        } catch (e: Exception) {
            Toast.makeText(context, "خطأ في إنشاء PDF: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    // ==========================================
    // 3. ATTENDANCE REPORT (PDF & SHARE)
    // ==========================================

    fun shareAttendanceReport(
        context: Context,
        period: String,
        className: String?,
        totalDays: Int,
        attendanceRate: Float,
        presentCount: Int,
        absentCount: Int,
        lateCount: Int,
        excusedCount: Int,
        studentPerformances: List<StudentPerformance>
    ) {
        val currentDate = SimpleDateFormat("yyyy/MM/dd", Locale("ar")).format(Date())
        val shareText = buildString {
            appendLine("══════════════════════════════")
            appendLine("📋 تقرير الحضور والمواظبة - تطبيق الأستاذ أمجد")
            appendLine("══════════════════════════════")
            appendLine("🏫 النطاق: ${className ?: "جميع الفصول"}")
            appendLine("⏱️ الفترة: $period")
            appendLine("📅 تاريخ الإنشاء: $currentDate")
            appendLine("──────────────────────────────")
            appendLine("📊 إحصائيات الحضور الإجمالية:")
            appendLine("• نسبة الحضور العامة: ${attendanceRate.toInt()}%")
            appendLine("• إجمالي السجلات: $totalDays سجل")
            appendLine("• حاضر: $presentCount | غائب: $absentCount | متأخر: $lateCount | بعذر: $excusedCount")
            appendLine("──────────────────────────────")
            appendLine("👥 سجل حضور الطلاب (الأعلى مواظبة):")
            studentPerformances.sortedByDescending { it.attendanceRate }.take(15).forEachIndexed { idx, s ->
                appendLine("${idx + 1}. ${s.student.name}: ${s.attendanceRate.toInt()}% (ح:${s.presentCount} | غ:${s.absentCount} | ت:${s.lateCount} | ع:${s.excusedCount})")
            }
            appendLine("══════════════════════════════")
            appendLine("✨ تم الاستخراج عبر منصة الأستاذ أمجد")
        }

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "مشاركة تقرير الحضور"))
    }

    fun exportAttendancePdf(
        context: Context,
        period: String,
        className: String?,
        totalDays: Int,
        attendanceRate: Float,
        presentCount: Int,
        absentCount: Int,
        lateCount: Int,
        excusedCount: Int,
        studentPerformances: List<StudentPerformance>
    ) {
        try {
            val sectionName = className ?: "حلقة ربيعة بن كعب الأسلمي"
            val engine = PdfReportEngine(
                context = context,
                reportTitle = "📋 تقرير الحضور والمواظبة",
                sectionName = sectionName,
                period = period
            )

            // KPI Stats Grid
            engine.drawStatsGrid(
                listOf(
                    "إجمالي السجلات" to "$totalDays",
                    "نسبة الحضور" to "${attendanceRate.toInt()}%",
                    "إجمالي الحاضرين" to "$presentCount",
                    "الغياب والتأخر" to "${absentCount + lateCount}"
                )
            )

            engine.drawSectionTitle("📊 جدول نسب الحضور والمواظبة للطلاب")
            val sortedStudents = studentPerformances.sortedByDescending { it.attendanceRate }
            val headers = listOf("م", "اسم الطالب", "حاضر", "غائب", "متأخر", "بعذر", "النسبة")
            val columnWeights = listOf(0.08f, 0.38f, 0.11f, 0.11f, 0.11f, 0.11f, 0.10f)
            val rows = sortedStudents.mapIndexed { idx, s ->
                listOf(
                    "${idx + 1}",
                    s.student.name,
                    "${s.presentCount}",
                    "${s.absentCount}",
                    "${s.lateCount}",
                    "${s.excusedCount}",
                    "${s.attendanceRate.toInt()}%"
                )
            }
            engine.drawRtlTable(headers, columnWeights, rows, highlightFirstColumn = true)

            val safeSection = sectionName.replace(" ", "_").filter { it.isLetterOrDigit() || it == '_' }
            val safePeriod = period.replace(" ", "_").filter { it.isLetterOrDigit() || it == '_' }
            saveAndOpenPdf(context, engine.finish(), "تقرير_الحضور_${safeSection}_${safePeriod}.pdf")
        } catch (e: Exception) {
            Toast.makeText(context, "خطأ في إنشاء PDF: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    // ==========================================
    // 4. ASSIGNMENTS REPORT (PDF & SHARE)
    // ==========================================

    fun shareAssignmentsReport(
        context: Context,
        period: String,
        className: String?,
        totalAssignments: Int,
        totalSubmissions: Int,
        submittedCount: Int,
        notSubmittedCount: Int,
        lateCount: Int,
        avgScore: Float,
        completionRate: Float
    ) {
        val currentDate = SimpleDateFormat("yyyy/MM/dd", Locale("ar")).format(Date())
        val shareText = buildString {
            appendLine("══════════════════════════════")
            appendLine("📝 تقرير أداء الواجبات المدرسية - تطبيق الأستاذ أمجد")
            appendLine("══════════════════════════════")
            appendLine("🏫 النطاق: ${className ?: "جميع الفصول"}")
            appendLine("⏱️ الفترة: $period")
            appendLine("📅 تاريخ الإنشاء: $currentDate")
            appendLine("──────────────────────────────")
            appendLine("📊 إحصائيات الواجبات:")
            appendLine("• إجمالي الواجبات المطروحة: $totalAssignments")
            appendLine("• نسبة إنجاز الواجبات: ${completionRate.toInt()}%")
            appendLine("• متوسط درجات الواجبات: ${avgScore.toInt()}%")
            appendLine("• إجمالي التسليمات: $submittedCount (منها متأخر: $lateCount)")
            appendLine("• واجبات غير مسلّمة: $notSubmittedCount")
            appendLine("══════════════════════════════")
            appendLine("✨ تم الاستخراج عبر تطبيق الأستاذ أمجد")
        }

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "مشاركة تقرير الواجبات"))
    }

    fun exportAssignmentsPdf(
        context: Context,
        period: String,
        className: String?,
        totalAssignments: Int,
        totalSubmissions: Int,
        submittedCount: Int,
        notSubmittedCount: Int,
        lateCount: Int,
        avgScore: Float,
        completionRate: Float
    ) {
        try {
            val sectionName = className ?: "المدرسة الحكومية / حلقة ربيعة بن كعب"
            val engine = PdfReportEngine(
                context = context,
                reportTitle = "📚 تقرير الواجبات والأنشطة المدرسية",
                sectionName = sectionName,
                period = period
            )

            engine.drawStatsGrid(
                listOf(
                    "إجمالي التكليفات" to "$totalAssignments",
                    "نسبة الإنجاز" to "${completionRate.toInt()}%",
                    "متوسط الدرجات" to "${avgScore.toInt()}%",
                    "المسلّمة بنجاح" to "$submittedCount"
                )
            )

            engine.drawStatsGrid(
                listOf(
                    "غير المسلّمة" to "$notSubmittedCount",
                    "التسليمات المتأخرة" to "$lateCount",
                    "إجمالي التسليمات" to "$totalSubmissions",
                    "مؤشر الالتزام" to if (completionRate >= 80f) "ملتزم جداً" else "يحتاج تنبيه"
                )
            )

            engine.drawBulletList(
                "📊 تفصيل ومؤشرات متابعة الواجبات المدرسية:",
                listOf(
                    "إجمالي التكليفات والواجبات المجدولة خلال هذه الفترة: $totalAssignments واجب.",
                    "نسبة التزام الطلاب بتسليم الواجبات والأنشطة: ${completionRate.toInt()}%.",
                    "متوسط التحصيل الأكاديمي في الواجبات المصححة والمراجعة: ${avgScore.toInt()}%.",
                    "تسليمات متأخرة بعد الموعد المحدد: $lateCount تسليم، وغير المسلّمة: $notSubmittedCount."
                ),
                isPositive = completionRate >= 70f
            )

            val safeSection = sectionName.replace(" ", "_").filter { it.isLetterOrDigit() || it == '_' }
            val safePeriod = period.replace(" ", "_").filter { it.isLetterOrDigit() || it == '_' }
            saveAndOpenPdf(context, engine.finish(), "تقرير_الواجبات_${safeSection}_${safePeriod}.pdf")
        } catch (e: Exception) {
            Toast.makeText(context, "خطأ في إنشاء PDF: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    // ==========================================
    // 5. EXAMS REPORT (PDF & SHARE)
    // ==========================================

    fun shareExamsReport(
        context: Context,
        period: String,
        className: String?,
        totalExams: Int,
        attendedCount: Int,
        avgScore: Float,
        maxScore: Float,
        minScore: Float,
        passRate: Float
    ) {
        val currentDate = SimpleDateFormat("yyyy/MM/dd", Locale("ar")).format(Date())
        val shareText = buildString {
            appendLine("══════════════════════════════")
            appendLine("🎯 تقرير نتائج الاختبارات - تطبيق الأستاذ أمجد")
            appendLine("══════════════════════════════")
            appendLine("🏫 النطاق: ${className ?: "جميع الفصول"}")
            appendLine("⏱️ الفترة: $period")
            appendLine("📅 تاريخ الإنشاء: $currentDate")
            appendLine("──────────────────────────────")
            appendLine("📊 إحصائيات الاختبارات:")
            appendLine("• إجمالي الاختبارات: $totalExams")
            appendLine("• عدد المحاولات المسجلة: $attendedCount")
            appendLine("• متوسط درجات الاختبارات: ${avgScore.toInt()}%")
            appendLine("• أعلى درجة مسجلة: ${maxScore.toInt()}% | أقل درجة: ${minScore.toInt()}%")
            appendLine("• نسبة النجاح العامة: ${passRate.toInt()}%")
            appendLine("══════════════════════════════")
            appendLine("✨ تم الاستخراج عبر تطبيق الأستاذ أمجد")
        }

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "مشاركة تقرير الاختبارات"))
    }

    fun exportExamsPdf(
        context: Context,
        period: String,
        className: String?,
        totalExams: Int,
        attendedCount: Int,
        avgScore: Float,
        maxScore: Float,
        minScore: Float,
        passRate: Float
    ) {
        try {
            val sectionName = className ?: "المدرسة الحكومية / حلقة ربيعة بن كعب"
            val engine = PdfReportEngine(
                context = context,
                reportTitle = "📝 تقرير الاختبارات والتقييمات",
                sectionName = sectionName,
                period = period
            )

            engine.drawStatsGrid(
                listOf(
                    "إجمالي الاختبارات" to "$totalExams",
                    "المشاركات" to "$attendedCount",
                    "متوسط الدرجات" to "${avgScore.toInt()}%",
                    "نسبة النجاح" to "${passRate.toInt()}%"
                )
            )

            engine.drawStatsGrid(
                listOf(
                    "أعلى درجة" to "${maxScore.toInt()}%",
                    "أدنى درجة" to "${minScore.toInt()}%",
                    "نطاق التقييم" to "${maxScore.toInt() - minScore.toInt()}%",
                    "حالة الاختبارات" to if (passRate >= 70f) "أداء متميز" else "يحتاج متابعة"
                )
            )

            engine.drawBulletList(
                "📊 المؤشرات التحليلية للاختبارات والتقييمات:",
                listOf(
                    "إجمالي الاختبارات والتقييمات المطروحة للطلاب: $totalExams اختبار.",
                    "معدل الحضور والتفاعل مع الاختبارات: $attendedCount مشاركة مسجلة.",
                    "متوسط الأداء العام لجميع الطلاب: ${avgScore.toInt()}% مع نسبة اجتياز ${passRate.toInt()}%.",
                    "نطاق درجات الطلاب يتراوح بين ${minScore.toInt()}% (كحد أدنى) و ${maxScore.toInt()}% (كحد أقصى)."
                ),
                isPositive = passRate >= 60f
            )

            val safeSection = sectionName.replace(" ", "_").filter { it.isLetterOrDigit() || it == '_' }
            val safePeriod = period.replace(" ", "_").filter { it.isLetterOrDigit() || it == '_' }
            saveAndOpenPdf(context, engine.finish(), "تقرير_الاختبارات_${safeSection}_${safePeriod}.pdf")
        } catch (e: Exception) {
            Toast.makeText(context, "خطأ في إنشاء PDF: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    // ==========================================
    // 6. QURAN & RECITATION REPORT (PDF & SHARE)
    // ==========================================

    fun shareQuranReport(
        context: Context,
        period: String,
        className: String?,
        totalAyahs: Int,
        recitationsCount: Int,
        avgScore: Float,
        completedPlans: Int,
        activePlans: Int
    ) {
        val currentDate = SimpleDateFormat("yyyy/MM/dd", Locale("ar")).format(Date())
        val shareText = buildString {
            appendLine("══════════════════════════════")
            appendLine("📖 تقرير القرآن الكريم والتسميع - تطبيق الأستاذ أمجد")
            appendLine("══════════════════════════════")
            appendLine("🏫 النطاق: ${className ?: "جميع الفصول"}")
            appendLine("⏱️ الفترة: $period")
            appendLine("📅 تاريخ الإنشاء: $currentDate")
            appendLine("──────────────────────────────")
            appendLine("📊 إحصائيات القرآن الكريم والتسميع:")
            appendLine("• إجمالي الآيات المحفوظة: $totalAyahs آية")
            appendLine("• إجمالي جلسات التسميع: $recitationsCount جلسة")
            appendLine("• متوسط درجات التسميع والإتقان: ${avgScore.toInt()}%")
            appendLine("• خطط الحفظ المكتملة: $completedPlans خطة")
            appendLine("• خطط الحفظ الجارية: $activePlans خطة")
            appendLine("══════════════════════════════")
            appendLine("✨ تم الاستخراج عبر تطبيق الأستاذ أمجد")
        }

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "مشاركة تقرير القرآن والتسميع"))
    }

    fun exportQuranPdf(
        context: Context,
        period: String,
        className: String?,
        totalAyahs: Int,
        recitationsCount: Int,
        avgScore: Float,
        completedPlans: Int,
        activePlans: Int
    ) {
        try {
            val sectionName = className ?: "حلقة ربيعة بن كعب الأسلمي"
            val engine = PdfReportEngine(
                context = context,
                reportTitle = "📖 تقرير القرآن الكريم والتسميع",
                sectionName = sectionName,
                period = period
            )

            engine.drawStatsGrid(
                listOf(
                    "الآيات المحفوظة" to "$totalAyahs",
                    "جلسات التسميع" to "$recitationsCount",
                    "متوسط الإتقان" to "${avgScore.toInt()}%",
                    "خطط مكتملة" to "$completedPlans"
                )
            )

            engine.drawStatsGrid(
                listOf(
                    "خطط جارية" to "$activePlans",
                    "إجمالي الخطط" to "${completedPlans + activePlans}",
                    "معدل الحفظ" to if (recitationsCount > 0) "${totalAyahs / recitationsCount} آية/جلسة" else "-",
                    "حالة الإتقان" to if (avgScore >= 85f) "ممتاز" else "جيد جداً"
                )
            )

            engine.drawBulletList(
                "📖 مؤشرات التسميع والإتقان والتجويد في حلقة ربيعة بن كعب الأسلمي:",
                listOf(
                    "إجمالي ما تم حفظه وتسميعه ومراجعته خلال الفترة: $totalAyahs آية قرآنية كريمة.",
                    "إجمالي جلسات التسميع الفردية والمتابعة المنعقدة: $recitationsCount جلسة.",
                    "متوسط إتقان التلاوة وضبط الأحكام والتجويد لدى الطلاب: ${avgScore.toInt()}%.",
                    "خطط ومسارات حفظ القرآن المنجزة بنجاح: $completedPlans خطة، مع $activePlans خطة نشطة جارية."
                ),
                isPositive = true
            )

            val safeSection = sectionName.replace(" ", "_").filter { it.isLetterOrDigit() || it == '_' }
            val safePeriod = period.replace(" ", "_").filter { it.isLetterOrDigit() || it == '_' }
            saveAndOpenPdf(context, engine.finish(), "تقرير_القرآن_${safeSection}_${safePeriod}.pdf")
        } catch (e: Exception) {
            Toast.makeText(context, "خطأ في إنشاء PDF: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    // ==========================================
    // 7. COMPREHENSIVE ACADEMIC REPORT (PDF & SHARE)
    // ==========================================

    fun shareGeneralReport(
        context: Context,
        stats: DashboardStats,
        period: String,
        className: String?
    ) {
        val currentDate = SimpleDateFormat("yyyy/MM/dd", Locale("ar")).format(Date())
        val shareText = buildString {
            appendLine("══════════════════════════════")
            appendLine("📚 تطبيق الأستاذ أمجد 📚")
            appendLine("📊 التقرير الأكاديمي الشامل والإحصائيات")
            appendLine("══════════════════════════════")
            appendLine("🏫 النطاق: ${className ?: "جميع الفصول"}")
            appendLine("📅 تاريخ التقرير: $currentDate")
            appendLine("⏱️ الفترة: $period")
            appendLine("👥 إجمالي الطلاب: ${stats.totalStudents}")
            appendLine("──────────────────────────────")
            appendLine("📊 المؤشرات الأكاديمية الموزونة:")
            appendLine("• المتوسط الأكاديمي العام: ${stats.overallAverage.toInt()}%")
            appendLine("• درجات الاختبارات (40%): ${stats.examAvgScore.toInt()}% (نسبة النجاح: ${stats.examSuccessRate.toInt()}%)")
            appendLine("• درجات الواجبات (25%): ${stats.assignmentCompletionRate.toInt()}%")
            appendLine("• درجات التسميع (25%): ${stats.quranRecitationAvgScore.toInt()}%")
            appendLine("• نسبة الحضور والمواظبة (10%): ${stats.attendanceRate.toInt()}%")
            appendLine("• إجمالي الآيات المحفوظة: ${stats.totalMemorizedAyahs} آية")
            if (stats.needsSupport.isNotEmpty()) {
                appendLine("──────────────────────────────")
                appendLine("⚠️ طلاب يحتاجون إلى متابعة (${stats.needsSupport.size} طلاب):")
                stats.needsSupport.take(5).forEach { (perf, reasons) ->
                    appendLine("• ${perf.student.name}: ${reasons.joinToString("، ")}")
                }
            }
            appendLine("══════════════════════════════")
            appendLine("✨ تم استخراج التقرير آلياً عبر تطبيق الأستاذ أمجد")
        }

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "مشاركة التقرير الشامل"))
    }

    fun exportAcademicPdf(
        context: Context,
        stats: DashboardStats,
        period: String,
        className: String?
    ) {
        try {
            val sectionName = className ?: "المنظومة التعليمية الشاملة"
            val engine = PdfReportEngine(
                context = context,
                reportTitle = "🏆 التقرير الأكاديمي الشامل",
                sectionName = sectionName,
                period = period
            )

            engine.drawStatsGrid(
                listOf(
                    "المعدل الموزون" to "${stats.overallAverage.toInt()}%",
                    "إجمالي الطلاب" to "${stats.totalStudents}",
                    "نسبة الحضور" to "${stats.attendanceRate.toInt()}%",
                    "إنجاز الواجبات" to "${stats.assignmentCompletionRate.toInt()}%"
                )
            )

            engine.drawStatsGrid(
                listOf(
                    "نجاح الاختبارات" to "${stats.examSuccessRate.toInt()}%",
                    "متوسط الاختبارات" to "${stats.examAvgScore.toInt()}%",
                    "متوسط الواجبات" to "${stats.assignmentAvgScore.toInt()}%",
                    "متوسط التسميع" to "${stats.quranRecitationAvgScore.toInt()}%"
                )
            )

            engine.drawBulletList(
                "⚖️ محاور التقييم وتوزيع الأوزان الأكاديمية المعتمدة:",
                listOf(
                    "درجات الاختبارات الدورية (الوزن 40%): بمتوسط ${stats.examAvgScore.toInt()}% (${stats.examCount} اختبار مسجل).",
                    "درجات الواجبات المدرسية (الوزن 25%): بمتوسط ${stats.assignmentAvgScore.toInt()}% (${stats.assignmentCount} واجب).",
                    "درجات التسميع والقرآن الكريم (الوزن 25%): بمتوسط ${stats.quranRecitationAvgScore.toInt()}% (تم إنجاز ${stats.totalMemorizedAyahs} آية).",
                    "نسبة الحضور والمواظبة اليومية (الوزن 10%): بنسبة ${stats.attendanceRate.toInt()}% (${stats.totalAttendanceDays} يوم مسجل)."
                ),
                isPositive = true
            )

            if (stats.topStudents.isNotEmpty()) {
                engine.drawSectionTitle("🏆 أوائل الطلاب المتميزين أكاديمياً")
                val topHeaders = listOf("الترتيب", "اسم الطالب", "المعدل العام", "المستوى والتقدير")
                val topWeights = listOf(0.12f, 0.48f, 0.20f, 0.20f)
                val topRows = stats.topStudents.take(10).mapIndexed { idx, s ->
                    listOf(
                        "المركز ${idx + 1}",
                        s.student.name,
                        "${s.compositeScore.toInt()}%",
                        s.evaluationLevel.title
                    )
                }
                engine.drawRtlTable(topHeaders, topWeights, topRows, highlightFirstColumn = true)
            }

            if (stats.needsSupport.isNotEmpty()) {
                engine.drawSectionTitle("⚠️ قائمة الطلاب المحتاجين إلى متابعة وتوجيه")
                val nsHeaders = listOf("م", "اسم الطالب", "أسباب ومجالات المتابعة")
                val nsWeights = listOf(0.10f, 0.35f, 0.55f)
                val nsRows = stats.needsSupport.take(10).mapIndexed { idx, (s, reasons) ->
                    listOf(
                        "${idx + 1}",
                        s.student.name,
                        reasons.joinToString("، ")
                    )
                }
                engine.drawRtlTable(nsHeaders, nsWeights, nsRows, highlightFirstColumn = false)
            }

            val safeSection = sectionName.replace(" ", "_").filter { it.isLetterOrDigit() || it == '_' }
            val safePeriod = period.replace(" ", "_").filter { it.isLetterOrDigit() || it == '_' }
            saveAndOpenPdf(context, engine.finish(), "التقرير_الأكاديمي_الشامل_${safeSection}_${safePeriod}.pdf")
        } catch (e: Exception) {
            Toast.makeText(context, "خطأ في إنشاء PDF: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    // ==========================================
    // HELPER: SAVE AND OPEN PDF
    // ==========================================


    // ==========================================
    // DETAILED STUDENT REPORT
    // ==========================================
    fun exportDetailedStudentPdf(
        context: Context,
        student: Student,
        className: String,
        performance: StudentPerformance,
        period: String,
        teacherNotes: String = "",
        includeAttendance: Boolean = true,
        includeRecitation: Boolean = true,
        includeExams: Boolean = true,
        includeAssignments: Boolean = true,
        attendanceRecords: List<com.example.domain.model.AttendanceRecord> = emptyList(),
        recitations: List<com.example.domain.model.QuranRecitationRecord> = emptyList(),
        exams: List<com.example.domain.model.ExamSubmission> = emptyList(),
        examDetails: List<com.example.domain.model.Exam> = emptyList(),
        assignments: List<com.example.domain.model.Submission> = emptyList(),
        assignmentDetails: List<com.example.domain.model.Assignment> = emptyList(),
        action: String = Intent.ACTION_VIEW
    ) {
        try {
            val sectionName = className.ifBlank { if (student.isQuranStudent) "حلقة ربيعة بن كعب الأسلمي" else "المدرسة الحكومية" }
            val engine = PdfReportEngine(
                context = context,
                reportTitle = "📄 التقرير الشامل لمتابعة أداء الطالب",
                sectionName = sectionName,
                period = period
            )

            // 1. Student Info Card (RTL)
            engine.drawStudentInfoCard(
                studentName = student.name,
                className = sectionName,
                period = period,
                additionalInfo = mapOf(
                    "الحالة" to performance.evaluationLevel.title,
                    "المعرف" to (student.id.takeLast(6))
                )
            )

            // 2. Summary KPIs (The 4 Academic Pillars)
            engine.drawSectionTitle("📊 محاور التقييم ومؤشرات الأداء الأكاديمي")
            engine.drawStatsGrid(
                listOf(
                    "التقييم الشامل" to "${performance.compositeScore.toInt()}%",
                    "الاختبارات (40%)" to "${performance.avgExamScore.toInt()}%",
                    "الواجبات (25%)" to "${performance.avgAssignmentScore.toInt()}%",
                    "القرآن (25%)" to "${performance.quranRecitationAvgScore.toInt()}%"
                )
            )
            engine.drawStatsGrid(
                listOf(
                    "المواظبة (10%)" to "${performance.attendanceRate.toInt()}%",
                    "أيام الحضور" to "${performance.presentCount}",
                    "أيام الغياب" to "${performance.absentCount}",
                    "الآيات المحفوظة" to "${performance.quranMemorizedAyahsCount}"
                )
            )

            // 3. Strengths & Follow-up Bullet Points
            if (performance.strengths.isNotEmpty()) {
                engine.drawBulletList("🌟 نقاط القوة والتميز الأكاديمي:", performance.strengths, isPositive = true)
            }
            if (performance.weaknesses.isNotEmpty()) {
                engine.drawBulletList("⚠️ نقاط ومجالات تحتاج إلى متابعة ودعم:", performance.weaknesses, isPositive = false)
            } else if (performance.followUpReasons.isNotEmpty()) {
                engine.drawBulletList("⚠️ أسباب وتنبيهات المتابعة:", performance.followUpReasons, isPositive = false)
            }

            // 4. Teacher Guidance Box
            if (teacherNotes.isNotBlank()) {
                engine.drawTeacherNotesBox(teacherNotes)
            }

            // 5. Detailed Attendance Table
            if (includeAttendance && attendanceRecords.isNotEmpty()) {
                engine.drawSectionTitle("📅 سجل الحضور والمواظبة التفصيلي")
                val attHeaders = listOf("م", "التاريخ", "اليوم", "الحالة", "الملاحظات")
                val attWeights = listOf(0.08f, 0.22f, 0.20f, 0.20f, 0.30f)
                val attRows = attendanceRecords.take(30).mapIndexed { idx, rec ->
                    val dateObj = Date(rec.createdAt)
                    val dateStr = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(dateObj)
                    val dayStr = SimpleDateFormat("EEEE", Locale("ar")).format(dateObj)
                    val statusStr = when (rec.status.name) {
                        "PRESENT" -> "حاضر"
                        "ABSENT" -> "غائب"
                        "LATE" -> "متأخر"
                        "EXCUSED" -> "بعذر"
                        else -> "غير محدد"
                    }
                    listOf("${idx + 1}", dateStr, dayStr, statusStr, rec.notes ?: "-")
                }
                engine.drawRtlTable(attHeaders, attWeights, attRows, highlightFirstColumn = true)
            }

            // 6. Recitation / Memorization Table
            if (includeRecitation && recitations.isNotEmpty()) {
                engine.drawSectionTitle("📖 سجل تلاوة وحفظ القرآن الكريم")
                val recHeaders = listOf("م", "التاريخ", "السورة الكريمة", "نطاق الآيات", "التقييم", "الأخطاء")
                val recWeights = listOf(0.08f, 0.20f, 0.26f, 0.20f, 0.14f, 0.12f)
                val recRows = recitations.take(30).mapIndexed { idx, rec ->
                    val dateStr = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(rec.createdAt))
                    val rangeStr = "${rec.fromAyah} - ${rec.toAyah}"
                    val scoreStr = "${rec.score}%"
                    val errStr = if (rec.totalErrors > 0) "${rec.totalErrors} تنبيه" else "لا أخطاء"
                    listOf("${idx + 1}", dateStr, rec.surahName, rangeStr, scoreStr, errStr)
                }
                engine.drawRtlTable(recHeaders, recWeights, recRows, highlightFirstColumn = true)
            }

            // 7. Exam Submissions Table
            if (includeExams && exams.isNotEmpty()) {
                engine.drawSectionTitle("📝 سجل الاختبارات والتقييمات الإلكترونية")
                val exHeaders = listOf("م", "التاريخ", "عنوان الاختبار", "الدرجة", "النسبة", "النتيجة")
                val exWeights = listOf(0.08f, 0.18f, 0.36f, 0.14f, 0.12f, 0.12f)
                val exRows = exams.take(25).mapIndexed { idx, sub ->
                    val exam = examDetails.find { it.id == sub.examId }
                    val examTitle = exam?.title ?: sub.examTitle.ifBlank { "اختبار" }
                    val maxScore = exam?.effectiveMaxScore ?: sub.maxScore
                    val dateStr = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(sub.submittedAt))
                    val resultStr = if (sub.score >= (maxScore * 0.5)) "اجتياز" else "يحتاج إعادة"
                    val pct = if (sub.percentage > 0) sub.percentage.toInt() else ((sub.score * 100) / maxScore.coerceAtLeast(1))
                    listOf("${idx + 1}", dateStr, examTitle, "${sub.score} / $maxScore", "$pct%", resultStr)
                }
                engine.drawRtlTable(exHeaders, exWeights, exRows, highlightFirstColumn = true)
            }

            // 8. Assignments Table
            if (includeAssignments && assignments.isNotEmpty()) {
                engine.drawSectionTitle("📚 سجل الواجبات والأنشطة المدرسية")
                val asHeaders = listOf("م", "التاريخ", "عنوان الواجب", "الدرجة", "الحالة")
                val asWeights = listOf(0.08f, 0.20f, 0.42f, 0.15f, 0.15f)
                val asRows = assignments.take(25).mapIndexed { idx, sub ->
                    val assign = assignmentDetails.find { it.id == sub.assignmentId }
                    val title = assign?.title ?: "واجب"
                    val dateStr = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(sub.submittedAt))
                    val scoreStr = if (sub.score != null) "${sub.score} / 100" else "قيد المراجعة"
                    val statusStr = if (sub.score != null) "تم التقييم" else "تم التسليم"
                    listOf("${idx + 1}", dateStr, title, scoreStr, statusStr)
                }
                engine.drawRtlTable(asHeaders, asWeights, asRows, highlightFirstColumn = true)
            }

            val safeStudent = student.name.replace(" ", "_").filter { it.isLetterOrDigit() || it == '_' }
            val safePeriod = period.replace(" ", "_").filter { it.isLetterOrDigit() || it == '_' }
            val fileName = "التقرير_الشامل_${safeStudent}_${safePeriod}.pdf"
            saveAndOpenPdf(context, engine.finish(), fileName, action)

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "فشل تصدير التقرير الشامل: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Dedicated Student Exam Result PDF (RTL, Cairo Typography, Hero Score Card, Questions Table)
     */
    fun exportStudentExamPdf(
        context: Context,
        student: Student?,
        studentName: String,
        className: String,
        exam: Exam?,
        submission: ExamSubmission,
        questions: List<Question> = emptyList(),
        action: String = Intent.ACTION_VIEW
    ) {
        try {
            val sectionName = className.ifBlank {
                if (student?.isQuranStudent == true || exam?.isQuranExam == true) "حلقة ربيعة بن كعب الأسلمي" else "المدرسة الحكومية"
            }
            val dateStr = SimpleDateFormat("yyyy/MM/dd", Locale("ar")).format(
                Date(if (submission.submittedAt > 0) submission.submittedAt else System.currentTimeMillis())
            )
            val engine = PdfReportEngine(
                context = context,
                reportTitle = "📊 تقرير نتيجة اختبار الطالب",
                sectionName = sectionName,
                period = dateStr
            )

            // 1. Student Info Card
            engine.drawStudentInfoCard(
                studentName = studentName.ifBlank { submission.studentName.ifBlank { "الطالب" } },
                className = sectionName,
                period = dateStr,
                additionalInfo = mapOf(
                    "المادة" to (exam?.subject ?: "عام"),
                    "المعرف" to submission.id.takeLast(6)
                )
            )

            // 2. Visual Exam Score Hero Card
            val maxScore = exam?.effectiveMaxScore ?: submission.maxScore
            val percentage = if (submission.percentage > 0.0) submission.percentage else ((submission.score.toDouble() / maxScore.coerceAtLeast(1)) * 100.0)
            val ratingText = when {
                percentage >= 90.0 -> "ممتاز"
                percentage >= 80.0 -> "جيد جداً"
                percentage >= 65.0 -> "جيد"
                percentage >= 50.0 -> "مقبول"
                else -> "يحتاج متابعة ودعم"
            }

            engine.drawExamScoreHeroCard(
                examTitle = exam?.title ?: submission.examTitle.ifBlank { "اختبار دراسي" },
                score = submission.score,
                maxScore = maxScore,
                percentage = percentage,
                ratingText = ratingText,
                subject = exam?.subject ?: "عام"
            )

            // 3. Stats Grid
            engine.drawStatsGrid(
                listOf(
                    "الدرجة المحصلة" to "${submission.score} / $maxScore",
                    "النسبة المئوية" to "${percentage.toInt()}%",
                    "التقدير العام" to ratingText,
                    "الأسئلة الصحيحة" to "${submission.correctCount}"
                )
            )

            // 4. Teacher Feedback Box
            if (submission.teacherFeedback.isNotBlank()) {
                engine.drawTeacherNotesBox(submission.teacherFeedback)
            }

            // 5. Questions Details Table if available
            if (questions.isNotEmpty()) {
                engine.drawSectionTitle("📋 تفاصيل الأسئلة وإجابات الطالب")
                val qHeaders = listOf("م", "السؤال", "إجابة الطالب", "الإجابة الصحيحة", "الدرجة")
                val qWeights = listOf(0.08f, 0.40f, 0.22f, 0.20f, 0.10f)
                val qRows = questions.mapIndexed { idx, q ->
                    val studentAnswer = submission.answers[q.id] ?: submission.answers[idx.toString()] ?: "لم تتم الإجابة"
                    val points = q.points.coerceAtLeast(1)
                    val qScore = submission.questionScores[q.id] ?: if (studentAnswer.trim() == q.correctAnswer.trim()) points else 0
                    listOf(
                        "${idx + 1}",
                        q.text,
                        studentAnswer,
                        q.correctAnswer.ifBlank { "-" },
                        "$qScore / $points"
                    )
                }
                engine.drawRtlTable(qHeaders, qWeights, qRows, highlightFirstColumn = true)
            }

            val safeStudent = (studentName.ifBlank { submission.studentName }).replace(" ", "_").filter { it.isLetterOrDigit() || it == '_' }
            val safeExam = (exam?.title ?: "اختبار").replace(" ", "_").filter { it.isLetterOrDigit() || it == '_' }
            val fileName = "تقرير_نتيجة_اختبار_${safeStudent}_${safeExam}.pdf"
            saveAndOpenPdf(context, engine.finish(), fileName, action)

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "فشل تصدير تقرير نتيجة الاختبار: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareStudentExamReport(
        context: Context,
        student: Student?,
        studentName: String,
        className: String,
        exam: Exam?,
        submission: ExamSubmission,
        questions: List<Question> = emptyList()
    ) {
        exportStudentExamPdf(
            context = context,
            student = student,
            studentName = studentName,
            className = className,
            exam = exam,
            submission = submission,
            questions = questions,
            action = Intent.ACTION_SEND
        )
    }

    fun printStudentExamPdf(
        context: Context,
        student: Student?,
        studentName: String,
        className: String,
        exam: Exam?,
        submission: ExamSubmission,
        questions: List<Question> = emptyList()
    ) {
        try {
            val sectionName = className.ifBlank {
                if (student?.isQuranStudent == true || exam?.isQuranExam == true) "حلقة ربيعة بن كعب الأسلمي" else "المدرسة الحكومية"
            }
            val dateStr = SimpleDateFormat("yyyy/MM/dd", Locale("ar")).format(
                Date(if (submission.submittedAt > 0) submission.submittedAt else System.currentTimeMillis())
            )
            val engine = PdfReportEngine(
                context = context,
                reportTitle = "📊 تقرير نتيجة اختبار الطالب",
                sectionName = sectionName,
                period = dateStr
            )
            engine.drawStudentInfoCard(
                studentName = studentName.ifBlank { submission.studentName.ifBlank { "الطالب" } },
                className = sectionName,
                period = dateStr
            )
            val maxScore = exam?.effectiveMaxScore ?: submission.maxScore
            val percentage = if (submission.percentage > 0.0) submission.percentage else ((submission.score.toDouble() / maxScore.coerceAtLeast(1)) * 100.0)
            val ratingText = when {
                percentage >= 90.0 -> "ممتاز"
                percentage >= 80.0 -> "جيد جداً"
                percentage >= 65.0 -> "جيد"
                percentage >= 50.0 -> "مقبول"
                else -> "يحتاج متابعة ودعم"
            }
            engine.drawExamScoreHeroCard(
                examTitle = exam?.title ?: submission.examTitle.ifBlank { "اختبار دراسي" },
                score = submission.score,
                maxScore = maxScore,
                percentage = percentage,
                ratingText = ratingText,
                subject = exam?.subject ?: "عام"
            )
            if (submission.teacherFeedback.isNotBlank()) {
                engine.drawTeacherNotesBox(submission.teacherFeedback)
            }
            val safeStudent = (studentName.ifBlank { submission.studentName }).replace(" ", "_").filter { it.isLetterOrDigit() || it == '_' }
            val fileName = "طباعة_نتيجة_اختبار_${safeStudent}.pdf"
            printPdf(context, engine.finish(), fileName, "طباعة نتيجة الاختبار")
        } catch (e: Exception) {
            Toast.makeText(context, "فشل بدء الطباعة: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    fun savePdfToFile(context: Context, pdfDocument: PdfDocument, filename: String): File {
        val file = File(context.cacheDir, filename)
        FileOutputStream(file).use { outputStream ->
            pdfDocument.writeTo(outputStream)
        }
        pdfDocument.close()
        return file
    }

    fun printPdfFile(context: Context, file: File, jobName: String = "طباعة_التقرير") {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? android.print.PrintManager
        if (printManager != null) {
            val adapter = object : android.print.PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: android.print.PrintAttributes?,
                    newAttributes: android.print.PrintAttributes?,
                    cancellationSignal: android.os.CancellationSignal?,
                    callback: LayoutResultCallback?,
                    extras: android.os.Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback?.onLayoutCancelled()
                        return
                    }
                    val info = android.print.PrintDocumentInfo.Builder(file.name)
                        .setContentType(android.print.PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .build()
                    callback?.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out android.print.PageRange>?,
                    destination: android.os.ParcelFileDescriptor?,
                    cancellationSignal: android.os.CancellationSignal?,
                    callback: WriteResultCallback?
                ) {
                    try {
                        java.io.FileInputStream(file).use { input ->
                            java.io.FileOutputStream(destination?.fileDescriptor).use { output ->
                                input.copyTo(output)
                            }
                        }
                        callback?.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback?.onWriteFailed(e.message)
                    }
                }
            }
            printManager.print(jobName, adapter, android.print.PrintAttributes.Builder().setMediaSize(android.print.PrintAttributes.MediaSize.ISO_A4).build())
        } else {
            Toast.makeText(context, "خدمة الطباعة غير متاحة في هذا الجهاز", Toast.LENGTH_SHORT).show()
        }
    }

    fun printPdf(context: Context, pdfDocument: PdfDocument, filename: String, jobName: String = "طباعة_التقرير") {
        try {
            val file = savePdfToFile(context, pdfDocument, filename)
            printPdfFile(context, file, jobName)
        } catch (e: Exception) {
            Toast.makeText(context, "فشل بدء الطباعة: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    fun saveAndOpenPdf(context: Context, pdfDocument: PdfDocument, filename: String, action: String = Intent.ACTION_VIEW) {
        ioScope.launch {
            try {
                val file = File(context.cacheDir, filename)
                FileOutputStream(file).use { outputStream ->
                    pdfDocument.writeTo(outputStream)
                }
                pdfDocument.close()

                withContext(Dispatchers.Main) {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.provider",
                        file
                    )

                    val intent = Intent(action).apply {
                        if (action == Intent.ACTION_VIEW) {
                            setDataAndType(uri, "application/pdf")
                        } else {
                            type = "application/pdf"
                            putExtra(Intent.EXTRA_STREAM, uri)
                        }
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }

                    val title = if (action == Intent.ACTION_VIEW) "فتح ملف PDF" else "مشاركة ملف PDF"
                    context.startActivity(Intent.createChooser(intent, title))
                }
            } catch (e: Exception) {
                try { pdfDocument.close() } catch (_: Exception) {}
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "تعذر حفظ ملف PDF: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun exportAnalyticsPdf(
        context: Context,
        uiState: com.example.presentation.analytics.TeacherAnalyticsUiState
    ) {
        try {
            val classText = uiState.classes.find { it.id == uiState.selectedClassId }?.name ?: "جميع الفصول والمسارات"
            val engine = PdfReportEngine(
                context = context,
                reportTitle = "📊 تقرير الإحصائيات والتحليلات المتقدمة",
                sectionName = classText,
                period = uiState.selectedPeriod.displayName
            )

            val summary = uiState.summary
            engine.drawStatsGrid(
                listOf(
                    "إجمالي الطلاب" to "${summary.totalStudents}",
                    "نسبة الحضور" to summary.attendanceRate,
                    "متوسط التسميع" to summary.recitationAvg,
                    "متوسط الاختبارات" to summary.examAvg
                )
            )

            val att = uiState.attendance
            val rec = uiState.recitation
            val exm = uiState.exams
            engine.drawStatsGrid(
                listOf(
                    "سجلات الحضور" to "${att.totalRecords}",
                    "الحضور الفعلي" to "${att.presentCount}",
                    "الغياب المسجل" to "${att.absentCount}",
                    "جلسات التسميع" to "${rec.totalSessions}"
                )
            )

            engine.drawBulletList(
                "📈 مؤشرات الأداء والتحليل الأكاديمي:",
                listOf(
                    "إجمالي الطلاب المسجلين تحت المتابعة: ${summary.totalStudents} طالباً.",
                    "نسبة الحضور والانضباط العام: ${summary.attendanceRate} (حاضر: ${att.presentCount}، غائب: ${att.absentCount}).",
                    "متوسط إتقان التسميع والقرآن: ${summary.recitationAvg} (${rec.totalSessions} جلسة تقييم).",
                    "متوسط درجات الاختبارات والتقييمات: ${summary.examAvg} (${exm.totalSubmissions} محاولة مسجلة)."
                ),
                isPositive = true
            )

            if (uiState.followUpStudents.isNotEmpty()) {
                engine.drawSectionTitle("⚠️ قائمة الطلاب المحتاجين للمتابعة الحثيثة")
                val alertHeaders = listOf("م", "اسم الطالب", "مؤشر التنبيه", "سبب المتابعة")
                val alertWeights = listOf(0.08f, 0.37f, 0.25f, 0.30f)
                val alertRows = uiState.followUpStudents.take(15).mapIndexed { idx, alert ->
                    listOf(
                        "${idx + 1}",
                        alert.studentName,
                        alert.indicator,
                        alert.reason
                    )
                }
                engine.drawRtlTable(alertHeaders, alertWeights, alertRows, highlightFirstColumn = false)
            }

            val fileName = "تقرير_الإحصائيات_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())}.pdf"
            saveAndOpenPdf(context, engine.finish(), fileName)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "فشل تصدير التقرير: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    // ==========================================
    // MONTHLY COMPREHENSIVE REPORTS (PDF & PARENT SHARE)
    // ==========================================

    private fun drawAppLogo(context: Context, canvas: Canvas, left: Float, top: Float, size: Float) {
        try {
            val drawable = ContextCompat.getDrawable(context, R.drawable.ic_app_logo)
            drawable?.let {
                it.setBounds(left.toInt(), top.toInt(), (left + size).toInt(), (top + size).toInt())
                it.draw(canvas)
            }
        } catch (e: Exception) {
            // Graceful fallback: draw sleek circular emblem
            val paint = Paint().apply { color = AndroidColor.rgb(0, 229, 255); isAntiAlias = true }
            canvas.drawCircle(left + size / 2, top + size / 2, size / 2, paint)
        }
    }

    // ──────────────────────────────────────────
    // 1. QURAN RING - INDIVIDUAL STUDENT REPORT
    // ──────────────────────────────────────────

    fun shareMonthlyQuranStudentReport(
        context: Context,
        report: MonthlyQuranStudentReport,
        monthLabel: String = "أغسطس 2026"
    ) {
        val shareText = buildString {
            appendLine("══════════════════════════════")
            appendLine("📚 منصات الأستاذ أمجد المحمدي 📚")
            appendLine("📖 تقرير المتابعة الشهري لحلقة القرآن الكريم")
            appendLine("══════════════════════════════")
            appendLine("🏫 القسم: حلقة ربيعة بن كعب الأسلمي")
            appendLine("👤 اسم الطالب: ${report.studentName} ${if (report.studentNumber.isNotBlank()) "(${report.studentNumber})" else ""}")
            appendLine("📅 الشهر المستهدف: $monthLabel")
            appendLine("──────────────────────────────")
            appendLine("📊 ملخص الحضور والمواظبة:")
            appendLine("• 🟢 أيام الحضور: ${report.presentCount}")
            appendLine("• 🔴 أيام الغياب: ${report.absentCount}")
            appendLine("• 🟡 أيام الاستئذان: ${report.excusedCount}")
            appendLine("• 📈 نسبة الحضور المحسوبة: ${report.attendanceRate.toInt()}%")
            appendLine("──────────────────────────────")
            appendLine("📖 إنجاز الحفظ والتسميع:")
            appendLine("• عدد جلسات الحفظ الجديد: ${report.memorizationDaysCount} جلسات")
            appendLine("• عدد جلسات المراجعة والسرد: ${report.revisionDaysCount} جلسات")
            if (report.memorizedSurahs.isNotEmpty()) {
                appendLine("• السور المحفوظة: ${report.memorizedSurahs.joinToString("، ")}")
            }
            if (report.totalAyahsMemorized > 0) {
                appendLine("• إجمالي الآيات المحفوظة: قرابة ${report.totalAyahsMemorized} آية")
            }
            if (report.latestMemorization.isNotBlank() && report.latestMemorization != "لا يوجد") {
                appendLine("• آخر حفظ مسجل: ${report.latestMemorization}")
            }
            if (report.latestRevision.isNotBlank() && report.latestRevision != "لا يوجد") {
                appendLine("• آخر مراجعة مسجلة: ${report.latestRevision}")
            }
            if (report.achievements.isNotEmpty()) {
                appendLine("──────────────────────────────")
                appendLine("🏆 أبرز الإنجازات:")
                report.achievements.forEach { appendLine("• $it") }
            }
            if (report.teacherNotes.isNotBlank()) {
                appendLine("──────────────────────────────")
                appendLine("📝 توجيهات وملاحظات الأستاذ أمجد المحمدي:")
                appendLine(report.teacherNotes)
            }
            appendLine("══════════════════════════════")
            appendLine("✨ تم استخراج التقرير آلياً عبر منصات الأستاذ أمجد المحمدي")
        }

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "مشاركة تقرير الطالب: ${report.studentName}"))
    }

    fun exportMonthlyQuranStudentPdf(
        context: Context,
        report: MonthlyQuranStudentReport,
        monthLabel: String = "أغسطس 2026"
    ) {
        try {
            val engine = PdfReportEngine(
                context = context,
                reportTitle = "📖 التقرير الشهري لحلقة القرآن الكريم",
                sectionName = "حلقة ربيعة بن كعب الأسلمي",
                period = monthLabel
            )

            engine.drawStudentInfoCard(
                studentName = report.studentName,
                className = "حلقة ربيعة بن كعب الأسلمي",
                period = monthLabel,
                additionalInfo = mapOf(
                    "نسبة الحضور" to "${report.attendanceRate.toInt()}%",
                    "جلسات الحفظ" to "${report.memorizationDaysCount}",
                    "جلسات المراجعة" to "${report.revisionDaysCount}"
                )
            )

            engine.drawStatsGrid(
                listOf(
                    "أيام الحضور" to "${report.presentCount}",
                    "أيام الغياب" to "${report.absentCount}",
                    "أيام الاستئذان" to "${report.excusedCount}",
                    "نسبة الحضور" to "${report.attendanceRate.toInt()}%"
                )
            )

            engine.drawStatsGrid(
                listOf(
                    "جلسات الحفظ" to "${report.memorizationDaysCount}",
                    "جلسات المراجعة" to "${report.revisionDaysCount}",
                    "الآيات المحفوظة" to if (report.totalAyahsMemorized > 0) "${report.totalAyahsMemorized}" else "مسجلة",
                    "حالة الانضباط" to if (report.attendanceRate >= 85f) "ممتاز" else "يحتاج تحسين"
                )
            )

            if (report.memorizationJourney.isNotEmpty()) {
                engine.drawBulletList(
                    "📖 مسيرة الحفظ الجديد المسجلة:",
                    report.memorizationJourney.map { (date, text) -> "$date: $text" },
                    isPositive = true
                )
            }

            if (report.revisionJourney.isNotEmpty()) {
                engine.drawBulletList(
                    "🔄 مسيرة المراجعة والتثبيت:",
                    report.revisionJourney.map { (date, text) -> "$date: $text" },
                    isPositive = true
                )
            }

            if (report.achievements.isNotEmpty()) {
                engine.drawBulletList(
                    "🏆 أبرز إنجازات الطالب:",
                    report.achievements,
                    isPositive = true
                )
            }

            val note = report.teacherNotes.ifBlank { "طالب متميز يظهر انضباطاً وحرصاً عالياً في حلقة ربيعة بن كعب الأسلمي." }
            engine.drawTeacherNotesBox(note)

            val cleanStudentName = report.studentName.trim().replace(" ", "_")
            val cleanMonth = monthLabel.trim().replace(" ", "_")
            saveAndOpenPdf(context, engine.finish(), "تقرير_${cleanStudentName}_$cleanMonth.pdf")
        } catch (e: Exception) {
            Toast.makeText(context, "خطأ في إنشاء PDF: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    // ──────────────────────────────────────────
    // 2. QURAN RING - COMPREHENSIVE REPORT
    // ──────────────────────────────────────────

    fun shareMonthlyQuranComprehensiveReport(
        context: Context,
        summary: MonthlyQuranRingSummary,
        monthLabel: String = "أغسطس 2026"
    ) {
        val shareText = buildString {
            appendLine("══════════════════════════════")
            appendLine("📚 منصات الأستاذ أمجد المحمدي 📚")
            appendLine("📋 التقرير الشهري الشامل - حلقة ربيعة بن كعب الأسلمي")
            appendLine("📅 الشهر: $monthLabel")
            appendLine("══════════════════════════════")
            appendLine("👥 إجمالي عدد طلاب الحلقة: ${summary.totalStudents} طلاب")
            appendLine("🟢 إجمالي أيام الحضور: ${summary.totalPresent}")
            appendLine("🔴 إجمالي أيام الغياب: ${summary.totalAbsent}")
            appendLine("🟡 إجمالي أيام الاستئذان: ${summary.totalExcused}")
            appendLine("📖 إجمالي جلسات الحفظ: ${summary.totalMemorizationSessions}")
            appendLine("🔄 إجمالي جلسات المراجعة: ${summary.totalRevisionSessions}")
            appendLine("📈 النسبة العامة للحضور: ${summary.overallAttendanceRate.toInt()}%")
            if (summary.memorizedSurahsList.isNotEmpty()) {
                appendLine("📖 السور المسجلة: ${summary.memorizedSurahsList.take(5).joinToString("، ")}")
            }
            appendLine("──────────────────────────────")
            appendLine("📋 جدول متابعة طلاب الحلقة:")
            summary.studentReports.forEachIndexed { idx, st ->
                appendLine("${idx + 1}. *${st.studentName}*")
                appendLine("   حضور: ${st.presentCount} | غياب: ${st.absentCount} | استئذان: ${st.excusedCount} | حفظ: ${st.memorizationDaysCount} | مراجعة: ${st.revisionDaysCount} | النسبة: ${st.attendanceRate.toInt()}%")
            }
            appendLine("══════════════════════════════")
            appendLine("✨ تم استخراج التقرير آلياً عبر منصات الأستاذ أمجد المحمدي")
        }

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "مشاركة التقرير الشامل لحلقة ربيعة بن كعب الأسلمي"))
    }

    fun exportMonthlyQuranComprehensivePdf(
        context: Context,
        summary: MonthlyQuranRingSummary,
        monthLabel: String = "أغسطس 2026"
    ) {
        try {
            val engine = PdfReportEngine(
                context = context,
                reportTitle = "📋 التقرير الشامل لحلقة القرآن الكريم",
                sectionName = "حلقة ربيعة بن كعب الأسلمي",
                period = monthLabel
            )

            engine.drawStatsGrid(
                listOf(
                    "إجمالي الطلاب" to "${summary.totalStudents}",
                    "نسبة الحضور العامة" to "${summary.overallAttendanceRate.toInt()}%",
                    "جلسات الحفظ" to "${summary.totalMemorizationSessions}",
                    "جلسات المراجعة" to "${summary.totalRevisionSessions}"
                )
            )

            engine.drawStatsGrid(
                listOf(
                    "إجمالي الحضور" to "${summary.totalPresent}",
                    "إجمالي الغياب" to "${summary.totalAbsent}",
                    "إجمالي الاستئذان" to "${summary.totalExcused}",
                    "متوسط الحضور" to if (summary.totalStudents > 0) "${summary.totalPresent / summary.totalStudents} يوم/طالب" else "-"
                )
            )

            if (summary.memorizedSurahsList.isNotEmpty()) {
                engine.drawBulletList(
                    "📖 السور والمسارات المنجزة خلال هذا الشهر:",
                    listOf(summary.memorizedSurahsList.joinToString("، ")),
                    isPositive = true
                )
            }

            engine.drawSectionTitle("📋 جدول متابعة وتقييم طلاب الحلقة")
            val headers = listOf("م", "اسم الطالب", "حضور", "غياب", "استئذان", "حفظ", "مراجعة", "النسبة")
            val weights = listOf(0.06f, 0.34f, 0.10f, 0.10f, 0.10f, 0.10f, 0.10f, 0.10f)
            val rows = summary.studentReports.mapIndexed { index, st ->
                listOf(
                    "${index + 1}",
                    st.studentName,
                    "${st.presentCount}",
                    "${st.absentCount}",
                    "${st.excusedCount}",
                    "${st.memorizationDaysCount}",
                    "${st.revisionDaysCount}",
                    "${st.attendanceRate.toInt()}%"
                )
            }
            engine.drawRtlTable(headers, weights, rows, highlightFirstColumn = false)

            val cleanMonth = monthLabel.trim().replace(" ", "_")
            saveAndOpenPdf(context, engine.finish(), "تقرير_حلقة_ربيعة_بن_كعب_الأسلمي_$cleanMonth.pdf")
        } catch (e: Exception) {
            Toast.makeText(context, "خطأ في إنشاء PDF: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    // ──────────────────────────────────────────
    // 3. SCHOOL SECTION - INDIVIDUAL STUDENT REPORT
    // ──────────────────────────────────────────

    fun shareMonthlySchoolStudentReport(
        context: Context,
        report: MonthlySchoolStudentReport,
        monthLabel: String = "أغسطس 2026"
    ) {
        val shareText = buildString {
            appendLine("══════════════════════════════")
            appendLine("📚 منصات الأستاذ أمجد المحمدي 📚")
            appendLine("🏫 تقرير الأداء الشهري للمدرسة الحكومية")
            appendLine("══════════════════════════════")
            appendLine("👤 الطالب/ة: ${report.studentName} ${if (report.studentNumber.isNotBlank()) "(${report.studentNumber})" else ""}")
            appendLine("📅 الشهر المستهدف: $monthLabel")
            appendLine("──────────────────────────────")
            appendLine("📊 ملخص الحضور والأداء الأكاديمي:")
            appendLine("• 🟢 أيام الحضور: ${report.presentCount}")
            appendLine("• 🔴 أيام الغياب: ${report.absentCount}")
            appendLine("• 🟡 أيام الاستئذان: ${report.excusedCount}")
            appendLine("• 📈 نسبة الحضور: ${report.attendanceRate.toInt()}%")
            appendLine("• 📝 متوسط درجات الاختبارات: ${report.avgExamScore.toInt()}% (أعلى درجة: ${report.highestExamScore.toInt()}%)")
            appendLine("• 📚 متوسط درجات الواجبات: ${report.avgHomeworkScore.toInt()}%")
            appendLine("• 🎯 نسبة تسليم الواجبات: ${report.homeworkCompletionRate.toInt()}%")
            if (report.achievements.isNotEmpty()) {
                appendLine("──────────────────────────────")
                appendLine("🏆 أبرز الإنجازات:")
                report.achievements.forEach { appendLine("• $it") }
            }
            if (report.teacherNotes.isNotBlank()) {
                appendLine("──────────────────────────────")
                appendLine("📝 توجيهات وملاحظات الأستاذ أمجد المحمدي:")
                appendLine(report.teacherNotes)
            }
            appendLine("══════════════════════════════")
            appendLine("✨ تم استخراج التقرير آلياً عبر منصات الأستاذ أمجد المحمدي")
        }

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "مشاركة تقرير الطالب: ${report.studentName}"))
    }

    fun exportMonthlySchoolStudentPdf(
        context: Context,
        report: MonthlySchoolStudentReport,
        monthLabel: String = "أغسطس 2026"
    ) {
        try {
            val engine = PdfReportEngine(
                context = context,
                reportTitle = "🏫 تقرير الأداء الشهري للمدرسة الحكومية",
                sectionName = "المدرسة الحكومية — قسم التعليم العام",
                period = monthLabel
            )

            engine.drawStudentInfoCard(
                studentName = report.studentName,
                className = "المدرسة الحكومية",
                period = monthLabel,
                additionalInfo = mapOf(
                    "نسبة الحضور" to "${report.attendanceRate.toInt()}%",
                    "متوسط الاختبارات" to "${report.avgExamScore.toInt()}%",
                    "متوسط الواجبات" to "${report.avgHomeworkScore.toInt()}%"
                )
            )

            engine.drawStatsGrid(
                listOf(
                    "أيام الحضور" to "${report.presentCount}",
                    "أيام الغياب" to "${report.absentCount}",
                    "أيام الاستئذان" to "${report.excusedCount}",
                    "نسبة الحضور" to "${report.attendanceRate.toInt()}%"
                )
            )

            engine.drawStatsGrid(
                listOf(
                    "متوسط الاختبارات" to "${report.avgExamScore.toInt()}%",
                    "أعلى درجة" to "${report.highestExamScore.toInt()}%",
                    "متوسط الواجبات" to "${report.avgHomeworkScore.toInt()}%",
                    "إنجاز الواجبات" to "${report.homeworkCompletionRate.toInt()}%"
                )
            )

            if (report.achievements.isNotEmpty()) {
                engine.drawBulletList(
                    "🏆 أبرز الإنجازات الأكاديمية خلال الشهر:",
                    report.achievements,
                    isPositive = true
                )
            }

            val note = report.teacherNotes.ifBlank { "طالبة متميزة في المدرسة الحكومية وتتمتع بأداء أكاديمي منتظم ومثالي." }
            engine.drawTeacherNotesBox(note)

            val cleanStudentName = report.studentName.trim().replace(" ", "_")
            val cleanMonth = monthLabel.trim().replace(" ", "_")
            saveAndOpenPdf(context, engine.finish(), "تقرير_${cleanStudentName}_$cleanMonth.pdf")
        } catch (e: Exception) {
            Toast.makeText(context, "خطأ في إنشاء PDF: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    // ──────────────────────────────────────────
    // 4. SCHOOL SECTION - COMPREHENSIVE REPORT
    // ──────────────────────────────────────────

    fun shareMonthlySchoolComprehensiveReport(
        context: Context,
        summary: MonthlySchoolSummary,
        monthLabel: String = "أغسطس 2026"
    ) {
        val shareText = buildString {
            appendLine("══════════════════════════════")
            appendLine("📚 منصات الأستاذ أمجد المحمدي 📚")
            appendLine("📋 التقرير الشهري الشامل - المدرسة الحكومية")
            appendLine("📅 الشهر: $monthLabel")
            appendLine("══════════════════════════════")
            appendLine("👥 إجمالي عدد الطلاب: ${summary.totalStudents} طلاب")
            appendLine("🟢 إجمالي الحضور: ${summary.totalPresent}")
            appendLine("🔴 إجمالي الغياب: ${summary.totalAbsent}")
            appendLine("🟡 إجمالي الاستئذان: ${summary.totalExcused}")
            appendLine("📈 النسبة العامة للحضور: ${summary.overallAttendanceRate.toInt()}%")
            appendLine("📝 متوسط الاختبارات: ${summary.averageExamScore.toInt()}%")
            appendLine("📚 متوسط الواجبات: ${summary.averageHomeworkScore.toInt()}%")
            appendLine("──────────────────────────────")
            appendLine("📋 جدول متابعة طلاب المدرسة الحكومية:")
            summary.studentReports.forEachIndexed { idx, st ->
                appendLine("${idx + 1}. *${st.studentName}* — حضور: ${st.attendanceRate.toInt()}% | اختبارات: ${st.avgExamScore.toInt()}% | واجبات: ${st.avgHomeworkScore.toInt()}%")
            }
            appendLine("══════════════════════════════")
            appendLine("✨ تم استخراج التقرير آلياً عبر منصات الأستاذ أمجد المحمدي")
        }

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "مشاركة التقرير الشامل للمدرسة الحكومية"))
    }

    fun exportMonthlySchoolComprehensivePdf(
        context: Context,
        summary: MonthlySchoolSummary,
        monthLabel: String = "أغسطس 2026"
    ) {
        try {
            val engine = PdfReportEngine(
                context = context,
                reportTitle = "📋 التقرير الشامل لأداء طلاب المدرسة الحكومية",
                sectionName = "المدرسة الحكومية",
                period = monthLabel
            )

            engine.drawStatsGrid(
                listOf(
                    "إجمالي الطلاب" to "${summary.totalStudents}",
                    "نسبة الحضور العامة" to "${summary.overallAttendanceRate.toInt()}%",
                    "متوسط الاختبارات" to "${summary.averageExamScore.toInt()}%",
                    "متوسط الواجبات" to "${summary.averageHomeworkScore.toInt()}%"
                )
            )

            engine.drawStatsGrid(
                listOf(
                    "إجمالي الحضور" to "${summary.totalPresent}",
                    "إجمالي الغياب" to "${summary.totalAbsent}",
                    "إجمالي الاستئذان" to "${summary.totalExcused}",
                    "نسبة نجاح الاختبارات" to "${summary.examPassRate.toInt()}%"
                )
            )

            engine.drawSectionTitle("📋 جدول متابعة وتقييم طلاب المدرسة الحكومية")
            val headers = listOf("م", "اسم الطالب/ة", "حضور", "غياب", "م الاختبارات", "م الواجبات", "النسبة")
            val weights = listOf(0.06f, 0.36f, 0.11f, 0.11f, 0.12f, 0.12f, 0.12f)
            val rows = summary.studentReports.mapIndexed { index, st ->
                listOf(
                    "${index + 1}",
                    st.studentName,
                    "${st.presentCount}",
                    "${st.absentCount}",
                    "${st.avgExamScore.toInt()}%",
                    "${st.avgHomeworkScore.toInt()}%",
                    "${st.attendanceRate.toInt()}%"
                )
            }
            engine.drawRtlTable(headers, weights, rows, highlightFirstColumn = false)

            val cleanMonth = monthLabel.trim().replace(" ", "_")
            saveAndOpenPdf(context, engine.finish(), "تقرير_المدرسة_الحكومية_$cleanMonth.pdf")
        } catch (e: Exception) {
            Toast.makeText(context, "خطأ في إنشاء PDF: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }
}


