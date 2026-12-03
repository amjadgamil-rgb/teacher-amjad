package com.example.presentation.performance

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.*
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.QuranRecitationRecord
import com.example.domain.model.Student
import com.example.presentation.AppViewModelProvider
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 👤 الملف الشامل للطالب (Student 360 Profile)
 * تجمع هذه الشاشة بيانات الطالب الموجودة بالفعل في صفحة واحدة احترافية وبنمط Dark Professional
 *
 * الترتيب الدقيق للأقسام (13 قسم):
 * 1. اسم الطالب والقسم
 * 2. ملخص الأداء
 * 3. الحضور
 * 4. الحفظ
 * 5. المراجعة
 * 6. الاختبارات
 * 7. الواجبات
 * 8. التطور
 * 9. نقاط القوة
 * 10. يحتاج إلى تحسين
 * 11. آخر نشاط
 * 12. التواصل
 * 13. التقرير والمشاركة
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Student360ProfileScreen(
    studentId: String,
    viewModel: StudentPerformanceTrackerViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit,
    onNavigateToChat: ((conversationId: String, studentId: String) -> Unit)? = null,
    onNavigateToReport: ((studentId: String) -> Unit)? = null,
    onNavigateToExamReport: ((examId: String, submissionId: String) -> Unit)? = null,
    onNavigateToExamDetail: ((examId: String) -> Unit)? = null
) {
    val context = LocalContext.current
    val detailedStateFlow = remember(studentId) { viewModel.getStudentDetailedState(studentId) }
    val state by detailedStateFlow.collectAsState()

    var showCustomDateDialog by remember { mutableStateOf(false) }
    var showParentQuickFollowUpDialog by remember { mutableStateOf(false) }
    var customStartInput by remember { mutableStateOf(state.customStartDate.ifBlank { "2026-08-01" }) }
    var customEndInput by remember { mutableStateOf(state.customEndDate.ifBlank { "2026-08-31" }) }

    if (showParentQuickFollowUpDialog && state.student != null) {
        val cardData = com.example.util.ParentAchievementCardData.fromStudent360(
            student = state.student!!,
            state = state
        )
        com.example.presentation.reports.ParentQuickFollowUpDialog(
            initialData = cardData,
            onDismiss = { showParentQuickFollowUpDialog = false }
        )
    }

    if (showCustomDateDialog) {
        AlertDialog(
            onDismissRequest = { showCustomDateDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = {
                Text("تحديد فترة مخصصة", fontWeight = FontWeight.Bold, color = TextPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("أدخل التواريخ بصيغة YYYY-MM-DD (مثال: 2026-08-01 إلى 2026-08-31)", color = TextSecondary, fontSize = 13.sp)
                    OutlinedTextField(
                        value = customStartInput,
                        onValueChange = { customStartInput = it },
                        label = { Text("من تاريخ") },
                        placeholder = { Text("2026-08-01") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryTeal,
                            unfocusedBorderColor = OutlineBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    OutlinedTextField(
                        value = customEndInput,
                        onValueChange = { customEndInput = it },
                        label = { Text("إلى تاريخ") },
                        placeholder = { Text("2026-08-31") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryTeal,
                            unfocusedBorderColor = OutlineBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateCustomDateRange(customStartInput.trim(), customEndInput.trim())
                        viewModel.updatePeriod(PerformanceDatePeriod.CUSTOM)
                        showCustomDateDialog = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = OnPrimaryWhite)
                ) {
                    Text("تطبيق الفترة", color = OnPrimaryWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDateDialog = false }) {
                    Text("إلغاء", color = TextSecondary)
                }
            },
            containerColor = SurfaceWhite
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "الملف الشامل للطالب",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = TextPrimary
                        )
                        state.student?.let { s ->
                            Text(
                                text = "${s.name} • ${s.sectionDisplayName}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = PrimaryTeal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
                    state.student?.let { s ->
                        IconButton(
                            onClick = { showParentQuickFollowUpDialog = true },
                            modifier = Modifier.testTag("btn_student360_parent_card_top")
                        ) {
                            Icon(
                                Icons.Default.WorkspacePremium,
                                contentDescription = "بطاقة إنجاز ولي الأمر",
                                tint = SuccessGreen
                            )
                        }
                        IconButton(onClick = {
                            shareStudentSummary(context, s, state)
                        }) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = "مشاركة الملف الشامل",
                                tint = PrimaryTeal
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceWhite
                )
            )
        },
        containerColor = BackgroundLight
    ) { innerPadding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PrimaryTeal)
            }
        } else if (state.student == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    state.errorMessage ?: "لم يتم العثور على بيانات الطالب",
                    color = TextPrimary,
                    fontSize = 16.sp
                )
            }
        } else {
            val student = state.student!!

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("student_360_profile_screen"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // فلتر الفترة الزمنية (اليوم، هذا الأسبوع، هذا الشهر، آخر 30 يوماً، فترة مخصصة)
                item {
                    PeriodFilterRow(
                        selectedPeriod = state.selectedPeriod,
                        onSelectPeriod = { period ->
                            if (period == PerformanceDatePeriod.CUSTOM) {
                                showCustomDateDialog = true
                            } else {
                                viewModel.updatePeriod(period)
                            }
                        }
                    )
                }

                // 1. اسم الطالب والقسم
                item {
                    ProfileHeroCard(
                        student = student,
                        overallCategory = state.overallCategory,
                        overallScore = state.overallScore,
                        hasSufficientData = state.hasSufficientData
                    )
                }

                // 2. ملخص الأداء
                item {
                    ProfileSummaryCard(
                        overallCategory = state.overallCategory,
                        overallScore = state.overallScore,
                        attendanceRate = state.attendanceRate,
                        memorizationCount = state.memorizationCount,
                        revisionCount = state.revisionCount,
                        examAvgScore = state.examAvgScore,
                        assignmentCompletionRate = state.assignmentCompletionRate,
                        isQuranStudent = student.isQuranStudent,
                        hasSufficientData = state.hasSufficientData
                    )
                }

                // 3. الحضور
                item {
                    AttendanceSectionCard(
                        present = state.presentCount,
                        absent = state.absentCount,
                        excused = state.excusedCount,
                        late = state.lateCount,
                        rate = state.attendanceRate,
                        records = state.attendanceRecords,
                        hasData = state.hasAttendanceData
                    )
                }

                // 4. الحفظ (خاص بطلاب الحلقة أو من لديه سجلات قرآنية)
                if (student.isQuranStudent || state.memorizationRecords.isNotEmpty()) {
                    item {
                        MemorizationSectionCard(
                            count = state.memorizationCount,
                            records = state.memorizationRecords,
                            hasData = state.hasMemorizationData
                        )
                    }
                }

                // 5. المراجعة (خاص بطلاب الحلقة، استبعاد "لا يوجد")
                if (student.isQuranStudent || state.revisionRecords.isNotEmpty()) {
                    val validRevisions = state.revisionRecords.filter { rec ->
                        val name = rec.effectiveSurahName.trim()
                        val notes = rec.notes.trim()
                        name != "لا يوجد" && !name.contains("لا يوجد") &&
                                !notes.contains("لا يوجد") &&
                                !(rec.ayahsCount == 0 && rec.fromAyah == 0 && rec.toAyah == 0 && notes.isBlank())
                    }
                    item {
                        RevisionSectionCard(
                            count = validRevisions.size,
                            records = validRevisions,
                            hasData = validRevisions.isNotEmpty()
                        )
                    }
                }

                // 5.5 خريطة إتقان سور القرآن الكريم (لطالب الحلقة)
                if (student.isQuranStudent || state.memorizationRecords.isNotEmpty() || state.revisionRecords.isNotEmpty()) {
                    item {
                        com.example.presentation.quran.StudentQuranMasterySummaryCard(
                            student = student,
                            recitations = state.memorizationRecords + state.revisionRecords
                        )
                    }
                }

                // 6. الاختبارات
                item {
                    ExamsSectionCard(
                        exams = state.examsDetails,
                        avgScore = state.examAvgScore,
                        highestScore = state.highestExamScore,
                        lowestScore = state.lowestExamScore,
                        passedCount = state.passedExamsCount,
                        hasData = state.hasExamData,
                        onExamClick = { examDetail ->
                            if (onNavigateToExamReport != null && examDetail.submissionId.isNotBlank()) {
                                onNavigateToExamReport(examDetail.examId, examDetail.submissionId)
                            } else if (onNavigateToExamDetail != null) {
                                onNavigateToExamDetail(examDetail.examId)
                            }
                        }
                    )
                }

                // 7. الواجبات
                item {
                    AssignmentsSectionCard(
                        assignments = state.assignmentsDetails,
                        submittedCount = state.submittedAssignments,
                        unsubmittedCount = state.unsubmittedAssignments,
                        lateCount = state.lateAssignments,
                        completionRate = state.assignmentCompletionRate,
                        hasData = state.hasAssignmentData
                    )
                }

                // 8. التطور
                item {
                    EvolutionTrendCard(
                        trendPoints = state.performanceTrendPoints
                    )
                }

                // 9. نقاط القوة
                item {
                    StrengthsSectionCard(
                        strengths = state.strengths
                    )
                }

                // 10. يحتاج إلى تحسين
                item {
                    NeedsImprovementSectionCard(
                        needs = state.needsImprovement
                    )
                }

                // 11. آخر نشاط
                item {
                    RecentActivitiesTimelineCard(
                        activities = state.timelineActivities
                    )
                }

                // 12. التواصل
                item {
                    val secId = if (student.isQuranStudent) "quran" else "school"
                    val convId = "conv_${secId}_${student.id}"
                    GuardianCommunicationCard(
                        student = student,
                        onOpenChat = {
                            if (onNavigateToChat != null) {
                                onNavigateToChat(convId, student.id)
                            }
                        },
                        onCallPhone = { phone ->
                            try {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                                context.startActivity(intent)
                            } catch (e: Exception) {}
                        }
                    )
                }

                // 13. التقرير
                item {
                    StudentReportAndShareCard(
                        student = student,
                        onOpenReport = {
                            if (onNavigateToReport != null) {
                                onNavigateToReport(student.id)
                            }
                        },
                        onShareReport = {
                            shareStudentSummary(context, student, state)
                        },
                        onOpenParentCard = {
                            showParentQuickFollowUpDialog = true
                        },
                        onExportPdf = {
                            val cardData = com.example.util.ParentAchievementCardData.fromStudent360(student, state)
                            com.example.util.CertificateAndParentCardExporter.exportParentAchievementPdf(context, cardData)
                        },
                        onPrintPdf = {
                            val cardData = com.example.util.ParentAchievementCardData.fromStudent360(student, state)
                            com.example.util.CertificateAndParentCardExporter.printParentAchievementPdf(context, cardData)
                        }
                    )
                }
            }
        }
    }
}
}

// -------------------------------------------------------------------------------------------------
// PERIOD SELECTOR
// -------------------------------------------------------------------------------------------------
@Composable
private fun PeriodFilterRow(
    selectedPeriod: PerformanceDatePeriod,
    onSelectPeriod: (PerformanceDatePeriod) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        items(PerformanceDatePeriod.values()) { period ->
            val isSelected = selectedPeriod == period
            FilterChip(
                selected = isSelected,
                onClick = { onSelectPeriod(period) },
                shape = RoundedCornerShape(50.dp),
                label = {
                    Text(
                        period.displayName,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) OnPrimaryWhite else TextSecondary
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = PrimaryTeal,
                    containerColor = SurfaceWhite
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = OutlineBorder,
                    selectedBorderColor = PrimaryTeal
                )
            )
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 1. اسم الطالب والقسم (ProfileHeroCard)
// -------------------------------------------------------------------------------------------------
@Composable
private fun ProfileHeroCard(
    student: Student,
    overallCategory: PerformanceStatusCategory,
    overallScore: Double?,
    hasSufficientData: Boolean
) {
    val categoryColor = when (overallCategory) {
        PerformanceStatusCategory.EXCELLENT -> SuccessGreen
        PerformanceStatusCategory.GOOD -> SecondaryAmber
        PerformanceStatusCategory.NEEDS_FOLLOW_UP -> ErrorRed
        PerformanceStatusCategory.ALL -> TextSecondary
    }

    val addedDateStr = if (student.createdAt > 0L) {
        SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(student.createdAt))
    } else {
        "2026/08/01"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(PrimaryContainerTeal)
                            .border(1.5.dp, PrimaryTeal, CircleShape),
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
                                Icons.Default.Person,
                                contentDescription = student.name,
                                tint = PrimaryTeal,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = student.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = TextPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(if (student.isQuranStudent) SuccessContainer else InfoContainer)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = student.sectionDisplayName,
                                    color = if (student.isQuranStudent) SuccessGreen else InfoBlue,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = "• ${student.classRoom.ifBlank { student.grade }}",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                // Level Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50.dp))
                        .background(categoryColor.copy(alpha = 0.14f))
                        .border(1.dp, categoryColor.copy(alpha = 0.35f), RoundedCornerShape(50.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (hasSufficientData) overallCategory.displayName else "بيانات قيد المتابعة",
                        color = categoryColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }

            // Student Key Details Grid
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceSubtle)
                    .border(1.dp, OutlineBorder, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StudentDetailItem("رقم القيد / الأكاديمي", student.studentNumber.ifBlank { "غير محدد" })
                        StudentDetailItem("الصف / الحلقة", student.classRoom.ifBlank { student.grade })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StudentDetailItem("ولي الأمر", student.parentName.ifBlank { "غير مسجل" })
                        StudentDetailItem("تاريخ الإضافة", addedDateStr)
                    }
                    if (student.phone.isNotBlank()) {
                        StudentDetailItem("رقم هاتف التواصل", student.phone)
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentDetailItem(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = TextSecondary, fontSize = 11.sp)
        Text(value, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

// -------------------------------------------------------------------------------------------------
// 2. ملخص الأداء (ProfileSummaryCard)
// -------------------------------------------------------------------------------------------------
@Composable
private fun ProfileSummaryCard(
    overallCategory: PerformanceStatusCategory,
    overallScore: Double?,
    attendanceRate: Double?,
    memorizationCount: Int,
    revisionCount: Int,
    examAvgScore: Double?,
    assignmentCompletionRate: Double?,
    isQuranStudent: Boolean,
    hasSufficientData: Boolean
) {
    val categoryColor = when (overallCategory) {
        PerformanceStatusCategory.EXCELLENT -> SuccessGreen
        PerformanceStatusCategory.GOOD -> SecondaryAmber
        PerformanceStatusCategory.NEEDS_FOLLOW_UP -> ErrorRed
        PerformanceStatusCategory.ALL -> TextSecondary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.size(8.dp).background(categoryColor, CircleShape))
                    Text("ملخص الأداء العام", fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 16.sp)
                }

                if (overallScore != null) {
                    Text(
                        "${String.format(Locale.US, "%.1f", overallScore)}%",
                        color = categoryColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
            }

            if (overallScore != null) {
                LinearProgressIndicator(
                    progress = { (overallScore / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = categoryColor,
                    trackColor = SurfaceSubtle
                )
            }

            // 5 Key metrics row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SummaryMetricBox(
                    emoji = "📅",
                    title = "الحضور",
                    value = attendanceRate?.let { "${it.toInt()}%" } ?: "—",
                    color = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
                if (isQuranStudent) {
                    SummaryMetricBox(
                        emoji = "📖",
                        title = "الحفظ",
                        value = if (memorizationCount > 0) "$memorizationCount" else "—",
                        color = SecondaryAmber,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryMetricBox(
                        emoji = "🔄",
                        title = "المراجعة",
                        value = if (revisionCount > 0) "$revisionCount" else "—",
                        color = InfoBlue,
                        modifier = Modifier.weight(1f)
                    )
                }
                SummaryMetricBox(
                    emoji = "📝",
                    title = "الاختبارات",
                    value = examAvgScore?.let { "${it.toInt()}%" } ?: "—",
                    color = PrimaryTeal,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricBox(
                    emoji = "📚",
                    title = "الواجبات",
                    value = assignmentCompletionRate?.let { "${it.toInt()}%" } ?: "—",
                    color = SecondaryAmber,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SummaryMetricBox(
    emoji: String,
    title: String,
    value: String,
    color: Color,
    modifier: Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceSubtle)
            .border(1.dp, OutlineBorder, RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(emoji, fontSize = 14.sp)
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = color)
            Text(title, fontSize = 10.sp, color = TextSecondary, maxLines = 1)
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 3. الحضور (AttendanceSectionCard)
// -------------------------------------------------------------------------------------------------
@Composable
private fun AttendanceSectionCard(
    present: Int,
    absent: Int,
    excused: Int,
    late: Int,
    rate: Double?,
    records: List<AttendanceRecord>,
    hasData: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.size(8.dp).background(SuccessGreen, CircleShape))
                    Text("سجل الحضور والغياب", fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 16.sp)
                }
                if (rate != null) {
                    Text(
                        "نسبة الحضور: ${String.format(Locale.US, "%.1f", rate)}%",
                        fontWeight = FontWeight.Bold,
                        color = if (rate >= 85.0) SuccessGreen else SecondaryAmber,
                        fontSize = 13.sp
                    )
                }
            }

            if (!hasData) {
                Text("لا توجد بيانات حضور مسجلة لهذه الفترة.", color = TextSecondary, fontSize = 13.sp)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CountBox("حاضر", "$present", SuccessGreen, Modifier.weight(1f))
                    CountBox("غائب", "$absent", ErrorRed, Modifier.weight(1f))
                    CountBox("مستأذن", "$excused", SecondaryAmber, Modifier.weight(1f))
                    if (late > 0) {
                        CountBox("متأخر", "$late", WarningAmber, Modifier.weight(1f))
                    }
                }

                if (rate != null) {
                    LinearProgressIndicator(
                        progress = { (rate / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (rate >= 85.0) SuccessGreen else SecondaryAmber,
                        trackColor = SurfaceSubtle
                    )
                }

                if (records.isNotEmpty()) {
                    HorizontalDivider(color = OutlineBorder, thickness = 1.dp)
                    Text("سجل الأيام في الفترة المحددة:", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)

                    records.take(6).forEach { rec ->
                        val (statusText, statusColor) = when (rec.status) {
                            AttendanceStatus.PRESENT -> Pair("حاضر", SuccessGreen)
                            AttendanceStatus.ABSENT -> Pair("غائب", ErrorRed)
                            AttendanceStatus.EXCUSED -> Pair("مستأذن", SecondaryAmber)
                            AttendanceStatus.LATE -> Pair("متأخر", WarningAmber)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(SurfaceSubtle)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(rec.date, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                if (rec.notes.isNotBlank()) {
                                    Text(rec.notes, color = TextSecondary, fontSize = 11.sp)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(statusColor.copy(alpha = 0.14f))
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Text(statusText, color = statusColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CountBox(label: String, count: String, color: Color, modifier: Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceSubtle)
            .border(1.dp, color.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(count, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = color)
            Text(label, fontSize = 11.sp, color = TextSecondary)
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 4. الحفظ (MemorizationSectionCard)
// -------------------------------------------------------------------------------------------------
@Composable
private fun MemorizationSectionCard(
    count: Int,
    records: List<QuranRecitationRecord>,
    hasData: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.size(8.dp).background(SecondaryAmber, CircleShape))
                    Text("سجل الحفظ المعتمد", fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 16.sp)
                }
                Text("$count جلسات", color = SecondaryAmber, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }

            if (!hasData || records.isEmpty()) {
                Text("لا توجد جلسات حفظ مسجلة للطالب في هذه الفترة.", color = TextSecondary, fontSize = 13.sp)
            } else {
                records.take(5).forEach { rec ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceSubtle)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "سورة ${rec.effectiveSurahName}",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "الآيات ${rec.fromAyah} - ${rec.toAyah} (${rec.ayahsCount} آيات)",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                            if (rec.notes.isNotBlank()) {
                                Text(rec.notes, color = TextSecondary, fontSize = 11.sp)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${rec.score}%", color = SuccessGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(rec.date, color = TextSecondary, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 5. المراجعة (RevisionSectionCard)
// -------------------------------------------------------------------------------------------------
@Composable
private fun RevisionSectionCard(
    count: Int,
    records: List<QuranRecitationRecord>,
    hasData: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.size(8.dp).background(InfoBlue, CircleShape))
                    Text("سجل المراجعة والتثبيت", fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 16.sp)
                }
                Text("$count جلسات", color = InfoBlue, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }

            if (!hasData || records.isEmpty()) {
                Text("لا توجد جلسات مراجعة مسجلة في هذه الفترة (تم استبعاد جلسات 'لا يوجد').", color = TextSecondary, fontSize = 13.sp)
            } else {
                records.take(5).forEach { rec ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceSubtle)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            val surahOrJuz = if (rec.effectiveSurahName.isNotBlank() && rec.effectiveSurahName != "عام") {
                                "سورة ${rec.effectiveSurahName}"
                            } else if (rec.juz > 0) {
                                "الجزء ${rec.juz}"
                            } else {
                                "مراجعة مقررة"
                            }
                            Text(surahOrJuz, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            val rangeText = if (rec.fromAyah > 0 && rec.toAyah > 0) {
                                "الآيات ${rec.fromAyah} - ${rec.toAyah} (${rec.ayahsCount} آيات)"
                            } else if (rec.ayahsCount > 0) {
                                "${rec.ayahsCount} آيات"
                            } else {
                                "تثبيت ومراجعة"
                            }
                            Text(rangeText, color = TextSecondary, fontSize = 12.sp)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${rec.score}%", color = InfoBlue, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(rec.date, color = TextSecondary, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 6. الاختبارات (ExamsSectionCard)
// -------------------------------------------------------------------------------------------------
@Composable
private fun ExamsSectionCard(
    exams: List<StudentExamItemDetail>,
    avgScore: Double?,
    highestScore: Double?,
    lowestScore: Double?,
    passedCount: Int,
    hasData: Boolean,
    onExamClick: (StudentExamItemDetail) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.size(8.dp).background(PrimaryTeal, CircleShape))
                    Text("الاختبارات والتقييمات", fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 16.sp)
                }
                Text("المكتملة: ${exams.size}", color = PrimaryTeal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }

            if (!hasData || exams.isEmpty()) {
                Text("لا توجد اختبارات مكتملة للطالب في هذه الفترة.", color = TextSecondary, fontSize = 13.sp)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CountBox("متوسط النتائج", avgScore?.let { "${String.format(Locale.US, "%.1f", it)}%" } ?: "—", PrimaryTeal, Modifier.weight(1f))
                    CountBox("أعلى نتيجة", highestScore?.let { "${String.format(Locale.US, "%.0f", it)}%" } ?: "—", SuccessGreen, Modifier.weight(1f))
                    CountBox("الناجحة", "$passedCount", AccentPurple, Modifier.weight(1f))
                }

                HorizontalDivider(color = OutlineBorder, thickness = 1.dp)

                Text("قائمة الاختبارات المكتملة:", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)

                exams.take(5).forEach { ex ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceSubtle)
                            .border(1.dp, OutlineBorder, RoundedCornerShape(12.dp))
                            .clickable { onExamClick(ex) }
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    ex.title,
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "${ex.subject} • ${ex.date}",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(if (ex.isPassed) SuccessContainer else ErrorContainer)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    if (ex.isPassed) "ناجح" else "راسب",
                                    color = if (ex.isPassed) SuccessGreen else ErrorRed,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "الدرجة: ${ex.score} من ${ex.maxScore} (${ex.percentage.toInt()}%)",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    "تفاصيل الإجابات",
                                    color = PrimaryTeal,
                                    fontSize = 12.sp,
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

// -------------------------------------------------------------------------------------------------
// 7. الواجبات (AssignmentsSectionCard)
// -------------------------------------------------------------------------------------------------
@Composable
private fun AssignmentsSectionCard(
    assignments: List<StudentAssignmentItemDetail>,
    submittedCount: Int,
    unsubmittedCount: Int,
    lateCount: Int,
    completionRate: Double?,
    hasData: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.size(8.dp).background(SecondaryAmber, CircleShape))
                    Text("الواجبات والتكاليف", fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 16.sp)
                }
                if (completionRate != null) {
                    Text(
                        "الإنجاز: ${String.format(Locale.US, "%.1f", completionRate)}%",
                        color = SuccessGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (!hasData || assignments.isEmpty()) {
                Text("لا توجد واجبات مسندة للطالب في هذه الفترة.", color = TextSecondary, fontSize = 13.sp)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CountBox("تم التسليم", "$submittedCount", SuccessGreen, Modifier.weight(1f))
                    CountBox("لم يُسلّم", "$unsubmittedCount", ErrorRed, Modifier.weight(1f))
                    if (lateCount > 0) {
                        CountBox("متأخر", "$lateCount", SecondaryAmber, Modifier.weight(1f))
                    }
                }

                HorizontalDivider(color = OutlineBorder, thickness = 1.dp)

                Text("قائمة الواجبات:", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)

                assignments.take(5).forEach { ass ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceSubtle)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(ass.title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("${ass.subject} • ${ass.date}", color = TextSecondary, fontSize = 11.sp)
                        }

                        val (statusBadge, badgeColor) = if (ass.isCompleted) {
                            if (ass.isLate) Pair("مكتمل (متأخر)", SecondaryAmber) else Pair("مكتمل", SuccessGreen)
                        } else {
                            Pair("غير مكتمل", ErrorRed)
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .background(badgeColor.copy(alpha = 0.14f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(statusBadge, color = badgeColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 8. التطور (EvolutionTrendCard)
// -------------------------------------------------------------------------------------------------
@Composable
private fun EvolutionTrendCard(
    trendPoints: List<PerformanceTrendPoint>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.size(8.dp).background(PrimaryTeal, CircleShape))
                Text("تطور أداء الطالب عبر الوقت", fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 16.sp)
            }

            if (trendPoints.size < 2) {
                Text(
                    "لا توجد بيانات كافية لعرض التطور.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceSubtle)
                        .border(1.dp, OutlineBorder, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val count = trendPoints.size
                        val stepX = w / (count - 1).coerceAtLeast(1)

                        val path = Path()
                        val fillPath = Path()

                        trendPoints.forEachIndexed { idx, pt ->
                            val x = idx * stepX
                            val normalizedScore = (pt.score / 100.0).coerceIn(0.0, 1.0)
                            val y = h - (normalizedScore.toFloat() * (h - 20f)) - 10f

                            if (idx == 0) {
                                path.moveTo(x, y)
                                fillPath.moveTo(x, h)
                                fillPath.lineTo(x, y)
                            } else {
                                path.lineTo(x, y)
                                fillPath.lineTo(x, y)
                            }

                            drawCircle(
                                color = PrimaryTeal,
                                radius = 4.dp.toPx(),
                                center = Offset(x, y)
                            )
                        }

                        fillPath.lineTo(w, h)
                        fillPath.close()

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(PrimaryTeal.copy(alpha = 0.24f), Color.Transparent)
                            )
                        )

                        drawPath(
                            path = path,
                            color = PrimaryTeal,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    trendPoints.forEach { pt ->
                        Text(
                            "${pt.label}\n(${pt.typeName})",
                            fontSize = 10.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 9. نقاط القوة (StrengthsSectionCard)
// -------------------------------------------------------------------------------------------------
@Composable
private fun StrengthsSectionCard(
    strengths: List<String>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.size(8.dp).background(SuccessGreen, CircleShape))
                Text("نقاط القوة (مدعومة بالبيانات)", fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 16.sp)
            }

            if (strengths.isEmpty()) {
                Text("سيتم رصد نقاط القوة فور توفر بيانات تفاعلية إضافية للطالب.", color = TextSecondary, fontSize = 13.sp)
            } else {
                strengths.forEach { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("•", color = SuccessGreen, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(item, color = TextPrimary, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 10. يحتاج إلى تحسين (NeedsImprovementSectionCard)
// -------------------------------------------------------------------------------------------------
@Composable
private fun NeedsImprovementSectionCard(
    needs: List<String>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.size(8.dp).background(SecondaryAmber, CircleShape))
                Text("يحتاج إلى تحسين (الجوانب التعليمية)", fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 16.sp)
            }

            if (needs.isEmpty()) {
                Text("لا توجد جوانب قصور تعليمية ملحوظة في هذه الفترة.", color = TextSecondary, fontSize = 13.sp)
            } else {
                needs.forEach { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("•", color = SecondaryAmber, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(item, color = TextPrimary, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 11. آخر نشاط (RecentActivitiesTimelineCard)
// -------------------------------------------------------------------------------------------------
@Composable
private fun RecentActivitiesTimelineCard(
    activities: List<StudentActivityItem>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.size(8.dp).background(PrimaryTeal, CircleShape))
                Text("آخر نشاط للطالب", fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 16.sp)
            }

            if (activities.isEmpty()) {
                Text("لا توجد أنشطة مسجلة في هذه الفترة.", color = TextSecondary, fontSize = 13.sp)
            } else {
                activities.take(8).forEach { act ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceSubtle)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(act.type.emoji, fontSize = 20.sp)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    act.title,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    act.subtitle,
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (act.scoreText != null) {
                                Text(
                                    act.scoreText,
                                    color = PrimaryTeal,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                            Text(
                                act.date,
                                color = TextSecondary,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 12. التواصل (GuardianCommunicationCard)
// -------------------------------------------------------------------------------------------------
@Composable
private fun GuardianCommunicationCard(
    student: Student,
    onOpenChat: () -> Unit,
    onCallPhone: (String) -> Unit
) {
    val hasParent = student.parentName.isNotBlank() || student.phone.isNotBlank()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.size(8.dp).background(AccentPurple, CircleShape))
                Text("التواصل مع ولي الأمر", fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 16.sp)
            }

            if (!hasParent) {
                Text(
                    "لا توجد بيانات تواصل مرتبطة بهذا الطالب.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceSubtle)
                        .border(1.dp, OutlineBorder, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "ولي الأمر: ${student.parentName.ifBlank { "ولي أمر الطالب" }}",
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        if (student.phone.isNotBlank()) {
                            Text(
                                "رقم الهاتف: ${student.phone}",
                                color = InfoBlue,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenChat,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = OnPrimaryWhite),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Chat, contentDescription = null, tint = OnPrimaryWhite, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("محادثة مباشرة", color = OnPrimaryWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    if (student.phone.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onCallPhone(student.phone) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, InfoBlue)
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, tint = InfoBlue, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("اتصال هاتفي", color = InfoBlue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 13. التقرير (StudentReportAndShareCard)
// -------------------------------------------------------------------------------------------------
@Composable
private fun StudentReportAndShareCard(
    student: Student,
    onOpenReport: () -> Unit,
    onShareReport: () -> Unit,
    onOpenParentCard: () -> Unit = {},
    onExportPdf: () -> Unit = {},
    onPrintPdf: () -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.size(8.dp).background(SecondaryAmber, CircleShape))
                Text("تقارير الطالب وبوابة متابعة ولي الأمر", fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 16.sp)
            }

            Text(
                "يمكنك إرسال بطاقة إنجاز الطالب الأسبوعية المصورة (PNG) مباشرة لولي الأمر عبر واتساب، أو تصدير وطباعة التقرير بصيغة PDF رسمية.",
                color = TextSecondary,
                fontSize = 13.sp
            )

            // Primary Action: Parent Quick Follow-Up & Weekly Visual Card
            Button(
                onClick = onOpenParentCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_student360_open_parent_card"),
                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = OnPrimaryWhite),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = OnPrimaryWhite, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "بطاقة إنجاز ولي الأمر الأسبوعية (صورة PNG + واتساب)",
                    color = OnPrimaryWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            // Secondary Row: PDF Export + Print + Detailed Screen
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onExportPdf,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_student360_export_pdf"),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = OnPrimaryWhite),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = OnPrimaryWhite, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تصدير PDF", color = OnPrimaryWhite, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }

                OutlinedButton(
                    onClick = onPrintPdf,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_student360_print_pdf"),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SecondaryAmber),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, tint = SecondaryAmber, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("طباعة", color = SecondaryAmber, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }

                Button(
                    onClick = onOpenReport,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_student360_open_report"),
                    colors = ButtonDefaults.buttonColors(containerColor = InfoBlue, contentColor = OnPrimaryWhite),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Article, contentDescription = null, tint = OnPrimaryWhite, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("التقرير المفصل", color = OnPrimaryWhite, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// NATIVE SHARING HELPER
// -------------------------------------------------------------------------------------------------
private fun shareStudentSummary(
    context: android.content.Context,
    student: Student,
    state: StudentDetailedPerformanceState
) {
    val summaryText = buildString {
        appendLine("👤 الملف الشامل للطالب")
        appendLine("-------------------------")
        appendLine("الاسم: ${student.name}")
        appendLine("القسم: ${student.sectionDisplayName}")
        appendLine("الصف / الحلقة: ${student.classRoom.ifBlank { student.grade }}")
        if (student.studentNumber.isNotBlank()) {
            appendLine("الرقم الأكاديمي: ${student.studentNumber}")
        }
        appendLine("المستوى العام: ${state.overallCategory.displayName}")
        if (state.overallScore != null) {
            appendLine("الدرجة العامة: ${String.format(Locale.US, "%.1f", state.overallScore)}%")
        }
        appendLine()
        state.attendanceRate?.let {
            appendLine("📅 الحضور: ${String.format(Locale.US, "%.1f", it)}% (حاضر: ${state.presentCount}، غائب: ${state.absentCount})")
        }
        if (student.isQuranStudent) {
            appendLine("📖 جلسات الحفظ: ${state.memorizationCount}")
            appendLine("🔄 جلسات المراجعة: ${state.revisionCount}")
        }
        state.examAvgScore?.let {
            appendLine("📝 متوسط الاختبارات: ${String.format(Locale.US, "%.1f", it)}% (ناجح: ${state.passedExamsCount})")
        }
        state.assignmentCompletionRate?.let {
            appendLine("📚 نسبة إنجاز الواجبات: ${String.format(Locale.US, "%.1f", it)}%")
        }
        if (state.strengths.isNotEmpty()) {
            appendLine()
            appendLine("💪 نقاط القوة:")
            state.strengths.forEach { appendLine("• $it") }
        }
        if (state.needsImprovement.isNotEmpty()) {
            appendLine()
            appendLine("🎯 يحتاج إلى تحسين:")
            state.needsImprovement.forEach { appendLine("• $it") }
        }
    }

    try {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, summaryText)
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, "مشاركة الملف الشامل للطالب")
        context.startActivity(shareIntent)
    } catch (e: Exception) {}
}
