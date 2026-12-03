package com.example.presentation.attendance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.ClassRoom
import com.example.domain.model.Student
import com.example.domain.repository.AppRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

private data class HistoryFilterState(
    val classId: String? = null,
    val studentId: String? = null,
    val status: AttendanceStatus? = null,
    val query: String = ""
)

class AttendanceHistoryViewModel(private val repository: AppRepository) : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val teacherId = auth.currentUser?.uid ?: ""

    val classes: StateFlow<List<ClassRoom>> = repository.getClassRooms()
        .map { list ->
            list.filter {
                val tid = auth.currentUser?.uid ?: teacherId
                tid.isEmpty() || it.teacherId.isEmpty() || it.teacherId == "amjad_teacher_default" || it.teacherId == tid
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val students: StateFlow<List<Student>> = combine(
        repository.getStudents(),
        com.example.domain.section.EducationalSectionManager.currentSection
    ) { list, section ->
        when (section) {
            com.example.domain.section.EducationalSection.QURAN -> list.filter { it.isQuranStudent }
            com.example.domain.section.EducationalSection.SCHOOL -> list.filter { it.isSchoolStudent }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedClassId = MutableStateFlow<String?>(null)
    val selectedClassId = _selectedClassId.asStateFlow()

    private val _selectedStudentId = MutableStateFlow<String?>(null)
    val selectedStudentId = _selectedStudentId.asStateFlow()

    private val _selectedStatus = MutableStateFlow<AttendanceStatus?>(null)
    val selectedStatus = _selectedStatus.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _allRecords = MutableStateFlow<List<AttendanceRecord>>(emptyList())
    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val filterState: Flow<HistoryFilterState> = combine(
        _selectedClassId,
        _selectedStudentId,
        _selectedStatus,
        _searchQuery
    ) { classId, studentId, status, query ->
        HistoryFilterState(classId, studentId, status, query)
    }

    val filteredRecords: StateFlow<List<AttendanceRecord>> = combine(
        _allRecords,
        filterState,
        students
    ) { records, filter, studentList ->
        val studentMap = studentList.associateBy { it.id }
        records.filter { record ->
            val matchClass = filter.classId == null || record.classRoomId == filter.classId || record.classId == filter.classId
            val matchStudent = filter.studentId == null || record.studentId == filter.studentId
            val matchStatus = filter.status == null || record.status == filter.status
            val stdName = studentMap[record.studentId]?.name ?: record.studentName
            val matchQuery = filter.query.isBlank() ||
                    stdName.contains(filter.query, ignoreCase = true) ||
                    record.date.contains(filter.query, ignoreCase = true) ||
                    record.note.contains(filter.query, ignoreCase = true) ||
                    record.notes.contains(filter.query, ignoreCase = true)

            matchClass && matchStudent && matchStatus && matchQuery
        }.sortedByDescending { it.date }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        loadHistory()
    }

    fun selectClass(classId: String?) {
        _selectedClassId.value = classId
        if (classId != null && _selectedStudentId.value != null) {
            val std = students.value.find { it.id == _selectedStudentId.value }
            if (std != null && std.classId != classId && std.classRoom != classId) {
                _selectedStudentId.value = null
            }
        }
    }

    fun selectStudent(studentId: String?) {
        _selectedStudentId.value = studentId
    }

    fun selectStatus(status: AttendanceStatus?) {
        _selectedStatus.value = status
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun loadHistory() {
        _isLoading.value = true
        viewModelScope.launch {
            try {
                repository.getAllAttendanceRecords().collect { allRecords ->
                    _allRecords.value = allRecords
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                _isLoading.value = false
            }
        }
    }
}
