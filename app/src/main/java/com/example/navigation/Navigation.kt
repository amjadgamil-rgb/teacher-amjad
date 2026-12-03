
package com.example.navigation
import kotlinx.coroutines.tasks.await
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.automirrored.filled.ArrowBack

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.presentation.dashboard.DashboardScreen
import com.example.presentation.students.StudentsScreen
import com.example.presentation.assignments.AssignmentsScreen
import com.example.presentation.exams.ExamsScreen
import com.example.presentation.classes.ClassesScreen
import com.example.presentation.results.ResultsScreen
import com.example.presentation.students.AddEditStudentScreen
import com.example.presentation.students.StudentDetailScreen
import kotlinx.serialization.Serializable

@Serializable
object DashboardRoute

@Serializable
object StudentsRoute

@Serializable
object AssignmentsRoute

@Serializable
object ExamsRoute

@Serializable
object ResultsRoute

@Serializable
object AnalyticsRoute

@Serializable
object ClassesRoute

@Serializable
data class ClassDetailRoute(val classId: String)

@Serializable
data class AddEditStudentRoute(val studentId: String? = null)

@Serializable
data class StudentDetailRoute(val studentId: String)

@Serializable
data class AddEditAssignmentRoute(val assignmentId: String? = null)

@Serializable
data class AssignmentDetailRoute(val assignmentId: String)

@Serializable
data class SubmissionsRoute(val assignmentId: String)

@Serializable
data class AddEditExamRoute(val examId: String? = null)

@Serializable
object ImportExamRoute

@Serializable
data class ExamDetailRoute(val examId: String)

@Serializable
data class ExamResultsRoute(val examId: String)

@Serializable
data class TeacherExamResultReportRoute(val examId: String, val submissionId: String)

@Serializable
data class TeacherOralExamSessionRoute(val examId: String, val studentId: String? = null)

@Serializable
object QuestionBankRoute

@Serializable
object StudentDashboardRoute

@Serializable
object StudentAssignmentsRoute

@Serializable
data class StudentAssignmentDetailRoute(val assignmentId: String)

@Serializable
object StudentExamsRoute

@Serializable
data class StudentExamDetailRoute(val examId: String)

@Serializable
data class TakeExamRoute(val examId: String)

@Serializable
data class StudentExamResultRoute(val examId: String)

@Serializable
data class ReviewExamRoute(val examId: String)

@Serializable
object AttendanceRoute

@Serializable
object AttendanceHistoryRoute

@Serializable
object AttendanceReportsRoute

@Serializable
object QuranRoute

@Serializable
object QuranReportsRoute

@Serializable
object StudentQuranRoute

@Serializable
object NotificationsRoute

@Serializable
data class NotificationDetailRoute(val notificationId: String)

@Serializable
object NotificationSettingsRoute

@Serializable
object AnnouncementsRoute

@Serializable
object StudentAnnouncementsRoute

@Serializable
data class AddEditAnnouncementRoute(val announcementId: String?)

@Serializable
object ReportsRoute

@Serializable
data class StudentReportRoute(val studentId: String)

@Serializable
object BackupRoute
@Serializable
object GlobalSearchRoute
@Serializable
object AuditLogRoute
@Serializable
object LoginRoute

@Serializable
object RegisterRoute

@Serializable
object SettingsRoute

@Serializable
object UserManagementRoute

@Serializable
object ScheduleRoute

@Serializable
object StudentScheduleRoute

@Serializable
object TeacherSectionSelectionRoute

@Serializable
object StudentPerformanceTrackerRoute

@Serializable
data class StudentPerformanceDetailRoute(val studentId: String)

@Serializable
data class Student360ProfileRoute(val studentId: String)

@Serializable
object TeacherDailyLogRoute

@Serializable
object TeacherDailyCommandCenterRoute

@Serializable
object TeacherDailyFollowUpRoute

@Serializable
object MonthlyReportsRoute

@Serializable
object CommunicationRoute

@Serializable
data class ConversationDetailRoute(val conversationId: String, val studentId: String)

@Serializable
object HonorRollRoute

@Serializable
data class CertificatesRoute(val studentId: String? = null)

@Composable
private fun AppBottomBarSection(
    navController: androidx.navigation.NavHostController,
    userRole: com.example.domain.model.UserRole
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route ?: ""
    
    val currentUser = remember(userRole, currentRoute) {
        try { com.example.data.FirebaseInitializer.auth.currentUser } catch (e: Exception) { null }
    }
    val isTeacherUi = userRole == com.example.domain.model.UserRole.TEACHER || userRole == com.example.domain.model.UserRole.ADMIN
    val isStudentUi = userRole == com.example.domain.model.UserRole.STUDENT
    
    val hideBottomBarRoutes = remember {
        listOf(
            "LoginRoute",
            "RegisterRoute",
            "TeacherSectionSelectionRoute"
        )
    }
    val shouldHideBottomBar = remember(currentRoute) {
        hideBottomBarRoutes.any { currentRoute.contains(it) }
    }

    val showTeacherBottomBar = currentUser != null && isTeacherUi && userRole != com.example.domain.model.UserRole.UNASSIGNED && !shouldHideBottomBar
    val showStudentBottomBar = currentUser != null && isStudentUi && userRole != com.example.domain.model.UserRole.UNASSIGNED && !shouldHideBottomBar

    if (showTeacherBottomBar) {
        val teacherNavItems = remember {
            listOf(
                NavigationItem(DashboardRoute, "DashboardRoute", "الرئيسية", Icons.Default.Dashboard),
                NavigationItem(StudentsRoute, "StudentsRoute", "الطلاب", Icons.Default.Groups),
                NavigationItem(AttendanceRoute, "AttendanceRoute", "الحضور", Icons.Default.FactCheck),
                NavigationItem(ExamsRoute, "ExamsRoute", "الاختبارات", Icons.Default.Quiz),
                NavigationItem(AssignmentsRoute, "AssignmentsRoute", "الواجبات", Icons.Default.Assignment),
                NavigationItem(ScheduleRoute, "ScheduleRoute", "الجدول", Icons.Default.CalendarMonth),
                NavigationItem(SettingsRoute, "SettingsRoute", "الإعدادات", Icons.Default.Settings)
            )
        }
        val teacherAppNavItems = remember(teacherNavItems) {
            teacherNavItems.map { item ->
                com.example.ui.components.AppNavItem(
                    id = item.routeKey,
                    title = item.title,
                    icon = item.icon,
                    testTag = "teacher_nav_${item.routeKey}"
                )
            }
        }
        val currentSelectedId = remember(currentRoute) {
            teacherNavItems.firstOrNull { item ->
                currentRoute.contains(item.routeKey)
            }?.routeKey ?: ""
        }

        com.example.ui.components.AppBottomNavigationBar(
            items = teacherAppNavItems,
            selectedId = currentSelectedId,
            onItemSelected = { selectedId ->
                if (selectedId == currentSelectedId) return@AppBottomNavigationBar
                val targetItem = teacherNavItems.firstOrNull { it.routeKey == selectedId }
                targetItem?.let { item ->
                    navController.navigate(item.route) {
                        popUpTo(DashboardRoute) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        )
    } else if (showStudentBottomBar) {
        val studentNavItems = remember {
            listOf(
                NavigationItem(StudentDashboardRoute, "StudentDashboardRoute", "الرئيسية", Icons.Default.Home),
                NavigationItem(StudentQuranRoute, "StudentQuranRoute", "الحفظ", Icons.Default.MenuBook),
                NavigationItem(StudentAssignmentsRoute, "StudentAssignmentsRoute", "الواجبات", Icons.Default.Assignment),
                NavigationItem(StudentExamsRoute, "StudentExamsRoute", "الاختبارات", Icons.Default.Quiz),
                NavigationItem(StudentScheduleRoute, "StudentScheduleRoute", "الجدول", Icons.Default.CalendarMonth)
            )
        }
        val studentAppNavItems = remember(studentNavItems) {
            studentNavItems.map { item ->
                com.example.ui.components.AppNavItem(
                    id = item.routeKey,
                    title = item.title,
                    icon = item.icon,
                    testTag = "student_nav_${item.routeKey}"
                )
            }
        }
        val currentSelectedId = remember(currentRoute) {
            studentNavItems.firstOrNull { item ->
                currentRoute.contains(item.routeKey)
            }?.routeKey ?: ""
        }

        com.example.ui.components.AppBottomNavigationBar(
            items = studentAppNavItems,
            selectedId = currentSelectedId,
            onItemSelected = { selectedId ->
                if (selectedId == currentSelectedId) return@AppBottomNavigationBar
                val targetItem = studentNavItems.firstOrNull { it.routeKey == selectedId }
                targetItem?.let { item ->
                    navController.navigate(item.route) {
                        popUpTo(StudentDashboardRoute) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        )
    }
}

@Composable
private fun AppNavigationRailSection(
    navController: androidx.navigation.NavHostController,
    userRole: com.example.domain.model.UserRole
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ""
    val haptic = com.example.ui.components.rememberHapticPerformer()

    val currentUser = remember(userRole, currentRoute) {
        try { com.example.data.FirebaseInitializer.auth.currentUser } catch (e: Exception) { null }
    }
    val isTeacherUi = userRole == com.example.domain.model.UserRole.TEACHER || userRole == com.example.domain.model.UserRole.ADMIN
    val isStudentUi = userRole == com.example.domain.model.UserRole.STUDENT

    val hideRoutes = remember {
        listOf("LoginRoute", "RegisterRoute", "TeacherSectionSelectionRoute")
    }
    val shouldHide = remember(currentRoute) {
        hideRoutes.any { currentRoute.contains(it) }
    }

    val showTeacherRail = currentUser != null && isTeacherUi && userRole != com.example.domain.model.UserRole.UNASSIGNED && !shouldHide
    val showStudentRail = currentUser != null && isStudentUi && userRole != com.example.domain.model.UserRole.UNASSIGNED && !shouldHide

    val navItems = remember(showTeacherRail, showStudentRail) {
        when {
            showTeacherRail -> listOf(
                NavigationItem(DashboardRoute, "DashboardRoute", "الرئيسية", Icons.Default.Dashboard),
                NavigationItem(StudentsRoute, "StudentsRoute", "الطلاب", Icons.Default.Groups),
                NavigationItem(AttendanceRoute, "AttendanceRoute", "الحضور", Icons.Default.FactCheck),
                NavigationItem(ExamsRoute, "ExamsRoute", "الاختبارات", Icons.Default.Quiz),
                NavigationItem(AssignmentsRoute, "AssignmentsRoute", "الواجبات", Icons.Default.Assignment),
                NavigationItem(ScheduleRoute, "ScheduleRoute", "الجدول", Icons.Default.CalendarMonth),
                NavigationItem(SettingsRoute, "SettingsRoute", "الإعدادات", Icons.Default.Settings)
            )
            showStudentRail -> listOf(
                NavigationItem(StudentDashboardRoute, "StudentDashboardRoute", "الرئيسية", Icons.Default.Home),
                NavigationItem(StudentQuranRoute, "StudentQuranRoute", "الحفظ", Icons.Default.MenuBook),
                NavigationItem(StudentAssignmentsRoute, "StudentAssignmentsRoute", "الواجبات", Icons.Default.Assignment),
                NavigationItem(StudentExamsRoute, "StudentExamsRoute", "الاختبارات", Icons.Default.Quiz),
                NavigationItem(StudentScheduleRoute, "StudentScheduleRoute", "الجدول", Icons.Default.CalendarMonth)
            )
            else -> emptyList()
        }
    }

    if (navItems.isEmpty()) return

    val currentSelectedId = remember(currentRoute, navItems) {
        navItems.firstOrNull { currentRoute.contains(it.routeKey) }?.routeKey ?: ""
    }
    val rootRoute: Any = if (showTeacherRail) DashboardRoute else StudentDashboardRoute

    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxHeight()
            .testTag("adaptive_navigation_rail")
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        navItems.forEach { item ->
            val selected = item.routeKey == currentSelectedId
            NavigationRailItem(
                selected = selected,
                onClick = {
                    if (selected) return@NavigationRailItem
                    haptic.tap()
                    navController.navigate(item.route) {
                        popUpTo(rootRoute) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = {
                    Text(
                        text = item.title,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("rail_nav_${item.routeKey}")
            )
        }
    }
}

@Composable
fun StudentPreviewBanner(
    onExitPreview: () -> Unit
) {
    Surface(
        color = Color(0xFF0F766E),
        contentColor = Color.White,
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("banner_student_preview")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFEF3C7))
                )
                Text(
                    text = "أنت في وضع معاينة الطالب التجريبي",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = onExitPreview,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF0F766E)
                ),
                shape = RoundedCornerShape(50.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.testTag("btn_exit_student_preview")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "العودة لحساب المعلم",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun MainAppNavigation() {
    val navController = rememberNavController()
    val startDest: Any = remember {
        val currentUser = try { com.example.data.FirebaseInitializer.auth.currentUser } catch (e: Exception) { null }
        val role = com.example.domain.auth.UserRoleManager.currentRole.value
        val isResolved = com.example.domain.auth.UserRoleManager.isRoleResolved.value
        if (currentUser != null && isResolved && role != com.example.domain.model.UserRole.UNASSIGNED) {
            if (role == com.example.domain.model.UserRole.TEACHER || role == com.example.domain.model.UserRole.ADMIN) {
                DashboardRoute
            } else {
                StudentDashboardRoute
            }
        } else {
            LoginRoute
        }
    }
    val userRole by com.example.domain.auth.UserRoleManager.currentRole.collectAsStateWithLifecycle()
    val isPreviewingAsStudent by com.example.domain.auth.UserRoleManager.isPreviewingAsStudent.collectAsStateWithLifecycle()
    val isTeacherUi = userRole == com.example.domain.model.UserRole.TEACHER || userRole == com.example.domain.model.UserRole.ADMIN

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.systemBars,
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (isPreviewingAsStudent) {
                        StudentPreviewBanner(
                            onExitPreview = {
                                com.example.domain.auth.UserRoleManager.toggleStudentPreview(false)
                                navController.navigate(DashboardRoute) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        )
                    }
                    com.example.ui.components.LiveSyncStatusBanner()
                }
            },
            bottomBar = {
                if (!isWideScreen) {
                    AppBottomBarSection(
                        navController = navController,
                        userRole = userRole
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                if (isWideScreen) {
                    AppNavigationRailSection(
                        navController = navController,
                        userRole = userRole
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = startDest,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (isWideScreen) Modifier.widthIn(max = 1080.dp) else Modifier)
                            .background(MaterialTheme.colorScheme.background),
            enterTransition = {
                androidx.compose.animation.fadeIn(
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = 190,
                        easing = androidx.compose.animation.core.FastOutSlowInEasing
                    )
                ) + androidx.compose.animation.scaleIn(
                    initialScale = 0.985f,
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = 190,
                        easing = androidx.compose.animation.core.FastOutSlowInEasing
                    )
                )
            },
            exitTransition = {
                androidx.compose.animation.fadeOut(
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = 140,
                        easing = androidx.compose.animation.core.FastOutSlowInEasing
                    )
                )
            },
            popEnterTransition = {
                androidx.compose.animation.fadeIn(
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = 190,
                        easing = androidx.compose.animation.core.FastOutSlowInEasing
                    )
                )
            },
            popExitTransition = {
                androidx.compose.animation.fadeOut(
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = 140,
                        easing = androidx.compose.animation.core.FastOutSlowInEasing
                    )
                )
            }
        ) {
            composable<LoginRoute> {
                com.example.presentation.auth.LoginScreen(
                    onNavigateToRegister = { navController.navigate(RegisterRoute) },
                    onNavigateToTeacherDashboard = { 
                        navController.navigate(TeacherSectionSelectionRoute) {
                            popUpTo(LoginRoute) { inclusive = true }
                        }
                    },
                    onNavigateToStudentDashboard = {
                        navController.navigate(StudentDashboardRoute) {
                            popUpTo(LoginRoute) { inclusive = true }
                        }
                    }
                )
            }
            composable<RegisterRoute> {
                com.example.presentation.auth.RegisterScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToTeacherDashboard = { 
                        navController.navigate(TeacherSectionSelectionRoute) {
                            popUpTo(LoginRoute) { inclusive = true }
                        }
                    },
                    onNavigateToStudentDashboard = {
                        navController.navigate(StudentDashboardRoute) {
                            popUpTo(LoginRoute) { inclusive = true }
                        }
                    }
                )
            }
            composable<TeacherSectionSelectionRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.section.TeacherSectionSelectionScreen(
                        onSectionSelected = { _ ->
                            navController.navigate(DashboardRoute) {
                                popUpTo(TeacherSectionSelectionRoute) { inclusive = true }
                            }
                        }
                    )
                }
            }
            composable<DashboardRoute> {
                TeacherScreenGuard(navController) {
                    DashboardScreen(
                        onNavigateToStudentDetail = { id -> navController.navigate(StudentDetailRoute(id)) },
                        onNavigateToStudents = { navController.navigate(StudentsRoute) },
                        onNavigateToAssignments = { navController.navigate(AssignmentsRoute) },
                        onNavigateToExams = { navController.navigate(ExamsRoute) },
                        onNavigateToExamResults = { examId -> navController.navigate(ExamResultsRoute(examId)) },
                        onAddExam = { navController.navigate(AddEditExamRoute(null)) },
                        onAddStudent = { navController.navigate(AddEditStudentRoute(null)) },
                        onNavigateToClasses = { navController.navigate(ClassesRoute) },
                        onNavigateToAttendance = { navController.navigate(AttendanceRoute) },
                        onNavigateToAttendanceReports = { navController.navigate(AttendanceReportsRoute) },
                        onNavigateToQuran = { navController.navigate(QuranRoute) },
                        onNavigateToQuranReports = { navController.navigate(QuranReportsRoute) },
                        onNavigateToStudentDashboard = { navController.navigate(StudentDashboardRoute) },
                        onNavigateToNotifications = { navController.navigate(NotificationsRoute) },
                        onNavigateToAnnouncements = { navController.navigate(AnnouncementsRoute) },
                        onNavigateToReports = { navController.navigate(ReportsRoute) },
                        onNavigateToAnalytics = { navController.navigate(AnalyticsRoute) },
                        onNavigateToSchedule = { navController.navigate(ScheduleRoute) },
                        onNavigateToSettings = { navController.navigate(SettingsRoute) },
                        onNavigateToStudentPerformance = { navController.navigate(StudentPerformanceTrackerRoute) },
                        onNavigateToDailyLog = { navController.navigate(TeacherDailyCommandCenterRoute) },
                        onNavigateToDailyFollowUp = { navController.navigate(TeacherDailyFollowUpRoute) },
                        onNavigateToMonthlyReports = { navController.navigate(MonthlyReportsRoute) },
                        onNavigateToCommunication = { navController.navigate(CommunicationRoute) },
                        onNavigateToGlobalSearch = { navController.navigate(GlobalSearchRoute) },
                        onNavigateToHonorRoll = { navController.navigate(HonorRollRoute) },
                        onNavigateToCertificates = { sId -> navController.navigate(CertificatesRoute(sId)) },
                        onSwitchSection = { navController.navigate(TeacherSectionSelectionRoute) },
                        onLogout = {
                            com.example.domain.auth.UserRoleManager.clear()
                            try { com.google.firebase.auth.FirebaseAuth.getInstance().signOut() } catch (e: Exception) {}
                            navController.navigate(LoginRoute) { popUpTo(0) { inclusive = true } }
                        }
                    )
                }
            }
            composable<StudentsRoute> {
                TeacherScreenGuard(navController) {
                    StudentsScreen(
                        onAddStudentClick = { navController.navigate(AddEditStudentRoute(null)) },
                        onStudentClick = { id -> navController.navigate(StudentDetailRoute(id)) },
                        onProfile360Click = { id -> navController.navigate(Student360ProfileRoute(id)) }
                    )
                }
            }
            composable<AddEditStudentRoute> { backStackEntry ->
                TeacherScreenGuard(navController) {
                    val route = backStackEntry.toRoute<AddEditStudentRoute>()
                    AddEditStudentScreen(
                        studentId = route.studentId,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
            composable<StudentDetailRoute> { backStackEntry ->
                TeacherScreenGuard(navController) {
                    val route = backStackEntry.toRoute<StudentDetailRoute>()
                    StudentDetailScreen(
                        studentId = route.studentId,
                        onNavigateBack = { navController.popBackStack() },
                        onEditClick = { id -> navController.navigate(AddEditStudentRoute(id)) },
                        onNavigateToAssignments = { navController.navigate(AssignmentsRoute) },
                        onNavigateToExams = { navController.navigate(ExamsRoute) },
                        onNavigateToAttendance = { navController.navigate(AttendanceRoute) },
                        onNavigateToQuran = { navController.navigate(QuranRoute) },
                        onNavigateToReports = { navController.navigate(StudentReportRoute(route.studentId)) },
                        onNavigateToPerformance = { navController.navigate(StudentPerformanceDetailRoute(route.studentId)) },
                        onNavigateToChat = { convId, sId -> navController.navigate(ConversationDetailRoute(convId, sId)) },
                        onAwardCertificate = { id -> navController.navigate(CertificatesRoute(id)) }
                    )
                }
            }
            composable<AssignmentsRoute> {
                TeacherScreenGuard(navController) {
                    AssignmentsScreen(
                        onAddAssignmentClick = { navController.navigate(AddEditAssignmentRoute(null)) },
                        onAssignmentClick = { id -> navController.navigate(AssignmentDetailRoute(id)) },
                        onEditAssignmentClick = { id -> navController.navigate(AddEditAssignmentRoute(id)) }
                    )
                }
            }
            composable<AddEditAssignmentRoute> { backStackEntry ->
                TeacherScreenGuard(navController) {
                    val route = backStackEntry.toRoute<AddEditAssignmentRoute>()
                    com.example.presentation.assignments.AddEditAssignmentScreen(
                        assignmentId = route.assignmentId,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
            composable<AssignmentDetailRoute> { backStackEntry ->
                TeacherScreenGuard(navController) {
                    val route = backStackEntry.toRoute<AssignmentDetailRoute>()
                    com.example.presentation.assignments.AssignmentDetailScreen(
                        assignmentId = route.assignmentId,
                        onNavigateBack = { navController.popBackStack() },
                        onEditClick = { id -> navController.navigate(AddEditAssignmentRoute(id)) },
                        onSubmissionsClick = { id -> navController.navigate(SubmissionsRoute(id)) }
                    )
                }
            }
            composable<SubmissionsRoute> { backStackEntry ->
                TeacherScreenGuard(navController) {
                    val route = backStackEntry.toRoute<SubmissionsRoute>()
                    com.example.presentation.assignments.SubmissionsScreen(
                        assignmentId = route.assignmentId,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
            composable<ExamsRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.exams.ExamsScreen(
                        onAddExamClick = { navController.navigate(AddEditExamRoute(null)) },
                        onImportExamClick = { navController.navigate(ImportExamRoute) },
                        onExamClick = { id -> navController.navigate(ExamDetailRoute(id)) },
                        onQuestionBankClick = { navController.navigate(QuestionBankRoute) },
                        onStartOralSessionClick = { id -> navController.navigate(TeacherOralExamSessionRoute(id)) },
                        onStartStudentOralSessionClick = { examId, studentId ->
                            navController.navigate(TeacherOralExamSessionRoute(examId = examId, studentId = studentId))
                        },
                        onViewResultsClick = { id -> navController.navigate(ExamResultsRoute(id)) },
                        onEditExamClick = { id -> navController.navigate(AddEditExamRoute(id)) }
                    )
                }
            }
            composable<ImportExamRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.exams.importexam.ImportExamScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onImportSuccess = { newExamId ->
                            navController.popBackStack()
                            navController.navigate(ExamDetailRoute(newExamId))
                        }
                    )
                }
            }
            composable<TeacherOralExamSessionRoute> { backStackEntry ->
                TeacherScreenGuard(navController) {
                    val route = backStackEntry.toRoute<TeacherOralExamSessionRoute>()
                    com.example.presentation.exams.session.TeacherOralExamSessionScreen(
                        examId = route.examId,
                        studentId = route.studentId,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToResultReport = { submissionId ->
                            navController.navigate(TeacherExamResultReportRoute(examId = route.examId, submissionId = submissionId))
                        }
                    )
                }
            }
            composable<QuestionBankRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.exams.questionbank.QuestionBankScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
            composable<AddEditExamRoute> { backStackEntry ->
                TeacherScreenGuard(navController) {
                    val route = backStackEntry.toRoute<AddEditExamRoute>()
                    com.example.presentation.exams.AddEditExamScreen(
                        examId = route.examId,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
            composable<ExamDetailRoute> { backStackEntry ->
                TeacherScreenGuard(navController) {
                    val route = backStackEntry.toRoute<ExamDetailRoute>()
                    com.example.presentation.exams.ExamDetailScreen(
                        examId = route.examId,
                        onNavigateBack = { navController.popBackStack() },
                        onEditClick = { id -> navController.navigate(AddEditExamRoute(id)) },
                        onResultsClick = { id -> navController.navigate(ExamResultsRoute(id)) }
                    )
                }
            }
            composable<ExamResultsRoute> { backStackEntry ->
                TeacherScreenGuard(navController) {
                    val route = backStackEntry.toRoute<ExamResultsRoute>()
                    com.example.presentation.exams.ExamResultsScreen(
                        examId = route.examId,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToResultReport = { submissionId ->
                            navController.navigate(TeacherExamResultReportRoute(examId = route.examId, submissionId = submissionId))
                        }
                    )
                }
            }
            composable<TeacherExamResultReportRoute> { backStackEntry ->
                TeacherScreenGuard(navController) {
                    val route = backStackEntry.toRoute<TeacherExamResultReportRoute>()
                    com.example.presentation.exams.report.StudentExamResultReportScreen(
                        examId = route.examId,
                        submissionId = route.submissionId,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
            composable<ResultsRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.analytics.TeacherAnalyticsScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToStudentDetail = { id -> navController.navigate(Student360ProfileRoute(id)) },
                        isFromBottomNav = true
                    )
                }
            }
            composable<AnalyticsRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.analytics.TeacherAnalyticsScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToStudentDetail = { id -> navController.navigate(Student360ProfileRoute(id)) },
                        isFromBottomNav = true
                    )
                }
            }
            composable<ClassesRoute> {
                TeacherScreenGuard(navController) {
                    ClassesScreen(
                        onClassClick = { classId -> navController.navigate(ClassDetailRoute(classId)) }
                    )
                }
            }
            composable<ClassDetailRoute> { backStackEntry ->
                TeacherScreenGuard(navController) {
                    val route = backStackEntry.toRoute<ClassDetailRoute>()
                    com.example.presentation.classes.ClassDetailScreen(
                        classId = route.classId,
                        onNavigateBack = { navController.popBackStack() },
                        onStudentClick = { studentId -> navController.navigate(StudentDetailRoute(studentId)) },
                        onNavigateToAssignments = { navController.navigate(AssignmentsRoute) },
                        onNavigateToExams = { navController.navigate(ExamsRoute) },
                        onNavigateToAttendance = { navController.navigate(AttendanceRoute) },
                        onNavigateToQuran = { navController.navigate(QuranRoute) }
                    )
                }
            }
            composable<StudentDashboardRoute> {
                StudentScreenGuard(navController) {
                    com.example.presentation.student.dashboard.StudentDashboardScreen(
                        onExamsClick = { navController.navigate(StudentExamsRoute) },
                        onExamClick = { id -> navController.navigate(StudentExamDetailRoute(id)) },
                        onAssignmentsClick = { navController.navigate(StudentAssignmentsRoute) },
                        onAssignmentClick = { id -> navController.navigate(StudentAssignmentDetailRoute(id)) },
                        onAnnouncementsClick = { navController.navigate(StudentAnnouncementsRoute) },
                        onQuranClick = { navController.navigate(StudentQuranRoute) },
                        onScheduleClick = { navController.navigate(StudentScheduleRoute) },
                        onNavigateToNotifications = { navController.navigate(NotificationsRoute) },
                        onNavigateToSettings = { navController.navigate(SettingsRoute) },
                        onLogout = {
                            com.example.domain.auth.UserRoleManager.clear()
                            try { com.google.firebase.auth.FirebaseAuth.getInstance().signOut() } catch (e: Exception) {}
                            navController.navigate(LoginRoute) { popUpTo(0) { inclusive = true } }
                        }
                    )
                }
            }
            composable<StudentAnnouncementsRoute> {
                StudentScreenGuard(navController) {
                    com.example.presentation.student.announcements.StudentAnnouncementsScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
            composable<StudentAssignmentsRoute> {
                StudentScreenGuard(navController) {
                    com.example.presentation.student.assignments.StudentAssignmentsScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onAssignmentClick = { id -> navController.navigate(StudentAssignmentDetailRoute(id)) }
                    )
                }
            }
            composable<StudentAssignmentDetailRoute> { backStackEntry ->
                StudentScreenGuard(navController) {
                    val route = backStackEntry.toRoute<StudentAssignmentDetailRoute>()
                    com.example.presentation.student.assignments.StudentAssignmentDetailScreen(
                        assignmentId = route.assignmentId,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
            composable<NotificationsRoute> {
                com.example.presentation.notifications.NotificationsScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToDetail = { id -> navController.navigate(NotificationDetailRoute(id)) },
                    onNavigateToSettings = { navController.navigate(NotificationSettingsRoute) },
                    onNavigateToAssignment = { id ->
                        if (isTeacherUi) navController.navigate(AssignmentDetailRoute(id))
                        else navController.navigate(StudentAssignmentDetailRoute(id))
                    },
                    onNavigateToExam = { id ->
                        if (isTeacherUi) navController.navigate(ExamDetailRoute(id))
                        else navController.navigate(StudentExamDetailRoute(id))
                    },
                    onNavigateToResult = { id ->
                        if (isTeacherUi) navController.navigate(ExamResultsRoute(id))
                        else navController.navigate(StudentExamResultRoute(id))
                    },
                    onNavigateToAnnouncement = {
                        if (isTeacherUi) navController.navigate(AnnouncementsRoute)
                        else navController.navigate(StudentAnnouncementsRoute)
                    },
                    onNavigateToQuran = {
                        if (isTeacherUi) navController.navigate(QuranRoute)
                        else navController.navigate(StudentQuranRoute)
                    },
                    onNavigateToStudent = { studentId -> navController.navigate(StudentDetailRoute(studentId)) },
                    onNavigateToAttendance = { navController.navigate(AttendanceRoute) },
                    onNavigateToSubmissions = { assignmentId -> navController.navigate(SubmissionsRoute(assignmentId)) },
                    onNavigateToMonthlyReports = { navController.navigate(MonthlyReportsRoute) }
                )
            }
            composable<NotificationDetailRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<NotificationDetailRoute>()
                com.example.presentation.notifications.NotificationDetailScreen(
                    notificationId = route.notificationId,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToAssignment = { id ->
                        if (isTeacherUi) navController.navigate(AssignmentDetailRoute(id))
                        else navController.navigate(StudentAssignmentDetailRoute(id))
                    },
                    onNavigateToExam = { id ->
                        if (isTeacherUi) navController.navigate(ExamDetailRoute(id))
                        else navController.navigate(StudentExamDetailRoute(id))
                    },
                    onNavigateToResult = { id ->
                        if (isTeacherUi) navController.navigate(ExamResultsRoute(id))
                        else navController.navigate(StudentExamResultRoute(id))
                    },
                    onNavigateToAnnouncement = {
                        if (isTeacherUi) navController.navigate(AnnouncementsRoute)
                        else navController.navigate(StudentAnnouncementsRoute)
                    },
                    onNavigateToQuran = {
                        if (isTeacherUi) navController.navigate(QuranRoute)
                        else navController.navigate(StudentQuranRoute)
                    },
                    onNavigateToStudent = { studentId -> navController.navigate(StudentDetailRoute(studentId)) },
                    onNavigateToAttendance = { navController.navigate(AttendanceRoute) },
                    onNavigateToSubmissions = { assignmentId -> navController.navigate(SubmissionsRoute(assignmentId)) },
                    onNavigateToMonthlyReports = { navController.navigate(MonthlyReportsRoute) }
                )
            }
            composable<NotificationSettingsRoute> {
                com.example.presentation.notifications.NotificationSettingsScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable<AnnouncementsRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.announcements.AnnouncementsScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToAddEdit = { id -> navController.navigate(AddEditAnnouncementRoute(id)) }
                    )
                }
            }
            composable<AddEditAnnouncementRoute> { backStackEntry ->
                TeacherScreenGuard(navController) {
                    val route = backStackEntry.toRoute<AddEditAnnouncementRoute>()
                    com.example.presentation.announcements.AddEditAnnouncementScreen(
                        announcementId = route.announcementId,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
            composable<ReportsRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.reports.ReportsScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToStudentReport = { id -> navController.navigate(StudentReportRoute(id)) }
                    )
                }
            }
            composable<StudentReportRoute> { backStackEntry ->
                TeacherScreenGuard(navController) {
                    val route = backStackEntry.toRoute<StudentReportRoute>()
                    com.example.presentation.reports.StudentReportScreen(
                        studentId = route.studentId,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
            composable<StudentExamsRoute> {
                StudentScreenGuard(navController) {
                    com.example.presentation.student.exams.StudentExamsScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onExamClick = { id -> navController.navigate(StudentExamDetailRoute(id)) }
                    )
                }
            }
            composable<StudentExamDetailRoute> { backStackEntry ->
                StudentScreenGuard(navController) {
                    val route = backStackEntry.toRoute<StudentExamDetailRoute>()
                    com.example.presentation.student.exams.StudentExamDetailScreen(
                        examId = route.examId,
                        onNavigateBack = { navController.popBackStack() },
                        onStartExam = { id -> navController.navigate(TakeExamRoute(id)) },
                        onViewResult = { id -> navController.navigate(StudentExamResultRoute(id)) }
                    )
                }
            }
            composable<TakeExamRoute> { backStackEntry ->
                StudentScreenGuard(navController) {
                    val route = backStackEntry.toRoute<TakeExamRoute>()
                    com.example.presentation.student.exams.TakeExamScreen(
                        examId = route.examId,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToResult = { id ->
                            navController.popBackStack(StudentExamDetailRoute(route.examId), inclusive = false)
                            navController.navigate(StudentExamResultRoute(id))
                        }
                    )
                }
            }
            composable<StudentExamResultRoute> { backStackEntry ->
                StudentScreenGuard(navController) {
                    val route = backStackEntry.toRoute<StudentExamResultRoute>()
                    com.example.presentation.student.exams.StudentExamResultScreen(
                        examId = route.examId,
                        onNavigateBack = { navController.popBackStack() },
                        onReviewClick = { id -> navController.navigate(ReviewExamRoute(id)) }
                    )
                }
            }
            composable<ReviewExamRoute> { backStackEntry ->
                StudentScreenGuard(navController) {
                    val route = backStackEntry.toRoute<ReviewExamRoute>()
                    com.example.presentation.student.exams.ReviewExamScreen(
                        examId = route.examId,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
            composable<AttendanceRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.attendance.AttendanceScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToHistory = { navController.navigate(AttendanceHistoryRoute) },
                        onNavigateToReports = { navController.navigate(AttendanceReportsRoute) }
                    )
                }
            }
            composable<AttendanceHistoryRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.attendance.AttendanceHistoryScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
            composable<AttendanceReportsRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.attendance.AttendanceReportsScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
            composable<QuranRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.quran.QuranScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToReports = { navController.navigate(QuranReportsRoute) }
                    )
                }
            }
            composable<QuranReportsRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.quran.QuranReportsScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
            composable<StudentQuranRoute> {
                StudentScreenGuard(navController) {
                    com.example.presentation.student.quran.StudentQuranScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
            composable<BackupRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.backup.BackupScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
            composable<GlobalSearchRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.search.GlobalSearchScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToStudentDetail = { id -> navController.navigate(StudentDetailRoute(id)) },
                        onNavigateToStudent360Profile = { id -> navController.navigate(Student360ProfileRoute(id)) },
                        onNavigateToExamDetail = { id -> navController.navigate(ExamDetailRoute(id)) },
                        onNavigateToAssignmentDetail = { id -> navController.navigate(AssignmentDetailRoute(id)) },
                        onNavigateToAttendance = { navController.navigate(AttendanceRoute) },
                        onNavigateToQuran = { navController.navigate(QuranRoute) },
                        onNavigateToReports = { navController.navigate(MonthlyReportsRoute) },
                        onNavigateToNotifications = { navController.navigate(NotificationsRoute) },
                        onNavigateToCommunication = { navController.navigate(CommunicationRoute) }
                    )
                }
            }
            composable<AuditLogRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.audit.AuditLogScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
            composable<SettingsRoute> {
                val currentUser = try { com.example.data.FirebaseInitializer.auth.currentUser } catch (e: Exception) { null }
                if (currentUser == null) {
                    androidx.compose.runtime.LaunchedEffect(Unit) {
                        navController.navigate(LoginRoute) { popUpTo(0) { inclusive = true } }
                    }
                } else {
                    com.example.presentation.settings.SettingsScreen(
                        isFromBottomNav = isTeacherUi,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToStudents = { navController.navigate(StudentsRoute) },
                        onNavigateToClasses = { navController.navigate(ClassesRoute) },
                        onNavigateToNotifications = { navController.navigate(NotificationSettingsRoute) },
                        onNavigateToUserManagement = { navController.navigate(UserManagementRoute) },
                        onNavigateToBackup = { navController.navigate(BackupRoute) },
                        onNavigateToAuditLog = { navController.navigate(AuditLogRoute) },
                        onNavigateToStudentDashboard = {
                            navController.navigate(StudentDashboardRoute) {
                                popUpTo(DashboardRoute) { inclusive = false }
                            }
                        },
                        onLogout = {
                            com.example.domain.auth.UserRoleManager.clear()
                            try { com.google.firebase.auth.FirebaseAuth.getInstance().signOut() } catch (e: Exception) {}
                            navController.navigate(LoginRoute) { popUpTo(0) { inclusive = true } }
                        }
                    )
                }
            }
            composable<UserManagementRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.settings.UserManagementScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
            composable<ScheduleRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.schedule.ScheduleScreen(
                        isFromBottomNav = true,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToExam = { examId -> navController.navigate(ExamDetailRoute(examId)) },
                        onNavigateToAssignment = { assignmentId -> navController.navigate(AssignmentDetailRoute(assignmentId)) }
                    )
                }
            }
            composable<StudentScheduleRoute> {
                StudentScreenGuard(navController) {
                    com.example.presentation.student.schedule.StudentScheduleScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToExam = { examId -> navController.navigate(StudentExamDetailRoute(examId)) },
                        onNavigateToAssignment = { assignmentId -> navController.navigate(StudentAssignmentDetailRoute(assignmentId)) },
                        onNavigateToQuran = { navController.navigate(StudentQuranRoute) }
                    )
                }
            }
            composable<StudentPerformanceTrackerRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.performance.StudentPerformanceTrackerScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToStudentDetail = { studentId ->
                            navController.navigate(StudentPerformanceDetailRoute(studentId))
                        }
                    )
                }
            }
            composable<StudentPerformanceDetailRoute> { backStackEntry ->
                TeacherScreenGuard(navController) {
                    val route = backStackEntry.toRoute<StudentPerformanceDetailRoute>()
                    com.example.presentation.performance.Student360ProfileScreen(
                        studentId = route.studentId,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToChat = { convId, sId ->
                            navController.navigate(ConversationDetailRoute(convId, sId))
                        },
                        onNavigateToReport = { sId ->
                            navController.navigate(StudentReportRoute(sId))
                        },
                        onNavigateToExamReport = { exId, subId ->
                            navController.navigate(TeacherExamResultReportRoute(exId, subId))
                        },
                        onNavigateToExamDetail = { exId ->
                            navController.navigate(ExamDetailRoute(exId))
                        }
                    )
                }
            }
            composable<Student360ProfileRoute> { backStackEntry ->
                TeacherScreenGuard(navController) {
                    val route = backStackEntry.toRoute<Student360ProfileRoute>()
                    com.example.presentation.performance.Student360ProfileScreen(
                        studentId = route.studentId,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToChat = { convId, sId ->
                            navController.navigate(ConversationDetailRoute(convId, sId))
                        },
                        onNavigateToReport = { sId ->
                            navController.navigate(StudentReportRoute(sId))
                        },
                        onNavigateToExamReport = { exId, subId ->
                            navController.navigate(TeacherExamResultReportRoute(exId, subId))
                        },
                        onNavigateToExamDetail = { exId ->
                            navController.navigate(ExamDetailRoute(exId))
                        }
                    )
                }
            }
            composable<TeacherDailyCommandCenterRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.dailycommand.TeacherDailyCommandCenterScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToAttendance = { navController.navigate(AttendanceRoute) },
                        onNavigateToQuran = { navController.navigate(QuranRoute) },
                        onNavigateToExams = { navController.navigate(ExamsRoute) },
                        onNavigateToAssignments = { navController.navigate(AssignmentsRoute) },
                        onNavigateToCommunication = { navController.navigate(CommunicationRoute) },
                        onNavigateToStudent360Profile = { studentId -> navController.navigate(Student360ProfileRoute(studentId)) },
                        onNavigateToPerformanceTracker = { navController.navigate(StudentPerformanceTrackerRoute) },
                        onNavigateToNotifications = { navController.navigate(NotificationsRoute) },
                        onNavigateToDailyFollowUp = { navController.navigate(TeacherDailyFollowUpRoute) }
                    )
                }
            }
            composable<TeacherDailyLogRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.dailycommand.TeacherDailyCommandCenterScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToAttendance = { navController.navigate(AttendanceRoute) },
                        onNavigateToQuran = { navController.navigate(QuranRoute) },
                        onNavigateToExams = { navController.navigate(ExamsRoute) },
                        onNavigateToAssignments = { navController.navigate(AssignmentsRoute) },
                        onNavigateToCommunication = { navController.navigate(CommunicationRoute) },
                        onNavigateToStudent360Profile = { studentId -> navController.navigate(Student360ProfileRoute(studentId)) },
                        onNavigateToPerformanceTracker = { navController.navigate(StudentPerformanceTrackerRoute) },
                        onNavigateToNotifications = { navController.navigate(NotificationsRoute) },
                        onNavigateToDailyFollowUp = { navController.navigate(TeacherDailyFollowUpRoute) }
                    )
                }
            }
            composable<MonthlyReportsRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.reports.TeacherMonthlyReportsScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
            composable<CommunicationRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.communication.CommunicationCenterScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToConversation = { convId, sId ->
                            navController.navigate(ConversationDetailRoute(convId, sId))
                        },
                        onNavigateToStudentDetail = { sId ->
                            navController.navigate(StudentDetailRoute(sId))
                        }
                    )
                }
            }
            composable<ConversationDetailRoute> { backStackEntry ->
                TeacherScreenGuard(navController) {
                    val route = backStackEntry.toRoute<ConversationDetailRoute>()
                    com.example.presentation.communication.ConversationDetailScreen(
                        conversationId = route.conversationId,
                        studentId = route.studentId,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToStudentDetail = { sId ->
                            navController.navigate(StudentDetailRoute(sId))
                        }
                    )
                }
            }
            composable<TeacherDailyFollowUpRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.dailyfollowup.TeacherDailyFollowUpScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToAttendance = { navController.navigate(AttendanceRoute) },
                        onNavigateToQuran = { navController.navigate(QuranRoute) },
                        onNavigateToStudentDetail = { studentId -> navController.navigate(StudentDetailRoute(studentId)) }
                    )
                }
            }
            composable<HonorRollRoute> {
                TeacherScreenGuard(navController) {
                    com.example.presentation.honor.HonorRollScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToCertificates = { sId -> navController.navigate(CertificatesRoute(sId)) },
                        onNavigateToStudentDetail = { sId -> navController.navigate(StudentDetailRoute(sId)) }
                    )
                }
            }
            composable<CertificatesRoute> { backStackEntry ->
                TeacherScreenGuard(navController) {
                    val route = backStackEntry.toRoute<CertificatesRoute>()
                    com.example.presentation.honor.CertificatesScreen(
                        preselectedStudentId = route.studentId,
                        onNavigateBack = { navController.popBackStack() }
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
fun TeacherScreenGuard(
    navController: androidx.navigation.NavController,
    content: @Composable () -> Unit
) {
    val currentUser = try { com.example.data.FirebaseInitializer.auth.currentUser } catch (e: Exception) { null }
    val userRole by com.example.domain.auth.UserRoleManager.currentRole.collectAsStateWithLifecycle()
    val isRoleResolved by com.example.domain.auth.UserRoleManager.isRoleResolved.collectAsStateWithLifecycle()

    androidx.compose.runtime.LaunchedEffect(currentUser, userRole, isRoleResolved) {
        if (currentUser == null) {
            navController.navigate(LoginRoute) {
                popUpTo(0) { inclusive = true }
            }
        } else if (isRoleResolved) {
            if (userRole != com.example.domain.model.UserRole.TEACHER && userRole != com.example.domain.model.UserRole.ADMIN) {
                navController.navigate(StudentDashboardRoute) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }

    if (userRole == com.example.domain.model.UserRole.TEACHER || userRole == com.example.domain.model.UserRole.ADMIN) {
        content()
    } else {
        androidx.compose.foundation.layout.Box(
            modifier = androidx.compose.ui.Modifier.fillMaxSize(),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            androidx.compose.material3.CircularProgressIndicator()
        }
    }
}

@Composable
fun StudentScreenGuard(
    navController: androidx.navigation.NavController,
    content: @Composable () -> Unit
) {
    val currentUser = try { com.example.data.FirebaseInitializer.auth.currentUser } catch (e: Exception) { null }

    androidx.compose.runtime.LaunchedEffect(currentUser) {
        if (currentUser == null) {
            navController.navigate(LoginRoute) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    if (currentUser != null) {
        content()
    } else {
        androidx.compose.foundation.layout.Box(
            modifier = androidx.compose.ui.Modifier.fillMaxSize(),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            androidx.compose.material3.CircularProgressIndicator()
        }
    }
}

data class NavigationItem<T : Any>(
    val route: T,
    val routeKey: String,
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)
