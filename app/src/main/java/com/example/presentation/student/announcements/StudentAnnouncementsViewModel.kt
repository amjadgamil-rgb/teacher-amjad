package com.example.presentation.student.announcements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.Announcement
import com.example.domain.model.AnnouncementStatus
import com.example.domain.repository.AppRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

private data class StudentAnnouncementFilterState(
    val query: String = "",
    val type: String? = null,
    val readFilter: String = "ALL", // "ALL", "UNREAD", "READ"
    val priorityFilter: String = "ALL" // "ALL", "URGENT", "IMPORTANT"
)

class StudentAnnouncementsViewModel(private val repository: AppRepository) : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val currentUid = auth.currentUser?.uid ?: ""

    val studentId = MutableStateFlow(currentUid)
    private val studentClassId = MutableStateFlow("")

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedType = MutableStateFlow<String?>(null)
    val selectedType = _selectedType.asStateFlow()

    private val _readFilter = MutableStateFlow("ALL") // "ALL", "UNREAD", "READ"
    val readFilter = _readFilter.asStateFlow()

    private val _priorityFilter = MutableStateFlow("ALL")
    val priorityFilter = _priorityFilter.asStateFlow()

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
                }
            }
        }
    }

    private val rawAnnouncements: Flow<List<Announcement>> = combine(studentId, studentClassId) { sId, cId -> Pair(sId, cId) }
        .flatMapLatest { (sId, cId) ->
            if (sId.isNotBlank()) repository.getAnnouncements(null, sId, cId)
            else flowOf(emptyList())
        }

    private val filterState = combine(_searchQuery, _selectedType, _readFilter, _priorityFilter) { q, t, r, p ->
        StudentAnnouncementFilterState(q, t, r, p)
    }

    val announcements: StateFlow<List<Announcement>> = combine(rawAnnouncements, filterState, studentId) { list, filter, sId ->
        list.filter { ann ->
            // Only show published announcements to students
            val isPublished = ann.status == AnnouncementStatus.PUBLISHED
            val isNotExpired = ann.expiresAt == 0L || ann.expiresAt > System.currentTimeMillis()

            val matchesQuery = filter.query.isBlank() ||
                    ann.title.contains(filter.query, ignoreCase = true) ||
                    ann.effectiveBody.contains(filter.query, ignoreCase = true)

            val matchesType = filter.type == null || ann.type == filter.type

            val isRead = ann.isReadBy(sId)
            val matchesRead = when (filter.readFilter) {
                "UNREAD" -> !isRead
                "READ" -> isRead
                else -> true
            }

            val matchesPriority = when (filter.priorityFilter) {
                "URGENT" -> ann.priority.equals("URGENT", ignoreCase = true)
                "IMPORTANT" -> ann.priority.equals("IMPORTANT", ignoreCase = true)
                else -> true
            }

            isPublished && isNotExpired && matchesQuery && matchesType && matchesRead && matchesPriority
        }.sortedWith(
            compareByDescending<Announcement> { it.isPinned }
                .thenByDescending {
                    when (it.priority.uppercase()) {
                        "URGENT" -> 3
                        "IMPORTANT" -> 2
                        else -> 1
                    }
                }
                .thenByDescending { if (it.publishedAt > 0L) it.publishedAt else it.createdAt }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadCount: StateFlow<Int> = combine(rawAnnouncements, studentId) { list, sId ->
        list.count { it.status == AnnouncementStatus.PUBLISHED && !it.isReadBy(sId) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectType(type: String?) {
        _selectedType.value = type
    }

    fun setReadFilter(filter: String) {
        _readFilter.value = filter
    }

    fun setPriorityFilter(priority: String) {
        _priorityFilter.value = priority
    }

    fun markAnnouncementAsRead(announcementId: String) {
        val sId = studentId.value
        if (sId.isNotBlank() && announcementId.isNotBlank()) {
            viewModelScope.launch {
                repository.markAnnouncementAsRead(announcementId, sId)
            }
        }
    }

    fun markAllAsRead() {
        val sId = studentId.value
        if (sId.isNotBlank()) {
            viewModelScope.launch {
                val currentList = announcements.value
                currentList.filter { !it.isReadBy(sId) }.forEach { ann ->
                    repository.markAnnouncementAsRead(ann.id, sId)
                }
            }
        }
    }
}
