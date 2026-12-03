package com.example.presentation.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.AppUser
import com.example.domain.model.UserRole
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.SyncStatusBottomSheet
import com.example.ui.components.PremiumCard
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider),
    isFromBottomNav: Boolean = false,
    onNavigateBack: () -> Unit,
    onNavigateToStudents: () -> Unit = {},
    onNavigateToClasses: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToUserManagement: () -> Unit = {},
    onNavigateToBackup: () -> Unit = {},
    onNavigateToAuditLog: () -> Unit = {},
    onNavigateToStudentDashboard: () -> Unit = {},
    onLogout: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val user = uiState.currentUser
    val isTeacherOrAdmin = user?.isTeacherOrAdmin == true
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val haptic = com.example.ui.components.rememberHapticPerformer()

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showChangeEmailDialog by remember { mutableStateOf(false) }
    var showInstitutionDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showFontScaleSheet by remember { mutableStateOf(false) }
    var showAppLockSheet by remember { mutableStateOf(false) }
    var showDailyReminderSheet by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showSyncSheet by remember { mutableStateOf(false) }
    var showSeedConfirmDialog by remember { mutableStateOf(false) }
    var showRabiahSeedConfirmDialog by remember { mutableStateOf(false) }
    var showPurgeConfirmDialog by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    if (showSyncSheet) {
        SyncStatusBottomSheet(onDismissRequest = { showSyncSheet = false })
    }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                windowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceWhite,
                    titleContentColor = TextPrimary,
                    navigationIconContentColor = TextPrimary
                ),
                title = { Text("الإعدادات والحساب", fontWeight = FontWeight.Bold, fontSize = 20.sp) },
                navigationIcon = {
                    if (!isFromBottomNav) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                        }
                    }
                }
            )
        },
        containerColor = BackgroundLight
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Profile Header Card
            item {
                UserProfileHeaderCard(
                    user = user,
                    onEditClick = { showEditProfileDialog = true }
                )
            }

            // 2. Account & Security Section
            item {
                SettingsSectionTitle(title = "الحساب والأمان")
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsActionCard(
                        icon = Icons.Default.Person,
                        iconColor = MaterialTheme.colorScheme.primary,
                        title = "تعديل الملف الشخصي",
                        subtitle = "تحديث الاسم ورقم الجوال والرمز التعريفي",
                        onClick = { showEditProfileDialog = true },
                        testTag = "action_edit_profile"
                    )

                    SettingsActionCard(
                        icon = Icons.Default.Email,
                        iconColor = PrimaryTeal,
                        title = "تغيير البريد الإلكتروني",
                        subtitle = user?.email?.ifBlank { "تحديث البريد المسجل" } ?: "تحديث البريد المسجل",
                        onClick = { showChangeEmailDialog = true },
                        testTag = "action_change_email"
                    )

                    SettingsActionCard(
                        icon = Icons.Default.Lock,
                        iconColor = SecondaryAmber,
                        title = "تغيير كلمة المرور",
                        subtitle = "تحديث وتأمين كلمة سر الحساب",
                        onClick = { showChangePasswordDialog = true },
                        testTag = "action_change_password"
                    )

                    SettingsActionCard(
                        icon = Icons.AutoMirrored.Filled.Logout,
                        iconColor = MaterialTheme.colorScheme.error,
                        title = "تسجيل الخروج",
                        subtitle = "إنهاء الجلسة والعودة لشاشة تسجيل الدخول",
                        onClick = { showLogoutDialog = true },
                        isDestructive = true,
                        testTag = "action_logout"
                    )
                }
            }

            // 3. App Preferences Section
            item {
                SettingsSectionTitle(title = "تخصيص التطبيق")
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Interactive Dark Mode + Theme Picker Bento Card
                    PremiumCard(
                        onClick = { showThemeDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("action_theme_preference")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val isDarkNow = AppThemeState.isDark
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SecondaryAmber.copy(alpha = 0.15f),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isDarkNow) Icons.Default.DarkMode else Icons.Default.LightMode,
                                        contentDescription = null,
                                        tint = SecondaryAmber,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "مظهر التطبيق",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = uiState.themePreference.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = isDarkNow,
                                onCheckedChange = { enableDark ->
                                    haptic.tap()
                                    viewModel.setThemePreference(
                                        if (enableDark) ThemePreference.DARK else ThemePreference.LIGHT
                                    )
                                },
                                modifier = Modifier.testTag("switch_dark_mode")
                            )
                        }
                    }

                    // Font Size & Reading Comfort
                    SettingsActionCard(
                        icon = Icons.Default.FormatSize,
                        iconColor = PrimaryTeal,
                        title = "حجم الخط والقراءة",
                        subtitle = AppThemeManager.currentFontScale.title,
                        onClick = { showFontScaleSheet = true },
                        testTag = "action_font_scale"
                    )

                    // Tactile Haptic Feedback Toggle
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, OutlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("action_haptics_toggle")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = InfoBlue.copy(alpha = 0.15f),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Vibration,
                                        contentDescription = null,
                                        tint = InfoBlue,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "الاهتزاز اللمسي التفاعلي",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (AppThemeManager.isHapticsEnabled) "مفعّل عند التحضير والحفظ والتبديل" else "معطّل",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = AppThemeManager.isHapticsEnabled,
                                onCheckedChange = { enabled ->
                                    AppThemeManager.setHapticsEnabled(enabled, context)
                                    if (enabled) haptic.confirm()
                                },
                                modifier = Modifier.testTag("switch_haptics")
                            )
                        }
                    }

                    // Offline Local Daily Reminder
                    SettingsActionCard(
                        icon = Icons.Default.Alarm,
                        iconColor = SecondaryAmber,
                        title = "التذكير اليومي المحلي (بدون إنترنت)",
                        subtitle = if (com.example.service.DailyReminderManager.isEnabled) {
                            "مفعّل يومياً الساعة ${com.example.service.DailyReminderManager.formattedTime()}"
                        } else {
                            "اضغط لتفعيل تذكير الحضور والتسميع اليومي"
                        },
                        onClick = { showDailyReminderSheet = true },
                        testTag = "action_daily_reminder"
                    )

                    // App Lock (PIN / Biometric)
                    SettingsActionCard(
                        icon = Icons.Default.Lock,
                        iconColor = if (com.example.ui.security.AppLockManager.isLockEnabled) SuccessGreen else ErrorRed,
                        title = "قفل التطبيق برمز PIN والبصمة",
                        subtitle = if (com.example.ui.security.AppLockManager.isLockEnabled) {
                            "مفعّل ومحمّي — اضغط لتغيير الرمز أو تعطيله"
                        } else {
                            "حماية بيانات الطلاب والدرجات عند فتح التطبيق"
                        },
                        onClick = { showAppLockSheet = true },
                        testTag = "action_app_lock"
                    )

                    SettingsActionCard(
                        icon = Icons.Default.Notifications,
                        iconColor = AccentPurple,
                        title = "إعدادات الإشعارات والتنبيهات",
                        subtitle = "تخصيص تنبيهات الواجبات والاختبارات والحضور والقرآن",
                        onClick = onNavigateToNotifications,
                        testTag = "action_notification_settings"
                    )

                    SettingsActionCard(
                        icon = Icons.Default.Language,
                        iconColor = SuccessGreen,
                        title = "لغة التطبيق",
                        subtitle = "اللغة العربية الفصحى (RTL) — مفعلة افتراضياً",
                        onClick = {
                            android.widget.Toast.makeText(
                                context,
                                "التطبيق مصمم بالكامل باللغة العربية الفصحى (RTL)",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        },
                        showArrow = false,
                        testTag = "action_app_language"
                    )
                }
            }

            // 4. Academic & Admin Management Section (TEACHER / ADMIN ONLY)
            if (isTeacherOrAdmin) {
                item {
                    SettingsSectionTitle(title = "الإدارة والصلاحيات الأكاديمية")
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsActionCard(
                            icon = Icons.Default.Groups,
                            iconColor = MaterialTheme.colorScheme.primary,
                            title = "إدارة الطلاب",
                            subtitle = "عرض وتعديل ومتابعة سجلات الطلاب",
                            onClick = onNavigateToStudents,
                            testTag = "action_manage_students"
                        )

                        SettingsActionCard(
                            icon = Icons.Default.Class,
                            iconColor = SecondaryAmber,
                            title = "إدارة الفصول الدراسية",
                            subtitle = "إنشاء وتنظيم الفصول والحلقات وتوزيع الطلاب",
                            onClick = onNavigateToClasses,
                            testTag = "action_manage_classes"
                        )
                    }
                }

                item {
                    SettingsSectionTitle(title = "إدارة البيانات")
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsActionCard(
                            icon = Icons.Default.Backup,
                            iconColor = SuccessGreen,
                            title = "النسخ الاحتياطي واستعادة البيانات",
                            subtitle = "حفظ واستعادة بيانات الطلاب وسجلات القسم الحالي بأمان ومنع ضياعها",
                            onClick = onNavigateToBackup,
                            testTag = "action_backup_restore"
                        )
                        SettingsActionCard(
                            icon = Icons.Default.History,
                            iconColor = WarningAmber,
                            title = "سجل العمليات",
                            subtitle = "متابعة سجل الأنشطة والتعديلات (Audit Log)",
                            onClick = onNavigateToAuditLog,
                            testTag = "action_audit_log"
                        )

                        SettingsActionCard(
                            icon = Icons.Default.AdminPanelSettings,
                            iconColor = AccentPurple,
                            title = "إدارة المستخدمين والحسابات",
                            subtitle = "عرض قائمة الحسابات، تفعيل وتعطيل صلاحيات الطلاب",
                            onClick = onNavigateToUserManagement,
                            testTag = "action_manage_users"
                        )

                        SettingsActionCard(
                            icon = Icons.Default.Sync,
                            iconColor = PrimaryTeal,
                            title = "حالة المزامنة والعمل دون اتصال (Offline-First)",
                            subtitle = "متابعة العمليات المعلقة وحالة الاتصال بالسحابة",
                            onClick = { showSyncSheet = true },
                            testTag = "action_sync_status"
                        )

                        SettingsActionCard(
                            icon = Icons.Default.Visibility,
                            iconColor = SuccessGreen,
                            title = "معاينة واجهة الطالب",
                            subtitle = "استكشاف وتجربة التطبيق كما يظهر لطلابك تماماً مع إمكانية العودة في أي وقت",
                            onClick = {
                                viewModel.toggleStudentPreview(true)
                                onNavigateToStudentDashboard()
                            },
                            testTag = "action_student_preview"
                        )

                        SettingsActionCard(
                            icon = Icons.Default.DatasetLinked,
                            iconColor = PrimaryTeal,
                            title = "تهيئة بيانات الفصول والطلاب",
                            subtitle = "إضافة فصول وطلاب افتراضيين لحسابك الحالي لبدء العمل فوراً",
                            onClick = { showSeedConfirmDialog = true },
                            testTag = "action_seed_demo_data"
                        )

                        SettingsActionCard(
                            icon = Icons.Default.MenuBook,
                            iconColor = SuccessGreen,
                            title = "حقن بيانات حلقة ربيعة بن كعب الأسلمي",
                            subtitle = "تحميل الطلاب الـ 7 وسجلات الحضور والتسميع المعتمدة (1-10 سبتمبر 2026)",
                            onClick = { showRabiahSeedConfirmDialog = true },
                            testTag = "action_seed_rabiah_circle"
                        )

                        SettingsActionCard(
                            icon = Icons.Default.School,
                            iconColor = SecondaryAmber,
                            title = "بيانات المجمع والعام الدراسي",
                            subtitle = "${uiState.institutionSettings.schoolName} - ${uiState.institutionSettings.academicYear}",
                            onClick = { showInstitutionDialog = true },
                            testTag = "action_institution_settings"
                        )
                    }
                }
            }

                        // 5. System Info Card
            item {
                SettingsSectionTitle(title = "عن التطبيق")
            }
            item {
                SettingsActionCard(
                    icon = Icons.Default.Info,
                    iconColor = MaterialTheme.colorScheme.tertiary,
                    title = "عن التطبيق",
                    subtitle = "الإصدار 1.0 • تطبيق الأستاذ أمجد",
                    onClick = { showAboutDialog = true },
                    testTag = "action_about_app"
                )
            }
            item {
                Spacer(modifier = Modifier.height(16.dp))
                SystemInfoCard()
            }

            // منطقة الخطر (Danger Zone) — خاصة بالمعلم والمشرف فقط
            if (isTeacherOrAdmin) {
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    DangerZoneSection(
                        isPurging = uiState.isPurging,
                        onPurgeClick = { showPurgeConfirmDialog = true }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Dialogs
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(24.dp),
            title = { Text("عن التطبيق", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("تطبيق الأستاذ أمجد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = PrimaryTeal)
                    Text("الإصدار: 1.0", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Text("منصة تعليمية ذكية لإدارة الطلاب والواجبات والاختبارات والحلقات القرآنية.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("موافق", color = PrimaryTeal, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showEditProfileDialog && user != null) {
        EditProfileDialog(
            user = user,
            onDismiss = { showEditProfileDialog = false },
            onConfirm = { name, phone, avatar ->
                viewModel.updateProfile(name, phone, avatar)
                showEditProfileDialog = false
            }
        )
    }

    if (showChangePasswordDialog) {
        ChangePasswordDialog(
            onDismiss = { showChangePasswordDialog = false },
            onConfirm = { currentPass, newPass, confirmPass ->
                viewModel.updatePassword(currentPass, newPass, confirmPass) { success ->
                    if (success) showChangePasswordDialog = false
                }
            }
        )
    }

    if (showChangeEmailDialog && user != null) {
        ChangeEmailDialog(
            currentEmail = user.email,
            onDismiss = { showChangeEmailDialog = false },
            onConfirm = { currentPass, newEmail ->
                viewModel.updateEmail(currentPass, newEmail) { success ->
                    if (success) showChangeEmailDialog = false
                }
            }
        )
    }

    if (showInstitutionDialog) {
        InstitutionSettingsDialog(
            settings = uiState.institutionSettings,
            onDismiss = { showInstitutionDialog = false },
            onConfirm = { schoolName, circleName, academicYear, teacherName, phone, email, address ->
                viewModel.saveInstitutionSettings(
                    schoolName, circleName, academicYear, teacherName, phone, email, address
                ) { success ->
                    if (success) showInstitutionDialog = false
                }
            }
        )
    }

    if (showThemeDialog) {
        ThemeSelectionDialog(
            currentTheme = uiState.themePreference,
            onDismiss = { showThemeDialog = false },
            onSelect = { viewModel.setThemePreference(it) }
        )
    }

    if (showLogoutDialog) {
        LogoutConfirmationDialog(
            onDismiss = { showLogoutDialog = false },
            onConfirm = {
                showLogoutDialog = false
                onLogout()
            }
        )
    }

    if (showSeedConfirmDialog) {
        AlertDialog(
            onDismissRequest = { if (!uiState.isLoading) showSeedConfirmDialog = false },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(20.dp),
            icon = {
                Icon(
                    Icons.Default.DatasetLinked,
                    contentDescription = null,
                    tint = PrimaryTeal,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    "تهيئة بيانات الفصول والطلاب",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            },
            text = {
                Text(
                    "سيتم إنشاء فصلين نموذجيين (الصف السابع وحلقة الإتقان)، مع 8 طلاب وواجب دراسي واختبار وجدول حصص تجريبي مرتبطين بحسابك.\n\nهل ترغب في تهيئة هذه البيانات الآن؟",
                    textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                    color = TextSecondary,
                    lineHeight = 22.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.seedDemoData {
                            showSeedConfirmDialog = false
                        }
                    },
                    enabled = !uiState.isLoading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryTeal,
                        contentColor = Color.White
                    )
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text("تهيئة البيانات الآن", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSeedConfirmDialog = false },
                    enabled = !uiState.isLoading
                ) {
                    Text("إلغاء", color = TextSecondary)
                }
            }
        )
    }

    if (showPurgeConfirmDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!uiState.isPurging) {
                    showPurgeConfirmDialog = false
                }
            },
            icon = {
                Icon(
                    Icons.Default.DeleteForever,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(40.dp)
                )
            },
            title = {
                Text(
                    text = "تحذير أمني شديد",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            },
            text = {
                Text(
                    text = "سيتم مسح جميع بيانات الفصول، الطلاب، الحضور، والمهام من قاعدة البيانات (Firebase) نهائياً. لا يمكن التراجع. هل أنت متأكد؟",
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 22.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPurgeConfirmDialog = false
                        viewModel.startPurgeTeacherData()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    enabled = !uiState.isPurging,
                    modifier = Modifier.testTag("confirm_purge_all_data_button")
                ) {
                    Text(
                        text = "نعم، احذف كل شيء فوراً",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showPurgeConfirmDialog = false },
                    enabled = !uiState.isPurging
                ) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (showRabiahSeedConfirmDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!uiState.isSeedingRabiah) {
                    showRabiahSeedConfirmDialog = false
                }
            },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(24.dp),
            icon = {
                Icon(
                    Icons.Default.MenuBook,
                    contentDescription = null,
                    tint = SuccessGreen,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "حقن بيانات حلقة ربيعة بن كعب الأسلمي",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = "سيتم إضافة حلقة ربيعة بن كعب الأسلمي مع الطلاب الـ 7 وسجلات الحضور والتسميع لـ 7 أيام تاريخية (من 1 إلى 10 سبتمبر 2026) مع عزلها تماماً عن قسم المدرسة. هل تريد الاستمرار؟",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    lineHeight = 22.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRabiahSeedConfirmDialog = false
                        viewModel.seedRabiahCircle(context)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SuccessGreen,
                        contentColor = Color.White
                    ),
                    enabled = !uiState.isSeedingRabiah,
                    modifier = Modifier.testTag("confirm_seed_rabiah_circle_button")
                ) {
                    if (uiState.isSeedingRabiah) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text("حقن البيانات الآن", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRabiahSeedConfirmDialog = false },
                    enabled = !uiState.isSeedingRabiah
                ) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (showFontScaleSheet) {
        FontScaleSelectionSheet(
            currentScale = AppThemeManager.currentFontScale,
            onDismiss = { showFontScaleSheet = false },
            onSelect = { selected ->
                haptic.tap()
                AppThemeManager.setFontScalePreference(selected, context)
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("تم تحديث حجم الخط إلى: ${selected.title}")
                }
            }
        )
    }

    if (showAppLockSheet) {
        AppLockSetupSheet(
            onDismiss = { showAppLockSheet = false },
            onStatusChanged = { msg ->
                haptic.confirm()
                coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
    }

    if (showDailyReminderSheet) {
        DailyReminderSheet(
            onDismiss = { showDailyReminderSheet = false },
            onSaved = { msg ->
                haptic.confirm()
                coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
    }
}

@Composable
private fun UserProfileHeaderCard(
    user: AppUser?,
    onEditClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(PrimaryContainerTeal)
                    .border(2.dp, PrimaryTeal, CircleShape)
            ) {
                val avatar = user?.avatarUrl?.ifBlank { if (user.isTeacherOrAdmin) "👨‍🏫" else "🧑‍🎓" } ?: "👨‍🏫"
                Text(text = avatar, fontSize = 30.sp)
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user?.name?.ifBlank { "مستخدم المنظومة" } ?: "مستخدم المنظومة",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = user?.email?.ifBlank { "لا يوجد بريد مسجل" } ?: "لا يوجد بريد مسجل",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = PrimaryContainerTeal
                    ) {
                        Text(
                            text = user?.role?.title ?: "طالب",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryTeal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = if (user?.isActive != false) SuccessContainer else ErrorContainer
                    ) {
                        Text(
                            text = if (user?.isActive != false) "نشط" else "معطل",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (user?.isActive != false) SuccessGreen else ErrorRed,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onEditClick,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PrimaryContainerTeal)
                    .testTag("btn_header_edit_profile")
            ) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "تعديل الملف الشخصي",
                    tint = PrimaryTeal
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SettingsActionCard(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    showArrow: Boolean = true,
    isDestructive: Boolean = false,
    testTag: String = ""
) {
    PremiumCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
    ) {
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
                    color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (showArrow) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SystemInfoCard() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SuccessContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = SuccessGreen,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "منظومة الأستاذ أمجد التعليمية - الإصدار 1.0.0",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Text(
                    text = "نظام مشفر ومحمي بقواعد الأمان السحابية Firestore Security Rules v2",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun DangerZoneSection(
    isPurging: Boolean,
    onPurgeClick: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "منطقة الخطر",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مسح شامل وإعادة ضبط البيانات",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "حذف جميع الطلاب، الفصول، سجلات الحضور، التسميع وخطط الحفظ المرتبطة بحسابك بشكل نهائي وغير قابل للاسترجاع.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Button(
                    onClick = onPurgeClick,
                    enabled = !isPurging,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("button_purge_all_teacher_data"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isPurging) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onError
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "جاري تصفير البيانات من Firebase...",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onError
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onError,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "تصفير المنصة بالكامل (حذف جميع الفصول والطلاب)",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onError
                        )
                    }
                }
            }
        }
    }
}
