package com.example.presentation.student.exams

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.util.UUID

class TakeExamViewModel(private val repository: AppRepository) : ViewModel() {

    private val auth = FirebaseAuth.getInstance()

    val studentId = MutableStateFlow("")
    val studentName = MutableStateFlow("")

    private val _exam = MutableStateFlow<Exam?>(null)
    val exam: StateFlow<Exam?> = _exam.asStateFlow()

    // Questions displayed to student with correctAnswer stripped out to prevent inspecting UI state
    private val _questions = MutableStateFlow<List<Question>>(emptyList())
    val questions: StateFlow<List<Question>> = _questions.asStateFlow()

    // Real questions kept securely in ViewModel memory for auto-grading
    private var realQuestions: List<Question> = emptyList()

    private val _currentQuestionIndex = MutableStateFlow(0)
    val currentQuestionIndex: StateFlow<Int> = _currentQuestionIndex.asStateFlow()

    private val _answers = MutableStateFlow<Map<String, String>>(emptyMap())
    val answers: StateFlow<Map<String, String>> = _answers.asStateFlow()

    private val _remainingTimeSeconds = MutableStateFlow(0)
    val remainingTimeSeconds: StateFlow<Int> = _remainingTimeSeconds.asStateFlow()
    
    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _isAutoSaving = MutableStateFlow(false)
    val isAutoSaving: StateFlow<Boolean> = _isAutoSaving.asStateFlow()

    private val _tabSwitchCount = MutableStateFlow(0)
    val tabSwitchCount: StateFlow<Int> = _tabSwitchCount.asStateFlow()

    private var timerJob: Job? = null
    
    private var currentAttemptId = UUID.randomUUID().toString()
    private var startedAt = System.currentTimeMillis()
    private var enteredAccessCode: String = ""

    fun setEnteredAccessCode(code: String) {
        enteredAccessCode = code
    }

    init {
        val uid = auth.currentUser?.uid ?: ""
        val profile = com.example.domain.auth.UserRoleManager.currentUserProfile.value
        val fallbackName = profile?.name?.ifBlank { null }
            ?: auth.currentUser?.displayName?.removePrefix("STUDENT:")?.removePrefix("TEACHER:")?.ifBlank { null }
            ?: "الطالب"

        studentId.value = com.example.domain.auth.UserRoleManager.activeStudentId.value.ifBlank { profile?.id?.ifBlank { uid } ?: uid }
        studentName.value = fallbackName

        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(
                repository.getStudents(),
                com.example.domain.auth.UserRoleManager.activeStudentId
            ) { all, activeId ->
                com.example.domain.auth.UserRoleManager.resolveActiveStudent(all, activeId)
            }.collect { student ->
                student?.let {
                    studentId.value = it.id.ifBlank { uid }
                    studentName.value = it.name.ifBlank { fallbackName }
                }
            }
        }
    }

    fun loadExam(examId: String) {
        viewModelScope.launch {
            repository.getExamById(examId).collect { examObj ->
                _exam.value = examObj
                if (examObj != null && timerJob == null) {
                    initOrResumeAttempt(examObj)
                }
            }
        }
        viewModelScope.launch {
            repository.getQuestionsForExam(examId).collect { list ->
                realQuestions = list
                // Strip correct answer so it's impossible to inspect from UI state
                _questions.value = list.map { it.copy(correctAnswer = "") }
            }
        }
    }

    private fun initOrResumeAttempt(examObj: Exam) {
        viewModelScope.launch {
            val sId = studentId.value
            val durationMin = if (examObj.durationMinutes > 0) examObj.durationMinutes else 30
            val totalDurationSec = durationMin * 60

            if (sId.isNotBlank()) {
                val pastSubmissions = repository.getStudentExamSubmissions(sId).firstOrNull() ?: emptyList()
                val inProgress = pastSubmissions.find { it.examId == examObj.id && it.status == ExamSubmissionStatus.IN_PROGRESS }
                
                // Only resume if the attempt started within the duration window
                if (inProgress != null && inProgress.startedAt > 0 && (System.currentTimeMillis() - inProgress.startedAt) < (totalDurationSec * 1000L)) {
                    currentAttemptId = inProgress.id
                    startedAt = inProgress.startedAt
                    _answers.value = inProgress.answers
                    _tabSwitchCount.value = inProgress.tabSwitches
                } else {
                    currentAttemptId = UUID.randomUUID().toString()
                    startedAt = System.currentTimeMillis()
                }
            } else {
                currentAttemptId = UUID.randomUUID().toString()
                startedAt = System.currentTimeMillis()
            }

            val elapsedSec = ((System.currentTimeMillis() - startedAt) / 1000).toInt()
            val remainingSec = (totalDurationSec - elapsedSec).coerceAtLeast(1)

            _remainingTimeSeconds.value = remainingSec
            startTimer(totalDurationSec)
        }
    }

    private fun startTimer(totalDurationSec: Int) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                // Continuously calculate remaining time anchored to startedAt to prevent local clock spoofing
                val elapsedSec = ((System.currentTimeMillis() - startedAt) / 1000).toInt()
                val remaining = (totalDurationSec - elapsedSec).coerceAtLeast(0)
                _remainingTimeSeconds.value = remaining

                if (remaining <= 0) {
                    submitExam(onComplete = {})
                    break
                }
            }
        }
    }

    fun recordAppSwitch() {
        if (_isSubmitting.value) return
        _tabSwitchCount.value += 1
        syncProgress()
    }

    fun setAnswer(questionId: String, answer: String) {
        val currentAnswers = _answers.value.toMutableMap()
        currentAnswers[questionId] = answer
        _answers.value = currentAnswers
        
        syncProgress()
    }
    
    private fun syncProgress() {
        viewModelScope.launch {
            val examValue = _exam.value ?: return@launch
            val sId = studentId.value
            if (sId.isBlank()) return@launch
            if (_isSubmitting.value) return@launch
            
            try {
                _isAutoSaving.value = true
                val currentUid = auth.currentUser?.uid ?: sId
                val submission = ExamSubmission(
                    id = currentAttemptId,
                    examId = examValue.id,
                    examTitle = examValue.title,
                    studentId = sId,
                    uid = currentUid,
                    teacherId = examValue.teacherId,
                    studentName = studentName.value,
                    status = ExamSubmissionStatus.IN_PROGRESS,
                    answers = _answers.value,
                    tabSwitches = _tabSwitchCount.value,
                    startedAt = startedAt
                )
                repository.saveExamSubmission(submission)
            } catch (e: Exception) {
                // Ignore background sync errors
            } finally {
                delay(400)
                _isAutoSaving.value = false
            }
        }
    }

    fun nextQuestion() {
        if (_currentQuestionIndex.value < _questions.value.size - 1) {
            _currentQuestionIndex.value += 1
        }
    }

    fun previousQuestion() {
        if (_currentQuestionIndex.value > 0) {
            _currentQuestionIndex.value -= 1
        }
    }

    fun jumpToQuestion(index: Int) {
        if (index in _questions.value.indices) {
            _currentQuestionIndex.value = index
        }
    }

    fun submitExam(onComplete: () -> Unit) {
        if (_isSubmitting.value) return
        _isSubmitting.value = true
        timerJob?.cancel()
        
        viewModelScope.launch {
            val examValue = _exam.value ?: return@launch
            val questionsList = if (realQuestions.isNotEmpty()) realQuestions else repository.getQuestionsForExam(examValue.id).firstOrNull() ?: emptyList()
            val answersMap = _answers.value
            val sId = studentId.value
            
            var score = 0
            var correctCount = 0
            var wrongCount = 0
            var unansweredCount = 0
            
            val questionScores = mutableMapOf<String, Int>()
            var requiresTeacherGrading = false

            questionsList.forEach { q ->
                val ans = answersMap[q.id]
                if (ans.isNullOrBlank()) {
                    unansweredCount++
                    questionScores[q.id] = 0
                } else {
                    when (q.type) {
                        QuestionType.MULTIPLE_CHOICE -> {
                            val isCorrect = ans.trim().equals(q.correctAnswer.trim(), ignoreCase = true)
                            if (isCorrect) {
                                score += q.points
                                correctCount++
                                questionScores[q.id] = q.points
                            } else {
                                wrongCount++
                                questionScores[q.id] = 0
                            }
                        }
                        QuestionType.TRUE_FALSE -> {
                            val normAns = when (ans.trim().lowercase()) {
                                "صح", "نعم", "true", "t" -> "صح"
                                "خطأ", "لا", "false", "f" -> "خطأ"
                                else -> ans.trim()
                            }
                            val normCorrect = when (q.correctAnswer.trim().lowercase()) {
                                "صح", "نعم", "true", "t" -> "صح"
                                "خطأ", "لا", "false", "f" -> "خطأ"
                                else -> q.correctAnswer.trim()
                            }
                            val isCorrect = normAns.equals(normCorrect, ignoreCase = true)
                            if (isCorrect) {
                                score += q.points
                                correctCount++
                                questionScores[q.id] = q.points
                            } else {
                                wrongCount++
                                questionScores[q.id] = 0
                            }
                        }
                        QuestionType.SHORT_ANSWER -> {
                            // If exact match with model answer, auto-grade; otherwise mark for teacher review
                            val isExactMatch = ans.trim().equals(q.correctAnswer.trim(), ignoreCase = true)
                            if (isExactMatch && q.correctAnswer.isNotBlank()) {
                                score += q.points
                                correctCount++
                                questionScores[q.id] = q.points
                            } else {
                                requiresTeacherGrading = true
                                questionScores[q.id] = 0
                            }
                        }
                        QuestionType.ESSAY -> {
                            requiresTeacherGrading = true
                            questionScores[q.id] = 0
                        }
                    }
                }
            }
            
            val maxScore = examValue.maxScore.coerceAtLeast(1)
            val percentage = (score.toDouble() / maxScore.toDouble()) * 100.0
            
            val pastSubmissions = if (sId.isNotBlank()) repository.getStudentExamSubmissions(sId).firstOrNull() ?: emptyList() else emptyList()
            val prevAttempts = pastSubmissions.filter { it.examId == examValue.id && it.status == ExamSubmissionStatus.COMPLETED }.size
            val attempts = prevAttempts + 1
            
            try {
                val currentUid = auth.currentUser?.uid ?: sId
                val submission = ExamSubmission(
                    id = currentAttemptId,
                    examId = examValue.id,
                    examTitle = examValue.title,
                    studentId = sId,
                    uid = currentUid,
                    teacherId = examValue.teacherId,
                    studentName = studentName.value,
                    score = score,
                    percentage = percentage,
                    status = ExamSubmissionStatus.COMPLETED,
                    answers = answersMap,
                    questionScores = questionScores,
                    correctCount = correctCount,
                    wrongCount = wrongCount,
                    unansweredCount = unansweredCount,
                    attempts = attempts,
                    needsGrading = requiresTeacherGrading,
                    manualGradingRequired = requiresTeacherGrading,
                    gradingStatus = if (requiresTeacherGrading) "يحتاج تصحيح" else "مصحح بالكامل",
                    teacherNotes = "",
                    teacherFeedback = "",
                    tabSwitches = _tabSwitchCount.value,
                    startedAt = startedAt,
                    submittedAt = System.currentTimeMillis(),
                    examCode = if (enteredAccessCode.isNotBlank()) enteredAccessCode else examValue.accessCode
                )
                
                repository.saveExamSubmission(submission)
            } catch (e: Exception) {
                // Log or handle error if needed
            } finally {
                _isSubmitting.value = false
                onComplete()
            }
        }
    }
}
