package com.example.presentation.dailycommand

import com.example.domain.model.*
import com.example.domain.section.EducationalSection

enum class DailyItemStatus(val emoji: String, val text: String, val colorHex: Long) {
    COMPLETED("🟢", "مكتمل", 0xFF10B981),
    ATTENTION("🟡", "يحتاج انتباه", 0xFFF59E0B),
    URGENT("🔴", "عاجل", 0xFFEF4444),
    NO_DATA("⚪", "لا توجد بيانات", 0xFF94A3B8)
}

enum class PriorityTaskType {
    ATTENDANCE,
    EXAM_GRADING,
    UNREAD_MESSAGES,
    ASSIGNMENT_FOLLOWUP,
    MEMORIZATION_RECORDING,
    REVISION_RECORDING
}

data class DailyPriorityTask(
    val id: String,
    val type: PriorityTaskType,
    val title: String,
    val description: String,
    val urgency: DailyItemStatus,
    val actionLabel: String,
    val studentCount: Int = 0
)

data class StudentAttendanceDailyInfo(
    val student: Student,
    val record: AttendanceRecord?,
    val isRecorded: Boolean
) {
    val status: AttendanceStatus? get() = record?.status
}

data class StudentRecitationDailyInfo(
    val student: Student,
    val record: QuranRecitationRecord?,
    val isRecorded: Boolean
)

data class ExamFollowupItem(
    val examId: String,
    val examTitle: String,
    val studentName: String,
    val studentId: String,
    val score: Int,
    val maxScore: Int,
    val needsGrading: Boolean,
    val isGraded: Boolean,
    val submittedAt: Long
)

data class AssignmentFollowupItem(
    val assignmentId: String,
    val assignmentTitle: String,
    val studentName: String,
    val studentId: String,
    val isSubmitted: Boolean,
    val isLate: Boolean,
    val dueDate: String,
    val submittedAt: Long
)

data class SmartFollowUpAlert(
    val student: Student,
    val reason: String,
    val detail: String,
    val urgency: DailyItemStatus,
    val metricCategory: String // "حضور", "حفظ", "اختبارات"
)

data class RecentActivityItem(
    val id: String,
    val title: String,
    val description: String,
    val timeFormatted: String,
    val timestamp: Long,
    val type: String, // "attendance", "memorization", "revision", "exam", "assignment", "message"
    val badgeColorHex: Long
)

data class DeadlineDueTodayItem(
    val id: String,
    val title: String,
    val type: String, // "assignment" or "exam"
    val subject: String,
    val dueDateOrTime: String,
    val targetClass: String,
    val totalSubmissions: Int,
    val expectedSubmissions: Int,
    val isExpiringSoon: Boolean
)

data class ScheduledRecitationPlanItem(
    val studentId: String,
    val studentName: String,
    val currentSurah: String,
    val planTarget: String,
    val targetType: String, // "حفظ جديد" or "مراجعة"
    val isCompletedToday: Boolean,
    val lastScore: Int?
)

data class TeacherDailyCommandCenterUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val currentDate: String = "",
    val formattedArabicDate: String = "",
    val teacherName: String = "أستاذ أمجد",
    val currentSection: EducationalSection = EducationalSection.QURAN,

    // ملخص اليوم (Summary Cards)
    val totalStudentsCount: Int = 0,
    val attendanceRecordedCount: Int = 0,
    val attendanceSummaryText: String = "لم يسجل بعد",
    val memorizationRecordedCount: Int = 0,
    val memorizationSummaryText: String = "لم يسجل بعد",
    val revisionRecordedCount: Int = 0,
    val revisionSummaryText: String = "لم يسجل بعد",
    val examsNeedingGradingCount: Int = 0,
    val examsSummaryText: String = "لا توجد اليوم",
    val assignmentsPendingCount: Int = 0,
    val assignmentsSummaryText: String = "لا توجد اليوم",
    val unreadMessagesCount: Int = 0,
    val messagesSummaryText: String = "0 رسائل جديدة",

    // نبض الحضور اليومي (Live Attendance Pulse)
    val presentStudentsCount: Int = 0,
    val absentStudentsCount: Int = 0,
    val lateStudentsCount: Int = 0,
    val excusedStudentsCount: Int = 0,
    val absentStudentsList: List<StudentAttendanceDailyInfo> = emptyList(),

    // مهام واختبارات تنتهي اليوم / خلال 24 ساعة
    val deadlinesDueToday: List<DeadlineDueTodayItem> = emptyList(),

    // الطلاب المجدولون للتسميع اليوم
    val scheduledRecitationsToday: List<ScheduledRecitationPlanItem> = emptyList(),

    // أهم ما يحتاج إلى إنجاز اليوم
    val priorityTasks: List<DailyPriorityTask> = emptyList(),

    // الحضور اليوم
    val recordedAttendanceStudents: List<StudentAttendanceDailyInfo> = emptyList(),
    val unrecordedAttendanceStudents: List<Student> = emptyList(),
    val isAttendanceCompleted: Boolean = false,

    // الحفظ اليوم
    val recordedMemorizationStudents: List<StudentRecitationDailyInfo> = emptyList(),
    val unrecordedMemorizationStudents: List<Student> = emptyList(),

    // المراجعة اليوم
    val recordedRevisionStudents: List<StudentRecitationDailyInfo> = emptyList(),
    val unrecordedRevisionStudents: List<Student> = emptyList(),

    // الاختبارات
    val examsNeedingGrading: List<ExamFollowupItem> = emptyList(),
    val recentlyGradedExams: List<ExamFollowupItem> = emptyList(),
    val newExamResults: List<ExamFollowupItem> = emptyList(),

    // الواجبات
    val pendingAssignments: List<AssignmentFollowupItem> = emptyList(),
    val submittedAssignments: List<AssignmentFollowupItem> = emptyList(),

    // الرسائل
    val unreadConversations: List<ConversationSummary> = emptyList(),

    // المتابعة الذكية
    val smartFollowUpStudents: List<SmartFollowUpAlert> = emptyList(),

    // آخر نشاط
    val recentActivities: List<RecentActivityItem> = emptyList(),

    // هل جميع المهام مكتملة؟
    val isAllWorkCompleted: Boolean = false
)
