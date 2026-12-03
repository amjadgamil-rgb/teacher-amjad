package com.example.presentation.student.exams

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.Exam
import com.example.domain.model.ExamStatus
import com.example.domain.model.ExamSubmissionStatus
import com.example.domain.repository.AppRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

class StudentExamsViewModel(private val repository: AppRepository) : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    
    val studentId = MutableStateFlow<String?>(null)
    val studentClassId = MutableStateFlow<String>("")

    val isCheckingCode = MutableStateFlow(false)
    val codeError = MutableStateFlow<String?>(null)
    val previewExam = MutableStateFlow<Exam?>(null)
    val previewTeacherName = MutableStateFlow("الأستاذ أمجد")
    val previewRemainingAttempts = MutableStateFlow(1)
    val enteredCode = MutableStateFlow("")

    private val isQuranStudent = MutableStateFlow(true)

    init {
        viewModelScope.launch {
            combine(
                repository.getStudents(),
                com.example.domain.auth.UserRoleManager.activeStudentId
            ) { all, activeId ->
                com.example.domain.auth.UserRoleManager.resolveActiveStudent(all, activeId)
            }.collect { student ->
                student?.let {
                    studentId.value = it.id
                    studentClassId.value = it.classId
                    isQuranStudent.value = it.isQuranStudent
                }
            }
        }
    }

    val selectedTab = MutableStateFlow(0)

    val exams: StateFlow<List<Exam>> = combine(
        repository.getExams(),
        selectedTab,
        studentClassId,
        isQuranStudent
    ) { exams, tab, classId, isQuran ->
        val visibleExams = exams.filter { exam ->
            exam.status != ExamStatus.DRAFT &&
                (exam.classId.isBlank() || exam.classId == classId ||
                    (isQuran && exam.classId.contains("quran", ignoreCase = true)) ||
                    (!isQuran && exam.classId.contains("school", ignoreCase = true)))
        }
        when (tab) {
            1 -> visibleExams.filter { it.status == ExamStatus.UPCOMING }
            2 -> visibleExams.filter { it.status == ExamStatus.PUBLISHED }
            3 -> visibleExams.filter { it.status == ExamStatus.COMPLETED }
            else -> visibleExams
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun clearPreview() {
        previewExam.value = null
        codeError.value = null
        enteredCode.value = ""
        isCheckingCode.value = false
    }

    fun clearError() {
        codeError.value = null
    }

    fun validateAndLoadExamByCode(code: String) {
        val cleanCode = code.trim()
        if (cleanCode.length != 6 || !cleanCode.all { it.isDigit() }) {
            codeError.value = "يرجى إدخال رمز صحيح مكون من 6 أرقام"
            return
        }

        viewModelScope.launch {
            isCheckingCode.value = true
            codeError.value = null

            try {
                // 1. Fetch exam by access code
                val exam = repository.getExamByAccessCode(cleanCode)
                if (exam == null || !exam.isAccessCodeEnabled) {
                    codeError.value = "رمز الاختبار غير صحيح أو معطل"
                    return@launch
                }

                // 2. Check if published and active
                if (exam.status == ExamStatus.DRAFT || exam.status == ExamStatus.CLOSED) {
                    codeError.value = "هذا الاختبار غير متاح حاليًا"
                    return@launch
                }

                // 3. Check start time
                if (!isExamStarted(exam.startDate.ifBlank { exam.date }, exam.startTime)) {
                    val startDisplay = if (exam.startDate.isNotBlank()) "${exam.startDate} ${exam.startTime}" else exam.date
                    codeError.value = "يبدأ الاختبار في: $startDisplay"
                    return@launch
                }

                // 4. Check expiration time
                if (isExamExpired(exam.endDate.ifBlank { exam.date }, exam.endTime)) {
                    codeError.value = "انتهى وقت هذا الاختبار"
                    return@launch
                }

                // 5. Check student class eligibility if class is set
                val currentClassId = studentClassId.value
                if (exam.classId.isNotBlank() && currentClassId.isNotBlank() && exam.classId != currentClassId) {
                    codeError.value = "هذا الاختبار مخصص لصف آخر"
                    return@launch
                }

                // 6. Check student attempts
                val sId = studentId.value ?: auth.currentUser?.uid ?: ""
                val submissions = if (sId.isNotBlank()) {
                    repository.getStudentExamSubmissions(sId).firstOrNull() ?: emptyList()
                } else {
                    emptyList()
                }
                val attemptsDone = submissions.filter {
                    it.examId == exam.id && it.status == ExamSubmissionStatus.COMPLETED
                }.size

                val maxAllowed = if (exam.allowedAttempts > 0) exam.allowedAttempts else 1
                if (attemptsDone >= maxAllowed) {
                    codeError.value = "لقد استنفدت جميع المحاولات المسموحة لهذا الاختبار ($maxAllowed)"
                    return@launch
                }

                // Fetch teacher name from classRoom if possible
                val allClasses = repository.getClassRooms().firstOrNull() ?: emptyList()
                val targetClass = allClasses.find { it.id == exam.classId }
                previewTeacherName.value = targetClass?.teacherName?.ifBlank { "الأستاذ أمجد" } ?: "الأستاذ أمجد"
                previewRemainingAttempts.value = (maxAllowed - attemptsDone).coerceAtLeast(1)
                enteredCode.value = cleanCode
                previewExam.value = exam
                codeError.value = null

            } catch (e: Exception) {
                codeError.value = "حدث خطأ أثناء التحقق من الرمز: ${e.localizedMessage ?: "يرجى المحاولة مجددًا"}"
            } finally {
                isCheckingCode.value = false
            }
        }
    }

    private fun isExamStarted(startDate: String, startTime: String): Boolean {
        if (startDate.isBlank()) return true
        return try {
            val dateStr = startDate.trim()
            val timeStr = startTime.ifBlank { "00:00" }.trim()
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH)
            val parsed = sdf.parse("$dateStr $timeStr")
            if (parsed != null) System.currentTimeMillis() >= parsed.time else true
        } catch (e: Exception) {
            true
        }
    }

    private fun isExamExpired(endDate: String, endTime: String): Boolean {
        if (endDate.isBlank()) return false
        return try {
            val dateStr = endDate.trim()
            val timeStr = endTime.ifBlank { "23:59" }.trim()
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH)
            val parsed = sdf.parse("$dateStr $timeStr")
            if (parsed != null) System.currentTimeMillis() > parsed.time else false
        } catch (e: Exception) {
            false
        }
    }
}
