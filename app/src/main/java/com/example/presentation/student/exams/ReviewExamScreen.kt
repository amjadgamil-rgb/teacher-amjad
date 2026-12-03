package com.example.presentation.student.exams

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.Question
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.PremiumCard
import com.example.ui.theme.SuccessGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewExamScreen(
    examId: String,
    viewModel: ReviewExamViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit
) {
    LaunchedEffect(examId) {
        viewModel.loadReviewData(examId)
    }

    val exam by viewModel.exam.collectAsState()
    val submission by viewModel.submission.collectAsState()
    val questions by viewModel.questions.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("مراجعة الإجابات") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع") }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        if (exam == null || submission == null || questions.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            val sub = submission!!
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (sub.teacherFeedback.isNotBlank()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "ملاحظات الأستاذ:",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = sub.teacherFeedback,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                itemsIndexed(questions, key = { _, q -> q.id }) { index, question ->
                    val studentAnswer = sub.answers[question.id] ?: ""
                    val awardedPoints = sub.questionScores[question.id]
                    ReviewQuestionCard(
                        index = index + 1,
                        question = question,
                        studentAnswer = studentAnswer,
                        awardedPoints = awardedPoints
                    )
                }
            }
        }
    }
}

@Composable
fun ReviewQuestionCard(
    index: Int,
    question: Question,
    studentAnswer: String,
    awardedPoints: Int?
) {
    val isPendingReview = (question.type == com.example.domain.model.QuestionType.ESSAY || 
                           (question.type == com.example.domain.model.QuestionType.SHORT_ANSWER && awardedPoints == null && !studentAnswer.trim().equals(question.correctAnswer.trim(), ignoreCase = true))) && 
                          awardedPoints == null && studentAnswer.isNotBlank()

    val isCorrect = if (awardedPoints != null) {
        awardedPoints > 0
    } else if (isPendingReview) {
        false
    } else {
        studentAnswer.isNotBlank() && studentAnswer.trim().equals(question.correctAnswer.trim(), ignoreCase = true)
    }
    val pointsDisplay = awardedPoints ?: (if (isCorrect) question.points else 0)
    
    PremiumCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "سؤال $index",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (studentAnswer.isBlank()) {
                    Box(modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.1f)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                        Text("لم يُجب عليه", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                    }
                } else if (isPendingReview) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "بانتظار تصحيح المعلم ⏳",
                            color = MaterialTheme.colorScheme.tertiary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else if (pointsDisplay == question.points) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "صحيح", tint = SuccessGreen)
                } else if (pointsDisplay > 0) {
                    Text("$pointsDisplay/${question.points}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Default.Cancel, contentDescription = "خاطئ", tint = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = question.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(text = "إجابتك:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = if (studentAnswer.isNotBlank()) studentAnswer else "—",
                style = MaterialTheme.typography.bodyMedium,
                color = when {
                    studentAnswer.isBlank() -> MaterialTheme.colorScheme.onSurfaceVariant
                    isPendingReview -> MaterialTheme.colorScheme.onSurface
                    pointsDisplay > 0 -> SuccessGreen
                    else -> MaterialTheme.colorScheme.error
                }
            )
            
            if (question.correctAnswer.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (question.type == com.example.domain.model.QuestionType.ESSAY) "معايير التقييم / الإجابة النموذجية:" else "الإجابة الصحيحة:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = question.correctAnswer,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (question.type == com.example.domain.model.QuestionType.ESSAY) MaterialTheme.colorScheme.primary else SuccessGreen
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("الدرجة المستحقة:", color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (isPendingReview) {
                    Text(
                        text = "بانتظار تصحيح الأستاذ (من ${question.points})",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                } else {
                    Text(
                        text = "$pointsDisplay / ${question.points}",
                        fontWeight = FontWeight.Bold,
                        color = if (pointsDisplay == question.points) SuccessGreen else if (pointsDisplay == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
