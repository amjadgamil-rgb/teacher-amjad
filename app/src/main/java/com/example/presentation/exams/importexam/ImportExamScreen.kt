package com.example.presentation.exams.importexam

import android.database.Cursor
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.ExamContext
import com.example.domain.model.QuestionType
import com.example.presentation.AppViewModelProvider

import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.ErrorRed as ThemeErrorRed
import com.example.ui.theme.OutlineBorder
import com.example.ui.theme.PrimaryTeal
import com.example.ui.theme.SecondaryAmber
import com.example.ui.theme.SuccessGreen as ThemeSuccessGreen
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val DarkNavyBg: Color get() = BackgroundLight
private val CardSurfaceDark: Color get() = SurfaceWhite
private val RowSurfaceDark: Color get() = SurfaceSubtle
private val CardBorderDark: Color get() = OutlineBorder
private val NeonTeal: Color get() = PrimaryTeal
private val GoldAccent: Color get() = SecondaryAmber
private val SuccessGreen: Color get() = ThemeSuccessGreen
private val ErrorRed: Color get() = ThemeErrorRed
private val SubtleText: Color get() = TextSecondary
private val MutedText: Color get() = TextSecondary
private val TextPrimaryDark: Color get() = TextPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportExamScreen(
    onNavigateBack: () -> Unit,
    onImportSuccess: (String) -> Unit,
    viewModel: ExamImportViewModel = viewModel(factory = AppViewModelProvider)
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val selectedContext by viewModel.selectedContext.collectAsState()
    val previewQuestions by viewModel.previewQuestions.collectAsState()
    val editingQuestion by viewModel.editingQuestion.collectAsState()
    val showDuplicateDialog by viewModel.showDuplicateDialog.collectAsState()
    val duplicateExam by viewModel.duplicateExistingExam.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = getFileNameFromUri(context, uri)
            viewModel.onFilePicked(uri, fileName)
        }
    }

    LaunchedEffect(uiState) {
        if (uiState is ImportUiState.Success) {
            val success = uiState as ImportUiState.Success
            onImportSuccess(success.createdExamId)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.FileDownload,
                            contentDescription = null,
                            tint = NeonTeal,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "استيراد اختبار جاهز",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimaryDark
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = TextPrimaryDark
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CardSurfaceDark,
                    titleContentColor = TextPrimaryDark
                )
            )
        },
        containerColor = DarkNavyBg
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (val state = uiState) {
                is ImportUiState.Idle -> {
                    ImportFileSelectionView(
                        selectedContext = selectedContext,
                        onContextSelected = { viewModel.setExamContext(it) },
                        onPickFileClick = {
                            filePickerLauncher.launch(
                                arrayOf(
                                    "application/json",
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                    "application/pdf",
                                    "text/plain",
                                    "text/csv",
                                    "*/*"
                                )
                            )
                        }
                    )
                }

                is ImportUiState.Processing -> {
                    ImportLoadingProgressView(stateText = state.stageText)
                }

                is ImportUiState.Preview -> {
                    ImportExamPreviewView(
                        viewModel = viewModel,
                        questions = previewQuestions,
                        isSaving = isSaving,
                        onSaveClick = { viewModel.checkDuplicateAndSave() },
                        onCancelClick = { viewModel.resetToIdle() },
                        onEditQuestion = { viewModel.startEditingQuestion(it) },
                        onDeleteQuestion = { viewModel.removeQuestion(it.id) }
                    )
                }

                is ImportUiState.Error -> {
                    ImportErrorView(
                        errorMessage = state.errorMessage,
                        onRetryClick = { viewModel.resetToIdle() }
                    )
                }

                is ImportUiState.Success -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NeonTeal)
                    }
                }
            }

            // Edit Question Modal Dialog
            if (editingQuestion != null) {
                EditImportedQuestionDialog(
                    question = editingQuestion!!,
                    onDismiss = { viewModel.dismissEditingQuestion() },
                    onSave = { viewModel.saveEditedQuestion(it) },
                    onAddOption = { viewModel.addOptionToEditing(it) },
                    onRemoveOption = { viewModel.removeOptionFromEditing(it) }
                )
            }

            // Duplicate Exam Warning Dialog
            if (showDuplicateDialog && duplicateExam != null) {
                DuplicateExamWarningDialog(
                    examTitle = duplicateExam!!.title,
                    onImportAsNew = { viewModel.executeSaveExam(isForceNew = true) },
                    onDismiss = { viewModel.showDuplicateDialog.value = false }
                )
            }
        }
    }
}

@Composable
private fun ImportFileSelectionView(
    selectedContext: ExamContext,
    onContextSelected: (ExamContext) -> Unit,
    onPickFileClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Step 1: Section Selector
        Surface(
            color = CardSurfaceDark,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, CardBorderDark),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "١. حدد القسم التعليمي المستهدف:",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimaryDark
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isQuran = selectedContext == ExamContext.QURAN_CIRCLE
                    val isSchool = selectedContext == ExamContext.SCHOOL

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onContextSelected(ExamContext.QURAN_CIRCLE) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isQuran) GoldAccent.copy(alpha = 0.2f) else RowSurfaceDark,
                        border = BorderStroke(1.dp, if (isQuran) GoldAccent else CardBorderDark)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text("🕌", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "حلقة ربيعة",
                                fontSize = 12.sp,
                                fontWeight = if (isQuran) FontWeight.Bold else FontWeight.Normal,
                                color = if (isQuran) GoldAccent else SubtleText
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onContextSelected(ExamContext.SCHOOL) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSchool) NeonTeal.copy(alpha = 0.2f) else RowSurfaceDark,
                        border = BorderStroke(1.dp, if (isSchool) NeonTeal else CardBorderDark)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text("🏫", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "النظام المدرسي",
                                fontSize = 12.sp,
                                fontWeight = if (isSchool) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSchool) NeonTeal else SubtleText
                            )
                        }
                    }
                }
            }
        }

        // Step 2: Supported File Formats Strip
        Surface(
            color = CardSurfaceDark,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, CardBorderDark),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "٢. صيغ الملفات المدعومة رسمياً:",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimaryDark
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SupportedFileTypeChip(icon = "{}", title = "JSON", subtitle = "الأكثر دقة")
                    SupportedFileTypeChip(icon = "📊", title = "Excel", subtitle = ".xlsx / .csv")
                    SupportedFileTypeChip(icon = "📄", title = "Word", subtitle = ".docx")
                    SupportedFileTypeChip(icon = "📕", title = "PDF", subtitle = "نصي فقط")
                }
            }
        }

        // Step 3: Pick Button
        Surface(
            color = RowSurfaceDark,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, CardBorderDark),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(NeonTeal.copy(alpha = 0.15f))
                        .border(1.dp, NeonTeal.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.CloudUpload,
                        contentDescription = null,
                        tint = NeonTeal,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "اختر ملف الاختبار من جهازك",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimaryDark
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "سيقوم النظام بتحليل الأسئلة والخيارات والإجابات وعرضها للمعاينة",
                    fontSize = 12.sp,
                    color = SubtleText,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onPickFileClick,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonTeal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(48.dp)
                        .testTag("open_file_picker_button")
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "اختيار ملف الاختبار",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SupportedFileTypeChip(icon: String, title: String, subtitle: String) {
    Surface(
        color = RowSurfaceDark,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CardBorderDark),
        modifier = Modifier.width(74.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = icon, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimaryDark)
            Text(text = subtitle, fontSize = 9.sp, color = SubtleText, maxLines = 1)
        }
    }
}

@Composable
private fun ImportLoadingProgressView(stateText: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = CardSurfaceDark,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, NeonTeal.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(0.9f)
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    color = NeonTeal,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "جاري تحليل الملف واستخراج الاختبار",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = TextPrimaryDark
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stateText,
                    fontSize = 13.sp,
                    color = SubtleText,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ImportExamPreviewView(
    viewModel: ExamImportViewModel,
    questions: List<ParsedQuestionDraft>,
    isSaving: Boolean,
    onSaveClick: () -> Unit,
    onCancelClick: () -> Unit,
    onEditQuestion: (ParsedQuestionDraft) -> Unit,
    onDeleteQuestion: (ParsedQuestionDraft) -> Unit
) {
    val title by viewModel.examTitle.collectAsState()
    val subject by viewModel.examSubject.collectAsState()
    val grade by viewModel.examGrade.collectAsState()
    val duration by viewModel.examDurationMinutes.collectAsState()
    val maxScore by viewModel.examMaxScore.collectAsState()
    val selectedContext by viewModel.selectedContext.collectAsState()
    val classes by viewModel.classes.collectAsState()
    val selectedClassId by viewModel.selectedClassId.collectAsState()

    val totalPoints = questions.sumOf { it.points }
    val invalidCount = questions.count { it.validationError != null }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Sticky Header / Summary Strip
        Surface(
            color = CardSurfaceDark,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, CardBorderDark),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (selectedContext == ExamContext.QURAN_CIRCLE) "🕌 حلقة ربيعة" else "🏫 النظام المدرسي",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedContext == ExamContext.QURAN_CIRCLE) GoldAccent else NeonTeal
                    )
                    Text(" • ", color = SubtleText, fontSize = 11.sp)
                    Text(
                        text = "${questions.size} أسئلة",
                        fontSize = 11.sp,
                        color = TextPrimaryDark,
                        fontWeight = FontWeight.Bold
                    )
                    Text(" • ", color = SubtleText, fontSize = 11.sp)
                    Text(
                        text = "$totalPoints درجة",
                        fontSize = 11.sp,
                        color = SuccessGreen,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (invalidCount > 0) {
                    Surface(
                        color = ErrorRed.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "⚠️ $invalidCount يحتاج مراجعة",
                            color = ErrorRed,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Surface(
                        color = SuccessGreen.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "✓ جاهز للحفظ",
                            color = SuccessGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Scrollable content: Meta Fields + Questions List
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Meta Form Accordion/Section
            item {
                Surface(
                    color = RowSurfaceDark,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorderDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "معلومات الاختبار المستورد",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonTeal
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = title,
                            onValueChange = { viewModel.examTitle.value = it },
                            label = { Text("عنوان الاختبار *", fontSize = 11.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonTeal,
                                unfocusedBorderColor = CardBorderDark,
                                focusedTextColor = TextPrimaryDark,
                                unfocusedTextColor = TextPrimaryDark,
                                focusedContainerColor = CardSurfaceDark,
                                unfocusedContainerColor = CardSurfaceDark
                            )
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = subject,
                                onValueChange = { viewModel.examSubject.value = it },
                                label = { Text("المادة", fontSize = 11.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonTeal,
                                    unfocusedBorderColor = CardBorderDark,
                                    focusedTextColor = TextPrimaryDark,
                                    unfocusedTextColor = TextPrimaryDark,
                                    focusedContainerColor = CardSurfaceDark,
                                    unfocusedContainerColor = CardSurfaceDark
                                )
                            )

                            OutlinedTextField(
                                value = duration,
                                onValueChange = { viewModel.examDurationMinutes.value = it },
                                label = { Text("المدة (دقيقة)", fontSize = 11.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(0.7f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonTeal,
                                    unfocusedBorderColor = CardBorderDark,
                                    focusedTextColor = TextPrimaryDark,
                                    unfocusedTextColor = TextPrimaryDark,
                                    focusedContainerColor = CardSurfaceDark,
                                    unfocusedContainerColor = CardSurfaceDark
                                )
                            )
                        }
                    }
                }
            }

            // Questions Section Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الأسئلة المستخرجة (${questions.size}):",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimaryDark
                    )
                    Text(
                        text = "انقر على أي سؤال لتعديله",
                        fontSize = 11.sp,
                        color = SubtleText
                    )
                }
            }

            // Questions List Items
            itemsIndexed(questions, key = { _, q -> q.id }) { index, question ->
                ImportedQuestionItemRow(
                    index = index + 1,
                    question = question,
                    onEdit = { onEditQuestion(question) },
                    onDelete = { onDeleteQuestion(question) }
                )
            }
        }

        // Bottom Action Bar
        Surface(
            color = DarkNavyBg,
            border = BorderStroke(1.dp, CardBorderDark),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCancelClick,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CardBorderDark),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Text("إلغاء", color = SubtleText, fontSize = 13.sp)
                }

                Button(
                    onClick = onSaveClick,
                    enabled = !isSaving && questions.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonTeal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(2f)
                        .height(48.dp)
                        .testTag("save_imported_exam_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "استيراد وحفظ الاختبار",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportedQuestionItemRow(
    index: Int,
    question: ParsedQuestionDraft,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val hasError = question.validationError != null

    Surface(
        color = CardSurfaceDark,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (hasError) ErrorRed.copy(alpha = 0.5f) else CardBorderDark),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() }
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "س $index",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = NeonTeal
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        color = RowSurfaceDark,
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, CardBorderDark)
                    ) {
                        Text(
                            text = when (question.type) {
                                QuestionType.MULTIPLE_CHOICE -> "اختيار من متعدد"
                                QuestionType.TRUE_FALSE -> "صح أو خطأ"
                                QuestionType.SHORT_ANSWER -> "إجابة قصيرة"
                                QuestionType.ESSAY -> "سؤال مقالي"
                            },
                            fontSize = 10.sp,
                            color = SubtleText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${question.points} د",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SuccessGreen
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = NeonTeal, modifier = Modifier.size(15.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = ErrorRed, modifier = Modifier.size(15.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = question.text.ifBlank { "❌ (نص السؤال فارغ)" },
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (question.text.isBlank()) ErrorRed else TextPrimaryDark,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (question.type == QuestionType.MULTIPLE_CHOICE && question.options.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(question.options) { opt ->
                        val isCorrect = opt.equals(question.correctAnswer.trim(), ignoreCase = true)
                        Surface(
                            color = if (isCorrect) SuccessGreen.copy(alpha = 0.2f) else RowSurfaceDark,
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, if (isCorrect) SuccessGreen else CardBorderDark)
                        ) {
                            Text(
                                text = (if (isCorrect) "✓ " else "• ") + opt,
                                fontSize = 10.sp,
                                color = if (isCorrect) SuccessGreen else SubtleText,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            } else if (question.correctAnswer.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "الإجابة النموذجية: ${question.correctAnswer}",
                    fontSize = 11.sp,
                    color = SuccessGreen
                )
            }

            if (hasError) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = question.validationError ?: "",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = ErrorRed
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditImportedQuestionDialog(
    question: ParsedQuestionDraft,
    onDismiss: () -> Unit,
    onSave: (ParsedQuestionDraft) -> Unit,
    onAddOption: (String) -> Unit,
    onRemoveOption: (Int) -> Unit
) {
    var text by remember { mutableStateOf(question.text) }
    var selectedType by remember { mutableStateOf(question.type) }
    var pointsStr by remember { mutableStateOf(question.points.toString()) }
    var correctAnswer by remember { mutableStateOf(question.correctAnswer) }
    var newOptionText by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = CardSurfaceDark,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, NeonTeal.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "تعديل السؤال المستورد",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = TextPrimaryDark
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = SubtleText)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = text,
                            onValueChange = { text = it },
                            label = { Text("نص السؤال *", fontSize = 11.sp) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonTeal,
                                unfocusedBorderColor = CardBorderDark,
                                focusedTextColor = TextPrimaryDark,
                                unfocusedTextColor = TextPrimaryDark
                            )
                        )
                    }

                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Type Selector
                            Column(modifier = Modifier.weight(1f)) {
                                Text("نوع السؤال:", fontSize = 11.sp, color = SubtleText)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    QuestionType.values().forEach { t ->
                                        val isSelected = selectedType == t
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { selectedType = t },
                                            color = if (isSelected) NeonTeal.copy(alpha = 0.2f) else RowSurfaceDark,
                                            shape = RoundedCornerShape(6.dp),
                                            border = BorderStroke(1.dp, if (isSelected) NeonTeal else CardBorderDark)
                                        ) {
                                            Text(
                                                text = when (t) {
                                                    QuestionType.MULTIPLE_CHOICE -> "متعدد"
                                                    QuestionType.TRUE_FALSE -> "صح/خطأ"
                                                    QuestionType.SHORT_ANSWER -> "قصيرة"
                                                    QuestionType.ESSAY -> "مقالي"
                                                },
                                                fontSize = 10.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) NeonTeal else SubtleText,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Points
                            OutlinedTextField(
                                value = pointsStr,
                                onValueChange = { pointsStr = it },
                                label = { Text("الدرجة", fontSize = 11.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.width(68.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonTeal,
                                    unfocusedBorderColor = CardBorderDark,
                                    focusedTextColor = TextPrimaryDark,
                                    unfocusedTextColor = TextPrimaryDark
                                )
                            )
                        }
                    }

                    // Options for Multiple Choice
                    if (selectedType == QuestionType.MULTIPLE_CHOICE) {
                        item {
                            Text("الخيارات:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NeonTeal)
                        }

                        itemsIndexed(question.options) { idx, opt ->
                            val isCorrect = opt.equals(correctAnswer.trim(), ignoreCase = true)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RadioButton(
                                    selected = isCorrect,
                                    onClick = { correctAnswer = opt },
                                    colors = RadioButtonDefaults.colors(selectedColor = SuccessGreen)
                                )
                                Text(
                                    text = opt,
                                    fontSize = 13.sp,
                                    color = if (isCorrect) SuccessGreen else TextPrimaryDark,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onRemoveOption(idx) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "حذف", tint = ErrorRed, modifier = Modifier.size(14.dp))
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = newOptionText,
                                    onValueChange = { newOptionText = it },
                                    placeholder = { Text("إضافة خيار جديد...", fontSize = 11.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonTeal,
                                        unfocusedBorderColor = CardBorderDark,
                                        focusedTextColor = TextPrimaryDark,
                                        unfocusedTextColor = TextPrimaryDark
                                    )
                                )
                                Button(
                                    onClick = {
                                        if (newOptionText.isNotBlank()) {
                                            onAddOption(newOptionText)
                                            newOptionText = ""
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonTeal)
                                ) {
                                    Text("+", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else if (selectedType == QuestionType.TRUE_FALSE) {
                        item {
                            Text("حدد الإجابة الصحيحة:", fontSize = 11.sp, color = SubtleText)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val isTrue = correctAnswer == "صح" || correctAnswer == "صواب" || correctAnswer.equals("True", ignoreCase = true)
                                val isFalse = correctAnswer == "خطأ" || correctAnswer.equals("False", ignoreCase = true)

                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { correctAnswer = "صح" },
                                    color = if (isTrue) SuccessGreen.copy(alpha = 0.2f) else RowSurfaceDark,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, if (isTrue) SuccessGreen else CardBorderDark)
                                ) {
                                    Text(
                                        text = "✓ صح",
                                        color = if (isTrue) SuccessGreen else SubtleText,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    )
                                }

                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { correctAnswer = "خطأ" },
                                    color = if (isFalse) ErrorRed.copy(alpha = 0.2f) else RowSurfaceDark,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, if (isFalse) ErrorRed else CardBorderDark)
                                ) {
                                    Text(
                                        text = "✗ خطأ",
                                        color = if (isFalse) ErrorRed else SubtleText,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        item {
                            OutlinedTextField(
                                value = correctAnswer,
                                onValueChange = { correctAnswer = it },
                                label = { Text("الإجابة النموذجية / الكلمات المفتاحية", fontSize = 11.sp) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonTeal,
                                    unfocusedBorderColor = CardBorderDark,
                                    focusedTextColor = TextPrimaryDark,
                                    unfocusedTextColor = TextPrimaryDark
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("إلغاء", color = SubtleText)
                    }

                    Button(
                        onClick = {
                            val updated = question.copy(
                                text = text,
                                type = selectedType,
                                points = pointsStr.toIntOrNull() ?: 1,
                                correctAnswer = correctAnswer
                            )
                            onSave(updated)
                        },
                        modifier = Modifier.weight(1.5f),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonTeal),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("حفظ التعديل", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DuplicateExamWarningDialog(
    examTitle: String,
    onImportAsNew: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurfaceDark,
        title = {
            Text(
                text = "يوجد اختبار بهذا الاسم بالفعل",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = GoldAccent
            )
        },
        text = {
            Text(
                text = "يوجد بالفعل اختبار يحمل عنوان «$examTitle» في حسابك. هل تريد استيراده كاختبار جديد بمعرف مستقل تماماً دون التأثير على الاختبار القديم؟",
                fontSize = 14.sp,
                color = TextPrimaryDark
            )
        },
        confirmButton = {
            Button(
                onClick = onImportAsNew,
                colors = ButtonDefaults.buttonColors(containerColor = NeonTeal),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("استيراد كاختبار جديد", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = SubtleText)
            }
        }
    )
}

@Composable
private fun ImportErrorView(
    errorMessage: String,
    onRetryClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = CardSurfaceDark,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = ErrorRed,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "تعذر استيراد الملف",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = TextPrimaryDark
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage,
                    fontSize = 13.sp,
                    color = SubtleText,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onRetryClick,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonTeal),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("اختيار ملف آخر", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun getFileNameFromUri(context: android.content.Context, uri: Uri): String {
    var result: String? = null
    if (uri.scheme == "content") {
        val cursor: Cursor? = context.contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index != -1) {
                    result = it.getString(index)
                }
            }
        }
    }
    if (result == null) {
        result = uri.path
        val cut = result?.lastIndexOf('/') ?: -1
        if (cut != -1) {
            result = result?.substring(cut + 1)
        }
    }
    return result ?: "exam_file"
}
