package com.example.presentation.reports

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.domain.model.ClassRoom
import com.example.domain.model.ReportType
import com.example.domain.model.Student
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.CompactSearchIconButton
import com.example.ui.components.PremiumCard
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    viewModel: ReportsViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit,
    onNavigateToStudentReport: (String) -> Unit,
    isFromBottomNav: Boolean = false
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    val stats by viewModel.dashboardStats.collectAsState()
    val savedReports by viewModel.savedReports.collectAsState()

    var isSearchOpen by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(isSearchOpen) {
        if (isSearchOpen) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "مركز التقارير",
        "تقرير الطلاب",
        "تقرير الفصول",
        "الحضور والمواظبة",
        "الواجبات",
        "الاختبارات",
        "القرآن والتسميع",
        "التقرير الشامل",
        "يحتاجون متابعة"
    )

    // Dialog States
    var showQuickReportDialog by remember { mutableStateOf(false) }
    var showCustomDateRangeDialog by remember { mutableStateOf(false) }
    var showSavedReportsDialog by remember { mutableStateOf(false) }

    // Quick Report Summary Dialog
    if (showQuickReportDialog && stats != null) {
        val selectedClassName = state.classes.find { it.id == state.selectedClassId }?.name
        QuickReportSummaryDialog(
            stats = stats!!,
            period = state.selectedPeriod,
            className = selectedClassName,
            onDismiss = { showQuickReportDialog = false },
            onShare = {
                ReportExportUtils.shareGeneralReport(
                    context = context,
                    stats = stats!!,
                    period = state.selectedPeriod,
                    className = selectedClassName
                )
            }
        )
    }

    // Custom Date Range Dialog
    if (showCustomDateRangeDialog) {
        CustomDateRangeDialog(
            initialStart = state.customStartDate,
            initialEnd = state.customEndDate,
            onDismiss = { showCustomDateRangeDialog = false },
            onConfirm = { start, end ->
                viewModel.setCustomDateRange(start, end)
                showCustomDateRangeDialog = false
            }
        )
    }

    // Saved Reports History Dialog
    if (showSavedReportsDialog) {
        SavedReportsHistoryDialog(
            savedReports = savedReports,
            onDismiss = { showSavedReportsDialog = false },
            onDeleteReport = { id ->
                viewModel.deleteSavedReport(id)
                Toast.makeText(context, "تم حذف التقرير من السجل", Toast.LENGTH_SHORT).show()
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    AnimatedContent(
                        targetState = isSearchOpen,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "SearchTransition"
                    ) { searchOpen ->
                        if (searchOpen) {
                            TextField(
                                value = state.searchQuery,
                                onValueChange = { viewModel.updateSearchQuery(it) },
                                placeholder = {
                                    Text(
                                        "ابحث عن طالب بالاسم أو الرقم...",
                                        fontSize = 13.sp,
                                        color = TextSecondary
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester),
                                shape = RoundedCornerShape(12.dp),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = SurfaceSubtle,
                                    unfocusedContainerColor = SurfaceSubtle,
                                    focusedIndicatorColor = PrimaryTeal,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    cursorColor = PrimaryTeal,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                trailingIcon = {
                                    if (state.searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "مسح",
                                                tint = TextSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.size(36.dp),
                                    shape = RoundedCornerShape(9.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_app_logo),
                                        contentDescription = "شعار الأستاذ أمجد المحمدي",
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(3.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                                Column {
                                    Text("مركز التقارير الأكاديمية", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text(
                                        "منصات الأستاذ أمجد المحمدي • تقارير معتمدة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                },
                navigationIcon = {
                    if (isSearchOpen) {
                        IconButton(
                            onClick = {
                                isSearchOpen = false
                                viewModel.updateSearchQuery("")
                                keyboardController?.hide()
                            }
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "إغلاق البحث",
                                tint = NeonCyan
                            )
                        }
                    } else if (!isFromBottomNav) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                        }
                    }
                },
                actions = {
                    if (!isSearchOpen) {
                        // 1. Unified Search Action Icon Button (🔍)
                        CompactSearchIconButton(
                            onClick = { isSearchOpen = true },
                            hasActiveQuery = state.searchQuery.isNotEmpty(),
                            contentDescription = "بحث عن طالب"
                        )

                        // 2. Quick Report Action
                        IconButton(
                            onClick = {
                                if (stats != null) {
                                    showQuickReportDialog = true
                                } else {
                                    Toast.makeText(context, "جاري تحميل البيانات...", Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = "التقرير السريع", tint = Color(0xFFFFB300))
                        }

                        // 3. Saved Reports History Action
                        IconButton(onClick = { showSavedReportsDialog = true }) {
                            Icon(Icons.Default.FolderSpecial, contentDescription = "سجل التقارير", tint = NeonPurple)
                        }

                        // 4. Share General Report Action
                        IconButton(
                            onClick = {
                                stats?.let { currentStats ->
                                    val selectedClassName = state.classes.find { it.id == state.selectedClassId }?.name
                                    ReportExportUtils.shareGeneralReport(
                                        context = context,
                                        stats = currentStats,
                                        period = state.selectedPeriod,
                                        className = selectedClassName
                                    )
                                }
                            }
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "مشاركة", tint = NeonCyan)
                        }
                    } else {
                        IconButton(
                            onClick = {
                                isSearchOpen = false
                                viewModel.updateSearchQuery("")
                                keyboardController?.hide()
                            }
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "إلغاء البحث",
                                tint = Color(0xFF94A3B8)
                            )
                        }
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = NeonCyan)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "جاري تجميع وتحليل البيانات الأكاديمية...",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else if (state.isError) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        state.errorMessage ?: "حدث خطأ أثناء تحميل التقارير",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { viewModel.loadData() }) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("إعادة المحاولة")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Time Period Filter Selector Chips
                item {
                    TimePeriodFilterChips(
                        selectedPeriod = state.selectedPeriod,
                        onSelectPeriod = { period ->
                            if (period == "فترة مخصصة" || period == "مخصص") {
                                showCustomDateRangeDialog = true
                            } else {
                                viewModel.updatePeriodFilter(period)
                            }
                        }
                    )
                }

                // 2. Compact Class & Subject Filter Row (if available)
                if (state.classes.isNotEmpty() || state.availableSubjects.isNotEmpty()) {
                    item {
                        CompactClassSubjectFilterRow(
                            classes = state.classes,
                            subjects = state.availableSubjects,
                            selectedClassId = state.selectedClassId,
                            selectedSubject = state.selectedSubject,
                            onClassSelected = { viewModel.updateClassFilter(it) },
                            onSubjectSelected = { viewModel.updateSubjectFilter(it) },
                            onClearFilters = { viewModel.clearFilters() }
                        )
                    }
                }

                // 3. Navigation Tabs
                item {
                    ScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        edgePadding = 0.dp,
                        containerColor = Color.Transparent,
                        divider = {}
                    ) {
                        tabs.forEachIndexed { index, title ->
                            val isSelected = selectedTab == index
                            Tab(
                                selected = isSelected,
                                onClick = { selectedTab = index },
                                text = {
                                    Text(
                                        text = title,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            )
                        }
                    }
                }

                // 4. Tab Content Router
                val currentStats = stats
                val selectedClassName = state.classes.find { it.id == state.selectedClassId }?.name

                if (currentStats == null) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("لا توجد بيانات كافية خلال الفترة المحددة", fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("يرجى اختيار فترة زمنية أخرى أو إضافة بيانات جديدة.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                } else {
                    when (selectedTab) {
                        0 -> {
                            // ==========================================
                            // 0: REPORTS CENTER HUB
                            // ==========================================
                            item {
                                ReportsCenterHubView(
                                    stats = currentStats,
                                    state = state,
                                    viewModel = viewModel,
                                    period = state.selectedPeriod,
                                    className = selectedClassName,
                                    onOpenTab = { tabIndex -> selectedTab = tabIndex },
                                    onOpenQuickReport = { showQuickReportDialog = true },
                                    onOpenSavedReports = { showSavedReportsDialog = true },
                                    onStudentReportClick = { onNavigateToStudentReport(it) },
                                    onExportAcademicPdf = {
                                        ReportExportUtils.exportAcademicPdf(
                                            context = context,
                                            stats = currentStats,
                                            period = state.selectedPeriod,
                                            className = selectedClassName
                                        )
                                    },
                                    onShareGeneralReport = {
                                        ReportExportUtils.shareGeneralReport(
                                            context = context,
                                            stats = currentStats,
                                            period = state.selectedPeriod,
                                            className = selectedClassName
                                        )
                                    }
                                )
                            }
                        }
                        1 -> {
                            // ==========================================
                            // 1: STUDENTS REPORT
                            // ==========================================
                            item {
                                StudentsReportListView(
                                    students = currentStats.allStudentPerformances,
                                    onStudentClick = { onNavigateToStudentReport(it) },
                                    onSortChange = { viewModel.updateSortOption(it) },
                                    currentSort = state.sortOption
                                )
                            }
                        }
                        2 -> {
                            // ==========================================
                            // 2: CLASS REPORT
                            // ==========================================
                            item {
                                ClassReportViewSection(
                                    stats = currentStats,
                                    classes = state.classes,
                                    selectedClassId = state.selectedClassId,
                                    period = state.selectedPeriod,
                                    onClassSelected = { viewModel.updateClassFilter(it) },
                                    onStudentClick = { onNavigateToStudentReport(it) },
                                    onSaveReport = { title, type, targetId, targetName, summaryText, score ->
                                        viewModel.saveReportLog(title, type, targetId, targetName, summaryText, score)
                                        Toast.makeText(context, "تم حفظ التقرير في السجل بنجاح", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                        3 -> {
                            // ==========================================
                            // 3: ATTENDANCE REPORT
                            // ==========================================
                            item {
                                AttendanceReportViewSection(
                                    stats = currentStats,
                                    period = state.selectedPeriod,
                                    className = selectedClassName,
                                    onStudentClick = { onNavigateToStudentReport(it) },
                                    onSaveReport = { title, type, targetId, targetName, summaryText, score ->
                                        viewModel.saveReportLog(title, type, targetId, targetName, summaryText, score)
                                        Toast.makeText(context, "تم حفظ التقرير في السجل بنجاح", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                        4 -> {
                            // ==========================================
                            // 4: ASSIGNMENTS REPORT
                            // ==========================================
                            item {
                                AssignmentsReportViewSection(
                                    stats = currentStats,
                                    period = state.selectedPeriod,
                                    className = selectedClassName,
                                    onSaveReport = { title, type, targetId, targetName, summaryText, score ->
                                        viewModel.saveReportLog(title, type, targetId, targetName, summaryText, score)
                                        Toast.makeText(context, "تم حفظ التقرير في السجل بنجاح", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                        5 -> {
                            // ==========================================
                            // 5: EXAMS REPORT
                            // ==========================================
                            item {
                                ExamsReportViewSection(
                                    stats = currentStats,
                                    period = state.selectedPeriod,
                                    className = selectedClassName,
                                    onSaveReport = { title, type, targetId, targetName, summaryText, score ->
                                        viewModel.saveReportLog(title, type, targetId, targetName, summaryText, score)
                                        Toast.makeText(context, "تم حفظ التقرير في السجل بنجاح", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                        6 -> {
                            // ==========================================
                            // 6: QURAN REPORT
                            // ==========================================
                            item {
                                QuranReportViewSection(
                                    stats = currentStats,
                                    period = state.selectedPeriod,
                                    className = selectedClassName,
                                    onStudentClick = { onNavigateToStudentReport(it) },
                                    onSaveReport = { title, type, targetId, targetName, summaryText, score ->
                                        viewModel.saveReportLog(title, type, targetId, targetName, summaryText, score)
                                        Toast.makeText(context, "تم حفظ التقرير في السجل بنجاح", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                        7 -> {
                            // ==========================================
                            // 7: COMPREHENSIVE ACADEMIC REPORT
                            // ==========================================
                            item {
                                ComprehensiveAcademicReportViewSection(
                                    stats = currentStats,
                                    period = state.selectedPeriod,
                                    className = selectedClassName,
                                    onStudentClick = { onNavigateToStudentReport(it) },
                                    onSaveReport = { title, type, targetId, targetName, summaryText, score ->
                                        viewModel.saveReportLog(title, type, targetId, targetName, summaryText, score)
                                        Toast.makeText(context, "تم حفظ التقرير في السجل بنجاح", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                        8 -> {
                            // ==========================================
                            // 8: STUDENTS NEEDING SUPPORT
                            // ==========================================
                            item {
                                NeedsSupportReportListView(
                                    needsSupport = currentStats.needsSupport,
                                    onStudentClick = { onNavigateToStudentReport(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// TIME PERIOD SELECTOR CHIPS
// =========================================================================

@Composable
fun TimePeriodFilterChips(
    selectedPeriod: String,
    onSelectPeriod: (String) -> Unit
) {
    val periods = listOf(
        "اليوم",
        "هذا الأسبوع",
        "هذا الشهر",
        "أغسطس 2026",
        "هذا الفصل الدراسي",
        "فترة مخصصة",
        "كل الفترة"
    )

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(periods) { period ->
            val isSelected = selectedPeriod == period || (period == "فترة مخصصة" && selectedPeriod == "مخصص")
            FilterChip(
                selected = isSelected,
                onClick = { onSelectPeriod(period) },
                label = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (period == "فترة مخصصة") {
                            Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(period, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                    }
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                    selectedLabelColor = NeonCyan
                ),
                shape = RoundedCornerShape(10.dp)
            )
        }
    }
}

// =========================================================================
// COMPACT CLASS & SUBJECT FILTER CHIPS (NO SEARCH BOX, NO BIG CARD)
// =========================================================================

@Composable
fun CompactClassSubjectFilterRow(
    classes: List<ClassRoom>,
    subjects: List<String>,
    selectedClassId: String?,
    selectedSubject: String?,
    onClassSelected: (String?) -> Unit,
    onSubjectSelected: (String?) -> Unit,
    onClearFilters: () -> Unit
) {
    if (classes.isEmpty() && subjects.isEmpty()) return

    var expandedClassMenu by remember { mutableStateOf(false) }
    var expandedSubjectMenu by remember { mutableStateOf(false) }
    val hasActiveFilters = selectedClassId != null || !selectedSubject.isNullOrBlank()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Class Dropdown Chip
        if (classes.isNotEmpty()) {
            Box {
                val currentClassName = classes.find { it.id == selectedClassId }?.name ?: "جميع الفصول"
                val isFiltered = selectedClassId != null
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = if (isFiltered) PrimaryContainerTeal else SurfaceWhite,
                    border = BorderStroke(1.dp, if (isFiltered) PrimaryTeal else OutlineBorder),
                    modifier = Modifier.clickable { expandedClassMenu = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = currentClassName,
                            fontSize = 12.sp,
                            fontWeight = if (isFiltered) FontWeight.Bold else FontWeight.Medium,
                            color = if (isFiltered) PrimaryTeal else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            tint = if (isFiltered) PrimaryTeal else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = expandedClassMenu,
                    onDismissRequest = { expandedClassMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("جميع الفصول") },
                        onClick = {
                            onClassSelected(null)
                            expandedClassMenu = false
                        }
                    )
                    classes.forEach { cls ->
                        DropdownMenuItem(
                            text = { Text(cls.name) },
                            onClick = {
                                onClassSelected(cls.id)
                                expandedClassMenu = false
                            }
                        )
                    }
                }
            }
        }

        // Subject Dropdown Chip
        if (subjects.isNotEmpty()) {
            Box {
                val currentSubName = selectedSubject ?: "جميع المواد"
                val isFiltered = !selectedSubject.isNullOrBlank()
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = if (isFiltered) SecondaryContainerAmber else SurfaceWhite,
                    border = BorderStroke(1.dp, if (isFiltered) SecondaryAmber else OutlineBorder),
                    modifier = Modifier.clickable { expandedSubjectMenu = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = currentSubName,
                            fontSize = 12.sp,
                            fontWeight = if (isFiltered) FontWeight.Bold else FontWeight.Medium,
                            color = if (isFiltered) SecondaryAmber else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            tint = if (isFiltered) SecondaryAmber else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = expandedSubjectMenu,
                    onDismissRequest = { expandedSubjectMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("جميع المواد") },
                        onClick = {
                            onSubjectSelected(null)
                            expandedSubjectMenu = false
                        }
                    )
                    subjects.forEach { sub ->
                        DropdownMenuItem(
                            text = { Text(sub) },
                            onClick = {
                                onSubjectSelected(sub)
                                expandedSubjectMenu = false
                            }
                        )
                    }
                }
            }
        }

        // Clear Filters Button
        if (hasActiveFilters) {
            IconButton(
                onClick = onClearFilters,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    Icons.Default.FilterAltOff,
                    contentDescription = "مسح الفلاتر",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// =========================================================================
// REPORTS CENTER HUB VIEW (THE 7 CARDS + QUICK REPORT + SUMMARY)
// =========================================================================

@Composable
fun ReportsCenterHubView(
    stats: DashboardStats,
    state: ReportsState,
    viewModel: ReportsViewModel,
    period: String,
    className: String?,
    onOpenTab: (Int) -> Unit,
    onOpenQuickReport: () -> Unit,
    onOpenSavedReports: () -> Unit,
    onStudentReportClick: (String) -> Unit,
    onExportAcademicPdf: () -> Unit,
    onShareGeneralReport: () -> Unit
) {
    val context = LocalContext.current

    // Smart Reports Center Dialog States
    var showStudentSelectionDialog by remember { mutableStateOf(false) }
    var showRingReportDialog by remember { mutableStateOf(false) }
    var showSchoolReportDialog by remember { mutableStateOf(false) }
    var showTimePeriodDialog by remember { mutableStateOf(false) }
    var showStatisticalReportDialog by remember { mutableStateOf(false) }

    var previewTitle by remember { mutableStateOf("") }
    var previewSubtitle by remember { mutableStateOf("") }
    var showPreviewModal by remember { mutableStateOf(false) }

    val currentClass = state.classes.find { it.id == state.selectedClassId }
    val isQuranSec = currentClass == null || currentClass.name.contains("حلقة") || currentClass.name.contains("قرآن") || currentClass.name.contains("ربيعة")

    // Dialog 1: Student Selection Dialog (Strict Data Isolation, No Tawfiq/Ali)
    if (showStudentSelectionDialog) {
        StudentReportSelectionDialog(
            students = state.students,
            onDismiss = { showStudentSelectionDialog = false },
            onSelectStudent = { studentId ->
                onStudentReportClick(studentId)
            }
        )
    }

    // Dialog 2: Ring Report (حلقة ربيعة بن كعب الأسلمي)
    if (showRingReportDialog) {
        RingReportModalDialog(
            students = state.students,
            stats = stats,
            period = period,
            onDismiss = { showRingReportDialog = false },
            onPreview = {
                previewTitle = "تقرير حلقة ربيعة بن كعب الأسلمي"
                previewSubtitle = "التقرير القرآني الموثق للحلقة"
                showPreviewModal = true
            },
            onGeneratePdf = {
                ReportExportUtils.exportQuranPdf(
                    context = context,
                    period = period,
                    className = "حلقة ربيعة بن كعب الأسلمي",
                    totalAyahs = stats.totalMemorizedAyahs,
                    recitationsCount = stats.quranRecitationsCount,
                    avgScore = stats.quranRecitationAvgScore,
                    completedPlans = stats.quranCompletedPlansCount,
                    activePlans = stats.quranActivePlansCount
                )
            },
            onPrint = {
                ReportExportUtils.exportQuranPdf(
                    context = context,
                    period = period,
                    className = "حلقة ربيعة بن كعب الأسلمي",
                    totalAyahs = stats.totalMemorizedAyahs,
                    recitationsCount = stats.quranRecitationsCount,
                    avgScore = stats.quranRecitationAvgScore,
                    completedPlans = stats.quranCompletedPlansCount,
                    activePlans = stats.quranActivePlansCount
                )
            },
            onShare = {
                ReportExportUtils.shareQuranReport(
                    context = context,
                    period = period,
                    className = "حلقة ربيعة بن كعب الأسلمي",
                    totalAyahs = stats.totalMemorizedAyahs,
                    recitationsCount = stats.quranRecitationsCount,
                    avgScore = stats.quranRecitationAvgScore,
                    completedPlans = stats.quranCompletedPlansCount,
                    activePlans = stats.quranActivePlansCount
                )
            },
            onSelectAugustPeriod = {
                viewModel.updatePeriodFilter("أغسطس 2026")
                Toast.makeText(context, "تم تفعيل تقارير وسجلات شهر أغسطس 2026", Toast.LENGTH_SHORT).show()
                showRingReportDialog = false
            }
        )
    }

    // Dialog 3: School Report (المدرسة الحكومية)
    if (showSchoolReportDialog) {
        SchoolReportModalDialog(
            students = state.students,
            stats = stats,
            period = period,
            onDismiss = { showSchoolReportDialog = false },
            onPreview = {
                previewTitle = "تقرير المدرسة الحكومية"
                previewSubtitle = "تقرير أعمال طالبات المدرسة"
                showPreviewModal = true
            },
            onGeneratePdf = {
                ReportExportUtils.exportClassPdf(
                    context = context,
                    className = "المدرسة الحكومية",
                    grade = "",
                    academicYear = "1445-1446",
                    totalStudents = stats.totalStudents,
                    overallAvg = stats.overallAverage,
                    attRate = stats.attendanceRate,
                    examAvg = stats.examAvgScore,
                    assignAvg = stats.assignmentAvgScore,
                    recitationAvg = stats.quranRecitationAvgScore,
                    totalAyahs = stats.totalMemorizedAyahs,
                    studentPerformances = stats.allStudentPerformances,
                    needsSupport = stats.needsSupport
                )
            },
            onPrint = {
                ReportExportUtils.exportClassPdf(
                    context = context,
                    className = "المدرسة الحكومية",
                    grade = "",
                    academicYear = "1445-1446",
                    totalStudents = stats.totalStudents,
                    overallAvg = stats.overallAverage,
                    attRate = stats.attendanceRate,
                    examAvg = stats.examAvgScore,
                    assignAvg = stats.assignmentAvgScore,
                    recitationAvg = stats.quranRecitationAvgScore,
                    totalAyahs = stats.totalMemorizedAyahs,
                    studentPerformances = stats.allStudentPerformances,
                    needsSupport = stats.needsSupport
                )
            },
            onShare = {
                ReportExportUtils.shareClassReport(
                    context = context,
                    className = "المدرسة الحكومية",
                    grade = "",
                    academicYear = "1445-1446",
                    totalStudents = stats.totalStudents,
                    overallAvg = stats.overallAverage,
                    attRate = stats.attendanceRate,
                    examAvg = stats.examAvgScore,
                    assignAvg = stats.assignmentAvgScore,
                    recitationAvg = stats.quranRecitationAvgScore,
                    totalAyahs = stats.totalMemorizedAyahs,
                    needsSupportNames = stats.needsSupport.map { it.first.student.name }
                )
            }
        )
    }

    // Dialog 4: Time Period Dialog
    if (showTimePeriodDialog) {
        TimePeriodSelectionReportDialog(
            selectedPeriod = period,
            onDismiss = { showTimePeriodDialog = false },
            onSelectPeriod = { newPeriod ->
                viewModel.updatePeriodFilter(newPeriod)
            },
            onCustomRangeClicked = {
                viewModel.updatePeriodFilter("فترة مخصصة")
            }
        )
    }

    // Dialog 5: Statistical Report
    if (showStatisticalReportDialog) {
        StatisticalReportModalDialog(
            stats = stats,
            students = stats.allStudentPerformances,
            selectedSort = state.sortOption,
            onSelectSort = { viewModel.updateSortOption(it) },
            onDismiss = { showStatisticalReportDialog = false },
            onPreview = {
                previewTitle = "التقرير الإحصائي والترتيب"
                previewSubtitle = "إحصائيات شاملة ومؤشرات الأداء"
                showPreviewModal = true
            },
            onGeneratePdf = {
                ReportExportUtils.exportAcademicPdf(
                    context = context,
                    stats = stats,
                    period = period,
                    className = className
                )
            },
            onPrint = {
                ReportExportUtils.exportAcademicPdf(
                    context = context,
                    stats = stats,
                    period = period,
                    className = className
                )
            },
            onShare = {
                ReportExportUtils.shareGeneralReport(
                    context = context,
                    stats = stats,
                    period = period,
                    className = className
                )
            }
        )
    }

    // In-App Document Preview Modal
    if (showPreviewModal) {
        ComprehensiveReportPreviewModal(
            title = previewTitle,
            subtitle = previewSubtitle,
            stats = stats,
            studentPerformances = stats.allStudentPerformances,
            isQuranSection = isQuranSec,
            period = period,
            onDismiss = { showPreviewModal = false },
            onGeneratePdf = {
                ReportExportUtils.exportAcademicPdf(
                    context = context,
                    stats = stats,
                    period = period,
                    className = className
                )
                showPreviewModal = false
            },
            onPrint = {
                ReportExportUtils.exportAcademicPdf(
                    context = context,
                    stats = stats,
                    period = period,
                    className = className
                )
                showPreviewModal = false
            },
            onShare = {
                ReportExportUtils.shareGeneralReport(
                    context = context,
                    stats = stats,
                    period = period,
                    className = className
                )
                showPreviewModal = false
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Quick Action Hero Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                NeonBlue.copy(alpha = 0.15f),
                                NeonCyan.copy(alpha = 0.25f)
                            )
                        )
                    )
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🎯 مؤشر الأداء العام: ${stats.overallAverage.toInt()}%",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan
                        )
                        Text(
                            text = "الطلاب: ${stats.totalStudents} • الحضور: ${stats.attendanceRate.toInt()}% • النجاح: ${stats.examSuccessRate.toInt()}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onOpenQuickReport,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = Color.White)
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تقرير سريع", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 🏛️ THE 5 SMART REPORTS CENTER CARDS
        SmartReportsCenterCards(
            studentCount = stats.totalStudents,
            period = period,
            overallScore = stats.overallAverage,
            isQuranSection = isQuranSec,
            onOpenStudentReport = { showStudentSelectionDialog = true },
            onOpenRingReport = { showRingReportDialog = true },
            onOpenSchoolReport = { showSchoolReportDialog = true },
            onOpenTimeReport = { showTimePeriodDialog = true },
            onOpenStatisticalReport = { showStatisticalReportDialog = true }
        )

        // Section Title
        Text(
            text = "📂 بطاقات التقارير التفصيلية المتاحة:",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        // Reports Grid
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CompactReportLauncherCard(
                    title = "تقرير طالب تفصيلي",
                    badgeText = "${stats.totalStudents} طالب",
                    icon = Icons.Default.Person,
                    iconColor = NeonCyan,
                    gradientColors = listOf(Color(0xFF0072FF), Color(0xFF00C6FF)),
                    modifier = Modifier.weight(1f),
                    onClickView = { onOpenTab(1) }
                )
                CompactReportLauncherCard(
                    title = "تقرير الفصل الدراسي",
                    badgeText = "${stats.totalClasses} فصول",
                    icon = Icons.Default.Class,
                    iconColor = NeonBlue,
                    gradientColors = listOf(Color(0xFF4A00E0), Color(0xFF8E2DE2)),
                    modifier = Modifier.weight(1f),
                    onClickView = { onOpenTab(2) }
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CompactReportLauncherCard(
                    title = "تقرير الحضور والمواظبة",
                    badgeText = "${stats.attendanceRate.toInt()}% مواظبة",
                    icon = Icons.Default.FactCheck,
                    iconColor = SuccessGreen,
                    gradientColors = listOf(Color(0xFF11998E), Color(0xFF38EF7D)),
                    modifier = Modifier.weight(1f),
                    onClickView = { onOpenTab(3) }
                )
                CompactReportLauncherCard(
                    title = "تقرير الواجبات المدرسية",
                    badgeText = "${stats.assignmentCompletionRate.toInt()}% إنجاز",
                    icon = Icons.Default.Assignment,
                    iconColor = NeonPurple,
                    gradientColors = listOf(Color(0xFF7F00FF), Color(0xFFE100FF)),
                    modifier = Modifier.weight(1f),
                    onClickView = { onOpenTab(4) }
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CompactReportLauncherCard(
                    title = "تقرير الاختبارات والتقييمات",
                    badgeText = "${stats.examPassRate.toInt()}% نجاح",
                    icon = Icons.Default.Quiz,
                    iconColor = Color(0xFFFF9800),
                    gradientColors = listOf(Color(0xFFFF512F), Color(0xFFF09819)),
                    modifier = Modifier.weight(1f),
                    onClickView = { onOpenTab(5) }
                )
                CompactReportLauncherCard(
                    title = "تقرير القرآن الكريم والتسميع",
                    badgeText = "${stats.totalMemorizedAyahs} آية",
                    icon = Icons.Default.MenuBook,
                    iconColor = Color(0xFF00BFA5),
                    gradientColors = listOf(Color(0xFF00B4DB), Color(0xFF0083B0)),
                    modifier = Modifier.weight(1f),
                    onClickView = { onOpenTab(6) }
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CompactReportLauncherCard(
                    title = "التقرير الأكاديمي الشامل",
                    badgeText = "${stats.overallAverage.toInt()}% المعدل",
                    icon = Icons.Default.Analytics,
                    iconColor = NeonCyan,
                    gradientColors = listOf(Color(0xFF2193b0), Color(0xFF6dd5ed)),
                    modifier = Modifier.weight(1f),
                    onClickView = { onOpenTab(7) }
                )
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}


// =========================================================================
// STUDENTS REPORT LIST VIEW
// =========================================================================

@Composable
fun StudentsReportListView(
    students: List<StudentPerformance>,
    onStudentClick: (String) -> Unit,
    onSortChange: (ReportSortOption) -> Unit,
    currentSort: ReportSortOption
) {
    var expandedSortMenu by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Sort Action Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("قائمة الطلاب (${students.size} طالب)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)

            Box {
                OutlinedButton(
                    onClick = { expandedSortMenu = true },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Sort, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(currentSort.title, style = MaterialTheme.typography.labelSmall)
                }

                DropdownMenu(
                    expanded = expandedSortMenu,
                    onDismissRequest = { expandedSortMenu = false }
                ) {
                    ReportSortOption.values().forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.title) },
                            onClick = {
                                onSortChange(option)
                                expandedSortMenu = false
                            }
                        )
                    }
                }
            }
        }

        // Students Cards
        students.forEachIndexed { index, perf ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onStudentClick(perf.student.id) },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${index + 1}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(perf.student.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "${perf.className} • الحضور: ${perf.attendanceRate.toInt()}% • التسميع: ${perf.quranRecitationAvgScore.toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "${perf.compositeScore.toInt()}%",
                            fontWeight = FontWeight.Black,
                            style = MaterialTheme.typography.titleMedium,
                            color = NeonCyan
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = perf.evaluationLevel.color.copy(alpha = 0.15f)
                        ) {
                            Text(
                                perf.evaluationLevel.title,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                color = perf.evaluationLevel.color,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// STUDENTS NEEDING SUPPORT LIST VIEW
// =========================================================================

@Composable
fun NeedsSupportReportListView(
    needsSupport: List<Pair<StudentPerformance, List<String>>>,
    onStudentClick: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("⚠️ الطلاب الذين يحتاجون إلى متابعة ودعم (${needsSupport.size} طالب):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)

        if (needsSupport.isEmpty()) {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("لا توجد حالات حرجة أو طلاب يحتاجون إلى متابعة إضافية حالياً.", fontWeight = FontWeight.Bold)
                    Text("جميع الطلاب يسيرون بمستوى جيد في الحضور والواجبات والتسميع.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            needsSupport.forEach { (perf, reasons) ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onStudentClick(perf.student.id) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(perf.student.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                            Text(perf.className, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                reasons.joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            "${perf.compositeScore.toInt()}%",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CompactReportLauncherCard(
    title: String,
    badgeText: String?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    gradientColors: List<Color>,
    modifier: Modifier = Modifier,
    onClickView: () -> Unit
) {
    Card(
        modifier = modifier.clickable { onClickView() }.height(140.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp).fillMaxWidth().fillMaxHeight(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(gradientColors)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                minLines = 2,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            if (badgeText != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = iconColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = badgeText,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = iconColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
