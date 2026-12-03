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
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

private data class AnnouncementFilterState(
    val query: String = "",
    val section: String = "ALL", // "ALL", "quran", "school"
    val status: AnnouncementStatus? = null,
    val targetType: AnnouncementTargetType? = null,
    val priority: String = "ALL" // "ALL", "URGENT", "IMPORTANT", "NORMAL"
)

class AnnouncementsViewModel(private val repository: AppRepository) : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val teacherId = auth.currentUser?.uid ?: ""

    val classes: StateFlow<List<ClassRoom>> = repository.getClassRooms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val students: StateFlow<List<Student>> = repository.getStudents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedSection = MutableStateFlow("ALL") // "ALL", "quran", "school"
    val selectedSection = _selectedSection.asStateFlow()

    private val _selectedStatus = MutableStateFlow<AnnouncementStatus?>(null)
    val selectedStatus = _selectedStatus.asStateFlow()

    private val _selectedTargetType = MutableStateFlow<AnnouncementTargetType?>(null)
    val selectedTargetType = _selectedTargetType.asStateFlow()

    private val _selectedPriority = MutableStateFlow("ALL")
    val selectedPriority = _selectedPriority.asStateFlow()

    private val _rawAnnouncements = repository.getAnnouncements(teacherId = teacherId)

    private val filterState: Flow<AnnouncementFilterState> = combine(
        _searchQuery,
        _selectedSection,
        _selectedStatus,
        _selectedTargetType,
        _selectedPriority
    ) { query, section, status, targetType, priority ->
        AnnouncementFilterState(query, section, status, targetType, priority)
    }

    val filteredAnnouncements: StateFlow<List<Announcement>> = combine(
        _rawAnnouncements,
        filterState
    ) { list, filter ->
        list.filter { ann ->
            val matchesQuery = filter.query.isBlank() ||
                    ann.title.contains(filter.query, ignoreCase = true) ||
                    ann.effectiveBody.contains(filter.query, ignoreCase = true) ||
                    ann.type.contains(filter.query, ignoreCase = true)

            val matchesSection = when (filter.section) {
                "quran" -> ann.isQuranAnnouncement
                "school" -> ann.isSchoolAnnouncement
                else -> true
            }

            val matchesStatus = filter.status == null || ann.status == filter.status
            val matchesTarget = filter.targetType == null || ann.targetType == filter.targetType
            val matchesPriority = filter.priority == "ALL" || ann.priority.equals(filter.priority, ignoreCase = true)

            matchesQuery && matchesSection && matchesStatus && matchesTarget && matchesPriority
        }.sortedWith(
            compareByDescending<Announcement> { it.isPinned }
                .thenByDescending {
                    when (it.priority.uppercase()) {
                        "URGENT" -> 3
                        "IMPORTANT" -> 2
                        else -> 1
                    }
                }
                .thenByDescending { it.createdAt }
        )
    }.flowOn(kotlinx.coroutines.Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Counts for overview tabs
    val quranCount: StateFlow<Int> = _rawAnnouncements.map { list ->
        list.count { it.isQuranAnnouncement }
    }.flowOn(kotlinx.coroutines.Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val schoolCount: StateFlow<Int> = _rawAnnouncements.map { list ->
        list.count { it.isSchoolAnnouncement }
    }.flowOn(kotlinx.coroutines.Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectSection(section: String) {
        _selectedSection.value = section
    }

    fun selectStatus(status: AnnouncementStatus?) {
        _selectedStatus.value = status
    }

    fun selectTargetType(type: AnnouncementTargetType?) {
        _selectedTargetType.value = type
    }

    fun selectPriority(priority: String) {
        _selectedPriority.value = priority
    }

    fun deleteAnnouncement(id: String) {
        viewModelScope.launch {
            repository.deleteAnnouncement(id)
        }
    }

    fun togglePin(announcement: Announcement) {
        viewModelScope.launch {
            repository.updateAnnouncement(announcement.copy(isPinned = !announcement.isPinned))
        }
    }

    fun publishDraft(announcement: Announcement) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            repository.updateAnnouncement(announcement.copy(
                status = AnnouncementStatus.PUBLISHED,
                publishedAt = if (announcement.publishedAt > 0L) announcement.publishedAt else now
            ))
        }
    }

    fun moveToDraft(announcement: Announcement) {
        viewModelScope.launch {
            repository.updateAnnouncement(announcement.copy(status = AnnouncementStatus.DRAFT))
        }
    }
}
