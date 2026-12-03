package com.example.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import com.example.data.source.DemoDataSeeder
import com.example.domain.section.EducationalSection
import com.example.domain.section.EducationalSectionManager
import com.example.presentation.analytics.DatePeriod
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

enum class DashboardPeriod(val title: String, val subtitle: String) {
    TODAY("اليوم", "إحصائيات اليوم الحالي"),
    THIS_WEEK("هذا الأسبوع", "خلال آخر 7 أيام"),
    THIS_MONTH("هذا الشهر", "إحصائيات الشهر الحالي")
}

data class DashboardKpiStats(
    val totalStudents: Int = 0,
    val todayPresentCount: Int = 0,
    val todayAbsentCount: Int = 0,
    val todayExcusedCount: Int = 0,
    val memorizationSessionsCount: Int = 0,
    val revisionSessionsCount: Int = 0,
    val todayMemorizationCount: Int = 0,
    val todayRevisionCount: Int = 0,
    val totalExamsCount: Int = 0,
    val totalAssignmentsCount: Int = 0,
    val unreadNotificationsCount: Int = 0,
    val averageExamScore: Double = 0.0,
    val averageRecitationScore: Double = 0.0,
    val todayAttendanceTotal: Int = 0
)

data class DashboardActivityItem(
    val id: String,
    val studentName: String,
    val studentId: String,
    val title: String,
    val subtitle: String,
    val type: DashboardActivityType,
    val timestamp: Long,
    val date: String,
    val scoreText: String? = null
)

enum class DashboardActivityType {
    MEMORIZATION,
    REVISION,
    EXAM_SUBMISSION,
    ASSIGNMENT_SUBMISSION,
    ATTENDANCE
}

data class DashboardFollowUpItem(
    val id: String,
    val student: Student,
    val reason: String,
    val category: String, // "غياب", "درجات", "نشاط"
    val severity: ActionSeverity,
    val metricValue: String = ""
)

data class DashboardAchievementItem(
    val id: String,
    val title: String,
    val studentName: String,
    val studentId: String,
    val description: String,
    val badge: String,
    val metric: String
)

data class SummaryCardsStats(
    val totalStudents: Int = 0,
    val totalExams: Int = 0,
    val completedExamsCount: Int = 0,
    val pendingExamsCount: Int = 0,
    val averageExamScore: Double = 0.0
)

data class RecentExamItem(
    val id: String = "",
    val title: String = "",
    val subject: String = "",
    val grade: String = "",
    val date: String = "",
    val completedCount: Int = 0,
    val totalExpectedCount: Int = 0,
    val averageScore: Double = 0.0,
    val status: ExamStatus = ExamStatus.DRAFT
)

data class StudentPerfItem(
    val student: Student,
    val averageScore: Double = 0.0,
    val examsTakenCount: Int = 0,
    val latestExamTitle: String = "",
    val latestExamScore: Double = 0.0,
    val rank: Int = 0
)

data class StudentPerformanceData(
    val topPerformers: List<StudentPerfItem> = emptyList(),
    val needsFollowUpStudents: List<StudentPerfItem> = emptyList(),
    val overallAverage: Double = 0.0,
    val totalGradedStudents: Int = 0,
    val excellentCount: Int = 0,
    val goodCount: Int = 0,
    val needsImprovementCount: Int = 0
)

data class PendingDashboardAction(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val type: PendingActionType = PendingActionType.UNTAKEN_EXAM,
    val severity: ActionSeverity = ActionSeverity.WARNING,
    val examId: String? = null,
    val studentId: String? = null
)

enum class PendingActionType {
    UNTAKEN_EXAM,
    LOW_SCORE,
    INCOMPLETE_EXAM,
    ATTENDANCE_ABSENCE
}

enum class ActionSeverity {
    INFO,
    WARNING,
    CRITICAL
}

data class TeacherDashboardStats(
    val totalStudents: Int = 0,
    val totalClasses: Int = 0,
    val totalAssignments: Int = 0,
    val totalExams: Int = 0,
    val avgGrades: Float = 0f,
    val assignmentCompletionRate: Float = 0f,
    val attendanceRate: Float = 0f
)

data class QuranDashboardStats(
    val todaySessionsCount: Int = 0,
    val totalSessionsCount: Int = 0,
    val averageScore: Double = 0.0,
    val delayedPlansCount: Int = 0,
    val completedPlansCount: Int = 0,
    val activePlansCount: Int = 0
)

data class FollowUpStudent(val student: Student, val reason: String)
data class PendingTask(val id: String, val title: String, val type: String, val dueDate: String, val description: String = "")

class DashboardViewModel(private val repository: AppRepository) : ViewModel() {
    private val teacherId: String? get() = FirebaseAuth.getInstance().currentUser?.uid

    // UI Controls State
    private val _selectedPeriod = MutableStateFlow(DashboardPeriod.THIS_MONTH)
    val selectedPeriod: StateFlow<DashboardPeriod> = _selectedPeriod.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _selectedClassId = MutableStateFlow<String?>(null)
    val selectedClassId: StateFlow<String?> = _selectedClassId.asStateFlow()

    fun selectPeriod(period: DashboardPeriod) {
        _selectedPeriod.value = period
    }

    fun selectPeriod(period: DatePeriod) {
        _selectedPeriod.value = when (period) {
            DatePeriod.TODAY -> DashboardPeriod.TODAY
            DatePeriod.LAST_7_DAYS -> DashboardPeriod.THIS_WEEK
            else -> DashboardPeriod.THIS_MONTH
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectClass(classId: String?) {
        _selectedClassId.value = classId
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            _errorMessage.value = null
            try {
                kotlinx.coroutines.delay(600)
            } catch (e: Exception) {
                _errorMessage.value = "تعذر تحديث البيانات، تحقق من اتصال الإنترنت وحاول مرة أخرى."
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    // 1. SECTION FILTERED STUDENTS
    val students: StateFlow<List<Student>> = combine(
        repository.getStudents(),
        EducationalSectionManager.currentSection
    ) { list, section ->
        val uid = teacherId
        val baseList = if (uid != null) list.filter { it.teacherId.isEmpty() || it.teacherId == uid } else list
        when (section) {
            EducationalSection.QURAN -> baseList.filter { it.isQuranStudent }
            EducationalSection.SCHOOL -> baseList.filter { it.isSchoolStudent }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredStudents: StateFlow<List<Student>> = combine(
        students,
        _searchQuery
    ) { studentList, query ->
        if (query.isBlank()) {
            studentList
        } else {
            val q = query.trim().lowercase(Locale.getDefault())
            studentList.filter {
                it.name.lowercase(Locale.getDefault()).contains(q) ||
                it.studentNumber.contains(q) ||
                it.classRoom.lowercase(Locale.getDefault()).contains(q) ||
                it.grade.lowercase(Locale.getDefault()).contains(q)
            }
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    val classes: StateFlow<List<ClassRoom>> = repository.getClassRooms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    // 2. SECTION FILTERED ASSIGNMENTS
    val assignments: StateFlow<List<Assignment>> = combine(
        repository.getAssignments(),
        EducationalSectionManager.currentSection
    ) { list, section ->
        val uid = teacherId
        val baseList = if (uid != null) list.filter { it.teacherId.isEmpty() || it.teacherId == uid } else list
        when (section) {
            EducationalSection.QURAN -> baseList.filter { it.isQuranAssignment }
            EducationalSection.SCHOOL -> baseList.filter { it.isSchoolAssignment }
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    // 3. SECTION FILTERED EXAMS
    val exams: StateFlow<List<Exam>> = combine(
        repository.getExams(),
        EducationalSectionManager.currentSection
    ) { list, section ->
        val uid = teacherId
        val baseList = if (uid != null) list.filter { it.teacherId.isEmpty() || it.teacherId == uid } else list
        when (section) {
            EducationalSection.QURAN -> baseList.filter { it.isQuranExam }
            EducationalSection.SCHOOL -> baseList.filter { it.isSchoolExam }
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    val allExamSubmissions: StateFlow<List<ExamSubmission>> = repository.getAllExamSubmissions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    val allSubmissions: StateFlow<List<Submission>> = repository.getAllSubmissions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    val allAttendanceRecords: StateFlow<List<AttendanceRecord>> = repository.getAllAttendanceRecords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    val allRecitations: StateFlow<List<QuranRecitationRecord>> = repository.getQuranRecitations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    val unreadNotificationsCount: StateFlow<Int> = repository.getNotifications(FirebaseAuth.getInstance().currentUser?.uid)
        .map { list -> list.count { !it.isRead } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), 0)

    val todayAttendance: StateFlow<Map<AttendanceStatus, Int>> = combine(
        allAttendanceRecords,
        students
    ) { allRecords, currentStudents ->
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val studentIds = currentStudents.map { it.id }.toSet()
        val stats = mutableMapOf<AttendanceStatus, Int>()
        allRecords.filter { (it.studentId in studentIds || it.teacherId == teacherId) && it.date == today }
            .forEach { record ->
                stats[record.status] = (stats[record.status] ?: 0) + 1
            }
        stats
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyMap())

    // 4. LIVE ADVANCED KPI STATS
    private val kpiFlowA = combine(
        students,
        allAttendanceRecords,
        allRecitations
    ) { s, a, r -> Triple(s, a, r) }

    private val kpiFlowB = combine(
        exams,
        assignments,
        unreadNotificationsCount
    ) { e, a, u -> Triple(e, a, u) }

    val dashboardKpiStats: StateFlow<DashboardKpiStats> = combine(
        kpiFlowA,
        kpiFlowB
    ) { (studentList, atts, recs), (examList, assignList, unreadNotifs) ->
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val studentIds = studentList.map { it.id }.toSet()

        val sectionAtts = atts.filter { it.studentId in studentIds }
        val todayAtts = sectionAtts.filter { it.date == today }
        val presentCount = todayAtts.count { it.status == AttendanceStatus.PRESENT }
        val absentCount = todayAtts.count { it.status == AttendanceStatus.ABSENT }
        val excusedCount = todayAtts.count { it.status == AttendanceStatus.EXCUSED }

        val sectionRecs = recs.filter { it.studentId in studentIds }
        val memCount = sectionRecs.count { it.type == RecitationType.NEW_MEMORIZATION }
        val revCount = sectionRecs.count { it.type == RecitationType.REVISION || it.type == RecitationType.CONSOLIDATION }

        val todayRecs = sectionRecs.filter { it.date == today }
        val todayMem = todayRecs.count { it.type == RecitationType.NEW_MEMORIZATION }
        val todayRev = todayRecs.count { it.type == RecitationType.REVISION || it.type == RecitationType.CONSOLIDATION }

        val avgRec = if (sectionRecs.isNotEmpty()) sectionRecs.map { it.score }.average() else 0.0

        DashboardKpiStats(
            totalStudents = studentList.size,
            todayPresentCount = presentCount,
            todayAbsentCount = absentCount,
            todayExcusedCount = excusedCount,
            memorizationSessionsCount = memCount,
            revisionSessionsCount = revCount,
            todayMemorizationCount = todayMem,
            todayRevisionCount = todayRev,
            totalExamsCount = examList.size,
            totalAssignmentsCount = assignList.size,
            unreadNotificationsCount = unreadNotifs,
            averageExamScore = 0.0,
            averageRecitationScore = avgRec,
            todayAttendanceTotal = todayAtts.size
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), DashboardKpiStats())

    // 5. LIVE ACTIVITY FEED (نشاط الطلاب)
    private val actFlowA = combine(
        allRecitations,
        allExamSubmissions,
        allSubmissions
    ) { r, e, a -> Triple(r, e, a) }

    private val actFlowB = combine(
        allAttendanceRecords,
        students,
        assignments
    ) { att, s, assignList -> Triple(att, s, assignList) }

    val recentActivities: StateFlow<List<DashboardActivityItem>> = combine(
        actFlowA,
        actFlowB
    ) { (recs, examSubs, assignSubs), (_, studentList, assignList) ->
        val studentMap = studentList.associateBy { it.id }
        val studentIds = studentMap.keys
        val assignMap = assignList.associateBy { it.id }
        val activities = mutableListOf<DashboardActivityItem>()

        // 1. Recitations
        recs.filter { it.studentId in studentIds }.take(10).forEach { r ->
            val stName = studentMap[r.studentId]?.name ?: r.studentName.ifBlank { "طالب الحلقة" }
            val isMem = r.type == RecitationType.NEW_MEMORIZATION
            activities.add(
                DashboardActivityItem(
                    id = "rec_${r.id}",
                    studentName = stName,
                    studentId = r.studentId,
                    title = if (isMem) "حفظ جديد" else "مراجعة قرآنية",
                    subtitle = "${r.effectiveSurahName} (الآيات ${r.fromAyah}-${r.toAyah})",
                    type = if (isMem) DashboardActivityType.MEMORIZATION else DashboardActivityType.REVISION,
                    timestamp = if (r.createdAt > 0) r.createdAt else parseDateToMillis(r.date),
                    date = r.date,
                    scoreText = "الدرجة: ${r.score}%"
                )
            )
        }

        // 2. Exam Submissions
        examSubs.filter { it.studentId in studentIds }.take(10).forEach { sub ->
            val stName = studentMap[sub.studentId]?.name ?: sub.studentName.ifBlank { "طالب" }
            activities.add(
                DashboardActivityItem(
                    id = "sub_exam_${sub.id}",
                    studentName = stName,
                    studentId = sub.studentId,
                    title = "تسليم اختبار",
                    subtitle = sub.examTitle.ifBlank { "اختبار تقييمي" },
                    type = DashboardActivityType.EXAM_SUBMISSION,
                    timestamp = if (sub.submittedAt > 0) sub.submittedAt else System.currentTimeMillis(),
                    date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(if (sub.submittedAt > 0) sub.submittedAt else System.currentTimeMillis())),
                    scoreText = if (sub.percentage > 0) "${sub.percentage.toInt()}%" else "${sub.score} درجة"
                )
            )
        }

        // 3. Assignment Submissions
        assignSubs.filter { it.studentId in studentIds }.take(10).forEach { sub ->
            val stName = studentMap[sub.studentId]?.name ?: sub.studentName.ifBlank { "طالب" }
            val assignTitle = assignMap[sub.assignmentId]?.title ?: "واجب دراسي"
            activities.add(
                DashboardActivityItem(
                    id = "sub_assign_${sub.id}",
                    studentName = stName,
                    studentId = sub.studentId,
                    title = "تسليم واجب",
                    subtitle = assignTitle,
                    type = DashboardActivityType.ASSIGNMENT_SUBMISSION,
                    timestamp = if (sub.submittedAt > 0) sub.submittedAt else System.currentTimeMillis(),
                    date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(if (sub.submittedAt > 0) sub.submittedAt else System.currentTimeMillis())),
                    scoreText = if (sub.score != null) "${sub.score} درجة" else "تم التسليم"
                )
            )
        }

        activities.sortedByDescending { it.timestamp }.take(8)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    // 6. STUDENTS NEEDING FOLLOW-UP (يحتاجون إلى متابعة)
    val followUpItems: StateFlow<List<DashboardFollowUpItem>> = combine(
        students,
        allAttendanceRecords,
        allRecitations,
        allExamSubmissions
    ) { studentList, atts, recs, examSubs ->
        val list = mutableListOf<DashboardFollowUpItem>()
        val studentAttMap = atts.groupBy { it.studentId }
        val studentRecMap = recs.groupBy { it.studentId }
        val studentExamMap = examSubs.groupBy { it.studentId }

        for (student in studentList) {
            val studentAtts = studentAttMap[student.id] ?: emptyList()
            val absences = studentAtts.count { it.status == AttendanceStatus.ABSENT }
            if (absences >= 2) {
                list.add(
                    DashboardFollowUpItem(
                        id = "abs_${student.id}",
                        student = student,
                        reason = "غياب متكرر ($absences أيام)",
                        category = "غياب",
                        severity = if (absences >= 3) ActionSeverity.CRITICAL else ActionSeverity.WARNING,
                        metricValue = "$absences أيام غياب"
                    )
                )
                continue
            }

            val studentRecs = studentRecMap[student.id] ?: emptyList()
            if (studentRecs.isNotEmpty()) {
                val lowRec = studentRecs.filter { it.score < 70 }.maxByOrNull { it.createdAt }
                if (lowRec != null) {
                    list.add(
                        DashboardFollowUpItem(
                            id = "rec_${student.id}",
                            student = student,
                            reason = "درجة تسميع منخفضة (${lowRec.score}%) في ${lowRec.effectiveSurahName}",
                            category = "درجات",
                            severity = ActionSeverity.WARNING,
                            metricValue = "${lowRec.score}%"
                        )
                    )
                    continue
                }
            }

            val exams = studentExamMap[student.id] ?: emptyList()
            val lowExam = exams.filter { (it.percentage in 1.0..59.9) || (it.score in 1..59) }.maxByOrNull { it.submittedAt }
            if (lowExam != null) {
                val scoreDisplay = if (lowExam.percentage > 0) "${lowExam.percentage.toInt()}%" else "${lowExam.score} درجات"
                list.add(
                    DashboardFollowUpItem(
                        id = "exam_${student.id}",
                        student = student,
                        reason = "نتيجة منخفضة ($scoreDisplay) في ${lowExam.examTitle}",
                        category = "درجات",
                        severity = ActionSeverity.CRITICAL,
                        metricValue = scoreDisplay
                    )
                )
            }
        }
        list.take(6)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    // 7. TOP ACHIEVEMENTS (أبرز الإنجازات)
    val topAchievements: StateFlow<List<DashboardAchievementItem>> = combine(
        students,
        allRecitations,
        allAttendanceRecords,
        allExamSubmissions
    ) { studentList, recs, atts, examSubs ->
        val achievements = mutableListOf<DashboardAchievementItem>()
        val studentMap = studentList.associateBy { it.id }

        // 1. Top Memorizer / Reciter
        val recByStudent = recs.filter { it.studentId in studentMap.keys }.groupBy { it.studentId }
        val topReciterEntry = recByStudent.maxByOrNull { it.value.size }
        if (topReciterEntry != null && topReciterEntry.value.isNotEmpty()) {
            val st = studentMap[topReciterEntry.key]
            if (st != null) {
                val memCount = topReciterEntry.value.count { it.type == RecitationType.NEW_MEMORIZATION }
                achievements.add(
                    DashboardAchievementItem(
                        id = "ach_mem_${st.id}",
                        title = "الأعلى إنجازاً في الحفظ والتسميع",
                        studentName = st.name,
                        studentId = st.id,
                        description = "أتم ${topReciterEntry.value.size} جلسة تسميع ($memCount حفظ جديد)",
                        badge = "👑",
                        metric = "${topReciterEntry.value.size} جلسة"
                    )
                )
            }
        }

        // 2. Best Attendance
        val attByStudent = atts.filter { it.studentId in studentMap.keys }.groupBy { it.studentId }
        for ((stId, stAtts) in attByStudent) {
            val presents = stAtts.count { it.status == AttendanceStatus.PRESENT }
            val absences = stAtts.count { it.status == AttendanceStatus.ABSENT }
            if (presents >= 5 && absences == 0) {
                val st = studentMap[stId]
                if (st != null) {
                    achievements.add(
                        DashboardAchievementItem(
                            id = "ach_att_${st.id}",
                            title = "انضباط وحضور مثالي 100%",
                            studentName = st.name,
                            studentId = st.id,
                            description = "حضور كامل لجميع الحصص بدون أي غياب مسجل",
                            badge = "⭐",
                            metric = "100% حضور"
                        )
                    )
                    break
                }
            }
        }

        // 3. Top Exam Performer
        val examByStudent = examSubs.filter { it.studentId in studentMap.keys }.groupBy { it.studentId }
        val topExamEntry = examByStudent.maxByOrNull {
            if (it.value.isNotEmpty()) it.value.map { s -> if (s.percentage > 0) s.percentage else s.score.toDouble() }.average() else 0.0
        }
        if (topExamEntry != null && topExamEntry.value.isNotEmpty()) {
            val avg = topExamEntry.value.map { s -> if (s.percentage > 0) s.percentage else s.score.toDouble() }.average()
            if (avg >= 85.0) {
                val st = studentMap[topExamEntry.key]
                if (st != null && achievements.none { it.studentId == st.id }) {
                    achievements.add(
                        DashboardAchievementItem(
                            id = "ach_exam_${st.id}",
                            title = "التميز في نتائج الاختبارات",
                            studentName = st.name,
                            studentId = st.id,
                            description = "متوسط درجات ممتاز بمعدل ${String.format(Locale.US, "%.1f%%", avg)}",
                            badge = "🎯",
                            metric = "${String.format(Locale.US, "%.1f%%", avg)}"
                        )
                    )
                }
            }
        }

        achievements.take(4)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    // Backward-compatible properties
    val summaryCardsStats: StateFlow<SummaryCardsStats> = combine(
        students,
        exams,
        allExamSubmissions
    ) { studentList, examList, examSubs ->
        val totalStudents = studentList.size
        val totalExams = examList.size
        val completedExams = examList.count { it.status == ExamStatus.COMPLETED || it.status == ExamStatus.CLOSED }
        val pendingExams = examList.count { it.status == ExamStatus.PUBLISHED || it.status == ExamStatus.IN_PROGRESS || it.status == ExamStatus.UPCOMING || it.status == ExamStatus.DRAFT }
        val examIds = examList.map { it.id }.toSet()
        val relevantSubs = examSubs.filter { it.examId in examIds && it.status == ExamSubmissionStatus.COMPLETED }
        val avgScore = if (relevantSubs.isNotEmpty()) {
            relevantSubs.map { sub ->
                if (sub.percentage > 0) sub.percentage
                else if (sub.score > 0) sub.score.toDouble()
                else 0.0
            }.average()
        } else 0.0

        SummaryCardsStats(
            totalStudents = totalStudents,
            totalExams = totalExams,
            completedExamsCount = completedExams,
            pendingExamsCount = pendingExams,
            averageExamScore = avgScore
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), SummaryCardsStats())

    val recentExamsList: StateFlow<List<RecentExamItem>> = combine(
        exams,
        students,
        allExamSubmissions
    ) { examList, studentList, examSubs ->
        examList.sortedWith(
            compareByDescending<Exam> { it.createdAt }
                .thenByDescending { it.date }
        ).take(6).map { exam ->
            val subsForExam = examSubs.filter { it.examId == exam.id && it.status == ExamSubmissionStatus.COMPLETED }
            val completedCount = subsForExam.size
            val expectedCount = if (exam.studentsCount > 0) exam.studentsCount
            else studentList.count { it.classId == exam.classId || exam.classId.isEmpty() }.coerceAtLeast(1)
            
            val avgScore = if (subsForExam.isNotEmpty()) {
                subsForExam.map { sub ->
                    if (sub.percentage > 0) sub.percentage
                    else ((sub.score.toDouble() / exam.effectiveMaxScore.toDouble()) * 100.0)
                }.average()
            } else 0.0

            RecentExamItem(
                id = exam.id,
                title = exam.title,
                subject = exam.subject,
                grade = exam.grade.ifBlank { exam.classRoom },
                date = exam.date.ifBlank { exam.startDate.ifBlank { "غير محدد" } },
                completedCount = completedCount,
                totalExpectedCount = expectedCount,
                averageScore = avgScore,
                status = exam.status
            )
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    val studentPerformanceData: StateFlow<StudentPerformanceData> = combine(
        students,
        exams,
        allExamSubmissions
    ) { studentList, examList, examSubs ->
        val examIds = examList.map { it.id }.toSet()
        val relevantSubs = examSubs.filter { it.examId in examIds && it.status == ExamSubmissionStatus.COMPLETED }
        val studentSubMap = relevantSubs.groupBy { it.studentId }

        val studentPerfList = mutableListOf<StudentPerfItem>()
        for (student in studentList) {
            val subs = studentSubMap[student.id] ?: emptyList()
            if (subs.isNotEmpty()) {
                val avg = subs.map { sub ->
                    if (sub.percentage > 0) sub.percentage
                    else if (sub.score > 0) sub.score.toDouble()
                    else 0.0
                }.average()
                val latest = subs.maxByOrNull { it.submittedAt.takeIf { s -> s > 0 } ?: 0L }
                studentPerfList.add(
                    StudentPerfItem(
                        student = student,
                        averageScore = avg,
                        examsTakenCount = subs.size,
                        latestExamTitle = latest?.examTitle ?: "",
                        latestExamScore = latest?.percentage ?: (latest?.score?.toDouble() ?: 0.0)
                    )
                )
            }
        }

        val sorted = studentPerfList.sortedByDescending { it.averageScore }
        val top = sorted.filter { it.averageScore >= 80.0 }.take(5).mapIndexed { idx, item -> item.copy(rank = idx + 1) }
        val needsFollowUp = sorted.filter { it.averageScore < 60.0 }.sortedBy { it.averageScore }.take(5)
        val overallAvg = if (studentPerfList.isNotEmpty()) studentPerfList.map { it.averageScore }.average() else 0.0
        val excellent = studentPerfList.count { it.averageScore >= 85.0 }
        val good = studentPerfList.count { it.averageScore in 60.0..84.99 }
        val needsImp = studentPerfList.count { it.averageScore < 60.0 }

        StudentPerformanceData(
            topPerformers = top,
            needsFollowUpStudents = needsFollowUp,
            overallAverage = overallAvg,
            totalGradedStudents = studentPerfList.size,
            excellentCount = excellent,
            goodCount = good,
            needsImprovementCount = needsImp
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), StudentPerformanceData())

    val pendingDashboardActions: StateFlow<List<PendingDashboardAction>> = combine(
        exams,
        students,
        allExamSubmissions
    ) { examList, studentList, examSubs ->
        val actions = mutableListOf<PendingDashboardAction>()
        val activeExams = examList.filter { it.status == ExamStatus.PUBLISHED || it.status == ExamStatus.IN_PROGRESS }

        for (exam in activeExams) {
            val targetStudents = if (exam.classId.isNotBlank()) {
                studentList.filter { it.classId == exam.classId || it.classRoom == exam.classId }
            } else studentList

            for (st in targetStudents) {
                val hasSubmitted = examSubs.any { it.examId == exam.id && it.studentId == st.id && it.status == ExamSubmissionStatus.COMPLETED }
                if (!hasSubmitted) {
                    actions.add(
                        PendingDashboardAction(
                            id = "untaken_${exam.id}_${st.id}",
                            title = "طالب لم يؤدِّ الاختبار: ${st.name}",
                            subtitle = "اختبار: ${exam.title} (${exam.date.ifBlank { "متاح حالياً" }})",
                            type = PendingActionType.UNTAKEN_EXAM,
                            severity = ActionSeverity.WARNING,
                            examId = exam.id,
                            studentId = st.id
                        )
                    )
                }
            }
        }
        actions.take(6)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    val quranStats: StateFlow<QuranDashboardStats> = combine(
        allRecitations,
        repository.getQuranMemorizationPlans()
    ) { recs, plans ->
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val todayRecs = recs.filter { it.date == today }
        val avgScore = if (recs.isNotEmpty()) recs.map { it.score }.average() else 0.0
        val delayed = plans.count { it.status == MemorizationPlanStatus.DELAYED }
        val completed = plans.count { it.status == MemorizationPlanStatus.COMPLETED }
        val active = plans.count { it.status == MemorizationPlanStatus.IN_PROGRESS }

        QuranDashboardStats(
            todaySessionsCount = todayRecs.size,
            totalSessionsCount = recs.size,
            averageScore = avgScore,
            delayedPlansCount = delayed,
            completedPlansCount = completed,
            activePlansCount = active
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), QuranDashboardStats())

    val todayScheduleEvents: StateFlow<List<ScheduleEvent>> = repository.getScheduleEvents(teacherId = teacherId)
        .map { events ->
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            events.filter { it.date == today && !it.isCancelled }.sortedBy { it.startTime }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    val latestNotifications = repository.getNotifications(FirebaseAuth.getInstance().currentUser?.uid)
        .map { it.take(3) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    val recentRecitations = allRecitations
        .map { list -> 
            val uid = teacherId
            if (uid != null) list.filter { it.teacherId == uid || it.teacherId.isEmpty() }.sortedByDescending { it.createdAt }.take(5)
            else list.sortedByDescending { it.createdAt }.take(5)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studentsNeedingFollowUp = followUpItems.map { items ->
        items.map { FollowUpStudent(it.student, it.reason) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingTasks = combine(
        assignments,
        exams
    ) { assignList, examList ->
        val list = mutableListOf<PendingTask>()
        assignList.filter { it.status.name == "PUBLISHED" || it.status.name == "ACTIVE" }.sortedByDescending { it.createdAt }.take(3).forEach {
            list.add(PendingTask(it.id, it.title, "واجب", it.dueDate, "بانتظار التسليم"))
        }
        examList.filter { it.status.name == "PUBLISHED" || it.status.name == "ACTIVE" }.sortedByDescending { it.createdAt }.take(3).forEach {
            list.add(PendingTask(it.id, it.title, "اختبار", it.date, "متاح حالياً"))
        }
        list.take(4)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val announcements = repository.getAnnouncements(FirebaseAuth.getInstance().currentUser?.uid, null, null)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun seedDemoData(onComplete: (Boolean) -> Unit = {}) {
        val uid = try { FirebaseAuth.getInstance().currentUser?.uid ?: "" } catch (e: Exception) { "" }
        viewModelScope.launch {
            _isRefreshing.value = true
            val result = DemoDataSeeder.seedTeacherData(uid, repository, forceSeed = true)
            result.onSuccess {
                refresh()
                _isRefreshing.value = false
                onComplete(true)
            }.onFailure { e ->
                _errorMessage.value = "تعذر تهيئة البيانات: ${e.localizedMessage}"
                _isRefreshing.value = false
                onComplete(false)
            }
        }
    }

    private fun parseDateToMillis(dateStr: String): Long {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            sdf.parse(dateStr)?.time ?: System.currentTimeMillis()
        } catch (e: Exception) {
            System.currentTimeMillis()
        }
    }
}
