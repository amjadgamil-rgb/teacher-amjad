package com.example.presentation.communication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.*
import com.example.domain.repository.AppRepository
import com.example.domain.section.EducationalSectionManager
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

sealed interface CommunicationUiState {
    object Loading : CommunicationUiState
    data class Success(
        val conversations: List<ConversationSummary> = emptyList(),
        val unreadTotalCount: Int = 0,
        val activeSection: String = "quran"
    ) : CommunicationUiState
    data class Error(val message: String) : CommunicationUiState
}

enum class CommunicationFilterTab(val title: String) {
    ALL("جميع المحادثات"),
    UNREAD("غير مقروءة"),
    PINNED("المثبتة"),
    COMMENDATIONS("الشكر والتميز"),
    ATTENDANCE("الغياب والمواظبة"),
    EXAMS("نتائج الاختبارات"),
    ARCHIVED("الأرشيف")
}

class CommunicationViewModel(
    private val repository: AppRepository
) : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    val activeSection = EducationalSectionManager.currentSection

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedTab = MutableStateFlow(CommunicationFilterTab.ALL)
    val selectedTab = _selectedTab.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow<MessageCategory?>(null)
    val selectedCategoryFilter = _selectedCategoryFilter.asStateFlow()

    // Active conversation detail state
    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId = _activeConversationId.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending = _isSending.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage = _toastMessage.asStateFlow()

    val uiState: StateFlow<CommunicationUiState> = combine(
        activeSection,
        searchQuery,
        selectedTab,
        selectedCategoryFilter
    ) { section, query, tab, catFilter ->
        Triple(section.id, query, Pair(tab, catFilter))
    }.flatMapLatest { (sectionId, query, filters) ->
        val (tab, catFilter) = filters
        val teacherId = auth.currentUser?.uid ?: ""
        repository.getConversations(sectionId, teacherId).map { rawConversations ->
            var list = rawConversations

            // Tab filter
            list = when (tab) {
                CommunicationFilterTab.ALL -> list.filter { !it.isArchived }
                CommunicationFilterTab.UNREAD -> list.filter { it.unreadCountForTeacher > 0 && !it.isArchived }
                CommunicationFilterTab.PINNED -> list.filter { it.isPinned && !it.isArchived }
                CommunicationFilterTab.COMMENDATIONS -> list.filter { it.lastMessageCategory == MessageCategory.COMMENDATION && !it.isArchived }
                CommunicationFilterTab.ATTENDANCE -> list.filter { it.lastMessageCategory == MessageCategory.ATTENDANCE_ALERT && !it.isArchived }
                CommunicationFilterTab.EXAMS -> list.filter { it.lastMessageCategory == MessageCategory.EXAM_RESULT && !it.isArchived }
                CommunicationFilterTab.ARCHIVED -> list.filter { it.isArchived }
            }

            // Category filter
            if (catFilter != null) {
                list = list.filter { it.lastMessageCategory == catFilter }
            }

            // Search query filter
            if (query.isNotBlank()) {
                val q = query.trim().lowercase()
                list = list.filter {
                    it.studentName.lowercase().contains(q) ||
                    it.studentGrade.lowercase().contains(q) ||
                    it.lastMessageText.lowercase().contains(q)
                }
            }

            val unreadTotal = rawConversations.sumOf { it.unreadCountForTeacher }
            CommunicationUiState.Success(
                conversations = list,
                unreadTotalCount = unreadTotal,
                activeSection = sectionId
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CommunicationUiState.Loading
    )

    // Students in the active section (for starting a new conversation)
    val availableStudents: StateFlow<List<Student>> = combine(
        repository.getStudents(),
        activeSection
    ) { students, section ->
        val isQuranSection = section.id.equals("quran", ignoreCase = true)
        students.filter { student ->
            if (isQuranSection) {
                student.studentType.equals("quran", ignoreCase = true) || student.classRoom.contains("حلقة")
            } else {
                student.studentType.equals("school", ignoreCase = true) || !student.classRoom.contains("حلقة")
            }
        }.sortedBy { it.name }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun onSearchQueryChanged(q: String) {
        _searchQuery.value = q
    }

    fun onSelectTab(tab: CommunicationFilterTab) {
        _selectedTab.value = tab
    }

    fun onSelectCategoryFilter(cat: MessageCategory?) {
        _selectedCategoryFilter.value = cat
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun getMessagesForConversation(conversationId: String): Flow<List<DirectMessage>> {
        return repository.getMessagesForConversation(conversationId)
    }

    fun markConversationAsRead(conversationId: String) {
        viewModelScope.launch {
            repository.markMessagesAsRead(conversationId, "TEACHER")
        }
    }

    fun togglePinConversation(conversationId: String, isPinned: Boolean) {
        viewModelScope.launch {
            repository.togglePinConversation(conversationId, !isPinned)
            _toastMessage.value = if (!isPinned) "تم تثبيت المحادثة في الأعلى" else "تم إلغاء تثبيت المحادثة"
        }
    }

    fun toggleArchiveConversation(conversationId: String, isArchived: Boolean) {
        viewModelScope.launch {
            repository.toggleArchiveConversation(conversationId, !isArchived)
            _toastMessage.value = if (!isArchived) "تم نقل المحادثة إلى الأرشيف" else "تم استعادة المحادثة من الأرشيف"
        }
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch {
            repository.deleteMessage(messageId)
            _toastMessage.value = "تم حذف الرسالة بنجاح"
        }
    }

    fun getTemplatesForCurrentSection(): List<SmartMessageTemplate> {
        val sec = activeSection.value.id
        return repository.getSmartTemplates(sec)
    }

    fun sendMessage(
        student: Student,
        title: String = "",
        body: String,
        category: MessageCategory = MessageCategory.GENERAL,
        priority: MessagePriority = MessagePriority.NORMAL,
        relatedType: String = "",
        relatedId: String = "",
        relatedTitle: String = "",
        onSuccess: (String) -> Unit = {}
    ) {
        if (body.isBlank()) return

        viewModelScope.launch {
            _isSending.value = true
            try {
                val secId = activeSection.value.id
                val convId = "conv_${secId}_${student.id}"
                val teacherUser = auth.currentUser
                val teacherId = teacherUser?.uid ?: "teacher_default"
                val teacherName = teacherUser?.displayName?.ifBlank { "الأستاذ أمجد" } ?: "الأستاذ أمجد"

                val dateNow = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                val timeNow = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

                val directMessage = DirectMessage(
                    id = UUID.randomUUID().toString(),
                    conversationId = convId,
                    sectionId = secId,
                    senderId = teacherId,
                    senderName = teacherName,
                    senderRole = "TEACHER",
                    recipientId = student.id,
                    recipientName = student.name,
                    recipientRole = "STUDENT",
                    studentId = student.id,
                    studentName = student.name,
                    title = title.ifBlank { category.displayName },
                    body = body.trim(),
                    category = category,
                    priority = priority,
                    relatedType = relatedType,
                    relatedId = relatedId,
                    relatedTitle = relatedTitle,
                    isRead = false,
                    date = dateNow,
                    time = timeNow,
                    createdAt = System.currentTimeMillis()
                )

                val msgId = repository.sendMessage(directMessage)
                _toastMessage.value = "تم إرسال الرسالة بنجاح"
                onSuccess(convId)
            } catch (e: Exception) {
                _toastMessage.value = "حدث خطأ أثناء الإرسال: ${e.localizedMessage}"
            } finally {
                _isSending.value = false
            }
        }
    }

    fun broadcastMessageToAllStudents(
        title: String,
        body: String,
        category: MessageCategory,
        priority: MessagePriority,
        onComplete: (Int) -> Unit
    ) {
        if (body.isBlank()) return
        viewModelScope.launch {
            _isSending.value = true
            try {
                val currentStudents = availableStudents.value
                val secId = activeSection.value.id
                val teacherUser = auth.currentUser
                val teacherId = teacherUser?.uid ?: "teacher_default"
                val teacherName = teacherUser?.displayName?.ifBlank { "الأستاذ أمجد" } ?: "الأستاذ أمجد"
                val dateNow = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                val timeNow = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

                var sentCount = 0
                for (student in currentStudents) {
                    val convId = "conv_${secId}_${student.id}"
                    val personalizedBody = body.replace("{studentName}", student.name)
                        .replace("{surahName}", "المقرر")
                        .replace("{subjectName}", "المادة")

                    val directMessage = DirectMessage(
                        id = UUID.randomUUID().toString(),
                        conversationId = convId,
                        sectionId = secId,
                        senderId = teacherId,
                        senderName = teacherName,
                        senderRole = "TEACHER",
                        recipientId = student.id,
                        recipientName = student.name,
                        recipientRole = "STUDENT",
                        studentId = student.id,
                        studentName = student.name,
                        title = title.ifBlank { category.displayName },
                        body = personalizedBody.trim(),
                        category = category,
                        priority = priority,
                        isRead = false,
                        date = dateNow,
                        time = timeNow,
                        createdAt = System.currentTimeMillis()
                    )
                    repository.sendMessage(directMessage)
                    sentCount++
                }
                _toastMessage.value = "تم إرسال الرسالة الجماعية بنجاح إلى $sentCount طالب"
                onComplete(sentCount)
            } catch (e: Exception) {
                _toastMessage.value = "خطأ في الإرسال الجماعي: ${e.localizedMessage}"
            } finally {
                _isSending.value = false
            }
        }
    }
}
