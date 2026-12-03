package com.example.presentation.notifications

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.AnnouncementTargetType
import com.example.domain.model.ClassRoom
import com.example.domain.model.Notification
import com.example.domain.model.NotificationType
import com.example.domain.model.Student
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.AppDesignTokens
import com.example.ui.components.CompactSearchIconButton
import com.example.ui.components.PremiumCard
import com.example.ui.components.ProfessionalSettingsButton
import com.example.ui.components.ShimmerListLoading
import com.example.ui.components.UnifiedExpandableSearchBar
import com.example.ui.components.rememberHapticPerformer
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    viewModel: NotificationsViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToSettings: () -> Unit = {},
    onNavigateToAssignment: (String) -> Unit = {},
    onNavigateToExam: (String) -> Unit = {},
    onNavigateToResult: (String) -> Unit = {},
    onNavigateToAnnouncement: () -> Unit = {},
    onNavigateToQuran: () -> Unit = {},
    onNavigateToStudent: (String) -> Unit = {},
    onNavigateToAttendance: () -> Unit = {},
    onNavigateToSubmissions: (String) -> Unit = {},
    onNavigateToMonthlyReports: () -> Unit = {}
) {
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadCount.collectAsStateWithLifecycle()
    val tabCounts by viewModel.tabCounts.collectAsStateWithLifecycle()
    val primaryTab by viewModel.primaryTab.collectAsStateWithLifecycle()
    val readFilter by viewModel.readFilter.collectAsStateWithLifecycle()
    val categoryFilter by viewModel.categoryFilter.collectAsStateWithLifecycle()
    val timeFilter by viewModel.timeFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val totalFilteredCount by viewModel.totalFilteredCount.collectAsStateWithLifecycle()
    val hasMore by viewModel.hasMore.collectAsStateWithLifecycle()
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val haptic = rememberHapticPerformer()
    val pendingDeleteIds = remember { mutableStateListOf<String>() }
    val visibleNotifications = remember(notifications, pendingDeleteIds.toList()) {
        notifications.filterNot { it.id in pendingDeleteIds }
    }

    var notificationToDelete by remember { mutableStateOf<String?>(null) }
    var isSearchOpen by remember { mutableStateOf(searchQuery.isNotEmpty()) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }
    var showMarkAllReadDialog by remember { mutableStateOf(false) }
    var showCreateNotificationDialog by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf("ALL") }
    var selectedNotificationForDetail by remember { mutableStateOf<Notification?>(null) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Surface(
                    color = SurfaceWhite,
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    onClick = onNavigateBack,
                                    shape = RoundedCornerShape(12.dp),
                                    color = SurfaceSubtle,
                                    border = BorderStroke(1.dp, OutlineBorder),
                                    modifier = Modifier
                                        .size(42.dp)
                                        .testTag("notification_back_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "رجوع",
                                            tint = TextPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "الإشعارات",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )
                                        if (unreadCount > 0) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(50.dp),
                                                color = ErrorContainer,
                                                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.35f))
                                            ) {
                                                Text(
                                                    text = "$unreadCount جديدة",
                                                    color = ErrorRed,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (unreadCount > 0) {
                                    Surface(
                                        onClick = { showMarkAllReadDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        color = SuccessContainer,
                                        border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.35f)),
                                        modifier = Modifier.testTag("mark_all_read_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.DoneAll,
                                                contentDescription = null,
                                                tint = SuccessGreen,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "قراءة الكل",
                                                color = TextPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                CompactSearchIconButton(
                                    onClick = { isSearchOpen = !isSearchOpen },
                                    hasActiveQuery = searchQuery.isNotEmpty()
                                )

                                Surface(
                                    onClick = { viewModel.refreshSmartAlerts() },
                                    shape = RoundedCornerShape(12.dp),
                                    color = SurfaceSubtle,
                                    border = BorderStroke(1.dp, OutlineBorder),
                                    modifier = Modifier
                                        .size(42.dp)
                                        .testTag("refresh_notifications_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (isRefreshing) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = "تحديث",
                                                tint = TextPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                ProfessionalSettingsButton(
                                    onClick = onNavigateToSettings,
                                    icon = Icons.Default.Settings,
                                    contentDescription = "إعدادات الإشعارات",
                                    testTag = "notification_settings_button"
                                )
                            }
                        }
                        HorizontalDivider(color = OutlineBorder, thickness = 1.dp)
                    }
                }
            },
            floatingActionButton = {
                if (viewModel.isTeacher) {
                    ExtendedFloatingActionButton(
                        onClick = { showCreateNotificationDialog = true },
                        icon = { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null) },
                        text = { Text("إرسال تنبيه مخصص", fontWeight = FontWeight.Bold) },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                        modifier = Modifier.testTag("fab_send_notification")
                    )
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Search field (ZERO vertical space when closed)
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    UnifiedExpandableSearchBar(
                        visible = isSearchOpen,
                        query = searchQuery,
                        onQueryChange = { viewModel.setSearchQuery(it) },
                        onClose = {
                            isSearchOpen = false
                            viewModel.setSearchQuery("")
                        },
                        placeholder = "ابحث في الإشعارات والتنبيهات..."
                    )
                }

                // Single Horizontal Scrollable Filter Chips Row
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val filters = listOf(
                        Triple("ALL", "الكل (${tabCounts.total})", Icons.Default.AllInclusive),
                        Triple("UNREAD", "غير المقروءة (${tabCounts.unread})", Icons.Default.MarkEmailUnread),
                        Triple("ANNOUNCEMENT", "عام (${tabCounts.announcementCount})", Icons.Default.Campaign),
                        Triple("ALERTS", "تنبيهات (${tabCounts.importantCount})", Icons.Default.WarningAmber),
                        Triple("EXAM", "اختبارات (${tabCounts.examCount})", Icons.Default.Quiz),
                        Triple("ASSIGNMENT", "واجبات (${tabCounts.assignmentCount})", Icons.Default.Assignment)
                    )

                    items(filters) { (id, label, icon) ->
                        val isSelected = selectedFilter == id
                        Surface(
                            onClick = {
                                selectedFilter = id
                                when (id) {
                                    "ALL" -> {
                                        viewModel.setPrimaryTab("ALL")
                                        viewModel.setReadFilter("ALL")
                                        viewModel.setCategoryFilter("ALL")
                                    }
                                    "UNREAD" -> {
                                        viewModel.setPrimaryTab("ALL")
                                        viewModel.setReadFilter("UNREAD")
                                        viewModel.setCategoryFilter("ALL")
                                    }
                                    "ANNOUNCEMENT" -> {
                                        viewModel.setPrimaryTab("ALL")
                                        viewModel.setReadFilter("ALL")
                                        viewModel.setCategoryFilter("ANNOUNCEMENT")
                                    }
                                    "ALERTS" -> {
                                        viewModel.setPrimaryTab("IMPORTANT")
                                        viewModel.setReadFilter("ALL")
                                        viewModel.setCategoryFilter("ALL")
                                    }
                                    "EXAM" -> {
                                        viewModel.setPrimaryTab("ALL")
                                        viewModel.setReadFilter("ALL")
                                        viewModel.setCategoryFilter("EXAM")
                                    }
                                    "ASSIGNMENT" -> {
                                        viewModel.setPrimaryTab("ALL")
                                        viewModel.setReadFilter("ALL")
                                        viewModel.setCategoryFilter("ASSIGNMENT")
                                    }
                                }
                            },
                            shape = RoundedCornerShape(50.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else SurfaceWhite,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else OutlineBorder
                            ),
                            modifier = Modifier.testTag("filter_$id")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (isSelected) Color.White else TextSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else TextPrimary
                                )
                            }
                        }
                    }
                }

                // Notification List with Pull-to-Refresh, Shimmer, & Undo Delete
                if (visibleNotifications.isEmpty() && isRefreshing) {
                    ShimmerListLoading(
                        itemCount = 5,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                } else if (visibleNotifications.isEmpty()) {
                    PullToRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = {
                            haptic.tap()
                            viewModel.refreshSmartAlerts()
                        },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsNone,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(56.dp)
                                )
                                Text(
                                    text = if (searchQuery.isNotBlank()) "لا توجد نتائج مطابقة لبحثك"
                                    else if (selectedFilter == "UNREAD") "لا توجد إشعارات جديدة غير مقروءة"
                                    else "لا توجد إشعارات في هذا التصنيف",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    PullToRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = {
                            haptic.tap()
                            viewModel.refreshSmartAlerts()
                        },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(visibleNotifications, key = { it.id }) { notification ->
                                NotificationCard(
                                    notification = notification,
                                    onClick = {
                                        if (!notification.isRead) {
                                            viewModel.markAsRead(notification.id)
                                        }
                                        selectedNotificationForDetail = notification
                                    },
                                    onToggleRead = {
                                        haptic.tap()
                                        viewModel.markAsRead(notification.id)
                                    },
                                    onDelete = {
                                        haptic.warning()
                                        val idToRemove = notification.id
                                        pendingDeleteIds.add(idToRemove)
                                        coroutineScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            val result = snackbarHostState.showSnackbar(
                                                message = "تم حذف الإشعار",
                                                actionLabel = "تراجع",
                                                duration = SnackbarDuration.Short
                                            )
                                            if (result == SnackbarResult.ActionPerformed) {
                                                haptic.tap()
                                                pendingDeleteIds.remove(idToRemove)
                                            } else {
                                                viewModel.deleteNotification(idToRemove)
                                                pendingDeleteIds.remove(idToRemove)
                                            }
                                        }
                                    }
                                )
                            }

                            if (hasMore) {
                                item(key = "load_more_notifications") {
                                    OutlinedButton(
                                        onClick = {
                                            haptic.tap()
                                            viewModel.loadMore()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp)
                                            .testTag("load_more_notifications_button"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.ExpandMore, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("عرض المزيد من التنبيهات (معروض ${visibleNotifications.size} من أصل $totalFilteredCount)")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateNotificationDialog) {
        CreateNotificationDialog(
            classes = classes,
            students = students,
            onDismiss = { showCreateNotificationDialog = false },
            onSend = { title: String, body: String, type: NotificationType, targetType: AnnouncementTargetType, targetId: String?, sectionId: String ->
                viewModel.sendCustomNotification(
                    title = title,
                    body = body,
                    type = type,
                    targetType = targetType,
                    targetId = targetId,
                    sectionId = sectionId,
                    onComplete = { showCreateNotificationDialog = false }
                )
            }
        )
    }

    if (notificationToDelete != null) {
        AlertDialog(
            onDismissRequest = { notificationToDelete = null },
            title = { Text("حذف الإشعار", fontWeight = FontWeight.Bold) },
            text = { Text("هل أنت متأكد من رغبتك في حذف هذا الإشعار نهائياً؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        notificationToDelete?.let { viewModel.deleteNotification(it) }
                        notificationToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(onClick = { notificationToDelete = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (showMarkAllReadDialog) {
        AlertDialog(
            onDismissRequest = { showMarkAllReadDialog = false },
            title = { Text("تحديد جميع الإشعارات كمقروءة", fontWeight = FontWeight.Bold) },
            text = { Text("هل أنت متأكد من تحديد جميع الإشعارات غير المقروءة كمقروءة الآن؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.markAllAsRead()
                        showMarkAllReadDialog = false
                    }
                ) {
                    Text("تحديد الكل", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showMarkAllReadDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (selectedNotificationForDetail != null) {
        val notif = selectedNotificationForDetail!!
        val (icon, iconColor) = getNotificationVisuals(notif.type)
        val catLabel = getNotificationCategoryLabel(notif.type)
        val fullText = notif.body.ifBlank { notif.content.ifBlank { notif.message } }

        AlertDialog(
            onDismissRequest = { selectedNotificationForDetail = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = SurfaceWhite,
            icon = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(26.dp))
                }
            },
            title = {
                Text(
                    text = notif.title.ifBlank { "تفاصيل الإشعار" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = iconColor.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = catLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = iconColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }

                        Text(
                            text = "${notif.time} • ${notif.date}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }

                    HorizontalDivider(color = OutlineBorder)

                    Text(
                        text = fullText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        lineHeight = 22.sp
                    )

                    if (notif.sender.isNotBlank()) {
                        Text(
                            text = "المرسل: ${notif.sender}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                val targetRef: String = notif.referenceId.ifBlank {
                    (notif.relatedItemId ?: notif.relatedId) ?: ""
                }
                val hasAction = targetRef.isNotBlank() || notif.type == NotificationType.MONTHLY_REPORT || notif.type == NotificationType.ATTENDANCE || notif.type == NotificationType.NEW_ANNOUNCEMENT

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hasAction) {
                        Button(
                            onClick = {
                                val currentNotif = notif
                                selectedNotificationForDetail = null
                                when (currentNotif.type) {
                                    NotificationType.MONTHLY_REPORT -> onNavigateToMonthlyReports()
                                    NotificationType.ASSIGNMENT, NotificationType.NEW_ASSIGNMENT, NotificationType.ASSIGNMENT_REMINDER -> {
                                        if (targetRef.isNotBlank()) onNavigateToAssignment(targetRef) else onNavigateToDetail(currentNotif.id)
                                    }
                                    NotificationType.EXAM, NotificationType.NEW_EXAM, NotificationType.EXAM_REMINDER -> {
                                        if (targetRef.isNotBlank()) onNavigateToExam(targetRef) else onNavigateToDetail(currentNotif.id)
                                    }
                                    NotificationType.RESULT, NotificationType.EXAM_RESULT -> {
                                        if (targetRef.isNotBlank()) onNavigateToResult(targetRef) else onNavigateToDetail(currentNotif.id)
                                    }
                                    NotificationType.ATTENDANCE -> onNavigateToAttendance()
                                    NotificationType.RECITATION, NotificationType.QURAN_RECITATION, NotificationType.QURAN_PLAN_REMINDER, NotificationType.QURAN_ACHIEVEMENT -> onNavigateToQuran()
                                    NotificationType.NEW_ANNOUNCEMENT -> onNavigateToAnnouncement()
                                    NotificationType.SUBMISSION_RECEIVED -> {
                                        if (currentNotif.relatedType == "exam" && targetRef.isNotBlank()) onNavigateToExam(targetRef)
                                        else if (targetRef.isNotBlank()) onNavigateToSubmissions(targetRef)
                                        else onNavigateToDetail(currentNotif.id)
                                    }
                                    NotificationType.RECURRENT_ABSENCE, NotificationType.LOW_ACTIVITY, NotificationType.SPECIAL_ACHIEVEMENT, NotificationType.STUDENT_FOLLOWUP_ALERT, NotificationType.FOLLOW_UP -> {
                                        if (currentNotif.studentId.isNotBlank()) onNavigateToStudent(currentNotif.studentId)
                                        else if (targetRef.isNotBlank()) onNavigateToStudent(targetRef)
                                        else onNavigateToDetail(currentNotif.id)
                                    }
                                    else -> onNavigateToDetail(currentNotif.id)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.White)
                        ) {
                            Text("فتح المحتوى", fontWeight = FontWeight.Bold)
                        }
                    }

                    TextButton(
                        onClick = {
                            notificationToDelete = notif.id
                            selectedNotificationForDetail = null
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = ErrorRed)
                    ) {
                        Text("حذف")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedNotificationForDetail = null }) {
                    Text("إغلاق", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
fun NotificationCard(
    notification: Notification,
    onClick: () -> Unit,
    onToggleRead: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToStudent: (String) -> Unit = {},
    onNavigateToReports: () -> Unit = {},
    onNavigateToExam: (String) -> Unit = {},
    onNavigateToAssignment: (String) -> Unit = {}
) {
    val (icon, iconColor) = getNotificationVisuals(notification.type)
    val isUnread = !notification.isRead
    val catLabel = getNotificationCategoryLabel(notification.type)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("notification_card_${notification.id}"),
        shape = RoundedCornerShape(16.dp),
        color = if (isUnread) PrimaryContainerTeal.copy(alpha = 0.32f) else SurfaceWhite,
        border = BorderStroke(
            1.dp,
            if (isUnread) iconColor.copy(alpha = 0.45f) else OutlineBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Right (in RTL): Category Icon in rounded 40.dp container
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Main column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Line 1: Title + Time
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notification.title.ifBlank { "إشعار جديد" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f, fill = false),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = notification.time.ifBlank { notification.date },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }

                // Line 2: Body text (max 2 lines with ellipsis)
                val contentText = notification.body.ifBlank {
                    notification.content.ifBlank { notification.message }
                }
                if (contentText.isNotBlank()) {
                    Text(
                        text = contentText,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 18.sp
                    )
                }

                // Line 3: Category Tag + unread dot + quick action icons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(AppDesignTokens.SmallCornerRadius),
                            color = iconColor.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = catLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = iconColor,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        if (notification.priority == "HIGH" || notification.priority == "URGENT") {
                            Surface(
                                shape = RoundedCornerShape(AppDesignTokens.SmallCornerRadius),
                                color = AppDesignTokens.RoseRed.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "تنبيه هام",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AppDesignTokens.RoseRed,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (notification.studentName.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(AppDesignTokens.SmallCornerRadius),
                                color = AppDesignTokens.Purple.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "👤 ${notification.studentName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AppDesignTokens.Purple,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (isUnread) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(iconColor)
                            )
                        }
                    }

                    // Quick action icons
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (isUnread) {
                            IconButton(
                                onClick = onToggleRead,
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    Icons.Default.Done,
                                    contentDescription = "تمييز كمقروء",
                                    tint = AppDesignTokens.EmeraldGreen,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "حذف الإشعار",
                                tint = TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun getNotificationCategoryLabel(type: NotificationType): String {
    return when (type) {
        NotificationType.RECURRENT_ABSENCE, NotificationType.ATTENDANCE -> "غياب"
        NotificationType.LOW_ACTIVITY -> "متابعة نشاط"
        NotificationType.SPECIAL_ACHIEVEMENT, NotificationType.QURAN_ACHIEVEMENT -> "إنجاز"
        NotificationType.MONTHLY_REPORT -> "تقرير شهري"
        NotificationType.FOLLOW_UP, NotificationType.STUDENT_FOLLOWUP_ALERT -> "تنبيه متابعة"
        NotificationType.ASSIGNMENT, NotificationType.NEW_ASSIGNMENT, NotificationType.ASSIGNMENT_REMINDER, NotificationType.SUBMISSION_RECEIVED -> "واجب"
        NotificationType.EXAM, NotificationType.NEW_EXAM, NotificationType.EXAM_REMINDER, NotificationType.EXAM_RESULT, NotificationType.RESULT -> "اختبار"
        NotificationType.RECITATION, NotificationType.QURAN_RECITATION -> "تسميع قرآن"
        NotificationType.REMINDER, NotificationType.QURAN_PLAN_REMINDER -> "تذكير"
        NotificationType.NEW_ANNOUNCEMENT, NotificationType.ADMINISTRATIVE -> "إعلان"
        NotificationType.SYSTEM -> "تنبيه عام"
    }
}

private fun getNotificationVisuals(type: NotificationType): Pair<ImageVector, Color> {
    return when (type) {
        NotificationType.RECURRENT_ABSENCE -> Icons.Default.PersonOff to Color(0xFFE53935)
        NotificationType.LOW_ACTIVITY -> Icons.Default.TrendingDown to Color(0xFFFFA000)
        NotificationType.SPECIAL_ACHIEVEMENT -> Icons.Default.WorkspacePremium to Color(0xFF43A047)
        NotificationType.MONTHLY_REPORT -> Icons.Default.Assessment to Color(0xFF1E88E5)
        NotificationType.FOLLOW_UP, NotificationType.STUDENT_FOLLOWUP_ALERT -> Icons.Default.WarningAmber to Color(0xFFFF7043)
        NotificationType.ASSIGNMENT, NotificationType.NEW_ASSIGNMENT -> Icons.Default.Book to Color(0xFF9C27B0)
        NotificationType.EXAM, NotificationType.NEW_EXAM -> Icons.Default.Assignment to Color(0xFF29B6F6)
        NotificationType.RESULT, NotificationType.EXAM_RESULT -> Icons.Default.EmojiEvents to SuccessGreen
        NotificationType.ATTENDANCE -> Icons.Default.CoPresent to Color(0xFFFF5252)
        NotificationType.RECITATION, NotificationType.QURAN_RECITATION -> Icons.Default.MenuBook to Color(0xFF0F766E)
        NotificationType.REMINDER, NotificationType.EXAM_REMINDER, NotificationType.ASSIGNMENT_REMINDER -> Icons.Default.Schedule to WarningAmber
        NotificationType.NEW_ANNOUNCEMENT -> Icons.Default.Campaign to Color(0xFF0284C7)
        NotificationType.QURAN_PLAN_REMINDER -> Icons.Default.MenuBook to Color(0xFF7C3AED)
        NotificationType.QURAN_ACHIEVEMENT -> Icons.Default.EmojiEvents to Color(0xFFD97706)
        NotificationType.SUBMISSION_RECEIVED -> Icons.Default.CloudDone to Color(0xFF4CAF50)
        NotificationType.SYSTEM, NotificationType.ADMINISTRATIVE -> Icons.Default.Notifications to Color(0xFF78909C)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateNotificationDialog(
    classes: List<ClassRoom>,
    students: List<Student>,
    onDismiss: () -> Unit,
    onSend: (title: String, body: String, type: NotificationType, targetType: AnnouncementTargetType, targetId: String?, sectionId: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var selectedSectionId by remember { mutableStateOf("quran") }
    var selectedType by remember { mutableStateOf(NotificationType.SYSTEM) }
    var targetType by remember { mutableStateOf(AnnouncementTargetType.ALL_STUDENTS) }
    var selectedClassId by remember { mutableStateOf(classes.firstOrNull()?.id ?: "") }
    var selectedStudentId by remember { mutableStateOf(students.firstOrNull()?.id ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = SurfaceWhite,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("إرسال تنبيه مخصص للطلاب", fontWeight = FontWeight.Bold, color = TextPrimary)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Section Selection (Quran / School)
                Text("القسم / المسار:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedSectionId == "quran",
                            onClick = { selectedSectionId = "quran" },
                            label = { Text("📖 حلقة القرآن") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedSectionId == "school",
                            onClick = { selectedSectionId = "school" },
                            label = { Text("🏫 المدرسة") }
                        )
                    }
                }

                // Title
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان التنبيه") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                // Message Body
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("نص الرسالة / التنبيه") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5
                )

                // Type selection
                Text("نوع التنبيه:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val types = listOf(
                        NotificationType.SYSTEM to "تنبيه عام",
                        NotificationType.REMINDER to "تذكير",
                        NotificationType.ASSIGNMENT to "واجب",
                        NotificationType.EXAM to "اختبار",
                        NotificationType.RECITATION to "تسميع"
                    )
                    items(types) { (t, label) ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(label) }
                        )
                    }
                }

                // Target Group Selection
                Text("الفئة المستهدفة:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = targetType == AnnouncementTargetType.ALL_STUDENTS,
                            onClick = { targetType = AnnouncementTargetType.ALL_STUDENTS },
                            label = { Text("جميع الطلاب") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = targetType == AnnouncementTargetType.SPECIFIC_CLASS,
                            onClick = { targetType = AnnouncementTargetType.SPECIFIC_CLASS },
                            label = { Text("فصل محدد") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = targetType == AnnouncementTargetType.SPECIFIC_STUDENT,
                            onClick = { targetType = AnnouncementTargetType.SPECIFIC_STUDENT },
                            label = { Text("طالب محدد") }
                        )
                    }
                }

                if (targetType == AnnouncementTargetType.SPECIFIC_CLASS && classes.isNotEmpty()) {
                    Text("اختر الفصل:", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(classes) { c ->
                            FilterChip(
                                selected = selectedClassId == c.id,
                                onClick = { selectedClassId = c.id },
                                label = { Text(c.name) }
                            )
                        }
                    }
                }

                if (targetType == AnnouncementTargetType.SPECIFIC_STUDENT && students.isNotEmpty()) {
                    Text("اختر الطالب:", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(students.take(15)) { s ->
                            FilterChip(
                                selected = selectedStudentId == s.id,
                                onClick = { selectedStudentId = s.id },
                                label = { Text(s.name) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val targetId = when (targetType) {
                        AnnouncementTargetType.ALL_STUDENTS -> null
                        AnnouncementTargetType.SPECIFIC_CLASS -> selectedClassId
                        AnnouncementTargetType.SPECIFIC_STUDENT -> selectedStudentId
                    }
                    onSend(title, body, selectedType, targetType, targetId, selectedSectionId)
                },
                enabled = title.isNotBlank() && body.isNotBlank()
            ) {
                Text("إرسال الآن")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}
