package com.example.presentation.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.Notification
import com.example.domain.model.NotificationType
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.PremiumCard
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationDetailScreen(
    notificationId: String,
    viewModel: NotificationsViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit,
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
    val notifications by viewModel.notifications.collectAsState()
    val notification = notifications.find { it.id == notificationId }

    LaunchedEffect(notificationId) {
        if (notificationId.isNotBlank()) {
            viewModel.markAsRead(notificationId)
        }
    }

    Scaffold(
        topBar = {
            com.example.ui.components.AppTopBar(
                title = "تفاصيل الإشعار",
                onNavigateBack = onNavigateBack
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        if (notification == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            val notif = notification
            val (icon, color) = getVisuals(notif.type)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(40.dp))
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = notif.title.ifBlank { "إشعار جديد" },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(notif.sender.ifBlank { "النظام" }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.width(16.dp))
                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${notif.time} • ${notif.date}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(modifier = Modifier.height(24.dp))

                PremiumCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = notif.body.ifBlank { notif.content.ifBlank { notif.message } },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(20.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                val targetRef = notif.referenceId.ifBlank { notif.relatedItemId ?: notif.relatedId ?: "" }
                val targetRelType = notif.relatedType

                val shouldShowButton = targetRef.isNotBlank() ||
                        notif.type == NotificationType.MONTHLY_REPORT ||
                        notif.type == NotificationType.NEW_ANNOUNCEMENT ||
                        notif.type == NotificationType.QURAN_RECITATION ||
                        notif.type == NotificationType.RECITATION ||
                        notif.type == NotificationType.ATTENDANCE ||
                        notif.studentId.isNotBlank()

                if (shouldShowButton) {
                    val (buttonText, buttonIcon) = when {
                        notif.type == NotificationType.MONTHLY_REPORT || targetRelType == "report" ->
                            "عرض التقارير الشهرية" to Icons.Default.Assessment
                        notif.type == NotificationType.RECURRENT_ABSENCE || notif.type == NotificationType.LOW_ACTIVITY || notif.type == NotificationType.SPECIAL_ACHIEVEMENT || notif.type == NotificationType.STUDENT_FOLLOWUP_ALERT || targetRelType == "student" ->
                            "عرض ملف الطالب الشامل" to Icons.Default.AccountCircle
                        notif.type == NotificationType.SUBMISSION_RECEIVED && targetRelType == "assignment" ->
                            "عرض تسليمات الواجب" to Icons.Default.CloudDone
                        notif.type == NotificationType.SUBMISSION_RECEIVED && targetRelType == "exam" ->
                            "عرض تسليمات الاختبار" to Icons.Default.Quiz
                        notif.type == NotificationType.ATTENDANCE || targetRelType == "attendance" ->
                            "عرض سجل الحضور والغياب" to Icons.Default.CoPresent
                        notif.type == NotificationType.EXAM || notif.type == NotificationType.NEW_EXAM || notif.type == NotificationType.EXAM_REMINDER || targetRelType == "exam" ->
                            "الانتقال إلى تفاصيل الاختبار" to Icons.Default.Quiz
                        notif.type == NotificationType.RESULT || notif.type == NotificationType.EXAM_RESULT || targetRelType == "result" ->
                            "عرض النتيجة" to Icons.Default.EmojiEvents
                        notif.type == NotificationType.ASSIGNMENT || notif.type == NotificationType.NEW_ASSIGNMENT || notif.type == NotificationType.ASSIGNMENT_REMINDER || targetRelType == "assignment" ->
                            "الانتقال إلى الواجب" to Icons.Default.Assignment
                        notif.type == NotificationType.NEW_ANNOUNCEMENT || targetRelType == "announcement" ->
                            "عرض قائمة الإعلانات" to Icons.Default.Campaign
                        notif.type == NotificationType.RECITATION || notif.type == NotificationType.QURAN_RECITATION || notif.type == NotificationType.QURAN_PLAN_REMINDER || notif.type == NotificationType.QURAN_ACHIEVEMENT || targetRelType == "quran" ->
                            "عرض سجل القرآن والتسميع" to Icons.Default.MenuBook
                        else -> "الانتقال إلى التفاصيل" to Icons.AutoMirrored.Filled.ArrowBack
                    }
                    Button(
                        onClick = {
                            when {
                                notif.type == NotificationType.MONTHLY_REPORT || targetRelType == "report" -> {
                                    onNavigateToMonthlyReports()
                                }
                                notif.type == NotificationType.RECURRENT_ABSENCE || notif.type == NotificationType.LOW_ACTIVITY || notif.type == NotificationType.SPECIAL_ACHIEVEMENT || notif.type == NotificationType.STUDENT_FOLLOWUP_ALERT || targetRelType == "student" -> {
                                    val sId = notif.studentId.ifBlank { targetRef }
                                    if (sId.isNotBlank()) onNavigateToStudent(sId)
                                }
                                notif.type == NotificationType.SUBMISSION_RECEIVED && targetRelType == "assignment" -> {
                                    if (targetRef.isNotBlank()) onNavigateToSubmissions(targetRef)
                                }
                                notif.type == NotificationType.SUBMISSION_RECEIVED && targetRelType == "exam" -> {
                                    if (targetRef.isNotBlank()) onNavigateToExam(targetRef)
                                }
                                notif.type == NotificationType.ATTENDANCE || targetRelType == "attendance" -> {
                                    onNavigateToAttendance()
                                }
                                notif.type == NotificationType.EXAM || notif.type == NotificationType.NEW_EXAM || notif.type == NotificationType.EXAM_REMINDER || targetRelType == "exam" -> {
                                    if (targetRef.isNotBlank()) onNavigateToExam(targetRef)
                                }
                                notif.type == NotificationType.RESULT || notif.type == NotificationType.EXAM_RESULT || targetRelType == "result" -> {
                                    if (targetRef.isNotBlank()) onNavigateToResult(targetRef)
                                }
                                notif.type == NotificationType.ASSIGNMENT || notif.type == NotificationType.NEW_ASSIGNMENT || notif.type == NotificationType.ASSIGNMENT_REMINDER || targetRelType == "assignment" -> {
                                    if (targetRef.isNotBlank()) onNavigateToAssignment(targetRef)
                                }
                                notif.type == NotificationType.NEW_ANNOUNCEMENT || targetRelType == "announcement" -> {
                                    onNavigateToAnnouncement()
                                }
                                notif.type == NotificationType.RECITATION || notif.type == NotificationType.QURAN_RECITATION || notif.type == NotificationType.QURAN_PLAN_REMINDER || notif.type == NotificationType.QURAN_ACHIEVEMENT || targetRelType == "quran" -> {
                                    onNavigateToQuran()
                                }
                                else -> onNavigateBack()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(buttonIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(buttonText, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun getVisuals(type: NotificationType): Pair<ImageVector, Color> {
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
