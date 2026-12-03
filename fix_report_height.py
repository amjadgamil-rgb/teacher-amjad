import re

with open('app/src/main/java/com/example/presentation/reports/MonthlyReportsSection.kt', 'r') as f:
    content = f.read()

target = """    com.example.ui.components.ModernCard(
        modifier = modifier,
        accentColor = Color(0xFF00E5FF)
    ) {"""

replacement = """    com.example.ui.components.ModernCard(
        modifier = modifier.wrapContentHeight(),
        accentColor = Color(0xFF00E5FF)
    ) {"""

if target in content:
    content = content.replace(target, replacement)
    with open('app/src/main/java/com/example/presentation/reports/MonthlyReportsSection.kt', 'w') as f:
        f.write(content)
    print("Replaced successfully in MonthlyReportsSection.kt")
else:
    print("Target not found in MonthlyReportsSection.kt")
