package com.example.presentation.exams

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.Exam
import com.example.domain.model.ExamStatus
import com.example.domain.repository.AppRepository
import com.example.domain.util.ExamCodeGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ExamDetailViewModel(private val repository: AppRepository) : ViewModel() {
    private val _exam = MutableStateFlow<Exam?>(null)
    val exam: StateFlow<Exam?> = _exam.asStateFlow()

    private val _submissionsCount = MutableStateFlow(0)
    val submissionsCount: StateFlow<Int> = _submissionsCount.asStateFlow()

    fun loadExam(id: String) {
        viewModelScope.launch {
            repository.getExamById(id).collect {
                _exam.value = it
            }
        }
        viewModelScope.launch {
            repository.getExamSubmissions(id).collect { subs ->
                _submissionsCount.value = subs.size
            }
        }
    }

    fun deleteExam(id: String) {
        viewModelScope.launch {
            repository.deleteExam(id)
        }
    }

    fun changeStatus(newStatus: ExamStatus) {
        viewModelScope.launch {
            _exam.value?.let {
                val updated = it.copy(status = newStatus)
                repository.updateExam(updated)
            }
        }
    }

    fun regenerateAccessCode() {
        viewModelScope.launch {
            _exam.value?.let { current ->
                val newCode = ExamCodeGenerator.generateUniqueCode(repository, current.id)
                val updated = current.copy(accessCode = newCode, isAccessCodeEnabled = true)
                repository.updateExam(updated)
            }
        }
    }

    fun toggleAccessCode(enabled: Boolean) {
        viewModelScope.launch {
            _exam.value?.let { current ->
                val updated = current.copy(isAccessCodeEnabled = enabled)
                repository.updateExam(updated)
            }
        }
    }

    fun updateAccessCode(newCode: String) {
        viewModelScope.launch {
            _exam.value?.let { current ->
                val clean = newCode.trim()
                if (clean.length == 6) {
                    val updated = current.copy(accessCode = clean)
                    repository.updateExam(updated)
                }
            }
        }
    }
}
