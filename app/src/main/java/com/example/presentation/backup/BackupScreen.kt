package com.example.presentation.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.BackupRecord
import com.example.domain.section.EducationalSection
import com.example.presentation.AppViewModelProvider
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    viewModel: BackupViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // Tab for filtering backups
    var selectedFilterTabIndex by remember { mutableIntStateOf(0) } // 0: القسم الحالي, 1: جميع النسخ

    // File picker launcher for restoring JSON backup files
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val jsonString = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!jsonString.isNullOrBlank()) {
                    viewModel.inspectAndPrepareRestore(jsonString)
                } else {
                    Toast.makeText(context, "الملف المحدد فارغ", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "تعذر قراءة الملف: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    LaunchedEffect(uiState.feedbackMessage) {
        uiState.feedbackMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedbackMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Backup,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "النسخ الاحتياطي واستعادة البيانات",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ══════════════════════════════════════════════════════════
            // 1. Current Active Educational Section Card
            // ══════════════════════════════════════════════════════════
            item {
                ActiveSectionHeaderCard(
                    currentSection = uiState.currentSection,
                    onSwitchSection = { newSection -> viewModel.switchSection(newSection) }
                )
            }

            // ══════════════════════════════════════════════════════════
            // 2. Latest Backup Card for Current Section
            // ══════════════════════════════════════════════════════════
            item {
                val latestBackupForSection = uiState.backups.firstOrNull {
                    it.sectionId.equals(uiState.currentSection.id, ignoreCase = true)
                } ?: uiState.backups.firstOrNull()

                LatestBackupSummaryCard(
                    latestBackup = latestBackupForSection,
                    activeSection = uiState.currentSection,
                    onDownloadClick = {
                        if (latestBackupForSection != null) {
                            val intent = viewModel.getShareIntent(context, latestBackupForSection)
                            if (intent != null) {
                                context.startActivity(Intent.createChooser(intent, "تنزيل أو مشاركة النسخة الاحتياطية"))
                            } else {
                                Toast.makeText(context, "تعذر تجهيز ملف التنزيل", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            Toast.makeText(context, "لا توجد نسخة احتياطية سابقة لتنزيلها", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }

            // ══════════════════════════════════════════════════════════
            // 3. Primary Action Buttons
            // ══════════════════════════════════════════════════════════
            item {
                PrimaryActionButtonsRow(
                    isLoading = uiState.isLoading,
                    onCreateBackupClick = { viewModel.requestCreateBackup() },
                    onRestoreFileClick = { filePickerLauncher.launch("*/*") }
                )
            }

            // ══════════════════════════════════════════════════════════
            // 4. Section Filter Tabs
            // ══════════════════════════════════════════════════════════
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "سجل النسخ الاحتياطية والعمليات",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        tonalElevation = 2.dp
                    ) {
                        Row(modifier = Modifier.padding(4.dp)) {
                            FilterChipTab(
                                label = "القسم الحالي",
                                selected = selectedFilterTabIndex == 0,
                                onClick = { selectedFilterTabIndex = 0 }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            FilterChipTab(
                                label = "جميع النسخ",
                                selected = selectedFilterTabIndex == 1,
                                onClick = { selectedFilterTabIndex = 1 }
                            )
                        }
                    }
                }
            }

            // ══════════════════════════════════════════════════════════
            // 5. Backups History List
            // ══════════════════════════════════════════════════════════
            val displayedBackups = if (selectedFilterTabIndex == 0) {
                uiState.backups.filter { it.sectionId.equals(uiState.currentSection.id, ignoreCase = true) }
            } else {
                uiState.backups
            }

            if (displayedBackups.isEmpty()) {
                item {
                    EmptyBackupsPlaceholder(selectedFilterTabIndex == 0, uiState.currentSection.title)
                }
            } else {
                items(displayedBackups, key = { it.effectiveId.ifBlank { it.fileName } }) { record ->
                    BackupHistoryItemCard(
                        record = record,
                        onRestoreClick = { viewModel.prepareRestoreFromRecord(context, record) },
                        onShareClick = {
                            val intent = viewModel.getShareIntent(context, record)
                            if (intent != null) {
                                context.startActivity(Intent.createChooser(intent, "تنزيل أو مشاركة النسخة"))
                            } else {
                                Toast.makeText(context, "تعذر تجهيز ملف التنزيل", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onDeleteClick = { viewModel.requestDeleteBackup(record) }
                    )
                }
            }
        }

        // ══════════════════════════════════════════════════════════
        // Loading Overlay (Non-dismissible)
        // ══════════════════════════════════════════════════════════
        if (uiState.isLoading) {
            Dialog(
                onDismissRequest = { /* Non-dismissible while processing */ },
                properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(24.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(48.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 4.dp
                        )
                        Text(
                            text = uiState.loadingMessage.ifBlank { "جارٍ معالجة البيانات بأمان..." },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // ══════════════════════════════════════════════════════════
        // Create Backup Confirmation Dialog
        // ══════════════════════════════════════════════════════════
        if (uiState.showCreateConfirmDialog) {
            AlertDialog(
                onDismissRequest = { viewModel.dismissCreateConfirmDialog() },
                icon = {
                    Icon(
                        Icons.Default.CloudUpload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                },
                title = {
                    Text(
                        "إنشاء نسخة احتياطية جديدة",
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "سيتم أخذ لقطة آمنة لجميع سجلات القسم النشط حاليًا:",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (uiState.currentSection == EducationalSection.QURAN) "📖" else "🏫",
                                    fontSize = 20.sp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = uiState.currentSection.title,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Text(
                            "العملية للقراءة فقط ولا تعدل أي بيانات أصلية، وسيتم حفظ النسخة وتجهيزها للتنزيل بصيغة JSON.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.executeCreateBackup() },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("بدء النسخ الاحتياطي")
                    }
                },
                dismissButton = {
                    OutlinedButton(onClick = { viewModel.dismissCreateConfirmDialog() }) {
                        Text("إلغاء")
                    }
                }
            )
        }

        // ══════════════════════════════════════════════════════════
        // Restore Confirmation Dialog (Rule 17)
        // ══════════════════════════════════════════════════════════
        val pendingValidation = uiState.pendingRestoreValidation
        if (pendingValidation != null) {
            val rec = pendingValidation.backupRecord
            val dateFormat = SimpleDateFormat("yyyy/MM/dd hh:mm a", Locale("ar", "SA"))
            val formattedDate = dateFormat.format(Date(rec.createdAt))

            AlertDialog(
                onDismissRequest = { viewModel.dismissRestoreConfirmDialog() },
                icon = {
                    Icon(
                        Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(36.dp)
                    )
                },
                title = {
                    Text(
                        "⚠️ تأكيد استعادة البيانات",
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.error
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "تم فحص النسخة والتأكد من سلامتها ومطابقتها للقسم النشط:",
                            style = MaterialTheme.typography.bodyMedium
                        )

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "• القسم: ${rec.sectionName}",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "• تاريخ النسخة: $formattedDate",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "• إجمالي السجلات: ${pendingValidation.totalRecords} سجل",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (pendingValidation.breakdownSummary.isNotBlank()) {
                                    Text(
                                        text = "• التفاصيل: ${pendingValidation.breakdownSummary}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "حماية تلقائية: سيتم أخذ نسخة أمان (Pre-Restore) تلقائيًا قبل دمج البيانات لمنع أي فقدان.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Text(
                            text = "تنبيه: سيتم دمج السجلات وتحديث المتطابق منها بالمعرفات الأصلية دون تكرار.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.confirmExecuteRestore() },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تأكيد الاستعادة الآمنة")
                    }
                },
                dismissButton = {
                    OutlinedButton(onClick = { viewModel.dismissRestoreConfirmDialog() }) {
                        Text("إلغاء")
                    }
                }
            )
        }

        // ══════════════════════════════════════════════════════════
        // Delete Backup Confirmation Dialog (Rule 22)
        // ══════════════════════════════════════════════════════════
        val pendingDelete = uiState.pendingDeleteRecord
        if (pendingDelete != null) {
            AlertDialog(
                onDismissRequest = { viewModel.dismissDeleteConfirmDialog() },
                icon = {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(32.dp)
                    )
                },
                title = {
                    Text("حذف النسخة الاحتياطية", fontWeight = FontWeight.Bold)
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "هل أنت متأكد من رغبتك في حذف ملف النسخة الاحتياطية (${pendingDelete.fileName})؟",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "🛡️ تأكيد الأمان: سيتم حذف ملف وسجل النسخة فقط. لن يتم المساس بأي من بيانات الطلاب أو سجلات الحضور أو التسميع الفعلية.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.confirmDeleteBackup() },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("حذف النسخة")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissDeleteConfirmDialog() }) {
                        Text("إلغاء")
                    }
                }
            )
        }
    }
}

// ══════════════════════════════════════════════════════════════
// Sub-components
// ══════════════════════════════════════════════════════════════

@Composable
fun ActiveSectionHeaderCard(
    currentSection: EducationalSection,
    onSwitchSection: (EducationalSection) -> Unit
) {
    val isQuran = currentSection == EducationalSection.QURAN
    val containerColor = if (isQuran) Color(0xFF1B3B2B) else Color(0xFF1F293D)
    val accentColor = if (isQuran) Color(0xFF4CAF50) else Color(0xFF42A5F5)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isQuran) "📖" else "🏫",
                        fontSize = 24.sp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "القسم التعليمي النشط",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = currentSection.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                AssistChip(
                    onClick = {
                        val target = if (isQuran) EducationalSection.SCHOOL else EducationalSection.QURAN
                        onSwitchSection(target)
                    },
                    label = {
                        Text(
                            text = if (isQuran) "تبديل للمدرسة" else "تبديل للحلقة",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.SwapHoriz,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        labelColor = Color.White,
                        leadingIconContentColor = accentColor
                    )
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Black.copy(alpha = 0.25f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "عزل كامل للبيانات: النسخ الاحتياطي والاستعادة يعزلان بيانات الحلقة والمدرسة تمامًا لمنع أي تداخل.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 11.5.sp
                    )
                }
            }
        }
    }
}

@Composable
fun LatestBackupSummaryCard(
    latestBackup: BackupRecord?,
    activeSection: EducationalSection,
    onDownloadClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "آخر نسخة احتياطية",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (latestBackup != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF2E7D32).copy(alpha = 0.15f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF4CAF50),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "ناجحة ✓",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF4CAF50),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "لم يتم إنشاء نسخة بعد ⚠️",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (latestBackup != null) {
                val dateFormat = SimpleDateFormat("yyyy/MM/dd hh:mm a", Locale("ar", "SA"))
                val dateStr = dateFormat.format(Date(latestBackup.createdAt))
                val sizeKb = (latestBackup.sizeBytes / 1024).coerceAtLeast(1)

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(start = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "📅 التاريخ والوقت:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = dateStr, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "🏷️ القسم المرتبط:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = latestBackup.sectionName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "📦 حجم النسخة والسجلات:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "$sizeKb KB (${latestBackup.recordsCount} سجل)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onDownloadClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("⬇️ تنزيل النسخة الاحتياطية الحالية (JSON)")
                }
            } else {
                Text(
                    text = "قم بإنشاء نسخة احتياطية لحفظ سجلات قسم \"${activeSection.title}\" وتأمينها من الضياع.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun PrimaryActionButtonsRow(
    isLoading: Boolean,
    onCreateBackupClick: () -> Unit,
    onRestoreFileClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onCreateBackupClick,
            enabled = !isLoading,
            modifier = Modifier
                .weight(1f)
                .height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "💾 إنشاء نسخة احتياطية",
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp
            )
        }

        OutlinedButton(
            onClick = onRestoreFileClick,
            enabled = !isLoading,
            modifier = Modifier
                .weight(1f)
                .height(52.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "📥 استعادة من ملف",
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp
            )
        }
    }
}

@Composable
fun FilterChipTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun BackupHistoryItemCard(
    record: BackupRecord,
    onRestoreClick: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val dateFormat = SimpleDateFormat("yyyy/MM/dd hh:mm a", Locale("ar", "SA"))
    val dateString = dateFormat.format(Date(record.createdAt))
    val sizeKb = (record.sizeBytes / 1024).coerceAtLeast(1)
    val isQuran = record.isQuranSection

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: Badges & Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Section badge
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isQuran) Color(0xFF1B3B2B) else Color(0xFF1F293D)
                ) {
                    Text(
                        text = if (isQuran) "📖 حلقة ربيعة" else "🏫 المدرسة",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isQuran) Color(0xFF81C784) else Color(0xFF90CAF9),
                        fontWeight = FontWeight.Bold
                    )
                }

                // Operation badge
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = when (record.operationType.uppercase()) {
                        "PRE_RESTORE" -> Color(0xFFFF9800).copy(alpha = 0.15f)
                        "RESTORE" -> Color(0xFF00BCD4).copy(alpha = 0.15f)
                        else -> Color(0xFF4CAF50).copy(alpha = 0.15f)
                    }
                ) {
                    Text(
                        text = record.operationTypeArabic,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = when (record.operationType.uppercase()) {
                            "PRE_RESTORE" -> Color(0xFFFF9800)
                            "RESTORE" -> Color(0xFF00BCD4)
                            else -> Color(0xFF4CAF50)
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // File Name & Stats
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = record.fileName.ifBlank { "نسخة احتياطية" },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "التاريخ: $dateString • الحجم: $sizeKb KB • السجلات: ${record.recordsCount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (record.recordCountsSummary.isNotBlank()) {
                    Text(
                        text = record.recordCountsSummary,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Delete button
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "حذف النسخة",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Download/Share button
                    OutlinedButton(
                        onClick = onShareClick,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("مشاركة/تنزيل", fontSize = 12.sp)
                    }

                    // Restore button
                    Button(
                        onClick = onRestoreClick,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("استعادة", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyBackupsPlaceholder(isFiltered: Boolean, sectionTitle: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                Icons.Default.BackupTable,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (isFiltered) "لا توجد نسخ احتياطية مسجلة لقسم \"$sectionTitle\"" else "لا توجد أي نسخ احتياطية سابقة",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "انقر على \"💾 إنشاء نسخة احتياطية\" لحفظ بيانات الطلاب وسجلاتك بأمان.",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
