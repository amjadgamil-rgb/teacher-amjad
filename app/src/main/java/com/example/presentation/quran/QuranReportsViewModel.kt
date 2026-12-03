package com.example.presentation.quran

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.ClassRoom
import com.example.domain.model.PerformanceLevel
import com.example.domain.model.QuranRecitationRecord
import com.example.domain.model.RecitationType
import com.example.domain.model.Student
import com.example.domain.repository.AppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class QuranDateRange(val displayName: String) {
    ALL("الكل"),
    TODAY("اليوم"),
    THIS_WEEK("هذا الأسبوع"),
    THIS_MONTH("هذا الشهر")
}

enum class QuranSortOption(val displayName: String) {
    HIGHEST_SCORE("الأعلى درجة"),
    LOWEST_SCORE("الأقل درجة"),
    MOST_RECITATIONS("الأكثر تسميعاً"),
    LEAST_RECITATIONS("الأقل تسميعاً"),
    NEWEST("الأحدث تاريخاً")
}

data class StudentQuranReportSummary(
    val student: Student,
    val totalSessions: Int,
    val totalAyahs: Int,
    val averageScore: Double,
    val distinctSurahsCount: Int,
    val totalErrors: Int,
    val lastRecitationDate: String
)

data class QuranReportStats(
    val totalSessions: Int = 0,
    val totalAyahs: Int = 0,
    val averageScore: Double = 0.0,
    val excellentCount: Int = 0,
    val veryGoodCount: Int = 0,
    val goodCount: Int = 0,
    val acceptableCount: Int = 0,
    val needsFollowUpCount: Int = 0,
    val totalMemErrors: Int = 0,
    val totalTajweedErrors: Int = 0,
    val totalTashkeelErrors: Int = 0,
    val totalWaqfErrors: Int = 0,
    val totalPronErrors: Int = 0
)

class QuranReportsViewModel(
    private val repository: AppRepository
) : ViewModel() {

    private val _selectedClassId = MutableStateFlow<String>("")
    val selectedClassId: StateFlow<String> = _selectedClassId.asStateFlow()

    private val _selectedStudentId = MutableStateFlow<String>("")
    val selectedStudentId: StateFlow<String> = _selectedStudentId.asStateFlow()

    private val _selectedDateRange = MutableStateFlow<QuranDateRange>(QuranDateRange.ALL)
    val selectedDateRange: StateFlow<QuranDateRange> = _selectedDateRange.asStateFlow()

    private val _selectedRecitationType = MutableStateFlow<RecitationType?>(null)
    val selectedRecitationType: StateFlow<RecitationType?> = _selectedRecitationType.asStateFlow()

    private val _sortOption = MutableStateFlow<QuranSortOption>(QuranSortOption.NEWEST)
    val sortOption: StateFlow<QuranSortOption> = _sortOption.asStateFlow()

    val students: StateFlow<List<Student>> = repository.getStudents()
        .map { list -> list.filter { it.isQuranStudent } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val classRooms: StateFlow<List<ClassRoom>> = repository.getClassRooms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recitations: StateFlow<List<QuranRecitationRecord>> = repository.getQuranRecitations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSelectedClassId(classId: String) {
        _selectedClassId.value = classId
        _selectedStudentId.value = "" // reset student when class changes
    }

    fun setSelectedStudentId(studentId: String) {
        _selectedStudentId.value = studentId
    }

    fun setSelectedDateRange(range: QuranDateRange) {
        _selectedDateRange.value = range
    }

    fun setSelectedRecitationType(type: RecitationType?) {
        _selectedRecitationType.value = type
    }

    fun setSortOption(option: QuranSortOption) {
        _sortOption.value = option
    }

    fun getFilteredRecitations(
        allRecitations: List<QuranRecitationRecord>,
        classId: String,
        studentId: String,
        dateRange: QuranDateRange,
        recType: RecitationType?
    ): List<QuranRecitationRecord> {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val now = Calendar.getInstance()
        val todayStr = dateFormat.format(now.time)

        now.set(Calendar.DAY_OF_WEEK, now.firstDayOfWeek)
        val weekStartStr = dateFormat.format(now.time)

        now.set(Calendar.DAY_OF_MONTH, 1)
        val monthStartStr = dateFormat.format(now.time)

        return allRecitations.filter { rec ->
            val matchClass = classId.isBlank() || rec.classId == classId
            val matchStudent = studentId.isBlank() || rec.studentId == studentId
            val matchType = recType == null || rec.type == recType
            val matchDate = when (dateRange) {
                QuranDateRange.ALL -> true
                QuranDateRange.TODAY -> rec.date == todayStr
                QuranDateRange.THIS_WEEK -> rec.date >= weekStartStr
                QuranDateRange.THIS_MONTH -> rec.date >= monthStartStr
            }
            matchClass && matchStudent && matchType && matchDate
        }
    }

    fun computeReportStats(filtered: List<QuranRecitationRecord>): QuranReportStats {
        if (filtered.isEmpty()) return QuranReportStats()

        val totalSessions = filtered.size
        val totalAyahs = filtered.sumOf { it.ayahsCount }
        val avgScore = filtered.map { it.score }.average()

        val excellent = filtered.count { it.performanceLevel == PerformanceLevel.EXCELLENT }
        val veryGood = filtered.count { it.performanceLevel == PerformanceLevel.VERY_GOOD }
        val good = filtered.count { it.performanceLevel == PerformanceLevel.GOOD }
        val acceptable = filtered.count { it.performanceLevel == PerformanceLevel.ACCEPTABLE }
        val needsFollowUp = filtered.count { it.performanceLevel == PerformanceLevel.NEEDS_FOLLOW_UP }

        val memErrors = filtered.sumOf { it.errorBreakdown.memorizationErrors }
        val tajErrors = filtered.sumOf { it.errorBreakdown.tajweedErrors }
        val tashErrors = filtered.sumOf { it.errorBreakdown.tashkeelErrors }
        val waqfErrors = filtered.sumOf { it.errorBreakdown.waqfErrors }
        val pronErrors = filtered.sumOf { it.errorBreakdown.pronunciationErrors }

        return QuranReportStats(
            totalSessions = totalSessions,
            totalAyahs = totalAyahs,
            averageScore = avgScore,
            excellentCount = excellent,
            veryGoodCount = veryGood,
            goodCount = good,
            acceptableCount = acceptable,
            needsFollowUpCount = needsFollowUp,
            totalMemErrors = memErrors,
            totalTajweedErrors = tajErrors,
            totalTashkeelErrors = tashErrors,
            totalWaqfErrors = waqfErrors,
            totalPronErrors = pronErrors
        )
    }

    fun computeStudentSummaries(
        studentsList: List<Student>,
        filteredRecs: List<QuranRecitationRecord>,
        classId: String,
        sort: QuranSortOption
    ): List<StudentQuranReportSummary> {
        val targetStudents = if (classId.isNotBlank()) {
            studentsList.filter { it.classId == classId || it.classRoom == classId }
        } else {
            studentsList
        }

        val summaries = targetStudents.map { student ->
            val stRecs = filteredRecs.filter { it.studentId == student.id }
            val totalSessions = stRecs.size
            val totalAyahs = stRecs.sumOf { it.ayahsCount }
            val avgScore = if (totalSessions > 0) stRecs.map { it.score }.average() else 0.0
            val distinctSurahs = stRecs.map { it.surahNumber }.distinct().size
            val totalErrors = stRecs.sumOf { it.totalErrors }
            val lastDate = stRecs.maxByOrNull { it.createdAt }?.date ?: "—"

            StudentQuranReportSummary(
                student = student,
                totalSessions = totalSessions,
                totalAyahs = totalAyahs,
                averageScore = avgScore,
                distinctSurahsCount = distinctSurahs,
                totalErrors = totalErrors,
                lastRecitationDate = lastDate
            )
        }

        return when (sort) {
            QuranSortOption.HIGHEST_SCORE -> summaries.sortedByDescending { it.averageScore }
            QuranSortOption.LOWEST_SCORE -> summaries.sortedBy { it.averageScore }
            QuranSortOption.MOST_RECITATIONS -> summaries.sortedByDescending { it.totalSessions }
            QuranSortOption.LEAST_RECITATIONS -> summaries.sortedBy { it.totalSessions }
            QuranSortOption.NEWEST -> summaries.sortedByDescending { it.totalSessions }
        }
    }
}
