import re

with open("app/src/main/java/com/example/navigation/Navigation.kt", "r") as f:
    content = f.read()

old_route = """            composable<NotificationsRoute> {
                com.example.presentation.notifications.NotificationsScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToDetail = { id -> navController.navigate(NotificationDetailRoute(id)) },
                    onNavigateToSettings = { navController.navigate(NotificationSettingsRoute) }
                )
            }"""

new_route = """            composable<NotificationsRoute> {
                com.example.presentation.notifications.NotificationsScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToDetail = { id -> navController.navigate(NotificationDetailRoute(id)) },
                    onNavigateToSettings = { navController.navigate(NotificationSettingsRoute) },
                    onNavigateToAssignment = { id -> navController.navigate(StudentAssignmentDetailRoute(id)) },
                    onNavigateToExam = { id -> navController.navigate(StudentExamDetailRoute(id)) },
                    onNavigateToResult = { id -> navController.navigate(StudentExamResultRoute(id)) },
                    onNavigateToAnnouncement = { navController.navigate(StudentAnnouncementsRoute) },
                    onNavigateToQuran = { navController.navigate(StudentQuranRoute) },
                    onNavigateToStudent = { studentId -> navController.navigate(StudentDetailRoute(studentId)) },
                    onNavigateToAttendance = { navController.navigate(AttendanceRoute) },
                    onNavigateToSubmissions = { assignmentId -> navController.navigate(SubmissionsRoute(assignmentId)) }
                )
            }"""

content = content.replace(old_route, new_route)

with open("app/src/main/java/com/example/navigation/Navigation.kt", "w") as f:
    f.write(content)

