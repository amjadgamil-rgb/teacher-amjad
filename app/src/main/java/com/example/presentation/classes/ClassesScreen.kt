package com.example.presentation.classes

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
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.ClassRoom
import com.example.domain.model.ClassStatus
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.PremiumCard
import com.example.ui.components.CompactSearchIconButton
import com.example.ui.components.UnifiedExpandableSearchBar
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassesScreen(
    onClassClick: (String) -> Unit = {},
    viewModel: ClassesViewModel = viewModel(factory = AppViewModelProvider)
) {
    val classes by viewModel.filteredClasses.collectAsState()
    val allClasses by viewModel.allClasses.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()

    var isSearchOpen by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var classToEdit by remember { mutableStateOf<ClassRoom?>(null) }
    var classToDelete by remember { mutableStateOf<ClassRoom?>(null) }
    var classToToggleStatus by remember { mutableStateOf<ClassRoom?>(null) }

    val activeCount = allClasses.count { it.status == ClassStatus.ACTIVE }
    val inactiveCount = allClasses.count { it.status == ClassStatus.INACTIVE }
    val totalStudents = allClasses.sumOf { it.studentCount }

    if (showAddDialog || classToEdit != null) {
        AddEditClassDialog(
            classRoom = classToEdit,
            onDismiss = { 
                showAddDialog = false
                classToEdit = null
            },
            onSave = { name, grade, description, academicYear, status ->
                if (classToEdit != null) {
                    viewModel.updateClassRoom(
                        classToEdit!!.copy(
                            name = name,
                            grade = grade,
                            description = description,
                            academicYear = academicYear,
                            status = status
                        )
                    )
                } else {
                    viewModel.addClassRoom(name, grade, description, academicYear, status)
                }
                showAddDialog = false
                classToEdit = null
            }
        )
    }

    if (classToDelete != null) {
        AlertDialog(
            onDismissRequest = { classToDelete = null },
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("حذف الفصل الدراسي", fontWeight = FontWeight.Bold) },
            text = { 
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("هل أنت متأكد من حذف فصل \"${classToDelete?.name}\"؟")
                    Text(
                        "ملاحظة: لن يتم حذف الطلاب أو سجلات درجاتهم أو واجباتهم؛ سيبقون مسجلين في النظام كطلاب غير محددين بفصل.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteClassRoom(classToDelete!!.id)
                        classToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("تأكيد الحذف", color = MaterialTheme.colorScheme.onError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { classToDelete = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (classToToggleStatus != null) {
        val isNowActive = classToToggleStatus?.status == ClassStatus.ACTIVE
        AlertDialog(
            onDismissRequest = { classToToggleStatus = null },
            icon = { 
                Icon(
                    if (isNowActive) Icons.Default.VisibilityOff else Icons.Default.Visibility, 
                    contentDescription = null, 
                    tint = if (isNowActive) WarningAmber else SuccessGreen
                ) 
            },
            title = { Text(if (isNowActive) "تعطيل الفصل الدراسي" else "تفعيل الفصل الدراسي", fontWeight = FontWeight.Bold) },
            text = { 
                Text(
                    if (isNowActive)
                        "عند تعطيل فصل \"${classToToggleStatus?.name}\"، سيبقى الفصل وبياناته وطلابه محفوظة بالكامل، ولكن سيتم تمييزه كغير نشط."
                    else
                        "هل تريد إعادة تنشيط فصل \"${classToToggleStatus?.name}\" للعام الدراسي الحالي؟"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        classToToggleStatus?.let { viewModel.toggleClassStatus(it) }
                        classToToggleStatus = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isNowActive) WarningAmber else SuccessGreen
                    )
                ) {
                    Text(
                        if (isNowActive) "تعطيل الفصل" else "تفعيل الفصل",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { classToToggleStatus = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Header
            TopAppBar(
                title = { 
                    Column {
                        Text("إدارة الفصول والمجموعات", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "$activeCount فصل نشط • $totalStudents طالب إجمالي",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    CompactSearchIconButton(
                        onClick = { isSearchOpen = !isSearchOpen },
                        hasActiveQuery = searchQuery.isNotEmpty()
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    FilledTonalButton(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("فصل جديد", fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )

            // Search Bar (ZERO vertical space when closed)
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                UnifiedExpandableSearchBar(
                    visible = isSearchOpen,
                    query = searchQuery,
                    onQueryChange = { viewModel.setSearchQuery(it) },
                    onClose = {
                        isSearchOpen = false
                        viewModel.setSearchQuery("")
                    },
                    placeholder = "بحث باسم الفصل، المرحلة، أو العام الدراسي..."
                )
            }

            // Filter Chips
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ClassFilterType.values()) { filter ->
                    val isSelected = selectedFilter == filter
                    val count = when (filter) {
                        ClassFilterType.ALL -> allClasses.size
                        ClassFilterType.ACTIVE -> activeCount
                        ClassFilterType.INACTIVE -> inactiveCount
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.setFilter(filter) },
                        label = { Text("${filter.title} ($count)") },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            // Content List
            if (classes.isEmpty() && !isLoading) {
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
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Class,
                                contentDescription = null,
                                modifier = Modifier.size(36.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            if (searchQuery.isNotBlank()) "لا توجد نتائج مطابقة لبحثك" else "لا توجد فصول دراسية حالياً",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            if (searchQuery.isNotBlank()) "جرب البحث بكلمة مختلفة" else "اضغط على زر (فصل جديد) بالأعلى لإضافة أول فصل دراسي",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (searchQuery.isBlank()) {
                            Button(
                                onClick = { showAddDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.padding(top = 8.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إضافة فصل جديد")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(classes, key = { it.id }) { classRoom ->
                        ClassRoomCard(
                            classRoom = classRoom,
                            onClick = { onClassClick(classRoom.id) },
                            onEdit = { classToEdit = classRoom },
                            onToggleStatus = { classToToggleStatus = classRoom },
                            onDelete = { classToDelete = classRoom }
                        )
                    }
                }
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

@Composable
fun ClassRoomCard(
    classRoom: ClassRoom,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onToggleStatus: () -> Unit,
    onDelete: () -> Unit
) {
    val isActive = classRoom.status == ClassStatus.ACTIVE

    PremiumCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Top Row: Class icon, Title, Grade, Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isActive) MaterialTheme.colorScheme.primaryContainer 
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Class,
                        contentDescription = null,
                        tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = classRoom.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        // Status Badge
                        Surface(
                            shape = RoundedCornerShape(6.dp),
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
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${classRoom.grade} • ${classRoom.academicYear}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Arrow indicator
                Icon(
                    imageVector = Icons.Default.ArrowForwardIos,
                    contentDescription = "تفاصيل الفصل",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }

            if (classRoom.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = classRoom.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(10.dp))

            // Bottom Metrics & Action buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Metrics
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Students count
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.People,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = NeonCyan
                        )
                        Text(
                            "${classRoom.studentCount} طالب",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Average score
                    if (classRoom.averageScore > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.Analytics,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = NeonBlue
                            )
                            Text(
                                "المعدل: ${classRoom.averageScore.toInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Actions: Toggle, Edit, Delete
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Toggle Status
                    IconButton(
                        onClick = onToggleStatus,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (isActive) Icons.Default.ToggleOn else Icons.Default.ToggleOff,
                            contentDescription = if (isActive) "تعطيل" else "تفعيل",
                            tint = if (isActive) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Edit
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "تعديل",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Delete
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "حذف",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditClassDialog(
    classRoom: ClassRoom?,
    onDismiss: () -> Unit,
    onSave: (name: String, grade: String, description: String, academicYear: String, status: ClassStatus) -> Unit
) {
    var name by remember { mutableStateOf(classRoom?.name ?: "") }
    var grade by remember { mutableStateOf(classRoom?.grade ?: "") }
    var description by remember { mutableStateOf(classRoom?.description ?: "") }
    var academicYear by remember { mutableStateOf(classRoom?.academicYear ?: "1447/1448 هـ") }
    var status by remember { mutableStateOf(classRoom?.status ?: ClassStatus.ACTIVE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    if (classRoom == null) Icons.Default.AddHome else Icons.Default.Edit, 
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    if (classRoom == null) "إضافة فصل دراسي جديد" else "تعديل بيانات الفصل", 
                    fontWeight = FontWeight.Bold
                ) 
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم الفصل (مثل: 7/1 أو أولى/أ)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = grade,
                    onValueChange = { grade = it },
                    label = { Text("المرحلة / الصف الدراسي (مثل: الصف السابع)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = academicYear,
                    onValueChange = { academicYear = it },
                    label = { Text("العام الدراسي") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("وصف الفصل أو ملاحظات (اختياري)") },
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Status selection
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("حالة الفصل:", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = status == ClassStatus.ACTIVE,
                            onClick = { status = ClassStatus.ACTIVE },
                            label = { Text("نشط") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SuccessGreen,
                                selectedLabelColor = Color.Black
                            )
                        )
                        FilterChip(
                            selected = status == ClassStatus.INACTIVE,
                            onClick = { status = ClassStatus.INACTIVE },
                            label = { Text("غير نشط") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = WarningAmber,
                                selectedLabelColor = Color.Black
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, grade, description, academicYear, status) },
                enabled = name.isNotBlank() && grade.isNotBlank(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (classRoom == null) "إضافة الفصل" else "حفظ التعديلات")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}
