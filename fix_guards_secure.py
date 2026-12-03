import re

with open("app/src/main/java/com/example/navigation/Navigation.kt", "r") as f:
    content = f.read()

teacher_guard_pattern = r"fun TeacherScreenGuard\(\s*navController: androidx\.navigation\.NavController,\s*content: @Composable \(\) -> Unit\s*\) \{([\s\S]*?)@Composable\s*fun StudentScreenGuard"

teacher_guard_replacement = """fun TeacherScreenGuard(
    navController: androidx.navigation.NavController,
    content: @Composable () -> Unit
) {
    val currentUser = try { com.example.data.FirebaseInitializer.auth.currentUser } catch (e: Exception) { null }
    var isTeacher by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Boolean?>(null) }

    androidx.compose.runtime.LaunchedEffect(currentUser) {
        if (currentUser == null) {
            navController.navigate(LoginRoute) {
                popUpTo(0) { inclusive = true }
            }
        } else {
            try {
                val doc = com.example.data.FirebaseInitializer.firestore
                    .collection("users")
                    .document(currentUser.uid)
                    .get()
                    .kotlinx.coroutines.tasks.await()
                
                val role = doc.getString("role")
                val isTeacherFlag = doc.getBoolean("isTeacher") == true
                
                if (role == "TEACHER" || role == "ADMIN" || isTeacherFlag) {
                    isTeacher = true
                } else {
                    navController.navigate(StudentDashboardRoute) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            } catch (e: Exception) {
                navController.navigate(LoginRoute) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }

    if (isTeacher == true) {
        content()
    } else {
        androidx.compose.foundation.layout.Box(
            modifier = androidx.compose.ui.Modifier.fillMaxSize(),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            androidx.compose.material3.CircularProgressIndicator()
        }
    }
}

@Composable
fun StudentScreenGuard"""

content = re.sub(teacher_guard_pattern, teacher_guard_replacement, content, flags=re.DOTALL)

with open("app/src/main/java/com/example/navigation/Navigation.kt", "w") as f:
    f.write(content)

