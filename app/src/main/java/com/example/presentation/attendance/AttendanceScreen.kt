package com.example.presentation.attendance

import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.Student
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.CompactSearchIconButton
import com.example.ui.components.ShimmerListLoading
import com.example.ui.components.SyncStatusBottomSheet
import com.example.ui.components.UnifiedExpandableSearchBar
import com.example.ui.components.rememberHapticPerformer
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoContainer
import com.example.ui.theme.OutlineBorder
import com.example.ui.theme.PrimaryContainerTeal
import com.example.ui.theme.PrimaryTeal
import com.example.ui.theme.SecondaryAmber
import com.example.ui.theme.SecondaryContainerAmber
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer
import com.example.util.DateFormatters
import kotlinx.coroutines.launch
import java.util.Date

private val ExcusedBlue = InfoBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceScreen(
    viewModel: AttendanceViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToReports: () -> Unit
) {
    val context = LocalContext.current
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val selectedClassId by viewModel.selectedClassId.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val students by viewModel.studentsInClass.collectAsStateWithLifecycle()
    val filteredStudents by viewModel.filteredStudents.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val attendanceMap by viewModel.attendanceMap.collectAsStateWithLifecycle()
    val notesMap by viewModel.notesMap.collectAsStateWithLifecycle()
    val isRecordedForDate by viewModel.isRecordedForDate.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val saveSuccess by viewModel.saveSuccess.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val summaryStats by viewModel.summaryStats.collectAsStateWithLifecycle()
    val studentHistoricalStats by viewModel.studentHistoricalStats.collectAsStateWithLifecycle()
    val studentsNeedingAttention by viewModel.studentsNeedingAttention.collectAsStateWithLifecycle()

    val syncState by if (com.example.presentation.AppContainer.isInitialized) {
        com.example.presentation.AppContainer.syncManager.syncState.collectAsStateWithLifecycle()
    } else {
        remember { mutableStateOf(null) }
    }
    val isOnlineState = syncState?.isOnline ?: true

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val haptic = rememberHapticPerformer()
    var showDatePicker by remember { mutableStateOf(false) }
    var showFilterAndToolsDialog by remember { mutableStateOf(false) }
    var isSearchExpanded by remember { mutableStateOf(false) }
    var showAttentionSection by remember { mutableStateOf(false) }
    var showSyncSheet by remember { mutableStateOf(false) }
    var showClassPickerSheet by remember { mutableStateOf(false) }

    // Status Filter (الكل, حاضر, غائب, متأخر, بعذر)
    var selectedStatusFilter by remember { mutableStateOf<AttendanceStatus?>(null) }

    // Student Note BottomSheet
    var activeNoteStudent by remember { mutableStateOf<Student?>(null) }

    val displayedStudents = remember(filteredStudents, attendanceMap, selectedStatusFilter) {
        val unique = filteredStudents.distinctBy { it.name.trim() }.sortedBy { it.studentNumber }
        if (selectedStatusFilter == null) {
            unique
        } else {
            unique.filter { student ->
                val status = attendanceMap[student.id] ?: AttendanceStatus.PRESENT
                status == selectedStatusFilter
            }
        }
    }

    LaunchedEffect(saveSuccess) {
        if (saveSuccess) {
            snackbarHostState.showSnackbar("تم حفظ حضور الفصل بنجاح ✓")
            viewModel.resetSaveSuccess()
        }
    }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    val selectedClass = classes.find { it.id == selectedClassId }
    val selectedClassName = selectedClass?.name ?: "اختر الفصل"
    val selectedDateFormatted = remember(selectedDate) {
        viewModel.formatArabicDate(selectedDate)
    }

    // Date Picker Dialog
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateFormatters.parseIso(selectedDate)?.time ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        viewModel.selectDate(DateFormatters.formatIso(Date(millis)))
                    }
                    showDatePicker = false
                }) {
                    Text("تأكيد", color = PrimaryTeal, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("إلغاء", color = TextSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Class Picker ModalBottomSheet (24dp top corners)
    if (showClassPickerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showClassPickerSheet = false },
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            containerColor = SurfaceWhite,
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "اختر الفصل أو الحلقة",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                classes.forEach { cls ->
                    val isSelected = cls.id == selectedClassId
                    Surface(
                        onClick = {
                            viewModel.selectClass(cls.id)
                            showClassPickerSheet = false
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) PrimaryContainerTeal else BackgroundLight,
                        border = BorderStroke(1.dp, if (isSelected) PrimaryTeal else OutlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.School,
                                    contentDescription = null,
                                    tint = if (isSelected) PrimaryTeal else TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = cls.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) PrimaryTeal else TextPrimary
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = PrimaryTeal,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Student Note ModalBottomSheet
    activeNoteStudent?.let { student ->
        val currentNote = notesMap[student.id] ?: ""
        StudentNoteDialog(
            studentName = student.name,
            initialNote = currentNote,
            onDismiss = { activeNoteStudent = null },
            onSaveNote = { newNote ->
                viewModel.updateNote(student.id, newNote)
                activeNoteStudent = null
            }
        )
    }

    // Filter & Bulk Actions ModalBottomSheet (24dp top corners)
    if (showFilterAndToolsDialog) {
        ModalBottomSheet(
            onDismissRequest = { showFilterAndToolsDialog = false },
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            containerColor = SurfaceWhite,
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PrimaryContainerTeal,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Tune, contentDescription = null, tint = PrimaryTeal)
                        }
                    }
                    Column {
                        Text(
                            text = "الفلترة والإجراءات السريعة",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "تحكم سريع بحالة جميع طلاب الفصل",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                HorizontalDivider(color = OutlineBorder)

                Text(
                    text = "تحديد جماعي سريع",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            haptic.tap()
                            val prevSnapshot = attendanceMap.toMap()
                            viewModel.markAll(AttendanceStatus.PRESENT)
                            showFilterAndToolsDialog = false
                            coroutineScope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                val res = snackbarHostState.showSnackbar(
                                    message = "تم تعيين جميع الطلاب كـ حاضر",
                                    actionLabel = "تراجع",
                                    duration = SnackbarDuration.Short
                                )
                                if (res == SnackbarResult.ActionPerformed) {
                                    haptic.tap()
                                    prevSnapshot.forEach { (sid, st) ->
                                        viewModel.updateStudentAttendance(sid, st)
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.White),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حاضر للكل", style = MaterialTheme.typography.labelLarge)
                    }

                    Button(
                        onClick = {
                            haptic.warning()
                            val prevSnapshot = attendanceMap.toMap()
                            viewModel.markAll(AttendanceStatus.ABSENT)
                            showFilterAndToolsDialog = false
                            coroutineScope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                val res = snackbarHostState.showSnackbar(
                                    message = "تم تعيين جميع الطلاب كـ غائب",
                                    actionLabel = "تراجع",
                                    duration = SnackbarDuration.Short
                                )
                                if (res == SnackbarResult.ActionPerformed) {
                                    haptic.tap()
                                    prevSnapshot.forEach { (sid, st) ->
                                        viewModel.updateStudentAttendance(sid, st)
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("غائب للكل", style = MaterialTheme.typography.labelLarge)
                    }
                }

                OutlinedButton(
                    onClick = {
                        haptic.tap()
                        viewModel.markRemaining(AttendanceStatus.PRESENT)
                        showFilterAndToolsDialog = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, OutlineBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                ) {
                    Icon(Icons.Default.PlaylistAddCheck, contentDescription = null, tint = PrimaryTeal, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تعيين غير المسجلين كـ حاضر", style = MaterialTheme.typography.labelLarge)
                }

                HorizontalDivider(color = OutlineBorder)

                Text(
                    text = "ترتيب قائمة الطلاب",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AttendanceSortOption.values().forEach { option ->
                        val selected = option == sortOption
                        Surface(
                            onClick = {
                                viewModel.setSortOption(option)
                                showFilterAndToolsDialog = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) PrimaryContainerTeal else BackgroundLight,
                            border = BorderStroke(1.dp, if (selected) PrimaryTeal else OutlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = {
                                        viewModel.setSortOption(option)
                                        showFilterAndToolsDialog = false
                                    },
                                    colors = RadioButtonDefaults.colors(selectedColor = PrimaryTeal)
                                )
                                Text(
                                    text = option.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) PrimaryTeal else TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSyncSheet) {
        SyncStatusBottomSheet(onDismissRequest = { showSyncSheet = false })
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("attendance-daily-screen"),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Column(modifier = Modifier.background(SurfaceWhite)) {
                    TopAppBar(
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        title = {
                            Column(
                                modifier = Modifier
                                    .clickable { showSyncSheet = true }
                                    .padding(vertical = 2.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "تسجيل الحضور",
                                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                                    color = TextPrimary,
                                    maxLines = 1
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .background(
                                                color = if (isOnlineState) SuccessGreen else SecondaryAmber,
                                                shape = CircleShape
                                            )
                                    )
                                    Text(
                                        text = if (isOnlineState) "متصل ومزامن" else "وضع غير متصل",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isOnlineState) SuccessGreen else SecondaryAmber,
                                        maxLines = 1
                                    )
                                }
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
                            IconButton(
                                onClick = {
                                    val shareText = viewModel.getShareableSummary()
                                    val sendIntent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                        type = "text/plain"
                                    }
                                    val shareIntent = Intent.createChooser(sendIntent, "مشاركة تقرير الحضور")
                                    context.startActivity(shareIntent)
                                }
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "مشاركة التقرير", tint = TextSecondary)
                            }
                            IconButton(onClick = onNavigateToHistory) {
                                Icon(Icons.Default.History, contentDescription = "سجل الحضور", tint = TextSecondary)
                            }
                            IconButton(onClick = onNavigateToReports) {
                                Icon(Icons.Default.BarChart, contentDescription = "التقارير", tint = PrimaryTeal)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = SurfaceWhite,
                            titleContentColor = TextPrimary
                        )
                    )
                    HorizontalDivider(thickness = 1.dp, color = OutlineBorder)
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (students.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = SurfaceWhite,
                        shadowElevation = 0.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(thickness = 1.dp, color = OutlineBorder)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        haptic.confirm()
                                        viewModel.saveAttendance()
                                    },
                                    enabled = !isSaving && !isLoading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("save_attendance_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PrimaryTeal,
                                        contentColor = Color.White
                                    )
                                ) {
                                    if (isSaving) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "جاري الحفظ...",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    } else {
                                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isRecordedForDate) "حفظ التعديلات (${students.size} طالب)" else "حفظ الحضور (${students.size} طالب)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            containerColor = BackgroundLight
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                var showSmartQrDialog by remember { mutableStateOf(false) }
                if (showSmartQrDialog) {
                    SmartQrAttendanceDialog(
                        students = students,
                        attendanceMap = attendanceMap,
                        onMarkPresent = { studentId ->
                            viewModel.updateStudentAttendance(studentId, AttendanceStatus.PRESENT)
                        },
                        onDismiss = { showSmartQrDialog = false }
                    )
                }

                // ==============================================================
                // BENTO TOP CONTROLS CARD (Class + Date combined neatly)
                // ==============================================================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, OutlineBorder),
                        shadowElevation = 0.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Class Selector Row (opens clean ModalBottomSheet)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showClassPickerSheet = true }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(PrimaryContainerTeal),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.School,
                                            contentDescription = null,
                                            tint = PrimaryTeal,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "الفصل / الحلقة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                        Text(
                                            text = selectedClassName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Icon(
                                    Icons.Default.KeyboardArrowDown,
                                    contentDescription = "تغيير الفصل",
                                    tint = PrimaryTeal,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            HorizontalDivider(thickness = 1.dp, color = OutlineBorder)

                            // Date Navigation Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { viewModel.goToPreviousDay() },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "اليوم السابق",
                                        tint = TextPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50.dp))
                                        .background(SurfaceSubtle)
                                        .clickable { showDatePicker = true }
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.CalendarToday,
                                        contentDescription = null,
                                        tint = PrimaryTeal,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = selectedDateFormatted,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                IconButton(
                                    onClick = { viewModel.goToNextDay() },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "اليوم التالي",
                                        tint = TextPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Action Row: Students Count + Compact Action Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "الطلاب",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = PrimaryContainerTeal
                            ) {
                                Text(
                                    text = "${displayedStudents.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryTeal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CompactSearchIconButton(
                                onClick = {
                                    isSearchExpanded = !isSearchExpanded
                                    if (!isSearchExpanded) viewModel.setSearchQuery("")
                                },
                                hasActiveQuery = searchQuery.isNotEmpty()
                            )

                            Surface(
                                onClick = { showSmartQrDialog = true },
                                shape = RoundedCornerShape(50.dp),
                                color = PrimaryContainerTeal,
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("smart_qr_attendance_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = PrimaryTeal, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = "QR ذكي",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryTeal,
                                        maxLines = 1
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    com.example.util.ExcelCsvExportImportManager.exportDailyAttendanceCsv(
                                        context = context,
                                        className = selectedClassName,
                                        date = selectedDateFormatted,
                                        students = displayedStudents,
                                        attendanceMap = attendanceMap,
                                        notesMap = notesMap
                                    )
                                },
                                shape = RoundedCornerShape(50.dp),
                                color = SuccessContainer,
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("export_attendance_excel_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.TableView, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = "Excel",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = SuccessGreen,
                                        maxLines = 1
                                    )
                                }
                            }

                            Surface(
                                onClick = { showFilterAndToolsDialog = true },
                                shape = RoundedCornerShape(50.dp),
                                color = SurfaceWhite,
                                border = BorderStroke(1.dp, OutlineBorder),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Tune, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = "خيارات",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // 50dp Capsule Status Filter Strip
                    if (students.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val quickFilters = listOf(
                                Triple(null, "الكل (${students.size})", PrimaryTeal),
                                Triple(AttendanceStatus.PRESENT, "حاضر (${summaryStats.presentCount})", SuccessGreen),
                                Triple(AttendanceStatus.ABSENT, "غائب (${summaryStats.absentCount})", ErrorRed),
                                Triple(AttendanceStatus.LATE, "متأخر (${summaryStats.lateCount})", WarningAmber),
                                Triple(AttendanceStatus.EXCUSED, "بعذر (${summaryStats.excusedCount})", ExcusedBlue)
                            )
                            quickFilters.forEach { (statusOption, labelText, chipColor) ->
                                val isSelected = selectedStatusFilter == statusOption
                                Surface(
                                    onClick = {
                                        selectedStatusFilter = if (selectedStatusFilter == statusOption) null else statusOption
                                    },
                                    shape = RoundedCornerShape(50.dp),
                                    color = if (isSelected) chipColor else SurfaceWhite,
                                    border = BorderStroke(1.dp, if (isSelected) chipColor else OutlineBorder),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        Text(
                                            text = labelText,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) Color.White else TextSecondary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    UnifiedExpandableSearchBar(
                        visible = isSearchExpanded,
                        query = searchQuery,
                        onQueryChange = { viewModel.setSearchQuery(it) },
                        onClose = {
                            isSearchExpanded = false
                            viewModel.setSearchQuery("")
                        },
                        placeholder = "ابحث باسم الطالب أو الرقم..."
                    )
                }

                // ==============================================================
                // STUDENTS BENTO LIST (with Shimmer & Pull-to-Refresh)
                // ==============================================================
                if (isLoading && students.isEmpty()) {
                    ShimmerListLoading(
                        itemCount = 6,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                } else if (students.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = SurfaceSubtle,
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.PeopleOutline, contentDescription = null, modifier = Modifier.size(32.dp), tint = TextSecondary)
                                }
                            }
                            Text("لا يوجد طلاب في هذا الفصل", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                "يرجى اختيار فصل آخر أو تهيئة بيانات الفصول والطلاب الافتراضية للبدء فوراً",
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                color = TextSecondary
                            )

                            Button(
                                onClick = { viewModel.seedRabiahCircle(context) },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                modifier = Modifier.testTag("button_seed_rabiah_attendance")
                            ) {
                                Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("حقن حلقة ربيعة بن كعب (7 طلاب)", fontWeight = FontWeight.Bold)
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.seedDemoData() },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, OutlineBorder)
                                ) {
                                    Icon(Icons.Default.DatasetLinked, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryTeal)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("تهيئة فصول تجريبية", color = TextPrimary)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.loadData() },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, OutlineBorder)
                                ) {
                                    Text("إعادة المحاولة", color = TextPrimary)
                                }
                            }
                        }
                    }
                } else if (displayedStudents.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(Icons.Default.SearchOff, contentDescription = null, modifier = Modifier.size(48.dp), tint = TextSecondary)
                            Text("لا توجد نتائج تطابق التصفية", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            TextButton(onClick = {
                                selectedStatusFilter = null
                                viewModel.setSearchQuery("")
                            }) {
                                Text("عرض جميع الطلاب", color = PrimaryTeal, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    PullToRefreshBox(
                        isRefreshing = isLoading,
                        onRefresh = {
                            haptic.tap()
                            viewModel.loadData()
                        },
                        modifier = Modifier.fillMaxSize()
                    ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("students_attendance_list"),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(
                            displayedStudents,
                            key = { _, student -> student.id.ifBlank { student.name.trim() } },
                            contentType = { _, _ -> "open_student_attendance_row" }
                        ) { index, student ->
                            val status = attendanceMap[student.id] ?: AttendanceStatus.PRESENT
                            val note = notesMap[student.id] ?: ""

                            OpenStudentAttendanceRow(
                                index = index + 1,
                                student = student,
                                currentStatus = status,
                                onStatusSelected = { newStatus ->
                                    if (newStatus != status) {
                                        val previousStatus = status
                                        haptic.tap()
                                        viewModel.updateStudentAttendance(student.id, newStatus)
                                        if (newStatus == AttendanceStatus.ABSENT || newStatus == AttendanceStatus.LATE) {
                                            val label = if (newStatus == AttendanceStatus.ABSENT) "غائب" else "متأخر"
                                            coroutineScope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                val result = snackbarHostState.showSnackbar(
                                                    message = "تم تسجيل ${student.name} كـ $label",
                                                    actionLabel = "تراجع",
                                                    duration = SnackbarDuration.Short
                                                )
                                                if (result == SnackbarResult.ActionPerformed) {
                                                    haptic.tap()
                                                    viewModel.updateStudentAttendance(student.id, previousStatus)
                                                }
                                            }
                                        }
                                    }
                                },
                                note = note,
                                onOpenNote = { activeNoteStudent = student },
                                onNotifyParentAbsence = {
                                    SmartAttendanceHelper.sendWhatsAppAbsenceAlert(
                                        context = context,
                                        student = student,
                                        dateFormatted = selectedDateFormatted,
                                        absenceSummary = note
                                    )
                                }
                            )
                        }

                        // Summary Bento Card
                        item {
                            AttendanceSummaryCard(
                                summaryStats = summaryStats,
                                isRecordedForDate = isRecordedForDate
                            )
                        }

                        // Absenteeism Radar Card
                        if (studentsNeedingAttention.isNotEmpty()) {
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = ErrorContainer.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.25f))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { showAttentionSection = !showAttentionSection },
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    Icons.Default.WarningAmber,
                                                    contentDescription = null,
                                                    tint = ErrorRed,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "رادار الغياب المتكرر وتنبيه ولي الأمر (${studentsNeedingAttention.size})",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = ErrorRed,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(
                                                if (showAttentionSection) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = null,
                                                tint = ErrorRed
                                            )
                                        }

                                        AnimatedVisibility(visible = showAttentionSection) {
                                            Column(
                                                modifier = Modifier.padding(top = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                studentsNeedingAttention.forEach { item ->
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = SurfaceWhite,
                                                        border = BorderStroke(1.dp, OutlineBorder),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = item.student.name,
                                                                    style = MaterialTheme.typography.bodyMedium,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    color = TextPrimary,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                Text(
                                                                    text = item.reason,
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    color = ErrorRed
                                                                )
                                                            }

                                                            Surface(
                                                                shape = RoundedCornerShape(50.dp),
                                                                color = SuccessContainer,
                                                                modifier = Modifier.clickable {
                                                                    SmartAttendanceHelper.sendWhatsAppAbsenceAlert(
                                                                        context = context,
                                                                        student = item.student,
                                                                        dateFormatted = selectedDateFormatted,
                                                                        absenceSummary = item.reason
                                                                    )
                                                                }
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                                ) {
                                                                    Icon(
                                                                        Icons.Default.Send,
                                                                        contentDescription = "تنبيه ولي الأمر",
                                                                        tint = SuccessGreen,
                                                                        modifier = Modifier.size(13.dp)
                                                                    )
                                                                    Text(
                                                                        text = "واتساب",
                                                                        color = SuccessGreen,
                                                                        style = MaterialTheme.typography.labelMedium,
                                                                        fontWeight = FontWeight.Bold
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
                        }
                    }
                    }
                }
            }
        }
    }
}

/**
 * Clean Material 3 + Bento UI Student Attendance Card:
 * White surface (#FFFFFF), 16.dp radius, 1.dp #E2E8F0 border, zero clutter,
 * spacious full student name row + 4 full-width 50.dp capsule status buttons.
 */
@Composable
fun OpenStudentAttendanceRow(
    index: Int,
    student: Student,
    currentStatus: AttendanceStatus?,
    onStatusSelected: (AttendanceStatus) -> Unit,
    note: String = "",
    onOpenNote: (() -> Unit)? = null,
    onNotifyParentAbsence: (() -> Unit)? = null
) {
    val (statusAccentColor, statusSoftBg) = when (currentStatus) {
        AttendanceStatus.PRESENT -> SuccessGreen to SuccessContainer
        AttendanceStatus.ABSENT -> ErrorRed to ErrorContainer
        AttendanceStatus.LATE -> WarningAmber to WarningContainer
        AttendanceStatus.EXCUSED -> ExcusedBlue to InfoContainer
        null -> TextSecondary to SurfaceSubtle
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_row_${student.id}"),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(statusSoftBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$index",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = statusAccentColor
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = student.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (student.studentNumber.isNotBlank()) {
                            Text(
                                text = "رقم الطالب: ${student.studentNumber}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (onOpenNote != null) {
                        Surface(
                            onClick = onOpenNote,
                            shape = RoundedCornerShape(10.dp),
                            color = if (note.isNotBlank()) PrimaryContainerTeal else BackgroundLight,
                            border = BorderStroke(1.dp, if (note.isNotBlank()) PrimaryTeal else OutlineBorder),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (note.isNotBlank()) Icons.Default.EditNote else Icons.Outlined.NoteAdd,
                                    contentDescription = "ملاحظة",
                                    tint = if (note.isNotBlank()) PrimaryTeal else TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (currentStatus == AttendanceStatus.ABSENT && onNotifyParentAbsence != null) {
                        Surface(
                            onClick = onNotifyParentAbsence,
                            shape = RoundedCornerShape(50.dp),
                            color = ErrorContainer,
                            modifier = Modifier.height(34.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Send,
                                    contentDescription = "إشعار ولي الأمر بالغياب",
                                    tint = ErrorRed,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "تنبيه",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = ErrorRed
                                )
                            }
                        }
                    }
                }
            }

            // Full-width 4-capsule Attendance Segmented Bar
            CompactAttendanceToggle(
                selectedStatus = currentStatus,
                onStatusSelected = onStatusSelected,
                modifier = Modifier.fillMaxWidth()
            )

            if (note.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(PrimaryContainerTeal.copy(alpha = 0.5f))
                        .clickable { onOpenNote?.invoke() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.StickyNote2,
                        contentDescription = null,
                        tint = PrimaryTeal,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "ملاحظة: $note",
                        style = MaterialTheme.typography.labelMedium,
                        color = PrimaryTeal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun OpenStudentAttendanceRow(
    index: Int,
    student: Student,
    currentStatus: AttendanceStatus?,
    onStatusSelected: (AttendanceStatus) -> Unit
) {
    OpenStudentAttendanceRow(
        index = index,
        student = student,
        currentStatus = currentStatus,
        onStatusSelected = onStatusSelected,
        note = "",
        onOpenNote = null
    )
}

@Composable
fun CompactAttendanceToggle(
    selectedStatus: AttendanceStatus?,
    onStatusSelected: (AttendanceStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50.dp),
        color = SurfaceSubtle,
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                CompactStatusPill(
                    title = "حاضر",
                    isSelected = selectedStatus == AttendanceStatus.PRESENT,
                    activeColor = SuccessGreen,
                    onClick = { onStatusSelected(AttendanceStatus.PRESENT) }
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                CompactStatusPill(
                    title = "غائب",
                    isSelected = selectedStatus == AttendanceStatus.ABSENT,
                    activeColor = ErrorRed,
                    onClick = { onStatusSelected(AttendanceStatus.ABSENT) }
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                CompactStatusPill(
                    title = "متأخر",
                    isSelected = selectedStatus == AttendanceStatus.LATE,
                    activeColor = WarningAmber,
                    onClick = { onStatusSelected(AttendanceStatus.LATE) }
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                CompactStatusPill(
                    title = "بعذر",
                    isSelected = selectedStatus == AttendanceStatus.EXCUSED,
                    activeColor = ExcusedBlue,
                    onClick = { onStatusSelected(AttendanceStatus.EXCUSED) }
                )
            }
        }
    }
}

@Composable
fun CompactStatusPill(
    title: String,
    isSelected: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50.dp),
        color = if (isSelected) activeColor else Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) Color.White else TextSecondary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun StudentAttendanceCard(
    index: Int,
    student: Student,
    status: AttendanceStatus,
    note: String,
    historicalStat: StudentHistoricalAttendanceStat?,
    onStatusChange: (AttendanceStatus) -> Unit,
    onOpenNote: () -> Unit
) {
    OpenStudentAttendanceRow(
        index = index,
        student = student,
        currentStatus = status,
        onStatusSelected = onStatusChange,
        note = note,
        onOpenNote = onOpenNote
    )
}

@Composable
fun AttendanceSegmentButton(
    modifier: Modifier = Modifier,
    title: String,
    isSelected: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = 38.dp),
        shape = RoundedCornerShape(50.dp),
        color = if (isSelected) activeColor else SurfaceSubtle,
        border = BorderStroke(1.dp, if (isSelected) activeColor else OutlineBorder),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) Color.White else TextSecondary,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun AttendanceSummaryCard(
    summaryStats: AttendanceDaySummary,
    isRecordedForDate: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ملخص حضور اليوم",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = if (isRecordedForDate) SuccessContainer else SecondaryContainerAmber
                ) {
                    Text(
                        text = if (isRecordedForDate) "محفوظ ✓" else "بانتظار الحفظ",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isRecordedForDate) SuccessGreen else SecondaryAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceSubtle,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SummaryMiniMetric("إجمالي", "${summaryStats.totalStudents}", TextPrimary)
                    SummaryMiniMetric("حاضر", "${summaryStats.presentCount}", SuccessGreen)
                    SummaryMiniMetric("غائب", "${summaryStats.absentCount}", ErrorRed)
                    SummaryMiniMetric("متأخر", "${summaryStats.lateCount}", WarningAmber)
                    SummaryMiniMetric("بعذر", "${summaryStats.excusedCount}", ExcusedBlue)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "نسبة الحضور",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Text(
                    text = "${summaryStats.attendanceRate.toInt()}%",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (summaryStats.attendanceRate >= 80) SuccessGreen else WarningAmber
                )
            }

            LinearProgressIndicator(
                progress = { (summaryStats.attendanceRate / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50.dp)),
                color = if (summaryStats.attendanceRate >= 80) SuccessGreen else WarningAmber,
                trackColor = SurfaceSubtle
            )
        }
    }
}

@Composable
private fun SummaryMiniMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

/**
 * Student Note ModalBottomSheet (24dp top corners + 50dp capsule presets)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentNoteDialog(
    studentName: String,
    initialNote: String,
    onDismiss: () -> Unit,
    onSaveNote: (String) -> Unit
) {
    var noteText by remember { mutableStateOf(initialNote) }
    val presets = listOf("عذر مرضي", "تأخر 15 د", "استئذان مسبق", "مشاركة بنشاط", "بدون إشعار")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = SurfaceWhite,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PrimaryContainerTeal,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.EditNote, contentDescription = null, tint = PrimaryTeal)
                    }
                }
                Column {
                    Text(
                        text = "ملاحظة الطالب",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = studentName,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { preset ->
                    val isSelected = noteText == preset
                    Surface(
                        onClick = { noteText = preset },
                        shape = RoundedCornerShape(50.dp),
                        color = if (isSelected) PrimaryContainerTeal else BackgroundLight,
                        border = BorderStroke(1.dp, if (isSelected) PrimaryTeal else OutlineBorder)
                    ) {
                        Text(
                            text = preset,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) PrimaryTeal else TextPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("اكتب ملاحظة أو سبب الغياب / التأخر") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                minLines = 3,
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceWhite,
                    unfocusedContainerColor = BackgroundLight,
                    focusedBorderColor = PrimaryTeal,
                    unfocusedBorderColor = OutlineBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (noteText.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onSaveNote("") },
                        modifier = Modifier.height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed)
                    ) {
                        Text("مسح")
                    }
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, OutlineBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                ) {
                    Text("إلغاء")
                }
                Button(
                    onClick = { onSaveNote(noteText.trim()) },
                    modifier = Modifier
                        .weight(1.2f)
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = Color.White)
                ) {
                    Text("حفظ الملاحظة", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
