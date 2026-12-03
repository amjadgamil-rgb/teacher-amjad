package com.example.presentation.backup

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.source.BackupValidationResult
import com.example.data.source.FirestoreAuditLogDataSource
import com.example.data.source.FirestoreBackupDataSource
import com.example.domain.model.BackupRecord
import com.example.domain.section.EducationalSection
import com.example.domain.section.EducationalSectionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class BackupUiState(
    val currentSection: EducationalSection = EducationalSectionManager.currentSection.value,
    val backups: List<BackupRecord> = emptyList(),
    val isLoading: Boolean = false,
    val loadingMessage: String = "",
    val feedbackMessage: String? = null,
    val isErrorMessage: Boolean = false,
    val pendingRestoreValidation: BackupValidationResult.Valid? = null,
    val pendingRestorePayload: String? = null,
    val pendingDeleteRecord: BackupRecord? = null,
    val showCreateConfirmDialog: Boolean = false
)

class BackupViewModel(
    private val backupDataSource: FirestoreBackupDataSource = FirestoreBackupDataSource(),
    private val auditDataSource: FirestoreAuditLogDataSource = FirestoreAuditLogDataSource()
) : ViewModel() {

    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState

    init {
        // Observe educational section changes to keep active section in sync
        viewModelScope.launch {
            EducationalSectionManager.currentSection.collect { section ->
                _uiState.value = _uiState.value.copy(currentSection = section)
            }
        }
        loadBackups()
    }

    fun switchSection(section: EducationalSection) {
        EducationalSectionManager.selectSection(section)
    }

    private fun loadBackups() {
        viewModelScope.launch {
            backupDataSource.getBackups().collect { records ->
                _uiState.value = _uiState.value.copy(backups = records)
            }
        }
    }

    fun requestCreateBackup() {
        _uiState.value = _uiState.value.copy(showCreateConfirmDialog = true)
    }

    fun dismissCreateConfirmDialog() {
        _uiState.value = _uiState.value.copy(showCreateConfirmDialog = false)
    }

    fun executeCreateBackup() {
        _uiState.value = _uiState.value.copy(
            showCreateConfirmDialog = false,
            isLoading = true,
            loadingMessage = "⏳ جارٍ إنشاء النسخة الاحتياطية وحفظ البيانات بأمان..."
        )

        val activeSection = _uiState.value.currentSection
        viewModelScope.launch {
            val result = backupDataSource.createBackup(
                sectionId = activeSection.id,
                sectionName = activeSection.title,
                operationType = "BACKUP"
            )

            if (result.isSuccess) {
                val record = result.getOrNull()
                val count = record?.recordsCount ?: 0
                val secName = record?.sectionName ?: activeSection.title
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    loadingMessage = "",
                    feedbackMessage = "✓ تم إنشاء النسخة الاحتياطية بنجاح لقسم $secName ($count سجل).",
                    isErrorMessage = false
                )
                auditDataSource.logAction(
                    "CREATE_BACKUP",
                    record?.effectiveId ?: "",
                    "نسخة احتياطية",
                    "تم إنشاء نسخة احتياطية بنجاح لقسم $secName ($count سجل)"
                )
            } else {
                val error = result.exceptionOrNull()
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    loadingMessage = "",
                    feedbackMessage = "❌ تعذر إنشاء النسخة الاحتياطية: ${error?.localizedMessage}",
                    isErrorMessage = true
                )
                auditDataSource.logAction(
                    "CREATE_BACKUP_FAILED",
                    "",
                    "نسخة احتياطية",
                    "فشل إنشاء النسخة الاحتياطية لقسم ${activeSection.title}: ${error?.localizedMessage}"
                )
            }
        }
    }

    /**
     * Inspects and validates a backup payload before showing restore confirmation.
     * Can be invoked with file content from JSON file picker or an existing record.
     */
    fun inspectAndPrepareRestore(jsonPayload: String) {
        val activeSection = _uiState.value.currentSection
        _uiState.value = _uiState.value.copy(
            isLoading = true,
            loadingMessage = "⏳ جارٍ فحص النسخة والتحقق من سلامتها والتأكد من مطابقة القسم..."
        )

        viewModelScope.launch {
            val validation = backupDataSource.validateBackup(jsonPayload, activeSection.id)
            _uiState.value = _uiState.value.copy(isLoading = false, loadingMessage = "")

            when (validation) {
                is BackupValidationResult.Valid -> {
                    _uiState.value = _uiState.value.copy(
                        pendingRestoreValidation = validation,
                        pendingRestorePayload = jsonPayload
                    )
                }
                is BackupValidationResult.Invalid -> {
                    _uiState.value = _uiState.value.copy(
                        feedbackMessage = validation.reason,
                        isErrorMessage = true
                    )
                }
            }
        }
    }

    /**
     * Prepares restore from an existing backup in history.
     */
    fun prepareRestoreFromRecord(context: Context, record: BackupRecord) {
        val content = backupDataSource.getBackupFileContent(context, record)
        if (content.isNullOrBlank()) {
            _uiState.value = _uiState.value.copy(
                feedbackMessage = "❌ تعذر قراءة محتوى ملف النسخة الاحتياطية.",
                isErrorMessage = true
            )
            return
        }
        inspectAndPrepareRestore(content)
    }

    fun dismissRestoreConfirmDialog() {
        _uiState.value = _uiState.value.copy(
            pendingRestoreValidation = null,
            pendingRestorePayload = null
        )
    }

    /**
     * Confirms and performs safe merge restoration.
     */
    fun confirmExecuteRestore() {
        val payload = _uiState.value.pendingRestorePayload ?: return
        val validation = _uiState.value.pendingRestoreValidation ?: return
        val activeSection = _uiState.value.currentSection

        _uiState.value = _uiState.value.copy(
            pendingRestoreValidation = null,
            pendingRestorePayload = null,
            isLoading = true,
            loadingMessage = "⏳ جارٍ إنشاء نقطة أمان تلقائية (Pre-Restore) واستعادة البيانات بأمان..."
        )

        viewModelScope.launch {
            val result = backupDataSource.restoreBackup(
                jsonString = payload,
                targetSectionId = activeSection.id,
                targetSectionName = activeSection.title
            )

            if (result.isSuccess) {
                val messageText = result.getOrNull() ?: "تمت استعادة البيانات بنجاح"
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    loadingMessage = "",
                    feedbackMessage = "✓ $messageText",
                    isErrorMessage = false
                )
                auditDataSource.logAction(
                    "RESTORE_BACKUP_SUCCESS",
                    validation.backupRecord.effectiveId,
                    "استعادة نسخة",
                    "تمت استعادة البيانات بنجاح لقسم ${activeSection.title}"
                )
            } else {
                val error = result.exceptionOrNull()
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    loadingMessage = "",
                    feedbackMessage = "❌ فشلت عملية الاستعادة: ${error?.localizedMessage}",
                    isErrorMessage = true
                )
                auditDataSource.logAction(
                    "RESTORE_BACKUP_FAILED",
                    validation.backupRecord.effectiveId,
                    "استعادة نسخة",
                    "فشل استعادة البيانات: ${error?.localizedMessage}"
                )
            }
        }
    }

    fun requestDeleteBackup(record: BackupRecord) {
        _uiState.value = _uiState.value.copy(pendingDeleteRecord = record)
    }

    fun dismissDeleteConfirmDialog() {
        _uiState.value = _uiState.value.copy(pendingDeleteRecord = null)
    }

    fun confirmDeleteBackup() {
        val record = _uiState.value.pendingDeleteRecord ?: return
        _uiState.value = _uiState.value.copy(
            pendingDeleteRecord = null,
            isLoading = true,
            loadingMessage = "⏳ جارٍ حذف ملف وسجل النسخة الاحتياطية..."
        )

        viewModelScope.launch {
            val success = backupDataSource.deleteBackup(record)
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                loadingMessage = "",
                feedbackMessage = if (success) "✓ تم حذف النسخة الاحتياطية المحددة بأمان (البيانات الفعلية محمية ولم تتأثر)." else "❌ تعذر حذف النسخة.",
                isErrorMessage = !success
            )
            if (success) {
                auditDataSource.logAction(
                    "DELETE_BACKUP",
                    record.effectiveId,
                    "حذف نسخة احتياطية",
                    "تم حذف ملف النسخة ${record.fileName} بأمان دون المساس بالسجلات"
                )
            }
        }
    }

    fun getShareIntent(context: Context, record: BackupRecord): Intent? {
        return backupDataSource.getShareIntent(context, record)
    }

    fun clearFeedbackMessage() {
        _uiState.value = _uiState.value.copy(feedbackMessage = null)
    }
}
