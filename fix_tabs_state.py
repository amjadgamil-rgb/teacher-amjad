with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsScreen.kt", "r") as f:
    content = f.read()

state_target = "    val context = LocalContext.current\n    var showCustomDateDialog by remember { mutableStateOf(false) }"
new_state = """    val context = LocalContext.current
    var showCustomDateDialog by remember { mutableStateOf(false) }
    
    val tabs = listOf("نظرة عامة", "الحضور", "التسميع", "الاختبارات", "الواجبات", "الطلاب")
    var selectedTabIndex by remember { mutableStateOf(0) }"""

if state_target in content:
    content = content.replace(state_target, new_state)
else:
    print("Could not find state target")
    # try another way
    content = content.replace("    val context = LocalContext.current", new_state.replace("\n    var showCustomDateDialog by remember { mutableStateOf(false) }", ""))

with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsScreen.kt", "w") as f:
    f.write(content)

