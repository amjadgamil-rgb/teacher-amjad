import re

with open("app/src/main/java/com/example/presentation/notifications/NotificationsScreen.kt", "r") as f:
    content = f.read()

# Add a state for dialog in NotificationsScreen
state_insertion = """    val typeFilter by viewModel.typeFilter.collectAsState()
    
    var notificationToDelete by remember { mutableStateOf<String?>(null) }
"""
content = content.replace("    val typeFilter by viewModel.typeFilter.collectAsState()", state_insertion)

# Replace the onDelete action
old_onDelete = """                            onDelete = {
                                viewModel.deleteNotification(notification.id)
                            }"""
new_onDelete = """                            onDelete = {
                                notificationToDelete = notification.id
                            }"""
content = content.replace(old_onDelete, new_onDelete)

# Add the dialog at the end of the Scaffold
dialog_code = """
        }
    }
    
    if (notificationToDelete != null) {
        AlertDialog(
            onDismissRequest = { notificationToDelete = null },
            title = { Text("حذف الإشعار", fontWeight = FontWeight.Bold) },
            text = { Text("هل أنت متأكد أنك تريد حذف هذا الإشعار نهائياً؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        notificationToDelete?.let { viewModel.deleteNotification(it) }
                        notificationToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(onClick = { notificationToDelete = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}
"""
content = content.replace("        }\n    }\n}\n\n@Composable", dialog_code + "\n@Composable")

with open("app/src/main/java/com/example/presentation/notifications/NotificationsScreen.kt", "w") as f:
    f.write(content)

