package com.example.presentation.honor

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.*
import com.example.presentation.AppViewModelProvider
import com.example.presentation.honor.components.CertificateCardView
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CertificatesScreen(
    preselectedStudentId: String? = null,
    onNavigateBack: () -> Unit,
    viewModel: CertificatesViewModel = viewModel(factory = AppViewModelProvider)
) {
    val context = LocalContext.current
    val formState by viewModel.formState.collectAsState()
    val students by viewModel.students.collectAsState()
    val issuedCertificates by viewModel.issuedCertificates.collectAsState()

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var showStudentPicker by remember { mutableStateOf(false) }
    var viewingCertificate by remember { mutableStateOf<StudentCertificate?>(null) }

    LaunchedEffect(preselectedStudentId) {
        if (!preselectedStudentId.isNullOrBlank()) {
            viewModel.preselectStudentById(preselectedStudentId)
        }
    }

    LaunchedEffect(formState.saveSuccess) {
        if (formState.saveSuccess) {
            Toast.makeText(context, "تم حفظ واعتماد الشهادة بنجاح! 📜✨", Toast.LENGTH_LONG).show()
            viewModel.resetSaveSuccess()
            selectedTabIndex = 1 // Switch to archive
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFD4AF37)),
                            modifier = Modifier.size(34.dp)
                        ) {
                            androidx.compose.foundation.Image(
                                painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.ic_app_logo),
                                contentDescription = "شعار الأستاذ أمجد",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "شهادات التقدير والتحفيز",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = "إصدار ومشاركة الشهادات الرسمية المعتمدة بالشعار",
                                fontSize = 11.sp,
                                color = SecondaryAmber
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("btn_certificates_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "الرجوع",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceWhite
                )
            )
        },
        containerColor = BackgroundLight
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Tab Selector
            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = SurfaceWhite,
                contentColor = PrimaryTeal
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(imageVector = Icons.Default.AddModerator, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(text = "إصدار شهادة جديدة", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    },
                    modifier = Modifier.testTag("tab_issue_certificate")
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(imageVector = Icons.Default.HistoryEdu, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(text = "سجل الشهادات (${issuedCertificates.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    },
                    modifier = Modifier.testTag("tab_certificates_archive")
                )
            }

            if (selectedTabIndex == 0) {
                // Tab 1: Issue New Certificate
                IssueCertificateTabContent(
                    formState = formState,
                    onOpenStudentPicker = { showStudentPicker = true },
                    onSelectType = { viewModel.selectCertificateType(it) },
                    onSelectTheme = { viewModel.selectFrameTheme(it) },
                    onUpdateTitle = { viewModel.updateTitle(it) },
                    onUpdateBadge = { viewModel.updateBadgeTitle(it) },
                    onUpdateAppreciation = { viewModel.updateAppreciationText(it) },
                    onUpdateTeacherName = { viewModel.updateTeacherName(it) },
                    onUpdateTeacherTitle = { viewModel.updateTeacherTitle(it) },
                    onUpdateDate = { viewModel.updateIssueDate(it) },
                    onUpdateNote = { viewModel.updateRankOrScoreNote(it) },
                    onSaveCertificate = { viewModel.saveCertificate {} }
                )
            } else {
                // Tab 2: Issued Certificates Archive
                ArchiveTabContent(
                    certificates = issuedCertificates,
                    onViewCertificate = { viewingCertificate = it },
                    onDeleteCertificate = { viewModel.deleteCertificate(it.id) }
                )
            }
        }
    }

    // Student Picker Dialog
    if (showStudentPicker) {
        StudentPickerDialog(
            students = students,
            onDismiss = { showStudentPicker = false },
            onSelectStudent = { student ->
                viewModel.selectStudent(student)
                showStudentPicker = false
            }
        )
    }

    // Full Screen Viewing Dialog
    if (viewingCertificate != null) {
        Dialog(onDismissRequest = { viewingCertificate = null }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                shape = RoundedCornerShape(24.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, OutlineBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "عرض وثيقة الشهادة",
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 16.sp
                        )
                        IconButton(onClick = { viewingCertificate = null }) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = TextPrimary)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    CertificateCardView(
                        certificate = viewingCertificate!!,
                        showActions = true,
                        onDeleteClick = null
                    )
                }
            }
        }
    }
}

@Composable
private fun IssueCertificateTabContent(
    formState: CertificateFormState,
    onOpenStudentPicker: () -> Unit,
    onSelectType: (CertificateType) -> Unit,
    onSelectTheme: (CertificateFrameTheme) -> Unit,
    onUpdateTitle: (String) -> Unit,
    onUpdateBadge: (String) -> Unit,
    onUpdateAppreciation: (String) -> Unit,
    onUpdateTeacherName: (String) -> Unit,
    onUpdateTeacherTitle: (String) -> Unit,
    onUpdateDate: (String) -> Unit,
    onUpdateNote: (String) -> Unit,
    onSaveCertificate: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("issue_certificate_form"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Student Selection Card
        item {
            Text(
                text = "1. اختيار الطالب المكرم:",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = PrimaryTeal
            )
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenStudentPicker() }
                    .testTag("btn_select_student_trigger"),
                shape = RoundedCornerShape(16.dp),
                color = SurfaceWhite,
                border = BorderStroke(
                    1.dp,
                    if (formState.selectedStudent != null) PrimaryTeal else OutlineBorder
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (formState.selectedStudent != null) {
                        val std = formState.selectedStudent
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(PrimaryContainerTeal),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (std.isQuranStudent) "🕌" else "🏫",
                                    fontSize = 20.sp
                                )
                            }
                            Column {
                                Text(
                                    text = std.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${std.sectionDisplayName} • ${std.studentNumber}",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.PersonSearch, contentDescription = null, tint = PrimaryTeal)
                            Text(
                                text = "اضغط هنا لاختيار الطالب المراد تكريمه...",
                                fontSize = 13.sp,
                                color = TextSecondary
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        tint = PrimaryTeal
                    )
                }
            }
        }

        // 2. Certificate Type Selector
        item {
            Text(
                text = "2. نوع الشهادة والمناسبة:",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = PrimaryTeal
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(CertificateType.values()) { type ->
                    val isSelected = formState.certificateType == type
                    Surface(
                        modifier = Modifier
                            .clickable { onSelectType(type) }
                            .testTag("type_chip_${type.name}"),
                        shape = RoundedCornerShape(50.dp),
                        color = if (isSelected) PrimaryContainerTeal else SurfaceWhite,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) PrimaryTeal else OutlineBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = type.iconEmoji, fontSize = 16.sp)
                            Text(
                                text = type.title,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) PrimaryTeal else TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // 3. Frame & Theme Color Selector
        item {
            Text(
                text = "3. نمط الإطار والسمة الجمالية:",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = PrimaryTeal
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CertificateFrameTheme.values().forEach { theme ->
                    val isSelected = formState.frameTheme == theme
                    val color = Color(theme.primaryColorHex)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectTheme(theme) }
                            .testTag("theme_chip_${theme.name}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) color.copy(alpha = 0.14f) else SurfaceWhite,
                        border = BorderStroke(
                            if (isSelected) 1.5.dp else 1.dp,
                            if (isSelected) color else OutlineBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = theme.displayName,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) color else TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // 4. Custom Title & Badge
        item {
            Text(
                text = "4. عنوان الشهادة والوسام التكريمي:",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = PrimaryTeal
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = formState.title,
                onValueChange = onUpdateTitle,
                label = { Text("عنوان الشهادة الرئيسي", color = TextSecondary) },
                colors = defaultTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = formState.badgeTitle,
                    onValueChange = onUpdateBadge,
                    label = { Text("مسمى الوسام التكريمي", color = TextSecondary) },
                    colors = defaultTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = formState.rankOrScoreNote,
                    onValueChange = onUpdateNote,
                    label = { Text("ملاحظة التقدير / النسبة", color = TextSecondary) },
                    colors = defaultTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 5. Appreciation Text Editor
        item {
            Text(
                text = "5. نص الإشادة والتكريم:",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = PrimaryTeal
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = formState.appreciationText,
                onValueChange = onUpdateAppreciation,
                minLines = 3,
                maxLines = 5,
                colors = defaultTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 6. Teacher Signature & Date
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = formState.teacherName,
                    onValueChange = onUpdateTeacherName,
                    label = { Text("اسم المعلم المعتمد", color = TextSecondary) },
                    colors = defaultTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = formState.issueDate,
                    onValueChange = onUpdateDate,
                    label = { Text("تاريخ الإصدار", color = TextSecondary) },
                    colors = defaultTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 7. Error Message Banner
        if (formState.errorMessage != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ErrorContainer,
                    border = BorderStroke(1.dp, ErrorRed)
                ) {
                    Text(
                        text = formState.errorMessage!!,
                        color = ErrorRed,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // 8. Live Interactive Preview Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "👁️ المعاينة الحية للشهادة (قبل الاعتماد):",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = PrimaryTeal
                )
                Text(
                    text = "تصميم احترافي قابل للطباعة",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }

        // 9. Live Preview Render
        item {
            val previewCertificate = StudentCertificate(
                id = "preview",
                studentId = formState.selectedStudent?.id ?: "",
                studentName = formState.selectedStudent?.name ?: "اسم الطالب المكرم",
                studentNumber = formState.selectedStudent?.studentNumber ?: "Q001",
                sectionName = formState.selectedStudent?.sectionDisplayName ?: "حلقة ربيعة بن كعب الأسلمي",
                certificateType = formState.certificateType,
                title = formState.title.ifBlank { formState.certificateType.defaultTitle },
                badgeTitle = formState.badgeTitle.ifBlank { formState.certificateType.defaultBadge },
                appreciationText = formState.appreciationText.ifBlank { formState.certificateType.defaultAppreciationText },
                issueDate = formState.issueDate,
                teacherName = formState.teacherName,
                teacherTitle = formState.teacherTitle,
                frameTheme = formState.frameTheme,
                rankOrScoreNote = formState.rankOrScoreNote
            )

            CertificateCardView(
                certificate = previewCertificate,
                showActions = false
            )
        }

        // 10. Issue & Save Button
        item {
            Button(
                onClick = onSaveCertificate,
                enabled = !formState.isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("btn_confirm_issue_certificate")
            ) {
                if (formState.isSaving) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "اعتماد وحفظ الشهادة رسمياً",
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ArchiveTabContent(
    certificates: List<StudentCertificate>,
    onViewCertificate: (StudentCertificate) -> Unit,
    onDeleteCertificate: (StudentCertificate) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(certificates, searchQuery) {
        if (searchQuery.isBlank()) certificates
        else certificates.filter {
            it.studentName.contains(searchQuery, ignoreCase = true) ||
            it.title.contains(searchQuery, ignoreCase = true) ||
            it.studentNumber.contains(searchQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("certificates_archive_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("بحث في سجل الشهادات الصادرة...", color = TextSecondary, fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) },
                colors = defaultTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (filtered.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.WorkspacePremium,
                        contentDescription = null,
                        tint = Color(0xFF475569),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "لا توجد شهادات صادرة حتى الآن",
                        color = Color(0xFF94A3B8),
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            items(
                items = filtered,
                key = { it.id }
            ) { cert ->
                CertificateCardView(
                    certificate = cert,
                    showActions = true,
                    onDeleteClick = { onDeleteCertificate(cert) }
                )
            }
        }
    }
}

@Composable
private fun StudentPickerDialog(
    students: List<Student>,
    onDismiss: () -> Unit,
    onSelectStudent: (Student) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(students, query) {
        if (query.isBlank()) students
        else students.filter {
            it.name.contains(query, ignoreCase = true) ||
            it.studentNumber.contains(query, ignoreCase = true)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.75f),
            shape = RoundedCornerShape(24.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, OutlineBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "اختر الطالب للتكريم",
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 16.sp
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = TextPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("بحث باسم الطالب...", color = TextSecondary, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) },
                    colors = defaultTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id.ifBlank { it.name } }) { student ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectStudent(student) }
                                .testTag("picker_student_${student.id}"),
                            shape = RoundedCornerShape(16.dp),
                            color = SurfaceSubtle,
                            border = BorderStroke(1.dp, OutlineBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (student.isQuranStudent) "🕌" else "🏫",
                                    fontSize = 18.sp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = student.name,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "${student.sectionDisplayName} • ${student.studentNumber}",
                                        fontSize = 12.sp,
                                        color = TextSecondary
                                    )
                                }
                                Text(
                                    text = "${student.averageScore}%",
                                    fontWeight = FontWeight.Bold,
                                    color = SuccessGreen,
                                    fontSize = 12.sp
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
private fun defaultTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = SurfaceSubtle,
    unfocusedContainerColor = SurfaceSubtle,
    focusedBorderColor = PrimaryTeal,
    unfocusedBorderColor = OutlineBorder,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary
)
