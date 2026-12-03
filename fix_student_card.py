import re

with open('app/src/main/java/com/example/presentation/students/StudentsScreen.kt', 'r') as f:
    content = f.read()

old_name = """                    Text(
                        text = student.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )"""

new_name = """                    Text(
                        text = student.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )"""

content = content.replace(old_name, new_name)

with open('app/src/main/java/com/example/presentation/students/StudentsScreen.kt', 'w') as f:
    f.write(content)
