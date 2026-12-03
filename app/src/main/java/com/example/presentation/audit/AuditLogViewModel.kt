package com.example.presentation.audit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.source.FirestoreAuditLogDataSource
import com.example.domain.model.AuditLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AuditLogViewModel(
    private val dataSource: FirestoreAuditLogDataSource = FirestoreAuditLogDataSource()
) : ViewModel() {

    private val _logs = MutableStateFlow<List<AuditLog>>(emptyList())
    val logs: StateFlow<List<AuditLog>> = _logs

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    init {
        viewModelScope.launch {
            dataSource.getAuditLogs().collect { records ->
                _logs.value = records
                _isLoading.value = false
            }
        }
    }
}
