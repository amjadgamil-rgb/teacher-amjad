package com.example.presentation.exams.importexam

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import com.example.domain.section.EducationalSection
import com.example.domain.section.EducationalSectionManager
import com.example.domain.util.ExamCodeGenerator
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

sealed interface ImportUiState {
    object Idle : ImportUiState
    data class Processing(val stageText: String) : ImportUiState
    data class Preview(val draft: ParsedExamDraft) : ImportUiState
    data class Success(val createdExamId: String, val message: String) : ImportUiState
    data class Error(val errorMessage: String) : ImportUiState
}

class ExamImportViewModel(
    application: Application,
    private val repository: AppRepository
) : AndroidViewModel(application) {

    private val parser = ExamImportParser(application.applicationContext)

    private val _uiState = MutableStateFlow<ImportUiState>(ImportUiState.Idle)
    val uiState: StateFlow<ImportUiState> = _uiState.asStateFlow()

    // Configuration
    val selectedContext = MutableStateFlow(
        if (EducationalSectionManager.currentSection.value == EducationalSection.QURAN) {
            ExamContext.QURAN_CIRCLE
        } else {
            ExamContext.SCHOOL
        }
    )

    // Meta details editable on preview
    val examTitle = MutableStateFlow("")
    val examDescription = MutableStateFlow("")
    val examSubject = MutableStateFlow("")
    val examGrade = MutableStateFlow("")
    val examDurationMinutes = MutableStateFlow("30")
    val examMaxScore = MutableStateFlow("0")

    // Classes for linking
    private val _classes = MutableStateFlow<List<ClassRoom>>(emptyList())
    val classes: StateFlow<List<ClassRoom>> = _classes.asStateFlow()
    val selectedClassId = MutableStateFlow("")

    // Questions list being previewed & edited
    private val _previewQuestions = MutableStateFlow<List<ParsedQuestionDraft>>(emptyList())
    val previewQuestions: StateFlow<List<ParsedQuestionDraft>> = _previewQuestions.asStateFlow()

    // Question currently opened for editing dialog
    val editingQuestion = MutableStateFlow<ParsedQuestionDraft?>(null)

    // Duplicate detection modal state
    val showDuplicateDialog = MutableStateFlow(false)
    val duplicateExistingExam = MutableStateFlow<Exam?>(null)

    // Saving loading state
    val isSaving = MutableStateFlow(false)

    init {
        loadClasses()
    }

    private fun loadClasses() {
        viewModelScope.launch {
            val teacherId = FirebaseAuth.getInstance().currentUser?.uid ?: return@launch
            repository.getClassRooms().collect { allClasses ->
                val filtered = allClasses.filter { it.teacherId == teacherId }
                _classes.value = filtered
                if (selectedClassId.value.isBlank() && filtered.isNotEmpty()) {
                    selectedClassId.value = filtered.first().id
                }
            }
        }
    }

    fun setExamContext(context: ExamContext) {
        selectedContext.value = context
    }

    fun onFilePicked(uri: Uri, fileName: String) {
        viewModelScope.launch {
            _uiState.value = ImportUiState.Processing("جاري قراءة وتحليل ملف: $fileName...")

            val result = parser.parseFile(uri, fileName) { progressText ->
                _uiState.value = ImportUiState.Processing(progressText)
            }

            result.fold(
                onSuccess = { draft ->
                    examTitle.value = draft.title.ifBlank { fileName.substringBeforeLast(".") }
                    examDescription.value = draft.description
                    examSubject.value = if (draft.subject.isNotBlank()) draft.subject else {
                        if (selectedContext.value == ExamContext.QURAN_CIRCLE) "القرآن الكريم والتجويد" else ""
                    }
                    examGrade.value = draft.grade
                    examDurationMinutes.value = draft.durationMinutes.toString()
                    val totalScore = draft.questions.sumOf { it.points }.coerceAtLeast(1)
                    examMaxScore.value = (if (draft.maxScore > 0) draft.maxScore else totalScore).toString()

                    _previewQuestions.value = draft.questions.map { it.computeValidation() }
                    _uiState.value = ImportUiState.Preview(draft)
                },
                onFailure = { error ->
                    _uiState.value = ImportUiState.Error(error.localizedMessage ?: "حدث خطأ غير متوقع أثناء قراءة الملف")
                }
            )
        }
    }

    fun startEditingQuestion(question: ParsedQuestionDraft) {
        editingQuestion.value = question
    }

    fun dismissEditingQuestion() {
        editingQuestion.value = null
    }

    fun saveEditedQuestion(updated: ParsedQuestionDraft) {
        val validated = updated.computeValidation()
        _previewQuestions.update { list ->
            list.map { if (it.id == validated.id) validated else it }
        }
        recalculateMaxScore()
        editingQuestion.value = null
    }

    fun removeQuestion(questionId: String) {
        _previewQuestions.update { list ->
            list.filterNot { it.id == questionId }
        }
        recalculateMaxScore()
    }

    fun addOptionToEditing(newOption: String) {
        val current = editingQuestion.value ?: return
        if (newOption.isBlank()) return
        val newOptions = current.options + newOption.trim()
        editingQuestion.value = current.copy(options = newOptions)
    }

    fun removeOptionFromEditing(index: Int) {
        val current = editingQuestion.value ?: return
        if (index in current.options.indices) {
            val newOptions = current.options.toMutableList().apply { removeAt(index) }
            val newAnswer = if (current.correctAnswer == current.options[index]) "" else current.correctAnswer
            editingQuestion.value = current.copy(options = newOptions, correctAnswer = newAnswer)
        }
    }

    private fun recalculateMaxScore() {
        val sum = _previewQuestions.value.sumOf { it.points }
        examMaxScore.value = sum.coerceAtLeast(1).toString()
    }

    fun checkDuplicateAndSave() {
        val currentTitle = examTitle.value.trim()
        if (currentTitle.isBlank()) {
            _uiState.value = ImportUiState.Error("يرجى إدخال اسم الاختبار قبل الحفظ.")
            return
        }

        val questions = _previewQuestions.value
        if (questions.isEmpty()) {
            _uiState.value = ImportUiState.Error("لا يمكن استيراد اختبار بدون أسئلة.")
            return
        }

        // Check if critical errors exist
        val hasCriticalErrors = questions.any { it.text.trim().isBlank() || (it.type == QuestionType.MULTIPLE_CHOICE && it.options.size < 2) }
        if (hasCriticalErrors) {
            _uiState.value = ImportUiState.Error("يوجد أسئلة بها أخطاء حرجة (نص مفقود أو خيارات غير كافية). يرجى تعديلها قبل الحفظ.")
            return
        }

        viewModelScope.launch {
            val teacherId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
            val existingList = repository.getExams().firstOrNull() ?: emptyList()
            val duplicate = existingList.find {
                it.title.trim().equals(currentTitle, ignoreCase = true) &&
                        (teacherId.isBlank() || it.teacherId == teacherId)
            }

            if (duplicate != null) {
                duplicateExistingExam.value = duplicate
                showDuplicateDialog.value = true
            } else {
                executeSaveExam(isForceNew = true)
            }
        }
    }

    fun executeSaveExam(isForceNew: Boolean) {
        showDuplicateDialog.value = false
        val teacherId = FirebaseAuth.getInstance().currentUser?.uid ?: return

        viewModelScope.launch {
            isSaving.value = true
            try {
                val selectedClass = _classes.value.find { it.id == selectedClassId.value }
                val grade = if (examGrade.value.isNotBlank()) examGrade.value else (selectedClass?.grade ?: "")
                val classRoomName = selectedClass?.name ?: ""
                val studentCount = selectedClass?.studentCount ?: 0

                val newExamId = UUID.randomUUID().toString()
                val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date())
                val ctxStr = if (selectedContext.value == ExamContext.QURAN_CIRCLE) "quran" else "school"
                val accessCode = ExamCodeGenerator.generateUniqueCode(repository)
                val totalPoints = _previewQuestions.value.sumOf { it.points }.coerceAtLeast(1)

                val domainQuestions = _previewQuestions.value.mapIndexed { index, draft ->
                    draft.toDomainQuestion(examId = newExamId, orderIndex = index)
                }

                val newExam = Exam(
                    id = newExamId,
                    title = examTitle.value.trim(),
                    description = examDescription.value.trim(),
                    subject = examSubject.value.trim().ifBlank { if (selectedContext.value == ExamContext.QURAN_CIRCLE) "القرآن الكريم والتجويد" else "عام" },
                    grade = grade,
                    classRoom = classRoomName,
                    classId = selectedClassId.value,
                    teacherId = teacherId,
                    studentType = ctxStr,
                    examContext = ctxStr,
                    date = todayStr,
                    startDate = todayStr,
                    startTime = "08:00",
                    endDate = todayStr,
                    endTime = "23:59",
                    durationMinutes = examDurationMinutes.value.toIntOrNull() ?: 30,
                    totalQuestions = domainQuestions.size,
                    maxScore = totalPoints,
                    totalScore = totalPoints,
                    status = ExamStatus.PUBLISHED,
                    studentsCount = studentCount,
                    allowReview = true,
                    allowedAttempts = 1,
                    accessCode = accessCode,
                    isAccessCodeEnabled = true
                )

                // 1. Save new Exam in repository (Firestore + local Room)
                repository.addExam(newExam)

                // 2. Save all imported questions for this exam
                domainQuestions.forEach { q ->
                    repository.addQuestion(q)
                }

                // 3. Add to Question Bank automatically with no duplicates
                val qBankItems = domainQuestions.map { q ->
                    QuestionBankItem(
                        id = UUID.randomUUID().toString(),
                        teacherId = teacherId,
                        text = q.text,
                        type = q.type,
                        points = q.points,
                        options = q.options,
                        correctAnswer = q.correctAnswer,
                        subject = newExam.subject,
                        grade = newExam.grade,
                        topic = newExam.title,
                        difficulty = QuestionDifficulty.MEDIUM,
                        createdAt = System.currentTimeMillis()
                    )
                }
                repository.addMultipleQuestionBankItems(qBankItems)

                _uiState.value = ImportUiState.Success(
                    createdExamId = newExamId,
                    message = "تم استيراد وحفظ الاختبار «${newExam.title}» بنجاح (${domainQuestions.size} سؤالاً)!"
                )
            } catch (e: Exception) {
                _uiState.value = ImportUiState.Error("فشل في حفظ الاختبار المستورد: ${e.localizedMessage ?: e.message}")
            } finally {
                isSaving.value = false
            }
        }
    }

    fun resetToIdle() {
        _uiState.value = ImportUiState.Idle
        _previewQuestions.value = emptyList()
        editingQuestion.value = null
        showDuplicateDialog.value = false
    }
}
