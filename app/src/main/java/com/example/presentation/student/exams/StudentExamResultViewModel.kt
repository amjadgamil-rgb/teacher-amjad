package com.example.presentation.student.exams

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.auth.UserRoleManager
import com.example.domain.model.Exam
import com.example.domain.model.ExamSubmission
import com.example.domain.model.ExamSubmissionStatus
import com.example.domain.repository.AppRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class StudentExamResultViewModel(private val repository: AppRepository) : ViewModel() {
    
    private val auth = FirebaseAuth.getInstance()
    
    private val _studentId = MutableStateFlow("")
    private val _uid = MutableStateFlow("")

    private val _exam = MutableStateFlow<Exam?>(null)
    val exam: StateFlow<Exam?> = _exam.asStateFlow()
    
    private val _submission = MutableStateFlow<ExamSubmission?>(null)
    val submission: StateFlow<ExamSubmission?> = _submission.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var loadJob: Job? = null

    init {
        val currentUid = auth.currentUser?.uid ?: ""
        val profile = UserRoleManager.currentUserProfile.value
        val resolvedId = UserRoleManager.activeStudentId.value.ifBlank { profile?.id?.ifBlank { currentUid } ?: currentUid }
        
        _uid.value = currentUid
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

    fun loadResult(examId: String) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val currentUid = auth.currentUser?.uid ?: ""
            val sId = _studentId.value.ifBlank { currentUid }

            // 1. Fetch Exam metadata
            launch {
                try {
                    repository.getExamById(examId).collect { examObj ->
                        if (examObj != null) {
                            _exam.value = examObj
                        } else {
                            val allExams = repository.getExams().firstOrNull() ?: emptyList()
                            val found = allExams.find { it.id == examId }
                            if (found != null) {
                                _exam.value = found
                            }
                        }
                    }
                } catch (e: Exception) {
                    // Fallback to searching all exams
                    val allExams = repository.getExams().firstOrNull() ?: emptyList()
                    _exam.value = allExams.find { it.id == examId }
                }
            }

            // 2. Fetch Submission with multiple fallback strategies
            launch {
                // Strategy A: By studentId
                if (sId.isNotBlank()) {
                    launch {
                        repository.getStudentExamSubmissions(sId).collect { list ->
                            processSubmissionsList(list, examId)
                        }
                    }
                }

                // Strategy B: By uid if different
                if (currentUid.isNotBlank() && currentUid != sId) {
                    launch {
                        repository.getStudentExamSubmissions(currentUid).collect { list ->
                            processSubmissionsList(list, examId)
                        }
                    }
                }

                // Strategy C: By examId (local exam submissions)
                launch {
                    repository.getExamSubmissions(examId).collect { list ->
                        val matching = list.filter { 
                            it.studentId == sId || it.uid == currentUid || it.studentId == currentUid || sId.isBlank()
                        }
                        processSubmissionsList(matching, examId)
                    }
                }

                // Strategy D: Global submissions fallback
                launch {
                    repository.getAllExamSubmissions().collect { list ->
                        val matching = list.filter { 
                            it.examId == examId && (it.studentId == sId || it.uid == currentUid || it.studentId == currentUid)
                        }
                        processSubmissionsList(matching, examId)
                    }
                }
            }

            // 3. Safety timeout to prevent infinite loading spinner
            delay(2500)
            if (_submission.value == null) {
                // One final synchronous sweep
                val allSubs = repository.getAllExamSubmissions().firstOrNull() ?: emptyList()
                val found = allSubs.filter { it.examId == examId }
                    .maxByOrNull { it.submittedAt }
                
                if (found != null) {
                    _submission.value = found
                    _isLoading.value = false
                } else {
                    _isLoading.value = false
                    if (_submission.value == null) {
                        _errorMessage.value = "تعذر تحميل النتيجة أو لم يتم العثور على تسليم سابق"
                    }
                }
            } else {
                _isLoading.value = false
            }
        }
    }

    private fun processSubmissionsList(list: List<ExamSubmission>, examId: String) {
        val matches = list.filter { it.examId == examId }
        if (matches.isNotEmpty()) {
            val latest = matches.sortedByDescending { it.submittedAt }.firstOrNull()
            if (latest != null) {
                _submission.value = latest
                _isLoading.value = false
                _errorMessage.value = null
            }
        }
    }

    fun retry(examId: String) {
        loadResult(examId)
    }
}
