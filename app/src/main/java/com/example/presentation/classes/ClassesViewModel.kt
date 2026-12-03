package com.example.presentation.classes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.ClassRoom
import com.example.domain.model.ClassStatus
import com.example.domain.repository.AppRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class ClassFilterType(val title: String) {
    ALL("الكل"),
    ACTIVE("النشطة"),
    INACTIVE("غير النشطة")
}

class ClassesViewModel(private val repository: AppRepository) : ViewModel() {
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _selectedFilter = MutableStateFlow(ClassFilterType.ALL)
    val selectedFilter: StateFlow<ClassFilterType> = _selectedFilter

    val allClasses: StateFlow<List<ClassRoom>> = combine(
        repository.getClassRooms(),
        repository.getStudents(),
        repository.getAllExamSubmissions()
    ) { classesList, studentsList, examSubs ->
        classesList.map { cls ->
            val classStudents = studentsList.filter { 
                it.classId == cls.id || it.classRoom == cls.id || it.classRoom == cls.name 
            }
            val studentIds = classStudents.map { it.id }.toSet()
            val classExamSubs = examSubs.filter { studentIds.contains(it.studentId) }
            val avg = if (classExamSubs.isNotEmpty()) {
                classExamSubs.map { it.score }.average()
            } else 0.0

            cls.copy(
                studentCount = classStudents.size,
                averageScore = avg
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredClasses: StateFlow<List<ClassRoom>> = combine(
        allClasses,
        _searchQuery,
        _selectedFilter,
        com.example.domain.section.EducationalSectionManager.currentSection
    ) { list, query, filter, section ->
        list.filter { cls ->
            val matchesSection = when (section) {
                com.example.domain.section.EducationalSection.QURAN -> 
                    cls.name.contains("حلقة", ignoreCase = true) || cls.name.contains("ربيعة", ignoreCase = true) || cls.grade.contains("حلقة", ignoreCase = true) || cls.grade.contains("قرآن", ignoreCase = true)
                com.example.domain.section.EducationalSection.SCHOOL ->
                    !cls.name.contains("حلقة", ignoreCase = true) && !cls.name.contains("ربيعة", ignoreCase = true) && !cls.grade.contains("حلقة", ignoreCase = true) && !cls.grade.contains("قرآن", ignoreCase = true)
            }

            val matchesQuery = query.isBlank() || 
                cls.name.contains(query, ignoreCase = true) || 
                cls.grade.contains(query, ignoreCase = true) ||
                cls.academicYear.contains(query, ignoreCase = true) ||
                cls.description.contains(query, ignoreCase = true)

            val matchesFilter = when (filter) {
                ClassFilterType.ALL -> true
                ClassFilterType.ACTIVE -> cls.status == ClassStatus.ACTIVE
                ClassFilterType.INACTIVE -> cls.status == ClassStatus.INACTIVE
            }

            matchesSection && matchesQuery && matchesFilter
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: ClassFilterType) {
        _selectedFilter.value = filter
    }

    fun addClassRoom(
        name: String, 
        grade: String, 
        description: String = "", 
        academicYear: String = "1447/1448 هـ",
        status: ClassStatus = ClassStatus.ACTIVE
    ) {
        if (name.isBlank()) {
            _error.value = "يرجى كتابة اسم الفصل"
            return
        }
        viewModelScope.launch {
            try {
                _isLoading.value = true
                repository.addClassRoom(
                    ClassRoom(
                        name = name.trim(),
                        grade = grade.trim(),
                        description = description.trim(),
                        academicYear = academicYear.trim().ifBlank { "1447/1448 هـ" },
                        status = status
                    )
                )
                _error.value = null
            } catch (e: Exception) {
                _error.value = e.message ?: "حدث خطأ أثناء إضافة الفصل"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateClassRoom(classRoom: ClassRoom) {
        if (classRoom.name.isBlank()) {
            _error.value = "لا يمكن ترك اسم الفصل فارغاً"
            return
        }
        viewModelScope.launch {
            try {
                _isLoading.value = true
                repository.updateClassRoom(classRoom)
                _error.value = null
            } catch (e: Exception) {
                _error.value = e.message ?: "حدث خطأ أثناء تعديل الفصل"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun toggleClassStatus(classRoom: ClassRoom) {
        val newStatus = if (classRoom.status == ClassStatus.ACTIVE) ClassStatus.INACTIVE else ClassStatus.ACTIVE
        updateClassRoom(classRoom.copy(status = newStatus))
    }

    fun deleteClassRoom(id: String) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                repository.deleteClassRoom(id)
                _error.value = null
            } catch (e: Exception) {
                _error.value = e.message ?: "حدث خطأ أثناء حذف الفصل"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun clearError() {
        _error.value = null
    }
}


