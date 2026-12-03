package com.example.presentation.dailylog

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.*
import com.example.domain.section.EducationalSection
import com.example.presentation.AppViewModelProvider
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherDailyLogScreen(
    onNavigateBack: () -> Unit,
    viewModel: TeacherDailyLogViewModel = viewModel(factory = AppViewModelProvider)
) {
    val overview by viewModel.dayOverview.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val activeFilter by viewModel.selectedFilter.collectAsState()
    val selectedStudentForDetails by viewModel.selectedStudentForDetails.collectAsState()
    val currentSection by viewModel.currentSection.collectAsState()

    var showDatePicker by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            topBar = {
                DailyLogTopBar(
                    currentSection = currentSection,
                    onNavigateBack = onNavigateBack
                )
            },
            containerColor = BackgroundLight
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Section Selector
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    SectionSelectorTab(
                        currentSection = currentSection,
                        onSectionSelected = { viewModel.selectSection(it) }
                    )
                }

                // 2. Date Navigation Bar
                item {
                    DateNavigationBar(
                        formattedDate = overview.formattedArabicDate,
                        rawDate = overview.date,
                        onPrevDay = { viewModel.goToPreviousDay() },
                        onNextDay = { viewModel.goToNextDay() },
                        onPickDate = { showDatePicker = true },
                        onToday = { viewModel.goToToday() }
                    )
                }

                // 3. Daily Summary Card
                item {
                    DailySummaryCard(
                        summary = overview.summary,
                        isQuranSection = currentSection == EducationalSection.QURAN
                    )
                }

                // 4. Day Announcements (if any)
                if (overview.announcements.isNotEmpty()) {
                    item {
                        DayAnnouncementsSection(announcements = overview.announcements)
                    }
                }

                // 5. Day Exams & Assignments (if any)
                if (overview.dayExams.isNotEmpty() || overview.dayAssignments.isNotEmpty()) {
                    item {
                        DayExamsAndAssignmentsSection(
                            exams = overview.dayExams,
                            assignments = overview.dayAssignments
                        )
                    }
                }

                // 6. Search Bar
                item {
                    DailyLogSearchBar(
                        query = searchQuery,
                        onQueryChange = { viewModel.updateSearchQuery(it) }
                    )
                }

                // 7. Filter Chips Row
                item {
                    FilterChipsRow(
                        selectedFilter = activeFilter,
                        onFilterSelected = { viewModel.updateFilter(it) },
                        isQuranSection = currentSection == EducationalSection.QURAN
                    )
                }

                // 8. Students List Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "سجل طلاب القسم (${overview.students.size})",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        if (activeFilter != DailyLogFilter.ALL || searchQuery.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    viewModel.updateSearchQuery("")
                                    viewModel.updateFilter(DailyLogFilter.ALL)
                                }
                            ) {
                                Text("إلغاء الفلاتر", color = PrimaryTeal, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // 9. Student Cards or Empty State
                if (overview.students.isEmpty()) {
                    item {
                        DailyLogEmptyState(
                            hasNoDataAtAll = !overview.summary.hasAnyDataForDay && searchQuery.isBlank() && activeFilter == DailyLogFilter.ALL
                        )
                    }
                } else {
                    items(overview.students, key = { it.student.id }) { studentEntry ->
                        DailyStudentCard(
                            entry = studentEntry,
                            isQuranSection = currentSection == EducationalSection.QURAN,
                            onClick = { viewModel.selectStudentForDetails(studentEntry) }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }

        // Date Picker Dialog
        if (showDatePicker) {
            DailyLogDatePickerDialog(
                currentDateStr = overview.date,
                onDateSelected = { selectedDate ->
                    viewModel.setDate(selectedDate)
                    showDatePicker = false
                },
                onDismiss = { showDatePicker = false }
            )
        }

        // Student Day Details Dialog
        selectedStudentForDetails?.let { entry ->
            StudentDayDetailDialog(
                entry = entry,
                date = overview.date,
                formattedDate = overview.formattedArabicDate,
                isQuranSection = currentSection == EducationalSection.QURAN,
                announcements = overview.announcements,
                onDismiss = { viewModel.selectStudentForDetails(null) }
            )
        }
    }
}

@Composable
private fun DailyLogTopBar(
    currentSection: EducationalSection,
    onNavigateBack: () -> Unit
) {
    Surface(
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.testTag("daily_log_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "الرجوع",
                    tint = TextPrimary
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "📋 السجل اليومي للمعلم",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = currentSection.title,
                    fontSize = 12.sp,
                    color = if (currentSection == EducationalSection.QURAN) SecondaryAmber else PrimaryTeal,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SectionSelectorTab(
    currentSection: EducationalSection,
    onSectionSelected: (EducationalSection) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Quran Circle Tab
            val isQuran = currentSection == EducationalSection.QURAN
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isQuran) Brush.horizontalGradient(
                            listOf(Color(0xFF059669), Color(0xFF10B981))
                        ) else Brush.horizontalGradient(
                            listOf(Color.Transparent, Color.Transparent)
                        )
                    )
                    .clickable { onSectionSelected(EducationalSection.QURAN) }
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("📖", fontSize = 16.sp)
                    Text(
                        text = "حلقة ربيعة بن كعب",
                        fontSize = 13.sp,
                        fontWeight = if (isQuran) FontWeight.Bold else FontWeight.Medium,
                        color = if (isQuran) Color.White else TextSecondary
                    )
                }
            }

            // School Tab
            val isSchool = currentSection == EducationalSection.SCHOOL
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isSchool) Brush.horizontalGradient(
                            listOf(Color(0xFF0284C7), PrimaryTeal)
                        ) else Brush.horizontalGradient(
                            listOf(Color.Transparent, Color.Transparent)
                        )
                    )
                    .clickable { onSectionSelected(EducationalSection.SCHOOL) }
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("🏫", fontSize = 16.sp)
                    Text(
                        text = "المدرسة الحكومية",
                        fontSize = 13.sp,
                        fontWeight = if (isSchool) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSchool) Color.White else TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun DateNavigationBar(
    formattedDate: String,
    rawDate: String,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onPickDate: () -> Unit,
    onToday: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, OutlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Next Day Button (right arrow in RTL -> next day)
                IconButton(
                    onClick = onNextDay,
                    modifier = Modifier
                        .size(38.dp)
                        .background(SurfaceSubtle, CircleShape)
                        .testTag("next_day_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "اليوم التالي",
                        tint = PrimaryTeal,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Date display in middle
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onPickDate() }
                        .padding(horizontal = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = PrimaryTeal,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = formattedDate.ifBlank { rawDate },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                    }
                    Text(
                        text = rawDate,
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }

                // Prev Day Button (left arrow in RTL -> prev day)
                IconButton(
                    onClick = onPrevDay,
                    modifier = Modifier
                        .size(38.dp)
                        .background(SurfaceSubtle, CircleShape)
                        .testTag("prev_day_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "اليوم السابق",
                        tint = PrimaryTeal,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Secondary row: Quick Pick Date and Today buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onPickDate,
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceSubtle),
                    border = BorderStroke(1.dp, OutlineBorder),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = null,
                        tint = PrimaryTeal,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("📆 اختيار تاريخ", fontSize = 12.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = onToday,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF10B981)),
                    border = BorderStroke(1.dp, Color(0xFF10B981)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("اليوم", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DailySummaryCard(
    summary: DailySectionSummary,
    isQuranSection: Boolean
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, OutlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("📋", fontSize = 18.sp)
                    Text(
                        text = "ملخص اليوم",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SurfaceSubtle,
                    border = BorderStroke(1.dp, OutlineBorder)
                ) {
                    Text(
                        text = "👥 إجمالي الطلاب: ${summary.totalStudents}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Attendance counters row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricPill(
                    label = "حاضر",
                    count = summary.presentCount,
                    icon = "🟢",
                    color = Color(0xFF10B981),
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = "غائب",
                    count = summary.absentCount,
                    icon = "🔴",
                    color = Color(0xFFEF4444),
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = "مستأذن",
                    count = summary.excusedCount,
                    icon = "🟡",
                    color = Color(0xFFF59E0B),
                    modifier = Modifier.weight(1f)
                )
            }

            Divider(color = OutlineBorder, thickness = 0.5.dp)

            // Academic counters grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isQuranSection) {
                    ActivityCounterBox(
                        title = "سجلات الحفظ",
                        count = summary.memorizationCount,
                        icon = "📖",
                        color = Color(0xFF10B981),
                        modifier = Modifier.weight(1f)
                    )
                    ActivityCounterBox(
                        title = "سجلات المراجعة",
                        count = summary.revisionCount,
                        icon = "🔄",
                        color = PrimaryTeal,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    ActivityCounterBox(
                        title = "الواجبات",
                        count = summary.assignmentsCount,
                        icon = "📚",
                        color = Color(0xFF38BDF8),
                        modifier = Modifier.weight(1f)
                    )
                    ActivityCounterBox(
                        title = "الاختبارات",
                        count = summary.examsCount,
                        icon = "📝",
                        color = Color(0xFFA855F7),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isQuranSection) {
                    ActivityCounterBox(
                        title = "الاختبارات",
                        count = summary.examsCount,
                        icon = "📝",
                        color = Color(0xFFA855F7),
                        modifier = Modifier.weight(1f)
                    )
                }
                ActivityCounterBox(
                    title = "الإعلانات",
                    count = summary.announcementsCount,
                    icon = "📢",
                    color = Color(0xFFEC4899),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    count: Int,
    icon: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(icon, fontSize = 12.sp)
                Spacer(modifier = Modifier.width(4.dp))
                Text(label, fontSize = 11.sp, color = color, fontWeight = FontWeight.Medium)
            }
            Text(
                text = "$count",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }
    }
}

@Composable
private fun ActivityCounterBox(
    title: String,
    count: Int,
    icon: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SurfaceSubtle,
        border = BorderStroke(1.dp, OutlineBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(icon, fontSize = 14.sp)
                Text(
                    text = title,
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
            Text(
                text = if (count > 0) "$count" else "لا توجد",
                fontSize = if (count > 0) 14.sp else 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (count > 0) color else TextSecondary
            )
        }
    }
}

@Composable
private fun DayAnnouncementsSection(
    announcements: List<Announcement>
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, Color(0xFFEC4899).copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("📢", fontSize = 16.sp)
                Text(
                    text = "إعلانات هذا اليوم (${announcements.size})",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            announcements.forEach { ann ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceSubtle,
                    border = BorderStroke(0.5.dp, OutlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ann.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = when {
                                    ann.isUrgent -> Color(0xFFEF4444).copy(alpha = 0.2f)
                                    ann.isImportant -> Color(0xFFF59E0B).copy(alpha = 0.2f)
                                    else -> PrimaryTeal.copy(alpha = 0.2f)
                                }
                            ) {
                                Text(
                                    text = ann.priorityDisplayName,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        ann.isUrgent -> Color(0xFFEF4444)
                                        ann.isImportant -> Color(0xFFF59E0B)
                                        else -> PrimaryTeal
                                    },
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (ann.effectiveBody.isNotBlank()) {
                            Text(
                                text = ann.effectiveBody,
                                fontSize = 12.sp,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayExamsAndAssignmentsSection(
    exams: List<DailyExamSummaryItem>,
    assignments: List<DailyAssignmentSummaryItem>
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (exams.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, Color(0xFFA855F7).copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("📝", fontSize = 16.sp)
                        Text(
                            text = "اختبارات هذا اليوم (${exams.size})",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }

                    exams.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SurfaceSubtle,
                            border = BorderStroke(0.5.dp, OutlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(10.dp)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.exam.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "المادة: ${item.exam.subject.ifBlank { "عام" }} | المدة: ${item.exam.durationMinutes} دقيقة",
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "المشاركون: ${item.participantCount}",
                                        fontSize = 11.sp,
                                        color = PrimaryTeal,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (item.participantCount > 0) {
                                        Text(
                                            text = "المتوسط: ${String.format(Locale.US, "%.1f", item.averageScore)}",
                                            fontSize = 11.sp,
                                            color = Color(0xFF10B981)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (assignments.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, PrimaryTeal.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("📚", fontSize = 16.sp)
                        Text(
                            text = "واجبات هذا اليوم (${assignments.size})",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }

                    assignments.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SurfaceSubtle,
                            border = BorderStroke(0.5.dp, OutlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(10.dp)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.assignment.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "المادة: ${item.assignment.subject.ifBlank { "عام" }} | النوع: ${item.assignment.assignmentTypeDisplay}",
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                }
                                Text(
                                    text = "تم التسليم: ${item.submittedCount}/${item.totalAssigned}",
                                    fontSize = 11.sp,
                                    color = Color(0xFF10B981),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyLogSearchBar(
    query: String,
    onQueryChange: (String) -> Unit
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text("🔍 البحث عن طالب...", color = TextSecondary, fontSize = 13.sp) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_log_search_field"),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = SurfaceWhite,
            unfocusedContainerColor = SurfaceWhite,
            focusedBorderColor = PrimaryTeal,
            unfocusedBorderColor = OutlineBorder,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        ),
        singleLine = true,
        trailingIcon = {
            if (query.isNotBlank()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "مسح", tint = TextSecondary)
                }
            }
        }
    )
}

@Composable
private fun FilterChipsRow(
    selectedFilter: DailyLogFilter,
    onFilterSelected: (DailyLogFilter) -> Unit,
    isQuranSection: Boolean
) {
    val filters = if (isQuranSection) {
        listOf(
            DailyLogFilter.ALL,
            DailyLogFilter.PRESENT,
            DailyLogFilter.ABSENT,
            DailyLogFilter.EXCUSED,
            DailyLogFilter.HAS_MEMORIZATION,
            DailyLogFilter.HAS_REVISION,
            DailyLogFilter.HAS_EXAM
        )
    } else {
        listOf(
            DailyLogFilter.ALL,
            DailyLogFilter.PRESENT,
            DailyLogFilter.ABSENT,
            DailyLogFilter.EXCUSED,
            DailyLogFilter.HAS_ASSIGNMENT,
            DailyLogFilter.HAS_EXAM
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        filters.forEach { filter ->
            val isSelected = selectedFilter == filter
            Surface(
                shape = RoundedCornerShape(50.dp),
                color = if (isSelected) PrimaryTeal else SurfaceWhite,
                border = BorderStroke(1.dp, if (isSelected) PrimaryTeal else OutlineBorder),
                modifier = Modifier
                    .clickable { onFilterSelected(filter) }
                    .testTag("filter_${filter.name}")
            ) {
                Text(
                    text = filter.title,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) Color.White else TextPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun DailyStudentCard(
    entry: DailyStudentLogEntry,
    isQuranSection: Boolean,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, OutlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("student_card_${entry.student.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: Student Name + Attendance Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))
                                ),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = entry.student.name.take(1),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Column {
                        Text(
                            text = entry.student.name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "الرقم: ${entry.student.studentNumber.ifBlank { entry.student.id.takeLast(4) }}",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }

                // Attendance Badge
                AttendanceStatusBadge(status = entry.attendanceStatus)
            }

            Divider(color = OutlineBorder, thickness = 0.5.dp)

            // Activities preview for today
            if (!entry.hasAnyActivity && entry.attendance == null) {
                Text(
                    text = "لا توجد بيانات مسجلة لهذا اليوم",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Quran section: Memorization & Revision
                    if (isQuranSection) {
                        if (entry.hasMemorization) {
                            entry.memorizationRecords.forEach { mem ->
                                ActivityRowItem(
                                    icon = "📖",
                                    label = "الحفظ",
                                    value = "سورة ${mem.effectiveSurahName} (${mem.fromAyah}–${mem.toAyah})",
                                    score = "${mem.score}%",
                                    badgeColor = Color(0xFF10B981)
                                )
                            }
                        }

                        if (entry.hasRevision) {
                            entry.revisionRecords.forEach { rev ->
                                ActivityRowItem(
                                    icon = "🔄",
                                    label = "المراجعة",
                                    value = "سورة ${rev.effectiveSurahName} (${rev.fromAyah}–${rev.toAyah})",
                                    score = "${rev.score}%",
                                    badgeColor = PrimaryTeal
                                )
                            }
                        }
                    }

                    // Exams
                    if (entry.hasExam) {
                        entry.examSubmissions.forEach { (exam, sub) ->
                            ActivityRowItem(
                                icon = "📝",
                                label = "الاختبار",
                                value = exam?.title ?: sub.examTitle.ifBlank { "اختبار" },
                                score = "${sub.score}/${exam?.effectiveMaxScore ?: sub.maxScore}",
                                badgeColor = Color(0xFFA855F7)
                            )
                        }
                    }

                    // Assignments
                    if (entry.hasAssignment) {
                        entry.assignmentSubmissions.forEach { (assignment, sub) ->
                            val statusText = when (sub?.status) {
                                SubmissionStatus.SUBMITTED -> "تم التسليم"
                                SubmissionStatus.GRADED -> "تم التقييم (${sub.score} د)"
                                SubmissionStatus.LATE -> "متأخر"
                                else -> "لم يتم التسليم"
                            }
                            val statusColor = when (sub?.status) {
                                SubmissionStatus.SUBMITTED, SubmissionStatus.GRADED -> Color(0xFF10B981)
                                SubmissionStatus.LATE -> Color(0xFFF59E0B)
                                else -> Color(0xFFEF4444)
                            }
                            ActivityRowItem(
                                icon = "📚",
                                label = "الواجب",
                                value = assignment.title,
                                score = statusText,
                                badgeColor = statusColor
                            )
                        }
                    }
                }
            }

            // Footer hint
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "عرض التفاصيل الكاملة ◀",
                    fontSize = 11.sp,
                    color = PrimaryTeal,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun ActivityRowItem(
    icon: String,
    label: String,
    value: String,
    score: String,
    badgeColor: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SurfaceSubtle,
        border = BorderStroke(0.5.dp, OutlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(icon, fontSize = 12.sp)
                Text(
                    text = "$label: $value",
                    fontSize = 12.sp,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = badgeColor.copy(alpha = 0.15f)
            ) {
                Text(
                    text = score,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun AttendanceStatusBadge(status: AttendanceStatus?) {
    val (text, color, icon) = when (status) {
        AttendanceStatus.PRESENT -> Triple("حاضر", Color(0xFF10B981), "🟢")
        AttendanceStatus.ABSENT -> Triple("غائب", Color(0xFFEF4444), "🔴")
        AttendanceStatus.EXCUSED -> Triple("مستأذن", Color(0xFFF59E0B), "🟡")
        AttendanceStatus.LATE -> Triple("متأخر", Color(0xFFEAB308), "⏰")
        null -> Triple("لم يسجل", TextSecondary, "⚪")
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(icon, fontSize = 10.sp)
            Text(
                text = text,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
private fun DailyLogEmptyState(hasNoDataAtAll: Boolean) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, OutlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(32.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("📋", fontSize = 42.sp)
            Text(
                text = "لا توجد سجلات لهذا اليوم",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = if (hasNoDataAtAll) "لم يتم تسجيل أنشطة لهذا التاريخ." else "لا توجد نتائج مطابقة لمعايير البحث أو الفلترة.",
                fontSize = 13.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun StudentDayDetailDialog(
    entry: DailyStudentLogEntry,
    date: String,
    formattedDate: String,
    isQuranSection: Boolean,
    announcements: List<Announcement>,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, OutlineBorder),
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.85f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // Dialog Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "👤 ${entry.student.name}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "📅 $formattedDate",
                                fontSize = 12.sp,
                                color = PrimaryTeal
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "إغلاق",
                                tint = TextSecondary
                            )
                        }
                    }

                    Divider(color = OutlineBorder, thickness = 1.dp, modifier = Modifier.padding(vertical = 8.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // 1. Attendance Section
                        item {
                            DetailSectionCard(
                                title = "📅 الحضور والغياب",
                                titleColor = Color(0xFF10B981)
                            ) {
                                if (entry.attendance == null) {
                                    Text("لم يتم تسجيل الحضور لهذا اليوم", color = TextSecondary, fontSize = 13.sp)
                                } else {
                                    val att = entry.attendance
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AttendanceStatusBadge(status = att.status)
                                        if (att.checkInTime.isNotBlank()) {
                                            Text(
                                                text = "وقت التسجيل: ${att.checkInTime}",
                                                fontSize = 12.sp,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                    if (att.note.isNotBlank() || att.notes.isNotBlank()) {
                                        val noteText = att.note.ifBlank { att.notes }
                                        Text(
                                            text = "ملاحظات الحضور: $noteText",
                                            fontSize = 12.sp,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }

                        // 2. Quran Memorization (الحفظ)
                        if (isQuranSection) {
                            item {
                                DetailSectionCard(
                                    title = "📖 الحفظ الجديد",
                                    titleColor = Color(0xFF10B981)
                                ) {
                                    if (entry.memorizationRecords.isEmpty()) {
                                        Text("لا توجد سجلات حفظ لهذا اليوم", color = TextSecondary, fontSize = 13.sp)
                                    } else {
                                        entry.memorizationRecords.forEach { mem ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = SurfaceWhite,
                                                border = BorderStroke(0.5.dp, OutlineBorder),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = "سورة ${mem.effectiveSurahName}",
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = TextPrimary
                                                        )
                                                        Text(
                                                            text = "${mem.score}% (${mem.performanceLevel.displayName})",
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFF10B981)
                                                        )
                                                    }
                                                    Text(
                                                        text = "من الآية ${mem.fromAyah} إلى الآية ${mem.toAyah} (${mem.ayahsCount} آيات)",
                                                        fontSize = 12.sp,
                                                        color = TextSecondary
                                                    )
                                                    if (mem.totalErrors > 0) {
                                                        Text(
                                                            text = "عدد الأخطاء: ${mem.totalErrors} (تجويد: ${mem.tajweedErrors}، حفظ: ${mem.memorizationErrors})",
                                                            fontSize = 11.sp,
                                                            color = Color(0xFFF59E0B)
                                                        )
                                                    }
                                                    if (mem.effectiveNotes.isNotBlank()) {
                                                        Text(
                                                            text = "ملاحظات المعلم: ${mem.effectiveNotes}",
                                                            fontSize = 11.sp,
                                                            color = TextSecondary
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 3. Quran Revision (المراجعة)
                            item {
                                DetailSectionCard(
                                    title = "🔄 المراجعة والتثبيت",
                                    titleColor = PrimaryTeal
                                ) {
                                    if (entry.revisionRecords.isEmpty()) {
                                        Text("لا توجد سجلات مراجعة لهذا اليوم", color = TextSecondary, fontSize = 13.sp)
                                    } else {
                                        entry.revisionRecords.forEach { rev ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = SurfaceWhite,
                                                border = BorderStroke(0.5.dp, OutlineBorder),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = "سورة ${rev.effectiveSurahName}",
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = TextPrimary
                                                        )
                                                        Text(
                                                            text = "${rev.score}%",
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = PrimaryTeal
                                                        )
                                                    }
                                                    Text(
                                                        text = "من الآية ${rev.fromAyah} إلى الآية ${rev.toAyah} | النوع: ${rev.type.displayName}",
                                                        fontSize = 12.sp,
                                                        color = TextSecondary
                                                    )
                                                    if (rev.effectiveNotes.isNotBlank()) {
                                                        Text(
                                                            text = "ملاحظات: ${rev.effectiveNotes}",
                                                            fontSize = 11.sp,
                                                            color = TextSecondary
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 4. Exams (الاختبارات)
                        item {
                            DetailSectionCard(
                                title = "📝 الاختبارات",
                                titleColor = Color(0xFFA855F7)
                            ) {
                                if (entry.examSubmissions.isEmpty()) {
                                    Text("لا توجد اختبارات مسجلة لهذا اليوم", color = TextSecondary, fontSize = 13.sp)
                                } else {
                                    entry.examSubmissions.forEach { (exam, sub) ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = SurfaceWhite,
                                            border = BorderStroke(0.5.dp, OutlineBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = exam?.title ?: sub.examTitle.ifBlank { "اختبار" },
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = TextPrimary
                                                    )
                                                    Text(
                                                        text = "الدرجة: ${sub.score} / ${exam?.effectiveMaxScore ?: sub.maxScore}",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFFA855F7)
                                                    )
                                                }
                                                if (sub.percentage > 0.0) {
                                                    Text(
                                                        text = "النسبة: ${String.format(Locale.US, "%.1f", sub.percentage)}%",
                                                        fontSize = 12.sp,
                                                        color = TextSecondary
                                                    )
                                                }
                                                if (sub.teacherFeedback.isNotBlank()) {
                                                    Text(
                                                        text = "ملاحظة المعلم: ${sub.teacherFeedback}",
                                                        fontSize = 11.sp,
                                                        color = TextSecondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 5. Assignments (الواجبات)
                        item {
                            DetailSectionCard(
                                title = "📚 الواجبات",
                                titleColor = Color(0xFF38BDF8)
                            ) {
                                if (entry.assignmentSubmissions.isEmpty()) {
                                    Text("لا توجد واجبات لهذا اليوم", color = TextSecondary, fontSize = 13.sp)
                                } else {
                                    entry.assignmentSubmissions.forEach { (assignment, sub) ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = SurfaceWhite,
                                            border = BorderStroke(0.5.dp, OutlineBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = assignment.title,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = TextPrimary
                                                    )
                                                    val (statusTxt, statusCol) = when (sub?.status) {
                                                        SubmissionStatus.SUBMITTED -> "تم التسليم" to Color(0xFF10B981)
                                                        SubmissionStatus.GRADED -> "تم التقييم (${sub.score} د)" to Color(0xFF10B981)
                                                        SubmissionStatus.LATE -> "متأخر" to Color(0xFFF59E0B)
                                                        else -> "لم يتم التسليم" to Color(0xFFEF4444)
                                                    }
                                                    Text(
                                                        text = statusTxt,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = statusCol
                                                    )
                                                }
                                                if (sub != null && sub.effectiveAnswer.isNotBlank()) {
                                                    Text(
                                                        text = "إجابة الطالب: ${sub.effectiveAnswer}",
                                                        fontSize = 11.sp,
                                                        color = TextSecondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 6. Announcements (الإعلانات)
                        if (announcements.isNotEmpty()) {
                            item {
                                DetailSectionCard(
                                    title = "📢 الإعلانات المرتبطة باليوم",
                                    titleColor = Color(0xFFEC4899)
                                ) {
                                    announcements.forEach { ann ->
                                        Text(
                                            text = "• ${ann.title}: ${ann.effectiveBody}",
                                            fontSize = 12.sp,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("إغلاق", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailSectionCard(
    title: String,
    titleColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceWhite.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, OutlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor
            )
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyLogDatePickerDialog(
    currentDateStr: String,
    onDateSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val initialMillis = remember(currentDateStr) {
        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            sdf.parse(currentDateStr)?.time ?: System.currentTimeMillis()
        } catch (e: Exception) {
            System.currentTimeMillis()
        }
    }

    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                        val formatted = sdf.format(Date(millis))
                        onDateSelected(formatted)
                    } ?: onDismiss()
                }
            ) {
                Text("تأكيد", color = PrimaryTeal, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = TextSecondary)
            }
        },
        colors = DatePickerDefaults.colors(
            containerColor = SurfaceWhite
        )
    ) {
        DatePicker(
            state = datePickerState,
            colors = DatePickerDefaults.colors(
                containerColor = SurfaceWhite,
                titleContentColor = TextPrimary,
                headlineContentColor = TextPrimary,
                weekdayContentColor = TextSecondary,
                subheadContentColor = PrimaryTeal,
                yearContentColor = TextPrimary,
                currentYearContentColor = PrimaryTeal,
                selectedYearContentColor = Color.White,
                selectedYearContainerColor = PrimaryTeal,
                dayContentColor = TextPrimary,
                selectedDayContentColor = Color.White,
                selectedDayContainerColor = PrimaryTeal,
                todayContentColor = SuccessGreen,
                todayDateBorderColor = SuccessGreen
            )
        )
    }
}
