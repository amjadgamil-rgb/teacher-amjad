package com.example.presentation.exams

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.Question
import com.example.domain.model.QuestionType
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.PremiumCard
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditExamScreen(
    examId: String? = null,
    onNavigateBack: () -> Unit,
    viewModel: AddEditExamViewModel = viewModel(factory = AppViewModelProvider)
) {
    LaunchedEffect(examId) {
        viewModel.loadExam(examId)
    }

    var currentStep by remember { mutableStateOf(1) }
    val isEditing by viewModel.isEditing.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "تعديل الاختبار" else "إنشاء اختبار") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Wizard Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                WizardStepHeader(1, "المعلومات", currentStep >= 1, isCurrent = currentStep == 1)
                WizardStepHeader(2, "الأسئلة", currentStep >= 2, isCurrent = currentStep == 2)
                WizardStepHeader(3, "المراجعة", currentStep >= 3, isCurrent = currentStep == 3)
                WizardStepHeader(4, "النشر", currentStep >= 4, isCurrent = currentStep == 4)
            }

            Box(modifier = Modifier.weight(1f)) {
                when (currentStep) {
                    1 -> Step1Info(viewModel)
                    2 -> Step2Questions(viewModel)
                    3 -> Step3Review(viewModel, onNavigateToStep = { stepIdx -> currentStep = stepIdx + 1 })
                    4 -> Step4Publish(viewModel, onNavigateBack)
                }
            }

            // Wizard Footer
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentStep > 1) {
                        OutlinedButton(
                            onClick = { currentStep-- },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("السابق")
                        }
                    } else {
                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    if (currentStep < 4) {
                        Button(
                            onClick = { currentStep++ },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Text(if (currentStep == 3) "متابعة للنشر" else "التالي")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WizardStepHeader(step: Int, label: String, isActive: Boolean, isCurrent: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isCurrent -> MaterialTheme.colorScheme.primary
                        isActive -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = step.toString(),
                color = if (isCurrent) MaterialTheme.colorScheme.onPrimary else if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Step1Info(viewModel: AddEditExamViewModel) {
    val title by viewModel.title.collectAsState()
    val description by viewModel.description.collectAsState()
    val subject by viewModel.subject.collectAsState()
    val maxScore by viewModel.maxScore.collectAsState()
    val durationMinutes by viewModel.durationMinutes.collectAsState()
    val classes by viewModel.classes.collectAsState()
    val selectedClassId by viewModel.selectedClassId.collectAsState()
    
    var expandedClassDropdown by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PremiumCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "معلومات الاختبار الأساسية",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                OutlinedTextField(
                    value = title,
                    onValueChange = { viewModel.title.value = it },
                    label = { Text("اسم الاختبار *") },
                    placeholder = { Text("مثال: اختبار التجويد النصفي") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { viewModel.subject.value = it },
                        label = { Text("المادة *") },
                        placeholder = { Text("القرآن الكريم / التجويد") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = maxScore,
                        onValueChange = { viewModel.maxScore.value = it },
                        label = { Text("الدرجة النهائية *") },
                        placeholder = { Text("مثال: 20") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                ExposedDropdownMenuBox(
                    expanded = expandedClassDropdown,
                    onExpandedChange = { expandedClassDropdown = !expandedClassDropdown },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val selectedClassName = classes.find { it.id == selectedClassId }?.name ?: ""
                    val selectedClassGrade = classes.find { it.id == selectedClassId }?.grade ?: ""
                    val displayValue = if (selectedClassId.isNotBlank()) "$selectedClassName - $selectedClassGrade" else ""
                    OutlinedTextField(
                        value = displayValue,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("الفصل الدراسي المستهدف *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedClassDropdown) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors()
                    )
                    ExposedDropdownMenu(
                        expanded = expandedClassDropdown,
                        onDismissRequest = { expandedClassDropdown = false }
                    ) {
                        if (classes.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("لا توجد فصول مضافة") },
                                onClick = { expandedClassDropdown = false }
                            )
                        } else {
                            classes.forEach { classRoom ->
                                DropdownMenuItem(
                                    text = { Text("${classRoom.name} - ${classRoom.grade}") },
                                    onClick = {
                                        viewModel.selectedClassId.value = classRoom.id
                                        expandedClassDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = durationMinutes,
                    onValueChange = { viewModel.durationMinutes.value = it },
                    label = { Text("مدة الاختبار (بالدقائق) *") },
                    placeholder = { Text("مثال: 30") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { viewModel.description.value = it },
                    label = { Text("وصف الاختبار والتعليمات للطلاب") },
                    placeholder = { Text("أدخل إرشادات وتعليمات الاختبار هنا...") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    minLines = 3
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Step2Questions(viewModel: AddEditExamViewModel) {
    val questions by viewModel.questions.collectAsState()
    val maxScoreStr by viewModel.maxScore.collectAsState()
    val maxScore = maxScoreStr.toIntOrNull() ?: 0
    val totalPoints = questions.sumOf { it.points }

    var showTypePickerDialog by remember { mutableStateOf(false) }
    var showQuestionEditorDialog by remember { mutableStateOf(false) }
    var selectedQuestionType by remember { mutableStateOf(QuestionType.MULTIPLE_CHOICE) }
    var editingQuestion by remember { mutableStateOf<Question?>(null) }
    var showBankImportModal by remember { mutableStateOf(false) }
    var statusFeedback by remember { mutableStateOf<String?>(null) }

    // Dialog for picking question type
    if (showTypePickerDialog) {
        QuestionTypePickerDialog(
            onDismiss = { showTypePickerDialog = false },
            onTypeSelected = { chosenType ->
                selectedQuestionType = chosenType
                editingQuestion = null
                showTypePickerDialog = false
                showQuestionEditorDialog = true
            }
        )
    }

    // Dialog for editing question of specific type
    if (showQuestionEditorDialog) {
        QuestionEditorDialog(
            question = editingQuestion,
            questionType = selectedQuestionType,
            onDismiss = { showQuestionEditorDialog = false },
            onSave = { q ->
                viewModel.addOrUpdateQuestion(q)
                showQuestionEditorDialog = false
            }
        )
    }

    if (showBankImportModal) {
        ModalBottomSheet(
            onDismissRequest = { showBankImportModal = false }
        ) {
            com.example.presentation.exams.questionbank.QuestionBankScreen(
                onNavigateBack = { showBankImportModal = false },
                onSelectQuestionForImport = { bankItem ->
                    viewModel.importQuestionFromBank(bankItem)
                    statusFeedback = "تم إدراج السؤال من بنك الأسئلة"
                    showBankImportModal = false
                }
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Feedback message
        if (statusFeedback != null) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(statusFeedback!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    IconButton(onClick = { statusFeedback = null }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Action Buttons Row
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    showTypePickerDialog = true
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("إضافة سؤال")
            }

            OutlinedButton(
                onClick = { showBankImportModal = true },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("بنك الأسئلة")
            }

            if (questions.isNotEmpty()) {
                IconButton(
                    onClick = {
                        viewModel.exportQuestionsToBank { count ->
                            statusFeedback = "تم حفظ $count أسئلة في بنك الأسئلة بنجاح"
                        }
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = "تصدير للبنك", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // Score Sync & Stats Banner
        if (questions.isNotEmpty()) {
            val isScoreMismatch = maxScore > 0 && maxScore != totalPoints
            Surface(
                color = if (isScoreMismatch) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "عدد الأسئلة: ${questions.size} • مجموع درجات الأسئلة: $totalPoints",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isScoreMismatch) {
                            Text(
                                text = "الدرجة النهائية المحددة ($maxScore) لا تطابق مجموع درجات الأسئلة ($totalPoints)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    if (isScoreMismatch) {
                        TextButton(
                            onClick = { viewModel.syncMaxScoreWithQuestions() },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("مزامنة الدرجة", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (questions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Quiz,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "لم تتم إضافة أسئلة بعد",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "اضغط على 'إضافة سؤال' لاختيار نوع السؤال والبدء في إنشائه",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                itemsIndexed(questions, key = { _, q -> q.id }) { index, question ->
                    QuestionCard(
                        question = question,
                        index = index + 1,
                        isFirst = index == 0,
                        isLast = index == questions.size - 1,
                        onEdit = {
                            editingQuestion = question
                            selectedQuestionType = question.type
                            showQuestionEditorDialog = true
                        },
                        onDelete = { viewModel.deleteQuestion(question.id) },
                        onCopy = {
                            val newQ = question.copy(id = UUID.randomUUID().toString())
                            viewModel.addOrUpdateQuestion(newQ)
                        },
                        onMoveUp = { viewModel.moveQuestionUp(index) },
                        onMoveDown = { viewModel.moveQuestionDown(index) }
                    )
                }
            }
        }
    }
}

@Composable
fun QuestionCard(
    question: Question,
    index: Int,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCopy: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    PremiumCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "سؤال $index",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    val typeLabel = when (question.type) {
                        QuestionType.MULTIPLE_CHOICE -> "اختيار متعدد"
                        QuestionType.TRUE_FALSE -> "صح أو خطأ"
                        QuestionType.SHORT_ANSWER -> "إجابة قصيرة"
                        QuestionType.ESSAY -> "سؤال مقالي"
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = typeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = "(${question.points} درجات)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row {
                    IconButton(onClick = onMoveUp, enabled = !isFirst, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Default.KeyboardArrowUp,
                            contentDescription = "أعلى",
                            tint = if (!isFirst) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                        )
                    }
                    IconButton(onClick = onMoveDown, enabled = !isLast, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = "أسفل",
                            tint = if (!isLast) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(text = question.text, style = MaterialTheme.typography.bodyLarge)

            if (question.type == QuestionType.MULTIPLE_CHOICE && question.options.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    question.options.forEach { opt ->
                        val isCorrect = opt.trim().equals(question.correctAnswer.trim(), ignoreCase = true)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (isCorrect) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (isCorrect) com.example.ui.theme.SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = opt,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isCorrect) com.example.ui.theme.SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (isCorrect) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            } else if (question.type == QuestionType.TRUE_FALSE) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "الإجابة الصحيحة: ${question.correctAnswer}",
                    style = MaterialTheme.typography.bodySmall,
                    color = com.example.ui.theme.SuccessGreen,
                    fontWeight = FontWeight.Bold
                )
            } else if (question.type == QuestionType.SHORT_ANSWER) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "الإجابة النموذجية: ${question.correctAnswer}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (question.type == QuestionType.ESSAY && question.correctAnswer.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "معايير التقييم: ${question.correctAnswer}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(6.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تعديل")
                }
                TextButton(onClick = onCopy) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("نسخ")
                }
                TextButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("حذف")
                }
            }
        }
    }
}

@Composable
fun Step3Review(
    viewModel: AddEditExamViewModel,
    onNavigateToStep: (Int) -> Unit
) {
    val title by viewModel.title.collectAsState()
    val subject by viewModel.subject.collectAsState()
    val description by viewModel.description.collectAsState()
    val maxScoreStr by viewModel.maxScore.collectAsState()
    val maxScore = maxScoreStr.toIntOrNull() ?: 0
    val durationMinutes by viewModel.durationMinutes.collectAsState()
    val classes by viewModel.classes.collectAsState()
    val selectedClassId by viewModel.selectedClassId.collectAsState()
    val questions by viewModel.questions.collectAsState()
    val totalPoints = questions.sumOf { it.points }
    val isScoreMismatch = maxScore > 0 && maxScore != totalPoints
    val targetClass = classes.find { it.id == selectedClassId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Summary Card
        PremiumCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ملخص الاختبار",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = { onNavigateToStep(0) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "تعديل البيانات الأساسية",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("اسم الاختبار:", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    Text(title.ifBlank { "بدون عنوان" }, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("المادة:", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    Text(subject.ifBlank { "غير محدد" }, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("الفصل المستهدف:", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        if (targetClass != null) "${targetClass.name} - ${targetClass.grade}" else "غير محدد",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("مدة الاختبار:", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    Text("$durationMinutes دقيقة", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("الدرجة الكلية المحددة:", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    Text("$maxScore درجة", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("مجموع درجات الأسئلة:", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "$totalPoints درجة (${questions.size} أسئلة)",
                        fontWeight = FontWeight.Bold,
                        color = if (isScoreMismatch) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }

                if (description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("تعليمات الاختبار:", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        // Warning banner if score doesn't match
        if (isScoreMismatch) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "تنبيه: عدم تطابق الدرجات",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = "الدرجة الكلية المحددة للاختبار ($maxScore) لا تطابق مجموع درجات الأسئلة المضافة ($totalPoints). يمكنك مزامنة الدرجة تلقائياً.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { viewModel.syncMaxScoreWithQuestions() },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("مزامنة")
                    }
                }
            }
        }

        // Questions Section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "قائمة الأسئلة (${questions.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            TextButton(onClick = { onNavigateToStep(1) }) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("إدارة الأسئلة")
            }
        }

        if (questions.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "لم تقم بإضافة أي أسئلة للاختبار بعد",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { onNavigateToStep(1) },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("الانتقال إلى خطوة الأسئلة")
                    }
                }
            }
        } else {
            questions.forEachIndexed { idx, q ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "سؤال ${idx + 1}",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                val (badgeText, badgeColor) = when (q.type) {
                                    QuestionType.MULTIPLE_CHOICE -> "اختيار من متعدد" to MaterialTheme.colorScheme.primary
                                    QuestionType.TRUE_FALSE -> "صح أو خطأ" to MaterialTheme.colorScheme.tertiary
                                    QuestionType.ESSAY -> "سؤال مقالي" to MaterialTheme.colorScheme.secondary
                                    QuestionType.SHORT_ANSWER -> "إجابة قصيرة" to MaterialTheme.colorScheme.secondary
                                }
                                Surface(
                                    color = badgeColor.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${q.points} درجات",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Text(
                            text = q.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        when (q.type) {
                            QuestionType.MULTIPLE_CHOICE -> {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    q.options.forEach { opt ->
                                        val isCorrect = opt.trim().equals(q.correctAnswer.trim(), ignoreCase = true)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                if (isCorrect) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = if (isCorrect) com.example.ui.theme.SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = opt,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isCorrect) com.example.ui.theme.SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = if (isCorrect) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    }
                                }
                            }
                            QuestionType.TRUE_FALSE -> {
                                Text(
                                    text = "الإجابة الصحيحة: ${q.correctAnswer}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = com.example.ui.theme.SuccessGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            QuestionType.ESSAY -> {
                                if (q.correctAnswer.isNotBlank()) {
                                    Text(
                                        text = "معايير التقييم: ${q.correctAnswer}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "ملاحظة: هذا السؤال يتم تصحيحه يدويًا من قبل الأستاذ بعد تسليم الطالب",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            QuestionType.SHORT_ANSWER -> {
                                Text(
                                    text = "الإجابة النموذجية: ${q.correctAnswer}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Step4Publish(
    viewModel: AddEditExamViewModel,
    onNavigateBack: () -> Unit
) {
    val startDate by viewModel.startDate.collectAsState()
    val startTime by viewModel.startTime.collectAsState()
    val endDate by viewModel.endDate.collectAsState()
    val endTime by viewModel.endTime.collectAsState()
    val allowedAttempts by viewModel.allowedAttempts.collectAsState()
    val allowReview by viewModel.allowReview.collectAsState()
    val accessCode by viewModel.accessCode.collectAsState()
    val isAccessCodeEnabled by viewModel.isAccessCodeEnabled.collectAsState()
    val isSaving by viewModel.isLoading.collectAsState()
    val saveError by viewModel.error.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (saveError != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Error, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = saveError ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        // Schedule Card
        PremiumCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "جدولة مواعيد الاختبار",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                // Start Date and Time
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = { 
                            viewModel.startDate.value = it
                            viewModel.date.value = it
                        },
                        label = { Text("تاريخ البداية") },
                        placeholder = { Text("2026-08-25") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { viewModel.startTime.value = it },
                        label = { Text("وقت البداية") },
                        placeholder = { Text("08:00") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                // End Date and Time
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = endDate,
                        onValueChange = { viewModel.endDate.value = it },
                        label = { Text("تاريخ النهاية") },
                        placeholder = { Text("2026-08-25") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { viewModel.endTime.value = it },
                        label = { Text("وقت النهاية") },
                        placeholder = { Text("10:00") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        }

        // Settings Card
        PremiumCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "خيارات وسياسات الاختبار",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                OutlinedTextField(
                    value = allowedAttempts,
                    onValueChange = { viewModel.allowedAttempts.value = it },
                    label = { Text("عدد المحاولات المسموحة للطالب") },
                    placeholder = { Text("مثال: 1") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "السماح بمراجعة الإجابات",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "تمكين الطالب من رؤية الإجابات النموذجية بعد تسليم الاختبار وتصحيحه",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = allowReview,
                        onCheckedChange = { viewModel.allowReview.value = it }
                    )
                }

                Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                // Exam Access Code Setting
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("🔑", fontSize = 18.sp)
                            Column {
                                Text(
                                    text = "رمز دخول الاختبار",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "رمز فريد مكون من 6 أرقام يشاركه المعلم مع الطلاب",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = isAccessCodeEnabled,
                            onCheckedChange = { viewModel.isAccessCodeEnabled.value = it }
                        )
                    }

                    if (isAccessCodeEnabled) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = accessCode.ifBlank { "------" },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(
                                onClick = { viewModel.regenerateAccessCode() },
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text("توليد رمز جديد", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Information Callout
        Surface(
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "عند نشر الاختبار سيظهر فوراً لطلاب الفصل المستهدف، ويمكنك حفظه كمسودة للعودة إليه وتعديله لاحقاً.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = { viewModel.saveExam(isDraft = true, onComplete = onNavigateBack) },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                enabled = !isSaving
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("حفظ كمسودة", fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = { viewModel.saveExam(isDraft = false, onComplete = onNavigateBack) },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                enabled = !isSaving
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("نشر الاختبار", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun QuestionTypePickerDialog(
    onDismiss: () -> Unit,
    onTypeSelected: (QuestionType) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "نوع السؤال",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "اختر نوع السؤال الذي ترغب في إضافته:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Option 1: Multiple Choice
                QuestionTypeOptionCard(
                    title = "اختيار من متعدد",
                    subtitle = "سؤال مع خيارات متعددة وإجابة صحيحة واحدة",
                    icon = Icons.Default.RadioButtonChecked,
                    onClick = { onTypeSelected(QuestionType.MULTIPLE_CHOICE) }
                )

                // Option 2: True / False
                QuestionTypeOptionCard(
                    title = "صح أو خطأ",
                    subtitle = "سؤال مع خيارين فقط (صح أو خطأ)",
                    icon = Icons.Default.CheckCircle,
                    onClick = { onTypeSelected(QuestionType.TRUE_FALSE) }
                )

                // Option 3: Essay
                QuestionTypeOptionCard(
                    title = "سؤال مقالي",
                    subtitle = "سؤال ذو إجابة حرة يتم تصحيحه يدويًا من الأستاذ",
                    icon = Icons.Default.Edit,
                    onClick = { onTypeSelected(QuestionType.ESSAY) }
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
fun QuestionTypeOptionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun QuestionEditorDialog(
    question: Question?,
    questionType: QuestionType,
    onDismiss: () -> Unit,
    onSave: (Question) -> Unit
) {
    var currentType by remember { mutableStateOf(question?.type ?: questionType) }
    var text by remember { mutableStateOf(question?.text ?: "") }
    var points by remember { mutableStateOf(question?.points?.toString() ?: "2") }
    var instructions by remember { mutableStateOf(question?.instructions ?: "") }
    var correctAnswer by remember {
        mutableStateOf(
            question?.correctAnswer ?: if (currentType == QuestionType.TRUE_FALSE) "صح" else ""
        )
    }

    // Dynamic list of options for Multiple Choice
    val optionsList = remember {
        mutableStateListOf<String>().apply {
            val initial = question?.options?.filter { it.isNotBlank() } ?: emptyList()
            if (initial.isNotEmpty()) {
                addAll(initial)
            } else {
                addAll(listOf("", "", "", ""))
            }
        }
    }

    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = if (question == null) "إضافة سؤال جديد" else "تعديل السؤال",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "نوع السؤال:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                // Type selector row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = currentType == QuestionType.MULTIPLE_CHOICE,
                        onClick = {
                            currentType = QuestionType.MULTIPLE_CHOICE
                            if (optionsList.size < 2) {
                                optionsList.clear()
                                optionsList.addAll(listOf("", "", "", ""))
                            }
                        },
                        label = { Text("اختيار من متعدد", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = currentType == QuestionType.TRUE_FALSE,
                        onClick = {
                            currentType = QuestionType.TRUE_FALSE
                            if (correctAnswer != "صح" && correctAnswer != "خطأ") {
                                correctAnswer = "صح"
                            }
                        },
                        label = { Text("صح أو خطأ", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = currentType == QuestionType.ESSAY || currentType == QuestionType.SHORT_ANSWER,
                        onClick = {
                            currentType = QuestionType.ESSAY
                            correctAnswer = ""
                        },
                        label = { Text("مقالي", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (errorMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage!!,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; errorMessage = null },
                    label = { Text("نص السؤال *") },
                    placeholder = { Text("أدخل نص السؤال هنا...") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    minLines = 2
                )

                OutlinedTextField(
                    value = points,
                    onValueChange = { points = it; errorMessage = null },
                    label = { Text("درجة السؤال *") },
                    placeholder = { Text("مثال: 2") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                when (currentType) {
                    QuestionType.MULTIPLE_CHOICE -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "خيارات الإجابة (حدد إجابة صحيحة واحدة):",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (optionsList.size < 6) {
                                TextButton(
                                    onClick = { optionsList.add("") },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("إضافة خيار", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        val arabicLabels = listOf("أ", "ب", "ج", "د", "هـ", "و")
                        optionsList.forEachIndexed { index, optionVal ->
                            val label = arabicLabels.getOrElse(index) { "${index + 1}" }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = correctAnswer.isNotBlank() && correctAnswer == optionVal,
                                    onClick = {
                                        if (optionVal.isNotBlank()) {
                                            correctAnswer = optionVal
                                            errorMessage = null
                                        }
                                    }
                                )
                                OutlinedTextField(
                                    value = optionVal,
                                    onValueChange = { newVal ->
                                        val wasSelected = (correctAnswer == optionVal && optionVal.isNotBlank())
                                        optionsList[index] = newVal
                                        if (wasSelected) correctAnswer = newVal
                                        errorMessage = null
                                    },
                                    label = { Text("الخيار ($label)") },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                if (optionsList.size > 2) {
                                    IconButton(
                                        onClick = {
                                            if (correctAnswer == optionVal) correctAnswer = ""
                                            optionsList.removeAt(index)
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "حذف الخيار",
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    QuestionType.TRUE_FALSE -> {
                        Text(
                            text = "تحديد الإجابة الصحيحة:",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Button(
                                onClick = { correctAnswer = "صح"; errorMessage = null },
                                modifier = Modifier.weight(1f).height(48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (correctAnswer == "صح") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    "✓ صح",
                                    fontWeight = FontWeight.Bold,
                                    color = if (correctAnswer == "صح") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { correctAnswer = "خطأ"; errorMessage = null },
                                modifier = Modifier.weight(1f).height(48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (correctAnswer == "خطأ") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    "✕ خطأ",
                                    fontWeight = FontWeight.Bold,
                                    color = if (correctAnswer == "خطأ") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    QuestionType.ESSAY, QuestionType.SHORT_ANSWER -> {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "سؤال مقالي: يكتب الطالب إجابته في حقل نصي متعدد الأسطر. لا يتطلب تحديد إجابة صحيحة، ويتم تقييمه وتصحيحه يدويًا بواسطة المعلم.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }

                        OutlinedTextField(
                            value = instructions,
                            onValueChange = { instructions = it },
                            label = { Text("تعليمات إضافية للطالب (اختياري)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            placeholder = { Text("مثال: اذكر ثلاث نقاط رئيسية مع التوضيح...") },
                            minLines = 2
                        )

                        OutlinedTextField(
                            value = correctAnswer,
                            onValueChange = { correctAnswer = it },
                            label = { Text("معايير التقييم / الإجابة الاسترشادية للمعلم (اختياري)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            placeholder = { Text("أدخل النقاط الأساسية لتساعدك أثناء تصحيح إجابة الطالب...") },
                            minLines = 2
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (text.isBlank()) {
                        errorMessage = "يجب كتابة نص السؤال"
                        return@Button
                    }
                    val pointsInt = points.toIntOrNull()
                    if (pointsInt == null || pointsInt <= 0) {
                        errorMessage = "يجب تحديد درجة السؤال"
                        return@Button
                    }

                    val finalType = if (currentType == QuestionType.SHORT_ANSWER) QuestionType.ESSAY else currentType

                    if (finalType == QuestionType.MULTIPLE_CHOICE) {
                        val validOpts = optionsList.map { it.trim() }.filter { it.isNotBlank() }
                        if (validOpts.size < 2) {
                            errorMessage = "يجب إدخال خيارين على الأقل"
                            return@Button
                        }
                        if (correctAnswer.isBlank() || !validOpts.contains(correctAnswer.trim())) {
                            errorMessage = "يجب تحديد الإجابة الصحيحة"
                            return@Button
                        }
                    } else if (finalType == QuestionType.TRUE_FALSE) {
                        if (correctAnswer.isBlank() || (correctAnswer != "صح" && correctAnswer != "خطأ")) {
                            errorMessage = "يجب تحديد الإجابة الصحيحة"
                            return@Button
                        }
                    }

                    val finalOptions = if (finalType == QuestionType.MULTIPLE_CHOICE) {
                        optionsList.map { it.trim() }.filter { it.isNotBlank() }
                    } else emptyList()

                    val finalCorrectAnswer = if (finalType == QuestionType.ESSAY) {
                        correctAnswer.trim() // Can store guidance or be empty
                    } else {
                        correctAnswer.trim()
                    }

                    val q = Question(
                        id = question?.id ?: UUID.randomUUID().toString(),
                        examId = question?.examId ?: "",
                        text = text.trim(),
                        type = finalType,
                        points = pointsInt,
                        options = finalOptions,
                        correctAnswer = finalCorrectAnswer,
                        instructions = instructions.trim()
                    )
                    onSave(q)
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("حفظ السؤال")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

