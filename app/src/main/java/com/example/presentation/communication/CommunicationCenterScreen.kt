package com.example.presentation.communication

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.domain.model.*
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.CompactSearchIconButton
import com.example.ui.components.UnifiedExpandableSearchBar
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunicationCenterScreen(
    viewModel: CommunicationViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit = {},
    onNavigateToConversation: (String, String) -> Unit = { _, _ -> },
    onNavigateToStudentDetail: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val selectedCategoryFilter by viewModel.selectedCategoryFilter.collectAsState()
    val availableStudents by viewModel.availableStudents.collectAsState()
    val activeSection by viewModel.activeSection.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()
    val isSending by viewModel.isSending.collectAsState()

    var isSearchOpen by remember { mutableStateOf(searchQuery.isNotEmpty()) }
    var showNewMessageDialog by remember { mutableStateOf(false) }
    var showBroadcastDialog by remember { mutableStateOf(false) }
    var showSmartTemplatesDialog by remember { mutableStateOf(false) }
    var selectedTemplateForDraft by remember { mutableStateOf<SmartMessageTemplate?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToast()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "مركز التواصل والرسائل",
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontSize = 20.sp
                            )
                            Surface(
                                color = if (activeSection.id == "quran") SuccessContainer else InfoContainer,
                                shape = RoundedCornerShape(50.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (activeSection.id == "quran") SuccessGreen.copy(alpha = 0.35f) else InfoBlue.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = if (activeSection.id == "quran") "حلقة القرآن" else "المدرسة",
                                    color = if (activeSection.id == "quran") SuccessGreen else InfoBlue,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "تواصل مباشر وفوري مع الطلاب وأولياء الأمور",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    CompactSearchIconButton(
                        onClick = { isSearchOpen = !isSearchOpen },
                        hasActiveQuery = searchQuery.isNotEmpty()
                    )
                    IconButton(
                        onClick = { showBroadcastDialog = true },
                        modifier = Modifier.testTag("broadcast_message_button")
                    ) {
                        Icon(
                            Icons.Default.Campaign,
                            contentDescription = "رسالة جماعية",
                            tint = SecondaryAmber
                        )
                    }
                    IconButton(
                        onClick = { showSmartTemplatesDialog = true },
                        modifier = Modifier.testTag("smart_templates_button")
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = "قوالب ذكية",
                            tint = AccentPurple
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceWhite
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showNewMessageDialog = true },
                containerColor = PrimaryTeal,
                contentColor = OnPrimaryWhite,
                shape = RoundedCornerShape(16.dp),
                icon = { Icon(Icons.Default.AddComment, contentDescription = null) },
                text = { Text("رسالة جديدة", fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("new_message_fab")
            )
        },
        containerColor = BackgroundLight
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search and Fast Stats Header
            SearchAndQuickStatsSection(
                isSearchOpen = isSearchOpen,
                searchQuery = searchQuery,
                onSearchQueryChanged = viewModel::onSearchQueryChanged,
                onCloseSearch = {
                    isSearchOpen = false
                    viewModel.onSearchQueryChanged("")
                },
                uiState = uiState,
                onOpenBroadcast = { showBroadcastDialog = true },
                onOpenTemplates = { showSmartTemplatesDialog = true }
            )

            // Horizontal Filter Tabs
            FilterTabsSection(
                selectedTab = selectedTab,
                onSelectTab = viewModel::onSelectTab,
                selectedCategory = selectedCategoryFilter,
                onSelectCategory = viewModel::onSelectCategoryFilter
            )

            // Content List
            when (val state = uiState) {
                is CommunicationUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PrimaryTeal)
                    }
                }
                is CommunicationUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.message,
                            color = ErrorRed,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                is CommunicationUiState.Success -> {
                    if (state.conversations.isEmpty()) {
                        EmptyConversationsView(
                            searchQuery = searchQuery,
                            onStartNewMessage = { showNewMessageDialog = true }
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(top = 12.dp, bottom = 88.dp)
                        ) {
                            items(
                                items = state.conversations,
                                key = { it.conversationId }
                            ) { conversation ->
                                ConversationItemCard(
                                    conversation = conversation,
                                    onClick = {
                                        viewModel.markConversationAsRead(conversation.conversationId)
                                        onNavigateToConversation(conversation.conversationId, conversation.studentId)
                                    },
                                    onTogglePin = {
                                        viewModel.togglePinConversation(conversation.conversationId, conversation.isPinned)
                                    },
                                    onToggleArchive = {
                                        viewModel.toggleArchiveConversation(conversation.conversationId, conversation.isArchived)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }

    // New Message Dialog
    if (showNewMessageDialog) {
        NewMessageDialog(
            students = availableStudents,
            initialTemplate = selectedTemplateForDraft,
            isSending = isSending,
            onDismiss = {
                showNewMessageDialog = false
                selectedTemplateForDraft = null
            },
            onSendMessage = { student, title, body, cat, priority ->
                viewModel.sendMessage(
                    student = student,
                    title = title,
                    body = body,
                    category = cat,
                    priority = priority,
                    onSuccess = { convId ->
                        showNewMessageDialog = false
                        selectedTemplateForDraft = null
                        onNavigateToConversation(convId, student.id)
                    }
                )
            }
        )
    }

    // Broadcast Message Dialog
    if (showBroadcastDialog) {
        BroadcastMessageDialog(
            studentsCount = availableStudents.size,
            isSending = isSending,
            activeSectionName = if (activeSection.id == "quran") "طلاب حلقة القرآن الكريم" else "طلاب المدرسة الحكومية",
            onDismiss = { showBroadcastDialog = false },
            onSendBroadcast = { title, body, cat, priority ->
                viewModel.broadcastMessageToAllStudents(
                    title = title,
                    body = body,
                    category = cat,
                    priority = priority,
                    onComplete = {
                        showBroadcastDialog = false
                    }
                )
            }
        )
    }

    // Smart Templates Dialog
    if (showSmartTemplatesDialog) {
        SmartTemplatesModalSheet(
            templates = viewModel.getTemplatesForCurrentSection(),
            onDismiss = { showSmartTemplatesDialog = false },
            onSelectTemplate = { template ->
                selectedTemplateForDraft = template
                showSmartTemplatesDialog = false
                showNewMessageDialog = true
            }
        )
    }
}

@Composable
private fun SearchAndQuickStatsSection(
    isSearchOpen: Boolean,
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    onCloseSearch: () -> Unit,
    uiState: CommunicationUiState,
    onOpenBroadcast: () -> Unit,
    onOpenTemplates: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceWhite)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Expandable search bar (Zero vertical space when closed)
        UnifiedExpandableSearchBar(
            visible = isSearchOpen,
            query = searchQuery,
            onQueryChange = onSearchQueryChanged,
            onClose = onCloseSearch,
            placeholder = "بحث باسم الطالب، الرسالة، أو الفصل..."
        )

        // KPI Summary cards
        val unreadCount = (uiState as? CommunicationUiState.Success)?.unreadTotalCount ?: 0
        val totalCount = (uiState as? CommunicationUiState.Success)?.conversations?.size ?: 0

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                color = SurfaceSubtle,
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(PrimaryContainerTeal),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Forum, contentDescription = null, tint = PrimaryTeal, modifier = Modifier.size(18.dp))
                    }
                    Column {
                        Text(text = "المحادثات", fontSize = 11.sp, color = TextSecondary)
                        Text(text = "$totalCount محادثة", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                }
            }

            Surface(
                modifier = Modifier.weight(1f),
                color = if (unreadCount > 0) ErrorContainer else SurfaceSubtle,
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, if (unreadCount > 0) ErrorRed.copy(alpha = 0.35f) else OutlineBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (unreadCount > 0) ErrorRed.copy(alpha = 0.16f) else SuccessContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (unreadCount > 0) Icons.Default.MarkChatUnread else Icons.Default.DoneAll,
                            contentDescription = null,
                            tint = if (unreadCount > 0) ErrorRed else SuccessGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(text = "غير مقروء", fontSize = 11.sp, color = TextSecondary)
                        Text(
                            text = if (unreadCount > 0) "$unreadCount جديد" else "الكل مقروء",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (unreadCount > 0) ErrorRed else SuccessGreen
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterTabsSection(
    selectedTab: CommunicationFilterTab,
    onSelectTab: (CommunicationFilterTab) -> Unit,
    selectedCategory: MessageCategory?,
    onSelectCategory: (MessageCategory?) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceWhite)
            .padding(bottom = 10.dp)
    ) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(CommunicationFilterTab.values()) { tab ->
                val isSelected = selectedTab == tab
                Surface(
                    onClick = { onSelectTab(tab) },
                    shape = RoundedCornerShape(50.dp),
                    color = if (isSelected) PrimaryTeal else SurfaceWhite,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isSelected) PrimaryTeal else OutlineBorder
                    )
                ) {
                    Text(
                        text = tab.title,
                        color = if (isSelected) OnPrimaryWhite else TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }
        HorizontalDivider(color = OutlineBorder, modifier = Modifier.padding(top = 10.dp))
    }
}

@Composable
private fun ConversationItemCard(
    conversation: ConversationSummary,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit
) {
    val hasUnread = conversation.unreadCountForTeacher > 0
    val timeFormatted = remember(conversation.lastMessageTime) {
        if (conversation.lastMessageTime == 0L) ""
        else {
            try {
                val sdf = SimpleDateFormat("h:mm a", Locale("ar"))
                sdf.format(Date(conversation.lastMessageTime))
            } catch (e: Exception) { "" }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("conversation_card_${conversation.studentId}"),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (conversation.isPinned) SecondaryAmber.copy(alpha = 0.6f)
            else if (hasUnread) PrimaryTeal.copy(alpha = 0.5f)
            else OutlineBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Student Avatar with category badge
            Box(
                modifier = Modifier.size(48.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(PrimaryTeal),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = conversation.studentName.take(1).ifBlank { "ط" },
                        color = OnPrimaryWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Category icon overlay
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(SurfaceWhite)
                        .border(1.dp, OutlineBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = conversation.lastMessageCategory.iconEmoji,
                        fontSize = 10.sp
                    )
                }
            }

            // Main Details
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = conversation.studentName,
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.SemiBold
                        )
                        if (conversation.isPinned) {
                            Icon(
                                Icons.Default.PushPin,
                                contentDescription = "مثبت",
                                tint = SecondaryAmber,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Text(
                        text = timeFormatted,
                        color = if (hasUnread) PrimaryTeal else TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.Normal
                    )
                }

                if (conversation.studentGrade.isNotBlank()) {
                    Text(
                        text = conversation.studentGrade,
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = conversation.lastMessageText.ifBlank { "بدء المحادثة..." },
                        color = if (hasUnread) TextPrimary else TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = if (hasUnread) FontWeight.Medium else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (hasUnread) {
                        Box(
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .clip(CircleShape)
                                .background(PrimaryTeal)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${conversation.unreadCountForTeacher}",
                                color = OnPrimaryWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Pin / Archive Action Menu
            IconButton(
                onClick = onTogglePin,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    if (conversation.isPinned) Icons.Default.PushPin else Icons.Default.BookmarkBorder,
                    contentDescription = "تثبيت",
                    tint = if (conversation.isPinned) SecondaryAmber else TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyConversationsView(
    searchQuery: String,
    onStartNewMessage: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(PrimaryContainerTeal),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.ChatBubbleOutline,
                contentDescription = null,
                tint = PrimaryTeal,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = if (searchQuery.isNotBlank()) "لا توجد نتائج مطابقة للبحث" else "لا توجد محادثات نشطة حالياً",
            color = TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (searchQuery.isNotBlank()) "جرب البحث باسم آخر أو بكلمة مفتاحية مختلفة" else "ابدأ محادثة مباشرة أو أرسل تنبيهاً ذكياً لأحد الطلاب",
            color = TextSecondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onStartNewMessage,
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = OnPrimaryWhite),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.AddComment, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("إرسال رسالة جديدة", fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewMessageDialog(
    students: List<Student>,
    initialTemplate: SmartMessageTemplate?,
    isSending: Boolean,
    onDismiss: () -> Unit,
    onSendMessage: (Student, String, String, MessageCategory, MessagePriority) -> Unit
) {
    var selectedStudent by remember { mutableStateOf<Student?>(students.firstOrNull()) }
    var title by remember { mutableStateOf(initialTemplate?.title ?: "") }
    var body by remember { mutableStateOf(initialTemplate?.templateBody ?: "") }
    var selectedCategory by remember { mutableStateOf(initialTemplate?.category ?: MessageCategory.GENERAL) }
    var selectedPriority by remember { mutableStateOf(initialTemplate?.defaultPriority ?: MessagePriority.NORMAL) }
    var expandedStudentDropdown by remember { mutableStateOf(false) }

    // Replace placeholders if initial student exists
    LaunchedEffect(selectedStudent, initialTemplate) {
        if (selectedStudent != null && initialTemplate != null) {
            body = initialTemplate.templateBody
                .replace("{studentName}", selectedStudent?.name ?: "")
                .replace("{surahName}", "المقرر")
                .replace("{subjectName}", "المادة")
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(24.dp),
            color = SurfaceWhite,
            border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "إرسال رسالة مباشرة",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = TextSecondary)
                    }
                }

                // Student Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("اختر الطالب المستلم:", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    ExposedDropdownMenuBox(
                        expanded = expandedStudentDropdown,
                        onExpandedChange = { expandedStudentDropdown = it }
                    ) {
                        OutlinedTextField(
                            value = selectedStudent?.let { "${it.name} (${it.classRoom})" } ?: "اختر طالباً...",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedStudentDropdown) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = SurfaceWhite,
                                unfocusedContainerColor = SurfaceSubtle,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = PrimaryTeal,
                                unfocusedBorderColor = OutlineBorder
                            )
                        )
                        ExposedDropdownMenu(
                            expanded = expandedStudentDropdown,
                            onDismissRequest = { expandedStudentDropdown = false },
                            modifier = Modifier.background(SurfaceWhite)
                        ) {
                            students.forEach { student ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(student.name, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                            Text(student.classRoom, color = TextSecondary, fontSize = 11.sp)
                                        }
                                    },
                                    onClick = {
                                        selectedStudent = student
                                        expandedStudentDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Category Selection
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("نوع الرسالة والتصنيف:", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(MessageCategory.values()) { cat ->
                            val isSel = selectedCategory == cat
                            Surface(
                                onClick = { selectedCategory = cat },
                                shape = RoundedCornerShape(50.dp),
                                color = if (isSel) PrimaryTeal else SurfaceSubtle,
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (isSel) PrimaryTeal else OutlineBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(cat.iconEmoji, fontSize = 11.sp)
                                    Text(
                                        cat.displayName,
                                        fontSize = 11.sp,
                                        color = if (isSel) OnPrimaryWhite else TextSecondary,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                // Priority Selection
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الأهمية:", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    MessagePriority.values().forEach { prio ->
                        val isSel = selectedPriority == prio
                        Surface(
                            onClick = { selectedPriority = prio },
                            shape = RoundedCornerShape(50.dp),
                            color = if (isSel) when (prio) {
                                MessagePriority.URGENT -> ErrorRed
                                MessagePriority.IMPORTANT -> SecondaryAmber
                                MessagePriority.NORMAL -> SuccessGreen
                            } else SurfaceSubtle,
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (isSel) Color.Transparent else OutlineBorder),
                            modifier = Modifier.padding(horizontal = 2.dp)
                        ) {
                            Text(
                                text = prio.displayName,
                                color = if (isSel) OnPrimaryWhite else TextSecondary,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                // Title
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان الرسالة (اختياري)", color = TextSecondary, fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceWhite,
                        unfocusedContainerColor = SurfaceSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = PrimaryTeal,
                        unfocusedBorderColor = OutlineBorder
                    ),
                    singleLine = true
                )

                // Body
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("نص الرسالة *", color = TextSecondary, fontSize = 12.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceWhite,
                        unfocusedContainerColor = SurfaceSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = PrimaryTeal,
                        unfocusedBorderColor = OutlineBorder
                    ),
                    maxLines = 6
                )

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                    ) {
                        Text("إلغاء")
                    }

                    Button(
                        onClick = {
                            selectedStudent?.let {
                                onSendMessage(it, title, body, selectedCategory, selectedPriority)
                            }
                        },
                        enabled = !isSending && selectedStudent != null && body.isNotBlank(),
                        modifier = Modifier.weight(1.5f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = OnPrimaryWhite)
                    ) {
                        if (isSending) {
                            CircularProgressIndicator(color = OnPrimaryWhite, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إرسال الآن", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BroadcastMessageDialog(
    studentsCount: Int,
    isSending: Boolean,
    activeSectionName: String,
    onDismiss: () -> Unit,
    onSendBroadcast: (String, String, MessageCategory, MessagePriority) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(MessageCategory.GENERAL) }
    var selectedPriority by remember { mutableStateOf(MessagePriority.NORMAL) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(24.dp),
            color = SurfaceWhite,
            border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Campaign, contentDescription = null, tint = SecondaryAmber)
                        Text(
                            text = "رسالة جماعية موحدة",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = TextSecondary)
                    }
                }

                Surface(
                    color = SecondaryContainerAmber,
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SecondaryAmber.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "سيتم إرسال هذه الرسالة إلى جميع $activeSectionName ($studentsCount طالب) في محادثات فردية خاصة. يمكنك استخدام الوسم {studentName} لإدراج اسم كل طالب تلقائياً.",
                        color = OnSecondaryContainerAmber,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(10.dp),
                        lineHeight = 18.sp
                    )
                }

                // Title
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان الرسالة الجماعية", color = TextSecondary, fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceWhite,
                        unfocusedContainerColor = SurfaceSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = SecondaryAmber,
                        unfocusedBorderColor = OutlineBorder
                    ),
                    singleLine = true
                )

                // Body
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("نص الرسالة الجماعية *", color = TextSecondary, fontSize = 12.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceWhite,
                        unfocusedContainerColor = SurfaceSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = SecondaryAmber,
                        unfocusedBorderColor = OutlineBorder
                    ),
                    maxLines = 6
                )

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                    ) {
                        Text("إلغاء")
                    }

                    Button(
                        onClick = { onSendBroadcast(title, body, selectedCategory, selectedPriority) },
                        enabled = !isSending && body.isNotBlank() && studentsCount > 0,
                        modifier = Modifier.weight(1.5f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SecondaryAmber, contentColor = OnPrimaryWhite)
                    ) {
                        if (isSending) {
                            CircularProgressIndicator(color = OnPrimaryWhite, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Send, contentDescription = null, tint = OnPrimaryWhite, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إرسال للجميع", color = OnPrimaryWhite, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SmartTemplatesModalSheet(
    templates: List<SmartMessageTemplate>,
    onDismiss: () -> Unit,
    onSelectTemplate: (SmartMessageTemplate) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(24.dp),
            color = SurfaceWhite,
            border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AccentPurple)
                        Text(
                            text = "القوالب والرسائل الذكية الجاهزة",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = TextSecondary)
                    }
                }

                Text(
                    text = "اختر قالباً لملء البيانات وتخصيص نص الرسالة فوراً:",
                    color = TextSecondary,
                    fontSize = 12.sp
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(templates) { template ->
                        Surface(
                            onClick = { onSelectTemplate(template) },
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceSubtle,
                            border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(template.category.iconEmoji, fontSize = 14.sp)
                                    Text(
                                        template.title,
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = template.templateBody,
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
