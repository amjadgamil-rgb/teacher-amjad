package com.example.presentation.exams.report

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.Exam
import com.example.domain.model.ExamSubmission
import com.example.domain.model.InstitutionSettings
import com.example.domain.model.Question
import com.example.domain.model.Student
import com.example.domain.repository.AppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.io.File

class TeacherExamResultReportViewModel(
    private val repository: AppRepository
) : ViewModel() {

    private val _exam = MutableStateFlow<Exam?>(null)
    val exam: StateFlow<Exam?> = _exam.asStateFlow()

    private val _submission = MutableStateFlow<ExamSubmission?>(null)
    val submission: StateFlow<ExamSubmission?> = _submission.asStateFlow()

    private val _student = MutableStateFlow<Student?>(null)
    val student: StateFlow<Student?> = _student.asStateFlow()

    private val _questions = MutableStateFlow<List<Question>>(emptyList())
    val questions: StateFlow<List<Question>> = _questions.asStateFlow()

    private val _settings = MutableStateFlow(InstitutionSettings())
    val settings: StateFlow<InstitutionSettings> = _settings.asStateFlow()

    private val _teacherNotes = MutableStateFlow("")
    val teacherNotes: StateFlow<String> = _teacherNotes.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _generatedPdfFile = MutableStateFlow<File?>(null)
    val generatedPdfFile: StateFlow<File?> = _generatedPdfFile.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    fun loadData(examId: String, submissionId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                // 1. Load Institution Settings
                launch {
                    repository.getInstitutionSettings().collect {
                        _settings.value = it
                    }
                }

                // 2. Load Exam
                launch {
                    repository.getExamById(examId).collect {
                        _exam.value = it
                    }
                }

                // 3. Load Questions
                launch {
                    repository.getQuestionsForExam(examId).collect { qList ->
                        _questions.value = qList.sortedWith(compareBy({ if (it.order > 0) it.order else Int.MAX_VALUE }, { it.id }))
                    }
                }

                // 4. Load Submission
                launch {
                    repository.getExamSubmissions(examId).collect { subList ->
                        val sub = subList.find { it.id == submissionId }
                        if (sub != null) {
                            _submission.value = sub
                            if (_teacherNotes.value.isBlank() && sub.teacherFeedback.isNotBlank()) {
                                _teacherNotes.value = sub.teacherFeedback
                            }

                            // Load corresponding Student profile if studentId is present
                            if (sub.studentId.isNotBlank()) {
                                val st = repository.getStudentById(sub.studentId).firstOrNull()
                                _student.value = st
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                _errorMessage.value = "حدث خطأ أثناء تحميل بيانات نتيجة الطالب: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateTeacherNotes(notes: String) {
        _teacherNotes.value = notes
    }

    fun generateAndSavePdf(context: Context, onSaved: (File) -> Unit = {}) {
        val ex = _exam.value
        val sub = _submission.value
        if (ex == null || sub == null) {
            _errorMessage.value = "تعذر إنشاء التقرير: بيانات الاختبار أو النتيجة غير مكتملة."
            return
        }

        viewModelScope.launch {
            _isGenerating.value = true
            _errorMessage.value = null
            try {
                val file = StudentExamReportExportHelper.generatePdf(
                    context = context,
                    exam = ex,
                    submission = sub,
                    student = _student.value,
                    questions = _questions.value,
                    settings = _settings.value,
                    teacherNote = _teacherNotes.value
                )
                _generatedPdfFile.value = file

                // Copy to public downloads
                StudentExamReportExportHelper.saveToDownloadsAndOpen(context, file)
                _successMessage.value = "تم إنشاء وحفظ تقرير PDF بنجاح."
                onSaved(file)
            } catch (e: Exception) {
                _errorMessage.value = "فشل إنشاء ملف PDF: ${e.localizedMessage}"
            } finally {
                _isGenerating.value = false
            }
        }
    }

    fun sharePdf(context: Context) {
        val ex = _exam.value
        val sub = _submission.value
        if (ex == null || sub == null) {
            _errorMessage.value = "تعذر مشاركة التقرير: بيانات الاختبار أو النتيجة غير مكتملة."
            return
        }

        viewModelScope.launch {
            _isGenerating.value = true
            try {
                val file = _generatedPdfFile.value ?: StudentExamReportExportHelper.generatePdf(
                    context = context,
                    exam = ex,
                    submission = sub,
                    student = _student.value,
                    questions = _questions.value,
                    settings = _settings.value,
                    teacherNote = _teacherNotes.value
                )
                _generatedPdfFile.value = file

                StudentExamReportExportHelper.sharePdf(
                    context = context,
                    pdfFile = file,
                    studentName = sub.studentName.ifBlank { _student.value?.name ?: "الطالب" },
                    examTitle = ex.title
                )
            } catch (e: Exception) {
                _errorMessage.value = "فشل في مشاركة ملف PDF: ${e.localizedMessage}"
            } finally {
                _isGenerating.value = false
            }
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}
