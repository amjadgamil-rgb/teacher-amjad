package com.example.presentation.reports

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.source.August2026DataManager
import com.example.data.source.AugustDailyEntry
import com.example.domain.model.AttendanceStatus
import com.example.ui.components.ReportCard
import com.example.ui.components.StatItem
import com.example.ui.theme.*

/**
 * 📊 نظام التقارير والإحصائيات الشهرية (Monthly Reports & Analytics Dashboard Card)
 * Compact, modern, wrap-content height card strictly conforming to design guidelines.
 */
@Composable
fun MonthlyReportsSection(
    viewModel: MonthlyReportsViewModel,
    modifier: Modifier = Modifier,
    onNavigateToFullReports: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val selectedSection by viewModel.selectedSection.collectAsState()
    val selectedPeriodType by viewModel.selectedPeriodType.collectAsState()
    val selectedMonth by viewModel.selectedMonth.collectAsState()
    val selectedStudentId by viewModel.selectedStudentId.collectAsState()

    val quranSummary by viewModel.quranRingSummary.collectAsState()
    val schoolSummary by viewModel.schoolSummary.collectAsState()

    var showComprehensiveReportDialog by remember { mutableStateOf(false) }
    var detailedReportStudent by remember { mutableStateOf<MonthlyQuranStudentReport?>(null) }
    var detailedSchoolStudent by remember { mutableStateOf<MonthlySchoolStudentReport?>(null) }
    var showMonthDropdown by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, OutlineBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(PrimaryContainerTeal),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Analytics,
                            contentDescription = null,
                            tint = PrimaryTeal,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Text(
                        text = "التقارير والإحصائيات الشهرية",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (onNavigateToFullReports != null) {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = PrimaryContainerTeal,
                        modifier = Modifier.clickable { onNavigateToFullReports() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "عرض الكل",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryTeal,
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = PrimaryTeal,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            // 2. Section Options Capsule
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50.dp))
                    .background(SurfaceSubtle)
                    .border(1.dp, OutlineBorder, RoundedCornerShape(50.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val isQuran = selectedSection == MonthlyReportSection.QURAN_CIRCLE
                val isSchool = selectedSection == MonthlyReportSection.GOVERNMENT_SCHOOL

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50.dp))
                        .background(if (isQuran) PrimaryTeal else Color.Transparent)
                        .clickable { viewModel.selectSection(MonthlyReportSection.QURAN_CIRCLE) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoStories,
                            contentDescription = null,
                            tint = if (isQuran) Color.White else TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "حلقة ربيعة بن كعب",
                            fontSize = 12.sp,
                            fontWeight = if (isQuran) FontWeight.Bold else FontWeight.Medium,
                            color = if (isQuran) Color.White else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50.dp))
                        .background(if (isSchool) PrimaryTeal else Color.Transparent)
                        .clickable { viewModel.selectSection(MonthlyReportSection.GOVERNMENT_SCHOOL) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = null,
                            tint = if (isSchool) Color.White else TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "المدرسة الحكومية",
                            fontSize = 12.sp,
                            fontWeight = if (isSchool) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSchool) Color.White else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 3. Month Selection Pills (50dp capsules)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isThisMonth = selectedPeriodType == MonthlyPeriodType.THIS_MONTH
                val isLastMonth = selectedPeriodType == MonthlyPeriodType.LAST_MONTH
                val isSpecific = selectedPeriodType == MonthlyPeriodType.SPECIFIC_MONTH

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50.dp))
                        .background(if (isThisMonth) PrimaryContainerTeal else SurfaceSubtle)
                        .border(
                            1.dp,
                            if (isThisMonth) PrimaryTeal else OutlineBorder,
                            RoundedCornerShape(50.dp)
                        )
                        .clickable { viewModel.selectPeriodType(MonthlyPeriodType.THIS_MONTH) }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "هذا الشهر",
                        fontSize = 12.sp,
                        fontWeight = if (isThisMonth) FontWeight.Bold else FontWeight.Medium,
                        color = if (isThisMonth) PrimaryTeal else TextSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50.dp))
                        .background(if (isLastMonth) PrimaryContainerTeal else SurfaceSubtle)
                        .border(
                            1.dp,
                            if (isLastMonth) PrimaryTeal else OutlineBorder,
                            RoundedCornerShape(50.dp)
                        )
                        .clickable { viewModel.selectPeriodType(MonthlyPeriodType.LAST_MONTH) }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "الشهر الماضي",
                        fontSize = 12.sp,
                        fontWeight = if (isLastMonth) FontWeight.Bold else FontWeight.Medium,
                        color = if (isLastMonth) PrimaryTeal else TextSecondary
                    )
                }

                Box(modifier = Modifier.weight(1.25f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50.dp))
                            .background(if (isSpecific) PrimaryContainerTeal else SurfaceSubtle)
                            .border(
                                1.dp,
                                if (isSpecific) PrimaryTeal else OutlineBorder,
                                RoundedCornerShape(50.dp)
                            )
                            .clickable { showMonthDropdown = true }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = if (isSpecific) PrimaryTeal else TextSecondary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = selectedMonth.labelArabic.take(12),
                            fontSize = 11.sp,
                            fontWeight = if (isSpecific) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSpecific) PrimaryTeal else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            tint = if (isSpecific) PrimaryTeal else TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showMonthDropdown,
                        onDismissRequest = { showMonthDropdown = false },
                        modifier = Modifier.background(SurfaceWhite)
                    ) {
                        viewModel.availableMonths.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        option.labelArabic,
                                        color = if (option.monthKey == selectedMonth.monthKey) PrimaryTeal else TextPrimary,
                                        fontWeight = if (option.monthKey == selectedMonth.monthKey) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 13.sp
                                    )
                                },
                                onClick = {
                                    viewModel.selectMonth(option)
                                    showMonthDropdown = false
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.CalendarToday,
                                        contentDescription = null,
                                        tint = if (option.monthKey == selectedMonth.monthKey) PrimaryTeal else TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // 4. Compact Stats Overview
            if (selectedSection == MonthlyReportSection.QURAN_CIRCLE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactKpiBox(
                        title = "الطلاب",
                        value = "${quranSummary.totalStudents}",
                        color = PrimaryTeal,
                        modifier = Modifier.weight(1f)
                    )
                    CompactKpiBox(
                        title = "الحضور",
                        value = "${quranSummary.totalPresent}",
                        color = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                    CompactKpiBox(
                        title = "الغياب",
                        value = "${quranSummary.totalAbsent}",
                        color = ErrorRed,
                        modifier = Modifier.weight(1f)
                    )
                    CompactKpiBox(
                        title = "التسميع",
                        value = "${quranSummary.totalMemorizationSessions}",
                        color = SecondaryAmber,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { showComprehensiveReportDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryTeal,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Assessment,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "عرض التقرير الشامل",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    IconButton(
                        onClick = {
                            ReportExportUtils.exportMonthlyQuranComprehensivePdf(
                                context,
                                quranSummary,
                                selectedMonth.labelArabic
                            )
                        },
                        modifier = Modifier
                            .size(42.dp)
                            .background(ErrorContainer, RoundedCornerShape(12.dp))
                            .border(1.dp, ErrorRed.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "PDF",
                            tint = ErrorRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            ReportExportUtils.shareMonthlyQuranComprehensiveReport(
                                context,
                                quranSummary,
                                selectedMonth.labelArabic
                            )
                        },
                        modifier = Modifier
                            .size(42.dp)
                            .background(PrimaryContainerTeal, RoundedCornerShape(12.dp))
                            .border(1.dp, PrimaryTeal.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "مشاركة",
                            tint = PrimaryTeal,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactKpiBox(
                        title = "الطلاب",
                        value = "${schoolSummary.totalStudents}",
                        color = PrimaryTeal,
                        modifier = Modifier.weight(1f)
                    )
                    CompactKpiBox(
                        title = "الحضور",
                        value = "${schoolSummary.totalPresent}",
                        color = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                    CompactKpiBox(
                        title = "متوسط الدرجات",
                        value = "${schoolSummary.averageExamScore.toInt()}%",
                        color = SecondaryAmber,
                        modifier = Modifier.weight(1f)
                    )
                    CompactKpiBox(
                        title = "نسبة الحضور",
                        value = "${schoolSummary.overallAttendanceRate.toInt()}%",
                        color = InfoBlue,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (onNavigateToFullReports != null) {
                    Button(
                        onClick = onNavigateToFullReports,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryTeal,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "عرض تقرير المدرسة الكامل",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // ==========================================
    // 5. DIALOGS (Comprehensive Ring Report & Student Detailed Report)
    // ==========================================
    if (showComprehensiveReportDialog) {
        QuranComprehensiveReportDialog(
            summary = quranSummary,
            selectedMonth = selectedMonth.labelArabic,
            onDismiss = { showComprehensiveReportDialog = false },
            onShare = {
                ReportExportUtils.shareMonthlyQuranComprehensiveReport(
                    context,
                    quranSummary,
                    selectedMonth.labelArabic
                )
            },
            onPdf = {
                ReportExportUtils.exportMonthlyQuranComprehensivePdf(
                    context,
                    quranSummary,
                    selectedMonth.labelArabic
                )
            }
        )
    }

    detailedReportStudent?.let { studentReport ->
        QuranStudentDetailedReportDialog(
            report = studentReport,
            selectedMonth = selectedMonth.labelArabic,
            onDismiss = { detailedReportStudent = null },
            onShare = {
                ReportExportUtils.shareMonthlyQuranStudentReport(
                    context,
                    studentReport,
                    selectedMonth.labelArabic
                )
            },
            onPdf = {
                ReportExportUtils.exportMonthlyQuranStudentPdf(
                    context,
                    studentReport,
                    selectedMonth.labelArabic
                )
            }
        )
    }

    detailedSchoolStudent?.let { schoolStudent ->
        SchoolStudentDetailedReportDialog(
            report = schoolStudent,
            selectedMonth = selectedMonth.labelArabic,
            onDismiss = { detailedSchoolStudent = null }
        )
    }
}

@Composable
private fun CompactKpiBox(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceSubtle,
        border = BorderStroke(1.dp, OutlineBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = title,
                fontSize = 11.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuranRingMonthlyView(
    summary: MonthlyQuranRingSummary,
    selectedMonth: String,
    onShowComprehensive: () -> Unit,
    onViewStudent: (MonthlyQuranStudentReport) -> Unit,
    onShareComprehensive: () -> Unit,
    onPdfComprehensive: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiStatBox(
                    title = "عدد الطلاب",
                    value = "${summary.totalStudents}",
                    icon = Icons.Default.Group,
                    color = PrimaryTeal,
                    modifier = Modifier.weight(1f)
                )
                KpiStatBox(
                    title = "إجمالي الحضور",
                    value = "${summary.totalPresent}",
                    icon = Icons.Default.CheckCircle,
                    color = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
                KpiStatBox(
                    title = "إجمالي الغياب",
                    value = "${summary.totalAbsent}",
                    icon = Icons.Default.Cancel,
                    color = ErrorRed,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiStatBox(
                    title = "إجمالي الاستئذان",
                    value = "${summary.totalExcused}",
                    icon = Icons.Default.Help,
                    color = WarningAmber,
                    modifier = Modifier.weight(1f)
                )
                KpiStatBox(
                    title = "سجلات الحفظ",
                    value = "${summary.totalMemorizationSessions}",
                    icon = Icons.Default.AutoStories,
                    color = PrimaryTeal,
                    modifier = Modifier.weight(1f)
                )
                KpiStatBox(
                    title = "سجلات المراجعة",
                    value = "${summary.totalRevisionSessions}",
                    icon = Icons.Default.Cached,
                    color = SecondaryAmber,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, OutlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Default.Assessment,
                        contentDescription = null,
                        tint = PrimaryTeal,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            "التقرير الشامل للحلقة",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Text(
                            "كشف موحد لجميع الطلاب",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = onPdfComprehensive,
                        modifier = Modifier
                            .size(38.dp)
                            .background(ErrorContainer, RoundedCornerShape(10.dp))
                    ) {
                        Icon(
                            Icons.Default.PictureAsPdf,
                            contentDescription = "PDF",
                            tint = ErrorRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = onShareComprehensive,
                        modifier = Modifier
                            .size(38.dp)
                            .background(PrimaryContainerTeal, RoundedCornerShape(10.dp))
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = "مشاركة",
                            tint = PrimaryTeal,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Button(
                        onClick = onShowComprehensive,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Text("عرض", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuranStudentCard(
    index: Int,
    report: MonthlyQuranStudentReport,
    onViewReport: () -> Unit
) {
    ReportCard(
        index = index,
        studentName = report.studentName,
        sectionOrRingName = "حلقة ربيعة بن كعب الأسلمي",
        attendanceCount = report.presentCount,
        absentCount = report.absentCount,
        memorizationDaysCount = report.memorizationDaysCount,
        revisionDaysCount = report.revisionDaysCount,
        attendanceRate = report.attendanceRate,
        onViewReport = onViewReport
    )
}

@Composable
private fun MiniMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = color)
        Text(label, fontSize = 11.sp, color = TextSecondary)
    }
}

@Composable
private fun KpiStatBox(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        modifier = modifier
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
                Text(
                    title,
                    fontSize = 11.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                value,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }
    }
}

@Composable
private fun QuranComprehensiveReportDialog(
    summary: MonthlyQuranRingSummary,
    selectedMonth: String,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onPdf: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, OutlineBorder),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.9f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PrimaryContainerTeal),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Assessment,
                                contentDescription = null,
                                tint = PrimaryTeal,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                "التقرير الشامل للحلقة",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                "حلقة ربيعة بن كعب الأسلمي • $selectedMonth",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = TextSecondary)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceSubtle, RoundedCornerShape(14.dp))
                        .border(1.dp, OutlineBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    MiniMetric(label = "الطلاب", value = "${summary.totalStudents}", color = TextPrimary)
                    MiniMetric(label = "الحضور", value = "${summary.totalPresent}", color = SuccessGreen)
                    MiniMetric(label = "الغياب", value = "${summary.totalAbsent}", color = ErrorRed)
                    MiniMetric(label = "الاستئذان", value = "${summary.totalExcused}", color = WarningAmber)
                    MiniMetric(label = "الحفظ", value = "${summary.totalMemorizationSessions}", color = PrimaryTeal)
                    MiniMetric(label = "المراجعة", value = "${summary.totalRevisionSessions}", color = SecondaryAmber)
                    MiniMetric(label = "المتوسط", value = "${summary.overallAttendanceRate.toInt()}%", color = SuccessGreen)
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(
                        items = summary.studentReports,
                        key = { index, st -> "${st.studentId}_$index" }
                    ) { index, st ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceSubtle,
                            border = BorderStroke(1.dp, OutlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        "${index + 1}",
                                        color = PrimaryTeal,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        st.studentName,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${st.presentCount}✓", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
                                    Text("${st.absentCount}✗", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ErrorRed)
                                    Text("${st.excusedCount}!", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WarningAmber)
                                    Surface(
                                        shape = RoundedCornerShape(50.dp),
                                        color = SuccessContainer
                                    ) {
                                        Text(
                                            "${st.attendanceRate.toInt()}%",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SuccessGreen,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onShare,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("مشاركة التقرير", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onPdf,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تصدير PDF", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuranStudentDetailedReportDialog(
    report: MonthlyQuranStudentReport,
    selectedMonth: String,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onPdf: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, OutlineBorder),
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.92f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(PrimaryContainerTeal, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = null,
                                    tint = PrimaryTeal,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    "تقرير الطالب: ${report.studentName}",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    "حلقة ربيعة بن كعب الأسلمي • $selectedMonth",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = TextSecondary)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceSubtle, RoundedCornerShape(14.dp))
                            .border(1.dp, OutlineBorder, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        MiniMetric(label = "الحضور", value = "${report.presentCount}", color = SuccessGreen)
                        MiniMetric(label = "الغياب", value = "${report.absentCount}", color = ErrorRed)
                        MiniMetric(label = "الاستئذان", value = "${report.excusedCount}", color = WarningAmber)
                        MiniMetric(label = "الحفظ", value = "${report.memorizationDaysCount}", color = PrimaryTeal)
                        MiniMetric(label = "المراجعة", value = "${report.revisionDaysCount}", color = SecondaryAmber)
                        MiniMetric(label = "النسبة", value = "${report.attendanceRate.toInt()}%", color = SuccessGreen)
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (report.memorizationJourney.isNotEmpty()) {
                            item(key = "memorization_journey_card") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = SurfaceWhite,
                                    border = BorderStroke(1.dp, OutlineBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.AutoStories,
                                                contentDescription = null,
                                                tint = PrimaryTeal,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                "مسيرة الحفظ (${report.memorizationJourney.size} جلسات)",
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = TextPrimary
                                            )
                                        }
                                        report.memorizationJourney.forEach { (date, text) ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(SurfaceSubtle, RoundedCornerShape(10.dp))
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(text, fontSize = 13.sp, color = TextPrimary, modifier = Modifier.weight(1f))
                                                Text(date, fontSize = 11.sp, color = PrimaryTeal, fontWeight = FontWeight.Medium)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (report.revisionJourney.isNotEmpty()) {
                            item(key = "revision_journey_card") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = SurfaceWhite,
                                    border = BorderStroke(1.dp, OutlineBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Cached,
                                                contentDescription = null,
                                                tint = SecondaryAmber,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                "مسيرة المراجعة والسرد (${report.revisionJourney.size} جلسات)",
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = TextPrimary
                                            )
                                        }
                                        report.revisionJourney.forEach { (date, text) ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(SurfaceSubtle, RoundedCornerShape(10.dp))
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(text, fontSize = 13.sp, color = TextPrimary, modifier = Modifier.weight(1f))
                                                Text(date, fontSize = 11.sp, color = SecondaryAmber, fontWeight = FontWeight.Medium)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (report.dailyRecords.isNotEmpty()) {
                            item(key = "daily_records_header") {
                                Text(
                                    "السجل اليومي المفصل (${report.dailyRecords.size} يوماً)",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = TextPrimary
                                )
                            }
                            itemsIndexed(
                                items = report.dailyRecords,
                                key = { idx, entry -> "${entry.date}_${entry.dayNameArabic}_$idx" }
                            ) { _, entry ->
                                DailyRecordCard(entry = entry)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onShare,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("مشاركة التقرير", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onPdf,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تصدير PDF", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyRecordCard(entry: AugustDailyEntry) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    Icon(
                        Icons.Default.Event,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        entry.dayNameArabic,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }

                val (badgeBg, badgeFg, badgeLabel) = when (entry.attendanceStatus) {
                    AttendanceStatus.PRESENT -> Triple(SuccessContainer, SuccessGreen, "حاضر")
                    AttendanceStatus.ABSENT -> Triple(ErrorContainer, ErrorRed, "غائب")
                    AttendanceStatus.EXCUSED -> Triple(WarningContainer, WarningAmber, "مستأذن")
                    AttendanceStatus.LATE -> Triple(InfoContainer, InfoBlue, "متأخر")
                    else -> Triple(SurfaceSubtle, TextSecondary, "غير مسجل")
                }

                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = badgeBg
                ) {
                    Text(
                        badgeLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceSubtle, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("الحفظ:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryTeal)
                Text(
                    entry.memorizationText,
                    fontSize = 12.sp,
                    color = if (entry.hasMemorization) TextPrimary else TextSecondary
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceSubtle, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("المراجعة:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SecondaryAmber)
                Text(
                    entry.revisionText,
                    fontSize = 12.sp,
                    color = if (entry.hasRevision) TextPrimary else TextSecondary
                )
            }
        }
    }
}

@Composable
private fun SchoolSectionMonthlyView(
    summary: MonthlySchoolSummary,
    selectedMonth: String,
    onViewStudent: (MonthlySchoolStudentReport) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KpiStatBox(
                title = "طلاب المدرسة",
                value = "${summary.totalStudents}",
                icon = Icons.Default.School,
                color = PrimaryTeal,
                modifier = Modifier.weight(1f)
            )
            KpiStatBox(
                title = "إجمالي الحضور",
                value = "${summary.totalPresent}",
                icon = Icons.Default.CheckCircle,
                color = SuccessGreen,
                modifier = Modifier.weight(1f)
            )
            KpiStatBox(
                title = "متوسط الدرجات",
                value = "${summary.averageExamScore.toInt()}%",
                icon = Icons.Default.Grade,
                color = SecondaryAmber,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SchoolStudentDetailedReportDialog(
    report: MonthlySchoolStudentReport,
    selectedMonth: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, OutlineBorder),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .wrapContentHeight()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "تقرير الطالب: ${report.studentName}",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                "المدرسة الحكومية • $selectedMonth",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = TextSecondary)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceSubtle, RoundedCornerShape(14.dp))
                            .border(1.dp, OutlineBorder, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        MiniMetric(label = "الحضور", value = "${report.presentCount}", color = SuccessGreen)
                        MiniMetric(label = "الغياب", value = "${report.absentCount}", color = ErrorRed)
                        MiniMetric(label = "النسبة", value = "${report.attendanceRate.toInt()}%", color = SuccessGreen)
                        MiniMetric(label = "المعدل", value = "${report.avgExamScore.toInt()}%", color = SecondaryAmber)
                    }

                    Button(
                        onClick = {
                            val shareText = "منصات الأستاذ أمجد المحمدي\nتقرير الطالب: ${report.studentName}\nالمدرسة الحكومية - $selectedMonth\nنسبة الحضور: ${report.attendanceRate.toInt()}%\nمعدل الاختبارات: ${report.avgExamScore.toInt()}%"
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, shareText)
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "مشاركة تقرير الطالب"))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("مشاركة التقرير", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
