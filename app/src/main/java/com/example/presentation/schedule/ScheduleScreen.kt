package com.example.presentation.schedule

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.*
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.PremiumCard
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    viewModel: ScheduleViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit = {},
    onNavigateToExam: (String) -> Unit = {},
    onNavigateToAssignment: (String) -> Unit = {},
    isFromBottomNav: Boolean = false
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val dayEvents by viewModel.dayEvents.collectAsStateWithLifecycle()
    val weekEventsMap by viewModel.weekEventsMap.collectAsStateWithLifecycle()
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val exams by viewModel.exams.collectAsStateWithLifecycle()
    val assignments by viewModel.assignments.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.errorMessage, uiState.successMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        topBar = {
            com.example.ui.components.AppTopBar(
                title = "الجدول والمواعيد",
                subtitle = "متابعة الحلقات والمهام",
                onNavigateBack = if (isFromBottomNav) null else onNavigateBack
            ) {
                // Quick jump to Today
                IconButton(
                    onClick = { viewModel.goToToday() },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("go_to_today_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Today,
                        contentDescription = "اليوم",
                        tint = PrimaryTeal
                    )
                }
                // Filter button
                IconButton(
                    onClick = { viewModel.toggleFilterSheet(true) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("schedule_filter_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (uiState.selectedTypeFilter != null || uiState.selectedClassFilter != null) {
                                Badge(containerColor = SecondaryAmber)
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = "تصفية",
                            tint = TextPrimary
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (dayEvents.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { viewModel.openAddDialog() },
                    icon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    text = { Text("إضافة موعد", fontWeight = FontWeight.Bold, fontSize = 14.sp) },
                    containerColor = PrimaryTeal,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(12.dp),
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp),
                    modifier = Modifier.testTag("add_schedule_fab")
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = BackgroundLight
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // View Mode Selector (اليوم / الأسبوع)
            ViewModeHeader(
                currentMode = uiState.viewMode,
                onModeChange = { viewModel.setViewMode(it) }
            )

            // Date Navigation Header
            DateNavigationHeader(
                selectedDate = uiState.selectedDate,
                viewMode = uiState.viewMode,
                onPrev = {
                    if (uiState.viewMode == ScheduleViewMode.DAY) viewModel.navigateDay(-1)
                    else viewModel.navigateWeek(-1)
                },
                onNext = {
                    if (uiState.viewMode == ScheduleViewMode.DAY) viewModel.navigateDay(1)
                    else viewModel.navigateWeek(1)
                },
                onDatePicked = { dateStr ->
                    viewModel.selectDate(dateStr)
                }
            )

            // Week Day Selector Bar (Always interactive)
            WeekDaysBar(
                weekDays = uiState.weekDays,
                onSelectDate = { viewModel.selectDate(it) }
            )

            // Active Filters Bar if any filter is set
            if (uiState.selectedTypeFilter != null || uiState.selectedClassFilter != null) {
                ActiveFiltersChipRow(
                    selectedType = uiState.selectedTypeFilter,
                    selectedClassId = uiState.selectedClassFilter,
                    classes = classes,
                    onClearType = { viewModel.setTypeFilter(null) },
                    onClearClass = { viewModel.setClassFilter(null) }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Main Content: Day View or Week Timeline
            if (dayEvents.isEmpty()) {
                EmptyScheduleView(
                    dateStr = uiState.selectedDate,
                    onAddEventClick = { viewModel.openAddDialog() },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "مواعيد اليوم (${dayEvents.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                        }
                    }

                    items(dayEvents, key = { it.id }) { event ->
                        ScheduleEventCard(
                            event = event,
                            onEditClick = { viewModel.openEditDialog(event) },
                            onCancelClick = { viewModel.openCancelDialog(event) },
                            onDeleteClick = { viewModel.openDeleteDialog(event) },
                            onNavigateToExam = onNavigateToExam,
                            onNavigateToAssignment = onNavigateToAssignment
                        )
                    }
                }
            }
        }
    }

    // Filter Bottom Sheet
    if (uiState.isFilterSheetOpen) {
        ScheduleFilterBottomSheet(
            selectedType = uiState.selectedTypeFilter,
            selectedClassId = uiState.selectedClassFilter,
            classes = classes,
            onSelectType = { viewModel.setTypeFilter(it) },
            onSelectClass = { viewModel.setClassFilter(it) },
            onDismiss = { viewModel.toggleFilterSheet(false) },
            onReset = {
                viewModel.setTypeFilter(null)
                viewModel.setClassFilter(null)
                viewModel.toggleFilterSheet(false)
            }
        )
    }

    // Add / Edit Dialog
    if (uiState.isAddEditOpen) {
        AddEditScheduleDialog(
            initialEvent = uiState.editingEvent,
            initialDate = uiState.selectedDate,
            classes = classes,
            exams = exams,
            assignments = assignments,
            onDismiss = { viewModel.closeAddEditDialog() },
            onSave = { event -> viewModel.saveEvent(event) },
            checkConflicts = { d, s, e, exId -> viewModel.checkConflicts(d, s, e, exId) }
        )
    }

    // Cancel Event Dialog
    uiState.eventToCancel?.let { event ->
        CancelScheduleDialog(
            event = event,
            onDismiss = { viewModel.closeCancelDialog() },
            onConfirm = { reason -> viewModel.confirmCancelEvent(reason) }
        )
    }

    // Delete Event Dialog
    uiState.eventToDelete?.let { event ->
        AlertDialog(
            onDismissRequest = { viewModel.closeDeleteDialog() },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(20.dp),
            title = { Text("حذف الموعد", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = { Text("هل أنت متأكد من حذف موعد \"${event.title}\"؟ لن تتمكن من التراجع عن هذه العملية.", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmDeleteEvent() },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White)
                ) {
                    Text("حذف نهائي", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.closeDeleteDialog() }) {
                    Text("إلغاء", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ViewModeHeader(
    currentMode: ScheduleViewMode,
    onModeChange: (ScheduleViewMode) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .height(46.dp)
            .background(SurfaceWhite, RoundedCornerShape(50.dp))
            .border(1.dp, OutlineBorder, RoundedCornerShape(50.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val isDay = currentMode == ScheduleViewMode.DAY
        val isWeek = currentMode == ScheduleViewMode.WEEK

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50.dp))
                .background(if (isDay) PrimaryTeal else Color.Transparent)
                .clickable { onModeChange(ScheduleViewMode.DAY) },
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ViewDay,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = if (isDay) Color.White else TextSecondary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "اليوم",
                    fontSize = 13.sp,
                    fontWeight = if (isDay) FontWeight.Bold else FontWeight.Medium,
                    color = if (isDay) Color.White else TextSecondary
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50.dp))
                .background(if (isWeek) PrimaryTeal else Color.Transparent)
                .clickable { onModeChange(ScheduleViewMode.WEEK) },
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DateRange,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = if (isWeek) Color.White else TextSecondary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "الأسبوع",
                    fontSize = 13.sp,
                    fontWeight = if (isWeek) FontWeight.Bold else FontWeight.Medium,
                    color = if (isWeek) Color.White else TextSecondary
                )
            }
        }
    }
}

@Composable
private fun DateNavigationHeader(
    selectedDate: String,
    viewMode: ScheduleViewMode,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onDatePicked: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val formattedDateText = remember(selectedDate) {
        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = sdf.parse(selectedDate) ?: Date()
            val arabicFormat = SimpleDateFormat("EEEE، d MMMM yyyy", Locale("ar"))
            arabicFormat.format(date)
        } catch (e: Exception) {
            selectedDate
        }
    }

    val openDatePicker = {
        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = sdf.parse(selectedDate) ?: Date()
            val cal = Calendar.getInstance().apply { time = date }
            android.app.DatePickerDialog(
                context,
                { _, year, month, dayOfMonth ->
                    val chosenCal = Calendar.getInstance().apply {
                        set(year, month, dayOfMonth)
                    }
                    val chosenDateStr = sdf.format(chosenCal.time)
                    onDatePicked(chosenDateStr)
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        } catch (e: Exception) {
            // fallback
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onNext,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "اليوم التالي",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { openDatePicker() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = formattedDateText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = "اختيار التاريخ",
                    tint = PrimaryTeal,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = onPrev,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "اليوم السابق",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun WeekDaysBar(
    weekDays: List<WeekDayItem>,
    onSelectDate: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        weekDays.forEach { day ->
            val isSelected = day.isSelected
            val isToday = day.isToday

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when {
                            isSelected -> PrimaryTeal
                            isToday -> PrimaryContainerTeal
                            else -> SurfaceWhite
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = when {
                            isSelected -> PrimaryTeal
                            isToday -> PrimaryTeal.copy(alpha = 0.45f)
                            else -> OutlineBorder
                        },
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelectDate(day.dateStr) }
                    .padding(vertical = 8.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = day.dayNameArabic,
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isSelected -> Color.White.copy(alpha = 0.9f)
                        isToday -> PrimaryTeal
                        else -> TextSecondary
                    },
                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 11.sp,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = day.dayNumber,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isSelected -> Color.White
                        isToday -> PrimaryTeal
                        else -> TextPrimary
                    },
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (day.eventsCount > 0) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) Color.White else PrimaryTeal
                            )
                    )
                } else {
                    Spacer(modifier = Modifier.size(5.dp))
                }
            }
        }
    }
}

@Composable
private fun ActiveFiltersChipRow(
    selectedType: ScheduleEventType?,
    selectedClassId: String?,
    classes: List<ClassRoom>,
    onClearType: () -> Unit,
    onClearClass: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "تصفية مفعلة:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        selectedType?.let { type ->
            InputChip(
                selected = true,
                onClick = onClearType,
                label = { Text(type.displayName) },
                trailingIcon = { Icon(Icons.Default.Close, contentDescription = "إلغاء", modifier = Modifier.size(14.dp)) }
            )
        }

        selectedClassId?.let { classId ->
            val className = classes.find { it.id == classId }?.name ?: "الفصل"
            InputChip(
                selected = true,
                onClick = onClearClass,
                label = { Text(className) },
                trailingIcon = { Icon(Icons.Default.Close, contentDescription = "إلغاء", modifier = Modifier.size(14.dp)) }
            )
        }
    }
}

@Composable
fun ScheduleEventCard(
    event: ScheduleEvent,
    onEditClick: () -> Unit,
    onCancelClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onNavigateToExam: (String) -> Unit = {},
    onNavigateToAssignment: (String) -> Unit = {}
) {
    val status = event.computedStatus
    var showMenu by remember { mutableStateOf(false) }

    val typeColor = when (event.type) {
        ScheduleEventType.QURAN_CIRCLE -> PrimaryTeal
        ScheduleEventType.REVISION -> AccentPurple
        ScheduleEventType.RECITATION -> SuccessGreen
        ScheduleEventType.EXAM -> ErrorRed
        ScheduleEventType.ASSIGNMENT -> SecondaryAmber
        ScheduleEventType.ACTIVITY -> WarningAmber
        ScheduleEventType.OTHER -> TextSecondary
    }

    val typeIcon = when (event.type) {
        ScheduleEventType.QURAN_CIRCLE -> Icons.Default.MenuBook
        ScheduleEventType.REVISION -> Icons.Default.AutoStories
        ScheduleEventType.RECITATION -> Icons.Default.RecordVoiceOver
        ScheduleEventType.EXAM -> Icons.Default.Quiz
        ScheduleEventType.ASSIGNMENT -> Icons.Default.Assignment
        ScheduleEventType.ACTIVITY -> Icons.Default.EmojiEvents
        ScheduleEventType.OTHER -> Icons.Default.EventNote
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, OutlineBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row: Time badge, Status chip, menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Time Badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(SurfaceSubtle, RoundedCornerShape(50.dp))
                        .border(1.dp, OutlineBorder, RoundedCornerShape(50.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = PrimaryTeal
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${event.startTime} - ${event.endTime}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        fontSize = 12.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusBadge(status = status)

                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "خيارات",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            containerColor = SurfaceWhite
                        ) {
                            DropdownMenuItem(
                                text = { Text("تعديل الموعد", color = TextPrimary) },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = PrimaryTeal, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    showMenu = false
                                    onEditClick()
                                }
                            )
                            if (!event.isCancelled) {
                                DropdownMenuItem(
                                    text = { Text("إلغاء الموعد", color = WarningAmber) },
                                    leadingIcon = { Icon(Icons.Default.Cancel, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showMenu = false
                                        onCancelClick()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("حذف الموعد", color = ErrorRed) },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    showMenu = false
                                    onDeleteClick()
                                }
                            )
                        }
                    }
                }
            }

            // Title & Task Type Icon + Chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(typeColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = typeIcon,
                        contentDescription = null,
                        tint = typeColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = event.type.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = typeColor,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Description if any
            if (event.description.isNotBlank()) {
                Text(
                    text = event.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Cancellation reason if cancelled
            if (event.isCancelled && event.cancellationReason.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ErrorContainer, RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = ErrorRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "سبب الإلغاء: ${event.cancellationReason}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ErrorRed
                    )
                }
            }

            HorizontalDivider(
                color = OutlineBorder,
                thickness = 1.dp
            )

            // Bottom metadata: Class / Student tag, Reminder status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Groups,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = TextSecondary
                    )
                    Text(
                        text = if (event.className.isNotBlank()) event.className else "جميع الفصول",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (event.reminderEnabled) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = SecondaryAmber
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "${event.reminderMinutes} د",
                                style = MaterialTheme.typography.labelMedium,
                                color = SecondaryAmber,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    if (event.visibleToStudents) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = "يظهر للطلاب",
                            modifier = Modifier.size(15.dp),
                            tint = SuccessGreen
                        )
                    }
                }
            }

            // Linked item shortcut button if linked to exam or assignment
            if (event.relatedType == "exam" && event.relatedId.isNotBlank()) {
                FilledTonalButton(
                    onClick = { onNavigateToExam(event.relatedId) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = PrimaryContainerTeal,
                        contentColor = PrimaryTeal
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "فتح الاختبار المرتبط: ${event.relatedTitle.ifBlank { "عرض الاختبار" }}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else if (event.relatedType == "assignment" && event.relatedId.isNotBlank()) {
                FilledTonalButton(
                    onClick = { onNavigateToAssignment(event.relatedId) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = SecondaryContainerAmber,
                        contentColor = SecondaryAmber
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Assignment, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "فتح الواجب المرتبط: ${event.relatedTitle.ifBlank { "عرض الواجب" }}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun StatusBadge(status: ScheduleStatus) {
    val (bg, fg, label) = when (status) {
        ScheduleStatus.UPCOMING -> Triple(PrimaryContainerTeal, PrimaryTeal, "قادم")
        ScheduleStatus.ONGOING -> Triple(SecondaryContainerAmber, SecondaryAmber, "جارٍ الآن")
        ScheduleStatus.COMPLETED -> Triple(SuccessContainer, SuccessGreen, "منتهٍ")
        ScheduleStatus.CANCELLED -> Triple(ErrorContainer, ErrorRed, "ملغى")
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(bg, RoundedCornerShape(50.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        if (status == ScheduleStatus.ONGOING) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun EmptyScheduleView(
    dateStr: String,
    onAddEventClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, OutlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(PrimaryContainerTeal),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.EventAvailable,
                        contentDescription = null,
                        tint = PrimaryTeal,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "لا توجد مواعيد لهذا اليوم",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "جدولك فارغ تماماً. يمكنك جدولة حلقة أو اختبار أو واجب الآن.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onAddEventClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryTeal,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    modifier = Modifier.testTag("empty_state_add_schedule_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "إضافة موعد جديد",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditScheduleDialog(
    initialEvent: ScheduleEvent?,
    initialDate: String,
    classes: List<ClassRoom>,
    exams: List<Exam>,
    assignments: List<Assignment>,
    onDismiss: () -> Unit,
    onSave: (ScheduleEvent) -> Unit,
    checkConflicts: (String, String, String, String?) -> List<ScheduleEvent>
) {
    var title by remember { mutableStateOf(initialEvent?.title ?: "") }
    var description by remember { mutableStateOf(initialEvent?.description ?: "") }
    var selectedType by remember { mutableStateOf(initialEvent?.type ?: ScheduleEventType.QURAN_CIRCLE) }
    var date by remember { mutableStateOf(initialEvent?.date ?: initialDate) }
    var startTime by remember { mutableStateOf(initialEvent?.startTime ?: "16:00") }
    var endTime by remember { mutableStateOf(initialEvent?.endTime ?: "17:00") }
    var selectedClassId by remember { mutableStateOf(initialEvent?.classId ?: "") }
    var visibleToStudents by remember { mutableStateOf(initialEvent?.visibleToStudents ?: true) }
    var reminderEnabled by remember { mutableStateOf(initialEvent?.reminderEnabled ?: true) }
    var reminderMinutes by remember { mutableStateOf(initialEvent?.reminderMinutes ?: 30) }
    var relatedExamId by remember { mutableStateOf(if (initialEvent?.relatedType == "exam") initialEvent.relatedId else "") }
    var relatedAssignmentId by remember { mutableStateOf(if (initialEvent?.relatedType == "assignment") initialEvent.relatedId else "") }

    var timeError by remember { mutableStateOf<String?>(null) }
    var titleError by remember { mutableStateOf<String?>(null) }

    // Real-time conflict check
    val conflicts = remember(date, startTime, endTime) {
        checkConflicts(date, startTime, endTime, initialEvent?.id)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialEvent == null) "إضافة موعد جديد" else "تعديل الموعد",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = TextSecondary)
                }
            }
                // Title Field
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (it.isNotBlank()) titleError = null
                    },
                    label = { Text("عنوان الموعد / المهمة *") },
                    placeholder = { Text("مثال: حلقة حفظ سورة الملك") },
                    isError = titleError != null,
                    supportingText = titleError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )

                // Task Type Selector
                Text(
                    text = "نوع المهمة *",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(ScheduleEventType.values()) { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                if (title.isBlank()) {
                                    title = when (type) {
                                        ScheduleEventType.QURAN_CIRCLE -> "حلقة القرآن الكريم"
                                        ScheduleEventType.REVISION -> "جلسة مراجعة وتثبيت"
                                        ScheduleEventType.RECITATION -> "جلسة تسميع فردية"
                                        ScheduleEventType.EXAM -> "موعد اختبار"
                                        ScheduleEventType.ASSIGNMENT -> "جلسة حل واجب"
                                        ScheduleEventType.ACTIVITY -> "نشاط صفي تفاعلي"
                                        ScheduleEventType.OTHER -> "موعد"
                                    }
                                }
                            },
                            label = { Text(type.displayName) }
                        )
                    }
                }

                // If EXAM chosen -> Pick from existing exams
                if (selectedType == ScheduleEventType.EXAM) {
                    Text(
                        text = "ربط باختبار موجود (اختياري):",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    var examMenuExpanded by remember { mutableStateOf(false) }
                    val currentExamTitle = exams.find { it.id == relatedExamId }?.title ?: "اختر اختباراً من القائمة"

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { examMenuExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(currentExamTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        DropdownMenu(
                            expanded = examMenuExpanded,
                            onDismissRequest = { examMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("بدون ربط (اختبار عام)") },
                                onClick = {
                                    relatedExamId = ""
                                    examMenuExpanded = false
                                }
                            )
                            exams.forEach { ex ->
                                DropdownMenuItem(
                                    text = { Text(ex.title) },
                                    onClick = {
                                        relatedExamId = ex.id
                                        title = ex.title
                                        selectedClassId = ex.classId
                                        examMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // If ASSIGNMENT chosen -> Pick from existing assignments
                if (selectedType == ScheduleEventType.ASSIGNMENT) {
                    Text(
                        text = "ربط بواجب موجود (اختياري):",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    var assignMenuExpanded by remember { mutableStateOf(false) }
                    val currentAssignTitle = assignments.find { it.id == relatedAssignmentId }?.title ?: "اختر واجباً من القائمة"

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { assignMenuExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(currentAssignTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        DropdownMenu(
                            expanded = assignMenuExpanded,
                            onDismissRequest = { assignMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("بدون ربط (واجب عام)") },
                                onClick = {
                                    relatedAssignmentId = ""
                                    assignMenuExpanded = false
                                }
                            )
                            assignments.forEach { asg ->
                                DropdownMenuItem(
                                    text = { Text(asg.title) },
                                    onClick = {
                                        relatedAssignmentId = asg.id
                                        title = asg.title
                                        selectedClassId = asg.classId
                                        assignMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Date & Time
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("التاريخ (yyyy-MM-dd)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = {
                            startTime = it
                            timeError = null
                        },
                        label = { Text("وقت البدء") },
                        placeholder = { Text("16:00") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = {
                            endTime = it
                            timeError = null
                        },
                        label = { Text("وقت الانتهاء") },
                        placeholder = { Text("17:00") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    )
                }

                timeError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }

                // Target Class Selector
                Text(
                    text = "الفصل المستهدف",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                var classMenuExpanded by remember { mutableStateOf(false) }
                val selectedClassName = classes.find { it.id == selectedClassId }?.name ?: "جميع الفصول"

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { classMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(selectedClassName)
                    }
                    DropdownMenu(
                        expanded = classMenuExpanded,
                        onDismissRequest = { classMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("جميع الفصول") },
                            onClick = {
                                selectedClassId = ""
                                classMenuExpanded = false
                            }
                        )
                        classes.forEach { cls ->
                            DropdownMenuItem(
                                text = { Text(cls.name) },
                                onClick = {
                                    selectedClassId = cls.id
                                    classMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                // Description
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("الوصف / ملاحظات إضافية") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    shape = RoundedCornerShape(10.dp)
                )

                // Switches: Visible to Students, Reminders
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("إظهار الموعد في جدول الطلاب", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = visibleToStudents,
                        onCheckedChange = { visibleToStudents = it }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تفعيل التذكير التلقائي", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it }
                    )
                }

                if (reminderEnabled) {
                    Text("وقت التذكير قبل الموعد:", style = MaterialTheme.typography.labelSmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            10 to "10 د",
                            30 to "30 د",
                            60 to "ساعة",
                            1440 to "يوم"
                        ).forEach { (minutes, label) ->
                            FilterChip(
                                selected = reminderMinutes == minutes,
                                onClick = { reminderMinutes = minutes },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                // Conflict warning banner
                if (conflicts.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(WarningAmber.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = WarningAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "تنبيه: يوجد ${conflicts.size} موعد آخر في نفس الفترة (${conflicts.first().title})",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarningAmber
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, OutlineBorder)
                    ) {
                        Text("إلغاء", color = TextSecondary, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            if (title.isBlank()) {
                                titleError = "يرجى إدخال عنوان للموعد"
                                return@Button
                            }
                            if (startTime >= endTime) {
                                timeError = "وقت النهاية يجب أن يكون بعد وقت البداية"
                                return@Button
                            }

                            val className = classes.find { it.id == selectedClassId }?.name ?: ""
                            val relatedType = when {
                                selectedType == ScheduleEventType.EXAM && relatedExamId.isNotBlank() -> "exam"
                                selectedType == ScheduleEventType.ASSIGNMENT && relatedAssignmentId.isNotBlank() -> "assignment"
                                else -> ""
                            }
                            val relatedId = when (relatedType) {
                                "exam" -> relatedExamId
                                "assignment" -> relatedAssignmentId
                                else -> ""
                            }
                            val relatedTitle = when (relatedType) {
                                "exam" -> exams.find { it.id == relatedExamId }?.title ?: ""
                                "assignment" -> assignments.find { it.id == relatedAssignmentId }?.title ?: ""
                                else -> ""
                            }

                            val event = ScheduleEvent(
                                id = initialEvent?.id ?: "",
                                teacherId = initialEvent?.teacherId ?: "",
                                title = title.trim(),
                                description = description.trim(),
                                type = selectedType,
                                classId = selectedClassId,
                                className = className,
                                date = date,
                                startTime = startTime,
                                endTime = endTime,
                                visibleToStudents = visibleToStudents,
                                reminderEnabled = reminderEnabled,
                                reminderMinutes = reminderMinutes,
                                relatedType = relatedType,
                                relatedId = relatedId,
                                relatedTitle = relatedTitle
                            )
                            onSave(event)
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = Color.White)
                    ) {
                        Text("حفظ الموعد", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

@Composable
fun CancelScheduleDialog(
    event: ScheduleEvent,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(20.dp),
        title = { Text("إلغاء الموعد", fontWeight = FontWeight.Bold, color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("هل تريد إلغاء موعد \"${event.title}\"؟ سيتم إشعار الطلاب بإلغاء الموعد.", color = TextSecondary)
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("سبب الإلغاء (اختياري)") },
                    placeholder = { Text("مثال: ظروف طارئة أو تأجيل للمساء") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WarningAmber, contentColor = Color.White)
            ) {
                Text("تأكيد الإلغاء", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("تراجع", color = TextSecondary)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleFilterBottomSheet(
    selectedType: ScheduleEventType?,
    selectedClassId: String?,
    classes: List<ClassRoom>,
    onSelectType: (ScheduleEventType?) -> Unit,
    onSelectClass: (String?) -> Unit,
    onDismiss: () -> Unit,
    onReset: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "تصفية المواعيد",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                TextButton(onClick = onReset) {
                    Text("إعادة تعيين", color = PrimaryTeal, fontWeight = FontWeight.SemiBold)
                }
            }

            Text("حسب نوع المهمة:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedType == null,
                        onClick = { onSelectType(null) },
                        shape = RoundedCornerShape(50.dp),
                        label = { Text("الكل") }
                    )
                }
                items(ScheduleEventType.values()) { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { onSelectType(type) },
                        shape = RoundedCornerShape(50.dp),
                        label = { Text(type.displayName) }
                    )
                }
            }

            Text("حسب الفصل:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedClassId == null,
                        onClick = { onSelectClass(null) },
                        shape = RoundedCornerShape(50.dp),
                        label = { Text("جميع الفصول") }
                    )
                }
                items(classes) { cls ->
                    FilterChip(
                        selected = selectedClassId == cls.id,
                        onClick = { onSelectClass(cls.id) },
                        shape = RoundedCornerShape(50.dp),
                        label = { Text(cls.name) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = Color.White)
            ) {
                Text("تطبيق الفلترة", fontWeight = FontWeight.Bold)
            }
        }
    }
}
