package com.example.presentation.student.exams

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.QuestionType
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.PremiumCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TakeExamScreen(
    examId: String,
    viewModel: TakeExamViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit,
    onNavigateToResult: (String) -> Unit
) {
    LaunchedEffect(examId) {
        viewModel.loadExam(examId)
    }

    val exam by viewModel.exam.collectAsState()
    val questions by viewModel.questions.collectAsState()
    val currentQuestionIndex by viewModel.currentQuestionIndex.collectAsState()
    val answers by viewModel.answers.collectAsState()
    val remainingTime by viewModel.remainingTimeSeconds.collectAsState()
    val isSubmitting by viewModel.isSubmitting.collectAsState()
    val isAutoSaving by viewModel.isAutoSaving.collectAsState()
    val tabSwitches by viewModel.tabSwitchCount.collectAsState()

    var showExitDialog by remember { mutableStateOf(false) }
    var showSubmitDialog by remember { mutableStateOf(false) }
    var showSwitchWarningDialog by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP && !isSubmitting && exam != null && questions.isNotEmpty() && !showExitDialog && !showSubmitDialog) {
                viewModel.recordAppSwitch()
                showSwitchWarningDialog = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler {
        showExitDialog = true
    }

    if (showSwitchWarningDialog) {
        AlertDialog(
            onDismissRequest = { showSwitchWarningDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تنبيه أمان الاختبار")
                }
            },
            text = {
                Text(
                    "تم رصد مغادرة شاشة الاختبار أو التبديل بين التطبيقات ($tabSwitches مرات). يُسجّل هذا النشاط في تقرير تسليم الاختبار لدى المعلم.",
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            confirmButton = {
                Button(onClick = { showSwitchWarningDialog = false }) {
                    Text("فهمت، العودة للاختبار")
                }
            }
        )
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("مغادرة الاختبار") },
            text = { Text("إجاباتك الحالية محفوظة تلقائياً. هل تريد العودة لاحقاً أم تسليم الاختبار؟") },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    onNavigateBack()
                }) { Text("مغادرة مؤقتة") }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) { Text("البقاء في الاختبار") }
            }
        )
    }
    
    if (showSubmitDialog) {
        val answeredCount = answers.count { it.value.isNotBlank() }
        val totalCount = questions.size
        val unanswered = totalCount - answeredCount
        
        AlertDialog(
            onDismissRequest = { showSubmitDialog = false },
            title = { Text("تأكيد تسليم الاختبار") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("أنت على وشك تسليم الاختبار نهائياً.")
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("• الأسئلة المكتملة: $answeredCount من $totalCount", color = com.example.ui.theme.SuccessGreen)
                            if (unanswered > 0) {
                                Text("• أسئلة لم تتم الإجابة عليها: $unanswered", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                            }
                            if (tabSwitches > 0) {
                                Text("• مرات التبديل/الخروج: $tabSwitches", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    showSubmitDialog = false
                    viewModel.submitExam(onComplete = { onNavigateToResult(examId) })
                }) { Text("تسليم الآن") }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitDialog = false }) { Text("مراجعة الإجابات") }
            }
        )
    }

    // Auto submit if timer is zero
    LaunchedEffect(remainingTime) {
        if (remainingTime == 0 && exam != null && questions.isNotEmpty()) {
            viewModel.submitExam(onComplete = { onNavigateToResult(examId) })
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(exam?.title ?: "الاختبار", style = MaterialTheme.typography.titleMedium)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (isAutoSaving) {
                                Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
                                Text("جار الحفظ...", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            } else {
                                Icon(Icons.Default.CloudDone, contentDescription = null, modifier = Modifier.size(12.dp), tint = com.example.ui.theme.SuccessGreen)
                                Text("محفوظ", style = MaterialTheme.typography.labelSmall, color = com.example.ui.theme.SuccessGreen)
                            }
                        }
                    }
                },
                actions = {
                    val minutes = remainingTime / 60
                    val seconds = remainingTime % 60
                    val timeString = String.format("%02d:%02d", minutes, seconds)
                    val isUrgent = remainingTime < 300
                    Box(
                        modifier = Modifier
                            .padding(end = 16.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isUrgent) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                Icons.Default.Timer,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (isUrgent) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = timeString,
                                color = if (isUrgent) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        if (questions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(24.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(48.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "جاري تحميل أسئلة الاختبار...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Progress Indicator & Jump to Question
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "السؤال ${currentQuestionIndex + 1} من ${questions.size}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val answeredCount = answers.count { it.value.isNotBlank() }
                        Text(
                            text = "تمت إجابة $answeredCount من ${questions.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = (currentQuestionIndex + 1).toFloat() / questions.size.toFloat(),
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(questions) { index, q ->
                            val isAnswered = answers.containsKey(q.id) && answers[q.id]!!.isNotBlank()
                            val isCurrent = currentQuestionIndex == index
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isCurrent -> MaterialTheme.colorScheme.primary
                                            isAnswered -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    )
                                    .border(
                                        width = 1.5.dp,
                                        color = if (isCurrent) Color.Transparent else if (isAnswered) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { viewModel.jumpToQuestion(index) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        isCurrent -> MaterialTheme.colorScheme.onPrimary
                                        isAnswered -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }

                // Question Content
                val currentQuestion = questions[currentQuestionIndex]
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    PremiumCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val typeLabel = when (currentQuestion.type) {
                                    QuestionType.MULTIPLE_CHOICE -> "اختيار من متعدد"
                                    QuestionType.TRUE_FALSE -> "صح أو خطأ"
                                    QuestionType.SHORT_ANSWER -> "إجابة قصيرة"
                                    QuestionType.ESSAY -> "سؤال مقالي"
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = typeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Text(
                                    text = "${currentQuestion.points} درجات",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = currentQuestion.text,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(bottom = 20.dp)
                            )
                            
                            val currentAnswer = answers[currentQuestion.id] ?: ""

                            when (currentQuestion.type) {
                                QuestionType.MULTIPLE_CHOICE -> {
                                    currentQuestion.options.forEach { option ->
                                        val isSelected = currentAnswer == option
                                        OptionCard(
                                            text = option,
                                            isSelected = isSelected,
                                            onClick = { viewModel.setAnswer(currentQuestion.id, option) }
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                    }
                                }
                                QuestionType.TRUE_FALSE -> {
                                    OptionCard(
                                        text = "صح",
                                        isSelected = currentAnswer == "صح",
                                        onClick = { viewModel.setAnswer(currentQuestion.id, "صح") }
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OptionCard(
                                        text = "خطأ",
                                        isSelected = currentAnswer == "خطأ",
                                        onClick = { viewModel.setAnswer(currentQuestion.id, "خطأ") }
                                    )
                                }
                                QuestionType.SHORT_ANSWER -> {
                                    OutlinedTextField(
                                        value = currentAnswer,
                                        onValueChange = { viewModel.setAnswer(currentQuestion.id, it) },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp),
                                        placeholder = { Text("اكتب إجابتك المختصرة هنا...") },
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }
                                QuestionType.ESSAY -> {
                                    Column {
                                        if (currentQuestion.instructions.isNotBlank()) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        Icons.Default.Info,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp),
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = currentQuestion.instructions,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }

                                        OutlinedTextField(
                                            value = currentAnswer,
                                            onValueChange = { viewModel.setAnswer(currentQuestion.id, it) },
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp),
                                            placeholder = { Text("اكتب إجابتك الشاملة بالتفصيل هنا...") },
                                            shape = RoundedCornerShape(12.dp),
                                            minLines = 5
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "عدد الأحرف: ${currentAnswer.length}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Footer Navigation
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (currentQuestionIndex > 0) {
                        OutlinedButton(
                            onClick = { viewModel.previousQuestion() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("السابق")
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    
                    Spacer(modifier = Modifier.width(16.dp))
                    
                    if (currentQuestionIndex < questions.size - 1) {
                        Button(
                            onClick = { viewModel.nextQuestion() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("التالي")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    } else {
                        Button(
                            onClick = { showSubmitDialog = true },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onSecondary)
                            } else {
                                Text("إنهاء الاختبار")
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
fun OptionCard(text: String, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .border(
                width = 1.5.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = isSelected, onClick = null)
            Spacer(modifier = Modifier.width(10.dp))
            Text(text = text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
