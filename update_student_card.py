import re

with open("app/src/main/java/com/example/presentation/students/StudentsScreen.kt", "r") as f:
    content = f.read()

pattern = r"Column\(modifier = Modifier.weight\(1f\)\) \{\s*Text\(\s*text = student\.name,\s*style = MaterialTheme\.typography\.titleMedium,\s*color = MaterialTheme\.colorScheme\.onSurface,\s*fontWeight = FontWeight\.Bold\s*\)\s*Text\(\s*text = \"رقم: \$\{student\.studentNumber\.ifEmpty \{ \"غير محدد\" \}\} \| \$\{student\.grade\} - \$\{student\.classRoom\}\",\s*style = MaterialTheme\.typography\.bodyMedium,\s*color = MaterialTheme\.colorScheme\.onSurfaceVariant\s*\)\s*\}"

replacement = """Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = student.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(
                    text = "رقم: ${student.studentNumber.ifEmpty { "غير محدد" }} | ${student.grade} - ${student.classRoom}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }"""

content = re.sub(pattern, replacement, content)

with open("app/src/main/java/com/example/presentation/students/StudentsScreen.kt", "w") as f:
    f.write(content)
