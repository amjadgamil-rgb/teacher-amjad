package com.example.presentation.assignments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.Assignment
import com.example.domain.model.AssignmentStatus
import com.example.domain.model.ClassRoom
import com.example.domain.repository.AppRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class AssignmentsViewModel(private val repository: AppRepository) : ViewModel() {
    private val currentUserId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _selectedTab = MutableStateFlow(0) // 0: الكل, 1: منشورة, 2: مسودة, 3: مغلقة
    val selectedTab: StateFlow<Int> = _selectedTab
    
    val searchQuery = MutableStateFlow("")
    
    val selectedClassFilter = MutableStateFlow("") // "" = All classes
    
    private val _classes = MutableStateFlow<List<ClassRoom>>(emptyList())
    val classes: StateFlow<List<ClassRoom>> = _classes.asStateFlow()

    init {
        loadClasses()
    }

    private fun loadClasses() {
        viewModelScope.launch(Dispatchers.Default) {
            repository.getClassRooms().collect { allClasses ->
                _classes.value = if (currentUserId.isNotBlank()) {
                    allClasses.filter { it.teacherId.isBlank() || it.teacherId == "amjad_teacher_default" || it.teacherId == currentUserId }
                } else allClasses
            }
        }
    }
    
    private val _rawTeacherAssignments = MutableStateFlow<List<Assignment>>(emptyList())
    val rawTeacherAssignments: StateFlow<List<Assignment>> = _rawTeacherAssignments.asStateFlow()

    val totalCount = MutableStateFlow(0)
    val publishedCount = MutableStateFlow(0)
    val activeCount = MutableStateFlow(0)
    val pendingGradingCount = MutableStateFlow(0)
    val endedCount = MutableStateFlow(0)

    val assignments: StateFlow<List<Assignment>> = combine(
        repository.getAssignments()
            .onStart { _isLoading.value = true }
            .catch { e -> 
                _error.value = e.message
                _isLoading.value = false
            },
        _selectedTab,
        selectedClassFilter,
        searchQuery
    ) { assignmentsList, tab, classFilter, query ->
        _isLoading.value = false
        val teacherAssignments = if (currentUserId.isNotBlank()) {
            assignmentsList.filter { it.teacherId.isBlank() || it.teacherId == "amjad_teacher_default" || it.teacherId == currentUserId }
        } else assignmentsList
        
        _rawTeacherAssignments.value = teacherAssignments
        totalCount.value = teacherAssignments.size
        publishedCount.value = teacherAssignments.count { it.isPublished }
        activeCount.value = teacherAssignments.count { (it.status == AssignmentStatus.PUBLISHED || it.status == AssignmentStatus.ACTIVE) && !it.isClosed }
        pendingGradingCount.value = teacherAssignments.count { it.submittedCount > 0 }
        endedCount.value = teacherAssignments.count { it.isClosed || it.isExpired }

        // Tabs: 0: الكل, 1: نشطة, 2: بانتظار التصحيح, 3: مسودات, 4: منتهية
        val filteredByTab = when (tab) {
            1 -> teacherAssignments.filter { (it.status == AssignmentStatus.PUBLISHED || it.status == AssignmentStatus.ACTIVE) && !it.isClosed }
            2 -> teacherAssignments.filter { it.submittedCount > 0 }
            3 -> teacherAssignments.filter { it.isDraft }
            4 -> teacherAssignments.filter { it.isClosed || it.isExpired }
            else -> teacherAssignments
        }

        val filteredByClass = if (classFilter.isNotBlank()) {
            filteredByTab.filter { it.classId == classFilter }
        } else {
            filteredByTab
        }

        if (query.isBlank()) {
            filteredByClass
        } else {
            filteredByClass.filter {
                it.title.contains(query, ignoreCase = true) || 
                it.subject.contains(query, ignoreCase = true) ||
                it.classRoom.contains(query, ignoreCase = true) ||
                it.grade.contains(query, ignoreCase = true)
            }
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30000), emptyList())
    
    fun updateSelectedTab(index: Int) {
        _selectedTab.value = index
    }

    fun selectClassFilter(classId: String) {
        selectedClassFilter.value = classId
    }

    fun duplicateAssignment(assignment: Assignment, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                val newId = "asg_${System.currentTimeMillis()}_${(100..999).random()}"
                val duplicated = assignment.copy(
                    id = newId,
                    title = "${assignment.title} (نسخة)",
                    status = AssignmentStatus.DRAFT,
                    submittedCount = 0,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
                repository.addAssignment(duplicated)
                onComplete()
            } catch (e: Exception) {
                _error.value = "فشل في تكرار الواجب: ${e.message}"
            }
        }
    }

    fun deleteAssignment(id: String) {
        viewModelScope.launch {
            try {
                repository.deleteAssignment(id)
            } catch (e: Exception) {
                _error.value = "فشل في حذف الواجب"
            }
        }
    }
    
    fun clearError() {
        _error.value = null
    }
}
