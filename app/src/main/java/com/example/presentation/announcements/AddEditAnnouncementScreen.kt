package com.example.presentation.announcements

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.AnnouncementStatus
import com.example.domain.model.AnnouncementTargetType
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.PremiumCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditAnnouncementScreen(
    announcementId: String?,
    viewModel: AddEditAnnouncementViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit
) {
    LaunchedEffect(announcementId) {
        viewModel.loadAnnouncement(announcementId)
    }

    val title by viewModel.title.collectAsState()
    val content by viewModel.content.collectAsState()
    val sectionId by viewModel.sectionId.collectAsState()
    val priority by viewModel.priority.collectAsState()
    val type by viewModel.type.collectAsState()
    val targetType by viewModel.targetType.collectAsState()
    val selectedClassId by viewModel.selectedClassId.collectAsState()
    val selectedStudentIds by viewModel.selectedStudentIds.collectAsState()
    val sectionStudents by viewModel.sectionStudents.collectAsState()
    val isPinned by viewModel.isPinned.collectAsState()
    val classes by viewModel.classes.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isSaved by viewModel.isSaved.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val showPublishConfirmation by viewModel.showPublishConfirmation.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    LaunchedEffect(isSaved) {
        if (isSaved) {
            onNavigateBack()
        }
    }

    // Publish Confirmation Dialog
    if (showPublishConfirmation) {
        val sectionName = if (sectionId == "school") "المدرسة الحكومية" else "حلقة ربيعة بن كعب الأسلمي"
        val targetName = when (targetType) {
            AnnouncementTargetType.ALL_STUDENTS -> "جميع طلاب قسم ($sectionName)"
            AnnouncementTargetType.SPECIFIC_CLASS -> {
                val c = classes.find { it.id == selectedClassId }
                if (c != null) "فصل: ${c.name}" else "فصل محدد"
            }
            AnnouncementTargetType.SPECIFIC_STUDENT -> {
                val count = selectedStudentIds.size
                if (count == 1) {
                    val st = sectionStudents.find { it.id == selectedStudentIds.firstOrNull() }
                    "الطالب: ${st?.name ?: "طالب محدد"}"
                } else {
                    "$count طلاب محددين من $sectionName"
                }
            }
        }
        val priorityName = when (priority) {
            "URGENT" -> "عاجل 🚨"
            "IMPORTANT" -> "مهم ⚡"
            else -> "عادي ℹ️"
        }

        AlertDialog(
            onDismissRequest = { viewModel.dismissPublishConfirmation() },
            icon = {
                Icon(
                    imageVector = Icons.Default.Campaign,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "تأكيد نشر الإعلان",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "هل أنت متأكد من رغبتك في نشر هذا الإعلان للطلاب؟",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "📢 العنوان: $title",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "🎯 القسم: $sectionName",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "👥 المستهدفون: $targetName",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "⚡ الأولوية: $priorityName",
                                fontSize = 13.sp,
                                color = when (priority) {
                                    "URGENT" -> Color(0xFFDC2626)
                                    "IMPORTANT" -> Color(0xFFD97706)
                                    else -> Color(0xFF16A34A)
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.saveAnnouncement(AnnouncementStatus.PUBLISHED) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("نعم، انشر الآن", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissPublishConfirmation() }) {
                    Text("تراجع")
                }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (announcementId.isNullOrBlank()) "إنشاء إعلان جديد" else "تعديل الإعلان",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.saveAnnouncement(AnnouncementStatus.DRAFT) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("save_draft_button"),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !isLoading
                    ) {
                        Icon(Icons.Default.SaveAs, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("حفظ كمسودة", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { viewModel.requestPublishConfirmation() },
                        modifier = Modifier
                            .weight(1.2f)
                            .height(52.dp)
                            .testTag("publish_announcement_button"),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("نشر الإعلان", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Card 1: Target Section Selection (📖 حلقة ربيعة / 🏫 المدرسة الحكومية)
            PremiumCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color(0xFFD97706), CircleShape)
                        )
                        Text(
                            text = "🎯 القسم المستهدف (إلزامي)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = "اختر القسم الذي يوجه إليه الإعلان لمنع اختلاط إعلانات الحلقة والمدرسة",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Quran Section Card
                        val isQuranSelected = sectionId != "school"
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (isQuranSelected) 1.5.dp else 1.dp,
                                    color = if (isQuranSelected) Color(0xFFD97706) else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { viewModel.updateSectionId("quran") }
                                .testTag("section_quran_option"),
                            color = if (isQuranSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.MenuBook,
                                    contentDescription = null,
                                    tint = if (isQuranSelected) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = "حلقة ربيعة",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (isQuranSelected) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "حلقة القرآن الكريم",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // School Section Card
                        val isSchoolSelected = sectionId == "school"
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (isSchoolSelected) 1.5.dp else 1.dp,
                                    color = if (isSchoolSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { viewModel.updateSectionId("school") }
                                .testTag("section_school_option"),
                            color = if (isSchoolSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.School,
                                    contentDescription = null,
                                    tint = if (isSchoolSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = "المدرسة الحكومية",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (isSchoolSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "التعليم الأكاديمي",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Card 2: Announcement Content Details
            PremiumCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "تفاصيل الإعلان 📢",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    OutlinedTextField(
                        value = title,
                        onValueChange = { viewModel.updateTitle(it) },
                        label = { Text("عنوان الإعلان *") },
                        placeholder = { Text("مثال: موعد اختبار التسميع الشهري") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("announcement_title_input"),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = content,
                        onValueChange = { viewModel.updateContent(it) },
                        label = { Text("نص ومحتوى الإعلان *") },
                        placeholder = { Text("اكتب تفاصيل الإعلان والتعليمات كاملة هنا...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .testTag("announcement_content_input"),
                        shape = RoundedCornerShape(12.dp),
                        maxLines = 6
                    )

                    // Priority Selector
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "⚡ أولوية الإعلان",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Normal
                            FilterChip(
                                selected = priority == "NORMAL",
                                onClick = { viewModel.updatePriority("NORMAL") },
                                label = { Text("عادي") },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(Color(0xFF10B981), CircleShape)
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                            // Important
                            FilterChip(
                                selected = priority == "IMPORTANT",
                                onClick = { viewModel.updatePriority("IMPORTANT") },
                                label = { Text("مهم ⚡") },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(Color(0xFFF59E0B), CircleShape)
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                            // Urgent
                            FilterChip(
                                selected = priority == "URGENT",
                                onClick = { viewModel.updatePriority("URGENT") },
                                label = { Text("عاجل 🚨") },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(Color(0xFFEF4444), CircleShape)
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Type Dropdown
                    var typeExpanded by remember { mutableStateOf(false) }
                    val types = listOf("عام", "تذكير", "هام", "إداري", "واجب", "اختبار")
                    ExposedDropdownMenuBox(
                        expanded = typeExpanded,
                        onExpandedChange = { typeExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = type,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("تصنيف الإعلان") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = typeExpanded,
                            onDismissRequest = { typeExpanded = false }
                        ) {
                            types.forEach { t ->
                                DropdownMenuItem(
                                    text = { Text(t) },
                                    onClick = {
                                        viewModel.updateType(t)
                                        typeExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Pin Checkbox
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isPinned,
                            onCheckedChange = { viewModel.updateIsPinned(it) },
                            modifier = Modifier.testTag("pin_announcement_checkbox")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "تثبيت الإعلان في الأعلى 📌",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "سيظهر الإعلان في مقدمة التنبيهات للطلاب",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Card 3: Target Audience (👥 المستهدفون)
            PremiumCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "👥 المستهدفون من الإعلان",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Target Type selector chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = targetType == AnnouncementTargetType.ALL_STUDENTS,
                            onClick = { viewModel.updateTargetType(AnnouncementTargetType.ALL_STUDENTS) },
                            label = { Text("جميع طلاب القسم") },
                            leadingIcon = if (targetType == AnnouncementTargetType.ALL_STUDENTS) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = targetType == AnnouncementTargetType.SPECIFIC_STUDENT,
                            onClick = { viewModel.updateTargetType(AnnouncementTargetType.SPECIFIC_STUDENT) },
                            label = { Text("طلاب محددون") },
                            leadingIcon = if (targetType == AnnouncementTargetType.SPECIFIC_STUDENT) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Specific Students Section
                    if (targetType == AnnouncementTargetType.SPECIFIC_STUDENT) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val sectionLabel = if (sectionId == "school") "المدرسة" else "الحلقة"
                                Text(
                                    text = "اختر الطلاب من $sectionLabel (${selectedStudentIds.size}/${sectionStudents.size}):",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                                Row {
                                    TextButton(onClick = { viewModel.setAllSectionStudentsSelected(true) }) {
                                        Text("تحديد الكل", fontSize = 12.sp)
                                    }
                                    TextButton(onClick = { viewModel.setAllSectionStudentsSelected(false) }) {
                                        Text("إلغاء", fontSize = 12.sp)
                                    }
                                }
                            }

                            if (sectionStudents.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "لا يوجد طلاب مسجلون في هذا القسم حالياً",
                                        modifier = Modifier.padding(12.dp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    sectionStudents.forEach { student ->
                                        val isSelected = selectedStudentIds.contains(student.id)
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { viewModel.toggleStudentSelection(student.id) },
                                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Checkbox(
                                                        checked = isSelected,
                                                        onCheckedChange = { viewModel.toggleStudentSelection(student.id) }
                                                    )
                                                    Column {
                                                        Text(
                                                            text = student.name,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 14.sp,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                        if (student.studentNumber.isNotBlank()) {
                                                            Text(
                                                                text = "رقم: ${student.studentNumber}",
                                                                fontSize = 11.sp,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }
                                                if (isSelected) {
                                                    Icon(
                                                        Icons.Default.CheckCircle,
                                                        contentDescription = null,
                                                        tint = Color(0xFF16A34A),
                                                        modifier = Modifier.size(18.dp)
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

            // Card 4: Expiration Date (Optional)
            val expiryDate by viewModel.expiryDate.collectAsState()
            val expiresAt by viewModel.expiresAt.collectAsState()

            PremiumCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "صلاحية الإعلان ⏳",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "يمكنك تحديد موعد لانتهاء الإعلان تلقائياً وإخفائه من قائمة التنبيهات",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = expiresAt == 0L,
                            onClick = { viewModel.updateExpiryDate("", 0L) },
                            label = { Text("دائم") }
                        )
                        FilterChip(
                            selected = expiresAt > 0L && expiryDate == "24 ساعة",
                            onClick = {
                                val cal = java.util.Calendar.getInstance()
                                cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
                                viewModel.updateExpiryDate("24 ساعة", cal.timeInMillis)
                            },
                            label = { Text("يوم واحد") }
                        )
                        FilterChip(
                            selected = expiresAt > 0L && expiryDate == "3 أيام",
                            onClick = {
                                val cal = java.util.Calendar.getInstance()
                                cal.add(java.util.Calendar.DAY_OF_YEAR, 3)
                                viewModel.updateExpiryDate("3 أيام", cal.timeInMillis)
                            },
                            label = { Text("3 أيام") }
                        )
                        FilterChip(
                            selected = expiresAt > 0L && expiryDate == "أسبوع",
                            onClick = {
                                val cal = java.util.Calendar.getInstance()
                                cal.add(java.util.Calendar.DAY_OF_YEAR, 7)
                                viewModel.updateExpiryDate("أسبوع", cal.timeInMillis)
                            },
                            label = { Text("أسبوع") }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
