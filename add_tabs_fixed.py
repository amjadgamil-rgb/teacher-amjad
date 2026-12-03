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


old_block = """            LazyColumn(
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
                        onOpenCustomDate = { showCustomDateDialog = true }
                    )
                }

                // 2. GENERAL SUMMARY CARDS
                item {
                    AnalyticsSummaryHeader(summary = uiState.summary)
                }

                // 3. PERIOD COMPARISON (Trend vs Previous Period)
                item {
                    PeriodComparisonCard(comparison = uiState.comparison, period = uiState.selectedPeriod)
                }

                // 4. STUDENTS NEEDING ATTENTION / FOLLOW-UP (CRITICAL REQUIREMENT)
                item {
                    FollowUpStudentsSection(
                        followUps = uiState.followUpStudents,
                        onStudentClick = onNavigateToStudentDetail
                    )
                }

                // 5. TOP PERFORMERS (أفضل الطلاب أداءً)
                item {
                    TopPerformersSection(
                        topPerformers = uiState.topPerformers,
                        onStudentClick = onNavigateToStudentDetail
                    )
                }

                // 6. ATTENDANCE ANALYTICS SECTION
                item {
                    AttendanceAnalyticsCard(attendance = uiState.attendance)
                }

                // 7. QURAN RECITATION ANALYTICS SECTION
                item {
                    RecitationAnalyticsCard(recitation = uiState.recitation)
                }

                // 8. EXAMS ANALYTICS SECTION
                item {
                    ExamAnalyticsCard(exams = uiState.exams)
                }

                // 9. ASSIGNMENTS ANALYTICS SECTION
                item {
                    AssignmentAnalyticsCard(assignments = uiState.assignments)
                }

                // 10. STUDENT RANKING & SEARCH SECTION
                item {
                    StudentRankingTableSection(
                        rankings = uiState.studentRankings,
                        searchQuery = uiState.searchQuery,
                        onSearchChanged = { viewModel.setSearchQuery(it) },
                        onStudentClick = onNavigateToStudentDetail
                    )
                }
            }"""

new_block = """            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(innerPadding)
            ) {
                ScrollableTabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = MaterialTheme.colorScheme.surface,
                    edgePadding = 16.dp,
                    indicator = { tabPositions ->
                        TabRowDefaults.Indicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                            color = MaterialTheme.colorScheme.primary,
                            height = 3.dp
                        )
                    }
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTabIndex == index,
                            onClick = { selectedTabIndex = index },
                            text = { 
                                Text(
                                    title, 
                                    fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selectedTabIndex == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                ) 
                            }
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
                            onOpenCustomDate = { showCustomDateDialog = true }
                        )
                    }
                    
                    when (selectedTabIndex) {
                        0 -> { // نظرة عامة
                            item { AnalyticsSummaryHeader(summary = uiState.summary) }
                            item { PeriodComparisonCard(comparison = uiState.comparison, period = uiState.selectedPeriod) }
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
                                FollowUpStudentsSection(
                                    followUps = uiState.followUpStudents,
                                    onStudentClick = onNavigateToStudentDetail
                                )
                            }
                            item {
                                TopPerformersSection(
                                    topPerformers = uiState.topPerformers,
                                    onStudentClick = onNavigateToStudentDetail
                                )
                            }
                            item {
                                StudentRankingTableSection(
                                    rankings = uiState.studentRankings,
                                    searchQuery = uiState.searchQuery,
                                    onSearchChanged = { viewModel.setSearchQuery(it) },
                                    onStudentClick = onNavigateToStudentDetail
                                )
                            }
                        }
                    }
                }
            }"""

if old_block in content:
    content = content.replace(old_block, new_block)
    
    # Needs TabRowDefaults and tabIndicatorOffset
    if "import androidx.compose.material3.TabRowDefaults" not in content:
        content = content.replace("import androidx.compose.material3.*", "import androidx.compose.material3.*\nimport androidx.compose.material3.TabRowDefaults.tabIndicatorOffset")
else:
    print("Could not find the column replacement")

with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsScreen.kt", "w") as f:
    f.write(content)
