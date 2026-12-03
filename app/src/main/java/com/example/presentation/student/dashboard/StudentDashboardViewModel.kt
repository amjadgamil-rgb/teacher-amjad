package com.example.presentation.student.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class StudentDashboardTab(val title: String, val iconName: String) {
    OVERVIEW("الرئيسية", "Home"),
    ASSIGNMENTS("واجباتي", "Assignment"),
    MEMORIZATION("الحفظ", "Book"),
    REVISION("المراجعة", "AutoStories"),
    ATTENDANCE("الحضور", "FactCheck"),
    EXAMS("الاختبارات", "Quiz"),
    RESULTS("نتائجي", "EmojiEvents"),
    MESSAGES("رسائل المعلم", "Forum"),
    REPORT("تقريري", "Analytics")
}

data class StudentAttendanceSummary(
    val presentCount: Int = 0,
    val absentCount: Int = 0,
    val excusedCount: Int = 0,
    val lateCount: Int = 0,
    val totalDays: Int = 0,
    val attendanceRate: Double = 100.0
)

data class StudentPersonalMonthlyReport(
    val studentId: String = "",
    val studentName: String = "",
    val sectionName: String = "",
    val studentNumber: String = "",
    val periodName: String = "أغسطس 2026",
    val presentCount: Int = 0,
    val absentCount: Int = 0,
    val excusedCount: Int = 0,
    val lateCount: Int = 0,
    val attendanceRate: Double = 100.0,
    val memorizationRecordsCount: Int = 0,
    val revisionRecordsCount: Int = 0,
    val latestMemorizations: List<Pair<String, String>> = emptyList(),
    val latestRevisions: List<Pair<String, String>> = emptyList()
)

class StudentDashboardViewModel(private val repository: AppRepository) : ViewModel() {
    private val auth = try { FirebaseAuth.getInstance() } catch (e: Exception) { null }

    val selectedStudentId: StateFlow<String> = com.example.domain.auth.UserRoleManager.activeStudentId

    private val _currentTab = MutableStateFlow(StudentDashboardTab.OVERVIEW)
    val currentTab: StateFlow<StudentDashboardTab> = _currentTab.asStateFlow()

    val allStudents: StateFlow<List<Student>> = repository.getStudents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    val currentStudent: StateFlow<Student?> = combine(allStudents, selectedStudentId) { students, selectedId ->
        com.example.domain.auth.UserRoleManager.resolveActiveStudent(students, selectedId)
    }.flowOn(kotlinx.coroutines.Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), null)

    val studentId: StateFlow<String> = currentStudent.map { it?.id ?: "" }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), "")

    val studentName: StateFlow<String> = currentStudent.map { it?.name ?: "الطالب" }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), "الطالب")

    val studentClassId: StateFlow<String> = currentStudent.map { it?.classId ?: "" }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), "")

    val isQuranStudent: StateFlow<Boolean> = currentStudent.map { it?.isQuranStudent ?: true }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), true)

    val sectionDisplayName: StateFlow<String> = currentStudent.map { 
        it?.sectionDisplayName ?: "حلقة ربيعة بن كعب الأسلمي" 
    }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), "حلقة ربيعة بن كعب الأسلمي")

    // Unread Notifications Count for the current student
    val unreadNotificationsCount: StateFlow<Int> = studentId.flatMapLatest { sId ->
        if (sId.isNotBlank()) {
            repository.getNotifications(sId).map { list -> list.count { !it.isRead } }
        } else {
            flowOf(0)
        }
    }.flowOn(kotlinx.coroutines.Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), 0)

    // Direct Messages between Teacher and this Student
    val studentMessages: StateFlow<List<DirectMessage>> = combine(studentId, isQuranStudent) { sId, isQuran ->
        Pair(sId, if (isQuran) "quran" else "school")
    }.distinctUntilChanged().flatMapLatest { (sId, secId) ->
        if (sId.isNotBlank()) {
            repository.getMessagesForStudent(sId, secId).map { list ->
                list.sortedBy { it.createdAt }
            }
        } else {
            flowOf(emptyList())
        }
    }.flowOn(kotlinx.coroutines.Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    val unreadMessagesCount: StateFlow<Int> = studentMessages.map { list ->
        list.count { !it.isRead && (it.recipientRole.equals("STUDENT", ignoreCase = true) || it.recipientRole.equals("PARENT", ignoreCase = true)) }
    }.flowOn(kotlinx.coroutines.Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), 0)

    // Attendance Records for the current student only
    val attendanceRecords: StateFlow<List<AttendanceRecord>> = studentId.flatMapLatest { sId ->
        if (sId.isNotBlank()) {
            repository.getStudentAttendance(sId).map { records ->
                records.sortedByDescending { it.date }
            }
        } else {
            flowOf(emptyList())
        }
    }.flowOn(kotlinx.coroutines.Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    // Attendance KPI Summary calculated dynamically
    val attendanceSummary: StateFlow<StudentAttendanceSummary> = attendanceRecords.map { records ->
        val present = records.count { it.status == AttendanceStatus.PRESENT }
        val absent = records.count { it.status == AttendanceStatus.ABSENT }
        val excused = records.count { it.status == AttendanceStatus.EXCUSED }
        val late = records.count { it.status == AttendanceStatus.LATE }
        val total = present + absent + excused + late
        val rate = if (total > 0) {
            (present.toDouble() / total.toDouble()) * 100.0
        } else {
            100.0
        }

        StudentAttendanceSummary(
            presentCount = present,
            absentCount = absent,
            excusedCount = excused,
            lateCount = late,
            totalDays = total,
            attendanceRate = rate
        )
    }.flowOn(kotlinx.coroutines.Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), StudentAttendanceSummary())

    // All Quran Recitations for the current student only
    val quranRecitations: StateFlow<List<QuranRecitationRecord>> = studentId.flatMapLatest { sId ->
        if (sId.isNotBlank()) {
            repository.getStudentQuranRecitations(sId).map { records ->
                records.sortedByDescending { it.date }
            }
        } else {
            flowOf(emptyList())
        }
    }.flowOn(kotlinx.coroutines.Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    // Memorization Records (سجل الحفظ) - newest first
    val memorizationRecords: StateFlow<List<QuranRecitationRecord>> = quranRecitations.map { list ->
        list.filter { 
            (it.type == RecitationType.NEW_MEMORIZATION || it.type.name.contains("MEMO", ignoreCase = true))
        }
    }.flowOn(kotlinx.coroutines.Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    // Revision Records (سجل المراجعة) - newest first
    val revisionRecords: StateFlow<List<QuranRecitationRecord>> = quranRecitations.map { list ->
        list.filter { 
            it.type == RecitationType.REVISION
        }
    }.flowOn(kotlinx.coroutines.Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    // Available Exams strictly for this student's class / section
    val availableExams: StateFlow<List<Exam>> = combine(studentClassId, isQuranStudent) { cId, isQuran ->
        Pair(cId, isQuran)
    }.distinctUntilChanged().flatMapLatest { (cId, isQuran) ->
        repository.getExams().map { exams ->
            exams.filter { exam ->
                exam.status == ExamStatus.PUBLISHED && 
                (exam.classId.isBlank() || exam.classId == cId || 
                 (isQuran && exam.classId.contains("quran", ignoreCase = true)) ||
                 (!isQuran && exam.classId.contains("school", ignoreCase = true)))
            }
        }
    }.flowOn(kotlinx.coroutines.Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    // Completed Exam Submissions for this student only
    val completedExamResults: StateFlow<List<ExamSubmission>> = studentId.flatMapLatest { sId ->
        if (sId.isNotBlank()) {
            repository.getStudentExamSubmissions(sId).map { submissions ->
                submissions.sortedByDescending { it.submittedAt }
            }
        } else {
            flowOf(emptyList())
        }
    }.flowOn(kotlinx.coroutines.Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    // Submissions for this student
    val studentSubmissions: Flow<List<Submission>> = studentId.flatMapLatest { sId ->
        if (sId.isNotBlank()) repository.getStudentSubmissions(sId) else flowOf(emptyList())
    }

    // Unread Announcements for current student
    val unreadAnnouncementsCount: StateFlow<Int> = combine(
        studentId.flatMapLatest { sId ->
            if (sId.isNotBlank()) repository.getAnnouncements(null, sId, null) else flowOf(emptyList())
        },
        studentId
    ) { list, sId ->
        list.count { it.status == AnnouncementStatus.PUBLISHED && !it.isReadBy(sId) }
    }.flowOn(kotlinx.coroutines.Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), 0)

    // Available Assignments strictly for this student and section
    val studentAssignments: StateFlow<List<com.example.presentation.student.assignments.StudentAssignmentItem>> = combine(
        repository.getAssignments(),
        studentSubmissions,
        currentStudent
    ) { assignments, submissions, st ->
        if (st == null) return@combine emptyList()
        val subMap = submissions.associateBy { it.assignmentId }
        val isQuran = st.isQuranStudent

        // Filter assignments strictly by Section and Target Student
        val filtered = assignments.filter { assign ->
            (assign.isPublished || assign.isClosed) &&
            (if (isQuran) assign.isQuranAssignment else assign.isSchoolAssignment) &&
            (assign.studentIds.isEmpty() || assign.studentIds.contains(st.id))
        }

        filtered.map { assign ->
            val sub = subMap[assign.id]
            val status = when {
                sub == null -> SubmissionStatus.NOT_SUBMITTED
                sub.status == SubmissionStatus.GRADED -> SubmissionStatus.GRADED
                sub.status == SubmissionStatus.SUBMITTED -> SubmissionStatus.SUBMITTED
                sub.status == SubmissionStatus.LATE -> SubmissionStatus.LATE
                sub.status == SubmissionStatus.IN_PROGRESS -> SubmissionStatus.IN_PROGRESS
                else -> SubmissionStatus.NOT_SUBMITTED
            }
            com.example.presentation.student.assignments.StudentAssignmentItem(
                assignment = assign,
                submission = sub,
                studentStatus = status,
                score = sub?.score,
                feedback = sub?.feedback ?: sub?.notes ?: ""
            )
        }
    }.flowOn(kotlinx.coroutines.Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    // Personal Monthly Report (📊 تقريري)
    val personalReport: StateFlow<StudentPersonalMonthlyReport> = combine(
        currentStudent,
        attendanceSummary,
        memorizationRecords,
        revisionRecords
    ) { student, attSummary, memRecords, revRecords ->
        val stName = student?.name ?: "الطالب"
        val stSection = student?.sectionDisplayName ?: "حلقة ربيعة بن كعب الأسلمي"
        val stNumber = student?.studentNumber ?: ""

        val validMem = memRecords.filter { it.notes.isNotBlank() && it.notes != "لا يوجد" }
        val validRev = revRecords.filter { it.notes.isNotBlank() && it.notes != "لا يوجد" }

        val latestMem = memRecords.take(8).map { 
            Pair(it.date, if (it.surah.isNotBlank()) "سورة ${it.surah} من الآية ${it.fromAyah} إلى ${it.toAyah}" else it.notes)
        }

        val latestRev = revRecords.take(8).map { 
            Pair(it.date, if (it.surah.isNotBlank()) "سورة ${it.surah} من الآية ${it.fromAyah} إلى ${it.toAyah}" else it.notes)
        }

        StudentPersonalMonthlyReport(
            studentId = student?.id ?: "",
            studentName = stName,
            sectionName = stSection,
            studentNumber = stNumber,
            periodName = "أغسطس 2026",
            presentCount = attSummary.presentCount,
            absentCount = attSummary.absentCount,
            excusedCount = attSummary.excusedCount,
            lateCount = attSummary.lateCount,
            attendanceRate = attSummary.attendanceRate,
            memorizationRecordsCount = validMem.size,
            revisionRecordsCount = validRev.size,
            latestMemorizations = latestMem,
            latestRevisions = latestRev
        )
    }.flowOn(kotlinx.coroutines.Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), StudentPersonalMonthlyReport())

    fun selectTab(tab: StudentDashboardTab) {
        _currentTab.value = tab
        if (tab == StudentDashboardTab.MESSAGES) {
            markStudentMessagesRead()
        }
    }

    fun selectStudent(sId: String) {
        com.example.domain.auth.UserRoleManager.setActiveStudentId(sId)
    }

    fun markStudentMessagesRead() {
        val st = currentStudent.value ?: return
        val secId = if (st.isQuranStudent) "quran" else "school"
        val convId = "conv_${secId}_${st.id}"
        viewModelScope.launch {
            try {
                repository.markMessagesAsRead(convId, "STUDENT")
                studentMessages.value.map { it.conversationId }.distinct().forEach { cid ->
                    if (cid.isNotBlank()) repository.markMessagesAsRead(cid, "STUDENT")
                }
            } catch (e: Exception) {}
        }
    }

    fun sendReplyToTeacher(bodyText: String) {
        val cleanText = bodyText.trim()
        if (cleanText.isBlank()) return
        val st = currentStudent.value ?: return
        val secId = if (st.isQuranStudent) "quran" else "school"
        val convId = studentMessages.value.lastOrNull()?.conversationId?.ifBlank { null } ?: "conv_${secId}_${st.id}"
        val now = System.currentTimeMillis()
        val sdfDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        val sdfTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())

        val msg = DirectMessage(
            id = java.util.UUID.randomUUID().toString(),
            conversationId = convId,
            sectionId = secId,
            senderId = st.id,
            senderName = st.name,
            senderRole = "STUDENT",
            recipientId = st.teacherId.ifBlank { "amjad_teacher_default" },
            recipientName = "الأستاذ أمجد",
            recipientRole = "TEACHER",
            studentId = st.id,
            studentName = st.name,
            title = "رد من الطالب ${st.name}",
            body = cleanText,
            category = MessageCategory.GENERAL,
            priority = MessagePriority.NORMAL,
            isRead = false,
            date = sdfDate.format(java.util.Date(now)),
            time = sdfTime.format(java.util.Date(now)),
            createdAt = now
        )
        viewModelScope.launch {
            try {
                repository.sendMessage(msg)
            } catch (e: Exception) {}
        }
    }

    init {
        viewModelScope.launch {
            val uid = auth?.currentUser?.uid ?: ""
            if (uid.isNotBlank() && com.example.domain.auth.UserRoleManager.activeStudentId.value.isBlank()) {
                val student = repository.getStudentById(uid).firstOrNull()
                if (student != null) {
                    com.example.domain.auth.UserRoleManager.setActiveStudentId(student.id)
                }
            }
        }
    }
}
