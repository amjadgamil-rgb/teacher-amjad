package com.example.presentation.students

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.domain.model.Student
import com.example.domain.section.EducationalSection
import com.example.domain.section.EducationalSectionManager
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.CompactSearchIconButton
import com.example.ui.components.ShimmerListLoading
import com.example.ui.components.StatMetric
import com.example.ui.components.StatisticsCard
import com.example.ui.components.StudentStatusBadge
import com.example.ui.components.rememberHapticPerformer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorRed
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
import com.example.util.ExcelCsvExportImportManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentsScreen(
    viewModel: StudentsViewModel = viewModel(factory = AppViewModelProvider),
    onAddStudentClick: () -> Unit = {},
    onStudentClick: (String) -> Unit = {},
    onProfile360Click: (String) -> Unit = {}
) {
    val students by viewModel.students.collectAsStateWithLifecycle()
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedClass by viewModel.selectedClassFilter.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    val haptic = rememberHapticPerformer()
    val coroutineScope = rememberCoroutineScope()
    var isPullRefreshing by remember { mutableStateOf(false) }

    var isSearchActive by remember { mutableStateOf(false) }
    var studentToDelete by remember { mutableStateOf<Student?>(null) }
    var showExcelToolsSheet by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val context = LocalContext.current

    val csvPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val currentSec = EducationalSectionManager.currentSection.value
            val defaultType = if (currentSec == EducationalSection.QURAN) "quran" else "school"
            val defaultClass = if (defaultType == "quran") "حلقة ربيعة بن كعب الأسلمي" else "المدرسة الحكومية"
            val parsed = ExcelCsvExportImportManager.parseStudentsFromUri(
                context = context,
                uri = uri,
                defaultStudentType = defaultType,
                defaultClassName = defaultClass
            )
            viewModel.importStudentsBatch(parsed) { count ->
                Toast.makeText(
                    context,
                    if (count > 0) "تم استيراد $count طالب بنجاح من ملف Excel/CSV" else "لم يتم العثور على طلاب جدد في الملف",
                    Toast.LENGTH_LONG
                ).show()
            }
            showExcelToolsSheet = false
        }
    }

    // Confirmation Dialog before deleting student
    if (studentToDelete != null) {
        AlertDialog(
            onDismissRequest = { studentToDelete = null },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(20.dp),
            icon = {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = ErrorRed,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "تأكيد حذف الطالب نهائياً",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "هل أنت متأكد من رغبتك في حذف ملف الطالب \"${studentToDelete?.name}\"؟",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ErrorContainer,
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = "تحذير: هذا الإجراء نهائي وسيتم مسح سجلات وبيانات الطالب من النظام.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorRed,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptic.warning()
                        studentToDelete?.let { viewModel.deleteStudent(it.id) }
                        studentToDelete = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White)
                ) {
                    Text("حذف الطالب نهائياً", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { studentToDelete = null },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, OutlineBorder)
                ) {
                    Text("إلغاء وتراجع", color = TextSecondary)
                }
            }
        )
    }

    // Excel / CSV ModalBottomSheet (24dp top corners)
    if (showExcelToolsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showExcelToolsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            containerColor = SurfaceWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SuccessContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.TableView, contentDescription = null, tint = SuccessGreen)
                    }
                    Column {
                        Text(
                            "تصدير واستيراد الكشوفات (Excel / CSV)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            "متوافق مع Excel و Google Sheets بترميز عربي سليم",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                }

                Button(
                    onClick = {
                        ExcelCsvExportImportManager.exportStudentsListCsv(
                            context = context,
                            students = students,
                            sectionTitle = selectedClass
                        )
                        showExcelToolsSheet = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_export_students_csv_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("تصدير قائمة الطلاب الحالية (${students.size} طالب)", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { csvPickerLauncher.launch("*/*") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("pick_import_students_csv_btn"),
                    border = BorderStroke(1.dp, PrimaryTeal),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, tint = PrimaryTeal, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("استيراد طلاب من ملف Excel / CSV", color = PrimaryTeal, fontWeight = FontWeight.Bold)
                }

                TextButton(
                    onClick = { ExcelCsvExportImportManager.exportSampleStudentsTemplateCsv(context) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Description, contentDescription = null, tint = SecondaryAmber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "تحميل نموذج فارغ جاهز للتعبئة (CSV Template)",
                        color = SecondaryAmber,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    val totalStudents = students.size

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundLight)
                .testTag("students_screen")
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Clean White Top Header Surface
                Surface(
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, OutlineBorder),
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AnimatedContent(
                        targetState = isSearchActive,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(220)) + slideInVertically(animationSpec = tween(220)) { -it / 2 })
                                .togetherWith(fadeOut(animationSpec = tween(180)) + slideOutVertically(animationSpec = tween(180)) { -it / 2 })
                        },
                        label = "StudentSearchTransition"
                    ) { active ->
                        if (active) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        isSearchActive = false
                                        viewModel.updateSearchQuery("")
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = SurfaceSubtle,
                                    border = BorderStroke(1.dp, OutlineBorder),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "إغلاق البحث",
                                            tint = PrimaryTeal,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = viewModel::updateSearchQuery,
                                    modifier = Modifier
                                        .weight(1f)
                                        .focusRequester(focusRequester)
                                        .testTag("student_search_input"),
                                    placeholder = {
                                        Text(
                                            "ابحث بالاسم أو الرقم...",
                                            fontSize = 14.sp,
                                            color = TextSecondary
                                        )
                                    },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                                Icon(
                                                    Icons.Default.Clear,
                                                    contentDescription = "مسح البحث",
                                                    tint = TextSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = SurfaceWhite,
                                        unfocusedContainerColor = SurfaceSubtle,
                                        focusedBorderColor = PrimaryTeal,
                                        unfocusedBorderColor = OutlineBorder,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary,
                                        cursorColor = PrimaryTeal
                                    ),
                                    singleLine = true
                                )

                                Surface(
                                    onClick = {
                                        isSearchActive = false
                                        viewModel.updateSearchQuery("")
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = SurfaceSubtle,
                                    border = BorderStroke(1.dp, OutlineBorder),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "إلغاء",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(PrimaryContainerTeal),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.People,
                                            contentDescription = null,
                                            tint = PrimaryTeal,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "إدارة الطلاب",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "سجل بيانات الطلاب وحلقاتهم",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextSecondary
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CompactSearchIconButton(
                                        onClick = { isSearchActive = true },
                                        hasActiveQuery = searchQuery.isNotEmpty(),
                                        contentDescription = "بحث عن طالب",
                                        modifier = Modifier.testTag("student_search_toggle_button")
                                    )

                                    Surface(
                                        onClick = { showExcelToolsSheet = true },
                                        shape = RoundedCornerShape(12.dp),
                                        color = SuccessContainer,
                                        border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .size(40.dp)
                                            .testTag("students_excel_tools_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.TableView,
                                                contentDescription = "تصدير واستيراد Excel",
                                                tint = SuccessGreen,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = onAddStudentClick,
                                        shape = RoundedCornerShape(12.dp),
                                        color = PrimaryTeal,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .testTag("add_student_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.Add,
                                                contentDescription = "إضافة طالب",
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 50dp Capsule Filter Chips Row
                val filterOptions = remember(classes) {
                    listOf("الكل") + classes.map { it.name }.distinct()
                }
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filterOptions, key = { it }, contentType = { "filter_chip" }) { option ->
                        val isSelected = selectedClass == option
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                haptic.tap()
                                viewModel.updateClassFilter(option)
                            },
                            label = {
                                Text(
                                    option,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrimaryTeal,
                                selectedLabelColor = Color.White,
                                containerColor = SurfaceWhite,
                                labelColor = TextSecondary
                            ),
                            shape = RoundedCornerShape(50.dp),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = OutlineBorder,
                                selectedBorderColor = PrimaryTeal
                            )
                        )
                    }
                }

                if (isLoading && students.isEmpty()) {
                    ShimmerListLoading(
                        itemCount = 6,
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                } else if (students.isEmpty() && !isLoading) {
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
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(PrimaryContainerTeal),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = null,
                                        modifier = Modifier.size(34.dp),
                                        tint = PrimaryTeal
                                    )
                                }
                                Text(
                                    text = if (searchQuery.isNotEmpty() || selectedClass != "الكل") "لا توجد نتائج مطابقة للبحث أو الفلتر" else "لا يوجد طلاب مسجلين حالياً",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                if (searchQuery.isNotEmpty() || selectedClass != "الكل") {
                                    OutlinedButton(
                                        onClick = { viewModel.resetFilter() },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, PrimaryTeal)
                                    ) {
                                        Text("إعادة ضبط البحث والفلتر", color = PrimaryTeal, fontWeight = FontWeight.SemiBold)
                                    }
                                } else {
                                    Text(
                                        "اضغط على زر (+) بالأعلى لإضافة طالب جديد إلى أحد الفصول",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    PullToRefreshBox(
                        isRefreshing = isPullRefreshing || isLoading,
                        onRefresh = {
                            haptic.tap()
                            isPullRefreshing = true
                            if (com.example.presentation.AppContainer.isInitialized) {
                                com.example.presentation.AppContainer.syncManager.triggerSync()
                            }
                            coroutineScope.launch {
                                delay(750)
                                isPullRefreshing = false
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f)
                    ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "students_stats_header") {
                            StatisticsCard(
                                title = "إحصائيات الطلاب الحالية",
                                icon = Icons.Default.Analytics,
                                badgeText = if (selectedClass == "الكل") "جميع الفصول" else selectedClass,
                                badgeColor = PrimaryTeal,
                                metrics = listOf(
                                    StatMetric(
                                        label = "إجمالي الطلاب",
                                        value = "$totalStudents",
                                        color = TextPrimary
                                    ),
                                    StatMetric(
                                        label = "حلقة القرآن",
                                        value = "${students.count { it.isQuranStudent }}",
                                        color = PrimaryTeal
                                    ),
                                    StatMetric(
                                        label = "المدرسة",
                                        value = "${students.count { it.isSchoolStudent }}",
                                        color = SecondaryAmber
                                    )
                                )
                            )
                        }

                        itemsIndexed(
                            students,
                            key = { _, student -> student.id },
                            contentType = { _, _ -> "student_card" }
                        ) { index, student ->
                            StudentCard(
                                student = student,
                                index = index + 1,
                                onClick = { onStudentClick(student.id) },
                                onProfile360Click = { onProfile360Click(student.id) },
                                onDeleteClick = { studentToDelete = student }
                            )
                        }
                    }
                    }
                }
            }

            error?.let {
                Snackbar(
                    modifier = Modifier
                        .padding(16.dp)
                        .align(Alignment.BottomCenter),
                    containerColor = TextPrimary,
                    contentColor = Color.White,
                    action = {
                        TextButton(onClick = { viewModel.clearError() }) {
                            Text("إغلاق", color = PrimaryContainerTeal, fontWeight = FontWeight.Bold)
                        }
                    }
                ) {
                    Text(it)
                }
            }
        }
    }
}

@Composable
fun StudentCard(
    student: Student,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    index: Int? = null,
    onProfile360Click: (() -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null
) {
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("student_card_${student.id}"),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        shadowElevation = 0.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Avatar Container
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (student.isQuranStudent) PrimaryContainerTeal else SecondaryContainerAmber)
                    .border(
                        1.dp,
                        if (student.isQuranStudent) PrimaryTeal.copy(alpha = 0.35f) else SecondaryAmber.copy(alpha = 0.35f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                val avatarTint = if (student.isQuranStudent) PrimaryTeal else SecondaryAmber
                if (!student.avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(student.avatarUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = student.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                } else if (index != null) {
                    Text(
                        text = "$index",
                        color = avatarTint,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                } else {
                    Text(
                        text = student.name.take(1),
                        color = avatarTint,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }

            // Student Info Column
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = student.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (student.studentNumber.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = SurfaceSubtle,
                            border = BorderStroke(1.dp, OutlineBorder)
                        ) {
                            Text(
                                text = "#${student.studentNumber}",
                                color = PrimaryTeal,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (student.isQuranStudent) "حلقة ربيعة بن كعب" else "المدرسة الحكومية",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "•",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    StudentStatusBadge(
                        status = student.status,
                        modifier = Modifier.wrapContentSize()
                    )
                }
            }

            // Actions
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = { onProfile360Click?.invoke() },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "تعديل",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (onDeleteClick != null) {
                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "المزيد",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier.background(SurfaceWhite)
                        ) {
                            DropdownMenuItem(
                                text = { Text("تعديل البيانات", color = TextPrimary) },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = PrimaryTeal) },
                                onClick = {
                                    showMenu = false
                                    onProfile360Click?.invoke()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("حذف الطالب", color = ErrorRed) },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = ErrorRed) },
                                onClick = {
                                    showMenu = false
                                    onDeleteClick()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
