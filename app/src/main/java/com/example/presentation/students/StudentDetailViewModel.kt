package com.example.presentation.students

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class StudentProfileTab(val title: String) {
    OVERVIEW("نظرة عامة"),
    ATTENDANCE("الحضور"),
    RECITATION("التسميع"),
    EXAMS("الاختبارات"),
    ASSIGNMENTS("الواجبات"),
    NOTES("الملاحظات")
}

data class ActivityTimelineItem(
    val id: String,
    val title: String,
    val description: String,
    val dateText: String,
    val timestamp: Long,
    val type: ActivityType,
    val scoreText: String? = null,
    val isPositive: Boolean = true
)

enum class ActivityType {
    ATTENDANCE, RECITATION, EXAM, ASSIGNMENT, NOTE
}

data class FollowUpAlertItem(
    val id: String,
    val title: String,
    val description: String,
    val severity: AlertSeverity,
    val category: String
)

enum class AlertSeverity {
    WARNING, DANGER, INFO
}

class StudentDetailViewModel(private val repository: AppRepository) : ViewModel() {
    private val _student = MutableStateFlow<Student?>(null)
    val student: StateFlow<Student?> = _student.asStateFlow()

    private val _classRoom = MutableStateFlow<ClassRoom?>(null)
    val classRoom: StateFlow<ClassRoom?> = _classRoom.asStateFlow()

    private val _selectedTab = MutableStateFlow(StudentProfileTab.OVERVIEW)
    val selectedTab: StateFlow<StudentProfileTab> = _selectedTab.asStateFlow()

    private val _assignments = MutableStateFlow<List<Assignment>>(emptyList())
    val assignments: StateFlow<List<Assignment>> = _assignments.asStateFlow()

    private val _submissions = MutableStateFlow<List<Submission>>(emptyList())
    val submissions: StateFlow<List<Submission>> = _submissions.asStateFlow()

    private val _exams = MutableStateFlow<List<Exam>>(emptyList())
    val exams: StateFlow<List<Exam>> = _exams.asStateFlow()

    private val _examSubmissions = MutableStateFlow<List<ExamSubmission>>(emptyList())
    val examSubmissions: StateFlow<List<ExamSubmission>> = _examSubmissions.asStateFlow()

    private val _attendanceRecords = MutableStateFlow<List<AttendanceRecord>>(emptyList())
    val attendanceRecords: StateFlow<List<AttendanceRecord>> = _attendanceRecords.asStateFlow()

    private val _quranRecitations = MutableStateFlow<List<QuranRecitationRecord>>(emptyList())
    val quranRecitations: StateFlow<List<QuranRecitationRecord>> = _quranRecitations.asStateFlow()

    private val _quranPlans = MutableStateFlow<List<QuranMemorizationPlan>>(emptyList())
    val quranPlans: StateFlow<List<QuranMemorizationPlan>> = _quranPlans.asStateFlow()

    private val _studentNotes = MutableStateFlow<List<StudentNote>>(emptyList())
    val studentNotes: StateFlow<List<StudentNote>> = _studentNotes.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isActionLoading = MutableStateFlow(false)
    val isActionLoading: StateFlow<Boolean> = _isActionLoading.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun selectTab(tab: StudentProfileTab) {
        _selectedTab.value = tab
    }

    fun loadStudent(id: String) {
        if (id.isBlank()) return
        _isLoading.value = true
        _error.value = null

        // 1. Fetch Student profile
        viewModelScope.launch {
            try {
                repository.getStudentById(id).collect { s ->
                    _student.value = s
                    if (s != null && s.classId.isNotBlank()) {
                        repository.getClassRoomById(s.classId).collect { c ->
                            _classRoom.value = c
                        }
                    }
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                _error.value = "فشل في تحميل بيانات الطالب"
                _isLoading.value = false
            }
        }

        // 2. Fetch Assignments & Submissions
        viewModelScope.launch {
            combine(
                _student,
                repository.getAssignments(),
                repository.getStudentSubmissions(id)
            ) { s, allAssignments, studentSubs ->
                if (s == null) {
                    _assignments.value = emptyList()
                    _submissions.value = emptyList()
                } else {
                    _assignments.value = allAssignments.filter {
                        it.grade == s.grade || it.classId == s.classId || it.classId == s.classRoom ||
                        it.studentIds.contains(s.id) || it.studentIds.isEmpty()
                    }.sortedByDescending { it.createdAt }
                    _submissions.value = studentSubs.sortedByDescending { it.submittedAt }
                }
            }.collect()
        }

        // 3. Fetch Exams & Exam Submissions
        viewModelScope.launch {
            combine(
                _student,
                repository.getExams(),
                repository.getStudentExamSubmissions(id)
            ) { s, allExams, subs ->
                if (s == null) {
                    _exams.value = emptyList()
                    _examSubmissions.value = emptyList()
                } else {
                    _exams.value = allExams.filter {
                        it.grade == s.grade || it.classId == s.classId || it.classRoom == s.classRoom
                    }.sortedByDescending { it.createdAt }
                    _examSubmissions.value = subs.sortedByDescending { it.submittedAt.takeIf { t -> t > 0 } ?: it.startedAt }
                }
            }.collect()
        }

        // 4. Fetch Attendance records for this student
        viewModelScope.launch {
            repository.getStudentAttendance(id).collect { records ->
                _attendanceRecords.value = records.sortedWith(
                    compareByDescending<AttendanceRecord> { it.date }.thenByDescending { it.createdAt }
                )
            }
        }

        // 5. Fetch Quran Recitations & Plans
        viewModelScope.launch {
            repository.getStudentQuranRecitations(id).collect { recs ->
                _quranRecitations.value = recs.sortedWith(
                    compareByDescending<QuranRecitationRecord> { it.date }.thenByDescending { it.createdAt }
                )
            }
        }

        viewModelScope.launch {
            repository.getStudentQuranPlans(id).collect { plans ->
                _quranPlans.value = plans.sortedByDescending { it.createdAt }
            }
        }

        // 6. Fetch Student Notes
        viewModelScope.launch {
            repository.getStudentNotes(id).collect { notes ->
                _studentNotes.value = notes.sortedByDescending { it.createdAt }
            }
        }
    }

    // --- Derived Timeline & Alerts ---

    val activityTimeline: StateFlow<List<ActivityTimelineItem>> = combine(
        _attendanceRecords,
        _quranRecitations,
        _examSubmissions,
        _submissions,
        _studentNotes
    ) { attList, recList, examSubs, assignSubs, notesList ->
        val items = mutableListOf<ActivityTimelineItem>()
        val sdfDate = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())
        val sdfTime = SimpleDateFormat("HH:mm", Locale.getDefault())

        // Attendance records
        attList.take(10).forEach { att ->
            val statusText = when (att.status) {
                AttendanceStatus.PRESENT -> "حاضر"
                AttendanceStatus.ABSENT -> "غائب"
                AttendanceStatus.LATE -> "متأخر"
                AttendanceStatus.EXCUSED -> "غائب بعذر"
            }
            val time = if (att.createdAt > 0L) att.createdAt else parseDateToTimestamp(att.date)
            items.add(
                ActivityTimelineItem(
                    id = "att_${att.id}",
                    title = "تسجيل حضور: $statusText",
                    description = if (att.note.isNotBlank()) "ملاحظة: ${att.note}" else "سجل الحضور اليومي",
                    dateText = "${att.date} ${att.checkInTime}".trim(),
                    timestamp = time,
                    type = ActivityType.ATTENDANCE,
                    scoreText = statusText,
                    isPositive = att.status == AttendanceStatus.PRESENT
                )
            )
        }

        // Recitation records
        recList.take(10).forEach { rec ->
            val time = if (rec.createdAt > 0L) rec.createdAt else parseDateToTimestamp(rec.date)
            items.add(
                ActivityTimelineItem(
                    id = "rec_${rec.id}",
                    title = "جلسة تسميع: ${rec.effectiveSurahName} (الآيات ${rec.fromAyah}-${rec.toAyah})",
                    description = "النوع: ${rec.type.displayName} - الأخطاء: ${rec.totalErrors}",
                    dateText = rec.date,
                    timestamp = time,
                    type = ActivityType.RECITATION,
                    scoreText = "${rec.score}%",
                    isPositive = rec.score >= 80
                )
            )
        }

        // Exam Submissions
        examSubs.take(10).forEach { sub ->
            val time = if (sub.submittedAt > 0L) sub.submittedAt else sub.startedAt
            val exam = _exams.value.find { it.id == sub.examId }
            items.add(
                ActivityTimelineItem(
                    id = "exam_${sub.id}",
                    title = "إجراء اختبار: ${exam?.title?.ifBlank { "اختبار" } ?: "اختبار"}",
                    description = if (sub.status == ExamSubmissionStatus.COMPLETED) "تم التصحيح بنجاح" else "قيد المراجعة",
                    dateText = if (time > 0L) sdfDate.format(Date(time)) else "",
                    timestamp = time,
                    type = ActivityType.EXAM,
                    scoreText = "${sub.score} / ${sub.maxScore} (${sub.percentage.toInt()}%)",
                    isPositive = sub.percentage >= 70
                )
            )
        }

        // Assignment Submissions
        assignSubs.take(10).forEach { sub ->
            val time = if (sub.submittedAt > 0L) sub.submittedAt else sub.gradedAt
            val assign = _assignments.value.find { it.id == sub.assignmentId }
            val assignTitle = assign?.title?.ifBlank { "واجب مدرسي" } ?: "واجب مدرسي"
            val scoreStr = if (sub.score != null) "${sub.score} / ${assign?.effectiveMaxScore ?: 10}" else "تم التسليم"
            items.add(
                ActivityTimelineItem(
                    id = "sub_${sub.id}",
                    title = if (sub.status == SubmissionStatus.GRADED) "تم تصحيح واجب: $assignTitle" else "تسليم واجب: $assignTitle",
                    description = if (sub.isLate) "تسليم متأخر" else if (sub.shortRating.isNotBlank()) "التقدير: ${sub.shortRating}" else "تسليم مكتمل",
                    dateText = if (time > 0L) sdfDate.format(Date(time)) else "",
                    timestamp = time,
                    type = ActivityType.ASSIGNMENT,
                    scoreText = scoreStr,
                    isPositive = sub.score?.let { it >= 7 } ?: !sub.isLate
                )
            )
        }

        // Notes
        notesList.take(10).forEach { note ->
            val time = if (note.createdAt > 0L) note.createdAt else parseDateToTimestamp(note.date)
            items.add(
                ActivityTimelineItem(
                    id = "note_${note.id}",
                    title = "ملاحظة من ${note.teacherName.ifBlank { "الأستاذ" }}",
                    description = note.effectiveText,
                    dateText = "${note.date} ${note.time}".trim(),
                    timestamp = time,
                    type = ActivityType.NOTE,
                    scoreText = null,
                    isPositive = true
                )
            )
        }

        items.sortedByDescending { it.timestamp }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val followUpAlerts: StateFlow<List<FollowUpAlertItem>> = combine(
        _attendanceRecords,
        _quranRecitations,
        _examSubmissions,
        _assignments,
        _submissions
    ) { attList, recList, examSubs, assignList, assignSubs ->
        val alerts = mutableListOf<FollowUpAlertItem>()

        // 1. Repeated Absence
        val absentCount = attList.count { it.status == AttendanceStatus.ABSENT }
        if (absentCount >= 2) {
            alerts.add(
                FollowUpAlertItem(
                    id = "alert_absent",
                    title = "غياب متكرر ($absentCount أيام غياب)",
                    description = "تجاوز الطالب الحد الطبيعي للغياب بدون عذر، يرجى التواصل مع ولي الأمر لمتابعة الانتظام.",
                    severity = AlertSeverity.DANGER,
                    category = "الحضور"
                )
            )
        }

        // 2. Unsubmitted or Late Assignments
        val now = System.currentTimeMillis()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val todayStr = sdf.format(Date(now))

        assignList.forEach { assign ->
            val sub = assignSubs.find { it.assignmentId == assign.id }
            val isSubmitted = sub != null && (sub.status == SubmissionStatus.SUBMITTED || sub.status == SubmissionStatus.LATE || sub.status == SubmissionStatus.GRADED)
            val isPastDue = assign.dueDate.isNotBlank() && assign.dueDate < todayStr

            if (!isSubmitted && isPastDue) {
                alerts.add(
                    FollowUpAlertItem(
                        id = "alert_assign_unsubmitted_${assign.id}",
                        title = "واجب لم يُسلَّم: ${assign.title}",
                        description = "انتهى موعد تسليم الواجب بتاريخ ${assign.dueDate} ولم يقم الطالب بتسليم الحل.",
                        severity = AlertSeverity.WARNING,
                        category = "الواجبات"
                    )
                )
            } else if (sub?.isLate == true || sub?.status == SubmissionStatus.LATE) {
                alerts.add(
                    FollowUpAlertItem(
                        id = "alert_assign_late_${assign.id}",
                        title = "تسليم متأخر في واجب: ${assign.title}",
                        description = "تم تسليم الواجب بعد انقضاء الموعد النهائي المحدد.",
                        severity = AlertSeverity.INFO,
                        category = "الواجبات"
                    )
                )
            }
        }

        // 3. Low Exam Performance (< 60%)
        examSubs.forEach { examSub ->
            if (examSub.percentage in 1.0..59.9) {
                val exam = _exams.value.find { it.id == examSub.examId }
                alerts.add(
                    FollowUpAlertItem(
                        id = "alert_exam_low_${examSub.id}",
                        title = "درجة منخفضة في اختبار: ${exam?.title ?: "الاختبار"}",
                        description = "حصل الطالب على ${examSub.score}/${examSub.maxScore} بنسبة (${examSub.percentage.toInt()}%)، مما يستدعي خطة تقوية.",
                        severity = AlertSeverity.DANGER,
                        category = "الاختبارات"
                    )
                )
            }
        }

        // 4. Low Recitation Score (< 70% or >= 5 errors)
        recList.take(5).forEach { rec ->
            if (rec.score < 70 || rec.totalErrors >= 5) {
                alerts.add(
                    FollowUpAlertItem(
                        id = "alert_rec_low_${rec.id}",
                        title = "مستوى التسميع يحتاج متابعة في ${rec.effectiveSurahName}",
                        description = "حصل الطالب على درجة ${rec.score}% وعدد ${rec.totalErrors} أخطاء في جلسة ${rec.date}.",
                        severity = AlertSeverity.WARNING,
                        category = "التسميع"
                    )
                )
            }
        }

        alerts
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Notes Actions ---

    fun addNote(text: String, teacherName: String = "الأستاذ أمجد", onSuccess: () -> Unit = {}) {
        val s = _student.value ?: return
        if (text.trim().isBlank()) {
            _error.value = "يرجى كتابة نص الملاحظة"
            return
        }

        viewModelScope.launch {
            _isActionLoading.value = true
            try {
                val now = System.currentTimeMillis()
                val sdfDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val sdfTime = SimpleDateFormat("HH:mm", Locale.getDefault())

                val note = StudentNote(
                    studentId = s.id,
                    teacherId = s.teacherId,
                    teacherName = teacherName.ifBlank { "الأستاذ أمجد" },
                    text = text.trim(),
                    content = text.trim(),
                    date = sdfDate.format(Date(now)),
                    time = sdfTime.format(Date(now)),
                    createdAt = now,
                    updatedAt = now
                )
                repository.addStudentNote(note)
                _message.value = "تمت إضافة الملاحظة بنجاح"
                onSuccess()
            } catch (e: Exception) {
                _error.value = "فشل في حفظ الملاحظة"
            } finally {
                _isActionLoading.value = false
            }
        }
    }

    fun updateNote(noteId: String, newText: String, onSuccess: () -> Unit = {}) {
        val existing = _studentNotes.value.find { it.id == noteId } ?: return
        if (newText.trim().isBlank()) {
            _error.value = "يرجى كتابة نص الملاحظة"
            return
        }

        viewModelScope.launch {
            _isActionLoading.value = true
            try {
                val updated = existing.copy(
                    text = newText.trim(),
                    content = newText.trim(),
                    updatedAt = System.currentTimeMillis()
                )
                repository.updateStudentNote(updated)
                _message.value = "تم تعديل الملاحظة بنجاح"
                onSuccess()
            } catch (e: Exception) {
                _error.value = "فشل في تعديل الملاحظة"
            } finally {
                _isActionLoading.value = false
            }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            _isActionLoading.value = true
            try {
                repository.deleteStudentNote(noteId)
                _message.value = "تم حذف الملاحظة"
            } catch (e: Exception) {
                _error.value = "فشل في حذف الملاحظة"
            } finally {
                _isActionLoading.value = false
            }
        }
    }

    fun toggleStudentStatus() {
        val s = _student.value ?: return
        val newStatus = if (s.status == StudentStatus.ACTIVE) StudentStatus.INACTIVE else StudentStatus.ACTIVE
        viewModelScope.launch {
            _isActionLoading.value = true
            try {
                val updated = s.copy(status = newStatus)
                repository.updateStudent(updated)
                _student.value = updated
                _message.value = if (newStatus == StudentStatus.ACTIVE) "تم تفعيل حساب الطالب" else "تم تعطيل حساب الطالب"
            } catch (e: Exception) {
                _error.value = "فشل في تغيير حالة الطالب"
            } finally {
                _isActionLoading.value = false
            }
        }
    }

    fun deleteStudent(id: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            try {
                _isActionLoading.value = true
                repository.deleteStudent(id)
                onDeleted()
            } catch (e: Exception) {
                _error.value = e.message ?: "حدث خطأ أثناء حذف الطالب"
            } finally {
                _isActionLoading.value = false
            }
        }
    }

    fun clearError() {
        _error.value = null
    }

    fun clearMessage() {
        _message.value = null
    }

    private fun parseDateToTimestamp(dateStr: String): Long {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            sdf.parse(dateStr)?.time ?: 0L
        } catch (e: Exception) {
            0L
        }
    }
}
