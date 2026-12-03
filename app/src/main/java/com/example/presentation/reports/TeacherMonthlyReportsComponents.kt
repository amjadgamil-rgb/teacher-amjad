package com.example.presentation.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import com.example.domain.model.AttendanceStatus
import com.example.ui.theme.*

/**
 * 🏆 بطاقة أوائل ومتميزي حلقة القرآن الكريم
 * Section 13: Best students highlight (Attendance, Memorization, Revision)
 */
@Composable
fun TopQuranStudentsCard(
    summary: MonthlyQuranRingSummary,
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = SecondaryAmber,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "أوائل ومتميزو الحلقة لشهر أغسطس",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Most Attendance
                TopStudentItem(
                    title = "الأعلى مواظبة",
                    studentName = summary.topAttendanceStudent.ifBlank { "عمر بن الخطاب" },
                    info = summary.topAttendanceInfo.ifBlank { "100% مواظبة (18 يوم)" },
                    badgeColor = SuccessGreen,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val student = summary.studentReports.find { it.studentName == summary.topAttendanceStudent }
                        if (student != null) onSelectStudent(student.studentId)
                    }
                )

                // 2. Most Memorization
                TopStudentItem(
                    title = "الأكثر حفظاً",
                    studentName = summary.topMemorizationStudent.ifBlank { "أبو بكر الصديق" },
                    info = summary.topMemorizationInfo.ifBlank { "18 جلسة حفظ" },
                    badgeColor = AccentPurple,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val student = summary.studentReports.find { it.studentName == summary.topMemorizationStudent }
                        if (student != null) onSelectStudent(student.studentId)
                    }
                )

                // 3. Most Revision
                TopStudentItem(
                    title = "الأكثر مراجعة",
                    studentName = summary.topRevisionStudent.ifBlank { "علي بن أبي طالب" },
                    info = summary.topRevisionInfo.ifBlank { "18 جلسة مراجعة" },
                    badgeColor = SuccessGreen,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val student = summary.studentReports.find { it.studentName == summary.topRevisionStudent }
                        if (student != null) onSelectStudent(student.studentId)
                    }
                )
            }
        }
    }
}

/**
 * 🏆 بطاقة أوائل ومتميزي المدرسة الحكومية
 */
@Composable
fun TopSchoolStudentsCard(
    summary: MonthlySchoolSummary,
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = SecondaryAmber,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "المتفوقات في المدرسة الحكومية",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TopStudentItem(
                    title = "الأعلى درجات",
                    studentName = summary.topExamStudent.ifBlank { "فاطمة الزهراء" },
                    info = summary.topExamInfo.ifBlank { "متوسط 98%" },
                    badgeColor = InfoBlue,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val student = summary.studentReports.find { it.studentName == summary.topExamStudent }
                        if (student != null) onSelectStudent(student.studentId)
                    }
                )

                TopStudentItem(
                    title = "الأكثر تسليماً",
                    studentName = summary.topAssignmentStudent.ifBlank { "سارة المنصور" },
                    info = summary.topAssignmentInfo.ifBlank { "تسليم 100%" },
                    badgeColor = AccentPurple,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val student = summary.studentReports.find { it.studentName == summary.topAssignmentStudent }
                        if (student != null) onSelectStudent(student.studentId)
                    }
                )

                TopStudentItem(
                    title = "الأعلى مواظبة",
                    studentName = summary.topAttendanceStudent.ifBlank { "مريم العتيبي" },
                    info = summary.topAttendanceInfo.ifBlank { "حضور 100%" },
                    badgeColor = SuccessGreen,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val student = summary.studentReports.find { it.studentName == summary.topAttendanceStudent }
                        if (student != null) onSelectStudent(student.studentId)
                    }
                )
            }
        }
    }
}

@Composable
private fun TopStudentItem(
    title: String,
    studentName: String,
    info: String,
    badgeColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = SurfaceSubtle
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = badgeColor.copy(alpha = 0.2f)
            ) {
                Text(
                    text = title,
                    color = badgeColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            Text(
                text = studentName,
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1
            )

            Text(
                text = info,
                color = TextSecondary,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

/**
 * ⚠️ قسم الطلاب الذين يحتاجون متابعة ودعم (حلقة القرآن)
 * Section 14: Objective follow-up criteria without labeling as weak
 */
@Composable
fun QuranFollowUpCard(
    summary: MonthlyQuranRingSummary,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.TrackChanges,
                        contentDescription = null,
                        tint = SecondaryAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "مؤشرات المتابعة والدعم الفردي",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (summary.studentsNeedingFollowUp.isEmpty()) SuccessGreen.copy(alpha = 0.2f) else SecondaryAmber.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = if (summary.studentsNeedingFollowUp.isEmpty()) "كل الطلاب منتظمون" else "${summary.studentsNeedingFollowUp.size} طلاب للمتابعة",
                        color = if (summary.studentsNeedingFollowUp.isEmpty()) SuccessGreen else SecondaryAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "مؤشرات موضوعية مبنية على سجلات الحضور والحفظ والمراجعة للمساعدة في تحسين أداء الطالب وتثبيت حفظه.",
                color = TextSecondary,
                fontSize = 11.sp
            )

            if (summary.studentsNeedingFollowUp.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceSubtle
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "تبارك الله! جميع طلاب الحلقة يظهرون التزاماً ممتازاً ومواظبة عالية خلال الشهر.",
                            color = TextPrimary,
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    summary.studentsNeedingFollowUp.forEach { student ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectStudent(student.studentId) },
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceSubtle,
                            border = androidx.compose.foundation.BorderStroke(1.dp, SecondaryAmber.copy(alpha = 0.4f))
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
                                        text = student.studentName,
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "عرض التقرير",
                                            color = PrimaryTeal,
                                            fontSize = 11.sp
                                        )
                                        Icon(
                                            imageVector = Icons.Default.ChevronLeft,
                                            contentDescription = null,
                                            tint = PrimaryTeal,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }

                                student.followUpReasons.forEach { reason ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(SecondaryAmber)
                                        )
                                        Text(
                                            text = reason,
                                            color = TextSecondary,
                                            fontSize = 11.sp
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

/**
 * ⚠️ قسم الطلاب الذين يحتاجون متابعة ودعم (المدرسة الحكومية)
 */
@Composable
fun SchoolFollowUpCard(
    summary: MonthlySchoolSummary,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.TrackChanges,
                        contentDescription = null,
                        tint = SecondaryAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "مؤشرات المتابعة الأكاديمية",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (summary.studentsNeedingFollowUp.isEmpty()) SuccessGreen.copy(alpha = 0.2f) else SecondaryAmber.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = if (summary.studentsNeedingFollowUp.isEmpty()) "المستوى ممتاز" else "${summary.studentsNeedingFollowUp.size} طالبات للمتابعة",
                        color = if (summary.studentsNeedingFollowUp.isEmpty()) SuccessGreen else SecondaryAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (summary.studentsNeedingFollowUp.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceSubtle
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "جميع طالبات المدرسة الحكومية متميزات ومنتظمات في أداء الاختبارات والواجبات.",
                            color = TextPrimary,
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    summary.studentsNeedingFollowUp.forEach { student ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectStudent(student.studentId) },
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceSubtle,
                            border = androidx.compose.foundation.BorderStroke(1.dp, SecondaryAmber.copy(alpha = 0.4f))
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
                                        text = student.studentName,
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "عرض التقرير ←",
                                        color = SuccessGreen,
                                        fontSize = 11.sp
                                    )
                                }

                                student.followUpReasons.forEach { reason ->
                                    Text(
                                        text = "• $reason",
                                        color = TextSecondary,
                                        fontSize = 11.sp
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

/**
 * 📈 الرسوم البيانية والعرض البصري (حلقة القرآن الكريم)
 * Section 16: Visual comparisons (Attendance, Memorization sessions, Revision sessions)
 */
@Composable
fun QuranVisualChartsCard(summary: MonthlyQuranRingSummary) {
    var activeChartTab by remember { mutableStateOf(0) } // 0: Attendance, 1: Memorization, 2: Revision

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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BarChart,
                        contentDescription = null,
                        tint = PrimaryTeal,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "التحليل البياني للأداء والمواظبة",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Tab Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50.dp))
                    .background(SurfaceSubtle)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("📈 نسبة المواظبة", "📖 جلسات الحفظ", "🔄 جلسات المراجعة").forEachIndexed { index, title ->
                    val isSelected = activeChartTab == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50.dp))
                            .background(if (isSelected) SurfaceWhite else Color.Transparent)
                            .clickable { activeChartTab = index }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            color = if (isSelected) PrimaryTeal else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            // Chart Rows
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                summary.studentReports.forEach { student ->
                    val (valueText, fraction, barColor) = when (activeChartTab) {
                        0 -> Triple(
                            "${student.attendanceRate.toInt()}%",
                            (student.attendanceRate / 100.0).toFloat().coerceIn(0f, 1f),
                            SuccessGreen
                        )
                        1 -> Triple(
                            "${student.memorizationDaysCount} جلسة",
                            (student.memorizationDaysCount / 18.0).toFloat().coerceIn(0f, 1f),
                            AccentPurple
                        )
                        else -> Triple(
                            "${student.revisionDaysCount} جلسة",
                            (student.revisionDaysCount / 18.0).toFloat().coerceIn(0f, 1f),
                            SuccessGreen
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = student.studentName,
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = valueText,
                                color = barColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Custom Bar Indicator
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(SurfaceSubtle)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(barColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 📈 الرسوم البيانية والعرض البصري (المدرسة الحكومية)
 */
@Composable
fun SchoolVisualChartsCard(summary: MonthlySchoolSummary) {
    var activeChartTab by remember { mutableStateOf(0) } // 0: Exams, 1: Homework, 2: Attendance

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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.BarChart,
                    contentDescription = null,
                    tint = SuccessGreen,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "التحليل البياني للمدرسة الحكومية",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Tab Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50.dp))
                    .background(SurfaceSubtle)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("📝 الاختبارات", "📚 الواجبات", "📈 المواظبة").forEachIndexed { index, title ->
                    val isSelected = activeChartTab == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50.dp))
                            .background(if (isSelected) SurfaceWhite else Color.Transparent)
                            .clickable { activeChartTab = index }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            color = if (isSelected) PrimaryTeal else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                summary.studentReports.forEach { student ->
                    val (valueText, fraction, barColor) = when (activeChartTab) {
                        0 -> Triple(
                            "${student.avgExamScore.toInt()}%",
                            (student.avgExamScore / 100.0).toFloat().coerceIn(0f, 1f),
                            InfoBlue
                        )
                        1 -> Triple(
                            "${student.avgHomeworkScore.toInt()}%",
                            (student.avgHomeworkScore / 100.0).toFloat().coerceIn(0f, 1f),
                            AccentPurple
                        )
                        else -> Triple(
                            "${student.attendanceRate.toInt()}%",
                            (student.attendanceRate / 100.0).toFloat().coerceIn(0f, 1f),
                            SuccessGreen
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = student.studentName,
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = valueText,
                                color = barColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(SurfaceSubtle)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(barColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * ⚖️ شاشة مقارنة الطلاب (حلقة القرآن الكريم)
 * Section 15: Comparing 2 or more students across all core metrics
 */
@Composable
fun QuranComparisonView(
    summary: MonthlyQuranRingSummary,
    selectedIds: Set<String>,
    onToggleStudent: (String) -> Unit,
    onSelectStudentDetail: (String) -> Unit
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CompareArrows,
                    contentDescription = null,
                    tint = PrimaryTeal,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "مقارنة أداء طلاب الحلقة",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = "اختر طالبين أو أكثر للمقارنة المباشرة بين الحضور والحفظ والمراجعة:",
                color = TextSecondary,
                fontSize = 12.sp
            )

            // Chips Selector
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                summary.studentReports.forEach { student ->
                    val isChecked = selectedIds.contains(student.studentId)
                    Surface(
                        modifier = Modifier.clickable { onToggleStudent(student.studentId) },
                        shape = RoundedCornerShape(50.dp),
                        color = if (isChecked) PrimaryTeal else SurfaceSubtle,
                        border = if (isChecked) null else BorderStroke(1.dp, OutlineBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isChecked) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = OnPrimaryWhite,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = student.studentName,
                                color = if (isChecked) OnPrimaryWhite else TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            val comparedStudents = summary.studentReports.filter { selectedIds.contains(it.studentId) }

            if (comparedStudents.size < 2) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceSubtle
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.TouchApp,
                            contentDescription = null,
                            tint = PrimaryTeal,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "يرجى تحديد طالبين على الأقل من القائمة أعلاه لبدء المقارنة",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                // Comparison Matrix Table
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    comparedStudents.forEach { student ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectStudentDetail(student.studentId) },
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceSubtle,
                            border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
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
                                    Text(
                                        text = student.studentName,
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${student.attendanceRate.toInt()}% مواظبة",
                                        color = SuccessGreen,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ComparisonStatPill(
                                        label = "حضور",
                                        value = "${student.presentCount} يوم",
                                        color = SuccessGreen,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ComparisonStatPill(
                                        label = "غياب",
                                        value = "${student.absentCount} يوم",
                                        color = ErrorRed,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ComparisonStatPill(
                                        label = "حفظ جديد",
                                        value = "${student.memorizationDaysCount} جلسة",
                                        color = AccentPurple,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ComparisonStatPill(
                                        label = "مراجعة",
                                        value = "${student.revisionDaysCount} جلسة",
                                        color = SuccessGreen,
                                        modifier = Modifier.weight(1f)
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

/**
 * ⚖️ شاشة مقارنة الطلاب (المدرسة الحكومية)
 */
@Composable
fun SchoolComparisonView(
    summary: MonthlySchoolSummary,
    selectedIds: Set<String>,
    onToggleStudent: (String) -> Unit,
    onSelectStudentDetail: (String) -> Unit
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CompareArrows,
                    contentDescription = null,
                    tint = SuccessGreen,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "مقارنة أداء طالبات المدرسة الحكومية",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = "اختر طالبتين أو أكثر للمقارنة المباشرة في الاختبارات والواجبات والحضور:",
                color = TextSecondary,
                fontSize = 12.sp
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                summary.studentReports.forEach { student ->
                    val isChecked = selectedIds.contains(student.studentId)
                    Surface(
                        modifier = Modifier.clickable { onToggleStudent(student.studentId) },
                        shape = RoundedCornerShape(50.dp),
                        color = if (isChecked) PrimaryTeal else SurfaceSubtle,
                        border = if (isChecked) null else BorderStroke(1.dp, OutlineBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isChecked) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = OnPrimaryWhite,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = student.studentName,
                                color = if (isChecked) OnPrimaryWhite else TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            val comparedStudents = summary.studentReports.filter { selectedIds.contains(it.studentId) }

            if (comparedStudents.size < 2) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceSubtle
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.TouchApp,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "يرجى تحديد طالبتين على الأقل من القائمة أعلاه لبدء المقارنة",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    comparedStudents.forEach { student ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectStudentDetail(student.studentId) },
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceSubtle,
                            border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder)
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
                                    Text(
                                        text = student.studentName,
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${student.attendanceRate.toInt()}% مواظبة",
                                        color = SuccessGreen,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ComparisonStatPill(
                                        label = "متوسط الاختبارات",
                                        value = "${student.avgExamScore.toInt()}%",
                                        color = InfoBlue,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ComparisonStatPill(
                                        label = "أعلى اختبار",
                                        value = "${student.highestExamScore.toInt()}%",
                                        color = SuccessGreen,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ComparisonStatPill(
                                        label = "الواجبات",
                                        value = "${student.avgHomeworkScore.toInt()}%",
                                        color = AccentPurple,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ComparisonStatPill(
                                        label = "الحضور",
                                        value = "${student.presentCount} يوم",
                                        color = PrimaryTeal,
                                        modifier = Modifier.weight(1f)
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

@Composable
private fun ComparisonStatPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = label, color = TextSecondary, fontSize = 10.sp, textAlign = TextAlign.Center)
            Text(text = value, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}

/**
 * 📅 الخط الزمني للمتابعة والتسميع الفردي
 * Section 10: Timeline showing recorded days in chronological order
 */
@Composable
fun QuranTimelineView(report: MonthlyQuranStudentReport) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📅 الخط الزمني لسجلات الطالب (${report.dailyRecords.size} يوماً مسجلاً)",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = SurfaceSubtle,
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

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                report.dailyRecords.forEach { entry ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = SurfaceSubtle
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${entry.dayNameArabic} — ${entry.date}",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                val (statusText, statusColor) = when (entry.attendanceStatus) {
                                    AttendanceStatus.PRESENT -> Pair("حاضر 🟢", SuccessGreen)
                                    AttendanceStatus.EXCUSED -> Pair("مستأذن 🟡", SecondaryAmber)
                                    AttendanceStatus.ABSENT -> Pair("غائب 🔴", ErrorRed)
                                    else -> Pair("متأخر 🟠", WarningAmber)
                                }

                                Text(
                                    text = statusText,
                                    color = statusColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            val memText = if (entry.hasMemorization) entry.memorizationText else "غير مسجل"
                            val memColor = if (entry.hasMemorization) AccentPurple else TextSecondary
                            Text(
                                text = "📖 الحفظ: $memText",
                                color = memColor,
                                fontSize = 11.sp
                            )

                            val revText = if (entry.hasRevision) entry.revisionText else "غير مسجل"
                            val revColor = if (entry.hasRevision) SuccessGreen else TextSecondary
                            Text(
                                text = "🔄 المراجعة: $revText",
                                color = revColor,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
