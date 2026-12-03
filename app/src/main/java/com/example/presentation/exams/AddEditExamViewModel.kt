package com.example.presentation.exams

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import com.example.domain.section.EducationalSection
import com.example.domain.section.EducationalSectionManager
import com.example.domain.util.ExamCodeGenerator
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.util.UUID

class AddEditExamViewModel(private val repository: AppRepository) : ViewModel() {
    private val _isEditing = MutableStateFlow(false)
    val isEditing: StateFlow<Boolean> = _isEditing.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    // Step 1: Info
    val examContext = MutableStateFlow(
        if (EducationalSectionManager.currentSection.value == EducationalSection.QURAN) {
            ExamContext.QURAN_CIRCLE
        } else {
            ExamContext.SCHOOL
        }
    )
    val title = MutableStateFlow("")
    val description = MutableStateFlow("")
    val subject = MutableStateFlow(
        if (EducationalSectionManager.currentSection.value == EducationalSection.QURAN) {
            "القرآن الكريم والتجويد"
        } else {
            ""
        }
    )
    val maxScore = MutableStateFlow("")
    val durationMinutes = MutableStateFlow("")
    val date = MutableStateFlow("")
    val startDate = MutableStateFlow("")
    val startTime = MutableStateFlow("")
    val endDate = MutableStateFlow("")
    val endTime = MutableStateFlow("")
    
    val allowReview = MutableStateFlow(true)
    val allowedAttempts = MutableStateFlow("1")
    val accessCode = MutableStateFlow("")
    val isAccessCodeEnabled = MutableStateFlow(true)

    private val _classes = MutableStateFlow<List<ClassRoom>>(emptyList())
    val classes: StateFlow<List<ClassRoom>> = _classes.asStateFlow()
    val selectedClassId = MutableStateFlow("")

    // Step 2: Questions
    private val _questions = MutableStateFlow<List<Question>>(emptyList())
    val questions: StateFlow<List<Question>> = _questions.asStateFlow()

    private var currentExamId: String? = null

    init {
        loadClasses()
    }

    private fun loadClasses() {
        viewModelScope.launch {
            val teacherId = FirebaseAuth.getInstance().currentUser?.uid ?: return@launch
            repository.getClassRooms().collect { allClasses ->
                _classes.value = allClasses.filter { it.teacherId == teacherId }
            }
        }
    }

    fun loadExam(id: String?) {
        if (id == null) {
            _isEditing.value = false
            currentExamId = UUID.randomUUID().toString()
            viewModelScope.launch {
                accessCode.value = ExamCodeGenerator.generateUniqueCode(repository)
                isAccessCodeEnabled.value = true
            }
            return
        }
        _isEditing.value = true
        currentExamId = id

        viewModelScope.launch {
            _isLoading.value = true
            try {
                val exam = repository.getExamById(id).firstOrNull()
                exam?.let {
                    title.value = it.title
                    examContext.value = it.effectiveExamContext
                    description.value = it.description
                    subject.value = it.subject
                    maxScore.value = (if (it.maxScore > 0) it.maxScore else it.totalScore).toString()
                    durationMinutes.value = it.durationMinutes.toString()
                    date.value = if (it.startDate.isNotBlank()) it.startDate else it.date
                    startDate.value = if (it.startDate.isNotBlank()) it.startDate else it.date
                    startTime.value = it.startTime
                    endDate.value = if (it.endDate.isNotBlank()) it.endDate else it.date
                    endTime.value = it.endTime
                    allowReview.value = it.allowReview
                    allowedAttempts.value = it.allowedAttempts.toString()
                    selectedClassId.value = it.classId
                    accessCode.value = it.accessCode.ifBlank { ExamCodeGenerator.generateRawCode() }
                    isAccessCodeEnabled.value = it.isAccessCodeEnabled
                }
            } catch (e: Exception) {
                _error.value = "فشل في تحميل الاختبار"
            } finally {
                _isLoading.value = false
            }
        }

        viewModelScope.launch {
            repository.getQuestionsForExam(id).collect { list ->
                _questions.value = list
            }
        }
    }

    fun addOrUpdateQuestion(question: Question) {
        val currentList = _questions.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == question.id }
        if (index != -1) {
            currentList[index] = question
        } else {
            currentList.add(question.copy(examId = currentExamId!!, order = currentList.size))
        }
        _questions.value = currentList
        
        // If maxScore is empty or matches previous question sum, auto-suggest the total points
        val totalPoints = currentList.sumOf { it.points }
        if (maxScore.value.isBlank() || maxScore.value == "0") {
            maxScore.value = totalPoints.toString()
        }
    }

    fun deleteQuestion(questionId: String) {
        _questions.value = _questions.value.filter { it.id != questionId }
    }

    fun moveQuestionUp(index: Int) {
        if (index > 0) {
            val list = _questions.value.toMutableList()
            val temp = list[index]
            list[index] = list[index - 1]
            list[index - 1] = temp
            
            // update order field
            list[index] = list[index].copy(order = index)
            list[index - 1] = list[index - 1].copy(order = index - 1)
            
            _questions.value = list
        }
    }

    fun moveQuestionDown(index: Int) {
        if (index < _questions.value.size - 1) {
            val list = _questions.value.toMutableList()
            val temp = list[index]
            list[index] = list[index + 1]
            list[index + 1] = temp
            
            // update order field
            list[index] = list[index].copy(order = index)
            list[index + 1] = list[index + 1].copy(order = index + 1)
            
            _questions.value = list
        }
    }

    fun regenerateAccessCode() {
        viewModelScope.launch {
            accessCode.value = ExamCodeGenerator.generateUniqueCode(repository, currentExamId ?: "")
        }
    }

    fun saveExam(isDraft: Boolean, onComplete: () -> Unit) {
        if (title.value.isBlank() || subject.value.isBlank() || selectedClassId.value.isBlank()) {
            _error.value = "يرجى تعبئة الحقول المطلوبة (العنوان، المادة، الفصل)"
            return
        }

        val teacherId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val selectedClass = _classes.value.find { it.id == selectedClassId.value }
        val grade = selectedClass?.grade ?: ""
        val classRoomName = selectedClass?.name ?: ""
        val studentCount = selectedClass?.studentCount ?: 0

        val sDate = if (startDate.value.isNotBlank()) startDate.value else date.value
        val eDate = if (endDate.value.isNotBlank()) endDate.value else sDate
        val calculatedMaxScore = maxScore.value.toIntOrNull() ?: _questions.value.sumOf { it.points }.coerceAtLeast(1)
        val finalCode = if (accessCode.value.isNotBlank()) accessCode.value else ExamCodeGenerator.generateRawCode()

        val ctxStr = if (examContext.value == ExamContext.QURAN_CIRCLE) "quran" else "school"
        val exam = Exam(
            id = currentExamId!!,
            title = title.value,
            description = description.value,
            subject = subject.value,
            grade = grade,
            classRoom = classRoomName,
            classId = selectedClassId.value,
            teacherId = teacherId,
            studentType = ctxStr,
            examContext = ctxStr,
            date = sDate,
            startDate = sDate,
            startTime = startTime.value.ifBlank { "08:00" },
            endDate = eDate,
            endTime = endTime.value.ifBlank { "09:00" },
            durationMinutes = durationMinutes.value.toIntOrNull() ?: 30,
            totalQuestions = _questions.value.size,
            maxScore = calculatedMaxScore,
            totalScore = calculatedMaxScore,
            status = if (isDraft) ExamStatus.DRAFT else ExamStatus.PUBLISHED,
            studentsCount = studentCount,
            allowReview = allowReview.value,
            allowedAttempts = allowedAttempts.value.toIntOrNull() ?: 1,
            accessCode = finalCode,
            isAccessCodeEnabled = isAccessCodeEnabled.value
        )

        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                if (_isEditing.value) {
                    val existing = repository.getExamById(exam.id).firstOrNull()
                    val finalExam = existing?.copy(
                        title = exam.title,
                        description = exam.description,
                        subject = exam.subject,
                        grade = exam.grade,
                        classRoom = exam.classRoom,
                        classId = exam.classId,
                        studentType = exam.studentType,
                        examContext = exam.examContext,
                        date = exam.date,
                        startDate = exam.startDate,
                        startTime = exam.startTime,
                        endDate = exam.endDate,
                        endTime = exam.endTime,
                        durationMinutes = exam.durationMinutes,
                        totalQuestions = exam.totalQuestions,
                        maxScore = exam.maxScore,
                        totalScore = exam.totalScore,
                        status = exam.status,
                        studentsCount = exam.studentsCount,
                        allowReview = exam.allowReview,
                        allowedAttempts = exam.allowedAttempts,
                        accessCode = exam.accessCode,
                        isAccessCodeEnabled = exam.isAccessCodeEnabled
                    ) ?: exam
                    
                    repository.updateExam(finalExam)
                    
                    // We must delete removed questions, update changed ones, and add new ones
                    // The simplest is to use our new updateQuestions for those in the list
                    // For deleted questions, we'd need to compare with existing. 
                    // Let's fetch existing questions
                    val existingQuestions = repository.getQuestionsForExam(exam.id).firstOrNull() ?: emptyList()
                    val currentIds = _questions.value.map { it.id }
                    
                    val toDelete = existingQuestions.filter { it.id !in currentIds }
                    toDelete.forEach { repository.deleteQuestion(it.id) }
                    
                    _questions.value.forEach { q ->
                        if (existingQuestions.any { it.id == q.id }) {
                            repository.updateQuestion(q)
                        } else {
                            repository.addQuestion(q)
                        }
                    }
                } else {
                    repository.addExam(exam)
                    _questions.value.forEach { repository.addQuestion(it) }
                }
                onComplete()
            } catch (e: Exception) {
                _error.value = e.message ?: "حدث خطأ أثناء الحفظ"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun importQuestionFromBank(item: QuestionBankItem) {
        val currentList = _questions.value.toMutableList()
        val newQuestion = Question(
            id = UUID.randomUUID().toString(),
            examId = currentExamId ?: UUID.randomUUID().toString().also { currentExamId = it },
            text = item.text,
            type = item.type,
            points = item.points,
            options = item.options,
            correctAnswer = item.correctAnswer,
            order = currentList.size
        )
        currentList.add(newQuestion)
        _questions.value = currentList

        val totalPoints = currentList.sumOf { it.points }
        if (maxScore.value.isBlank() || maxScore.value == "0") {
            maxScore.value = totalPoints.toString()
        }
    }

    fun syncMaxScoreWithQuestions() {
        val totalPoints = _questions.value.sumOf { it.points }
        maxScore.value = totalPoints.toString()
    }

    fun exportQuestionsToBank(onSuccess: (Int) -> Unit) {
        viewModelScope.launch {
            val teacherId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
            val selectedClass = _classes.value.find { it.id == selectedClassId.value }
            val currentGrade = selectedClass?.grade ?: ""
            val currentSubject = subject.value
            val items = _questions.value.map { q ->
                QuestionBankItem(
                    id = UUID.randomUUID().toString(),
                    teacherId = teacherId,
                    text = q.text,
                    type = q.type,
                    points = q.points,
                    options = q.options,
                    correctAnswer = q.correctAnswer,
                    subject = currentSubject,
                    grade = currentGrade,
                    difficulty = QuestionDifficulty.MEDIUM,
                    createdAt = System.currentTimeMillis()
                )
            }
            if (items.isNotEmpty()) {
                repository.addMultipleQuestionBankItems(items)
                onSuccess(items.size)
            }
        }
    }

    fun clearError() {
        _error.value = null
    }
}
