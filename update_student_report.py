import re

with open("app/src/main/java/com/example/presentation/reports/StudentReportScreen.kt", "r") as f:
    content = f.read()

new_imports = """
import android.content.Intent
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.window.Dialog
"""
content = content.replace("import java.util.Locale", "import java.util.Locale" + new_imports)


# Replace the main function up to "var selectedDetailTab by remember"
pattern = r"    val stats by viewModel\.dashboardStats\.collectAsState\(\).*?var selectedDetailTab by remember \{ mutableIntStateOf\(0\) \}"

new_code = """    val stats by viewModel.dashboardStats.collectAsState()
    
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

    // Fallback performance computation if not in stats (since stats might be for a different period or all-time)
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
"""
content = re.sub(pattern, new_code, content, flags=re.DOTALL)

with open("app/src/main/java/com/example/presentation/reports/StudentReportScreen.kt", "w") as f:
    f.write(content)

