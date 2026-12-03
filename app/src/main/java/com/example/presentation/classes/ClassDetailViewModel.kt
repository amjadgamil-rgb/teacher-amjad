package com.example.presentation.classes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import com.example.presentation.reports.StudentEvaluationLevel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

enum class ClassStudentSortOption(val title: String) {
    NAME("الاسم أبجدياً"),
    COMPOSITE_SCORE_DESC("المعدل العام (الأعلى)"),
    ATTENDANCE_DESC("نسبة الحضور (الأعلى)"),
    EXAM_SCORE_DESC("درجات الاختبارات (الأعلى)"),
    ASSIGNMENT_SCORE_DESC("درجات الواجبات (الأعلى)"),
    RECITATION_SCORE_DESC("درجات التسميع (الأعلى)"),
    NEEDS_FOLLOW_UP("يحتاجون لمتابعة أولاً")
}

data class StudentPerformanceItem(
    val student: Student,
    val compositeScore: Float = 0f,
    val evaluationLevel: StudentEvaluationLevel = StudentEvaluationLevel.ACCEPTABLE,
    val attendanceRate: Float = 0f,
    val totalAttendanceDays: Int = 0,
    val presentDays: Int = 0,
    val absentDays: Int = 0,
    val lateDays: Int = 0,
    val excusedDays: Int = 0,
    val examAvg: Float = 0f,
    val examsCount: Int = 0,
    val assignmentAvg: Float = 0f,
    val assignmentsSubmittedCount: Int = 0,
    val recitationAvg: Float = 0f,
    val recitationsCount: Int = 0,
    val memorizedAyahs: Int = 0,
    val followUpReasons: List<String> = emptyList()
)

data class ClassAssignmentItem(
    val assignment: Assignment,
    val totalClassStudents: Int,
    val submittedCount: Int,
    val pendingCount: Int,
    val avgScore: Float
)

data class ClassExamItem(
    val exam: Exam,
    val totalClassStudents: Int,
    val participantsCount: Int,
    val avgScore: Float
)

data class ClassAttendanceSummary(
    val todayPresent: Int = 0,
    val todayAbsent: Int = 0,
    val todayLate: Int = 0,
    val todayExcused: Int = 0,
    val todayRate: Float = 0f,
    val overallAttendanceRate: Float = 0f
)

data class ClassQuranSummary(
    val totalRecitationsCount: Int = 0,
    val avgRecitationScore: Float = 0f,
    val totalMemorizedAyahs: Int = 0,
    val studentsNeedingReviewCount: Int = 0
)

data class ClassOverallStats(
    val totalStudents: Int = 0,
    val overallAverage: Float = 0f,
    val attendanceRate: Float = 0f,
    val examAvg: Float = 0f,
    val assignmentAvg: Float = 0f,
    val recitationAvg: Float = 0f,
    val assignmentCompletionRate: Float = 0f,
    val totalMemorizedAyahs: Int = 0,
    val needsSupportCount: Int = 0
)

class ClassDetailViewModel(
    private val repository: AppRepository
) : ViewModel() {

    private val _classId = MutableStateFlow<String>("")
    val classId: StateFlow<String> = _classId

    fun loadClass(id: String) {
        _classId.value = id
    }

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _studentSearchQuery = MutableStateFlow("")
    val studentSearchQuery: StateFlow<String> = _studentSearchQuery

    private val _sortOption = MutableStateFlow(ClassStudentSortOption.COMPOSITE_SCORE_DESC)
    val sortOption: StateFlow<ClassStudentSortOption> = _sortOption

    val currentClassRoom: StateFlow<ClassRoom?> = _classId.flatMapLatest { id ->
        if (id.isBlank()) flowOf(null) else {
            combine(
                repository.getClassRoomById(id),
                repository.getClassRooms()
            ) { directClass, allList ->
                directClass ?: allList.find { it.id == id }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allClasses: StateFlow<List<ClassRoom>> = repository.getClassRooms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allStudents: StateFlow<List<Student>> = repository.getStudents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val allAssignments: StateFlow<List<Assignment>> = repository.getAssignments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val allSubmissions: StateFlow<List<Submission>> = repository.getAllSubmissions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val allExams: StateFlow<List<Exam>> = repository.getExams()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val allExamSubmissions: StateFlow<List<ExamSubmission>> = repository.getAllExamSubmissions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val allAttendance: StateFlow<List<AttendanceRecord>> = repository.getAllAttendanceRecords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val allQuranRecitations: StateFlow<List<QuranRecitationRecord>> = repository.getQuranRecitations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Class Students filtered
    val classStudents: StateFlow<List<Student>> = combine(
        allStudents,
        currentClassRoom,
        _classId
    ) { students, cls, cId ->
        val clsName = cls?.name ?: ""
        students.filter { it.classId == cId || (cId.isNotBlank() && it.classRoom == cId) || (clsName.isNotBlank() && it.classRoom == clsName) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Students eligible to be added to this class
    val availableStudentsToAdd: StateFlow<List<Student>> = combine(
        allStudents,
        classStudents
    ) { all, current ->
        val currentIds = current.map { it.id }.toSet()
        all.filter { !currentIds.contains(it.id) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Calculated Performance for each student in this class
    val studentPerformances: StateFlow<List<StudentPerformanceItem>> = combine(
        classStudents,
        allExamSubmissions,
        allSubmissions,
        allAttendance,
        allQuranRecitations
    ) { students, examSubs, assignSubs, attList, recitations ->
        students.map { student ->
            val sId = student.id

            // Exams
            val sExams = examSubs.filter { it.studentId == sId }
            val examAvg = if (sExams.isNotEmpty()) sExams.map { it.score.toDouble() }.average().toFloat() else 0f

            // Assignments
            val sAssigns = assignSubs.filter { it.studentId == sId && it.score != null }
            val assignAvg = if (sAssigns.isNotEmpty()) sAssigns.mapNotNull { it.score?.toDouble() }.average().toFloat() else 0f

            // Attendance
            val sAtt = attList.filter { it.studentId == sId }
            val totalAtt = sAtt.size
            val presentCount = sAtt.count { it.status == AttendanceStatus.PRESENT }
            val lateCount = sAtt.count { it.status == AttendanceStatus.LATE }
            val excusedCount = sAtt.count { it.status == AttendanceStatus.EXCUSED }
            val absentCount = sAtt.count { it.status == AttendanceStatus.ABSENT }
            val attRate = if (totalAtt > 0) {
                ((presentCount + (lateCount * 0.5f) + (excusedCount * 0.8f)) / totalAtt.toFloat()) * 100f
            } else 100f

            // Quran
            val sQuran = recitations.filter { it.studentId == sId }
            val quranAvg = if (sQuran.isNotEmpty()) sQuran.map { it.score.toDouble() }.average().toFloat() else 0f
            val totalAyahs = sQuran.sumOf { it.ayahsCount }

            // Weighted composite: 40% exams, 25% homework, 25% quran, 10% attendance
            var weightSum = 0f
            var scoreSum = 0f
            if (sExams.isNotEmpty()) {
                scoreSum += examAvg * 0.40f
                weightSum += 0.40f
            }
            if (sAssigns.isNotEmpty()) {
                scoreSum += assignAvg * 0.25f
                weightSum += 0.25f
            }
            if (sQuran.isNotEmpty()) {
                scoreSum += quranAvg * 0.25f
                weightSum += 0.25f
            }
            if (totalAtt > 0) {
                scoreSum += attRate * 0.10f
                weightSum += 0.10f
            }

            val composite = if (weightSum > 0f) scoreSum / weightSum else 0f

            val level = when {
                composite >= 90f -> StudentEvaluationLevel.EXCELLENT
                composite >= 80f -> StudentEvaluationLevel.VERY_GOOD
                composite >= 70f -> StudentEvaluationLevel.GOOD
                composite >= 60f -> StudentEvaluationLevel.ACCEPTABLE
                else -> StudentEvaluationLevel.NEEDS_FOLLOW_UP
            }

            // Follow-up reasons
            val reasons = mutableListOf<String>()
            if (sExams.isNotEmpty() && examAvg < 60f) reasons.add("ضعف نتائج الاختبارات (${examAvg.toInt()}%)")
            if (totalAtt > 2 && attRate < 75f) reasons.add("تكرار الغياب والتأخر (${attRate.toInt()}%)")
            if (sAssigns.isNotEmpty() && assignAvg < 60f) reasons.add("انخفاض درجات الواجبات")
            if (sQuran.isNotEmpty() && quranAvg < 65f) reasons.add("أخطاء في التسميع ويحتاج مراجعة")
            if (composite > 0f && composite < 60f && reasons.isEmpty()) reasons.add("مستوى عام يحتاج للمتابعة")

            StudentPerformanceItem(
                student = student,
                compositeScore = composite,
                evaluationLevel = level,
                attendanceRate = attRate,
                totalAttendanceDays = totalAtt,
                presentDays = presentCount,
                absentDays = absentCount,
                lateDays = lateCount,
                excusedDays = excusedCount,
                examAvg = examAvg,
                examsCount = sExams.size,
                assignmentAvg = assignAvg,
                assignmentsSubmittedCount = sAssigns.size,
                recitationAvg = quranAvg,
                recitationsCount = sQuran.size,
                memorizedAyahs = totalAyahs,
                followUpReasons = reasons
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered & Sorted Student Performance List
    val filteredStudentPerformances: StateFlow<List<StudentPerformanceItem>> = combine(
        studentPerformances,
        _studentSearchQuery,
        _sortOption
    ) { list, query, sort ->
        val filtered = if (query.isBlank()) list else {
            list.filter { it.student.name.contains(query, ignoreCase = true) || it.student.studentNumber.contains(query) }
        }
        when (sort) {
            ClassStudentSortOption.NAME -> filtered.sortedBy { it.student.name }
            ClassStudentSortOption.COMPOSITE_SCORE_DESC -> filtered.sortedByDescending { it.compositeScore }
            ClassStudentSortOption.ATTENDANCE_DESC -> filtered.sortedByDescending { it.attendanceRate }
            ClassStudentSortOption.EXAM_SCORE_DESC -> filtered.sortedByDescending { it.examAvg }
            ClassStudentSortOption.ASSIGNMENT_SCORE_DESC -> filtered.sortedByDescending { it.assignmentAvg }
            ClassStudentSortOption.RECITATION_SCORE_DESC -> filtered.sortedByDescending { it.recitationAvg }
            ClassStudentSortOption.NEEDS_FOLLOW_UP -> filtered.sortedWith(
                compareByDescending<StudentPerformanceItem> { it.followUpReasons.isNotEmpty() }
                    .thenBy { it.compositeScore }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Overall Class Statistics
    val classStats: StateFlow<ClassOverallStats> = studentPerformances.map { list ->
        if (list.isEmpty()) {
            ClassOverallStats()
        } else {
            val total = list.size
            val avgComposite = list.filter { it.compositeScore > 0f }.map { it.compositeScore.toDouble() }
                .let { if (it.isNotEmpty()) it.average().toFloat() else 0f }
            val avgAtt = list.filter { it.totalAttendanceDays > 0 }.map { it.attendanceRate.toDouble() }
                .let { if (it.isNotEmpty()) it.average().toFloat() else 100f }
            val avgExam = list.filter { it.examsCount > 0 }.map { it.examAvg.toDouble() }
                .let { if (it.isNotEmpty()) it.average().toFloat() else 0f }
            val avgAssign = list.filter { it.assignmentsSubmittedCount > 0 }.map { it.assignmentAvg.toDouble() }
                .let { if (it.isNotEmpty()) it.average().toFloat() else 0f }
            val avgQuran = list.filter { it.recitationsCount > 0 }.map { it.recitationAvg.toDouble() }
                .let { if (it.isNotEmpty()) it.average().toFloat() else 0f }
            val totalAyahs = list.sumOf { it.memorizedAyahs }
            val needsSupport = list.count { it.followUpReasons.isNotEmpty() || it.evaluationLevel == StudentEvaluationLevel.NEEDS_FOLLOW_UP }

            ClassOverallStats(
                totalStudents = total,
                overallAverage = avgComposite,
                attendanceRate = avgAtt,
                examAvg = avgExam,
                assignmentAvg = avgAssign,
                recitationAvg = avgQuran,
                assignmentCompletionRate = if (total > 0) (list.count { it.assignmentsSubmittedCount > 0 }.toFloat() / total.toFloat()) * 100f else 0f,
                totalMemorizedAyahs = totalAyahs,
                needsSupportCount = needsSupport
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ClassOverallStats())

    // Class Assignments
    val classAssignments: StateFlow<List<ClassAssignmentItem>> = combine(
        allAssignments,
        allSubmissions,
        classStudents,
        currentClassRoom,
        _classId
    ) { assigns, subs, students, cls, cId ->
        val clsName = cls?.name ?: ""
        val classAssigns = assigns.filter { 
            it.classId == cId || it.classRoom == cId || (clsName.isNotBlank() && it.classRoom == clsName) || it.classRoom.isBlank()
        }
        val studentIds = students.map { it.id }.toSet()
        val totalStudents = students.size

        classAssigns.map { assign ->
            val assignSubs = subs.filter { it.assignmentId == assign.id && studentIds.contains(it.studentId) }
            val submitted = assignSubs.count { it.status == SubmissionStatus.SUBMITTED || it.status == SubmissionStatus.GRADED }
            val pending = (totalStudents - submitted).coerceAtLeast(0)
            val avg = if (assignSubs.any { it.score != null }) {
                assignSubs.mapNotNull { it.score?.toDouble() }.average().toFloat()
            } else 0f

            ClassAssignmentItem(
                assignment = assign,
                totalClassStudents = totalStudents,
                submittedCount = submitted,
                pendingCount = pending,
                avgScore = avg
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Class Exams
    val classExams: StateFlow<List<ClassExamItem>> = combine(
        allExams,
        allExamSubmissions,
        classStudents,
        currentClassRoom,
        _classId
    ) { exams, subs, students, cls, cId ->
        val clsName = cls?.name ?: ""
        val classExamsList = exams.filter { 
            it.classId == cId || it.classRoom == cId || (clsName.isNotBlank() && it.classRoom == clsName) || it.classRoom.isBlank()
        }
        val studentIds = students.map { it.id }.toSet()
        val totalStudents = students.size

        classExamsList.map { exam ->
            val examSubs = subs.filter { it.examId == exam.id && studentIds.contains(it.studentId) }
            val participants = examSubs.size
            val avg = if (examSubs.isNotEmpty()) {
                examSubs.map { it.score.toDouble() }.average().toFloat()
            } else 0f

            ClassExamItem(
                exam = exam,
                totalClassStudents = totalStudents,
                participantsCount = participants,
                avgScore = avg
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Today & Overall Attendance
    val classAttendanceSummary: StateFlow<ClassAttendanceSummary> = combine(
        allAttendance,
        classStudents
    ) { attList, students ->
        val todayStr = SimpleDateFormat("yyyy/MM/dd", Locale.ENGLISH).format(Date())
        val studentIds = students.map { it.id }.toSet()
        val classAtt = attList.filter { studentIds.contains(it.studentId) }
        val todayAtt = classAtt.filter { it.date == todayStr }

        val pres = todayAtt.count { it.status == AttendanceStatus.PRESENT }
        val abs = todayAtt.count { it.status == AttendanceStatus.ABSENT }
        val lat = todayAtt.count { it.status == AttendanceStatus.LATE }
        val exc = todayAtt.count { it.status == AttendanceStatus.EXCUSED }
        val todayTotal = todayAtt.size
        val todayRate = if (todayTotal > 0) {
            ((pres + (lat * 0.5f) + (exc * 0.8f)) / todayTotal.toFloat()) * 100f
        } else 0f

        val overallTotal = classAtt.size
        val overallRate = if (overallTotal > 0) {
            val p = classAtt.count { it.status == AttendanceStatus.PRESENT }
            val l = classAtt.count { it.status == AttendanceStatus.LATE }
            val e = classAtt.count { it.status == AttendanceStatus.EXCUSED }
            ((p + (l * 0.5f) + (e * 0.8f)) / overallTotal.toFloat()) * 100f
        } else 100f

        ClassAttendanceSummary(
            todayPresent = pres,
            todayAbsent = abs,
            todayLate = lat,
            todayExcused = exc,
            todayRate = todayRate,
            overallAttendanceRate = overallRate
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ClassAttendanceSummary())

    // Quran Summary for Class
    val classQuranSummary: StateFlow<ClassQuranSummary> = combine(
        allQuranRecitations,
        classStudents
    ) { recitations, students ->
        val studentIds = students.map { it.id }.toSet()
        val classRecs = recitations.filter { studentIds.contains(it.studentId) }
        val count = classRecs.size
        val avgScore = if (classRecs.isNotEmpty()) classRecs.map { it.score.toDouble() }.average().toFloat() else 0f
        val ayahs = classRecs.sumOf { it.ayahsCount }
        val needingReview = classRecs.filter { it.score < 70 }.map { it.studentId }.distinct().size

        ClassQuranSummary(
            totalRecitationsCount = count,
            avgRecitationScore = avgScore,
            totalMemorizedAyahs = ayahs,
            studentsNeedingReviewCount = needingReview
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ClassQuranSummary())

    // Performance Evolution (Dates vs Avg Score)
    val evolutionPoints: StateFlow<List<Pair<String, Float>>> = combine(
        allExamSubmissions,
        allQuranRecitations,
        classStudents
    ) { examSubs, recs, students ->
        val studentIds = students.map { it.id }.toSet()
        val classExamSubs = examSubs.filter { studentIds.contains(it.studentId) && it.submittedAt > 0 }
        val classRecs = recs.filter { studentIds.contains(it.studentId) && it.date.isNotBlank() }

        val dateScores = mutableMapOf<String, MutableList<Float>>()
        val sdf = SimpleDateFormat("MM/dd", Locale.ENGLISH)

        classExamSubs.forEach { sub ->
            val dStr = sdf.format(Date(sub.submittedAt))
            dateScores.getOrPut(dStr) { mutableListOf() }.add(sub.score.toFloat())
        }
        classRecs.forEach { rec ->
            val dStr = if (rec.date.length >= 5) rec.date.takeLast(5) else rec.date
            dateScores.getOrPut(dStr) { mutableListOf() }.add(rec.score.toFloat())
        }

        dateScores.mapValues { it.value.average().toFloat() }
            .toList()
            .takeLast(7)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topStudents: StateFlow<List<StudentPerformanceItem>> = studentPerformances.map { list ->
        list.filter { it.compositeScore >= 80f }
            .sortedByDescending { it.compositeScore }
            .take(5)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studentsNeedingSupport: StateFlow<List<StudentPerformanceItem>> = studentPerformances.map { list ->
        list.filter { it.followUpReasons.isNotEmpty() || it.evaluationLevel == StudentEvaluationLevel.NEEDS_FOLLOW_UP }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setStudentSearchQuery(query: String) {
        _studentSearchQuery.value = query
    }

    fun setSortOption(option: ClassStudentSortOption) {
        _sortOption.value = option
    }

    fun addStudentToClass(student: Student) {
        val cls = currentClassRoom.value ?: return
        viewModelScope.launch {
            try {
                _isLoading.value = true
                repository.updateStudent(
                    student.copy(
                        classId = cls.id,
                        classRoom = cls.name
                    )
                )
                _error.value = null
            } catch (e: Exception) {
                _error.value = e.message ?: "حدث خطأ أثناء إضافة الطالب للفصل"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun removeStudentFromClass(student: Student) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                repository.updateStudent(
                    student.copy(
                        classId = "",
                        classRoom = ""
                    )
                )
                _error.value = null
            } catch (e: Exception) {
                _error.value = e.message ?: "حدث خطأ أثناء إزالة الطالب من الفصل"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun transferStudentToClass(student: Student, targetClass: ClassRoom) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                repository.updateStudent(
                    student.copy(
                        classId = targetClass.id,
                        classRoom = targetClass.name
                    )
                )
                _error.value = null
            } catch (e: Exception) {
                _error.value = e.message ?: "حدث خطأ أثناء نقل الطالب للفصل"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateClass(name: String, grade: String, description: String, academicYear: String, status: ClassStatus) {
        val current = currentClassRoom.value ?: return
        if (name.isBlank()) {
            _error.value = "يرجى كتابة اسم الفصل"
            return
        }
        viewModelScope.launch {
            try {
                _isLoading.value = true
                val updated = current.copy(
                    name = name.trim(),
                    grade = grade.trim(),
                    description = description.trim(),
                    academicYear = academicYear.trim(),
                    status = status
                )
                repository.updateClassRoom(updated)
                _error.value = null
            } catch (e: Exception) {
                _error.value = e.message ?: "حدث خطأ أثناء حفظ التعديلات"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun toggleStatus() {
        val current = currentClassRoom.value ?: return
        val newStatus = if (current.status == ClassStatus.ACTIVE) ClassStatus.INACTIVE else ClassStatus.ACTIVE
        viewModelScope.launch {
            try {
                _isLoading.value = true
                repository.updateClassRoom(current.copy(status = newStatus))
                _error.value = null
            } catch (e: Exception) {
                _error.value = e.message ?: "حدث خطأ أثناء تغيير حالة الفصل"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteClass(onSuccess: () -> Unit) {
        val current = currentClassRoom.value ?: return
        viewModelScope.launch {
            try {
                _isLoading.value = true
                repository.deleteClassRoom(current.id)
                _error.value = null
                onSuccess()
            } catch (e: Exception) {
                _error.value = e.message ?: "حدث خطأ أثناء حذف الفصل"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearError() {
        _error.value = null
    }
}
