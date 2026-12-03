package com.example.presentation.performance

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.domain.section.EducationalSection
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.CompactSearchIconButton
import com.example.ui.components.UnifiedExpandableSearchBar
import com.example.ui.theme.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentPerformanceTrackerScreen(
    viewModel: StudentPerformanceTrackerViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit = {},
    onNavigateToStudentDetail: (String) -> Unit = {}
) {
    val state by viewModel.dashboardUiState.collectAsState()
    val currentSection by viewModel.currentSection.collectAsState()

    var isSearchOpen by remember { mutableStateOf(false) }
    var showCustomDateDialog by remember { mutableStateOf(false) }
    var customStartInput by remember { mutableStateOf(state.customStartDate) }
    var customEndInput by remember { mutableStateOf(state.customEndDate) }
    var showSortMenu by remember { mutableStateOf(false) }

    if (showCustomDateDialog) {
        AlertDialog(
            onDismissRequest = { showCustomDateDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = {
                Text("تحديد فترة مخصصة", fontWeight = FontWeight.Bold, color = TextPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("أدخل التواريخ بصيغة YYYY-MM-DD", color = TextSecondary, fontSize = 13.sp)
                    OutlinedTextField(
                        value = customStartInput,
                        onValueChange = { customStartInput = it },
                        label = { Text("من تاريخ") },
                        placeholder = { Text("2026-08-01") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryTeal,
                            unfocusedBorderColor = OutlineBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    OutlinedTextField(
                        value = customEndInput,
                        onValueChange = { customEndInput = it },
                        label = { Text("إلى تاريخ") },
                        placeholder = { Text("2026-08-31") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryTeal,
                            unfocusedBorderColor = OutlineBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateCustomDateRange(customStartInput.trim(), customEndInput.trim())
                        viewModel.updatePeriod(PerformanceDatePeriod.CUSTOM)
                        showCustomDateDialog = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = OnPrimaryWhite)
                ) {
                    Text("تطبيق", color = OnPrimaryWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDateDialog = false }) {
                    Text("إلغاء", color = TextSecondary)
                }
            },
            containerColor = SurfaceWhite
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "لوحة متابعة أداء الطلاب",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = TextPrimary
                        )
                        Text(
                            currentSection.title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = PrimaryTeal
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    CompactSearchIconButton(
                        onClick = { isSearchOpen = !isSearchOpen },
                        hasActiveQuery = state.searchQuery.isNotEmpty()
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    Box {
                        IconButton(onClick = { showSortMenu = true }) {
                            Icon(
                                Icons.AutoMirrored.Filled.Sort,
                                contentDescription = "ترتيب الطلاب",
                                tint = PrimaryTeal
                            )
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false },
                            modifier = Modifier.background(SurfaceWhite)
                        ) {
                            Text(
                                "ترتيب الطلاب حسب:",
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                fontWeight = FontWeight.Bold,
                                color = PrimaryTeal,
                                fontSize = 13.sp
                            )
                            PerformanceSortCriteria.values().forEach { criteria ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                criteria.displayName,
                                                color = if (state.selectedSortCriteria == criteria) PrimaryTeal else TextPrimary,
                                                fontWeight = if (state.selectedSortCriteria == criteria) FontWeight.Bold else FontWeight.Normal
                                            )
                                            if (state.selectedSortCriteria == criteria) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = PrimaryTeal,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        viewModel.updateSortCriteria(criteria)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceWhite
                )
            )
        },
        containerColor = BackgroundLight
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("student_performance_tracker_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. SECTION SWITCHER (حلقة التحفيظ vs المدرسة الحكومية)
            item {
                SectionSwitcherCard(
                    currentSection = currentSection,
                    onSectionSelect = { viewModel.setSection(it) }
                )
            }

            // 2. PERIOD SELECTOR CHIPS (هذا الشهر، الشهر الماضي، آخر 30 يوماً، مخصص)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "الفترة الزمنية للتحليل",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Text(
                            when (state.selectedPeriod) {
                                PerformanceDatePeriod.TODAY -> "اليوم"
                                PerformanceDatePeriod.THIS_WEEK -> "هذا الأسبوع"
                                PerformanceDatePeriod.THIS_MONTH -> "الشهر الحالي"
                                PerformanceDatePeriod.LAST_MONTH -> "الشهر السابق"
                                PerformanceDatePeriod.LAST_30_DAYS -> "30 يوماً مضت"
                                PerformanceDatePeriod.CUSTOM -> "${state.customStartDate} ⬅ ${state.customEndDate}"
                            },
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(PerformanceDatePeriod.values()) { period ->
                            val isSelected = state.selectedPeriod == period
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (period == PerformanceDatePeriod.CUSTOM) {
                                        showCustomDateDialog = true
                                    } else {
                                        viewModel.updatePeriod(period)
                                    }
                                },
                                shape = RoundedCornerShape(50.dp),
                                label = {
                                    Text(
                                        period.displayName,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryTeal,
                                    selectedLabelColor = OnPrimaryWhite,
                                    containerColor = SurfaceWhite,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = OutlineBorder,
                                    selectedBorderColor = PrimaryTeal
                                )
                            )
                        }
                    }
                }
            }

            // 3. STATS SUMMARY ROW
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MiniStatSummaryCard(
                        title = "إجمالي الطلاب",
                        value = "${state.totalStudentsCount}",
                        accentColor = InfoBlue,
                        modifier = Modifier.weight(1f)
                    )
                    MiniStatSummaryCard(
                        title = "ممتاز",
                        value = "${state.excellentCount}",
                        accentColor = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                    MiniStatSummaryCard(
                        title = "جيد",
                        value = "${state.goodCount}",
                        accentColor = SecondaryAmber,
                        modifier = Modifier.weight(1f)
                    )
                    MiniStatSummaryCard(
                        title = "متابعة",
                        value = "${state.needsFollowUpCount}",
                        accentColor = ErrorRed,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 4. EXPANDABLE SEARCH BAR & PERFORMANCE FILTER CHIPS
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UnifiedExpandableSearchBar(
                        visible = isSearchOpen,
                        query = state.searchQuery,
                        onQueryChange = { viewModel.updateSearchQuery(it) },
                        onClose = {
                            isSearchOpen = false
                            viewModel.updateSearchQuery("")
                        },
                        placeholder = "ابحث عن طالب بالاسم أو الرقم..."
                    )

                    // Performance Filter Chips
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(PerformanceStatusCategory.values()) { category ->
                            val isSelected = state.selectedCategoryFilter == category
                            val tagColor = when (category) {
                                PerformanceStatusCategory.ALL -> PrimaryTeal
                                PerformanceStatusCategory.EXCELLENT -> SuccessGreen
                                PerformanceStatusCategory.GOOD -> SecondaryAmber
                                PerformanceStatusCategory.NEEDS_FOLLOW_UP -> ErrorRed
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.updateCategoryFilter(category) },
                                shape = RoundedCornerShape(50.dp),
                                label = {
                                    Text(
                                        category.badgeText,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tagColor.copy(alpha = 0.14f),
                                    selectedLabelColor = tagColor,
                                    containerColor = SurfaceWhite,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = OutlineBorder,
                                    selectedBorderColor = tagColor
                                )
                            )
                        }
                    }
                }
            }

            // 5. SORT INDICATOR BADGE
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "قائمة طلاب القسم (${state.studentsOverviewList.size})",
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        fontSize = 16.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .background(PrimaryContainerTeal)
                            .border(1.dp, PrimaryTeal.copy(alpha = 0.25f), RoundedCornerShape(50.dp))
                            .clickable { showSortMenu = true }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Sort,
                            contentDescription = null,
                            tint = PrimaryTeal,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            "مرتب حسب: ${state.selectedSortCriteria.displayName}",
                            color = PrimaryTeal,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 6. STUDENTS LIST
            if (state.isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PrimaryTeal)
                    }
                }
            } else if (state.studentsOverviewList.isEmpty()) {
                item {
                    EmptyStudentsStateCard(
                        query = state.searchQuery,
                        sectionTitle = currentSection.title
                    )
                }
            } else {
                items(state.studentsOverviewList, key = { it.student.id }) { overview ->
                    StudentPerformanceCard(
                        overview = overview,
                        onClick = { onNavigateToStudentDetail(overview.student.id) }
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun SectionSwitcherCard(
    currentSection: EducationalSection,
    onSectionSelect: (EducationalSection) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "اختر القسم التعليمي للمتابعة",
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary,
                fontSize = 12.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Quran Option
                val isQuran = currentSection == EducationalSection.QURAN
                SectionSelectButton(
                    title = "حلقة ربيعة بن كعب الأسلمي",
                    subtitle = "حفظ ومراجعة وتسميع",
                    isSelected = isQuran,
                    accentColor = SecondaryAmber,
                    modifier = Modifier.weight(1f),
                    onClick = { onSectionSelect(EducationalSection.QURAN) }
                )

                // School Option
                val isSchool = currentSection == EducationalSection.SCHOOL
                SectionSelectButton(
                    title = "المدرسة الحكومية",
                    subtitle = "فصول واختبارات وواجبات",
                    isSelected = isSchool,
                    accentColor = PrimaryTeal,
                    modifier = Modifier.weight(1f),
                    onClick = { onSectionSelect(EducationalSection.SCHOOL) }
                )
            }
        }
    }
}

@Composable
private fun SectionSelectButton(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) accentColor.copy(alpha = 0.12f) else SurfaceSubtle)
            .border(
                1.5.dp,
                if (isSelected) accentColor else OutlineBorder,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (isSelected) TextPrimary else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .background(accentColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = OnPrimaryWhite,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
            Text(
                subtitle,
                fontSize = 11.sp,
                color = if (isSelected) accentColor else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniStatSummaryCard(
    title: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceWhite)
            .border(1.dp, OutlineBorder, RoundedCornerShape(16.dp))
            .padding(10.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                value,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Text(
                title,
                fontSize = 11.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun StudentPerformanceCard(
    overview: StudentPerformanceOverview,
    onClick: () -> Unit
) {
    val categoryColor = when (overview.performanceCategory) {
        PerformanceStatusCategory.EXCELLENT -> SuccessGreen
        PerformanceStatusCategory.GOOD -> SecondaryAmber
        PerformanceStatusCategory.NEEDS_FOLLOW_UP -> ErrorRed
        PerformanceStatusCategory.ALL -> TextSecondary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("student_perf_card_${overview.student.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Rank, Name, Class & Overall Performance Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(PrimaryContainerTeal, CircleShape)
                            .border(1.dp, PrimaryTeal.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "#${overview.rank}",
                            fontWeight = FontWeight.Bold,
                            color = PrimaryTeal,
                            fontSize = 12.sp
                        )
                    }
                    Column {
                        Text(
                            overview.student.name,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            fontSize = 16.sp
                        )
                        Text(
                            overview.student.classRoom.ifBlank { "الصف: غير محدد" },
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                // Performance Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50.dp))
                        .background(categoryColor.copy(alpha = 0.14f))
                        .border(1.dp, categoryColor.copy(alpha = 0.35f), RoundedCornerShape(50.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        overview.performanceCategory.badgeText,
                        color = categoryColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }

            HorizontalDivider(color = OutlineBorder, thickness = 1.dp)

            // Metrics Grid: الحضور، الحفظ، المراجعة، الاختبارات، الواجبات
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // 1. Attendance
                MetricIndicatorItem(
                    emoji = "📅",
                    title = "الحضور",
                    value = overview.attendanceRate?.let { "${String.format(Locale.US, "%.0f", it)}%" } ?: "—",
                    color = overview.attendanceRate?.let { if (it >= 85) SuccessGreen else SecondaryAmber } ?: TextSecondary
                )

                // 2. Memorization
                MetricIndicatorItem(
                    emoji = "📖",
                    title = "الحفظ",
                    value = if (overview.memorizationCount > 0) "${overview.memorizationCount} جلسات" else "—",
                    color = if (overview.memorizationCount > 0) SecondaryAmber else TextSecondary
                )

                // 3. Revision
                MetricIndicatorItem(
                    emoji = "🔄",
                    title = "المراجعة",
                    value = if (overview.revisionCount > 0) "${overview.revisionCount} جلسات" else "—",
                    color = if (overview.revisionCount > 0) InfoBlue else TextSecondary
                )

                // 4. Exams
                MetricIndicatorItem(
                    emoji = "📝",
                    title = "الاختبارات",
                    value = overview.examAverageScore?.let { "${String.format(Locale.US, "%.0f", it)}%" } ?: "—",
                    color = overview.examAverageScore?.let { if (it >= 80) SuccessGreen else SecondaryAmber } ?: TextSecondary
                )

                // 5. Assignments
                MetricIndicatorItem(
                    emoji = "📚",
                    title = "الواجبات",
                    value = overview.assignmentCompletionRate?.let { "${String.format(Locale.US, "%.0f", it)}%" } ?: if (overview.submittedAssignmentsCount > 0) "${overview.submittedAssignmentsCount} مسلّم" else "—",
                    color = overview.assignmentCompletionRate?.let { if (it >= 80) SuccessGreen else SecondaryAmber } ?: TextSecondary
                )
            }

            // Footer: Detailed Click Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (overview.lastMemorizationText != null) {
                    Text(
                        "آخر حفظ: ${overview.lastMemorizationText}",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Text(
                        if (overview.hasData) "بيانات الفترة متوفرة" else "لا توجد بيانات كافية لهذه الفترة",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "تفاصيل الأداء",
                        color = PrimaryTeal,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        Icons.Default.ArrowForwardIos,
                        contentDescription = "عرض التفاصيل",
                        tint = PrimaryTeal,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricIndicatorItem(
    emoji: String,
    title: String,
    value: String,
    color: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(emoji, fontSize = 14.sp)
        Text(title, fontSize = 11.sp, color = TextSecondary)
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun EmptyStudentsStateCard(
    query: String,
    sectionTitle: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(SurfaceSubtle, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Groups,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                if (query.isNotBlank()) "لم يتم العثور على نتائج للبحث" else "لا يوجد طلاب مسجلون في هذا القسم حالياً",
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                fontSize = 15.sp
            )
            Text(
                if (query.isNotBlank()) "تأكد من كتابة الاسم بالشكل الصحيح أو امسح خانة البحث." else "يتم عرض طلاب قسم \"$sectionTitle\" حصراً وفقاً لقواعد العزل التام.",
                color = TextSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
