package com.example.presentation.dailylog

import com.example.domain.model.*
import com.example.domain.section.EducationalSection

enum class DailyLogFilter(val title: String) {
    ALL("الكل"),
    PRESENT("🟢 حاضر"),
    ABSENT("🔴 غائب"),
    EXCUSED("🟡 مستأذن"),
    HAS_MEMORIZATION("📖 لديه حفظ"),
    HAS_REVISION("🔄 لديه مراجعة"),
    HAS_EXAM("📝 لديه اختبار"),
    HAS_ASSIGNMENT("📚 لديه واجب")
}

data class DailyStudentLogEntry(
    val student: Student,
    val attendance: AttendanceRecord? = null,
    val memorizationRecords: List<QuranRecitationRecord> = emptyList(),
    val revisionRecords: List<QuranRecitationRecord> = emptyList(),
    val examSubmissions: List<Pair<Exam?, ExamSubmission>> = emptyList(),
    val assignmentSubmissions: List<Pair<Assignment, Submission?>> = emptyList()
) {
    val hasAttendance: Boolean get() = attendance != null
    val attendanceStatus: AttendanceStatus? get() = attendance?.status
    val hasMemorization: Boolean get() = memorizationRecords.isNotEmpty()
    val hasRevision: Boolean get() = revisionRecords.isNotEmpty()
    val hasExam: Boolean get() = examSubmissions.isNotEmpty()
    val hasAssignment: Boolean get() = assignmentSubmissions.isNotEmpty()
    val hasAnyActivity: Boolean
        get() = hasAttendance || hasMemorization || hasRevision || hasExam || hasAssignment
}

data class DailySectionSummary(
    val totalStudents: Int = 0,
    val presentCount: Int = 0,
    val absentCount: Int = 0,
    val excusedCount: Int = 0,
    val lateCount: Int = 0,
    val memorizationCount: Int = 0,
    val revisionCount: Int = 0,
    val examsCount: Int = 0,
    val assignmentsCount: Int = 0,
    val announcementsCount: Int = 0
) {
    val hasAnyDataForDay: Boolean
        get() = (presentCount + absentCount + excusedCount + lateCount +
                memorizationCount + revisionCount + examsCount + assignmentsCount + announcementsCount) > 0
}

data class DailyExamSummaryItem(
    val exam: Exam,
    val participantCount: Int = 0,
    val averageScore: Double = 0.0,
    val maxScore: Int = 100
)

data class DailyAssignmentSummaryItem(
    val assignment: Assignment,
    val totalAssigned: Int = 0,
    val submittedCount: Int = 0,
    val lateCount: Int = 0
)

data class DailyDayOverview(
    val date: String = "",
    val formattedArabicDate: String = "",
    val section: EducationalSection = EducationalSection.QURAN,
    val summary: DailySectionSummary = DailySectionSummary(),
    val students: List<DailyStudentLogEntry> = emptyList(),
    val announcements: List<Announcement> = emptyList(),
    val dayExams: List<DailyExamSummaryItem> = emptyList(),
    val dayAssignments: List<DailyAssignmentSummaryItem> = emptyList(),
    val isLoading: Boolean = false,
    val searchQuery: String = "",
    val activeFilter: DailyLogFilter = DailyLogFilter.ALL
)
