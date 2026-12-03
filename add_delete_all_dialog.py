import re

with open("app/src/main/java/com/example/presentation/notifications/NotificationsScreen.kt", "r") as f:
    content = f.read()

# Add a state for dialog in NotificationsScreen
state_insertion = """    var notificationToDelete by remember { mutableStateOf<String?>(null) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }
"""
content = content.replace("    var notificationToDelete by remember { mutableStateOf<String?>(null) }\n", state_insertion)

# Replace the onClick action for deleteAllRead
old_click = """                    IconButton(
                        onClick = { viewModel.deleteAllRead() },
                        modifier = Modifier.testTag("delete_all_read_button")
                    )"""
new_click = """                    IconButton(
                        onClick = { showDeleteAllDialog = true },
                        modifier = Modifier.testTag("delete_all_read_button")
                    )"""
content = content.replace(old_click, new_click)

# Add the dialog at the end
dialog_code = """
    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = { Text("حذف الإشعارات المقروءة", fontWeight = FontWeight.Bold) },
            text = { Text("هل أنت متأكد أنك تريد حذف جميع الإشعارات المقروءة نهائياً؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteAllRead()
                        showDeleteAllDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("حذف الكل")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}
"""
content = content.replace("        )\n    }\n}\n", dialog_code)

with open("app/src/main/java/com/example/presentation/notifications/NotificationsScreen.kt", "w") as f:
    f.write(content)

