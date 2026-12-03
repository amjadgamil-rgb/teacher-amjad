package com.example.presentation.dailyfollowup

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.QuranData
import com.example.domain.model.QuranSurah
import com.example.domain.section.EducationalSection
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.CompactSearchIconButton
import com.example.ui.components.UnifiedExpandableSearchBar
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherDailyFollowUpScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAttendance: () -> Unit = {},
    onNavigateToQuran: () -> Unit = {},
    onNavigateToStudentDetail: (String) -> Unit = {},
    viewModel: TeacherDailyFollowUpViewModel = viewModel(factory = AppViewModelProvider)
) {
    val uiState by viewModel.uiState.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val message by viewModel.message.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()

    var isSearchOpen by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var showUnsavedDialog by remember { mutableStateOf(false) }
    var pendingBackAction by remember { mutableStateOf(false) }

    // Intercept back button if there are unsaved changes
    BackHandler(enabled = uiState.hasUnsavedChanges) {
        pendingBackAction = true
        showUnsavedDialog = true
    }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    // Date Picker Dialog trigger
    val showDatePicker = {
        val cal = Calendar.getInstance()
        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val parsed = sdf.parse(uiState.date)
            if (parsed != null) cal.time = parsed
        } catch (e: Exception) {}
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val newDate = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                viewModel.setDate(newDate)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = BackgroundLight,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "المتابعة اليومية الذكية",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                if (uiState.hasUnsavedChanges) {
                                    Surface(
                                        shape = RoundedCornerShape(50.dp),
                                        color = SecondaryContainerAmber
                                    ) {
                                        Text(
                                            text = "معلق",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SecondaryAmber,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${uiState.formattedArabicDate} • ${uiState.section.title}",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                if (uiState.hasUnsavedChanges) {
                                    pendingBackAction = true
                                    showUnsavedDialog = true
                                } else {
                                    onNavigateBack()
                                }
                            },
                            modifier = Modifier.testTag("daily_follow_up_back_button")
                        ) {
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
                            hasActiveQuery = searchQuery.isNotEmpty()
                        )

                        Button(
                            onClick = { viewModel.saveAllFollowUp() },
                            enabled = !isSaving,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryTeal,
                                contentColor = Color.White,
                                disabledContainerColor = OutlineBorder
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.padding(end = 8.dp).testTag("save_all_follow_up_button")
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("جاري الحفظ...", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Default.Save, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("حفظ المتابعة", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = SurfaceWhite
                    )
                )
            },
            bottomBar = {
                DailyFollowUpBottomBar(
                    stats = uiState.stats,
                    hasUnsavedChanges = uiState.hasUnsavedChanges,
                    isSaving = isSaving,
                    onSaveAllClick = { viewModel.saveAllFollowUp() },
                    onMarkAllPresent = { viewModel.markAllPresent() }
                )
            }
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .testTag("teacher_daily_follow_up_screen"),
                contentPadding = PaddingValues(top = 8.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. SECTION SELECTION SEGMENTED TAB BAR
                item {
                    SectionSelectorHeader(
                        currentSection = uiState.section,
                        quranCount = uiState.quranStudentsCount,
                        schoolCount = uiState.schoolStudentsCount,
                        onSectionSelect = { section ->
                            if (uiState.hasUnsavedChanges) {
                                showUnsavedDialog = true
                            } else {
                                viewModel.selectSection(section)
                            }
                        }
                    )
                }

                // 2. DATE NAVIGATION BAR
                item {
                    DailyFollowUpDateBar(
                        formattedDate = uiState.formattedArabicDate,
                        rawDate = uiState.date,
                        onPrevDay = { viewModel.goToPreviousDay() },
                        onNextDay = { viewModel.goToNextDay() },
                        onToday = { viewModel.goToToday() },
                        onPickDate = { showDatePicker() }
                    )
                }

                // 3. PROGRESS & STATS SUMMARY CARD
                item {
                    DailyProgressCard(
                        stats = uiState.stats,
                        section = uiState.section
                    )
                }

                // 4. SEARCH & FILTER CHIPS
                item {
                    SearchAndFilterBar(
                        visible = isSearchOpen,
                        searchQuery = searchQuery,
                        onSearchChange = { viewModel.setSearchQuery(it) },
                        onCloseSearch = {
                            isSearchOpen = false
                            viewModel.setSearchQuery("")
                        },
                        selectedFilter = selectedFilter,
                        onFilterSelect = { viewModel.setFilter(it) },
                        stats = uiState.stats
                    )
                }

                // 5. STUDENTS LIST CARDS
                if (uiState.filteredStudentsList.isEmpty()) {
                    item {
                        EmptyStateFollowUpCard(
                            query = viewModel.searchQuery.collectAsState().value,
                            section = uiState.section
                        )
                    }
                } else {
                    items(
                        items = uiState.filteredStudentsList,
                        key = { it.student.id }
                    ) { itemState ->
                        StudentDailyCard(
                            itemState = itemState,
                            section = uiState.section,
                            onAttendanceChange = { status ->
                                viewModel.updateAttendanceStatus(itemState.student.id, status)
                            },
                            onToggleMemorization = { enabled ->
                                viewModel.toggleMemorization(itemState.student.id, enabled)
                            },
                            onUpdateMemorization = { surah, fromAyah, toAyah, score ->
                                viewModel.updateMemorization(itemState.student.id, surah, fromAyah, toAyah, score)
                            },
                            onToggleRevision = { enabled ->
                                viewModel.toggleRevision(itemState.student.id, enabled)
                            },
                            onUpdateRevision = { surah, fromAyah, toAyah, score ->
                                viewModel.updateRevision(itemState.student.id, surah, fromAyah, toAyah, score)
                            },
                            onUpdateSchoolParticipation = { score, level ->
                                viewModel.updateSchoolParticipation(itemState.student.id, score, level)
                            },
                            onQuickNoteChange = { note ->
                                viewModel.updateQuickNote(itemState.student.id, note)
                            },
                            onSaveStudent = {
                                viewModel.saveSingleStudent(itemState.student.id)
                            },
                            onStudentClick = {
                                onNavigateToStudentDetail(itemState.student.id)
                            }
                        )
                    }
                }
            }
        }
    }

    // UNSAVED CHANGES CONFIRMATION DIALOG
    if (showUnsavedDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B)
                    )
                    Text("تنبيه: تعديلات غير محفوظة", fontWeight = FontWeight.Bold, color = TextPrimary)
                }
            },
            text = {
                Text(
                    "لديك بيانات متابعة يومية تم تعديلها ولم يتم حفظها بعد. هل تريد حفظها الآن؟",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveAllFollowUp()
                        showUnsavedDialog = false
                        if (pendingBackAction) onNavigateBack()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = Color.White)
                ) {
                    Text("حفظ وخروج", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            viewModel.discardUnsavedChanges()
                            showUnsavedDialog = false
                            if (pendingBackAction) onNavigateBack()
                        }
                    ) {
                        Text("تجاهل التعديلات", color = ErrorRed)
                    }
                    TextButton(onClick = { showUnsavedDialog = false }) {
                        Text("البقاء هنا", color = TextSecondary)
                    }
                }
            },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(24.dp)
        )
    }
}

// =========================================================================
// TOP BAR
// =========================================================================
// SECTION SELECTOR HEADER (SLEEK SEGMENTED TAB BAR ~42dp)
// =========================================================================
@Composable
private fun SectionSelectorHeader(
    currentSection: EducationalSection,
    quranCount: Int,
    schoolCount: Int,
    onSectionSelect: (EducationalSection) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceSubtle,
        border = BorderStroke(1.dp, OutlineBorder.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Segment 1: Quran Circle (Gold Accent #D4AF37)
            val isQuran = currentSection == EducationalSection.QURAN
            val quranBg = if (isQuran) SecondaryAmber.copy(alpha = 0.18f) else Color.Transparent
            val quranBorder = if (isQuran) BorderStroke(1.dp, SecondaryAmber) else null
            val quranText = if (isQuran) SecondaryAmber else TextSecondary

            Surface(
                shape = RoundedCornerShape(9.dp),
                color = quranBg,
                border = quranBorder,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable { onSectionSelect(EducationalSection.QURAN) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = quranText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "حلقة القرآن ($quranCount طلاب)",
                        fontSize = 12.sp,
                        fontWeight = if (isQuran) FontWeight.Bold else FontWeight.Medium,
                        color = quranText,
                        maxLines = 1
                    )
                }
            }

            // Segment 2: Government School (Cyan Accent #00E5FF)
            val isSchool = currentSection == EducationalSection.SCHOOL
            val schoolBg = if (isSchool) PrimaryTeal.copy(alpha = 0.18f) else Color.Transparent
            val schoolBorder = if (isSchool) BorderStroke(1.dp, PrimaryTeal) else null
            val schoolText = if (isSchool) PrimaryTeal else TextSecondary

            Surface(
                shape = RoundedCornerShape(9.dp),
                color = schoolBg,
                border = schoolBorder,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable { onSectionSelect(EducationalSection.SCHOOL) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = null,
                        tint = schoolText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "المدرسة ($schoolCount طلاب)",
                        fontSize = 12.sp,
                        fontWeight = if (isSchool) FontWeight.Bold else FontWeight.Medium,
                        color = schoolText,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// =========================================================================
// DATE NAVIGATION BAR
// =========================================================================
@Composable
private fun DailyFollowUpDateBar(
    formattedDate: String,
    rawDate: String,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onToday: () -> Unit,
    onPickDate: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onNextDay,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(SurfaceSubtle)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "اليوم التالي",
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceSubtle.copy(alpha = 0.6f))
                    .clickable { onPickDate() }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("daily_follow_up_date_picker_btn"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.CalendarToday,
                    contentDescription = "اختيار تاريخ",
                    tint = PrimaryTeal,
                    modifier = Modifier.size(18.dp)
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formattedDate,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 13.sp
                    )
                    Text(
                        text = rawDate,
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(
                    onClick = onToday,
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceSubtle),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("اليوم", fontSize = 11.sp, color = PrimaryTeal, fontWeight = FontWeight.Bold)
                }

                IconButton(
                    onClick = onPrevDay,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(SurfaceSubtle)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "اليوم السابق",
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

// =========================================================================
// PROGRESS & STATS SUMMARY CARD
// =========================================================================
@Composable
private fun DailyProgressCard(
    stats: DailyFollowUpStats,
    section: EducationalSection
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, PrimaryTeal.copy(alpha = 0.3f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = PrimaryTeal.copy(alpha = 0.15f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.BarChart, contentDescription = null, tint = PrimaryTeal, modifier = Modifier.size(16.dp))
                        }
                    }
                    Column {
                        Text(
                            text = "مؤشر إنجاز المتابعة اليومية",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "تم رصد ${stats.recordedStudents} من أصل ${stats.totalStudents} طلاب",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }

                Text(
                    text = "${stats.completionPercentage}%",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryTeal
                )
            }

            // Animated progress bar
            LinearProgressIndicator(
                progress = { stats.completionPercentage / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = PrimaryTeal,
                trackColor = SurfaceSubtle
            )

            // Mini statistics row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiniStatPill(title = "حاضر", count = stats.presentCount, color = Color(0xFF10B981), modifier = Modifier.weight(1f))
                MiniStatPill(title = "غائب", count = stats.absentCount, color = Color(0xFFEF4444), modifier = Modifier.weight(1f))
                MiniStatPill(title = "متأخر", count = stats.lateCount, color = Color(0xFFF59E0B), modifier = Modifier.weight(1f))
                MiniStatPill(title = "مستأذن", count = stats.excusedCount, color = Color(0xFF818CF8), modifier = Modifier.weight(1f))
                if (section == EducationalSection.QURAN) {
                    MiniStatPill(title = "تسميع", count = stats.memorizationCount, color = Color(0xFF34D399), modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MiniStatPill(
    title: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 4.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "$count", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
            Text(text = title, fontSize = 9.sp, color = TextSecondary)
        }
    }
}

// =========================================================================
// SEARCH & FILTER BAR
// =========================================================================
@Composable
private fun SearchAndFilterBar(
    visible: Boolean,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onCloseSearch: () -> Unit,
    selectedFilter: DailyFollowUpFilter,
    onFilterSelect: (DailyFollowUpFilter) -> Unit,
    stats: DailyFollowUpStats
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Expandable Search Bar (Zero space when closed)
        UnifiedExpandableSearchBar(
            visible = visible,
            query = searchQuery,
            onQueryChange = onSearchChange,
            onClose = onCloseSearch,
            placeholder = "بحث عن طالب بالاسم أو الرقم..."
        )

        // Filter chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(DailyFollowUpFilter.values()) { filter ->
                val isSelected = selectedFilter == filter
                val countText = when (filter) {
                    DailyFollowUpFilter.ALL -> "(${stats.totalStudents})"
                    DailyFollowUpFilter.COMPLETED -> "(${stats.recordedStudents})"
                    DailyFollowUpFilter.PENDING -> "(${stats.totalStudents - stats.recordedStudents})"
                    DailyFollowUpFilter.ABSENT -> "(${stats.absentCount})"
                }
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = if (isSelected) PrimaryTeal else SurfaceWhite,
                    border = BorderStroke(1.dp, if (isSelected) PrimaryTeal else OutlineBorder),
                    modifier = Modifier.clickable { onFilterSelect(filter) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${filter.title} $countText",
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else TextPrimary
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// STUDENT DAILY FOLLOW-UP ROW (OPEN FLAT HIGH-DENSITY WORKSPACE)
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudentDailyCard(
    itemState: StudentFollowUpItemState,
    section: EducationalSection,
    onAttendanceChange: (AttendanceStatus) -> Unit,
    onToggleMemorization: (Boolean) -> Unit,
    onUpdateMemorization: (String, Int, Int, Int) -> Unit,
    onToggleRevision: (Boolean) -> Unit,
    onUpdateRevision: (String, Int, Int, Int) -> Unit,
    onUpdateSchoolParticipation: (Int, String) -> Unit,
    onQuickNoteChange: (String) -> Unit,
    onSaveStudent: () -> Unit,
    onStudentClick: () -> Unit
) {
    val context = LocalContext.current
    var expandedSurahDialogType by remember { mutableStateOf<String?>(null) } // "MEM" or "REV"
    var showRecitationSheet by remember { mutableStateOf(false) }

    // Section edge indicator color
    val edgeColor = when {
        itemState.attendanceStatus == AttendanceStatus.ABSENT -> Color(0xFFEF4444)
        itemState.isDirty -> Color(0xFFF59E0B)
        itemState.isRecorded -> Color(0xFF10B981)
        section == EducationalSection.QURAN -> SecondaryAmber
        else -> PrimaryTeal
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(
            1.dp,
            when {
                itemState.isDirty -> SecondaryAmber.copy(alpha = 0.6f)
                itemState.isRecorded -> SuccessGreen.copy(alpha = 0.45f)
                else -> OutlineBorder
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("student_card_${itemState.student.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
        ) {
            // Right edge vertical color accent indicator (3dp)
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .fillMaxHeight()
                    .background(edgeColor)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header row: Avatar, Name, Metadata, WhatsApp & Save status
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onStudentClick() }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (section == EducationalSection.QURAN) SecondaryAmber.copy(alpha = 0.15f)
                                    else PrimaryTeal.copy(alpha = 0.15f)
                                )
                                .border(
                                    1.dp,
                                    if (section == EducationalSection.QURAN) SecondaryAmber.copy(alpha = 0.4f)
                                    else PrimaryTeal.copy(alpha = 0.4f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = itemState.student.name.take(1),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (section == EducationalSection.QURAN) SecondaryAmber else PrimaryTeal
                            )
                        }

                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = itemState.student.name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                if (itemState.student.studentNumber.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = SurfaceSubtle
                                    ) {
                                        Text(
                                            text = itemState.student.studentNumber,
                                            fontSize = 9.5.sp,
                                            color = TextSecondary,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = if (section == EducationalSection.QURAN) "حلقة ربيعة بن كعب الأسلمي"
                                else itemState.student.classRoom.ifBlank { "المدرسة الحكومية" },
                                fontSize = 10.5.sp,
                                color = TextSecondary
                            )
                        }
                    }

                    // Action buttons: WhatsApp icon + Status badge / Save icon
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // WhatsApp Quick Contact
                        val phoneToCall = itemState.student.phone
                        if (phoneToCall.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    val cleaned = phoneToCall.replace(Regex("[^0-9+]"), "")
                                    val finalPhone = if (cleaned.startsWith("05")) "966" + cleaned.drop(1) else cleaned
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW).apply {
                                            data = Uri.parse("https://wa.me/$finalPhone")
                                        }
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "تعذر فتح واتساب: $finalPhone", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF25D366).copy(alpha = 0.12f))
                            ) {
                                Icon(
                                    Icons.Default.Chat,
                                    contentDescription = "مراسلة واتساب",
                                    tint = Color(0xFF25D366),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Status Badge
                        if (itemState.isDirty) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = Color(0xFFF59E0B).copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "تعديل",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF59E0B),
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        } else if (itemState.isRecorded) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = Color(0xFF10B981).copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "مرصود ✅",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF10B981),
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }

                        // Quick save check
                        IconButton(
                            onClick = onSaveStudent,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(if (itemState.isDirty) PrimaryTeal.copy(alpha = 0.2f) else SurfaceSubtle)
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = "حفظ الطالب",
                                tint = if (itemState.isDirty) PrimaryTeal else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = OutlineBorder)

                // Attendance Pill Selection Row (High density, 32dp height)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AttendancePill(
                        title = "حاضر",
                        selected = itemState.attendanceStatus == AttendanceStatus.PRESENT,
                        color = Color(0xFF10B981),
                        modifier = Modifier.weight(1f),
                        onClick = { onAttendanceChange(AttendanceStatus.PRESENT) }
                    )
                    AttendancePill(
                        title = "غائب",
                        selected = itemState.attendanceStatus == AttendanceStatus.ABSENT,
                        color = Color(0xFFEF4444),
                        modifier = Modifier.weight(1f),
                        onClick = { onAttendanceChange(AttendanceStatus.ABSENT) }
                    )
                    AttendancePill(
                        title = "متأخر",
                        selected = itemState.attendanceStatus == AttendanceStatus.LATE,
                        color = Color(0xFFF59E0B),
                        modifier = Modifier.weight(1f),
                        onClick = { onAttendanceChange(AttendanceStatus.LATE) }
                    )
                    AttendancePill(
                        title = "مستأذن",
                        selected = itemState.attendanceStatus == AttendanceStatus.EXCUSED,
                        color = Color(0xFF818CF8),
                        modifier = Modifier.weight(1f),
                        onClick = { onAttendanceChange(AttendanceStatus.EXCUSED) }
                    )
                }

                // Recitation / Evaluation Section
                if (section == EducationalSection.QURAN) {
                    val isAbsent = itemState.attendanceStatus == AttendanceStatus.ABSENT
                    if (!isAbsent) {
                        // Compact Summary Row with button to expand recitation details
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                // Memorization Pill
                                if (itemState.hasMemorization) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFF34D399).copy(alpha = 0.15f),
                                        border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.3f))
                                    ) {
                                        Text(
                                            text = "حفظ: ${itemState.memorizationSurah} (${itemState.memorizationFromAyah}-${itemState.memorizationToAyah}) ${itemState.memorizationScore}%",
                                            fontSize = 10.sp,
                                            color = Color(0xFF34D399),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                // Revision Pill
                                if (itemState.hasRevision) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFF818CF8).copy(alpha = 0.15f),
                                        border = BorderStroke(1.dp, Color(0xFF818CF8).copy(alpha = 0.3f))
                                    ) {
                                        Text(
                                            text = "مراجعة: ${itemState.revisionSurah} (${itemState.revisionFromAyah}-${itemState.revisionToAyah}) ${itemState.revisionScore}%",
                                            fontSize = 10.sp,
                                            color = Color(0xFF818CF8),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                if (!itemState.hasMemorization && !itemState.hasRevision) {
                                    Text(
                                        text = "لم يتم رصد تسميع اليوم",
                                        fontSize = 10.5.sp,
                                        color = TextSecondary
                                    )
                                }
                            }

                            // Button to toggle/edit recitation details
                            OutlinedButton(
                                onClick = { showRecitationSheet = !showRecitationSheet },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (showRecitationSheet) SecondaryAmber else OutlineBorder
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = if (showRecitationSheet) SecondaryAmber else TextSecondary
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Icon(
                                    imageVector = if (showRecitationSheet) Icons.Default.ExpandLess else Icons.Default.MenuBook,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (showRecitationSheet) "إغلاق التسميع" else "تسميع القرآن",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Expanded Recitation Sub-Cards when open
                        AnimatedVisibility(visible = showRecitationSheet) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // 1. New Memorization (حفظ جديد)
                                RecitationSubCard(
                                    title = "الحفظ الجديد",
                                    icon = Icons.Default.MenuBook,
                                    accentColor = Color(0xFF34D399),
                                    isEnabled = itemState.hasMemorization,
                                    surahName = itemState.memorizationSurah,
                                    fromAyah = itemState.memorizationFromAyah,
                                    toAyah = itemState.memorizationToAyah,
                                    score = itemState.memorizationScore,
                                    onToggle = onToggleMemorization,
                                    onOpenSurahPicker = { expandedSurahDialogType = "MEM" },
                                    onFromAyahChange = { from ->
                                        onUpdateMemorization(itemState.memorizationSurah, from, itemState.memorizationToAyah, itemState.memorizationScore)
                                    },
                                    onToAyahChange = { to ->
                                        onUpdateMemorization(itemState.memorizationSurah, itemState.memorizationFromAyah, to, itemState.memorizationScore)
                                    },
                                    onScoreChange = { score ->
                                        onUpdateMemorization(itemState.memorizationSurah, itemState.memorizationFromAyah, itemState.memorizationToAyah, score)
                                    }
                                )

                                // 2. Revision (مراجعة)
                                RecitationSubCard(
                                    title = "المراجعة والتثبيت",
                                    icon = Icons.Default.Sync,
                                    accentColor = Color(0xFF818CF8),
                                    isEnabled = itemState.hasRevision,
                                    surahName = itemState.revisionSurah,
                                    fromAyah = itemState.revisionFromAyah,
                                    toAyah = itemState.revisionToAyah,
                                    score = itemState.revisionScore,
                                    onToggle = onToggleRevision,
                                    onOpenSurahPicker = { expandedSurahDialogType = "REV" },
                                    onFromAyahChange = { from ->
                                        onUpdateRevision(itemState.revisionSurah, from, itemState.revisionToAyah, itemState.revisionScore)
                                    },
                                    onToAyahChange = { to ->
                                        onUpdateRevision(itemState.revisionSurah, itemState.revisionFromAyah, to, itemState.revisionScore)
                                    },
                                    onScoreChange = { score ->
                                        onUpdateRevision(itemState.revisionSurah, itemState.revisionFromAyah, itemState.revisionToAyah, score)
                                    }
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFEF4444).copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.2f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "الطالب مسجل كـ (غائب) اليوم - تم تعطيل خانات الحفظ والمراجعة.",
                                fontSize = 10.5.sp,
                                color = Color(0xFFEF4444),
                                modifier = Modifier.padding(6.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    // ================= SECTION SPECIFIC: GOVERNMENT SCHOOL =================
                    SchoolParticipationBox(
                        score = itemState.participationScore,
                        level = itemState.participationLevel,
                        onScoreChange = onUpdateSchoolParticipation
                    )
                }

                // Quick Note TextField (Compact height)
                OutlinedTextField(
                    value = itemState.quickNote,
                    onValueChange = onQuickNoteChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            if (section == EducationalSection.QURAN) "ملاحظة للمعلم (أحكام تجويد، إتقان، تشجيع)..."
                            else "ملاحظة للمعلم (مشاركة، واجب، سلوك)...",
                            fontSize = 10.5.sp,
                            color = TextSecondary
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryTeal,
                        unfocusedBorderColor = OutlineBorder,
                        focusedContainerColor = SurfaceSubtle,
                        unfocusedContainerColor = SurfaceSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }
        }
    }

    // SURAH PICKER DIALOG
    if (expandedSurahDialogType != null) {
        SurahPickerDialog(
            onDismiss = { expandedSurahDialogType = null },
            onSurahSelected = { selectedSurah ->
                if (expandedSurahDialogType == "MEM") {
                    onUpdateMemorization(
                        selectedSurah.name,
                        1,
                        selectedSurah.totalAyahs.coerceAtMost(7),
                        itemState.memorizationScore
                    )
                } else if (expandedSurahDialogType == "REV") {
                    onUpdateRevision(
                        selectedSurah.name,
                        1,
                        selectedSurah.totalAyahs.coerceAtMost(7),
                        itemState.revisionScore
                    )
                }
                expandedSurahDialogType = null
            }
        )
    }
}

// =========================================================================
// ATTENDANCE PILL COMPONENT
// =========================================================================
@Composable
private fun AttendancePill(
    title: String,
    selected: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50.dp),
        color = if (selected) color else color.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, if (selected) color else color.copy(alpha = 0.35f)),
        modifier = modifier
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier.padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else color
            )
        }
    }
}

// =========================================================================
// RECITATION SUB-CARD (MEMORIZATION / REVISION)
// =========================================================================
@Composable
private fun RecitationSubCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    isEnabled: Boolean,
    surahName: String,
    fromAyah: Int,
    toAyah: Int,
    score: Int,
    onToggle: (Boolean) -> Unit,
    onOpenSurahPicker: () -> Unit,
    onFromAyahChange: (Int) -> Unit,
    onToAyahChange: (Int) -> Unit,
    onScoreChange: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceSubtle,
        border = BorderStroke(1.dp, if (isEnabled) accentColor.copy(alpha = 0.5f) else OutlineBorder.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Checkbox(
                        checked = isEnabled,
                        onCheckedChange = onToggle,
                        colors = CheckboxDefaults.colors(
                            checkedColor = accentColor,
                            checkmarkColor = Color.White
                        ),
                        modifier = Modifier.size(24.dp)
                    )
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isEnabled) accentColor else TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isEnabled) accentColor else TextSecondary
                    )
                }

                if (isEnabled) {
                    // Score pill
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accentColor.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "الدرجة: $score%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (isEnabled) {
                // Surah & Ayah Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Surah Picker Button
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, OutlineBorder),
                        modifier = Modifier
                            .weight(1.4f)
                            .clickable { onOpenSurahPicker() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "سورة $surahName",
                                fontSize = 11.sp,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // From Ayah
                    CompactNumberBox(
                        label = "من",
                        value = fromAyah,
                        modifier = Modifier.weight(0.8f),
                        onValueChange = onFromAyahChange
                    )

                    // To Ayah
                    CompactNumberBox(
                        label = "إلى",
                        value = toAyah,
                        modifier = Modifier.weight(0.8f),
                        onValueChange = onToAyahChange
                    )
                }

                // Quick score buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(100, 95, 90, 85, 80).forEach { sc ->
                        val isScSelected = score == sc
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isScSelected) accentColor else SurfaceWhite,
                            border = BorderStroke(1.dp, if (isScSelected) accentColor else OutlineBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onScoreChange(sc) }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$sc",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isScSelected) Color.White else TextPrimary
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
private fun CompactNumberBox(
    label: String,
    value: Int,
    modifier: Modifier = Modifier,
    onValueChange: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, fontSize = 10.sp, color = TextSecondary)
            Text(
                text = "$value",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Row {
                Icon(
                    Icons.Default.Add,
                    contentDescription = null,
                    tint = PrimaryTeal,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onValueChange(value + 1) }
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    Icons.Default.Remove,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onValueChange((value - 1).coerceAtLeast(1)) }
                )
            }
        }
    }
}

// =========================================================================
// SCHOOL PARTICIPATION BOX
// =========================================================================
@Composable
private fun SchoolParticipationBox(
    score: Int,
    level: String,
    onScoreChange: (Int, String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceSubtle,
        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                Text(
                    text = "المشاركة الصفية والتقييم:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF38BDF8)
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = level,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            // Quick evaluation buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val levels = listOf(
                    Triple(5, "ممتاز", SuccessGreen),
                    Triple(4, "جيد جداً", InfoBlue),
                    Triple(3, "جيد", SecondaryAmber),
                    Triple(2, "مقبول", AccentPurple)
                )

                levels.forEach { (sc, lvl, clr) ->
                    val isSelected = score == sc
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = if (isSelected) clr else SurfaceWhite,
                        border = BorderStroke(1.dp, if (isSelected) clr else OutlineBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onScoreChange(sc, lvl) }
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lvl,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// SURAH PICKER DIALOG
// =========================================================================
@Composable
private fun SurahPickerDialog(
    onDismiss: () -> Unit,
    onSurahSelected: (QuranSurah) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val allSurahs = remember { QuranData.surahs }
    val filtered = remember(searchQuery) {
        if (searchQuery.isBlank()) allSurahs
        else allSurahs.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) || it.number.toString() == searchQuery.trim() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "اختر السورة الكريمة",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    fontSize = 16.sp
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("بحث باسم السورة...", fontSize = 12.sp, color = TextSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryTeal,
                        unfocusedBorderColor = OutlineBorder,
                        focusedContainerColor = SurfaceSubtle,
                        unfocusedContainerColor = SurfaceSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filtered, key = { it.number }) { surah ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceSubtle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSurahSelected(surah) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = PrimaryContainerTeal,
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(text = "${surah.number}", fontSize = 10.sp, color = PrimaryTeal, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Text(
                                    text = "سورة ${surah.name}",
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    fontSize = 13.sp
                                )
                            }
                            Text(
                                text = "${surah.totalAyahs} آية",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = TextSecondary)
            }
        },
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(24.dp)
    )
}

// =========================================================================
// EMPTY STATE CARD
// =========================================================================
@Composable
private fun EmptyStateFollowUpCard(
    query: String,
    section: EducationalSection
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.SearchOff, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(32.dp))
            Text(
                text = if (query.isNotBlank()) "لم يتم العثور على طالب يطابق \"$query\""
                else "لا يوجد طلاب متاحين في ${section.shortName}",
                fontSize = 14.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

// =========================================================================
// BOTTOM BAR
// =========================================================================
@Composable
private fun DailyFollowUpBottomBar(
    stats: DailyFollowUpStats,
    hasUnsavedChanges: Boolean,
    isSaving: Boolean,
    onSaveAllClick: () -> Unit,
    onMarkAllPresent: () -> Unit
) {
    Surface(
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Quick Mark All Present button
            OutlinedButton(
                onClick = onMarkAllPresent,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SuccessGreen),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.weight(0.9f)
            ) {
                Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("تحديد الكل حاضر", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            // Big Save Button
            Button(
                onClick = onSaveAllClick,
                enabled = !isSaving,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryTeal,
                    contentColor = Color.White,
                    disabledContainerColor = OutlineBorder
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1.1f)
                    .testTag("bottom_save_all_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("جاري الحفظ...", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Default.Save, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("حفظ المتابعة (${stats.totalStudents})", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
