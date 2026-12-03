import re

with open('app/src/main/java/com/example/presentation/reports/MonthlyReportsSection.kt', 'r') as f:
    content = f.read()

pattern = r'        // List of the 7 Quran students\n        Column.*?        }\n'
content = re.sub(pattern, '', content, flags=re.DOTALL)

with open('app/src/main/java/com/example/presentation/reports/MonthlyReportsSection.kt', 'w') as f:
    f.write(content)
