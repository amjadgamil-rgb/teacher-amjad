package com.example.presentation.exams

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.ExamStatus
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.PremiumCard
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamDetailScreen(
    examId: String,
    onNavigateBack: () -> Unit,
    onEditClick: (String) -> Unit,
    onResultsClick: (String) -> Unit,
    viewModel: ExamDetailViewModel = viewModel(factory = AppViewModelProvider)
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    LaunchedEffect(examId) {
        viewModel.loadExam(examId)
    }

    val exam by viewModel.exam.collectAsState()
    val submissionsCount by viewModel.submissionsCount.collectAsState()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showChangeCodeDialog by remember { mutableStateOf(false) }
    var customCodeInput by remember { mutableStateOf("") }
    var showCopiedBadge by remember { mutableStateOf(false) }

    LaunchedEffect(showCopiedBadge) {
        if (showCopiedBadge) {
            delay(2500)
            showCopiedBadge = false
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("تأكيد الحذف") },
            text = { Text("هل أنت متأكد من حذف هذا الاختبار؟") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.deleteExam(examId)
                    onNavigateBack()
                }) { Text("حذف", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showChangeCodeDialog && exam != null) {
        AlertDialog(
            onDismissRequest = { showChangeCodeDialog = false },
            title = { Text("إدارة رمز دخول الاختبار") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "عند تغيير الرمز، يصبح الرمز القديم غير صالح فورًا ويجب مشاركة الرمز الجديد مع الطلاب.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = customCodeInput,
                        onValueChange = {
                            if (it.length <= 6 && it.all { char -> char.isDigit() }) {
                                customCodeInput = it
                            }
                        },
                        label = { Text("رمز الدخول (6 أرقام)") },
                        placeholder = { Text("مثال: 482731") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Button(
                        onClick = {
                            viewModel.regenerateAccessCode()
                            showChangeCodeDialog = false
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("توليد رمز عشوائي جديد تلقائيًا", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (customCodeInput.length == 6) {
                            viewModel.updateAccessCode(customCodeInput)
                            showChangeCodeDialog = false
                        }
                    },
                    enabled = customCodeInput.length == 6
                ) {
                    Text("حفظ الرمز")
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangeCodeDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            com.example.ui.components.AppTopBar(
                title = "تفاصيل الاختبار",
                onNavigateBack = onNavigateBack
            ) {
                IconButton(onClick = { onEditClick(examId) }) { 
                    Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = MaterialTheme.colorScheme.primary) 
                }
                IconButton(onClick = { showDeleteDialog = true }) { 
                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error) 
                }
            }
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
                Text(text = "${exam!!.subject} • ${exam!!.grade} • شعبة ${exam!!.classRoom}", color = MaterialTheme.colorScheme.onSurfaceVariant)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatBox(modifier = Modifier.weight(1f), label = "الدرجة", value = "${exam!!.maxScore}")
                    StatBox(modifier = Modifier.weight(1f), label = "المدة", value = "${exam!!.durationMinutes} د")
                    val statusText = when(exam!!.status) {
                        ExamStatus.UPCOMING -> "قادم"
                        ExamStatus.PUBLISHED -> "منشور"
                        ExamStatus.DRAFT -> "مسودة"
                        ExamStatus.IN_PROGRESS -> "جارٍ"
                        ExamStatus.COMPLETED -> "منتهي"
                        ExamStatus.CLOSED -> "مغلق"
                    }
                    StatBox(modifier = Modifier.weight(1f), label = "الحالة", value = statusText)
                }

                // ----------------------------------------------------
                // Exam Access Code Card (بطاقة رمز الدخول الاحترافية)
                // ----------------------------------------------------
                PremiumCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("🔑", fontSize = 20.sp)
                                Column {
                                    Text(
                                        text = "رمز دخول الاختبار",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (exam!!.isAccessCodeEnabled) "مشارك مع الطلاب للوصول للاختبار" else "رمز الدخول معطل حاليًا",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            
                            // Toggle Switch for code
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (exam!!.isAccessCodeEnabled) "مفعل" else "معطل",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (exam!!.isAccessCodeEnabled) Color(0xFF10B981) else Color(0xFFEF4444)
                                )
                                Switch(
                                    checked = exam!!.isAccessCodeEnabled,
                                    onCheckedChange = { viewModel.toggleAccessCode(it) },
                                    modifier = Modifier.scale(0.85f)
                                )
                            }
                        }

                        // Code Display Box
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(
                                    1.dp,
                                    if (exam!!.isAccessCodeEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline,
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(vertical = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (exam!!.isAccessCodeEnabled && exam!!.accessCode.isNotBlank()) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = exam!!.accessCode,
                                        style = MaterialTheme.typography.headlineLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    AnimatedVisibility(visible = showCopiedBadge) {
                                        Surface(
                                            color = Color(0xFF16A34A).copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(50.dp),
                                            modifier = Modifier.padding(top = 8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(14.dp))
                                                Text("تم نسخ الرمز بنجاح!", color = Color(0xFF16A34A), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            } else if (!exam!!.isAccessCodeEnabled) {
                                Text(
                                    text = "رمز الدخول معطل (لن يتمكن الطلاب من الدخول عبر الرمز)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = "لا يوجد رمز محدد",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Quick Action Buttons (نسخ الرمز, مشاركة, تغيير)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (exam!!.accessCode.isNotBlank()) {
                                        clipboardManager.setText(AnnotatedString(exam!!.accessCode))
                                        showCopiedBadge = true
                                    }
                                },
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White
                                ),
                                enabled = exam!!.isAccessCodeEnabled && exam!!.accessCode.isNotBlank()
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("نسخ الرمز", fontSize = 12.sp)
                            }

                            Button(
                                onClick = {
                                    if (exam!!.accessCode.isNotBlank()) {
                                        val shareIntent = Intent().apply {
                                            action = Intent.ACTION_SEND
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                """
                                                📚 اختبار: ${exam!!.title}
                                                🔑 رمز الدخول: ${exam!!.accessCode}
                                                ⏱ مدة الاختبار: ${exam!!.durationMinutes} دقيقة
                                                📝 عدد الأسئلة: ${exam!!.totalQuestions}
                                                🎯 الدرجة: ${exam!!.maxScore}
                                                """.trimIndent()
                                            )
                                            type = "text/plain"
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "مشاركة رمز الاختبار"))
                                    }
                                },
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary
                                ),
                                enabled = exam!!.isAccessCodeEnabled && exam!!.accessCode.isNotBlank()
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("مشاركة", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }

                            OutlinedButton(
                                onClick = {
                                    customCodeInput = exam!!.accessCode
                                    showChangeCodeDialog = true
                                },
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تغيير", fontSize = 12.sp)
                            }
                        }

                        // Students Entered / Submissions Count indicator
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.People, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "الطلاب الذين أتموا الاختبار:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "$submissionsCount طالب",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                PremiumCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("التفاصيل والتعليمات", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                        DetailRow("التاريخ", exam!!.date)
                        DetailRow("الوقت", "${exam!!.startTime} - ${exam!!.endTime}")
                        DetailRow("عدد الأسئلة", "${exam!!.totalQuestions}")
                        DetailRow("عدد المحاولات المسموحة", "${exam!!.allowedAttempts}")
                        DetailRow("مراجعة الإجابات", if (exam!!.allowReview) "مفعلة" else "معطلة")
                        DetailRow("الوصف", exam!!.description.ifBlank { "لا يوجد وصف" })
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (exam!!.status) {
                        ExamStatus.DRAFT -> {
                            Button(
                                onClick = { viewModel.changeStatus(ExamStatus.PUBLISHED) },
                                modifier = Modifier.weight(1f).height(56.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text("نشر الاختبار الآن")
                            }
                        }
                        ExamStatus.PUBLISHED -> {
                            OutlinedButton(
                                onClick = { viewModel.changeStatus(ExamStatus.CLOSED) },
                                modifier = Modifier.weight(1f).height(56.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("إغلاق الاختبار")
                            }
                        }
                        ExamStatus.CLOSED, ExamStatus.COMPLETED -> {
                            Button(
                                onClick = { viewModel.changeStatus(ExamStatus.PUBLISHED) },
                                modifier = Modifier.weight(1f).height(56.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("إعادة فتح الاختبار")
                            }
                        }
                        else -> {}
                    }

                    Button(
                        onClick = { onResultsClick(examId) },
                        modifier = Modifier.weight(1f).height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Text("نتائج الاختبار")
                    }
                }
            }
        }
    }
}

@Composable
fun StatBox(modifier: Modifier = Modifier, label: String, value: String) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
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
