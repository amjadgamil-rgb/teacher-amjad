package com.example.presentation.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.auth.UserRoleManager
import com.example.domain.model.*
import com.example.domain.notifications.SmartNotificationsEngine
import com.example.domain.repository.AppRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class NotificationFilterState(
    val primaryTab: String = "ALL", // ALL, QURAN, SCHOOL, IMPORTANT, REMINDERS
    val readFilter: String = "ALL", // ALL, UNREAD, READ
    val categoryFilter: String = "ALL", // ALL, ABSENCE, LOW_ACTIVITY, ACHIEVEMENT, EXAM, ASSIGNMENT, ANNOUNCEMENT, REPORT, FOLLOW_UP, RECITATION
    val timeFilter: String = "ALL", // ALL, TODAY, WEEK, MONTH, AUG_2026
    val searchQuery: String = ""
)

data class NotificationTabCounts(
    val total: Int = 0,
    val unread: Int = 0,
    val quranCount: Int = 0,
    val schoolCount: Int = 0,
    val importantCount: Int = 0,
    val remindersCount: Int = 0,
    val absenceCount: Int = 0,
    val lowActivityCount: Int = 0,
    val achievementCount: Int = 0,
    val examCount: Int = 0,
    val assignmentCount: Int = 0,
    val announcementCount: Int = 0,
    val reportCount: Int = 0,
    val followUpCount: Int = 0,
    val recitationCount: Int = 0
)

class NotificationsViewModel(private val repository: AppRepository) : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val currentUid = auth.currentUser?.uid ?: ""
    private val currentUser = auth.currentUser
    val isTeacher: Boolean get() = UserRoleManager.isTeacher()

    // 1. Primary 5 tabs (🔔 الكل, 📖 الحلقة, 🏫 المدرسة, ⚠️ مهم, 📅 تذكيرات)
    private val _primaryTab = MutableStateFlow("ALL")
    val primaryTab = _primaryTab.asStateFlow()

    // 2. Read filter (ALL, UNREAD, READ)
    private val _readFilter = MutableStateFlow("ALL")
    val readFilter = _readFilter.asStateFlow()

    // 3. Category sub-filter
    private val _categoryFilter = MutableStateFlow("ALL")
    val categoryFilter = _categoryFilter.asStateFlow()

    // 4. Time filter (ALL, TODAY, WEEK, MONTH, AUG_2026)
    private val _timeFilter = MutableStateFlow("ALL")
    val timeFilter = _timeFilter.asStateFlow()

    // 5. Search query
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    // 6. Pagination & Display limit
    private val _displayLimit = MutableStateFlow(20)
    val displayLimit = _displayLimit.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    val classes: StateFlow<List<ClassRoom>> = repository.getClassRooms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val students: StateFlow<List<Student>> = repository.getStudents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val rawNotifications: StateFlow<List<Notification>> = repository.getNotifications(currentUid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadCount: StateFlow<Int> = rawNotifications.map { list ->
        list.count { !it.isRead }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val tabCounts: StateFlow<NotificationTabCounts> = rawNotifications.map { list ->
        NotificationTabCounts(
            total = list.size,
            unread = list.count { !it.isRead },
            quranCount = list.count { it.sectionId == "quran" || it.title.contains("حلقة") || it.title.contains("قرآن") || it.title.contains("تسميع") },
            schoolCount = list.count { it.sectionId == "school" || it.title.contains("مدرسة") || it.title.contains("حكومية") },
            importantCount = list.count { it.priority == "HIGH" || it.priority == "URGENT" || it.type == NotificationType.RECURRENT_ABSENCE || it.type == NotificationType.STUDENT_FOLLOWUP_ALERT },
            remindersCount = list.count {
                it.type == NotificationType.REMINDER ||
                it.type == NotificationType.EXAM_REMINDER ||
                it.type == NotificationType.ASSIGNMENT_REMINDER ||
                it.type == NotificationType.QURAN_PLAN_REMINDER ||
                it.type == NotificationType.FOLLOW_UP
            },
            absenceCount = list.count { it.type == NotificationType.RECURRENT_ABSENCE },
            lowActivityCount = list.count { it.type == NotificationType.LOW_ACTIVITY },
            achievementCount = list.count { it.type == NotificationType.SPECIAL_ACHIEVEMENT || it.type == NotificationType.QURAN_ACHIEVEMENT },
            examCount = list.count { it.type == NotificationType.EXAM || it.type == NotificationType.NEW_EXAM || it.type == NotificationType.EXAM_RESULT || it.type == NotificationType.RESULT },
            assignmentCount = list.count { it.type == NotificationType.ASSIGNMENT || it.type == NotificationType.NEW_ASSIGNMENT || it.type == NotificationType.SUBMISSION_RECEIVED },
            announcementCount = list.count { it.type == NotificationType.NEW_ANNOUNCEMENT || it.type == NotificationType.ADMINISTRATIVE },
            reportCount = list.count { it.type == NotificationType.MONTHLY_REPORT },
            followUpCount = list.count { it.type == NotificationType.STUDENT_FOLLOWUP_ALERT || it.type == NotificationType.FOLLOW_UP },
            recitationCount = list.count { it.type == NotificationType.RECITATION || it.type == NotificationType.QURAN_RECITATION }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NotificationTabCounts())

    private val filterState = combine(
        _primaryTab,
        _readFilter,
        _categoryFilter,
        _timeFilter,
        _searchQuery
    ) { pt, rf, cf, tf, q ->
        NotificationFilterState(pt, rf, cf, tf, q)
    }

    private val allFilteredNotifications: StateFlow<List<Notification>> = combine(
        rawNotifications,
        filterState
    ) { list, filter ->
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val sevenDaysAgo = System.currentTimeMillis() - (7L * 24 * 60 * 60 * 1000)
        val thirtyDaysAgo = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000)

        list.filter { item ->
            // 1. Primary 5 tabs
            val matchesTab = when (filter.primaryTab) {
                "QURAN" -> item.sectionId == "quran" || item.title.contains("حلقة") || item.title.contains("قرآن") || item.title.contains("تسميع")
                "SCHOOL" -> item.sectionId == "school" || item.title.contains("مدرسة") || item.title.contains("حكومية")
                "IMPORTANT" -> item.priority == "HIGH" || item.priority == "URGENT" || item.type == NotificationType.RECURRENT_ABSENCE || item.type == NotificationType.STUDENT_FOLLOWUP_ALERT
                "REMINDERS" -> item.type == NotificationType.REMINDER ||
                        item.type == NotificationType.EXAM_REMINDER ||
                        item.type == NotificationType.ASSIGNMENT_REMINDER ||
                        item.type == NotificationType.QURAN_PLAN_REMINDER ||
                        item.type == NotificationType.FOLLOW_UP
                else -> true
            }

            // 2. Read filter
            val matchesRead = when (filter.readFilter) {
                "UNREAD" -> !item.isRead
                "READ" -> item.isRead
                else -> true
            }

            // 3. Category sub-filter
            val matchesCategory = when (filter.categoryFilter) {
                "ABSENCE" -> item.type == NotificationType.RECURRENT_ABSENCE || item.type == NotificationType.ATTENDANCE
                "LOW_ACTIVITY" -> item.type == NotificationType.LOW_ACTIVITY
                "ACHIEVEMENT" -> item.type == NotificationType.SPECIAL_ACHIEVEMENT || item.type == NotificationType.QURAN_ACHIEVEMENT
                "EXAM" -> item.type == NotificationType.EXAM || item.type == NotificationType.NEW_EXAM || item.type == NotificationType.EXAM_RESULT || item.type == NotificationType.RESULT
                "ASSIGNMENT" -> item.type == NotificationType.ASSIGNMENT || item.type == NotificationType.NEW_ASSIGNMENT || item.type == NotificationType.SUBMISSION_RECEIVED
                "ANNOUNCEMENT" -> item.type == NotificationType.NEW_ANNOUNCEMENT || item.type == NotificationType.ADMINISTRATIVE
                "REPORT" -> item.type == NotificationType.MONTHLY_REPORT
                "FOLLOW_UP" -> item.type == NotificationType.STUDENT_FOLLOWUP_ALERT || item.type == NotificationType.FOLLOW_UP
                "RECITATION" -> item.type == NotificationType.RECITATION || item.type == NotificationType.QURAN_RECITATION
                else -> true
            }

            // 4. Time filter
            val matchesTime = when (filter.timeFilter) {
                "TODAY" -> item.date == todayStr
                "WEEK" -> item.createdAt >= sevenDaysAgo
                "MONTH" -> item.createdAt >= thirtyDaysAgo
                "AUG_2026" -> item.date.startsWith("2026-08") || item.content.contains("أغسطس") || item.body.contains("أغسطس")
                else -> true
            }

            // 5. Search query
            val matchesQuery = filter.searchQuery.isBlank() ||
                    item.title.contains(filter.searchQuery, ignoreCase = true) ||
                    item.content.contains(filter.searchQuery, ignoreCase = true) ||
                    item.body.contains(filter.searchQuery, ignoreCase = true) ||
                    item.message.contains(filter.searchQuery, ignoreCase = true) ||
                    item.studentName.contains(filter.searchQuery, ignoreCase = true) ||
                    item.date.contains(filter.searchQuery, ignoreCase = true)

            matchesTab && matchesRead && matchesCategory && matchesTime && matchesQuery
        }.sortedWith(
            compareByDescending<Notification> { if (!it.isRead) 1 else 0 }
                .thenByDescending { if (it.priority == "HIGH" || it.priority == "URGENT") 1 else 0 }
                .thenByDescending { it.createdAt }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalFilteredCount: StateFlow<Int> = allFilteredNotifications.map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val notifications: StateFlow<List<Notification>> = combine(
        allFilteredNotifications,
        _displayLimit
    ) { list, limit ->
        list.take(limit)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hasMore: StateFlow<Boolean> = combine(
        allFilteredNotifications,
        _displayLimit
    ) { list, limit ->
        list.size > limit
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    init {
        refreshSmartAlerts()
    }

    fun refreshSmartAlerts() {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                SmartNotificationsEngine.generateAndSyncSmartNotifications(
                    repository = repository,
                    currentUserId = currentUid,
                    isTeacher = isTeacher,
                    activeStudentId = if (!isTeacher) currentUid else null
                )
            } catch (e: Exception) {
                // Ignore sync errors
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun setPrimaryTab(tab: String) {
        _primaryTab.value = tab
        _displayLimit.value = 20
    }

    fun setReadFilter(filter: String) {
        _readFilter.value = filter
        _displayLimit.value = 20
    }

    fun setCategoryFilter(category: String) {
        _categoryFilter.value = category
        _displayLimit.value = 20
    }

    fun setTimeFilter(time: String) {
        _timeFilter.value = time
        _displayLimit.value = 20
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        _displayLimit.value = 20
    }

    fun loadMore() {
        _displayLimit.value += 20
    }

    fun markAsRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationAsRead(id)
        }
    }

    fun markAllAsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsAsRead(currentUid)
        }
    }

    fun deleteNotification(id: String) {
        viewModelScope.launch {
            repository.deleteNotification(id)
        }
    }

    fun deleteAllRead() {
        viewModelScope.launch {
            repository.deleteAllReadNotifications(currentUid)
        }
    }

    fun sendCustomNotification(
        title: String,
        body: String,
        type: NotificationType,
        targetType: AnnouncementTargetType,
        targetId: String?,
        sectionId: String = "quran",
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            val teacherName = currentUser?.displayName?.removePrefix("TEACHER:") ?: "الأستاذ"
            repository.sendTargetedNotification(
                title = title,
                body = body,
                type = type,
                targetType = targetType,
                targetId = targetId,
                relatedType = "custom",
                relatedItemId = "",
                senderName = teacherName,
                sectionId = sectionId
            )
            onComplete()
        }
    }
}
