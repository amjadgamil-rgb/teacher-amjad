package com.example.presentation.dashboard

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DatasetLinked
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.domain.model.AttendanceStatus
import com.example.domain.section.EducationalSection
import com.example.domain.section.EducationalSectionManager
import com.example.presentation.AppViewModelProvider
import com.example.presentation.dailyfollowup.DailyFollowUpUiState
import com.example.presentation.dailyfollowup.StudentFollowUpItemState
import com.example.presentation.dailyfollowup.TeacherDailyFollowUpViewModel
import com.example.presentation.reports.MonthlyReportsSection
import com.example.presentation.reports.MonthlyReportsViewModel
import com.example.ui.components.ProfessionalSettingsButton
import com.example.ui.theme.AccentPurple
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoContainer
import com.example.ui.theme.OutlineBorder
import com.example.ui.theme.PrimaryContainerTeal
import com.example.ui.theme.PrimaryTeal
import com.example.ui.theme.SecondaryAmber
import com.example.ui.theme.SecondaryContainerAmber
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.AppThemeManager
import com.example.ui.theme.AppThemeState
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer
import com.google.firebase.auth.FirebaseAuth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = viewModel(factory = AppViewModelProvider),
    monthlyReportsViewModel: MonthlyReportsViewModel = viewModel(factory = AppViewModelProvider),
    dailyFollowUpViewModel: TeacherDailyFollowUpViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateToStudentDetail: (String) -> Unit = {},
    onNavigateToStudents: () -> Unit = {},
    onNavigateToAssignments: () -> Unit = {},
    onNavigateToExams: () -> Unit = {},
    onNavigateToExamResults: (String) -> Unit = {},
    onAddExam: () -> Unit = {},
    onAddStudent: () -> Unit = {},
    onNavigateToClasses: () -> Unit = {},
    onNavigateToAttendance: () -> Unit = {},
    onNavigateToAttendanceReports: () -> Unit = {},
    onNavigateToQuran: () -> Unit = {},
    onNavigateToQuranReports: () -> Unit = {},
    onNavigateToStudentDashboard: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToAnnouncements: () -> Unit = {},
    onNavigateToReports: () -> Unit = {},
    onNavigateToAnalytics: () -> Unit = {},
    onNavigateToSchedule: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToStudentPerformance: () -> Unit = {},
    onNavigateToDailyLog: () -> Unit = {},
    onNavigateToDailyFollowUp: () -> Unit = {},
    onNavigateToMonthlyReports: () -> Unit = {},
    onNavigateToCommunication: () -> Unit = {},
    onNavigateToGlobalSearch: () -> Unit = {},
    onNavigateToHonorRoll: () -> Unit = {},
    onNavigateToCertificates: (String?) -> Unit = {},
    onSwitchSection: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val currentSection by EducationalSectionManager.currentSection.collectAsStateWithLifecycle()
    val selectedPeriod by viewModel.selectedPeriod.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()

    val kpiStats by viewModel.dashboardKpiStats.collectAsStateWithLifecycle()
    val filteredStudents by viewModel.filteredStudents.collectAsStateWithLifecycle()
    val recentActivities by viewModel.recentActivities.collectAsStateWithLifecycle()
    val followUpItems by viewModel.followUpItems.collectAsStateWithLifecycle()
    val topAchievements by viewModel.topAchievements.collectAsStateWithLifecycle()
    val recentExams by viewModel.recentExamsList.collectAsStateWithLifecycle()
    val todayAttendanceMap by viewModel.todayAttendance.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
    val latestNotifications by viewModel.latestNotifications.collectAsStateWithLifecycle()

    val followUpUiState by dailyFollowUpViewModel.uiState.collectAsStateWithLifecycle()
    val isFollowUpSaving by dailyFollowUpViewModel.isSaving.collectAsStateWithLifecycle()
    val followUpMessage by dailyFollowUpViewModel.message.collectAsStateWithLifecycle()

    val haptic = com.example.ui.components.rememberHapticPerformer()

    val teacherName = remember {
        try {
            FirebaseAuth.getInstance().currentUser?.displayName?.ifBlank { "أمجد" } ?: "أمجد"
        } catch (e: Exception) {
            "أمجد"
        }
    }

    val arabicDateStr = remember {
        com.example.util.DateFormatters.todayArabicFull()
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            haptic.tap()
            viewModel.refresh()
        },
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .testTag("teacher_dashboard_screen"),
        contentPadding = PaddingValues(bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ==========================================
        // 1. TOP HEADER & BRANDING (Clean White Bar)
        // ==========================================
        item(key = "dashboard_header", contentType = "header") {
            TeacherDashboardHeader(
                teacherName = teacherName,
                arabicDate = arabicDateStr,
                unreadCount = unreadCount,
                isRefreshing = isRefreshing,
                onRefreshClick = {
                    haptic.tap()
                    viewModel.refresh()
                },
                onGlobalSearchClick = {
                    haptic.tap()
                    onNavigateToGlobalSearch()
                },
                onNotificationsClick = onNavigateToNotifications,
                onSettingsClick = onNavigateToSettings,
                onLogoutClick = onLogout
            )
        }

        // ==========================================
        // 2. ERROR STATE BANNER (IF ANY)
        // ==========================================
        if (errorMessage != null) {
            item(key = "dashboard_error_banner", contentType = "banner") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ErrorContainer,
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = ErrorRed)
                            Text(
                                errorMessage ?: "",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { viewModel.refresh() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ErrorRed,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("إعادة المحاولة", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // ==========================================
        // 2.5 FIRST-RUN STARTER DATA BANNER (IF 0 STUDENTS)
        // ==========================================
        if (kpiStats.totalStudents == 0) {
            item(key = "dashboard_starter_banner", contentType = "banner") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PrimaryContainerTeal,
                    border = BorderStroke(1.dp, PrimaryTeal.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SurfaceWhite),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.DatasetLinked,
                                    contentDescription = null,
                                    tint = PrimaryTeal,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "تهيئة فصول وطلاب افتراضيين",
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "لم يتم العثور على طلاب مسجلين. اضغط لتهيئة بيانات تجريبية فوراً.",
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { viewModel.seedDemoData() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryTeal,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("تهيئة الآن", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // ==========================================
        // 3. SMART DAILY FOLLOW-UP (المتابعة اليومية الذكية)
        // ==========================================
        item(key = "dashboard_daily_followup", contentType = "daily_followup") {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                SmartDailyFollowUpCard(
                    uiState = followUpUiState,
                    isSaving = isFollowUpSaving,
                    successMessage = followUpMessage,
                    onSelectSection = { section ->
                        dailyFollowUpViewModel.selectSection(section)
                        EducationalSectionManager.selectSection(section)
                    },
                    onMarkAllPresent = {
                        haptic.tap()
                        dailyFollowUpViewModel.markAllPresent()
                    },
                    onSaveAll = {
                        haptic.confirm()
                        dailyFollowUpViewModel.saveAllFollowUp()
                    },
                    onUpdateAttendanceStatus = { studentId, status ->
                        haptic.tap()
                        dailyFollowUpViewModel.updateAttendanceStatus(studentId, status)
                    },
                    onNavigateToDailyFollowUp = onNavigateToDailyFollowUp,
                    onNavigateToStudentDetail = onNavigateToStudentDetail
                )
            }
        }

        // ==========================================
        // 4. QUICK STATS BENTO GRID (نظرة سريعة)
        // ==========================================
        item(key = "dashboard_quick_stats", contentType = "quick_stats") {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                QuickStatsGrid(
                    kpiStats = kpiStats,
                    currentSection = currentSection,
                    onNavigateToStudents = onNavigateToStudents,
                    onNavigateToAttendance = onNavigateToAttendance,
                    onNavigateToQuran = onNavigateToQuran,
                    onNavigateToAssignments = onNavigateToAssignments,
                    onNavigateToExams = onNavigateToExams
                )
            }
        }

        // ==========================================
        // 5. COMPACT MONTHLY REPORTS EMBEDDED SECTION
        // ==========================================
        item(key = "dashboard_monthly_reports", contentType = "monthly_reports") {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                MonthlyReportsSection(
                    viewModel = monthlyReportsViewModel,
                    onNavigateToFullReports = onNavigateToMonthlyReports
                )
            }
        }

        // ==========================================
        // 6. RECENT NOTIFICATIONS (آخر الإشعارات)
        // ==========================================
        item(key = "dashboard_notifications", contentType = "notifications") {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                LatestNotificationsCard(
                    notifications = latestNotifications,
                    unreadCount = unreadCount,
                    onNavigateToNotifications = onNavigateToNotifications
                )
            }
        }

        // ==========================================
        // 7. LIVE STUDENT ACTIVITY FEED (نشاط الطلاب)
        // ==========================================
        item(key = "dashboard_activity_feed", contentType = "activity_feed") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionTitleBadge(
                    title = "نشاط الطلاب المباشر",
                    subtitle = "أحدث العمليات والتسليمات",
                    color = PrimaryTeal
                )

                if (recentActivities.isEmpty()) {
                    EmptyActivityCard(message = "لا توجد أنشطة مسجلة مؤخراً في هذا القسم")
                } else {
                    recentActivities.take(3).forEach { act ->
                        StudentActivityFeedCard(
                            activity = act,
                            onClick = { onNavigateToStudentDetail(act.studentId) }
                        )
                    }
                }
            }
        }

        // ==========================================
        // 8. STUDENTS NEEDING FOLLOW-UP (يحتاجون إلى متابعة)
        // ==========================================
        if (followUpItems.isNotEmpty()) {
            item(key = "dashboard_followup_alerts", contentType = "followup_alerts") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionTitleBadge(
                        title = "يحتاجون إلى متابعة",
                        subtitle = "تنبيهات ذكية للغياب أو الدرجات",
                        color = ErrorRed
                    )

                    followUpItems.take(3).forEach { item ->
                        FollowUpStudentCard(
                            item = item,
                            onClick = { onNavigateToStudentDetail(item.student.id) }
                        )
                    }
                }
            }
        }

        // ==========================================
        // 9. DASHBOARD SHORTCUT BENTO GRID (اختصارات سريعة)
        // ==========================================
        item(key = "dashboard_shortcuts", contentType = "shortcuts") {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                QuickActionsGrid(
                    currentSection = currentSection,
                    onNavigateToStudents = onNavigateToStudents,
                    onNavigateToAttendance = onNavigateToAttendance,
                    onNavigateToQuran = onNavigateToQuran,
                    onNavigateToExams = onNavigateToExams,
                    onNavigateToAssignments = onNavigateToAssignments,
                    onNavigateToSchedule = onNavigateToSchedule,
                    onNavigateToReports = onNavigateToReports,
                    onNavigateToHonorRoll = onNavigateToHonorRoll,
                    onNavigateToCertificates = onNavigateToCertificates
                )
            }
        }
    }
    }
}

// ========================================================================
// SUB-COMPOSABLES & CLEAN BENTO UI MODULES
// ========================================================================

@Composable
private fun TeacherDashboardHeader(
    teacherName: String,
    arabicDate: String,
    unreadCount: Int,
    isRefreshing: Boolean,
    onRefreshClick: () -> Unit,
    onGlobalSearchClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    val haptic = com.example.ui.components.rememberHapticPerformer()
    val rotation by animateFloatAsState(
        targetValue = if (isRefreshing) 360f else 0f,
        animationSpec = if (isRefreshing) infiniteRepeatable(tween(800, easing = LinearEasing)) else tween(300),
        label = "refresh_rotation"
    )

    Surface(
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, OutlineBorder)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_app_logo),
                            contentDescription = "شعار الأستاذ أمجد",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مرحباً، أ. $teacherName",
                            style = MaterialTheme.typography.titleLarge,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "منصات الأستاذ أمجد المحمدي",
                            style = MaterialTheme.typography.labelMedium,
                            color = PrimaryTeal,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Clean Action Icons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = onRefreshClick,
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceSubtle,
                        border = BorderStroke(1.dp, OutlineBorder),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "تحديث",
                                tint = PrimaryTeal,
                                modifier = Modifier
                                    .size(19.dp)
                                    .rotate(rotation)
                            )
                        }
                    }

                    Surface(
                        onClick = onNotificationsClick,
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceSubtle,
                        border = BorderStroke(1.dp, OutlineBorder),
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("notifications_header_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            BadgedBox(
                                badge = {
                                    if (unreadCount > 0) {
                                        Badge(
                                            containerColor = ErrorRed,
                                            contentColor = Color.White
                                        ) {
                                            Text("$unreadCount", fontSize = 9.sp)
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.Default.Notifications,
                                    contentDescription = "الإشعارات",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    ProfessionalSettingsButton(
                        onClick = onSettingsClick,
                        modifier = Modifier.testTag("header_settings_button")
                    )

                    Surface(
                        onClick = onLogoutClick,
                        shape = RoundedCornerShape(12.dp),
                        color = ErrorContainer,
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.25f)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "تسجيل الخروج",
                                tint = ErrorRed,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            // Date Pill + Quick Dark/Light Theme Switch Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = SurfaceSubtle,
                    border = BorderStroke(1.dp, OutlineBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = PrimaryTeal,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = arabicDate,
                            fontSize = 12.sp,
                            color = TextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                val isDarkNow = AppThemeState.isDark
                Surface(
                    onClick = {
                        haptic.tap()
                        AppThemeManager.toggleDarkLight(currentlyDark = isDarkNow)
                    },
                    shape = RoundedCornerShape(50.dp),
                    color = if (isDarkNow) SecondaryContainerAmber else PrimaryContainerTeal,
                    border = BorderStroke(
                        1.dp,
                        if (isDarkNow) SecondaryAmber.copy(alpha = 0.35f) else PrimaryTeal.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.testTag("dashboard_theme_toggle_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (isDarkNow) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "تبديل مظهر التطبيق",
                            tint = if (isDarkNow) SecondaryAmber else PrimaryTeal,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isDarkNow) "الوضع الفاتح" else "الوضع الداكن",
                            fontSize = 11.5.sp,
                            color = if (isDarkNow) SecondaryAmber else PrimaryTeal,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Global Smart Search Bar Trigger
            Surface(
                onClick = onGlobalSearchClick,
                shape = RoundedCornerShape(12.dp),
                color = SurfaceSubtle,
                border = BorderStroke(1.dp, OutlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("dashboard_global_search_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "البحث الشامل",
                        tint = PrimaryTeal,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "بحث سريع عن طالب، اختبار، واجب، أو سجل...",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickStatsGrid(
    kpiStats: DashboardKpiStats,
    currentSection: EducationalSection,
    onNavigateToStudents: () -> Unit,
    onNavigateToAttendance: () -> Unit,
    onNavigateToQuran: () -> Unit,
    onNavigateToAssignments: () -> Unit,
    onNavigateToExams: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatKpiCard(
                title = "إجمالي الطلاب",
                value = "${kpiStats.totalStudents}",
                icon = Icons.Default.Groups,
                accentColor = PrimaryTeal,
                containerTint = PrimaryContainerTeal,
                modifier = Modifier.weight(1f),
                testTag = "kpi_total_students",
                onClick = onNavigateToStudents
            )
            StatKpiCard(
                title = "حضور اليوم",
                value = "${kpiStats.todayPresentCount}",
                icon = Icons.Default.CheckCircle,
                accentColor = SuccessGreen,
                containerTint = SuccessContainer,
                modifier = Modifier.weight(1f),
                testTag = "kpi_today_present",
                onClick = onNavigateToAttendance
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatKpiCard(
                title = "غياب اليوم",
                value = "${kpiStats.todayAbsentCount}",
                icon = Icons.Default.Cancel,
                accentColor = if (kpiStats.todayAbsentCount > 0) ErrorRed else TextSecondary,
                containerTint = if (kpiStats.todayAbsentCount > 0) ErrorContainer else SurfaceSubtle,
                modifier = Modifier.weight(1f),
                testTag = "kpi_today_absent",
                onClick = onNavigateToAttendance
            )
            if (currentSection == EducationalSection.QURAN) {
                StatKpiCard(
                    title = "إنجاز التسميع",
                    value = "${kpiStats.todayMemorizationCount + kpiStats.todayRevisionCount}",
                    icon = Icons.Default.MenuBook,
                    accentColor = SecondaryAmber,
                    containerTint = SecondaryContainerAmber,
                    modifier = Modifier.weight(1f),
                    testTag = "kpi_today_achievement",
                    onClick = onNavigateToQuran
                )
            } else {
                StatKpiCard(
                    title = "الواجبات والاختبارات",
                    value = "${kpiStats.totalAssignmentsCount + kpiStats.totalExamsCount}",
                    icon = Icons.Default.Assignment,
                    accentColor = SecondaryAmber,
                    containerTint = SecondaryContainerAmber,
                    modifier = Modifier.weight(1f),
                    testTag = "kpi_today_tasks",
                    onClick = onNavigateToAssignments
                )
            }
        }
    }
}

@Composable
private fun SmartDailyFollowUpCard(
    uiState: DailyFollowUpUiState,
    isSaving: Boolean,
    successMessage: String?,
    onSelectSection: (EducationalSection) -> Unit,
    onMarkAllPresent: () -> Unit,
    onSaveAll: () -> Unit,
    onUpdateAttendanceStatus: (String, AttendanceStatus) -> Unit,
    onNavigateToDailyFollowUp: () -> Unit,
    onNavigateToStudentDetail: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .testTag("smart_daily_follow_up_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, OutlineBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PrimaryContainerTeal),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.FactCheck,
                            contentDescription = null,
                            tint = PrimaryTeal,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "المتابعة اليومية الذكية",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (uiState.section == EducationalSection.QURAN) "حلقة ربيعة بن كعب" else "المدرسة الحكومية",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = PrimaryContainerTeal,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50.dp))
                        .clickable { onNavigateToDailyFollowUp() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "فتح المتابعة",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryTeal,
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = PrimaryTeal,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            // 2. Capsule Segmented Section Switcher (50dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50.dp))
                    .background(SurfaceSubtle)
                    .border(1.dp, OutlineBorder, RoundedCornerShape(50.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val isQuran = uiState.section == EducationalSection.QURAN
                val isSchool = uiState.section == EducationalSection.SCHOOL

                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = if (isQuran) PrimaryTeal else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50.dp))
                        .clickable { onSelectSection(EducationalSection.QURAN) }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "حلقة ربيعة بن كعب",
                            fontSize = 12.sp,
                            fontWeight = if (isQuran) FontWeight.Bold else FontWeight.Medium,
                            color = if (isQuran) Color.White else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = if (isSchool) SecondaryAmber else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50.dp))
                        .clickable { onSelectSection(EducationalSection.SCHOOL) }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "المدرسة الحكومية",
                            fontSize = 12.sp,
                            fontWeight = if (isSchool) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSchool) Color.White else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 3. Action Buttons (12dp corners)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SuccessContainer,
                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onMarkAllPresent() }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "الكل حاضر",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PrimaryTeal,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !isSaving) { onSaveAll() }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "جاري الحفظ...",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Save,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "حفظ (${uiState.studentsList.size})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Feedback Banner
            if (!successMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SuccessContainer,
                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = successMessage,
                        fontSize = 12.sp,
                        color = SuccessGreen,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // 4. Compact Student Rows Preview (Top 3)
            if (uiState.studentsList.isEmpty()) {
                Text(
                    text = "لا توجد بيانات طلاب متاحة حالياً",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    textAlign = TextAlign.Center
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.studentsList.take(3).forEach { item ->
                        CompactFollowUpStudentRow(
                            item = item,
                            onToggleAttendance = { nextStatus ->
                                onUpdateAttendanceStatus(item.student.id, nextStatus)
                            },
                            onClick = { onNavigateToStudentDetail(item.student.id) }
                        )
                    }
                    if (uiState.studentsList.size > 3) {
                        Text(
                            text = "+ ${uiState.studentsList.size - 3} طلاب إضافيين في قائمة المتابعة (عرض الكل)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = PrimaryTeal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onNavigateToDailyFollowUp() }
                                .padding(vertical = 4.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactFollowUpStudentRow(
    item: StudentFollowUpItemState,
    onToggleAttendance: (AttendanceStatus) -> Unit,
    onClick: () -> Unit
) {
    val (dotColor, bgColor, label) = when (item.attendanceStatus) {
        AttendanceStatus.PRESENT -> Triple(SuccessGreen, SuccessContainer, "حاضر")
        AttendanceStatus.ABSENT -> Triple(ErrorRed, ErrorContainer, "غائب")
        AttendanceStatus.EXCUSED -> Triple(SecondaryAmber, SecondaryContainerAmber, "مستأذن")
        AttendanceStatus.LATE -> Triple(WarningAmber, WarningContainer, "متأخر")
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceSubtle,
        border = BorderStroke(1.dp, OutlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(dotColor, CircleShape)
                )
                Text(
                    text = item.student.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(50.dp),
                color = bgColor,
                border = BorderStroke(1.dp, dotColor.copy(alpha = 0.35f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(50.dp))
                    .clickable {
                        val next = when (item.attendanceStatus) {
                            AttendanceStatus.PRESENT -> AttendanceStatus.ABSENT
                            AttendanceStatus.ABSENT -> AttendanceStatus.EXCUSED
                            AttendanceStatus.EXCUSED -> AttendanceStatus.PRESENT
                            AttendanceStatus.LATE -> AttendanceStatus.PRESENT
                        }
                        onToggleAttendance(next)
                    }
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = dotColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun LatestNotificationsCard(
    notifications: List<com.example.domain.model.Notification>,
    unreadCount: Int,
    onNavigateToNotifications: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, OutlineBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SecondaryContainerAmber),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = SecondaryAmber,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Text(
                        text = "آخر الإشعارات والتنبيهات",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (unreadCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = ErrorRed
                        ) {
                            Text(
                                text = "$unreadCount",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = SurfaceSubtle,
                    border = BorderStroke(1.dp, OutlineBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50.dp))
                        .clickable { onNavigateToNotifications() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "عرض الكل",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = PrimaryTeal,
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = PrimaryTeal,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            if (notifications.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceSubtle)
                        .border(1.dp, OutlineBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsNone,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "لا توجد إشعارات جديدة حالياً",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
            } else {
                notifications.take(2).forEach { notif ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceSubtle)
                            .border(1.dp, OutlineBorder, RoundedCornerShape(12.dp))
                            .clickable { onNavigateToNotifications() }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    if (notif.isRead) OutlineBorder else PrimaryTeal,
                                    CircleShape
                                )
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = notif.title.ifBlank { "تنبيه جديد" },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = notif.displayBody,
                                fontSize = 12.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (notif.time.isNotBlank()) {
                            Text(
                                text = notif.time,
                                fontSize = 11.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionsGrid(
    currentSection: EducationalSection,
    onNavigateToStudents: () -> Unit,
    onNavigateToAttendance: () -> Unit,
    onNavigateToQuran: () -> Unit,
    onNavigateToExams: () -> Unit,
    onNavigateToAssignments: () -> Unit,
    onNavigateToSchedule: () -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToHonorRoll: () -> Unit,
    onNavigateToCertificates: (String?) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        com.example.ui.components.SectionHeader(
            title = "اختصارات سريعة",
            accentColor = PrimaryTeal
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionGridCard(
                title = "الطلاب",
                icon = Icons.Default.Groups,
                color = PrimaryTeal,
                bgTint = PrimaryContainerTeal,
                modifier = Modifier.weight(1f),
                onClick = onNavigateToStudents
            )
            QuickActionGridCard(
                title = "الحضور",
                icon = Icons.Default.FactCheck,
                color = SuccessGreen,
                bgTint = SuccessContainer,
                modifier = Modifier.weight(1f),
                onClick = onNavigateToAttendance
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionGridCard(
                title = "الاختبارات",
                icon = Icons.Default.Quiz,
                color = AccentPurple,
                bgTint = AccentPurple.copy(alpha = 0.12f),
                modifier = Modifier.weight(1f),
                onClick = onNavigateToExams
            )
            QuickActionGridCard(
                title = "الواجبات",
                icon = Icons.Default.Assignment,
                color = SecondaryAmber,
                bgTint = SecondaryContainerAmber,
                modifier = Modifier.weight(1f),
                onClick = onNavigateToAssignments
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionGridCard(
                title = "الحفظ",
                icon = Icons.Default.MenuBook,
                color = PrimaryTeal,
                bgTint = PrimaryContainerTeal,
                modifier = Modifier.weight(1f),
                onClick = onNavigateToQuran
            )
            QuickActionGridCard(
                title = "المراجعة",
                icon = Icons.Default.Autorenew,
                color = InfoBlue,
                bgTint = InfoContainer,
                modifier = Modifier.weight(1f),
                onClick = onNavigateToQuran
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionGridCard(
                title = "التقارير",
                icon = Icons.Default.Summarize,
                color = PrimaryTeal,
                bgTint = PrimaryContainerTeal,
                modifier = Modifier.weight(1f),
                onClick = onNavigateToReports
            )
            QuickActionGridCard(
                title = "الجدول",
                icon = Icons.Default.CalendarMonth,
                color = InfoBlue,
                bgTint = InfoContainer,
                modifier = Modifier.weight(1f),
                onClick = onNavigateToSchedule
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionGridCard(
                title = "لوحة الشرف",
                icon = Icons.Default.EmojiEvents,
                color = SecondaryAmber,
                bgTint = SecondaryContainerAmber,
                modifier = Modifier.weight(1f),
                onClick = onNavigateToHonorRoll
            )
            QuickActionGridCard(
                title = "شهادات التقدير",
                icon = Icons.Default.WorkspacePremium,
                color = SuccessGreen,
                bgTint = SuccessContainer,
                modifier = Modifier.weight(1f),
                onClick = { onNavigateToCertificates(null) }
            )
        }
    }
}

@Composable
private fun QuickActionGridCard(
    title: String,
    icon: ImageVector,
    color: Color,
    bgTint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        shadowElevation = 0.dp,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatKpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    containerTint: Color,
    modifier: Modifier = Modifier,
    testTag: String = "",
    onClick: () -> Unit = {}
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        shadowElevation = 0.dp,
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(containerTint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = value,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }
    }
}

@Composable
private fun StudentActivityFeedCard(
    activity: DashboardActivityItem,
    onClick: () -> Unit
) {
    val (icon, color, bgTint) = when (activity.type) {
        DashboardActivityType.MEMORIZATION -> Triple(Icons.Default.MenuBook, PrimaryTeal, PrimaryContainerTeal)
        DashboardActivityType.REVISION -> Triple(Icons.Default.Autorenew, AccentPurple, AccentPurple.copy(alpha = 0.12f))
        DashboardActivityType.EXAM_SUBMISSION -> Triple(Icons.Default.Quiz, InfoBlue, InfoContainer)
        DashboardActivityType.ASSIGNMENT_SUBMISSION -> Triple(Icons.Default.Assignment, SecondaryAmber, SecondaryContainerAmber)
        DashboardActivityType.ATTENDANCE -> Triple(Icons.Default.FactCheck, SuccessGreen, SuccessContainer)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        activity.studentName,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(activity.date, fontSize = 11.sp, color = TextSecondary)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${activity.title}: ${activity.subtitle}",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (activity.scoreText != null) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = bgTint
                        ) {
                            Text(
                                activity.scoreText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = color,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FollowUpStudentCard(
    item: DashboardFollowUpItem,
    onClick: () -> Unit
) {
    val (color, bgTint) = when (item.severity) {
        ActionSeverity.CRITICAL -> ErrorRed to ErrorContainer
        ActionSeverity.WARNING -> WarningAmber to WarningContainer
        ActionSeverity.INFO -> PrimaryTeal to PrimaryContainerTeal
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bgTint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(item.student.name, fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 14.sp)
                    Text(item.reason, fontSize = 12.sp, color = color, fontWeight = FontWeight.Medium)
                }
            }

            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "عرض",
                tint = TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun EmptyActivityCard(message: String) {
    com.example.ui.components.EmptyState(
        title = message,
        icon = Icons.Default.NotificationsOff,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

@Composable
private fun SectionTitleBadge(
    title: String,
    subtitle: String,
    color: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(50.dp))
                    .background(color)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = TextSecondary,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
