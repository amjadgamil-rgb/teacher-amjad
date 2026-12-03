import re

with open('app/src/main/java/com/example/presentation/dashboard/DashboardScreen.kt', 'r') as f:
    content = f.read()

# Fix TeacherDashboardHeader spacing
content = content.replace('.padding(horizontal = 16.dp, vertical = 14.dp)', '.padding(horizontal = 16.dp, vertical = 8.dp)')
content = content.replace('verticalArrangement = Arrangement.spacedBy(10.dp)', 'verticalArrangement = Arrangement.spacedBy(6.dp)')
content = content.replace('.padding(vertical = 12.dp, horizontal = 10.dp)', '.padding(vertical = 10.dp, horizontal = 4.dp)')

# Fix StatKpiCard text wrapping and alignment
old_text = """                Text(
                    title,
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )"""

new_text = """                Text(
                    title,
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8),
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    lineHeight = 14.sp,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 4.dp)
                )"""

content = content.replace(old_text, new_text)

with open('app/src/main/java/com/example/presentation/dashboard/DashboardScreen.kt', 'w') as f:
    f.write(content)
