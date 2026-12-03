package com.example.presentation.assignments

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.PremiumCard
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditAssignmentScreen(
    assignmentId: String? = null,
    onNavigateBack: () -> Unit,
    viewModel: AddEditAssignmentViewModel = viewModel(factory = AppViewModelProvider)
) {
    LaunchedEffect(assignmentId) {
        viewModel.loadAssignment(assignmentId)
    }

    val isEditing by viewModel.isEditing.collectAsState()
    val title by viewModel.title.collectAsState()
    val description by viewModel.description.collectAsState()
    val instructions by viewModel.instructions.collectAsState()
    val subject by viewModel.subject.collectAsState()
    val maxScore by viewModel.maxScore.collectAsState()
    val startDate by viewModel.startDate.collectAsState()
    val startTime by viewModel.startTime.collectAsState()
    val dueDate by viewModel.dueDate.collectAsState()
    val dueTime by viewModel.dueTime.collectAsState()
    val attachmentUrl by viewModel.attachmentUrl.collectAsState()
    val attachmentName by viewModel.attachmentName.collectAsState()
    val isUploadingAttachment by viewModel.isUploadingAttachment.collectAsState()
    val uploadProgress by viewModel.uploadProgress.collectAsState()
    val preventLateSubmission by viewModel.preventLateSubmission.collectAsState()
    val allowResubmission by viewModel.allowResubmission.collectAsState()
    val submissionType by viewModel.submissionType.collectAsState()
    val reminderOption by viewModel.reminderOption.collectAsState()
    
    val classes by viewModel.classes.collectAsState()
    val selectedClassId by viewModel.selectedClassId.collectAsState()
    
    val isAllClassStudents by viewModel.isAllClassStudents.collectAsState()
    val classStudents by viewModel.classStudents.collectAsState()
    val selectedStudentIds by viewModel.selectedStudentIds.collectAsState()
    
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()

    var expandedClassDropdown by remember { mutableStateOf(false) }
    var expandedReminderDropdown by remember { mutableStateOf(false) }

    // Quick date helper function
    val setDueDateOffset: (Int) -> Unit = { daysOffset ->
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        viewModel.onDueDateChange(sdf.format(cal.time))
    }

    val setStartDateToday: () -> Unit = {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        viewModel.onStartDateChange(sdf.format(Date()))
    }

    val context = LocalContext.current

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            var fileName = "مرفق_الواجب"
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1 && cursor.moveToFirst()) {
                        fileName = cursor.getString(nameIndex) ?: fileName
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            viewModel.uploadAttachment(context, uri, fileName)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        if (isEditing) "تعديل الواجب" else "إنشاء واجب جديد",
                        fontWeight = FontWeight.Bold
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Section 1: Basic Info
                PremiumCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "المعلومات الأساسية",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        OutlinedTextField(
                            value = title,
                            onValueChange = { viewModel.onTitleChange(it) },
                            label = { Text("عنوان الواجب *") },
                            placeholder = { Text("مثال: حل تدريبات درس النحو ص ٤٥") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = subject,
                                onValueChange = { viewModel.onSubjectChange(it) },
                                label = { Text("المادة / الموضوع *") },
                                placeholder = { Text("لغة عربية") },
                                modifier = Modifier.weight(1.2f),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = maxScore,
                                onValueChange = { viewModel.onMaxScoreChange(it) },
                                label = { Text("الدرجة الكلية *") },
                                placeholder = { Text("100") },
                                modifier = Modifier.weight(0.8f),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true
                            )
                        }

                        OutlinedTextField(
                            value = description,
                            onValueChange = { viewModel.onDescriptionChange(it) },
                            label = { Text("وصف الواجب ومحتواه") },
                            placeholder = { Text("اكتب الأسئلة أو تفاصيل المطلوب حلّه...") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            minLines = 3
                        )

                        OutlinedTextField(
                            value = instructions,
                            onValueChange = { viewModel.onInstructionsChange(it) },
                            label = { Text("إرشادات وتعليمات التسليم للطلاب (اختياري)") },
                            placeholder = { Text("مثال: يرجى كتابة الإجابة بخط واضح وإرفاق صورة الحل أو ملف PDF") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            minLines = 2
                        )
                    }
                }

                // Section 2: Target Audience
                PremiumCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.Groups,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "الفصل والطلاب المستهدفين",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Class Selection Dropdown
                        ExposedDropdownMenuBox(
                            expanded = expandedClassDropdown,
                            onExpandedChange = { expandedClassDropdown = !expandedClassDropdown },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val selectedClass = classes.find { it.id == selectedClassId }
                            val displayValue = if (selectedClass != null) "${selectedClass.name} (${selectedClass.grade})" else ""
                            OutlinedTextField(
                                value = displayValue,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("الفصل المستهدف *") },
                                placeholder = { Text("اختر الفصل الدراسي") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedClassDropdown) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = expandedClassDropdown,
                                onDismissRequest = { expandedClassDropdown = false }
                            ) {
                                if (classes.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("لا توجد فصول، يرجى إنشاء فصل أولاً") },
                                        onClick = { expandedClassDropdown = false }
                                    )
                                } else {
                                    classes.forEach { classRoom ->
                                        DropdownMenuItem(
                                            text = { Text("${classRoom.name} - ${classRoom.grade}") },
                                            onClick = {
                                                viewModel.onClassSelected(classRoom.id)
                                                expandedClassDropdown = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Target Students Toggle
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "نطاق الواجب:",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isAllClassStudents,
                                    onClick = { viewModel.onIsAllClassStudentsChange(true) }
                                )
                                Text(
                                    text = "جميع طلاب الفصل الدراسي",
                                    modifier = Modifier.clickable { viewModel.onIsAllClassStudentsChange(true) },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = !isAllClassStudents,
                                    onClick = { viewModel.onIsAllClassStudentsChange(false) }
                                )
                                Text(
                                    text = "تخصيص طلاب محددين فقط",
                                    modifier = Modifier.clickable { viewModel.onIsAllClassStudentsChange(false) },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }

                            // If specific students selected, show list with checkboxes
                            if (!isAllClassStudents) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "المحدد: ${selectedStudentIds.size} من ${classStudents.size}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TextButton(onClick = { viewModel.selectAllStudents() }) {
                                            Text("تحديد الكل", style = MaterialTheme.typography.labelSmall)
                                        }
                                        TextButton(onClick = { viewModel.deselectAllStudents() }) {
                                            Text("إلغاء الكل", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }

                                if (classStudents.isEmpty()) {
                                    Text(
                                        text = "لا يوجد طلاب مسجلين في هذا الفصل حالياً",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 220.dp)
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        classStudents.forEach { student ->
                                            val isSelected = selectedStudentIds.contains(student.id)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(
                                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                                        else Color.Transparent
                                                    )
                                                    .clickable { viewModel.toggleStudentSelection(student.id) }
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Checkbox(
                                                    checked = isSelected,
                                                    onCheckedChange = { viewModel.toggleStudentSelection(student.id) }
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = student.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 3: Dates & Scheduling
                PremiumCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.Event,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "المواعيد الزمنية والتسليم",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Quick date shortcut chips
                        Text(
                            text = "اختصار لموعد التسليم:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = false,
                                onClick = { setDueDateOffset(1) },
                                label = { Text("غداً") }
                            )
                            FilterChip(
                                selected = false,
                                onClick = { setDueDateOffset(3) },
                                label = { Text("بعد 3 أيام") }
                            )
                            FilterChip(
                                selected = false,
                                onClick = { setDueDateOffset(7) },
                                label = { Text("بعد أسبوع") }
                            )
                        }

                        // Start Date & Time
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = startDate,
                                onValueChange = { viewModel.onStartDateChange(it) },
                                label = { Text("تاريخ البدء (اختياري)") },
                                placeholder = { Text("YYYY-MM-DD") },
                                trailingIcon = { 
                                    IconButton(onClick = { setStartDateToday() }) {
                                        Icon(Icons.Default.Today, contentDescription = "اليوم", tint = MaterialTheme.colorScheme.primary)
                                    }
                                },
                                modifier = Modifier.weight(1.2f),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = startTime,
                                onValueChange = { viewModel.onStartTimeChange(it) },
                                label = { Text("وقت البدء") },
                                placeholder = { Text("08:00") },
                                trailingIcon = { Icon(Icons.Default.Schedule, contentDescription = null) },
                                modifier = Modifier.weight(0.8f),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true
                            )
                        }

                        // Due Date & Time
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = dueDate,
                                onValueChange = { viewModel.onDueDateChange(it) },
                                label = { Text("تاريخ التسليم *") },
                                placeholder = { Text("YYYY-MM-DD") },
                                trailingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null) },
                                modifier = Modifier.weight(1.2f),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = dueTime,
                                onValueChange = { viewModel.onDueTimeChange(it) },
                                label = { Text("وقت التسليم") },
                                placeholder = { Text("23:59") },
                                trailingIcon = { Icon(Icons.Default.Schedule, contentDescription = null) },
                                modifier = Modifier.weight(0.8f),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true
                            )
                        }

                        // Prevent late submission switch
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "منع التسليم بعد الموعد المحدد",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "إغلاق الواجب نهائياً فور انتهاء الموعد",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preventLateSubmission,
                                onCheckedChange = { viewModel.onPreventLateSubmissionChange(it) }
                            )
                        }

                        // Allow resubmission switch
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "السماح بإعادة التسليم والتعديل",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "تمكين الطالب من تعديل إجابته وتسليمها مجدداً قبل التصحيح",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = allowResubmission,
                                onCheckedChange = { viewModel.onAllowResubmissionChange(it) }
                            )
                        }

                        // Reminder Options
                        ExposedDropdownMenuBox(
                            expanded = expandedReminderDropdown,
                            onExpandedChange = { expandedReminderDropdown = !expandedReminderDropdown },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val reminderText = when (reminderOption) {
                                "BEFORE_24H" -> "تذكير قبل 24 ساعة من الموعد"
                                "BEFORE_12H" -> "تذكير قبل 12 ساعة من الموعد"
                                "BEFORE_1H" -> "تذكير قبل ساعة واحدة من الموعد"
                                else -> "بدون تذكير مسبق"
                            }
                            OutlinedTextField(
                                value = reminderText,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("تذكير الطلاب التلقائي") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedReminderDropdown) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = expandedReminderDropdown,
                                onDismissRequest = { expandedReminderDropdown = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("بدون تذكير مسبق") },
                                    onClick = {
                                        viewModel.onReminderOptionChange("NONE")
                                        expandedReminderDropdown = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("تذكير قبل 24 ساعة من الموعد") },
                                    onClick = {
                                        viewModel.onReminderOptionChange("BEFORE_24H")
                                        expandedReminderDropdown = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("تذكير قبل 12 ساعة من الموعد") },
                                    onClick = {
                                        viewModel.onReminderOptionChange("BEFORE_12H")
                                        expandedReminderDropdown = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("تذكير قبل ساعة واحدة من الموعد") },
                                    onClick = {
                                        viewModel.onReminderOptionChange("BEFORE_1H")
                                        expandedReminderDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Section 3.5: Submission Method / Types
                PremiumCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.EditNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "طريقة التسليم المسموحة للطلاب",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Text(
                            text = "حدد كيف يُطلب من الطالب تقديم إجابته:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        com.example.domain.model.SubmissionType.values().forEach { type ->
                            val isSelected = submissionType == type
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                    )
                                    .clickable { viewModel.onSubmissionTypeChange(type) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { viewModel.onSubmissionTypeChange(type) }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = type.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = type.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 4: Attachments
                PremiumCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.AttachFile,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "المرفقات والملفات التوضيحية (اختياري)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Text(
                            text = "يمكنك إرفاق ملف PDF أو صورة توضيحية من جهازك، أو إدخال رابط مباشر.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // File Picker Button
                        OutlinedButton(
                            onClick = {
                                documentPickerLauncher.launch("*/*")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                Icons.Default.UploadFile,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "اختيار ملف من الجهاز (PDF / مستند / صورة)",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }

                        // Upload Progress Indicator
                        if (isUploadingAttachment) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "جاري رفع المرفق إلى السحابة...",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Text(
                                            text = "${(uploadProgress * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { uploadProgress },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                    )
                                }
                            }
                        }

                        // Selected Attachment Chip / Preview
                        if (attachmentName.isNotBlank() || attachmentUrl.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (attachmentName.endsWith(".pdf", ignoreCase = true) || attachmentUrl.contains("pdf", ignoreCase = true)) {
                                                    Icons.Default.PictureAsPdf
                                                } else {
                                                    Icons.Default.InsertDriveFile
                                                },
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = attachmentName.ifBlank { "مستند مرفق" },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = attachmentUrl.take(45),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            viewModel.removeAttachment()
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "إزالة المرفق",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Optional Manual Link Override
                        OutlinedTextField(
                            value = attachmentUrl,
                            onValueChange = { 
                                viewModel.onAttachmentUrlChange(it)
                                if (attachmentName.isBlank() && it.isNotBlank()) {
                                    viewModel.onAttachmentNameChange(it.substringAfterLast("/"))
                                }
                            },
                            label = { Text("أو أدخل رابط الملف المباشر (URL)") },
                            placeholder = { Text("https://example.com/worksheet.pdf") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(20.dp))
                            }
                        )
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.saveAssignment(isDraft = true, onComplete = onNavigateBack) },
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                        shape = RoundedCornerShape(14.dp),
                        enabled = !isLoading
                    ) {
                        Text(
                            text = "حفظ كمسودة",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Button(
                        onClick = { viewModel.saveAssignment(isDraft = false, onComplete = onNavigateBack) },
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Send, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                                Text(
                                    text = if (isEditing) "حفظ وتحديث" else "نشر الواجب للطلاب",
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
            
            error?.let { msg ->
                Snackbar(
                    modifier = Modifier
                        .padding(16.dp)
                        .align(Alignment.BottomCenter),
                    action = {
                        TextButton(onClick = { viewModel.clearError() }) {
                            Text("إخفاء")
                        }
                    }
                ) {
                    Text(msg)
                }
            }
        }
    }
}
