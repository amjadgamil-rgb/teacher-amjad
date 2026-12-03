import re

with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsScreen.kt", "r") as f:
    content = f.read()

pattern = r'    val tabs = listOf\("نظرة عامة", "الحضور", "التسميع", "الاختبارات", "الواجبات", "الطلاب"\)\n    var selectedTabIndex by remember { mutableStateOf\(0\) }\n        val tabs = listOf\("نظرة عامة", "الحضور", "التسميع", "الاختبارات", "الواجبات", "الطلاب"\)\n    var selectedTabIndex by remember { mutableStateOf\(0\) }'
replacement = r'    val tabs = listOf("نظرة عامة", "الحضور", "التسميع", "الاختبارات", "الواجبات", "الطلاب")\n    var selectedTabIndex by remember { mutableStateOf(0) }'

content = re.sub(pattern, replacement, content)

with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsScreen.kt", "w") as f:
    f.write(content)

