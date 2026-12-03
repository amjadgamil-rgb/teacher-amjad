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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.AttendanceStatus
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.PremiumCard
import com.example.ui.components.CompactSearchIconButton
import com.example.ui.components.UnifiedExpandableSearchBar
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceHistoryScreen(
    viewModel: AttendanceHistoryViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit
) {
    val classes by viewModel.classes.collectAsState()
    val students by viewModel.students.collectAsState()
    val selectedClassId by viewModel.selectedClassId.collectAsState()
    val selectedStudentId by viewModel.selectedStudentId.collectAsState()
    val selectedStatus by viewModel.selectedStatus.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val records by viewModel.filteredRecords.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var isSearchOpen by remember { mutableStateOf(false) }
    var expandedClass by remember { mutableStateOf(false) }
    var expandedStudent by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            com.example.ui.components.AppTopBar(
                title = "سجل وتاريخ الحضور",
                onNavigateBack = onNavigateBack,
                actions = {
                    CompactSearchIconButton(
                        onClick = { isSearchOpen = !isSearchOpen },
                        hasActiveQuery = searchQuery.isNotEmpty()
                    )
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            // Expandable Search Bar (ZERO space when closed)
            UnifiedExpandableSearchBar(
                visible = isSearchOpen,
                query = searchQuery,
                onQueryChange = { viewModel.setSearchQuery(it) },
                onClose = {
                    isSearchOpen = false
                    viewModel.setSearchQuery("")
                },
                placeholder = "بحث باسم الطالب أو التاريخ أو الملاحظة..."
            )

            // Filters Card
            PremiumCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Class and Student Dropdowns
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Class Dropdown
                        val selectedClassName = classes.find { it.id == selectedClassId }?.name ?: "كل الفصول"
                        ExposedDropdownMenuBox(
                            expanded = expandedClass,
                            onExpandedChange = { expandedClass = it },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = selectedClassName,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("الفصل", style = MaterialTheme.typography.labelSmall) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedClass) },
                                modifier = Modifier.menuAnchor().fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = expandedClass,
                                onDismissRequest = { expandedClass = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("كل الفصول") },
                                    onClick = {
                                        viewModel.selectClass(null)
                                        expandedClass = false
                                    }
                                )
                                classes.forEach { cls ->
                                    DropdownMenuItem(
                                        text = { Text(cls.name) },
                                        onClick = {
                                            viewModel.selectClass(cls.id)
                                            expandedClass = false
                                        }
                                    )
                                }
                            }
                        }

                        // Student Dropdown
                        val availableStudents = students.filter { selectedClassId == null || it.classId == selectedClassId || it.classRoom == selectedClassId }
                        val selectedStudentName = students.find { it.id == selectedStudentId }?.name ?: "كل الطلاب"
                        ExposedDropdownMenuBox(
                            expanded = expandedStudent,
                            onExpandedChange = { expandedStudent = it },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = selectedStudentName,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("الطالب", style = MaterialTheme.typography.labelSmall) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedStudent) },
                                modifier = Modifier.menuAnchor().fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = expandedStudent,
                                onDismissRequest = { expandedStudent = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("كل الطلاب") },
                                    onClick = {
                                        viewModel.selectStudent(null)
                                        expandedStudent = false
                                    }
                                )
                                availableStudents.forEach { std ->
                                    DropdownMenuItem(
                                        text = { Text(std.name) },
                                        onClick = {
                                            viewModel.selectStudent(std.id)
                                            expandedStudent = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Status filter chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedStatus == null,
                            onClick = { viewModel.selectStatus(null) },
                            label = { Text("الكل", style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            selected = selectedStatus == AttendanceStatus.PRESENT,
                            onClick = { viewModel.selectStatus(if (selectedStatus == AttendanceStatus.PRESENT) null else AttendanceStatus.PRESENT) },
                            label = { Text("حاضر", style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            selected = selectedStatus == AttendanceStatus.ABSENT,
                            onClick = { viewModel.selectStatus(if (selectedStatus == AttendanceStatus.ABSENT) null else AttendanceStatus.ABSENT) },
                            label = { Text("غائب", style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            selected = selectedStatus == AttendanceStatus.LATE,
                            onClick = { viewModel.selectStatus(if (selectedStatus == AttendanceStatus.LATE) null else AttendanceStatus.LATE) },
                            label = { Text("متأخر", style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            selected = selectedStatus == AttendanceStatus.EXCUSED,
                            onClick = { viewModel.selectStatus(if (selectedStatus == AttendanceStatus.EXCUSED) null else AttendanceStatus.EXCUSED) },
                            label = { Text("بعذر", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            // Summary Stats Card (if records available)
            if (records.isNotEmpty()) {
                val present = records.count { it.status == AttendanceStatus.PRESENT }
                val absent = records.count { it.status == AttendanceStatus.ABSENT }
                val late = records.count { it.status == AttendanceStatus.LATE }
                val excused = records.count { it.status == AttendanceStatus.EXCUSED }
                val total = records.size
                val rate = if (total > 0) (present.toFloat() / total) * 100f else 0f

                PremiumCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "$total", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("السجلات", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "$present", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SuccessGreen)
                            Text("حضور", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "$absent", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                            Text("غياب", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "$late", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = WarningAmber)
                            Text("تأخر", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "$excused", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF03A9F4))
                            Text("بعذر", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = String.format(java.util.Locale.US, "%.0f%%", rate), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("نسبة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (records.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.HistoryToggleOff, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
                        Text("لا توجد سجلات مطابقة للبحث", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("جرّب تغيير خيارات البحث أو الفلاتر أعلاه", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(records, key = { it.id.ifBlank { "${it.studentId}_${it.date}" } }) { record ->
                        val student = students.find { it.id == record.studentId }
                        val studentName = student?.name ?: record.studentName.ifBlank { "طالب" }
                        val (statusText, statusColor) = when (record.status) {
                            AttendanceStatus.PRESENT -> "حاضر" to SuccessGreen
                            AttendanceStatus.ABSENT -> "غائب" to MaterialTheme.colorScheme.error
                            AttendanceStatus.LATE -> "متأخر" to WarningAmber
                            AttendanceStatus.EXCUSED -> "غياب بعذر" to Color(0xFF03A9F4)
                        }
                        val noteText = record.notes.ifBlank { record.note }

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
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = studentName.firstOrNull()?.toString() ?: "?",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = studentName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "التاريخ: ${record.date}" + if (record.checkInTime.isNotBlank()) " • الساعة: ${record.checkInTime}" else "",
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
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = statusText,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = statusColor
                                        )
                                    }
                                }

                                if (noteText.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Notes, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = noteText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
