import re

with open('app/src/main/java/com/example/presentation/reports/TeacherMonthlyReportsScreen.kt', 'r') as f:
    content = f.read()

content = content.replace('.padding(vertical = 24.dp)', '.padding(vertical = 12.dp)')
content = content.replace('.padding(32.dp)', '.padding(20.dp)')

with open('app/src/main/java/com/example/presentation/reports/TeacherMonthlyReportsScreen.kt', 'w') as f:
    f.write(content)
