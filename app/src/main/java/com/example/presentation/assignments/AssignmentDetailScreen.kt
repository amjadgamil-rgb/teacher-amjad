package com.example.presentation.assignments

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.AssignmentStatus
import com.example.domain.model.SubmissionStatus
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.PremiumCard
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.ErrorRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignmentDetailScreen(
    assignmentId: String,
    onNavigateBack: () -> Unit,
    onEditClick: (String) -> Unit,
    onSubmissionsClick: (String) -> Unit,
    viewModel: AssignmentDetailViewModel = viewModel(factory = AppViewModelProvider)
) {
    val context = LocalContext.current
    LaunchedEffect(assignmentId) {
        viewModel.loadAssignment(assignmentId)
    }

    val assignment by viewModel.assignment.collectAsState()
    val students by viewModel.students.collectAsState()
    val submissions by viewModel.submissions.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("حذف الواجب") },
            text = { Text("هل أنت متأكد من حذف هذا الواجب؟ سيتم حذف جميع بياناته وتسليمات الطلاب المرتبطة به نهائياً ولا يمكن التراجع عن هذا الإجراء.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteAssignment(assignmentId) {
                            showDeleteDialog = false
                            onNavigateBack()
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("حذف نهائي")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تفاصيل الواجب", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(onClick = { onEditClick(assignmentId) }) {
                        Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        if (isLoading && assignment == null) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (assignment == null) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                Text("لم يتم العثور على هذا الواجب", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            val currentAssignment = assignment!!
            val totalTargeted = if (currentAssignment.studentIds.isNotEmpty()) currentAssignment.studentIds.size else students.size
            val submittedCount = submissions.count { 
                it.status == SubmissionStatus.SUBMITTED || it.status == SubmissionStatus.GRADED || it.status == SubmissionStatus.LATE 
            }
            val lateCount = submissions.count { it.status == SubmissionStatus.LATE }
            val notSubmittedCount = maxOf(0, totalTargeted - submittedCount)
            val gradedCount = submissions.count { it.status == SubmissionStatus.GRADED }
            val gradedSubmissions = submissions.filter { it.status == SubmissionStatus.GRADED && it.score != null }
            val averageScoreStr = if (gradedSubmissions.isNotEmpty()) {
                val avg = gradedSubmissions.mapNotNull { it.score }.average()
                String.format("%.1f", avg)
            } else {
                "—"
            }
            val highestScoreStr = if (gradedSubmissions.isNotEmpty()) {
                "${gradedSubmissions.mapNotNull { it.score }.maxOrNull() ?: 0}"
            } else {
                "—"
            }
            val lowestScoreStr = if (gradedSubmissions.isNotEmpty()) {
                "${gradedSubmissions.mapNotNull { it.score }.minOrNull() ?: 0}"
            } else {
                "—"
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header Card
                PremiumCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Assignment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = currentAssignment.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${currentAssignment.subject} • ${currentAssignment.classRoom.ifBlank { currentAssignment.grade }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Status Badge
                        val (statusBg, statusFg, statusText) = when {
                            currentAssignment.isDraft -> Triple(WarningAmber.copy(alpha = 0.2f), WarningAmber, "مسودة")
                            currentAssignment.isClosed -> Triple(ErrorRed.copy(alpha = 0.2f), ErrorRed, "مغلق")
                            currentAssignment.isExpiringSoon -> Triple(WarningAmber.copy(alpha = 0.2f), WarningAmber, "ينتهي قريباً (أقل من 24 ساعة)")
                            else -> Triple(SuccessGreen.copy(alpha = 0.2f), SuccessGreen, "منشور ونشط")
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(statusBg)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = statusText,
                                color = statusFg,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Core Statistics Grid
                Text(
                    text = "إحصائيات ونتائج الواجب",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatBox(modifier = Modifier.weight(1f), label = "إجمالي الطلاب", value = "$totalTargeted")
                    StatBox(modifier = Modifier.weight(1f), label = "تم التسليم", value = "$submittedCount", valueColor = SuccessGreen)
                    StatBox(modifier = Modifier.weight(1f), label = "لم يسلموا", value = "$notSubmittedCount", valueColor = if (notSubmittedCount > 0) WarningAmber else MaterialTheme.colorScheme.onSurface)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatBox(modifier = Modifier.weight(1f), label = "تم التصحيح", value = "$gradedCount", valueColor = MaterialTheme.colorScheme.primary)
                    StatBox(modifier = Modifier.weight(1f), label = "متأخر", value = "$lateCount", valueColor = if (lateCount > 0) WarningAmber else MaterialTheme.colorScheme.onSurface)
                    StatBox(modifier = Modifier.weight(1f), label = "الدرجة الكلية", value = "${currentAssignment.effectiveMaxScore}")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatBox(modifier = Modifier.weight(1f), label = "متوسط الدرجات", value = averageScoreStr, valueColor = MaterialTheme.colorScheme.primary)
                    StatBox(modifier = Modifier.weight(1f), label = "أعلى درجة", value = highestScoreStr, valueColor = SuccessGreen)
                    StatBox(modifier = Modifier.weight(1f), label = "أقل درجة", value = lowestScoreStr, valueColor = if (lowestScoreStr != "—") WarningAmber else MaterialTheme.colorScheme.onSurface)
                }

                // Main CTA: View Submissions
                Button(
                    onClick = { onSubmissionsClick(assignmentId) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Default.Grading, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("عرض وتصحيح تسليمات الطلاب ($submittedCount)", fontWeight = FontWeight.Bold)
                }

                // Instructions and Details Card
                PremiumCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "تفاصيل الواجب والتعليمات",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Divider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))

                        if (currentAssignment.description.isNotBlank()) {
                            DetailRow(
                                label = "الوصف والمحتوى المطلوب",
                                value = currentAssignment.description
                            )
                        }

                        if (currentAssignment.instructions.isNotBlank()) {
                            DetailRow(
                                label = "إرشادات وتعليمات التسليم",
                                value = currentAssignment.instructions
                            )
                        }

                        if (currentAssignment.startDate.isNotBlank()) {
                            DetailRow(
                                label = "تاريخ ووقت البدء",
                                value = "${currentAssignment.startDate} ${currentAssignment.startTime}".trim()
                            )
                        }
                        DetailRow(
                            label = "تاريخ ووقت انتهاء التسليم",
                            value = if (currentAssignment.dueDate.isNotBlank()) "${currentAssignment.dueDate} ${currentAssignment.dueTime}".trim() else "غير محدد"
                        )
                        DetailRow(
                            label = "المستهدفين",
                            value = if (currentAssignment.studentIds.isEmpty()) "جميع طلاب الفصل" else "${currentAssignment.studentIds.size} طالب محدد"
                        )
                        DetailRow(
                            label = "سياسة التسليم المتأخر",
                            value = if (currentAssignment.preventLateSubmission) "ممنوع (يُغلق فوراً بعد الموعد)" else "مسموح (يُسجل كتسليم متأخر)"
                        )

                        if (currentAssignment.attachmentUrl.isNotBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
                                    .clickable {
                                        try {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(currentAssignment.attachmentUrl))
                                            context.startActivity(intent)
                                        } catch (e: Exception) {
                                            // Ignore
                                        }
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.AttachFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentAssignment.attachmentName.ifBlank { "مرفق الواجب التوضيحي" },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = currentAssignment.attachmentUrl,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                Icon(Icons.Default.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Status Management Action Card
                PremiumCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "إدارة حالة الواجب",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        when {
                            currentAssignment.isDraft -> {
                                Text(
                                    text = "هذا الواجب حالياً في وضع المسودة ولا يظهر للطلاب. اضغط على الزر لنشره.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { viewModel.changeStatus(AssignmentStatus.PUBLISHED) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                                ) {
                                    Icon(Icons.Default.Publish, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("نشر الواجب للطلاب الآن", fontWeight = FontWeight.Bold)
                                }
                            }
                            currentAssignment.isPublished -> {
                                Text(
                                    text = "الواجب منشور ومتاح للطلاب للتسليم. يمكنك إغلاقه عند انتهاء المهلة لمنع التسليم.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = { viewModel.changeStatus(AssignmentStatus.CLOSED) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed)
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("إغلاق الواجب (منع التسليم)")
                                }
                            }
                            currentAssignment.isClosed -> {
                                Text(
                                    text = "الواجب مغلق حالياً ولا يمكن للطلاب تسليم إجابات جديدة.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { viewModel.changeStatus(AssignmentStatus.PUBLISHED) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(Icons.Default.LockOpen, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("إعادة فتح الواجب للطلاب")
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun StatBox(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
    }
}
