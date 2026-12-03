package com.example.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class BackupRecord(
    val id: String = "",
    val backupId: String = "",
    val ownerId: String = "",
    val userId: String = "",
    val createdAt: Long = 0L,
    val appVersion: String = "1.0.0",
    val schemaVersion: Int = 1,
    val dataVersion: Int = 1,
    val sectionId: String = "quran", // "quran" or "school"
    val sectionName: String = "حلقة ربيعة بن كعب الأسلمي",
    val recordsCount: Int = 0,
    val recordCountsSummary: String = "",
    val fileName: String = "",
    val operationType: String = "BACKUP", // "BACKUP", "RESTORE", "PRE_RESTORE"
    val sizeBytes: Long = 0L,
    val status: String = "SUCCESS", // "SUCCESS", "IN_PROGRESS", "FAILED"
    val checksum: String = "",
    val payload: String = "" // Base64 compressed JSON payload
) {
    val effectiveId: String get() = id.ifBlank { backupId }
    val effectiveUserId: String get() = userId.ifBlank { ownerId }
    val isQuranSection: Boolean
        get() = sectionId.equals("quran", ignoreCase = true) ||
                sectionName.contains("حلقة") ||
                sectionName.contains("ربيعة")
    val isSchoolSection: Boolean
        get() = sectionId.equals("school", ignoreCase = true) ||
                sectionName.contains("مدرسة")

    val operationTypeArabic: String
        get() = when (operationType.uppercase()) {
            "PRE_RESTORE" -> "نقطة استعادة أمان تلقائية"
            "RESTORE" -> "استعادة بيانات"
            else -> "نسخة احتياطية"
        }
}
