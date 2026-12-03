package com.example.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class AuditLog(
    val id: String = "",
    val actionType: String = "",
    val userId: String = "",
    val userName: String = "",
    val targetId: String = "",
    val targetName: String = "",
    val timestamp: Long = 0L,
    val details: String = ""
)
