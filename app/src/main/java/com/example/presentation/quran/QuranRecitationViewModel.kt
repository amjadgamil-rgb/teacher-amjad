package com.example.presentation.quran

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.ClassRoom
import com.example.domain.model.MemorizationPlanStatus
import com.example.domain.model.PerformanceLevel
import com.example.domain.model.QuranData
import com.example.domain.model.QuranDetailedError
import com.example.domain.model.QuranMemorizationPlan
import com.example.domain.model.QuranRecitationRecord
import com.example.domain.model.QuranSurah
import com.example.domain.model.RecitationErrorBreakdown
import com.example.domain.model.RecitationType
import com.example.domain.model.Student
import com.example.domain.repository.AppRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class QuranDashboardPeriod(val displayName: String) {
    ALL("الكل"),
    TODAY("اليوم"),
    THIS_WEEK("هذا الأسبوع"),
    THIS_MONTH("هذا الشهر")
}

data class TeacherQuranDashboardStats(
    val totalStudents: Int = 0,
    val studentsWithPlanCount: Int = 0,
    val avgMemorizationScore: Double = 0.0,
    val avgRecitationScore: Double = 0.0,
    val newMemorizationAyahsInPeriod: Int = 0,
    val revisionAyahsInPeriod: Int = 0,
    val totalSessionsInPeriod: Int = 0,
    val activePlansCount: Int = 0,
    val delayedPlansCount: Int = 0,
    val completedPlansCount: Int = 0
)

data class QuranTopStudentItem(
    val student: Student,
    val avgScore: Double,
    val memorizedAyahs: Int,
    val revisionAyahs: Int,
    val sessionsCount: Int,
    val rank: Int
)

data class QuranNeedingReviewStudentItem(
    val student: Student,
    val avgScore: Double,
    val totalErrors: Int,
    val reason: String,
    val lastSessionDate: String,
    val delayedPlanCount: Int
)

data class QuranDelayedStudentItem(
    val student: Student,
    val classRoom: String,
    val plan: QuranMemorizationPlan,
    val targetAyahs: Int,
    val completedAyahs: Int,
    val delayedDays: Int,
    val delayText: String
)

data class RecitationFormState(
    val recordId: String = "",
    val student: Student? = null,
    val selectedJuz: Int = 1,
    val selectedSurah: QuranSurah = QuranData.surahs[0],
    val fromAyah: Int = 1,
    val toAyah: Int = 7,
    val recitationType: RecitationType = RecitationType.NEW_MEMORIZATION,
    val date: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
    val score: Int = 100,
    val performanceLevel: PerformanceLevel = PerformanceLevel.EXCELLENT,
    val memorizationErrors: Int = 0,
    val tajweedErrors: Int = 0,
    val recitationErrors: Int = 0,
    val tashkeelErrors: Int = 0,
    val waqfErrors: Int = 0,
    val pronunciationErrors: Int = 0,
    val forgettingErrors: Int = 0,
    val promptingErrors: Int = 0,
    val madErrors: Int = 0,
    val ghunnahErrors: Int = 0,
    val otherErrors: Int = 0,
    val detailedErrors: List<QuranDetailedError> = emptyList(),
    val teacherNotes: String = "",
    val linkedPlanId: String? = null,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val ayahValidationError: String? = null
) {
    val totalErrors: Int get() = memorizationErrors + tajweedErrors + recitationErrors + waqfErrors +
            tashkeelErrors + pronunciationErrors + forgettingErrors + promptingErrors + madErrors + ghunnahErrors + otherErrors + detailedErrors.size
}

data class PlanFormState(
    val planId: String = "",
    val student: Student? = null,
    val selectedSurah: QuranSurah = QuranData.surahs[0],
    val fromAyah: Int = 1,
    val toAyah: Int = 7,
    val startDate: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
    val expectedDate: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
    val weeklyGoal: String = "5 آيات أسبوعياً",
    val monthlyGoal: String = "20 آية شهرياً",
    val planType: RecitationType = RecitationType.NEW_MEMORIZATION,
    val status: MemorizationPlanStatus = MemorizationPlanStatus.NOT_STARTED,
    val notes: String = "",
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val ayahValidationError: String? = null
)

class QuranRecitationViewModel(
    private val repository: AppRepository
) : ViewModel() {

    private val _selectedClassId = MutableStateFlow<String>("")
    val selectedClassId: StateFlow<String> = _selectedClassId.asStateFlow()

    private val _selectedPeriod = MutableStateFlow<QuranDashboardPeriod>(QuranDashboardPeriod.ALL)
    val selectedPeriod: StateFlow<QuranDashboardPeriod> = _selectedPeriod.asStateFlow()

    private val _selectedRecitationFilterType = MutableStateFlow<RecitationType?>(null)
    val selectedRecitationFilterType: StateFlow<RecitationType?> = _selectedRecitationFilterType.asStateFlow()

    private val _searchQuery = MutableStateFlow<String>("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedTab = MutableStateFlow<Int>(0) // 0: لوحة القرآن, 1: تسجيل التسميع, 2: خطط الحفظ, 3: سجل التسميع
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    val students: StateFlow<List<Student>> = repository.getStudents()
        .map { list -> list.filter { it.isQuranStudent } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    val classRooms: StateFlow<List<ClassRoom>> = repository.getClassRooms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    val recitations: StateFlow<List<QuranRecitationRecord>> = repository.getQuranRecitations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    val plans: StateFlow<List<QuranMemorizationPlan>> = repository.getQuranMemorizationPlans()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    private val _formState = MutableStateFlow<RecitationFormState?>(null)
    val formState: StateFlow<RecitationFormState?> = _formState.asStateFlow()

    private val _planFormState = MutableStateFlow<PlanFormState?>(null)
    val planFormState: StateFlow<PlanFormState?> = _planFormState.asStateFlow()

    private val _userMessage = MutableStateFlow<String?>(null)
    val userMessage: StateFlow<String?> = _userMessage.asStateFlow()

    fun setSelectedClassId(classId: String) {
        _selectedClassId.value = classId
    }

    fun setSelectedPeriod(period: QuranDashboardPeriod) {
        _selectedPeriod.value = period
    }

    fun setSelectedRecitationFilterType(type: RecitationType?) {
        _selectedRecitationFilterType.value = type
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedTab(tab: Int) {
        _selectedTab.value = tab
    }

    fun clearUserMessage() {
        _userMessage.value = null
    }

    // --- Filter Helper for Recitations ---
    fun getFilteredRecitationsByPeriod(
        allRecitations: List<QuranRecitationRecord>,
        classId: String,
        period: QuranDashboardPeriod,
        type: RecitationType? = null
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
            val matchType = type == null || rec.type == type
            val matchDate = when (period) {
                QuranDashboardPeriod.ALL -> true
                QuranDashboardPeriod.TODAY -> rec.date == todayStr
                QuranDashboardPeriod.THIS_WEEK -> rec.date >= weekStartStr
                QuranDashboardPeriod.THIS_MONTH -> rec.date >= monthStartStr
            }
            matchClass && matchType && matchDate
        }
    }

    // --- Dashboard Metrics Calculation ---
    val dashboardStats: StateFlow<TeacherQuranDashboardStats> = combine(
        students,
        recitations,
        plans,
        _selectedClassId,
        _selectedPeriod
    ) { stds, allRecs, allPlans, cId, period ->
        val filteredStudents = if (cId.isBlank()) stds else stds.filter { it.classId == cId || it.classRoom == cId }
        val studentIds = filteredStudents.map { it.id }.toSet()

        val filteredRecs = getFilteredRecitationsByPeriod(allRecs, cId, period)
            .filter { studentIds.isEmpty() || studentIds.contains(it.studentId) }

        val filteredPlans = allPlans.filter {
            (cId.isBlank() || it.classId == cId) && (studentIds.isEmpty() || studentIds.contains(it.studentId))
        }

        val totalStudentsCount = filteredStudents.size
        val studentsWithPlan = filteredPlans.map { it.studentId }.distinct().count { studentIds.contains(it) }

        val newMemRecs = filteredRecs.filter { it.type == RecitationType.NEW_MEMORIZATION }
        val revRecs = filteredRecs.filter { it.type == RecitationType.REVISION || it.type == RecitationType.CONSOLIDATION }

        val newMemAyahs = newMemRecs.sumOf { it.ayahsCount }
        val revAyahs = revRecs.sumOf { it.ayahsCount }

        val avgMemScore = if (newMemRecs.isNotEmpty()) newMemRecs.map { it.score.toDouble() }.average() else 0.0
        val avgOverallScore = if (filteredRecs.isNotEmpty()) filteredRecs.map { it.score.toDouble() }.average() else 0.0

        val activePlans = filteredPlans.count { it.status == MemorizationPlanStatus.IN_PROGRESS || it.status == MemorizationPlanStatus.NOT_STARTED }
        val delayedPlans = filteredPlans.count { it.status == MemorizationPlanStatus.DELAYED }
        val completedPlans = filteredPlans.count { it.status == MemorizationPlanStatus.COMPLETED }

        TeacherQuranDashboardStats(
            totalStudents = totalStudentsCount,
            studentsWithPlanCount = studentsWithPlan,
            avgMemorizationScore = avgMemScore,
            avgRecitationScore = avgOverallScore,
            newMemorizationAyahsInPeriod = newMemAyahs,
            revisionAyahsInPeriod = revAyahs,
            totalSessionsInPeriod = filteredRecs.size,
            activePlansCount = activePlans,
            delayedPlansCount = delayedPlans,
            completedPlansCount = completedPlans
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), TeacherQuranDashboardStats())

    // --- Top Performing Students in Quran ---
    val topStudents: StateFlow<List<QuranTopStudentItem>> = combine(
        students,
        recitations,
        _selectedClassId
    ) { stds, allRecs, cId ->
        val filteredStudents = if (cId.isBlank()) stds else stds.filter { it.classId == cId || it.classRoom == cId }
        filteredStudents.mapNotNull { student ->
            val sRecs = allRecs.filter { it.studentId == student.id }
            if (sRecs.isEmpty()) null
            else {
                val avg = sRecs.map { it.score.toDouble() }.average()
                val memAyahs = sRecs.filter { it.type == RecitationType.NEW_MEMORIZATION }.sumOf { it.ayahsCount }
                val revAyahs = sRecs.filter { it.type != RecitationType.NEW_MEMORIZATION }.sumOf { it.ayahsCount }
                QuranTopStudentItem(
                    student = student,
                    avgScore = avg,
                    memorizedAyahs = memAyahs,
                    revisionAyahs = revAyahs,
                    sessionsCount = sRecs.size,
                    rank = 0
                )
            }
        }.sortedWith(
            compareByDescending<QuranTopStudentItem> { it.avgScore }
                .thenByDescending { it.memorizedAyahs }
                .thenByDescending { it.sessionsCount }
        ).take(5).mapIndexed { index, item -> item.copy(rank = index + 1) }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    // --- Students Needing Review / Support in Quran ---
    val studentsNeedingReview: StateFlow<List<QuranNeedingReviewStudentItem>> = combine(
        students,
        recitations,
        plans,
        _selectedClassId
    ) { stds, allRecs, allPlans, cId ->
        val filteredStudents = if (cId.isBlank()) stds else stds.filter { it.classId == cId || it.classRoom == cId }
        val list = mutableListOf<QuranNeedingReviewStudentItem>()

        filteredStudents.forEach { student ->
            val sRecs = allRecs.filter { it.studentId == student.id }
            val sPlans = allPlans.filter { it.studentId == student.id }
            val delayedCount = sPlans.count { it.status == MemorizationPlanStatus.DELAYED }

            val totalErrors = sRecs.sumOf { it.totalErrors }
            val avgScore = if (sRecs.isNotEmpty()) sRecs.map { it.score.toDouble() }.average() else 0.0
            val lastDate = sRecs.maxByOrNull { it.createdAt }?.date ?: "لا يوجد"

            val reasons = mutableListOf<String>()
            if (sRecs.isNotEmpty() && avgScore < 75.0) {
                reasons.add("انخفاض درجات التسميع (${String.format(Locale.US, "%.0f%%", avgScore)})")
            }
            if (totalErrors >= 5) {
                reasons.add("كثرة الأخطاء التجويدية/الحفظ (${totalErrors} أخطاء)")
            }
            if (delayedCount > 0) {
                reasons.add("تأخر في خطة الحفظ (${delayedCount} خطة)")
            }
            val hasLittleRevision = sRecs.isNotEmpty() && sRecs.none { it.type == RecitationType.REVISION }
            if (hasLittleRevision && sRecs.size >= 3) {
                reasons.add("ضعف وتراجع المراجعة الدورية")
            }

            if (reasons.isNotEmpty()) {
                list.add(
                    QuranNeedingReviewStudentItem(
                        student = student,
                        avgScore = avgScore,
                        totalErrors = totalErrors,
                        reason = reasons.joinToString(" • "),
                        lastSessionDate = lastDate,
                        delayedPlanCount = delayedCount
                    )
                )
            }
        }
        list.sortedWith(
            compareByDescending<QuranNeedingReviewStudentItem> { it.delayedPlanCount }
                .thenBy { it.avgScore }
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    // --- Delayed Students in Memorization Plans ---
    val delayedStudents: StateFlow<List<QuranDelayedStudentItem>> = combine(
        students,
        plans,
        recitations,
        _selectedClassId
    ) { stds, allPlans, allRecs, cId ->
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = dateFormat.format(Date())
        val todayMillis = System.currentTimeMillis()

        allPlans.filter { plan ->
            val matchClass = cId.isBlank() || plan.classId == cId
            val isDelayed = plan.status == MemorizationPlanStatus.DELAYED ||
                    (plan.status != MemorizationPlanStatus.COMPLETED && plan.expectedDate.isNotBlank() && plan.expectedDate < todayStr)
            matchClass && isDelayed
        }.mapNotNull { plan ->
            val student = stds.find { it.id == plan.studentId }
            if (student == null) null
            else {
                val target = plan.ayahsCount
                // Accomplished ayahs linked to this plan or surah
                val planRecs = allRecs.filter { it.studentId == plan.studentId && (it.planId == plan.id || it.surahNumber == plan.surahNumber) }
                val accomplished = planRecs.sumOf { it.ayahsCount }.coerceAtMost(target)

                val diffDays = try {
                    val expDate = dateFormat.parse(plan.expectedDate)
                    if (expDate != null) {
                        val diff = ((todayMillis - expDate.time) / (1000 * 60 * 60 * 24)).toInt().coerceAtLeast(1)
                        diff
                    } else 1
                } catch (e: Exception) { 1 }

                QuranDelayedStudentItem(
                    student = student,
                    classRoom = student.classRoom.ifBlank { student.grade },
                    plan = plan,
                    targetAyahs = target,
                    completedAyahs = accomplished,
                    delayedDays = diffDays,
                    delayText = "متأخر منذ $diffDays يوم عن الموعد (${plan.expectedDate})"
                )
            }
        }.sortedByDescending { it.delayedDays }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    // --- Recitation Form Handling ---

    fun openRecitationDialog(
        student: Student,
        recitationType: RecitationType = RecitationType.NEW_MEMORIZATION,
        existingRecord: QuranRecitationRecord? = null,
        linkedPlan: QuranMemorizationPlan? = null
    ) {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = dateFormat.format(Date())

        if (existingRecord != null) {
            val surah = QuranData.getSurahByNumber(existingRecord.surahNumber) ?: QuranData.surahs[0]
            val validation = QuranData.validateAyahRange(surah.number, existingRecord.fromAyah, existingRecord.toAyah)
            _formState.value = RecitationFormState(
                recordId = existingRecord.id,
                student = student,
                selectedJuz = existingRecord.juz.takeIf { it in 1..30 } ?: surah.juz,
                selectedSurah = surah,
                fromAyah = existingRecord.fromAyah,
                toAyah = existingRecord.toAyah,
                recitationType = existingRecord.type,
                date = existingRecord.date,
                score = existingRecord.score,
                performanceLevel = existingRecord.performanceLevel,
                memorizationErrors = existingRecord.memorizationErrors.takeIf { it > 0 } ?: existingRecord.errorBreakdown.memorizationErrors,
                tajweedErrors = existingRecord.tajweedErrors.takeIf { it > 0 } ?: existingRecord.errorBreakdown.tajweedErrors,
                recitationErrors = existingRecord.recitationErrors.takeIf { it > 0 } ?: existingRecord.errorBreakdown.recitationErrors,
                tashkeelErrors = existingRecord.errorBreakdown.tashkeelErrors,
                waqfErrors = existingRecord.waqfErrors.takeIf { it > 0 } ?: existingRecord.errorBreakdown.waqfErrors,
                pronunciationErrors = existingRecord.errorBreakdown.pronunciationErrors,
                forgettingErrors = existingRecord.errorBreakdown.forgettingErrors,
                promptingErrors = existingRecord.errorBreakdown.promptingErrors,
                madErrors = existingRecord.errorBreakdown.madErrors,
                ghunnahErrors = existingRecord.errorBreakdown.ghunnahErrors,
                otherErrors = existingRecord.errorBreakdown.otherErrors,
                detailedErrors = existingRecord.detailedErrors,
                teacherNotes = existingRecord.effectiveNotes,
                linkedPlanId = existingRecord.planId,
                ayahValidationError = validation
            )
        } else if (linkedPlan != null) {
            val surah = QuranData.getSurahByNumber(linkedPlan.surahNumber) ?: QuranData.surahs[0]
            val validation = QuranData.validateAyahRange(surah.number, linkedPlan.fromAyah, linkedPlan.toAyah)
            _formState.value = RecitationFormState(
                student = student,
                selectedJuz = surah.juz,
                selectedSurah = surah,
                fromAyah = linkedPlan.fromAyah,
                toAyah = linkedPlan.toAyah,
                recitationType = linkedPlan.type,
                date = todayStr,
                linkedPlanId = linkedPlan.id,
                ayahValidationError = validation
            )
        } else {
            // Find student's last recitation to suggest next sequence smartly
            val studentLastRec = recitations.value.filter { it.studentId == student.id }.maxByOrNull { it.createdAt }
            val (suggestedSurah, suggestedFrom, suggestedTo) = if (studentLastRec != null) {
                val lastSurah = QuranData.getSurahByNumber(studentLastRec.surahNumber) ?: QuranData.surahs[0]
                if (studentLastRec.toAyah < lastSurah.totalAyahs) {
                    val nextFrom = studentLastRec.toAyah + 1
                    val nextTo = (nextFrom + 6).coerceAtMost(lastSurah.totalAyahs)
                    Triple(lastSurah, nextFrom, nextTo)
                } else {
                    val nextSurah = QuranData.getSurahByNumber(lastSurah.number + 1) ?: lastSurah
                    Triple(nextSurah, 1, 7.coerceAtMost(nextSurah.totalAyahs))
                }
            } else {
                Triple(QuranData.surahs[0], 1, QuranData.surahs[0].totalAyahs)
            }

            val validation = QuranData.validateAyahRange(suggestedSurah.number, suggestedFrom, suggestedTo)
            _formState.value = RecitationFormState(
                student = student,
                selectedJuz = suggestedSurah.juz,
                selectedSurah = suggestedSurah,
                fromAyah = suggestedFrom,
                toAyah = suggestedTo,
                recitationType = recitationType,
                date = todayStr,
                ayahValidationError = validation
            )
        }
    }

    fun closeRecitationDialog() {
        _formState.value = null
    }

    fun updateFormJuz(juz: Int) {
        _formState.value?.let { current ->
            val validJuz = juz.coerceIn(1, 30)
            val firstSurahInJuz = QuranData.surahs.find { it.juz == validJuz } ?: current.selectedSurah
            val newTo = current.toAyah.coerceAtMost(firstSurahInJuz.totalAyahs).coerceAtLeast(1)
            val newFrom = current.fromAyah.coerceAtMost(newTo).coerceAtLeast(1)
            val validation = QuranData.validateAyahRange(firstSurahInJuz.number, newFrom, newTo)
            _formState.value = current.copy(
                selectedJuz = validJuz,
                selectedSurah = firstSurahInJuz,
                fromAyah = newFrom,
                toAyah = newTo,
                ayahValidationError = validation
            )
        }
    }

    fun updateFormSurah(surah: QuranSurah) {
        _formState.value?.let { current ->
            val newTo = current.toAyah.coerceAtMost(surah.totalAyahs).coerceAtLeast(1)
            val newFrom = current.fromAyah.coerceAtMost(newTo).coerceAtLeast(1)
            val validation = QuranData.validateAyahRange(surah.number, newFrom, newTo)
            _formState.value = current.copy(
                selectedJuz = surah.juz,
                selectedSurah = surah,
                fromAyah = newFrom,
                toAyah = newTo,
                ayahValidationError = validation
            )
        }
    }

    fun updateFormFromAyah(from: Int) {
        _formState.value?.let { current ->
            val max = current.selectedSurah.totalAyahs
            val validFrom = from.coerceIn(1, max)
            val validTo = current.toAyah.coerceIn(validFrom, max)
            val validation = QuranData.validateAyahRange(current.selectedSurah.number, validFrom, validTo)
            _formState.value = current.copy(fromAyah = validFrom, toAyah = validTo, ayahValidationError = validation)
        }
    }

    fun updateFormToAyah(to: Int) {
        _formState.value?.let { current ->
            val max = current.selectedSurah.totalAyahs
            val validTo = to.coerceIn(current.fromAyah, max)
            val validation = QuranData.validateAyahRange(current.selectedSurah.number, current.fromAyah, validTo)
            _formState.value = current.copy(toAyah = validTo, ayahValidationError = validation)
        }
    }

    fun updateFormType(type: RecitationType) {
        _formState.value = _formState.value?.copy(recitationType = type)
    }

    fun updateFormDate(date: String) {
        _formState.value = _formState.value?.copy(date = date)
    }

    fun updateFormScore(score: Int) {
        val validScore = score.coerceIn(0, 100)
        val autoLevel = PerformanceLevel.fromScore(validScore)
        _formState.value = _formState.value?.copy(
            score = validScore,
            performanceLevel = autoLevel
        )
    }

    fun updateFormPerformanceLevel(level: PerformanceLevel) {
        _formState.value = _formState.value?.copy(performanceLevel = level)
    }

    fun updateErrorCount(type: String, delta: Int) {
        _formState.value?.let { current ->
            val mem = if (type == "mem") (current.memorizationErrors + delta).coerceAtLeast(0) else current.memorizationErrors
            val taj = if (type == "taj") (current.tajweedErrors + delta).coerceAtLeast(0) else current.tajweedErrors
            val rec = if (type == "rec") (current.recitationErrors + delta).coerceAtLeast(0) else current.recitationErrors
            val tash = if (type == "tash") (current.tashkeelErrors + delta).coerceAtLeast(0) else current.tashkeelErrors
            val waqf = if (type == "waqf") (current.waqfErrors + delta).coerceAtLeast(0) else current.waqfErrors
            val pron = if (type == "pron") (current.pronunciationErrors + delta).coerceAtLeast(0) else current.pronunciationErrors
            val forg = if (type == "forg") (current.forgettingErrors + delta).coerceAtLeast(0) else current.forgettingErrors
            val promp = if (type == "promp") (current.promptingErrors + delta).coerceAtLeast(0) else current.promptingErrors
            val mad = if (type == "mad") (current.madErrors + delta).coerceAtLeast(0) else current.madErrors
            val ghun = if (type == "ghun") (current.ghunnahErrors + delta).coerceAtLeast(0) else current.ghunnahErrors
            val oth = if (type == "oth") (current.otherErrors + delta).coerceAtLeast(0) else current.otherErrors

            val detailedCount = current.detailedErrors.size
            val total = mem + taj + rec + tash + waqf + pron + forg + promp + mad + ghun + oth + detailedCount
            val deduction = (mem * 2) + (forg * 2) + (promp * 2) + (taj * 1) + (rec * 1) + (tash * 1) + (waqf * 1) + (pron * 1) + (mad * 1) + (ghun * 1) + (oth * 1) + (detailedCount * 2)
            val suggestedScore = (100 - deduction).coerceIn(0, 100)
            val autoLevel = PerformanceLevel.fromScore(suggestedScore)

            _formState.value = current.copy(
                memorizationErrors = mem,
                tajweedErrors = taj,
                recitationErrors = rec,
                tashkeelErrors = tash,
                waqfErrors = waqf,
                pronunciationErrors = pron,
                forgettingErrors = forg,
                promptingErrors = promp,
                madErrors = mad,
                ghunnahErrors = ghun,
                otherErrors = oth,
                score = suggestedScore,
                performanceLevel = autoLevel
            )
        }
    }

    fun addDetailedError(ayah: Int, errorType: String, description: String, note: String) {
        _formState.value?.let { current ->
            val errorItem = QuranDetailedError(
                id = UUID.randomUUID().toString(),
                ayah = ayah.coerceIn(current.fromAyah, current.toAyah),
                errorType = errorType,
                description = description.trim(),
                note = note.trim()
            )
            val updatedErrors = current.detailedErrors + errorItem
            val currentScore = (current.score - 2).coerceAtLeast(0)
            val autoLevel = PerformanceLevel.fromScore(currentScore)
            _formState.value = current.copy(
                detailedErrors = updatedErrors,
                score = currentScore,
                performanceLevel = autoLevel
            )
        }
    }

    fun removeDetailedError(errorId: String) {
        _formState.value?.let { current ->
            val updatedErrors = current.detailedErrors.filter { it.id != errorId }
            _formState.value = current.copy(detailedErrors = updatedErrors)
        }
    }

    fun updateFormNotes(notes: String) {
        _formState.value = _formState.value?.copy(teacherNotes = notes)
    }

    fun saveRecitation() {
        val form = _formState.value ?: return
        val student = form.student ?: return

        val validationError = QuranData.validateAyahRange(form.selectedSurah.number, form.fromAyah, form.toAyah)
        if (validationError != null) {
            _formState.value = form.copy(errorMessage = validationError, ayahValidationError = validationError)
            return
        }

        if (form.isSaving) return

        viewModelScope.launch {
            _formState.value = form.copy(isSaving = true, errorMessage = null)
            try {
                val memErr = form.memorizationErrors
                val tajErr = form.tajweedErrors
                val recErr = form.recitationErrors
                val waqfErr = form.waqfErrors
                val totalErr = form.totalErrors
                val trimmedNotes = form.teacherNotes.trim()

                val record = QuranRecitationRecord(
                    id = form.recordId.ifBlank { UUID.randomUUID().toString() },
                    studentId = student.id,
                    studentName = student.name,
                    classId = student.classId.ifBlank { student.classRoom },
                    juz = form.selectedJuz,
                    surahNumber = form.selectedSurah.number,
                    surahName = form.selectedSurah.name,
                    surah = form.selectedSurah.name,
                    fromAyah = form.fromAyah,
                    toAyah = form.toAyah,
                    type = form.recitationType,
                    date = form.date,
                    score = form.score,
                    performanceLevel = form.performanceLevel,
                    memorizationErrors = memErr,
                    tajweedErrors = tajErr,
                    recitationErrors = recErr,
                    waqfErrors = waqfErr,
                    errorBreakdown = RecitationErrorBreakdown(
                        memorizationErrors = memErr,
                        tajweedErrors = tajErr,
                        recitationErrors = recErr,
                        tashkeelErrors = form.tashkeelErrors,
                        waqfErrors = waqfErr,
                        pronunciationErrors = form.pronunciationErrors,
                        forgettingErrors = form.forgettingErrors,
                        promptingErrors = form.promptingErrors,
                        madErrors = form.madErrors,
                        ghunnahErrors = form.ghunnahErrors,
                        otherErrors = form.otherErrors
                    ),
                    detailedErrors = form.detailedErrors,
                    totalErrors = totalErr,
                    notes = trimmedNotes,
                    teacherNotes = trimmedNotes,
                    planId = form.linkedPlanId,
                    createdAt = System.currentTimeMillis()
                )

                repository.saveQuranRecitation(record)
                _userMessage.value = "تم تسجيل جلسة ${form.recitationType.displayName} للطالب ${student.name} بنجاح ✅"
                _formState.value = null
            } catch (e: Exception) {
                _formState.value = form.copy(
                    isSaving = false,
                    errorMessage = "فشل حفظ التسميع: ${e.localizedMessage}"
                )
            }
        }
    }

    fun deleteRecitation(recordId: String) {
        viewModelScope.launch {
            try {
                repository.deleteQuranRecitation(recordId)
                _userMessage.value = "تم حذف سجل التسميع بنجاح"
            } catch (e: Exception) {
                _userMessage.value = "فشل حذف السجل: ${e.localizedMessage}"
            }
        }
    }

    // --- Plan Handling ---

    fun openPlanDialog(student: Student? = null, existingPlan: QuranMemorizationPlan? = null) {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = dateFormat.format(Date())

        if (existingPlan != null) {
            val surah = QuranData.getSurahByNumber(existingPlan.surahNumber) ?: QuranData.surahs[0]
            val matchedStudent = students.value.find { it.id == existingPlan.studentId }
            val validation = QuranData.validateAyahRange(surah.number, existingPlan.fromAyah, existingPlan.toAyah)
            _planFormState.value = PlanFormState(
                planId = existingPlan.id,
                student = matchedStudent,
                selectedSurah = surah,
                fromAyah = existingPlan.fromAyah,
                toAyah = existingPlan.toAyah,
                startDate = existingPlan.startDate.ifBlank { todayStr },
                expectedDate = existingPlan.expectedDate,
                weeklyGoal = existingPlan.weeklyGoal.ifBlank { "5 آيات أسبوعياً" },
                monthlyGoal = existingPlan.monthlyGoal.ifBlank { "20 آية شهرياً" },
                planType = existingPlan.type,
                status = existingPlan.status,
                notes = existingPlan.notes.ifBlank { existingPlan.teacherNotes },
                ayahValidationError = validation
            )
        } else {
            val targetStudent = student ?: students.value.firstOrNull()
            val validation = QuranData.validateAyahRange(1, 1, 7)
            _planFormState.value = PlanFormState(
                student = targetStudent,
                selectedSurah = QuranData.surahs[0],
                fromAyah = 1,
                toAyah = 7,
                startDate = todayStr,
                expectedDate = todayStr,
                weeklyGoal = "5 آيات أسبوعياً",
                monthlyGoal = "20 آية شهرياً",
                ayahValidationError = validation
            )
        }
    }

    fun closePlanDialog() {
        _planFormState.value = null
    }

    fun updatePlanStudent(student: Student) {
        _planFormState.value = _planFormState.value?.copy(student = student)
    }

    fun updatePlanSurah(surah: QuranSurah) {
        _planFormState.value?.let { current ->
            val newTo = current.toAyah.coerceAtMost(surah.totalAyahs).coerceAtLeast(1)
            val newFrom = current.fromAyah.coerceAtMost(newTo).coerceAtLeast(1)
            val validation = QuranData.validateAyahRange(surah.number, newFrom, newTo)
            _planFormState.value = current.copy(
                selectedSurah = surah,
                fromAyah = newFrom,
                toAyah = newTo,
                ayahValidationError = validation
            )
        }
    }

    fun updatePlanFromAyah(from: Int) {
        _planFormState.value?.let { current ->
            val max = current.selectedSurah.totalAyahs
            val validFrom = from.coerceIn(1, max)
            val validTo = current.toAyah.coerceIn(validFrom, max)
            val validation = QuranData.validateAyahRange(current.selectedSurah.number, validFrom, validTo)
            _planFormState.value = current.copy(fromAyah = validFrom, toAyah = validTo, ayahValidationError = validation)
        }
    }

    fun updatePlanToAyah(to: Int) {
        _planFormState.value?.let { current ->
            val max = current.selectedSurah.totalAyahs
            val validTo = to.coerceIn(current.fromAyah, max)
            val validation = QuranData.validateAyahRange(current.selectedSurah.number, current.fromAyah, validTo)
            _planFormState.value = current.copy(toAyah = validTo, ayahValidationError = validation)
        }
    }

    fun updatePlanType(type: RecitationType) {
        _planFormState.value = _planFormState.value?.copy(planType = type)
    }

    fun updatePlanStartDate(date: String) {
        _planFormState.value = _planFormState.value?.copy(startDate = date)
    }

    fun updatePlanExpectedDate(date: String) {
        _planFormState.value = _planFormState.value?.copy(expectedDate = date)
    }

    fun updatePlanWeeklyGoal(goal: String) {
        _planFormState.value = _planFormState.value?.copy(weeklyGoal = goal)
    }

    fun updatePlanMonthlyGoal(goal: String) {
        _planFormState.value = _planFormState.value?.copy(monthlyGoal = goal)
    }

    fun updatePlanStatusInForm(status: MemorizationPlanStatus) {
        _planFormState.value = _planFormState.value?.copy(status = status)
    }

    fun updatePlanNotes(notes: String) {
        _planFormState.value = _planFormState.value?.copy(notes = notes)
    }

    fun savePlan() {
        val form = _planFormState.value ?: return
        val student = form.student ?: return

        val validationError = QuranData.validateAyahRange(form.selectedSurah.number, form.fromAyah, form.toAyah)
        if (validationError != null) {
            _planFormState.value = form.copy(errorMessage = validationError, ayahValidationError = validationError)
            return
        }

        if (form.isSaving) return

        viewModelScope.launch {
            _planFormState.value = form.copy(isSaving = true, errorMessage = null)
            try {
                val plan = QuranMemorizationPlan(
                    id = form.planId.ifBlank { UUID.randomUUID().toString() },
                    studentId = student.id,
                    studentName = student.name,
                    classId = student.classId.ifBlank { student.classRoom },
                    surahNumber = form.selectedSurah.number,
                    surahName = form.selectedSurah.name,
                    fromAyah = form.fromAyah,
                    toAyah = form.toAyah,
                    startDate = form.startDate,
                    expectedDate = form.expectedDate,
                    weeklyGoal = form.weeklyGoal.trim(),
                    monthlyGoal = form.monthlyGoal.trim(),
                    targetAyahsCount = (form.toAyah - form.fromAyah + 1).coerceAtLeast(1),
                    type = form.planType,
                    status = form.status,
                    teacherNotes = form.notes.trim(),
                    notes = form.notes.trim(),
                    createdAt = System.currentTimeMillis()
                )

                repository.saveQuranMemorizationPlan(plan)
                _userMessage.value = "تم حفظ خطة الحفظ للطالب ${student.name} بنجاح ✅"
                _planFormState.value = null
            } catch (e: Exception) {
                _planFormState.value = form.copy(
                    isSaving = false,
                    errorMessage = "فشل حفظ الخطة: ${e.localizedMessage}"
                )
            }
        }
    }

    fun updatePlanStatus(planId: String, status: MemorizationPlanStatus) {
        viewModelScope.launch {
            try {
                repository.updateQuranPlanStatus(planId, status)
                _userMessage.value = "تم تحديث حالة الخطة إلى (${status.displayName})"
            } catch (e: Exception) {
                _userMessage.value = "فشل تحديث الحالة: ${e.localizedMessage}"
            }
        }
    }

    fun deletePlan(planId: String) {
        viewModelScope.launch {
            try {
                repository.deleteQuranMemorizationPlan(planId)
                _userMessage.value = "تم حذف خطة الحفظ"
            } catch (e: Exception) {
                _userMessage.value = "فشل حذف الخطة: ${e.localizedMessage}"
            }
        }
    }
}
