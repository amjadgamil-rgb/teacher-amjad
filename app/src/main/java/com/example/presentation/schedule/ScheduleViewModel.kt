package com.example.presentation.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirebaseInitializer
import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

enum class ScheduleViewMode {
    DAY, WEEK
}

data class ScheduleUiState(
    val isLoading: Boolean = true,
    val selectedDate: String = "", // "yyyy-MM-dd"
    val viewMode: ScheduleViewMode = ScheduleViewMode.DAY,
    val selectedTypeFilter: ScheduleEventType? = null,
    val selectedClassFilter: String? = null,
    val weekDays: List<WeekDayItem> = emptyList(),
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val isFilterSheetOpen: Boolean = false,
    val isAddEditOpen: Boolean = false,
    val editingEvent: ScheduleEvent? = null,
    val eventToCancel: ScheduleEvent? = null,
    val eventToDelete: ScheduleEvent? = null
)

data class WeekDayItem(
    val dateStr: String, // "yyyy-MM-dd"
    val dayNameArabic: String, // "السبت", "الأحد", etc.
    val dayNumber: String, // "27"
    val isToday: Boolean,
    val isSelected: Boolean,
    val eventsCount: Int = 0
)

class ScheduleViewModel(
    private val repository: AppRepository
) : ViewModel() {

    private val currentTeacherId: String
        get() = try {
            FirebaseInitializer.auth.currentUser?.uid ?: ""
        } catch (e: Exception) {
            ""
        }

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val todayStr: String
        get() = dateFormat.format(Date())

    private val _uiState = MutableStateFlow(
        ScheduleUiState(
            selectedDate = todayStr,
            weekDays = generateWeekDays(todayStr, todayStr)
        )
    )
    val uiState: StateFlow<ScheduleUiState> = _uiState.asStateFlow()

    // Base flows
    val allEvents: StateFlow<List<ScheduleEvent>> = repository.getScheduleEvents(teacherId = currentTeacherId)
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    val classes: StateFlow<List<ClassRoom>> = repository.getClassRooms()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    val students: StateFlow<List<Student>> = repository.getStudents()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    val exams: StateFlow<List<Exam>> = repository.getExams()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    val assignments: StateFlow<List<Assignment>> = repository.getAssignments()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    // Filtered events for selected date
    val dayEvents: StateFlow<List<ScheduleEvent>> = combine(
        allEvents,
        _uiState
    ) { events, state ->
        events.filter { event ->
            val matchesDate = event.date == state.selectedDate
            val matchesType = state.selectedTypeFilter == null || event.type == state.selectedTypeFilter
            val matchesClass = state.selectedClassFilter == null || event.classId == state.selectedClassFilter
            matchesDate && matchesType && matchesClass
        }.sortedBy { it.startTime }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    // Events grouped by date for week view
    val weekEventsMap: StateFlow<Map<String, List<ScheduleEvent>>> = combine(
        allEvents,
        _uiState
    ) { events, state ->
        val weekDates = state.weekDays.map { it.dateStr }.toSet()
        events.filter { event ->
            val inWeek = weekDates.contains(event.date)
            val matchesType = state.selectedTypeFilter == null || event.type == state.selectedTypeFilter
            val matchesClass = state.selectedClassFilter == null || event.classId == state.selectedClassFilter
            inWeek && matchesType && matchesClass
        }.groupBy { it.date }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyMap())

    init {
        // Update week days whenever allEvents or selectedDate changes
        viewModelScope.launch {
            combine(allEvents, _uiState.map { it.selectedDate }.distinctUntilChanged()) { events, selDate ->
                generateWeekDays(selDate, selDate, events)
            }.collect { updatedDays ->
                _uiState.update { it.copy(weekDays = updatedDays, isLoading = false) }
            }
        }
    }

    fun selectDate(date: String) {
        _uiState.update { 
            val updatedWeek = generateWeekDays(date, date, allEvents.value)
            it.copy(selectedDate = date, weekDays = updatedWeek) 
        }
    }

    fun setViewMode(mode: ScheduleViewMode) {
        _uiState.update { it.copy(viewMode = mode) }
    }

    fun setTypeFilter(type: ScheduleEventType?) {
        _uiState.update { it.copy(selectedTypeFilter = type) }
    }

    fun setClassFilter(classId: String?) {
        _uiState.update { it.copy(selectedClassFilter = classId) }
    }

    fun toggleFilterSheet(isOpen: Boolean) {
        _uiState.update { it.copy(isFilterSheetOpen = isOpen) }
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
        } catch (e: Exception) {
            // fallback
        }
    }

    fun navigateWeek(offset: Int) {
        try {
            val cal = Calendar.getInstance()
            val parsed = dateFormat.parse(_uiState.value.selectedDate) ?: Date()
            cal.time = parsed
            cal.add(Calendar.WEEK_OF_YEAR, offset)
            val newDateStr = dateFormat.format(cal.time)
            selectDate(newDateStr)
        } catch (e: Exception) {
            // fallback
        }
    }

    fun openAddDialog() {
        _uiState.update { it.copy(isAddEditOpen = true, editingEvent = null) }
    }

    fun openEditDialog(event: ScheduleEvent) {
        _uiState.update { it.copy(isAddEditOpen = true, editingEvent = event) }
    }

    fun closeAddEditDialog() {
        _uiState.update { it.copy(isAddEditOpen = false, editingEvent = null) }
    }

    fun openCancelDialog(event: ScheduleEvent) {
        _uiState.update { it.copy(eventToCancel = event) }
    }

    fun closeCancelDialog() {
        _uiState.update { it.copy(eventToCancel = null) }
    }

    fun openDeleteDialog(event: ScheduleEvent) {
        _uiState.update { it.copy(eventToDelete = event) }
    }

    fun closeDeleteDialog() {
        _uiState.update { it.copy(eventToDelete = null) }
    }

    fun checkConflicts(
        date: String,
        startTime: String,
        endTime: String,
        excludeId: String? = null
    ): List<ScheduleEvent> {
        val startEpoch = ScheduleEvent.parseToEpoch(date, startTime)
        val endEpoch = ScheduleEvent.parseToEpoch(date, endTime)

        return allEvents.value.filter { event ->
            if (event.id == excludeId || event.isCancelled || event.date != date) return@filter false
            val evStart = if (event.startAt > 0L) event.startAt else ScheduleEvent.parseToEpoch(event.date, event.startTime)
            val evEnd = if (event.endAt > 0L) event.endAt else ScheduleEvent.parseToEpoch(event.date, event.endTime)
            // Overlapping condition
            startEpoch < evEnd && endEpoch > evStart
        }
    }

    fun saveEvent(event: ScheduleEvent) {
        viewModelScope.launch {
            try {
                val teacherId = currentTeacherId
                val eventToSave = event.copy(
                    teacherId = if (event.teacherId.isNotBlank()) event.teacherId else teacherId,
                    teacherName = "الأستاذ أمجد",
                    startAt = ScheduleEvent.parseToEpoch(event.date, event.startTime),
                    endAt = ScheduleEvent.parseToEpoch(event.date, event.endTime)
                )

                if (event.id.isBlank()) {
                    repository.addScheduleEvent(eventToSave)
                    _uiState.update { 
                        it.copy(
                            isAddEditOpen = false,
                            editingEvent = null,
                            successMessage = "تم إضافة الموعد بنجاح 📅"
                        ) 
                    }
                } else {
                    repository.updateScheduleEvent(eventToSave)
                    _uiState.update { 
                        it.copy(
                            isAddEditOpen = false,
                            editingEvent = null,
                            successMessage = "تم تحديث الموعد بنجاح ✨"
                        ) 
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "تعذر حفظ الموعد: ${e.localizedMessage}") }
            }
        }
    }

    fun confirmCancelEvent(reason: String) {
        val event = _uiState.value.eventToCancel ?: return
        viewModelScope.launch {
            try {
                repository.cancelScheduleEvent(event.id, reason)
                _uiState.update { it.copy(eventToCancel = null, successMessage = "تم إلغاء الموعد وإشعار الطلاب ⚠️") }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "تعذر إلغاء الموعد: ${e.localizedMessage}") }
            }
        }
    }

    fun confirmDeleteEvent() {
        val event = _uiState.value.eventToDelete ?: return
        viewModelScope.launch {
            try {
                repository.deleteScheduleEvent(event.id)
                _uiState.update { it.copy(eventToDelete = null, successMessage = "تم حذف الموعد نهائياً 🗑️") }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "تعذر حذف الموعد: ${e.localizedMessage}") }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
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

        // Move to Saturday of this week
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
