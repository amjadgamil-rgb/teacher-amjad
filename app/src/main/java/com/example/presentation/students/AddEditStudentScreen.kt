package com.example.presentation.students

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.presentation.AppViewModelProvider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditStudentScreen(
    studentId: String? = null,
    onNavigateBack: () -> Unit,
    viewModel: AddEditStudentViewModel = viewModel(factory = AppViewModelProvider)
) {
    LaunchedEffect(studentId) {
        viewModel.loadStudent(studentId)
    }

    val isEditing by viewModel.isEditing.collectAsState()
    val name by viewModel.name.collectAsState()
    val studentNumber by viewModel.studentNumber.collectAsState()
    val email by viewModel.email.collectAsState()
    val phone by viewModel.phone.collectAsState()
    val selectedClassName by viewModel.selectedClassName.collectAsState()
    val availableClasses by viewModel.availableClasses.collectAsState()
    val studentType by viewModel.studentType.collectAsState()
    
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()

    var classDropdownExpanded by remember { mutableStateOf(false) }
    var showSaveConfirmationDialog by remember { mutableStateOf(false) }

    // Confirmation Dialog before saving or updating student data
    if (showSaveConfirmationDialog) {
        AlertDialog(
            onDismissRequest = { showSaveConfirmationDialog = false },
            icon = {
                Icon(
                    imageVector = if (isEditing) Icons.Default.EditNote else Icons.Default.PersonAdd,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = if (isEditing) "تأكيد حفظ تعديلات الطالب" else "تأكيد إضافة الطالب الجديد",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isEditing)
                            "هل أنت متأكد من تطبيق وحفظ التعديلات النهائية على سجل الطالب \"$name\"؟"
                        else
                            "هل تود تأكيد تسجيل وإضافة الطالب الجديد \"$name\" إلى النظام؟",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "• الاسم: $name",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (studentNumber.isNotBlank()) {
                                Text(
                                    text = "• الرقم الأكاديمي: $studentNumber",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Text(
                                text = "• القسم التعليمي: ${if (studentType == "quran") "حلقة ربيعة بن كعب (قرآن كريم)" else "التعليم المدرسي"}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (selectedClassName.isNotBlank()) {
                                Text(
                                    text = "• الفصل الدراسي: $selectedClassName",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSaveConfirmationDialog = false
                        viewModel.saveStudent(onComplete = onNavigateBack)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(
                        text = if (isEditing) "تأكيد وحفظ" else "تأكيد الإضافة",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveConfirmationDialog = false }) {
                    Text("تراجع")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            com.example.ui.components.AppTopBar(
                title = if (isEditing) "تعديل بيانات الطالب" else "إضافة طالب جديد",
                onNavigateBack = onNavigateBack
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Educational Section Selection
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "القسم التعليمي التابع له الطالب",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Quran Circle Card
                            val isQuran = studentType == "quran"
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { viewModel.studentType.value = "quran" },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isQuran) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = androidx.compose.foundation.BorderStroke(
                                    if (isQuran) 1.5.dp else 1.dp,
                                    if (isQuran) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Book,
                                        contentDescription = null,
                                        tint = if (isQuran) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "حلقة ربيعة بن كعب",
                                        fontSize = 12.sp,
                                        fontWeight = if (isQuran) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isQuran) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            // School Card
                            val isSchool = studentType == "school" || studentType.isEmpty()
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { viewModel.studentType.value = "school" },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSchool) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = androidx.compose.foundation.BorderStroke(
                                    if (isSchool) 1.5.dp else 1.dp,
                                    if (isSchool) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.AccountBalance,
                                        contentDescription = null,
                                        tint = if (isSchool) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "التعليم المدرسي",
                                        fontSize = 12.sp,
                                        fontWeight = if (isSchool) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSchool) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { viewModel.name.value = it },
                    label = { Text("اسم الطالب (مطلوب)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                
                OutlinedTextField(
                    value = studentNumber,
                    onValueChange = { viewModel.studentNumber.value = it },
                    label = { Text("رقم الطالب / المعرّف (اختياري)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                // Class Dropdown Selector
                ExposedDropdownMenuBox(
                    expanded = classDropdownExpanded,
                    onExpandedChange = { classDropdownExpanded = !classDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = if (selectedClassName.isNotBlank()) selectedClassName else if (availableClasses.isNotEmpty()) availableClasses.first().name else "لا توجد فصول",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("الفصل الدراسي") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classDropdownExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = classDropdownExpanded,
                        onDismissRequest = { classDropdownExpanded = false }
                    ) {
                        if (availableClasses.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("يرجى إنشاء فصل أولاً من شاشة الفصول") },
                                onClick = { classDropdownExpanded = false }
                            )
                        } else {
                            availableClasses.forEach { cls ->
                                DropdownMenuItem(
                                    text = { Text("${cls.name} (${cls.grade})") },
                                    onClick = {
                                        viewModel.onClassSelected(cls)
                                        classDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { viewModel.email.value = it },
                    label = { Text("البريد الإلكتروني (اختياري)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { viewModel.phone.value = it },
                    label = { Text("رقم الهاتف (اختياري)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Button(
                    onClick = { showSaveConfirmationDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    enabled = !isLoading && name.isNotBlank()
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Text(
                            text = if (isEditing) "حفظ التعديلات" else "إضافة الطالب",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            
            error?.let {
                Snackbar(
                    modifier = Modifier
                        .padding(16.dp)
                        .align(androidx.compose.ui.Alignment.BottomCenter),
                    action = {
                        TextButton(onClick = { viewModel.clearError() }) {
                            Text("إغلاق", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                ) {
                    Text(it)
                }
            }
        }
    }
}

