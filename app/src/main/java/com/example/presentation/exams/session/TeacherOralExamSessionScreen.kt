package com.example.presentation.exams.session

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.domain.model.*
import com.example.domain.util.ExamAnswerEvaluator
import com.example.presentation.AppViewModelProvider
import java.util.Locale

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
private val SubtleSurfaceLight: Color get() = SurfaceSubtle
private val CardBorderDark: Color get() = OutlineBorder
private val TextPrimaryDark: Color get() = TextPrimary
private val TextSecondaryMuted: Color get() = TextSecondary
private val NeonTeal: Color get() = PrimaryTeal
private val GoldAccent: Color get() = SecondaryAmber
private val SuccessGreen: Color get() = ThemeSuccessGreen
private val ErrorRed: Color get() = ThemeErrorRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherOralExamSessionScreen(
    examId: String,
    studentId: String? = null,
    onNavigateBack: () -> Unit,
    onNavigateToResultReport: (String) -> Unit = {},
    viewModel: TeacherOralExamSessionViewModel = viewModel(factory = AppViewModelProvider)
) {
    LaunchedEffect(examId, studentId) {
        viewModel.initializeSession(examId, studentId)
    }

    val exam by viewModel.exam.collectAsState()
    val questions by viewModel.questions.collectAsState()
    val currentIndex by viewModel.currentQuestionIndex.collectAsState()
    val filteredStudents by viewModel.filteredStudents.collectAsState()
    val selectedStudent by viewModel.selectedStudent.collectAsState()
    val studentAnswers by viewModel.studentAnswers.collectAsState()
    val questionScores by viewModel.questionScores.collectAsState()
    val questionNotes by viewModel.questionNotes.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val timerSeconds by viewModel.sessionTimerSeconds.collectAsState()
    val sessionCode by viewModel.sessionCode.collectAsState()
    val showFinishDialog by viewModel.showFinishSummaryDialog.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val maxScore by viewModel.maxScore.collectAsState()
    val liveScore by viewModel.liveCalculatedScore.collectAsState()
    val livePercentage by viewModel.livePercentage.collectAsState()
    val livePerfLevel by viewModel.livePerformanceLevel.collectAsState()
    val mistakeCounts by viewModel.mistakeCounts.collectAsState()
    val overallNotes by viewModel.overallTeacherNotes.collectAsState()

    val targetSurah by viewModel.targetSurahName.collectAsState()
    val fromAyah by viewModel.targetFromAyah.collectAsState()
    val toAyah by viewModel.targetToAyah.collectAsState()

    var showStudentPickerSheet by remember { mutableStateOf(false) }
    var showExitConfirmDialog by remember { mutableStateOf(false) }
    var studentSearchQuery by remember { mutableStateOf("") }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    val formattedTime = remember(timerSeconds) {
        val minutes = timerSeconds / 60
        val seconds = timerSeconds % 60
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    // Exit Confirm Dialog
    if (showExitConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showExitConfirmDialog = false },
            title = { Text("مغادرة جلسة الاختبار الشفهي", fontWeight = FontWeight.Bold) },
            text = { Text("هل أنت متأكد من الخروج؟ لم يتم حفظ النتيجة والتقييم بعد.") },
            confirmButton = {
                Button(
                    onClick = {
                        showExitConfirmDialog = false
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                ) {
                    Text("خروج دون حفظ", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showExitConfirmDialog = false }) {
                    Text("متابعة الجلسة")
                }
            }
        )
    }

    // Finish Summary Modal Dialog
    if (showFinishDialog && selectedStudent != null && exam != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissFinishSummary() },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen)
                    Text("اعتماد نتيجة الجلسة الشفهية", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Student Card
                    Surface(
                        color = SubtleSurfaceLight,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, CardBorderDark)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedStudent!!.name,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimaryDark,
                                    fontSize = 16.sp
                                )
                                if (sessionCode.isNotBlank()) {
                                    Surface(
                                        color = GoldAccent.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(50.dp),
                                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f))
                                    ) {
                                        Text(
                                            text = "جلسة $sessionCode",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = GoldAccent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${selectedStudent!!.grade} • ${selectedStudent!!.sectionDisplayName}",
                                color = TextSecondaryMuted,
                                fontSize = 12.sp
                            )
                        }
                    }

                    // Score Summary Box
                    val levelColor = when (livePerfLevel) {
                        PerformanceLevel.EXCELLENT -> SuccessGreen
                        PerformanceLevel.VERY_GOOD -> NeonTeal
                        PerformanceLevel.GOOD -> GoldAccent
                        PerformanceLevel.ACCEPTABLE -> Color(0xFFF97316)
                        PerformanceLevel.NEEDS_FOLLOW_UP -> ErrorRed
                    }

                    Surface(
                        color = levelColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, levelColor.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = levelColor.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, levelColor)
                            ) {
                                Text(
                                    text = "التقدير: ${livePerfLevel.displayName}",
                                    fontWeight = FontWeight.Bold,
                                    color = levelColor,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = String.format(Locale.US, "%.1f / %d", liveScore, maxScore),
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black,
                                color = TextPrimaryDark
                            )
                            Text(
                                text = String.format(Locale.US, "النسبة المئوية: %.1f%%", livePercentage),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = levelColor
                            )
                            Text(
                                text = "إجمالي الأخطاء المسجلة: ${mistakeCounts.totalMistakes} • المدة: $formattedTime",
                                fontSize = 11.sp,
                                color = TextSecondaryMuted
                            )
                        }
                    }

                    // Overall Teacher Notes
                    OutlinedTextField(
                        value = overallNotes,
                        onValueChange = { viewModel.overallTeacherNotes.value = it },
                        label = { Text("ملاحظات المعلم وتوجيهاته للطالب") },
                        placeholder = { Text("أدخل ملاحظات حول الحفظ، التجويد، أو الأداء الشفهي...") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveAndCompleteSession { submissionId ->
                            onNavigateToResultReport(submissionId)
                        }
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text("تأكيد وحفظ النتيجة", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissFinishSummary() }) {
                    Text("إلغاء", color = TextSecondaryMuted)
                }
            }
        )
    }

    // Student Selection Bottom Sheet
    if (showStudentPickerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showStudentPickerSheet = false },
            containerColor = CardSurfaceDark,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .heightIn(max = 500.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "اختر الطالب لجلسة التسميع / الاختبار",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = TextPrimaryDark
                    )
                    IconButton(onClick = { showStudentPickerSheet = false }) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = TextPrimaryDark)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = studentSearchQuery,
                    onValueChange = { studentSearchQuery = it },
                    placeholder = { Text("بحث عن اسم الطالب أو الفصل...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SubtleSurfaceLight,
                        unfocusedContainerColor = SubtleSurfaceLight,
                        focusedTextColor = TextPrimaryDark,
                        unfocusedTextColor = TextPrimaryDark,
                        focusedBorderColor = NeonTeal,
                        unfocusedBorderColor = CardBorderDark
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                val displayedStudents = remember(filteredStudents, studentSearchQuery) {
                    if (studentSearchQuery.isBlank()) filteredStudents
                    else filteredStudents.filter {
                        it.name.contains(studentSearchQuery, ignoreCase = true) ||
                        it.grade.contains(studentSearchQuery, ignoreCase = true) ||
                        it.classRoom.contains(studentSearchQuery, ignoreCase = true)
                    }
                }

                if (displayedStudents.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("لا يوجد طلاب مطابقون للبحث", color = TextSecondaryMuted)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(displayedStudents, key = { it.id }) { st ->
                            val isSelected = selectedStudent?.id == st.id
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.selectStudent(st)
                                        showStudentPickerSheet = false
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) NeonTeal.copy(alpha = 0.2f) else CardSurfaceDark,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) NeonTeal else CardBorderDark
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (!st.avatarUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(LocalContext.current)
                                                .data(st.avatarUrl)
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = st.name,
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(if (st.isQuranStudent) GoldAccent.copy(alpha = 0.2f) else NeonTeal.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (st.isQuranStudent) "🕌" else "👨‍🎓",
                                                fontSize = 20.sp
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = st.name,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimaryDark,
                                            fontSize = 15.sp
                                        )
                                        Text(
                                            text = "${st.grade} • ${st.sectionDisplayName}",
                                            color = TextSecondaryMuted,
                                            fontSize = 12.sp
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonTeal)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "جلسة اختبار شفهي وتقييم مباشر",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimaryDark
                            )
                            exam?.let { ex ->
                                Text(
                                    text = "${ex.sectionBadge} • ${ex.title}",
                                    fontSize = 12.sp,
                                    color = TextSecondaryMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { showExitConfirmDialog = true }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "خروج",
                                tint = TextPrimaryDark
                            )
                        }
                    },
                    actions = {
                        if (sessionCode.isNotBlank()) {
                            Surface(
                                color = CardSurfaceDark,
                                shape = RoundedCornerShape(50.dp),
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "رمز:",
                                        fontSize = 11.sp,
                                        color = TextSecondaryMuted
                                    )
                                    Text(
                                        text = sessionCode,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldAccent
                                    )
                                }
                            }
                        }
                        // Live Stopwatch Chip
                        Surface(
                            color = CardSurfaceDark,
                            shape = RoundedCornerShape(50.dp),
                            border = BorderStroke(1.dp, NeonTeal.copy(alpha = 0.5f)),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Timer, contentDescription = null, tint = NeonTeal, modifier = Modifier.size(16.dp))
                                Text(
                                    text = formattedTime,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonTeal
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = CardSurfaceDark)
                )
            },
            bottomBar = {
                Surface(
                    color = CardSurfaceDark,
                    border = BorderStroke(1.dp, CardBorderDark)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (questions.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { viewModel.previousQuestion() },
                                enabled = currentIndex > 0,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("السابق")
                            }

                            if (currentIndex < questions.size - 1) {
                                Button(
                                    onClick = { viewModel.nextQuestion() },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonTeal),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("السؤال التالي", color = Color.White, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        // Finish & Submit Button
                        Button(
                            onClick = { viewModel.promptFinishSummary() },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                            modifier = Modifier
                                .weight(if (questions.isNotEmpty()) 1.3f else 1f)
                                .testTag("finish_oral_session_button")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إنهاء واعتماد النتيجة", color = Color.White, fontWeight = FontWeight.Black)
                        }
                    }
                }
            },
            containerColor = DarkNavyBg
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Header: Student Selection & Exam Targets
                Surface(
                    color = CardSurfaceDark,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CardBorderDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (selectedStudent != null) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (!selectedStudent!!.avatarUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(LocalContext.current)
                                                .data(selectedStudent!!.avatarUrl)
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = selectedStudent!!.name,
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(if (selectedStudent!!.isQuranStudent) GoldAccent.copy(alpha = 0.2f) else NeonTeal.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (selectedStudent!!.isQuranStudent) "🕌" else "👨‍🎓",
                                                fontSize = 18.sp
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = selectedStudent!!.name,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimaryDark,
                                            fontSize = 15.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${selectedStudent!!.grade} • ${selectedStudent!!.sectionDisplayName}",
                                            color = TextSecondaryMuted,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.PersonSearch, contentDescription = null, tint = GoldAccent)
                                    Text(
                                        text = "اضغط لاختيار طالب لبدء الجلسة",
                                        color = GoldAccent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { showStudentPickerSheet = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text(
                                    text = if (selectedStudent != null) "تغيير الطالب" else "اختيار طالب",
                                    fontSize = 12.sp,
                                    color = NeonTeal
                                )
                            }
                        }

                        // Surah / Verses / Topics Header Details
                        Surface(
                            color = SubtleSurfaceLight,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorderDark),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.AutoStories, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = if (targetSurah.isNotBlank()) "الموضع: $targetSurah" else "مقرر الاختبار الشفهي",
                                        color = TextPrimaryDark,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = "الآيات: من $fromAyah إلى $toAyah",
                                    color = TextSecondaryMuted,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                // 2. Live Score Indicator & Performance Level Badge
                val levelColor = when (livePerfLevel) {
                    PerformanceLevel.EXCELLENT -> SuccessGreen
                    PerformanceLevel.VERY_GOOD -> NeonTeal
                    PerformanceLevel.GOOD -> GoldAccent
                    PerformanceLevel.ACCEPTABLE -> Color(0xFFF97316)
                    PerformanceLevel.NEEDS_FOLLOW_UP -> ErrorRed
                }

                Surface(
                    color = CardSurfaceDark,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, levelColor.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("الدرجة الحالية المباشرة:", fontSize = 12.sp, color = TextSecondaryMuted)
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.1f", liveScore),
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Black,
                                    color = TextPrimaryDark
                                )
                                Text(
                                    text = "/ $maxScore",
                                    fontSize = 16.sp,
                                    color = TextSecondaryMuted,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }
                            Text(
                                text = String.format(Locale.US, "النسبة: %.1f%%", livePercentage),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = levelColor
                            )
                        }

                        // Live Badge
                        Surface(
                            color = levelColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, levelColor)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text("التقدير الفوري", fontSize = 10.sp, color = TextSecondaryMuted)
                                Text(
                                    text = livePerfLevel.displayName,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    color = levelColor
                                )
                            }
                        }
                    }
                }

                // 3. Interactive Error Counter Grid (+ / -)
                Surface(
                    color = CardSurfaceDark,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CardBorderDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                Icon(Icons.Default.Tune, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                                Text("شبكة رصد الأخطاء الفورية (حسم تلقائي)", fontWeight = FontWeight.Bold, color = TextPrimaryDark, fontSize = 15.sp)
                            }
                            if (mistakeCounts.totalMistakes > 0) {
                                TextButton(
                                    onClick = { viewModel.resetMistakes() },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("تصفير الأخطاء", color = ErrorRed, fontSize = 12.sp)
                                }
                            }
                        }

                        // Mistakes items
                        OralExamMistakeType.values().forEach { mistakeType ->
                            val count = when (mistakeType) {
                                OralExamMistakeType.MEMORIZATION -> mistakeCounts.memorization
                                OralExamMistakeType.PROMPTING -> mistakeCounts.prompting
                                OralExamMistakeType.TAJWEED -> mistakeCounts.tajweed
                                OralExamMistakeType.TASHKEEL -> mistakeCounts.tashkeel
                                OralExamMistakeType.WAQF -> mistakeCounts.waqf
                            }

                            Surface(
                                color = SubtleSurfaceLight,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (count > 0) ErrorRed.copy(alpha = 0.5f) else CardBorderDark
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(mistakeType.iconEmoji, fontSize = 18.sp)
                                        Column {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = mistakeType.title,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TextPrimaryDark
                                                )
                                                Text(
                                                    text = "(-${mistakeType.defaultPenalty} د)",
                                                    fontSize = 11.sp,
                                                    color = ErrorRed
                                                )
                                            }
                                            Text(
                                                text = mistakeType.subtitle,
                                                fontSize = 11.sp,
                                                color = TextSecondaryMuted
                                            )
                                        }
                                    }

                                    // Counter Controls
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilledIconButton(
                                            onClick = { viewModel.decrementMistake(mistakeType) },
                                            enabled = count > 0,
                                            colors = IconButtonDefaults.filledIconButtonColors(
                                                containerColor = CardBorderDark,
                                                disabledContainerColor = SubtleSurfaceLight
                                            ),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Default.Remove, contentDescription = "إنقاص", tint = TextPrimaryDark, modifier = Modifier.size(16.dp))
                                        }

                                        Text(
                                            text = "$count",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Black,
                                            color = if (count > 0) ErrorRed else TextPrimaryDark,
                                            modifier = Modifier.widthIn(min = 20.dp),
                                            textAlign = TextAlign.Center
                                        )

                                        FilledIconButton(
                                            onClick = { viewModel.incrementMistake(mistakeType) },
                                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = ErrorRed),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "زيادة خطأ", tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Questions Section (if available in this oral exam)
                if (questions.isNotEmpty()) {
                    Surface(
                        color = CardSurfaceDark,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, CardBorderDark),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "أسئلة الاختبار الشفهي (${currentIndex + 1} من ${questions.size})",
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimaryDark,
                                    fontSize = 15.sp
                                )
                            }

                            // Dots bar
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                itemsIndexed(questions) { idx, q ->
                                    val isCurrent = idx == currentIndex
                                    val hasAns = studentAnswers.containsKey(q.id)
                                    val pts = questionScores[q.id] ?: 0
                                    val dotColor = when {
                                        isCurrent -> NeonTeal
                                        hasAns && pts > 0 -> SuccessGreen
                                        hasAns && pts == 0 -> ErrorRed
                                        else -> TextSecondaryMuted
                                    }

                                    Surface(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clickable { viewModel.goToQuestion(idx) },
                                        shape = CircleShape,
                                        color = if (isCurrent) NeonTeal else dotColor.copy(alpha = 0.14f),
                                        border = BorderStroke(1.5.dp, dotColor)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "${idx + 1}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isCurrent) Color.White else dotColor
                                            )
                                        }
                                    }
                                }
                            }

                            val currentQuestion = questions.getOrNull(currentIndex)
                            if (currentQuestion != null) {
                                val currentAns = studentAnswers[currentQuestion.id] ?: ""
                                val currentScore = questionScores[currentQuestion.id] ?: 0

                                Surface(
                                    color = SubtleSurfaceLight,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, CardBorderDark),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = currentQuestion.text,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimaryDark,
                                            lineHeight = 24.sp
                                        )

                                        // Quick Scoring Buttons for this Question
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = { viewModel.markCorrect(currentQuestion.id) },
                                                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("إجابة صحيحة (${currentQuestion.points})", fontSize = 12.sp)
                                            }

                                            OutlinedButton(
                                                onClick = { viewModel.markWrong(currentQuestion.id) },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                                                border = BorderStroke(1.dp, ErrorRed),
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("إجابة خاطئة (0)", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Quick Teacher Feedback Text Box & Preset Chips
                Surface(
                    color = CardSurfaceDark,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CardBorderDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.RateReview, contentDescription = null, tint = NeonTeal, modifier = Modifier.size(18.dp))
                            Text("توجيهات وملاحظات المعلم السريعة", fontWeight = FontWeight.Bold, color = TextPrimaryDark, fontSize = 15.sp)
                        }

                        // Preset Quick Chips
                        val presetChips = listOf(
                            "حفظ متقن ومبارك",
                            "انتبه لأحكام النون الساكنة",
                            "مراجعة مطلوبة للمقرر",
                            "أداء رائع ومتميز",
                            "مراعاة الوقف والابتداء",
                            "ترديد ممتاز للمخارج"
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(presetChips) { chipText ->
                                Surface(
                                    modifier = Modifier.clickable { viewModel.appendQuickFeedback(chipText) },
                                    shape = RoundedCornerShape(50.dp),
                                    color = NeonTeal.copy(alpha = 0.1f),
                                    border = BorderStroke(1.dp, NeonTeal.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = "+ $chipText",
                                        color = NeonTeal,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = overallNotes,
                            onValueChange = { viewModel.overallTeacherNotes.value = it },
                            placeholder = { Text("اكتب أي توجيه أو ملاحظة شفهية للطالب هنا...") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = SubtleSurfaceLight,
                                unfocusedContainerColor = SubtleSurfaceLight,
                                focusedTextColor = TextPrimaryDark,
                                unfocusedTextColor = TextPrimaryDark,
                                focusedBorderColor = NeonTeal,
                                unfocusedBorderColor = CardBorderDark
                            )
                        )
                    }
                }
            }
        }
    }
}
