package com.example.presentation.students

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.ClassRoom
import com.example.domain.model.Student
import com.example.domain.repository.AppRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StudentsUiState(
    val students: List<Student> = emptyList(),
    val totalStudents: Int = 0,
    val quranStudentsCount: Int = 0,
    val schoolStudentsCount: Int = 0,
    val isLoading: Boolean = false
)

class StudentsViewModel(private val repository: AppRepository) : ViewModel() {
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery
    
    private val _selectedClassFilter = MutableStateFlow("الكل")
    val selectedClassFilter: StateFlow<String> = _selectedClassFilter

    val uiState: StateFlow<StudentsUiState> = repository.getStudentsFlow()
        .map { studentList ->
            // Deduplicate by trimmed name to guarantee zero visual duplicates
            val distinctStudents = studentList.distinctBy { it.name.trim() }
            
            val quranCount = distinctStudents.count { it.studentType == "quran" || it.classId == "class_quran_rabiah" }
            val schoolCount = distinctStudents.count { it.studentType == "school" || it.isSchoolStudent }
            
            StudentsUiState(
                students = distinctStudents,
                totalStudents = distinctStudents.size,
                quranStudentsCount = quranCount,
                schoolStudentsCount = schoolCount,
                isLoading = false
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = StudentsUiState(isLoading = true)
        )

    val classes: StateFlow<List<ClassRoom>> = repository.getClassRooms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    val students: StateFlow<List<Student>> = combine(
        repository.getStudents(),
        _searchQuery,
        _selectedClassFilter,
        com.example.domain.section.EducationalSectionManager.currentSection
    ) { rawStudentsList, query, classFilter, section ->
        // Deduplicate by trimmed name to guarantee zero visual duplicates
        val distinctStudents = rawStudentsList.distinctBy { it.name.trim() }
        val trimmedQuery = query.trim()
        distinctStudents.filter { student ->
            val matchesSection = when (section) {
                com.example.domain.section.EducationalSection.QURAN -> student.studentType == "quran"
                com.example.domain.section.EducationalSection.SCHOOL -> student.studentType == "school" || student.studentType.isEmpty()
            }

            val matchesClass = classFilter == "الكل" || 
                               student.classId == classFilter || 
                               student.classRoom == classFilter || 
                               student.grade == classFilter

            val matchesQuery = trimmedQuery.isEmpty() ||
                               student.name.contains(trimmedQuery, ignoreCase = true) ||
                               student.studentNumber.contains(trimmedQuery, ignoreCase = true) ||
                               student.email.contains(trimmedQuery, ignoreCase = true) ||
                               student.phone.contains(trimmedQuery)

            matchesSection && matchesClass && matchesQuery
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }
    
    fun updateClassFilter(classFilter: String) {
        _selectedClassFilter.value = classFilter
    }

    fun resetFilter() {
        _searchQuery.value = ""
        _selectedClassFilter.value = "الكل"
    }

    fun deleteStudent(id: String) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                repository.deleteStudent(id)
                _error.value = null
            } catch (e: Exception) {
                _error.value = e.message ?: "حدث خطأ أثناء حذف الطالب"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun importStudentsBatch(newStudents: List<Student>, onComplete: (Int) -> Unit) {
        if (newStudents.isEmpty()) {
            onComplete(0)
            return
        }
        viewModelScope.launch {
            try {
                _isLoading.value = true
                var addedCount = 0
                val existingNames = uiState.value.students.map { it.name.trim() }.toSet()
                newStudents.forEach { student ->
                    if (student.name.trim().isNotBlank() && !existingNames.contains(student.name.trim())) {
                        repository.addStudent(student)
                        addedCount++
                    }
                }
                _error.value = null
                onComplete(addedCount)
            } catch (e: Exception) {
                _error.value = e.message ?: "حدث خطأ أثناء استيراد الطلاب"
                onComplete(0)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearError() {
        _error.value = null
    }
}

