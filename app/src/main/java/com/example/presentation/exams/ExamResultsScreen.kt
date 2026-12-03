package com.example.presentation.exams

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.Exam
import com.example.domain.model.ExamSubmission
import com.example.domain.model.ExamSubmissionStatus
import com.example.domain.model.Question
import com.example.domain.model.QuestionType
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.PremiumCard
import com.example.ui.theme.SuccessGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamResultsScreen(
    examId: String,
    onNavigateBack: () -> Unit,
    onNavigateToResultReport: (String) -> Unit = {},
    viewModel: ExamResultsViewModel = viewModel(factory = AppViewModelProvider)
) {
    LaunchedEffect(examId) {
        viewModel.loadResults(examId)
    }

    val exam by viewModel.exam.collectAsState()
    val submissions by viewModel.submissions.collectAsState()
    val questions by viewModel.questions.collectAsState()
    val isSavingGrade by viewModel.isSavingGrade.collectAsState()

    var selectedSubmissionForGrading by remember { mutableStateOf<ExamSubmission?>(null) }

    val completedSubs = submissions.filter { it.status == ExamSubmissionStatus.COMPLETED }
    val completedCount = completedSubs.size
    val totalCount = exam?.studentsCount ?: 30
    val maxScore = exam?.maxScore ?: 100
    
    val averageScore = if (completedCount > 0) completedSubs.map { it.score }.average() else 0.0
    val highestScore = if (completedCount > 0) completedSubs.maxOf { it.score } else 0
    val lowestScore = if (completedCount > 0) completedSubs.minOf { it.score } else 0
    val passCount = if (maxScore > 0) completedSubs.count { it.score >= (maxScore * 0.5) } else 0
    val passRate = if (completedCount > 0) (passCount.toDouble() / completedCount.toDouble()) * 100.0 else 0.0
    val needsReviewCount = completedSubs.count { it.needsGrading || it.gradingStatus == "NEEDS_GRADING" }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("نتائج: ${exam?.title ?: "الاختبار"}") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع") }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Stats Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBox(modifier = Modifier.weight(1f), label = "المتوسط", value = String.format(Locale.US, "%.1f", averageScore))
                    StatBox(modifier = Modifier.weight(1f), label = "أعلى درجة", value = "$highestScore")
                    StatBox(modifier = Modifier.weight(1f), label = "أدنى درجة", value = "$lowestScore")
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBox(modifier = Modifier.weight(1f), label = "نسبة النجاح", value = String.format(Locale.US, "%.0f%%", passRate))
                    StatBox(modifier = Modifier.weight(1f), label = "المسلّمون", value = "$completedCount / $totalCount")
                    if (needsReviewCount > 0) {
                        StatBox(modifier = Modifier.weight(1f), label = "بحاجة لمراجعة", value = "$needsReviewCount", isWarning = true)
                    }
                }
            }

            if (submissions.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("لا توجد تسليمات حتى الآن", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Dedicated Section: Essay questions needing grading
                    if (needsReviewCount > 0) {
                        item(key = "needs_grading_section") {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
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
                                                Icons.Default.EditNote,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary
                                            )
                                            Text(
                                                text = "الأسئلة المقالية تحتاج إلى تصحيح",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                        Surface(
                                            color = MaterialTheme.colorScheme.tertiary,
                                            shape = CircleShape
                                        ) {
                                            Text(
                                                text = "$needsReviewCount",
                                                color = MaterialTheme.colorScheme.onTertiary,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "يوجد $needsReviewCount تسليم يحتوي على أسئلة مقالية بانتظار تصحيح المعلم لاعتماد النتيجة النهائية.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }

                    items(submissions, key = { it.id }) { sub ->
                        ResultCard(
                            submission = sub,
                            maxScore = maxScore,
                            onClick = {
                                selectedSubmissionForGrading = sub
                            },
                            onReportClick = {
                                onNavigateToResultReport(sub.id)
                            }
                        )
                    }
                }
            }
        }
    }

    // Modal Sheet or Dialog for inspecting & manually grading student submission
    selectedSubmissionForGrading?.let { sub ->
        StudentGradingDialog(
            submission = sub,
            questions = questions,
            maxScore = maxScore,
            isSaving = isSavingGrade,
            onDismiss = { selectedSubmissionForGrading = null },
            onOpenReport = {
                val subId = sub.id
                selectedSubmissionForGrading = null
                onNavigateToResultReport(subId)
            },
            onSaveGrade = { newScores, feedback ->
                viewModel.gradeSubmission(sub, newScores, feedback) {
                    selectedSubmissionForGrading = null
                }
            }
        )
    }
}

@Composable
fun ResultCard(
    submission: ExamSubmission,
    maxScore: Int,
    onClick: () -> Unit,
    onReportClick: () -> Unit = {}
) {
    val dateFormat = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()) }
    val submissionTimeStr = if (submission.submittedAt > 0) dateFormat.format(Date(submission.submittedAt)) else ""

    PremiumCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = submission.studentName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val isPendingGrading = submission.needsGrading || submission.gradingStatus == "NEEDS_GRADING" || submission.gradingStatus == "يحتاج تصحيح"
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (submission.status == ExamSubmissionStatus.COMPLETED) "تم التسليم" else "قيد الاختبار",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (submission.status == ExamSubmissionStatus.COMPLETED) SuccessGreen else MaterialTheme.colorScheme.tertiary
                        )
                        if (isPendingGrading) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "يحتاج تصحيح ⏳",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else if (submission.status == ExamSubmissionStatus.COMPLETED) {
                            Surface(
                                color = SuccessGreen.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "مصحح بالكامل ✓",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SuccessGreen,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (submissionTimeStr.isNotBlank()) {
                        Text(
                            text = "وقت التسليم: $submissionTimeStr",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (submission.status == ExamSubmissionStatus.COMPLETED) {
                    val isPendingGrading = submission.needsGrading || submission.gradingStatus == "NEEDS_GRADING" || submission.gradingStatus == "يحتاج تصحيح"
                    Column(horizontalAlignment = Alignment.End) {
                        if (isPendingGrading) {
                            Text(
                                text = "قيد المراجعة",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = "${submission.score} / $maxScore (مؤقتة)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = "${submission.score} / $maxScore",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val percentage = if (maxScore > 0) (submission.score.toDouble() / maxScore.toDouble()) * 100.0 else 0.0
                            Text(
                                text = String.format(Locale.US, "%.0f%%", percentage),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (submission.status == ExamSubmissionStatus.COMPLETED) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "صحيحة: ${submission.correctCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SuccessGreen
                        )
                        Text(
                            text = "خاطئة: ${submission.wrongCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "غير مجاب: ${submission.unansweredCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (submission.tabSwitches > 0) {
                            Text(
                                text = "⚠️ مغادرة: ${submission.tabSwitches}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = onReportClick,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Assessment,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "تقرير النتيجة",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StudentGradingDialog(
    submission: ExamSubmission,
    questions: List<Question>,
    maxScore: Int,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onOpenReport: () -> Unit = {},
    onSaveGrade: (Map<String, Int>, String) -> Unit
) {
    val scoresState = remember {
        mutableStateMapOf<String, Int>().apply {
            questions.forEach { q ->
                // Initial score from submission or auto calculation
                val existing = submission.questionScores[q.id]
                if (existing != null) {
                    put(q.id, existing)
                } else {
                    val ans = submission.answers[q.id]
                    val isCorrect = ans != null && ans.trim().equals(q.correctAnswer.trim(), ignoreCase = true)
                    put(q.id, if (isCorrect) q.points else 0)
                }
            }
        }
    }
    var feedbackText by remember { mutableStateOf(submission.teacherFeedback) }

    val currentTotalScore = scoresState.values.sum()
    val calculatedPercentage = if (maxScore > 0) (currentTotalScore.toDouble() / maxScore.toDouble()) * 100.0 else 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = "مراجعة إجابات: ${submission.studentName}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "المجموع: $currentTotalScore / $maxScore (${String.format(Locale.US, "%.1f", calculatedPercentage)}%)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (submission.tabSwitches > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Text(
                                text = "تنبيه: قام الطالب بالخروج أو التبديل بين التطبيقات ${submission.tabSwitches} مرة أثناء جلسة الاختبار.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                questions.forEachIndexed { index, question ->
                    val studentAnswer = submission.answers[question.id] ?: "(لم تتم الإجابة)"
                    val currentPoints = scoresState[question.id] ?: 0

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "السؤال ${index + 1} (${when (question.type) {
                                        QuestionType.MULTIPLE_CHOICE -> "اختيار متعدد"
                                        QuestionType.TRUE_FALSE -> "صح / خطأ"
                                        QuestionType.SHORT_ANSWER -> "إجابة قصيرة"
                                        QuestionType.ESSAY -> "سؤال مقالي"
                                    }})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "الدرجة القصوى: ${question.points}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Text(
                                text = question.text,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            // Student Answer Display
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(8.dp)
                            ) {
                                Column {
                                    Text(
                                        text = "إجابة الطالب:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = studentAnswer,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (studentAnswer == "(لم تتم الإجابة)") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            // Model / Correct Answer Display
                            if (question.type == QuestionType.ESSAY) {
                                if (question.correctAnswer.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f))
                                            .padding(8.dp)
                                    ) {
                                        Column {
                                            Text(
                                                text = "معايير التقييم / الإجابة الاسترشادية:",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                            Text(
                                                text = question.correctAnswer,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(SuccessGreen.copy(alpha = 0.1f))
                                        .padding(8.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = "الإجابة النموذجية / الصحيحة:",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SuccessGreen
                                        )
                                        Text(
                                            text = question.correctAnswer,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = SuccessGreen
                                        )
                                    }
                                }
                            }

                            // Points grading control
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "الدرجة:",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = {
                                            if (currentPoints > 0) {
                                                scoresState[question.id] = currentPoints - 1
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text("-")
                                    }

                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    ) {
                                        Text(
                                            text = "$currentPoints / ${question.points}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (currentPoints == question.points) SuccessGreen else if (currentPoints == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }

                                    FilledTonalButton(
                                        onClick = {
                                            if (currentPoints < question.points) {
                                                scoresState[question.id] = currentPoints + 1
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text("+")
                                    }

                                    // Full Mark shortcut button
                                    OutlinedButton(
                                        onClick = { scoresState[question.id] = question.points },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text("كاملة", style = MaterialTheme.typography.labelSmall)
                                    }

                                    // Zero Mark shortcut button
                                    OutlinedButton(
                                        onClick = { scoresState[question.id] = 0 },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text("صفر", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                // Overall Teacher Feedback / Notes
                OutlinedTextField(
                    value = feedbackText,
                    onValueChange = { feedbackText = it },
                    label = { Text("ملاحظات المعلم (اختياري)") },
                    placeholder = { Text("اكتب ملاحظاتك أو تعليقك للطالب هنا...") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    minLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveGrade(scoresState.toMap(), feedbackText)
                },
                enabled = !isSaving
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("حفظ التصحيح")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = onOpenReport) {
                    Icon(Icons.Default.Assessment, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تقرير النتيجة")
                }
                TextButton(onClick = onDismiss) {
                    Text("إغلاق")
                }
            }
        }
    )
}

@Composable
fun StatBox(modifier: Modifier = Modifier, label: String, value: String, isWarning: Boolean = false) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isWarning) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isWarning) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isWarning) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
