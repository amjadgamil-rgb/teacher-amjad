package com.example.presentation.classes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.ClassRoom
import com.example.domain.model.ClassStatus
import com.example.domain.model.Student
import com.example.presentation.AppViewModelProvider
import com.example.presentation.reports.ReportExportUtils
import com.example.presentation.reports.StudentEvaluationLevel
import com.example.ui.components.PremiumCard
import com.example.ui.components.CompactSearchIconButton
import com.example.ui.components.UnifiedExpandableSearchBar
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassDetailScreen(
    classId: String,
    onNavigateBack: () -> Unit,
    onStudentClick: (String) -> Unit = {},
    onNavigateToAssignments: () -> Unit = {},
    onNavigateToExams: () -> Unit = {},
    onNavigateToAttendance: () -> Unit = {},
    onNavigateToQuran: () -> Unit = {},
    viewModel: ClassDetailViewModel = viewModel(factory = AppViewModelProvider)
) {
    val context = LocalContext.current

    LaunchedEffect(classId) {
        viewModel.loadClass(classId)
    }

    val currentClass by viewModel.currentClassRoom.collectAsState()
    val allClasses by viewModel.allClasses.collectAsState()
    val studentPerformances by viewModel.filteredStudentPerformances.collectAsState()
    val availableToAdd by viewModel.availableStudentsToAdd.collectAsState()
    val classStats by viewModel.classStats.collectAsState()
    val classAssignments by viewModel.classAssignments.collectAsState()
    val classExams by viewModel.classExams.collectAsState()
    val attendanceSummary by viewModel.classAttendanceSummary.collectAsState()
    val quranSummary by viewModel.classQuranSummary.collectAsState()
    val evolutionPoints by viewModel.evolutionPoints.collectAsState()
    val topStudents by viewModel.topStudents.collectAsState()
    val needsSupportStudents by viewModel.studentsNeedingSupport.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()

    val searchQuery by viewModel.studentSearchQuery.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("👥 الطلاب", "📊 الإحصائيات والأداء", "📝 الواجبات", "📋 الاختبارات", "⏱️ الحضور", "📖 التسميع")

    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showAddStudentDialog by remember { mutableStateOf(false) }
    var studentToTransfer by remember { mutableStateOf<Student?>(null) }
    var studentToRemove by remember { mutableStateOf<Student?>(null) }

    // Add Student to Class Dialog
    if (showAddStudentDialog) {
        AddStudentToClassDialog(
            availableStudents = availableToAdd,
            onDismiss = { showAddStudentDialog = false },
            onStudentSelected = { student ->
                viewModel.addStudentToClass(student)
                showAddStudentDialog = false
            }
        )
    }

    // Transfer Student Dialog
    if (studentToTransfer != null) {
        TransferStudentDialog(
            student = studentToTransfer!!,
            currentClassId = classId,
            allClasses = allClasses.filter { it.id != classId },
            onDismiss = { studentToTransfer = null },
            onTransfer = { targetClass ->
                viewModel.transferStudentToClass(studentToTransfer!!, targetClass)
                studentToTransfer = null
            }
        )
    }

    // Remove Student Confirmation Dialog
    if (studentToRemove != null) {
        AlertDialog(
            onDismissRequest = { studentToRemove = null },
            icon = { Icon(Icons.Default.PersonRemove, contentDescription = null, tint = WarningAmber) },
            title = { Text("إزالة الطالب من الفصل", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("هل تريد إزالة الطالب \"${studentToRemove?.name}\" من هذا الفصل؟")
                    Text(
                        "ملاحظة أمان: لن يتم حذف حساب الطالب أو درجاته أو واجباته السابقة، بل سيبقى في النظام ويصبح غير معين في هذا الفصل.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        studentToRemove?.let { viewModel.removeStudentFromClass(it) }
                        studentToRemove = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("إزالة من الفصل", color = MaterialTheme.colorScheme.onError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { studentToRemove = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Edit Class Dialog
    if (showEditDialog && currentClass != null) {
        AddEditClassDialog(
            classRoom = currentClass,
            onDismiss = { showEditDialog = false },
            onSave = { name, grade, desc, year, status ->
                viewModel.updateClass(name, grade, desc, year, status)
                showEditDialog = false
            }
        )
    }

    // Delete Class Dialog
    if (showDeleteDialog && currentClass != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("حذف الفصل الدراسي", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("هل أنت متأكد من حذف فصل \"${currentClass?.name}\"؟")
                    Text(
                        "ملاحظة هامة: الطلاب وسجلاتهم الأكاديمية وواجباتهم واختباراتهم ستبقى محفوظة بأمان في النظام.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteClass(onSuccess = onNavigateBack)
                        showDeleteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("تأكيد الحذف", color = MaterialTheme.colorScheme.onError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = currentClass?.name ?: "تفاصيل الفصل",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${currentClass?.grade ?: ""} • ${currentClass?.academicYear ?: ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    // Export / Share Menu
                    var showExportMenu by remember { mutableStateOf(false) }
                    IconButton(onClick = { showExportMenu = true }) {
                        Icon(Icons.Default.Share, contentDescription = "مشاركة / تصدير التقرير")
                    }
                    DropdownMenu(
                        expanded = showExportMenu,
                        onDismissRequest = { showExportMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("مشاركة تقرير الفصل نصياً") },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                            onClick = {
                                showExportMenu = false
                                currentClass?.let { cls ->
                                    ReportExportUtils.shareClassReport(
                                        context = context,
                                        className = cls.name,
                                        grade = cls.grade,
                                        academicYear = cls.academicYear,
                                        totalStudents = classStats.totalStudents,
                                        overallAvg = classStats.overallAverage,
                                        attRate = classStats.attendanceRate,
                                        examAvg = classStats.examAvg,
                                        assignAvg = classStats.assignmentAvg,
                                        recitationAvg = classStats.recitationAvg,
                                        totalAyahs = classStats.totalMemorizedAyahs,
                                        needsSupportNames = needsSupportStudents.map { it.student.name }
                                    )
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("تصدير تقرير الفصل PDF") },
                            leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null) },
                            onClick = {
                                showExportMenu = false
                                currentClass?.let { cls ->
                                    ReportExportUtils.exportClassPdf(
                                        context = context,
                                        className = cls.name,
                                        grade = cls.grade,
                                        academicYear = cls.academicYear,
                                        totalStudents = classStats.totalStudents,
                                        overallAvg = classStats.overallAverage,
                                        attRate = classStats.attendanceRate,
                                        examAvg = classStats.examAvg,
                                        assignAvg = classStats.assignmentAvg,
                                        recitationAvg = classStats.recitationAvg,
                                        totalAyahs = classStats.totalMemorizedAyahs
                                    )
                                }
                            }
                        )
                    }

                    // More actions menu (Edit, Toggle Status, Delete)
                    var showMoreMenu by remember { mutableStateOf(false) }
                    IconButton(onClick = { showMoreMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "خيارات إضافية")
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("تعديل بيانات الفصل") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                showEditDialog = true
                            }
                        )
                        val isActive = currentClass?.status == ClassStatus.ACTIVE
                        DropdownMenuItem(
                            text = { Text(if (isActive) "تعطيل الفصل" else "تفعيل الفصل") },
                            leadingIcon = {
                                Icon(
                                    if (isActive) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null,
                                    tint = if (isActive) WarningAmber else SuccessGreen
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                viewModel.toggleStatus()
                            }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("حذف الفصل", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                showMoreMenu = false
                                showDeleteDialog = true
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Class Overview Summary Card
                currentClass?.let { cls ->
                    ClassHeaderCard(
                        classRoom = cls,
                        stats = classStats,
                        onAddStudent = { showAddStudentDialog = true }
                    )
                }

                // Scrollable Tabs
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    edgePadding = 16.dp,
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.primary,
                    divider = { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)) }
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = {
                                Text(
                                    text = title,
                                    fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 14.sp
                                )
                            }
                        )
                    }
                }

                // Tab Content
                when (selectedTab) {
                    0 -> StudentsTabContent(
                        studentPerformances = studentPerformances,
                        searchQuery = searchQuery,
                        sortOption = sortOption,
                        onSearchChange = { viewModel.setStudentSearchQuery(it) },
                        onSortChange = { viewModel.setSortOption(it) },
                        onAddStudent = { showAddStudentDialog = true },
                        onStudentClick = onStudentClick,
                        onTransferStudent = { studentToTransfer = it },
                        onRemoveStudent = { studentToRemove = it }
                    )
                    1 -> StatisticsTabContent(
                        stats = classStats,
                        evolutionPoints = evolutionPoints,
                        needsSupport = needsSupportStudents,
                        topStudents = topStudents,
                        onStudentClick = onStudentClick
                    )
                    2 -> AssignmentsTabContent(
                        assignments = classAssignments,
                        onNavigateToAssignments = onNavigateToAssignments
                    )
                    3 -> ExamsTabContent(
                        exams = classExams,
                        onNavigateToExams = onNavigateToExams
                    )
                    4 -> AttendanceTabContent(
                        attendanceSummary = attendanceSummary,
                        onNavigateToAttendance = onNavigateToAttendance
                    )
                    5 -> QuranTabContent(
                        quranSummary = quranSummary,
                        onNavigateToQuran = onNavigateToQuran
                    )
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            error?.let {
                Snackbar(
                    modifier = Modifier
                        .padding(16.dp)
                        .align(Alignment.BottomCenter),
                    action = {
                        TextButton(onClick = { viewModel.clearError() }) {
                            Text("إغلاق", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                ) {
                    Text(it)
                }
            }
        }
    }
}

@Composable
fun ClassHeaderCard(
    classRoom: ClassRoom,
    stats: ClassOverallStats,
    onAddStudent: () -> Unit
) {
    val isActive = classRoom.status == ClassStatus.ACTIVE

    PremiumCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.School,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column {
                        Text(
                            text = classRoom.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "المعلم: ${classRoom.teacherName} • ${classRoom.grade}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Status chip & Add Student button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isActive) SuccessGreen.copy(alpha = 0.15f) else WarningAmber.copy(alpha = 0.15f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isActive) SuccessGreen.copy(alpha = 0.4f) else WarningAmber.copy(alpha = 0.4f)
                        )
                    ) {
                        Text(
                            text = if (isActive) "نشط" else "غير نشط",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isActive) SuccessGreen else WarningAmber,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    FilledTonalIconButton(
                        onClick = onAddStudent,
                        modifier = Modifier.size(36.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = "إضافة طالب", modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (classRoom.description.isNotBlank()) {
                Text(
                    text = classRoom.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            // 4 Mini Indicators Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickIndicatorItem(
                    icon = Icons.Default.Groups,
                    value = "${stats.totalStudents}",
                    label = "طالب",
                    color = NeonCyan
                )
                QuickIndicatorItem(
                    icon = Icons.Default.Analytics,
                    value = "${stats.overallAverage.toInt()}%",
                    label = "المعدل العام",
                    color = SuccessGreen
                )
                QuickIndicatorItem(
                    icon = Icons.Default.EventAvailable,
                    value = "${stats.attendanceRate.toInt()}%",
                    label = "نسبة الحضور",
                    color = NeonBlue
                )
                QuickIndicatorItem(
                    icon = Icons.Default.AutoStories,
                    value = "${stats.totalMemorizedAyahs}",
                    label = "آية محفوظة",
                    color = WarningAmber
                )
            }
        }
    }
}

@Composable
fun QuickIndicatorItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    color: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
    }
}

// ──────────────────────────────────────────────
// TAB 0: STUDENTS LIST & MANAGEMENT
// ──────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentsTabContent(
    studentPerformances: List<StudentPerformanceItem>,
    searchQuery: String,
    sortOption: ClassStudentSortOption,
    onSearchChange: (String) -> Unit,
    onSortChange: (ClassStudentSortOption) -> Unit,
    onAddStudent: () -> Unit,
    onStudentClick: (String) -> Unit,
    onTransferStudent: (Student) -> Unit,
    onRemoveStudent: (Student) -> Unit
) {
    var isSearchOpen by remember { mutableStateOf(searchQuery.isNotEmpty()) }
    var showSortMenu by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Controls Row: Action Buttons and Search Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "قائمة الطلاب (${studentPerformances.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CompactSearchIconButton(
                    onClick = { isSearchOpen = !isSearchOpen },
                    hasActiveQuery = searchQuery.isNotEmpty()
                )

                // Sort Menu Button
                IconButton(
                    onClick = { showSortMenu = true },
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "ترتيب الطلاب")
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false }
                ) {
                    ClassStudentSortOption.values().forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    option.title,
                                    fontWeight = if (sortOption == option) FontWeight.Bold else FontWeight.Normal,
                                    color = if (sortOption == option) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            trailingIcon = {
                                if (sortOption == option) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            },
                            onClick = {
                                onSortChange(option)
                                showSortMenu = false
                            }
                        )
                    }
                }

                // Add student button
                FilledTonalButton(
                    onClick = onAddStudent,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("إضافة طالب", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Expandable Search Bar (ZERO space when closed)
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            UnifiedExpandableSearchBar(
                visible = isSearchOpen,
                query = searchQuery,
                onQueryChange = onSearchChange,
                onClose = {
                    isSearchOpen = false
                    onSearchChange("")
                },
                placeholder = "بحث عن طالب بالاسم أو الرقم..."
            )
        }

        // Add student quick banner if list empty or action button
        if (studentPerformances.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.PersonOff, contentDescription = null, modifier = Modifier.size(32.dp))
                    }
                    Text(
                        if (searchQuery.isNotBlank()) "لا يوجد طلاب مطابقين للبحث" else "لا يوجد طلاب مسجلين في هذا الفصل حالياً",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        if (searchQuery.isNotBlank()) "جرب كتابة اسم آخر" else "يمكنك إضافة الطلاب المسجلين في النظام لهذا الفصل بسهولة",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (searchQuery.isBlank()) {
                        Button(
                            onClick = onAddStudent,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إضافة طالب إلى الفصل")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "الطلاب المسجلون (${studentPerformances.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(onClick = onAddStudent) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("إضافة طالب")
                        }
                    }
                }

                items(studentPerformances, key = { it.student.id }) { item ->
                    ClassStudentCard(
                        performance = item,
                        onClick = { onStudentClick(item.student.id) },
                        onTransfer = { onTransferStudent(item.student) },
                        onRemove = { onRemoveStudent(item.student) }
                    )
                }
            }
        }
    }
}

@Composable
fun ClassStudentCard(
    performance: StudentPerformanceItem,
    onClick: () -> Unit,
    onTransfer: () -> Unit,
    onRemove: () -> Unit
) {
    val student = performance.student
    var showMenu by remember { mutableStateOf(false) }

    PremiumCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Row: Avatar, Name, Level badge, 3-dots Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = student.name.take(1).ifBlank { "ط" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = student.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (student.studentNumber.isNotBlank()) "رقم: ${student.studentNumber}" else "طالب مسجل",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Evaluation Level Chip
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = performance.evaluationLevel.color.copy(alpha = 0.15f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, performance.evaluationLevel.color.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "${performance.evaluationLevel.title} (${performance.compositeScore.toInt()}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = performance.evaluationLevel.color,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                // 3 Dots Menu
                Box {
                    IconButton(onClick = { showMenu = true }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.MoreVert, contentDescription = "خيارات الطالب", modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("عرض ملف الطالب والتقرير") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("نقل إلى فصل آخر") },
                            leadingIcon = { Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = NeonCyan) },
                            onClick = {
                                showMenu = false
                                onTransfer()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("إزالة من الفصل", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.PersonRemove, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                showMenu = false
                                onRemove()
                            }
                        )
                    }
                }
            }

            // 4 Micro Metrics Grid
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    .padding(vertical = 8.dp, horizontal = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudentMicroMetric(label = "الحضور", value = "${performance.attendanceRate.toInt()}%", color = NeonBlue)
                StudentMicroMetric(label = "الاختبارات", value = "${performance.examAvg.toInt()}%", color = NeonCyan)
                StudentMicroMetric(label = "الواجبات", value = "${performance.assignmentAvg.toInt()}%", color = SuccessGreen)
                StudentMicroMetric(label = "التسميع", value = "${performance.recitationAvg.toInt()}%", color = WarningAmber)
                StudentMicroMetric(label = "الآيات", value = "${performance.memorizedAyahs}", color = MaterialTheme.colorScheme.primary)
            }

            // Follow-up alerts if any
            if (performance.followUpReasons.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(14.dp))
                    Text(
                        text = performance.followUpReasons.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = WarningAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun StudentMicroMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
    }
}

// ──────────────────────────────────────────────
// TAB 1: STATISTICS & EVOLUTION CHART
// ──────────────────────────────────────────────

@Composable
fun StatisticsTabContent(
    stats: ClassOverallStats,
    evolutionPoints: List<Pair<String, Float>>,
    needsSupport: List<StudentPerformanceItem>,
    topStudents: List<StudentPerformanceItem>,
    onStudentClick: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "📊 المؤشرات الأكاديمية والتحصيلية للفصل",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // 8 Metric Cards Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricStatCard(
                        modifier = Modifier.weight(1f),
                        title = "المعدل العام للفصل",
                        value = "${stats.overallAverage.toInt()}%",
                        subtitle = "وزن تراكمي موزون",
                        icon = Icons.Default.Analytics,
                        tint = SuccessGreen
                    )
                    MetricStatCard(
                        modifier = Modifier.weight(1f),
                        title = "نسبة الحضور والمواظبة",
                        value = "${stats.attendanceRate.toInt()}%",
                        subtitle = "حضور الطلاب الإجمالي",
                        icon = Icons.Default.EventAvailable,
                        tint = NeonBlue
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricStatCard(
                        modifier = Modifier.weight(1f),
                        title = "متوسط الاختبارات (40%)",
                        value = "${stats.examAvg.toInt()}%",
                        subtitle = "نتائج الامتحانات المسجلة",
                        icon = Icons.Default.Quiz,
                        tint = NeonCyan
                    )
                    MetricStatCard(
                        modifier = Modifier.weight(1f),
                        title = "متوسط الواجبات (25%)",
                        value = "${stats.assignmentAvg.toInt()}%",
                        subtitle = "درجات الواجبات المسلمة",
                        icon = Icons.Default.Assignment,
                        tint = WarningAmber
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricStatCard(
                        modifier = Modifier.weight(1f),
                        title = "متوسط التسميع (25%)",
                        value = "${stats.recitationAvg.toInt()}%",
                        subtitle = "إتقان وأحكام التلاوة",
                        icon = Icons.Default.AutoStories,
                        tint = SuccessGreen
                    )
                    MetricStatCard(
                        modifier = Modifier.weight(1f),
                        title = "إجمالي الآيات المحفوظة",
                        value = "${stats.totalMemorizedAyahs}",
                        subtitle = "آية تم حفظها وتسميعها",
                        icon = Icons.Default.MenuBook,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Performance Evolution Chart
        item {
            PremiumCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "📈 تطور أداء الفصل مع الزمن",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (evolutionPoints.isNotEmpty()) {
                            Text(
                                "آخر ${evolutionPoints.size} محطات تقييم",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (evolutionPoints.size >= 2) {
                        PerformanceLineChart(
                            points = evolutionPoints,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "ستظهر منحنيات التطور الأكاديمي تلقائياً بعد إضافة درجات الاختبارات والتسميع",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Needs Support Section
        if (needsSupport.isNotEmpty()) {
            item {
                PremiumCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = WarningAmber)
                            Text(
                                "⚠️ طلاب يحتاجون إلى متابعة ودعم (${needsSupport.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = WarningAmber
                            )
                        }

                        needsSupport.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                    .clickable { onStudentClick(item.student.id) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.student.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        item.followUpReasons.joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WarningAmber
                                    )
                                }
                                Text(
                                    "${item.compositeScore.toInt()}%",
                                    fontWeight = FontWeight.Bold,
                                    color = item.evaluationLevel.color
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Performing Students
        if (topStudents.isNotEmpty()) {
            item {
                PremiumCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = Color(0xFFFFD700))
                            Text(
                                "🏆 لوحة شرف المتفوقين في الفصل",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        topStudents.forEachIndexed { index, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                    .clickable { onStudentClick(item.student.id) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        "#${index + 1}",
                                        fontWeight = FontWeight.Bold,
                                        color = if (index == 0) Color(0xFFFFD700) else NeonCyan
                                    )
                                    Text(item.student.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                }
                                Text(
                                    "${item.compositeScore.toInt()}% (${item.evaluationLevel.title})",
                                    fontWeight = FontWeight.Bold,
                                    color = SuccessGreen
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
fun MetricStatCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color
) {
    PremiumCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = tint)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        }
    }
}

@Composable
fun PerformanceLineChart(
    points: List<Pair<String, Float>>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.padding(vertical = 12.dp, horizontal = 8.dp)) {
        val width = size.width
        val height = size.height

        if (points.size < 2) return@Canvas

        val maxVal = 100f
        val minVal = 0f
        val range = maxVal - minVal

        val stepX = width / (points.size - 1)
        val coordinates = points.mapIndexed { index, pair ->
            val x = index * stepX
            val normalizedY = (pair.second - minVal) / range
            val y = height - (normalizedY * height)
            Offset(x, y)
        }

        // Draw connecting line
        val path = Path().apply {
            moveTo(coordinates.first().x, coordinates.first().y)
            for (i in 1 until coordinates.size) {
                lineTo(coordinates[i].x, coordinates[i].y)
            }
        }

        drawPath(
            path = path,
            color = Color(0xFF0F766E),
            style = Stroke(width = 3.dp.toPx())
        )

        // Draw points & labels
        coordinates.forEachIndexed { i, offset ->
            drawCircle(
                color = Color(0xFF0F766E),
                radius = 5.dp.toPx(),
                center = offset
            )
            drawCircle(
                color = Color.White,
                radius = 2.5.dp.toPx(),
                center = offset
            )

            // Draw Score Text
            val text = "${points[i].second.toInt()}%"
            drawContext.canvas.nativeCanvas.drawText(
                text,
                offset.x,
                offset.y - 12f,
                android.graphics.Paint().apply {
                    color = 0xFF0F172A.toInt()
                    textSize = 28f
                    textAlign = android.graphics.Paint.Align.CENTER
                    isAntiAlias = true
                }
            )

            // Draw Date Label below
            val dateLabel = points[i].first
            drawContext.canvas.nativeCanvas.drawText(
                dateLabel,
                offset.x,
                height + 30f,
                android.graphics.Paint().apply {
                    color = 0xFF64748B.toInt()
                    textSize = 24f
                    textAlign = android.graphics.Paint.Align.CENTER
                    isAntiAlias = true
                }
            )
        }
    }
}

// ──────────────────────────────────────────────
// TAB 2: ASSIGNMENTS
// ──────────────────────────────────────────────

@Composable
fun AssignmentsTabContent(
    assignments: List<ClassAssignmentItem>,
    onNavigateToAssignments: () -> Unit
) {
    if (assignments.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Default.Assignment, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("لا توجد واجبات لهذا الفصل حتى الآن", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Button(onClick = onNavigateToAssignments, shape = RoundedCornerShape(12.dp)) {
                    Text("إدارة وإنشاء الواجبات")
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("واجبات الفصل (${assignments.size})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = onNavigateToAssignments) {
                        Text("فتح قسم الواجبات")
                    }
                }
            }

            items(assignments) { item ->
                PremiumCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.assignment.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "المادة: ${item.assignment.subject.ifBlank { "عام" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (item.assignment.description.isNotBlank()) {
                            Text(
                                item.assignment.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "التسليم: ${item.submittedCount} من ${item.totalClassStudents}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = SuccessGreen
                            )
                            if (item.avgScore > 0) {
                                Text(
                                    "متوسط الدرجات: ${item.avgScore.toInt()}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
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

// ──────────────────────────────────────────────
// TAB 3: EXAMS
// ──────────────────────────────────────────────

@Composable
fun ExamsTabContent(
    exams: List<ClassExamItem>,
    onNavigateToExams: () -> Unit
) {
    if (exams.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("لا توجد اختبارات مجدولة لهذا الفصل", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Button(onClick = onNavigateToExams, shape = RoundedCornerShape(12.dp)) {
                    Text("إدارة وإنشاء الاختبارات")
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("اختبارات الفصل (${exams.size})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = onNavigateToExams) {
                        Text("فتح قسم الاختبارات")
                    }
                }
            }

            items(exams) { item ->
                PremiumCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.exam.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "المادة: ${item.exam.subject.ifBlank { "عام" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            "الدرجة الكاملة: ${if (item.exam.totalScore > 0) item.exam.totalScore else item.exam.maxScore} درجة • المدة: ${item.exam.durationMinutes} دقيقة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "المشاركون: ${item.participantsCount} طالب",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan
                            )
                            if (item.avgScore > 0) {
                                Text(
                                    "متوسط درجات الطلاب: ${item.avgScore.toInt()}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SuccessGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ──────────────────────────────────────────────
// TAB 4: ATTENDANCE
// ──────────────────────────────────────────────

@Composable
fun AttendanceTabContent(
    attendanceSummary: ClassAttendanceSummary,
    onNavigateToAttendance: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            PremiumCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("⏱️ ملخص حضور اليوم للفصل", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${attendanceSummary.todayPresent}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = SuccessGreen)
                            Text("حضور", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${attendanceSummary.todayAbsent}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                            Text("غياب", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${attendanceSummary.todayLate}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = WarningAmber)
                            Text("تأخر", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${attendanceSummary.todayExcused}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = NeonCyan)
                            Text("استئذان", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "نسبة الحضور العامة للفصل: ${attendanceSummary.overallAttendanceRate.toInt()}%",
                            fontWeight = FontWeight.Bold,
                            color = NeonBlue
                        )
                        Button(onClick = onNavigateToAttendance, shape = RoundedCornerShape(10.dp)) {
                            Text("تسجيل / تعديل الحضور")
                        }
                    }
                }
            }
        }
    }
}

// ──────────────────────────────────────────────
// TAB 5: QURAN
// ──────────────────────────────────────────────

@Composable
fun QuranTabContent(
    quranSummary: ClassQuranSummary,
    onNavigateToQuran: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            PremiumCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("📖 القرآن الكريم والتسميع للفصل", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${quranSummary.totalRecitationsCount}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = NeonCyan)
                            Text("جلسات تسميع", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${quranSummary.avgRecitationScore.toInt()}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = SuccessGreen)
                            Text("متوسط الدرجات", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${quranSummary.totalMemorizedAyahs}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = WarningAmber)
                            Text("آية محفوظة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (quranSummary.studentsNeedingReviewCount > 0)
                                "⚠️ ${quranSummary.studentsNeedingReviewCount} طلاب يحتاجون مراجعة وتثبيت"
                            else
                                "✨ إتقان وحفظ متميز لطلاب الفصل",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (quranSummary.studentsNeedingReviewCount > 0) WarningAmber else SuccessGreen
                        )
                        Button(onClick = onNavigateToQuran, shape = RoundedCornerShape(10.dp)) {
                            Text("فتح قسم القرآن")
                        }
                    }
                }
            }
        }
    }
}

// ──────────────────────────────────────────────
// DIALOGS: ADD STUDENT, TRANSFER STUDENT
// ──────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddStudentToClassDialog(
    availableStudents: List<Student>,
    onDismiss: () -> Unit,
    onStudentSelected: (Student) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filtered = availableStudents.filter {
        searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true) || it.studentNumber.contains(searchQuery)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("إضافة طالب إلى الفصل", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "اختر طالباً مسجلاً في النظام لتعيينه في هذا الفصل:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("بحث عن طالب...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (availableStudents.isEmpty()) "جميع طلابك معينون في هذا الفصل بالفعل" else "لا يوجد طلاب مطابقون لبحثك",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered) { student ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .clickable { onStudentSelected(student) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(student.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        if (student.classRoom.isNotBlank()) "الفصل الحالي: ${student.classRoom}" else "غير معين في فصل",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(Icons.Default.AddCircle, contentDescription = "إضافة", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
fun TransferStudentDialog(
    student: Student,
    currentClassId: String,
    allClasses: List<ClassRoom>,
    onDismiss: () -> Unit,
    onTransfer: (ClassRoom) -> Unit
) {
    var selectedTargetClass by remember { mutableStateOf<ClassRoom?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = NeonCyan)
                Text("نقل الطالب لفصل آخر", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 350.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "اختر الفصل المستهدف لنقل الطالب \"${student.name}\":",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "ملاحظة: سيتم نقل الطالب مع الاحتفاظ بكامل درجاته وسجلاته الأكاديمية.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (allClasses.isEmpty()) {
                    Text(
                        "لا توجد فصول أخرى متاحة. يرجى إنشاء فصل جديد أولاً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarningAmber
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(allClasses) { cls ->
                            val isSelected = selectedTargetClass?.id == cls.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer 
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    )
                                    .clickable { selectedTargetClass = cls }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        cls.name,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        "${cls.grade} • ${cls.studentCount} طالب",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    selectedTargetClass?.let { onTransfer(it) }
                },
                enabled = selectedTargetClass != null,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("تأكيد النقل")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}
