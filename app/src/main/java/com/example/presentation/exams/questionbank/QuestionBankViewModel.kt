package com.example.presentation.exams.questionbank

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.Question
import com.example.domain.model.QuestionBankItem
import com.example.domain.model.QuestionDifficulty
import com.example.domain.model.QuestionType
import com.example.domain.repository.AppRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class QuestionBankViewModel(private val repository: AppRepository) : ViewModel() {

    private val auth = FirebaseAuth.getInstance()

    private val _rawQuestions = MutableStateFlow<List<QuestionBankItem>>(emptyList())
    val rawQuestions: StateFlow<List<QuestionBankItem>> = _rawQuestions.asStateFlow()

    val searchQuery = MutableStateFlow("")
    val selectedSubject = MutableStateFlow("الكل")
    val selectedType = MutableStateFlow<QuestionType?>(null)
    val selectedDifficulty = MutableStateFlow<QuestionDifficulty?>(null)

    val subjects: StateFlow<List<String>> = _rawQuestions.combine(selectedSubject) { list, _ ->
        val subs = list.map { it.subject }.filter { it.isNotBlank() }.distinct()
        listOf("الكل") + subs
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("الكل"))

    val filteredQuestions: StateFlow<List<QuestionBankItem>> = combine(
        _rawQuestions,
        searchQuery,
        selectedSubject,
        selectedType,
        selectedDifficulty
    ) { questions, query, subject, type, difficulty ->
        questions.filter { item ->
            val matchesQuery = query.isBlank() || 
                item.text.contains(query, ignoreCase = true) ||
                item.subject.contains(query, ignoreCase = true) ||
                item.topic.contains(query, ignoreCase = true)
            val matchesSubject = subject == "الكل" || item.subject.equals(subject, ignoreCase = true)
            val matchesType = type == null || item.type == type
            val matchesDiff = difficulty == null || item.difficulty == difficulty

            matchesQuery && matchesSubject && matchesType && matchesDiff
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    init {
        loadQuestionBank()
    }

    fun loadQuestionBank() {
        viewModelScope.launch {
            _isLoading.value = true
            repository.getQuestionBank().collect { list ->
                _rawQuestions.value = list
                _isLoading.value = false
            }
        }
    }

    fun addOrUpdateQuestion(item: QuestionBankItem, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val teacherId = auth.currentUser?.uid ?: ""
            val itemWithTeacher = if (item.teacherId.isBlank()) item.copy(teacherId = teacherId) else item
            if (item.id.isBlank()) {
                repository.addQuestionBankItem(itemWithTeacher)
            } else {
                repository.updateQuestionBankItem(itemWithTeacher)
            }
            _message.value = "تم حفظ السؤال في بنك الأسئلة"
            onComplete()
        }
    }

    fun deleteQuestion(id: String) {
        viewModelScope.launch {
            repository.deleteQuestionBankItem(id)
            _message.value = "تم حذف السؤال من بنك الأسئلة"
        }
    }

    fun saveExamQuestionsToBank(questions: List<Question>, subject: String, grade: String) {
        viewModelScope.launch {
            val teacherId = auth.currentUser?.uid ?: ""
            val items = questions.map { q ->
                QuestionBankItem(
                    teacherId = teacherId,
                    text = q.text,
                    type = q.type,
                    points = q.points,
                    options = q.options,
                    correctAnswer = q.correctAnswer,
                    subject = subject,
                    grade = grade,
                    difficulty = QuestionDifficulty.MEDIUM
                )
            }
            repository.addMultipleQuestionBankItems(items)
            _message.value = "تم تصدير ${items.size} أسئلة إلى بنك الأسئلة بنجاح"
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
