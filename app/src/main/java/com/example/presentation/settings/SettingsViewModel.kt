package com.example.presentation.settings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirebaseInitializer
import com.example.data.source.DemoDataSeeder
import com.example.domain.model.AppUser
import com.example.domain.model.InstitutionSettings
import com.example.domain.model.UserRole
import com.example.domain.repository.AppRepository
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

enum class ThemePreference(val title: String) {
    DARK("الوضع الليلي (الداكن)"),
    LIGHT("الوضع الفاتح"),
    SYSTEM("تلقائي حسب إعدادات الجهاز")
}

data class SettingsUiState(
    val currentUser: AppUser? = null,
    val institutionSettings: InstitutionSettings = InstitutionSettings(),
    val allUsers: List<AppUser> = emptyList(),
    val themePreference: ThemePreference = ThemePreference.DARK,
    val isLoading: Boolean = false,
    val isPurging: Boolean = false,
    val isSeedingRabiah: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false
)

class SettingsViewModel(
    private val repository: AppRepository
) : ViewModel() {

    private val auth: FirebaseAuth get() = FirebaseInitializer.auth
    private val _uiState = MutableStateFlow(
        SettingsUiState(
            themePreference = com.example.ui.theme.AppThemeManager.currentPreference,
            isLoading = true
        )
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            com.example.ui.theme.AppThemeManager.themePreference.collect { pref ->
                _uiState.update { it.copy(themePreference = pref) }
            }
        }
        loadData()
    }

    fun loadData() {
        val uid = try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            
            // Collect user profile and conditionally load allUsers for Teacher/Admin
            launch {
                repository.getUserProfile(uid).collect { user ->
                    _uiState.update { it.copy(currentUser = user, isLoading = false) }
                    if (user?.isTeacherOrAdmin == true && _uiState.value.allUsers.isEmpty()) {
                        launch {
                            repository.getAllUsers(uid).collect { users ->
                                _uiState.update { it.copy(allUsers = users) }
                            }
                        }
                    }
                }
            }

            // Collect institution settings
            launch {
                repository.getInstitutionSettings().collect { settings ->
                    _uiState.update { it.copy(institutionSettings = settings) }
                }
            }
        }
    }

    fun setThemePreference(pref: ThemePreference) {
        com.example.ui.theme.AppThemeManager.setThemePreference(pref)
        _uiState.update {
            it.copy(
                themePreference = pref,
                message = "تم تغيير المظهر إلى: ${pref.title}",
                isError = false
            )
        }
    }

    fun updateProfile(name: String, phone: String, avatarUrl: String) {
        val user = _uiState.value.currentUser ?: return
        if (name.isBlank()) {
            _uiState.update { it.copy(message = "يرجى إدخال الاسم", isError = true) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val updatedUser = user.copy(
                    name = name.trim(),
                    phone = phone.trim(),
                    avatarUrl = avatarUrl.trim(),
                    updatedAt = System.currentTimeMillis()
                )
                
                // Update Firebase Auth profile while preserving role prefix
                val currentUser = auth.currentUser
                if (currentUser != null) {
                    val rolePrefix = if (user.isTeacherOrAdmin) "TEACHER" else "STUDENT"
                    try {
                        currentUser.updateProfile(
                            UserProfileChangeRequest.Builder()
                                .setDisplayName("${rolePrefix}:${name.trim()}")
                                .build()
                        ).await()
                    } catch (e: Exception) {
                        Log.w("SettingsVM", "Auth profile update note: ${e.message}")
                    }
                }

                repository.updateUserProfile(updatedUser)
                com.example.domain.auth.UserRoleManager.updateRoleLocally(user.role, updatedUser)
                _uiState.update {
                    it.copy(
                        currentUser = updatedUser,
                        isLoading = false,
                        message = "تم تحديث الملف الشخصي بنجاح",
                        isError = false
                    )
                }
            } catch (e: Exception) {
                Log.e("SettingsVM", "Error updating profile", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        message = "تعذر تحديث الملف الشخصي: ${e.localizedMessage}",
                        isError = true
                    )
                }
            }
        }
    }

    fun updatePassword(currentPass: String, newPass: String, confirmPass: String, onComplete: (Boolean) -> Unit) {
        if (currentPass.isBlank()) {
            _uiState.update { it.copy(message = "يرجى إدخال كلمة المرور الحالية", isError = true) }
            onComplete(false)
            return
        }
        if (newPass.length < 6) {
            _uiState.update { it.copy(message = "يجب أن تتكون كلمة المرور الجديدة من 6 أحرف/أرقام على الأقل", isError = true) }
            onComplete(false)
            return
        }
        if (newPass != confirmPass) {
            _uiState.update { it.copy(message = "كلمة المرور الجديدة وتأكيدها غير متطابقين", isError = true) }
            onComplete(false)
            return
        }

        val currentUser = auth.currentUser
        if (currentUser == null) {
            _uiState.update { it.copy(message = "المستخدم غير مسجل الدخول", isError = true) }
            onComplete(false)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val email = currentUser.email ?: ""
                if (email.isNotBlank()) {
                    val credential = EmailAuthProvider.getCredential(email, currentPass)
                    currentUser.reauthenticate(credential).await()
                }
                currentUser.updatePassword(newPass).await()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        message = "تم تغيير كلمة المرور بنجاح!",
                        isError = false
                    )
                }
                onComplete(true)
            } catch (e: Exception) {
                Log.e("SettingsVM", "Error updating password", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        message = "تعذر تغيير كلمة المرور: تحقق من كلمة المرور الحالية",
                        isError = true
                    )
                }
                onComplete(false)
            }
        }
    }

    fun updateEmail(currentPass: String, newEmail: String, onComplete: (Boolean) -> Unit) {
        val trimmedEmail = newEmail.trim()
        if (trimmedEmail.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            _uiState.update { it.copy(message = "صيغة البريد الإلكتروني الجديد غير صحيحة", isError = true) }
            onComplete(false)
            return
        }
        if (currentPass.isBlank()) {
            _uiState.update { it.copy(message = "يرجى إدخال كلمة المرور الحالية لتأكيد الهوية", isError = true) }
            onComplete(false)
            return
        }

        val currentUser = auth.currentUser
        if (currentUser == null) {
            _uiState.update { it.copy(message = "المستخدم غير مسجل الدخول", isError = true) }
            onComplete(false)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val oldEmail = currentUser.email ?: ""
                if (oldEmail.isNotBlank()) {
                    val credential = EmailAuthProvider.getCredential(oldEmail, currentPass)
                    currentUser.reauthenticate(credential).await()
                }
                currentUser.updateEmail(trimmedEmail).await()

                // Update users collection
                FirebaseInitializer.firestore.collection("users").document(currentUser.uid).set(
                    mapOf("email" to trimmedEmail, "updatedAt" to System.currentTimeMillis()),
                    SetOptions.merge()
                ).await()

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        message = "تم تحديث البريد الإلكتروني بنجاح إلى: $trimmedEmail",
                        isError = false
                    )
                }
                onComplete(true)
            } catch (e: Exception) {
                Log.e("SettingsVM", "Error updating email", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        message = "تعذر تحديث البريد الإلكتروني: تحقق من كلمة المرور الحالية",
                        isError = true
                    )
                }
                onComplete(false)
            }
        }
    }

    fun saveInstitutionSettings(
        schoolName: String,
        circleName: String,
        academicYear: String,
        teacherName: String,
        phone: String,
        email: String,
        address: String,
        onComplete: (Boolean) -> Unit
    ) {
        if (schoolName.isBlank() || academicYear.isBlank()) {
            _uiState.update { it.copy(message = "يرجى ملء اسم المدرسة والعام الدراسي", isError = true) }
            onComplete(false)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val updated = _uiState.value.institutionSettings.copy(
                    schoolName = schoolName.trim(),
                    circleName = circleName.trim(),
                    academicYear = academicYear.trim(),
                    teacherName = teacherName.trim(),
                    phone = phone.trim(),
                    email = email.trim(),
                    address = address.trim(),
                    updatedAt = System.currentTimeMillis()
                )
                repository.saveInstitutionSettings(updated)
                _uiState.update {
                    it.copy(
                        institutionSettings = updated,
                        isLoading = false,
                        message = "تم حفظ بيانات المؤسسة والعام الدراسي بنجاح",
                        isError = false
                    )
                }
                onComplete(true)
            } catch (e: Exception) {
                Log.e("SettingsVM", "Error saving institution settings", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        message = "تعذر حفظ البيانات: ${e.localizedMessage}",
                        isError = true
                    )
                }
                onComplete(false)
            }
        }
    }

    fun toggleUserActiveStatus(user: AppUser) {
        val newStatus = !user.isActive
        viewModelScope.launch {
            try {
                repository.setUserActiveStatus(user.effectiveUid, newStatus)
                _uiState.update { state ->
                    val updatedList = state.allUsers.map {
                        if (it.effectiveUid == user.effectiveUid) it.copy(isActive = newStatus) else it
                    }
                    state.copy(
                        allUsers = updatedList,
                        message = if (newStatus) "تم تفعيل حساب ${user.name}" else "تم تعطيل حساب ${user.name}",
                        isError = false
                    )
                }
            } catch (e: Exception) {
                Log.e("SettingsVM", "Error toggling user status", e)
                _uiState.update {
                    it.copy(message = "تعذر تعديل حالة الحساب: ${e.localizedMessage}", isError = true)
                }
            }
        }
    }

    fun seedDemoData(onComplete: (Boolean) -> Unit = {}) {
        val uid = try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = DemoDataSeeder.seedTeacherData(uid, repository, forceSeed = true)
            result.onSuccess {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        message = "تمت تهيئة الفصول والطلاب بنجاح",
                        isError = false
                    )
                }
                loadData()
                onComplete(true)
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        message = "تعذر تهيئة البيانات: ${e.localizedMessage}",
                        isError = true
                    )
                }
                onComplete(false)
            }
        }
    }

    fun toggleStudentPreview(enabled: Boolean) {
        com.example.domain.auth.UserRoleManager.toggleStudentPreview(enabled)
    }

    /**
     * Factory Reset / Hard Purge: Deletes all classes, students, attendance,
     * assignments, exams, schedule, and quran records for the active teacher from both Firestore and local database.
     */
    suspend fun purgeAllDataForCurrentTeacher(): Result<Unit> {
        val currentUid = try {
            auth.currentUser?.uid?.ifBlank { null }
                ?: _uiState.value.currentUser?.effectiveUid?.ifBlank { null }
                ?: ""
        } catch (e: Exception) {
            _uiState.value.currentUser?.effectiveUid ?: ""
        }

        if (currentUid.isBlank()) {
            _uiState.update {
                it.copy(
                    isPurging = false,
                    message = "تعذر تحديد هوية المعلم الحالي: يرجى تسجيل الدخول أولاً",
                    isError = true
                )
            }
            return Result.failure(IllegalStateException("No authenticated teacher found"))
        }

        _uiState.update { it.copy(isPurging = true) }

        return try {
            val utility = com.example.data.source.DatabaseResetUtility(
                firestore = FirebaseInitializer.firestore,
                auth = auth
            )
            val result = utility.purgeAllDataForCurrentTeacher()

            if (result.isSuccess) {
                // Purge local Room records
                try {
                    repository.purgeAllTeacherLocalData(currentUid)
                } catch (e: Exception) {
                    Log.w("SettingsVM", "Error purging local database: ${e.message}")
                }

                _uiState.update {
                    it.copy(
                        isPurging = false,
                        message = "تم تصفير المنصة بنجاح. يمكنك الآن البدء من جديد.",
                        isError = false
                    )
                }
                loadData()
            } else {
                val errorMsg = result.exceptionOrNull()?.localizedMessage ?: "خطأ غير معروف"
                _uiState.update {
                    it.copy(
                        isPurging = false,
                        message = "حدث خطأ أثناء مسح البيانات: $errorMsg",
                        isError = true
                    )
                }
            }
            result
        } catch (e: Exception) {
            Log.e("SettingsVM", "Error executing purgeAllDataForCurrentTeacher", e)
            _uiState.update {
                it.copy(
                    isPurging = false,
                    message = "حدث خطأ أثناء مسح البيانات: ${e.localizedMessage}",
                    isError = true
                )
            }
            Result.failure(e)
        }
    }

    suspend fun purgeAllTeacherData(): Result<Unit> = purgeAllDataForCurrentTeacher()

    fun startPurgeTeacherData(onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val result = purgeAllDataForCurrentTeacher()
            onComplete(result.isSuccess)
        }
    }

    fun seedRabiahCircle(context: android.content.Context? = null, onComplete: (Boolean) -> Unit = {}) {
        val currentUid = auth.currentUser?.uid?.ifBlank { null }
        if (currentUid == null) {
            _uiState.update {
                it.copy(
                    isSeedingRabiah = false,
                    message = "تعذر تحديد هوية المعلم: يرجى تسجيل الدخول أولاً",
                    isError = true
                )
            }
            onComplete(false)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSeedingRabiah = true) }
            val result = com.example.data.source.RabiahCircleDataSeeder.seedRabiahCircle(
                teacherId = currentUid,
                context = context
            )
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isSeedingRabiah = false,
                        message = "تم تحميل بيانات حلقة ربيعة بن كعب الأسلمي (7 طلاب و 49 سجل حضور وتسميع) بنجاح!",
                        isError = false
                    )
                }
                loadData()
                onComplete(true)
            } else {
                val err = result.exceptionOrNull()?.localizedMessage ?: "خطأ غير معروف"
                _uiState.update {
                    it.copy(
                        isSeedingRabiah = false,
                        message = "حدث خطأ أثناء تحميل بيانات الحلقة: $err",
                        isError = true
                    )
                }
                onComplete(false)
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null, isError = false) }
    }
}
