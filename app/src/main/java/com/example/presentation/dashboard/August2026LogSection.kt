package com.example.presentation.dashboard

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import com.example.data.source.August2026DataManager
import com.example.data.source.AugustDailyEntry
import com.example.data.source.AugustStudentSummary
import com.example.domain.model.AttendanceStatus
import com.example.ui.theme.*

/**
 * August 2026 Log Section Composable
 * Supports single student detailed drill-down and full ring overview.
 */
@Composable
fun August2026LogSection(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val students = August2026DataManager.quranStudentsList

    var selectedStudentId by remember { mutableStateOf(August2026DataManager.ID_ANAS) }
    var selectedFilter by remember { mutableStateOf("all") } // "all", "present", "absent", "excused", "has_content"
    var showAllMemorizationsDialog by remember { mutableStateOf(false) }
    var showAllRevisionsDialog by remember { mutableStateOf(false) }
    var viewMode by remember { mutableStateOf(0) } // 0: Detailed Student View, 1: Ring Matrix View

    val currentSummary: AugustStudentSummary = remember(selectedStudentId) {
        August2026DataManager.getStudentSummary(selectedStudentId)
    }

    val filteredRecords = remember(currentSummary, selectedFilter) {
        when (selectedFilter) {
            "present" -> currentSummary.dailyRecords.filter { it.attendanceStatus == AttendanceStatus.PRESENT }
            "absent" -> currentSummary.dailyRecords.filter { it.attendanceStatus == AttendanceStatus.ABSENT }
            "excused" -> currentSummary.dailyRecords.filter { it.attendanceStatus == AttendanceStatus.EXCUSED }
            "has_content" -> currentSummary.dailyRecords.filter { it.hasMemorization || it.hasRevision }
            else -> currentSummary.dailyRecords
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder),
        shadowElevation = 0.5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ==========================================
            // 1. HEADER & CONTROLS
            // ==========================================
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
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PrimaryContainerTeal),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.MenuBook,
                            contentDescription = "سجل أغسطس 2026",
                            tint = PrimaryTeal,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "سجل أغسطس 2026",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = PrimaryContainerTeal
                            ) {
                                Text(
                                    "18 يوم",
                                    color = PrimaryTeal,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            "حلقة ربيعة بن كعب الأسلمي • الحفظ والمراجعة والحضور",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }

                // Share summary button
                IconButton(
                    onClick = { shareAugustStudentReport(context, currentSummary) },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(SurfaceSubtle)
                        .border(1.dp, OutlineBorder, CircleShape)
                ) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = "مشاركة التقرير",
                        tint = PrimaryTeal,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // View Mode Selector Capsule Tabs
            Surface(
                shape = RoundedCornerShape(50.dp),
                color = SurfaceSubtle,
                border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("تفاصيل الطالب", "جدول الحلقة الشامل").forEachIndexed { idx, label ->
                        val isSelected = viewMode == idx
                        Surface(
                            onClick = { viewMode = idx },
                            shape = RoundedCornerShape(50.dp),
                            color = if (isSelected) PrimaryTeal else Color.Transparent,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else TextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            if (viewMode == 0) {
                // ==========================================
                // 2. STUDENT SELECTOR CHIPS (7 Canonical Students)
                // ==========================================
                Text(
                    "اختر الطالب لعرض سجله الكامل:",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    students.forEach { (id, name) ->
                        val isSelected = (id == selectedStudentId)
                        val stSummary = August2026DataManager.getStudentSummary(id)
                        val chipBg = if (isSelected) PrimaryTeal else SurfaceWhite
                        val chipText = if (isSelected) Color.White else TextPrimary
                        val chipBorder = if (isSelected) PrimaryTeal else OutlineBorder

                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = chipBg,
                            border = androidx.compose.foundation.BorderStroke(1.dp, chipBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .clickable { selectedStudentId = id }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    name,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = chipText
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50.dp))
                                        .background(if (isSelected) Color.White.copy(alpha = 0.2f) else SuccessContainer)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        "${stSummary.totalDaysPresent} ح",
                                        fontSize = 11.sp,
                                        color = if (isSelected) Color.White else SuccessGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // 3. KPI STATISTICS CARDS (6 METRICS)
                // ==========================================
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AugustKpiCard(
                            title = "أيام الحضور",
                            value = "${currentSummary.totalDaysPresent}",
                            subtitle = "من أصل ${currentSummary.totalDays} يوم",
                            icon = Icons.Default.CheckCircle,
                            accentColor = SuccessGreen,
                            modifier = Modifier.weight(1f)
                        )
                        AugustKpiCard(
                            title = "أيام الغياب",
                            value = "${currentSummary.totalDaysAbsent}",
                            subtitle = if (currentSummary.totalDaysAbsent == 0) "لا يوجد غياب" else "${currentSummary.totalDaysAbsent} أيام",
                            icon = Icons.Default.Cancel,
                            accentColor = if (currentSummary.totalDaysAbsent > 0) ErrorRed else TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        AugustKpiCard(
                            title = "أيام الاستئذان",
                            value = "${currentSummary.totalDaysExcused}",
                            subtitle = if (currentSummary.totalDaysExcused == 0) "لا يوجد استئذان" else "${currentSummary.totalDaysExcused} أيام",
                            icon = Icons.Default.HourglassTop,
                            accentColor = if (currentSummary.totalDaysExcused > 0) SecondaryAmber else TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AugustKpiCard(
                            title = "نسبة الحضور",
                            value = String.format("%.0f%%", currentSummary.attendanceRate),
                            subtitle = if (currentSummary.attendanceRate >= 80) "ممتاز" else "مقبول",
                            icon = Icons.Default.TrendingUp,
                            accentColor = PrimaryTeal,
                            modifier = Modifier.weight(1f)
                        )
                        AugustKpiCard(
                            title = "جلسات الحفظ",
                            value = "${currentSummary.allMemorizations.size}",
                            subtitle = "سجل مقادير",
                            icon = Icons.Default.MenuBook,
                            accentColor = SuccessGreen,
                            modifier = Modifier.weight(1f),
                            onClick = { showAllMemorizationsDialog = true }
                        )
                        AugustKpiCard(
                            title = "جلسات المراجعة",
                            value = "${currentSummary.allRevisions.size}",
                            subtitle = "سجل مقادير",
                            icon = Icons.Default.Autorenew,
                            accentColor = SecondaryAmber,
                            modifier = Modifier.weight(1f),
                            onClick = { showAllRevisionsDialog = true }
                        )
                    }
                }

                // ==========================================
                // 4. SUMMARY EXPANDABLE HIGHLIGHTS
                // ==========================================
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showAllMemorizationsDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SuccessContainer,
                            contentColor = SuccessGreen
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.35f)),
                        elevation = ButtonDefaults.buttonElevation(0.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("مقادير الحفظ (${currentSummary.allMemorizations.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { showAllRevisionsDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SecondaryContainerAmber,
                            contentColor = SecondaryAmber
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, SecondaryAmber.copy(alpha = 0.35f)),
                        elevation = ButtonDefaults.buttonElevation(0.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Autorenew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("مقادير المراجعة (${currentSummary.allRevisions.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // ==========================================
                // 5. FILTER CHIPS & DAILY TIMELINE
                // ==========================================
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "السجل اليومي المفصل (${filteredRecords.size} يوم):",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "all" to "الكل",
                            "present" to "حاضر",
                            "absent" to "غائب",
                            "excused" to "مستأذن",
                            "has_content" to "حفظ/مراجعة"
                        ).forEach { (key, label) ->
                            val isFSelected = (selectedFilter == key)
                            Surface(
                                onClick = { selectedFilter = key },
                                shape = RoundedCornerShape(50.dp),
                                color = if (isFSelected) PrimaryTeal else SurfaceSubtle,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isFSelected) PrimaryTeal else OutlineBorder
                                )
                            ) {
                                Text(
                                    label,
                                    fontSize = 12.sp,
                                    color = if (isFSelected) Color.White else TextSecondary,
                                    fontWeight = if (isFSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Daily Records List
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (filteredRecords.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "لا توجد سجلات مطابقة لهذا الفلتر",
                                color = TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        filteredRecords.forEach { entry ->
                            AugustDailyRecordCard(entry = entry)
                        }
                    }
                }
            } else {
                AugustRingMatrixView(students = students)
            }
        }
    }

    // Dialog 1: All Memorizations List
    if (showAllMemorizationsDialog) {
        AlertDialog(
            onDismissRequest = { showAllMemorizationsDialog = false },
            confirmButton = {
                TextButton(onClick = { showAllMemorizationsDialog = false }) {
                    Text("إغلاق", color = PrimaryTeal, fontWeight = FontWeight.Bold)
                }
            },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.MenuBook, contentDescription = null, tint = SuccessGreen)
                    Text(
                        "جميع مقادير الحفظ: ${currentSummary.studentName}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = TextPrimary
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (currentSummary.allMemorizations.isEmpty()) {
                        Text("لا يوجد مقادير حفظ مسجلة لهذا الطالب في شهر أغسطس 2026.", color = TextSecondary)
                    } else {
                        currentSummary.allMemorizations.forEachIndexed { idx, (day, text) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(BackgroundLight)
                                    .border(1.dp, OutlineBorder, RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(SuccessContainer, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${idx + 1}", color = SuccessGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(day, fontSize = 12.sp, color = PrimaryTeal, fontWeight = FontWeight.SemiBold)
                                    Spacer(Modifier.height(2.dp))
                                    Text(text, fontSize = 13.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(24.dp)
        )
    }

    // Dialog 2: All Revisions List
    if (showAllRevisionsDialog) {
        AlertDialog(
            onDismissRequest = { showAllRevisionsDialog = false },
            confirmButton = {
                TextButton(onClick = { showAllRevisionsDialog = false }) {
                    Text("إغلاق", color = PrimaryTeal, fontWeight = FontWeight.Bold)
                }
            },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Autorenew, contentDescription = null, tint = SecondaryAmber)
                    Text(
                        "جميع مقادير المراجعة: ${currentSummary.studentName}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = TextPrimary
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (currentSummary.allRevisions.isEmpty()) {
                        Text("لا يوجد مقادير مراجعة مسجلة لهذا الطالب في شهر أغسطس 2026.", color = TextSecondary)
                    } else {
                        currentSummary.allRevisions.forEachIndexed { idx, (day, text) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(BackgroundLight)
                                    .border(1.dp, OutlineBorder, RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(SecondaryContainerAmber, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${idx + 1}", color = SecondaryAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(day, fontSize = 12.sp, color = PrimaryTeal, fontWeight = FontWeight.SemiBold)
                                    Spacer(Modifier.height(2.dp))
                                    Text(text, fontSize = 13.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(24.dp)
        )
    }
}

/**
 * Single KPI Metric Card for August Summary
 */
@Composable
private fun AugustKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = BackgroundLight,
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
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
                    title,
                    fontSize = 11.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                )
                Icon(
                    icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                value,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Text(
                subtitle,
                fontSize = 10.sp,
                color = TextSecondary
            )
        }
    }
}

/**
 * Single Day Card for August 2026
 */
@Composable
private fun AugustDailyRecordCard(entry: AugustDailyEntry) {
    val statusColor = when (entry.attendanceStatus) {
        AttendanceStatus.PRESENT -> SuccessGreen
        AttendanceStatus.ABSENT -> ErrorRed
        AttendanceStatus.EXCUSED -> SecondaryAmber
        else -> InfoBlue
    }
    val statusBg = when (entry.attendanceStatus) {
        AttendanceStatus.PRESENT -> SuccessContainer
        AttendanceStatus.ABSENT -> ErrorContainer
        AttendanceStatus.EXCUSED -> SecondaryContainerAmber
        else -> InfoContainer
    }
    val statusLabel = when (entry.attendanceStatus) {
        AttendanceStatus.PRESENT -> "حاضر"
        AttendanceStatus.ABSENT -> "غائب"
        AttendanceStatus.EXCUSED -> "مستأذن"
        else -> "متأخر"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder),
        modifier = Modifier.fillMaxWidth()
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(statusColor, CircleShape)
                    )
                    Text(
                        entry.dayNameArabic,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = statusBg
                ) {
                    Text(
                        statusLabel,
                        color = statusColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            HorizontalDivider(color = OutlineBorder, thickness = 1.dp)

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (entry.hasMemorization) SuccessContainer.copy(alpha = 0.55f) else SurfaceSubtle)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.MenuBook,
                        contentDescription = "الحفظ",
                        tint = if (entry.hasMemorization) SuccessGreen else TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        "الحفظ:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (entry.hasMemorization) SuccessGreen else TextSecondary
                    )
                    Text(
                        entry.memorizationText,
                        fontSize = 12.sp,
                        fontWeight = if (entry.hasMemorization) FontWeight.Bold else FontWeight.Normal,
                        color = if (entry.hasMemorization) TextPrimary else TextSecondary
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (entry.hasRevision) SecondaryContainerAmber.copy(alpha = 0.55f) else SurfaceSubtle)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Autorenew,
                        contentDescription = "المراجعة",
                        tint = if (entry.hasRevision) SecondaryAmber else TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        "المراجعة:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (entry.hasRevision) SecondaryAmber else TextSecondary
                    )
                    Text(
                        entry.revisionText,
                        fontSize = 12.sp,
                        fontWeight = if (entry.hasRevision) FontWeight.Bold else FontWeight.Normal,
                        color = if (entry.hasRevision) TextPrimary else TextSecondary
                    )
                }
            }
        }
    }
}

/**
 * Ring Matrix Overview View (All 7 Students x 18 Days)
 */
@Composable
private fun AugustRingMatrixView(
    students: List<Pair<String, String>>
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "جدول الحضور والمقادير الشامل لشهر أغسطس 2026:",
            fontSize = 13.sp,
            color = TextSecondary,
            fontWeight = FontWeight.Medium
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            students.forEach { (id, name) ->
                val summary = August2026DataManager.getStudentSummary(id)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BackgroundLight,
                    border = androidx.compose.foundation.BorderStroke(1.dp, OutlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(name, fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 14.sp)
                            Text(
                                "حضور: ${summary.totalDaysPresent} • غياب: ${summary.totalDaysAbsent} • استئذان: ${summary.totalDaysExcused}",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(SuccessContainer)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text("${summary.allMemorizations.size} حفظ", color = SuccessGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(SecondaryContainerAmber)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text("${summary.allRevisions.size} مراجعة", color = SecondaryAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(PrimaryContainerTeal)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text("${String.format("%.0f%%", summary.attendanceRate)}", color = PrimaryTeal, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Share formatted August 2026 report via Intent
 */
private fun shareAugustStudentReport(context: Context, summary: AugustStudentSummary) {
    val sb = StringBuilder()
    sb.appendLine("══════════════════════════════")
    sb.appendLine(" تقرير شهر أغسطس 2026 - حلقة ربيعة بن كعب الأسلمي")
    sb.appendLine("══════════════════════════════")
    sb.appendLine("👤 الطالب: ${summary.studentName}")
    sb.appendLine("📅 إجمالي الأيام: ${summary.totalDays} يوم")
    sb.appendLine("✅ إجمالي أيام الحضور: ${summary.totalDaysPresent} يوم")
    sb.appendLine("❌ إجمالي أيام الغياب: ${summary.totalDaysAbsent} يوم")
    sb.appendLine("⏳ إجمالي أيام الاستئذان: ${summary.totalDaysExcused} يوم")
    sb.appendLine("📊 نسبة الحضور: ${String.format("%.1f%%", summary.attendanceRate)}")
    sb.appendLine()
    sb.appendLine("📖 ─── جميع مقادير الحفظ ───")
    if (summary.allMemorizations.isEmpty()) {
        sb.appendLine("لا يوجد حفظ جديد خلال هذا الشهر")
    } else {
        summary.allMemorizations.forEach { (day, text) ->
            sb.appendLine("• $day: $text")
        }
    }
    sb.appendLine()
    sb.appendLine("🔁 ─── جميع مقادير المراجعة ───")
    if (summary.allRevisions.isEmpty()) {
        sb.appendLine("لا توجد مراجعة مسجلة خلال هذا الشهر")
    } else {
        summary.allRevisions.forEach { (day, text) ->
            sb.appendLine("• $day: $text")
        }
    }
    sb.appendLine()
    sb.appendLine("══════════════════════════════")
    sb.appendLine("تطبيق الأستاذ أمجد لمتابعة الطلاب وحلقات القرآن")

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "تقرير شهر أغسطس 2026 - ${summary.studentName}")
        putExtra(Intent.EXTRA_TEXT, sb.toString())
    }
    context.startActivity(Intent.createChooser(intent, "مشاركة تقرير شهر أغسطس 2026"))
}
