package com.example.presentation.student.dashboard

import android.content.Intent
import androidx.compose.animation.*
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
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.Exam
import com.example.domain.model.ExamSubmission
import com.example.domain.model.QuranRecitationRecord
import com.example.domain.model.Student
import com.example.domain.model.SubmissionStatus
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.AppBottomNavigationBar
import com.example.ui.components.AppDesignTokens
import com.example.ui.components.AppNavItem
import com.example.ui.components.CompactActionCard
import com.example.ui.components.PremiumCard
import com.example.ui.components.ProfessionalSettingsButton
import com.example.ui.components.StatMetric
import com.example.ui.components.StatisticsCard
import com.example.ui.theme.AppThemeManager
import com.example.ui.theme.AppThemeState
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDashboardScreen(
    viewModel: StudentDashboardViewModel = viewModel(factory = AppViewModelProvider),
    onExamsClick: () -> Unit = {},
    onExamClick: (String) -> Unit = {},
    onAssignmentsClick: () -> Unit = {},
    onAssignmentClick: (String) -> Unit = {},
    onAnnouncementsClick: () -> Unit = {},
    onQuranClick: () -> Unit = {},
    onScheduleClick: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val currentStudent by viewModel.currentStudent.collectAsState()
    val allStudents by viewModel.allStudents.collectAsState()
    val currentTab by viewModel.currentTab.collectAsState()
    val sectionName by viewModel.sectionDisplayName.collectAsState()
    val isQuranStudent by viewModel.isQuranStudent.collectAsState()

    val attendanceRecords by viewModel.attendanceRecords.collectAsState()
    val attendanceSummary by viewModel.attendanceSummary.collectAsState()
    val memorizationRecords by viewModel.memorizationRecords.collectAsState()
    val revisionRecords by viewModel.revisionRecords.collectAsState()
    val availableExams by viewModel.availableExams.collectAsState()
    val completedResults by viewModel.completedExamResults.collectAsState()
    val studentAssignments by viewModel.studentAssignments.collectAsState()
    val personalReport by viewModel.personalReport.collectAsState()
    val unreadAnnouncementsCount by viewModel.unreadAnnouncementsCount.collectAsState()
    val unreadNotificationsCount by viewModel.unreadNotificationsCount.collectAsState()
    val studentMessages by viewModel.studentMessages.collectAsState()
    val unreadMessagesCount by viewModel.unreadMessagesCount.collectAsState()

    var showReportDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showStudentSwitcherDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current

    androidx.activity.compose.BackHandler(enabled = currentTab != StudentDashboardTab.OVERVIEW) {
        viewModel.selectTab(StudentDashboardTab.OVERVIEW)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (currentTab != StudentDashboardTab.OVERVIEW) {
                        IconButton(
                            onClick = { viewModel.selectTab(StudentDashboardTab.OVERVIEW) },
                            modifier = Modifier.testTag("student_subtab_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "العودة للرئيسية",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (currentTab == StudentDashboardTab.OVERVIEW) {
                                    "👋 مرحبًا، ${currentStudent?.name ?: "الطالب"}"
                                } else {
                                    currentTab.title
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isQuranStudent) Icons.Default.MenuBook else Icons.Default.School,
                                contentDescription = null,
                                tint = if (isQuranStudent) SuccessGreen else NeonBlue,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = sectionName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isQuranStudent) SuccessGreen else NeonBlue,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                },
                actions = {
                    // Direct Messages Button with Unread Badge
                    IconButton(
                        onClick = {
                            viewModel.markStudentMessagesRead()
                            viewModel.selectTab(StudentDashboardTab.MESSAGES)
                        },
                        modifier = Modifier.testTag("student_messages_top_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadMessagesCount > 0) {
                                    Badge(
                                        containerColor = Color(0xFF10B981),
                                        contentColor = Color.White
                                    ) {
                                        Text(
                                            text = if (unreadMessagesCount > 99) "99+" else unreadMessagesCount.toString(),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Forum,
                                contentDescription = "رسائل المعلم",
                                tint = if (unreadMessagesCount > 0) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Notifications Center Button with Unread Badge
                    IconButton(
                        onClick = onNavigateToNotifications,
                        modifier = Modifier.testTag("student_notifications_top_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotificationsCount > 0) {
                                    Badge(
                                        containerColor = Color(0xFFEF4444),
                                        contentColor = Color.White
                                    ) {
                                        Text(
                                            text = if (unreadNotificationsCount > 99) "99+" else unreadNotificationsCount.toString(),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "الإشعارات",
                                tint = if (unreadNotificationsCount > 0) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Announcements Button with Unread Badge
                    IconButton(
                        onClick = onAnnouncementsClick,
                        modifier = Modifier.testTag("student_announcements_top_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadAnnouncementsCount > 0) {
                                    Badge(
                                        containerColor = Color(0xFFEF4444),
                                        contentColor = Color.White
                                    ) {
                                        Text(
                                            text = if (unreadAnnouncementsCount > 99) "99+" else unreadAnnouncementsCount.toString(),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Campaign,
                                contentDescription = "الإعلانات والتنبيهات",
                                tint = if (unreadAnnouncementsCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Switch Student Button (for testing & multiple profiles)
                    IconButton(
                        onClick = { showStudentSwitcherDialog = true },
                        modifier = Modifier.testTag("switch_student_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "تبديل الطالب",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Quick Dark/Light Mode Toggle
                    val isDarkTheme = AppThemeState.isDark
                    IconButton(
                        onClick = { AppThemeManager.toggleDarkLight(isDarkTheme, context) },
                        modifier = Modifier.testTag("student_theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = if (isDarkTheme) "تفعيل الوضع الفاتح" else "تفعيل الوضع الداكن",
                            tint = if (isDarkTheme) WarningAmber else MaterialTheme.colorScheme.primary
                        )
                    }

                    // Professional Settings Button
                    ProfessionalSettingsButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier.testTag("student_settings_button")
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (currentTab) {
                StudentDashboardTab.OVERVIEW -> {
                    StudentOverviewContent(
                        student = currentStudent,
                        isQuranStudent = isQuranStudent,
                        sectionName = sectionName,
                        attendanceSummary = attendanceSummary,
                        memorizationCount = memorizationRecords.size,
                        revisionCount = revisionRecords.size,
                        availableExams = availableExams,
                        completedResults = completedResults,
                        assignments = studentAssignments,
                        unreadMessagesCount = unreadMessagesCount,
                        totalMessagesCount = studentMessages.size,
                        onTabSelected = {
                            if (it == StudentDashboardTab.MESSAGES) {
                                viewModel.markStudentMessagesRead()
                            }
                            viewModel.selectTab(it)
                        },
                        onShowReport = { showReportDialog = true },
                        onExamClick = onExamClick,
                        onAssignmentClick = onAssignmentClick,
                        onScheduleClick = onScheduleClick
                    )
                }
                StudentDashboardTab.ASSIGNMENTS -> {
                    StudentDashboardAssignmentsTabContent(
                        assignments = studentAssignments,
                        onAssignmentClick = onAssignmentClick
                    )
                }
                StudentDashboardTab.MEMORIZATION -> {
                    StudentMemorizationContent(
                        records = memorizationRecords,
                        studentName = currentStudent?.name ?: "الطالب"
                    )
                }
                StudentDashboardTab.REVISION -> {
                    StudentRevisionContent(
                        records = revisionRecords,
                        studentName = currentStudent?.name ?: "الطالب"
                    )
                }
                StudentDashboardTab.ATTENDANCE -> {
                    StudentAttendanceContent(
                        records = attendanceRecords,
                        summary = attendanceSummary,
                        studentName = currentStudent?.name ?: "الطالب"
                    )
                }
                StudentDashboardTab.EXAMS -> {
                    StudentAvailableExamsContent(
                        exams = availableExams,
                        onExamClick = onExamClick
                    )
                }
                StudentDashboardTab.RESULTS -> {
                    StudentResultsContent(
                        results = completedResults,
                        onExamClick = onExamClick
                    )
                }
                StudentDashboardTab.REPORT -> {
                    StudentPersonalReportCard(
                        report = personalReport,
                        isQuranStudent = isQuranStudent,
                        onShare = {
                            val text = buildReportShareText(personalReport, isQuranStudent)
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, text)
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "مشاركة تقرير الطالب"))
                        }
                    )
                }
                StudentDashboardTab.MESSAGES -> {
                    StudentMessagesContent(
                        messages = studentMessages,
                        studentName = currentStudent?.name ?: "الطالب",
                        onSendReply = { replyText ->
                            viewModel.sendReplyToTeacher(replyText)
                        }
                    )
                }
            }
        }
    }

    // Personal Monthly Report Dialog
    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Analytics, contentDescription = null, tint = SuccessGreen)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("📊 تقريري الشخصي", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                StudentPersonalReportCard(
                    report = personalReport,
                    isQuranStudent = isQuranStudent,
                    onShare = {
                        val text = buildReportShareText(personalReport, isQuranStudent)
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, text)
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "مشاركة تقرير الطالب"))
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = { showReportDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("إغلاق")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        val text = buildReportShareText(personalReport, isQuranStudent)
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, text)
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "مشاركة تقرير الطالب"))
                    }
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("مشاركة")
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }

    // Settings Dialog
    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("⚙️ إعدادات حساب الطالب", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Student Info Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = currentStudent?.name ?: "الطالب",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "القسم: $sectionName",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!currentStudent?.studentNumber.isNullOrBlank()) {
                                Text(
                                    text = "الرقم الأكاديمي: ${currentStudent?.studentNumber}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Full Settings & Notification Preferences Button
                    OutlinedButton(
                        onClick = {
                            showSettingsDialog = false
                            onNavigateToSettings()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("student_open_full_settings_button")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("الإعدادات المتقدمة والتنبيهات", fontWeight = FontWeight.Bold)
                    }

                    // Logout Button
                    Button(
                        onClick = {
                            showSettingsDialog = false
                            onLogout()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("student_logout_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("تسجيل الخروج", fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("إلغاء")
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }

    // Student Switcher Dialog (for testing & verification)
    if (showStudentSwitcherDialog) {
        AlertDialog(
            onDismissRequest = { showStudentSwitcherDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تبديل ملف الطالب", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 350.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text(
                            text = "📖 حلقة ربيعة بن كعب الأسلمي (طلاب التحفيظ)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                    items(allStudents.filter { it.isQuranStudent }) { st ->
                        val isSelected = currentStudent?.id == st.id
                        Surface(
                            onClick = {
                                viewModel.selectStudent(st.id)
                                showStudentSwitcherDialog = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) SuccessGreen.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, SuccessGreen) else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(text = st.name, fontWeight = FontWeight.Bold)
                                    Text(text = st.studentNumber.ifBlank { "حلقة تحفيظ" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (isSelected) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "🏫 المدرسة الحكومية (طلاب التعليم العام)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = NeonBlue,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                    items(allStudents.filter { !it.isQuranStudent }) { st ->
                        val isSelected = currentStudent?.id == st.id
                        Surface(
                            onClick = {
                                viewModel.selectStudent(st.id)
                                showStudentSwitcherDialog = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) NeonBlue.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, NeonBlue) else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(text = st.name, fontWeight = FontWeight.Bold)
                                    Text(text = st.studentNumber.ifBlank { "التعليم العام" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (isSelected) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonBlue, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStudentSwitcherDialog = false }) {
                    Text("إغلاق")
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }
}

@Composable
fun StudentOverviewContent(
    student: Student?,
    isQuranStudent: Boolean,
    sectionName: String,
    attendanceSummary: StudentAttendanceSummary,
    memorizationCount: Int,
    revisionCount: Int,
    availableExams: List<Exam>,
    completedResults: List<ExamSubmission>,
    assignments: List<com.example.presentation.student.assignments.StudentAssignmentItem>,
    unreadMessagesCount: Int = 0,
    totalMessagesCount: Int = 0,
    onTabSelected: (StudentDashboardTab) -> Unit,
    onShowReport: () -> Unit,
    onExamClick: (String) -> Unit,
    onAssignmentClick: (String) -> Unit,
    onScheduleClick: () -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Welcome Card (بطاقة الترحيب الاحترافية)
        item {
            Surface(
                shape = RoundedCornerShape(AppDesignTokens.CardCornerRadius),
                color = AppDesignTokens.CardBackground,
                border = BorderStroke(
                    1.dp,
                    if (isQuranStudent) AppDesignTokens.EmeraldGreen.copy(alpha = 0.4f) else AppDesignTokens.CyanBlue.copy(alpha = 0.4f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "أهلاً بك في لوحتك الشخصية",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "تابع إنجازاتك اليومية وتقدمك الأكاديمي بكل يسر",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isQuranStudent) AppDesignTokens.EmeraldGreen.copy(alpha = 0.15f)
                                    else AppDesignTokens.CyanBlue.copy(alpha = 0.15f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isQuranStudent) Icons.Default.MenuBook else Icons.Default.School,
                                contentDescription = null,
                                tint = if (isQuranStudent) AppDesignTokens.EmeraldGreen else AppDesignTokens.CyanBlue,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(AppDesignTokens.PillCornerRadius),
                            color = AppDesignTokens.SurfaceDarkElevated,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (attendanceSummary.attendanceRate >= 80) AppDesignTokens.EmeraldGreen
                                            else AppDesignTokens.AmberOrange
                                        )
                                )
                                Text(
                                    text = "نسبة الحضور: ${attendanceSummary.attendanceRate.toInt()}%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (attendanceSummary.attendanceRate >= 80) AppDesignTokens.EmeraldGreen else AppDesignTokens.AmberOrange
                                )
                            }
                        }

                        Button(
                            onClick = onShowReport,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isQuranStudent) AppDesignTokens.EmeraldGreen else AppDesignTokens.CyanBlue
                            ),
                            shape = RoundedCornerShape(AppDesignTokens.ButtonCornerRadius),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("overview_show_report_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Analytics,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "تقاريري",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // 2. Statistics Card (الإحصائيات المدمجة)
        item {
            val statsMetrics = if (isQuranStudent) {
                listOf(
                    StatMetric(label = "الحضور", value = "${attendanceSummary.attendanceRate.toInt()}%", color = AppDesignTokens.EmeraldGreen),
                    StatMetric(label = "الحفظ", value = "$memorizationCount", color = AppDesignTokens.CyanBlue),
                    StatMetric(label = "المراجعة", value = "$revisionCount", color = AppDesignTokens.Purple),
                    StatMetric(label = "الاختبارات", value = "${completedResults.size}", color = AppDesignTokens.AmberOrange)
                )
            } else {
                listOf(
                    StatMetric(label = "الحضور", value = "${attendanceSummary.attendanceRate.toInt()}%", color = AppDesignTokens.EmeraldGreen),
                    StatMetric(label = "الواجبات", value = "${assignments.size}", color = AppDesignTokens.CyanBlue),
                    StatMetric(label = "الاختبارات", value = "${availableExams.size}", color = AppDesignTokens.Purple),
                    StatMetric(label = "المكتملة", value = "${completedResults.size}", color = AppDesignTokens.AmberOrange)
                )
            }
            StatisticsCard(
                title = "ملخص الإحصائيات",
                metrics = statsMetrics,
                icon = Icons.Default.Insights,
                badgeText = sectionName.ifBlank { "لوحة الطالب" },
                badgeColor = if (isQuranStudent) AppDesignTokens.EmeraldGreen else AppDesignTokens.CyanBlue
            )
        }

        // 3. Compact Action Cards (بطاقات لوحة الطالب)
        item {
            Text(
                text = "لوحة الطالب",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isQuranStudent) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CompactActionCard(
                            modifier = Modifier.weight(1f),
                            title = "الحفظ",
                            subtitle = if (memorizationCount > 0) "$memorizationCount سجلات" else "لا توجد سجلات",
                            icon = Icons.Default.MenuBook,
                            accentColor = AppDesignTokens.EmeraldGreen,
                            onClick = { onTabSelected(StudentDashboardTab.MEMORIZATION) },
                            testTag = "card_memorization"
                        )
                        CompactActionCard(
                            modifier = Modifier.weight(1f),
                            title = "المراجعة",
                            subtitle = if (revisionCount > 0) "$revisionCount سجلات" else "لا توجد سجلات",
                            icon = Icons.Default.AutoStories,
                            accentColor = AppDesignTokens.Purple,
                            onClick = { onTabSelected(StudentDashboardTab.REVISION) },
                            testTag = "card_revision"
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompactActionCard(
                        modifier = Modifier.weight(1f),
                        title = "الحضور",
                        subtitle = "${attendanceSummary.attendanceRate.toInt()}% مواظبة",
                        icon = Icons.Default.FactCheck,
                        accentColor = AppDesignTokens.AmberOrange,
                        onClick = { onTabSelected(StudentDashboardTab.ATTENDANCE) },
                        testTag = "card_attendance"
                    )
                    CompactActionCard(
                        modifier = Modifier.weight(1f),
                        title = "الاختبارات",
                        subtitle = if (availableExams.isNotEmpty()) "${availableExams.size} متاح" else "لا توجد اختبارات",
                        icon = Icons.Default.Quiz,
                        accentColor = AppDesignTokens.CyanBlue,
                        onClick = { onTabSelected(StudentDashboardTab.EXAMS) },
                        testTag = "card_exams"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompactActionCard(
                        modifier = Modifier.weight(1f),
                        title = "واجباتي",
                        subtitle = if (assignments.isNotEmpty()) "${assignments.size} متاح" else "لا توجد واجبات",
                        icon = Icons.Default.Assignment,
                        accentColor = AppDesignTokens.RoyalBlue,
                        onClick = { onTabSelected(StudentDashboardTab.ASSIGNMENTS) },
                        testTag = "card_assignments"
                    )
                    CompactActionCard(
                        modifier = Modifier.weight(1f),
                        title = "نتائجي",
                        subtitle = if (completedResults.isNotEmpty()) "${completedResults.size} مكتملة" else "لا توجد نتائج",
                        icon = Icons.Default.EmojiEvents,
                        accentColor = Color(0xFFFFD700),
                        onClick = { onTabSelected(StudentDashboardTab.RESULTS) },
                        testTag = "card_results"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompactActionCard(
                        modifier = Modifier.weight(1f),
                        title = "رسائل المعلم",
                        subtitle = when {
                            unreadMessagesCount > 0 -> "$unreadMessagesCount رسالة جديدة"
                            totalMessagesCount > 0 -> "$totalMessagesCount رسائل"
                            else -> "تواصل مباشر"
                        },
                        icon = Icons.Default.Forum,
                        accentColor = SuccessGreen,
                        onClick = { onTabSelected(StudentDashboardTab.MESSAGES) },
                        testTag = "card_messages"
                    )
                    CompactActionCard(
                        modifier = Modifier.weight(1f),
                        title = "الجدول الدراسي",
                        subtitle = "حصص ومواعيد",
                        icon = Icons.Default.CalendarMonth,
                        accentColor = NeonPurple,
                        onClick = onScheduleClick,
                        testTag = "card_schedule"
                    )
                }
            }
        }

        // Available Assignments Preview
        val pendingAssignments = assignments.filter { 
            it.studentStatus == SubmissionStatus.NOT_SUBMITTED || it.studentStatus == SubmissionStatus.IN_PROGRESS 
        }
        if (pendingAssignments.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📚 واجبات بانتظارك",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { onTabSelected(StudentDashboardTab.ASSIGNMENTS) }) {
                        Text("عرض الكل")
                    }
                }
            }

            items(pendingAssignments.take(2), key = { it.assignment.id }) { item ->
                com.example.presentation.student.assignments.StudentAssignmentCard(
                    item = item,
                    onClick = { onAssignmentClick(item.assignment.id) }
                )
            }
        }

        // Available Exams Preview
        if (availableExams.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📝 اختبارات بانتظارك",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { onTabSelected(StudentDashboardTab.EXAMS) }) {
                        Text("عرض الكل")
                    }
                }
            }

            items(availableExams.take(2), key = { it.id }) { exam ->
                PremiumCard(
                    onClick = { onExamClick(exam.id) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = exam.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "المدة: ${exam.durationMinutes} دقيقة • الدرجة الكلية: ${exam.effectiveMaxScore}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { onExamClick(exam.id) },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonBlue)
                        ) {
                            Text("فتح الاختبار", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Recent Results Preview
        if (completedResults.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🏆 آخر نتائج الاختبارات",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { onTabSelected(StudentDashboardTab.RESULTS) }) {
                        Text("عرض الكل")
                    }
                }
            }

            items(completedResults.take(2), key = { it.id }) { res ->
                PremiumCard(
                    onClick = { onExamClick(res.examId) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = res.examTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "التاريخ: ${res.submittedAt}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SuccessGreen.copy(alpha = 0.15f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${res.score} / ${res.maxScore}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SuccessGreen
                                )
                                Text(
                                    text = "${res.percentage.toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SuccessGreen
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
fun StudentDashboardActionCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String = ""
) {
    CompactActionCard(
        modifier = modifier,
        title = title,
        subtitle = subtitle,
        icon = icon,
        accentColor = accentColor,
        onClick = onClick,
        testTag = testTag
    )
}

@Composable
fun StudentMemorizationContent(
    records: List<QuranRecitationRecord>,
    studentName: String
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "📖 سجل الحفظ الخاص بالطالب: $studentName",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "سجلات الحفظ الجديد مرتبة من الأحدث إلى الأقدم",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (records.isEmpty()) {
            item {
                StudentEmptyState(
                    title = "لا توجد سجلات حفظ مسجلة حتى الآن",
                    subtitle = "سيتم عرض مواضع وسور الحفظ الجديد هنا بمجرد تسجيلها من قبل المعلم.",
                    icon = Icons.Default.MenuBook
                )
            }
        } else {
            items(records, key = { it.id }) { rec ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = SuccessGreen.copy(alpha = 0.15f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.MenuBook,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rec.date,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = SuccessGreen
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            val contentText = when {
                                rec.surah.isNotBlank() -> "سورة ${rec.surah} من الآية ${rec.fromAyah} إلى الآية ${rec.toAyah}"
                                rec.notes.isNotBlank() -> rec.notes
                                else -> "سورة ${rec.effectiveSurahName}"
                            }
                            Text(
                                text = contentText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudentRevisionContent(
    records: List<QuranRecitationRecord>,
    studentName: String
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "🔄 سجل المراجعة الخاص بالطالب: $studentName",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "سجلات المراجعة اليومية مرتبة من الأحدث إلى الأقدم",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (records.isEmpty()) {
            item {
                StudentEmptyState(
                    title = "لا توجد سجلات مراجعة مسجلة حتى الآن",
                    subtitle = "سيتم عرض مواضع المراجعة الصغرى والكبرى هنا فور تسجيلها.",
                    icon = Icons.Default.AutoStories
                )
            }
        } else {
            items(records, key = { it.id }) { rec ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = NeonPurple.copy(alpha = 0.15f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AutoStories,
                                    contentDescription = null,
                                    tint = NeonPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rec.date,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = NeonPurple
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            val contentText = when {
                                rec.surah.isNotBlank() -> "سورة ${rec.surah} من الآية ${rec.fromAyah} إلى الآية ${rec.toAyah}"
                                rec.notes.isNotBlank() -> rec.notes
                                else -> "مراجعة سورة ${rec.effectiveSurahName}"
                            }
                            Text(
                                text = contentText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudentAttendanceContent(
    records: List<AttendanceRecord>,
    summary: StudentAttendanceSummary,
    studentName: String
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "📅 سجل حضور وغياب: $studentName",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "إحصائيات المواظبة ونسبة الحضور المحسوبة بدقة من السجلات",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Summary KPI Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Present
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SuccessGreen.copy(alpha = 0.15f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("🟢 حاضر", style = MaterialTheme.typography.labelSmall, color = SuccessGreen, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("${summary.presentCount}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = SuccessGreen)
                        Text("أيام", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // Absent
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.15f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("🔴 غائب", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("${summary.absentCount}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        Text("أيام", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // Excused / Late
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WarningAmber.copy(alpha = 0.15f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("🟡 مستأذن", style = MaterialTheme.typography.labelSmall, color = WarningAmber, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("${summary.excusedCount + summary.lateCount}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = WarningAmber)
                        Text("أيام", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Attendance Percentage Banner
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "نسبة الحضور الإجمالية",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "أيام الحضور ÷ (الحضور + الغياب + الاستئذان) × 100",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${summary.attendanceRate.toInt()}%",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (summary.attendanceRate >= 80) SuccessGreen else WarningAmber
                    )
                }
            }
        }

        item {
            Text(
                text = "📋 السجل اليومي للحضور",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        if (records.isEmpty()) {
            item {
                StudentEmptyState(
                    title = "لا توجد سجلات حضور مسجلة حتى الآن",
                    subtitle = "سيتم تسجيل وتحديث أيام الحضور والغياب اليومية هنا.",
                    icon = Icons.Default.FactCheck
                )
            }
        } else {
            items(records, key = { it.id }) { att ->
                val (statusText, statusColor) = when (att.status) {
                    AttendanceStatus.PRESENT -> Pair("حاضر", SuccessGreen)
                    AttendanceStatus.ABSENT -> Pair("غائب", MaterialTheme.colorScheme.error)
                    AttendanceStatus.EXCUSED -> Pair("مستأذن", WarningAmber)
                    AttendanceStatus.LATE -> Pair("متأخر", WarningAmber)
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = att.date,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = statusColor.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = statusText,
                                color = statusColor,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudentAvailableExamsContent(
    exams: List<Exam>,
    onExamClick: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "📝 الاختبارات المتاحة",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "الاختبارات المنشورة الخاصة بقسمك الدراسي",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (exams.isEmpty()) {
            item {
                StudentEmptyState(
                    title = "لا توجد اختبارات متاحة حاليًا",
                    subtitle = "عند قيام المعلم بنشر اختبار جديد لصفك أو حلقتك، سيظهر هنا مباشرة.",
                    icon = Icons.Default.Quiz
                )
            }
        } else {
            items(exams, key = { it.id }) { exam ->
                PremiumCard(
                    onClick = { onExamClick(exam.id) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = exam.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = SuccessGreen.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "متاح الآن",
                                    color = SuccessGreen,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (exam.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = exam.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Timer, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${exam.durationMinutes} دقيقة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.width(12.dp))
                                Icon(Icons.Default.HelpOutline, contentDescription = null, tint = NeonBlue, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${exam.totalQuestions} أسئلة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            Button(
                                onClick = { onExamClick(exam.id) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonBlue),
                                modifier = Modifier.testTag("start_exam_${exam.id}")
                            ) {
                                Text("بدء الاختبار")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudentResultsContent(
    results: List<ExamSubmission>,
    onExamClick: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "🏆 نتائجي في الاختبارات",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "درجاتك ونتائج الاختبارات التي قمت بتسليمها",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (results.isEmpty()) {
            item {
                StudentEmptyState(
                    title = "لا توجد نتائج اختبارات مسجلة حتى الآن",
                    subtitle = "عند إكمال وتسليم الاختبارات، ستظهر نتائجك ودرجاتك التفصيلية هنا.",
                    icon = Icons.Default.EmojiEvents
                )
            }
        } else {
            items(results, key = { it.id }) { res ->
                PremiumCard(
                    onClick = { onExamClick(res.examId) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = res.examTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SuccessGreen.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "${res.percentage.toInt()}%",
                                    color = SuccessGreen,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "الدرجة المحرزة: ${res.score} من ${res.maxScore}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "تاريخ التسليم: ${res.submittedAt}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "تم التسليم بنجاح",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudentPersonalReportCard(
    report: StudentPersonalMonthlyReport,
    isQuranStudent: Boolean,
    onShare: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "تقرير الطالب: ${report.studentName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "القسم: ${report.sectionName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isQuranStudent) SuccessGreen else NeonBlue
                    )
                    Text(
                        text = "الفترة: ${report.periodName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SuccessGreen.copy(alpha = 0.15f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("نسبة الحضور", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                        Text("${report.attendanceRate.toInt()}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SuccessGreen)
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            // Attendance Breakdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("الحضور", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                    Text("${report.presentCount}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SuccessGreen)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("الغياب", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    Text("${report.absentCount}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("الاستئذان", style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                    Text("${report.excusedCount + report.lateCount}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = WarningAmber)
                }
            }

            if (isQuranStudent) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("عدد سجلات الحفظ", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                        Text("${report.memorizationRecordsCount}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("عدد سجلات المراجعة", style = MaterialTheme.typography.labelSmall, color = NeonPurple)
                        Text("${report.revisionRecordsCount}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }

                if (report.latestMemorizations.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "📖 أحدث سجلات الحفظ:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = SuccessGreen
                    )
                    report.latestMemorizations.take(3).forEach { (date, text) ->
                        Text(
                            text = "• $date: $text",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (report.latestRevisions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "🔄 أحدث سجلات المراجعة:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = NeonPurple
                    )
                    report.latestRevisions.take(3).forEach { (date, text) ->
                        Text(
                            text = "• $date: $text",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StudentEmptyState(
    title: String,
    subtitle: String,
    icon: ImageVector
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun buildReportShareText(report: StudentPersonalMonthlyReport, isQuranStudent: Boolean): String {
    return buildString {
        appendLine("📊 تقرير أداء الطالب: ${report.studentName}")
        appendLine("القسم: ${report.sectionName}")
        appendLine("الفترة: ${report.periodName}")
        appendLine("─────────────────────")
        appendLine("🟢 الحضور: ${report.presentCount} يوم")
        appendLine("🔴 الغياب: ${report.absentCount} يوم")
        appendLine("🟡 الاستئذان: ${report.excusedCount + report.lateCount} يوم")
        appendLine("📈 نسبة الحضور: ${report.attendanceRate.toInt()}%")
        if (isQuranStudent) {
            appendLine("📖 عدد سجلات الحفظ: ${report.memorizationRecordsCount}")
            appendLine("🔄 عدد سجلات المراجعة: ${report.revisionRecordsCount}")
            if (report.latestMemorizations.isNotEmpty()) {
                appendLine("\nأحدث سجلات الحفظ:")
                report.latestMemorizations.take(4).forEach { (date, text) ->
                    appendLine("• $date: $text")
                }
            }
        }
        appendLine("─────────────────────")
        appendLine("تطبيق المعلم والأستاذ أمجد")
    }
}

@Composable
fun StudentDashboardAssignmentsTabContent(
    assignments: List<com.example.presentation.student.assignments.StudentAssignmentItem>,
    onAssignmentClick: (String) -> Unit
) {
    if (assignments.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            StudentEmptyState(
                title = "لا توجد واجبات حالياً",
                subtitle = "سيتم إشعارك فور قيام المعلم بإضافة أي واجب أو تكليف جديد",
                icon = Icons.Default.Assignment
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📚 قائمة الواجبات والمهام (${assignments.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            items(assignments, key = { it.assignment.id }) { item ->
                com.example.presentation.student.assignments.StudentAssignmentCard(
                    item = item,
                    onClick = { onAssignmentClick(item.assignment.id) }
                )
            }
        }
    }
}

@Composable
fun StudentMessagesContent(
    messages: List<com.example.domain.model.DirectMessage>,
    studentName: String,
    onSendReply: (String) -> Unit
) {
    var replyText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "💬 المحادثة المباشرة مع المعلم",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "رسائل وتوجيهات المعلم الخاصة بالطالب $studentName مع إمكانية الرد المباشر",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (messages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    StudentEmptyState(
                        title = "لا توجد رسائل سابقة مع المعلم",
                        subtitle = "يمكنك إرسال استفسارك أو رسالتك للمعلم من الحقل بالأسفل.",
                        icon = Icons.Default.Forum
                    )
                }
            } else {
                val sortedMessages = remember(messages) { messages.sortedBy { it.createdAt } }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(sortedMessages, key = { it.id.ifBlank { "${it.createdAt}_${it.body.hashCode()}" } }) { msg ->
                        val isFromTeacher = msg.isFromTeacher
                        val timeText = remember(msg.createdAt) {
                            java.text.SimpleDateFormat("yyyy/MM/dd - hh:mm a", java.util.Locale.getDefault())
                                .format(java.util.Date(msg.createdAt))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isFromTeacher) Arrangement.Start else Arrangement.End
                        ) {
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 16.dp,
                                    topEnd = 16.dp,
                                    bottomStart = if (isFromTeacher) 4.dp else 16.dp,
                                    bottomEnd = if (isFromTeacher) 16.dp else 4.dp
                                ),
                                color = if (isFromTeacher) {
                                    MaterialTheme.colorScheme.surfaceVariant
                                } else {
                                    SuccessGreen.copy(alpha = 0.2f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isFromTeacher) MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                    else SuccessGreen.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.widthIn(max = 310.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isFromTeacher) Icons.Default.School else Icons.Default.Person,
                                            contentDescription = null,
                                            tint = if (isFromTeacher) NeonBlue else SuccessGreen,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (isFromTeacher) msg.senderName.ifBlank { "الأستاذ أمجد" } else "أنت ($studentName)",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isFromTeacher) NeonBlue else SuccessGreen
                                        )
                                    }
                                    if (msg.title.isNotBlank() && !msg.title.startsWith("رد من الطالب")) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = msg.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = msg.body,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = timeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Reply Input Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = replyText,
                onValueChange = { replyText = it },
                placeholder = { Text("اكتب رسالتك أو ردك للمعلم...") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("student_message_reply_input"),
                shape = RoundedCornerShape(16.dp),
                maxLines = 3
            )
            Button(
                onClick = {
                    if (replyText.isNotBlank()) {
                        onSendReply(replyText)
                        replyText = ""
                    }
                },
                enabled = replyText.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                modifier = Modifier.testTag("student_message_send_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "إرسال",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("إرسال", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}


