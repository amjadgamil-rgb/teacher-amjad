with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsScreen.kt", "r") as f:
    lines = f.readlines()

for i, line in enumerate(lines):
    if "val context = LocalContext.current" in line:
        lines.insert(i + 1, '    val tabs = listOf("نظرة عامة", "الحضور", "التسميع", "الاختبارات", "الواجبات", "الطلاب")\n')
        lines.insert(i + 2, '    var selectedTabIndex by remember { mutableStateOf(0) }\n')
        break

with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsScreen.kt", "w") as f:
    f.writelines(lines)
