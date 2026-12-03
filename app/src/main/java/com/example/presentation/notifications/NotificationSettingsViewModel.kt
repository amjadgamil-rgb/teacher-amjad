package com.example.presentation.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.NotificationSettings
import com.example.domain.repository.AppRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NotificationSettingsViewModel(private val repository: AppRepository) : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val currentUid = auth.currentUser?.uid ?: ""

    val settings: StateFlow<NotificationSettings> = repository.getNotificationSettings(currentUid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NotificationSettings())

    private val _isSaved = MutableStateFlow(false)
    val isSaved = _isSaved.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    fun updateAssignments(enabled: Boolean) {
        val current = settings.value
        save(current.copy(assignmentsEnabled = enabled))
    }

    fun updateExams(enabled: Boolean) {
        val current = settings.value
        save(current.copy(examsEnabled = enabled))
    }

    fun updateAttendance(enabled: Boolean) {
        val current = settings.value
        save(current.copy(attendanceEnabled = enabled))
    }

    fun updateQuran(enabled: Boolean) {
        val current = settings.value
        save(current.copy(quranEnabled = enabled))
    }

    fun updateAnnouncements(enabled: Boolean) {
        val current = settings.value
        save(current.copy(announcementsEnabled = enabled))
    }

    fun updateRecurrentAbsence(enabled: Boolean) {
        val current = settings.value
        save(current.copy(recurrentAbsenceEnabled = enabled))
    }

    fun updateLowActivity(enabled: Boolean) {
        val current = settings.value
        save(current.copy(lowActivityEnabled = enabled))
    }

    fun updateAchievements(enabled: Boolean) {
        val current = settings.value
        save(current.copy(achievementsEnabled = enabled))
    }

    fun updateReports(enabled: Boolean) {
        val current = settings.value
        save(current.copy(reportsEnabled = enabled))
    }

    fun updateDoNotDisturb(enabled: Boolean) {
        val current = settings.value
        save(current.copy(doNotDisturb = enabled))
    }

    fun updateAbsenceThresholdDays(days: Int) {
        val current = settings.value
        save(current.copy(absenceThresholdDays = days))
    }

    private fun save(newSettings: NotificationSettings) {
        viewModelScope.launch {
            try {
                repository.saveNotificationSettings(currentUid, newSettings)
                _message.value = "تم تحديث إعدادات التنبيهات بنجاح"
            } catch (e: Exception) {
                _message.value = "تعذر حفظ الإعدادات"
            }
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
