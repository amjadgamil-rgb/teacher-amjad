import re

with open("app/src/main/java/com/example/navigation/Navigation.kt", "r") as f:
    content = f.read()

teacher_guard_pattern = r"fun TeacherScreenGuard\(\s*navController: androidx\.navigation\.NavController,\s*content: @Composable \(\) -> Unit\s*\) \{(.*?)\}\s*@Composable\s*fun StudentScreenGuard"

teacher_guard_replacement = """fun TeacherScreenGuard(
    navController: androidx.navigation.NavController,
    content: @Composable () -> Unit
) {
    val currentUser = try { com.example.data.FirebaseInitializer.auth.currentUser } catch (e: Exception) { null }
    val isTeacher = currentUser?.displayName?.startsWith("TEACHER:") == true
    if (currentUser == null) {
        androidx.compose.runtime.LaunchedEffect(Unit) {
            navController.navigate(LoginRoute) {
                popUpTo(0) { inclusive = true }
            }
        }
    } else if (!isTeacher) {
        androidx.compose.runtime.LaunchedEffect(Unit) {
            navController.navigate(StudentDashboardRoute) {
                popUpTo(0) { inclusive = true }
            }
        }
    } else {
        content()
    }
}

@Composable
fun StudentScreenGuard"""

content = re.sub(teacher_guard_pattern, teacher_guard_replacement, content, flags=re.DOTALL)


student_guard_pattern = r"fun StudentScreenGuard\(\s*navController: androidx\.navigation\.NavController,\s*content: @Composable \(\) -> Unit\s*\) \{([\s\S]*?)\n\}"

student_guard_replacement = """fun StudentScreenGuard(
    navController: androidx.navigation.NavController,
    content: @Composable () -> Unit
) {
    val currentUser = try { com.example.data.FirebaseInitializer.auth.currentUser } catch (e: Exception) { null }
    if (currentUser == null) {
        androidx.compose.runtime.LaunchedEffect(Unit) {
            navController.navigate(LoginRoute) {
                popUpTo(0) { inclusive = true }
            }
        }
    } else {
        content()
    }
}"""

content = re.sub(student_guard_pattern, student_guard_replacement, content)

with open("app/src/main/java/com/example/navigation/Navigation.kt", "w") as f:
    f.write(content)

