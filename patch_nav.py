import re

with open("app/src/main/java/com/example/navigation/Navigation.kt", "r") as f:
    content = f.read()

routes_to_add = """@Serializable
object BackupRoute
@Serializable
object AuditLogRoute
"""

content = content.replace("@Serializable\nobject LoginRoute", routes_to_add + "@Serializable\nobject LoginRoute")

# add composables for BackupRoute and AuditLogRoute near SettingsRoute
backup_composable = """            composable<BackupRoute> {
                com.example.presentation.backup.BackupScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable<AuditLogRoute> {
                com.example.presentation.audit.AuditLogScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }
"""

content = content.replace("composable<SettingsRoute> {", backup_composable + "            composable<SettingsRoute> {")

# add navigation callbacks to SettingsScreen
content = content.replace(
    "onNavigateToUserManagement = { navController.navigate(UserManagementRoute) },",
    "onNavigateToUserManagement = { navController.navigate(UserManagementRoute) },\n                    onNavigateToBackup = { navController.navigate(BackupRoute) },\n                    onNavigateToAuditLog = { navController.navigate(AuditLogRoute) },"
)

with open("app/src/main/java/com/example/navigation/Navigation.kt", "w") as f:
    f.write(content)

