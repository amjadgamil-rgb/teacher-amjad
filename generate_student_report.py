import re

content = """package com.example.presentation.reports

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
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
    val cls = state.classes.find { it.id == student?.classRoom || it.id == student?.classId }
    val className = cls?.name ?: "غير محدد"
    val studentPerf = stats?.allStudentPerformances?.find { it.student.id == studentId }

    var includeAttendance by remember { mutableStateOf(true) }
    var includeRecitation by remember { mutableStateOf(true) }
    var includeExams by remember { mutableStateOf(true) }
    var includeAssignments by remember { mutableStateOf(true) }
    var teacherNotes by remember { mutableStateOf("") }
    
    var showFilterDialog by remember { mutableStateOf(false) }

    val (periodStartTime, periodEndTime, periodDuration) = when (state.selectedPeriod) {
        "اليوم" -> Triple(System.currentTimeMillis() - 86400000L, System.currentTimeMillis(), 1)
        "هذا الأسبوع", "آخر 7 أيام" -> Triple(System.currentTimeMillis() - 7 * 86400000L, System.currentTimeMillis(), 7)
        "هذا الشهر", "آخر 30 يومًا" -> Triple(System.currentTimeMillis() - 30 * 86400000L, System.currentTimeMillis(), 30)
        "هذا العام" -> Triple(System.currentTimeMillis() - 365 * 86400000L, System.currentTimeMillis(), 365)
        "فترة مخصصة", "مخصص" -> Triple(state.customStartDate ?: 0L, state.customEndDate ?: System.currentTimeMillis(), ((state.customEndDate ?: System.currentTimeMillis()) - (state.customStartDate ?: 0L)) / 86400000L)
        else -> Triple(0L, System.currentTimeMillis(), 365)
    }

    // Student Submissions & Logs (Filtered by period)
    val exams = state.allExamSubmissions.filter { it.studentId == studentId && it.submittedAt in periodStartTime..periodEndTime }.sortedByDescending { it.submittedAt }
    val assignments = state.allAssignmentSubmissions.filter { it.studentId == studentId && it.submittedAt in periodStartTime..periodEndTime }.sortedByDescending { it.submittedAt }
    val attendance = state.allAttendanceRecords.filter { it.studentId == studentId && it.createdAt in periodStartTime..periodEndTime }.sortedByDescending { it.createdAt }
    val recitations = state.allQuranRecitations.filter { it.studentId == studentId && it.createdAt in periodStartTime..periodEndTime }.sortedByDescending { it.createdAt }
    val plans = state.allQuranPlans.filter { it.studentId == studentId && it.createdAt in periodStartTime..periodEndTime }.sortedByDescending { it.createdAt }

    val avgExamScore = if (exams.isNotEmpty()) exams.map { it.score }.average().toFloat() else 0f
    val gradedAssignments = assignments.filter { it.score != null }
    val avgAssignmentScore = if (gradedAssignments.isNotEmpty()) gradedAssignments.mapNotNull { it.score }.average().toFloat() else 0f
    val presentCount = attendance.count { it.status == AttendanceStatus.PRESENT }
    val lateCount = attendance.count { it.status == AttendanceStatus.LATE }
    val absentCount = attendance.count { it.status == AttendanceStatus.ABSENT }
    val excusedCount = attendance.count { it.status == AttendanceStatus.EXCUSED }
    val attendanceRate = if (attendance.isNotEmpty()) ((presentCount + lateCount).toFloat() / attendance.size) * 100f else 100f
    val totalClassAssignments = state.assignments.count {
        student != null && (it.classId == student.classRoom || it.classId == student.classId || it.classId.isEmpty())
    }.coerceAtLeast(1)
    val assignmentRate = if (totalClassAssignments > 0) ((assignments.size.toFloat() / totalClassAssignments) * 100f).coerceIn(0f, 100f) else 100f
    val quranAvgScore = if (recitations.isNotEmpty()) recitations.map { it.score }.average().toFloat() else 0f
    val memorizedAyahs = recitations.sumOf { it.ayahsCount }
    val completedPlans = plans.count { it.status == MemorizationPlanStatus.COMPLETED }
    val quranProgress = if (plans.isNotEmpty()) ((completedPlans.toFloat() / plans.size) * 100f).coerceIn(0f, 100f) else if (memorizedAyahs > 0) 100f else 0f

    val performance = StudentPerformance(
        student = student ?: Student(id = studentId, name = "طالب"),
        className = className,
        avgGradeScore = (avgExamScore * 0.4f) + (avgAssignmentScore * 0.3f) + (attendanceRate * 0.3f),
        avgExamScore = avgExamScore,
        avgAssignmentScore = avgAssignmentScore,
        attendanceRate = attendanceRate,
        assignmentRate = assignmentRate,
        examPassRate = if (exams.isNotEmpty()) (exams.count { it.score >= 50 }.toFloat() / exams.size) * 100f else 100f,
        totalExamsTaken = exams.size,
        totalAssignmentsSubmitted = assignments.size,
        presentCount = presentCount,
        absentCount = absentCount,
        lateCount = lateCount,
        excusedCount = excusedCount,
        quranRecitationAvgScore = quranAvgScore,
        quranRecitationCount = recitations.size,
        quranTotalErrors = recitations.sumOf { it.mistakesCount },
        quranMemorizedAyahsCount = memorizedAyahs,
        quranPlansCompletedCount = completedPlans,
        quranProgressRate = quranProgress,
        compositeScore = (avgExamScore * 0.4f) + (avgAssignmentScore * 0.25f) + (quranAvgScore * 0.25f) + (attendanceRate * 0.1f),
        evaluationLevel = when {
            avgExamScore >= 90f -> StudentEvaluationLevel.EXCELLENT
            avgExamScore >= 80f -> StudentEvaluationLevel.VERY_GOOD
            avgExamScore >= 70f -> StudentEvaluationLevel.GOOD
            avgExamScore >= 60f -> StudentEvaluationLevel.ACCEPTABLE
            else -> StudentEvaluationLevel.NEEDS_FOLLOW_UP
        }
    )

    if (showFilterDialog) {
        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            title = { Text("خيارات التقرير", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("اختر الأقسام التي تريد تضمينها في التقرير:", fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includeAttendance, onCheckedChange = { includeAttendance = it })
                        Text("سجل الحضور والمواظبة")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includeRecitation, onCheckedChange = { includeRecitation = it })
                        Text("سجل التسميع والقرآن")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includeExams, onCheckedChange = { includeExams = it })
                        Text("سجل الاختبارات")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includeAssignments, onCheckedChange = { includeAssignments = it })
                        Text("سجل الواجبات")
                    }
                    OutlinedTextField(
                        value = teacherNotes,
                        onValueChange = { teacherNotes = it },
                        label = { Text("ملاحظات الأستاذ (اختياري)") },
                        modifier = Modifier.fillMaxWidth().height(100.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showFilterDialog = false }) {
                    Text("تم")
                }
            }
        )
    }

    var selectedDetailTab by remember { mutableIntStateOf(0) }
    val detailTabs = listOf(
        "الملخص والتحليل",
        "الاختبارات (${exams.size})",
        "الواجبات (${assignments.size})",
        "القرآن والتسميع (${recitations.size})",
        "سجل الحضور (${attendance.size})"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("تقرير الطالب التفصيلي", fontWeight = FontWeight.Bold)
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
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع")
                    }
                },
                actions = {
                    if (student != null) {
                        IconButton(onClick = { showFilterDialog = true }) {
                            Icon(Icons.Default.FilterList, contentDescription = "تصفية الأقسام", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = {
                                ReportExportUtils.exportDetailedStudentPdf(
                                    context = context,
                                    student = student,
                                    className = className,
                                    performance = performance,
                                    period = state.selectedPeriod,
                                    teacherNotes = teacherNotes,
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
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "مشاركة التقرير", tint = NeonCyan)
                        }
                        IconButton(
                            onClick = {
                                ReportExportUtils.exportDetailedStudentPdf(
                                    context = context,
                                    student = student,
                                    className = className,
                                    performance = performance,
                                    period = state.selectedPeriod,
                                    teacherNotes = teacherNotes,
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
                            Icon(Icons.Default.PictureAsPdf, contentDescription = "تصدير PDF", tint = SuccessGreen)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (student == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("جاري تحميل بيانات الطالب أو الطالب غير موجود...")
                }
                return@Column
            }
            
            // Tab row for UI viewing
            ScrollableTabRow(
                selectedTabIndex = selectedDetailTab,
                edgePadding = 8.dp,
                containerColor = MaterialTheme.colorScheme.surface,
                divider = {}
            ) {
                detailTabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedDetailTab == index,
                        onClick = { selectedDetailTab = index },
                        text = { Text(title, fontWeight = if (selectedDetailTab == index) FontWeight.Bold else FontWeight.Normal) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                when(selectedDetailTab) {
                    0 -> {
                        item {
                            PremiumCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("نظرة عامة على الأداء - ${state.selectedPeriod}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("التقييم العام: ${performance.evaluationLevel.title}", color = NeonCyan)
                                    Text("معدل الاختبارات: ${performance.avgExamScore.toInt()}%")
                                    Text("معدل الواجبات: ${performance.avgAssignmentScore.toInt()}%")
                                    Text("معدل التسميع: ${performance.quranRecitationAvgScore.toInt()}%")
                                    Text("معدل الحضور: ${performance.attendanceRate.toInt()}%")
                                }
                            }
                        }
                    }
                    1 -> {
                        if (exams.isEmpty()) {
                            item { Text("لا توجد سجلات", modifier = Modifier.padding(16.dp)) }
                        } else {
                            items(exams) { sub ->
                                val exam = state.exams.find { it.id == sub.examId }
                                PremiumCard(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(exam?.title ?: "اختبار", fontWeight = FontWeight.Bold)
                                        Text("الدرجة: ${sub.score}")
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        if (assignments.isEmpty()) {
                            item { Text("لا توجد سجلات", modifier = Modifier.padding(16.dp)) }
                        } else {
                            items(assignments) { sub ->
                                val assign = state.assignments.find { it.id == sub.assignmentId }
                                PremiumCard(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(assign?.title ?: "واجب", fontWeight = FontWeight.Bold)
                                        Text("الدرجة: ${sub.score ?: "غير مقيّم"}")
                                    }
                                }
                            }
                        }
                    }
                    3 -> {
                        if (recitations.isEmpty()) {
                            item { Text("لا توجد سجلات", modifier = Modifier.padding(16.dp)) }
                        } else {
                            items(recitations) { rec ->
                                PremiumCard(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text("سورة ${rec.surahName}", fontWeight = FontWeight.Bold)
                                        Text("الدرجة: ${rec.score}")
                                        Text("الأخطاء: ${rec.mistakesCount}")
                                    }
                                }
                            }
                        }
                    }
                    4 -> {
                        if (attendance.isEmpty()) {
                            item { Text("لا توجد سجلات", modifier = Modifier.padding(16.dp)) }
                        } else {
                            items(attendance) { att ->
                                PremiumCard(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text("تاريخ: ${SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(att.createdAt))}", fontWeight = FontWeight.Bold)
                                        Text("الحالة: ${att.status.name}")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
"""

with open("app/src/main/java/com/example/presentation/reports/StudentReportScreen.kt", "w") as f:
    f.write(content)

