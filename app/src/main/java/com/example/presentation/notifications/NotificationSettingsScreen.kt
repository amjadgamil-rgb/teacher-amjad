package com.example.presentation.notifications

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.PremiumCard
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsScreen(
    viewModel: NotificationSettingsViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    val message by viewModel.message.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("إعدادات الإشعارات والتنبيهات", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Info Card
            PremiumCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "تخصيص التنبيهات",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "تحكم في أنواع الإشعارات التي ترغب باستلامها فور صدورها",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Do Not Disturb Card (كتم الإشعارات)
            PremiumCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (settings.doNotDisturb) MaterialTheme.colorScheme.error.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (settings.doNotDisturb) Icons.Default.NotificationsOff else Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = if (settings.doNotDisturb) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "وضع عدم الإزعاج (كتم التنبيهات)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (settings.doNotDisturb) "التنبيهات مكتومة مؤقتاً ولن تصدر إشعارات منبثقة" else "استلام التنبيهات الصوتية والمنبثقة بصورة طبيعية",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Switch(
                        checked = settings.doNotDisturb,
                        onCheckedChange = { viewModel.updateDoNotDisturb(it) },
                        modifier = Modifier.testTag("toggle_do_not_disturb")
                    )
                }
            }

            Text(
                text = "قواعد التنبيهات الذكية والمتابعة",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )

            // Absence threshold & smart alerts
            SettingToggleCard(
                icon = Icons.Default.PersonOff,
                iconColor = Color(0xFFEF5350),
                title = "تنبيهات الغياب المتكرر",
                description = "إشعار ذكي للمعلم عند وصول غياب الطالب إلى الحد المحدد",
                checked = settings.recurrentAbsenceEnabled,
                onCheckedChange = { viewModel.updateRecurrentAbsence(it) },
                testTag = "toggle_recurrent_absence"
            )

            if (settings.recurrentAbsenceEnabled) {
                PremiumCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "حد الغياب المعتمد للتنبيه:",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${settings.absenceThresholdDays} أيام غياب",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(2, 3, 4, 5).forEach { days ->
                                FilterChip(
                                    selected = settings.absenceThresholdDays == days,
                                    onClick = { viewModel.updateAbsenceThresholdDays(days) },
                                    label = { Text("$days أيام") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            SettingToggleCard(
                icon = Icons.Default.TrendingDown,
                iconColor = Color(0xFFFFA000),
                title = "تنبيهات انخفاض النشاط",
                description = "تنبيه عند عدم تسجيل نشاط تسميع أو مراجعة للطالب لفترة محددة",
                checked = settings.lowActivityEnabled,
                onCheckedChange = { viewModel.updateLowActivity(it) },
                testTag = "toggle_low_activity"
            )

            SettingToggleCard(
                icon = Icons.Default.EmojiEvents,
                iconColor = Color(0xFF4CAF50),
                title = "إشعارات الأوسمة والتميز",
                description = "إشعار عند تحقيق نسبة التزام أو تفوق استثنائي للطلاب",
                checked = settings.achievementsEnabled,
                onCheckedChange = { viewModel.updateAchievements(it) },
                testTag = "toggle_achievements"
            )

            SettingToggleCard(
                icon = Icons.Default.Assessment,
                iconColor = Color(0xFF1E88E5),
                title = "تنبيهات التقارير الشهرية",
                description = "إشعار فوري عند جاهزية التقرير الشهري الشامل للاعتماد والتصدير",
                checked = settings.reportsEnabled,
                onCheckedChange = { viewModel.updateReports(it) },
                testTag = "toggle_monthly_reports"
            )

            Text(
                text = "فئات التنبيهات المدرسية",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )

            // Settings Items
            SettingToggleCard(
                icon = Icons.Default.Assignment,
                iconColor = Color(0xFF9C27B0),
                title = "إشعارات الواجبات",
                description = "تنبيهات الواجبات الجديدة ومواعيد التسليم ورصد درجات الواجبات",
                checked = settings.assignmentsEnabled,
                onCheckedChange = { viewModel.updateAssignments(it) },
                testTag = "toggle_assignments_notifications"
            )

            SettingToggleCard(
                icon = Icons.Default.Quiz,
                iconColor = MaterialTheme.colorScheme.primary,
                title = "إشعارات الاختبارات والنتائج",
                description = "تنبيهات نشر الاختبارات ومواعيدها ونتائج الاختبارات المصححة",
                checked = settings.examsEnabled,
                onCheckedChange = { viewModel.updateExams(it) },
                testTag = "toggle_exams_notifications"
            )

            SettingToggleCard(
                icon = Icons.Default.CoPresent,
                iconColor = MaterialTheme.colorScheme.error,
                title = "إشعارات الحضور اليومي",
                description = "إشعار خاص بالحضور وسجلات الدوام الرسمية",
                checked = settings.attendanceEnabled,
                onCheckedChange = { viewModel.updateAttendance(it) },
                testTag = "toggle_attendance_notifications"
            )

            SettingToggleCard(
                icon = Icons.Default.MenuBook,
                iconColor = Color(0xFF0F766E),
                title = "إشعارات التسميع والقرآن",
                description = "تنبيهات رصد التسميع اليومي للقرآن الكريم والخطط والإنجازات",
                checked = settings.quranEnabled,
                onCheckedChange = { viewModel.updateQuran(it) },
                testTag = "toggle_quran_notifications"
            )

            SettingToggleCard(
                icon = Icons.Default.Campaign,
                iconColor = Color(0xFF03A9F4),
                title = "إعلانات المعلم والتنبيهات العامة",
                description = "إعلانات الأستاذ العامة وتنبيهات الفصل والتعليمات المدرسية",
                checked = settings.announcementsEnabled,
                onCheckedChange = { viewModel.updateAnnouncements(it) },
                testTag = "toggle_announcements_notifications"
            )

            // Administrative Note
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "ملاحظة: الإشعارات الإدارية والأمنية الهامة تظل مفعلة دائماً لضمان وصول التنبيهات الضرورية.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingToggleCard(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    PremiumCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = iconColor.copy(alpha = 0.15f),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}
