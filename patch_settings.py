import re

with open("app/src/main/java/com/example/presentation/settings/SettingsScreen.kt", "r") as f:
    content = f.read()

# Update signature
old_sig = """    onNavigateToNotifications: () -> Unit = {},
    onNavigateToUserManagement: () -> Unit = {},
    onLogout: () -> Unit"""
new_sig = """    onNavigateToNotifications: () -> Unit = {},
    onNavigateToUserManagement: () -> Unit = {},
    onNavigateToBackup: () -> Unit = {},
    onNavigateToAuditLog: () -> Unit = {},
    onLogout: () -> Unit"""
content = content.replace(old_sig, new_sig)

# Add buttons
admin_section = """                        SettingsActionCard(
                            icon = Icons.Default.Class,
                            iconColor = Color(0xFF00E5FF),
                            title = "إدارة الفصول الدراسية",
                            subtitle = "إنشاء وتنظيم الفصول والحلقات وتوزيع الطلاب",
                            onClick = onNavigateToClasses,
                            testTag = "action_manage_classes"
                        )"""
                        
new_admin_section = """                        SettingsActionCard(
                            icon = Icons.Default.Class,
                            iconColor = Color(0xFF00E5FF),
                            title = "إدارة الفصول الدراسية",
                            subtitle = "إنشاء وتنظيم الفصول والحلقات وتوزيع الطلاب",
                            onClick = onNavigateToClasses,
                            testTag = "action_manage_classes"
                        )
                        SettingsActionCard(
                            icon = Icons.Default.CloudSync,
                            iconColor = Color(0xFF00C853),
                            title = "النسخ الاحتياطي",
                            subtitle = "حفظ واستعادة بيانات الطلاب والسجلات التعليمية",
                            onClick = onNavigateToBackup,
                            testTag = "action_backup_restore"
                        )
                        SettingsActionCard(
                            icon = Icons.Default.HistoryEdu,
                            iconColor = Color(0xFFFF9800),
                            title = "سجل العمليات",
                            subtitle = "متابعة سجل الأنشطة والتعديلات (Audit Log)",
                            onClick = onNavigateToAuditLog,
                            testTag = "action_audit_log"
                        )"""
content = content.replace(admin_section, new_admin_section)

with open("app/src/main/java/com/example/presentation/settings/SettingsScreen.kt", "w") as f:
    f.write(content)
