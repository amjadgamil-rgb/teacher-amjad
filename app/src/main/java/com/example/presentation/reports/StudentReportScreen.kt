package com.example.presentation.reports

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.domain.model.*
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.PremiumCard
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentReportScreen(
    studentId: String,
    viewModel: ReportsViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    val stats by viewModel.dashboardStats.collectAsState()
    val student = state.students.find { it.id == studentId }
        ?: com.example.data.source.StudentDataManager.quranStudents.find { it.id == studentId }
        ?: com.example.data.source.StudentDataManager.schoolStudents.find { it.id == studentId }
    val cls = state.classes.find { it.id == student?.classRoom || it.id == student?.classId }
    val className = cls?.name ?: (if (student?.isQuranStudent == true) "حلقة ربيعة بن كعب الأسلمي" else "المدرسة الحكومية")

    // Filter Dialog & Options
    var includeAttendance by remember { mutableStateOf(true) }
    var includeRecitation by remember { mutableStateOf(true) }
    var includeExams by remember { mutableStateOf(true) }
    var includeAssignments by remember { mutableStateOf(true) }
    var teacherNotesInput by remember { mutableStateOf("") }
    var showFilterDialog by remember { mutableStateOf(false) }
    var showCustomDateDialog by remember { mutableStateOf(false) }
    var showFullReportPreviewDialog by remember { mutableStateOf(false) }
    var showWeeklyParentReportDialog by remember { mutableStateOf(false) }
    var showParentVisualCardDialog by remember { mutableStateOf(false) }

    // Clicked Item Dialogs
    var selectedExamSubmissionForDetail by remember { mutableStateOf<ExamSubmission?>(null) }
    var selectedAssignmentSubmissionForDetail by remember { mutableStateOf<Submission?>(null) }

    // Student Notes Flow
    val studentSavedNotes by viewModel.getStudentNotes(studentId).collectAsState(initial = emptyList())

    // Calculation of Period bounds
    val now = System.currentTimeMillis()
    val dayInMillis = 86400000L
    val isAugPeriod = state.selectedPeriod == "أغسطس 2026"
    val calAugS = java.util.Calendar.getInstance().apply { set(2026, java.util.Calendar.AUGUST, 1, 0, 0, 0); set(java.util.Calendar.MILLISECOND, 0) }.timeInMillis
    val calAugE = java.util.Calendar.getInstance().apply { set(2026, java.util.Calendar.AUGUST, 31, 23, 59, 59); set(java.util.Calendar.MILLISECOND, 999) }.timeInMillis

    val (periodStartTime, periodEndTime, periodDuration) = when (state.selectedPeriod) {
        "اليوم" -> Triple(now - dayInMillis, now, dayInMillis)
        "هذا الأسبوع" -> Triple(now - 7 * dayInMillis, now, 7 * dayInMillis)
        "هذا الشهر" -> Triple(now - 30 * dayInMillis, now, 30 * dayInMillis)
        "أغسطس 2026" -> Triple(calAugS, calAugE, 31 * dayInMillis)
        "هذا الفصل الدراسي", "الفصل الدراسي" -> Triple(now - 120 * dayInMillis, now, 120 * dayInMillis)
        "فترة مخصصة", "شهر مخصص", "مخصص" -> {
            val s = state.customStartDate ?: (now - 30 * dayInMillis)
            val e = state.customEndDate ?: now
            Triple(s, e, (e - s).coerceAtLeast(dayInMillis))
        }
        else -> Triple(0L, now, 365 * dayInMillis)
    }

    val prevPeriodStartTime = if (periodStartTime > 0L) (periodStartTime - periodDuration).coerceAtLeast(0L) else 0L
    val prevPeriodEndTime = periodStartTime

    fun isDateOrTimeInPeriod(dateStr: String, ts: Long): Boolean {
        if (isAugPeriod && dateStr.startsWith("2026-08")) return true
        if (ts > 0L && ts in periodStartTime..periodEndTime) return true
        if (dateStr.isNotBlank()) {
            try {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
                val parsed = sdf.parse(dateStr)?.time ?: 0L
                if (parsed in periodStartTime..periodEndTime) return true
            } catch (_: Exception) {}
        }
        return periodStartTime == 0L
    }

    // Current Period Filtered Logs
    val exams = state.allExamSubmissions
        .filter { it.studentId == studentId && (it.submittedAt in periodStartTime..periodEndTime || periodStartTime == 0L) }
        .sortedByDescending { it.submittedAt }
    val assignments = state.allAssignmentSubmissions
        .filter { it.studentId == studentId && (it.submittedAt in periodStartTime..periodEndTime || periodStartTime == 0L) }
        .sortedByDescending { it.submittedAt }
    val attendance = state.allAttendanceRecords
        .filter { it.studentId == studentId && isDateOrTimeInPeriod(it.date, it.createdAt) }
        .sortedByDescending { it.date.ifBlank { it.createdAt.toString() } }
    val recitations = state.allQuranRecitations
        .filter { it.studentId == studentId && isDateOrTimeInPeriod(it.date, it.createdAt) }
        .sortedByDescending { it.date.ifBlank { it.createdAt.toString() } }
    val plans = state.allQuranPlans
        .filter { it.studentId == studentId && (it.createdAt in periodStartTime..periodEndTime || periodStartTime == 0L) }
        .sortedByDescending { it.createdAt }

    // Previous Period Filtered Logs (For Period Comparison)
    val prevExams = state.allExamSubmissions
        .filter { it.studentId == studentId && it.submittedAt in prevPeriodStartTime until prevPeriodEndTime }
    val prevAssignments = state.allAssignmentSubmissions
        .filter { it.studentId == studentId && it.submittedAt in prevPeriodStartTime until prevPeriodEndTime }
    val prevAttendance = state.allAttendanceRecords
        .filter { it.studentId == studentId && it.createdAt in prevPeriodStartTime until prevPeriodEndTime }
    val prevRecitations = state.allQuranRecitations
        .filter { it.studentId == studentId && it.createdAt in prevPeriodStartTime until prevPeriodEndTime }

    // Attendance Metrics
    val totalAttendanceDays = attendance.size
    val presentCount = attendance.count { it.status == AttendanceStatus.PRESENT }
    val absentCount = attendance.count { it.status == AttendanceStatus.ABSENT }
    val excusedCount = attendance.count { it.status == AttendanceStatus.EXCUSED }
    val lateCount = attendance.count { it.status == AttendanceStatus.LATE }
    val attendanceRate = if (totalAttendanceDays > 0) {
        (((presentCount + lateCount).toFloat() / totalAttendanceDays) * 100f).coerceIn(0f, 100f)
    } else 0f

    val prevAttTotal = prevAttendance.size
    val prevAttPresent = prevAttendance.count { it.status == AttendanceStatus.PRESENT || it.status == AttendanceStatus.LATE }
    val prevAttendanceRate = if (prevAttTotal > 0) (((prevAttPresent).toFloat() / prevAttTotal) * 100f).coerceIn(0f, 100f) else attendanceRate

    // Exams Metrics
    val hasExamData = exams.isNotEmpty()
    val avgExamScore = if (hasExamData) exams.map { it.score }.average().toFloat() else 0f
    val maxExamScore = if (hasExamData) exams.maxOf { it.score }.toFloat() else 0f
    val latestExamScore = if (hasExamData) exams.first().score.toFloat() else 0f
    val examPassCount = exams.count { it.score >= 50 }
    val examPassRate = if (hasExamData) ((examPassCount.toFloat() / exams.size) * 100f) else 0f

    val prevExamAvg = if (prevExams.isNotEmpty()) prevExams.map { it.score }.average().toFloat() else avgExamScore

    // Assignment Metrics
    val classAssignments = state.assignments.filter {
        student != null && (it.classId == student.classRoom || it.classId == student.classId || it.classId.isEmpty())
    }
    val totalClassAssignmentsCount = classAssignments.size.coerceAtLeast(assignments.size)
    val submittedAssignmentsCount = assignments.size
    val missingAssignmentsCount = (totalClassAssignmentsCount - submittedAssignmentsCount).coerceAtLeast(0)
    val assignmentCompletionRate = if (totalClassAssignmentsCount > 0) {
        ((submittedAssignmentsCount.toFloat() / totalClassAssignmentsCount) * 100f).coerceIn(0f, 100f)
    } else 0f
    val gradedAssignments = assignments.filter { it.score != null }
    val avgAssignmentScore = if (gradedAssignments.isNotEmpty()) {
        gradedAssignments.mapNotNull { it.score }.average().toFloat()
    } else 0f

    val prevAssignAvg = if (prevAssignments.isNotEmpty()) {
        val gradedPrev = prevAssignments.filter { it.score != null }
        if (gradedPrev.isNotEmpty()) gradedPrev.mapNotNull { it.score }.average().toFloat() else 0f
    } else avgAssignmentScore

    // Recitation & Memorization Metrics
    val hasRecitationData = recitations.isNotEmpty()
    val recitationSessionsCount = recitations.size
    val newMemorizationRecords = recitations.filter { it.type == RecitationType.NEW_MEMORIZATION }
    val revisionRecords = recitations.filter { it.type == RecitationType.REVISION || it.type == RecitationType.CONSOLIDATION }
    val memorizedAyahsCount = newMemorizationRecords.sumOf { it.ayahsCount }
    val revisionAyahsCount = revisionRecords.sumOf { it.ayahsCount }
    val totalQuranErrors = recitations.sumOf { it.totalErrors }
    val avgRecitationScore = if (hasRecitationData) recitations.map { it.score }.average().toFloat() else 0f

    val prevRecitationAvg = if (prevRecitations.isNotEmpty()) prevRecitations.map { it.score }.average().toFloat() else avgRecitationScore
    val prevMemorizedAyahs = prevRecitations.filter { it.type == RecitationType.NEW_MEMORIZATION }.sumOf { it.ayahsCount }.toFloat()

    // Deterministic Evaluation Algorithm
    val hasAnyData = totalAttendanceDays > 0 || hasExamData || assignments.isNotEmpty() || hasRecitationData

    val compositeScore = if (hasAnyData) {
        val examWeight = if (hasExamData) avgExamScore * 0.40f else 0f
        val assignWeight = if (assignments.isNotEmpty()) (if (avgAssignmentScore > 0) avgAssignmentScore else assignmentCompletionRate) * 0.25f else 0f
        val recitationWeight = if (hasRecitationData) avgRecitationScore * 0.25f else 0f
        val attWeight = if (totalAttendanceDays > 0) attendanceRate * 0.10f else 0f

        // Normalize weights based on present dimensions
        var totalWeightDenominator = 0f
        if (hasExamData) totalWeightDenominator += 0.40f
        if (assignments.isNotEmpty()) totalWeightDenominator += 0.25f
        if (hasRecitationData) totalWeightDenominator += 0.25f
        if (totalAttendanceDays > 0) totalWeightDenominator += 0.10f

        if (totalWeightDenominator > 0) {
            ((examWeight + assignWeight + recitationWeight + attWeight) / totalWeightDenominator).coerceIn(0f, 100f)
        } else 0f
    } else 0f

    val evaluationLevel = when {
        !hasAnyData -> StudentEvaluationLevel.NEEDS_FOLLOW_UP
        compositeScore >= 90f -> StudentEvaluationLevel.EXCELLENT
        compositeScore >= 80f -> StudentEvaluationLevel.VERY_GOOD
        compositeScore >= 70f -> StudentEvaluationLevel.GOOD
        compositeScore >= 60f -> StudentEvaluationLevel.ACCEPTABLE
        else -> StudentEvaluationLevel.NEEDS_FOLLOW_UP
    }

    // Dynamic Strengths & Follow-up Points
    val strengthsList = remember(attendanceRate, avgExamScore, avgRecitationScore, memorizedAyahsCount, assignmentCompletionRate) {
        val list = mutableListOf<String>()
        if (attendanceRate >= 90f && totalAttendanceDays >= 2) list.add("انضباط عالي ومواظبة ممتازة على الحضور (${attendanceRate.toInt()}%)")
        if (avgExamScore >= 85f && hasExamData) list.add("تفوق وتميز في درجات الاختبارات (${avgExamScore.toInt()}%)")
        if (avgRecitationScore >= 85f && hasRecitationData) list.add("إتقان متميز لأحكام التجويد ومخارج الحروف في التسميع")
        if (memorizedAyahsCount >= 20) list.add("إنجاز بارز في حفظ آيات القرآن الكريم ($memorizedAyahsCount آية)")
        if (assignmentCompletionRate >= 85f && assignments.isNotEmpty()) list.add("التزام منتظم بتسليم كافة الواجبات المدرسية")
        list
    }

    val followUpPointsList = remember(absentCount, lateCount, avgExamScore, avgRecitationScore, missingAssignmentsCount, hasAnyData) {
        val list = mutableListOf<String>()
        if (absentCount >= 2) list.add("تسجيل $absentCount أيام غياب مما يؤثر على الاستمرارية التعليمية")
        if (lateCount >= 2) list.add("تكرار التأخر الصباحي ($lateCount مرات)")
        if (avgExamScore < 60f && hasExamData) list.add("انخفاض في درجات الاختبارات (${avgExamScore.toInt()}%) يستدعي مراجعة دورية")
        if (missingAssignmentsCount > 0 && assignments.isNotEmpty()) list.add("تراكم $missingAssignmentsCount واجبات مدرسية غير منجزة")
        if (avgRecitationScore < 65f && hasRecitationData) list.add("كثرة الأخطاء في التسميع والتجويد بحاجة لتدريب إضافي")
        if (!hasAnyData) list.add("لا توجد بيانات كافية مسجلة للطالب خلال هذه الفترة")
        list
    }

    // Dynamic Overall Evaluation Explanation Text
    val dynamicEvaluationExplanation = remember(hasAnyData, evaluationLevel, compositeScore, attendanceRate, avgExamScore, avgRecitationScore, memorizedAyahsCount) {
        if (!hasAnyData) {
            "لا توجد بيانات كافية خلال الفترة المحددة لاستنتاج تقييم موثوق."
        } else {
            val parts = mutableListOf<String>()
            when (evaluationLevel) {
                StudentEvaluationLevel.EXCELLENT -> {
                    parts.add("أظهر الطالب أداءً أكاديمياً استثنائياً ومستوى عالياً من الجدية.")
                    if (memorizedAyahsCount > 0) parts.add("مع تقدم مشهود في حفظ القرآن الكريم ($memorizedAyahsCount آية).")
                    if (attendanceRate >= 90f) parts.add("والتزام تام بالحضور والانضباط.")
                }
                StudentEvaluationLevel.VERY_GOOD -> {
                    parts.add("مستوى متميز ومبشر مع تحصيل أكاديمي متوازن.")
                    if (avgExamScore >= 80f) parts.add("ونتائج طيبة في الاختبارات.")
                    if (attendanceRate >= 85f) parts.add("مع مواظبة جيدة على الدروس.")
                }
                StudentEvaluationLevel.GOOD -> {
                    parts.add("أداء جيد ومستقر على مستوى المحاور الأكاديمية.")
                    parts.add("ويحتاج إلى مزيد من التركيز لرفع معدل التحصيل.")
                }
                StudentEvaluationLevel.ACCEPTABLE -> {
                    parts.add("أداء مقبول، مع وجود حاجة ماسة لتكثيف المراجعة والمواظبة على أداء الواجبات.")
                }
                StudentEvaluationLevel.NEEDS_FOLLOW_UP -> {
                    parts.add("يتطلب الطالب خطة متابعة مباشرة ودعماً أكاديمياً لتعويض الفاقد وتحسين النتائج.")
                }
            }
            parts.joinToString(" ")
        }
    }

    // Student Performance Object
    val performance = StudentPerformance(
        student = student ?: Student(id = studentId, name = "طالب"),
        className = className,
        avgGradeScore = compositeScore,
        avgExamScore = avgExamScore,
        avgAssignmentScore = avgAssignmentScore,
        attendanceRate = attendanceRate,
        assignmentRate = assignmentCompletionRate,
        examPassRate = examPassRate,
        totalExamsTaken = exams.size,
        totalAssignmentsSubmitted = assignments.size,
        presentCount = presentCount,
        absentCount = absentCount,
        lateCount = lateCount,
        excusedCount = excusedCount,
        quranRecitationAvgScore = avgRecitationScore,
        quranRecitationCount = recitations.size,
        quranTotalErrors = totalQuranErrors,
        quranMemorizedAyahsCount = memorizedAyahsCount,
        quranPlansCompletedCount = plans.count { it.status == MemorizationPlanStatus.COMPLETED },
        quranProgressRate = if (plans.isNotEmpty()) ((plans.count { it.status == MemorizationPlanStatus.COMPLETED }.toFloat() / plans.size) * 100f) else 0f,
        compositeScore = compositeScore,
        evaluationLevel = evaluationLevel,
        strengths = strengthsList,
        weaknesses = followUpPointsList,
        followUpReasons = followUpPointsList,
        isNeedsSupport = evaluationLevel == StudentEvaluationLevel.NEEDS_FOLLOW_UP || followUpPointsList.isNotEmpty()
    )

    // Filter Sections Dialog
    if (showFilterDialog) {
        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            title = { Text("تخصيص تقرير الطالب", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اختر الأقسام المراد تضمينها في التقرير:", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includeAttendance, onCheckedChange = { includeAttendance = it })
                        Text("سجل الحضور والمواظبة")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includeRecitation, onCheckedChange = { includeRecitation = it })
                        Text("سجل التسميع وحفظ القرآن")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includeExams, onCheckedChange = { includeExams = it })
                        Text("سجل الاختبارات والنتائج")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includeAssignments, onCheckedChange = { includeAssignments = it })
                        Text("سجل الواجبات المدرسية")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFilterDialog = false }) {
                    Text("حفظ الاختيار")
                }
            }
        )
    }

    // Custom Date Range Dialog
    if (showCustomDateDialog) {
        CustomDateRangeDialog(
            initialStart = state.customStartDate,
            initialEnd = state.customEndDate,
            onDismiss = { showCustomDateDialog = false },
            onConfirm = { start, end ->
                viewModel.setCustomDateRange(start, end)
                showCustomDateDialog = false
            }
        )
    }

    // Parent Visual Achievement Card & Quick Follow-Up Portal (Step 4)
    if (showParentVisualCardDialog && student != null) {
        val cardData = com.example.util.ParentAchievementCardData.fromStudentPerformance(
            student = student,
            className = className,
            performance = performance,
            periodLabel = state.selectedPeriod,
            customNote = teacherNotesInput
        )
        ParentQuickFollowUpDialog(
            initialData = cardData,
            onDismiss = { showParentVisualCardDialog = false }
        )
    }

    // Weekly Parent Report Dialog
    if (showWeeklyParentReportDialog && student != null) {
        WeeklyParentReportDialog(
            student = student,
            className = className,
            weekPeriod = state.selectedPeriod,
            performance = performance,
            attendance = attendance,
            recitations = recitations,
            exams = exams,
            examDetails = state.exams,
            assignments = assignments,
            assignmentDetails = state.assignments,
            onDismiss = { showWeeklyParentReportDialog = false },
            onExportPdf = { notes ->
                ReportExportUtils.exportWeeklyStudentPerformancePdf(
                    context = context,
                    student = student,
                    className = className,
                    performance = performance,
                    weekPeriod = state.selectedPeriod,
                    teacherNotes = notes,
                    attendanceRecords = attendance,
                    exams = exams,
                    examDetails = state.exams,
                    assignments = assignments,
                    assignmentDetails = state.assignments,
                    recitations = recitations,
                    action = Intent.ACTION_VIEW
                )
            },
            onShareWithParent = { notes ->
                ReportExportUtils.shareWeeklyStudentPerformanceWithParent(
                    context = context,
                    student = student,
                    className = className,
                    performance = performance,
                    weekPeriod = state.selectedPeriod,
                    teacherNotes = notes,
                    attendanceRecords = attendance,
                    exams = exams,
                    examDetails = state.exams,
                    assignments = assignments,
                    assignmentDetails = state.assignments,
                    recitations = recitations
                )
            },
            onShareTextMessage = { notes ->
                val textMsg = ReportExportUtils.generateWeeklyParentMessageText(
                    student = student,
                    className = className,
                    performance = performance,
                    weekPeriod = state.selectedPeriod,
                    teacherNotes = notes
                )
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "تقرير الأداء الأسبوعي - ${student.name}")
                    putExtra(Intent.EXTRA_TEXT, textMsg)
                }
                context.startActivity(Intent.createChooser(sendIntent, "مشاركة تقرير الطالب مع ولي الأمر"))
            }
        )
    }

    // Full Report Modal Dialog
    if (showFullReportPreviewDialog && student != null) {
        FullReportModalDialog(
            student = student,
            className = className,
            period = state.selectedPeriod,
            performance = performance,
            attendance = attendance,
            recitations = recitations,
            exams = exams,
            assignments = assignments,
            teacherNotes = teacherNotesInput,
            evaluationExplanation = dynamicEvaluationExplanation,
            onDismiss = { showFullReportPreviewDialog = false },
            onExportPdf = {
                ReportExportUtils.exportDetailedStudentPdf(
                    context = context,
                    student = student,
                    className = className,
                    performance = performance,
                    period = state.selectedPeriod,
                    teacherNotes = teacherNotesInput,
                    includeAttendance = includeAttendance,
                    includeRecitation = includeRecitation,
                    includeExams = includeExams,
                    includeAssignments = includeAssignments,
                    attendanceRecords = attendance,
                    recitations = recitations,
                    exams = exams,
                    examDetails = state.exams,
                    assignments = assignments,
                    assignmentDetails = state.assignments,
                    action = Intent.ACTION_VIEW
                )
            },
            onShare = {
                ReportExportUtils.exportDetailedStudentPdf(
                    context = context,
                    student = student,
                    className = className,
                    performance = performance,
                    period = state.selectedPeriod,
                    teacherNotes = teacherNotesInput,
                    includeAttendance = includeAttendance,
                    includeRecitation = includeRecitation,
                    includeExams = includeExams,
                    includeAssignments = includeAssignments,
                    attendanceRecords = attendance,
                    recitations = recitations,
                    exams = exams,
                    examDetails = state.exams,
                    assignments = assignments,
                    assignmentDetails = state.assignments,
                    action = Intent.ACTION_SEND
                )
            }
        )
    }

    // Exam Detail Dialog
    selectedExamSubmissionForDetail?.let { examSub ->
        val exam = state.exams.find { it.id == examSub.examId }
        ExamSubmissionDetailDialog(
            submission = examSub,
            exam = exam,
            onDismiss = { selectedExamSubmissionForDetail = null }
        )
    }

    // Assignment Detail Dialog
    selectedAssignmentSubmissionForDetail?.let { assignSub ->
        val assignment = state.assignments.find { it.id == assignSub.assignmentId }
        AssignmentSubmissionDetailDialog(
            submission = assignSub,
            assignment = assignment,
            onDismiss = { selectedAssignmentSubmissionForDetail = null }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("التقرير الأكاديمي", fontWeight = FontWeight.Bold)
                        if (student != null) {
                            Text(
                                "${student.name} • $className",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    if (student != null) {
                        // Weekly Parent Report Action
                        FilledTonalButton(
                            onClick = { showWeeklyParentReportDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = NeonCyan.copy(alpha = 0.2f), contentColor = NeonCyan)
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تقرير ولي الأمر", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        // Full Combined Report Action
                        FilledTonalButton(
                            onClick = { showFullReportPreviewDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = NeonPurple.copy(alpha = 0.2f), contentColor = NeonPurple)
                        ) {
                            Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("التقرير الكامل", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        // Share Action
                        IconButton(
                            onClick = {
                                ReportExportUtils.shareStudentReport(
                                    context = context,
                                    student = student,
                                    className = className,
                                    performance = performance,
                                    period = state.selectedPeriod,
                                    teacherNotes = teacherNotesInput
                                )
                            }
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "مشاركة", tint = NeonCyan)
                        }

                        // PDF Export Action
                        IconButton(
                            onClick = {
                                ReportExportUtils.exportDetailedStudentPdf(
                                    context = context,
                                    student = student,
                                    className = className,
                                    performance = performance,
                                    period = state.selectedPeriod,
                                    teacherNotes = teacherNotesInput,
                                    includeAttendance = includeAttendance,
                                    includeRecitation = includeRecitation,
                                    includeExams = includeExams,
                                    includeAssignments = includeAssignments,
                                    attendanceRecords = attendance,
                                    recitations = recitations,
                                    exams = exams,
                                    examDetails = state.exams,
                                    assignments = assignments,
                                    assignmentDetails = state.assignments,
                                    action = Intent.ACTION_VIEW
                                )
                            }
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = "إنشاء PDF", tint = SuccessGreen)
                        }

                        // Filter Sections Action
                        IconButton(onClick = { showFilterDialog = true }) {
                            Icon(Icons.Default.Tune, contentDescription = "تخصيص", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        if (student == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = NeonCyan)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Time Period Selector Row
                item {
                    val periods = listOf("هذا الأسبوع", "هذا الشهر", "هذا الفصل الدراسي", "تاريخ مخصص")
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(periods) { p ->
                            val isSelected = state.selectedPeriod == p || (p == "تاريخ مخصص" && (state.selectedPeriod == "فترة مخصصة" || state.selectedPeriod == "مخصص"))
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (p == "تاريخ مخصص") {
                                        showCustomDateDialog = true
                                    } else {
                                        viewModel.updatePeriodFilter(p)
                                    }
                                },
                                label = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (p == "تاريخ مخصص") {
                                            Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        Text(p, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                    }
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                ),
                                shape = RoundedCornerShape(50.dp)
                            )
                        }
                    }
                }

                // 1.5 Quick Parent Achievement Card + Print Action Bar (Steps 1 & 4)
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { showParentVisualCardDialog = true },
                                modifier = Modifier.weight(1.4f),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "بطاقة إنجاز ولي الأمر (PNG/واتساب)",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    val cardData = com.example.util.ParentAchievementCardData.fromStudentPerformance(
                                        student = student,
                                        className = className,
                                        performance = performance,
                                        periodLabel = state.selectedPeriod,
                                        customNote = teacherNotesInput
                                    )
                                    com.example.util.CertificateAndParentCardExporter.printParentAchievementPdf(context, cardData)
                                },
                                modifier = Modifier.weight(0.75f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFFD97706)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Default.Print, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("طباعة", color = Color(0xFFD97706), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }

                // 2. Student Header Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(NeonCyan.copy(alpha = 0.3f), NeonBlue.copy(alpha = 0.5f))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = null,
                                        tint = NeonCyan,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = student.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "الفصل: $className • الرقم الأكاديمي: ${student.studentNumber.ifBlank { student.id.take(6) }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = evaluationLevel.color.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = evaluationLevel.title,
                                        color = evaluationLevel.color,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2.5 Weekly Performance Report & Parent Share Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        ),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(NeonCyan.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Send, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("تقرير الأداء والمتابعة الأكاديمية", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                        Text("توليد مستند PDF رسمي والمشاركة عبر تطبيقات الهاتف", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Prominent Native PDF Export & Share Button
                            Button(
                                onClick = {
                                    if (student != null) {
                                        val payload = com.example.util.PdfReportExporter.ReportPayload(
                                            institutionName = "منصات الأستاذ أمجد المحمدي التعليمية",
                                            studentName = student.name,
                                            gradeOrClass = className,
                                            dateOrPeriod = state.selectedPeriod,
                                            summaryMetrics = listOf(
                                                com.example.util.PdfReportExporter.ReportItem("نسبة الحضور", "${attendanceRate.toInt()}%"),
                                                com.example.util.PdfReportExporter.ReportItem("معدل الاختبارات", "${avgExamScore.toInt()}%"),
                                                com.example.util.PdfReportExporter.ReportItem("الواجبات", "${assignmentCompletionRate.toInt()}%"),
                                                com.example.util.PdfReportExporter.ReportItem("التقييم العام", evaluationLevel.title)
                                            ),
                                            subjectScores = exams.map { sub ->
                                                val ex = state.exams.find { it.id == sub.examId }
                                                com.example.util.PdfReportExporter.ReportItem(
                                                    label = ex?.title ?: "اختبار أكاديمي",
                                                    value = "${sub.percentage.toInt()}%",
                                                    note = if (sub.percentage >= 60.0) "ناجح" else "بحاجة لمتابعة"
                                                )
                                            }.ifEmpty {
                                                assignments.map { sub ->
                                                    val asgn = state.assignments.find { it.id == sub.assignmentId }
                                                    com.example.util.PdfReportExporter.ReportItem(
                                                        label = asgn?.title ?: "واجب منزلي",
                                                        value = "${sub.score ?: 0} درجة",
                                                        note = "تم التسليم"
                                                    )
                                                }
                                            },
                                            teacherNotes = teacherNotesInput.ifBlank {
                                                "مستوى الطالب ${evaluationLevel.title}، نوصي بالمتابعة المستمرة لضمان التميز والإتقان."
                                            }
                                        )

                                        val pdfFile = com.example.util.PdfReportExporter.generateReportPdf(context, payload)
                                        if (pdfFile != null) {
                                            com.example.util.PdfReportExporter.sharePdf(context, pdfFile, "تقرير الطالب - ${student.name}")
                                        } else {
                                            Toast.makeText(context, "حدث خطأ أثناء إنشاء ملف PDF", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "تصدير ومشاركة تقرير PDF",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { showWeeklyParentReportDialog = true },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = NeonCyan.copy(alpha = 0.2f), contentColor = NeonCyan)
                                ) {
                                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("تقرير ولي الأمر", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }

                                OutlinedButton(
                                    onClick = {
                                        ReportExportUtils.exportWeeklyStudentPerformancePdf(
                                            context = context,
                                            student = student,
                                            className = className,
                                            performance = performance,
                                            weekPeriod = state.selectedPeriod,
                                            teacherNotes = teacherNotesInput,
                                            attendanceRecords = attendance,
                                            exams = exams,
                                            examDetails = state.exams,
                                            assignments = assignments,
                                            assignmentDetails = state.assignments,
                                            recitations = recitations,
                                            action = Intent.ACTION_VIEW
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp), tint = SuccessGreen)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("معاينة سريعة", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // 3. الملخص العام (General Summary - Non Bulky, Clear Indicators)
                item {
                    Text(
                        text = "📊 الملخص العام:",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SummaryMetricPill(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Default.FactCheck,
                                    iconColor = SuccessGreen,
                                    label = "الحضور",
                                    value = if (totalAttendanceDays > 0) "${attendanceRate.toInt()}%" else "لا توجد بيانات",
                                    subValue = if (totalAttendanceDays > 0) "$presentCount حاضر / $totalAttendanceDays يوم" else null
                                )
                                SummaryMetricPill(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Default.MenuBook,
                                    iconColor = NeonCyan,
                                    label = "التسميع",
                                    value = if (hasRecitationData) "${avgRecitationScore.toInt()}%" else "لا توجد بيانات",
                                    subValue = if (hasRecitationData) "$recitationSessionsCount جلسات" else null
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SummaryMetricPill(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Default.AutoStories,
                                    iconColor = Color(0xFF00E676),
                                    label = "الحفظ",
                                    value = if (memorizedAyahsCount > 0) "$memorizedAyahsCount آية" else if (hasRecitationData) "متقن" else "لا توجد بيانات",
                                    subValue = if (revisionAyahsCount > 0) "$revisionAyahsCount آية مراجعة" else null
                                )
                                SummaryMetricPill(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Default.Quiz,
                                    iconColor = NeonBlue,
                                    label = "الاختبارات",
                                    value = if (hasExamData) "${avgExamScore.toInt()}%" else "لا توجد بيانات",
                                    subValue = if (hasExamData) "${exams.size} اختبارات" else null
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SummaryMetricPill(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Default.Assignment,
                                    iconColor = NeonPurple,
                                    label = "الواجبات",
                                    value = if (assignments.isNotEmpty()) "${(if (avgAssignmentScore > 0) avgAssignmentScore else assignmentCompletionRate).toInt()}%" else "لا توجد بيانات",
                                    subValue = if (assignments.isNotEmpty()) "$submittedAssignmentsCount مسلّم" else null
                                )
                                SummaryMetricPill(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Default.Grade,
                                    iconColor = Color(0xFFFFB300),
                                    label = "المعدل العام",
                                    value = if (hasAnyData) "${compositeScore.toInt()}%" else "لا توجد بيانات",
                                    subValue = if (hasAnyData) evaluationLevel.title else null
                                )
                            }
                        }
                    }
                }

                // 4. التقييم العام (General Evaluation Card & Explanation)
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, evaluationLevel.color.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = evaluationLevel.color,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "التقييم الأكاديمي العام",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = evaluationLevel.color.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        "${evaluationLevel.title} (${compositeScore.toInt()}%)",
                                        color = evaluationLevel.color,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Text(
                                text = dynamicEvaluationExplanation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (strengthsList.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Text(
                                    "✨ أبرز نقاط القوة والتميز:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SuccessGreen
                                )
                                strengthsList.forEach { str ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(str, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }

                            if (followUpPointsList.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Text(
                                    "💡 نقاط تحتاج إلى متابعة ودعم:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = WarningAmber
                                )
                                followUpPointsList.forEach { pt ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Info, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(pt, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. مقارنة الفترات (Period Comparison - مقارنة الأداء)
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.TrendingUp, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "مقارنة الأداء (الفترة الحالية مقارنة بالسابقة)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                "مؤشرات التطور والتغير مقارنة بالفترة الزمنية المماثلة:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PeriodComparisonPill(
                                    modifier = Modifier.weight(1f),
                                    title = "الحضور",
                                    currentVal = attendanceRate,
                                    prevVal = prevAttendanceRate,
                                    isPercentage = true
                                )
                                PeriodComparisonPill(
                                    modifier = Modifier.weight(1f),
                                    title = "الاختبارات",
                                    currentVal = avgExamScore,
                                    prevVal = prevExamAvg,
                                    isPercentage = true
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PeriodComparisonPill(
                                    modifier = Modifier.weight(1f),
                                    title = "الواجبات",
                                    currentVal = if (avgAssignmentScore > 0) avgAssignmentScore else assignmentCompletionRate,
                                    prevVal = prevAssignAvg,
                                    isPercentage = true
                                )
                                PeriodComparisonPill(
                                    modifier = Modifier.weight(1f),
                                    title = "الحفظ والتسميع",
                                    currentVal = avgRecitationScore,
                                    prevVal = prevRecitationAvg,
                                    isPercentage = true
                                )
                            }
                        }
                    }
                }

                // 6. تقرير الحضور والمواظبة (Attendance Section)
                if (includeAttendance) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.FactCheck, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("تقرير الحضور والمواظبة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Text("${attendanceRate.toInt()}% نسبة الحضور", fontWeight = FontWeight.Bold, color = SuccessGreen, fontSize = 13.sp)
                                }

                                if (totalAttendanceDays == 0) {
                                    Text(
                                        "لا توجد بيانات حضور مسجلة خلال الفترة المحددة.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    // Attendance Stat Badges
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AttendanceMiniPill(modifier = Modifier.weight(1f), label = "إجمالي الأيام", count = totalAttendanceDays, color = MaterialTheme.colorScheme.primary)
                                        AttendanceMiniPill(modifier = Modifier.weight(1f), label = "حضور", count = presentCount, color = SuccessGreen)
                                        AttendanceMiniPill(modifier = Modifier.weight(1f), label = "غياب", count = absentCount, color = MaterialTheme.colorScheme.error)
                                        AttendanceMiniPill(modifier = Modifier.weight(1f), label = "بعذر", count = excusedCount, color = Color(0xFF29B6F6))
                                        AttendanceMiniPill(modifier = Modifier.weight(1f), label = "تأخير", count = lateCount, color = WarningAmber)
                                    }

                                    // Simple Attendance Breakdown Graphic Bar
                                    AttendanceDistributionBar(
                                        present = presentCount,
                                        absent = absentCount,
                                        excused = excusedCount,
                                        late = lateCount,
                                        total = totalAttendanceDays
                                    )

                                    // Attendance Record List
                                    Text("سجل الأيام المسجلة:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    attendance.take(5).forEach { rec ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            val dateText = if (rec.date.isNotBlank()) rec.date else SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(rec.createdAt))
                                            Text(dateText, style = MaterialTheme.typography.bodySmall)
                                            val (badgeText, badgeColor) = when (rec.status) {
                                                AttendanceStatus.PRESENT -> "حاضر" to SuccessGreen
                                                AttendanceStatus.ABSENT -> "غائب" to MaterialTheme.colorScheme.error
                                                AttendanceStatus.EXCUSED -> "بعذر" to Color(0xFF29B6F6)
                                                AttendanceStatus.LATE -> "متأخر" to WarningAmber
                                                else -> "غير محدد" to Color.Gray
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = badgeColor.copy(alpha = 0.15f)
                                            ) {
                                                Text(badgeText, color = badgeColor, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                            }
                                        }
                                    }
                                    if (attendance.size > 5) {
                                        Text("+ ${attendance.size - 5} سجلات إضافية في التقرير الكامل", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. تقرير الحفظ والتسميع (Memorization & Recitation Section)
                if (includeRecitation) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.AutoStories, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("تقرير الحفظ والتسميع", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Text(if (hasRecitationData) "${avgRecitationScore.toInt()}% متوسط الأداء" else "لا توجد بيانات", fontWeight = FontWeight.Bold, color = NeonCyan, fontSize = 13.sp)
                                }

                                if (!hasRecitationData) {
                                    Text(
                                        "لا توجد بيانات كافية خلال الفترة المحددة",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    // Recitation Metrics Row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AttendanceMiniPill(modifier = Modifier.weight(1f), label = "مقدار الحفظ", count = memorizedAyahsCount, color = SuccessGreen, suffix = "آية")
                                        AttendanceMiniPill(modifier = Modifier.weight(1f), label = "المراجعة", count = revisionAyahsCount, color = NeonCyan, suffix = "آية")
                                        AttendanceMiniPill(modifier = Modifier.weight(1f), label = "الجلسات", count = recitationSessionsCount, color = NeonBlue)
                                        AttendanceMiniPill(modifier = Modifier.weight(1f), label = "الأخطاء", count = totalQuranErrors, color = if (totalQuranErrors > 5) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }

                                    // Evolution Trend Graphic
                                    val weeklyScores = recitations.sortedBy { it.createdAt }.map { it.score.toFloat() }
                                    if (weeklyScores.size >= 2) {
                                        Text("مؤشر تطور الأداء خلال الجلسات:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        ScoreTrendLineChart(scores = weeklyScores, lineColor = NeonCyan)
                                    }

                                    // Recent Recitation Records
                                    Text("أحدث جلسات التسميع:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    recitations.take(4).forEach { rec ->
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column {
                                                    Text("سورة ${rec.effectiveSurahName} (الآيات ${rec.fromAyah}-${rec.toAyah})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                    Text("${rec.type.displayName} • ${rec.date.ifBlank { SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(rec.createdAt)) }}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text("${rec.score}%", fontWeight = FontWeight.Bold, color = if (rec.score >= 85) SuccessGreen else if (rec.score >= 65) NeonBlue else WarningAmber, fontSize = 14.sp)
                                                    Text("أخطاء: ${rec.totalErrors}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 8. تقرير الاختبارات (Exams Section)
                if (includeExams) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Quiz, contentDescription = null, tint = NeonBlue, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("تقرير الاختبارات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Text(if (hasExamData) "${avgExamScore.toInt()}% المتوسط" else "لا توجد بيانات", fontWeight = FontWeight.Bold, color = NeonBlue, fontSize = 13.sp)
                                }

                                if (!hasExamData) {
                                    Text(
                                        "لا توجد اختبارات مسجلة خلال الفترة المحددة.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    // Exam Stats Row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AttendanceMiniPill(modifier = Modifier.weight(1f), label = "الاختبارات", count = exams.size, color = NeonBlue)
                                        AttendanceMiniPill(modifier = Modifier.weight(1f), label = "المتوسط", count = avgExamScore.toInt(), color = SuccessGreen, suffix = "%")
                                        AttendanceMiniPill(modifier = Modifier.weight(1f), label = "أعلى درجة", count = maxExamScore.toInt(), color = Color(0xFFFFB300), suffix = "%")
                                        AttendanceMiniPill(modifier = Modifier.weight(1f), label = "آخر درجة", count = latestExamScore.toInt(), color = NeonCyan, suffix = "%")
                                    }

                                    // Score Trend Chart
                                    val examScores = exams.sortedBy { it.submittedAt }.map { it.score.toFloat() }
                                    if (examScores.size >= 2) {
                                        Text("مؤشر درجات الاختبارات:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        ScoreTrendLineChart(scores = examScores, lineColor = NeonBlue)
                                    }

                                    // Exam list (Click opens details)
                                    Text("سجل الاختبارات (انقر للاطلاع على التفاصيل):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    exams.forEach { examSub ->
                                        val exam = state.exams.find { it.id == examSub.examId }
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { selectedExamSubmissionForDetail = examSub },
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(exam?.title ?: "اختبار", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                    Text(
                                                        "تاريخ: ${SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(examSub.submittedAt))}",
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        "${examSub.score}%",
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (examSub.score >= 80) SuccessGreen else if (examSub.score >= 50) NeonBlue else MaterialTheme.colorScheme.error,
                                                        fontSize = 15.sp
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 9. تقرير الواجبات (Assignments Section)
                if (includeAssignments) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Assignment, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("تقرير الواجبات المدرسية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Text("${assignmentCompletionRate.toInt()}% نسبة الإنجاز", fontWeight = FontWeight.Bold, color = NeonPurple, fontSize = 13.sp)
                                }

                                if (assignments.isEmpty() && totalClassAssignmentsCount == 0) {
                                    Text(
                                        "لا توجد واجبات مسجلة خلال الفترة المحددة.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    // Assignment Stat Badges
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AttendanceMiniPill(modifier = Modifier.weight(1f), label = "إجمالي الواجبات", count = totalClassAssignmentsCount, color = NeonPurple)
                                        AttendanceMiniPill(modifier = Modifier.weight(1f), label = "المنجزة", count = submittedAssignmentsCount, color = SuccessGreen)
                                        AttendanceMiniPill(modifier = Modifier.weight(1f), label = "غير المنجزة", count = missingAssignmentsCount, color = if (missingAssignmentsCount > 0) MaterialTheme.colorScheme.error else SuccessGreen)
                                        AttendanceMiniPill(modifier = Modifier.weight(1f), label = "نسبة الإنجاز", count = assignmentCompletionRate.toInt(), color = NeonCyan, suffix = "%")
                                    }

                                    // Assignments List
                                    Text("سجل تسليم الواجبات (انقر للاطلاع على التفاصيل):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    assignments.take(5).forEach { assignSub ->
                                        val assignment = state.assignments.find { it.id == assignSub.assignmentId }
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { selectedAssignmentSubmissionForDetail = assignSub },
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(assignment?.title ?: "واجب", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                    Text(
                                                        "تاريخ التسليم: ${SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(assignSub.submittedAt))}${if (assignSub.isLate) " • متأخر" else ""}",
                                                        fontSize = 11.sp,
                                                        color = if (assignSub.isLate) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        if (assignSub.score != null) "${assignSub.score}%" else "مسلّم",
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (assignSub.score != null && assignSub.score!! >= 80) SuccessGreen else NeonPurple,
                                                        fontSize = 14.sp
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 10. ملاحظات وتوجيهات الأستاذ (Teacher Notes Section)
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.EditNote, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("ملاحظات وتوجيهات المعلم", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }

                            // Quick suggestion chips
                            val quickNotes = listOf(
                                "طالب متميز وملتزم بالحفظ والتسميع",
                                "يتميز بالانضباط والمواظبة العالية",
                                "يحتاج لمزيد من المراجعة والتركيز في الاختبارات",
                                "يُرجى متابعة تسليم الواجبات في مواعيدها"
                            )
                            Text("نماذج ملاحظات سريعة:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(quickNotes) { note ->
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { teacherNotesInput = note },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    ) {
                                        Text(note, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = teacherNotesInput,
                                onValueChange = { teacherNotesInput = it },
                                placeholder = { Text("اكتب ملاحظاتك وتوجيهاتك للطالب هنا...") },
                                modifier = Modifier.fillMaxWidth().height(100.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                )
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Button(
                                    onClick = {
                                        if (teacherNotesInput.isNotBlank()) {
                                            viewModel.saveTeacherNote(studentId, teacherNotesInput)
                                            Toast.makeText(context, "تم حفظ الملاحظة بنجاح", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "يرجى كتابة نص الملاحظة", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color.Black)
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("حفظ الملاحظة للطالب", fontWeight = FontWeight.Bold)
                                }
                            }

                            // Show saved notes history if any
                            if (studentSavedNotes.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Text("الملاحظات المحفوظة مسبقاً:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                studentSavedNotes.take(3).forEach { sNote ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text(sNote.effectiveText, style = MaterialTheme.typography.bodySmall)
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text("${sNote.date} ${sNote.time}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 11. Bottom Action Buttons Bar
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                ReportExportUtils.exportDetailedStudentPdf(
                                    context = context,
                                    student = student,
                                    className = className,
                                    performance = performance,
                                    period = state.selectedPeriod,
                                    teacherNotes = teacherNotesInput,
                                    includeAttendance = includeAttendance,
                                    includeRecitation = includeRecitation,
                                    includeExams = includeExams,
                                    includeAssignments = includeAssignments,
                                    attendanceRecords = attendance,
                                    recitations = recitations,
                                    exams = exams,
                                    examDetails = state.exams,
                                    assignments = assignments,
                                    assignmentDetails = state.assignments,
                                    action = Intent.ACTION_VIEW
                                )
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.White)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إنشاء PDF", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                ReportExportUtils.shareStudentReport(
                                    context = context,
                                    student = student,
                                    className = className,
                                    performance = performance,
                                    period = state.selectedPeriod,
                                    teacherNotes = teacherNotesInput
                                )
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("مشاركة التقرير", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// HELPER COMPOSABLES & PILLS
// =========================================================================

@Composable
fun SummaryMetricPill(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    iconColor: Color,
    label: String,
    value: String,
    subValue: String? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(iconColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                if (subValue != null) {
                    Text(subValue, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
fun PeriodComparisonPill(
    modifier: Modifier = Modifier,
    title: String,
    currentVal: Float,
    prevVal: Float,
    isPercentage: Boolean = false
) {
    val delta = currentVal - prevVal
    val isPositive = delta > 0.5f
    val isNegative = delta < -0.5f
    val deltaColor = if (isPositive) SuccessGreen else if (isNegative) MaterialTheme.colorScheme.error else Color.Gray
    val deltaArrow = if (isPositive) "↑ +" else if (isNegative) "↓ " else "— "

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isPercentage) "${currentVal.toInt()}%" else "${currentVal.toInt()}",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "$deltaArrow${delta.toInt()}${if (isPercentage) "%" else ""}",
                    color = deltaColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
fun AttendanceMiniPill(
    modifier: Modifier = Modifier,
    label: String,
    count: Int,
    color: Color,
    suffix: String = ""
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.12f)
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$count$suffix", fontWeight = FontWeight.Bold, color = color, fontSize = 13.sp)
        }
    }
}

@Composable
fun AttendanceDistributionBar(
    present: Int,
    absent: Int,
    excused: Int,
    late: Int,
    total: Int
) {
    if (total <= 0) return
    val presentWeight = (present.toFloat() / total).coerceIn(0f, 1f)
    val lateWeight = (late.toFloat() / total).coerceIn(0f, 1f)
    val excusedWeight = (excused.toFloat() / total).coerceIn(0f, 1f)
    val absentWeight = (absent.toFloat() / total).coerceIn(0f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
        ) {
            if (presentWeight > 0f) {
                Box(modifier = Modifier.weight(presentWeight).fillMaxHeight().background(SuccessGreen))
            }
            if (lateWeight > 0f) {
                Box(modifier = Modifier.weight(lateWeight).fillMaxHeight().background(WarningAmber))
            }
            if (excusedWeight > 0f) {
                Box(modifier = Modifier.weight(excusedWeight).fillMaxHeight().background(Color(0xFF29B6F6)))
            }
            if (absentWeight > 0f) {
                Box(modifier = Modifier.weight(absentWeight).fillMaxHeight().background(MaterialTheme.colorScheme.error))
            }
        }
    }
}

@Composable
fun ScoreTrendLineChart(
    scores: List<Float>,
    lineColor: Color
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(55.dp)
            .padding(vertical = 4.dp)
    ) {
        if (scores.isEmpty()) return@Canvas
        val spacing = size.width / (scores.size - 1).coerceAtLeast(1)
        val minScore = 0f
        val maxScore = 100f

        val points = scores.mapIndexed { index, score ->
            val x = index * spacing
            val y = size.height - ((score - minScore) / (maxScore - minScore) * size.height).coerceIn(0f, size.height)
            Offset(x, y)
        }

        val path = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                lineTo(points[i].x, points[i].y)
            }
        }

        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        points.forEach { pt ->
            drawCircle(
                color = lineColor,
                radius = 4.dp.toPx(),
                center = pt
            )
            drawCircle(
                color = Color.White,
                radius = 2.dp.toPx(),
                center = pt
            )
        }
    }
}

// =========================================================================
// FULL REPORT MODAL DIALOG
// =========================================================================

@Composable
fun FullReportModalDialog(
    student: Student,
    className: String,
    period: String,
    performance: StudentPerformance,
    attendance: List<AttendanceRecord>,
    recitations: List<QuranRecitationRecord>,
    exams: List<ExamSubmission>,
    assignments: List<Submission>,
    teacherNotes: String,
    evaluationExplanation: String,
    onDismiss: () -> Unit,
    onExportPdf: () -> Unit,
    onShare: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            modifier = Modifier.size(42.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_app_logo),
                                contentDescription = "شعار الأستاذ أمجد المحمدي",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                        Column {
                            Text("التقرير الأكاديمي الشامل", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${student.name} • $className • $period", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = performance.evaluationLevel.color.copy(alpha = 0.15f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("التقييم العام: ${performance.evaluationLevel.title} (${performance.compositeScore.toInt()}%)", fontWeight = FontWeight.Bold, color = performance.evaluationLevel.color)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(evaluationExplanation, fontSize = 12.sp)
                            }
                        }
                    }

                    item {
                        Text("تفصيل المحاور:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("• الحضور والمواظبة (10%): ${performance.attendanceRate.toInt()}% (حضور: ${performance.presentCount} | غياب: ${performance.absentCount} | تأخر: ${performance.lateCount})", fontSize = 12.sp)
                        Text("• درجات الاختبارات (40%): ${performance.avgExamScore.toInt()}% (${performance.totalExamsTaken} اختبارات)", fontSize = 12.sp)
                        Text("• درجات الواجبات (25%): ${performance.avgAssignmentScore.toInt()}% (${performance.totalAssignmentsSubmitted} واجبات مسلّمة)", fontSize = 12.sp)
                        Text("• القرآن والتسميع (25%): ${performance.quranRecitationAvgScore.toInt()}% (${performance.quranRecitationCount} جلسات | ${performance.quranMemorizedAyahsCount} آية)", fontSize = 12.sp)
                    }

                    if (teacherNotes.isNotBlank()) {
                        item {
                            Text("ملاحظات المعلم:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(teacherNotes, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onExportPdf,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PDF")
                    }
                    Button(
                        onClick = onShare,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color.Black)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("مشاركة")
                    }
                }
            }
        }
    }
}

// =========================================================================
// EXAM SUBMISSION DETAIL DIALOG
// =========================================================================

@Composable
fun ExamSubmissionDetailDialog(
    submission: ExamSubmission,
    exam: Exam?,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(exam?.title ?: "تفاصيل الاختبار", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }

                HorizontalDivider()

                Text("• المادة: ${exam?.subject ?: "عام"}", style = MaterialTheme.typography.bodyMedium)
                Text("• الدرجة المحصلة: ${submission.score} من ${exam?.totalScore ?: 100} (${submission.score}%)", fontWeight = FontWeight.Bold, color = if (submission.score >= 50) SuccessGreen else MaterialTheme.colorScheme.error)
                Text("• تاريخ الاختبار: ${SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date(submission.submittedAt))}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (submission.teacherFeedback.isNotBlank()) {
                    Text("• ملاحظات المعلم: ${submission.teacherFeedback}", style = MaterialTheme.typography.bodySmall)
                }

                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("إغلاق")
                }
            }
        }
    }
}

// =========================================================================
// ASSIGNMENT SUBMISSION DETAIL DIALOG
// =========================================================================

@Composable
fun AssignmentSubmissionDetailDialog(
    submission: Submission,
    assignment: Assignment?,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(assignment?.title ?: "تفاصيل الواجب", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }

                HorizontalDivider()

                Text("• المادة: ${assignment?.subject ?: "عام"}", style = MaterialTheme.typography.bodyMedium)
                Text("• الحالة: ${if (submission.isLate) "مسلّم متأخراً" else "مسلّم في الموعد"}", color = if (submission.isLate) WarningAmber else SuccessGreen, fontWeight = FontWeight.Bold)
                Text("• الدرجة: ${if (submission.score != null) "${submission.score} من ${assignment?.effectiveMaxScore ?: 100}" else "لم يتم التقييم بعد"}", fontWeight = FontWeight.Bold)
                Text("• تاريخ التسليم: ${SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date(submission.submittedAt))}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (submission.answer.isNotBlank()) {
                    Text("• نص الإجابة: ${submission.answer}", style = MaterialTheme.typography.bodySmall)
                }

                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("إغلاق")
                }
            }
        }
    }
}

// =========================================================================
// WEEKLY PARENT REPORT DIALOG
// =========================================================================

@Composable
fun WeeklyParentReportDialog(
    student: Student,
    className: String,
    weekPeriod: String,
    performance: StudentPerformance,
    attendance: List<AttendanceRecord>,
    recitations: List<QuranRecitationRecord>,
    exams: List<ExamSubmission>,
    examDetails: List<Exam>,
    assignments: List<Submission>,
    assignmentDetails: List<Assignment>,
    onDismiss: () -> Unit,
    onExportPdf: (teacherNotes: String) -> Unit,
    onShareWithParent: (teacherNotes: String) -> Unit,
    onShareTextMessage: (teacherNotes: String) -> Unit
) {
    var noteInput by remember {
        mutableStateOf(
            when (performance.evaluationLevel) {
                StudentEvaluationLevel.EXCELLENT -> "طالب متميز ومواظب على الحضور والتحصيل العلمي، نوصي بمواصلة تشجيعه ودعمه."
                StudentEvaluationLevel.VERY_GOOD -> "مستوى جيد جداً ومبشر، وبالمزيد من المراجعة والحرص سيصل لأعلى درجات التفوق."
                StudentEvaluationLevel.GOOD -> "أداء جيد ومستقر، ونوصي بمتابعة المذاكرة المنزلية أولاً بأول."
                StudentEvaluationLevel.ACCEPTABLE -> "أداء مقبول، ويحتاج الطالب إلى مزيد من المتابعة المنزلية لرفع الدرجات والالتزام بالواجبات."
                StudentEvaluationLevel.NEEDS_FOLLOW_UP -> "يحتاج الطالب إلى خطة متابعة مشتركة مع ولي الأمر لتعويض الفاقد وتحسين الحضور والدرجات."
            }
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header with Official Amjad Logo Crest
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            modifier = Modifier.size(42.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.6f))
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_app_logo),
                                contentDescription = "شعار الأستاذ أمجد المحمدي",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("تقرير الأداء الأسبوعي المعتمد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${student.name} • $className", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Evaluation Summary Badge
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = performance.evaluationLevel.color.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "التقييم الأسبوعي: ${performance.evaluationLevel.title}",
                                        fontWeight = FontWeight.Bold,
                                        color = performance.evaluationLevel.color
                                    )
                                    Text("المعدل الإجمالي: ${performance.compositeScore.toInt()}% • الفترة: $weekPeriod", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    "${performance.compositeScore.toInt()}%",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = performance.evaluationLevel.color
                                )
                            }
                        }
                    }

                    // Key Metrics Grid
                    item {
                        Text("📊 ملخص مؤشرات الأسبوع:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("الحضور والغياب", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${performance.attendanceRate.toInt()}%", fontWeight = FontWeight.Bold, color = SuccessGreen, fontSize = 16.sp)
                                    Text("حضور: ${performance.presentCount} | غياب: ${performance.absentCount}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("متوسط الاختبارات", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${performance.avgExamScore.toInt()}%", fontWeight = FontWeight.Bold, color = NeonCyan, fontSize = 16.sp)
                                    Text("${performance.totalExamsTaken} اختبارات مسجلة", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("الواجبات المسلّمة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${performance.avgAssignmentScore.toInt()}%", fontWeight = FontWeight.Bold, color = NeonBlue, fontSize = 16.sp)
                                    Text("${performance.totalAssignmentsSubmitted} منجزة", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("القرآن والتسميع", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${performance.quranRecitationAvgScore.toInt()}%", fontWeight = FontWeight.Bold, color = NeonPurple, fontSize = 16.sp)
                                    Text("${performance.quranMemorizedAyahsCount} آية محفوظة", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    // Teacher Message & Guidance to Parent
                    item {
                        Text("💬 رسالة وتوجيه المعلم لولي الأمر:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = noteInput,
                            onValueChange = { noteInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("أدخل ملاحظتك وتوجيهك لولي الأمر...") },
                            minLines = 3,
                            maxLines = 5,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    // Quick Note Presets
                    item {
                        Text("عبارات توجيه سريعة:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AssistChip(
                                onClick = { noteInput = "طالب متميز ومجتهد، نثمن حرصه العالي على الحضور والتفوق ونتمنى له دوام النجاح." },
                                label = { Text("👏 تميز وتفوق", fontSize = 11.sp) }
                            )
                            AssistChip(
                                onClick = { noteInput = "نوصي بمتابعة المذاكرة اليومية وتخصيص وقت إضافي لمراجعة الواجبات لرفع الدرجات." },
                                label = { Text("📈 حث ومتابعة", fontSize = 11.sp) }
                            )
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                // Actions
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onDismiss()
                            onShareWithParent(noteInput)
                        },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("مشاركة ملف PDF مع ولي الأمر 📲", fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onExportPdf(noteInput)
                            },
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp), tint = SuccessGreen)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تصدير ومعاينة PDF", fontSize = 12.sp)
                        }

                        FilledTonalButton(
                            onClick = {
                                onDismiss()
                                onShareTextMessage(noteInput)
                            },
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = NeonCyan.copy(alpha = 0.2f), contentColor = NeonCyan)
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("مشاركة نص واتساب", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
