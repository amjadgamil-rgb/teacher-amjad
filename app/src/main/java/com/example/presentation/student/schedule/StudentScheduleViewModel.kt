package com.example.presentation.student.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirebaseInitializer
import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import com.example.presentation.schedule.ScheduleViewMode
import com.example.presentation.schedule.WeekDayItem
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class StudentScheduleUiState(
    val isLoading: Boolean = true,
    val selectedDate: String = "",
    val viewMode: ScheduleViewMode = ScheduleViewMode.DAY,
    val weekDays: List<WeekDayItem> = emptyList(),
    val studentClassId: String = "",
    val studentId: String = ""
)

class StudentScheduleViewModel(
    private val repository: AppRepository
) : ViewModel() {

    private val currentUserId: String
        get() = try {
            FirebaseInitializer.auth.currentUser?.uid ?: ""
        } catch (e: Exception) {
            ""
        }

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val todayStr: String
        get() = dateFormat.format(Date())

    private val _uiState = MutableStateFlow(
        StudentScheduleUiState(
            selectedDate = todayStr,
            studentId = currentUserId
        )
    )
    val uiState: StateFlow<StudentScheduleUiState> = _uiState.asStateFlow()

    val activeStudent: StateFlow<Student?> = combine(
        repository.getStudents(),
        com.example.domain.auth.UserRoleManager.activeStudentId
    ) { all, activeId ->
        com.example.domain.auth.UserRoleManager.resolveActiveStudent(all, activeId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Load student profile to get classId
    val userProfile: StateFlow<AppUser?> = repository.getUserProfile(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allStudentEvents: StateFlow<List<ScheduleEvent>> = combine(
        repository.getScheduleEvents(),
        userProfile,
        activeStudent
    ) { events, profile, student ->
        val userClassId = student?.classId?.ifBlank { profile?.classId ?: "" } ?: profile?.classId ?: ""
        val uid = student?.id?.ifBlank { currentUserId } ?: currentUserId
        val isQuran = student?.isQuranStudent ?: true

        events.filter { event ->
            if (!event.visibleToStudents) return@filter false
            // Class match or section match or empty class
            val classMatches = event.classId.isBlank() ||
                (userClassId.isNotBlank() && event.classId == userClassId) ||
                (isQuran && event.classId.contains("quran", ignoreCase = true)) ||
                (!isQuran && event.classId.contains("school", ignoreCase = true))
            // Student list match
            val studentMatches = event.studentIds.isEmpty() || event.studentIds.contains(uid) || event.studentIds.contains(currentUserId)
            classMatches && studentMatches
        }.sortedWith(compareBy({ it.date }, { it.startTime }))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Events for selected day
    val selectedDayEvents: StateFlow<List<ScheduleEvent>> = combine(
        allStudentEvents,
        _uiState
    ) { events, state ->
        events.filter { it.date == state.selectedDate }.sortedBy { it.startTime }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Today's events
    val todayEvents: StateFlow<List<ScheduleEvent>> = allStudentEvents.map { events ->
        events.filter { it.date == todayStr }.sortedBy { it.startTime }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Closest upcoming event today for widget
    val closestUpcomingEventToday: StateFlow<ScheduleEvent?> = todayEvents.map { events ->
        val now = System.currentTimeMillis()
        events.filter { !it.isCancelled && it.calculateStatus(now) != ScheduleStatus.COMPLETED }
            .minByOrNull { it.startAt.takeIf { s -> s > 0 } ?: ScheduleEvent.parseToEpoch(it.date, it.startTime) }
            ?: events.firstOrNull { !it.isCancelled }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        viewModelScope.launch {
            combine(allStudentEvents, _uiState.map { it.selectedDate }.distinctUntilChanged()) { events, selDate ->
                generateWeekDays(selDate, selDate, events)
            }.collect { updatedDays ->
                _uiState.update { it.copy(weekDays = updatedDays, isLoading = false) }
            }
        }
    }

    fun selectDate(date: String) {
        _uiState.update { 
            val updatedWeek = generateWeekDays(date, date, allStudentEvents.value)
            it.copy(selectedDate = date, weekDays = updatedWeek) 
        }
    }

    fun setViewMode(mode: ScheduleViewMode) {
        _uiState.update { it.copy(viewMode = mode) }
    }

    fun goToToday() {
        selectDate(todayStr)
    }

    fun navigateDay(offset: Int) {
        try {
            val cal = Calendar.getInstance()
            val parsed = dateFormat.parse(_uiState.value.selectedDate) ?: Date()
            cal.time = parsed
            cal.add(Calendar.DAY_OF_YEAR, offset)
            val newDateStr = dateFormat.format(cal.time)
            selectDate(newDateStr)
        } catch (e: Exception) {}
    }

    fun navigateWeek(offset: Int) {
        try {
            val cal = Calendar.getInstance()
            val parsed = dateFormat.parse(_uiState.value.selectedDate) ?: Date()
            cal.time = parsed
            cal.add(Calendar.WEEK_OF_YEAR, offset)
            val newDateStr = dateFormat.format(cal.time)
            selectDate(newDateStr)
        } catch (e: Exception) {}
    }

    private fun generateWeekDays(
        pivotDateStr: String,
        selectedDateStr: String,
        events: List<ScheduleEvent> = emptyList()
    ): List<WeekDayItem> {
        val cal = Calendar.getInstance()
        val parsed = try { dateFormat.parse(pivotDateStr) ?: Date() } catch (e: Exception) { Date() }
        cal.time = parsed
        cal.firstDayOfWeek = Calendar.SATURDAY

        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val diff = if (dayOfWeek == Calendar.SATURDAY) 0 else (dayOfWeek - Calendar.SATURDAY + 7) % 7
        cal.add(Calendar.DAY_OF_YEAR, -diff)

        val dayNames = listOf("السبت", "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة")
        val result = mutableListOf<WeekDayItem>()

        for (i in 0..6) {
            val dStr = dateFormat.format(cal.time)
            val dNum = SimpleDateFormat("d", Locale.US).format(cal.time)
            val isToday = dStr == todayStr
            val isSelected = dStr == selectedDateStr
            val count = events.count { it.date == dStr && !it.isCancelled }

            result.add(
                WeekDayItem(
                    dateStr = dStr,
                    dayNameArabic = dayNames[i],
                    dayNumber = dNum,
                    isToday = isToday,
                    isSelected = isSelected,
                    eventsCount = count
                )
            )
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }

        return result
    }
}
