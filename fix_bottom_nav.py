import re

with open("app/src/main/java/com/example/navigation/Navigation.kt", "r") as f:
    content = f.read()

pattern = r"(val navItems = listOf\([\s\S]*?val showBottomBar = currentUser != null && isTopTeacherRoute)"

replacement = """val teacherNavItems = listOf(
        NavigationItem(DashboardRoute, "الرئيسية", Icons.Default.Dashboard),
        NavigationItem(ScheduleRoute, "الجدول", Icons.Default.CalendarMonth),
        NavigationItem(StudentsRoute, "الطلاب", Icons.Default.Groups),
        NavigationItem(AttendanceRoute, "الحضور", Icons.Default.FactCheck),
        NavigationItem(AssignmentsRoute, "الواجبات", Icons.Default.Assignment),
        NavigationItem(ExamsRoute, "الاختبارات", Icons.Default.Quiz)
    )
    
    val studentNavItems = listOf(
        NavigationItem(StudentDashboardRoute, "الرئيسية", Icons.Default.Home),
        NavigationItem(StudentExamsRoute, "الدراسة", Icons.AutoMirrored.Filled.MenuBook),
        NavigationItem(NotificationsRoute, "الإشعارات", Icons.Default.Notifications),
        NavigationItem(SettingsRoute, "حسابي", Icons.Default.Person)
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route ?: ""
    
    val currentUser = try { com.example.data.FirebaseInitializer.auth.currentUser } catch (e: Exception) { null }
    val isTeacherUi = currentUser?.displayName?.startsWith("TEACHER:") == true
    val activeNavItems = if (isTeacherUi) teacherNavItems else studentNavItems
    val isTopRoute = activeNavItems.any { currentRoute.contains(it.route::class.simpleName.toString()) }
    val showBottomBar = currentUser != null && isTopRoute"""

content = re.sub(pattern, replacement, content)

# Also update the NavigationBarItem loop
bar_pattern = r"navItems\.forEach \{ item ->"
bar_replacement = r"activeNavItems.forEach { item ->"

content = re.sub(bar_pattern, bar_replacement, content)

with open("app/src/main/java/com/example/navigation/Navigation.kt", "w") as f:
    f.write(content)
