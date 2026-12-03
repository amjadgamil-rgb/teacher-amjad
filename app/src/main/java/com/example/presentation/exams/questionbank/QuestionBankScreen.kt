package com.example.presentation.exams.questionbank

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.QuestionBankItem
import com.example.domain.model.QuestionDifficulty
import com.example.domain.model.QuestionType
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.PremiumCard
import com.example.ui.components.CompactSearchIconButton
import com.example.ui.components.UnifiedExpandableSearchBar
import com.example.ui.theme.SuccessGreen
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionBankScreen(
    onNavigateBack: () -> Unit,
    viewModel: QuestionBankViewModel = viewModel(factory = AppViewModelProvider),
    onSelectQuestionForImport: ((QuestionBankItem) -> Unit)? = null
) {
    val questions by viewModel.filteredQuestions.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedSubject by viewModel.selectedSubject.collectAsState()
    val selectedType by viewModel.selectedType.collectAsState()
    val selectedDifficulty by viewModel.selectedDifficulty.collectAsState()
    val subjects by viewModel.subjects.collectAsState()
    val message by viewModel.message.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var isSearchOpen by remember { mutableStateOf(searchQuery.isNotEmpty()) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<QuestionBankItem?>(null) }
    var itemToDelete by remember { mutableStateOf<QuestionBankItem?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    if (showEditorDialog) {
        QuestionBankEditorDialog(
            item = editingItem,
            onDismiss = { showEditorDialog = false },
            onSave = { item ->
                viewModel.addOrUpdateQuestion(item) {
                    showEditorDialog = false
                }
            }
        )
    }

    if (itemToDelete != null) {
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text("حذف السؤال") },
            text = { Text("هل أنت متأكد من حذف هذا السؤال من بنك الأسئلة؟") },
            confirmButton = {
                TextButton(onClick = {
                    itemToDelete?.let { viewModel.deleteQuestion(it.id) }
                    itemToDelete = null
                }) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (onSelectQuestionForImport != null) "اختيار من بنك الأسئلة" else "بنك الأسئلة") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    CompactSearchIconButton(
                        onClick = { isSearchOpen = !isSearchOpen },
                        hasActiveQuery = searchQuery.isNotEmpty()
                    )

                    if (onSelectQuestionForImport == null) {
                        IconButton(onClick = {
                            editingItem = null
                            showEditorDialog = true
                        }) {
                            Icon(Icons.Default.Add, contentDescription = "إضافة سؤال", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search Input (Zero space when closed)
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                UnifiedExpandableSearchBar(
                    visible = isSearchOpen,
                    query = searchQuery,
                    onQueryChange = { viewModel.searchQuery.value = it },
                    onClose = {
                        isSearchOpen = false
                        viewModel.searchQuery.value = ""
                    },
                    placeholder = "ابحث في نص السؤال أو المادة أو الموضوع..."
                )
            }

            // Subject filter chips
            if (subjects.size > 1) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(subjects) { sub ->
                        FilterChip(
                            selected = selectedSubject == sub,
                            onClick = { viewModel.selectedSubject.value = sub },
                            label = { Text(sub) }
                        )
                    }
                }
            }

            // Question Type & Difficulty Filters
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedType == null,
                        onClick = { viewModel.selectedType.value = null },
                        label = { Text("كل الأنواع") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedType == QuestionType.MULTIPLE_CHOICE,
                        onClick = {
                            viewModel.selectedType.value = if (selectedType == QuestionType.MULTIPLE_CHOICE) null else QuestionType.MULTIPLE_CHOICE
                        },
                        label = { Text("اختيار متعدد") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedType == QuestionType.TRUE_FALSE,
                        onClick = {
                            viewModel.selectedType.value = if (selectedType == QuestionType.TRUE_FALSE) null else QuestionType.TRUE_FALSE
                        },
                        label = { Text("صح أو خطأ") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedType == QuestionType.SHORT_ANSWER,
                        onClick = {
                            viewModel.selectedType.value = if (selectedType == QuestionType.SHORT_ANSWER) null else QuestionType.SHORT_ANSWER
                        },
                        label = { Text("إجابة قصيرة") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedType == QuestionType.ESSAY,
                        onClick = {
                            viewModel.selectedType.value = if (selectedType == QuestionType.ESSAY) null else QuestionType.ESSAY
                        },
                        label = { Text("سؤال مقالي") }
                    )
                }
                item {
                    Divider(
                        modifier = Modifier
                            .height(24.dp)
                            .width(1.dp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                    )
                }
                item {
                    FilterChip(
                        selected = selectedDifficulty == QuestionDifficulty.EASY,
                        onClick = {
                            viewModel.selectedDifficulty.value = if (selectedDifficulty == QuestionDifficulty.EASY) null else QuestionDifficulty.EASY
                        },
                        label = { Text("سهل") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedDifficulty == QuestionDifficulty.MEDIUM,
                        onClick = {
                            viewModel.selectedDifficulty.value = if (selectedDifficulty == QuestionDifficulty.MEDIUM) null else QuestionDifficulty.MEDIUM
                        },
                        label = { Text("متوسط") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedDifficulty == QuestionDifficulty.HARD,
                        onClick = {
                            viewModel.selectedDifficulty.value = if (selectedDifficulty == QuestionDifficulty.HARD) null else QuestionDifficulty.HARD
                        },
                        label = { Text("صعب") }
                    )
                }
            }

            // Results count
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "الأسئلة (${questions.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (onSelectQuestionForImport != null) {
                    Text(
                        text = "اضغط على أي سؤال لإضافته للاختبار",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (questions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Psychology,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "لا توجد أسئلة في بنك الأسئلة",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "يمكنك إضافة أسئلة جديدة أو حفظ أسئلة الاختبارات مباشرة في البنك",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = {
                            editingItem = null
                            showEditorDialog = true
                        }) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("إضافة سؤال جديد")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(questions, key = { it.id }) { item ->
                        QuestionBankCard(
                            item = item,
                            isImportMode = onSelectQuestionForImport != null,
                            onImportClick = { onSelectQuestionForImport?.invoke(item) },
                            onEditClick = {
                                editingItem = item
                                showEditorDialog = true
                            },
                            onDeleteClick = {
                                itemToDelete = item
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuestionBankCard(
    item: QuestionBankItem,
    isImportMode: Boolean,
    onImportClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    PremiumCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isImportMode) Modifier.clickable(onClick = onImportClick) else Modifier)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Tags
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    val typeLabel = when (item.type) {
                        QuestionType.MULTIPLE_CHOICE -> "اختيار متعدد"
                        QuestionType.TRUE_FALSE -> "صح أو خطأ"
                        QuestionType.SHORT_ANSWER -> "إجابة قصيرة"
                        QuestionType.ESSAY -> "سؤال مقالي"
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = typeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (item.subject.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = item.subject,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val (diffColor, diffLabel) = when (item.difficulty) {
                        QuestionDifficulty.EASY -> SuccessGreen to "سهل"
                        QuestionDifficulty.MEDIUM -> MaterialTheme.colorScheme.tertiary to "متوسط"
                        QuestionDifficulty.HARD -> MaterialTheme.colorScheme.error to "صعب"
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(diffColor.copy(alpha = 0.12f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = diffLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = diffColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = "${item.points} درجات",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = item.text,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Options or model answer
            if (item.type == QuestionType.MULTIPLE_CHOICE && item.options.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    item.options.forEach { opt ->
                        val isCorrect = opt.trim().equals(item.correctAnswer.trim(), ignoreCase = true)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (isCorrect) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (isCorrect) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = opt,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isCorrect) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (isCorrect) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            } else if (item.type == QuestionType.TRUE_FALSE) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "الإجابة الصحيحة: ${item.correctAnswer}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SuccessGreen,
                    fontWeight = FontWeight.Bold
                )
            } else if (item.correctAnswer.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "الإجابة النموذجية / معيار التقييم: ${item.correctAnswer}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(8.dp))

            // Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isImportMode) {
                    Button(
                        onClick = onImportClick,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("إدراج في الاختبار")
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onEditClick) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تعديل")
                        }
                        TextButton(
                            onClick = onDeleteClick,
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
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionBankEditorDialog(
    item: QuestionBankItem?,
    onDismiss: () -> Unit,
    onSave: (QuestionBankItem) -> Unit
) {
    var text by remember { mutableStateOf(item?.text ?: "") }
    var points by remember { mutableStateOf(item?.points?.toString() ?: "2") }
    var type by remember { mutableStateOf(item?.type ?: QuestionType.MULTIPLE_CHOICE) }
    var correctAnswer by remember { mutableStateOf(item?.correctAnswer ?: "") }
    var subject by remember { mutableStateOf(item?.subject ?: "") }
    var topic by remember { mutableStateOf(item?.topic ?: "") }
    var difficulty by remember { mutableStateOf(item?.difficulty ?: QuestionDifficulty.MEDIUM) }

    var opt1 by remember { mutableStateOf(item?.options?.getOrNull(0) ?: "") }
    var opt2 by remember { mutableStateOf(item?.options?.getOrNull(1) ?: "") }
    var opt3 by remember { mutableStateOf(item?.options?.getOrNull(2) ?: "") }
    var opt4 by remember { mutableStateOf(item?.options?.getOrNull(3) ?: "") }

    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (item == null) "إضافة سؤال لبنك الأسئلة" else "تعديل السؤال") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; errorMessage = null },
                    label = { Text("نص السؤال *") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    minLines = 2
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("المادة") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = points,
                        onValueChange = { points = it },
                        label = { Text("الدرجة المستحقة *") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("الموضوع / الوحدة الدراسية") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Text("مستوى الصعوبة:", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = difficulty == QuestionDifficulty.EASY,
                        onClick = { difficulty = QuestionDifficulty.EASY },
                        label = { Text("سهل") }
                    )
                    FilterChip(
                        selected = difficulty == QuestionDifficulty.MEDIUM,
                        onClick = { difficulty = QuestionDifficulty.MEDIUM },
                        label = { Text("متوسط") }
                    )
                    FilterChip(
                        selected = difficulty == QuestionDifficulty.HARD,
                        onClick = { difficulty = QuestionDifficulty.HARD },
                        label = { Text("صعب") }
                    )
                }

                Text("نوع السؤال:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = type == QuestionType.MULTIPLE_CHOICE,
                        onClick = {
                            type = QuestionType.MULTIPLE_CHOICE
                            if (correctAnswer != opt1 && correctAnswer != opt2 && correctAnswer != opt3 && correctAnswer != opt4) {
                                correctAnswer = opt1
                            }
                        },
                        label = { Text("اختيار متعدد") }
                    )
                    FilterChip(
                        selected = type == QuestionType.TRUE_FALSE,
                        onClick = {
                            type = QuestionType.TRUE_FALSE
                            if (correctAnswer != "صح" && correctAnswer != "خطأ") {
                                correctAnswer = "صح"
                            }
                        },
                        label = { Text("صح/خطأ") }
                    )
                    FilterChip(
                        selected = type == QuestionType.SHORT_ANSWER,
                        onClick = { type = QuestionType.SHORT_ANSWER },
                        label = { Text("قصيرة") }
                    )
                    FilterChip(
                        selected = type == QuestionType.ESSAY,
                        onClick = { type = QuestionType.ESSAY },
                        label = { Text("مقالي") }
                    )
                }

                when (type) {
                    QuestionType.MULTIPLE_CHOICE -> {
                        Text(
                            text = "أدخل الخيارات وحدد الإجابة الصحيحة:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val optionsList = listOf(
                            Triple("أ", opt1, { v: String -> opt1 = v; if (correctAnswer == opt1) correctAnswer = v }),
                            Triple("ب", opt2, { v: String -> opt2 = v; if (correctAnswer == opt2) correctAnswer = v }),
                            Triple("ج", opt3, { v: String -> opt3 = v; if (correctAnswer == opt3) correctAnswer = v }),
                            Triple("د", opt4, { v: String -> opt4 = v; if (correctAnswer == opt4) correctAnswer = v })
                        )
                        optionsList.forEach { (label, value, onValChange) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = correctAnswer.isNotBlank() && correctAnswer == value,
                                    onClick = { if (value.isNotBlank()) correctAnswer = value }
                                )
                                OutlinedTextField(
                                    value = value,
                                    onValueChange = { newVal ->
                                        val wasSelected = (correctAnswer == value && value.isNotBlank())
                                        onValChange(newVal)
                                        if (wasSelected) correctAnswer = newVal
                                    },
                                    label = { Text("الخيار ($label)") },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                        }
                    }
                    QuestionType.TRUE_FALSE -> {
                        Text("حدد الإجابة الصحيحة:", style = MaterialTheme.typography.bodySmall)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Button(
                                onClick = { correctAnswer = "صح" },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (correctAnswer == "صح") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("صح", color = if (correctAnswer == "صح") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(
                                onClick = { correctAnswer = "خطأ" },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (correctAnswer == "خطأ") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("خطأ", color = if (correctAnswer == "خطأ") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    QuestionType.SHORT_ANSWER -> {
                        OutlinedTextField(
                            value = correctAnswer,
                            onValueChange = { correctAnswer = it },
                            label = { Text("الإجابة النموذجية الصحيحة *") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                    QuestionType.ESSAY -> {
                        OutlinedTextField(
                            value = correctAnswer,
                            onValueChange = { correctAnswer = it },
                            label = { Text("معايير التقييم / الإجابة النموذجية الاسترشادية (اختياري)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            minLines = 2
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (text.isBlank()) {
                    errorMessage = "يرجى إدخال نص السؤال"
                    return@Button
                }
                if (type == QuestionType.MULTIPLE_CHOICE) {
                    val rawOpts = listOf(opt1.trim(), opt2.trim(), opt3.trim(), opt4.trim()).filter { it.isNotBlank() }
                    if (rawOpts.size < 2) {
                        errorMessage = "يرجى إدخال خيارين على الأقل"
                        return@Button
                    }
                    if (correctAnswer.isBlank() || !rawOpts.contains(correctAnswer.trim())) {
                        errorMessage = "يرجى تحديد الخيار الصحيح"
                        return@Button
                    }
                }

                val finalOptions = if (type == QuestionType.MULTIPLE_CHOICE) {
                    listOf(opt1.trim(), opt2.trim(), opt3.trim(), opt4.trim()).filter { it.isNotBlank() }
                } else emptyList()

                val newItem = QuestionBankItem(
                    id = item?.id ?: UUID.randomUUID().toString(),
                    teacherId = item?.teacherId ?: "",
                    text = text.trim(),
                    type = type,
                    points = points.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                    options = finalOptions,
                    correctAnswer = correctAnswer.trim(),
                    subject = subject.trim(),
                    topic = topic.trim(),
                    difficulty = difficulty,
                    createdAt = item?.createdAt ?: System.currentTimeMillis()
                )
                onSave(newItem)
            }) {
                Text("حفظ في بنك الأسئلة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
