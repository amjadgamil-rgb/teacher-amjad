package com.example.presentation.attendance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.AttendanceStatus
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.PremiumCard
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceReportsScreen(
    viewModel: AttendanceReportsViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit
) {
    val classes by viewModel.classes.collectAsState()
    val students by viewModel.students.collectAsState()
    val selectedClassId by viewModel.selectedClassId.collectAsState()
    val selectedStudentId by viewModel.selectedStudentId.collectAsState()
    val selectedReportType by viewModel.selectedReportType.collectAsState()
    val selectedPeriod by viewModel.selectedPeriod.collectAsState()
    val report by viewModel.report.collectAsState()
    val studentReport by viewModel.studentReport.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    val classStudents = remember(students, selectedClassId) {
        students.filter { it.classId == selectedClassId || it.classRoom == selectedClassId }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تقارير وإحصائيات الحضور", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Report Type Switcher (Class Report vs Single Student Report)
            item {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SegmentedButton(
                        selected = selectedReportType == ReportType.CLASS_REPORT,
                        onClick = { viewModel.selectReportType(ReportType.CLASS_REPORT) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تقرير الفصل", fontWeight = FontWeight.Bold)
                    }
                    SegmentedButton(
                        selected = selectedReportType == ReportType.STUDENT_REPORT,
                        onClick = { viewModel.selectReportType(ReportType.STUDENT_REPORT) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تقرير طالب محدد", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Filters Card (Class, Student if applicable, Period)
            item {
                PremiumCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        // Class dropdown
                        var expandedClass by remember { mutableStateOf(false) }
                        val selectedClassName = classes.find { it.id == selectedClassId }?.name ?: "اختر الفصل"

                        ExposedDropdownMenuBox(
                            expanded = expandedClass,
                            onExpandedChange = { expandedClass = it }
                        ) {
                            OutlinedTextField(
                                value = selectedClassName,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("الفصل الدراسي") },
                                leadingIcon = { Icon(Icons.Default.Class, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedClass) },
                                modifier = Modifier.menuAnchor().fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = expandedClass,
                                onDismissRequest = { expandedClass = false }
                            ) {
                                classes.forEach { cls ->
                                    DropdownMenuItem(
                                        text = { Text(cls.name, fontWeight = FontWeight.Medium) },
                                        onClick = {
                                            viewModel.selectClass(cls.id)
                                            expandedClass = false
                                        }
                                    )
                                }
                            }
                        }

                        // Student dropdown if Student Report is chosen
                        if (selectedReportType == ReportType.STUDENT_REPORT && classStudents.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            var expandedStudent by remember { mutableStateOf(false) }
                            val selectedStudentName = classStudents.find { it.id == selectedStudentId }?.name ?: "اختر الطالب"

                            ExposedDropdownMenuBox(
                                expanded = expandedStudent,
                                onExpandedChange = { expandedStudent = it }
                            ) {
                                OutlinedTextField(
                                    value = selectedStudentName,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("اختر الطالب") },
                                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedStudent) },
                                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                ExposedDropdownMenu(
                                    expanded = expandedStudent,
                                    onDismissRequest = { expandedStudent = false }
                                ) {
                                    classStudents.forEach { std ->
                                        DropdownMenuItem(
                                            text = { Text(std.name, fontWeight = FontWeight.Medium) },
                                            onClick = {
                                                viewModel.selectStudent(std.id)
                                                expandedStudent = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Period Filter Chips
                        Text("الفترة الزمنية:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ReportPeriod.values().forEach { period ->
                                val isSelected = period == selectedPeriod
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { viewModel.selectPeriod(period) },
                                    label = { Text(period.title, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.weight(1f),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else if (selectedReportType == ReportType.STUDENT_REPORT) {
                // Specific Student Detailed Report
                val std = studentReport.student
                if (std == null) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text("يرجى اختيار طالب لعرض تقرير حضوره", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    item {
                        PremiumCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = std.name.firstOrNull()?.toString() ?: "?",
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(14.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = std.name,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "إجمالي الأيام المسجلة: ${studentReport.totalDays} يوم",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when {
                                                    studentReport.attendanceRate >= 85f -> SuccessGreen.copy(alpha = 0.15f)
                                                    studentReport.attendanceRate >= 70f -> WarningAmber.copy(alpha = 0.15f)
                                                    else -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                                                }
                                            )
                                            .border(
                                                1.dp,
                                                when {
                                                    studentReport.attendanceRate >= 85f -> SuccessGreen
                                                    studentReport.attendanceRate >= 70f -> WarningAmber
                                                    else -> MaterialTheme.colorScheme.error
                                                },
                                                RoundedCornerShape(10.dp)
                                            )
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = String.format(java.util.Locale.US, "%.0f%%", studentReport.attendanceRate),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                studentReport.attendanceRate >= 85f -> SuccessGreen
                                                studentReport.attendanceRate >= 70f -> WarningAmber
                                                else -> MaterialTheme.colorScheme.error
                                            }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                // Metrics grid for this student
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ReportCountItem(modifier = Modifier.weight(1f), label = "حضور", count = studentReport.presentCount, color = SuccessGreen)
                                    ReportCountItem(modifier = Modifier.weight(1f), label = "غياب", count = studentReport.absentCount, color = MaterialTheme.colorScheme.error)
                                    ReportCountItem(modifier = Modifier.weight(1f), label = "تأخر", count = studentReport.lateCount, color = WarningAmber)
                                    ReportCountItem(modifier = Modifier.weight(1f), label = "بعذر", count = studentReport.excusedCount, color = Color(0xFF03A9F4))
                                }
                            }
                        }
                    }

                    // Timeline of student's records
                    item {
                        Text(
                            text = "سجل الحالات التفصيلي (${studentReport.records.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (studentReport.records.isEmpty()) {
                        item {
                            Text(
                                text = "لا توجد سجلات حضور مسجلة لهذا الطالب خلال هذه الفترة",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(studentReport.records) { record ->
                            val statusColor = when (record.status) {
                                AttendanceStatus.PRESENT -> SuccessGreen
                                AttendanceStatus.ABSENT -> MaterialTheme.colorScheme.error
                                AttendanceStatus.LATE -> WarningAmber
                                AttendanceStatus.EXCUSED -> Color(0xFF03A9F4)
                            }
                            val statusArabic = when (record.status) {
                                AttendanceStatus.PRESENT -> "حاضر"
                                AttendanceStatus.ABSENT -> "غائب"
                                AttendanceStatus.LATE -> "متأخر"
                                AttendanceStatus.EXCUSED -> "بعذر"
                            }

                            PremiumCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = record.date, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                        val displayNote = record.note.ifBlank { record.notes }
                                        if (displayNote.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "ملاحظة: $displayNote",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(statusColor.copy(alpha = 0.15f))
                                            .border(1.dp, statusColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = statusArabic,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = statusColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (report.totalRecords == 0) {
                // Class report empty state
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.EventBusy, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
                            Text("لا توجد سجلات حضور لهذه الفترة", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("قم بتسجيل حضور طلاب الفصل لتظهر الإحصائيات هنا", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline, textAlign = TextAlign.Center)
                        }
                    }
                }
            } else {
                // Class Key Metrics Summary
                item {
                    PremiumCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("ملخص الحضور العام للفصل", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("تم رصد الحضور لـ ${report.totalDaysRecorded} يوم (${report.totalRecords} تسجيل)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MainMetricBox(
                                    modifier = Modifier.weight(1f),
                                    title = "نسبة الحضور",
                                    value = String.format(java.util.Locale.US, "%.1f%%", report.attendanceRate),
                                    color = SuccessGreen,
                                    icon = Icons.Default.CheckCircle
                                )
                                MainMetricBox(
                                    modifier = Modifier.weight(1f),
                                    title = "نسبة الغياب",
                                    value = String.format(java.util.Locale.US, "%.1f%%", report.absenceRate),
                                    color = MaterialTheme.colorScheme.error,
                                    icon = Icons.Default.Cancel
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Counts breakdown row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ReportCountItem(modifier = Modifier.weight(1f), label = "حضور", count = report.presentCount, color = SuccessGreen)
                                ReportCountItem(modifier = Modifier.weight(1f), label = "غياب", count = report.absentCount, color = MaterialTheme.colorScheme.error)
                                ReportCountItem(modifier = Modifier.weight(1f), label = "تأخر", count = report.lateCount, color = WarningAmber)
                                ReportCountItem(modifier = Modifier.weight(1f), label = "بعذر", count = report.excusedCount, color = Color(0xFF03A9F4))
                            }
                        }
                    }
                }

                // Top Attendees Section
                if (report.topAttendees.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("الطلاب الأكثر التزاماً بالحضور \uD83C\uDFC6", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }

                    items(report.topAttendees) { stat ->
                        StudentReportRowCard(stat = stat, isHighlight = true, badgeColor = SuccessGreen)
                    }
                }

                // High Absenteeism Section
                if (report.highAbsenteeism.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("الطلاب ذوو الغياب المرتفع / تنبيه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }

                    items(report.highAbsenteeism) { stat ->
                        StudentReportRowCard(stat = stat, isHighlight = false, badgeColor = MaterialTheme.colorScheme.error)
                    }
                }

                // All Students Detail Table/List
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("تقرير جميع طلاب الفصل (${report.allStudentStats.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                }

                items(report.allStudentStats) { stat ->
                    StudentReportRowCard(stat = stat, isHighlight = false, badgeColor = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun MainMetricBox(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = title, style = MaterialTheme.typography.labelMedium, color = color)
                Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
fun ReportCountItem(modifier: Modifier = Modifier, label: String, count: Int, color: Color) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(vertical = 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = count.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun StudentReportRowCard(
    stat: StudentAttendanceStat,
    isHighlight: Boolean,
    badgeColor: Color
) {
    PremiumCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (isHighlight) Color(0xFFFFD700).copy(alpha = 0.2f) else MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stat.student.name.firstOrNull()?.toString() ?: "?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isHighlight) Color(0xFFFFD700) else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stat.student.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "حضور ${stat.presentCount} من ${stat.totalDays} يوم • غياب: ${stat.absentCount} • تأخر: ${stat.lateCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeColor.copy(alpha = 0.15f))
                        .border(1.dp, badgeColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = String.format(java.util.Locale.US, "%.0f%%", stat.attendanceRate),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor
                    )
                }
            }

            // Progress bar
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (stat.attendanceRate / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = when {
                    stat.attendanceRate >= 85f -> SuccessGreen
                    stat.attendanceRate >= 70f -> WarningAmber
                    else -> MaterialTheme.colorScheme.error
                },
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}
