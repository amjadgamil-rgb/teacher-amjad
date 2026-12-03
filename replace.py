import re

with open("app/src/main/java/com/example/presentation/dashboard/DashboardScreen.kt", "r") as f:
    content = f.read()

start_marker = "val todayAttendance by viewModel.todayAttendance.collectAsState()"
end_marker = "    }\n}"
start_idx = content.find(start_marker)

# Find the specific end_marker corresponding to the end of DashboardScreen
# It's right before @OptIn(ExperimentalMaterial3Api::class)
end_idx = content.find("@OptIn(ExperimentalMaterial3Api::class)", start_idx)

if start_idx != -1 and end_idx != -1:
    new_block = """val todayAttendance by viewModel.todayAttendance.collectAsState()
    val quranStats by viewModel.quranStats.collectAsState()
    val todayScheduleEvents by viewModel.todayScheduleEvents.collectAsState()
    val unreadCount by viewModel.unreadNotificationsCount.collectAsState()
    val stats by viewModel.teacherStats.collectAsState()
    
    val students by viewModel.students.collectAsState()
    val recentRecitations by viewModel.recentRecitations.collectAsState()
    val studentsNeedingFollowUp by viewModel.studentsNeedingFollowUp.collectAsState()
    val pendingTasks by viewModel.pendingTasks.collectAsState()
    val latestNotifications by viewModel.latestNotifications.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // 1. Greeting
        item {
            GreetingHeaderSection(onNavigateToSettings, onLogout)
        }
        
        // 2. Search Student
        item {
            SearchStudentSection(
                students = students,
                onNavigateToStudentDetail = onNavigateToStudentDetail
            )
        }

        // 3. Main Stats
        item {
            MainStatsSection(
                stats = stats,
                quranStats = quranStats,
                pendingCount = pendingTasks.size
            )
        }

        // 4. Today's Attendance
        item {
            TodayAttendanceCompactSection(
                todayAttendance = todayAttendance,
                onNavigateToAttendance = onNavigateToAttendance
            )
        }

        // 5. Today's Schedule
        item {
            TodayScheduleSummarySection(
                events = todayScheduleEvents,
                onNavigateToSchedule = onNavigateToSchedule
            )
        }

        // 6. Needs Follow-up
        item {
            NeedsFollowUpSection(
                students = studentsNeedingFollowUp,
                onNavigateToStudentDetail = onNavigateToStudentDetail
            )
        }

        // 7. Recent Recitations
        item {
            RecentRecitationsSection(
                recitations = recentRecitations,
                students = students,
                onNavigateToStudentDetail = onNavigateToStudentDetail,
                onNavigateToQuran = onNavigateToQuran
            )
        }

        // 8. Pending Tasks (Exams/Assignments)
        item {
            PendingTasksSection(
                tasks = pendingTasks,
                onNavigateToAssignments = onNavigateToAssignments,
                onNavigateToExams = onNavigateToExams
            )
        }

        // 9. Recent Notifications
        item {
            RecentNotificationsSection(
                notifications = latestNotifications,
                unreadCount = unreadCount,
                onNavigateToNotifications = onNavigateToNotifications
            )
        }

        // 10. Quick Actions
        item {
            QuickActionsSection(
                onNavigateToStudents = onNavigateToStudents,
                onNavigateToAssignments = onNavigateToAssignments,
                onNavigateToExams = onNavigateToExams,
                onNavigateToClasses = onNavigateToClasses,
                onNavigateToReports = onNavigateToReports,
                onNavigateToAnalytics = onNavigateToAnalytics,
                onNavigateToSchedule = onNavigateToSchedule,
                onNavigateToQuran = onNavigateToQuran,
                onNavigateToAttendance = onNavigateToAttendance
            )
        }
    }
}
"""
    new_content = content[:start_idx] + new_block + content[end_idx:]
    with open("app/src/main/java/com/example/presentation/dashboard/DashboardScreen.kt", "w") as f:
        f.write(new_content)
    print("Success")
else:
    print("Markers not found", start_idx, end_idx)
