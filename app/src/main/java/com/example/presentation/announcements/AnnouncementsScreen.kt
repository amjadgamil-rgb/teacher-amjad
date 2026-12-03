package com.example.presentation.announcements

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
import com.example.domain.model.AnnouncementStatus
import com.example.domain.model.AnnouncementTargetType
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.CompactSearchIconButton
import com.example.ui.components.UnifiedExpandableSearchBar
import com.example.ui.components.PremiumCard
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnnouncementsScreen(
    viewModel: AnnouncementsViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit,
    onNavigateToAddEdit: (String?) -> Unit
) {
    val announcements by viewModel.filteredAnnouncements.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedSection by viewModel.selectedSection.collectAsState()
    val selectedStatus by viewModel.selectedStatus.collectAsState()
    val selectedTargetType by viewModel.selectedTargetType.collectAsState()
    val selectedPriority by viewModel.selectedPriority.collectAsState()
    val quranCount by viewModel.quranCount.collectAsState()
    val schoolCount by viewModel.schoolCount.collectAsState()
    val classes by viewModel.classes.collectAsState()
    val students by viewModel.students.collectAsState()

    var isSearchOpen by remember { mutableStateOf(searchQuery.isNotEmpty()) }
    var announcementToDelete by remember { mutableStateOf<Announcement?>(null) }
    var selectedAnnouncementForDetails by remember { mutableStateOf<Announcement?>(null) }

    // Delete Confirmation Dialog
    if (announcementToDelete != null) {
        AlertDialog(
            onDismissRequest = { announcementToDelete = null },
            icon = {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = { Text("حذف الإعلان", fontWeight = FontWeight.Bold) },
            text = { Text("هل أنت متأكد من رغبتك في حذف إعلان \"${announcementToDelete?.title}\" نهائياً؟") },
            confirmButton = {
                Button(
                    onClick = {
                        announcementToDelete?.let { viewModel.deleteAnnouncement(it.id) }
                        announcementToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("نعم، احذف الإعلان", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { announcementToDelete = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Details Dialog for Teacher
    if (selectedAnnouncementForDetails != null) {
        val ann = selectedAnnouncementForDetails!!
        val isQuran = ann.isQuranAnnouncement
        val sectionName = if (isQuran) "حلقة ربيعة بن كعب الأسلمي" else "المدرسة الحكومية"

        AlertDialog(
            onDismissRequest = { selectedAnnouncementForDetails = null },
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
                    IconButton(onClick = { selectedAnnouncementForDetails = null }) {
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
                        val priorityColor = when (ann.priority.uppercase()) {
                            "URGENT" -> Color(0xFFDC2626)
                            "IMPORTANT" -> Color(0xFFD97706)
                            else -> Color(0xFF16A34A)
                        }
                        val priorityText = when (ann.priority.uppercase()) {
                            "URGENT" -> "🚨 عاجل"
                            "IMPORTANT" -> "⚡ مهم"
                            else -> "ℹ️ عادي"
                        }
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = priorityColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = priorityText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = priorityColor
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
                            modifier = Modifier.padding(12.dp),
                            lineHeight = 22.sp
                        )
                    }

                    // Metadata
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "📅 تاريخ النشر: ${ann.date} ${ann.time}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "👁️ تمت قراءته بواسطة: ${ann.readCount} طالب",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = ann.id
                        selectedAnnouncementForDetails = null
                        onNavigateToAddEdit(id)
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تعديل الإعلان")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedAnnouncementForDetails = null }) {
                    Text("إغلاق")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("📢 إدارة الإعلانات والتنبيهات", fontWeight = FontWeight.Bold) },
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
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onNavigateToAddEdit(null) },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("add_announcement_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "إضافة إعلان")
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search Input (Zero vertical space when closed)
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                UnifiedExpandableSearchBar(
                    visible = isSearchOpen,
                    query = searchQuery,
                    onQueryChange = { viewModel.setSearchQuery(it) },
                    onClose = {
                        isSearchOpen = false
                        viewModel.setSearchQuery("")
                    },
                    placeholder = "بحث في الإعلانات..."
                )
            }

            // Section Tabs Header (الكل / حلقة ربيعة / المدرسة الحكومية)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // All Tab
                val isAll = selectedSection == "ALL"
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.selectSection("ALL") }
                        .testTag("tab_all_sections"),
                    color = if (isAll) MaterialTheme.colorScheme.primary else Color.Transparent
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "🌐 الكل",
                            fontWeight = if (isAll) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.sp,
                            color = if (isAll) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Quran Tab
                val isQuran = selectedSection == "quran"
                Surface(
                    modifier = Modifier
                        .weight(1.3f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.selectSection("quran") }
                        .testTag("tab_quran_section"),
                    color = if (isQuran) Color(0xFFD97706) else Color.Transparent
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "📖 حلقة ربيعة ($quranCount)",
                            fontWeight = if (isQuran) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.sp,
                            color = if (isQuran) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // School Tab
                val isSchool = selectedSection == "school"
                Surface(
                    modifier = Modifier
                        .weight(1.3f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.selectSection("school") }
                        .testTag("tab_school_section"),
                    color = if (isSchool) MaterialTheme.colorScheme.primary else Color.Transparent
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "🏫 المدرسة ($schoolCount)",
                            fontWeight = if (isSchool) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.sp,
                            color = if (isSchool) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Filter Chips
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedStatus == null && selectedPriority == "ALL",
                        onClick = {
                            viewModel.selectStatus(null)
                            viewModel.selectPriority("ALL")
                        },
                        label = { Text("جميع الحالات") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedStatus == AnnouncementStatus.PUBLISHED,
                        onClick = {
                            viewModel.selectStatus(if (selectedStatus == AnnouncementStatus.PUBLISHED) null else AnnouncementStatus.PUBLISHED)
                        },
                        label = { Text("منشور") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedStatus == AnnouncementStatus.DRAFT,
                        onClick = {
                            viewModel.selectStatus(if (selectedStatus == AnnouncementStatus.DRAFT) null else AnnouncementStatus.DRAFT)
                        },
                        label = { Text("مسودات") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedPriority == "URGENT",
                        onClick = {
                            viewModel.selectPriority(if (selectedPriority == "URGENT") "ALL" else "URGENT")
                        },
                        label = { Text("🚨 عاجل") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedPriority == "IMPORTANT",
                        onClick = {
                            viewModel.selectPriority(if (selectedPriority == "IMPORTANT") "ALL" else "IMPORTANT")
                        },
                        label = { Text("⚡ مهم") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (announcements.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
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
                            text = if (searchQuery.isNotBlank() || selectedStatus != null || selectedSection != "ALL" || selectedPriority != "ALL") {
                                "لا توجد إعلانات مطابقة للتصفية الحالية"
                            } else {
                                "لا توجد إعلانات منشأة حتى الآن"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { onNavigateToAddEdit(null) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("إنشاء إعلان جديد")
                        }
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
                                Icon(Icons.Default.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "إعلانات مثبتة (${pinned.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        items(pinned, key = { it.id }, contentType = { "announcement_card" }) { item ->
                            val className = classes.find { it.id == item.classId || it.id == item.targetId }?.name
                            val studentName = students.find { it.id == item.studentId || it.id == item.targetId }?.name

                            AnnouncementCard(
                                announcement = item,
                                targetDetailName = className ?: studentName,
                                onClick = { selectedAnnouncementForDetails = item },
                                onEdit = { onNavigateToAddEdit(item.id) },
                                onDelete = { announcementToDelete = item },
                                onPinToggle = { viewModel.togglePin(item) },
                                onPublish = { viewModel.publishDraft(item) },
                                onMoveToDraft = { viewModel.moveToDraft(item) }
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
                                    text = "باقي الإعلانات (${unpinned.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        items(unpinned, key = { it.id }, contentType = { "announcement_card" }) { item ->
                            val className = classes.find { it.id == item.classId || it.id == item.targetId }?.name
                            val studentName = students.find { it.id == item.studentId || it.id == item.targetId }?.name

                            AnnouncementCard(
                                announcement = item,
                                targetDetailName = className ?: studentName,
                                onClick = { selectedAnnouncementForDetails = item },
                                onEdit = { onNavigateToAddEdit(item.id) },
                                onDelete = { announcementToDelete = item },
                                onPinToggle = { viewModel.togglePin(item) },
                                onPublish = { viewModel.publishDraft(item) },
                                onMoveToDraft = { viewModel.moveToDraft(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnnouncementCard(
    announcement: Announcement,
    targetDetailName: String? = null,
    onClick: () -> Unit = {},
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPinToggle: () -> Unit,
    onPublish: () -> Unit = {},
    onMoveToDraft: () -> Unit = {}
) {
    var expanded by remember { mutableStateOf(false) }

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
            .testTag("announcement_card_${announcement.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header: Title, Pin Icon, Section & Priority Badges, Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (announcement.isPinned) {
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
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Section Badge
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

                        // Priority Badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(priorityColor.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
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

                        // Status Badge
                        val isPublished = announcement.status == AnnouncementStatus.PUBLISHED
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (isPublished) SuccessGreen.copy(alpha = 0.15f)
                                    else WarningAmber.copy(alpha = 0.15f)
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (isPublished) "منشور" else "مسودة",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isPublished) SuccessGreen else WarningAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Box {
                    IconButton(onClick = { expanded = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "خيارات")
                    }
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (announcement.isPinned) "إلغاء التثبيت" else "تثبيت في الأعلى") },
                            leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                            onClick = {
                                expanded = false
                                onPinToggle()
                            }
                        )
                        if (announcement.status == AnnouncementStatus.DRAFT) {
                            DropdownMenuItem(
                                text = { Text("نشر الإعلان الآن") },
                                leadingIcon = { Icon(Icons.Default.Campaign, contentDescription = null, tint = SuccessGreen) },
                                onClick = {
                                    expanded = false
                                    onPublish()
                                }
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text("تحويل إلى مسودة") },
                                leadingIcon = { Icon(Icons.Default.SaveAs, contentDescription = null, tint = WarningAmber) },
                                onClick = {
                                    expanded = false
                                    onMoveToDraft()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("تعديل") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = {
                                expanded = false
                                onEdit()
                            }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("حذف", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                expanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Announcement Content
            Text(
                text = announcement.effectiveBody,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Spacer(modifier = Modifier.height(8.dp))

            // Footer: Target, Read count, and Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val targetStr = when (announcement.targetType) {
                    AnnouncementTargetType.ALL_STUDENTS -> if (isQuran) "جميع طلاب الحلقة" else "جميع طلاب المدرسة"
                    AnnouncementTargetType.SPECIFIC_CLASS -> if (!targetDetailName.isNullOrBlank()) "فصل: $targetDetailName" else "فصل محدد"
                    AnnouncementTargetType.SPECIFIC_STUDENT -> {
                        val count = announcement.targetStudents.size
                        if (count > 1) "$count طلاب محددين" else if (!targetDetailName.isNullOrBlank()) "طالب: $targetDetailName" else "طالب محدد"
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = when (announcement.targetType) {
                            AnnouncementTargetType.ALL_STUDENTS -> Icons.Default.Groups
                            AnnouncementTargetType.SPECIFIC_CLASS -> Icons.Default.Class
                            AnnouncementTargetType.SPECIFIC_STUDENT -> Icons.Default.Person
                        },
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = targetStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Read receipt count
                    if (announcement.status == AnnouncementStatus.PUBLISHED) {
                        Text(
                            text = "👁️ ${announcement.readCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF38BDF8),
                            fontWeight = FontWeight.Bold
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
}
