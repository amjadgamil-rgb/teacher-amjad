with open("app/src/main/java/com/example/presentation/notifications/NotificationsScreen.kt", "r") as f:
    content = f.read()

bad_part = """            dismissButton = {
                TextButton(onClick = { notificationToDelete = null }) {
                    Text("إلغاء")
                }
            }
    if (showDeleteAllDialog) {"""

good_part = """            dismissButton = {
                TextButton(onClick = { notificationToDelete = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
    
    if (showDeleteAllDialog) {"""

content = content.replace(bad_part, good_part)
with open("app/src/main/java/com/example/presentation/notifications/NotificationsScreen.kt", "w") as f:
    f.write(content)
