package com.example.presentation.dailylog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import com.example.domain.section.EducationalSection
import com.example.domain.section.EducationalSectionManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class TeacherDailyLogViewModel(
    private val repository: AppRepository
) : ViewModel() {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val arabicDateFormatter = SimpleDateFormat("EEEE، d MMMM yyyy", Locale("ar"))

    private val _selectedDate = MutableStateFlow(getCurrentDate())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(DailyLogFilter.ALL)
    val selectedFilter: StateFlow<DailyLogFilter> = _selectedFilter.asStateFlow()

    private val _selectedStudentForDetails = MutableStateFlow<DailyStudentLogEntry?>(null)
    val selectedStudentForDetails: StateFlow<DailyStudentLogEntry?> = _selectedStudentForDetails.asStateFlow()

    val currentSection: StateFlow<EducationalSection> = EducationalSectionManager.currentSection

    private val studentsFlow = repository.getStudents()
    private val attendanceFlow = repository.getAllAttendanceRecords()
    private val quranRecitationsFlow = repository.getQuranRecitations()
    private val examsFlow = repository.getExams()
    private val examSubmissionsFlow = repository.getAllExamSubmissions()
    private val assignmentsFlow = repository.getAssignments()
    private val submissionsFlow = repository.getAllSubmissions()
    private val announcementsFlow = repository.getAnnouncements()

    fun selectSection(section: EducationalSection) {
        EducationalSectionManager.selectSection(section)
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateFilter(filter: DailyLogFilter) {
        _selectedFilter.value = filter
    }

    fun selectStudentForDetails(entry: DailyStudentLogEntry?) {
        _selectedStudentForDetails.value = entry
    }

    fun goToPreviousDay() {
        try {
            val cal = Calendar.getInstance()
            val parsedDate = dateFormat.parse(_selectedDate.value)
            if (parsedDate != null) {
                cal.time = parsedDate
                cal.add(Calendar.DAY_OF_MONTH, -1)
                _selectedDate.value = dateFormat.format(cal.time)
            }
        } catch (e: Exception) {
            // fallback
        }
    }

    fun goToNextDay() {
        try {
            val cal = Calendar.getInstance()
            val parsedDate = dateFormat.parse(_selectedDate.value)
            if (parsedDate != null) {
                cal.time = parsedDate
                cal.add(Calendar.DAY_OF_MONTH, 1)
                _selectedDate.value = dateFormat.format(cal.time)
            }
        } catch (e: Exception) {
            // fallback
        }
    }

    fun setDate(dateStr: String) {
        if (dateStr.isNotBlank()) {
            _selectedDate.value = dateStr.trim().take(10)
        }
    }

    fun goToToday() {
        _selectedDate.value = getCurrentDate()
    }

    private fun getCurrentDate(): String {
        return dateFormat.format(Date())
    }

    fun formatArabicDate(dateStr: String): String {
        return try {
            val date = dateFormat.parse(dateStr) ?: return dateStr
            arabicDateFormatter.format(date)
        } catch (e: Exception) {
            dateStr
        }
    }

    private fun isMatchingDate(dateField: String?, timestamp: Long, targetDate: String): Boolean {
        if (!dateField.isNullOrBlank()) {
            val normalized = dateField.trim().take(10)
            if (normalized == targetDate) return true
        }
        if (timestamp > 0L) {
            val formatted = dateFormat.format(Date(timestamp))
            if (formatted == targetDate) return true
        }
        return false
    }

    // Combine data strictly for the selected date and section
    val dayOverview: StateFlow<DailyDayOverview> = combine(
        combine(
            studentsFlow,
            attendanceFlow,
            quranRecitationsFlow,
            examsFlow,
            examSubmissionsFlow
        ) { students, attendance, recitations, exams, examSubmissions ->
            TupleA(students, attendance, recitations, exams, examSubmissions)
        },
        combine(
            assignmentsFlow,
            submissionsFlow,
            announcementsFlow,
            currentSection,
            _selectedDate
        ) { assignments, submissions, announcements, section, date ->
            TupleB(assignments, submissions, announcements, section, date)
        },
        combine(
            _searchQuery,
            _selectedFilter
        ) { query, filter ->
            TupleC(query, filter)
        }
    ) { tupleA, tupleB, tupleC ->
        val targetDate = tupleB.date
        val section = tupleB.section
        val searchQuery = tupleC.query.trim()
        val activeFilter = tupleC.filter

        // 1. Filter students strictly by selected educational section
        val sectionStudents = tupleA.students.filter { student ->
            when (section) {
                EducationalSection.QURAN -> student.isQuranStudent
                EducationalSection.SCHOOL -> student.isSchoolStudent
            }
        }

        // 2. Filter records strictly for targetDate and section
        val dayAttendance = tupleA.attendance.filter { record ->
            isMatchingDate(record.date, record.createdAt, targetDate) &&
                    sectionStudents.any { it.id == record.studentId }
        }

        val dayRecitations = tupleA.recitations.filter { rec ->
            isMatchingDate(rec.date, rec.createdAt, targetDate) &&
                    sectionStudents.any { it.id == rec.studentId }
        }

        // Filter exams for the day and section
        val dayExams = tupleA.exams.filter { exam ->
            val matchesSection = when (section) {
                EducationalSection.QURAN -> exam.isQuranExam
                EducationalSection.SCHOOL -> exam.isSchoolExam
            }
            matchesSection && isMatchingDate(exam.date.ifBlank { exam.startDate }, exam.createdAt, targetDate)
        }

        val dayExamSubmissions = tupleA.examSubmissions.filter { submission ->
            sectionStudents.any { it.id == submission.studentId } &&
                    isMatchingDate(null, submission.submittedAt, targetDate)
        }

        // Filter assignments for the day and section
        val dayAssignments = tupleB.assignments.filter { assignment ->
            val matchesSection = when (section) {
                EducationalSection.QURAN -> assignment.isQuranAssignment
                EducationalSection.SCHOOL -> assignment.isSchoolAssignment
            }
            matchesSection && isMatchingDate(assignment.dueDate.ifBlank { assignment.startDate }, assignment.createdAt, targetDate)
        }

        val daySubmissions = tupleB.submissions.filter { submission ->
            sectionStudents.any { it.id == submission.studentId } &&
                    isMatchingDate(null, submission.submittedAt, targetDate)
        }

        // Filter announcements strictly for section and date
        val dayAnnouncements = tupleB.announcements.filter { announcement ->
            val matchesSection = when (section) {
                EducationalSection.QURAN -> announcement.isQuranAnnouncement
                EducationalSection.SCHOOL -> announcement.isSchoolAnnouncement
            }
            matchesSection && isMatchingDate(announcement.date, announcement.publishedAt.takeIf { it > 0L } ?: announcement.createdAt, targetDate)
        }

        // 3. Build DailyStudentLogEntry for all students in the section
        val allStudentEntries = sectionStudents.map { student ->
            val studentAtt = dayAttendance.firstOrNull { it.studentId == student.id }
            val studentRecs = dayRecitations.filter { it.studentId == student.id }
            val memorizations = studentRecs.filter { it.type == RecitationType.NEW_MEMORIZATION }
            val revisions = studentRecs.filter { it.type != RecitationType.NEW_MEMORIZATION }

            // Exam submissions for student on this day or for day's exams
            val studentExamSubs = tupleA.examSubmissions.filter { sub ->
                sub.studentId == student.id && (
                        isMatchingDate(null, sub.submittedAt, targetDate) ||
                                dayExams.any { it.id == sub.examId }
                        )
            }.map { sub ->
                val linkedExam = tupleA.exams.firstOrNull { it.id == sub.examId } ?: dayExams.firstOrNull { it.id == sub.examId }
                Pair(linkedExam, sub)
            }

            // Assignment submissions for student
            val studentAssignSubs = dayAssignments.map { assignment ->
                val sub = tupleB.submissions.firstOrNull { it.assignmentId == assignment.id && it.studentId == student.id }
                Pair(assignment, sub)
            }

            DailyStudentLogEntry(
                student = student,
                attendance = studentAtt,
                memorizationRecords = memorizations,
                revisionRecords = revisions,
                examSubmissions = studentExamSubs,
                assignmentSubmissions = studentAssignSubs
            )
        }

        // 4. Calculate DailySectionSummary
        val presentCount = dayAttendance.count { it.status == AttendanceStatus.PRESENT }
        val absentCount = dayAttendance.count { it.status == AttendanceStatus.ABSENT }
        val excusedCount = dayAttendance.count { it.status == AttendanceStatus.EXCUSED }
        val lateCount = dayAttendance.count { it.status == AttendanceStatus.LATE }
        val memorizationCount = dayRecitations.count { it.type == RecitationType.NEW_MEMORIZATION }
        val revisionCount = dayRecitations.count { it.type != RecitationType.NEW_MEMORIZATION }
        val examsCount = dayExams.size.coerceAtLeast(dayExamSubmissions.size)
        val assignmentsCount = dayAssignments.size.coerceAtLeast(daySubmissions.size)
        val announcementsCount = dayAnnouncements.size

        val summary = DailySectionSummary(
            totalStudents = sectionStudents.size,
            presentCount = presentCount,
            absentCount = absentCount,
            excusedCount = excusedCount,
            lateCount = lateCount,
            memorizationCount = memorizationCount,
            revisionCount = revisionCount,
            examsCount = examsCount,
            assignmentsCount = assignmentsCount,
            announcementsCount = announcementsCount
        )

        // 5. Build Day Exam Summaries
        val examSummaries = dayExams.map { exam ->
            val subs = tupleA.examSubmissions.filter { it.examId == exam.id && it.status == ExamSubmissionStatus.COMPLETED }
            val avg = if (subs.isNotEmpty()) subs.map { it.score }.average() else 0.0
            DailyExamSummaryItem(
                exam = exam,
                participantCount = subs.size,
                averageScore = avg,
                maxScore = exam.effectiveMaxScore
            )
        }

        // 6. Build Day Assignment Summaries
        val assignmentSummaries = dayAssignments.map { assignment ->
            val subs = tupleB.submissions.filter { it.assignmentId == assignment.id }
            val submitted = subs.count { it.status == SubmissionStatus.SUBMITTED || it.status == SubmissionStatus.GRADED }
            val late = subs.count { it.isLate }
            DailyAssignmentSummaryItem(
                assignment = assignment,
                totalAssigned = if (assignment.studentIds.isNotEmpty()) assignment.studentIds.size else sectionStudents.size,
                submittedCount = submitted,
                lateCount = late
            )
        }

        // 7. Apply Search and Filters to students list
        val filteredStudents = allStudentEntries.filter { entry ->
            // Search query filter
            val matchesSearch = if (searchQuery.isBlank()) true else {
                entry.student.name.contains(searchQuery, ignoreCase = true) ||
                        entry.student.studentNumber.contains(searchQuery, ignoreCase = true) ||
                        entry.student.grade.contains(searchQuery, ignoreCase = true)
            }

            // Category filter
            val matchesFilter = when (activeFilter) {
                DailyLogFilter.ALL -> true
                DailyLogFilter.PRESENT -> entry.attendanceStatus == AttendanceStatus.PRESENT
                DailyLogFilter.ABSENT -> entry.attendanceStatus == AttendanceStatus.ABSENT
                DailyLogFilter.EXCUSED -> entry.attendanceStatus == AttendanceStatus.EXCUSED
                DailyLogFilter.HAS_MEMORIZATION -> entry.hasMemorization
                DailyLogFilter.HAS_REVISION -> entry.hasRevision
                DailyLogFilter.HAS_EXAM -> entry.hasExam
                DailyLogFilter.HAS_ASSIGNMENT -> entry.hasAssignment
            }

            matchesSearch && matchesFilter
        }

        DailyDayOverview(
            date = targetDate,
            formattedArabicDate = formatArabicDate(targetDate),
            section = section,
            summary = summary,
            students = filteredStudents,
            announcements = dayAnnouncements,
            dayExams = examSummaries,
            dayAssignments = assignmentSummaries,
            isLoading = false,
            searchQuery = searchQuery,
            activeFilter = activeFilter
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        DailyDayOverview(
            date = getCurrentDate(),
            formattedArabicDate = formatArabicDate(getCurrentDate()),
            isLoading = true
        )
    )

    private data class TupleA(
        val students: List<Student>,
        val attendance: List<AttendanceRecord>,
        val recitations: List<QuranRecitationRecord>,
        val exams: List<Exam>,
        val examSubmissions: List<ExamSubmission>
    )

    private data class TupleB(
        val assignments: List<Assignment>,
        val submissions: List<Submission>,
        val announcements: List<Announcement>,
        val section: EducationalSection,
        val date: String
    )

    private data class TupleC(
        val query: String,
        val filter: DailyLogFilter
    )
}
