package com.example.presentation.communication

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.*
import com.example.presentation.AppViewModelProvider
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationDetailScreen(
    conversationId: String,
    studentId: String,
    viewModel: CommunicationViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit = {},
    onNavigateToStudentDetail: (String) -> Unit = {}
) {
    val messagesFlow = remember(conversationId) { viewModel.getMessagesForConversation(conversationId) }
    val messages by messagesFlow.collectAsState(initial = emptyList())
    val availableStudents by viewModel.availableStudents.collectAsState()
    val student = remember(availableStudents, studentId) { availableStudents.find { it.id == studentId } }
    val isSending by viewModel.isSending.collectAsState()

    var messageText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(MessageCategory.GENERAL) }
    var selectedPriority by remember { mutableStateOf(MessagePriority.NORMAL) }
    var showTemplatesSheet by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    // Mark as read on entry
    LaunchedEffect(conversationId) {
        viewModel.markConversationAsRead(conversationId)
    }

    // Auto scroll to bottom when messages update
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(PrimaryTeal),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (student?.name ?: messages.firstOrNull()?.studentName ?: "ط").take(1),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }

                        Column {
                            Text(
                                text = student?.name ?: messages.firstOrNull()?.studentName ?: "محادثة الطالب",
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontSize = 16.sp
                            )
                            Text(
                                text = student?.classRoom ?: "سجل التواصل والمتابعة",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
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
                    if (student != null) {
                        IconButton(
                            onClick = { onNavigateToStudentDetail(student.id) },
                            modifier = Modifier.testTag("view_student_profile_from_chat")
                        ) {
                            Icon(
                                Icons.Default.AccountCircle,
                                contentDescription = "ملف الطالب",
                                tint = PrimaryTeal
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceWhite
                )
            )
        },
        containerColor = BackgroundLight,
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceWhite)
                    .border(1.dp, OutlineBorder)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .imePadding()
            ) {
                // Category & Template quick bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MessageCategory.values().take(4).forEach { cat ->
                            val isSel = selectedCategory == cat
                            Surface(
                                onClick = { selectedCategory = cat },
                                shape = RoundedCornerShape(50.dp),
                                color = if (isSel) PrimaryTeal else SurfaceSubtle,
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (isSel) PrimaryTeal else OutlineBorder)
                            ) {
                                Text(
                                    text = "${cat.iconEmoji} ${cat.displayName}",
                                    fontSize = 11.sp,
                                    color = if (isSel) Color.White else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    TextButton(
                        onClick = { showTemplatesSheet = true },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SecondaryAmber, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("قوالب", fontSize = 12.sp, color = SecondaryAmber, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Input Box
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        placeholder = { Text("اكتب رسالتك هنا للمعلم أو الطالب...", color = TextSecondary, fontSize = 13.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_input_field"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SurfaceSubtle,
                            unfocusedContainerColor = SurfaceSubtle,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = PrimaryTeal,
                            unfocusedBorderColor = OutlineBorder
                        ),
                        maxLines = 4
                    )

                    IconButton(
                        onClick = {
                            if (messageText.isNotBlank()) {
                                val currentStudent = student ?: Student(id = studentId, name = messages.firstOrNull()?.studentName ?: "طالب")
                                viewModel.sendMessage(
                                    student = currentStudent,
                                    body = messageText,
                                    category = selectedCategory,
                                    priority = selectedPriority,
                                    onSuccess = {
                                        messageText = ""
                                    }
                                )
                            }
                        },
                        enabled = !isSending && messageText.isNotBlank(),
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(if (messageText.isNotBlank()) PrimaryTeal else SurfaceSubtle)
                            .testTag("send_chat_message_button")
                    ) {
                        if (isSending) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                Icons.Default.Send,
                                contentDescription = "إرسال",
                                tint = if (messageText.isNotBlank()) Color.White else TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        if (messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Forum,
                        contentDescription = null,
                        tint = TextSecondary.copy(alpha = 0.55f),
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = "لا توجد رسائل سابقة في هذه المحادثة",
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "أرسل أول رسالة أو تنبيه للطالب لبدء التواصل",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                items(
                    items = messages,
                    key = { it.id }
                ) { msg ->
                    ChatMessageBubble(
                        message = msg,
                        onDelete = { viewModel.deleteMessage(msg.id) }
                    )
                }
            }
        }
    }

    if (showTemplatesSheet) {
        SmartTemplatesModalSheet(
            templates = viewModel.getTemplatesForCurrentSection(),
            onDismiss = { showTemplatesSheet = false },
            onSelectTemplate = { tpl ->
                val sName = student?.name ?: ""
                messageText = tpl.templateBody.replace("{studentName}", sName)
                    .replace("{surahName}", "المقرر")
                    .replace("{subjectName}", "المادة")
                selectedCategory = tpl.category
                selectedPriority = tpl.defaultPriority
                showTemplatesSheet = false
            }
        )
    }
}

@Composable
fun ChatMessageBubble(
    message: DirectMessage,
    onDelete: () -> Unit
) {
    val isTeacher = message.isFromTeacher
    val alignModifier = if (isTeacher) Alignment.End else Alignment.Start
    val bubbleColor = if (isTeacher) PrimaryTeal else SurfaceWhite
    val borderColor = if (isTeacher) PrimaryTeal else OutlineBorder

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignModifier
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 300.dp),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isTeacher) 16.dp else 4.dp,
                bottomEnd = if (isTeacher) 4.dp else 16.dp
            ),
            color = bubbleColor,
            border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Header (Category Badge + Sender)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(message.category.iconEmoji, fontSize = 11.sp)
                        Text(
                            text = message.title.ifBlank { message.category.displayName },
                            fontSize = 11.sp,
                            color = if (isTeacher) Color(0xFFCCFBF1) else PrimaryTeal,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (message.priority == MessagePriority.URGENT) {
                        Surface(
                            color = if (isTeacher) Color.White.copy(alpha = 0.2f) else ErrorContainer,
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                "عاجل",
                                color = if (isTeacher) Color.White else ErrorRed,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Body
                Text(
                    text = message.body,
                    color = if (isTeacher) Color.White else TextPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )

                // Footer (Time + Status)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${message.time} ${message.date}",
                        color = if (isTeacher) Color.White.copy(alpha = 0.8f) else TextSecondary,
                        fontSize = 10.sp
                    )

                    if (isTeacher) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            if (message.isRead) Icons.Default.DoneAll else Icons.Default.Done,
                            contentDescription = if (message.isRead) "تمت القراءة" else "تم الإرسال",
                            tint = if (message.isRead) Color(0xFFCCFBF1) else Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}
