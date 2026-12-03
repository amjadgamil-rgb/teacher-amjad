import re

with open("app/src/main/java/com/example/presentation/settings/SettingsScreen.kt", "r") as f:
    content = f.read()

# Replace SystemInfoCard item with AboutApp card + SystemInfoCard
replacement = """            // 5. System Info Card
            item {
                SettingsSectionTitle(title = "عن التطبيق")
            }
            item {
                SettingsActionCard(
                    icon = Icons.Default.Info,
                    iconColor = MaterialTheme.colorScheme.tertiary,
                    title = "عن التطبيق",
                    subtitle = "الإصدار 1.0 • تطبيق الأستاذ أمجد",
                    onClick = { showAboutDialog = true },
                    testTag = "action_about_app"
                )
            }
            item {
                Spacer(modifier = Modifier.height(16.dp))
                SystemInfoCard()
            }"""

content = re.sub(r"// 5\. System Info Card\n\s*item \{\n\s*SystemInfoCard\(\)\n\s*\}", replacement, content)

# Add showAboutDialog state
content = content.replace("var showLogoutDialog by remember { mutableStateOf(false) }", "var showLogoutDialog by remember { mutableStateOf(false) }\n    var showAboutDialog by remember { mutableStateOf(false) }")

dialog_code = """    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("عن التطبيق", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("تطبيق الأستاذ أمجد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("الإصدار: 1.0", style = MaterialTheme.typography.bodyMedium)
                    Text("منصة تعليمية ذكية لإدارة الطلاب والواجبات والاختبارات.", style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("موافق")
                }
            }
        )
    }
"""

content = content.replace("// Dialogs", "// Dialogs\n" + dialog_code)

with open("app/src/main/java/com/example/presentation/settings/SettingsScreen.kt", "w") as f:
    f.write(content)

