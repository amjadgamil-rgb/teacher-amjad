package com.example.presentation.student.assignments

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.source.FirebaseStorageManager
import com.example.domain.model.Assignment
import com.example.domain.model.Submission
import com.example.domain.model.SubmissionStatus
import com.example.domain.repository.AppRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StudentAssignmentDetailViewModel(private val repository: AppRepository) : ViewModel() {
    private val auth = FirebaseAuth.getInstance()

    val studentId = MutableStateFlow("")
    val studentName = MutableStateFlow("")
    val studentClassId = MutableStateFlow("")

    private val _assignment = MutableStateFlow<Assignment?>(null)
    val assignment: StateFlow<Assignment?> = _assignment.asStateFlow()

    private val _submission = MutableStateFlow<Submission?>(null)
    val submission: StateFlow<Submission?> = _submission.asStateFlow()

    val answerText = MutableStateFlow("")
    val attachmentUrl = MutableStateFlow("")
    val attachmentName = MutableStateFlow("")
    val fileType = MutableStateFlow("")
    val isAutoSaved = MutableStateFlow(false)

    private val _isUploadingAttachment = MutableStateFlow(false)
    val isUploadingAttachment: StateFlow<Boolean> = _isUploadingAttachment.asStateFlow()

    private val _uploadProgress = MutableStateFlow(0f)
    val uploadProgress: StateFlow<Float> = _uploadProgress.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        val uid = auth.currentUser?.uid ?: ""
        studentId.value = com.example.domain.auth.UserRoleManager.activeStudentId.value.ifBlank { uid }
        val rawName = auth.currentUser?.displayName?.removePrefix("STUDENT:")?.removePrefix("TEACHER:")?.ifBlank { "الطالب" } ?: "الطالب"
        studentName.value = rawName

        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(
                repository.getStudents(),
                com.example.domain.auth.UserRoleManager.activeStudentId
            ) { all, activeId ->
                com.example.domain.auth.UserRoleManager.resolveActiveStudent(all, activeId)
            }.collect { student ->
                student?.let {
                    studentId.value = it.id
                    studentClassId.value = it.classId
                    studentName.value = it.name.ifBlank { rawName }
                }
            }
        }
    }

    fun loadAssignment(assignmentId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            repository.getAssignmentById(assignmentId).collect { assignObj ->
                _assignment.value = assignObj
                val sId = studentId.value
                if (sId.isNotBlank()) {
                    repository.getStudentSubmission(assignmentId, sId).collect { subObj ->
                        _submission.value = subObj
                        if (subObj != null && answerText.value.isBlank() && subObj.effectiveAnswer.isNotBlank()) {
                            answerText.value = subObj.effectiveAnswer
                            attachmentUrl.value = subObj.attachmentUrl
                            attachmentName.value = subObj.attachmentName
                            fileType.value = subObj.fileType
                        }
                    }
                }
                _isLoading.value = false
            }
        }
    }

    fun onAnswerTextChanged(newText: String) {
        answerText.value = newText
        isAutoSaved.value = false
    }

    fun setAttachment(name: String, urlOrUri: String, type: String) {
        attachmentName.value = name
        attachmentUrl.value = urlOrUri
        fileType.value = type
        saveDraftAnswer()
    }

    fun uploadAttachmentFile(context: Context, uri: Uri, fileName: String, type: String) {
        attachmentName.value = fileName
        fileType.value = type
        viewModelScope.launch {
            _isUploadingAttachment.value = true
            _uploadProgress.value = 0f
            _error.value = null

            val result = FirebaseStorageManager.uploadFile(
                context = context,
                uri = uri,
                folder = "submissions",
                fileName = fileName,
                onProgress = { progress ->
                    _uploadProgress.value = progress
                }
            )

            result.onSuccess { downloadUrl ->
                attachmentUrl.value = downloadUrl
                _isUploadingAttachment.value = false
                _uploadProgress.value = 1f
                saveDraftAnswer()
            }.onFailure { exception ->
                _isUploadingAttachment.value = false
                _error.value = "فشل في رفع الملف إلى السحابة: ${exception.localizedMessage ?: "خطأ غير معروف"}"
                // Fallback to local URI so progress is not lost
                if (attachmentUrl.value.isBlank()) {
                    attachmentUrl.value = uri.toString()
                }
                saveDraftAnswer()
            }
        }
    }

    fun removeAttachment() {
        attachmentName.value = ""
        attachmentUrl.value = ""
        fileType.value = ""
        _uploadProgress.value = 0f
        _isUploadingAttachment.value = false
        saveDraftAnswer()
    }

    fun saveDraftAnswer() {
        val assign = _assignment.value ?: return
        val sId = studentId.value
        if (sId.isBlank()) return

        val currentSub = _submission.value
        // Don't overwrite if already submitted unless editing is allowed
        if (currentSub?.status == SubmissionStatus.SUBMITTED || currentSub?.status == SubmissionStatus.GRADED) {
            return
        }

        viewModelScope.launch {
            _isSaving.value = true
            try {
                val existing = _submission.value
                val sub = existing?.copy(
                    answer = answerText.value.trim(),
                    textAnswer = answerText.value.trim(),
                    attachmentUrl = attachmentUrl.value.trim(),
                    attachmentName = attachmentName.value.trim(),
                    fileType = fileType.value,
                    status = SubmissionStatus.IN_PROGRESS
                ) ?: Submission(
                    id = "${assign.id}_$sId",
                    assignmentId = assign.id,
                    studentId = sId,
                    teacherId = assign.teacherId,
                    classId = assign.classId,
                    studentName = studentName.value,
                    answer = answerText.value.trim(),
                    textAnswer = answerText.value.trim(),
                    attachmentUrl = attachmentUrl.value.trim(),
                    attachmentName = attachmentName.value.trim(),
                    fileType = fileType.value,
                    status = SubmissionStatus.IN_PROGRESS,
                    submittedAt = System.currentTimeMillis()
                )
                repository.updateSubmission(sub)
                _submission.value = sub
                isAutoSaved.value = true
            } catch (e: Exception) {
                // Draft save silent failure
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun enableResubmission() {
        val assign = _assignment.value ?: return
        if (!assign.allowResubmission) return
        val existing = _submission.value ?: return
        if (existing.status == SubmissionStatus.GRADED) return

        viewModelScope.launch {
            _isSaving.value = true
            try {
                val updated = existing.copy(status = SubmissionStatus.IN_PROGRESS)
                repository.updateSubmission(updated)
                _submission.value = updated
                _message.value = "تم فتح الواجب للتعديل، يمكنك تعديل إجابتك وإعادة التسليم."
            } catch (e: Exception) {
                _error.value = "فشل في فتح الواجب للتعديل"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun submitAssignment(onSuccess: () -> Unit) {
        val assign = _assignment.value ?: return
        val sId = studentId.value
        if (sId.isBlank()) return

        // Validate submission type requirements
        when (assign.submissionType) {
            com.example.domain.model.SubmissionType.TEXT -> {
                if (answerText.value.trim().isBlank()) {
                    _error.value = "يرجى كتابة الإجابة النصية في المكان المخصص قبل التسليم"
                    return
                }
            }
            com.example.domain.model.SubmissionType.FILE -> {
                if (attachmentUrl.value.isBlank() && attachmentName.value.isBlank()) {
                    _error.value = "يرجى إرفاق ملف الحل المطلوب من المعلم قبل التسليم"
                    return
                }
            }
            com.example.domain.model.SubmissionType.IMAGE -> {
                if (attachmentUrl.value.isBlank() && attachmentName.value.isBlank()) {
                    _error.value = "يرجى التقاط صورة للحل أو اختيارها من المعرض قبل التسليم"
                    return
                }
            }
            com.example.domain.model.SubmissionType.TEXT_AND_FILE -> {
                if (answerText.value.trim().isBlank() && attachmentUrl.value.isBlank() && attachmentName.value.isBlank()) {
                    _error.value = "يرجى كتابة الإجابة أو إرفاق ملف/صورة الحل قبل التسليم"
                    return
                }
            }
        }

        val isLate = checkIsLate(assign.dueDate, assign.dueTime)
        if (isLate && assign.preventLateSubmission) {
            _error.value = "عذراً، انتهى موعد التسليم والمعلم أغلق إمكانية التسليم المتأخر لهذا الواجب."
            return
        }

        viewModelScope.launch {
            _isSaving.value = true
            _error.value = null
            try {
                val status = if (isLate) SubmissionStatus.LATE else SubmissionStatus.SUBMITTED

                val existing = _submission.value
                val sub = existing?.copy(
                    answer = answerText.value.trim(),
                    textAnswer = answerText.value.trim(),
                    attachmentUrl = attachmentUrl.value.trim(),
                    attachmentName = attachmentName.value.trim(),
                    fileType = fileType.value,
                    status = status,
                    isLate = isLate,
                    submittedAt = System.currentTimeMillis()
                ) ?: Submission(
                    id = "${assign.id}_$sId",
                    assignmentId = assign.id,
                    studentId = sId,
                    teacherId = assign.teacherId,
                    classId = assign.classId,
                    studentName = studentName.value,
                    answer = answerText.value.trim(),
                    textAnswer = answerText.value.trim(),
                    attachmentUrl = attachmentUrl.value.trim(),
                    attachmentName = attachmentName.value.trim(),
                    fileType = fileType.value,
                    status = status,
                    isLate = isLate,
                    submittedAt = System.currentTimeMillis()
                )
                repository.updateSubmission(sub)
                _submission.value = sub

                // Notify Teacher that student submitted assignment
                try {
                    val sName = studentName.value.ifBlank { "طالب" }
                    val notifBody = if (isLate) {
                        "قام الطالب $sName بتسليم حل واجب '${assign.title}' (تسليم متأخر)"
                    } else {
                        "قام الطالب $sName بتسليم حل واجب '${assign.title}' بنجاح"
                    }
                    repository.addNotification(
                        com.example.domain.model.Notification(
                            id = "notif_${System.currentTimeMillis()}_${sub.id}",
                            notificationId = "notif_${System.currentTimeMillis()}_${sub.id}",
                            recipientId = assign.teacherId.ifBlank { "teacher_amjad" },
                            recipientRole = "teacher",
                            targetUserId = assign.teacherId.ifBlank { "teacher_amjad" },
                            userId = assign.teacherId.ifBlank { "teacher_amjad" },
                            title = "تسليم واجب جديد: ${assign.title}",
                            content = notifBody,
                            body = notifBody,
                            message = notifBody,
                            type = com.example.domain.model.NotificationType.SUBMISSION_RECEIVED,
                            date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()),
                            time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
                            sender = sName,
                            studentId = sId,
                            studentName = sName,
                            sectionId = assign.sectionId.ifBlank { "school" },
                            priority = "NORMAL",
                            relatedType = "assignment",
                            relatedItemId = assign.id,
                            referenceId = assign.id,
                            createdAt = System.currentTimeMillis()
                        )
                    )
                } catch (e: Exception) {
                    // Non-blocking notification dispatch
                }

                _message.value = if (isLate) "تم تسليم الواجب (متأخر) بنجاح!" else "تم تسليم الواجب بنجاح!"
                onSuccess()
            } catch (e: Exception) {
                _error.value = "فشل في إرسال الواجب، يرجى المحاولة مرة أخرى"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun checkIsLate(dueDate: String, dueTime: String): Boolean {
        if (dueDate.isBlank()) return false
        return try {
            val dateTimeStr = "$dueDate ${dueTime.ifBlank { "23:59" }}"
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            val deadline = sdf.parse(dateTimeStr)
            deadline != null && Date().after(deadline)
        } catch (e: Exception) {
            false
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    fun clearError() {
        _error.value = null
    }
}
