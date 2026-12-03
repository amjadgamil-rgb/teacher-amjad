package com.example.presentation.student.quran

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirebaseInitializer
import com.example.domain.model.MemorizationPlanStatus
import com.example.domain.model.PerformanceLevel
import com.example.domain.model.QuranMemorizationPlan
import com.example.domain.model.QuranRecitationRecord
import com.example.domain.model.RecitationType
import com.example.domain.model.Student
import com.example.domain.repository.AppRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class RecitationTypeFilter(val displayName: String) {
    ALL("الكل"),
    NEW_MEMORIZATION("حفظ جديد"),
    REVISION("مراجعة"),
    CONSOLIDATION("تثبيت")
}

enum class TimeRangeFilter(val displayName: String) {
    ALL_TIME("كل السجل"),
    THIS_WEEK("هذا الأسبوع"),
    THIS_MONTH("هذا الشهر")
}

data class TypeProgressStat(
    val type: RecitationType,
    val count: Int = 0,
    val averageScore: Double = 0.0
)

data class RecitedSurahSummary(
    val surahNumber: Int,
    val surahName: String,
    val recitationsCount: Int,
    val bestScore: Int,
    val averageScore: Double
)

data class StudentQuranProgressStats(
    val totalSessionsCount: Int = 0,
    val averageScore: Double = 0.0,
    val bestScore: Int = 0,
    val totalErrorsCount: Int = 0,
    val memorizedSurahsCount: Int = 0,
    val totalAyahsMemorized: Int = 0,
    val masteryPercentage: Double = 0.0,
    val lastRecitation: QuranRecitationRecord? = null,
    val lastSurahName: String = "—",
    val lastAyahNumber: Int = 0,
    val latestAchievement: String? = null,
    val newMemorizationProgress: TypeProgressStat = TypeProgressStat(RecitationType.NEW_MEMORIZATION),
    val revisionProgress: TypeProgressStat = TypeProgressStat(RecitationType.REVISION),
    val consolidationProgress: TypeProgressStat = TypeProgressStat(RecitationType.CONSOLIDATION)
)

data class StudentQuranUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

class StudentQuranViewModel(
    private val repository: AppRepository,
    private val auth: FirebaseAuth = FirebaseInitializer.auth
) : ViewModel() {

    private val _uiState = MutableStateFlow(StudentQuranUiState(isLoading = true))
    val uiState: StateFlow<StudentQuranUiState> = _uiState.asStateFlow()

    private val _currentStudent = MutableStateFlow<Student?>(null)
    val currentStudent: StateFlow<Student?> = _currentStudent.asStateFlow()

    private val _allRecitations = MutableStateFlow<List<QuranRecitationRecord>>(emptyList())
    val allRecitations: StateFlow<List<QuranRecitationRecord>> = _allRecitations.asStateFlow()

    private val _plans = MutableStateFlow<List<QuranMemorizationPlan>>(emptyList())
    val plans: StateFlow<List<QuranMemorizationPlan>> = _plans.asStateFlow()

    private val _stats = MutableStateFlow(StudentQuranProgressStats())
    val stats: StateFlow<StudentQuranProgressStats> = _stats.asStateFlow()

    private val _recitedSurahs = MutableStateFlow<List<RecitedSurahSummary>>(emptyList())
    val recitedSurahs: StateFlow<List<RecitedSurahSummary>> = _recitedSurahs.asStateFlow()

    // Filter states
    private val _selectedTypeFilter = MutableStateFlow(RecitationTypeFilter.ALL)
    val selectedTypeFilter: StateFlow<RecitationTypeFilter> = _selectedTypeFilter.asStateFlow()

    private val _selectedTimeFilter = MutableStateFlow(TimeRangeFilter.ALL_TIME)
    val selectedTimeFilter: StateFlow<TimeRangeFilter> = _selectedTimeFilter.asStateFlow()

    private val _selectedSurahNumber = MutableStateFlow<Int?>(null)
    val selectedSurahNumber: StateFlow<Int?> = _selectedSurahNumber.asStateFlow()

    // Selected Session for BottomSheet Detail View
    private val _selectedRecitationForDetail = MutableStateFlow<QuranRecitationRecord?>(null)
    val selectedRecitationForDetail: StateFlow<QuranRecitationRecord?> = _selectedRecitationForDetail.asStateFlow()

    // Filtered Recitations Flow
    val filteredRecitations: StateFlow<List<QuranRecitationRecord>> = combine(
        _allRecitations,
        _selectedTypeFilter,
        _selectedTimeFilter,
        _selectedSurahNumber
    ) { recs, typeFilter, timeFilter, surahNumber ->
        var list = recs

        // Type filter
        if (typeFilter != RecitationTypeFilter.ALL) {
            list = list.filter { record ->
                when (typeFilter) {
                    RecitationTypeFilter.NEW_MEMORIZATION -> record.type == RecitationType.NEW_MEMORIZATION
                    RecitationTypeFilter.REVISION -> record.type == RecitationType.REVISION
                    RecitationTypeFilter.CONSOLIDATION -> record.type == RecitationType.CONSOLIDATION
                    RecitationTypeFilter.ALL -> true
                }
            }
        }

        // Time filter
        if (timeFilter != TimeRangeFilter.ALL_TIME) {
            val now = System.currentTimeMillis()
            val calendar = Calendar.getInstance()
            val cutoffMillis = when (timeFilter) {
                TimeRangeFilter.THIS_WEEK -> {
                    calendar.set(Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek)
                    calendar.set(Calendar.HOUR_OF_DAY, 0)
                    calendar.set(Calendar.MINUTE, 0)
                    calendar.set(Calendar.SECOND, 0)
                    calendar.set(Calendar.MILLISECOND, 0)
                    calendar.timeInMillis
                }
                TimeRangeFilter.THIS_MONTH -> {
                    calendar.set(Calendar.DAY_OF_MONTH, 1)
                    calendar.set(Calendar.HOUR_OF_DAY, 0)
                    calendar.set(Calendar.MINUTE, 0)
                    calendar.set(Calendar.SECOND, 0)
                    calendar.set(Calendar.MILLISECOND, 0)
                    calendar.timeInMillis
                }
                TimeRangeFilter.ALL_TIME -> 0L
            }
            list = list.filter { record ->
                if (record.createdAt > 0L) {
                    record.createdAt >= cutoffMillis
                } else {
                    // Fallback to true if createdAt not set
                    true
                }
            }
        }

        // Surah filter
        if (surahNumber != null) {
            list = list.filter { it.surahNumber == surahNumber }
        }

        // Return sorted newest first (createdAt DESC)
        list.sortedByDescending { if (it.createdAt > 0) it.createdAt else Long.MAX_VALUE }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    init {
        loadStudentData()
    }

    fun retry() {
        loadStudentData()
    }

    fun setTypeFilter(filter: RecitationTypeFilter) {
        _selectedTypeFilter.value = filter
    }

    fun setTimeFilter(filter: TimeRangeFilter) {
        _selectedTimeFilter.value = filter
    }

    fun toggleSurahFilter(surahNumber: Int) {
        _selectedSurahNumber.value = if (_selectedSurahNumber.value == surahNumber) null else surahNumber
    }

    fun clearSurahFilter() {
        _selectedSurahNumber.value = null
    }

    fun selectRecitationForDetail(record: QuranRecitationRecord?) {
        _selectedRecitationForDetail.value = record
    }

    private var observeJob: kotlinx.coroutines.Job? = null

    fun updatePlanStatus(planId: String, status: MemorizationPlanStatus) {
        if (planId.isBlank()) return
        viewModelScope.launch {
            try {
                repository.updateQuranPlanStatus(planId, status)
            } catch (e: Exception) {}
        }
    }

    private fun loadStudentData() {
        _uiState.value = StudentQuranUiState(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            try {
                combine(
                    repository.getStudents(),
                    com.example.domain.auth.UserRoleManager.activeStudentId
                ) { studentsList, activeId ->
                    com.example.domain.auth.UserRoleManager.resolveActiveStudent(studentsList, activeId)
                }.collect { student ->
                    _currentStudent.value = student
                    if (student != null) {
                        observeStudentQuranData(student.id)
                    } else {
                        _uiState.value = StudentQuranUiState(isLoading = false, errorMessage = null)
                    }
                }
            } catch (e: Exception) {
                _uiState.value = StudentQuranUiState(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "تعذر تحميل بيانات الطالب"
                )
            }
        }
    }

    private fun observeStudentQuranData(studentId: String) {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            try {
                combine(
                    repository.getStudentQuranRecitations(studentId),
                    repository.getStudentQuranPlans(studentId)
                ) { recs, plansList ->
                    _allRecitations.value = recs
                    _plans.value = plansList
                    _stats.value = computeProgressStats(recs)
                    _recitedSurahs.value = computeRecitedSurahs(recs)
                    _uiState.value = StudentQuranUiState(isLoading = false, errorMessage = null)
                }.collect {}
            } catch (e: Exception) {
                _uiState.value = StudentQuranUiState(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "تعذر تحميل سجل التسميع"
                )
            }
        }
    }

    private fun computeProgressStats(recs: List<QuranRecitationRecord>): StudentQuranProgressStats {
        if (recs.isEmpty()) return StudentQuranProgressStats()

        val memorizedSurahs = recs.filter { it.type == RecitationType.NEW_MEMORIZATION && it.score >= 70 }
            .map { it.surahNumber }
            .distinct()

        val totalAyahs = recs.sumOf { it.ayahsCount }
        val totalSessions = recs.size
        val totalErrors = recs.sumOf { it.totalErrors }
        val avgScore = recs.map { it.score }.average()
        val bestScore = recs.maxOfOrNull { it.score } ?: 0

        // Calculate progress by recitation type
        val newMemRecs = recs.filter { it.type == RecitationType.NEW_MEMORIZATION }
        val revisionRecs = recs.filter { it.type == RecitationType.REVISION }
        val consolidationRecs = recs.filter { it.type == RecitationType.CONSOLIDATION }

        val newMemProgress = TypeProgressStat(
            type = RecitationType.NEW_MEMORIZATION,
            count = newMemRecs.size,
            averageScore = if (newMemRecs.isNotEmpty()) newMemRecs.map { it.score }.average() else 0.0
        )
        val revisionProgress = TypeProgressStat(
            type = RecitationType.REVISION,
            count = revisionRecs.size,
            averageScore = if (revisionRecs.isNotEmpty()) revisionRecs.map { it.score }.average() else 0.0
        )
        val consolidationProgress = TypeProgressStat(
            type = RecitationType.CONSOLIDATION,
            count = consolidationRecs.size,
            averageScore = if (consolidationRecs.isNotEmpty()) consolidationRecs.map { it.score }.average() else 0.0
        )

        // Mastery calculation based on excellent/good performance
        val excellentOrVeryGood = recs.count {
            it.performanceLevel == PerformanceLevel.EXCELLENT || it.performanceLevel == PerformanceLevel.VERY_GOOD
        }
        val mastery = (excellentOrVeryGood.toDouble() / recs.size.toDouble()) * 100.0

        val lastRec = recs.maxByOrNull { if (it.createdAt > 0) it.createdAt else Long.MIN_VALUE } ?: recs.firstOrNull()

        val bestRec = recs.filter { it.score >= 95 }.maxByOrNull { it.createdAt }
        val achievement = if (bestRec != null) {
            "حصلت على درجة كاملة (${bestRec.score}%) في سورة ${bestRec.effectiveSurahName} 🌟"
        } else if (memorizedSurahs.isNotEmpty()) {
            "أتممت حفظ ${memorizedSurahs.size} سورة من القرآن الكريم 🎉"
        } else null

        return StudentQuranProgressStats(
            totalSessionsCount = totalSessions,
            averageScore = avgScore,
            bestScore = bestScore,
            totalErrorsCount = totalErrors,
            memorizedSurahsCount = memorizedSurahs.size,
            totalAyahsMemorized = totalAyahs,
            masteryPercentage = mastery,
            lastRecitation = lastRec,
            lastSurahName = lastRec?.effectiveSurahName ?: "—",
            lastAyahNumber = lastRec?.toAyah ?: 0,
            latestAchievement = achievement,
            newMemorizationProgress = newMemProgress,
            revisionProgress = revisionProgress,
            consolidationProgress = consolidationProgress
        )
    }

    private fun computeRecitedSurahs(recs: List<QuranRecitationRecord>): List<RecitedSurahSummary> {
        if (recs.isEmpty()) return emptyList()

        return recs.groupBy { it.surahNumber }
            .map { (surahNum, list) ->
                val surahName = list.firstOrNull()?.effectiveSurahName ?: "سورة $surahNum"
                val count = list.size
                val maxScore = list.maxOfOrNull { it.score } ?: 0
                val avgScore = list.map { it.score }.average()
                RecitedSurahSummary(
                    surahNumber = surahNum,
                    surahName = surahName,
                    recitationsCount = count,
                    bestScore = maxScore,
                    averageScore = avgScore
                )
            }
            .sortedByDescending { it.recitationsCount }
    }
}

