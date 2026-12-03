package com.example.presentation.analytics

import com.example.domain.model.ClassRoom
import com.example.domain.model.Student
import com.example.domain.section.EducationalSection

enum class DatePeriod(val displayName: String) {
    TODAY("اليوم"),
    THIS_WEEK("هذا الأسبوع"),
    LAST_7_DAYS("آخر 7 أيام"),
    THIS_MONTH("هذا الشهر"),
    AUGUST_2026("أغسطس 2026"),
    LAST_30_DAYS("آخر 30 يوماً"),
    THIS_YEAR("هذا العام"),
    CUSTOM("فترة مخصصة")
}

enum class TrendDirection(val symbol: String, val text: String) {
    UP("↗", "تحسن"),
    DOWN("↘", "انخفاض"),
    STABLE("→", "مستقر"),
    NO_DATA("—", "لا توجد بيانات سابقة")
}

data class DateScorePoint(
    val date: String,
    val displayDate: String,
    val score: Double
)

data class PrimaryCardsStats(
    val totalStudents: Int = 0,
    val totalPresent: Int = 0,
    val totalAbsent: Int = 0,
    val totalExcused: Int = 0,
    val totalMemorization: Int = 0,
    val totalRevision: Int = 0,
    val totalExams: Int = 0,
    val totalAssignments: Int = 0,
    val hasData: Boolean = false
)

data class DailyAttendancePoint(
    val date: String,
    val dayName: String,
    val presentCount: Int = 0,
    val absentCount: Int = 0,
    val excusedCount: Int = 0,
    val totalCount: Int = 0
)

data class WeeklyTrendPoint(
    val weekTitle: String, // "الأسبوع 1", "الأسبوع 2"
    val dateRange: String, // "2 أغسطس - 8 أغسطس"
    val presentCount: Int = 0,
    val memorizationCount: Int = 0,
    val revisionCount: Int = 0
)

data class MostActiveStudentItem(
    val studentId: String,
    val studentName: String,
    val attendanceDays: Int = 0,
    val memorizationCount: Int = 0,
    val revisionCount: Int = 0,
    val examsCount: Int = 0,
    val totalActivities: Int = 0
)

data class MemorizationAnalyticsStats(
    val totalRecords: Int = 0,
    val activeStudentsCount: Int = 0,
    val mostActiveDay: String? = null,
    val topStudents: List<Pair<String, Int>> = emptyList(),
    val dailyCounts: List<Pair<String, Int>> = emptyList(),
    val hasData: Boolean = false
)

data class RevisionAnalyticsStats(
    val totalRecords: Int = 0,
    val activeStudentsCount: Int = 0,
    val mostActiveDay: String? = null,
    val topStudents: List<Pair<String, Int>> = emptyList(),
    val dailyCounts: List<Pair<String, Int>> = emptyList(),
    val hasData: Boolean = false
)

data class IndividualStudentAnalytics(
    val studentId: String,
    val studentName: String,
    val periodDisplayName: String,
    val daysPresent: Int = 0,
    val daysAbsent: Int = 0,
    val daysExcused: Int = 0,
    val memorizationCount: Int = 0,
    val revisionCount: Int = 0,
    val examsCount: Int = 0,
    val averageScore: Double? = null,
    val assignmentsCount: Int = 0,
    val activityTrend: TrendDirection = TrendDirection.NO_DATA,
    val trendDescription: String = "",
    val hasData: Boolean = false
)

data class GeneralSummaryStats(
    val totalStudents: Int = 0,
    val attendanceRate: String = "لا توجد بيانات",
    val attendanceRateValue: Double? = null,
    val recitationAvg: String = "لا توجد بيانات",
    val recitationAvgValue: Double? = null,
    val examAvg: String = "لا توجد بيانات",
    val examAvgValue: Double? = null,
    val submittedAssignments: Int = 0,
    val totalAssignments: Int = 0,
    val assignmentsRatioText: String = "لا توجد بيانات"
)

data class AttendanceBreakdownStats(
    val totalRecords: Int = 0,
    val presentCount: Int = 0,
    val absentCount: Int = 0,
    val excusedCount: Int = 0,
    val lateCount: Int = 0,
    val presentRate: Double = 0.0,
    val absentRate: Double = 0.0,
    val excusedRate: Double = 0.0,
    val lateRate: Double = 0.0,
    val presentRateFormatted: String = "لا توجد بيانات",
    val absentRateFormatted: String = "لا توجد بيانات",
    val excusedRateFormatted: String = "لا توجد بيانات",
    val dailyPoints: List<DailyAttendancePoint> = emptyList(),
    val hasData: Boolean = false
)

data class RecitationAnalyticsStats(
    val totalSessions: Int = 0,
    val averageScore: Double? = null,
    val bestScore: Int? = null,
    val totalErrors: Int = 0,
    val avgErrorsPerSession: Double = 0.0,
    val scoreHistory: List<DateScorePoint> = emptyList(),
    val hasData: Boolean = false
)

data class ExamAnalyticsStats(
    val totalSubmissions: Int = 0,
    val averageScore: Double? = null,
    val highestScore: Double? = null,
    val lowestScore: Double? = null,
    val studentsNotTakenCount: Int = 0,
    val gradeDistribution: Map<String, Int> = emptyMap(), // e.g. "ممتاز (90-100%)", "جيد جداً (80-89%)", etc.
    val hasData: Boolean = false
)

data class AssignmentAnalyticsStats(
    val totalAssignments: Int = 0,
    val totalExpectedSubmissions: Int = 0,
    val submittedCount: Int = 0,
    val unsubmittedCount: Int = 0,
    val lateCount: Int = 0,
    val gradedCount: Int = 0,
    val averageScore: Double? = null,
    val submissionRate: Double = 0.0,
    val hasData: Boolean = false
)

enum class AlertSeverity {
    HIGH, MEDIUM, LOW
}

data class FollowUpStudentAlert(
    val studentId: String,
    val studentName: String,
    val className: String = "",
    val reason: String,
    val indicator: String,
    val severity: AlertSeverity = AlertSeverity.MEDIUM
)

data class StudentPerformanceRank(
    val student: Student,
    val rank: Int = 0,
    val compositeScore: Double = 0.0,
    val attendanceRate: Double? = null,
    val recitationAvg: Double? = null,
    val examAvg: Double? = null,
    val assignmentsRate: Double? = null,
    val completedActivitiesCount: Int = 0
)

data class PeriodComparisonStats(
    val hasPreviousData: Boolean = false,
    val attendanceTrend: TrendDirection = TrendDirection.NO_DATA,
    val attendanceDelta: Double = 0.0,
    val attendanceComparisonText: String = "",
    val memorizationTrend: TrendDirection = TrendDirection.NO_DATA,
    val memorizationDelta: Int = 0,
    val memorizationComparisonText: String = "",
    val revisionTrend: TrendDirection = TrendDirection.NO_DATA,
    val revisionDelta: Int = 0,
    val revisionComparisonText: String = "",
    val recitationTrend: TrendDirection = TrendDirection.NO_DATA,
    val recitationDelta: Double = 0.0,
    val examTrend: TrendDirection = TrendDirection.NO_DATA,
    val examDelta: Double = 0.0,
    val assignmentTrend: TrendDirection = TrendDirection.NO_DATA,
    val assignmentDelta: Double = 0.0
)

data class TeacherAnalyticsUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val currentSection: EducationalSection = EducationalSection.QURAN,
    
    // Filters
    val classes: List<ClassRoom> = emptyList(),
    val selectedClassId: String? = null, // null means "جميع الفصول"
    val selectedPeriod: DatePeriod = DatePeriod.THIS_MONTH,
    val customStartDate: String = "",
    val customEndDate: String = "",
    val searchQuery: String = "",
    val selectedStudentId: String? = null, // null means "جميع الطلاب"
    
    // Core Smart Analytics Sections
    val sectionStudents: List<Student> = emptyList(),
    val primaryCards: PrimaryCardsStats = PrimaryCardsStats(),
    val memorizationAnalytics: MemorizationAnalyticsStats = MemorizationAnalyticsStats(),
    val revisionAnalytics: RevisionAnalyticsStats = RevisionAnalyticsStats(),
    val mostActiveStudents: List<MostActiveStudentItem> = emptyList(),
    val weeklyTrends: List<WeeklyTrendPoint> = emptyList(),
    val individualAnalytics: IndividualStudentAnalytics? = null,

    // Sections Data
    val summary: GeneralSummaryStats = GeneralSummaryStats(),
    val attendance: AttendanceBreakdownStats = AttendanceBreakdownStats(),
    val recitation: RecitationAnalyticsStats = RecitationAnalyticsStats(),
    val exams: ExamAnalyticsStats = ExamAnalyticsStats(),
    val assignments: AssignmentAnalyticsStats = AssignmentAnalyticsStats(),
    
    // Actionable Lists
    val followUpStudents: List<FollowUpStudentAlert> = emptyList(),
    val topPerformers: List<StudentPerformanceRank> = emptyList(),
    val studentRankings: List<StudentPerformanceRank> = emptyList(),
    val comparison: PeriodComparisonStats = PeriodComparisonStats()
)
