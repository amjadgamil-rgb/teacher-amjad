package com.example.presentation.assignments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.Assignment
import com.example.domain.model.AssignmentStatus
import com.example.domain.model.ClassRoom
import com.example.domain.model.Student
import com.example.domain.repository.AppRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.util.UUID

class AddEditAssignmentViewModel(private val repository: AppRepository) : ViewModel() {

    private val _isEditing = MutableStateFlow(false)
    val isEditing: StateFlow<Boolean> = _isEditing.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _title = MutableStateFlow("")
    val title: StateFlow<String> = _title.asStateFlow()

    private val _description = MutableStateFlow("")
    val description: StateFlow<String> = _description.asStateFlow()

    private val _instructions = MutableStateFlow("")
    val instructions: StateFlow<String> = _instructions.asStateFlow()

    private val _subject = MutableStateFlow("")
    val subject: StateFlow<String> = _subject.asStateFlow()

    private val _maxScore = MutableStateFlow("100")
    val maxScore: StateFlow<String> = _maxScore.asStateFlow()

    private val _submissionType = MutableStateFlow(com.example.domain.model.SubmissionType.TEXT_AND_FILE)
    val submissionType: StateFlow<com.example.domain.model.SubmissionType> = _submissionType.asStateFlow()

    private val _startDate = MutableStateFlow("")
    val startDate: StateFlow<String> = _startDate.asStateFlow()

    private val _startTime = MutableStateFlow("08:00")
    val startTime: StateFlow<String> = _startTime.asStateFlow()

    private val _dueDate = MutableStateFlow("")
    val dueDate: StateFlow<String> = _dueDate.asStateFlow()

    private val _dueTime = MutableStateFlow("23:59")
    val dueTime: StateFlow<String> = _dueTime.asStateFlow()

    private val _attachmentUrl = MutableStateFlow("")
    val attachmentUrl: StateFlow<String> = _attachmentUrl.asStateFlow()

    private val _attachmentName = MutableStateFlow("")
    val attachmentName: StateFlow<String> = _attachmentName.asStateFlow()

    private val _isUploadingAttachment = MutableStateFlow(false)
    val isUploadingAttachment: StateFlow<Boolean> = _isUploadingAttachment.asStateFlow()

    private val _uploadProgress = MutableStateFlow(0f)
    val uploadProgress: StateFlow<Float> = _uploadProgress.asStateFlow()

    private val _preventLateSubmission = MutableStateFlow(false)
    val preventLateSubmission: StateFlow<Boolean> = _preventLateSubmission.asStateFlow()

    private val _allowResubmission = MutableStateFlow(false)
    val allowResubmission: StateFlow<Boolean> = _allowResubmission.asStateFlow()

    private val _reminderOption = MutableStateFlow("NONE") // "NONE", "BEFORE_24H", "BEFORE_12H", "BEFORE_1H"
    val reminderOption: StateFlow<String> = _reminderOption.asStateFlow()
    
    // Classes
    private val _classes = MutableStateFlow<List<ClassRoom>>(emptyList())
    val classes: StateFlow<List<ClassRoom>> = _classes.asStateFlow()
    
    private val _selectedClassId = MutableStateFlow("")
    val selectedClassId: StateFlow<String> = _selectedClassId.asStateFlow()

    // Target audience: true = all class students, false = specific students
    private val _isAllClassStudents = MutableStateFlow(true)
    val isAllClassStudents: StateFlow<Boolean> = _isAllClassStudents.asStateFlow()
    
    // Class students for target selection
    private val _classStudents = MutableStateFlow<List<Student>>(emptyList())
    val classStudents: StateFlow<List<Student>> = _classStudents.asStateFlow()

    private val _selectedStudentIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedStudentIds: StateFlow<Set<String>> = _selectedStudentIds.asStateFlow()

    fun onTitleChange(value: String) { _title.value = value }
    fun onDescriptionChange(value: String) { _description.value = value }
    fun onInstructionsChange(value: String) { _instructions.value = value }
    fun onSubjectChange(value: String) { _subject.value = value }
    fun onMaxScoreChange(value: String) { _maxScore.value = value }
    fun onSubmissionTypeChange(value: com.example.domain.model.SubmissionType) { _submissionType.value = value }
    fun onStartDateChange(value: String) { _startDate.value = value }
    fun onStartTimeChange(value: String) { _startTime.value = value }
    fun onDueDateChange(value: String) { _dueDate.value = value }
    fun onDueTimeChange(value: String) { _dueTime.value = value }
    fun onAttachmentUrlChange(value: String) { _attachmentUrl.value = value }
    fun onAttachmentNameChange(value: String) { _attachmentName.value = value }

    fun uploadAttachment(context: android.content.Context, uri: android.net.Uri, fileName: String) {
        _attachmentName.value = fileName
        viewModelScope.launch {
            _isUploadingAttachment.value = true
            _uploadProgress.value = 0f
            _error.value = null
            
            val result = com.example.data.source.FirebaseStorageManager.uploadFile(
                context = context,
                uri = uri,
                folder = "assignments",
                fileName = fileName,
                onProgress = { progress ->
                    _uploadProgress.value = progress
                }
            )

            result.onSuccess { downloadUrl ->
                _attachmentUrl.value = downloadUrl
                _isUploadingAttachment.value = false
                _uploadProgress.value = 1f
            }.onFailure { exception ->
                _isUploadingAttachment.value = false
                _error.value = "فشل في رفع الملف إلى السحابة: ${exception.localizedMessage ?: "خطأ غير معروف"}"
                // Keep local URI as fallback so user data isn't lost
                if (_attachmentUrl.value.isBlank()) {
                    _attachmentUrl.value = uri.toString()
                }
            }
        }
    }

    fun removeAttachment() {
        _attachmentName.value = ""
        _attachmentUrl.value = ""
        _uploadProgress.value = 0f
        _isUploadingAttachment.value = false
    }

    fun onPreventLateSubmissionChange(value: Boolean) { _preventLateSubmission.value = value }
    fun onAllowResubmissionChange(value: Boolean) { _allowResubmission.value = value }
    fun onReminderOptionChange(value: String) { _reminderOption.value = value }
    fun onIsAllClassStudentsChange(value: Boolean) { _isAllClassStudents.value = value }

    private var currentAssignmentId: String? = null
    private var initialStatus: AssignmentStatus = AssignmentStatus.DRAFT

    init {
        loadClasses()
    }

    private fun loadClasses() {
        viewModelScope.launch {
            val teacherId = try { FirebaseAuth.getInstance().currentUser?.uid ?: "" } catch (e: Exception) { "" }
            repository.getClassRooms().collect { allClasses ->
                val teacherClasses = if (teacherId.isNotBlank()) {
                    allClasses.filter { it.teacherId.isBlank() || it.teacherId == "amjad_teacher_default" || it.teacherId == teacherId }
                } else allClasses
                _classes.value = teacherClasses
                if (_selectedClassId.value.isBlank() && teacherClasses.isNotEmpty()) {
                    onClassSelected(teacherClasses.first().id)
                }
            }
        }
    }

    fun onClassSelected(classId: String) {
        _selectedClassId.value = classId
        viewModelScope.launch {
            repository.getStudents().collect { allStudents ->
                val classList = allStudents.filter { it.classId == classId }
                _classStudents.value = classList
            }
        }
    }

    fun toggleStudentSelection(studentId: String) {
        val current = _selectedStudentIds.value.toMutableSet()
        if (current.contains(studentId)) {
            current.remove(studentId)
        } else {
            current.add(studentId)
        }
        _selectedStudentIds.value = current
    }

    fun selectAllStudents() {
        _selectedStudentIds.value = _classStudents.value.map { it.id }.toSet()
    }

    fun deselectAllStudents() {
        _selectedStudentIds.value = emptySet()
    }

    fun loadAssignment(id: String?) {
        if (id == null) {
            _isEditing.value = false
            currentAssignmentId = null
            initialStatus = AssignmentStatus.DRAFT
            return
        }
        _isEditing.value = true
        currentAssignmentId = id
        
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val assignment = repository.getAssignmentById(id).firstOrNull()
                assignment?.let {
                    _title.value = it.title
                    _description.value = it.description
                    _instructions.value = it.instructions
                    _subject.value = it.subject
                    _maxScore.value = (if (it.totalScore > 0) it.totalScore else it.maxScore).toString()
                    _submissionType.value = it.submissionType
                    _startDate.value = it.startDate
                    _startTime.value = it.startTime.ifBlank { "08:00" }
                    _dueDate.value = it.dueDate
                    _dueTime.value = it.dueTime
                    _attachmentUrl.value = it.attachmentUrl
                    _attachmentName.value = it.attachmentName
                    _preventLateSubmission.value = it.preventLateSubmission
                    _allowResubmission.value = it.allowResubmission
                    _reminderOption.value = it.reminderOption
                    _selectedClassId.value = it.classId
                    initialStatus = it.status
                    
                    if (it.studentIds.isNotEmpty()) {
                        _isAllClassStudents.value = false
                        _selectedStudentIds.value = it.studentIds.toSet()
                    } else {
                        _isAllClassStudents.value = true
                    }
                    
                    // Load students for this class
                    if (it.classId.isNotBlank()) {
                        onClassSelected(it.classId)
                    }
                }
            } catch (e: Exception) {
                _error.value = "فشل في تحميل بيانات الواجب"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun saveAssignment(isDraft: Boolean, onComplete: () -> Unit) {
        if (_title.value.isBlank()) {
            _error.value = "يرجى كتابة عنوان الواجب"
            return
        }
        if (_selectedClassId.value.isBlank()) {
            _error.value = "يرجى اختيار الفصل المستهدف"
            return
        }
        
        val score = _maxScore.value.toIntOrNull()
        if (score == null || score <= 0) {
            _error.value = "يرجى تحديد درجة كلية صحيحة أكبر من الصفر"
            return
        }

        if (!isDraft && _dueDate.value.isBlank()) {
            _error.value = "يرجى تحديد موعد التسليم لنشر الواجب"
            return
        }

        if (!_isAllClassStudents.value && _selectedStudentIds.value.isEmpty()) {
            _error.value = "يرجى اختيار الطلاب المستهدفين"
            return
        }
        
        val teacherId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val newId = currentAssignmentId ?: UUID.randomUUID().toString()
        
        val selectedClass = _classes.value.find { it.id == _selectedClassId.value }
        val grade = selectedClass?.grade ?: ""
        val classRoomName = selectedClass?.name ?: ""
        
        val targetStudentIds = if (_isAllClassStudents.value) emptyList() else _selectedStudentIds.value.toList()
        val totalCount = if (_isAllClassStudents.value) {
            selectedClass?.studentCount ?: _classStudents.value.size
        } else {
            targetStudentIds.size
        }
        
        val assignmentStatus = if (isDraft) {
            AssignmentStatus.DRAFT
        } else {
            AssignmentStatus.PUBLISHED
        }

        val startAtString = if (_startDate.value.isNotBlank()) "${_startDate.value.trim()} ${_startTime.value.trim()}" else ""
        val dueAtString = if (_dueDate.value.isNotBlank()) "${_dueDate.value.trim()} ${_dueTime.value.trim()}" else ""

        val assignment = Assignment(
            id = newId,
            title = _title.value.trim(),
            description = _description.value.trim(),
            instructions = _instructions.value.trim(),
            subject = _subject.value.trim().ifBlank { "واجب مدرسي" },
            grade = grade,
            classRoom = classRoomName,
            classId = _selectedClassId.value,
            teacherId = teacherId,
            studentIds = targetStudentIds,
            startDate = _startDate.value.trim(),
            startTime = _startTime.value.trim().ifBlank { "08:00" },
            dueDate = _dueDate.value.trim(),
            dueTime = _dueTime.value.trim().ifBlank { "23:59" },
            startAt = startAtString,
            dueAt = dueAtString,
            status = assignmentStatus,
            submissionType = _submissionType.value,
            maxScore = score,
            totalScore = score,
            totalStudents = totalCount,
            submittedCount = 0,
            attachmentUrl = _attachmentUrl.value.trim(),
            attachmentName = _attachmentName.value.trim(),
            preventLateSubmission = _preventLateSubmission.value,
            allowResubmission = _allowResubmission.value,
            reminderOption = _reminderOption.value,
            publishedAt = if (!isDraft) System.currentTimeMillis() else 0L
        )

        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                if (_isEditing.value) {
                    val existing = repository.getAssignmentById(newId).firstOrNull()
                    val finalAssignment = existing?.copy(
                        title = assignment.title,
                        description = assignment.description,
                        instructions = assignment.instructions,
                        subject = assignment.subject,
                        grade = assignment.grade,
                        classRoom = assignment.classRoom,
                        classId = assignment.classId,
                        studentIds = assignment.studentIds,
                        startDate = assignment.startDate,
                        startTime = assignment.startTime,
                        dueDate = assignment.dueDate,
                        dueTime = assignment.dueTime,
                        startAt = assignment.startAt,
                        dueAt = assignment.dueAt,
                        status = assignment.status,
                        submissionType = assignment.submissionType,
                        maxScore = assignment.maxScore,
                        totalScore = assignment.totalScore,
                        totalStudents = assignment.totalStudents,
                        attachmentUrl = assignment.attachmentUrl,
                        attachmentName = assignment.attachmentName,
                        preventLateSubmission = assignment.preventLateSubmission,
                        allowResubmission = assignment.allowResubmission,
                        reminderOption = assignment.reminderOption,
                        publishedAt = if (existing.publishedAt > 0L) existing.publishedAt else assignment.publishedAt
                    ) ?: assignment
                    repository.updateAssignment(finalAssignment)
                } else {
                    repository.addAssignment(assignment)
                }
                onComplete()
            } catch (e: Exception) {
                _error.value = e.message ?: "حدث خطأ أثناء الحفظ"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun clearError() {
        _error.value = null
    }
}
