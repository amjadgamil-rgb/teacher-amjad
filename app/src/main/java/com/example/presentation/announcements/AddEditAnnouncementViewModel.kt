package com.example.presentation.announcements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.Announcement
import com.example.domain.model.AnnouncementStatus
import com.example.domain.model.AnnouncementTargetType
import com.example.domain.model.ClassRoom
import com.example.domain.model.Student
import com.example.domain.repository.AppRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class AddEditAnnouncementViewModel(private val repository: AppRepository) : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val teacherId = auth.currentUser?.uid ?: ""

    val classes: StateFlow<List<ClassRoom>> = repository.getClassRooms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allStudents: StateFlow<List<Student>> = repository.getStudents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _title = MutableStateFlow("")
    val title = _title.asStateFlow()

    private val _content = MutableStateFlow("")
    val content = _content.asStateFlow()

    private val _sectionId = MutableStateFlow("quran") // "quran" or "school"
    val sectionId = _sectionId.asStateFlow()

    private val _priority = MutableStateFlow("NORMAL") // "NORMAL", "IMPORTANT", "URGENT"
    val priority = _priority.asStateFlow()

    private val _type = MutableStateFlow("عام")
    val type = _type.asStateFlow()

    private val _targetType = MutableStateFlow(AnnouncementTargetType.ALL_STUDENTS)
    val targetType = _targetType.asStateFlow()

    private val _selectedClassId = MutableStateFlow<String?>(null)
    val selectedClassId = _selectedClassId.asStateFlow()

    private val _selectedStudentIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedStudentIds = _selectedStudentIds.asStateFlow()

    // Filter students strictly matching the chosen section
    val sectionStudents: StateFlow<List<Student>> = combine(allStudents, _sectionId) { list, sec ->
        if (sec == "school") {
            list.filter { it.isSchoolStudent }
        } else {
            list.filter { it.isQuranStudent }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isPinned = MutableStateFlow(false)
    val isPinned = _isPinned.asStateFlow()

    private val _expiryDate = MutableStateFlow("")
    val expiryDate = _expiryDate.asStateFlow()

    private val _expiresAt = MutableStateFlow(0L)
    val expiresAt = _expiresAt.asStateFlow()

    private var announcementId: String? = null
    private var originalCreatedAt: Long = 0L
    private var originalPublishedAt: Long = 0L
    private var originalReadByStudentIds: List<String> = emptyList()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _isSaved = MutableStateFlow(false)
    val isSaved = _isSaved.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    // Confirmation dialog state before publishing
    private val _showPublishConfirmation = MutableStateFlow(false)
    val showPublishConfirmation = _showPublishConfirmation.asStateFlow()

    fun loadAnnouncement(id: String?) {
        announcementId = id
        if (!id.isNullOrBlank()) {
            _isLoading.value = true
            viewModelScope.launch {
                try {
                    val ann = repository.getAnnouncementById(id).firstOrNull()
                    if (ann != null) {
                        _title.value = ann.title
                        _content.value = ann.effectiveBody
                        _sectionId.value = if (ann.isSchoolAnnouncement) "school" else "quran"
                        _priority.value = ann.priority.ifBlank { "NORMAL" }
                        _type.value = ann.type.ifBlank { "عام" }
                        _targetType.value = ann.targetType
                        _selectedClassId.value = ann.classId.ifBlank { ann.targetId }
                        val studentIds = if (ann.targetStudents.isNotEmpty()) {
                            ann.targetStudents.toSet()
                        } else if (ann.studentId.isNotBlank()) {
                            setOf(ann.studentId)
                        } else if (!ann.targetId.isNullOrBlank() && ann.targetType == AnnouncementTargetType.SPECIFIC_STUDENT) {
                            setOf(ann.targetId)
                        } else {
                            emptySet()
                        }
                        _selectedStudentIds.value = studentIds
                        _isPinned.value = ann.isPinned
                        _expiryDate.value = ann.expiryDate
                        _expiresAt.value = ann.expiresAt
                        originalCreatedAt = ann.createdAt
                        originalPublishedAt = ann.publishedAt
                        originalReadByStudentIds = ann.readByStudentIds
                    }
                } catch (e: Exception) {
                    _errorMessage.value = "حدث خطأ أثناء تحميل الإعلان"
                } finally {
                    _isLoading.value = false
                }
            }
        }
    }

    fun updateTitle(t: String) { _title.value = t }
    fun updateContent(c: String) { _content.value = c }
    
    fun updateSectionId(sec: String) {
        _sectionId.value = sec
        // Prune selected students if they don't belong to the newly selected section
        val currentAllowedIds = allStudents.value.filter { 
            if (sec == "school") it.isSchoolStudent else it.isQuranStudent 
        }.map { it.id }.toSet()
        _selectedStudentIds.value = _selectedStudentIds.value.filter { currentAllowedIds.contains(it) }.toSet()
    }

    fun updatePriority(p: String) { _priority.value = p }
    fun updateType(t: String) { _type.value = t }
    
    fun updateTargetType(t: AnnouncementTargetType) {
        _targetType.value = t
        if (t != AnnouncementTargetType.SPECIFIC_CLASS) _selectedClassId.value = null
        if (t != AnnouncementTargetType.SPECIFIC_STUDENT) _selectedStudentIds.value = emptySet()
    }

    fun updateClassId(id: String?) { _selectedClassId.value = id }
    
    fun toggleStudentSelection(studentId: String) {
        val current = _selectedStudentIds.value.toMutableSet()
        if (current.contains(studentId)) {
            current.remove(studentId)
        } else {
            current.add(studentId)
        }
        _selectedStudentIds.value = current
    }

    fun setAllSectionStudentsSelected(selected: Boolean) {
        if (selected) {
            _selectedStudentIds.value = sectionStudents.value.map { it.id }.toSet()
        } else {
            _selectedStudentIds.value = emptySet()
        }
    }

    fun updateIsPinned(p: Boolean) { _isPinned.value = p }
    fun updateExpiryDate(date: String, timestamp: Long = 0L) {
        _expiryDate.value = date
        _expiresAt.value = timestamp
    }

    fun clearError() { _errorMessage.value = null }

    fun requestPublishConfirmation() {
        if (validateInputs()) {
            _showPublishConfirmation.value = true
        }
    }

    fun dismissPublishConfirmation() {
        _showPublishConfirmation.value = false
    }

    private fun validateInputs(): Boolean {
        if (_title.value.trim().isEmpty()) {
            _errorMessage.value = "يرجى إدخال عنوان الإعلان"
            return false
        }
        if (_content.value.trim().isEmpty()) {
            _errorMessage.value = "يرجى كتابة محتوى الإعلان"
            return false
        }
        if (_targetType.value == AnnouncementTargetType.SPECIFIC_CLASS && _selectedClassId.value.isNullOrBlank()) {
            _errorMessage.value = "يرجى اختيار الفصل المستهدف"
            return false
        }
        if (_targetType.value == AnnouncementTargetType.SPECIFIC_STUDENT && _selectedStudentIds.value.isEmpty()) {
            _errorMessage.value = "يرجى اختيار طالب واحد على الأقل"
            return false
        }
        return true
    }

    fun saveAnnouncement(status: AnnouncementStatus) {
        if (!validateInputs()) return

        _showPublishConfirmation.value = false
        _isLoading.value = true
        val sdfDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val sdfTime = SimpleDateFormat("HH:mm", Locale.getDefault())
        val now = Date()
        val nowMillis = System.currentTimeMillis()

        val id = announcementId ?: UUID.randomUUID().toString()
        val classIdVal = if (_targetType.value == AnnouncementTargetType.SPECIFIC_CLASS) _selectedClassId.value ?: "" else ""
        val studentsList = if (_targetType.value == AnnouncementTargetType.SPECIFIC_STUDENT) _selectedStudentIds.value.toList() else emptyList()
        val firstStudentId = studentsList.firstOrNull() ?: ""

        val publishedAtVal = if (status == AnnouncementStatus.PUBLISHED) {
            if (originalPublishedAt > 0L) originalPublishedAt else nowMillis
        } else 0L

        val ann = Announcement(
            id = id,
            announcementId = id,
            title = _title.value.trim(),
            body = _content.value.trim(),
            content = _content.value.trim(),
            sectionId = _sectionId.value,
            priority = _priority.value,
            type = _type.value,
            date = sdfDate.format(now),
            time = sdfTime.format(now),
            targetType = _targetType.value,
            targetStudents = studentsList,
            targetId = if (classIdVal.isNotEmpty()) classIdVal else if (firstStudentId.isNotEmpty()) firstStudentId else null,
            classId = classIdVal,
            studentId = firstStudentId,
            teacherId = teacherId,
            createdBy = teacherId,
            isPinned = _isPinned.value,
            status = status,
            publishedAt = publishedAtVal,
            readByStudentIds = originalReadByStudentIds,
            expiryDate = _expiryDate.value,
            expiresAt = _expiresAt.value,
            createdAt = if (originalCreatedAt > 0L) originalCreatedAt else nowMillis,
            updatedAt = nowMillis
        )

        viewModelScope.launch {
            try {
                if (announcementId == null) {
                    repository.addAnnouncement(ann)
                } else {
                    repository.updateAnnouncement(ann)
                }
                _isSaved.value = true
            } catch (e: Exception) {
                _errorMessage.value = "حدث خطأ أثناء حفظ الإعلان: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }
}
