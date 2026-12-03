package com.example.presentation.analytics

import android.app.DatePickerDialog
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.CompactSearchIconButton
import com.example.ui.components.UnifiedExpandableSearchBar
import com.example.ui.components.PremiumCard
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.presentation.reports.ReportExportUtils
import com.example.domain.section.EducationalSection
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherAnalyticsScreen(
    viewModel: TeacherAnalyticsViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit,
    onNavigateToStudentDetail: (String) -> Unit,
    isFromBottomNav: Boolean = false
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val tabs = listOf("نظرة عامة", "الحضور", "التسميع", "الاختبارات", "الواجبات", "الطلاب")
    var selectedTabIndex by remember { mutableStateOf(0) }
    

    var showCustomDateDialog by remember { mutableStateOf(false) }

    // Custom Date Range Dialog
    if (showCustomDateDialog) {
        CustomAnalyticsDateDialog(
            initialStart = uiState.customStartDate,
            initialEnd = uiState.customEndDate,
            onDismiss = { showCustomDateDialog = false },
            onConfirm = { start, end ->
                viewModel.setCustomDateRange(start, end)
                showCustomDateDialog = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "مركز التحليلات",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (uiState.currentSection == EducationalSection.QURAN) "حلقة ربيعة بن كعب الأسلمي" else "المدرسة الحكومية",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    if (!isFromBottomNav) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "رجوع",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { 
                        ReportExportUtils.exportAnalyticsPdf(context, uiState)
                    }) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "تصدير كملف PDF",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { viewModel.refresh() }) {
                        if (uiState.isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "تحديث البيانات",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            Column(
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
                            onStudentSelected = { viewModel.selectStudent(it) },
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
                        0 -> { // نظرة عامة: مركز التحليلات والإحصائيات الذكي
                            item {
                                AnalyticsSectionHeaderBanner(
                                    currentSection = uiState.currentSection,
                                    period = uiState.selectedPeriod
                                )
                            }
                            
                            if (uiState.errorMessage != null) {
                                item {
                                    AnalyticsErrorCard(
                                        errorMessage = uiState.errorMessage ?: "",
                                        onRetry = { viewModel.refresh() }
                                    )
                                }
                            }

                            if (uiState.individualAnalytics != null) {
                                item {
                                    IndividualStudentAnalyticsCard(
                                        analytics = uiState.individualAnalytics!!,
                                        isQuran = uiState.currentSection == EducationalSection.QURAN,
                                        onDismiss = { viewModel.selectStudent(null) }
                                    )
                                }
                            }

                            if (!uiState.primaryCards.hasData && !uiState.attendance.hasData && !uiState.memorizationAnalytics.hasData) {
                                item {
                                    AnalyticsEmptyStateCard(
                                        onSelectPeriod = { viewModel.selectPeriod(it) }
                                    )
                                }
                            } else {
                                item {
                                    PrimaryCardsStatsGrid(
                                        cards = uiState.primaryCards,
                                        isQuran = uiState.currentSection == EducationalSection.QURAN
                                    )
                                }
                                item {
                                    AttendanceRatesSummaryCard(attendance = uiState.attendance)
                                }
                                item {
                                    GeneralTrendsCard(
                                        comparison = uiState.comparison,
                                        isQuran = uiState.currentSection == EducationalSection.QURAN
                                    )
                                }
                                if (uiState.attendance.dailyPoints.isNotEmpty()) {
                                    item {
                                        AttendanceTimelineChartCard(dailyPoints = uiState.attendance.dailyPoints)
                                    }
                                }
                                if (uiState.currentSection == EducationalSection.QURAN) {
                                    item {
                                        QuranMemorizationAnalyticsCard(memorization = uiState.memorizationAnalytics)
                                    }
                                    item {
                                        QuranRevisionAnalyticsCard(revision = uiState.revisionAnalytics)
                                    }
                                }
                                if (uiState.mostActiveStudents.isNotEmpty()) {
                                    item {
                                        MostActiveStudentsCard(
                                            students = uiState.mostActiveStudents,
                                            isQuran = uiState.currentSection == EducationalSection.QURAN,
                                            onStudentClick = { studentId -> viewModel.selectStudent(studentId) }
                                        )
                                    }
                                }
                                if (uiState.weeklyTrends.isNotEmpty()) {
                                    item {
                                        WeeklyTrendsCard(
                                            trends = uiState.weeklyTrends,
                                            isQuran = uiState.currentSection == EducationalSection.QURAN
                                        )
                                    }
                                }
                                item { AnalyticsSummaryHeader(summary = uiState.summary) }
                            }
                        }
                        1 -> { // الحضور
                            item { AttendanceAnalyticsCard(attendance = uiState.attendance) }
                        }
                        2 -> { // التسميع
                            item { RecitationAnalyticsCard(recitation = uiState.recitation) }
                            if (uiState.currentSection == EducationalSection.QURAN) {
                                item { QuranMemorizationAnalyticsCard(memorization = uiState.memorizationAnalytics) }
                                item { QuranRevisionAnalyticsCard(revision = uiState.revisionAnalytics) }
                            }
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
            }
        }
    }
}

// -------------------------------------------------------------
// FILTER CONTROLS COMPONENT
// -------------------------------------------------------------
@Composable
private fun AnalyticsFilterSection(
    uiState: TeacherAnalyticsUiState,
    onClassSelected: (String?) -> Unit,
    onStudentSelected: (String?) -> Unit,
    onPeriodSelected: (DatePeriod) -> Unit,
    onOpenCustomDate: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Period Filter Chips (Ordered as requested)
        val periods = listOf(
            DatePeriod.THIS_WEEK,
            DatePeriod.THIS_MONTH,
            DatePeriod.AUGUST_2026,
            DatePeriod.CUSTOM,
            DatePeriod.TODAY,
            DatePeriod.LAST_7_DAYS
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(periods) { period ->
                val isSelected = uiState.selectedPeriod == period
                FilterChip(
                    selected = isSelected,
                    onClick = { onPeriodSelected(period) },
                    label = {
                        Text(
                            text = if (period == DatePeriod.CUSTOM && uiState.selectedPeriod == DatePeriod.CUSTOM && uiState.customStartDate.isNotBlank()) {
                                "${uiState.customStartDate} ↔ ${uiState.customEndDate}"
                            } else {
                                period.displayName
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    leadingIcon = if (isSelected) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else if (period == DatePeriod.CUSTOM) {
                        { Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }

        // Student Filter Chips
        if (uiState.sectionStudents.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = uiState.selectedStudentId == null,
                        onClick = { onStudentSelected(null) },
                        label = { Text("جميع الطلاب (${uiState.sectionStudents.size})", style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = if (uiState.selectedStudentId == null) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    )
                }
                items(uiState.sectionStudents) { student ->
                    val isSelected = uiState.selectedStudentId == student.id
                    FilterChip(
                        selected = isSelected,
                        onClick = { onStudentSelected(student.id) },
                        label = { Text(student.name, style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = if (isSelected) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }
        }

        // Class Filter Chips (For School Section)
        if (uiState.classes.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = uiState.selectedClassId == null,
                        onClick = { onClassSelected(null) },
                        label = { Text("جميع الفصول", style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    )
                }
                items(uiState.classes) { cls ->
                    val isSelected = uiState.selectedClassId == cls.id
                    FilterChip(
                        selected = isSelected,
                        onClick = { onClassSelected(cls.id) },
                        label = { Text(cls.name, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// GENERAL SUMMARY HEADER
// -------------------------------------------------------------
@Composable
private fun AnalyticsSummaryHeader(summary: GeneralSummaryStats) {
    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.DashboardCustomize,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "الملخص العام للأداء",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "${summary.totalStudents} طالباً",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 4 Key Metric Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricMiniCard(
                    modifier = Modifier.weight(1f),
                    title = "نسبة الحضور",
                    value = summary.attendanceRate,
                    icon = Icons.Default.FactCheck,
                    color = SuccessGreen
                )
                MetricMiniCard(
                    modifier = Modifier.weight(1f),
                    title = "متوسط التسميع",
                    value = summary.recitationAvg,
                    icon = Icons.Default.AutoStories,
                    color = NeonBlue
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricMiniCard(
                    modifier = Modifier.weight(1f),
                    title = "متوسط الاختبارات",
                    value = summary.examAvg,
                    icon = Icons.Default.Quiz,
                    color = NeonPurple
                )
                MetricMiniCard(
                    modifier = Modifier.weight(1f),
                    title = "تسليم الواجبات",
                    value = summary.assignmentsRatioText,
                    icon = Icons.Default.Assignment,
                    color = WarningAmber
                )
            }
        }
    }
}

@Composable
private fun MetricMiniCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    icon: ImageVector,
    color: Color
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.08f))
            .border(1.dp, color.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = color
            )
        }
    }
}

// -------------------------------------------------------------
// PERIOD COMPARISON CARD
// -------------------------------------------------------------
@Composable
private fun PeriodComparisonCard(
    comparison: PeriodComparisonStats,
    period: DatePeriod
) {
    var expanded by remember { mutableStateOf(false) }

    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.TrendingUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "مقارنة الأداء مع الفترة السابقة",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    if (!comparison.hasPreviousData) {
                        Text(
                            text = "لا توجد بيانات سابقة كافية للمقارنة مع الفترة المختارة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TrendPill("الحضور", comparison.attendanceTrend, comparison.attendanceDelta)
                            TrendPill("التسميع", comparison.recitationTrend, comparison.recitationDelta)
                            TrendPill("الاختبارات", comparison.examTrend, comparison.examDelta)
                            TrendPill("الواجبات", comparison.assignmentTrend, comparison.assignmentDelta)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendPill(title: String, trend: TrendDirection, delta: Double) {
    val color = when (trend) {
        TrendDirection.UP -> SuccessGreen
        TrendDirection.DOWN -> MaterialTheme.colorScheme.error
        TrendDirection.STABLE -> MaterialTheme.colorScheme.primary
        TrendDirection.NO_DATA -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(color.copy(alpha = 0.12f))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = "${trend.symbol} ${trend.text}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = color
            )
        }
    }
}

// -------------------------------------------------------------
// STUDENTS NEEDING ATTENTION / FOLLOW-UP SECTION
// -------------------------------------------------------------
@Composable
private fun FollowUpStudentsSection(
    followUps: List<FollowUpStudentAlert>,
    onStudentClick: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(true) }

    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(WarningAmber.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = WarningAmber,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "طلاب يحتاجون إلى متابعة",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    if (followUps.isNotEmpty()) {
                        Badge(containerColor = MaterialTheme.colorScheme.error) {
                            Text("${followUps.size}")
                        }
                    }
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (followUps.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(SuccessGreen.copy(alpha = 0.08f))
                                .padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "ممتاز! لا يوجد طلاب بحاجة إلى متابعة خاصة في هذه الفترة.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SuccessGreen
                                )
                            }
                        }
                    } else {
                        followUps.forEach { alert ->
                            FollowUpStudentItem(alert = alert, onClick = { onStudentClick(alert.studentId) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FollowUpStudentItem(
    alert: FollowUpStudentAlert,
    onClick: () -> Unit
) {
    val borderColor = when (alert.severity) {
        AlertSeverity.HIGH -> MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
        AlertSeverity.MEDIUM -> WarningAmber.copy(alpha = 0.4f)
        AlertSeverity.LOW -> MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = alert.studentName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (alert.className.isNotBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "(${alert.className})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = alert.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = when (alert.severity) {
                    AlertSeverity.HIGH -> MaterialTheme.colorScheme.errorContainer
                    AlertSeverity.MEDIUM -> WarningAmber.copy(alpha = 0.2f)
                    AlertSeverity.LOW -> MaterialTheme.colorScheme.primaryContainer
                }
            ) {
                Text(
                    text = alert.indicator,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = when (alert.severity) {
                        AlertSeverity.HIGH -> MaterialTheme.colorScheme.onErrorContainer
                        AlertSeverity.MEDIUM -> WarningAmber
                        AlertSeverity.LOW -> MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

// -------------------------------------------------------------
// TOP PERFORMERS SECTION (أفضل الطلاب أداءً)
// -------------------------------------------------------------
@Composable
private fun TopPerformersSection(
    topPerformers: List<StudentPerformanceRank>,
    onStudentClick: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(true) }

    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "أفضل الطلاب أداءً (المؤشر المركب)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (topPerformers.isEmpty()) {
                        Text(
                            text = "لا توجد بيانات كافية لاحتساب أفضل الطلاب في هذه الفترة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        topPerformers.forEach { rankItem ->
                            TopPerformerItem(rankItem = rankItem, onClick = { onStudentClick(rankItem.student.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopPerformerItem(
    rankItem: StudentPerformanceRank,
    onClick: () -> Unit
) {
    val medalColor = when (rankItem.rank) {
        1 -> Color(0xFFFFD700) // Gold
        2 -> Color(0xFFC0C0C0) // Silver
        3 -> Color(0xFFCD7F32) // Bronze
        else -> MaterialTheme.colorScheme.primary
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(medalColor.copy(alpha = 0.08f))
            .border(1.dp, medalColor.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(medalColor.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#${rankItem.rank}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = medalColor
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rankItem.student.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = buildString {
                        rankItem.attendanceRate?.let { append("حضور ${it.toInt()}% • ") }
                        rankItem.recitationAvg?.let { append("تسميع ${it.toInt()}% • ") }
                        rankItem.examAvg?.let { append("اختبارات ${it.toInt()}%") }
                    }.removeSuffix(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${rankItem.compositeScore.toInt()}%",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = medalColor
                )
                Text(
                    text = "المؤشر العام",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// -------------------------------------------------------------
// ATTENDANCE ANALYTICS CARD
// -------------------------------------------------------------
@Composable
private fun AttendanceAnalyticsCard(attendance: AttendanceBreakdownStats) {
    var expanded by remember { mutableStateOf(true) }

    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.FactCheck,
                        contentDescription = null,
                        tint = SuccessGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "إحصائيات الحضور والمواظبة",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 14.dp)) {
                    if (!attendance.hasData) {
                        Text(
                            text = "لا توجد بيانات حضور للفترة المحددة.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        // Compact Visual Multi-segment Bar
                        CompactMultiSegmentBar(
                            segments = listOf(
                                SegmentItem("حاضر", attendance.presentRate.toFloat(), SuccessGreen),
                                SegmentItem("متأخر", attendance.lateRate.toFloat(), WarningAmber),
                                SegmentItem("بعذر", attendance.excusedRate.toFloat(), NeonCyan),
                                SegmentItem("غائب", attendance.absentRate.toFloat(), MaterialTheme.colorScheme.error)
                            )
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // 4 Breakdown Cards
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusStatBox(
                                modifier = Modifier.weight(1f),
                                label = "حاضر",
                                count = attendance.presentCount,
                                rate = attendance.presentRate,
                                color = SuccessGreen
                            )
                            StatusStatBox(
                                modifier = Modifier.weight(1f),
                                label = "غائب",
                                count = attendance.absentCount,
                                rate = attendance.absentRate,
                                color = MaterialTheme.colorScheme.error
                            )
                            StatusStatBox(
                                modifier = Modifier.weight(1f),
                                label = "بعذر",
                                count = attendance.excusedCount,
                                rate = attendance.excusedRate,
                                color = NeonCyan
                            )
                            StatusStatBox(
                                modifier = Modifier.weight(1f),
                                label = "متأخر",
                                count = attendance.lateCount,
                                rate = attendance.lateRate,
                                color = WarningAmber
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusStatBox(
    modifier: Modifier = Modifier,
    label: String,
    count: Int,
    rate: Double,
    color: Color
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.08f))
            .border(1.dp, color.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
            .padding(vertical = 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = "$count", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = color)
            Text(text = "${rate.toInt()}%", style = MaterialTheme.typography.labelSmall, color = color.copy(alpha = 0.8f))
        }
    }
}

// -------------------------------------------------------------
// RECITATION ANALYTICS CARD & PROGRESS CHART
// -------------------------------------------------------------
@Composable
private fun RecitationAnalyticsCard(recitation: RecitationAnalyticsStats) {
    var expanded by remember { mutableStateOf(true) }

    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoStories,
                        contentDescription = null,
                        tint = NeonBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "إحصائيات التسميع والقرآن",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 14.dp)) {
                    if (!recitation.hasData) {
                        Text(
                            text = "لا توجد جلسات تسميع خلال هذه الفترة.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        // Key Metrics Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatPillBox(
                                modifier = Modifier.weight(1f),
                                label = "جلسات التسميع",
                                value = "${recitation.totalSessions}",
                                color = NeonBlue
                            )
                            StatPillBox(
                                modifier = Modifier.weight(1f),
                                label = "متوسط الدرجة",
                                value = recitation.averageScore?.let { "${it.toInt()}%" } ?: "—",
                                color = SuccessGreen
                            )
                            StatPillBox(
                                modifier = Modifier.weight(1f),
                                label = "أفضل درجة",
                                value = recitation.bestScore?.let { "$it%" } ?: "—",
                                color = WarningAmber
                            )
                            StatPillBox(
                                modifier = Modifier.weight(1f),
                                label = "معدل الأخطاء",
                                value = String.format(Locale.US, "%.1f", recitation.avgErrorsPerSession),
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Progress Chart
                        Text(
                            text = "تطور متوسط درجات التسميع مع مرور الوقت",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        if (recitation.scoreHistory.size < 2) {
                            Text(
                                text = "لا توجد بيانات كافية لعرض التطور الزمني (تتطلب جلستين على الأقل في تواريخ مختلفة).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            CompactScoreTrendChart(points = recitation.scoreHistory, color = NeonBlue)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// EXAMS ANALYTICS CARD
// -------------------------------------------------------------
@Composable
private fun ExamAnalyticsCard(exams: ExamAnalyticsStats) {
    var expanded by remember { mutableStateOf(true) }

    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Quiz,
                        contentDescription = null,
                        tint = NeonPurple,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "إحصائيات الاختبارات",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 14.dp)) {
                    if (!exams.hasData) {
                        Text(
                            text = "لا توجد اختبارات مصححة خلال الفترة المحددة.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        // Key Metrics
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatPillBox(
                                modifier = Modifier.weight(1f),
                                label = "الاختبارات المنجزة",
                                value = "${exams.totalSubmissions}",
                                color = NeonPurple
                            )
                            StatPillBox(
                                modifier = Modifier.weight(1f),
                                label = "متوسط الدرجات",
                                value = exams.averageScore?.let { "${it.toInt()}%" } ?: "—",
                                color = SuccessGreen
                            )
                            StatPillBox(
                                modifier = Modifier.weight(1f),
                                label = "أعلى درجة",
                                value = exams.highestScore?.let { "${it.toInt()}%" } ?: "—",
                                color = WarningAmber
                            )
                            StatPillBox(
                                modifier = Modifier.weight(1f),
                                label = "أقل درجة",
                                value = exams.lowestScore?.let { "${it.toInt()}%" } ?: "—",
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        if (exams.studentsNotTakenCount > 0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(WarningAmber.copy(alpha = 0.1f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "عدد الطلاب الذين لم يؤدوا بعض الاختبارات المطلوبة: ${exams.studentsNotTakenCount}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = WarningAmber
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Grade Distribution Histogram
                        Text(
                            text = "توزيع مستويات درجات الاختبارات",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        GradeDistributionBars(distribution = exams.gradeDistribution, total = exams.totalSubmissions)
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// ASSIGNMENTS ANALYTICS CARD
// -------------------------------------------------------------
@Composable
private fun AssignmentAnalyticsCard(assignments: AssignmentAnalyticsStats) {
    var expanded by remember { mutableStateOf(true) }

    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Assignment,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "إحصائيات الواجبات المنزلية",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 14.dp)) {
                    if (!assignments.hasData) {
                        Text(
                            text = "لا توجد واجبات خلال الفترة المحددة.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        // Key Metrics
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatPillBox(
                                modifier = Modifier.weight(1f),
                                label = "إجمالي الواجبات",
                                value = "${assignments.totalAssignments}",
                                color = MaterialTheme.colorScheme.primary
                            )
                            StatPillBox(
                                modifier = Modifier.weight(1f),
                                label = "تم تسليمها",
                                value = "${assignments.submittedCount}",
                                color = SuccessGreen
                            )
                            StatPillBox(
                                modifier = Modifier.weight(1f),
                                label = "غير مسلّمة",
                                value = "${assignments.unsubmittedCount}",
                                color = MaterialTheme.colorScheme.error
                            )
                            StatPillBox(
                                modifier = Modifier.weight(1f),
                                label = "متأخرة",
                                value = "${assignments.lateCount}",
                                color = WarningAmber
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatPillBox(
                                modifier = Modifier.weight(1f),
                                label = "تم تصحيحها",
                                value = "${assignments.gradedCount}",
                                color = NeonBlue
                            )
                            StatPillBox(
                                modifier = Modifier.weight(1f),
                                label = "متوسط الدرجات",
                                value = assignments.averageScore?.let { "${it.toInt()}%" } ?: "—",
                                color = SuccessGreen
                            )
                            StatPillBox(
                                modifier = Modifier.weight(1f),
                                label = "نسبة الإنجاز",
                                value = "${assignments.submissionRate.toInt()}%",
                                color = if (assignments.submissionRate >= 70) SuccessGreen else WarningAmber
                            )
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// STUDENT RANKINGS TABLE & SEARCH SECTION
// -------------------------------------------------------------
@Composable
private fun StudentRankingTableSection(
    rankings: List<StudentPerformanceRank>,
    searchQuery: String,
    onSearchChanged: (String) -> Unit,
    onStudentClick: (String) -> Unit
) {
    var isSearchOpen by remember { mutableStateOf(searchQuery.isNotEmpty()) }

    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "ترتيب الطلاب والتحليل التفصيلي",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                CompactSearchIconButton(
                    onClick = { isSearchOpen = !isSearchOpen },
                    hasActiveQuery = searchQuery.isNotEmpty()
                )
            }

            UnifiedExpandableSearchBar(
                visible = isSearchOpen,
                query = searchQuery,
                onQueryChange = onSearchChanged,
                onClose = {
                    isSearchOpen = false
                    onSearchChanged("")
                },
                placeholder = "بحث عن طالب بالاسم أو الرقم الأكاديمي..."
            )

            if (isSearchOpen) {
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (rankings.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isNotBlank()) "لم يتم العثور على طالب يطابق البحث." else "لا يوجد طلاب متاحين.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rankings.forEach { item ->
                        StudentRankingItemRow(item = item, onClick = { onStudentClick(item.student.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentRankingItemRow(
    item: StudentPerformanceRank,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Rank Badge
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${item.rank}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Student Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.student.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MiniStatTag("حضور: ${item.attendanceRate?.let { "${it.toInt()}%" } ?: "—"}")
                    MiniStatTag("تسميع: ${item.recitationAvg?.let { "${it.toInt()}%" } ?: "—"}")
                    MiniStatTag("اختبار: ${item.examAvg?.let { "${it.toInt()}%" } ?: "—"}")
                    MiniStatTag("واجبات: ${item.assignmentsRate?.let { "${it.toInt()}%" } ?: "—"}")
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Composite Score Pill
            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${item.compositeScore.toInt()}%",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniStatTag(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

// -------------------------------------------------------------
// REUSABLE STAT HELPERS & CLEAN CHARTS
// -------------------------------------------------------------
@Composable
private fun StatPillBox(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    color: Color
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.08f))
            .border(1.dp, color.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
            .padding(vertical = 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = color
            )
        }
    }
}

private data class SegmentItem(val label: String, val percentage: Float, val color: Color)

@Composable
private fun CompactMultiSegmentBar(segments: List<SegmentItem>) {
    val total = segments.sumOf { it.percentage.toDouble() }.coerceAtLeast(1.0).toFloat()
    
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(7.dp))
        ) {
            segments.forEach { seg ->
                if (seg.percentage > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(seg.percentage / total)
                            .fillMaxHeight()
                            .background(seg.color)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactScoreTrendChart(
    points: List<DateScorePoint>,
    color: Color
) {
    val scrollState = rememberScrollState()
    val minScore = 0f
    val maxScore = 100f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .padding(12.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                points.forEach { pt ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(42.dp)
                    ) {
                        Text(
                            text = "${pt.score.toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = color
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(14.dp)
                                .height(80.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight((pt.score.toFloat() / maxScore).coerceIn(0.05f, 1f))
                                    .background(color)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = pt.displayDate,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GradeDistributionBars(
    distribution: Map<String, Int>,
    total: Int
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        distribution.forEach { (level, count) ->
            val percentage = if (total > 0) count.toFloat() / total else 0f
            val color = when {
                level.startsWith("ممتاز") -> SuccessGreen
                level.startsWith("جيد جداً") -> NeonBlue
                level.startsWith("جيد") -> NeonCyan
                level.startsWith("مقبول") -> WarningAmber
                else -> MaterialTheme.colorScheme.error
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = level,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$count طالب (${(percentage * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = color
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                LinearProgressIndicator(
                    progress = { percentage },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = color,
                    trackColor = color.copy(alpha = 0.15f)
                )
            }
        }
    }
}

// -------------------------------------------------------------
// CUSTOM DATE DIALOG
// -------------------------------------------------------------
@Composable
private fun CustomAnalyticsDateDialog(
    initialStart: String,
    initialEnd: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    val context = LocalContext.current
    
    var startDate by remember { mutableStateOf(initialStart) }
    var endDate by remember { mutableStateOf(initialEnd) }

    val cal = Calendar.getInstance()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "تحديد الفترة المخصصة",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "اختر تاريخ البداية والنهاية لعرض إحصائيات دقيقة:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = {
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                startDate = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("من تاريخ:")
                        Text(
                            text = startDate.ifBlank { "اختر التاريخ" },
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                endDate = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("إلى تاريخ:")
                        Text(
                            text = endDate.ifBlank { "اختر التاريخ" },
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(startDate, endDate) },
                enabled = startDate.isNotBlank() && endDate.isNotBlank()
            ) {
                Text("تطبيق")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

// -------------------------------------------------------------
// 1. ANALYTICS SECTION HEADER BANNER
// -------------------------------------------------------------
@Composable
private fun AnalyticsSectionHeaderBanner(
    currentSection: EducationalSection,
    period: DatePeriod
) {
    val isQuran = currentSection == EducationalSection.QURAN
    val sectionName = if (isQuran) "حلقة ربيعة بن كعب الأسلمي" else "المدرسة الحكومية"
    val subtitle = if (isQuran) "مركز التحليلات القرآنية الذكي • 7 طلاب" else "مركز التحليلات الأكاديمية الذكي"
    val isAugust = period == DatePeriod.AUGUST_2026

    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (isQuran) NeonCyan.copy(alpha = 0.15f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isQuran) Icons.Default.MenuBook else Icons.Default.School,
                            contentDescription = null,
                            tint = if (isQuran) NeonCyan else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = sectionName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = period.displayName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (isQuran && isAugust) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(SuccessGreen.copy(alpha = 0.1f))
                        .border(1.dp, SuccessGreen.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "بيانات شهر أغسطس 2026 موثقة ومحفوظة (112 سجلاً - 18 يوماً فعلياً) للقراءة والتحليل فقط",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = SuccessGreen
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 2. ERROR & EMPTY STATE CARDS
// -------------------------------------------------------------
@Composable
private fun AnalyticsErrorCard(
    errorMessage: String,
    onRetry: () -> Unit
) {
    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = "❌ تعذر تحميل الإحصائيات",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.error
            )
            Text(
                text = errorMessage.ifBlank { "حدث خطأ أثناء معالجة بيانات التحليلات." },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("🔄 إعادة المحاولة")
            }
        }
    }
}

@Composable
private fun AnalyticsEmptyStateCard(
    onSelectPeriod: (DatePeriod) -> Unit
) {
    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.BarChart,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = "📊 لا توجد بيانات كافية",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "جرّب اختيار فترة أخرى أو إضافة بيانات جديدة.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 8.dp)
            ) {
                OutlinedButton(onClick = { onSelectPeriod(DatePeriod.THIS_MONTH) }) {
                    Text("هذا الشهر")
                }
                Button(onClick = { onSelectPeriod(DatePeriod.AUGUST_2026) }) {
                    Text("أغسطس 2026")
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 3. PRIMARY CARDS STATS GRID
// -------------------------------------------------------------
@Composable
private fun PrimaryCardsStatsGrid(
    cards: PrimaryCardsStats,
    isQuran: Boolean
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Row 1: Students & Present
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrimaryMetricCard(
                title = "عدد الطلاب",
                value = "${cards.totalStudents}",
                icon = Icons.Default.Groups,
                accentColor = NeonBlue,
                modifier = Modifier.weight(1f)
            )
            PrimaryMetricCard(
                title = "إجمالي الحضور",
                value = if (cards.hasData) "${cards.totalPresent}" else "لا توجد بيانات",
                icon = Icons.Default.CheckCircle,
                accentColor = SuccessGreen,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 2: Absent & Excused
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrimaryMetricCard(
                title = "إجمالي الغياب",
                value = if (cards.hasData) "${cards.totalAbsent}" else "لا توجد بيانات",
                icon = Icons.Default.Cancel,
                accentColor = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f)
            )
            PrimaryMetricCard(
                title = "إجمالي الاستئذان",
                value = if (cards.hasData) "${cards.totalExcused}" else "لا توجد بيانات",
                icon = Icons.Default.HourglassEmpty,
                accentColor = WarningAmber,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 3: Section Specific Activities
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isQuran) {
                PrimaryMetricCard(
                    title = "عمليات الحفظ",
                    value = if (cards.hasData) "${cards.totalMemorization}" else "لا توجد بيانات",
                    icon = Icons.Default.AutoStories,
                    accentColor = NeonPurple,
                    modifier = Modifier.weight(1f)
                )
                PrimaryMetricCard(
                    title = "عمليات المراجعة",
                    value = if (cards.hasData) "${cards.totalRevision}" else "لا توجد بيانات",
                    icon = Icons.Default.Replay,
                    accentColor = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
            } else {
                PrimaryMetricCard(
                    title = "عدد الاختبارات",
                    value = if (cards.totalExams > 0) "${cards.totalExams}" else "لا توجد بيانات",
                    icon = Icons.Default.AssignmentLate,
                    accentColor = NeonPurple,
                    modifier = Modifier.weight(1f)
                )
                PrimaryMetricCard(
                    title = "عدد الواجبات",
                    value = if (cards.totalAssignments > 0) "${cards.totalAssignments}" else "لا توجد بيانات",
                    icon = Icons.Default.AssignmentTurnedIn,
                    accentColor = NeonBlue,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PrimaryMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    PremiumCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = value,
                style = if (value.length > 5) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        else MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = if (value == "لا توجد بيانات") MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// -------------------------------------------------------------
// 4. ATTENDANCE RATES SUMMARY CARD
// -------------------------------------------------------------
@Composable
private fun AttendanceRatesSummaryCard(attendance: AttendanceBreakdownStats) {
    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.PieChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "نسب ومؤشرات الحضور",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (!attendance.hasData || attendance.totalRecords == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "لا توجد بيانات حضور كافية لحساب النسبة خلال الفترة المحددة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatPillBox(
                        modifier = Modifier.weight(1f),
                        label = "نسبة الحضور",
                        value = attendance.presentRateFormatted,
                        color = SuccessGreen
                    )
                    StatPillBox(
                        modifier = Modifier.weight(1f),
                        label = "نسبة الغياب",
                        value = attendance.absentRateFormatted,
                        color = MaterialTheme.colorScheme.error
                    )
                    StatPillBox(
                        modifier = Modifier.weight(1f),
                        label = "نسبة الاستئذان",
                        value = attendance.excusedRateFormatted,
                        color = WarningAmber
                    )
                }

                // Segmented Progress Bar
                val total = attendance.totalRecords.toFloat().coerceAtLeast(1f)
                val presentWeight = (attendance.presentCount.toFloat() / total).coerceAtLeast(0.001f)
                val absentWeight = (attendance.absentCount.toFloat() / total).coerceAtLeast(0.001f)
                val excusedWeight = (attendance.excusedCount.toFloat() / total).coerceAtLeast(0.001f)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    if (attendance.presentCount > 0) {
                        Box(
                            modifier = Modifier
                                .weight(presentWeight)
                                .fillMaxHeight()
                                .background(SuccessGreen)
                        )
                    }
                    if (attendance.absentCount > 0) {
                        Box(
                            modifier = Modifier
                                .weight(absentWeight)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.error)
                        )
                    }
                    if (attendance.excusedCount > 0) {
                        Box(
                            modifier = Modifier
                                .weight(excusedWeight)
                                .fillMaxHeight()
                                .background(WarningAmber)
                        )
                    }
                }

                Text(
                    text = "إجمالي سجلات الحضور: ${attendance.totalRecords} (حاضر: ${attendance.presentCount}، غائب: ${attendance.absentCount}، استئذان: ${attendance.excusedCount})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// -------------------------------------------------------------
// 5. GENERAL TRENDS CARD
// -------------------------------------------------------------
@Composable
private fun GeneralTrendsCard(
    comparison: PeriodComparisonStats,
    isQuran: Boolean
) {
    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.TrendingUp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "الاتجاه العام والمقارنة مع الفترة السابقة",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (!comparison.hasPreviousData) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "لا توجد بيانات سابقة كافية للمقارنة مع الفترة المختارة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TrendPill("الحضور", comparison.attendanceTrend, comparison.attendanceDelta)
                    if (isQuran) {
                        TrendPill("الحفظ والمراجعة", comparison.recitationTrend, comparison.recitationDelta)
                    } else {
                        TrendPill("الاختبارات", comparison.examTrend, comparison.examDelta)
                        TrendPill("الواجبات", comparison.assignmentTrend, comparison.assignmentDelta)
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 6. ATTENDANCE TIMELINE CHART CARD
// -------------------------------------------------------------
@Composable
private fun AttendanceTimelineChartCard(dailyPoints: List<DailyAttendancePoint>) {
    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "سجل الحضور اليومي خلال الفترة",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${dailyPoints.size} يوماً مسجلاً",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Horizontal scrolling bar visualizer
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(dailyPoints) { point ->
                    DailyAttendanceBarItem(point = point)
                }
            }

            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendIndicator(color = SuccessGreen, label = "حاضر")
                LegendIndicator(color = MaterialTheme.colorScheme.error, label = "غائب")
                LegendIndicator(color = WarningAmber, label = "استئذان")
            }
        }
    }
}

@Composable
private fun DailyAttendanceBarItem(point: DailyAttendancePoint) {
    val maxBarHeight = 70.dp
    val total = point.totalCount.coerceAtLeast(1).toFloat()
    val presentFraction = (point.presentCount / total).coerceIn(0f, 1f)
    val absentFraction = (point.absentCount / total).coerceIn(0f, 1f)
    val excusedFraction = (point.excusedCount / total).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .width(52.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = point.dayName.take(6),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Text(
            text = point.date.takeLast(5),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )

        // Stacked bar
        Box(
            modifier = Modifier
                .width(18.dp)
                .height(maxBarHeight)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.Bottom
            ) {
                if (excusedFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(maxBarHeight * excusedFraction)
                            .background(WarningAmber)
                    )
                }
                if (absentFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(maxBarHeight * absentFraction)
                            .background(MaterialTheme.colorScheme.error)
                    )
                }
                if (presentFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(maxBarHeight * presentFraction)
                            .background(SuccessGreen)
                    )
                }
            }
        }

        Text(
            text = "${point.presentCount}/${point.totalCount}",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
            color = SuccessGreen
        )
    }
}

@Composable
private fun LegendIndicator(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// -------------------------------------------------------------
// 7. QURAN MEMORIZATION & REVISION ANALYTICS CARDS
// -------------------------------------------------------------
@Composable
private fun QuranMemorizationAnalyticsCard(memorization: MemorizationAnalyticsStats) {
    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AutoStories,
                    contentDescription = null,
                    tint = NeonPurple,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "نشاط الحفظ القرآني",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (!memorization.hasData || memorization.totalRecords == 0) {
                Text(
                    text = "لا توجد سجلات حفظ مسجلة خلال هذه الفترة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatPillBox(
                        modifier = Modifier.weight(1f),
                        label = "سجلات الحفظ",
                        value = "${memorization.totalRecords}",
                        color = NeonPurple
                    )
                    StatPillBox(
                        modifier = Modifier.weight(1f),
                        label = "الطلاب المشاركون",
                        value = "${memorization.activeStudentsCount}",
                        color = NeonBlue
                    )
                    StatPillBox(
                        modifier = Modifier.weight(1f),
                        label = "أكثر الأيام نشاطاً",
                        value = memorization.mostActiveDay ?: "—",
                        color = NeonCyan
                    )
                }

                if (memorization.topStudents.isNotEmpty()) {
                    Text(
                        text = "أكثر الطلاب تسجيلاً للحفظ:",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(memorization.topStudents.size) { i ->
                            val item = memorization.topStudents[i]
                            val name = item.first
                            val count = item.second
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = NeonPurple.copy(alpha = 0.12f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, NeonPurple.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "$count حفظ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonPurple
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuranRevisionAnalyticsCard(revision: RevisionAnalyticsStats) {
    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Replay,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "نشاط المراجعة القرآنية",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (!revision.hasData || revision.totalRecords == 0) {
                Text(
                    text = "لا توجد سجلات مراجعة مسجلة خلال هذه الفترة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatPillBox(
                        modifier = Modifier.weight(1f),
                        label = "سجلات المراجعة",
                        value = "${revision.totalRecords}",
                        color = NeonCyan
                    )
                    StatPillBox(
                        modifier = Modifier.weight(1f),
                        label = "الطلاب المشاركون",
                        value = "${revision.activeStudentsCount}",
                        color = NeonBlue
                    )
                    StatPillBox(
                        modifier = Modifier.weight(1f),
                        label = "أكثر الأيام نشاطاً",
                        value = revision.mostActiveDay ?: "—",
                        color = SuccessGreen
                    )
                }

                if (revision.topStudents.isNotEmpty()) {
                    Text(
                        text = "أكثر الطلاب تسجيلاً للمراجعة:",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(revision.topStudents.size) { i ->
                            val item = revision.topStudents[i]
                            val name = item.first
                            val count = item.second
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = NeonCyan.copy(alpha = 0.12f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "$count مراجعة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 8. MOST ACTIVE STUDENTS CARD (الأكثر نشاطًا)
// -------------------------------------------------------------
@Composable
private fun MostActiveStudentsCard(
    students: List<MostActiveStudentItem>,
    isQuran: Boolean,
    onStudentClick: (String) -> Unit
) {
    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = WarningAmber,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "الأكثر نشاطًا",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "الأكثر تسجيلًا للأنشطة خلال الفترة",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val displayList = students.take(5)
                displayList.forEachIndexed { index, stat ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onStudentClick(stat.studentId) },
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (index == 0) WarningAmber.copy(alpha = 0.2f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (index == 0) WarningAmber else MaterialTheme.colorScheme.primary
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column {
                                    Text(
                                        text = stat.studentName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        MiniStatTag("حضور: ${stat.attendanceDays} يوم")
                                        if (isQuran) {
                                            MiniStatTag("حفظ: ${stat.memorizationCount}")
                                            MiniStatTag("مراجعة: ${stat.revisionCount}")
                                        } else {
                                            MiniStatTag("اختبارات: ${stat.examsCount}")
                                            MiniStatTag("إجمالي: ${stat.totalActivities}")
                                        }
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${stat.totalActivities} نشاط",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 9. WEEKLY TRENDS CARD
// -------------------------------------------------------------
@Composable
private fun WeeklyTrendsCard(
    trends: List<WeeklyTrendPoint>,
    isQuran: Boolean
) {
    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.ViewWeek,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "التحليل الأسبوعي للأنشطة",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "مقارنة الحضور والإنجاز عبر الأسابيع",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                trends.forEach { week ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = week.weekTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = week.dateRange,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = SuccessGreen.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = "🟢 ${week.presentCount} حضور",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = SuccessGreen,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }

                                if (isQuran) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = NeonPurple.copy(alpha = 0.12f)
                                    ) {
                                        Text(
                                            text = "📖 ${week.memorizationCount} حفظ",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = NeonPurple,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = NeonCyan.copy(alpha = 0.12f)
                                    ) {
                                        Text(
                                            text = "🔄 ${week.revisionCount} مراجعة",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = NeonCyan,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 10. INDIVIDUAL STUDENT ANALYTICS CARD
// -------------------------------------------------------------
@Composable
private fun IndividualStudentAnalyticsCard(
    analytics: IndividualStudentAnalytics,
    isQuran: Boolean,
    onDismiss: () -> Unit
) {
    val totalDays = analytics.daysPresent + analytics.daysAbsent + analytics.daysExcused
    val attendanceRate = if (totalDays > 0) "${(analytics.daysPresent * 100 / totalDays)}%" else "—"
    val performanceLevel = if (analytics.daysPresent >= 15) "أداء متميز" else if (analytics.daysPresent >= 8) "أداء جيد" else "يحتاج متابعة"

    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = analytics.studentName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "تحليل فردي مفصل • ${analytics.periodDisplayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "إغلاق التحليل الفردي",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Performance Level Badge & Trend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SuccessGreen.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = performanceLevel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = SuccessGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Text(
                    text = analytics.trendDescription.ifBlank { analytics.activityTrend.text },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Stat Pills Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatPillBox(
                    modifier = Modifier.weight(1f),
                    label = "أيام الحضور",
                    value = "${analytics.daysPresent}",
                    color = SuccessGreen
                )
                StatPillBox(
                    modifier = Modifier.weight(1f),
                    label = "أيام الغياب",
                    value = "${analytics.daysAbsent}",
                    color = MaterialTheme.colorScheme.error
                )
                StatPillBox(
                    modifier = Modifier.weight(1f),
                    label = "أيام الاستئذان",
                    value = "${analytics.daysExcused}",
                    color = WarningAmber
                )
                StatPillBox(
                    modifier = Modifier.weight(1f),
                    label = "نسبة الحضور",
                    value = attendanceRate,
                    color = NeonBlue
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isQuran) {
                    StatPillBox(
                        modifier = Modifier.weight(1f),
                        label = "عمليات الحفظ",
                        value = "${analytics.memorizationCount}",
                        color = NeonPurple
                    )
                    StatPillBox(
                        modifier = Modifier.weight(1f),
                        label = "عمليات المراجعة",
                        value = "${analytics.revisionCount}",
                        color = NeonCyan
                    )
                } else {
                    StatPillBox(
                        modifier = Modifier.weight(1f),
                        label = "الاختبارات",
                        value = "${analytics.examsCount}",
                        color = NeonPurple
                    )
                    StatPillBox(
                        modifier = Modifier.weight(1f),
                        label = "الواجبات",
                        value = "${analytics.assignmentsCount}",
                        color = NeonBlue
                    )
                    StatPillBox(
                        modifier = Modifier.weight(1f),
                        label = "متوسط الدرجات",
                        value = analytics.averageScore?.let { "${it.toInt()}%" } ?: "—",
                        color = SuccessGreen
                    )
                }
            }

            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("إغلاق التحليل الفردي والعودة لعرض الجميع")
            }
        }
    }
}
