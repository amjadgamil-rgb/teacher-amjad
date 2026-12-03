package com.example.presentation.student.exams

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.ExamStatus
import com.example.domain.model.ExamSubmissionStatus
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.PremiumCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentExamDetailScreen(
    examId: String,
    viewModel: StudentExamDetailViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit,
    onStartExam: (String) -> Unit,
    onViewResult: (String) -> Unit
) {
    LaunchedEffect(examId) {
        viewModel.loadExamData(examId)
    }

    val exam by viewModel.exam.collectAsState()
    val submission by viewModel.submission.collectAsState()
    
    var showStartDialog by remember { mutableStateOf(false) }
    var showCodeDialog by remember { mutableStateOf(false) }
    var enteredCode by remember { mutableStateOf("") }
    var codeError by remember { mutableStateOf<String?>(null) }
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current

    if (showCodeDialog) {
        AlertDialog(
            onDismissRequest = {
                showCodeDialog = false
                codeError = null
                enteredCode = ""
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🔑", fontSize = 20.sp)
                    Text("رمز دخول الاختبار", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "يتطلب هذا الاختبار إدخال رمز الدخول المكون من 6 أرقام والمشارك من قِبل المعلم:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = enteredCode,
                        onValueChange = {
                            if (it.length <= 6 && it.all { ch -> ch.isDigit() }) {
                                enteredCode = it
                                codeError = null
                            }
                        },
                        placeholder = { Text("مثال: 482731") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleLarge.copy(
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 6.sp,
                            color = MaterialTheme.colorScheme.primary
                        ),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        trailingIcon = {
                            TextButton(
                                onClick = {
                                    val clip = clipboardManager.getText()?.text?.trim() ?: ""
                                    val digitsOnly = clip.filter { it.isDigit() }.take(6)
                                    if (digitsOnly.isNotEmpty()) {
                                        enteredCode = digitsOnly
                                        codeError = null
                                    }
                                }
                            ) {
                                Text("لصق", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    )

                    if (codeError != null) {
                        Text(
                            text = codeError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val currentExam = exam
                        if (currentExam != null) {
                            if (enteredCode.trim() == currentExam.accessCode.trim()) {
                                showCodeDialog = false
                                codeError = null
                                enteredCode = ""
                                onStartExam(examId)
                            } else {
                                codeError = "رمز الاختبار غير صحيح"
                            }
                        }
                    },
                    enabled = enteredCode.length == 6,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("تأكيد وبدء")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCodeDialog = false
                        codeError = null
                        enteredCode = ""
                    }
                ) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (showStartDialog) {
        AlertDialog(
            onDismissRequest = { showStartDialog = false },
            title = { Text("بدء الاختبار") },
            text = { Text("هل أنت مستعد لبدء الاختبار؟ سيبدأ المؤقت فور دخولك ولن تتمكن من إيقافه.") },
            confirmButton = {
                Button(onClick = {
                    showStartDialog = false
                    onStartExam(examId)
                }) { Text("بدء الاختبار") }
            },
            dismissButton = {
                TextButton(onClick = { showStartDialog = false }) { Text("إلغاء") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تفاصيل الاختبار") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع") }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        if (exam == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(text = exam!!.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                Text(text = "المادة: ${exam!!.subject}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                
                if (exam!!.description.isNotBlank()) {
                    Text(text = exam!!.description, color = MaterialTheme.colorScheme.onSurface)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StudentStatBox(modifier = Modifier.weight(1f), label = "الأسئلة", value = "${exam!!.totalQuestions}")
                    StudentStatBox(modifier = Modifier.weight(1f), label = "الدرجة", value = "${exam!!.maxScore}")
                    StudentStatBox(modifier = Modifier.weight(1f), label = "المدة", value = "${exam!!.durationMinutes} د")
                }

                PremiumCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DetailRow("التاريخ", exam!!.date)
                        DetailRow("موعد البداية", exam!!.startTime)
                        DetailRow("موعد النهاية", exam!!.endTime)
                        DetailRow("المحاولات المسموحة", "${exam!!.allowedAttempts}")
                        
                        val attemptsDone = submission?.attempts ?: 0
                        DetailRow("المحاولات المستخدمة", "$attemptsDone")

                        if (exam!!.isAccessCodeEnabled) {
                            DetailRow("دخول بالرمز", "مطلوب رمز دخول 🔑")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                val attemptsDone = submission?.attempts ?: 0
                val canTakeExam = exam!!.status == ExamStatus.PUBLISHED && attemptsDone < exam!!.allowedAttempts

                if (submission?.status == ExamSubmissionStatus.COMPLETED) {
                    val isPending = submission?.needsGrading == true || submission?.gradingStatus == "NEEDS_GRADING"
                    Button(
                        onClick = { onViewResult(examId) },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isPending) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
                        )
                    ) {
                        Text(if (isPending) "عرض النتيجة (بانتظار التصحيح ⏳)" else "عرض النتيجة")
                    }
                }

                if (canTakeExam) {
                    val needsAccessCode = exam!!.isAccessCodeEnabled && exam!!.accessCode.isNotBlank()
                    Button(
                        onClick = {
                            if (needsAccessCode) {
                                showCodeDialog = true
                            } else {
                                showStartDialog = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("بدء الاختبار")
                    }
                } else if (exam!!.status == ExamStatus.UPCOMING) {
                    Button(
                        onClick = { },
                        enabled = false,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("الاختبار لم يبدأ بعد")
                    }
                } else if (attemptsDone >= exam!!.allowedAttempts) {
                    Button(
                        onClick = { },
                        enabled = false,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("لقد استنفدت عدد المحاولات المسموحة")
                    }
                }
            }
        }
    }
}

@Composable
fun StudentStatBox(modifier: Modifier = Modifier, label: String, value: String) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
    }
}
