package com.example.presentation.exams

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.ClassRoom
import com.example.domain.model.Exam
import com.example.domain.model.ExamStatus
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.CompactSearchIconButton
import com.example.ui.components.PremiumCard
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoContainer
import com.example.ui.theme.OutlineBorder
import com.example.ui.theme.PrimaryContainerTeal
import com.example.ui.theme.PrimaryTeal
import com.example.ui.theme.SecondaryAmber
import com.example.ui.theme.SecondaryContainerAmber
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamsScreen(
    viewModel: ExamsViewModel = viewModel(factory = AppViewModelProvider),
    onAddExamClick: () -> Unit = {},
    onImportExamClick: () -> Unit = {},
    onExamClick: (String) -> Unit = {},
    onQuestionBankClick: () -> Unit = {},
    onStartOralSessionClick: (String) -> Unit = {},
    onStartStudentOralSessionClick: (String, String) -> Unit = { examId, _ -> onStartOralSessionClick(examId) },
    onViewResultsClick: (String) -> Unit = {},
    onEditExamClick: (String) -> Unit = {}
) {
    val exams by viewModel.exams.collectAsStateWithLifecycle()
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val selectedClassFilter by viewModel.selectedClassFilter.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val totalCount by viewModel.totalCount.collectAsStateWithLifecycle()
    val activeNowCount by viewModel.activeNowCount.collectAsStateWithLifecycle()
    val pendingGradingTotalCount by viewModel.pendingGradingTotalCount.collectAsStateWithLifecycle()
    val examStatsMap by viewModel.examStatsMap.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    var isSearchActive by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val clipboardManager = LocalClipboardManager.current

    val statusTabs = listOf("الكل", "تحريري", "شفوي / قرآن", "منشور", "مسودة", "مغلق")
    var examToDelete by remember { mutableStateOf<Exam?>(null) }
    var localFeedbackMessage by remember { mutableStateOf<String?>(null) }

    if (examToDelete != null) {
        AlertDialog(
            onDismissRequest = { examToDelete = null },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(20.dp),
            icon = {
                Icon(
                    imageVector = Icons.Default.DeleteForever,
                    contentDescription = null,
                    tint = ErrorRed,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "حذف الاختبار",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = "هل أنت متأكد من حذف اختبار \"${examToDelete?.title}\" نهائياً؟ سيتم حذف جميع الأسئلة والإجابات والتقييمات المرتبطة به.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        examToDelete?.let { viewModel.deleteExam(it.id) }
                        localFeedbackMessage = "تم حذف الاختبار بنجاح"
                        examToDelete = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White)
                ) {
                    Text("تأكيد الحذف", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { examToDelete = null },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, OutlineBorder)
                ) {
                    Text("إلغاء", color = TextSecondary)
                }
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = SurfaceWhite,
                border = BorderStroke(1.dp, OutlineBorder),
                shadowElevation = 0.dp
            ) {
                if (isSearchActive) {
                    TopAppBar(
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        title = {
                            TextField(
                                value = searchQuery,
                                onValueChange = { viewModel.searchQuery.value = it },
                                placeholder = {
                                    Text(
                                        "ابحث عن اختبار، مادة، رمز أو فصل...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .testTag("search_exam_input"),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    disabledContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    cursorColor = PrimaryTeal,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                textStyle = MaterialTheme.typography.bodyMedium
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = {
                                    isSearchActive = false
                                    viewModel.searchQuery.value = ""
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "إغلاق البحث",
                                    tint = PrimaryTeal
                                )
                            }
                        },
                        actions = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.searchQuery.value = "" }) {
                                    Icon(
                                        Icons.Default.Clear,
                                        contentDescription = "مسح البحث",
                                        tint = TextSecondary
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = SurfaceWhite,
                            titleContentColor = TextPrimary
                        )
                    )
                    LaunchedEffect(Unit) {
                        focusRequester.requestFocus()
                        keyboardController?.show()
                    }
                } else {
                    TopAppBar(
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        title = {
                            Text(
                                text = "إدارة الاختبارات",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                        },
                        actions = {
                            IconButton(
                                onClick = onQuestionBankClick,
                                modifier = Modifier.testTag("action_question_bank")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Quiz,
                                    contentDescription = "بنك الأسئلة",
                                    tint = PrimaryTeal
                                )
                            }

                            IconButton(
                                onClick = onImportExamClick,
                                modifier = Modifier.testTag("action_import_exam")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudUpload,
                                    contentDescription = "استيراد اختبار",
                                    tint = SecondaryAmber
                                )
                            }

                            CompactSearchIconButton(
                                onClick = { isSearchActive = true },
                                hasActiveQuery = searchQuery.isNotEmpty(),
                                contentDescription = "بحث في الاختبارات"
                            )
                            Spacer(Modifier.width(8.dp))
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = SurfaceWhite,
                            titleContentColor = TextPrimary
                        )
                    )
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddExamClick,
                containerColor = PrimaryTeal,
                contentColor = Color.White,
                shape = RoundedCornerShape(12.dp),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("اختبار جديد", fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("fab_add_exam")
            )
        },
        containerColor = BackgroundLight
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (!isSearchActive) {
                    ExamsKpiBar(
                        totalCount = totalCount,
                        activeNowCount = activeNowCount,
                        pendingGradingCount = pendingGradingTotalCount,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }

                ExamsConsolidatedFilterRow(
                    classes = classes,
                    selectedClassId = selectedClassFilter,
                    onClassSelected = { viewModel.selectClassFilter(it) },
                    statusTabs = statusTabs,
                    selectedTab = selectedTab,
                    onTabSelected = { viewModel.updateSelectedTab(it) }
                )

                if (exams.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, OutlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = PrimaryContainerTeal,
                                    modifier = Modifier.size(68.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.MenuBook,
                                            contentDescription = null,
                                            tint = PrimaryTeal,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (searchQuery.isNotBlank() || isSearchActive) "لا توجد نتائج مطابقة للبحث" else "لا توجد اختبارات مسجلة",
                                    color = TextPrimary,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (searchQuery.isNotBlank() || isSearchActive) "جرّب تغيير كلمات البحث أو إعادة تعيين الفلاتر" else "اضغط على زر \"اختبار جديد\" لإعداد اختبار تحريري أو جلسة تقييم شفوي",
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = exams,
                            key = { it.id },
                            contentType = { "exam_card" }
                        ) { exam ->
                            val stats = examStatsMap[exam.id] ?: ExamCardStats(
                                submissionCount = 0,
                                totalStudents = exam.studentsCount,
                                pendingGradingCount = 0
                            )

                            ExamCard(
                                exam = exam,
                                stats = stats,
                                onClick = { onExamClick(exam.id) },
                                onEdit = { onEditExamClick(exam.id) },
                                onDuplicate = {
                                    viewModel.duplicateExam(exam.id) {
                                        localFeedbackMessage = "تم إنشاء نسخة من الاختبار في المسودات"
                                    }
                                },
                                onDelete = { examToDelete = exam },
                                onCopyAccessCode = { code ->
                                    clipboardManager.setText(AnnotatedString(code))
                                    localFeedbackMessage = "تم نسخ رمز الاختبار ($code) إلى الحافظة"
                                },
                                onStartOralSession = { onStartOralSessionClick(exam.id) },
                                onViewResults = { onViewResultsClick(exam.id) }
                            )
                        }
                    }
                }
            }

            actionMessage?.let { msg ->
                LaunchedEffect(msg) {
                    kotlinx.coroutines.delay(3000)
                    viewModel.clearActionMessage()
                }
                Snackbar(
                    modifier = Modifier
                        .padding(16.dp)
                        .align(Alignment.BottomCenter),
                    containerColor = TextPrimary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(msg)
                }
            }

            localFeedbackMessage?.let { msg ->
                LaunchedEffect(msg) {
                    kotlinx.coroutines.delay(3000)
                    localFeedbackMessage = null
                }
                Snackbar(
                    modifier = Modifier
                        .padding(16.dp)
                        .align(Alignment.BottomCenter),
                    containerColor = TextPrimary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(msg)
                }
            }
        }
    }
}

@Composable
private fun ExamsKpiBar(
    totalCount: Int,
    activeNowCount: Int,
    pendingGradingCount: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(66.dp),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExamsKpiMetricColumn(
                title = "إجمالي الاختبارات",
                count = totalCount,
                valueColor = TextPrimary,
                modifier = Modifier.weight(1f)
            )

            VerticalDivider(
                modifier = Modifier
                    .height(32.dp)
                    .width(1.dp),
                color = OutlineBorder
            )

            ExamsKpiMetricColumn(
                title = "نشطة الآن",
                count = activeNowCount,
                valueColor = SuccessGreen,
                highlighted = activeNowCount > 0,
                modifier = Modifier.weight(1f)
            )

            VerticalDivider(
                modifier = Modifier
                    .height(32.dp)
                    .width(1.dp),
                color = OutlineBorder
            )

            ExamsKpiMetricColumn(
                title = "بانتظار التصحيح",
                count = pendingGradingCount,
                valueColor = if (pendingGradingCount > 0) SecondaryAmber else TextSecondary,
                highlighted = pendingGradingCount > 0,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ExamsKpiMetricColumn(
    title: String,
    count: Int,
    valueColor: Color,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "$count",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            lineHeight = 22.sp
        )
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExamsConsolidatedFilterRow(
    classes: List<ClassRoom>,
    selectedClassId: String,
    onClassSelected: (String) -> Unit,
    statusTabs: List<String>,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    var showClassSheet by remember { mutableStateOf(false) }

    val selectedClassName = remember(selectedClassId, classes) {
        if (selectedClassId.isBlank()) {
            "جميع الفصول"
        } else {
            classes.find { it.id == selectedClassId || it.name == selectedClassId }?.name ?: "فصل محدد"
        }
    }

    if (showClassSheet) {
        ModalBottomSheet(
            onDismissRequest = { showClassSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            containerColor = SurfaceWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "تصفية حسب الفصل",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )

                val allSelected = selectedClassId.isBlank()
                Surface(
                    onClick = {
                        onClassSelected("")
                        showClassSheet = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (allSelected) PrimaryContainerTeal else SurfaceSubtle,
                    border = BorderStroke(1.dp, if (allSelected) PrimaryTeal else OutlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "جميع الفصول",
                            fontWeight = if (allSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (allSelected) PrimaryTeal else TextPrimary
                        )
                        if (allSelected) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = PrimaryTeal, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                classes.forEach { classRoom ->
                    val isSel = selectedClassId == classRoom.id || selectedClassId == classRoom.name
                    Surface(
                        onClick = {
                            onClassSelected(classRoom.id)
                            showClassSheet = false
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSel) PrimaryContainerTeal else SurfaceSubtle,
                        border = BorderStroke(1.dp, if (isSel) PrimaryTeal else OutlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                classRoom.name,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSel) PrimaryTeal else TextPrimary
                            )
                            if (isSel) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = PrimaryTeal, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = { showClassSheet = true },
            shape = RoundedCornerShape(50.dp),
            color = if (selectedClassId.isNotBlank()) PrimaryContainerTeal else SurfaceWhite,
            border = BorderStroke(
                width = 1.dp,
                color = if (selectedClassId.isNotBlank()) PrimaryTeal else OutlineBorder
            ),
            modifier = Modifier
                .height(36.dp)
                .widthIn(max = 155.dp)
                .testTag("dropdown_exam_class_filter")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = null,
                    tint = if (selectedClassId.isNotBlank()) PrimaryTeal else TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = selectedClassName,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selectedClassId.isNotBlank()) PrimaryTeal else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = if (selectedClassId.isNotBlank()) PrimaryTeal else TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(statusTabs.size) { index ->
                val title = statusTabs[index]
                val isSelected = selectedTab == index

                FilterChip(
                    selected = isSelected,
                    onClick = { onTabSelected(index) },
                    label = {
                        Text(
                            text = title,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    shape = RoundedCornerShape(50.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PrimaryTeal,
                        selectedLabelColor = Color.White,
                        containerColor = SurfaceWhite,
                        labelColor = TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = OutlineBorder,
                        selectedBorderColor = PrimaryTeal
                    ),
                    modifier = Modifier.height(36.dp)
                )
            }
        }
    }
}

@Composable
fun ExamCard(
    exam: Exam,
    stats: ExamCardStats,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onCopyAccessCode: (String) -> Unit,
    onStartOralSession: () -> Unit,
    onViewResults: () -> Unit
) {
    var isMenuExpanded by remember { mutableStateOf(false) }

    val isQuranOrOral = exam.isQuranExam || exam.isOralExam
    val contextBadgeColor = if (isQuranOrOral) SecondaryAmber else PrimaryTeal
    val contextBgColor = if (isQuranOrOral) SecondaryContainerAmber else PrimaryContainerTeal
    val contextText = if (isQuranOrOral) "شفوي / قرآن" else "تحريري مدرسي"

    val (statusBg, statusFg, statusText) = when (exam.status) {
        ExamStatus.DRAFT -> Triple(WarningContainer, WarningAmber, "مسودة")
        ExamStatus.CLOSED, ExamStatus.COMPLETED -> Triple(ErrorContainer, ErrorRed, "مغلق")
        ExamStatus.UPCOMING -> Triple(InfoContainer, InfoBlue, "قادم")
        else -> Triple(SuccessContainer, SuccessGreen, "نشط")
    }

    val totalStudents = if (stats.totalStudents > 0) stats.totalStudents else exam.studentsCount
    val submissionCount = stats.submissionCount
    val progressFraction = if (totalStudents > 0) (submissionCount.toFloat() / totalStudents.toFloat()).coerceIn(0f, 1f) else 0f

    PremiumCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("exam_card_${exam.id}"),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = contextBgColor
                    ) {
                        Text(
                            text = contextText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = contextBadgeColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = statusBg
                    ) {
                        Text(
                            text = statusText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { isMenuExpanded = true },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "خيارات الاختبار",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = isMenuExpanded,
                        onDismissRequest = { isMenuExpanded = false },
                        modifier = Modifier.background(SurfaceWhite)
                    ) {
                        DropdownMenuItem(
                            text = { Text("تعديل الاختبار", color = TextPrimary) },
                            leadingIcon = {
                                Icon(Icons.Default.Edit, contentDescription = null, tint = PrimaryTeal)
                            },
                            onClick = {
                                isMenuExpanded = false
                                onEdit()
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("تكرار الاختبار (نسخة)", color = TextPrimary) },
                            leadingIcon = {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = SecondaryAmber)
                            },
                            onClick = {
                                isMenuExpanded = false
                                onDuplicate()
                            }
                        )

                        HorizontalDivider(color = OutlineBorder)

                        DropdownMenuItem(
                            text = { Text("حذف الاختبار", color = ErrorRed) },
                            leadingIcon = {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = ErrorRed)
                            },
                            onClick = {
                                isMenuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = exam.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isQuranOrOral) Icons.Default.MenuBook else Icons.Default.AutoStories,
                        contentDescription = null,
                        tint = PrimaryTeal,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = exam.subject.ifBlank { "عام" },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryTeal
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = exam.classRoom.ifBlank { exam.grade.ifBlank { "جميع الفصول" } },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (exam.accessCode.isNotBlank()) {
                    Surface(
                        onClick = { onCopyAccessCode(exam.accessCode) },
                        shape = RoundedCornerShape(50.dp),
                        color = SurfaceSubtle,
                        border = BorderStroke(1.dp, OutlineBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Key,
                                contentDescription = null,
                                tint = PrimaryTeal,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "رمز: ${exam.accessCode}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "نسخ الرمز",
                                tint = TextSecondary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = SurfaceSubtle,
                        border = BorderStroke(1.dp, OutlineBorder)
                    ) {
                        Text(
                            text = "${exam.durationMinutes} دقيقة",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = SurfaceSubtle,
                        border = BorderStroke(1.dp, OutlineBorder)
                    ) {
                        Text(
                            text = "${exam.effectiveMaxScore} درجة",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = OutlineBorder)
            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (totalStudents > 0) "المشاركون: $submissionCount من $totalStudents طالب" else "المشاركون: $submissionCount طالب",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (submissionCount > 0) SuccessGreen else TextSecondary
                    )

                    if (totalStudents > 0) {
                        Text(
                            text = "${(progressFraction * 100).toInt()}%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (progressFraction >= 0.8f) SuccessGreen else PrimaryTeal
                        )
                    }
                }

                if (totalStudents > 0) {
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50.dp)),
                        color = if (progressFraction >= 0.8f) SuccessGreen else PrimaryTeal,
                        trackColor = SurfaceSubtle
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (stats.pendingGradingCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = WarningContainer,
                        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = WarningAmber,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${stats.pendingGradingCount} بانتظار التصحيح",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = WarningAmber
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (exam.date.isNotBlank()) exam.date else if (exam.startDate.isNotBlank()) exam.startDate else "متاح الآن",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }

                if (isQuranOrOral) {
                    FilledTonalButton(
                        onClick = onStartOralSession,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = SecondaryContainerAmber,
                            contentColor = SecondaryAmber
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.RecordVoiceOver,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "جلسة تقييم شفوي",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    FilledTonalButton(
                        onClick = onViewResults,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = PrimaryContainerTeal,
                            contentColor = PrimaryTeal
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Assessment,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "النتائج والتصحيح",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
