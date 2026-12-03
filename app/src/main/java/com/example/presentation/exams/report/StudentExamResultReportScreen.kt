package com.example.presentation.exams.report

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.domain.model.Exam
import com.example.domain.model.ExamSubmission
import com.example.domain.model.InstitutionSettings
import com.example.domain.model.Question
import com.example.domain.model.QuestionType
import com.example.domain.model.Student
import com.example.presentation.AppViewModelProvider
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import com.example.ui.theme.*

// Reactive Clean Material 3 + Bento UI Color Tokens (auto-switch Dark [default] & Light)
private val DarkBgColor: Color get() = BackgroundLight
private val DarkPanelColor: Color get() = SurfaceWhite
private val DarkElevatedColor: Color get() = SurfaceSubtle
private val GoldAccentColor: Color get() = SecondaryAmber
private val TealAccentColor: Color get() = PrimaryTeal
private val DarkBorderColor: Color get() = OutlineBorder
private val TextWhiteColor: Color get() = TextPrimary
private val TextLightColor: Color get() = TextPrimary
private val TextMutedColor: Color get() = TextSecondary

private val CorrectGreen: Color get() = SuccessGreen
private val CorrectGreenBg: Color get() = SuccessContainer
private val WrongRed: Color get() = ErrorRed
private val WrongRedBg: Color get() = ErrorContainer
private val UnansweredAmber: Color get() = WarningAmber
private val UnansweredAmberBg: Color get() = WarningContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentExamResultReportScreen(
    examId: String,
    submissionId: String,
    onNavigateBack: () -> Unit,
    viewModel: TeacherExamResultReportViewModel = viewModel(factory = AppViewModelProvider)
) {
    val context = LocalContext.current

    LaunchedEffect(examId, submissionId) {
        viewModel.loadData(examId, submissionId)
    }

    val exam by viewModel.exam.collectAsState()
    val submission by viewModel.submission.collectAsState()
    val student by viewModel.student.collectAsState()
    val questions by viewModel.questions.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val teacherNotes by viewModel.teacherNotes.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    LaunchedEffect(successMessage) {
        successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        containerColor = DarkBgColor,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkPanelColor,
                    titleContentColor = TextWhiteColor,
                    navigationIconContentColor = TextWhiteColor,
                    actionIconContentColor = GoldAccentColor
                ),
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "تقرير نتيجة الاختبار",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextWhiteColor
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = GoldAccentColor.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(0.5.dp, GoldAccentColor.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "رسمي",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldAccentColor,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = exam?.title ?: "الاختبار",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMutedColor,
                            maxLines = 1
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع"
                        )
                    }
                },
                actions = {
                    if (submission != null && exam != null) {
                        IconButton(
                            onClick = { viewModel.generateAndSavePdf(context) },
                            enabled = !isGenerating
                        ) {
                            Icon(
                                Icons.Default.Download,
                                contentDescription = "حفظ PDF",
                                tint = GoldAccentColor
                            )
                        }
                        IconButton(
                            onClick = { viewModel.sharePdf(context) },
                            enabled = !isGenerating
                        ) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = "مشاركة النتيجة",
                                tint = TealAccentColor
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (submission != null && exam != null) {
                Surface(
                    color = DarkPanelColor,
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp,
                    border = BorderStroke(0.5.dp, DarkBorderColor)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.generateAndSavePdf(context) },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = GoldAccentColor
                            ),
                            border = BorderStroke(1.5.dp, GoldAccentColor),
                            enabled = !isGenerating
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = GoldAccentColor
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(
                                    Icons.Default.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = "حفظ PDF",
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = { viewModel.sharePdf(context) },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TealAccentColor,
                                contentColor = Color.White
                            ),
                            enabled = !isGenerating
                        ) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "مشاركة النتيجة",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBgColor)
                .padding(padding)
        ) {
            when {
                isLoading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = GoldAccentColor)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "جاري إعداد تقرير نتيجة الطالب الأكاديمي...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextLightColor
                        )
                    }
                }
                submission == null || exam == null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = WrongRed,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "لم يتم العثور على نتيجة الطالب",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextWhiteColor
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "تأكد من تسليم الطالب للاختبار بشكل صحيح.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMutedColor,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                else -> {
                    DarkAcademicReportPreview(
                        exam = exam!!,
                        submission = submission!!,
                        student = student,
                        questions = questions,
                        settings = settings,
                        teacherNotes = teacherNotes,
                        onTeacherNotesChange = { viewModel.updateTeacherNotes(it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DarkAcademicReportPreview(
    exam: Exam,
    submission: ExamSubmission,
    student: Student?,
    questions: List<Question>,
    settings: InstitutionSettings,
    teacherNotes: String,
    onTeacherNotesChange: (String) -> Unit
) {
    val maxScore = if (exam.effectiveMaxScore > 0) exam.effectiveMaxScore else if (submission.maxScore > 0) submission.maxScore else 100
    val percentage = if (submission.percentage > 0.0) submission.percentage else if (maxScore > 0) (submission.score.toDouble() / maxScore.toDouble()) * 100.0 else 0.0
    val grade = StudentExamReportExportHelper.getGrade(percentage)
    val gradeColor = Color(grade.color)

    val dateFormat = SimpleDateFormat("yyyy/MM/dd", Locale("ar"))
    val timeFormat = SimpleDateFormat("HH:mm", Locale("ar"))
    val submissionDateStr = if (submission.submittedAt > 0) {
        "${dateFormat.format(Date(submission.submittedAt))} - ${timeFormat.format(Date(submission.submittedAt))}"
    } else {
        dateFormat.format(Date())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ================= 1. OFFICIAL HEADER WITH SCHOOL LOGO =================
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = DarkPanelColor,
            border = BorderStroke(1.5.dp, DarkBorderColor),
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Top Gold Accent Stripe
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(GoldAccentColor)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Embedded Official Amjad Brand Logo Crest
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.5.dp, GoldAccentColor.copy(alpha = 0.75f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(76.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.school_logo),
                            contentDescription = "شعار الأستاذ أمجد المحمدي",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp),
                            contentScale = ContentScale.Fit
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "تقرير نتيجة الاختبار",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = GoldAccentColor,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = settings.schoolName.ifBlank { "منصات الأستاذ أمجد المحمدي" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextWhiteColor,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "المعلم المشرف: ${settings.teacherName.ifBlank { "الأستاذ أمجد المحمدي" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMutedColor,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Subtle Gold & Dark Divider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.8f)
                            .height(1.dp)
                            .background(DarkBorderColor)
                    )
                }
            }
        }

        // ================= 2. STUDENT & EXAM PROFILE CARD =================
        DarkCard(
            title = "بيانات الطالب والاختبار",
            titleColor = GoldAccentColor,
            icon = Icons.Default.Person
        ) {
            InfoDarkRow(
                label = "اسم الطالب",
                value = submission.studentName.ifBlank { student?.name ?: "طالب" },
                isHighlight = true
            )

            if (!student?.studentNumber.isNullOrBlank()) {
                InfoDarkRow(
                    label = "الرقم الأكاديمي",
                    value = student!!.studentNumber
                )
            }

            InfoDarkRow(
                label = "اسم الاختبار",
                value = exam.title
            )

            InfoDarkRow(
                label = "المادة والصف",
                value = "${exam.subject.ifBlank { "عام" }} • ${exam.grade.ifBlank { "الصف العام" }} • شعبة ${exam.classRoom.ifBlank { "1" }}"
            )

            InfoDarkRow(
                label = "تاريخ الاختبار",
                value = exam.date.ifBlank { dateFormat.format(Date()) }
            )

            InfoDarkRow(
                label = "وقت وتاريخ التسليم",
                value = submissionDateStr
            )

            InfoDarkRow(
                label = "المعلم المشرف",
                value = settings.teacherName.ifBlank { "الأستاذ أمجد المحمدي" }
            )
        }

        // ================= 3. RESULT SUMMARY & SCORE CARD =================
        DarkCard(
            title = "ملخص النتيجة والتقييم الأكاديمي",
            titleColor = GoldAccentColor,
            icon = Icons.Default.EmojiEvents
        ) {
            // Score Header & Percentage Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "الدرجة المحصلة",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMutedColor
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${submission.score}",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = gradeColor
                        )
                        Text(
                            text = " / $maxScore",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextMutedColor,
                            modifier = Modifier.padding(bottom = 6.dp, start = 4.dp)
                        )
                    }
                }

                // Grade & Percentage Badge
                Surface(
                    color = gradeColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, gradeColor)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.0f%%", percentage),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = gradeColor
                        )
                        Text(
                            text = grade.gradeTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = gradeColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Progress Bar
            LinearProgressIndicator(
                progress = { (percentage / 100.0).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = gradeColor,
                trackColor = DarkElevatedColor,
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Evaluation Description Box
            Surface(
                color = DarkElevatedColor,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, DarkBorderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = grade.evaluationDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextLightColor,
                    modifier = Modifier.padding(12.dp),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "سلم التقدير: ممتاز (90-100) • جيد جداً (80-89) • جيد (70-79) • مقبول (60-69) • يحتاج تحسين (<60)",
                style = MaterialTheme.typography.labelSmall,
                color = TextMutedColor.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                fontSize = 10.sp
            )
        }

        // ================= 4. METRICS CHIPS (4 BOXES) =================
        val totalQuestions = if (questions.isNotEmpty()) questions.size else if (exam.totalQuestions > 0) exam.totalQuestions else (submission.correctCount + submission.wrongCount + submission.unansweredCount).coerceAtLeast(1)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DarkMetricChip(
                modifier = Modifier.weight(1f),
                label = "عدد الأسئلة",
                value = "$totalQuestions",
                color = GoldAccentColor
            )
            DarkMetricChip(
                modifier = Modifier.weight(1f),
                label = "إجابات صحيحة",
                value = "${submission.correctCount}",
                color = CorrectGreen
            )
            DarkMetricChip(
                modifier = Modifier.weight(1f),
                label = "إجابات خاطئة",
                value = "${submission.wrongCount}",
                color = WrongRed
            )
            DarkMetricChip(
                modifier = Modifier.weight(1f),
                label = "غير مجابة",
                value = "${submission.unansweredCount}",
                color = UnansweredAmber
            )
        }

        // ================= 5. TEACHER NOTES SECTION =================
        DarkCard(
            title = "ملاحظات وتوجيهات المعلم",
            titleColor = GoldAccentColor,
            icon = Icons.Default.EditNote
        ) {
            Text(
                text = "يمكنك كتابة ملاحظة أو توجيه مخصص يظهر في مستند PDF قبل استخراجه ومشاركته مع ولي الأمر.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMutedColor
            )

            OutlinedTextField(
                value = teacherNotes,
                onValueChange = onTeacherNotesChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text("اكتب ملاحظاتك للطالب وولي الأمر هنا...", color = TextMutedColor)
                },
                minLines = 2,
                maxLines = 5,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextWhiteColor,
                    unfocusedTextColor = TextLightColor,
                    focusedContainerColor = DarkElevatedColor,
                    unfocusedContainerColor = DarkElevatedColor,
                    focusedBorderColor = GoldAccentColor,
                    unfocusedBorderColor = DarkBorderColor
                )
            )

            // Preset notes chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SuggestionChip(
                    onClick = {
                        onTeacherNotesChange("أداء متميز وتفوق رائع، بارك الله في جهودك واصل تميزك!")
                    },
                    label = { Text("تشجيع وتفوق", fontSize = 11.sp, color = TextLightColor) },
                    border = BorderStroke(1.dp, DarkBorderColor),
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = DarkElevatedColor
                    )
                )
                SuggestionChip(
                    onClick = {
                        onTeacherNotesChange("مستوى جيد جداً، مع مزيد من المراجعة والتركيز ستحقق الدرجة الكاملة بإذن الله.")
                    },
                    label = { Text("توجيه للمراجعة", fontSize = 11.sp, color = TextLightColor) },
                    border = BorderStroke(1.dp, DarkBorderColor),
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = DarkElevatedColor
                    )
                )
            }
        }

        // ================= 6. QUESTION AND ANSWER DETAILS =================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Quiz,
                    contentDescription = null,
                    tint = GoldAccentColor,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "تفاصيل إجابات الطالب",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextWhiteColor
                )
            }
            Surface(
                color = DarkElevatedColor,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, DarkBorderColor)
            ) {
                Text(
                    text = "${questions.size} أسئلة",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = GoldAccentColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        if (questions.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = DarkPanelColor,
                border = BorderStroke(1.dp, DarkBorderColor)
            ) {
                Text(
                    text = "لا توجد أسئلة مسجلة لهذا الاختبار.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMutedColor,
                    modifier = Modifier.padding(24.dp),
                    textAlign = TextAlign.Center
                )
            }
        } else {
            questions.forEachIndexed { index, question ->
                val eval = StudentExamReportExportHelper.evaluateQuestion(question, submission)
                DarkDetailedQuestionCard(
                    index = index + 1,
                    eval = eval,
                    isGraded = submission.questionScores.containsKey(question.id)
                )
            }
        }

        // ================= 7. OFFICIAL ENDORSEMENT FOOTER =================
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            shape = RoundedCornerShape(12.dp),
            color = DarkPanelColor,
            border = BorderStroke(1.dp, DarkBorderColor)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "معلم المادة: ${settings.teacherName.ifBlank { "الأستاذ أمجد المحمدي" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextWhiteColor
                )
                Text(
                    text = "مع تمنياتنا للطالب بمزيد من التوفيق والنجاح الدائم",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextLightColor
                )
                Text(
                    text = "تقرير رسمي معتمد • تاريخ الإصدار: ${dateFormat.format(Date())}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMutedColor
                )
            }
        }

        Spacer(modifier = Modifier.height(70.dp))
    }
}

@Composable
private fun DarkDetailedQuestionCard(
    index: Int,
    eval: QuestionEvaluation,
    isGraded: Boolean = true
) {
    val q = eval.question

    val (cardBorderColor, cardBgColor, statusColor, statusLabel, statusIcon) = when (eval.status) {
        QuestionResultStatus.CORRECT -> Tuple5(
            CorrectGreen,
            CorrectGreenBg,
            CorrectGreen,
            "إجابة صحيحة",
            Icons.Default.CheckCircle
        )
        QuestionResultStatus.WRONG -> Tuple5(
            WrongRed,
            WrongRedBg,
            WrongRed,
            "إجابة خاطئة",
            Icons.Default.Cancel
        )
        QuestionResultStatus.UNANSWERED -> Tuple5(
            UnansweredAmber,
            UnansweredAmberBg,
            UnansweredAmber,
            "لم تتم الإجابة",
            Icons.Default.HelpOutline
        )
    }

    val typeLabel = when (q.type) {
        QuestionType.MULTIPLE_CHOICE -> "اختيار من متعدد"
        QuestionType.TRUE_FALSE -> "صح أو خطأ"
        QuestionType.SHORT_ANSWER -> "إجابة قصيرة"
        QuestionType.ESSAY -> "سؤال مقالي"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = DarkPanelColor,
        border = BorderStroke(1.2.dp, cardBorderColor),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card Header: Question Number, Type Chip, Points
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = GoldAccentColor.copy(alpha = 0.2f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, GoldAccentColor.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "$index",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = GoldAccentColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "السؤال $index",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextWhiteColor
                    )
                    Surface(
                        color = DarkElevatedColor,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(0.5.dp, DarkBorderColor)
                    ) {
                        Text(
                            text = typeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMutedColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 10.sp
                        )
                    }
                }

                // Points Badge
                Surface(
                    color = statusColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "${eval.earnedScore} / ${eval.maxPoints} درجة",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Full Question Text
            Text(
                text = q.text,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = TextWhiteColor
            )

            // Multiple Choice Options Review (If applicable)
            if (q.type == QuestionType.MULTIPLE_CHOICE && q.options.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    q.options.forEach { optionText ->
                        val isStudentAnswer = eval.studentAnswer.equals(optionText.trim(), ignoreCase = true)
                        val isCorrectAnswer = q.correctAnswer.trim().equals(optionText.trim(), ignoreCase = true)

                        val optionBg = when {
                            isStudentAnswer && isCorrectAnswer -> CorrectGreenBg
                            isStudentAnswer -> WrongRedBg
                            isCorrectAnswer -> CorrectGreenBg.copy(alpha = 0.6f)
                            else -> DarkElevatedColor
                        }

                        val optionBorder = when {
                            isStudentAnswer && isCorrectAnswer -> BorderStroke(1.2.dp, CorrectGreen)
                            isStudentAnswer -> BorderStroke(1.2.dp, WrongRed)
                            isCorrectAnswer -> BorderStroke(1.2.dp, CorrectGreen.copy(alpha = 0.6f))
                            else -> BorderStroke(0.5.dp, DarkBorderColor)
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = optionBg,
                            border = optionBorder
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
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            isStudentAnswer && isCorrectAnswer -> Icons.Default.CheckCircle
                                            isStudentAnswer -> Icons.Default.Cancel
                                            isCorrectAnswer -> Icons.Default.Check
                                            else -> Icons.Default.RadioButtonUnchecked
                                        },
                                        contentDescription = null,
                                        tint = when {
                                            isStudentAnswer && isCorrectAnswer -> CorrectGreen
                                            isStudentAnswer -> WrongRed
                                            isCorrectAnswer -> CorrectGreen
                                            else -> TextMutedColor.copy(alpha = 0.4f)
                                        },
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = optionText,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isStudentAnswer || isCorrectAnswer) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isStudentAnswer || isCorrectAnswer) TextWhiteColor else TextLightColor
                                    )
                                }

                                if (isStudentAnswer && isCorrectAnswer) {
                                    Text(
                                        text = "إجابة الطالب (صحيحة)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CorrectGreen,
                                        fontSize = 10.sp
                                    )
                                } else if (isStudentAnswer) {
                                    Text(
                                        text = "إجابة الطالب (خاطئة)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = WrongRed,
                                        fontSize = 10.sp
                                    )
                                } else if (isCorrectAnswer) {
                                    Text(
                                        text = "الإجابة الصحيحة",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CorrectGreen,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Answers Summary Box
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = DarkElevatedColor,
                border = BorderStroke(1.dp, DarkBorderColor)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Student Answer Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "إجابة الطالب:",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (eval.isCorrect) CorrectGreen else if (eval.isUnanswered) UnansweredAmber else WrongRed
                        )
                        Text(
                            text = if (eval.isUnanswered) "لم تتم الإجابة" else eval.studentAnswer,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (eval.isUnanswered) FontWeight.Normal else FontWeight.Bold,
                            color = if (eval.isCorrect) CorrectGreen else if (eval.isUnanswered) UnansweredAmber else WrongRed
                        )
                    }

                    HorizontalDivider(color = DarkBorderColor.copy(alpha = 0.5f))

                    // Correct Answer Row or Teacher Grading for Essay
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (q.type == QuestionType.ESSAY) {
                            Text(
                                text = "تصحيح المعلم:",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = GoldAccentColor
                            )
                            Text(
                                text = if (isGraded) "${eval.earnedScore} / ${eval.maxPoints} درجة" else "لم يتم التصحيح بعد",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isGraded) CorrectGreen else UnansweredAmber
                            )
                        } else {
                            Text(
                                text = "الإجابة الصحيحة:",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = GoldAccentColor
                            )
                            Text(
                                text = q.correctAnswer.ifBlank { "—" },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = TextWhiteColor
                            )
                        }
                    }
                }
            }

            // Visual Status Banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = statusColor.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            }
        }
    }
}

@Composable
private fun DarkCard(
    title: String,
    titleColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = DarkPanelColor,
        border = BorderStroke(1.2.dp, DarkBorderColor),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = titleColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
            }

            HorizontalDivider(color = DarkBorderColor)

            content()
        }
    }
}

@Composable
private fun InfoDarkRow(
    label: String,
    value: String,
    isHighlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextMutedColor
        )
        Text(
            text = value,
            style = if (isHighlight) MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodySmall,
            color = if (isHighlight) GoldAccentColor else TextLightColor
        )
    }
}

@Composable
private fun DarkMetricChip(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    color: Color
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = DarkPanelColor,
        border = BorderStroke(1.dp, DarkBorderColor)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextMutedColor,
                fontSize = 10.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

private data class Tuple5<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)
