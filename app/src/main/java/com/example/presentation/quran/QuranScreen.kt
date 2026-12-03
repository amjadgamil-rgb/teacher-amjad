package com.example.presentation.quran

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.ClassRoom
import com.example.domain.model.MemorizationPlanStatus
import com.example.domain.model.PerformanceLevel
import com.example.domain.model.QuranData
import com.example.domain.model.QuranDetailedError
import com.example.domain.model.QuranErrorCategory
import com.example.domain.model.QuranMemorizationPlan
import com.example.domain.model.QuranRecitationRecord
import com.example.domain.model.QuranSurah
import com.example.domain.model.RecitationType
import com.example.domain.model.Student
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.PremiumCard
import com.example.ui.components.CompactSearchIconButton
import com.example.ui.components.UnifiedExpandableSearchBar
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranScreen(
    onNavigateBack: () -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToStudentDetail: (String) -> Unit = {},
    viewModel: QuranRecitationViewModel = viewModel(factory = AppViewModelProvider)
) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedClassId by viewModel.selectedClassId.collectAsStateWithLifecycle()
    val selectedPeriod by viewModel.selectedPeriod.collectAsStateWithLifecycle()
    val selectedFilterType by viewModel.selectedRecitationFilterType.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val classRooms by viewModel.classRooms.collectAsStateWithLifecycle()
    val recitations by viewModel.recitations.collectAsStateWithLifecycle()
    val plans by viewModel.plans.collectAsStateWithLifecycle()
    val dashboardStats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val topStudents by viewModel.topStudents.collectAsStateWithLifecycle()
    val studentsNeedingReview by viewModel.studentsNeedingReview.collectAsStateWithLifecycle()
    val delayedStudents by viewModel.delayedStudents.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val planFormState by viewModel.planFormState.collectAsStateWithLifecycle()
    val userMessage by viewModel.userMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(userMessage) {
        userMessage?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            viewModel.clearUserMessage()
        }
    }

    val filteredStudents = students.filter { student ->
        val matchClass = selectedClassId.isBlank() || student.classId == selectedClassId || student.classRoom == selectedClassId
        val matchQuery = searchQuery.isBlank() || student.name.contains(searchQuery, ignoreCase = true) || student.studentNumber.contains(searchQuery)
        matchClass && matchQuery
    }

    Scaffold(
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(NeonBlue.copy(alpha = 0.3f), NeonPurple.copy(alpha = 0.3f))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.MenuBook, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("نظام القرآن الكريم والتسميع", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("متابعة الحفظ والمراجعة والإتقان للأستاذ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onNavigateToReports,
                        modifier = Modifier.testTag("quran_reports_button")
                    ) {
                        Icon(Icons.Default.Assessment, contentDescription = "تقارير القرآن", tint = NeonCyan)
                    }
                    IconButton(
                        onClick = { viewModel.openPlanDialog() },
                        modifier = Modifier.testTag("add_plan_button")
                    ) {
                        Icon(Icons.Default.EventNote, contentDescription = "إضافة خطة حفظ", tint = NeonPurple)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (selectedTab == 2) {
                FloatingActionButton(
                    onClick = { viewModel.openPlanDialog() },
                    containerColor = NeonPurple,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("fab_add_quran_plan")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "إضافة خطة حفظ")
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Primary Tabs
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = NeonCyan,
                edgePadding = 12.dp,
                divider = {}
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { viewModel.setSelectedTab(0) },
                    text = { Text("لوحة المتابعة", fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal) },
                    icon = { Icon(Icons.Default.Dashboard, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { viewModel.setSelectedTab(1) },
                    text = { Text("الطلاب والتسجيل", fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal) },
                    icon = { Icon(Icons.Default.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { viewModel.setSelectedTab(2) },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("خطط الحفظ (${plans.size})", fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal)
                            if (dashboardStats.delayedPlansCount > 0) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.error)
                                )
                            }
                        }
                    },
                    icon = { Icon(Icons.Default.EventNote, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { viewModel.setSelectedTab(3) },
                    text = { Text("سجل التسميع (${recitations.size})", fontWeight = if (selectedTab == 3) FontWeight.Bold else FontWeight.Normal) },
                    icon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 4,
                    onClick = { viewModel.setSelectedTab(4) },
                    text = { Text("خريطة الإتقان", fontWeight = if (selectedTab == 4) FontWeight.Bold else FontWeight.Normal) },
                    icon = { Icon(Icons.Default.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

            when (selectedTab) {
                0 -> {
                    QuranDashboardTab(
                        stats = dashboardStats,
                        topStudents = topStudents,
                        studentsNeedingReview = studentsNeedingReview,
                        delayedStudents = delayedStudents,
                        classRooms = classRooms,
                        selectedClassId = selectedClassId,
                        selectedPeriod = selectedPeriod,
                        onClassSelected = { viewModel.setSelectedClassId(it) },
                        onPeriodSelected = { viewModel.setSelectedPeriod(it) },
                        onRecordRecitation = { student -> viewModel.openRecitationDialog(student) },
                        onOpenStudent = onNavigateToStudentDetail,
                        onNavigateToPlans = { viewModel.setSelectedTab(2) }
                    )
                }
                1 -> {
                    StudentsRecitationTab(
                        students = filteredStudents,
                        classRooms = classRooms,
                        selectedClassId = selectedClassId,
                        searchQuery = searchQuery,
                        recitations = recitations,
                        plans = plans,
                        onClassSelected = { viewModel.setSelectedClassId(it) },
                        onSearchChanged = { viewModel.setSearchQuery(it) },
                        onRecordNewMemorization = { student ->
                            viewModel.openRecitationDialog(student, RecitationType.NEW_MEMORIZATION)
                        },
                        onRecordRevision = { student ->
                            viewModel.openRecitationDialog(student, RecitationType.REVISION)
                        },
                        onOpenStudent = onNavigateToStudentDetail
                    )
                }
                2 -> {
                    PlansTab(
                        plans = plans,
                        students = students,
                        classRooms = classRooms,
                        onUpdatePlanStatus = { id, status -> viewModel.updatePlanStatus(id, status) },
                        onDeletePlan = { viewModel.deletePlan(it) },
                        onEditPlan = { plan -> viewModel.openPlanDialog(existingPlan = plan) },
                        onStartRecitationForPlan = { plan ->
                            val st = students.find { it.id == plan.studentId }
                            if (st != null) {
                                viewModel.openRecitationDialog(student = st, linkedPlan = plan)
                            }
                        }
                    )
                }
                3 -> {
                    RecitationsHistoryTab(
                        recitations = recitations,
                        selectedType = selectedFilterType,
                        onSelectType = { viewModel.setSelectedRecitationFilterType(it) },
                        onDeleteRecitation = { viewModel.deleteRecitation(it) },
                        onEditRecitation = { rec ->
                            val st = students.find { it.id == rec.studentId } ?: Student(id = rec.studentId, name = rec.studentName)
                            viewModel.openRecitationDialog(student = st, existingRecord = rec)
                        }
                    )
                }
                4 -> {
                    QuranMasteryMapTab(
                        students = students,
                        recitations = recitations,
                        plans = plans,
                        onQuickRecordSurah = { student, surah, recType ->
                            viewModel.openRecitationDialog(student, recType)
                            viewModel.updateFormSurah(surah)
                        }
                    )
                }
            }
        }
    }

    // Recitation Recording Form Dialog
    formState?.let { state ->
        RecitationRecordDialog(
            state = state,
            onDismiss = { viewModel.closeRecitationDialog() },
            onJuzSelected = { viewModel.updateFormJuz(it) },
            onSurahSelected = { viewModel.updateFormSurah(it) },
            onFromAyahChanged = { viewModel.updateFormFromAyah(it) },
            onToAyahChanged = { viewModel.updateFormToAyah(it) },
            onTypeChanged = { viewModel.updateFormType(it) },
            onDateChanged = { viewModel.updateFormDate(it) },
            onScoreChanged = { viewModel.updateFormScore(it) },
            onPerformanceLevelChanged = { viewModel.updateFormPerformanceLevel(it) },
            onErrorCountChanged = { type, delta -> viewModel.updateErrorCount(type, delta) },
            onAddDetailedError = { ayah, errType, desc, note -> viewModel.addDetailedError(ayah, errType, desc, note) },
            onRemoveDetailedError = { viewModel.removeDetailedError(it) },
            onNotesChanged = { viewModel.updateFormNotes(it) },
            onSave = { viewModel.saveRecitation() }
        )
    }

    // Memorization Plan Form Dialog
    planFormState?.let { state ->
        MemorizationPlanDialog(
            state = state,
            students = students,
            onDismiss = { viewModel.closePlanDialog() },
            onStudentSelected = { viewModel.updatePlanStudent(it) },
            onSurahSelected = { viewModel.updatePlanSurah(it) },
            onFromAyahChanged = { viewModel.updatePlanFromAyah(it) },
            onToAyahChanged = { viewModel.updatePlanToAyah(it) },
            onStartDateChanged = { viewModel.updatePlanStartDate(it) },
            onExpectedDateChanged = { viewModel.updatePlanExpectedDate(it) },
            onWeeklyGoalChanged = { viewModel.updatePlanWeeklyGoal(it) },
            onMonthlyGoalChanged = { viewModel.updatePlanMonthlyGoal(it) },
            onTypeChanged = { viewModel.updatePlanType(it) },
            onStatusChanged = { viewModel.updatePlanStatusInForm(it) },
            onNotesChanged = { viewModel.updatePlanNotes(it) },
            onSave = { viewModel.savePlan() }
        )
    }
}

// ==========================================
// TAB 0: TEACHER QURAN DASHBOARD
// ==========================================

@Composable
fun QuranDashboardTab(
    stats: TeacherQuranDashboardStats,
    topStudents: List<QuranTopStudentItem>,
    studentsNeedingReview: List<QuranNeedingReviewStudentItem>,
    delayedStudents: List<QuranDelayedStudentItem>,
    classRooms: List<ClassRoom>,
    selectedClassId: String,
    selectedPeriod: QuranDashboardPeriod,
    onClassSelected: (String) -> Unit,
    onPeriodSelected: (QuranDashboardPeriod) -> Unit,
    onRecordRecitation: (Student) -> Unit,
    onOpenStudent: (String) -> Unit,
    onNavigateToPlans: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Filter Controls (Class + Period)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Class filter row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedClassId.isBlank(),
                            onClick = { onClassSelected("") },
                            label = { Text("جميع الفصول") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonBlue,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                    items(classRooms) { cls ->
                        FilterChip(
                            selected = selectedClassId == cls.id || selectedClassId == cls.name,
                            onClick = { onClassSelected(cls.id) },
                            label = { Text(cls.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonBlue,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                // Period filter row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(QuranDashboardPeriod.values()) { period ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { onPeriodSelected(period) },
                            label = { Text(period.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonPurple,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        // Summary Hero Card
        item {
            QuranDashboardHeroCard(stats = stats)
        }

        // 4 Core Metrics Grid
        item {
            QuranMetricsGrid(stats = stats)
        }

        // Delayed Students in Memorization Plans Alert Section
        if (delayedStudents.isNotEmpty()) {
            item {
                DelayedStudentsSection(
                    delayedList = delayedStudents,
                    onOpenStudent = onOpenStudent,
                    onRecordRecitation = onRecordRecitation,
                    onNavigateToPlans = onNavigateToPlans
                )
            }
        }

        // Students Needing Review Section
        item {
            StudentsNeedingReviewSection(
                list = studentsNeedingReview,
                onRecordRecitation = onRecordRecitation,
                onOpenStudent = onOpenStudent
            )
        }

        // Top Performing Students Section
        item {
            TopStudentsSection(
                topList = topStudents,
                onOpenStudent = onOpenStudent
            )
        }
    }
}

@Composable
fun QuranDashboardHeroCard(stats: TeacherQuranDashboardStats) {
    PremiumCard(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(NeonBlue.copy(alpha = 0.2f), NeonPurple.copy(alpha = 0.2f))
                    )
                )
                .padding(18.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ملخص إنجاز القرآن الكريم",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "إجمالي الجلسات: ${stats.totalSessionsInPeriod} • الطلاب: ${stats.totalStudents}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(NeonCyan.copy(alpha = 0.15f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${String.format(Locale.US, "%.1f", stats.avgRecitationScore)}%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DashboardMiniPill(
                        modifier = Modifier.weight(1f),
                        label = "حفظ جديد",
                        value = "${stats.newMemorizationAyahsInPeriod} آية",
                        color = NeonCyan
                    )
                    DashboardMiniPill(
                        modifier = Modifier.weight(1f),
                        label = "مراجعة وتثبيت",
                        value = "${stats.revisionAyahsInPeriod} آية",
                        color = NeonPurple
                    )
                    DashboardMiniPill(
                        modifier = Modifier.weight(1f),
                        label = "طلاب بخطة",
                        value = "${stats.studentsWithPlanCount}/${stats.totalStudents}",
                        color = SuccessGreen
                    )
                }
            }
        }
    }
}

@Composable
fun DashboardMiniPill(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    color: Color
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(DarkSurface.copy(alpha = 0.8f))
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun StatPill(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(DarkSurfaceVariant.copy(alpha = 0.5f))
            .border(1.dp, color.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.height(2.dp))
            }
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
fun QuranMetricsGrid(stats: TeacherQuranDashboardStats) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatPill(
                modifier = Modifier.weight(1f),
                label = "متوسط الحفظ",
                value = "${String.format(Locale.US, "%.1f", stats.avgMemorizationScore)}%",
                color = if (stats.avgMemorizationScore >= 80) SuccessGreen else NeonCyan,
                icon = Icons.Default.TrendingUp
            )
            StatPill(
                modifier = Modifier.weight(1f),
                label = "خطط جارية",
                value = "${stats.activePlansCount}",
                color = NeonPurple,
                icon = Icons.Default.EventNote
            )
            StatPill(
                modifier = Modifier.weight(1f),
                label = "خطط متأخرة",
                value = "${stats.delayedPlansCount}",
                color = if (stats.delayedPlansCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                icon = Icons.Default.Warning
            )
            StatPill(
                modifier = Modifier.weight(1f),
                label = "خطط مكتملة",
                value = "${stats.completedPlansCount}",
                color = SuccessGreen,
                icon = Icons.Default.CheckCircle
            )
        }
    }
}

@Composable
fun DelayedStudentsSection(
    delayedList: List<QuranDelayedStudentItem>,
    onOpenStudent: (String) -> Unit,
    onRecordRecitation: (Student) -> Unit,
    onNavigateToPlans: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)),
        shape = RoundedCornerShape(14.dp),
        border = CardDefaults.outlinedCardBorder().copy(brush = Brush.linearGradient(listOf(MaterialTheme.colorScheme.error.copy(alpha = 0.5f), MaterialTheme.colorScheme.error)))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "طلاب متأخرون عن خطة الحفظ (${delayedList.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
                TextButton(onClick = onNavigateToPlans) {
                    Text("عرض الخطط", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            delayedList.take(4).forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(DarkSurface.copy(alpha = 0.6f))
                        .clickable { onOpenStudent(item.student.id) }
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.student.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "سورة ${item.plan.surahName} (${item.plan.fromAyah}-${item.plan.toAyah}) • ${item.delayText}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "المطلوب: ${item.targetAyahs} آية • المنجز: ${item.completedAyahs} آية",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = { onRecordRecitation(item.student) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("تسميع الآن", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun StudentsNeedingReviewSection(
    list: List<QuranNeedingReviewStudentItem>,
    onRecordRecitation: (Student) -> Unit,
    onOpenStudent: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Psychology, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "يحتاجون إلى مراجعة ودعم (${list.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (list.isEmpty()) {
                Text(
                    text = "ممتاز! لا يوجد طلاب يحتاجون إلى متابعة خاصة حالياً 🌟",
                    style = MaterialTheme.typography.bodySmall,
                    color = SuccessGreen
                )
            } else {
                list.take(4).forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(DarkSurface)
                            .clickable { onOpenStudent(item.student.id) }
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.student.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = item.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = WarningAmber,
                                fontSize = 11.sp
                            )
                        }

                        Button(
                            onClick = { onRecordRecitation(item.student) },
                            colors = ButtonDefaults.buttonColors(containerColor = WarningAmber, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("متابعة", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TopStudentsSection(
    topList: List<QuranTopStudentItem>,
    onOpenStudent: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "أفضل أداء في القرآن الكريم",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (topList.isEmpty()) {
                Text("لا توجد بيانات كافية بعد", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                topList.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(DarkSurface)
                            .clickable { onOpenStudent(item.student.id) }
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (item.rank) {
                                            1 -> Color(0xFFFFD700)
                                            2 -> Color(0xFFC0C0C0)
                                            3 -> Color(0xFFCD7F32)
                                            else -> NeonBlue.copy(alpha = 0.4f)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${item.rank}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(item.student.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "حفظ: ${item.memorizedAyahs} آية • مراجعة: ${item.revisionAyahs} آية",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        ScoreBadge(score = item.avgScore.toInt())
                    }
                }
            }
        }
    }
}

// ==========================================
// TAB 1: STUDENTS & DIRECT ACTION
// ==========================================

@Composable
fun StudentsRecitationTab(
    students: List<Student>,
    classRooms: List<ClassRoom>,
    selectedClassId: String,
    searchQuery: String,
    recitations: List<QuranRecitationRecord>,
    plans: List<QuranMemorizationPlan>,
    onClassSelected: (String) -> Unit,
    onSearchChanged: (String) -> Unit,
    onRecordNewMemorization: (Student) -> Unit,
    onRecordRevision: (Student) -> Unit,
    onOpenStudent: (String) -> Unit
) {
    var isSearchOpen by remember { mutableStateOf(searchQuery.isNotEmpty()) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Search & Class filter
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedClassId.isBlank(),
                            onClick = { onClassSelected("") },
                            label = { Text("جميع الفصول (${students.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonBlue,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                    items(classRooms) { cls ->
                        FilterChip(
                            selected = selectedClassId == cls.id || selectedClassId == cls.name,
                            onClick = { onClassSelected(cls.id) },
                            label = { Text(cls.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonBlue,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                CompactSearchIconButton(
                    onClick = { isSearchOpen = !isSearchOpen },
                    hasActiveQuery = searchQuery.isNotEmpty()
                )
            }

            // Zero vertical space when closed
            UnifiedExpandableSearchBar(
                visible = isSearchOpen,
                query = searchQuery,
                onQueryChange = onSearchChanged,
                onClose = {
                    isSearchOpen = false
                    onSearchChanged("")
                },
                placeholder = "بحث عن طالب بالاسم أو الرقم..."
            )
        }

        if (students.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("لا يوجد طلاب مطابقين للبحث", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(students, key = { it.id }) { student ->
                    val studentRecs = recitations.filter { it.studentId == student.id }
                    val lastRec = studentRecs.maxByOrNull { it.createdAt }
                    val studentPlans = plans.filter { it.studentId == student.id }
                    val activePlan = studentPlans.find { it.status == MemorizationPlanStatus.IN_PROGRESS || it.status == MemorizationPlanStatus.DELAYED }

                    StudentQuranCard(
                        student = student,
                        recitationsCount = studentRecs.size,
                        lastRecitation = lastRec,
                        activePlan = activePlan,
                        onRecordNewMemorization = { onRecordNewMemorization(student) },
                        onRecordRevision = { onRecordRevision(student) },
                        onOpenProfile = { onOpenStudent(student.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun StudentQuranCard(
    student: Student,
    recitationsCount: Int,
    lastRecitation: QuranRecitationRecord?,
    activePlan: QuranMemorizationPlan?,
    onRecordNewMemorization: () -> Unit,
    onRecordRevision: () -> Unit,
    onOpenProfile: () -> Unit
) {
    PremiumCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_quran_card_${student.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenProfile() },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(NeonBlue, NeonPurple))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = student.name.take(1),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = student.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "فصل: ${student.classRoom.ifBlank { "عام" }} • $recitationsCount جلسات",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = onRecordNewMemorization,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("record_new_mem_btn_${student.id}")
                    ) {
                        Text("حفظ جديد", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onRecordRevision,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("record_rev_btn_${student.id}")
                    ) {
                        Text("مراجعة", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.15f))
            Spacer(modifier = Modifier.height(8.dp))

            // Last Recitation & Plan badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (lastRecitation != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.History, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${lastRecitation.type.displayName}: سورة ${lastRecitation.surahName} (${lastRecitation.fromAyah}-${lastRecitation.toAyah})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        ScoreBadge(score = lastRecitation.score)
                    }
                } else {
                    Text(
                        text = "لم يتم تسجيل تسميع بعد",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (activePlan != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (activePlan.status == MemorizationPlanStatus.DELAYED)
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                                else
                                    NeonPurple.copy(alpha = 0.15f)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "خطة: ${activePlan.surahName} (${activePlan.status.displayName})",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = if (activePlan.status == MemorizationPlanStatus.DELAYED) MaterialTheme.colorScheme.error else NeonPurple
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ScoreBadge(score: Int) {
    val bg: Color = when {
        score >= 90 -> SuccessGreen.copy(alpha = 0.2f)
        score >= 80 -> NeonCyan.copy(alpha = 0.2f)
        score >= 70 -> WarningAmber.copy(alpha = 0.2f)
        else -> MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
    }
    val textColor: Color = when {
        score >= 90 -> SuccessGreen
        score >= 80 -> NeonCyan
        score >= 70 -> WarningAmber
        else -> MaterialTheme.colorScheme.error
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text("$score%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = textColor)
    }
}

// ==========================================
// TAB 2: MEMORIZATION PLANS
// ==========================================

@Composable
fun PlansTab(
    plans: List<QuranMemorizationPlan>,
    students: List<Student>,
    classRooms: List<ClassRoom>,
    onUpdatePlanStatus: (String, MemorizationPlanStatus) -> Unit,
    onDeletePlan: (String) -> Unit,
    onEditPlan: (QuranMemorizationPlan) -> Unit,
    onStartRecitationForPlan: (QuranMemorizationPlan) -> Unit
) {
    var statusFilter by remember { mutableStateOf<MemorizationPlanStatus?>(null) }

    val filteredPlans = plans.filter { plan ->
        statusFilter == null || plan.status == statusFilter
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text("الكل (${plans.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonPurple,
                        selectedLabelColor = Color.White
                    )
                )
            }
            MemorizationPlanStatus.values().forEach { status ->
                val count = plans.count { it.status == status }
                item {
                    FilterChip(
                        selected = statusFilter == status,
                        onClick = { statusFilter = status },
                        label = { Text("${status.displayName} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = when (status) {
                                MemorizationPlanStatus.COMPLETED -> SuccessGreen
                                MemorizationPlanStatus.DELAYED -> MaterialTheme.colorScheme.error
                                MemorizationPlanStatus.IN_PROGRESS -> NeonPurple
                                MemorizationPlanStatus.PAUSED -> WarningAmber
                                MemorizationPlanStatus.NOT_STARTED -> NeonBlue
                            },
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        if (filteredPlans.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.EventNote, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("لا توجد خطط حفظ مطابقة", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredPlans, key = { it.id }) { plan ->
                    PlanCard(
                        plan = plan,
                        onUpdateStatus = { onUpdatePlanStatus(plan.id, it) },
                        onDelete = { onDeletePlan(plan.id) },
                        onEdit = { onEditPlan(plan) },
                        onStartRecitation = { onStartRecitationForPlan(plan) }
                    )
                }
            }
        }
    }
}

@Composable
fun PlanCard(
    plan: QuranMemorizationPlan,
    onUpdateStatus: (MemorizationPlanStatus) -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
    onStartRecitation: () -> Unit
) {
    var isMenuOpen by remember { mutableStateOf(false) }

    val statusColor = when (plan.status) {
        MemorizationPlanStatus.COMPLETED -> SuccessGreen
        MemorizationPlanStatus.DELAYED -> MaterialTheme.colorScheme.error
        MemorizationPlanStatus.IN_PROGRESS -> NeonPurple
        MemorizationPlanStatus.PAUSED -> WarningAmber
        MemorizationPlanStatus.NOT_STARTED -> NeonBlue
    }

    PremiumCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("plan_card_${plan.id}")
    ) {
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
                            .clip(RoundedCornerShape(8.dp))
                            .background(statusColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, tint = statusColor, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(plan.studentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${plan.type.displayName} • سورة ${plan.surahName} (الآيات ${plan.fromAyah} - ${plan.toAyah})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Box {
                    IconButton(onClick = { isMenuOpen = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "خيارات")
                    }
                    DropdownMenu(
                        expanded = isMenuOpen,
                        onDismissRequest = { isMenuOpen = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("بدء تسميع للخطة") },
                            leadingIcon = { Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = NeonCyan) },
                            onClick = {
                                isMenuOpen = false
                                onStartRecitation()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("تعديل الخطة") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = {
                                isMenuOpen = false
                                onEdit()
                            }
                        )
                        MemorizationPlanStatus.values().forEach { st ->
                            if (st != plan.status) {
                                DropdownMenuItem(
                                    text = { Text("تحويل إلى: ${st.displayName}") },
                                    leadingIcon = { Icon(Icons.Default.Check, contentDescription = null) },
                                    onClick = {
                                        isMenuOpen = false
                                        onUpdateStatus(st)
                                    }
                                )
                            }
                        }
                        DropdownMenuItem(
                            text = { Text("حذف الخطة", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                isMenuOpen = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Details row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "الموعد المستهدف: ${plan.expectedDate.ifBlank { "غير محدد" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (plan.weeklyGoal.isNotBlank()) {
                        Text(
                            text = "الهدف: ${plan.weeklyGoal} | ${plan.monthlyGoal}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusColor.copy(alpha = 0.2f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = plan.status.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            }

            if (plan.effectiveNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "ملاحظات: ${plan.effectiveNotes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }
        }
    }
}

// ==========================================
// TAB 3: RECITATION HISTORY & LOGS
// ==========================================

@Composable
fun RecitationsHistoryTab(
    recitations: List<QuranRecitationRecord>,
    selectedType: RecitationType?,
    onSelectType: (RecitationType?) -> Unit,
    onDeleteRecitation: (String) -> Unit,
    onEditRecitation: (QuranRecitationRecord) -> Unit
) {
    val filtered = recitations.filter { rec ->
        selectedType == null || rec.type == selectedType
    }.sortedByDescending { it.createdAt }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedType == null,
                    onClick = { onSelectType(null) },
                    label = { Text("جميع السجلات (${recitations.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonBlue,
                        selectedLabelColor = Color.White
                    )
                )
            }
            RecitationType.values().forEach { type ->
                val count = recitations.count { it.type == type }
                item {
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { onSelectType(type) },
                        label = { Text("${type.displayName} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("لا توجد سجلات تسميع مسجلة", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { rec ->
                    RecitationHistoryCard(
                        record = rec,
                        onDelete = { onDeleteRecitation(rec.id) },
                        onEdit = { onEditRecitation(rec) }
                    )
                }
            }
        }
    }
}

@Composable
fun RecitationHistoryCard(
    record: QuranRecitationRecord,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }
    var isMenuOpen by remember { mutableStateOf(false) }

    PremiumCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recitation_history_card_${record.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(NeonBlue.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(record.studentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${record.type.displayName} • سورة ${record.surahName} (${record.fromAyah} - ${record.toAyah})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    ScoreBadge(score = record.score)
                    Box {
                        IconButton(onClick = { isMenuOpen = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "خيارات")
                        }
                        DropdownMenu(
                            expanded = isMenuOpen,
                            onDismissRequest = { isMenuOpen = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("تعديل السجل") },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                onClick = {
                                    isMenuOpen = false
                                    onEdit()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("حذف السجل", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    isMenuOpen = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Sub-info row (Date, Performance Level, Errors Count)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "التاريخ: ${record.date} • ${record.performanceLevel.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (record.totalErrors > 0) {
                    TextButton(
                        onClick = { isExpanded = !isExpanded },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("${record.totalErrors} أخطاء", style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = WarningAmber,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    Text("إتقان كامل دون أخطاء ✨", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                }
            }

            // Expandable Error details
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(DarkSurface)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val b = record.errorBreakdown
                    if (b.memorizationErrors > 0) Text("• أخطاء الحفظ: ${b.memorizationErrors}", style = MaterialTheme.typography.bodySmall)
                    if (b.forgettingErrors > 0) Text("• نسيان: ${b.forgettingErrors}", style = MaterialTheme.typography.bodySmall)
                    if (b.promptingErrors > 0) Text("• تلقين: ${b.promptingErrors}", style = MaterialTheme.typography.bodySmall)
                    if (b.tajweedErrors > 0) Text("• أخطاء التجويد: ${b.tajweedErrors}", style = MaterialTheme.typography.bodySmall)
                    if (b.madErrors > 0) Text("• أخطاء المد: ${b.madErrors}", style = MaterialTheme.typography.bodySmall)
                    if (b.ghunnahErrors > 0) Text("• أخطاء الغنة: ${b.ghunnahErrors}", style = MaterialTheme.typography.bodySmall)
                    if (b.tashkeelErrors > 0) Text("• أخطاء التشكيل: ${b.tashkeelErrors}", style = MaterialTheme.typography.bodySmall)
                    if (b.waqfErrors > 0) Text("• أخطاء الوقف: ${b.waqfErrors}", style = MaterialTheme.typography.bodySmall)
                    if (b.pronunciationErrors > 0) Text("• أخطاء النطق والمخارج: ${b.pronunciationErrors}", style = MaterialTheme.typography.bodySmall)

                    if (record.detailedErrors.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("الأخطاء التفصيلية بالآيات:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NeonCyan)
                        record.detailedErrors.forEach { err ->
                            Text(
                                text = "الآية ${err.ayah}: ${err.errorType} - ${err.description} ${if (err.note.isNotBlank()) "(${err.note})" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            if (record.teacherNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "توجيه الأستاذ: ${record.teacherNotes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonCyan,
                    fontSize = 11.sp
                )
            }
        }
    }
}

// ==========================================
// RECITATION & MEMORIZATION RECORD DIALOG
// ==========================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecitationRecordDialog(
    state: RecitationFormState,
    onDismiss: () -> Unit,
    onJuzSelected: (Int) -> Unit = {},
    onSurahSelected: (QuranSurah) -> Unit,
    onFromAyahChanged: (Int) -> Unit,
    onToAyahChanged: (Int) -> Unit,
    onTypeChanged: (RecitationType) -> Unit,
    onDateChanged: (String) -> Unit,
    onScoreChanged: (Int) -> Unit,
    onPerformanceLevelChanged: (PerformanceLevel) -> Unit,
    onErrorCountChanged: (String, Int) -> Unit,
    onAddDetailedError: (Int, String, String, String) -> Unit,
    onRemoveDetailedError: (String) -> Unit,
    onNotesChanged: (String) -> Unit,
    onSave: () -> Unit
) {
    var isSurahDropdownOpen by remember { mutableStateOf(false) }
    var surahSearchQuery by remember { mutableStateOf("") }

    var newErrAyah by remember { mutableStateOf(state.fromAyah.toString()) }
    var newErrType by remember { mutableStateOf("خطأ في الحفظ") }
    var newErrDesc by remember { mutableStateOf("") }
    var newErrNote by remember { mutableStateOf("") }
    var showAddDetailedErrorDialog by remember { mutableStateOf(false) }
    var showOtherErrors by remember { mutableStateOf(false) }

    val surahsInSelectedJuz = remember(state.selectedJuz) {
        QuranData.surahs.filter { it.juz == state.selectedJuz }
    }

    val filteredSurahs = remember(surahSearchQuery, state.selectedJuz) {
        val q = surahSearchQuery.trim()
        if (q.isBlank()) {
            // Prioritize Surahs in the selected Juz first, then other Surahs (capped at 25 for zero-lag popup)
            val inJuz = QuranData.surahs.filter { it.juz == state.selectedJuz }
            val others = QuranData.surahs.filter { it.juz != state.selectedJuz }
            (inJuz + others).take(25)
        } else {
            QuranData.surahs.filter {
                it.name.contains(q, ignoreCase = true) ||
                        it.number.toString() == q ||
                        "سورة ${it.name}".contains(q, ignoreCase = true)
            }.take(25)
        }
    }

    val ratingColor = when (state.performanceLevel) {
        PerformanceLevel.EXCELLENT -> SuccessGreen
        PerformanceLevel.VERY_GOOD -> NeonCyan
        PerformanceLevel.GOOD -> NeonBlue
        PerformanceLevel.ACCEPTABLE -> WarningAmber
        PerformanceLevel.NEEDS_FOLLOW_UP -> MaterialTheme.colorScheme.error
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth(0.94f),
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(NeonCyan.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.RecordVoiceOver,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (state.recordId.isNotBlank()) "تعديل جلسة تسميع" else "تسجيل تسميع الطالب",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "نظام التسميع والحفظ القرآني",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // SECTION 1: Student Information Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(NeonBlue, NeonPurple))),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = (state.student?.name ?: "ط").take(1),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = state.student?.name ?: "—",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "الفصل: ${state.student?.classRoom?.ifBlank { "عام" } ?: "عام"}" +
                                            if (!state.student?.studentNumber.isNullOrBlank()) " • الرقم: ${state.student?.studentNumber}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Date badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(DarkSurface)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = state.date,
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                        }
                    }
                }

                // SECTION 2: Recitation Type (حفظ جديد / مراجعة / تثبيت)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "نوع التسميع:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RecitationType.values().forEach { type ->
                            val isSelected = state.recitationType == type
                            val typeColor = when (type) {
                                RecitationType.NEW_MEMORIZATION -> NeonCyan
                                RecitationType.REVISION -> NeonPurple
                                RecitationType.CONSOLIDATION -> SuccessGreen
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) typeColor.copy(alpha = 0.25f)
                                        else DarkSurface
                                    )
                                    .clickable { onTypeChanged(type) }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = type.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) typeColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // SECTION 3: Quran Selection (Juz, Surah, Ayah Range)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "اختيار الجزء والسورة والآيات:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "الجزء ${state.selectedJuz}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonPurple,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Juz horizontal selector
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(30) { index ->
                            val juzNum = index + 1
                            val isSelected = state.selectedJuz == juzNum
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) NeonPurple else DarkSurface
                                    )
                                    .clickable { onJuzSelected(juzNum) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "ج $juzNum",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Quick 1-Tap Surah Selector Chips for the Selected Juz
                    if (surahsInSelectedJuz.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(surahsInSelectedJuz, key = { it.number }) { surah ->
                                val isSurahSelected = state.selectedSurah.number == surah.number
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50.dp))
                                        .background(
                                            if (isSurahSelected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surface
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isSurahSelected) NeonCyan else MaterialTheme.colorScheme.outline,
                                            shape = RoundedCornerShape(50.dp)
                                        )
                                        .clickable { onSurahSelected(surah) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${surah.number}. ${surah.name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSurahSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSurahSelected) NeonCyan else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // Surah Dropdown selector (with instant search)
                    ExposedDropdownMenuBox(
                        expanded = isSurahDropdownOpen,
                        onExpandedChange = { isSurahDropdownOpen = it }
                    ) {
                        OutlinedTextField(
                            value = "${state.selectedSurah.number}. سورة ${state.selectedSurah.name} (آياتها: ${state.selectedSurah.totalAyahs} - الجزء ${state.selectedSurah.juz})",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isSurahDropdownOpen) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        )
                        ExposedDropdownMenu(
                            expanded = isSurahDropdownOpen,
                            onDismissRequest = { isSurahDropdownOpen = false }
                        ) {
                            OutlinedTextField(
                                value = surahSearchQuery,
                                onValueChange = { surahSearchQuery = it },
                                placeholder = { Text("ابحث باسم السورة أو رقمها...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NeonCyan) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                singleLine = true
                            )
                            filteredSurahs.forEach { surah ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("${surah.number}. سورة ${surah.name}", fontWeight = FontWeight.Medium)
                                            Text("${surah.totalAyahs} آية (ج ${surah.juz})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    },
                                    onClick = {
                                        onSurahSelected(surah)
                                        isSurahDropdownOpen = false
                                        surahSearchQuery = ""
                                    }
                                )
                            }
                        }
                    }

                    // Ayah Range (From - To) with quick steppers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.fromAyah.toString(),
                            onValueChange = { str -> str.toIntOrNull()?.let { onFromAyahChanged(it) } },
                            label = { Text("من الآية") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = state.toAyah.toString(),
                            onValueChange = { str -> str.toIntOrNull()?.let { onToAyahChanged(it) } },
                            label = { Text("إلى الآية (max ${state.selectedSurah.totalAyahs})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }

                    // 1-Tap Quick Ayah Range Presets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val maxAyah = state.selectedSurah.totalAyahs
                        val presets = listOf(
                            "كل السورة" to {
                                onFromAyahChanged(1)
                                onToAyahChanged(maxAyah)
                            },
                            "أول 10 آيات" to {
                                onFromAyahChanged(1)
                                onToAyahChanged(10.coerceAtMost(maxAyah))
                            },
                            "+5 آيات" to {
                                onToAyahChanged((state.toAyah + 5).coerceAtMost(maxAyah))
                            },
                            "+10 آيات" to {
                                onToAyahChanged((state.toAyah + 10).coerceAtMost(maxAyah))
                            }
                        )
                        presets.forEach { (label, action) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(DarkSurface)
                                    .border(1.dp, NeonPurple.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                    .clickable { action() }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonPurple,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val totalAyahsRecited = (state.toAyah - state.fromAyah + 1).coerceAtLeast(0)
                        Text(
                            text = "إجمالي المقدار المحدد: $totalAyahsRecited آية من ${state.selectedSurah.totalAyahs}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    state.ayahValidationError?.let { err ->
                        Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                // SECTION 4: Recitation Score & Performance Badge
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "درجة التسميع (0 - 100):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        // Dynamic Evaluation Badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(ratingColor.copy(alpha = 0.2f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${state.performanceLevel.displayName} (${state.score}%)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ratingColor
                            )
                        }
                    }

                    // Score Slider & Direct input
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Slider(
                            value = state.score.toFloat(),
                            onValueChange = { onScoreChanged(it.toInt()) },
                            valueRange = 0f..100f,
                            steps = 99,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = ratingColor,
                                activeTrackColor = ratingColor,
                                inactiveTrackColor = DarkSurface
                            )
                        )

                        OutlinedTextField(
                            value = state.score.toString(),
                            onValueChange = { str ->
                                val v = str.toIntOrNull()
                                if (v != null) onScoreChanged(v.coerceIn(0, 100))
                                else if (str.isEmpty()) onScoreChanged(0)
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(68.dp),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                // SECTION 5: Error Breakdown (4 primary categories)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "تسجيل الأخطاء:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (state.totalErrors > 0) WarningAmber.copy(alpha = 0.2f) else SuccessGreen.copy(alpha = 0.2f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "إجمالي الأخطاء: ${state.totalErrors}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (state.totalErrors > 0) WarningAmber else SuccessGreen
                            )
                        }
                    }

                    // 4 Main error categories requested
                    ErrorCounterRow(
                        label = "أخطاء الحفظ",
                        count = state.memorizationErrors,
                        onIncrement = { onErrorCountChanged("mem", 1) },
                        onDecrement = { onErrorCountChanged("mem", -1) }
                    )
                    ErrorCounterRow(
                        label = "أخطاء التجويد",
                        count = state.tajweedErrors,
                        onIncrement = { onErrorCountChanged("taj", 1) },
                        onDecrement = { onErrorCountChanged("taj", -1) }
                    )
                    ErrorCounterRow(
                        label = "أخطاء التلاوة والنطق",
                        count = state.recitationErrors,
                        onIncrement = { onErrorCountChanged("rec", 1) },
                        onDecrement = { onErrorCountChanged("rec", -1) }
                    )
                    ErrorCounterRow(
                        label = "أخطاء الوقف والابتداء",
                        count = state.waqfErrors,
                        onIncrement = { onErrorCountChanged("waqf", 1) },
                        onDecrement = { onErrorCountChanged("waqf", -1) }
                    )

                    // Additional errors expansion toggle
                    TextButton(
                        onClick = { showOtherErrors = !showOtherErrors },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            text = if (showOtherErrors) "إخفاء التفاصيل الإضافية ▲" else "أخطاء إضافية (نسيان، تلقين، تشكيل) ▼",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                    }

                    if (showOtherErrors) {
                        ErrorCounterRow(label = "نسيان", count = state.forgettingErrors, onIncrement = { onErrorCountChanged("forg", 1) }, onDecrement = { onErrorCountChanged("forg", -1) })
                        ErrorCounterRow(label = "تلقين", count = state.promptingErrors, onIncrement = { onErrorCountChanged("promp", 1) }, onDecrement = { onErrorCountChanged("promp", -1) })
                        ErrorCounterRow(label = "أخطاء التشكيل", count = state.tashkeelErrors, onIncrement = { onErrorCountChanged("tash", 1) }, onDecrement = { onErrorCountChanged("tash", -1) })
                    }

                    // Detailed per-ayah error addition
                    Button(
                        onClick = { showAddDetailedErrorDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple.copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إضافة خطأ محدد برقم الآية والنوع", style = MaterialTheme.typography.labelSmall, color = NeonPurple)
                    }

                    if (state.detailedErrors.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            state.detailedErrors.forEach { err ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(DarkSurface)
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("آية ${err.ayah} - ${err.errorType}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                        if (err.description.isNotBlank()) Text(err.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onRemoveDetailedError(err.id) }, modifier = Modifier.size(24.dp)) {
                                        Icon(Icons.Default.Close, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                // SECTION 6: Teacher Notes
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "ملاحظات وتوجيهات الأستاذ:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = state.teacherNotes,
                        onValueChange = onNotesChanged,
                        placeholder = { Text("مثال: أحسنت، واصل الحفظ / ركّز على أحكام المد والوقف...") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    )
                }

                state.errorMessage?.let { err ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.15f))
                            .padding(10.dp)
                    ) {
                        Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSave,
                enabled = !state.isSaving && state.ayahValidationError == null,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color.White),
                modifier = Modifier.testTag("save_recitation_btn")
            ) {
                if (state.isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("جاري الحفظ...", color = Color.White, fontWeight = FontWeight.Bold)
                } else {
                    Text("حفظ جلسة التسميع", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )

    if (showAddDetailedErrorDialog) {
        AlertDialog(
            onDismissRequest = { showAddDetailedErrorDialog = false },
            title = { Text("إضافة خطأ محدد بالآية", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newErrAyah,
                        onValueChange = { newErrAyah = it },
                        label = { Text("رقم الآية (${state.fromAyah} - ${state.toAyah})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newErrType,
                        onValueChange = { newErrType = it },
                        label = { Text("نوع الخطأ (حفظ، تجويد، تلاوة، وقف...)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newErrDesc,
                        onValueChange = { newErrDesc = it },
                        label = { Text("وصف الخطأ") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newErrNote,
                        onValueChange = { newErrNote = it },
                        label = { Text("ملاحظة للتصحيح") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val ayahNum = newErrAyah.toIntOrNull() ?: state.fromAyah
                        onAddDetailedError(ayahNum, newErrType, newErrDesc, newErrNote)
                        showAddDetailedErrorDialog = false
                        newErrDesc = ""
                        newErrNote = ""
                    }
                ) {
                    Text("إضافة")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddDetailedErrorDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
fun ErrorCounterRow(
    label: String,
    count: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(DarkSurface)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onDecrement,
                modifier = Modifier.size(28.dp),
                enabled = count > 0
            ) {
                Text("-", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = if (count > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (count > 0) WarningAmber.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (count > 0) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onIncrement, modifier = Modifier.size(28.dp)) {
                Text("+", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = NeonCyan)
            }
        }
    }
}

// ==========================================
// MEMORIZATION PLAN DIALOG
// ==========================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemorizationPlanDialog(
    state: PlanFormState,
    students: List<Student>,
    onDismiss: () -> Unit,
    onStudentSelected: (Student) -> Unit,
    onSurahSelected: (QuranSurah) -> Unit,
    onFromAyahChanged: (Int) -> Unit,
    onToAyahChanged: (Int) -> Unit,
    onStartDateChanged: (String) -> Unit,
    onExpectedDateChanged: (String) -> Unit,
    onWeeklyGoalChanged: (String) -> Unit,
    onMonthlyGoalChanged: (String) -> Unit,
    onTypeChanged: (RecitationType) -> Unit,
    onStatusChanged: (MemorizationPlanStatus) -> Unit,
    onNotesChanged: (String) -> Unit,
    onSave: () -> Unit
) {
    var isStudentDropdownOpen by remember { mutableStateOf(false) }
    var isSurahDropdownOpen by remember { mutableStateOf(false) }
    var surahSearchQuery by remember { mutableStateOf("") }

    val filteredSurahs = remember(surahSearchQuery) {
        val q = surahSearchQuery.trim()
        if (q.isBlank()) {
            QuranData.surahs.sortedByDescending { it.juz }.take(25)
        } else {
            QuranData.surahs.filter {
                it.name.contains(q, ignoreCase = true) ||
                        it.number.toString() == q ||
                        "سورة ${it.name}".contains(q, ignoreCase = true)
            }.take(25)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth(0.94f),
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.EventNote, contentDescription = null, tint = NeonPurple)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (state.planId.isNotBlank()) "تعديل خطة حفظ" else "إنشاء خطة حفظ جديدة",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Student Selector
                Text("اختر الطالب:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                ExposedDropdownMenuBox(
                    expanded = isStudentDropdownOpen,
                    onExpandedChange = { isStudentDropdownOpen = it }
                ) {
                    OutlinedTextField(
                        value = state.student?.name ?: "اختر الطالب...",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isStudentDropdownOpen) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = isStudentDropdownOpen,
                        onDismissRequest = { isStudentDropdownOpen = false }
                    ) {
                        students.forEach { st ->
                            DropdownMenuItem(
                                text = { Text("${st.name} (${st.classRoom})") },
                                onClick = {
                                    onStudentSelected(st)
                                    isStudentDropdownOpen = false
                                }
                            )
                        }
                    }
                }

                // Surah Selector
                Text("السورة والآيات المستهدفة:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                ExposedDropdownMenuBox(
                    expanded = isSurahDropdownOpen,
                    onExpandedChange = { isSurahDropdownOpen = it }
                ) {
                    OutlinedTextField(
                        value = "سورة ${state.selectedSurah.name} (${state.selectedSurah.totalAyahs} آية)",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isSurahDropdownOpen) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = isSurahDropdownOpen,
                        onDismissRequest = { isSurahDropdownOpen = false }
                    ) {
                        OutlinedTextField(
                            value = surahSearchQuery,
                            onValueChange = { surahSearchQuery = it },
                            placeholder = { Text("بحث في السور...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            singleLine = true
                        )
                        filteredSurahs.take(30).forEach { surah ->
                            DropdownMenuItem(
                                text = { Text("${surah.number}. سورة ${surah.name} (${surah.totalAyahs} آية)") },
                                onClick = {
                                    onSurahSelected(surah)
                                    isSurahDropdownOpen = false
                                    surahSearchQuery = ""
                                }
                            )
                        }
                    }
                }

                // Ayah Range
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = state.fromAyah.toString(),
                        onValueChange = { str -> str.toIntOrNull()?.let { onFromAyahChanged(it) } },
                        label = { Text("بداية المقطع") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = state.toAyah.toString(),
                        onValueChange = { str -> str.toIntOrNull()?.let { onToAyahChanged(it) } },
                        label = { Text("نهاية المقطع") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    )
                }

                state.ayahValidationError?.let { err ->
                    Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }

                // Plan Type
                Text("نوع الخطة:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RecitationType.values().forEach { type ->
                        FilterChip(
                            selected = state.planType == type,
                            onClick = { onTypeChanged(type) },
                            label = { Text(type.displayName, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonPurple,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                // Dates (Start & Expected)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = state.startDate,
                        onValueChange = onStartDateChanged,
                        label = { Text("تاريخ البداية") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = state.expectedDate,
                        onValueChange = onExpectedDateChanged,
                        label = { Text("الموعد المستهدف") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    )
                }

                // Weekly and Monthly Goals
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = state.weeklyGoal,
                        onValueChange = onWeeklyGoalChanged,
                        label = { Text("الهدف الأسبوعي") },
                        placeholder = { Text("5 آيات أسبوعياً") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = state.monthlyGoal,
                        onValueChange = onMonthlyGoalChanged,
                        label = { Text("الهدف الشهري") },
                        placeholder = { Text("20 آية شهرياً") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    )
                }

                // Status
                Text("حالة الخطة:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MemorizationPlanStatus.values()) { st ->
                        FilterChip(
                            selected = state.status == st,
                            onClick = { onStatusChanged(st) },
                            label = { Text(st.displayName, fontSize = 10.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonPurple,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                // Notes
                OutlinedTextField(
                    value = state.notes,
                    onValueChange = onNotesChanged,
                    label = { Text("ملاحظات وتوجيهات الخطة") },
                    placeholder = { Text("مثال: إتقان أحكام النون الساكنة والتكرار اليومي...") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    shape = RoundedCornerShape(10.dp)
                )

                state.errorMessage?.let { err ->
                    Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSave,
                enabled = !state.isSaving && state.student != null && state.ayahValidationError == null,
                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                modifier = Modifier.testTag("save_plan_btn")
            ) {
                if (state.isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("حفظ الخطة")
                }
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}
