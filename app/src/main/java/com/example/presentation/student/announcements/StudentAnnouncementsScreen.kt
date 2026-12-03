package com.example.presentation.student.announcements

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.Announcement
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.CompactSearchIconButton
import com.example.ui.components.UnifiedExpandableSearchBar
import com.example.ui.components.PremiumCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentAnnouncementsScreen(
    viewModel: StudentAnnouncementsViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit
) {
    val announcements by viewModel.announcements.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedType by viewModel.selectedType.collectAsState()
    val readFilter by viewModel.readFilter.collectAsState()
    val priorityFilter by viewModel.priorityFilter.collectAsState()
    val unreadCount by viewModel.unreadCount.collectAsState()
    val currentStudentId by viewModel.studentId.collectAsState()

    var isSearchOpen by remember { mutableStateOf(searchQuery.isNotEmpty()) }
    var selectedAnnouncementForDialog by remember { mutableStateOf<Announcement?>(null) }

    // Dialog showing full announcement details and marking as read
    if (selectedAnnouncementForDialog != null) {
        val ann = selectedAnnouncementForDialog!!
        val isQuran = ann.isQuranAnnouncement
        val priorityColor = when (ann.priority.uppercase()) {
            "URGENT" -> Color(0xFFEF4444)
            "IMPORTANT" -> Color(0xFFF59E0B)
            else -> Color(0xFF10B981)
        }
        val priorityText = when (ann.priority.uppercase()) {
            "URGENT" -> "🚨 عاجل"
            "IMPORTANT" -> "⚡ مهم"
            else -> "ℹ️ عادي"
        }

        AlertDialog(
            onDismissRequest = { selectedAnnouncementForDialog = null },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ann.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { selectedAnnouncementForDialog = null }) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Badges row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Section Badge
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = if (isQuran) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = if (isQuran) "📖 حلقة ربيعة" else "🏫 المدرسة الحكومية",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isQuran) Color(0xFFD97706) else MaterialTheme.colorScheme.primary
                            )
                        }

                        // Priority Badge
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = priorityColor.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = priorityText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = priorityColor
                            )
                        }

                        // Type Badge
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = ann.type.ifBlank { "عام" },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Content
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = ann.effectiveBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(14.dp),
                            lineHeight = 22.sp
                        )
                    }

                    // Metadata
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "المعلم / الإدارة",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${ann.time} • ${ann.date}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { selectedAnnouncementForDialog = null },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("تم الفهم")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📢 لوحة الإعلانات والتنبيهات", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        if (unreadCount > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFEF4444)
                            ) {
                                Text(
                                    text = "$unreadCount جديد",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    CompactSearchIconButton(
                        onClick = { isSearchOpen = !isSearchOpen },
                        hasActiveQuery = searchQuery.isNotEmpty()
                    )
                    if (unreadCount > 0) {
                        TextButton(onClick = { viewModel.markAllAsRead() }) {
                            Text("تحديد الكل كمقروء", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search field (Zero space when closed)
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                UnifiedExpandableSearchBar(
                    visible = isSearchOpen,
                    query = searchQuery,
                    onQueryChange = { viewModel.setSearchQuery(it) },
                    onClose = {
                        isSearchOpen = false
                        viewModel.setSearchQuery("")
                    },
                    placeholder = "بحث في الإعلانات والتنبيهات..."
                )
            }

            // Filter Chips (Read status & Priority)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = readFilter == "ALL" && priorityFilter == "ALL",
                        onClick = {
                            viewModel.setReadFilter("ALL")
                            viewModel.setPriorityFilter("ALL")
                        },
                        label = { Text("الكل") }
                    )
                }
                item {
                    FilterChip(
                        selected = readFilter == "UNREAD",
                        onClick = { viewModel.setReadFilter(if (readFilter == "UNREAD") "ALL" else "UNREAD") },
                        label = { Text("🔴 غير مقروء ($unreadCount)") }
                    )
                }
                item {
                    FilterChip(
                        selected = readFilter == "READ",
                        onClick = { viewModel.setReadFilter(if (readFilter == "READ") "ALL" else "READ") },
                        label = { Text("🟢 مقروء") }
                    )
                }
                item {
                    FilterChip(
                        selected = priorityFilter == "URGENT",
                        onClick = { viewModel.setPriorityFilter(if (priorityFilter == "URGENT") "ALL" else "URGENT") },
                        label = { Text("🚨 عاجل") }
                    )
                }
                item {
                    FilterChip(
                        selected = priorityFilter == "IMPORTANT",
                        onClick = { viewModel.setPriorityFilter(if (priorityFilter == "IMPORTANT") "ALL" else "IMPORTANT") },
                        label = { Text("⚡ مهم") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (announcements.isEmpty()) {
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
                            imageVector = Icons.Default.Campaign,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(64.dp)
                        )
                        Text(
                            text = if (searchQuery.isNotBlank() || readFilter != "ALL" || priorityFilter != "ALL") {
                                "لا توجد إعلانات مطابقة لخيارات التصفية"
                            } else {
                                "لا توجد إعلانات منشورة لك حالياً"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                val pinned = announcements.filter { it.isPinned }
                val unpinned = announcements.filter { !it.isPinned }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (pinned.isNotEmpty()) {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.PushPin,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "إعلانات مثبتة (${pinned.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        items(pinned, key = { it.id }) { ann ->
                            val isRead = ann.isReadBy(currentStudentId)
                            StudentAnnouncementCardItem(
                                announcement = ann,
                                isRead = isRead,
                                onClick = {
                                    if (!isRead) {
                                        viewModel.markAnnouncementAsRead(ann.id)
                                    }
                                    selectedAnnouncementForDialog = ann
                                }
                            )
                        }
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }

                    if (unpinned.isNotEmpty()) {
                        if (pinned.isNotEmpty()) {
                            item {
                                Text(
                                    text = "جميع التنبيهات والإعلانات (${unpinned.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        items(unpinned, key = { it.id }) { ann ->
                            val isRead = ann.isReadBy(currentStudentId)
                            StudentAnnouncementCardItem(
                                announcement = ann,
                                isRead = isRead,
                                onClick = {
                                    if (!isRead) {
                                        viewModel.markAnnouncementAsRead(ann.id)
                                    }
                                    selectedAnnouncementForDialog = ann
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudentAnnouncementCardItem(
    announcement: Announcement,
    isRead: Boolean,
    onClick: () -> Unit
) {
    val isQuran = announcement.isQuranAnnouncement
    val priorityColor = when (announcement.priority.uppercase()) {
        "URGENT" -> Color(0xFFEF4444)
        "IMPORTANT" -> Color(0xFFF59E0B)
        else -> Color(0xFF10B981)
    }

    PremiumCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .then(
                if (!isRead) {
                    Modifier.border(
                        width = 1.5.dp,
                        color = priorityColor.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(16.dp)
                    )
                } else Modifier
            )
            .testTag("student_announcement_item_${announcement.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    // Unread glow indicator
                    if (!isRead) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(priorityColor, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    } else if (announcement.isPinned) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "مثبت",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    Text(
                        text = announcement.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (!isRead) FontWeight.ExtraBold else FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Badges
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Section
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .background(if (isQuran) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (isQuran) "📖 حلقة ربيعة" else "🏫 المدرسة",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isQuran) Color(0xFFD97706) else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Priority
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .background(priorityColor.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = when (announcement.priority.uppercase()) {
                                "URGENT" -> "🚨 عاجل"
                                "IMPORTANT" -> "⚡ مهم"
                                else -> "ℹ️ عادي"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = priorityColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = announcement.effectiveBody,
                style = MaterialTheme.typography.bodyMedium,
                color = if (!isRead) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isRead) Icons.Default.DoneAll else Icons.Default.MarkEmailUnread,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = if (isRead) Color(0xFF10B981) else priorityColor
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isRead) "تمت القراءة" else "جديد غير مقروء",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isRead) Color(0xFF10B981) else priorityColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = "${announcement.time} • ${announcement.date}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
