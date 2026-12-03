with open("app/src/main/java/com/example/navigation/Navigation.kt", "r") as f:
    lines = f.readlines()

if "import kotlinx.coroutines.tasks.await\n" in lines:
    lines.remove("import kotlinx.coroutines.tasks.await\n")
if "import kotlinx.coroutines.tasks.await\\n\n" in lines:
    lines.remove("import kotlinx.coroutines.tasks.await\\n\n")

pkg_idx = 0
for i, l in enumerate(lines):
    if l.startswith("package"):
        pkg_idx = i
        break

lines.insert(pkg_idx + 1, "import kotlinx.coroutines.tasks.await\n")
lines.insert(pkg_idx + 2, "import androidx.compose.foundation.layout.fillMaxSize\n")

content = "".join(lines)
content = content.replace("var isTeacher by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Boolean?>(null) }", "val isTeacher = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Boolean?>(null) }")
content = content.replace("isTeacher = true", "isTeacher.value = true")
content = content.replace("if (isTeacher == true)", "if (isTeacher.value == true)")

with open("app/src/main/java/com/example/navigation/Navigation.kt", "w") as f:
    f.write(content)
