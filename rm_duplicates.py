with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsScreen.kt", "r") as f:
    content = f.read()

dup = """    val tabs = listOf("نظرة عامة", "الحضور", "التسميع", "الاختبارات", "الواجبات", "الطلاب")
    var selectedTabIndex by remember { mutableStateOf(0) }
        val tabs = listOf("نظرة عامة", "الحضور", "التسميع", "الاختبارات", "الواجبات", "الطلاب")
    var selectedTabIndex by remember { mutableStateOf(0) }"""

new_one = """    val tabs = listOf("نظرة عامة", "الحضور", "التسميع", "الاختبارات", "الواجبات", "الطلاب")
    var selectedTabIndex by remember { mutableStateOf(0) }"""

content = content.replace(dup, new_one)

with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsScreen.kt", "w") as f:
    f.write(content)

