package com.example.presentation.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.ClassRoom
import com.example.domain.model.ReportType
import com.example.ui.components.PremiumCard
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

// =========================================================================
// 1. CLASS REPORT VIEW SECTION
// =========================================================================

@Composable
fun ClassReportViewSection(
    stats: DashboardStats,
    classes: List<ClassRoom>,
    selectedClassId: String?,
    period: String,
    onClassSelected: (String?) -> Unit,
    onStudentClick: (String) -> Unit,
    onSaveReport: (title: String, type: ReportType, targetId: String, targetName: String, summaryText: String, score: Float) -> Unit
) {
    val context = LocalContext.current
    val currentClass = classes.find { it.id == selectedClassId }
    val classStudents = if (selectedClassId != null) {
        stats.allStudentPerformances.filter { it.student.classRoom == selectedClassId || it.student.classId == selectedClassId }
    } else {
        stats.allStudentPerformances
    }

    val classAvg = if (classStudents.isNotEmpty()) classStudents.map { it.compositeScore }.average().toFloat() else stats.overallAverage
    val classAttRate = if (classStudents.isNotEmpty()) classStudents.map { it.attendanceRate }.average().toFloat() else stats.attendanceRate
    val classExamAvg = if (classStudents.isNotEmpty()) classStudents.map { it.avgExamScore }.average().toFloat() else stats.examAvgScore
    val classAssignAvg = if (classStudents.isNotEmpty()) classStudents.map { it.avgAssignmentScore }.average().toFloat() else stats.assignmentAvgScore
    val classRecitationAvg = if (classStudents.isNotEmpty()) classStudents.map { it.quranRecitationAvgScore }.average().toFloat() else stats.quranRecitationAvgScore
    val classAyahs = classStudents.sumOf { it.quranMemorizedAyahsCount }

    val topStudents = classStudents.sortedByDescending { it.compositeScore }.take(5)
    val needsSupport = classStudents.filter { it.isNeedsSupport }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Class Selector Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("تقرير أداء الفصل الدراسي", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "${currentClass?.name ?: "جميع الفصول"} • $period",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalIconButton(
                    onClick = {
                        val cName = currentClass?.name ?: "جميع الفصول"
                        ReportExportUtils.shareClassReport(
                            context = context,
                            className = cName,
                            grade = currentClass?.grade ?: "",
                            academicYear = currentClass?.academicYear ?: "1445-1446",
                            totalStudents = classStudents.size,
                            overallAvg = classAvg,
                            attRate = classAttRate,
                            examAvg = classExamAvg,
                            assignAvg = classAssignAvg,
                            recitationAvg = classRecitationAvg,
                            totalAyahs = classAyahs,
                            needsSupportNames = needsSupport.map { it.student.name }
                        )
                    }
                ) {
                    Icon(Icons.Default.Share, contentDescription = "مشاركة", tint = NeonCyan)
                }

                FilledTonalIconButton(
                    onClick = {
                        val cName = currentClass?.name ?: "جميع الفصول"
                        ReportExportUtils.exportClassPdf(
                            context = context,
                            className = cName,
                            grade = currentClass?.grade ?: "",
                            academicYear = currentClass?.academicYear ?: "1445-1446",
                            totalStudents = classStudents.size,
                            overallAvg = classAvg,
                            attRate = classAttRate,
                            examAvg = classExamAvg,
                            assignAvg = classAssignAvg,
                            recitationAvg = classRecitationAvg,
                            totalAyahs = classAyahs,
                            studentPerformances = classStudents,
                            needsSupport = needsSupport.map { it to it.followUpReasons }
                        )
                    }
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF", tint = Color(0xFFE53935))
                }

                FilledTonalIconButton(
                    onClick = {
                        val cName = currentClass?.name ?: "جميع الفصول"
                        onSaveReport(
                            "تقرير فصل $cName",
                            ReportType.CLASS,
                            selectedClassId ?: "",
                            cName,
                            "المعدل: ${classAvg.toInt()}% • الطلاب: ${classStudents.size}",
                            classAvg
                        )
                    }
                ) {
                    Icon(Icons.Default.BookmarkBorder, contentDescription = "حفظ في السجل", tint = SuccessGreen)
                }
            }
        }

        // Summary Metric Cards
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricBox(Modifier.weight(1f), "المعدل العام", "${classAvg.toInt()}%", NeonCyan)
            MetricBox(Modifier.weight(1f), "نسبة الحضور", "${classAttRate.toInt()}%", SuccessGreen)
            MetricBox(Modifier.weight(1f), "متوسط الاختبارات", "${classExamAvg.toInt()}%", NeonBlue)
            MetricBox(Modifier.weight(1f), "متوسط التسميع", "${classRecitationAvg.toInt()}%", NeonPurple)
        }

        // Top Students in Class
        if (topStudents.isNotEmpty()) {
            Text("🏆 أوائل الطلاب المتميزين في الفصل:", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            topStudents.forEachIndexed { index, perf ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onStudentClick(perf.student.id) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${index + 1}", fontWeight = FontWeight.Bold, color = NeonCyan)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(perf.student.name, fontWeight = FontWeight.Bold)
                            Text(
                                "المعدل: ${perf.compositeScore.toInt()}% • الحضور: ${perf.attendanceRate.toInt()}% • التسميع: ${perf.quranRecitationAvgScore.toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = perf.evaluationLevel.color.copy(alpha = 0.15f)
                        ) {
                            Text(
                                perf.evaluationLevel.title,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                color = perf.evaluationLevel.color,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Students Needing Support in Class
        if (needsSupport.isNotEmpty()) {
            Text("⚠️ طلاب يحتاجون إلى متابعة إضافية:", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
            needsSupport.forEach { perf ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onStudentClick(perf.student.id) },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(perf.student.name, fontWeight = FontWeight.Bold)
                            Text(
                                perf.followUpReasons.joinToString(" • ").ifBlank { "يحتاج متابعة الأداء" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Text("${perf.compositeScore.toInt()}%", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        // Enrolled Students List
        Text("👥 جميع طلاب الفصل (${classStudents.size} طالب):", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        classStudents.forEachIndexed { idx, s ->
            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onStudentClick(s.student.id) },
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${idx + 1}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(s.student.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    Text("المعدل: ${s.compositeScore.toInt()}%", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                }
            }
        }
    }
}

// =========================================================================
// 2. ATTENDANCE REPORT VIEW SECTION
// =========================================================================

@Composable
fun AttendanceReportViewSection(
    stats: DashboardStats,
    period: String,
    className: String?,
    onStudentClick: (String) -> Unit,
    onSaveReport: (title: String, type: ReportType, targetId: String, targetName: String, summaryText: String, score: Float) -> Unit
) {
    val context = LocalContext.current
    val sortedStudents = stats.allStudentPerformances.sortedByDescending { it.attendanceRate }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("تقرير الحضور والمواظبة", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${className ?: "جميع الفصول"} • $period", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalIconButton(
                    onClick = {
                        ReportExportUtils.shareAttendanceReport(
                            context = context,
                            period = period,
                            className = className,
                            totalDays = stats.totalAttendanceDays,
                            attendanceRate = stats.attendanceRate,
                            presentCount = stats.presentCount,
                            absentCount = stats.absentCount,
                            lateCount = stats.lateCount,
                            excusedCount = stats.excusedCount,
                            studentPerformances = sortedStudents
                        )
                    }
                ) {
                    Icon(Icons.Default.Share, contentDescription = "مشاركة", tint = NeonCyan)
                }

                FilledTonalIconButton(
                    onClick = {
                        ReportExportUtils.exportAttendancePdf(
                            context = context,
                            period = period,
                            className = className,
                            totalDays = stats.totalAttendanceDays,
                            attendanceRate = stats.attendanceRate,
                            presentCount = stats.presentCount,
                            absentCount = stats.absentCount,
                            lateCount = stats.lateCount,
                            excusedCount = stats.excusedCount,
                            studentPerformances = sortedStudents
                        )
                    }
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF", tint = Color(0xFFE53935))
                }

                FilledTonalIconButton(
                    onClick = {
                        onSaveReport(
                            "تقرير الحضور والمواظبة",
                            ReportType.ATTENDANCE,
                            "",
                            className ?: "جميع الفصول",
                            "نسبة الحضور: ${stats.attendanceRate.toInt()}% • حاضر: ${stats.presentCount} • غائب: ${stats.absentCount}",
                            stats.attendanceRate
                        )
                    }
                ) {
                    Icon(Icons.Default.BookmarkBorder, contentDescription = "حفظ", tint = SuccessGreen)
                }
            }
        }

        // Summary Metric Cards
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricBox(Modifier.weight(1f), "نسبة الحضور", "${stats.attendanceRate.toInt()}%", SuccessGreen)
            MetricBox(Modifier.weight(1f), "حاضر", "${stats.presentCount}", NeonCyan)
            MetricBox(Modifier.weight(1f), "غائب", "${stats.absentCount}", Color(0xFFE53935))
            MetricBox(Modifier.weight(1f), "متأخر", "${stats.lateCount}", WarningAmber)
        }

        // Attendance Table
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("📋 جدول مواظبة ونسب حضور الطلاب:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))

                // Table Header
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("#", modifier = Modifier.width(24.dp), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        Text("اسم الطالب", modifier = Modifier.weight(1.5f), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        Text("حاضر", modifier = Modifier.weight(0.7f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        Text("غائب", modifier = Modifier.weight(0.7f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        Text("تأخر", modifier = Modifier.weight(0.7f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        Text("النسبة", modifier = Modifier.weight(1f), textAlign = TextAlign.End, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                sortedStudents.forEachIndexed { index, s ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onStudentClick(s.student.id) }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${index + 1}", modifier = Modifier.width(24.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(s.student.name, modifier = Modifier.weight(1.5f), fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${s.presentCount}", modifier = Modifier.weight(0.7f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
                        Text("${s.absentCount}", modifier = Modifier.weight(0.7f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = if (s.absentCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                        Text("${s.lateCount}", modifier = Modifier.weight(0.7f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = if (s.lateCount > 0) WarningAmber else MaterialTheme.colorScheme.onSurface)
                        Text(
                            "${s.attendanceRate.toInt()}%",
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.End,
                            fontWeight = FontWeight.Bold,
                            color = if (s.attendanceRate >= 90f) SuccessGreen else if (s.attendanceRate >= 75f) NeonCyan else MaterialTheme.colorScheme.error
                        )
                    }
                    if (index < sortedStudents.size - 1) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }
}

// =========================================================================
// 3. ASSIGNMENTS REPORT VIEW SECTION
// =========================================================================

@Composable
fun AssignmentsReportViewSection(
    stats: DashboardStats,
    period: String,
    className: String?,
    onSaveReport: (title: String, type: ReportType, targetId: String, targetName: String, summaryText: String, score: Float) -> Unit
) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("تقرير الواجبات المدرسية", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${className ?: "جميع الفصول"} • $period", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalIconButton(
                    onClick = {
                        ReportExportUtils.shareAssignmentsReport(
                            context = context,
                            period = period,
                            className = className,
                            totalAssignments = stats.assignmentCount,
                            totalSubmissions = stats.assignmentTotalSubmissions,
                            submittedCount = stats.assignmentSubmittedCount,
                            notSubmittedCount = stats.assignmentNotSubmittedCount,
                            lateCount = stats.assignmentLateCount,
                            avgScore = stats.assignmentAvgScore,
                            completionRate = stats.assignmentCompletionRate
                        )
                    }
                ) {
                    Icon(Icons.Default.Share, contentDescription = "مشاركة", tint = NeonCyan)
                }

                FilledTonalIconButton(
                    onClick = {
                        ReportExportUtils.exportAssignmentsPdf(
                            context = context,
                            period = period,
                            className = className,
                            totalAssignments = stats.assignmentCount,
                            totalSubmissions = stats.assignmentTotalSubmissions,
                            submittedCount = stats.assignmentSubmittedCount,
                            notSubmittedCount = stats.assignmentNotSubmittedCount,
                            lateCount = stats.assignmentLateCount,
                            avgScore = stats.assignmentAvgScore,
                            completionRate = stats.assignmentCompletionRate
                        )
                    }
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF", tint = Color(0xFFE53935))
                }

                FilledTonalIconButton(
                    onClick = {
                        onSaveReport(
                            "تقرير الواجبات المدرسية",
                            ReportType.ASSIGNMENTS,
                            "",
                            className ?: "جميع الفصول",
                            "إنجاز: ${stats.assignmentCompletionRate.toInt()}% • مسلّم: ${stats.assignmentSubmittedCount} • متوسط: ${stats.assignmentAvgScore.toInt()}%",
                            stats.assignmentCompletionRate
                        )
                    }
                ) {
                    Icon(Icons.Default.BookmarkBorder, contentDescription = "حفظ", tint = SuccessGreen)
                }
            }
        }

        // Summary Metric Cards
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricBox(Modifier.weight(1f), "إجمالي الواجبات", "${stats.assignmentCount}", NeonBlue)
            MetricBox(Modifier.weight(1f), "نسبة الإنجاز", "${stats.assignmentCompletionRate.toInt()}%", SuccessGreen)
            MetricBox(Modifier.weight(1f), "متوسط الدرجات", "${stats.assignmentAvgScore.toInt()}%", NeonCyan)
            MetricBox(Modifier.weight(1f), "غير مسلّمة", "${stats.assignmentNotSubmittedCount}", Color(0xFFE53935))
        }

        // Guidance & Insights Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("📝 مؤشرات وإحصائيات تسليم الواجبات:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                Text("• إجمالي الواجبات المطروحة للطلاب في هذه الفترة: ${stats.assignmentCount} واجب", style = MaterialTheme.typography.bodyMedium)
                Text("• إجمالي عمليات التسليم المسجلة: ${stats.assignmentSubmittedCount} تسليم", style = MaterialTheme.typography.bodyMedium)
                Text("• التسليمات المتأخرة بعد الموعد: ${stats.assignmentLateCount} تسليم", style = MaterialTheme.typography.bodyMedium, color = if (stats.assignmentLateCount > 0) WarningAmber else MaterialTheme.colorScheme.onSurface)
                Text("• عدد حالات عدم التسليم: ${stats.assignmentNotSubmittedCount} واجب مفقود", style = MaterialTheme.typography.bodyMedium, color = if (stats.assignmentNotSubmittedCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

// =========================================================================
// 4. EXAMS REPORT VIEW SECTION
// =========================================================================

@Composable
fun ExamsReportViewSection(
    stats: DashboardStats,
    period: String,
    className: String?,
    onSaveReport: (title: String, type: ReportType, targetId: String, targetName: String, summaryText: String, score: Float) -> Unit
) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("تقرير نتائج الاختبارات", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${className ?: "جميع الفصول"} • $period", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalIconButton(
                    onClick = {
                        ReportExportUtils.shareExamsReport(
                            context = context,
                            period = period,
                            className = className,
                            totalExams = stats.examCount,
                            attendedCount = stats.examAttendedCount,
                            avgScore = stats.examAvgScore,
                            maxScore = stats.examMaxScore,
                            minScore = stats.examMinScore,
                            passRate = stats.examPassRate
                        )
                    }
                ) {
                    Icon(Icons.Default.Share, contentDescription = "مشاركة", tint = NeonCyan)
                }

                FilledTonalIconButton(
                    onClick = {
                        ReportExportUtils.exportExamsPdf(
                            context = context,
                            period = period,
                            className = className,
                            totalExams = stats.examCount,
                            attendedCount = stats.examAttendedCount,
                            avgScore = stats.examAvgScore,
                            maxScore = stats.examMaxScore,
                            minScore = stats.examMinScore,
                            passRate = stats.examPassRate
                        )
                    }
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF", tint = Color(0xFFE53935))
                }

                FilledTonalIconButton(
                    onClick = {
                        onSaveReport(
                            "تقرير الاختبارات والتقييمات",
                            ReportType.EXAMS,
                            "",
                            className ?: "جميع الفصول",
                            "متوسط الدرجات: ${stats.examAvgScore.toInt()}% • نسبة النجاح: ${stats.examPassRate.toInt()}% • الاختبارات: ${stats.examCount}",
                            stats.examAvgScore
                        )
                    }
                ) {
                    Icon(Icons.Default.BookmarkBorder, contentDescription = "حفظ", tint = SuccessGreen)
                }
            }
        }

        // Metric Cards
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricBox(Modifier.weight(1f), "عدد الاختبارات", "${stats.examCount}", NeonCyan)
            MetricBox(Modifier.weight(1f), "متوسط الدرجات", "${stats.examAvgScore.toInt()}%", NeonBlue)
            MetricBox(Modifier.weight(1f), "نسبة النجاح", "${stats.examPassRate.toInt()}%", SuccessGreen)
            MetricBox(Modifier.weight(1f), "أعلى درجة", "${stats.examMaxScore.toInt()}%", NeonPurple)
        }

        // Exam Analytics Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("🎯 تحليل نتائج وأداء الاختبارات:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                Text("• إجمالي التقييمات والاختبارات المطروحة: ${stats.examCount} اختبار", style = MaterialTheme.typography.bodyMedium)
                Text("• عدد الطلاب المشاركين في الاختبارات: ${stats.examAttendedCount} طالب", style = MaterialTheme.typography.bodyMedium)
                Text("• نسبة النجاح والاجتياز العامة: ${stats.examPassRate.toInt()}%", style = MaterialTheme.typography.bodyMedium, color = SuccessGreen)
                Text("• أقل درجة مرصودة في هذه الفترة: ${stats.examMinScore.toInt()}%", style = MaterialTheme.typography.bodyMedium)
                Text("• أعلى درجة متفوقة مرصودة: ${stats.examMaxScore.toInt()}%", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

// =========================================================================
// 5. QURAN & RECITATION REPORT VIEW SECTION
// =========================================================================

@Composable
fun QuranReportViewSection(
    stats: DashboardStats,
    period: String,
    className: String?,
    onStudentClick: (String) -> Unit,
    onSaveReport: (title: String, type: ReportType, targetId: String, targetName: String, summaryText: String, score: Float) -> Unit
) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("تقرير القرآن الكريم والتسميع", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${className ?: "جميع الفصول"} • $period", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalIconButton(
                    onClick = {
                        ReportExportUtils.shareQuranReport(
                            context = context,
                            period = period,
                            className = className,
                            totalAyahs = stats.totalMemorizedAyahs,
                            recitationsCount = stats.quranRecitationsCount,
                            avgScore = stats.quranRecitationAvgScore,
                            completedPlans = stats.quranCompletedPlansCount,
                            activePlans = stats.quranActivePlansCount
                        )
                    }
                ) {
                    Icon(Icons.Default.Share, contentDescription = "مشاركة", tint = NeonCyan)
                }

                FilledTonalIconButton(
                    onClick = {
                        ReportExportUtils.exportQuranPdf(
                            context = context,
                            period = period,
                            className = className,
                            totalAyahs = stats.totalMemorizedAyahs,
                            recitationsCount = stats.quranRecitationsCount,
                            avgScore = stats.quranRecitationAvgScore,
                            completedPlans = stats.quranCompletedPlansCount,
                            activePlans = stats.quranActivePlansCount
                        )
                    }
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF", tint = Color(0xFFE53935))
                }

                FilledTonalIconButton(
                    onClick = {
                        onSaveReport(
                            "تقرير القرآن والتسميع",
                            ReportType.QURAN,
                            "",
                            className ?: "جميع الفصول",
                            "الآيات المحفوظة: ${stats.totalMemorizedAyahs} • متوسط التسميع: ${stats.quranRecitationAvgScore.toInt()}%",
                            stats.quranRecitationAvgScore
                        )
                    }
                ) {
                    Icon(Icons.Default.BookmarkBorder, contentDescription = "حفظ", tint = SuccessGreen)
                }
            }
        }

        // Summary Metric Cards
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricBox(Modifier.weight(1f), "الآيات المحفوظة", "${stats.totalMemorizedAyahs}", SuccessGreen)
            MetricBox(Modifier.weight(1f), "جلسات التسميع", "${stats.quranRecitationsCount}", NeonPurple)
            MetricBox(Modifier.weight(1f), "متوسط التسميع", "${stats.quranRecitationAvgScore.toInt()}%", NeonCyan)
            MetricBox(Modifier.weight(1f), "خطط مكتملة", "${stats.quranCompletedPlansCount}", NeonBlue)
        }

        // Quran Insights Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("📖 تقدم وإتقان حفظ القرآن الكريم:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                Text("• إجمالي الآيات المحفوظة حديثاً في هذه الفترة: ${stats.totalMemorizedAyahs} آية", style = MaterialTheme.typography.bodyMedium)
                Text("• إجمالي جلسات التسميع الشفهية المسجلة: ${stats.quranRecitationsCount} جلسة", style = MaterialTheme.typography.bodyMedium)
                Text("• نسبة إنجاز خطط الحفظ الفردية: ${stats.quranProgressRate.toInt()}%", style = MaterialTheme.typography.bodyMedium, color = NeonCyan)
                Text("• عدد خطط الحفظ النشطة قيد المتابعة: ${stats.quranActivePlansCount} خطة", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

// =========================================================================
// 6. COMPREHENSIVE ACADEMIC REPORT VIEW SECTION
// =========================================================================

@Composable
fun ComprehensiveAcademicReportViewSection(
    stats: DashboardStats,
    period: String,
    className: String?,
    onStudentClick: (String) -> Unit,
    onSaveReport: (title: String, type: ReportType, targetId: String, targetName: String, summaryText: String, score: Float) -> Unit
) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("التقرير الأكاديمي الشامل", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${className ?: "جميع الفصول"} • $period", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalIconButton(
                    onClick = {
                        ReportExportUtils.shareGeneralReport(
                            context = context,
                            stats = stats,
                            period = period,
                            className = className
                        )
                    }
                ) {
                    Icon(Icons.Default.Share, contentDescription = "مشاركة", tint = NeonCyan)
                }

                FilledTonalIconButton(
                    onClick = {
                        ReportExportUtils.exportAcademicPdf(
                            context = context,
                            stats = stats,
                            period = period,
                            className = className
                        )
                    }
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF", tint = Color(0xFFE53935))
                }

                FilledTonalIconButton(
                    onClick = {
                        onSaveReport(
                            "التقرير الأكاديمي الشامل",
                            ReportType.ACADEMIC,
                            "",
                            className ?: "جميع الفصول",
                            "المعدل العام الموزون: ${stats.overallAverage.toInt()}% • الطلاب: ${stats.totalStudents}",
                            stats.overallAverage
                        )
                    }
                ) {
                    Icon(Icons.Default.BookmarkBorder, contentDescription = "حفظ", tint = SuccessGreen)
                }
            }
        }

        // Weighted Pillars Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("⚖️ الأوزان الأكاديمية والتقييم المعتمد:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(12.dp))

                WeightedPillarRow("درجات الاختبارات (40%)", "${stats.examAvgScore.toInt()}%", stats.examAvgScore / 100f, NeonCyan)
                Spacer(modifier = Modifier.height(8.dp))
                WeightedPillarRow("درجات الواجبات (25%)", "${stats.assignmentAvgScore.toInt()}%", stats.assignmentAvgScore / 100f, SuccessGreen)
                Spacer(modifier = Modifier.height(8.dp))
                WeightedPillarRow("درجات التسميع والقرآن (25%)", "${stats.quranRecitationAvgScore.toInt()}%", stats.quranRecitationAvgScore / 100f, NeonPurple)
                Spacer(modifier = Modifier.height(8.dp))
                WeightedPillarRow("نسبة الحضور والمواظبة (10%)", "${stats.attendanceRate.toInt()}%", stats.attendanceRate / 100f, WarningAmber)

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("المعدل الأكاديمي العام الموزون:", fontWeight = FontWeight.Bold)
                    Text("${stats.overallAverage.toInt()}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = NeonCyan)
                }
            }
        }

        // Top Students
        if (stats.topStudents.isNotEmpty()) {
            Text("🏆 أوائل الطلاب المتميزين:", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            stats.topStudents.forEachIndexed { index, perf ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onStudentClick(perf.student.id) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${index + 1}", fontWeight = FontWeight.Bold, color = NeonCyan)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(perf.student.name, fontWeight = FontWeight.Bold)
                            Text(
                                "المعدل: ${perf.compositeScore.toInt()}% • الحضور: ${perf.attendanceRate.toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = perf.evaluationLevel.color.copy(alpha = 0.15f)
                        ) {
                            Text(
                                perf.evaluationLevel.title,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                color = perf.evaluationLevel.color,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

// Helper Metric Box
@Composable
private fun MetricBox(modifier: Modifier, title: String, value: String, color: Color) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.1f)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

// Helper Weighted Pillar Row
@Composable
private fun WeightedPillarRow(title: String, value: String, progress: Float, color: Color) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, style = MaterialTheme.typography.bodySmall)
            Text(value, fontWeight = FontWeight.Bold, color = color, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.15f)
        )
    }
}
