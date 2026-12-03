package com.example.presentation.dailycommand

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.Student
import com.example.domain.section.EducationalSection
import com.example.domain.section.EducationalSectionManager
import com.example.presentation.AppViewModelProvider
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherDailyCommandCenterScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAttendance: () -> Unit,
    onNavigateToQuran: () -> Unit,
    onNavigateToExams: () -> Unit,
    onNavigateToAssignments: () -> Unit,
    onNavigateToCommunication: () -> Unit,
    onNavigateToStudent360Profile: (String) -> Unit,
    onNavigateToPerformanceTracker: () -> Unit,
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToDailyFollowUp: () -> Unit = {},
    viewModel: TeacherDailyCommandCenterViewModel = viewModel(factory = AppViewModelProvider)
) {
    val state by viewModel.uiState.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val context = LocalContext.current

    var isSpeedDialOpen by remember { mutableStateOf(false) }

    // Refresh rotation animation
    val infiniteTransition = rememberInfiniteTransition(label = "refresh_rotation")
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundLight)
                .testTag("teacher_daily_command_center_screen"),
            floatingActionButton = {
                TeacherSpeedDialFab(
                    isOpen = isSpeedDialOpen,
                    onToggle = { isSpeedDialOpen = !isSpeedDialOpen },
                    onQuickAttendance = {
                        isSpeedDialOpen = false
                        onNavigateToDailyFollowUp()
                    },
                    onStartOralRecitation = {
                        isSpeedDialOpen = false
                        onNavigateToQuran()
                    },
                    onUrgentBroadcast = {
                        isSpeedDialOpen = false
                        onNavigateToNotifications()
                    },
                    onDirectMessage = {
                        isSpeedDialOpen = false
                        onNavigateToCommunication()
                    }
                )
            },
            topBar = {
                Surface(
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, OutlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                IconButton(
                                    onClick = onNavigateBack,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(SurfaceSubtle, CircleShape)
                                        .border(1.dp, OutlineBorder, CircleShape)
                                        .testTag("daily_command_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "رجوع",
                                        tint = TextPrimary
                                    )
                                }

                                Column {
                                    Text(
                                        text = "🎯 مركز المتابعة اليومية",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Teacher Daily Command Center",
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Notification Bell Button with badge
                                IconButton(
                                    onClick = onNavigateToNotifications,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(SurfaceSubtle, RoundedCornerShape(12.dp))
                                        .border(BorderStroke(1.dp, OutlineBorder), RoundedCornerShape(12.dp))
                                        .testTag("daily_command_notifications_btn")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (state.smartFollowUpStudents.isNotEmpty()) {
                                                Badge(
                                                    containerColor = ErrorRed,
                                                    contentColor = Color.White
                                                ) {
                                                    Text("${state.smartFollowUpStudents.size}")
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Notifications,
                                            contentDescription = "التنبيهات الذكية",
                                            tint = if (state.smartFollowUpStudents.isNotEmpty()) ErrorRed else TextPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                // Refresh Button
                                Button(
                                    onClick = { viewModel.refresh() },
                                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceSubtle),
                                    border = BorderStroke(1.dp, OutlineBorder),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("daily_command_refresh_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "تحديث",
                                        tint = PrimaryTeal,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .then(if (isRefreshing) Modifier.rotate(rotationAngle) else Modifier)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "تحديث",
                                        fontSize = 12.sp,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { paddingValues ->
            if (state.isLoading) {
                DailyCommandCenterSkeleton(paddingValues = paddingValues)
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BackgroundLight)
                        .padding(paddingValues),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // ==========================================
                    // 1. GREETING & DATE HEADER
                    // ==========================================
                    item {
                        CommandCenterGreetingCard(
                            teacherName = state.teacherName,
                            arabicDate = state.formattedArabicDate,
                            currentSection = state.currentSection,
                            onSelectSection = { viewModel.selectSection(it) }
                        )
                    }

                    // ==========================================
                    // 2. ERROR BANNER (IF ANY)
                    // ==========================================
                    if (state.errorMessage != null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ErrorRed.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Warning, contentDescription = null, tint = ErrorRed)
                                        Text(state.errorMessage ?: "", color = TextPrimary, fontSize = 13.sp)
                                    }
                                    Button(
                                        onClick = { viewModel.refresh() },
                                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("إعادة المحاولة", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // ==========================================
                    // 3. ALL CAUGHT UP BANNER (🎉 شاشة مكتملة)
                    // ==========================================
                    if (state.isAllWorkCompleted) {
                        item {
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                AllWorkCompletedCard()
                            }
                        }
                    }

                    // ==========================================
                    // 3.5. SMART DAILY FOLLOW-UP (📋 المتابعة اليومية الذكية)
                    // ==========================================
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, PrimaryTeal.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clickable { onNavigateToDailyFollowUp() }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("📋", fontSize = 24.sp)
                                    Column {
                                        Text(
                                            text = "المتابعة اليومية الذكية",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "واجهة موحدة وسريعة لرصد الحضور والحفظ والتسميع",
                                            fontSize = 11.sp,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                Button(
                                    onClick = onNavigateToDailyFollowUp,
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("فتح المتابعة", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    // ==========================================
                    // 4. ملخص اليوم (SUMMARY CARDS)
                    // ==========================================
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionHeaderBadge(
                                title = "📊 ملخص اليوم",
                                subtitle = "أرقام فعلية ومباشرة من السجلات",
                                color = PrimaryTeal
                            )

                            // Row 1: Students & Attendance
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SummaryCard(
                                    title = "👥 الطلاب",
                                    value = "${state.totalStudentsCount}",
                                    subtitle = if (state.totalStudentsCount > 0) "طالب مسجل" else "لا يوجد طلاب",
                                    icon = Icons.Default.Groups,
                                    accentColor = InfoBlue,
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryCard(
                                    title = "📅 الحضور",
                                    value = state.attendanceSummaryText,
                                    subtitle = if (state.isAttendanceCompleted) "🟢 تم الرصد" else "⚠️ بانتظار الرصد",
                                    icon = Icons.Default.FactCheck,
                                    accentColor = if (state.isAttendanceCompleted) SuccessGreen else SecondaryAmber,
                                    modifier = Modifier.weight(1f),
                                    onClick = onNavigateToAttendance
                                )
                            }

                            // Row 2: Memorization & Revision (or School Stats)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SummaryCard(
                                    title = "📖 الحفظ",
                                    value = state.memorizationSummaryText,
                                    subtitle = if (state.currentSection == EducationalSection.QURAN) "تسميع جديد" else "قسم المدرسة",
                                    icon = Icons.Default.MenuBook,
                                    accentColor = SuccessGreen,
                                    modifier = Modifier.weight(1f),
                                    onClick = if (state.currentSection == EducationalSection.QURAN) onNavigateToQuran else null
                                )
                                SummaryCard(
                                    title = "🔄 المراجعة",
                                    value = state.revisionSummaryText,
                                    subtitle = if (state.currentSection == EducationalSection.QURAN) "تثبيت ومراجعة" else "قسم المدرسة",
                                    icon = Icons.Default.Autorenew,
                                    accentColor = PrimaryTeal,
                                    modifier = Modifier.weight(1f),
                                    onClick = if (state.currentSection == EducationalSection.QURAN) onNavigateToQuran else null
                                )
                            }

                            // Row 3: Exams, Assignments, Messages
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SummaryCard(
                                    title = "📝 الاختبارات",
                                    value = state.examsSummaryText,
                                    subtitle = if (state.examsNeedingGradingCount > 0) "🔴 تحتاج تصحيح" else "حالة اليوم",
                                    icon = Icons.Default.Quiz,
                                    accentColor = if (state.examsNeedingGradingCount > 0) ErrorRed else PrimaryTeal,
                                    modifier = Modifier.weight(1f),
                                    onClick = onNavigateToExams
                                )
                                SummaryCard(
                                    title = "📚 الواجبات",
                                    value = state.assignmentsSummaryText,
                                    subtitle = "متابعة المهام",
                                    icon = Icons.Default.Assignment,
                                    accentColor = SecondaryAmber,
                                    modifier = Modifier.weight(1f),
                                    onClick = onNavigateToAssignments
                                )
                                SummaryCard(
                                    title = "📨 الرسائل",
                                    value = state.messagesSummaryText,
                                    subtitle = "مركز التواصل",
                                    icon = Icons.Default.Forum,
                                    accentColor = AccentPurple,
                                    modifier = Modifier.weight(1f),
                                    onClick = onNavigateToCommunication
                                )
                            }
                        }
                    }

                    // ==========================================
                    // 4.5. 💓 نبض الحضور اليومي (DAILY ATTENDANCE PULSE)
                    // ==========================================
                    item {
                        DailyAttendancePulseCard(
                            state = state,
                            onNavigateToAttendance = onNavigateToAttendance,
                            onNavigateToFollowUp = onNavigateToDailyFollowUp
                        )
                    }

                    // ==========================================
                    // 4.6. ⏰ مهام واختبارات تنتهي اليوم (DEADLINES DUE TODAY)
                    // ==========================================
                    if (state.deadlinesDueToday.isNotEmpty()) {
                        item {
                            TasksAndDeadlinesDueTodayCard(
                                items = state.deadlinesDueToday,
                                onNavigateToAssignments = onNavigateToAssignments,
                                onNavigateToExams = onNavigateToExams
                            )
                        }
                    }

                    // ==========================================
                    // 4.7. 📖 الطلاب المجدولون للتسميع اليوم (SCHEDULED RECITATIONS TODAY)
                    // ==========================================
                    if (state.currentSection == EducationalSection.QURAN && state.scheduledRecitationsToday.isNotEmpty()) {
                        item {
                            ScheduledRecitationsTodayCard(
                                items = state.scheduledRecitationsToday,
                                onNavigateToQuran = onNavigateToQuran,
                                onNavigateToStudent = { studentId -> onNavigateToStudent360Profile(studentId) }
                            )
                        }
                    }

                    // ==========================================
                    // 5. 🔥 أهم ما يحتاج إلى إنجاز اليوم (PRIORITY TASKS)
                    // ==========================================
                    if (state.priorityTasks.isNotEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SectionHeaderBadge(
                                    title = "🔥 أهم ما يحتاج إلى إنجاز اليوم",
                                    subtitle = "مرتبة حسب الأولوية والأهمية القصوى",
                                    color = ErrorRed
                                )

                                state.priorityTasks.forEachIndexed { index, task ->
                                    PriorityTaskCard(
                                        rankNumber = index + 1,
                                        task = task,
                                        onClickAction = {
                                            when (task.type) {
                                                PriorityTaskType.ATTENDANCE -> onNavigateToAttendance()
                                                PriorityTaskType.EXAM_GRADING -> onNavigateToExams()
                                                PriorityTaskType.UNREAD_MESSAGES -> onNavigateToCommunication()
                                                PriorityTaskType.ASSIGNMENT_FOLLOWUP -> onNavigateToAssignments()
                                                PriorityTaskType.MEMORIZATION_RECORDING -> onNavigateToQuran()
                                                PriorityTaskType.REVISION_RECORDING -> onNavigateToQuran()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // ==========================================
                    // 6. 📅 الحضور اليوم (TODAY'S ATTENDANCE)
                    // ==========================================
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionHeaderBadge(
                                title = "📅 الحضور اليوم",
                                subtitle = if (state.isAttendanceCompleted) "🟢 تم رصد الحضور لجميع الطلاب" else "⚠️ توجد سجلات تحتاج إلى استكمال",
                                color = if (state.isAttendanceCompleted) SuccessGreen else SecondaryAmber
                            )

                            // Unrecorded attendance banner
                            if (state.unrecordedAttendanceStudents.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = SurfaceWhite,
                                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "⚠️ لم يتم تسجيل الحضور",
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = ErrorRed
                                            )
                                            Text(
                                                text = "(${state.unrecordedAttendanceStudents.size} طلاب)",
                                                fontSize = 12.sp,
                                                color = TextSecondary
                                            )
                                        }

                                        // Names of unrecorded students
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            items(state.unrecordedAttendanceStudents) { student ->
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = SurfaceSubtle,
                                                    border = BorderStroke(1.dp, OutlineBorder)
                                                ) {
                                                    Text(
                                                        text = student.name,
                                                        fontSize = 12.sp,
                                                        color = TextPrimary,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }

                                        // Action Button
                                        Button(
                                            onClick = onNavigateToAttendance,
                                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("record_attendance_action_btn")
                                        ) {
                                            Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("➜ تسجيل الحضور", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            } else if (state.recordedAttendanceStudents.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = SurfaceWhite,
                                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen)
                                                Text(
                                                    text = "تم رصد حضور جميع طلاب ${state.currentSection.shortName} (${state.recordedAttendanceStudents.size})",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TextPrimary
                                                )
                                            }
                                            TextButton(onClick = onNavigateToAttendance) {
                                                Text("عرض السجل", fontSize = 12.sp, color = PrimaryTeal)
                                            }
                                        }

                                        // Chips of statuses
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(state.recordedAttendanceStudents) { item ->
                                                val (statusText, color) = when (item.status) {
                                                    AttendanceStatus.PRESENT -> Pair("حاضر", SuccessGreen)
                                                    AttendanceStatus.ABSENT -> Pair("غائب", ErrorRed)
                                                    AttendanceStatus.LATE -> Pair("متأخر", SecondaryAmber)
                                                    AttendanceStatus.EXCUSED -> Pair("مستأذن", InfoBlue)
                                                    null -> Pair("غير محدد", Color.Gray)
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = color.copy(alpha = 0.15f),
                                                    border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Text(item.student.name, fontSize = 11.sp, color = TextPrimary)
                                                        Text("($statusText)", fontSize = 10.sp, color = color, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ==========================================
                    // 7. 📖 الحفظ اليوم (TODAY'S MEMORIZATION)
                    // ==========================================
                    if (state.currentSection == EducationalSection.QURAN) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SectionHeaderBadge(
                                    title = "📖 الحفظ اليوم",
                                    subtitle = "متابعة تسميع طلاب حلقة ربيعة بن كعب الأسلمي",
                                    color = SuccessGreen
                                )

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = SurfaceWhite,
                                    border = BorderStroke(1.dp, OutlineBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        // Recorded students
                                        if (state.recordedMemorizationStudents.isNotEmpty()) {
                                            Text(
                                                text = "✓ الطلاب الذين تم تسجيل حفظ لهم اليوم (${state.recordedMemorizationStudents.size}):",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SuccessGreen
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                state.recordedMemorizationStudents.forEach { item ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .background(SurfaceSubtle, RoundedCornerShape(8.dp))
                                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(item.student.name, fontSize = 13.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                                        Text(
                                                            "سورة ${item.record?.effectiveSurahName ?: ""} (${item.record?.fromAyah}–${item.record?.toAyah}) • ${item.record?.score}%",
                                                            fontSize = 11.sp,
                                                            color = SuccessGreen
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Unrecorded students
                                        if (state.unrecordedMemorizationStudents.isNotEmpty()) {
                                            Text(
                                                text = "⚠️ الطلاب الذين لم يسجل حفظ لهم اليوم (${state.unrecordedMemorizationStudents.size}):",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SecondaryAmber
                                            )
                                            Text(
                                                text = "لم يسجل حفظ اليوم بعد لهؤلاء الطلاب:",
                                                fontSize = 11.sp,
                                                color = TextSecondary
                                            )
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                items(state.unrecordedMemorizationStudents) { student ->
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = SurfaceSubtle,
                                                        border = BorderStroke(1.dp, SecondaryAmber.copy(alpha = 0.4f))
                                                    ) {
                                                        Text(
                                                            text = student.name,
                                                            fontSize = 12.sp,
                                                            color = TextPrimary,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Button(
                                            onClick = onNavigateToQuran,
                                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("record_memorization_action_btn")
                                        ) {
                                            Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("➜ تسجيل الحفظ", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ==========================================
                    // 8. 🔄 المراجعة اليوم (TODAY'S REVISION)
                    // ==========================================
                    if (state.currentSection == EducationalSection.QURAN) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SectionHeaderBadge(
                                    title = "🔄 المراجعة اليوم",
                                    subtitle = "تثبيت ومراجعة المحفوظ لطلاب الحلقة",
                                    color = PrimaryTeal
                                )

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = SurfaceWhite,
                                    border = BorderStroke(1.dp, OutlineBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        // Recorded revision
                                        if (state.recordedRevisionStudents.isNotEmpty()) {
                                            Text(
                                                text = "✓ تم تسجيل مراجعة (${state.recordedRevisionStudents.size}):",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PrimaryTeal
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                state.recordedRevisionStudents.forEach { item ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .background(SurfaceSubtle, RoundedCornerShape(8.dp))
                                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(item.student.name, fontSize = 13.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                                        Text(
                                                            "سورة ${item.record?.effectiveSurahName ?: ""} (${item.record?.fromAyah}–${item.record?.toAyah}) • ${item.record?.score}%",
                                                            fontSize = 11.sp,
                                                            color = PrimaryTeal
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Unrecorded revision
                                        if (state.unrecordedRevisionStudents.isNotEmpty()) {
                                            Text(
                                                text = "⚠️ لم تسجل مراجعة اليوم (${state.unrecordedRevisionStudents.size}):",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SecondaryAmber
                                            )
                                            Text(
                                                text = "لم تسجل مراجعة حتى الآن لهؤلاء الطلاب:",
                                                fontSize = 11.sp,
                                                color = TextSecondary
                                            )
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                items(state.unrecordedRevisionStudents) { student ->
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = SurfaceSubtle,
                                                        border = BorderStroke(1.dp, PrimaryTeal.copy(alpha = 0.4f))
                                                    ) {
                                                        Text(
                                                            text = student.name,
                                                            fontSize = 12.sp,
                                                            color = TextPrimary,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Button(
                                            onClick = onNavigateToQuran,
                                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("record_revision_action_btn")
                                        ) {
                                            Icon(Icons.Default.Autorenew, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("➜ تسجيل المراجعة", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ==========================================
                    // 9. 📝 الاختبارات (EXAMS)
                    // ==========================================
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionHeaderBadge(
                                title = "📝 الاختبارات",
                                subtitle = "تصحيح الإجابات ورصد الدرجات الجديدة",
                                color = PrimaryTeal
                            )

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SurfaceWhite,
                                border = BorderStroke(1.dp, OutlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (state.examsNeedingGrading.isNotEmpty()) {
                                        Text(
                                            text = "🔴 تسليمات تحتاج إلى تصحيح (${state.examsNeedingGrading.size}):",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ErrorRed
                                        )
                                        state.examsNeedingGrading.forEach { item ->
                                            ExamFollowupRow(item = item, onClick = onNavigateToExams)
                                        }
                                    }

                                    if (state.newExamResults.isNotEmpty()) {
                                        Text(
                                            text = "✓ نتائج جديدة مسجلة اليوم (${state.newExamResults.size}):",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryTeal
                                        )
                                        state.newExamResults.forEach { item ->
                                            ExamFollowupRow(item = item, onClick = onNavigateToExams)
                                        }
                                    }

                                    if (state.examsNeedingGrading.isEmpty() && state.newExamResults.isEmpty()) {
                                        Text(
                                            text = "لا توجد اختبارات معلقة للتصحيح حالياً.",
                                            fontSize = 12.sp,
                                            color = TextSecondary
                                        )
                                    }

                                    Button(
                                        onClick = onNavigateToExams,
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("open_exams_action_btn")
                                    ) {
                                        Icon(Icons.Default.Quiz, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("➜ فتح نظام الاختبارات", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }
                        }
                    }

                    // ==========================================
                    // 10. 📚 الواجبات (ASSIGNMENTS)
                    // ==========================================
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionHeaderBadge(
                                title = "📚 الواجبات",
                                subtitle = "متابعة تسليمات الطلاب للمهام المقررة",
                                color = SecondaryAmber
                            )

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SurfaceWhite,
                                border = BorderStroke(1.dp, OutlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (state.pendingAssignments.isNotEmpty()) {
                                        Text(
                                            text = "⏳ لم يتم التسليم بعد (${state.pendingAssignments.size}):",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SecondaryAmber
                                        )
                                        state.pendingAssignments.take(4).forEach { item ->
                                            AssignmentFollowupRow(item = item, onClick = onNavigateToAssignments)
                                        }
                                    }

                                    if (state.submittedAssignments.isNotEmpty()) {
                                        Text(
                                            text = "✓ تم التسليم اليوم (${state.submittedAssignments.size}):",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SuccessGreen
                                        )
                                        state.submittedAssignments.take(4).forEach { item ->
                                            AssignmentFollowupRow(item = item, onClick = onNavigateToAssignments)
                                        }
                                    }

                                    if (state.pendingAssignments.isEmpty() && state.submittedAssignments.isEmpty()) {
                                        Text(
                                            text = "لا توجد واجبات معلقة للمتابعة حالياً.",
                                            fontSize = 12.sp,
                                            color = TextSecondary
                                        )
                                    }

                                    Button(
                                        onClick = onNavigateToAssignments,
                                        colors = ButtonDefaults.buttonColors(containerColor = SecondaryAmber),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("open_assignments_action_btn")
                                    ) {
                                        Icon(Icons.Default.Assignment, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("➜ فتح نظام الواجبات", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }
                        }
                    }

                    // ==========================================
                    // 11. 📨 الرسائل (MESSAGES)
                    // ==========================================
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionHeaderBadge(
                                title = "📨 الرسائل",
                                subtitle = "الاستفسارات والمحادثات المباشرة",
                                color = AccentPurple
                            )

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SurfaceWhite,
                                border = BorderStroke(1.dp, OutlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.MailOutline, contentDescription = null, tint = AccentPurple)
                                        Text(
                                            text = if (state.unreadMessagesCount > 0) {
                                                "لديك ${state.unreadMessagesCount} رسائل جديدة غير مقروءة"
                                            } else {
                                                "لا توجد رسائل جديدة غير مقروءة"
                                            },
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )
                                    }

                                    if (state.unreadConversations.isNotEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            state.unreadConversations.forEach { conv ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(SurfaceSubtle, RoundedCornerShape(8.dp))
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(conv.studentName, fontSize = 13.sp, color = TextPrimary)
                                                    Text(
                                                        "${conv.unreadCountForTeacher} رسالة",
                                                        fontSize = 11.sp,
                                                        color = AccentPurple,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = onNavigateToCommunication,
                                        colors = ButtonDefaults.buttonColors(containerColor = AccentPurple),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("open_messages_action_btn")
                                    ) {
                                        Icon(Icons.Default.Forum, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("➜ فتح مركز التواصل والرسائل", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // ==========================================
                    // 12. ⚠️ متابعة الطلاب (SMART EVALUATION)
                    // ==========================================
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionHeaderBadge(
                                title = "⚠️ متابعة الطلاب",
                                subtitle = "مؤشرات تحليلية فعلية من نظام التقييم الذكي",
                                color = SecondaryAmber
                            )

                            if (state.smartFollowUpStudents.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    state.smartFollowUpStudents.forEach { alert ->
                                        SmartFollowUpCard(
                                            alert = alert,
                                            onClick = { onNavigateToStudent360Profile(alert.student.id) }
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = SurfaceWhite,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen)
                                        Text(
                                            text = "مؤشرات جميع الطلاب مستقرة ولا توجد تنبيهات عاجلة.",
                                            fontSize = 13.sp,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = onNavigateToNotifications,
                                colors = ButtonDefaults.buttonColors(containerColor = SurfaceWhite),
                                border = BorderStroke(1.dp, SecondaryAmber.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_smart_notifications_center_btn")
                            ) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = SecondaryAmber, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("➜ فتح مركز التنبيهات والإشعارات الذكي", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = SecondaryAmber)
                            }
                        }
                    }

                    // ==========================================
                    // 13. 🕒 آخر نشاط (RECENT ACTIVITY TIMELINE)
                    // ==========================================
                    if (state.recentActivities.isNotEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SectionHeaderBadge(
                                    title = "🕒 آخر نشاط",
                                    subtitle = "جدول زمني لأحدث السجلات والعمليات",
                                    color = InfoBlue
                                )

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = SurfaceWhite,
                                    border = BorderStroke(1.dp, OutlineBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        state.recentActivities.forEach { act ->
                                            RecentActivityRow(item = act)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommandCenterGreetingCard(
    teacherName: String,
    arabicDate: String,
    currentSection: EducationalSection,
    onSelectSection: (EducationalSection) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "السلام عليكم $teacherName",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = PrimaryTeal,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "📅 اليوم: $arabicDate",
                            fontSize = 13.sp,
                            color = TextSecondary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = if (currentSection == EducationalSection.QURAN) SuccessContainer else InfoContainer,
                    border = BorderStroke(1.dp, if (currentSection == EducationalSection.QURAN) SuccessGreen.copy(alpha = 0.4f) else InfoBlue.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = if (currentSection == EducationalSection.QURAN) "📖 ${currentSection.shortName}" else "🏫 ${currentSection.shortName}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (currentSection == EducationalSection.QURAN) SuccessGreen else InfoBlue,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Section Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceSubtle, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                EducationalSection.entries.forEach { section ->
                    val isSelected = section == currentSection
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) {
                            if (section == EducationalSection.QURAN) SuccessGreen else InfoBlue
                        } else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectSection(section) }
                    ) {
                        Text(
                            text = if (section == EducationalSection.QURAN) "📖 ${section.title}" else "🏫 ${section.title}",
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AllWorkCompletedCard() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SuccessGreen.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(text = "🎉", fontSize = 32.sp)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "رائع، لا توجد مهام معلقة حالياً.",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "جميع السجلات محدثة وكافة الإجراءات مكتملة لليوم.",
                    fontSize = 12.sp,
                    color = SuccessGreen
                )
            }
        }
    }
}

@Composable
private fun SummaryCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = title, fontSize = 11.sp, color = TextSecondary, fontWeight = FontWeight.SemiBold)
                Icon(imageVector = icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
            }
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PriorityTaskCard(
    rankNumber: Int,
    task: DailyPriorityTask,
    onClickAction: () -> Unit
) {
    val borderColor = when (task.urgency) {
        DailyItemStatus.URGENT -> ErrorRed
        DailyItemStatus.ATTENTION -> SecondaryAmber
        DailyItemStatus.COMPLETED -> SuccessGreen
        DailyItemStatus.NO_DATA -> TextSecondary
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = borderColor.copy(alpha = 0.2f),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "$rankNumber",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = borderColor
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${task.urgency.emoji} ${task.title}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                    Text(
                        text = task.description,
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
            }

            Button(
                onClick = onClickAction,
                colors = ButtonDefaults.buttonColors(containerColor = borderColor),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = task.actionLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnPrimaryWhite
                )
            }
        }
    }
}

@Composable
private fun SmartFollowUpCard(
    alert: SmartFollowUpAlert,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SurfaceSubtle,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = "👤", fontSize = 16.sp)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = alert.student.name,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "${alert.urgency.emoji} ${alert.reason}: ${alert.detail}",
                        fontSize = 11.sp,
                        color = SecondaryAmber
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = PrimaryTeal.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, PrimaryTeal.copy(alpha = 0.3f))
            ) {
                Text(
                    text = "360° الملف الشامل",
                    fontSize = 10.sp,
                    color = PrimaryTeal,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun ExamFollowupRow(item: ExamFollowupItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceSubtle, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(item.examTitle, fontSize = 12.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
            Text("الطالب: ${item.studentName}", fontSize = 10.sp, color = TextSecondary)
        }
        if (item.needsGrading) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = ErrorRed.copy(alpha = 0.2f)
            ) {
                Text("تحتاج تصحيح", fontSize = 10.sp, color = ErrorRed, modifier = Modifier.padding(4.dp))
            }
        } else {
            Text("${item.score}/${item.maxScore}", fontSize = 11.sp, color = SuccessGreen, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AssignmentFollowupRow(item: AssignmentFollowupItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceSubtle, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(item.assignmentTitle, fontSize = 12.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
            Text("الطالب: ${item.studentName}", fontSize = 10.sp, color = TextSecondary)
        }
        if (item.isSubmitted) {
            Text("تم التسليم", fontSize = 11.sp, color = SuccessGreen, fontWeight = FontWeight.Bold)
        } else {
            Text("معلق", fontSize = 11.sp, color = SecondaryAmber, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RecentActivityRow(item: RecentActivityItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceSubtle, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                shape = CircleShape,
                color = Color(item.badgeColorHex).copy(alpha = 0.2f),
                modifier = Modifier.size(10.dp)
            ) {}

            Column {
                Text(item.title, fontSize = 12.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                Text(item.description, fontSize = 10.sp, color = TextSecondary)
            }
        }

        Text(item.timeFormatted, fontSize = 10.sp, color = TextSecondary)
    }
}

@Composable
private fun SectionHeaderBadge(title: String, subtitle: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = color,
            modifier = Modifier
                .width(4.dp)
                .height(18.dp)
        ) {}
        Column {
            Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text(text = subtitle, fontSize = 11.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun DailyCommandCenterSkeleton(paddingValues: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .padding(paddingValues)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = OutlineBorder,
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
        ) {}

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(shape = RoundedCornerShape(12.dp), color = OutlineBorder, modifier = Modifier.weight(1f).height(80.dp)) {}
            Surface(shape = RoundedCornerShape(12.dp), color = OutlineBorder, modifier = Modifier.weight(1f).height(80.dp)) {}
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(shape = RoundedCornerShape(12.dp), color = OutlineBorder, modifier = Modifier.weight(1f).height(80.dp)) {}
            Surface(shape = RoundedCornerShape(12.dp), color = OutlineBorder, modifier = Modifier.weight(1f).height(80.dp)) {}
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = OutlineBorder,
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {}
    }
}

// =========================================================================
// 💓 نبض الحضور اليومي التفاعلي مع الرسم الدائري وقائمة الغائبين والتواصل الفوري
// =========================================================================
@Composable
private fun DailyAttendancePulseCard(
    state: TeacherDailyCommandCenterUiState,
    onNavigateToAttendance: () -> Unit,
    onNavigateToFollowUp: () -> Unit
) {
    val context = LocalContext.current
    var isAbsentExpanded by remember { mutableStateOf(false) }

    val total = state.totalStudentsCount
    val present = state.presentStudentsCount
    val absent = state.absentStudentsCount
    val late = state.lateStudentsCount
    val excused = state.excusedStudentsCount
    val recordedTotal = state.attendanceRecordedCount

    val presentPct = if (total > 0) (present.toFloat() / total.toFloat()) else 0f
    val absentPct = if (total > 0) (absent.toFloat() / total.toFloat()) else 0f
    val latePct = if (total > 0) (late.toFloat() / total.toFloat()) else 0f
    val unrecordedPct = if (total > 0) ((total - recordedTotal).coerceAtLeast(0).toFloat() / total.toFloat()) else 1f

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "💓", fontSize = 18.sp)
                    Text(
                        text = "نبض الحضور المباشر اليوم",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (state.isAttendanceCompleted) SuccessGreen.copy(alpha = 0.2f) else SecondaryAmber.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, if (state.isAttendanceCompleted) SuccessGreen else SecondaryAmber)
                ) {
                    Text(
                        text = if (state.isAttendanceCompleted) "🟢 مكتمل الرصد" else "⚠️ قيد الرصد",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.isAttendanceCompleted) SuccessGreen else SecondaryAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Pulse Gauge + Breakdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Donut Chart
                Box(
                    modifier = Modifier.size(90.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(80.dp)) {
                        val strokeWidth = 10.dp.toPx()
                        // Background track
                        drawCircle(
                            color = OutlineBorder,
                            radius = size.minDimension / 2 - strokeWidth / 2,
                            style = Stroke(width = strokeWidth)
                        )

                        var startAngle = -90f
                        // Present Arc
                        if (presentPct > 0f) {
                            val sweep = presentPct * 360f
                            drawArc(
                                color = SuccessGreen,
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                            startAngle += sweep
                        }
                        // Late Arc
                        if (latePct > 0f) {
                            val sweep = latePct * 360f
                            drawArc(
                                color = SecondaryAmber,
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                            startAngle += sweep
                        }
                        // Absent Arc
                        if (absentPct > 0f) {
                            val sweep = absentPct * 360f
                            drawArc(
                                color = ErrorRed,
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val percentage = if (total > 0) ((present.toFloat() / total.toFloat()) * 100).toInt() else 0
                        Text(
                            text = "$percentage%",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "حضور",
                            fontSize = 9.sp,
                            color = TextSecondary
                        )
                    }
                }

                // Stats Chips Grid
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AttendanceStatBadge(
                            label = "حاضر",
                            count = present,
                            color = SuccessGreen,
                            modifier = Modifier.weight(1f)
                        )
                        AttendanceStatBadge(
                            label = "غائب",
                            count = absent,
                            color = ErrorRed,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    if (absent > 0) isAbsentExpanded = !isAbsentExpanded
                                }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AttendanceStatBadge(
                            label = "متأخر",
                            count = late,
                            color = SecondaryAmber,
                            modifier = Modifier.weight(1f)
                        )
                        AttendanceStatBadge(
                            label = "مستأذن",
                            count = excused,
                            color = InfoBlue,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Absent Students Expansion with Instant WhatsApp & Dialer Shortcuts
            if (absent > 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceSubtle,
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isAbsentExpanded = !isAbsentExpanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("🚨", fontSize = 14.sp)
                                Text(
                                    text = "الطلاب الغائبون اليوم ($absent طلاب) - تواصل فوري",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ErrorRed
                                )
                            }
                            Icon(
                                imageVector = if (isAbsentExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        AnimatedVisibility(visible = isAbsentExpanded || absent <= 3) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                state.absentStudentsList.forEach { info ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(SurfaceWhite, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(
                                                text = info.student.name,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TextPrimary
                                            )
                                            val phone = info.student.phone
                                            Text(
                                                text = if (phone.isNotBlank()) "الهاتف: $phone" else "لا يوجد هاتف مسجل",
                                                fontSize = 10.sp,
                                                color = TextSecondary
                                            )
                                        }

                                        val contactPhone = info.student.phone
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            if (contactPhone.isNotBlank()) {
                                                IconButton(
                                                    onClick = { openWhatsAppToParent(context, contactPhone, info.student.name) },
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .background(Color(0xFF25D366).copy(alpha = 0.2f), CircleShape)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Chat,
                                                        contentDescription = "واتساب",
                                                        tint = Color(0xFF25D366),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { openDialerToParent(context, contactPhone) },
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .background(InfoBlue.copy(alpha = 0.2f), CircleShape)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Phone,
                                                        contentDescription = "اتصال",
                                                        tint = InfoBlue,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Actions Button Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onNavigateToFollowUp,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp), tint = OnPrimaryWhite)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تحضير ومتابعة سريعة", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = OnPrimaryWhite)
                }

                OutlinedButton(
                    onClick = onNavigateToAttendance,
                    border = BorderStroke(1.dp, OutlineBorder),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                ) {
                    Text("سجل الحضور الكامل", fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun AttendanceStatBadge(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, fontSize = 11.sp, color = TextPrimary)
            Text(text = "$count", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

// =========================================================================
// ⏰ مهام واختبارات تنتهي اليوم / خلال 24 ساعة
// =========================================================================
@Composable
private fun TasksAndDeadlinesDueTodayCard(
    items: List<DeadlineDueTodayItem>,
    onNavigateToAssignments: () -> Unit,
    onNavigateToExams: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, SecondaryAmber.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "⏰", fontSize = 18.sp)
                    Column {
                        Text(
                            text = "مهام واختبارات مستحقة اليوم (${items.size})",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "تنتهي خلال 24 ساعة وتحتاج متابعة التسليمات",
                            fontSize = 10.sp,
                            color = TextSecondary
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items.take(4).forEach { item ->
                    val isExam = item.type == "exam"
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SurfaceSubtle,
                        border = BorderStroke(1.dp, if (isExam) PrimaryTeal.copy(alpha = 0.3f) else SecondaryAmber.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isExam) onNavigateToExams() else onNavigateToAssignments()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (isExam) "📝" else "📚", fontSize = 16.sp)
                                Column {
                                    Text(
                                        text = item.title,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.subject} • الفصل: ${item.targetClass}",
                                        fontSize = 10.sp,
                                        color = TextSecondary
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isExam) PrimaryTeal.copy(alpha = 0.2f) else SecondaryAmber.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = "${item.totalSubmissions}/${item.expectedSubmissions} تسليم",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isExam) PrimaryTeal else SecondaryAmber,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = item.dueDateOrTime,
                                    fontSize = 9.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 📖 الطلاب المجدولون للتسميع اليوم
// =========================================================================
@Composable
private fun ScheduledRecitationsTodayCard(
    items: List<ScheduledRecitationPlanItem>,
    onNavigateToQuran: () -> Unit,
    onNavigateToStudent: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "📖", fontSize = 18.sp)
                    Column {
                        Text(
                            text = "طابور التسميع والمراجعة اليومي (${items.size} طلاب)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "المقرر حسب الخطة القرآنية الفردية",
                            fontSize = 10.sp,
                            color = TextSecondary
                        )
                    }
                }
                TextButton(onClick = onNavigateToQuran) {
                    Text("بدء الحلقة", fontSize = 12.sp, color = SuccessGreen, fontWeight = FontWeight.Bold)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items.take(5).forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SurfaceSubtle,
                        border = BorderStroke(1.dp, if (item.isCompletedToday) SuccessGreen.copy(alpha = 0.3f) else OutlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToStudent(item.studentId) }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (item.isCompletedToday) SuccessGreen.copy(alpha = 0.2f) else SecondaryAmber.copy(alpha = 0.2f),
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(if (item.isCompletedToday) "✓" else "⌛", fontSize = 12.sp, color = if (item.isCompletedToday) SuccessGreen else SecondaryAmber)
                                    }
                                }
                                Column {
                                    Text(
                                        text = item.studentName,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${item.targetType} • سورة ${item.currentSurah}",
                                        fontSize = 10.sp,
                                        color = TextSecondary
                                    )
                                }
                            }

                            if (item.isCompletedToday) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = SuccessGreen.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = if (item.lastScore != null) "أنجز (${item.lastScore}%)" else "تم التسميع",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SuccessGreen,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            } else {
                                Button(
                                    onClick = onNavigateToQuran,
                                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("تسميع", fontSize = 10.sp, color = OnPrimaryWhite, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 🚀 القائمة السريعة العائمة (FLOATING SPEED DIAL)
// =========================================================================
@Composable
private fun TeacherSpeedDialFab(
    isOpen: Boolean,
    onToggle: () -> Unit,
    onQuickAttendance: () -> Unit,
    onStartOralRecitation: () -> Unit,
    onUrgentBroadcast: () -> Unit,
    onDirectMessage: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AnimatedVisibility(
            visible = isOpen,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 })
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpeedDialItem(
                    label = "⚡ تحضير ومتابعة سريعة",
                    icon = Icons.Default.Bolt,
                    containerColor = SuccessGreen,
                    contentColor = OnPrimaryWhite,
                    onClick = onQuickAttendance
                )
                SpeedDialItem(
                    label = "🎙️ بدء تسميع شفوي",
                    icon = Icons.Default.Mic,
                    containerColor = PrimaryTeal,
                    contentColor = OnPrimaryWhite,
                    onClick = onStartOralRecitation
                )
                SpeedDialItem(
                    label = "📢 تعميم عاجل",
                    icon = Icons.Default.Campaign,
                    containerColor = ErrorRed,
                    contentColor = OnPrimaryWhite,
                    onClick = onUrgentBroadcast
                )
                SpeedDialItem(
                    label = "💬 رسالة مباشرة",
                    icon = Icons.Default.Forum,
                    containerColor = AccentPurple,
                    contentColor = OnPrimaryWhite,
                    onClick = onDirectMessage
                )
            }
        }

        FloatingActionButton(
            onClick = onToggle,
            containerColor = PrimaryTeal,
            contentColor = OnPrimaryWhite,
            shape = CircleShape,
            modifier = Modifier.size(56.dp)
        ) {
            Icon(
                imageVector = if (isOpen) Icons.Default.Close else Icons.Default.Add,
                contentDescription = if (isOpen) "إغلاق الإجراءات" else "إجراءات سريعة",
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun SpeedDialItem(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.clickable { onClick() }
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, OutlineBorder)
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        SmallFloatingActionButton(
            onClick = onClick,
            containerColor = containerColor,
            contentColor = contentColor,
            shape = CircleShape,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(20.dp))
        }
    }
}

// Helpers for WhatsApp and Dialer
private fun openWhatsAppToParent(context: Context, phone: String, studentName: String) {
    try {
        val cleanPhone = phone.replace(Regex("[^0-9+]"), "")
        val message = "السلام عليكم ورحمة الله، بخصوص الطالب: $studentName"
        val uri = Uri.parse("https://api.whatsapp.com/send?phone=$cleanPhone&text=${Uri.encode(message)}")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        context.startActivity(intent)
    } catch (e: Exception) {
        // fallback
    }
}

private fun openDialerToParent(context: Context, phone: String) {
    try {
        val cleanPhone = phone.replace(Regex("[^0-9+]"), "")
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone"))
        context.startActivity(intent)
    } catch (e: Exception) {
        // fallback
    }
}
