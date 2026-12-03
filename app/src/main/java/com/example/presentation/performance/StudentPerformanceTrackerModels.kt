package com.example.presentation.performance

import com.example.domain.model.AttendanceRecord
import com.example.domain.model.ExamSubmission
import com.example.domain.model.QuranRecitationRecord
import com.example.domain.model.Student
import com.example.domain.model.Submission

enum class PerformanceDatePeriod(val displayName: String) {
    TODAY("اليوم"),
    THIS_WEEK("هذا الأسبوع"),
    THIS_MONTH("هذا الشهر"),
    LAST_MONTH("الشهر الماضي"),
    LAST_30_DAYS("آخر 30 يوماً"),
    CUSTOM("فترة مخصصة")
}

enum class PerformanceStatusCategory(val displayName: String, val badgeText: String) {
    ALL("الكل", "الكل"),
    EXCELLENT("أداء ممتاز", "🟢 ممتاز"),
    GOOD("أداء جيد", "🟡 جيد"),
    NEEDS_FOLLOW_UP("يحتاج إلى متابعة", "🟠 يحتاج متابعة");

    companion object {
        fun fromScore(score: Double?): PerformanceStatusCategory {
            if (score == null) return NEEDS_FOLLOW_UP
            return when {
                score >= 85.0 -> EXCELLENT
                score >= 70.0 -> GOOD
                else -> NEEDS_FOLLOW_UP
            }
        }
    }
}

enum class PerformanceSortCriteria(val displayName: String) {
    ATTENDANCE_RATE("نسبة الحضور"),
    EXAM_AVERAGE("متوسط الاختبارات"),
    ASSIGNMENT_COMPLETION("إنجاز الواجبات"),
    MEMORIZATION_COUNT("عدد جلسات الحفظ"),
    REVISION_COUNT("عدد جلسات المراجعة")
}

data class StudentPerformanceOverview(
    val student: Student,
    val rank: Int = 0,
    val attendancePresent: Int = 0,
    val attendanceTotal: Int = 0,
    val attendanceRate: Double? = null,
    val memorizationCount: Int = 0,
    val lastMemorizationText: String? = null,
    val lastMemorizationDate: String? = null,
    val revisionCount: Int = 0,
    val lastRevisionText: String? = null,
    val lastRevisionDate: String? = null,
    val completedExamsCount: Int = 0,
    val examAverageScore: Double? = null,
    val submittedAssignmentsCount: Int = 0,
    val totalAssignmentsCount: Int = 0,
    val assignmentCompletionRate: Double? = null,
    val performanceCategory: PerformanceStatusCategory = PerformanceStatusCategory.GOOD,
    val overallScore: Double? = null,
    val hasData: Boolean = false
)

enum class StudentActivityType(val displayName: String, val emoji: String) {
    MEMORIZATION("حفظ جديد", "📖"),
    REVISION("مراجعة قرآن", "🔄"),
    EXAM("اختبار", "📝"),
    ASSIGNMENT("تسليم واجب", "📚"),
    ATTENDANCE("تسجيل حضور", "📅")
}

data class StudentActivityItem(
    val id: String,
    val type: StudentActivityType,
    val title: String,
    val subtitle: String,
    val date: String,
    val timestamp: Long,
    val scoreText: String? = null,
    val tag: String? = null
)

data class PerformanceTrendPoint(
    val date: String,
    val label: String,
    val score: Double,
    val typeName: String
)

data class StudentDetailedPerformanceState(
    val student: Student? = null,
    val className: String = "",
    val selectedPeriod: PerformanceDatePeriod = PerformanceDatePeriod.THIS_MONTH,
    val customStartDate: String = "",
    val customEndDate: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,

    // Attendance
    val attendanceRecords: List<AttendanceRecord> = emptyList(),
    val presentCount: Int = 0,
    val absentCount: Int = 0,
    val excusedCount: Int = 0,
    val lateCount: Int = 0,
    val attendanceRate: Double? = null,
    val hasAttendanceData: Boolean = false,

    // Quran Memorization
    val memorizationRecords: List<QuranRecitationRecord> = emptyList(),
    val memorizationCount: Int = 0,
    val lastMemorization: QuranRecitationRecord? = null,
    val hasMemorizationData: Boolean = false,

    // Quran Revision
    val revisionRecords: List<QuranRecitationRecord> = emptyList(),
    val revisionCount: Int = 0,
    val lastRevision: QuranRecitationRecord? = null,
    val hasRevisionData: Boolean = false,

    // Exams
    val completedExams: List<ExamSubmission> = emptyList(),
    val examAvgScore: Double? = null,
    val highestExamScore: Double? = null,
    val lowestExamScore: Double? = null,
    val passedExamsCount: Int = 0,
    val hasExamData: Boolean = false,

    // Assignments
    val submittedAssignments: Int = 0,
    val unsubmittedAssignments: Int = 0,
    val lateAssignments: Int = 0,
    val totalAssignmentsForStudent: Int = 0,
    val assignmentCompletionRate: Double? = null,
    val studentSubmissions: List<Submission> = emptyList(),
    val hasAssignmentData: Boolean = false,

    // Announcements interaction
    val announcementsTargetedCount: Int = 0,
    val announcementsReadCount: Int = 0,
    val announcementsUnreadCount: Int = 0,
    val hasAnnouncementData: Boolean = false,

    // Overall Performance
    val overallCategory: PerformanceStatusCategory = PerformanceStatusCategory.GOOD,
    val overallScore: Double? = null,
    val overallDescription: String = "",
    val hasSufficientData: Boolean = false,

    // Timeline Activities
    val timelineActivities: List<StudentActivityItem> = emptyList(),

    // Trend points
    val performanceTrendPoints: List<PerformanceTrendPoint> = emptyList(),

    // Strengths & Needs Improvement
    val strengths: List<String> = emptyList(),
    val needsImprovement: List<String> = emptyList(),

    // Detailed lists for Exams & Assignments
    val examsDetails: List<StudentExamItemDetail> = emptyList(),
    val assignmentsDetails: List<StudentAssignmentItemDetail> = emptyList()
)

data class StudentExamItemDetail(
    val submissionId: String,
    val examId: String,
    val title: String,
    val subject: String,
    val date: String,
    val score: Int,
    val maxScore: Int,
    val percentage: Double,
    val isPassed: Boolean
)

data class StudentAssignmentItemDetail(
    val assignmentId: String,
    val submissionId: String?,
    val title: String,
    val subject: String,
    val date: String,
    val isCompleted: Boolean,
    val isLate: Boolean,
    val score: Int?,
    val maxScore: Int
)

data class StudentPerformanceDashboardUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val searchQuery: String = "",
    val selectedCategoryFilter: PerformanceStatusCategory = PerformanceStatusCategory.ALL,
    val selectedSortCriteria: PerformanceSortCriteria = PerformanceSortCriteria.ATTENDANCE_RATE,
    val selectedPeriod: PerformanceDatePeriod = PerformanceDatePeriod.THIS_MONTH,
    val customStartDate: String = "",
    val customEndDate: String = "",
    val studentsOverviewList: List<StudentPerformanceOverview> = emptyList(),
    val totalStudentsCount: Int = 0,
    val excellentCount: Int = 0,
    val goodCount: Int = 0,
    val needsFollowUpCount: Int = 0
)
