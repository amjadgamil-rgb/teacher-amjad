import re

with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsScreen.kt", "r") as f:
    content = f.read()

# Add Tab state
tab_state = """    val context = LocalContext.current
    var showCustomDateDialog by remember { mutableStateOf(false) }
    
    val tabs = listOf("نظرة عامة", "الحضور", "التسميع", "الاختبارات", "الواجبات", "الطلاب")
    var selectedTabIndex by remember { mutableStateOf(0) }
"""
content = content.replace("    val context = LocalContext.current\n    var showCustomDateDialog by remember { mutableStateOf(false) }", tab_state)

# Replace the LazyColumn content to use tabs
old_column = """            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // 1. FILTER CONTROLS (Class & Date Range)
                item {
                    AnalyticsFilterSection(
                        uiState = uiState,
                        onClassSelected = { viewModel.selectClass(it) },
                        onPeriodSelected = { period ->
                            if (period == DatePeriod.CUSTOM) {
                                showCustomDateDialog = true
                            } else {
                                viewModel.selectPeriod(period)
                            }
                        },
                        onSearch = { viewModel.setSearchQuery(it) }
                    )
                }
                
                // 2. OVERALL SUMMARY
                item {
                    AnalyticsSummaryHeader(summary = uiState.summary)
                }

                // 3. PERIOD COMPARISON
                item {
                    if (uiState.comparison.hasPreviousData) {
                        PeriodComparisonCard(comparison = uiState.comparison)
                    }
                }
                
                // 4. ACTIONABLE: FOLLOW UPS
                item {
                    if (uiState.followUpStudents.isNotEmpty()) {
                        FollowUpStudentsSection(
                            alerts = uiState.followUpStudents,
                            onStudentClick = onNavigateToStudentDetail
                        )
                    }
                }
                
                // 5. ATTENDANCE ANALYTICS
                item {
                    AttendanceAnalyticsCard(attendance = uiState.attendance)
                }
                
                // 6. QURAN RECITATION ANALYTICS
                item {
                    RecitationAnalyticsCard(recitation = uiState.recitation)
                }
                
                // 7. EXAM ANALYTICS
                item {
                    ExamAnalyticsCard(exams = uiState.exams)
                }
                
                // 8. ASSIGNMENT ANALYTICS
                item {
                    AssignmentAnalyticsCard(assignments = uiState.assignments)
                }
                
                // 9. TOP PERFORMERS
                item {
                    TopPerformersSection(
                        topPerformers = uiState.topPerformers,
                        onStudentClick = onNavigateToStudentDetail
                    )
                }
            }"""

new_column = """            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(innerPadding)
            ) {
                ScrollableTabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = MaterialTheme.colorScheme.surface,
                    edgePadding = 16.dp
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTabIndex == index,
                            onClick = { selectedTabIndex = index },
                            text = { Text(title, fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal) }
                        )
                    }
                }
                
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    item {
                        AnalyticsFilterSection(
                            uiState = uiState,
                            onClassSelected = { viewModel.selectClass(it) },
                            onPeriodSelected = { period ->
                                if (period == DatePeriod.CUSTOM) {
                                    showCustomDateDialog = true
                                } else {
                                    viewModel.selectPeriod(period)
                                }
                            },
                            onSearch = { viewModel.setSearchQuery(it) }
                        )
                    }
                    
                    when (selectedTabIndex) {
                        0 -> { // نظرة عامة
                            item { AnalyticsSummaryHeader(summary = uiState.summary) }
                            item {
                                if (uiState.comparison.hasPreviousData) {
                                    PeriodComparisonCard(comparison = uiState.comparison)
                                }
                            }
                        }
                        1 -> { // الحضور
                            item { AttendanceAnalyticsCard(attendance = uiState.attendance) }
                        }
                        2 -> { // التسميع
                            item { RecitationAnalyticsCard(recitation = uiState.recitation) }
                        }
                        3 -> { // الاختبارات
                            item { ExamAnalyticsCard(exams = uiState.exams) }
                        }
                        4 -> { // الواجبات
                            item { AssignmentAnalyticsCard(assignments = uiState.assignments) }
                        }
                        5 -> { // الطلاب
                            item {
                                if (uiState.followUpStudents.isNotEmpty()) {
                                    FollowUpStudentsSection(
                                        alerts = uiState.followUpStudents,
                                        onStudentClick = onNavigateToStudentDetail
                                    )
                                }
                            }
                            item {
                                TopPerformersSection(
                                    topPerformers = uiState.topPerformers,
                                    onStudentClick = onNavigateToStudentDetail
                                )
                            }
                        }
                    }
                }
            }"""

if old_column in content:
    content = content.replace(old_column, new_column)
else:
    print("Could not find the column replacement")

with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsScreen.kt", "w") as f:
    f.write(content)
