package com.example.presentation.assignments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.Assignment
import com.example.domain.model.AssignmentStatus
import com.example.domain.model.Student
import com.example.domain.model.Submission
import com.example.domain.model.SubmissionStatus
import com.example.domain.repository.AppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class AssignmentDetailViewModel(private val repository: AppRepository) : ViewModel() {

    private val _assignment = MutableStateFlow<Assignment?>(null)
    val assignment: StateFlow<Assignment?> = _assignment.asStateFlow()
    
    private val _students = MutableStateFlow<List<Student>>(emptyList())
    val students: StateFlow<List<Student>> = _students.asStateFlow()

    private val _submissions = MutableStateFlow<List<Submission>>(emptyList())
    val submissions: StateFlow<List<Submission>> = _submissions.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun loadAssignment(id: String) {
        viewModelScope.launch {
            _isLoading.value = true
            repository.getAssignmentById(id).collect { assignmentObj ->
                _assignment.value = assignmentObj
                if (assignmentObj != null) {
                    // Fetch students for this class
                    repository.getStudents().collect { allStudents ->
                        val classStudents = allStudents.filter { it.classId == assignmentObj.classId }
                        val filteredStudents = if (assignmentObj.studentIds.isNotEmpty()) {
                            classStudents.filter { assignmentObj.studentIds.contains(it.id) }
                        } else {
                            classStudents
                        }
                        _students.value = filteredStudents
                    }
                }
                _isLoading.value = false
            }
        }
        viewModelScope.launch {
            repository.getSubmissionsForAssignment(id).collect { subs ->
                _submissions.value = subs
            }
        }
    }

    fun deleteAssignment(id: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            try {
                repository.deleteAssignment(id)
                onDeleted()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun changeStatus(newStatus: AssignmentStatus) {
        viewModelScope.launch {
            _assignment.value?.let {
                val updated = it.copy(status = newStatus)
                repository.updateAssignment(updated)
                _assignment.value = updated
            }
        }
    }
}
