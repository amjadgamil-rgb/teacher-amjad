package com.example.presentation.student.exams

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.Exam
import com.example.domain.model.ExamStatus
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.PremiumCard
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentExamsScreen(
    viewModel: StudentExamsViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit,
    onExamClick: (String) -> Unit
) {
    val exams by viewModel.exams.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val isCheckingCode by viewModel.isCheckingCode.collectAsState()
    val codeError by viewModel.codeError.collectAsState()
    val previewExam by viewModel.previewExam.collectAsState()
    val previewTeacherName by viewModel.previewTeacherName.collectAsState()
    val previewRemainingAttempts by viewModel.previewRemainingAttempts.collectAsState()

    var showCodeDialog by remember { mutableStateOf(false) }
    val tabs = listOf("الكل", "لم يبدأ", "متاح", "منتهي")

    // Access Code Entry Dialog
    if (showCodeDialog && previewExam == null) {
        var codeInput by remember { mutableStateOf("") }
        val clipboardManager = LocalClipboardManager.current
        val focusRequester = remember { FocusRequester() }

        LaunchedEffect(Unit) {
            delay(150)
            try { focusRequester.requestFocus() } catch (e: Exception) {}
        }

        AlertDialog(
            onDismissRequest = {
                if (!isCheckingCode) {
                    showCodeDialog = false
                    viewModel.clearError()
                }
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🔑", fontSize = 20.sp)
                    Text("دخول الاختبار عبر الرمز", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "أدخل رمز الاختبار المكون من 6 أرقام والمشارك من قِبل المعلم:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = {
                            if (it.length <= 6 && it.all { ch -> ch.isDigit() }) {
                                codeInput = it
                                if (codeError != null) viewModel.clearError()
                            }
                        },
                        placeholder = { Text("مثال: 482731", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleLarge.copy(
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 6.sp,
                            color = MaterialTheme.colorScheme.primary
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        shape = RoundedCornerShape(12.dp),
                        trailingIcon = {
                            TextButton(
                                onClick = {
                                    val clip = clipboardManager.getText()?.text?.trim() ?: ""
                                    val digitsOnly = clip.filter { it.isDigit() }.take(6)
                                    if (digitsOnly.isNotEmpty()) {
                                        codeInput = digitsOnly
                                        if (codeError != null) viewModel.clearError()
                                    }
                                }
                            ) {
                                Text("لصق", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    )

                    if (codeError != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                Text(
                                    text = codeError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    if (isCheckingCode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("جارٍ التحقق من صلاحية الاختبار...", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.validateAndLoadExamByCode(codeInput)
                    },
                    enabled = codeInput.length == 6 && !isCheckingCode,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("دخول")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCodeDialog = false
                        viewModel.clearError()
                    },
                    enabled = !isCheckingCode
                ) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Pre-start Preview / Confirmation Screen (شاشة تأكيد قبل البدء)
    if (previewExam != null) {
        val exam = previewExam!!
        AlertDialog(
            onDismissRequest = { viewModel.clearPreview() },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("📝", fontSize = 22.sp)
                    Text("تأكيد بدء الاختبار", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = exam.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PreviewItemRow("المادة", exam.subject)
                            PreviewItemRow("المعلم", previewTeacherName)
                            PreviewItemRow("مدة الاختبار", "${exam.durationMinutes} دقيقة")
                            PreviewItemRow("عدد الأسئلة", "${exam.totalQuestions} سؤال")
                            PreviewItemRow("الدرجة الكلية", "${exam.maxScore} درجة")
                            PreviewItemRow("المحاولات المتبقية", "$previewRemainingAttempts من أصل ${exam.allowedAttempts}")
                        }
                    }

                    Surface(
                        color = Color(0xFFF59E0B).copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("⚠️", fontSize = 16.sp)
                            Text(
                                text = "بمجرد الضغط على بدء الاختبار سيبدأ حساب الوقت فورًا ولا يمكن إيقافه مؤقتًا.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFF59E0B),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetId = exam.id
                        viewModel.clearPreview()
                        showCodeDialog = false
                        onExamClick(targetId)
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("بدء الاختبار الآن")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.clearPreview() }) {
                    Text("رجوع")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("اختباراتي") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    FilledTonalButton(
                        onClick = { showCodeDialog = true },
                        shape = RoundedCornerShape(50.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("🔑", fontSize = 14.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("دخول بالرمز", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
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
            // Quick Access Banner
            Surface(
                onClick = { showCodeDialog = true },
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🔑", fontSize = 18.sp)
                        }
                        Column {
                            Text(
                                text = "دخول اختبار عبر الرمز",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "أدخل الرمز المكون من 6 أرقام للوصول المباشر",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary,
                edgePadding = 16.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { viewModel.selectedTab.value = index },
                        text = { Text(title) }
                    )
                }
            }

            if (exams.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("لا توجد اختبارات", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(exams, key = { it.id }) { exam ->
                        StudentExamFullCard(exam = exam, onClick = { onExamClick(exam.id) })
                    }
                }
            }
        }
    }
}

@Composable
fun PreviewItemRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun StudentExamFullCard(exam: Exam, onClick: () -> Unit) {
    PremiumCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = exam.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                val statusColor = when (exam.status) {
                    ExamStatus.UPCOMING -> MaterialTheme.colorScheme.error
                    ExamStatus.PUBLISHED -> MaterialTheme.colorScheme.primary
                    ExamStatus.IN_PROGRESS -> MaterialTheme.colorScheme.tertiary
                    ExamStatus.COMPLETED -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.outline
                }
                val statusText = when (exam.status) {
                    ExamStatus.UPCOMING -> "لم يبدأ"
                    ExamStatus.PUBLISHED -> "متاح"
                    ExamStatus.IN_PROGRESS -> "قيد التنفيذ"
                    ExamStatus.COMPLETED -> "منتهي"
                    else -> "متاح"
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusColor.copy(alpha = 0.1f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(text = statusText, color = statusColor, style = MaterialTheme.typography.labelSmall)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = "المادة: ${exam.subject}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(text = "الدرجة: ${exam.maxScore}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = "المدة: ${exam.durationMinutes} دقيقة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(text = "التاريخ: ${exam.date}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
