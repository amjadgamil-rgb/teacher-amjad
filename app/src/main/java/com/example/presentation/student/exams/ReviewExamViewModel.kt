package com.example.presentation.student.exams

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.auth.UserRoleManager
import com.example.domain.model.Exam
import com.example.domain.model.ExamSubmission
import com.example.domain.model.ExamSubmissionStatus
import com.example.domain.model.Question
import com.example.domain.repository.AppRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class ReviewExamViewModel(private val repository: AppRepository) : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val _studentId = MutableStateFlow("")

    private val _exam = MutableStateFlow<Exam?>(null)
    val exam: StateFlow<Exam?> = _exam.asStateFlow()

    private val _submission = MutableStateFlow<ExamSubmission?>(null)
    val submission: StateFlow<ExamSubmission?> = _submission.asStateFlow()

    private val _questions = MutableStateFlow<List<Question>>(emptyList())
    val questions: StateFlow<List<Question>> = _questions.asStateFlow()

    init {
        val currentUid = auth.currentUser?.uid ?: ""
        val profile = UserRoleManager.currentUserProfile.value
        val resolvedId = UserRoleManager.activeStudentId.value.ifBlank { profile?.id?.ifBlank { currentUid } ?: currentUid }
        _studentId.value = resolvedId

        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(
                repository.getStudents(),
                UserRoleManager.activeStudentId
            ) { all, activeId ->
                UserRoleManager.resolveActiveStudent(all, activeId)
            }.collect { student ->
                student?.let {
                    _studentId.value = it.id.ifBlank { currentUid }
                }
            }
        }
    }

    fun loadReviewData(examId: String) {
        viewModelScope.launch {
            repository.getExamById(examId).collect { _exam.value = it }
        }
        viewModelScope.launch {
            repository.getQuestionsForExam(examId).collect { _questions.value = it }
        }
        viewModelScope.launch {
            val currentUid = auth.currentUser?.uid ?: ""
            val sId = _studentId.value.ifBlank { currentUid }
            
            if (sId.isNotBlank()) {
                launch {
                    repository.getStudentExamSubmissions(sId).collect { list ->
                        updateMatchingSubmission(list, examId)
                    }
                }
            }
            if (currentUid.isNotBlank() && currentUid != sId) {
                launch {
                    repository.getStudentExamSubmissions(currentUid).collect { list ->
                        updateMatchingSubmission(list, examId)
                    }
                }
            }
            launch {
                repository.getExamSubmissions(examId).collect { list ->
                    val matching = list.filter { it.studentId == sId || it.uid == currentUid || it.studentId == currentUid }
                    updateMatchingSubmission(matching, examId)
                }
            }
        }
    }

    private fun updateMatchingSubmission(list: List<ExamSubmission>, examId: String) {
        val matching = list.filter { it.examId == examId && it.status == ExamSubmissionStatus.COMPLETED }
        val latest = matching.maxByOrNull { it.submittedAt }
        if (latest != null) {
            _submission.value = latest
        }
    }
}
