package com.example.presentation.students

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
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.*
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.PremiumCard
import com.example.ui.components.StudentStatusBadge
import com.example.ui.theme.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDetailScreen(
    studentId: String,
    onNavigateBack: () -> Unit,
    onEditClick: (String) -> Unit,
    onNavigateToAttendance: () -> Unit = {},
    onNavigateToQuran: () -> Unit = {},
    onNavigateToAssignments: () -> Unit = {},
    onNavigateToExams: () -> Unit = {},
    onNavigateToReports: () -> Unit = {},
    onNavigateToPerformance: () -> Unit = {},
    onNavigateToChat: (String, String) -> Unit = { _, _ -> },
    onAwardCertificate: (String) -> Unit = {},
    viewModel: StudentDetailViewModel = viewModel(factory = AppViewModelProvider)
) {
    LaunchedEffect(studentId) {
        viewModel.loadStudent(studentId)
    }

    val student by viewModel.student.collectAsState()
    val classRoom by viewModel.classRoom.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val assignments by viewModel.assignments.collectAsState()
    val submissions by viewModel.submissions.collectAsState()
    val exams by viewModel.exams.collectAsState()
    val examSubmissions by viewModel.examSubmissions.collectAsState()
    val attendanceRecords by viewModel.attendanceRecords.collectAsState()
    val quranRecitations by viewModel.quranRecitations.collectAsState()
    val studentNotes by viewModel.studentNotes.collectAsState()
    val activityTimeline by viewModel.activityTimeline.collectAsState()
    val followUpAlerts by viewModel.followUpAlerts.collectAsState()

    val isLoading by viewModel.isLoading.collectAsState()
    val isActionLoading by viewModel.isActionLoading.collectAsState()
    val message by viewModel.message.collectAsState()
    val error by viewModel.error.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    LaunchedEffect(error) {
        error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showStatusChangeDialog by remember { mutableStateOf(false) }
    var showAddNoteDialog by remember { mutableStateOf(false) }
    var noteToEdit by remember { mutableStateOf<StudentNote?>(null) }
    var noteToDelete by remember { mutableStateOf<StudentNote?>(null) }
    var showMenu by remember { mutableStateOf(false) }

    // Dialog details states
    var selectedRecitationDetail by remember { mutableStateOf<QuranRecitationRecord?>(null) }
    var selectedExamSubmissionDetail by remember { mutableStateOf<Pair<ExamSubmission, Exam?>?>(null) }
    var selectedAssignmentDetail by remember { mutableStateOf<Pair<Submission?, Assignment>?>(null) }

    // Dialogs
    // 1. Delete Student Confirmation Dialog
    if (showDeleteDialog && student != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(32.dp)) },
            title = { Text("تأكيد حذف ملف الطالب نهائياً", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("هل أنت متأكد من رغبتك في حذف ملف الطالب \"${student?.name}\"؟")
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = "تحذير: هذا الإجراء نهائي ولا يمكن التراجع عنه. سيتم مسح سجلات وبيانات الطالب من النظام المحلي.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteStudent(studentId, onDeleted = onNavigateBack)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("حذف الطالب نهائياً", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("إلغاء وتراجع")
                }
            }
        )
    }

    // 2. Change Student Status Confirmation Dialog
    if (showStatusChangeDialog && student != null) {
        val willDeactivate = student?.status == StudentStatus.ACTIVE
        AlertDialog(
            onDismissRequest = { showStatusChangeDialog = false },
            icon = {
                Icon(
                    imageVector = if (willDeactivate) Icons.Default.Block else Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = if (willDeactivate) Color(0xFFEF4444) else Color(0xFF10B981),
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = if (willDeactivate) "تأكيد تعطيل حساب الطالب" else "تأكيد تفعيل حساب الطالب",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (willDeactivate)
                        "هل أنت متأكد من تعطيل حساب الطالب \"${student?.name}\"؟ لن يتمكن الطالب من تسجيل الدخول أو استلام الإعلانات والمهام الجديدة حتى يتم إعادة تفعيله."
                    else
                        "هل تريد تفعيل حساب الطالب \"${student?.name}\" وتمكينه من استخدام النظام ومتابعة الأنشطة؟"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showStatusChangeDialog = false
                        viewModel.toggleStudentStatus()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (willDeactivate) Color(0xFFEF4444) else Color(0xFF10B981)
                    )
                ) {
                    Text(
                        text = if (willDeactivate) "تأكيد التعطيل" else "تأكيد التفعيل",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showStatusChangeDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // 3. Delete Student Note Confirmation Dialog
    if (noteToDelete != null) {
        AlertDialog(
            onDismissRequest = { noteToDelete = null },
            icon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("تأكيد حذف الملاحظة", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("هل أنت متأكد من حذف هذه الملاحظة المسجلة على الطالب؟")
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = "\"${noteToDelete?.text}\"",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(8.dp),
                            maxLines = 3
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        noteToDelete?.let { viewModel.deleteNote(it.id) }
                        noteToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("حذف الملاحظة", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { noteToDelete = null }) {
                    Text("تراجع")
                }
            }
        )
    }

    if (showAddNoteDialog || noteToEdit != null) {
        AddEditNoteDialog(
            initialNote = noteToEdit,
            onDismiss = {
                showAddNoteDialog = false
                noteToEdit = null
            },
            onSave = { text ->
                if (noteToEdit != null) {
                    viewModel.updateNote(noteToEdit!!.id, text) {
                        showAddNoteDialog = false
                        noteToEdit = null
                    }
                } else {
                    viewModel.addNote(text) {
                        showAddNoteDialog = false
                    }
                }
            }
        )
    }

    selectedRecitationDetail?.let { rec ->
        RecitationDetailDialog(record = rec, onDismiss = { selectedRecitationDetail = null })
    }

    selectedExamSubmissionDetail?.let { (sub, exam) ->
        ExamSubmissionDetailDialog(submission = sub, exam = exam, onDismiss = { selectedExamSubmissionDetail = null })
    }

    selectedAssignmentDetail?.let { (sub, assign) ->
        AssignmentSubmissionDetailDialog(submission = sub, assignment = assign, onDismiss = { selectedAssignmentDetail = null })
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            com.example.ui.components.AppTopBar(
                title = student?.name?.ifBlank { "ملف الطالب" } ?: "ملف الطالب",
                subtitle = classRoom?.name,
                onNavigateBack = onNavigateBack
            ) {
                if (student != null) {
                    IconButton(onClick = { onEditClick(studentId) }) {
                        Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = PrimaryTeal)
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "المزيد", tint = TextPrimary)
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier.background(SurfaceWhite)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (student?.status == StudentStatus.ACTIVE) "تعطيل الحساب" else "تفعيل الحساب",
                                        color = TextPrimary
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        if (student?.status == StudentStatus.ACTIVE) Icons.Default.Block else Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = if (student?.status == StudentStatus.ACTIVE) ErrorRed else SuccessGreen
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    showStatusChangeDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("إضافة ملاحظة", color = TextPrimary) },
                                leadingIcon = { Icon(Icons.Default.AddComment, contentDescription = null, tint = PrimaryTeal) },
                                onClick = {
                                    showMenu = false
                                    showAddNoteDialog = true
                                }
                            )
                            HorizontalDivider(color = OutlineBorder)
                            DropdownMenuItem(
                                text = { Text("حذف الطالب", color = ErrorRed) },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = ErrorRed) },
                                onClick = {
                                    showMenu = false
                                    showDeleteDialog = true
                                }
                            )
                        }
                    }
                }
            }
        },
        containerColor = BackgroundLight
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (isLoading && student == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (student == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(Icons.Default.PersonOff, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
                        Text("لم يتم العثور على بيانات الطالب", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = onNavigateBack) {
                            Text("العودة للقائمة")
                        }
                    }
                }
            } else {
                val currentStudent = student!!

                // Real Calculated Statistics
                val totalAtt = attendanceRecords.size
                val presentCount = attendanceRecords.count { it.status == AttendanceStatus.PRESENT }
                val lateCount = attendanceRecords.count { it.status == AttendanceStatus.LATE }
                val absentCount = attendanceRecords.count { it.status == AttendanceStatus.ABSENT }
                val excusedCount = attendanceRecords.count { it.status == AttendanceStatus.EXCUSED }
                val attendanceRate: String = if (totalAtt > 0) {
                    "${((presentCount + lateCount) * 100 / totalAtt)}%"
                } else {
                    "لا توجد بيانات"
                }

                val recitationAvg: String = if (quranRecitations.isNotEmpty()) {
                    "${quranRecitations.map { it.score }.average().toInt()}%"
                } else {
                    "لا توجد بيانات"
                }

                val examAvg: String = if (examSubmissions.isNotEmpty()) {
                    "${examSubmissions.map { it.percentage }.average().toInt()}%"
                } else {
                    "لا توجد بيانات"
                }

                val totalAssigns = assignments.size
                val submittedAssigns = submissions.count {
                    it.status == SubmissionStatus.SUBMITTED || it.status == SubmissionStatus.LATE || it.status == SubmissionStatus.GRADED
                }
                val assignmentsRatio: String = if (totalAssigns > 0) {
                    "$submittedAssigns / $totalAssigns"
                } else {
                    "لا توجد بيانات"
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    // 1. Header Profile Banner
                    item {
                        StudentHeaderCard(
                            student = currentStudent,
                            classRoomName = classRoom?.name ?: currentStudent.classRoom.ifBlank { currentStudent.grade }
                        )
                    }

                    // 2. Top Fast Summary Cards
                    item {
                        QuickStatsRow(
                            attendanceRate = attendanceRate,
                            recitationAvg = recitationAvg,
                            examAvg = examAvg,
                            assignmentsRatio = assignmentsRatio
                        )
                    }

                    // Quick Actions
                    item {
                        val secId = if (currentStudent.studentType.equals("quran", ignoreCase = true) || currentStudent.classRoom.contains("حلقة")) "quran" else "school"
                        val convId = "conv_${secId}_${currentStudent.id}"
                        StudentQuickActionsRow(
                            onNavigateToAttendance = onNavigateToAttendance,
                            onNavigateToQuran = onNavigateToQuran,
                            onNavigateToAssignments = onNavigateToAssignments,
                            onNavigateToExams = onNavigateToExams,
                            onNavigateToReports = onNavigateToReports,
                            onNavigateToPerformance = onNavigateToPerformance,
                            onNavigateToChat = { onNavigateToChat(convId, currentStudent.id) },
                            onAwardCertificate = { onAwardCertificate(currentStudent.id) },
                            onAddNote = { showAddNoteDialog = true }
                        )
                    }
                    
                    // 3. Navigation Tabs
                    item {
                        TabsSection(
                            selectedTab = selectedTab,
                            onTabSelected = { viewModel.selectTab(it) }
                        )
                    }

                    // 4. Tab Content
                    when (selectedTab) {
                        StudentProfileTab.OVERVIEW -> {
                            item {
                                OverviewTabContent(
                                    student = currentStudent,
                                    attendanceRate = attendanceRate,
                                    presentCount = presentCount,
                                    absentCount = absentCount,
                                    lastRecitation = quranRecitations.firstOrNull(),
                                    lastExamSubmission = examSubmissions.firstOrNull()?.let { sub ->
                                        Pair(sub, exams.find { it.id == sub.examId })
                                    },
                                    lastAssignmentSubmission = submissions.firstOrNull()?.let { sub ->
                                        Pair(sub, assignments.find { it.id == sub.assignmentId })
                                    },
                                    followUpAlerts = followUpAlerts,
                                    activityTimeline = activityTimeline,
                                    onRecitationClick = { selectedRecitationDetail = it },
                                    onExamClick = { sub, exam -> selectedExamSubmissionDetail = Pair(sub, exam) },
                                    onAssignmentClick = { sub, assign ->
                                        selectedAssignmentDetail = Pair(sub, assign)
                                    }
                                )
                            }
                        }

                        StudentProfileTab.ATTENDANCE -> {
                            item {
                                AttendanceTabContent(
                                    attendanceRate = attendanceRate,
                                    totalDays = totalAtt,
                                    presentDays = presentCount,
                                    absentDays = absentCount,
                                    excusedDays = excusedCount,
                                    lateDays = lateCount,
                                    records = attendanceRecords
                                )
                            }
                        }

                        StudentProfileTab.RECITATION -> {
                            item {
                                RecitationTabContent(
                                    records = quranRecitations,
                                    onRecordClick = { selectedRecitationDetail = it }
                                )
                            }
                        }

                        StudentProfileTab.EXAMS -> {
                            item {
                                ExamsTabContent(
                                    exams = exams,
                                    submissions = examSubmissions,
                                    onExamClick = { sub, exam ->
                                        selectedExamSubmissionDetail = Pair(sub, exam)
                                    }
                                )
                            }
                        }

                        StudentProfileTab.ASSIGNMENTS -> {
                            item {
                                AssignmentsTabContent(
                                    assignments = assignments,
                                    submissions = submissions,
                                    onAssignmentClick = { sub, assign ->
                                        selectedAssignmentDetail = Pair(sub, assign)
                                    }
                                )
                            }
                        }

                        StudentProfileTab.NOTES -> {
                            item {
                                NotesTabContent(
                                    notes = studentNotes,
                                    onAddNote = { showAddNoteDialog = true },
                                    onEditNote = { noteToEdit = it },
                                    onDeleteNote = { noteToDelete = it }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Component: Header Profile Compact Section (No Big Card)
// -------------------------------------------------------------
@Composable
private fun StudentHeaderCard(
    student: Student,
    classRoomName: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder),
        shadowElevation = 0.5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(PrimaryContainerTeal)
                        .border(1.dp, PrimaryTeal.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (!student.avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(student.avatarUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = student.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = student.name,
                            tint = PrimaryTeal,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = student.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (student.studentNumber.isNotBlank()) {
                        Text(
                            text = "#${student.studentNumber}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PrimaryTeal,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(
                        text = classRoomName,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        fontSize = 12.sp
                    )

                    StudentStatusBadge(
                        status = student.status,
                        modifier = Modifier.wrapContentWidth()
                    )
                }
            }

            if (student.phone.isNotBlank() || student.email.isNotBlank()) {
                HorizontalDivider(color = OutlineBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (student.phone.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(14.dp), tint = PrimaryTeal)
                            Text(student.phone, style = MaterialTheme.typography.bodySmall, color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                    if (student.email.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(14.dp), tint = PrimaryTeal)
                            Text(student.email, style = MaterialTheme.typography.bodySmall, color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Component: Quick Summary Cards
// -------------------------------------------------------------
@Composable
private fun QuickStatsRow(
    attendanceRate: String,
    recitationAvg: String,
    examAvg: String,
    assignmentsRatio: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatCard(
                title = "نسبة الحضور",
                value = attendanceRate,
                icon = Icons.Default.EventAvailable,
                iconTint = SuccessGreen,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "متوسط التسميع",
                value = recitationAvg,
                icon = Icons.Default.MenuBook,
                iconTint = Color(0xFF64B5F6),
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatCard(
                title = "الواجبات",
                value = assignmentsRatio,
                icon = Icons.Default.Assignment,
                iconTint = Color(0xFFCE93D8),
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "الاختبارات",
                value = examAvg,
                icon = Icons.Default.Quiz,
                iconTint = WarningAmber,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                style = if (value == "لا توجد بيانات") MaterialTheme.typography.bodySmall else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (value == "لا توجد بيانات") TextSecondary else TextPrimary,
                fontSize = if (value == "لا توجد بيانات") 12.sp else 16.sp
            )
        }
    }
}

// -------------------------------------------------------------
// Component: Navigation Tabs
// -------------------------------------------------------------
@Composable
private fun TabsSection(
    selectedTab: StudentProfileTab,
    onTabSelected: (StudentProfileTab) -> Unit
) {
    ScrollableTabRow(
        selectedTabIndex = selectedTab.ordinal,
        edgePadding = 16.dp,
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.primary,
        divider = { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)) }
    ) {
        StudentProfileTab.entries.forEach { tab ->
            val isSelected = selectedTab == tab
            Tab(
                selected = isSelected,
                onClick = { onTabSelected(tab) },
                text = {
                    Text(
                        text = tab.title,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            )
        }
    }
}

// -------------------------------------------------------------
// TAB 1: OVERVIEW CONTENT
// -------------------------------------------------------------
@Composable
private fun OverviewTabContent(
    student: Student,
    attendanceRate: String,
    presentCount: Int,
    absentCount: Int,
    lastRecitation: QuranRecitationRecord?,
    lastExamSubmission: Pair<ExamSubmission, Exam?>?,
    lastAssignmentSubmission: Pair<Submission?, Assignment?>?,
    followUpAlerts: List<FollowUpAlertItem>,
    activityTimeline: List<ActivityTimelineItem>,
    onRecitationClick: (QuranRecitationRecord) -> Unit,
    onExamClick: (ExamSubmission, Exam?) -> Unit,
    onAssignmentClick: (Submission?, Assignment) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        
        // Personal Info Card
        PersonalInfoCard(student)
        
        // Follow-Up Alerts (تنبيهات المتابعة)
        if (followUpAlerts.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.NotificationImportant, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                    Text("تنبيهات المتابعة الأكاديمية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                }
                followUpAlerts.forEach { alert ->
                    AlertCard(alert = alert)
                }
            }
        } else {
            Card(
                colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.1f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen)
                    Text("الطالب منتظم ومستقر، ولا توجد تنبيهات متابعة حالية ✨", style = MaterialTheme.typography.bodyMedium, color = SuccessGreen, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Summary of Milestones (ملخص أبرز المحطات)
        Text("أحدث المحطات الأكاديمية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        // Last Recitation Card
        if (lastRecitation != null) {
            MilestoneCard(
                title = "آخر جلسة تسميع",
                mainText = "${lastRecitation.effectiveSurahName} (الآيات ${lastRecitation.fromAyah}-${lastRecitation.toAyah})",
                subText = "النوع: ${lastRecitation.type.displayName} - التاريخ: ${lastRecitation.date}",
                badge = "${lastRecitation.score}%",
                badgeColor = if (lastRecitation.score >= 85) SuccessGreen else WarningAmber,
                icon = Icons.Default.MenuBook,
                onClick = { onRecitationClick(lastRecitation) }
            )
        } else {
            EmptySectionCard(text = "لا توجد جلسات تسميع مسجلة بعد")
        }

        // Last Exam Card
        if (lastExamSubmission != null) {
            val (sub, exam) = lastExamSubmission
            MilestoneCard(
                title = "آخر اختبار",
                mainText = exam?.title ?: "اختبار",
                subText = "الدرجة: ${sub.score}/${sub.maxScore} - الحالة: ${if (sub.status == ExamSubmissionStatus.COMPLETED) "مكتمل" else "قيد المراجعة"}",
                badge = "${sub.percentage.toInt()}%",
                badgeColor = if (sub.percentage >= 80) SuccessGreen else WarningAmber,
                icon = Icons.Default.Quiz,
                onClick = { onExamClick(sub, exam) }
            )
        } else {
            EmptySectionCard(text = "لا توجد اختبارات مؤداة بعد")
        }

        // Last Assignment Card
        if (lastAssignmentSubmission?.second != null) {
            val (sub, assign) = lastAssignmentSubmission
            val statusText = when {
                sub?.status == SubmissionStatus.GRADED -> "تم التصحيح (${sub.score}/${assign?.effectiveMaxScore ?: 10})"
                sub?.isLate == true -> "تم التسليم متأخراً"
                sub?.status == SubmissionStatus.SUBMITTED -> "تم التسليم"
                else -> "لم يسلم بعد"
            }
            MilestoneCard(
                title = "آخر واجب",
                mainText = assign?.title ?: "واجب",
                subText = "الموعد النهائي: ${assign?.dueDate?.ifBlank { "غير محدد" } ?: "غير محدد"}",
                badge = statusText,
                badgeColor = if (sub != null) SuccessGreen else MaterialTheme.colorScheme.error,
                icon = Icons.Default.Assignment,
                onClick = { assign?.let { onAssignmentClick(sub, it) } }
            )
        } else {
            EmptySectionCard(text = "لا توجد واجبات مسجلة بعد")
        }

        // Recent Activity Feed (آخر نشاط زمني)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("سجل النشاط الأخير", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        if (activityTimeline.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                activityTimeline.forEach { activity ->
                    ActivityTimelineCard(item = activity)
                }
            }
        } else {
            EmptySectionCard(text = "لا توجد أنشطة مسجلة حتى الآن")
        }
    }
}

@Composable
private fun AlertCard(alert: FollowUpAlertItem) {
    val bgColor = when (alert.severity) {
        AlertSeverity.DANGER -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
        AlertSeverity.WARNING -> WarningAmber.copy(alpha = 0.15f)
        AlertSeverity.INFO -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
    }
    val contentColor = when (alert.severity) {
        AlertSeverity.DANGER -> MaterialTheme.colorScheme.error
        AlertSeverity.WARNING -> WarningAmber
        AlertSeverity.INFO -> MaterialTheme.colorScheme.primary
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = contentColor, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = alert.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = contentColor)
                    Surface(shape = RoundedCornerShape(6.dp), color = contentColor.copy(alpha = 0.2f)) {
                        Text(text = alert.category, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), color = contentColor)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = alert.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun MilestoneCard(
    title: String,
    mainText: String,
    subText: String,
    badge: String,
    badgeColor: Color,
    icon: ImageVector,
    onClick: () -> Unit
) {
    PremiumCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(24.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(mainText, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Surface(shape = RoundedCornerShape(8.dp), color = badgeColor.copy(alpha = 0.15f)) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun ActivityTimelineCard(item: ActivityTimelineItem) {
    val icon = when (item.type) {
        ActivityType.ATTENDANCE -> Icons.Default.EventAvailable
        ActivityType.RECITATION -> Icons.Default.MenuBook
        ActivityType.EXAM -> Icons.Default.Quiz
        ActivityType.ASSIGNMENT -> Icons.Default.Assignment
        ActivityType.NOTE -> Icons.AutoMirrored.Filled.Notes
    }

    val iconColor = when (item.type) {
        ActivityType.ATTENDANCE -> if (item.isPositive) SuccessGreen else MaterialTheme.colorScheme.error
        ActivityType.RECITATION -> Color(0xFF64B5F6)
        ActivityType.EXAM -> WarningAmber
        ActivityType.ASSIGNMENT -> Color(0xFFCE93D8)
        ActivityType.NOTE -> MaterialTheme.colorScheme.primary
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if (item.dateText.isNotBlank()) {
                        Text(item.dateText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item.scoreText?.let { score ->
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = iconColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = score,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = iconColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// TAB 2: ATTENDANCE CONTENT
// -------------------------------------------------------------
@Composable
private fun AttendanceTabContent(
    attendanceRate: String,
    totalDays: Int,
    presentDays: Int,
    absentDays: Int,
    excusedDays: Int,
    lateDays: Int,
    records: List<AttendanceRecord>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Attendance Breakdown Cards
        PremiumCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("إحصائيات وسجل الحضور", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    AttendanceCountBadge("نسبة الحضور", attendanceRate, SuccessGreen)
                    AttendanceCountBadge("إجمالي الأيام", "$totalDays", MaterialTheme.colorScheme.onSurface)
                    AttendanceCountBadge("حضور", "$presentDays", SuccessGreen)
                    AttendanceCountBadge("غياب", "$absentDays", MaterialTheme.colorScheme.error)
                    AttendanceCountBadge("بعذر", "$excusedDays", Color(0xFF64B5F6))
                    AttendanceCountBadge("تأخر", "$lateDays", WarningAmber)
                }
            }
        }

        // Attendance History List
        Text("سجل الحضور اليومي (من الأحدث للأقدم)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        if (records.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                records.forEach { record ->
                    val (statusTitle, statusColor) = when (record.status) {
                        AttendanceStatus.PRESENT -> Pair("حاضر", SuccessGreen)
                        AttendanceStatus.ABSENT -> Pair("غائب", MaterialTheme.colorScheme.error)
                        AttendanceStatus.LATE -> Pair("متأخر", WarningAmber)
                        AttendanceStatus.EXCUSED -> Pair("غائب بعذر", Color(0xFF64B5F6))
                    }

                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(record.date, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                if (record.checkInTime.isNotBlank()) {
                                    Text("وقت الحضور: ${record.checkInTime}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (record.note.isNotBlank() || record.notes.isNotBlank()) {
                                    Text(
                                        "ملاحظة: ${record.note.ifBlank { record.notes }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(shape = RoundedCornerShape(6.dp), color = statusColor.copy(alpha = 0.15f)) {
                                Text(
                                    text = statusTitle,
                                    color = statusColor,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            EmptySectionCard(text = "لا توجد سجلات حضور بعد")
        }
    }
}

@Composable
private fun AttendanceCountBadge(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// -------------------------------------------------------------
// TAB 3: RECITATION CONTENT
// -------------------------------------------------------------
@Composable
private fun RecitationTabContent(
    records: List<QuranRecitationRecord>,
    onRecordClick: (QuranRecitationRecord) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Recitation Stats Summary
        val totalSessions = records.size
        val avgScore = if (records.isNotEmpty()) "${records.map { it.score }.average().toInt()}%" else "لا توجد بيانات"
        val bestScore = records.maxOfOrNull { it.score }?.let { "$it%" } ?: "لا توجد بيانات"
        val totalMistakes = records.sumOf { it.totalErrors }

        PremiumCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("إحصائيات التسميع والقرآن", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    AttendanceCountBadge("إجمالي الجلسات", "$totalSessions", MaterialTheme.colorScheme.onSurface)
                    AttendanceCountBadge("متوسط الدرجة", avgScore, SuccessGreen)
                    AttendanceCountBadge("أفضل درجة", bestScore, Color(0xFF64B5F6))
                    AttendanceCountBadge("إجمالي الأخطاء", "$totalMistakes", if (totalMistakes > 5) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Sessions List
        Text("سجل جلسات التسميع", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        if (records.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                records.forEach { record ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onRecordClick(record) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "${record.score}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${record.effectiveSurahName} (الآيات ${record.fromAyah}-${record.toAyah})",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "النوع: ${record.type.displayName} - الأخطاء: ${record.totalErrors} - التاريخ: ${record.date}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Default.ChevronLeft, contentDescription = "عرض التفاصيل", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        } else {
            EmptySectionCard(text = "لا توجد جلسات تسميع مسجلة بعد")
        }
    }
}

// -------------------------------------------------------------
// TAB 4: EXAMS CONTENT
// -------------------------------------------------------------
@Composable
private fun ExamsTabContent(
    exams: List<Exam>,
    submissions: List<ExamSubmission>,
    onExamClick: (ExamSubmission, Exam?) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Exams Stats
        val totalExamsCount = exams.size
        val takenCount = submissions.size
        val avgPercentage = if (submissions.isNotEmpty()) "${submissions.map { it.percentage }.average().toInt()}%" else "لا توجد بيانات"
        val highestScore = submissions.maxOfOrNull { it.percentage.toInt() }?.let { "$it%" } ?: "لا توجد بيانات"

        PremiumCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("إحصائيات ونتائج الاختبارات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    AttendanceCountBadge("الاختبارات", "$totalExamsCount", MaterialTheme.colorScheme.onSurface)
                    AttendanceCountBadge("المؤداة", "$takenCount", MaterialTheme.colorScheme.primary)
                    AttendanceCountBadge("متوسط الدرجات", avgPercentage, SuccessGreen)
                    AttendanceCountBadge("أعلى درجة", highestScore, Color(0xFF64B5F6))
                }
            }
        }

        // Exams List
        Text("قائمة الاختبارات والنتائج", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        if (exams.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                exams.forEach { exam ->
                    val sub = submissions.find { it.examId == exam.id }
                    val isTaken = sub != null
                    val statusText = if (isTaken) "مكتمل (${sub?.score}/${sub?.maxScore})" else "لم يُؤَدَّ بعد"
                    val statusColor = if (isTaken) SuccessGreen else MaterialTheme.colorScheme.outline

                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = isTaken) {
                                sub?.let { onExamClick(it, exam) }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(statusColor.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Quiz, contentDescription = null, tint = statusColor, modifier = Modifier.size(22.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(exam.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    "المادة: ${exam.subject.ifBlank { "عام" }} - التاريخ: ${exam.date.ifBlank { exam.startDate }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = statusColor.copy(alpha = 0.15f)) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            EmptySectionCard(text = "لا توجد اختبارات مسجلة بعد")
        }
    }
}

// -------------------------------------------------------------
// TAB 5: ASSIGNMENTS CONTENT
// -------------------------------------------------------------
@Composable
private fun AssignmentsTabContent(
    assignments: List<Assignment>,
    submissions: List<Submission>,
    onAssignmentClick: (Submission?, Assignment) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val total = assignments.size
        val submittedCount = submissions.count {
            it.status == SubmissionStatus.SUBMITTED || it.status == SubmissionStatus.LATE || it.status == SubmissionStatus.GRADED
        }
        val lateCount = submissions.count { it.isLate || it.status == SubmissionStatus.LATE }
        val unsubmittedCount = (total - submittedCount).coerceAtLeast(0)
        val gradedList = submissions.filter { it.status == SubmissionStatus.GRADED && it.score != null }
        val avgGrade = if (gradedList.isNotEmpty()) "${gradedList.mapNotNull { it.score }.average().toInt()}" else "لا توجد بيانات"

        PremiumCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("إحصائيات وسجل الواجبات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    AttendanceCountBadge("الواجبات", "$total", MaterialTheme.colorScheme.onSurface)
                    AttendanceCountBadge("المسلمة", "$submittedCount", SuccessGreen)
                    AttendanceCountBadge("المتأخرة", "$lateCount", WarningAmber)
                    AttendanceCountBadge("غير المسلمة", "$unsubmittedCount", MaterialTheme.colorScheme.error)
                    AttendanceCountBadge("متوسط الدرجات", avgGrade, Color(0xFFCE93D8))
                }
            }
        }

        Text("قائمة الواجبات المسندة للطالب", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        if (assignments.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                assignments.forEach { assign ->
                    val sub = submissions.find { it.assignmentId == assign.id }
                    val (statusBadge, statusColor) = when {
                        sub?.status == SubmissionStatus.GRADED -> Pair("تم التصحيح (${sub.score}/${assign.effectiveMaxScore})", SuccessGreen)
                        sub?.isLate == true -> Pair("تم التسليم متأخراً", WarningAmber)
                        sub?.status == SubmissionStatus.SUBMITTED -> Pair("تم التسليم", Color(0xFF64B5F6))
                        else -> Pair("لم يُسلَّم", MaterialTheme.colorScheme.error)
                    }

                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAssignmentClick(sub, assign) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(statusColor.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Assignment, contentDescription = null, tint = statusColor, modifier = Modifier.size(22.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(assign.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    "المادة: ${assign.subject} - موعد التسليم: ${assign.dueDate.ifBlank { "غير محدد" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = statusColor.copy(alpha = 0.15f)) {
                                Text(
                                    text = statusBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            EmptySectionCard(text = "لا توجد واجبات مسجلة بعد")
        }
    }
}

// -------------------------------------------------------------
// TAB 6: NOTES CONTENT
// -------------------------------------------------------------
@Composable
private fun NotesTabContent(
    notes: List<StudentNote>,
    onAddNote: () -> Unit,
    onEditNote: (StudentNote) -> Unit,
    onDeleteNote: (StudentNote) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("ملاحظات وتوجيهات الأستاذ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Button(
                onClick = onAddNote,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("إضافة ملاحظة")
            }
        }

        if (notes.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                notes.forEach { note ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.AutoMirrored.Filled.Notes, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Text(
                                        note.teacherName.ifBlank { "الأستاذ أمجد" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    "${note.date} ${note.time}".trim(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                note.effectiveText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { onEditNote(note) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteNote(note) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            EmptySectionCard(text = "لا توجد ملاحظات مسجلة بعد. يمكنك إضافة أول ملاحظة الآن 📝")
        }
    }
}

// -------------------------------------------------------------
// Helper Component: Empty State Card
// -------------------------------------------------------------
@Composable
private fun EmptySectionCard(text: String) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

// -------------------------------------------------------------
// Dialog: Add / Edit Note Dialog
// -------------------------------------------------------------
@Composable
private fun AddEditNoteDialog(
    initialNote: StudentNote?,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var noteText by remember { mutableStateOf(initialNote?.effectiveText ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initialNote != null) "تعديل ملاحظة الأستاذ" else "إضافة ملاحظة جديدة للطالب",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("نص الملاحظة والتوجيه") },
                    placeholder = { Text("مثال: يحتاج إلى زيادة المراجعة اليومية...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp),
                    maxLines = 6
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(noteText) },
                enabled = noteText.trim().isNotBlank()
            ) {
                Text(if (initialNote != null) "حفظ التعديل" else "إضافة الملاحظة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

// -------------------------------------------------------------
// Dialog: Recitation Details Dialog
// -------------------------------------------------------------
@Composable
private fun RecitationDetailDialog(
    record: QuranRecitationRecord,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("تفاصيل جلسة التسميع", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DetailItemRow("السورة والآيات", "${record.effectiveSurahName} (من ${record.fromAyah} إلى ${record.toAyah})")
                DetailItemRow("نوع التسميع", record.type.displayName)
                DetailItemRow("التاريخ", record.date)
                DetailItemRow("الدرجة", "${record.score} / 100 (${record.performanceLevel.displayName})")
                DetailItemRow("إجمالي الأخطاء", "${record.totalErrors}")

                if (record.errorBreakdown.totalErrors > 0) {
                    HorizontalDivider()
                    Text("تفصيل الأخطاء:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (record.errorBreakdown.memorizationErrors > 0) DetailItemRow("أخطاء حفظ", "${record.errorBreakdown.memorizationErrors}")
                    if (record.errorBreakdown.tajweedErrors > 0) DetailItemRow("أخطاء تجويد", "${record.errorBreakdown.tajweedErrors}")
                    if (record.errorBreakdown.tashkeelErrors > 0) DetailItemRow("أخطاء تشكيل", "${record.errorBreakdown.tashkeelErrors}")
                    if (record.errorBreakdown.waqfErrors > 0) DetailItemRow("أخطاء وقف وابتداء", "${record.errorBreakdown.waqfErrors}")
                }

                if (record.effectiveNotes.isNotBlank()) {
                    HorizontalDivider()
                    Text("ملاحظات المعلم:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(record.effectiveNotes, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق")
            }
        }
    )
}

// -------------------------------------------------------------
// Dialog: Exam Submission Details Dialog
// -------------------------------------------------------------
@Composable
private fun ExamSubmissionDetailDialog(
    submission: ExamSubmission,
    exam: Exam?,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Quiz, contentDescription = null, tint = WarningAmber)
                Text("نتيجة الاختبار", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DetailItemRow("اسم الاختبار", exam?.title ?: "اختبار")
                DetailItemRow("المادة", exam?.subject?.ifBlank { "عام" } ?: "عام")
                DetailItemRow("الدرجة المحصلة", "${submission.score} من ${submission.maxScore}")
                DetailItemRow("النسبة المئوية", "${submission.percentage.toInt()}%")
                DetailItemRow("حالة التصحيح", if (submission.status == ExamSubmissionStatus.COMPLETED) "مكتمل" else "قيد المراجعة")
                if (submission.tabSwitches > 0) {
                    DetailItemRow("الخروج من الشاشة", "${submission.tabSwitches} مرات")
                }
                if (submission.teacherFeedback.isNotBlank()) {
                    HorizontalDivider()
                    Text("ملاحظات الأستاذ:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(submission.teacherFeedback, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق")
            }
        }
    )
}

// -------------------------------------------------------------
// Dialog: Assignment Submission Details Dialog
// -------------------------------------------------------------
@Composable
private fun AssignmentSubmissionDetailDialog(
    submission: Submission?,
    assignment: Assignment,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Assignment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("تفاصيل الواجب والتسليم", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DetailItemRow("عنوان الواجب", assignment.title)
                DetailItemRow("المادة", assignment.subject)
                DetailItemRow("الموعد النهائي", assignment.dueDate.ifBlank { "غير محدد" })

                HorizontalDivider()
                if (submission != null) {
                    val statusText = when {
                        submission.status == SubmissionStatus.GRADED -> "تم التصحيح"
                        submission.isLate -> "تم التسليم (متأخر)"
                        submission.status == SubmissionStatus.SUBMITTED -> "تم التسليم"
                        else -> "غير مكتمل"
                    }
                    DetailItemRow("حالة التسليم", statusText)
                    if (submission.score != null) {
                        DetailItemRow("الدرجة", "${submission.score} من ${assignment.effectiveMaxScore}")
                    }
                    if (submission.shortRating.isNotBlank()) {
                        DetailItemRow("التقدير", submission.shortRating)
                    }
                    if (submission.effectiveAnswer.isNotBlank()) {
                        Text("إجابة الطالب:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(submission.effectiveAnswer, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(10.dp))
                        }
                    }
                    if (submission.effectiveFeedback.isNotBlank()) {
                        Text("توجيهات وملاحظات الأستاذ:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(submission.effectiveFeedback, style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    Text("لم يقم الطالب بتسليم هذا الواجب حتى الآن.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق")
            }
        }
    )
}

@Composable
private fun DetailItemRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}

// -------------------------------------------------------------
// Component: Student Quick Actions Row
// -------------------------------------------------------------
@Composable
private fun StudentQuickActionsRow(
    onNavigateToAttendance: () -> Unit,
    onNavigateToQuran: () -> Unit,
    onNavigateToAssignments: () -> Unit,
    onNavigateToExams: () -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToPerformance: () -> Unit = {},
    onNavigateToChat: () -> Unit = {},
    onAwardCertificate: () -> Unit = {},
    onAddNote: () -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            QuickActionChip(
                icon = Icons.Default.WorkspacePremium,
                title = "📜 منح شهادة شرف",
                onClick = onAwardCertificate
            )
        }
        item {
            QuickActionChip(
                icon = Icons.Default.AssignmentInd,
                title = "👤 الملف الشامل 360",
                onClick = onNavigateToPerformance
            )
        }
        item {
            QuickActionChip(icon = Icons.Default.Forum, title = "محادثة مباشرة", onClick = onNavigateToChat)
        }
        item {
            QuickActionChip(icon = Icons.Default.FactCheck, title = "حضور", onClick = onNavigateToAttendance)
        }
        item {
            QuickActionChip(icon = Icons.Default.MenuBook, title = "تسميع", onClick = onNavigateToQuran)
        }
        item {
            QuickActionChip(icon = Icons.Default.PostAdd, title = "واجب", onClick = onNavigateToAssignments)
        }
        item {
            QuickActionChip(icon = Icons.Default.NoteAdd, title = "اختبار", onClick = onNavigateToExams)
        }
        item {
            QuickActionChip(icon = Icons.Default.AddComment, title = "ملاحظة", onClick = onAddNote)
        }
        item {
            QuickActionChip(icon = Icons.Default.PictureAsPdf, title = "تقرير", onClick = onNavigateToReports)
        }
    }
}

@Composable
private fun QuickActionChip(icon: ImageVector, title: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
        modifier = Modifier.height(36.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}


@Composable
private fun PersonalInfoCard(student: Student) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("بيانات الطالب", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                InfoItem(icon = Icons.Default.Person, title = "الاسم", value = student.name)
                InfoItem(icon = Icons.Default.Class, title = "الفصل", value = student.classRoom.ifBlank { "غير محدد" })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                InfoItem(icon = Icons.Default.Badge, title = "الرقم", value = student.studentNumber.ifBlank { "غير محدد" })
                InfoItem(icon = Icons.Default.Grade, title = "الصف", value = student.grade.ifBlank { "غير محدد" })
            }
            if (student.phone.isNotBlank() || student.email.isNotBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                if (student.phone.isNotBlank()) {
                    InfoItem(icon = Icons.Default.Phone, title = "الهاتف", value = student.phone)
                }
                if (student.email.isNotBlank()) {
                    InfoItem(icon = Icons.Default.Email, title = "البريد الإلكتروني", value = student.email)
                }
            }
        }
    }
}

@Composable
private fun InfoItem(icon: ImageVector, title: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
        Column {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

