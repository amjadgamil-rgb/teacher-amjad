package com.example.presentation.exams

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.Exam
import com.example.domain.model.ExamSubmission
import com.example.domain.model.Question
import com.example.domain.model.QuestionType
import com.example.domain.repository.AppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class ExamResultsViewModel(private val repository: AppRepository) : ViewModel() {
    private val _submissions = MutableStateFlow<List<ExamSubmission>>(emptyList())
    val submissions: StateFlow<List<ExamSubmission>> = _submissions.asStateFlow()
    
    private val _exam = MutableStateFlow<Exam?>(null)
    val exam: StateFlow<Exam?> = _exam.asStateFlow()

    private val _questions = MutableStateFlow<List<Question>>(emptyList())
    val questions: StateFlow<List<Question>> = _questions.asStateFlow()

    private val _isSavingGrade = MutableStateFlow(false)
    val isSavingGrade: StateFlow<Boolean> = _isSavingGrade.asStateFlow()

    fun loadResults(examId: String) {
        viewModelScope.launch {
            repository.getExamById(examId).collect {
                _exam.value = it
            }
        }
        viewModelScope.launch {
            repository.getQuestionsForExam(examId).collect {
                _questions.value = it
            }
        }
        viewModelScope.launch {
            repository.getExamSubmissions(examId).collect {
                _submissions.value = it
            }
        }
    }

    fun gradeSubmission(
        submission: ExamSubmission,
        newScores: Map<String, Int>,
        feedback: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSavingGrade.value = true
            try {
                val questionsList = _questions.value
                val examObj = _exam.value
                val maxScore = examObj?.maxScore?.coerceAtLeast(1) ?: 100
                
                val totalScore = newScores.values.sum()
                val percentage = (totalScore.toDouble() / maxScore.toDouble()) * 100.0
                
                var correctCount = 0
                var wrongCount = 0
                var unansweredCount = 0
                
                questionsList.forEach { q ->
                    val ans = submission.answers[q.id]
                    val pts = newScores[q.id] ?: 0
                    if (ans.isNullOrBlank()) {
                        unansweredCount++
                    } else if (pts > 0) {
                        correctCount++
                    } else {
                        wrongCount++
                    }
                }

                val stillNeedsGrading = questionsList.any { q ->
                    (q.type == QuestionType.ESSAY || q.type == QuestionType.SHORT_ANSWER) &&
                    !submission.answers[q.id].isNullOrBlank() &&
                    !newScores.containsKey(q.id)
                }

                val updatedSubmission = submission.copy(
                    score = totalScore,
                    percentage = percentage,
                    questionScores = newScores,
                    correctCount = correctCount,
                    wrongCount = wrongCount,
                    unansweredCount = unansweredCount,
                    teacherNotes = feedback,
                    teacherFeedback = feedback,
                    needsGrading = stillNeedsGrading,
                    manualGradingRequired = stillNeedsGrading,
                    gradingStatus = if (stillNeedsGrading) "يحتاج تصحيح" else "مصحح بالكامل",
                    gradedAt = System.currentTimeMillis()
                )

                repository.saveExamSubmission(updatedSubmission)
                onComplete()
            } finally {
                _isSavingGrade.value = false
            }
        }
    }
}
