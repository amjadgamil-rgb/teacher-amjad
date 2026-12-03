package com.example.presentation.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.ClassRoom
import com.example.domain.model.RecitationType
import com.example.domain.model.Student
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.PremiumCard
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranReportsScreen(
    onNavigateBack: () -> Unit,
    viewModel: QuranReportsViewModel = viewModel(factory = AppViewModelProvider)
) {
    val selectedClassId by viewModel.selectedClassId.collectAsState()
    val selectedStudentId by viewModel.selectedStudentId.collectAsState()
    val selectedDateRange by viewModel.selectedDateRange.collectAsState()
    val selectedRecitationType by viewModel.selectedRecitationType.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()

    val students by viewModel.students.collectAsState()
    val classRooms by viewModel.classRooms.collectAsState()
    val allRecitations by viewModel.recitations.collectAsState()

    var activeTab by remember { mutableStateOf(0) } // 0: Student Summary, 1: Recitation Log
    var isSortMenuOpen by remember { mutableStateOf(false) }

    val filteredRecitations = viewModel.getFilteredRecitations(
        allRecitations = allRecitations,
        classId = selectedClassId,
        studentId = selectedStudentId,
        dateRange = selectedDateRange,
        recType = selectedRecitationType
    )

    val stats = viewModel.computeReportStats(filteredRecitations)
    val studentSummaries = viewModel.computeStudentSummaries(
        studentsList = students,
        filteredRecs = filteredRecitations,
        classId = selectedClassId,
        sort = sortOption
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Brush.linearGradient(listOf(NeonCyan.copy(alpha = 0.3f), NeonPurple.copy(alpha = 0.3f)))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Assessment, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("تقارير التسميع والإتقان", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("تحليل دقيق ومفصل لمقدار الحفظ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { isSortMenuOpen = true }) {
                            Icon(Icons.Default.Sort, contentDescription = "ترتيب", tint = NeonCyan)
                        }
                        DropdownMenu(
                            expanded = isSortMenuOpen,
                            onDismissRequest = { isSortMenuOpen = false }
                        ) {
                            QuranSortOption.values().forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.displayName,
                                            color = if (sortOption == option) NeonCyan else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = if (sortOption == option) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        viewModel.setSortOption(option)
                                        isSortMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Filters Section
            item {
                ReportFiltersCard(
                    classRooms = classRooms,
                    students = students,
                    selectedClassId = selectedClassId,
                    selectedStudentId = selectedStudentId,
                    selectedDateRange = selectedDateRange,
                    selectedRecitationType = selectedRecitationType,
                    onClassSelected = { viewModel.setSelectedClassId(it) },
                    onStudentSelected = { viewModel.setSelectedStudentId(it) },
                    onDateRangeSelected = { viewModel.setSelectedDateRange(it) },
                    onTypeSelected = { viewModel.setSelectedRecitationType(it) }
                )
            }

            // Stats Overview Card
            item {
                OverallStatsCard(stats = stats)
            }

            // Mastery & Errors Distribution
            item {
                MasteryAndErrorCard(stats = stats)
            }

            // Tabs
            item {
                PrimaryTabRow(
                    selectedTabIndex = activeTab,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = NeonCyan
                ) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        text = { Text("أداء الطلاب (${studentSummaries.size})", fontWeight = if (activeTab == 0) FontWeight.Bold else FontWeight.Normal) }
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("سجل الجلسات (${filteredRecitations.size})", fontWeight = if (activeTab == 1) FontWeight.Bold else FontWeight.Normal) }
                    )
                }
            }

            if (activeTab == 0) {
                if (studentSummaries.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text("لا يوجد طلاب مطابقين للتصفية المحددة", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    items(studentSummaries, key = { it.student.id }) { summary ->
                        StudentReportSummaryCard(summary = summary)
                    }
                }
            } else {
                if (filteredRecitations.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text("لا توجد سجلات تسميع مطابقة للتصفية المحددة", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    items(filteredRecitations, key = { it.id }) { rec ->
                        RecitationHistoryCard(
                            record = rec,
                            onEdit = {},
                            onDelete = {}
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportFiltersCard(
    classRooms: List<ClassRoom>,
    students: List<Student>,
    selectedClassId: String,
    selectedStudentId: String,
    selectedDateRange: QuranDateRange,
    selectedRecitationType: RecitationType?,
    onClassSelected: (String) -> Unit,
    onStudentSelected: (String) -> Unit,
    onDateRangeSelected: (QuranDateRange) -> Unit,
    onTypeSelected: (RecitationType?) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.FilterList, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("تصفية التقرير", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }

            // Class Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = selectedClassId.isBlank(),
                        onClick = { onClassSelected("") },
                        label = { Text("جميع الفصول", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonBlue, selectedLabelColor = Color.White)
                    )
                }
                items(classRooms) { cls ->
                    FilterChip(
                        selected = selectedClassId == cls.id,
                        onClick = { onClassSelected(cls.id) },
                        label = { Text(cls.name, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonBlue, selectedLabelColor = Color.White)
                    )
                }
            }

            // Time Range Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(QuranDateRange.values()) { range ->
                    FilterChip(
                        selected = selectedDateRange == range,
                        onClick = { onDateRangeSelected(range) },
                        label = { Text(range.displayName, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonPurple, selectedLabelColor = Color.White)
                    )
                }
            }

            // Recitation Type Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = selectedRecitationType == null,
                        onClick = { onTypeSelected(null) },
                        label = { Text("جميع الأنواع", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonCyan, selectedLabelColor = Color.Black)
                    )
                }
                items(RecitationType.values()) { type ->
                    FilterChip(
                        selected = selectedRecitationType == type,
                        onClick = { onTypeSelected(type) },
                        label = { Text(type.displayName, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonCyan, selectedLabelColor = Color.Black)
                    )
                }
            }
        }
    }
}

@Composable
fun OverallStatsCard(stats: QuranReportStats) {
    PremiumCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("الملخص العام للتسميع", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NeonCyan)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatPill(
                    modifier = Modifier.weight(1f),
                    label = "جلسات التسميع",
                    value = "${stats.totalSessions}",
                    color = NeonBlue,
                    icon = Icons.Default.AutoStories
                )
                StatPill(
                    modifier = Modifier.weight(1f),
                    label = "الآيات المسمعة",
                    value = "${stats.totalAyahs}",
                    color = NeonPurple,
                    icon = Icons.Default.BarChart
                )
                StatPill(
                    modifier = Modifier.weight(1f),
                    label = "متوسط الدرجة",
                    value = String.format(Locale.US, "%.1f%%", stats.averageScore),
                    color = if (stats.averageScore >= 85) SuccessGreen else if (stats.averageScore >= 70) NeonCyan else WarningAmber,
                    icon = Icons.Default.Star
                )
            }
        }
    }
}

@Composable
fun MasteryAndErrorCard(stats: QuranReportStats) {
    PremiumCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("مستويات الأداء والإتقان", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))

            val total = stats.totalSessions.coerceAtLeast(1).toFloat()

            DistributionRow(label = "ممتاز (90-100%)", count = stats.excellentCount, total = stats.totalSessions, color = SuccessGreen)
            DistributionRow(label = "جيد جداً (80-89%)", count = stats.veryGoodCount, total = stats.totalSessions, color = NeonCyan)
            DistributionRow(label = "جيد (70-79%)", count = stats.goodCount, total = stats.totalSessions, color = WarningAmber)
            DistributionRow(label = "يحتاج متابعة (<70%)", count = stats.needsFollowUpCount, total = stats.totalSessions, color = MaterialTheme.colorScheme.error)

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(8.dp))

            Text("توزيع الأخطاء المرصودة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ErrorSummaryPill(modifier = Modifier.weight(1f), label = "حفظ", count = stats.totalMemErrors)
                ErrorSummaryPill(modifier = Modifier.weight(1f), label = "تجويد", count = stats.totalTajweedErrors)
                ErrorSummaryPill(modifier = Modifier.weight(1f), label = "تشكيل", count = stats.totalTashkeelErrors)
                ErrorSummaryPill(modifier = Modifier.weight(1f), label = "وقف", count = stats.totalWaqfErrors)
                ErrorSummaryPill(modifier = Modifier.weight(1f), label = "نطق", count = stats.totalPronErrors)
            }
        }
    }
}

@Composable
fun DistributionRow(label: String, count: Int, total: Int, color: Color) {
    val progress = if (total > 0) count.toFloat() / total.toFloat() else 0f
    Column(modifier = Modifier.padding(vertical = 3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            Text("$count (${String.format(Locale.US, "%.0f%%", progress * 100)})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = color)
        }
        Spacer(modifier = Modifier.height(2.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = DarkSurface
        )
    }
}

@Composable
fun ErrorSummaryPill(modifier: Modifier = Modifier, label: String, count: Int) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(DarkSurface)
            .border(1.dp, if (count > 0) MaterialTheme.colorScheme.error.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$count", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (count > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            Text(label, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun StudentReportSummaryCard(summary: StudentQuranReportSummary) {
    PremiumCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(NeonBlue, NeonPurple))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(summary.student.name.take(1), fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(summary.student.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("فصل: ${summary.student.classRoom.ifBlank { "عام" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                val scoreColor = if (summary.averageScore >= 85) SuccessGreen else if (summary.averageScore >= 70) NeonCyan else WarningAmber
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(scoreColor.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (summary.totalSessions > 0) String.format(Locale.US, "%.1f%%", summary.averageScore) else "لا توجد جلسات",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = scoreColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("الجلسات: ${summary.totalSessions}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("الآيات: ${summary.totalAyahs}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("السور: ${summary.distinctSurahsCount}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("الأخطاء: ${summary.totalErrors}", style = MaterialTheme.typography.bodySmall, color = if (summary.totalErrors > 0) MaterialTheme.colorScheme.error else SuccessGreen)
            }
        }
    }
}
