package com.example.presentation.reports

import com.example.data.source.AugustDailyEntry
import com.example.domain.model.AttendanceStatus
import java.util.Calendar

/**
 * 📑 Monthly Comprehensive Reports Models & Structures
 * Follows strict educational section separation:
 * 1. حلقة ربيعة بن كعب الأسلمي (7 Quran Students)
 * 2. المدرسة الحكومية (6 School Students)
 */

enum class MonthlyReportSection(val title: String, val subtitle: String, val tag: String) {
    QURAN_CIRCLE("حلقة ربيعة بن كعب الأسلمي", "قسم تحفيظ القرآن الكريم والتجويد", "quran"),
    GOVERNMENT_SCHOOL("المدرسة الحكومية", "قسم التعليم العام والمناهج الدراسية", "school")
}

enum class MonthlyReportViewMode(val title: String) {
    ALL_STUDENTS("📊 تقرير عام شامل"),
    SINGLE_STUDENT("👤 تقرير طالب محدد"),
    STUDENT_COMPARISON("⚖️ مقارنة الطلاب")
}

enum class MonthlyPeriodType(val title: String) {
    THIS_MONTH("هذا الشهر"),
    LAST_MONTH("الشهر الماضي"),
    SPECIFIC_MONTH("اختيار شهر محدد")
}

enum class RankingCriterion(val title: String, val shortLabel: String) {
    ATTENDANCE("المواظبة والحضور", "الحضور"),
    MEMORIZATION("إنجاز الحفظ القرآني", "الحفظ"),
    REVISION("إنجاز المراجعة والتثبيت", "المراجعة"),
    EXAMS("نتائج الاختبارات", "الاختبارات"),
    ASSIGNMENTS("إنجاز وتسليم الواجبات", "الواجبات")
}

data class YearMonthOption(
    val year: Int,
    val month: Int, // 1-12
    val labelArabic: String // e.g. "أغسطس 2026"
) {
    val monthKey: String
        get() = String.format("%04d-%02d", year, month)

    val startDate: String
        get() = String.format("%04d-%02d-01", year, month)

    val endDate: String
        get() {
            val cal = Calendar.getInstance()
            cal.set(Calendar.YEAR, year)
            cal.set(Calendar.MONTH, month - 1)
            val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            return String.format("%04d-%02d-%02d", year, month, maxDay)
        }

    val daysInMonth: Int
        get() {
            val cal = Calendar.getInstance()
            cal.set(Calendar.YEAR, year)
            cal.set(Calendar.MONTH, month - 1)
            return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        }
}

/**
 * Individual Quran student monthly report
 */
data class MonthlyQuranStudentReport(
    val studentId: String,
    val studentName: String,
    val studentNumber: String = "",
    val presentCount: Int = 0,
    val absentCount: Int = 0,
    val excusedCount: Int = 0,
    val lateCount: Int = 0,
    val memorizationDaysCount: Int = 0,
    val revisionDaysCount: Int = 0,
    val totalLoggedDays: Int = 0,
    val attendanceRate: Double = 100.0,
    val memorizedSurahs: List<String> = emptyList(),
    val totalAyahsMemorized: Int = 0,
    val latestMemorization: String = "لا يوجد",
    val revisedSurahs: List<String> = emptyList(),
    val totalAyahsRevised: Int = 0,
    val latestRevision: String = "لا يوجد",
    val memorizationJourney: List<Pair<String, String>> = emptyList(), // Date/DayName -> Memorization text
    val revisionJourney: List<Pair<String, String>> = emptyList(), // Date/DayName -> Revision text
    val dailyRecords: List<AugustDailyEntry> = emptyList(),
    val achievements: List<String> = emptyList(),
    val teacherNotes: String = "",
    val latestActivity: String = "",
    val hasData: Boolean = true,
    val needsFollowUp: Boolean = false,
    val followUpReasons: List<String> = emptyList()
)

/**
 * Comprehensive summary for Quran Ring (حلقة ربيعة بن كعب الأسلمي)
 */
data class MonthlyQuranRingSummary(
    val totalStudents: Int = 7,
    val totalRecordedDays: Int = 0,
    val totalPresent: Int = 0,
    val totalAbsent: Int = 0,
    val totalExcused: Int = 0,
    val totalLate: Int = 0,
    val totalMemorizationSessions: Int = 0,
    val totalRevisionSessions: Int = 0,
    val totalMemorizedSurahsCount: Int = 0,
    val memorizedSurahsList: List<String> = emptyList(),
    val totalAyahsMemorized: Int = 0,
    val latestCircleMemorization: String = "",
    val totalRevisionSurahsCount: Int = 0,
    val revisedSurahsList: List<String> = emptyList(),
    val totalAyahsRevised: Int = 0,
    val latestCircleRevision: String = "",
    val overallAttendanceRate: Double = 100.0,
    val studentReports: List<MonthlyQuranStudentReport> = emptyList(),
    val topAttendanceStudent: String = "",
    val topAttendanceInfo: String = "",
    val topMemorizationStudent: String = "",
    val topMemorizationInfo: String = "",
    val topRevisionStudent: String = "",
    val topRevisionInfo: String = "",
    val studentsNeedingFollowUp: List<MonthlyQuranStudentReport> = emptyList(),
    val hasData: Boolean = true
)

data class DailySchoolReportEntry(
    val date: String,
    val dayNameArabic: String,
    val attendanceStatus: AttendanceStatus,
    val examTitle: String? = null,
    val examScore: Double? = null,
    val assignmentTitle: String? = null,
    val assignmentStatus: String? = null, // "مسلّم", "متأخر", "غير مسلّم"
    val notes: String = ""
)

/**
 * Individual School student monthly report
 */
data class MonthlySchoolStudentReport(
    val studentId: String,
    val studentName: String,
    val studentNumber: String = "",
    val presentCount: Int = 0,
    val absentCount: Int = 0,
    val excusedCount: Int = 0,
    val totalDays: Int = 0,
    val attendanceRate: Double = 100.0,
    val avgExamScore: Double = 0.0,
    val highestExamScore: Double = 0.0,
    val lowestExamScore: Double = 0.0,
    val avgHomeworkScore: Double = 0.0,
    val examsTakenCount: Int = 0,
    val examsPassRate: Double = 100.0,
    val homeworkSubmittedCount: Int = 0,
    val homeworkUnsubmittedCount: Int = 0,
    val homeworkLateCount: Int = 0,
    val homeworkCompletionRate: Double = 100.0,
    val dailyRecords: List<DailySchoolReportEntry> = emptyList(),
    val achievements: List<String> = emptyList(),
    val teacherNotes: String = "",
    val latestActivity: String = "",
    val hasData: Boolean = true,
    val needsFollowUp: Boolean = false,
    val followUpReasons: List<String> = emptyList()
)

/**
 * Comprehensive summary for School Section (المدرسة الحكومية)
 */
data class MonthlySchoolSummary(
    val totalStudents: Int = 6,
    val totalRecordedDays: Int = 0,
    val totalPresent: Int = 0,
    val totalAbsent: Int = 0,
    val totalExcused: Int = 0,
    val overallAttendanceRate: Double = 100.0,
    val totalExamsCount: Int = 0,
    val examParticipantsCount: Int = 0,
    val averageExamScore: Double = 0.0,
    val highestExamScore: Double = 0.0,
    val lowestExamScore: Double = 0.0,
    val examPassRate: Double = 100.0,
    val totalAssignmentsCount: Int = 0,
    val averageHomeworkScore: Double = 0.0,
    val avgHomeworkScore: Double = 0.0,
    val submittedAssignmentsCount: Int = 0,
    val unsubmittedAssignmentsCount: Int = 0,
    val lateAssignmentsCount: Int = 0,
    val assignmentCompletionRate: Double = 100.0,
    val studentReports: List<MonthlySchoolStudentReport> = emptyList(),
    val topAttendanceStudent: String = "",
    val topAttendanceInfo: String = "",
    val topExamStudent: String = "",
    val topExamInfo: String = "",
    val topAssignmentStudent: String = "",
    val topAssignmentInfo: String = "",
    val studentsNeedingFollowUp: List<MonthlySchoolStudentReport> = emptyList(),
    val hasData: Boolean = true
)
