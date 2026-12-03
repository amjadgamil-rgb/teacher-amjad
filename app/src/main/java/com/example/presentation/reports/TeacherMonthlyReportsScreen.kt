package com.example.presentation.reports

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.domain.model.AttendanceStatus
import com.example.presentation.AppViewModelProvider
import com.example.ui.theme.*

/**
 * 📑 الشاشة الكاملة للتقارير الشهرية الشاملة
 * Dedicated Full Screen for Monthly Reports & Analytics
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherMonthlyReportsScreen(
    onNavigateBack: () -> Unit,
    viewModel: MonthlyReportsViewModel = viewModel(factory = AppViewModelProvider)
) {
    val context = LocalContext.current
    val selectedSection by viewModel.selectedSection.collectAsState()
    val selectedViewMode by viewModel.selectedViewMode.collectAsState()
    val selectedMonth by viewModel.selectedMonth.collectAsState()
    val selectedStudentId by viewModel.selectedStudentId.collectAsState()
    val selectedRankingCriterion by viewModel.selectedRankingCriterion.collectAsState()

    val quranSummary by viewModel.quranRingSummary.collectAsState()
    val schoolSummary by viewModel.schoolSummary.collectAsState()
    val selectedComparisonStudentIds by viewModel.selectedComparisonStudentIds.collectAsState()

    var showMonthMenu by remember { mutableStateOf(false) }
    var parentCardModalData by remember { mutableStateOf<com.example.util.ParentAchievementCardData?>(null) }

    parentCardModalData?.let { modalData ->
        ParentQuickFollowUpDialog(
            initialData = modalData,
            onDismiss = { parentCardModalData = null }
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    Scaffold(
        topBar = {
            com.example.ui.components.AppTopBar(
                title = "التقارير والإحصائيات الشهرية",
                subtitle = "لوحة تحليل الأداء والحضور الشاملة",
                onNavigateBack = onNavigateBack
            )
        },
        containerColor = BackgroundLight
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            // ──────────────────────────────────────────
            // 1. SECTION TABS (Quran vs School)
            // ──────────────────────────────────────────
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceWhite)
                        .border(1.dp, OutlineBorder, RoundedCornerShape(16.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MonthlyReportSection.values().forEach { section ->
                        val isSelected = section == selectedSection
                        val activeBg = if (section == MonthlyReportSection.QURAN_CIRCLE) PrimaryTeal else SuccessGreen

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) activeBg else Color.Transparent)
                                .clickable { viewModel.selectSection(section) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (section == MonthlyReportSection.QURAN_CIRCLE) Icons.Default.MenuBook else Icons.Default.School,
                                    contentDescription = null,
                                    tint = if (isSelected) OnPrimaryWhite else TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = section.title,
                                    color = if (isSelected) OnPrimaryWhite else TextSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Quick Native PDF Export, Print & Share Banner
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.dp, OutlineBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "تصدير وطباعة التقرير الشهري الرسمي",
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = "توليد ملف PDF رسمي شامل متعدد الصفحات أو الطباعة المباشرة",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (selectedSection == MonthlyReportSection.QURAN_CIRCLE) {
                                        ReportExportUtils.exportMonthlyQuranComprehensivePdf(
                                            context = context,
                                            summary = quranSummary,
                                            monthLabel = selectedMonth.labelArabic
                                        )
                                    } else {
                                        ReportExportUtils.exportMonthlySchoolComprehensivePdf(
                                            context = context,
                                            summary = schoolSummary,
                                            monthLabel = selectedMonth.labelArabic
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = OnPrimaryWhite),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = null, tint = OnPrimaryWhite, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("تصدير PDF شامل", color = OnPrimaryWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    if (selectedSection == MonthlyReportSection.QURAN_CIRCLE) {
                                        com.example.util.ExcelCsvExportImportManager.exportMonthlyQuranCsv(
                                            context = context,
                                            summary = quranSummary,
                                            monthLabel = selectedMonth.labelArabic
                                        )
                                    } else {
                                        com.example.util.ExcelCsvExportImportManager.exportMonthlySchoolCsv(
                                            context = context,
                                            summary = schoolSummary,
                                            monthLabel = selectedMonth.labelArabic
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SuccessGreen),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Icon(imageVector = Icons.Default.TableView, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Excel", color = SuccessGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    if (selectedSection == MonthlyReportSection.QURAN_CIRCLE) {
                                        val topStudent = quranSummary.studentReports.firstOrNull()
                                        val payload = com.example.util.PdfReportExporter.ReportPayload(
                                            institutionName = "منصات الأستاذ أمجد المحمدي - حلقة تحفيظ القرآن",
                                            studentName = topStudent?.studentName ?: "تقرير الحلقة الشهري",
                                            gradeOrClass = "حلقة ربيعة بن كعب الأسلمي",
                                            dateOrPeriod = selectedMonth.labelArabic,
                                            summaryMetrics = listOf(
                                                com.example.util.PdfReportExporter.ReportItem("إجمالي الطلاب", "${quranSummary.totalStudents}"),
                                                com.example.util.PdfReportExporter.ReportItem("نسبة الحضور", "${quranSummary.overallAttendanceRate.toInt()}%"),
                                                com.example.util.PdfReportExporter.ReportItem("أيام التسجيل", "${quranSummary.totalRecordedDays}"),
                                                com.example.util.PdfReportExporter.ReportItem("جلسات الحفظ", "${quranSummary.totalMemorizationSessions}")
                                            ),
                                            subjectScores = quranSummary.studentReports.map { st ->
                                                com.example.util.PdfReportExporter.ReportItem(
                                                    label = st.studentName,
                                                    value = "${st.attendanceRate.toInt()}% مواظبة",
                                                    note = "حفظ: ${st.memorizationDaysCount} يوم | مراجعة: ${st.revisionDaysCount} يوم"
                                                )
                                            },
                                            teacherNotes = "تقرير شهري شامل لحلقة ربيعة بن كعب الأسلمي لشهر ${selectedMonth.labelArabic}."
                                        )
                                        val file = com.example.util.PdfReportExporter.generateReportPdf(context, payload)
                                        if (file != null) {
                                            com.example.util.CertificateAndParentCardExporter.printPdfFile(
                                                context = context,
                                                pdfFile = file,
                                                jobName = "التقرير_الشهري_للحلقة_${selectedMonth.monthKey}"
                                            )
                                        }
                                    } else {
                                        val topStudent = schoolSummary.studentReports.firstOrNull()
                                        val payload = com.example.util.PdfReportExporter.ReportPayload(
                                            institutionName = "منصات الأستاذ أمجد المحمدي - التعليم العام",
                                            studentName = topStudent?.studentName ?: "تقرير المدرسة الشهري",
                                            gradeOrClass = "المدرسة الحكومية",
                                            dateOrPeriod = selectedMonth.labelArabic,
                                            summaryMetrics = listOf(
                                                com.example.util.PdfReportExporter.ReportItem("إجمالي الطلاب", "${schoolSummary.totalStudents}"),
                                                com.example.util.PdfReportExporter.ReportItem("نسبة الحضور", "${schoolSummary.overallAttendanceRate.toInt()}%"),
                                                com.example.util.PdfReportExporter.ReportItem("معدل الاختبارات", "${schoolSummary.averageExamScore.toInt()}%"),
                                                com.example.util.PdfReportExporter.ReportItem("نسبة النجاح", "${schoolSummary.examPassRate.toInt()}%")
                                            ),
                                            subjectScores = schoolSummary.studentReports.map { st ->
                                                com.example.util.PdfReportExporter.ReportItem(
                                                    label = st.studentName,
                                                    value = "${st.avgExamScore.toInt()}%",
                                                    note = "واجبات: ${st.avgHomeworkScore.toInt()}% | حضور: ${st.attendanceRate.toInt()}%"
                                                )
                                            },
                                            teacherNotes = "التقرير الشهري العام للمدرسة الحكومية لشهر ${selectedMonth.labelArabic}."
                                        )
                                        val file = com.example.util.PdfReportExporter.generateReportPdf(context, payload)
                                        if (file != null) {
                                            com.example.util.CertificateAndParentCardExporter.printPdfFile(
                                                context = context,
                                                pdfFile = file,
                                                jobName = "التقرير_الشهري_للمدرسة_${selectedMonth.monthKey}"
                                            )
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SecondaryAmber),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Print, contentDescription = null, tint = SecondaryAmber, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("طباعة", color = SecondaryAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // ──────────────────────────────────────────
            // 1.5 MONTH FILTER
            // ──────────────────────────────────────────
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    viewModel.availableMonths.forEach { option ->
                        val isSelected = option.monthKey == selectedMonth.monthKey
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = if (isSelected) PrimaryTeal else SurfaceWhite,
                            border = BorderStroke(1.dp, if (isSelected) PrimaryTeal else OutlineBorder),
                            modifier = Modifier.clickable { viewModel.selectMonth(option) }
                        ) {
                            Text(
                                text = option.labelArabic,
                                color = if (isSelected) OnPrimaryWhite else TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // ──────────────────────────────────────────
            // 2. VIEW MODE SWITCHER (All Students vs Single Student)
            // ──────────────────────────────────────────
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MonthlyReportViewMode.values().forEach { mode ->
                        val isSelected = mode == selectedViewMode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    viewModel.selectViewMode(mode)
                                    if (mode == MonthlyReportViewMode.ALL_STUDENTS) {
                                        viewModel.selectStudent(null)
                                    }
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) PrimaryContainerTeal else SurfaceWhite,
                            border = BorderStroke(1.dp, if (isSelected) PrimaryTeal else OutlineBorder)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.title,
                                    color = if (isSelected) PrimaryTeal else TextSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // ──────────────────────────────────────────
            // 3. STUDENT SELECTOR CHIPS (When in Single Student mode)
            // ──────────────────────────────────────────
            if (selectedViewMode == MonthlyReportViewMode.SINGLE_STUDENT) {
                item {
                    val studentsList = if (selectedSection == MonthlyReportSection.QURAN_CIRCLE) {
                        quranSummary.studentReports.map { it.studentId to it.studentName }
                    } else {
                        schoolSummary.studentReports.map { it.studentId to it.studentName }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(SurfaceWhite)
                            .border(1.dp, OutlineBorder, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "اختر الطالب لعرض تقريره الفردي:",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            studentsList.forEach { (id, name) ->
                                val isChosen = id == selectedStudentId || (selectedStudentId == null && id == studentsList.firstOrNull()?.first)
                                Surface(
                                    modifier = Modifier.clickable { viewModel.selectStudent(id) },
                                    shape = RoundedCornerShape(50.dp),
                                    color = if (isChosen) PrimaryTeal else SurfaceSubtle,
                                    border = BorderStroke(1.dp, if (isChosen) PrimaryTeal else OutlineBorder)
                                ) {
                                    Text(
                                        text = name,
                                        color = if (isChosen) OnPrimaryWhite else TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ──────────────────────────────────────────
            // 4. MAIN CONTENT (QURAN vs SCHOOL)
            // ──────────────────────────────────────────
            if (selectedSection == MonthlyReportSection.QURAN_CIRCLE) {
                if (!quranSummary.hasData) {
                    item {
                        EmptyReportCard(monthLabel = selectedMonth.labelArabic)
                    }
                } else {
                    when (selectedViewMode) {
                        MonthlyReportViewMode.ALL_STUDENTS -> {
                            // 1. Overview KPIs
                            item {
                                QuranOverviewKpisCard(
                                    summary = quranSummary,
                                    monthLabel = selectedMonth.labelArabic,
                                    onExportPdf = {
                                        ReportExportUtils.exportMonthlyQuranComprehensivePdf(context, quranSummary, selectedMonth.labelArabic)
                                    },
                                    onShare = {
                                        ReportExportUtils.shareMonthlyQuranComprehensiveReport(context, quranSummary, selectedMonth.labelArabic)
                                    }
                                )
                            }

                            // 2. Best/Top Students Highlights (Section 13)
                            item {
                                TopQuranStudentsCard(
                                    summary = quranSummary,
                                    onSelectStudent = {
                                        viewModel.selectViewMode(MonthlyReportViewMode.SINGLE_STUDENT)
                                        viewModel.selectStudent(it)
                                    }
                                )
                            }

                            // 3. Students Needing Follow-up (Section 14)
                            item {
                                QuranFollowUpCard(
                                    summary = quranSummary,
                                    onSelectStudent = {
                                        viewModel.selectViewMode(MonthlyReportViewMode.SINGLE_STUDENT)
                                        viewModel.selectStudent(it)
                                    }
                                )
                            }

                            // 4. Visual Analytics & Charts (Section 16)
                            item {
                                QuranVisualChartsCard(summary = quranSummary)
                            }

                            // 5. Ranking Table (Section 6 & 13)
                            item {
                                QuranRankingTableCard(
                                    summary = quranSummary,
                                    selectedCriterion = selectedRankingCriterion,
                                    onSelectCriterion = { viewModel.selectRankingCriterion(it) },
                                    onSelectStudent = {
                                        viewModel.selectViewMode(MonthlyReportViewMode.SINGLE_STUDENT)
                                        viewModel.selectStudent(it)
                                    }
                                )
                            }
                        }

                        MonthlyReportViewMode.STUDENT_COMPARISON -> {
                            // Student Comparison View (Section 15)
                            item {
                                QuranComparisonView(
                                    summary = quranSummary,
                                    selectedIds = selectedComparisonStudentIds,
                                    onToggleStudent = { viewModel.toggleStudentForComparison(it) },
                                    onSelectStudentDetail = {
                                        viewModel.selectViewMode(MonthlyReportViewMode.SINGLE_STUDENT)
                                        viewModel.selectStudent(it)
                                    }
                                )
                            }
                        }

                        MonthlyReportViewMode.SINGLE_STUDENT -> {
                            val effectiveStudentId = selectedStudentId ?: quranSummary.studentReports.firstOrNull()?.studentId
                            val studentReport = quranSummary.studentReports.find { it.studentId == effectiveStudentId }

                            if (studentReport != null) {
                                item {
                                    QuranStudentDetailView(
                                        report = studentReport,
                                        monthLabel = selectedMonth.labelArabic,
                                        onExportPdf = {
                                            ReportExportUtils.exportMonthlyQuranStudentPdf(context, studentReport, selectedMonth.labelArabic)
                                        },
                                        onShare = {
                                            ReportExportUtils.shareMonthlyQuranStudentReport(context, studentReport, selectedMonth.labelArabic)
                                        },
                                        onOpenParentCard = {
                                            parentCardModalData = com.example.util.ParentAchievementCardData.fromMonthlyQuranReport(
                                                report = studentReport,
                                                monthLabel = selectedMonth.labelArabic
                                            )
                                        }
                                    )
                                }
                            } else {
                                item {
                                    EmptyReportCard(monthLabel = selectedMonth.labelArabic)
                                }
                            }
                        }
                    }
                }
            } else {
                // School Section
                if (!schoolSummary.hasData) {
                    item {
                        EmptyReportCard(monthLabel = selectedMonth.labelArabic)
                    }
                } else {
                    when (selectedViewMode) {
                        MonthlyReportViewMode.ALL_STUDENTS -> {
                            // 1. Overview KPIs
                            item {
                                SchoolOverviewKpisCard(
                                    summary = schoolSummary,
                                    monthLabel = selectedMonth.labelArabic,
                                    onExportPdf = {
                                        ReportExportUtils.exportMonthlySchoolComprehensivePdf(context, schoolSummary, selectedMonth.labelArabic)
                                    },
                                    onShare = {
                                        ReportExportUtils.shareMonthlySchoolComprehensiveReport(context, schoolSummary, selectedMonth.labelArabic)
                                    }
                                )
                            }

                            // 2. Best/Top Students Highlights (Section 13)
                            item {
                                TopSchoolStudentsCard(
                                    summary = schoolSummary,
                                    onSelectStudent = {
                                        viewModel.selectViewMode(MonthlyReportViewMode.SINGLE_STUDENT)
                                        viewModel.selectStudent(it)
                                    }
                                )
                            }

                            // 3. Students Needing Follow-up (Section 14)
                            item {
                                SchoolFollowUpCard(
                                    summary = schoolSummary,
                                    onSelectStudent = {
                                        viewModel.selectViewMode(MonthlyReportViewMode.SINGLE_STUDENT)
                                        viewModel.selectStudent(it)
                                    }
                                )
                            }

                            // 4. Visual Analytics & Charts (Section 16)
                            item {
                                SchoolVisualChartsCard(summary = schoolSummary)
                            }

                            // 5. Ranking Table (Section 6 & 13)
                            item {
                                SchoolRankingTableCard(
                                    summary = schoolSummary,
                                    selectedCriterion = selectedRankingCriterion,
                                    onSelectCriterion = { viewModel.selectRankingCriterion(it) },
                                    onSelectStudent = {
                                        viewModel.selectViewMode(MonthlyReportViewMode.SINGLE_STUDENT)
                                        viewModel.selectStudent(it)
                                    }
                                )
                            }
                        }

                        MonthlyReportViewMode.STUDENT_COMPARISON -> {
                            item {
                                SchoolComparisonView(
                                    summary = schoolSummary,
                                    selectedIds = selectedComparisonStudentIds,
                                    onToggleStudent = { viewModel.toggleStudentForComparison(it) },
                                    onSelectStudentDetail = {
                                        viewModel.selectViewMode(MonthlyReportViewMode.SINGLE_STUDENT)
                                        viewModel.selectStudent(it)
                                    }
                                )
                            }
                        }

                        MonthlyReportViewMode.SINGLE_STUDENT -> {
                            val effectiveStudentId = selectedStudentId ?: schoolSummary.studentReports.firstOrNull()?.studentId
                            val studentReport = schoolSummary.studentReports.find { it.studentId == effectiveStudentId }

                            if (studentReport != null) {
                                item {
                                    SchoolStudentDetailView(
                                        report = studentReport,
                                        monthLabel = selectedMonth.labelArabic,
                                        onExportPdf = {
                                            ReportExportUtils.exportMonthlySchoolStudentPdf(context, studentReport, selectedMonth.labelArabic)
                                        },
                                        onShare = {
                                            ReportExportUtils.shareMonthlySchoolStudentReport(context, studentReport, selectedMonth.labelArabic)
                                        },
                                        onOpenParentCard = {
                                            parentCardModalData = com.example.util.ParentAchievementCardData.fromMonthlySchoolReport(
                                                report = studentReport,
                                                monthLabel = selectedMonth.labelArabic
                                            )
                                        }
                                    )
                                }
                            } else {
                                item {
                                    EmptyReportCard(monthLabel = selectedMonth.labelArabic)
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

// ──────────────────────────────────────────
// COMPONENT: EMPTY REPORT CARD
// ──────────────────────────────────────────

@Composable
private fun EmptyReportCard(monthLabel: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(SecondaryContainerAmber),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.EventBusy,
                    contentDescription = null,
                    tint = SecondaryAmber,
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = "لا توجد بيانات مسجلة",
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "لا توجد سجلات حضور أو تسميع أو تقييمات متاحة لشهر ($monthLabel).\nيمكنك اختيار شهر أغسطس 2026 لاستعراض السجلات المعتمدة.",
                color = TextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ──────────────────────────────────────────
// COMPONENT: QURAN OVERVIEW KPIS CARD
// ──────────────────────────────────────────

@Composable
private fun QuranOverviewKpisCard(
    summary: MonthlyQuranRingSummary,
    monthLabel: String,
    onExportPdf: () -> Unit,
    onShare: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "المؤشرات الإجمالية للحلقة",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "حلقة ربيعة بن كعب الأسلمي • $monthLabel",
                        color = PrimaryTeal,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = onExportPdf,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(PrimaryContainerTeal)
                    ) {
                        Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = "PDF", tint = PrimaryTeal)
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(SuccessContainer)
                    ) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = "Share", tint = SuccessGreen)
                    }
                }
            }

            // Stat Cards Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatPill(
                    title = "الطلاب",
                    value = "${summary.totalStudents}",
                    color = PrimaryTeal,
                    modifier = Modifier.weight(1f)
                )
                StatPill(
                    title = "أيام التسجيل",
                    value = "${summary.totalRecordedDays}",
                    color = InfoBlue,
                    modifier = Modifier.weight(1f)
                )
                StatPill(
                    title = "الحضور",
                    value = "${summary.totalPresent}",
                    color = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
                StatPill(
                    title = "الغياب",
                    value = "${summary.totalAbsent}",
                    color = ErrorRed,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatPill(
                    title = "الاستئذان",
                    value = "${summary.totalExcused}",
                    color = SecondaryAmber,
                    modifier = Modifier.weight(1f)
                )
                StatPill(
                    title = "جلسات الحفظ",
                    value = "${summary.totalMemorizationSessions}",
                    color = AccentPurple,
                    modifier = Modifier.weight(1f)
                )
                StatPill(
                    title = "جلسات المراجعة",
                    value = "${summary.totalRevisionSessions}",
                    color = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
                StatPill(
                    title = "نسبة المواظبة",
                    value = "${summary.overallAttendanceRate.toInt()}%",
                    color = PrimaryTeal,
                    modifier = Modifier.weight(1f)
                )
            }

            // Quran Progress Summary Box
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceSubtle,
                border = BorderStroke(1.dp, OutlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "جلسات الحفظ الجديد: ${summary.totalMemorizationSessions}",
                            color = AccentPurple,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "جلسات المراجعة: ${summary.totalRevisionSessions}",
                            color = SuccessGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (summary.memorizedSurahsList.isNotEmpty()) {
                        Text(
                            text = "السور المنجزة بالحلقة: ${summary.memorizedSurahsList.joinToString("، ")}",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

// ──────────────────────────────────────────
// COMPONENT: QURAN RANKING TABLE CARD
// ──────────────────────────────────────────

@Composable
private fun QuranRankingTableCard(
    summary: MonthlyQuranRingSummary,
    selectedCriterion: RankingCriterion,
    onSelectCriterion: (RankingCriterion) -> Unit,
    onSelectStudent: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "جدول ترتيب ومتابعة طلاب الحلقة",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )

            // Criterion Selector
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(RankingCriterion.ATTENDANCE, RankingCriterion.MEMORIZATION, RankingCriterion.REVISION).forEach { crit ->
                    val isChosen = crit == selectedCriterion
                    Surface(
                        modifier = Modifier.clickable { onSelectCriterion(crit) },
                        shape = RoundedCornerShape(50.dp),
                        color = if (isChosen) PrimaryTeal else SurfaceSubtle,
                        border = BorderStroke(1.dp, if (isChosen) PrimaryTeal else OutlineBorder)
                    ) {
                        Text(
                            text = crit.title,
                            color = if (isChosen) OnPrimaryWhite else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Sorted List
            val sortedList = remember(summary.studentReports, selectedCriterion) {
                when (selectedCriterion) {
                    RankingCriterion.ATTENDANCE -> summary.studentReports.sortedByDescending { it.attendanceRate }
                    RankingCriterion.MEMORIZATION -> summary.studentReports.sortedByDescending { it.memorizationDaysCount }
                    RankingCriterion.REVISION -> summary.studentReports.sortedByDescending { it.revisionDaysCount }
                    else -> summary.studentReports.sortedByDescending { it.attendanceRate }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                sortedList.forEachIndexed { index, student ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectStudent(student.studentId) },
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceSubtle,
                        border = BorderStroke(1.dp, OutlineBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when (index) {
                                                0 -> SecondaryAmber
                                                1 -> TextSecondary
                                                2 -> WarningAmber
                                                else -> PrimaryContainerTeal
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        color = if (index < 3) OnPrimaryWhite else PrimaryTeal,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Text(
                                    text = student.studentName,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "حفظ: ${student.memorizationDaysCount}",
                                    color = AccentPurple,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "مراجعة: ${student.revisionDaysCount}",
                                    color = SuccessGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${student.attendanceRate.toInt()}%",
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

// ──────────────────────────────────────────
// COMPONENT: QURAN STUDENT DETAIL VIEW
// ──────────────────────────────────────────

@Composable
private fun QuranStudentDetailView(
    report: MonthlyQuranStudentReport,
    monthLabel: String,
    onExportPdf: () -> Unit,
    onShare: () -> Unit,
    onOpenParentCard: () -> Unit = {}
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Student Header Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, OutlineBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = report.studentName,
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "حلقة ربيعة بن كعب الأسلمي • $monthLabel",
                            color = PrimaryTeal,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = onExportPdf,
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = OnPrimaryWhite),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = null, tint = OnPrimaryWhite, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PDF", color = OnPrimaryWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        IconButton(
                            onClick = onShare,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(SuccessContainer)
                        ) {
                            Icon(imageVector = Icons.Default.Share, contentDescription = "Share", tint = SuccessGreen)
                        }
                    }
                }

                // Parent Quick Follow-Up Button (Step 4)
                Button(
                    onClick = onOpenParentCard,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = OnPrimaryWhite),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.WorkspacePremium, contentDescription = null, tint = OnPrimaryWhite, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "بطاقة إنجاز ولي الأمر المصورة (PNG / واتساب)",
                        color = OnPrimaryWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // KPIs Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatPill(title = "حضور", value = "${report.presentCount}", color = SuccessGreen, modifier = Modifier.weight(1f))
                    StatPill(title = "غياب", value = "${report.absentCount}", color = ErrorRed, modifier = Modifier.weight(1f))
                    StatPill(title = "استئذان", value = "${report.excusedCount}", color = SecondaryAmber, modifier = Modifier.weight(1f))
                    StatPill(title = "نسبة المواظبة", value = "${report.attendanceRate.toInt()}%", color = PrimaryTeal, modifier = Modifier.weight(1f))
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceSubtle,
                    border = BorderStroke(1.dp, OutlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = PrimaryTeal,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "الأيام التي لا يوجد لها سجل لا تُحتسب غياباً، وتُسجَّل كـ 'غير مسجل'.",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Achievements Card
        if (report.achievements.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, OutlineBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "أبرز الإنجازات المحققة خلال الشهر",
                        color = SecondaryAmber,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    report.achievements.forEach { ach ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                            Text(text = ach, color = TextPrimary, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Timeline View (Section 10)
        QuranTimelineView(report = report)

        // Teacher Notes
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, OutlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "ملاحظات وتوجيهات الأستاذ أمجد",
                    color = PrimaryTeal,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = report.teacherNotes.ifBlank { "طالب متميز يظهر انضباطاً وحرصاً عالياً في حلقة ربيعة بن كعب الأسلمي." },
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        }
    }
}

// ──────────────────────────────────────────
// COMPONENT: SCHOOL OVERVIEW KPIS CARD
// ──────────────────────────────────────────

@Composable
private fun SchoolOverviewKpisCard(
    summary: MonthlySchoolSummary,
    monthLabel: String,
    onExportPdf: () -> Unit,
    onShare: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "المؤشرات الإجمالية للمدرسة الحكومية",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "قسم التعليم العام والمناهج الدراسية • $monthLabel",
                        color = SuccessGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = onExportPdf,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(SuccessContainer)
                    ) {
                        Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = "PDF", tint = SuccessGreen)
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(PrimaryContainerTeal)
                    ) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = "Share", tint = PrimaryTeal)
                    }
                }
            }

            // Stat Cards Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatPill(
                    title = "الطالبات",
                    value = "${summary.totalStudents}",
                    color = PrimaryTeal,
                    modifier = Modifier.weight(1f)
                )
                StatPill(
                    title = "أيام التسجيل",
                    value = "${summary.totalRecordedDays}",
                    color = InfoBlue,
                    modifier = Modifier.weight(1f)
                )
                StatPill(
                    title = "الحضور",
                    value = "${summary.totalPresent}",
                    color = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
                StatPill(
                    title = "الاستئذان",
                    value = "${summary.totalExcused}",
                    color = SecondaryAmber,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatPill(
                    title = "متوسط الاختبارات",
                    value = "${summary.averageExamScore.toInt()}%",
                    color = InfoBlue,
                    modifier = Modifier.weight(1f)
                )
                StatPill(
                    title = "متوسط الواجبات",
                    value = "${summary.averageHomeworkScore.toInt()}%",
                    color = AccentPurple,
                    modifier = Modifier.weight(1f)
                )
                StatPill(
                    title = "تسليم الواجبات",
                    value = "${summary.submittedAssignmentsCount}",
                    color = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
                StatPill(
                    title = "نسبة النجاح",
                    value = "${summary.examPassRate.toInt()}%",
                    color = SecondaryAmber,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

// ──────────────────────────────────────────
// COMPONENT: SCHOOL RANKING TABLE CARD
// ──────────────────────────────────────────

@Composable
private fun SchoolRankingTableCard(
    summary: MonthlySchoolSummary,
    selectedCriterion: RankingCriterion,
    onSelectCriterion: (RankingCriterion) -> Unit,
    onSelectStudent: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "جدول ترتيب ومتابعة طلاب المدرسة الحكومية",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(RankingCriterion.EXAMS, RankingCriterion.ASSIGNMENTS, RankingCriterion.ATTENDANCE).forEach { crit ->
                    val isChosen = crit == selectedCriterion
                    Surface(
                        modifier = Modifier.clickable { onSelectCriterion(crit) },
                        shape = RoundedCornerShape(50.dp),
                        color = if (isChosen) SuccessGreen else SurfaceSubtle,
                        border = BorderStroke(1.dp, if (isChosen) SuccessGreen else OutlineBorder)
                    ) {
                        Text(
                            text = crit.title,
                            color = if (isChosen) OnPrimaryWhite else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            val sortedList = remember(summary.studentReports, selectedCriterion) {
                when (selectedCriterion) {
                    RankingCriterion.EXAMS -> summary.studentReports.sortedByDescending { it.avgExamScore }
                    RankingCriterion.ASSIGNMENTS -> summary.studentReports.sortedByDescending { it.avgHomeworkScore }
                    RankingCriterion.ATTENDANCE -> summary.studentReports.sortedByDescending { it.attendanceRate }
                    else -> summary.studentReports.sortedByDescending { it.avgExamScore }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                sortedList.forEachIndexed { index, student ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectStudent(student.studentId) },
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceSubtle,
                        border = BorderStroke(1.dp, OutlineBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when (index) {
                                                0 -> SecondaryAmber
                                                1 -> TextSecondary
                                                2 -> WarningAmber
                                                else -> PrimaryContainerTeal
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        color = if (index < 3) OnPrimaryWhite else PrimaryTeal,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Text(
                                    text = student.studentName,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "اختبارات: ${student.avgExamScore.toInt()}%",
                                    color = InfoBlue,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "واجبات: ${student.avgHomeworkScore.toInt()}%",
                                    color = AccentPurple,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${student.attendanceRate.toInt()}%",
                                    color = SuccessGreen,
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

// ──────────────────────────────────────────
// COMPONENT: SCHOOL STUDENT DETAIL VIEW
// ──────────────────────────────────────────

@Composable
private fun SchoolStudentDetailView(
    report: MonthlySchoolStudentReport,
    monthLabel: String,
    onExportPdf: () -> Unit,
    onShare: () -> Unit,
    onOpenParentCard: () -> Unit = {}
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, OutlineBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = report.studentName,
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "المدرسة الحكومية • $monthLabel",
                            color = SuccessGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = onExportPdf,
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = OnPrimaryWhite),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = null, tint = OnPrimaryWhite, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PDF", color = OnPrimaryWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        IconButton(
                            onClick = onShare,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(PrimaryContainerTeal)
                        ) {
                            Icon(imageVector = Icons.Default.Share, contentDescription = "Share", tint = PrimaryTeal)
                        }
                    }
                }

                // Parent Quick Follow-Up Button (Step 4)
                Button(
                    onClick = onOpenParentCard,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = OnPrimaryWhite),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.WorkspacePremium, contentDescription = null, tint = OnPrimaryWhite, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "بطاقة إنجاز ولي الأمر المصورة (PNG / واتساب)",
                        color = OnPrimaryWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatPill(title = "حضور", value = "${report.presentCount}", color = SuccessGreen, modifier = Modifier.weight(1f))
                    StatPill(title = "اختبارات", value = "${report.avgExamScore.toInt()}%", color = InfoBlue, modifier = Modifier.weight(1f))
                    StatPill(title = "واجبات", value = "${report.avgHomeworkScore.toInt()}%", color = AccentPurple, modifier = Modifier.weight(1f))
                    StatPill(title = "نسبة المواظبة", value = "${report.attendanceRate.toInt()}%", color = PrimaryTeal, modifier = Modifier.weight(1f))
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceSubtle,
                    border = BorderStroke(1.dp, OutlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "الأيام التي لا يوجد لها سجل لا تُحتسب غياباً، وتُسجَّل كـ 'غير مسجل'.",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        if (report.achievements.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, OutlineBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "أبرز الإنجازات الأكاديمية",
                        color = SecondaryAmber,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    report.achievements.forEach { ach ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                            Text(text = ach, color = TextPrimary, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, OutlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "توجيهات وملاحظات الأستاذ أمجد المحمدي",
                    color = SuccessGreen,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = report.teacherNotes.ifBlank { "طالبة متميزة في المدرسة الحكومية وتتمتع بأداء أكاديمي منتظم ومثالي." },
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        }
    }
}

// ──────────────────────────────────────────
// COMPONENT: STAT PILL
// ──────────────────────────────────────────

@Composable
private fun StatPill(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = SurfaceSubtle,
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = title, color = TextSecondary, fontSize = 10.sp, textAlign = TextAlign.Center)
            Text(text = value, color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}
