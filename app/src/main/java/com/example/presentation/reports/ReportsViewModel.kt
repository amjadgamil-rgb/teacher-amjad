package com.example.presentation.reports

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.text.SimpleDateFormat

enum class StudentEvaluationLevel(
    val title: String,
    val color: Color,
    val description: String
) {
    EXCELLENT("ممتاز", SuccessGreen, "أداء استثنائي متكامل ومواظبة ممتازة"),
    VERY_GOOD("جيد جداً", NeonCyan, "تحصيل متميز وانضباط مستمر"),
    GOOD("جيد", NeonBlue, "أداء جيد ومستقر"),
    ACCEPTABLE("مقبول", WarningAmber, "مستوى مقبول يحتاج إلى بذل مزيد من الجهد"),
    NEEDS_FOLLOW_UP("يحتاج إلى متابعة", Color(0xFFFF5252), "تراجع في بعض المؤشرات يستدعي المتابعة والدعم الأكاديمي")
}

enum class TrendDirection {
    UP, DOWN, STABLE
}

data class PeriodComparisonMetric(
    val title: String,
    val currentValue: Float,
    val previousValue: Float,
    val delta: Float,
    val trend: TrendDirection
)

data class PeriodComparisonStats(
    val gradeComparison: PeriodComparisonMetric,
    val attendanceComparison: PeriodComparisonMetric,
    val assignmentComparison: PeriodComparisonMetric,
    val recitationComparison: PeriodComparisonMetric,
    val memorizationComparison: PeriodComparisonMetric
)

enum class ReportSortOption(val title: String) {
    NAME("الاسم أبجدياً"),
    OVERALL_SCORE_DESC("المتوسط العام (الأعلى)"),
    OVERALL_SCORE_ASC("المتوسط العام (الأقل)"),
    MEMORIZATION_COUNT_DESC("عدد عمليات الحفظ (جلسات)"),
    REVISION_COUNT_DESC("عدد عمليات المراجعة (جلسات)"),
    EXAM_SCORE_DESC("درجات الاختبارات (الأعلى)"),
    ASSIGNMENT_SCORE_DESC("درجات الواجبات (الأعلى)"),
    RECITATION_SCORE_DESC("درجات التسميع (الأعلى)"),
    ATTENDANCE_DESC("نسبة الحضور (الأعلى)"),
    NEEDS_FOLLOW_UP("يحتاجون إلى متابعة أولاً")
}

data class ReportsState(
    val isLoading: Boolean = true,
    val isError: Boolean = false,
    val errorMessage: String? = null,
    val students: List<Student> = emptyList(),
    val classes: List<ClassRoom> = emptyList(),
    val exams: List<Exam> = emptyList(),
    val assignments: List<Assignment> = emptyList(),
    val allExamSubmissions: List<ExamSubmission> = emptyList(),
    val allAssignmentSubmissions: List<Submission> = emptyList(),
    val allAttendanceRecords: List<AttendanceRecord> = emptyList(),
    val allQuranRecitations: List<QuranRecitationRecord> = emptyList(),
    val allQuranPlans: List<QuranMemorizationPlan> = emptyList(),
    
    // Filters
    val selectedClassId: String? = null,
    val selectedStudentId: String? = null,
    val selectedSubject: String? = null,
    val selectedLevel: StudentEvaluationLevel? = null,
    val selectedPeriod: String = "هذا الشهر", // "اليوم", "هذا الأسبوع", "هذا الشهر", "هذا الفصل الدراسي", "فترة مخصصة", "كل الفترة"
    val customStartDate: Long? = null,
    val customEndDate: Long? = null,
    val searchQuery: String = "",
    val sortOption: ReportSortOption = ReportSortOption.OVERALL_SCORE_DESC
) {
    val availableSubjects: List<String>
        get() {
            val fromExams = exams.map { it.subject }.filter { it.isNotBlank() }
            val fromAssignments = assignments.map { it.subject }.filter { it.isNotBlank() }
            return (fromExams + fromAssignments).distinct().sorted()
        }
}

data class StudentPerformance(
    val student: Student,
    val className: String = "",
    val avgGradeScore: Float = 0f,
    val avgExamScore: Float = 0f,
    val avgAssignmentScore: Float = 0f,
    val attendanceRate: Float = 0f,
    val assignmentRate: Float = 0f,
    val examPassRate: Float = 0f,
    val totalExamsTaken: Int = 0,
    val totalAssignmentsSubmitted: Int = 0,
    val presentCount: Int = 0,
    val absentCount: Int = 0,
    val lateCount: Int = 0,
    val excusedCount: Int = 0,
    val quranRecitationAvgScore: Float = 0f,
    val quranRecitationCount: Int = 0,
    val quranTotalErrors: Int = 0,
    val quranMemorizedAyahsCount: Int = 0,
    val quranPlansCompletedCount: Int = 0,
    val quranProgressRate: Float = 0f,
    val compositeScore: Float = 0f,
    val evaluationLevel: StudentEvaluationLevel = StudentEvaluationLevel.GOOD,
    val strengths: List<String> = emptyList(),
    val weaknesses: List<String> = emptyList(),
    val followUpReasons: List<String> = emptyList(),
    val isNeedsSupport: Boolean = false,
    val selfComparisonDelta: Float? = null,
    val selfComparisonText: String = "",
    val weeklyEvolutionTrend: List<Pair<String, Float>> = emptyList()
)

data class ClassPerformance(
    val classRoom: ClassRoom,
    val studentCount: Int,
    val avgScore: Float,
    val attendanceRate: Float,
    val assignmentRate: Float,
    val examPassRate: Float,
    val quranAvgScore: Float = 0f
)

data class DashboardStats(
    val totalStudents: Int,
    val totalClasses: Int,
    val overallAverage: Float,
    val attendanceRate: Float,
    val absenceRate: Float,
    val lateRate: Float,
    val excusedRate: Float,
    val assignmentCompletionRate: Float,
    val examSuccessRate: Float,
    
    // Quran & Recitation Metrics
    val quranRecitationAvgScore: Float,
    val quranRecitationsCount: Int,
    val totalMemorizedAyahs: Int,
    val quranProgressRate: Float,
    val quranCompletedPlansCount: Int,
    val quranActivePlansCount: Int,
    
    // Exams breakdown
    val examCount: Int,
    val examAvgScore: Float,
    val examMaxScore: Float,
    val examMinScore: Float,
    val examPassRate: Float,
    val examAttendedCount: Int,
    val examNotAttendedCount: Int,
    
    // Assignments breakdown
    val assignmentCount: Int,
    val assignmentTotalSubmissions: Int,
    val assignmentSubmittedCount: Int,
    val assignmentNotSubmittedCount: Int,
    val assignmentLateCount: Int,
    val assignmentAvgScore: Float,
    
    // Attendance breakdown
    val totalAttendanceDays: Int,
    val presentCount: Int,
    val absentCount: Int,
    val lateCount: Int,
    val excusedCount: Int,
    val highAbsenceStudents: List<Pair<Student, Int>>,
    
    // Comparison Stats
    val comparisonStats: PeriodComparisonStats,
    
    // Student list & Insights
    val allStudentPerformances: List<StudentPerformance>,
    val topStudents: List<StudentPerformance>,
    val needsSupport: List<Pair<StudentPerformance, List<String>>>,
    val classPerformances: List<ClassPerformance> = emptyList(),
    
    // Historical trends for Canvas Chart
    val historicalExamTrend: List<Float> = emptyList(),
    val historicalAttendanceTrend: List<Float> = emptyList()
)

class ReportsViewModel(private val repository: AppRepository) : ViewModel() {

    private val _state = MutableStateFlow(ReportsState())
    val state = _state.asStateFlow()

    val savedReports: StateFlow<List<SavedReport>> = repository.getSavedReports()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        loadData()
    }

    fun loadData() {
        _state.value = _state.value.copy(isLoading = true, isError = false)
        viewModelScope.launch {
            try {
                val flow1 = combine(
                    repository.getStudents(),
                    repository.getClassRooms(),
                    repository.getExams()
                ) { students, classes, exams -> Triple(students, classes, exams) }

                val flow2 = combine(
                    repository.getAssignments(),
                    repository.getAllExamSubmissions(),
                    repository.getAllSubmissions(),
                    repository.getAllAttendanceRecords()
                ) { a, b, c, d -> listOf(a, b, c, d) }

                val flow3 = combine(
                    repository.getQuranRecitations(),
                    repository.getQuranMemorizationPlans()
                ) { recitations, plans -> Pair(recitations, plans) }

                combine(flow1, flow2, flow3) { (students, classes, exams), list, (recitations, plans) ->
                    @Suppress("UNCHECKED_CAST")
                    val assignments = list[0] as List<Assignment>
                    @Suppress("UNCHECKED_CAST")
                    val examSubmissions = list[1] as List<ExamSubmission>
                    @Suppress("UNCHECKED_CAST")
                    val assignmentsSubmissions = list[2] as List<Submission>
                    @Suppress("UNCHECKED_CAST")
                    val attendanceRecords = list[3] as List<AttendanceRecord>

                    val currentTeacherId = FirebaseAuth.getInstance().currentUser?.uid

                    // Filter teacher specific data if teacherId is present
                    val filteredExams = if (currentTeacherId != null) {
                        exams.filter { it.teacherId.isEmpty() || it.teacherId == currentTeacherId }
                    } else exams

                    val filteredAssignments = if (currentTeacherId != null) {
                        assignments.filter { it.teacherId.isEmpty() || it.teacherId == currentTeacherId }
                    } else assignments

                    val filteredRecitations = if (currentTeacherId != null) {
                        recitations.filter { it.teacherId.isEmpty() || it.teacherId == currentTeacherId }
                    } else recitations

                    val filteredPlans = if (currentTeacherId != null) {
                        plans.filter { it.teacherId.isEmpty() || it.teacherId == currentTeacherId }
                    } else plans

                    val currentSection = com.example.domain.section.EducationalSectionManager.currentSection.value
                    val cleanedStudents = students.filter { 
                        it.name != "توفيق" && it.name != "علي" && 
                        !it.name.contains("توفيق") && !it.name.contains("علي") 
                    }
                    val sectionStudents = when (currentSection) {
                        com.example.domain.section.EducationalSection.QURAN -> {
                            val filtered = cleanedStudents.filter { it.isQuranStudent }
                            if (filtered.isNotEmpty()) filtered else com.example.data.source.StudentDataManager.quranStudents
                        }
                        com.example.domain.section.EducationalSection.SCHOOL -> {
                            val filtered = cleanedStudents.filter { it.isSchoolStudent }
                            if (filtered.isNotEmpty()) filtered else com.example.data.source.StudentDataManager.schoolStudents
                        }
                    }

                    val augustAttendance = com.example.data.source.August2026DataManager.toAttendanceRecords(currentTeacherId ?: "")
                    val combinedAttendance = (attendanceRecords + augustAttendance).distinctBy { 
                        if (it.id.isNotBlank()) it.id else "${it.studentId}_${it.date}" 
                    }

                    val augustRecitations = com.example.data.source.August2026DataManager.toQuranRecitationRecords(currentTeacherId ?: "")
                    val combinedRecitations = (filteredRecitations + augustRecitations).distinctBy {
                        if (it.id.isNotBlank()) it.id else "${it.studentId}_${it.date}_${it.surahName}"
                    }

                    ReportsState(
                        isLoading = false,
                        isError = false,
                        students = sectionStudents,
                        classes = classes,
                        exams = filteredExams,
                        assignments = filteredAssignments,
                        allExamSubmissions = examSubmissions,
                        allAssignmentSubmissions = assignmentsSubmissions,
                        allAttendanceRecords = combinedAttendance,
                        allQuranRecitations = combinedRecitations,
                        allQuranPlans = filteredPlans,
                        selectedClassId = _state.value.selectedClassId,
                        selectedStudentId = _state.value.selectedStudentId,
                        selectedSubject = _state.value.selectedSubject,
                        selectedLevel = _state.value.selectedLevel,
                        selectedPeriod = _state.value.selectedPeriod,
                        customStartDate = _state.value.customStartDate,
                        customEndDate = _state.value.customEndDate,
                        searchQuery = _state.value.searchQuery,
                        sortOption = _state.value.sortOption
                    )
                }.catch { e ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        isError = true,
                        errorMessage = e.localizedMessage ?: "حدث خطأ أثناء تحميل البيانات"
                    )
                }.collect { newState ->
                    _state.value = newState
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    isError = true,
                    errorMessage = e.localizedMessage ?: "حدث خطأ أثناء تحميل البيانات"
                )
            }
        }
    }

    fun updateClassFilter(classId: String?) {
        _state.value = _state.value.copy(selectedClassId = classId, selectedStudentId = null)
    }

    fun updateStudentFilter(studentId: String?) {
        _state.value = _state.value.copy(selectedStudentId = studentId)
    }

    fun updateSubjectFilter(subject: String?) {
        _state.value = _state.value.copy(selectedSubject = subject)
    }

    fun updateLevelFilter(level: StudentEvaluationLevel?) {
        _state.value = _state.value.copy(selectedLevel = level)
    }

    fun updatePeriodFilter(period: String) {
        _state.value = _state.value.copy(selectedPeriod = period)
    }

    fun setCustomDateRange(start: Long?, end: Long?) {
        _state.value = _state.value.copy(
            selectedPeriod = "فترة مخصصة",
            customStartDate = start,
            customEndDate = end
        )
    }

    fun updateSearchQuery(query: String) {
        _state.value = _state.value.copy(searchQuery = query)
    }

    fun updateSortOption(option: ReportSortOption) {
        _state.value = _state.value.copy(sortOption = option)
    }

    fun clearFilters() {
        _state.value = _state.value.copy(
            selectedClassId = null,
            selectedStudentId = null,
            selectedSubject = null,
            selectedLevel = null,
            selectedPeriod = "هذا الشهر",
            customStartDate = null,
            customEndDate = null,
            searchQuery = "",
            sortOption = ReportSortOption.OVERALL_SCORE_DESC
        )
    }

    fun saveReportLog(
        title: String,
        type: ReportType,
        targetId: String,
        targetName: String,
        summaryText: String,
        overallScore: Float,
        notes: String = ""
    ) {
        viewModelScope.launch {
            val currentTeacherId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
            val report = SavedReport(
                teacherId = currentTeacherId,
                title = title,
                type = type,
                targetId = targetId,
                targetName = targetName,
                period = _state.value.selectedPeriod,
                summaryText = summaryText,
                overallScore = overallScore,
                notes = notes,
                createdAt = System.currentTimeMillis()
            )
            repository.saveReport(report)
        }
    }

    fun deleteSavedReport(id: String) {
        viewModelScope.launch {
            repository.deleteSavedReport(id)
        }
    }

    fun saveTeacherNote(studentId: String, noteText: String) {
        if (noteText.isBlank()) return
        viewModelScope.launch {
            val currentTeacherId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
            val note = StudentNote(
                studentId = studentId,
                teacherId = currentTeacherId,
                teacherName = "الأستاذ أمجد",
                text = noteText.trim(),
                content = noteText.trim(),
                date = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date()),
                time = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date()),
                createdAt = System.currentTimeMillis()
            )
            repository.addStudentNote(note)
        }
    }

    fun getStudentNotes(studentId: String): Flow<List<StudentNote>> {
        return repository.getStudentNotes(studentId)
    }

    val dashboardStats: StateFlow<DashboardStats?> = _state.map { state ->
        if (state.isLoading) return@map null

        // 1. Filter Students
        var filteredStudents = state.students
        if (state.selectedClassId != null) {
            filteredStudents = filteredStudents.filter {
                it.classRoom == state.selectedClassId || it.classId == state.selectedClassId
            }
        }
        if (state.selectedStudentId != null) {
            filteredStudents = filteredStudents.filter { it.id == state.selectedStudentId }
        }
        if (state.searchQuery.isNotBlank()) {
            val q = state.searchQuery.trim().lowercase()
            filteredStudents = filteredStudents.filter {
                it.name.lowercase().contains(q) ||
                it.phone.contains(q) ||
                it.studentNumber.contains(q) ||
                it.id.lowercase().contains(q)
            }
        }
        val studentIds = filteredStudents.map { it.id }.toSet()

        // 2. Filter Time Period accurately using Calendar
        val now = System.currentTimeMillis()
        val dayInMillis = 86400000L

        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val startOfToday = cal.timeInMillis

        val calWeek = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
        }
        val startOfWeek = calWeek.timeInMillis

        val calMonth = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val startOfMonth = calMonth.timeInMillis

        val startOfSemester = now - (120L * dayInMillis)

        val calAugStart = Calendar.getInstance().apply {
            set(2026, Calendar.AUGUST, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val calAugEnd = Calendar.getInstance().apply {
            set(2026, Calendar.AUGUST, 31, 23, 59, 59)
            set(Calendar.MILLISECOND, 999)
        }

        val (periodStartTime, periodEndTime, periodDuration) = when (state.selectedPeriod) {
            "اليوم" -> Triple(startOfToday, startOfToday + dayInMillis - 1L, dayInMillis)
            "هذا الأسبوع" -> Triple(startOfWeek, now, (now - startOfWeek).coerceAtLeast(dayInMillis))
            "هذا الشهر" -> Triple(startOfMonth, now, (now - startOfMonth).coerceAtLeast(dayInMillis))
            "أغسطس 2026" -> Triple(calAugStart.timeInMillis, calAugEnd.timeInMillis, 31L * dayInMillis)
            "الفصل الدراسي", "هذا الفصل الدراسي" -> Triple(startOfSemester, now, 120L * dayInMillis)
            "فترة مخصصة", "شهر مخصص", "مخصص" -> {
                val start = state.customStartDate ?: startOfMonth
                val end = state.customEndDate ?: now
                Triple(start, end, (end - start).coerceAtLeast(dayInMillis))
            }
            else -> Triple(0L, now, 30L * dayInMillis) // كل الفترة
        }

        val previousPeriodStartTime = if (periodStartTime > 0L) (periodStartTime - periodDuration).coerceAtLeast(0L) else 0L
        val previousPeriodEndTime = periodStartTime

        val isAugustPeriod = state.selectedPeriod == "أغسطس 2026"

        fun isTimestampInPeriod(ts: Long): Boolean {
            if (ts == 0L) return true
            return if (periodStartTime == 0L) true else ts in periodStartTime..periodEndTime
        }

        fun isRecordInPeriod(dateStr: String, ts: Long): Boolean {
            if (isAugustPeriod && dateStr.startsWith("2026-08")) return true
            if (ts > 0L && ts in periodStartTime..periodEndTime) return true
            if (dateStr.isNotBlank()) {
                try {
                    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
                    val parsed = sdf.parse(dateStr)?.time ?: 0L
                    if (parsed in periodStartTime..periodEndTime) return true
                } catch (_: Exception) {}
            }
            return if (periodStartTime == 0L) true else false
        }

        // 3. Filter Exams and Assignments by Subject & Period & Class
        var exams = state.exams.filter { isTimestampInPeriod(it.createdAt) }
        var assignments = state.assignments.filter { isTimestampInPeriod(it.createdAt) }

        if (state.selectedClassId != null) {
            exams = exams.filter { it.classId == state.selectedClassId || it.classRoom == state.selectedClassId || it.classId.isEmpty() }
            assignments = assignments.filter { it.classId == state.selectedClassId || it.classId.isEmpty() }
        }

        if (!state.selectedSubject.isNullOrBlank()) {
            exams = exams.filter { it.subject.equals(state.selectedSubject, ignoreCase = true) }
            assignments = assignments.filter { it.subject.equals(state.selectedSubject, ignoreCase = true) }
        }

        val examIds = exams.map { it.id }.toSet()
        val assignmentIds = assignments.map { it.id }.toSet()

        // 4. Current Period Submissions, Attendance & Quran
        val filteredExamSubmissions = state.allExamSubmissions.filter {
            (studentIds.contains(it.studentId) || (studentIds.isEmpty() && state.selectedStudentId == null)) &&
            (examIds.contains(it.examId) || exams.isEmpty()) &&
            isTimestampInPeriod(it.submittedAt)
        }

        val filteredAssignmentSubmissions = state.allAssignmentSubmissions.filter {
            (studentIds.contains(it.studentId) || (studentIds.isEmpty() && state.selectedStudentId == null)) &&
            (assignmentIds.contains(it.assignmentId) || assignments.isEmpty()) &&
            isTimestampInPeriod(it.submittedAt)
        }

        val filteredAttendance = state.allAttendanceRecords.filter {
            (studentIds.contains(it.studentId) || (studentIds.isEmpty() && state.selectedStudentId == null)) &&
            isRecordInPeriod(it.date, it.createdAt)
        }

        val filteredQuranRecitations = state.allQuranRecitations.filter {
            (studentIds.contains(it.studentId) || (studentIds.isEmpty() && state.selectedStudentId == null)) &&
            isRecordInPeriod(it.date, it.createdAt)
        }

        val filteredQuranPlans = state.allQuranPlans.filter {
            (studentIds.contains(it.studentId) || (studentIds.isEmpty() && state.selectedStudentId == null))
        }

        // 5. Previous Period Data (for trend comparison)
        val prevExamSubs = state.allExamSubmissions.filter {
            it.submittedAt in previousPeriodStartTime until previousPeriodEndTime
        }
        val prevAssignSubs = state.allAssignmentSubmissions.filter {
            it.submittedAt in previousPeriodStartTime until previousPeriodEndTime
        }
        val prevAttendance = state.allAttendanceRecords.filter {
            it.createdAt in previousPeriodStartTime until previousPeriodEndTime
        }
        val prevRecitations = state.allQuranRecitations.filter {
            it.createdAt in previousPeriodStartTime until previousPeriodEndTime
        }

        val totalStudents = filteredStudents.size
        val totalClasses = state.classes.size

        // --- Exam Metrics ---
        val examCount = exams.size
        val examScores = filteredExamSubmissions.map { it.score.toFloat() }
        val examAvgScore = if (examScores.isNotEmpty()) examScores.average().toFloat() else 0f
        val examMaxScore = if (examScores.isNotEmpty()) examScores.maxOrNull() ?: 0f else 0f
        val examMinScore = if (examScores.isNotEmpty()) examScores.minOrNull() ?: 0f else 0f
        val examPassCount = filteredExamSubmissions.count { it.score >= 50 }
        val examPassRate = if (filteredExamSubmissions.isNotEmpty()) {
            (examPassCount.toFloat() / filteredExamSubmissions.size) * 100f
        } else 0f
        val examAttendedCount = filteredExamSubmissions.map { it.studentId }.distinct().size
        val examNotAttendedCount = (totalStudents - examAttendedCount).coerceAtLeast(0)

        // --- Assignment Metrics ---
        val assignmentCount = assignments.size
        val expectedTotalAssignmentSubmissions = (totalStudents * assignmentCount).coerceAtLeast(1)
        val assignmentSubmittedCount = filteredAssignmentSubmissions.size
        val assignmentNotSubmittedCount = (expectedTotalAssignmentSubmissions - assignmentSubmittedCount).coerceAtLeast(0)
        val assignmentLateCount = filteredAssignmentSubmissions.count { it.status == SubmissionStatus.LATE }
        val assignmentScores = filteredAssignmentSubmissions.mapNotNull { it.score?.toFloat() }
        val assignmentAvgScore = if (assignmentScores.isNotEmpty()) assignmentScores.average().toFloat() else 0f
        val assignmentCompletionRate = if (expectedTotalAssignmentSubmissions > 0) {
            ((assignmentSubmittedCount.toFloat() / expectedTotalAssignmentSubmissions) * 100f).coerceIn(0f, 100f)
        } else 0f

        // --- Attendance Metrics ---
        val totalAttendanceDays = filteredAttendance.size
        val presentCount = filteredAttendance.count { it.status == AttendanceStatus.PRESENT }
        val absentCount = filteredAttendance.count { it.status == AttendanceStatus.ABSENT }
        val lateCount = filteredAttendance.count { it.status == AttendanceStatus.LATE }
        val excusedCount = filteredAttendance.count { it.status == AttendanceStatus.EXCUSED }

        val attendanceRate = if (totalAttendanceDays > 0) {
            (((presentCount + lateCount).toFloat() / totalAttendanceDays) * 100f).coerceIn(0f, 100f)
        } else 100f
        val absenceRate = if (totalAttendanceDays > 0) ((absentCount.toFloat() / totalAttendanceDays) * 100f).coerceIn(0f, 100f) else 0f
        val lateRate = if (totalAttendanceDays > 0) ((lateCount.toFloat() / totalAttendanceDays) * 100f).coerceIn(0f, 100f) else 0f
        val excusedRate = if (totalAttendanceDays > 0) ((excusedCount.toFloat() / totalAttendanceDays) * 100f).coerceIn(0f, 100f) else 0f

        // Identify students with high absences (> 3)
        val studentAbsenceMap = filteredAttendance
            .filter { it.status == AttendanceStatus.ABSENT }
            .groupBy { it.studentId }
            .mapValues { it.value.size }
            .filter { it.value >= 2 }

        val highAbsenceStudents = studentAbsenceMap.mapNotNull { (sId, count) ->
            val student = filteredStudents.find { it.id == sId }
            if (student != null) student to count else null
        }

        // --- Quran & Recitation Metrics ---
        val quranRecitationScores = filteredQuranRecitations.map { it.score.toFloat() }
        val quranRecitationAvgScore = if (quranRecitationScores.isNotEmpty()) quranRecitationScores.average().toFloat() else 0f
        val totalMemorizedAyahs = filteredQuranRecitations
            .filter { it.type == RecitationType.NEW_MEMORIZATION }
            .sumOf { it.ayahsCount }
        val quranCompletedPlansCount = filteredQuranPlans.count { it.status == MemorizationPlanStatus.COMPLETED }
        val quranActivePlansCount = filteredQuranPlans.count { it.status == MemorizationPlanStatus.IN_PROGRESS }
        val quranProgressRate = if (filteredQuranPlans.isNotEmpty()) {
            ((quranCompletedPlansCount.toFloat() / filteredQuranPlans.size) * 100f).coerceIn(0f, 100f)
        } else 0f

        // --- Comprehensive Composite Overall Weighted Average ---
        // Formula: 40% Exams + 25% Assignments + 25% Recitation + 10% Attendance
        val weightedScoreSum = (examAvgScore * 0.40f) +
                ((if (assignmentScores.isNotEmpty()) assignmentAvgScore else assignmentCompletionRate) * 0.25f) +
                (quranRecitationAvgScore * 0.25f) +
                (attendanceRate * 0.10f)

        val overallAverage = weightedScoreSum.coerceIn(0f, 100f)

        // --- Calculate Comparison & Trends ---
        fun calcMetric(title: String, current: Float, prev: Float): PeriodComparisonMetric {
            val delta = current - prev
            val trend = when {
                delta > 0.5f -> TrendDirection.UP
                delta < -0.5f -> TrendDirection.DOWN
                else -> TrendDirection.STABLE
            }
            return PeriodComparisonMetric(title, current, prev, delta, trend)
        }

        val prevExamAvg = if (prevExamSubs.isNotEmpty()) prevExamSubs.map { it.score }.average().toFloat() else examAvgScore
        val prevAssignAvg = if (prevAssignSubs.isNotEmpty()) prevAssignSubs.mapNotNull { it.score?.toFloat() }.average().toFloat() else assignmentAvgScore
        val prevAttPresent = prevAttendance.count { it.status == AttendanceStatus.PRESENT || it.status == AttendanceStatus.LATE }
        val prevAttRate = if (prevAttendance.isNotEmpty()) (prevAttPresent.toFloat() / prevAttendance.size) * 100f else attendanceRate
        val prevRecitationAvg = if (prevRecitations.isNotEmpty()) prevRecitations.map { it.score }.average().toFloat() else quranRecitationAvgScore
        val prevAyahs = prevRecitations.filter { it.type == RecitationType.NEW_MEMORIZATION }.sumOf { it.ayahsCount }.toFloat()

        val comparisonStats = PeriodComparisonStats(
            gradeComparison = calcMetric("المعدل الأكاديمي العام", overallAverage, (prevExamAvg * 0.4f + prevAssignAvg * 0.25f + prevRecitationAvg * 0.25f + prevAttRate * 0.1f)),
            attendanceComparison = calcMetric("نسبة الحضور", attendanceRate, prevAttRate),
            assignmentComparison = calcMetric("متوسط الواجبات", assignmentAvgScore, prevAssignAvg),
            recitationComparison = calcMetric("متوسط التسميع", quranRecitationAvgScore, prevRecitationAvg),
            memorizationComparison = calcMetric("الآيات المحفوظة", totalMemorizedAyahs.toFloat(), prevAyahs)
        )

        // --- Individual Student Performance Calculation ---
        val allStudentPerformances = filteredStudents.map { student ->
            val sExams = filteredExamSubmissions.filter { it.studentId == student.id }
            val sAssigns = filteredAssignmentSubmissions.filter { it.studentId == student.id }
            val sAttendance = filteredAttendance.filter { it.studentId == student.id }
            val sRecitations = filteredQuranRecitations.filter { it.studentId == student.id }
            val sPlans = filteredQuranPlans.filter { it.studentId == student.id }

            val sExamAvg = if (sExams.isNotEmpty()) sExams.map { it.score }.average().toFloat() else 0f
            val sAssignAvg = if (sAssigns.isNotEmpty()) sAssigns.mapNotNull { it.score?.toFloat() }.average().toFloat() else 0f
            val sRecitationAvg = if (sRecitations.isNotEmpty()) sRecitations.map { it.score }.average().toFloat() else 0f

            val sPresent = sAttendance.count { it.status == AttendanceStatus.PRESENT }
            val sAbsent = sAttendance.count { it.status == AttendanceStatus.ABSENT }
            val sLate = sAttendance.count { it.status == AttendanceStatus.LATE }
            val sExcused = sAttendance.count { it.status == AttendanceStatus.EXCUSED }
            val sAttTotal = sAttendance.size
            val sAttRate = if (sAttTotal > 0) (((sPresent + sLate).toFloat() / sAttTotal) * 100f).coerceIn(0f, 100f) else 100f

            val sMaxAssigns = assignments.size.coerceAtLeast(1)
            val sAssignRate = ((sAssigns.size.toFloat() / sMaxAssigns) * 100f).coerceIn(0f, 100f)
            val sExamPassRate = if (sExams.isNotEmpty()) ((sExams.count { it.score >= 50 }.toFloat() / sExams.size) * 100f).coerceIn(0f, 100f) else 0f

            val sQuranErrors = sRecitations.sumOf { it.totalErrors }
            val sMemorizedAyahs = sRecitations.filter { it.type == RecitationType.NEW_MEMORIZATION }.sumOf { it.ayahsCount }
            val sCompletedPlans = sPlans.count { it.status == MemorizationPlanStatus.COMPLETED }
            val sProgressRate = if (sPlans.isNotEmpty()) ((sCompletedPlans.toFloat() / sPlans.size) * 100f).coerceIn(0f, 100f) else 0f

            // Weighted Student Composite Score
            val sComposite = (
                (sExamAvg * 0.40f) +
                ((if (sAssignAvg > 0) sAssignAvg else sAssignRate) * 0.25f) +
                (sRecitationAvg * 0.25f) +
                (sAttRate * 0.10f)
            ).coerceIn(0f, 100f)

            // Dynamic Strengths & Weaknesses
            val dynamicStrengths = mutableListOf<String>()
            val dynamicWeaknesses = mutableListOf<String>()
            val reasons = mutableListOf<String>()

            if (sAttRate >= 95f && sAttTotal >= 2) dynamicStrengths.add("مواظبة ممتازة والتزام تام بالحضور")
            if (sExamAvg >= 90f && sExams.isNotEmpty()) dynamicStrengths.add("تفوق استثنائي في الاختبارات والتقييمات")
            if (sAssignRate >= 90f && sAssigns.isNotEmpty()) dynamicStrengths.add("التزام منتظم بتسليم كافة الواجبات في الموعد")
            if (sRecitationAvg >= 90f && sRecitations.isNotEmpty()) dynamicStrengths.add("إتقان متميز لأحكام التجويد ومخارج الحروف")
            if (sMemorizedAyahs >= 30) dynamicStrengths.add("إنجاز بارز في حفظ القرآن الكريم ($sMemorizedAyahs آية)")

            // Follow-up triggers
            if (sAbsent >= 2) {
                dynamicWeaknesses.add("كثرة الغياب المتكرر ($sAbsent أيام)")
                reasons.add("غياب متكرر ($sAbsent أيام)")
            }
            if (sLate >= 3) {
                dynamicWeaknesses.add("تأخر صباحي متكرر ($sLate مرات)")
                reasons.add("تأخر متكرر ($sLate مرات)")
            }
            if (sExamAvg < 60f && sExams.isNotEmpty()) {
                dynamicWeaknesses.add("انخفاض في درجات الاختبارات (${sExamAvg.toInt()}%)")
                reasons.add("انخفاض درجات الاختبارات")
            }
            if (sAssignRate < 50f && assignments.isNotEmpty()) {
                dynamicWeaknesses.add("تأخر وتراكم تسليم الواجبات")
                reasons.add("تراكم الواجبات المدرسية")
            }
            if (sRecitationAvg < 65f && sRecitations.isNotEmpty()) {
                dynamicWeaknesses.add("أخطاء متكررة في التسميع وتحتاج تدريباً")
                reasons.add("ضعف في درجات التسميع (${sRecitationAvg.toInt()}%)")
            }

            val isNeedsSupport = reasons.isNotEmpty() || sComposite < 65f

            val evalLevel = when {
                sComposite >= 90f -> StudentEvaluationLevel.EXCELLENT
                sComposite >= 80f -> StudentEvaluationLevel.VERY_GOOD
                sComposite >= 70f -> StudentEvaluationLevel.GOOD
                sComposite >= 60f -> StudentEvaluationLevel.ACCEPTABLE
                else -> StudentEvaluationLevel.NEEDS_FOLLOW_UP
            }

            val className = state.classes.find { it.id == student.classRoom || it.id == student.classId }?.name ?: ""

            // Student Self Comparison
            val prevSExams = prevExamSubs.filter { it.studentId == student.id }
            val prevSExamAvg = if (prevSExams.isNotEmpty()) prevSExams.map { it.score }.average().toFloat() else sExamAvg
            val selfDelta = sComposite - prevSExamAvg
            val selfText = when {
                selfDelta > 2f -> "تحسن بنسبة +${selfDelta.toInt()}% مقارنة بالفترة السابقة 📈"
                selfDelta < -2f -> "تراجع بنسبة ${selfDelta.toInt()}% مقارنة بالفترة السابقة 📉"
                else -> "أداء مستقر مقارنة بالفترة السابقة ⚖️"
            }

            // Weekly Trend simulation from real submitted exams
            val weeklyTrend = sExams.sortedBy { it.submittedAt }.mapIndexed { i, sub ->
                "اختبار ${i + 1}" to sub.score.toFloat()
            }

            StudentPerformance(
                student = student,
                className = className,
                avgGradeScore = sComposite,
                avgExamScore = sExamAvg,
                avgAssignmentScore = sAssignAvg,
                attendanceRate = sAttRate,
                assignmentRate = sAssignRate,
                examPassRate = sExamPassRate,
                totalExamsTaken = sExams.size,
                totalAssignmentsSubmitted = sAssigns.size,
                presentCount = sPresent,
                absentCount = sAbsent,
                lateCount = sLate,
                excusedCount = sExcused,
                quranRecitationAvgScore = sRecitationAvg,
                quranRecitationCount = sRecitations.size,
                quranTotalErrors = sQuranErrors,
                quranMemorizedAyahsCount = sMemorizedAyahs,
                quranPlansCompletedCount = sCompletedPlans,
                quranProgressRate = sProgressRate,
                compositeScore = sComposite,
                evaluationLevel = evalLevel,
                strengths = dynamicStrengths,
                weaknesses = dynamicWeaknesses,
                followUpReasons = reasons,
                isNeedsSupport = isNeedsSupport,
                selfComparisonDelta = selfDelta,
                selfComparisonText = selfText,
                weeklyEvolutionTrend = weeklyTrend
            )
        }

        // Filter by Level if selected
        val levelFilteredPerformances = if (state.selectedLevel != null) {
            allStudentPerformances.filter { it.evaluationLevel == state.selectedLevel }
        } else {
            allStudentPerformances
        }

        // Sort students based on user selection
        val sortedPerformances = when (state.sortOption) {
            ReportSortOption.NAME -> levelFilteredPerformances.sortedBy { it.student.name }
            ReportSortOption.OVERALL_SCORE_DESC -> levelFilteredPerformances.sortedByDescending { it.compositeScore }
            ReportSortOption.OVERALL_SCORE_ASC -> levelFilteredPerformances.sortedBy { it.compositeScore }
            ReportSortOption.MEMORIZATION_COUNT_DESC -> levelFilteredPerformances.sortedByDescending { it.quranMemorizedAyahsCount }
            ReportSortOption.REVISION_COUNT_DESC -> levelFilteredPerformances.sortedByDescending { it.quranRecitationCount }
            ReportSortOption.EXAM_SCORE_DESC -> levelFilteredPerformances.sortedByDescending { it.avgExamScore }
            ReportSortOption.ASSIGNMENT_SCORE_DESC -> levelFilteredPerformances.sortedByDescending { it.avgAssignmentScore }
            ReportSortOption.RECITATION_SCORE_DESC -> levelFilteredPerformances.sortedByDescending { it.quranRecitationAvgScore }
            ReportSortOption.ATTENDANCE_DESC -> levelFilteredPerformances.sortedByDescending { it.attendanceRate }
            ReportSortOption.NEEDS_FOLLOW_UP -> levelFilteredPerformances.sortedWith(
                compareByDescending<StudentPerformance> { it.isNeedsSupport }
                    .thenBy { it.compositeScore }
            )
        }

        // Needs Support list
        val needsSupport = sortedPerformances.filter { it.isNeedsSupport }.map { perf ->
            perf to (if (perf.followUpReasons.isNotEmpty()) perf.followUpReasons else listOf("يحتاج متابعة الأداء العام"))
        }

        // --- Class Comparison ---
        val classPerformances = state.classes.map { cls ->
            val cStudents = state.students.filter { it.classRoom == cls.id || it.classId == cls.id }
            val cStudentIds = cStudents.map { it.id }.toSet()

            val cExams = filteredExamSubmissions.filter { cStudentIds.contains(it.studentId) }
            val cAssigns = filteredAssignmentSubmissions.filter { cStudentIds.contains(it.studentId) }
            val cAtt = filteredAttendance.filter { cStudentIds.contains(it.studentId) }
            val cRecitations = filteredQuranRecitations.filter { cStudentIds.contains(it.studentId) }

            val cAvgScore = if (cExams.isNotEmpty()) cExams.map { it.score }.average().toFloat() else 0f
            val cAttPresent = cAtt.count { it.status == AttendanceStatus.PRESENT || it.status == AttendanceStatus.LATE }
            val cAttRate = if (cAtt.isNotEmpty()) (cAttPresent.toFloat() / cAtt.size) * 100f else 100f
            
            val cMaxAssigns = (cStudents.size * assignments.size).coerceAtLeast(1)
            val cAssRate = if (cMaxAssigns > 0) ((cAssigns.size.toFloat() / cMaxAssigns) * 100f).coerceIn(0f, 100f) else 100f
            val cPassRate = if (cExams.isNotEmpty()) ((cExams.count { it.score >= 50 }.toFloat() / cExams.size) * 100f).coerceIn(0f, 100f) else 100f
            val cQuranAvg = if (cRecitations.isNotEmpty()) cRecitations.map { it.score }.average().toFloat() else 0f

            ClassPerformance(
                classRoom = cls,
                studentCount = cStudents.size,
                avgScore = cAvgScore,
                attendanceRate = cAttRate,
                assignmentRate = cAssRate,
                examPassRate = cPassRate,
                quranAvgScore = cQuranAvg
            )
        }.sortedByDescending { it.avgScore }

        // Historical trends for Canvas visualization
        val historicalExamTrend = filteredExamSubmissions
            .sortedBy { it.submittedAt }
            .map { it.score.toFloat() }

        val historicalAttendanceTrend = listOf(attendanceRate, absenceRate, lateRate, excusedRate)

        DashboardStats(
            totalStudents = totalStudents,
            totalClasses = totalClasses,
            overallAverage = overallAverage,
            attendanceRate = attendanceRate,
            absenceRate = absenceRate,
            lateRate = lateRate,
            excusedRate = excusedRate,
            assignmentCompletionRate = assignmentCompletionRate,
            examSuccessRate = examPassRate,
            quranRecitationAvgScore = quranRecitationAvgScore,
            quranRecitationsCount = filteredQuranRecitations.size,
            totalMemorizedAyahs = totalMemorizedAyahs,
            quranProgressRate = quranProgressRate,
            quranCompletedPlansCount = quranCompletedPlansCount,
            quranActivePlansCount = quranActivePlansCount,
            examCount = exams.size,
            examAvgScore = examAvgScore,
            examMaxScore = examMaxScore,
            examMinScore = examMinScore,
            examPassRate = examPassRate,
            examAttendedCount = examAttendedCount,
            examNotAttendedCount = examNotAttendedCount,
            assignmentCount = assignments.size,
            assignmentTotalSubmissions = filteredAssignmentSubmissions.size,
            assignmentSubmittedCount = assignmentSubmittedCount,
            assignmentNotSubmittedCount = assignmentNotSubmittedCount,
            assignmentLateCount = assignmentLateCount,
            assignmentAvgScore = assignmentAvgScore,
            totalAttendanceDays = totalAttendanceDays,
            presentCount = presentCount,
            absentCount = absentCount,
            lateCount = lateCount,
            excusedCount = excusedCount,
            highAbsenceStudents = highAbsenceStudents,
            comparisonStats = comparisonStats,
            allStudentPerformances = sortedPerformances,
            topStudents = sortedPerformances.take(5),
            needsSupport = needsSupport,
            classPerformances = classPerformances,
            historicalExamTrend = historicalExamTrend,
            historicalAttendanceTrend = historicalAttendanceTrend
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
}
