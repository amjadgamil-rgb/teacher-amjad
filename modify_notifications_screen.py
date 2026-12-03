import re

with open("app/src/main/java/com/example/presentation/notifications/NotificationsScreen.kt", "r") as f:
    content = f.read()

# Update signature
old_sig = """fun NotificationsScreen(
    viewModel: NotificationsViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToSettings: () -> Unit = {}
)"""

new_sig = """fun NotificationsScreen(
    viewModel: NotificationsViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToSettings: () -> Unit = {},
    onNavigateToAssignment: (String) -> Unit = {},
    onNavigateToExam: (String) -> Unit = {},
    onNavigateToResult: (String) -> Unit = {},
    onNavigateToAnnouncement: () -> Unit = {},
    onNavigateToQuran: () -> Unit = {},
    onNavigateToStudent: (String) -> Unit = {},
    onNavigateToAttendance: () -> Unit = {},
    onNavigateToSubmissions: (String) -> Unit = {}
)"""
content = content.replace(old_sig, new_sig)

# Update the item click logic
# Search for the onClick in NotificationCard call
old_click = """                        NotificationCard(
                            notification = notification,
                            onClick = {
                                if (!notification.isRead) {
                                    viewModel.markAsRead(notification.id)
                                }
                                onNavigateToDetail(notification.id)
                            },
                            onDelete = {"""

new_click = """                        NotificationCard(
                            notification = notification,
                            onClick = {
                                if (!notification.isRead) {
                                    viewModel.markAsRead(notification.id)
                                }
                                
                                val targetRef = notification.referenceId.ifBlank { notification.relatedItemId ?: notification.relatedId }
                                val targetRelType = notification.relatedType ?: ""
                                
                                when {
                                    notification.type == NotificationType.SUBMISSION_RECEIVED && targetRelType == "assignment" ->
                                        targetRef?.let { onNavigateToSubmissions(it) } ?: onNavigateToDetail(notification.id)
                                    notification.type == NotificationType.SUBMISSION_RECEIVED && targetRelType == "exam" ->
                                        targetRef?.let { onNavigateToExam(it) } ?: onNavigateToDetail(notification.id)
                                    notification.type == NotificationType.STUDENT_FOLLOWUP_ALERT || targetRelType == "student" ->
                                        targetRef?.let { onNavigateToStudent(it) } ?: onNavigateToDetail(notification.id)
                                    notification.type == NotificationType.ATTENDANCE || targetRelType == "attendance" ->
                                        onNavigateToAttendance()
                                    notification.type == NotificationType.NEW_EXAM || notification.type == NotificationType.EXAM_REMINDER || targetRelType == "exam" -> 
                                         targetRef?.let { onNavigateToExam(it) } ?: onNavigateToDetail(notification.id)
                                    notification.type == NotificationType.EXAM_RESULT || targetRelType == "result" -> 
                                         targetRef?.let { onNavigateToResult(it) } ?: onNavigateToDetail(notification.id)
                                    notification.type == NotificationType.NEW_ASSIGNMENT || notification.type == NotificationType.ASSIGNMENT_REMINDER || targetRelType == "assignment" -> 
                                         targetRef?.let { onNavigateToAssignment(it) } ?: onNavigateToDetail(notification.id)
                                    notification.type == NotificationType.NEW_ANNOUNCEMENT || targetRelType == "announcement" -> 
                                         onNavigateToAnnouncement()
                                    notification.type == NotificationType.QURAN_RECITATION || notification.type == NotificationType.QURAN_PLAN_REMINDER || notification.type == NotificationType.QURAN_ACHIEVEMENT || targetRelType == "quran" -> 
                                         onNavigateToQuran()
                                    else -> onNavigateToDetail(notification.id)
                                }
                            },
                            onDelete = {"""
content = content.replace(old_click, new_click)

with open("app/src/main/java/com/example/presentation/notifications/NotificationsScreen.kt", "w") as f:
    f.write(content)

