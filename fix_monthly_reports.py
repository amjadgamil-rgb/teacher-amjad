import re

with open('app/src/main/java/com/example/presentation/reports/MonthlyReportsSection.kt', 'r') as f:
    content = f.read()

# Remove students list from QuranRingMonthlyView
quran_students_pattern = r'        // Students List Header.*?        }\n'
content = re.sub(quran_students_pattern, '', content, flags=re.DOTALL)

with open('app/src/main/java/com/example/presentation/reports/MonthlyReportsSection.kt', 'w') as f:
    f.write(content)
