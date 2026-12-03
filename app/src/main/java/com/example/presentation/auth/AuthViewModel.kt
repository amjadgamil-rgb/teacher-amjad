package com.example.presentation.auth

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirebaseInitializer
import com.example.domain.auth.UserRoleManager
import com.example.domain.model.AppUser
import com.example.domain.model.UserRole
import com.google.firebase.auth.*
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

sealed class AuthState {
    object Initial : AuthState()
    object Loading : AuthState()
    data class Authenticated(
        val role: UserRole,
        val isTeacher: Boolean,
        val userId: String = "",
        val userName: String = "",
        val userEmail: String = "",
        val studentType: String = "school"
    ) : AuthState()
    data class UnassignedRole(
        val userId: String,
        val userEmail: String,
        val userName: String
    ) : AuthState()
    data class Error(val message: String) : AuthState()
}

class AuthViewModel : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Initial)
    val authState = _authState.asStateFlow()

    private val auth: FirebaseAuth get() = FirebaseInitializer.auth
    private val firestore: FirebaseFirestore get() = FirebaseInitializer.firestore

    init {
        try {
            checkSession()
        } catch (e: Exception) {
            Log.w("AuthViewModel", "Session check init note: ${e.message}")
            _authState.value = AuthState.Initial
        }
    }

    /**
     * Resolves the user role using UserRoleManager (single source of truth).
     */
    private suspend fun fetchUserRoleFromFirestore(user: FirebaseUser): Pair<UserRole, String> {
        val role = UserRoleManager.resolveRole(user)
        val profile = UserRoleManager.currentUserProfile.value
        val name = profile?.name?.ifBlank { null }
            ?: user.displayName?.removePrefix("TEACHER:")?.removePrefix("STUDENT:")?.trim()?.ifBlank { null }
            ?: user.email?.substringBefore("@")
            ?: "مستخدم"

        return Pair(role, name)
    }

    fun checkSession() {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (currentUser != null) {
            _authState.value = AuthState.Loading
            viewModelScope.launch {
                try {
                    val (role, name) = fetchUserRoleFromFirestore(currentUser)
                    if (role == UserRole.UNASSIGNED) {
                        _authState.value = AuthState.UnassignedRole(
                            userId = currentUser.uid,
                            userEmail = currentUser.email ?: "",
                            userName = name
                        )
                    } else {
                        val isTeacher = (role == UserRole.TEACHER || role == UserRole.ADMIN)

                        _authState.value = AuthState.Authenticated(
                            role = role,
                            isTeacher = isTeacher,
                            userId = currentUser.uid,
                            userName = name,
                            userEmail = currentUser.email ?: ""
                        )
                        com.example.service.FcmTokenManager.syncTokenForCurrentUser(currentUser.uid)
                    }
                } catch (e: Exception) {
                    Log.e("AuthViewModel", "checkSession error", e)
                    _authState.value = AuthState.Initial
                }
            }
        } else {
            _authState.value = AuthState.Initial
        }
    }

    fun login(email: String, pass: String) {
        val authInstance = try { auth } catch (e: Exception) { null }
        if (authInstance == null) {
            _authState.value = AuthState.Error("يرجى ربط المشروع بـ Firebase.")
            return
        }
        val trimmedEmail = email.trim()
        if (trimmedEmail.isBlank() || pass.isBlank()) {
            _authState.value = AuthState.Error("يرجى إدخال البريد الإلكتروني وكلمة المرور")
            return
        }

        _authState.value = AuthState.Loading
        viewModelScope.launch {
            try {
                val result = authInstance.signInWithEmailAndPassword(trimmedEmail, pass).await()
                val user = result.user ?: authInstance.currentUser
                if (user != null) {
                    val (role, name) = fetchUserRoleFromFirestore(user)
                    if (role == UserRole.UNASSIGNED) {
                        _authState.value = AuthState.UnassignedRole(
                            userId = user.uid,
                            userEmail = user.email ?: trimmedEmail,
                            userName = name
                        )
                    } else {
                        val isTeacher = (role == UserRole.TEACHER || role == UserRole.ADMIN)

                        _authState.value = AuthState.Authenticated(
                            role = role,
                            isTeacher = isTeacher,
                            userId = user.uid,
                            userName = name,
                            userEmail = user.email ?: trimmedEmail
                        )
                        com.example.service.FcmTokenManager.syncTokenForCurrentUser(user.uid)
                    }
                } else {
                    _authState.value = AuthState.Error("فشل تسجيل الدخول")
                }
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Login error", e)
                val errorMsg = mapFirebaseAuthError(e)
                _authState.value = AuthState.Error(errorMsg)
            }
        }
    }

    /**
     * Assigns a role to a user whose Firestore profile has no defined role.
     */
    fun assignRole(role: UserRole, customName: String? = null) {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (currentUser == null) {
            _authState.value = AuthState.Error("المستخدم غير مسجل الدخول")
            return
        }

        _authState.value = AuthState.Loading
        viewModelScope.launch {
            try {
                val isTeacher = (role == UserRole.TEACHER || role == UserRole.ADMIN)
                val name = (customName ?: currentUser.displayName ?: currentUser.email?.substringBefore("@") ?: "مستخدم")
                    .removePrefix("TEACHER:").removePrefix("STUDENT:").trim()
                val roleString = if (isTeacher) "TEACHER" else "STUDENT"

                // 1. Update Firebase Auth Profile Name (with prefix for reliable offline/fallback role detection)
                val prefixedName = "${roleString}:$name"
                try {
                    currentUser.updateProfile(
                        UserProfileChangeRequest.Builder()
                            .setDisplayName(prefixedName)
                            .build()
                    ).await()
                } catch (e: Exception) {
                    Log.w("AuthViewModel", "Auth displayName update note: ${e.message}")
                }

                // 2. Save securely in Firestore users & teachers collections
                val userRecord = hashMapOf(
                    "id" to currentUser.uid,
                    "uid" to currentUser.uid,
                    "name" to name,
                    "email" to (currentUser.email ?: ""),
                    "role" to roleString,
                    "userType" to roleString,
                    "isTeacher" to isTeacher,
                    "isActive" to true,
                    "updatedAt" to System.currentTimeMillis()
                )
                try {
                    firestore.collection("users").document(currentUser.uid)
                        .set(userRecord, SetOptions.merge())
                        .await()
                    if (isTeacher) {
                        firestore.collection("teachers").document(currentUser.uid)
                            .set(userRecord, SetOptions.merge())
                            .await()
                    }
                } catch (e: Exception) {
                    Log.w("AuthViewModel", "Firestore role save note: ${e.message}")
                }

                val appUser = AppUser(
                    id = currentUser.uid,
                    uid = currentUser.uid,
                    name = name,
                    email = currentUser.email ?: "",
                    role = role,
                    isTeacher = isTeacher,
                    isActive = true
                )
                UserRoleManager.updateRoleLocally(role, appUser)

                _authState.value = AuthState.Authenticated(
                    role = role,
                    isTeacher = isTeacher,
                    userId = currentUser.uid,
                    userName = name,
                    userEmail = currentUser.email ?: ""
                )
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Failed to assign role", e)
                _authState.value = AuthState.Error("تعذر حفظ نوع الحساب: ${e.localizedMessage}")
            }
        }
    }

    fun register(name: String, email: String, pass: String, confirmPass: String = "", isTeacher: Boolean = false) {
        val trimmedName = name.trim()
        val trimmedEmail = email.trim()
        
        if (trimmedName.isBlank()) {
            _authState.value = AuthState.Error("يرجى إدخال اسم المستخدم")
            return
        }
        if (trimmedName.length < 3) {
            _authState.value = AuthState.Error("يجب أن يحتوي الاسم على 3 أحرف على الأقل")
            return
        }
        if (trimmedEmail.isBlank()) {
            _authState.value = AuthState.Error("يرجى إدخال البريد الإلكتروني")
            return
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            _authState.value = AuthState.Error("صيغة البريد الإلكتروني غير صحيحة")
            return
        }
        if (pass.isBlank()) {
            _authState.value = AuthState.Error("يرجى إدخال كلمة المرور")
            return
        }
        if (pass.length < 6) {
            _authState.value = AuthState.Error("كلمة المرور ضعيفة. يجب أن تتكون من 6 أحرف أو أرقام على الأقل.")
            return
        }
        if (confirmPass.isNotBlank() && pass != confirmPass) {
            _authState.value = AuthState.Error("كلمة المرور وتأكيدها غير متطابقين")
            return
        }

        _authState.value = AuthState.Loading
        viewModelScope.launch {
            try {
                val result = auth.createUserWithEmailAndPassword(trimmedEmail, pass).await()
                val user = result.user ?: auth.currentUser
                if (user != null) {
                    val role = if (isTeacher) UserRole.TEACHER else UserRole.STUDENT
                    val roleStr = if (isTeacher) "TEACHER" else "STUDENT"
                    try {
                        val profileUpdates = UserProfileChangeRequest.Builder()
                            .setDisplayName("${roleStr}:$trimmedName")
                            .build()
                        user.updateProfile(profileUpdates).await()
                    } catch (e: Exception) {
                        Log.w("AuthViewModel", "Profile update note: ${e.message}")
                    }

                    // Save user profile in Firestore
                    val userRecord = hashMapOf(
                        "id" to user.uid,
                        "uid" to user.uid,
                        "name" to trimmedName,
                        "email" to trimmedEmail,
                        "role" to roleStr,
                        "userType" to roleStr,
                        "isTeacher" to isTeacher,
                        "isActive" to true,
                        "createdAt" to System.currentTimeMillis()
                    )
                    try {
                        firestore.collection("users").document(user.uid).set(userRecord, SetOptions.merge()).await()
                        if (isTeacher) {
                            firestore.collection("teachers").document(user.uid).set(userRecord, SetOptions.merge()).await()
                        }
                    } catch (e: Exception) {
                        Log.w("AuthViewModel", "Firestore register profile sync note: ${e.message}")
                    }

                    val appUser = AppUser(
                        id = user.uid,
                        uid = user.uid,
                        name = trimmedName,
                        email = trimmedEmail,
                        role = role,
                        isTeacher = isTeacher,
                        isActive = true
                    )
                    UserRoleManager.updateRoleLocally(role, appUser)

                    _authState.value = AuthState.Authenticated(
                        role = role,
                        isTeacher = isTeacher,
                        userId = user.uid,
                        userName = trimmedName,
                        userEmail = trimmedEmail
                    )
                } else {
                    _authState.value = AuthState.Error("فشل إنشاء الحساب، يرجى المحاولة لاحقاً")
                }
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Register error", e)
                val errorMsg = mapFirebaseAuthError(e)
                _authState.value = AuthState.Error(errorMsg)
            }
        }
    }

    fun sendPasswordReset(email: String, onResult: (isSuccess: Boolean, message: String) -> Unit) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isBlank()) {
            onResult(false, "يرجى إدخال البريد الإلكتروني أولاً")
            return
        }
        val emailPattern = android.util.Patterns.EMAIL_ADDRESS
        if (!emailPattern.matcher(trimmedEmail).matches()) {
            onResult(false, "صيغة البريد الإلكتروني غير صحيحة")
            return
        }

        viewModelScope.launch {
            try {
                auth.sendPasswordResetEmail(trimmedEmail).await()
                onResult(true, "تم إرسال رابط إعادة تعيين كلمة المرور إلى بريدك الإلكتروني بنجاح. يرجى التحقق من صندوق الوارد أو الرسائل غير المرغوب فيها.")
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Password reset error", e)
                val errorMsg = mapFirebaseAuthError(e)
                onResult(false, errorMsg)
            }
        }
    }

    fun updatePassword(currentPass: String, newPass: String, confirmPass: String, onResult: (Boolean, String) -> Unit) {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (currentUser == null) {
            onResult(false, "المستخدم غير مسجل الدخول")
            return
        }
        if (currentPass.isBlank()) {
            onResult(false, "يرجى إدخال كلمة المرور الحالية")
            return
        }
        if (newPass.length < 6) {
            onResult(false, "يجب أن تتكون كلمة المرور الجديدة من 6 أحرف/أرقام على الأقل")
            return
        }
        if (newPass != confirmPass) {
            onResult(false, "كلمة المرور الجديدة وتأكيدها غير متطابقين")
            return
        }
        viewModelScope.launch {
            try {
                val email = currentUser.email ?: ""
                if (email.isNotBlank()) {
                    val credential = EmailAuthProvider.getCredential(email, currentPass)
                    currentUser.reauthenticate(credential).await()
                }
                currentUser.updatePassword(newPass).await()
                onResult(true, "تم تحديث كلمة المرور بنجاح!")
            } catch (e: Exception) {
                Log.e("AuthViewModel", "updatePassword error", e)
                val msg = mapFirebaseAuthError(e)
                onResult(false, msg)
            }
        }
    }

    fun updateEmail(currentPass: String, newEmail: String, onResult: (Boolean, String) -> Unit) {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (currentUser == null) {
            onResult(false, "المستخدم غير مسجل الدخول")
            return
        }
        val trimmedEmail = newEmail.trim()
        if (trimmedEmail.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            onResult(false, "صيغة البريد الإلكتروني الجديد غير صحيحة")
            return
        }
        if (currentPass.isBlank()) {
            onResult(false, "يرجى إدخال كلمة المرور الحالية لتأكيد الهوية")
            return
        }
        viewModelScope.launch {
            try {
                val oldEmail = currentUser.email ?: ""
                if (oldEmail.isNotBlank()) {
                    val credential = EmailAuthProvider.getCredential(oldEmail, currentPass)
                    currentUser.reauthenticate(credential).await()
                }
                currentUser.updateEmail(trimmedEmail).await()

                // Sync with Firestore
                firestore.collection("users").document(currentUser.uid).update(
                    mapOf(
                        "email" to trimmedEmail,
                        "updatedAt" to System.currentTimeMillis()
                    )
                ).await()

                try {
                    firestore.collection("teachers").document(currentUser.uid).update("email", trimmedEmail).await()
                } catch (e: Exception) {}
                try {
                    firestore.collection("students").document(currentUser.uid).update("email", trimmedEmail).await()
                } catch (e: Exception) {}

                onResult(true, "تم تحديث البريد الإلكتروني بنجاح إلى: $trimmedEmail")
            } catch (e: Exception) {
                Log.e("AuthViewModel", "updateEmail error", e)
                val msg = mapFirebaseAuthError(e)
                onResult(false, msg)
            }
        }
    }

    fun updateProfile(name: String, phone: String, avatarUrl: String, onResult: (Boolean, String) -> Unit) {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (currentUser == null) {
            onResult(false, "المستخدم غير مسجل الدخول")
            return
        }
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) {
            onResult(false, "يرجى إدخال الاسم")
            return
        }
        viewModelScope.launch {
            try {
                val isTeacher = UserRoleManager.isTeacher()
                val rolePrefix = if (isTeacher) "TEACHER" else "STUDENT"

                val profileChangeReq = UserProfileChangeRequest.Builder()
                    .setDisplayName("${rolePrefix}:$trimmedName")
                    .build()
                currentUser.updateProfile(profileChangeReq).await()

                val updates = mutableMapOf<String, Any>(
                    "name" to trimmedName,
                    "phone" to phone.trim(),
                    "avatarUrl" to avatarUrl.trim(),
                    "updatedAt" to System.currentTimeMillis()
                )
                firestore.collection("users").document(currentUser.uid).set(updates, SetOptions.merge()).await()

                if (isTeacher) {
                    firestore.collection("teachers").document(currentUser.uid).set(
                        mapOf(
                            "name" to trimmedName,
                            "phone" to phone.trim(),
                            "avatarUrl" to avatarUrl.trim(),
                            "updatedAt" to System.currentTimeMillis()
                        ),
                        SetOptions.merge()
                    ).await()
                } else {
                    try {
                        firestore.collection("students").document(currentUser.uid).set(
                            mapOf(
                                "name" to trimmedName,
                                "phone" to phone.trim(),
                                "avatarUrl" to avatarUrl.trim(),
                                "updatedAt" to System.currentTimeMillis()
                            ),
                            SetOptions.merge()
                        ).await()
                    } catch (e: Exception) {}
                }

                // Refresh auth state
                val currentRole = UserRoleManager.currentRole.value
                val updatedAppUser = UserRoleManager.currentUserProfile.value?.copy(
                    name = trimmedName,
                    phone = phone.trim(),
                    avatarUrl = avatarUrl.trim()
                )
                UserRoleManager.updateRoleLocally(currentRole, updatedAppUser)

                _authState.value = AuthState.Authenticated(
                    role = currentRole,
                    isTeacher = isTeacher,
                    userId = currentUser.uid,
                    userName = trimmedName,
                    userEmail = currentUser.email ?: ""
                )
                onResult(true, "تم حفظ بيانات الملف الشخصي بنجاح")
            } catch (e: Exception) {
                Log.e("AuthViewModel", "updateProfile error", e)
                onResult(false, "تعذر تحديث الملف الشخصي: ${e.localizedMessage}")
            }
        }
    }

    val isPreviewingAsStudent = UserRoleManager.isPreviewingAsStudent

    fun toggleStudentPreview(enabled: Boolean) {
        UserRoleManager.toggleStudentPreview(enabled)
    }

    fun logout() {
        try {
            auth.signOut()
            UserRoleManager.clear()
        } catch (e: Exception) {
            Log.e("AuthViewModel", "Logout error", e)
        }
        _authState.value = AuthState.Initial
    }

    fun setCustomError(message: String) {
        _authState.value = AuthState.Error(message)
    }

    /**
     * Authenticates with Firebase using a Google ID Token obtained from Credential Manager.
     * Checks Firestore users collection and verifies user role without granting TEACHER privileges arbitrarily.
     */
    fun signInWithGoogle(idToken: String) {
        val authInstance = try { auth } catch (e: Exception) { null }
        if (authInstance == null) {
            _authState.value = AuthState.Error("يرجى ربط المشروع بـ Firebase.")
            return
        }

        _authState.value = AuthState.Loading
        viewModelScope.launch {
            try {
                Log.i("GoogleSignIn", "FIREBASE_SIGN_IN_STARTED: Authenticating with Firebase using Google ID Token")
                val credential = GoogleAuthProvider.getCredential(idToken, null)
                val result = authInstance.signInWithCredential(credential).await()
                val user = result.user ?: authInstance.currentUser

                if (user != null) {
                    val uid = user.uid
                    val email = user.email?.trim() ?: ""
                    val displayName = user.displayName?.trim() ?: email.substringBefore("@").ifBlank { "مستخدم" }
                    val photoUrl = user.photoUrl?.toString() ?: ""
                    Log.i("GoogleSignIn", "FIREBASE_SIGN_IN_SUCCESS: Firebase user authenticated. UID=$uid, email=$email")

                    // Check if user already exists in Firestore
                    val userDoc = firestore.collection("users").document(uid).get().await()
                    if (!userDoc.exists()) {
                        // Create basic user profile without auto-assigning TEACHER role (Security rule)
                        val newUserRecord = hashMapOf(
                            "id" to uid,
                            "uid" to uid,
                            "name" to displayName,
                            "email" to email,
                            "avatarUrl" to photoUrl,
                            "role" to "UNASSIGNED",
                            "userType" to "UNASSIGNED",
                            "isTeacher" to false,
                            "isActive" to true,
                            "createdAt" to System.currentTimeMillis()
                        )
                        firestore.collection("users").document(uid).set(newUserRecord, SetOptions.merge()).await()
                    }

                    // Resolve role from Firestore / UserRoleManager
                    val (role, name) = fetchUserRoleFromFirestore(user)

                    if (role == UserRole.UNASSIGNED) {
                        _authState.value = AuthState.UnassignedRole(
                            userId = uid,
                            userEmail = email,
                            userName = name
                        )
                    } else {
                        val isTeacher = (role == UserRole.TEACHER || role == UserRole.ADMIN)
                        _authState.value = AuthState.Authenticated(
                            role = role,
                            isTeacher = isTeacher,
                            userId = uid,
                            userName = name,
                            userEmail = email
                        )
                        com.example.service.FcmTokenManager.syncTokenForCurrentUser(uid)
                    }
                } else {
                    Log.e("GoogleSignIn", "FIREBASE_SIGN_IN_FAILED: Firebase user is null after signInWithCredential")
                    _authState.value = AuthState.Error("تعذر تسجيل الدخول باستخدام Google.")
                }
            } catch (e: Exception) {
                Log.e("GoogleSignIn", "FIREBASE_SIGN_IN_FAILED: Exception in Firebase Auth: class=${e::class.java.name}, message=${e.message}", e)
                val msg = when {
                    e.message?.contains("network", ignoreCase = true) == true ||
                    e.message?.contains("connection", ignoreCase = true) == true ||
                    e.message?.contains("timeout", ignoreCase = true) == true -> "تعذر الاتصال بالإنترنت، حاول مرة أخرى."
                    e is FirebaseAuthInvalidUserException -> "تم تعطيل هذا الحساب أو حذفه"
                    e is FirebaseAuthInvalidCredentialsException -> "بيانات الاعتماد غير صالحة"
                    else -> "تعذر تسجيل الدخول باستخدام Google."
                }
                _authState.value = AuthState.Error(msg)
            }
        }
    }

    fun resetError() {
        if (_authState.value is AuthState.Error) {
            _authState.value = AuthState.Initial
        }
    }

    private fun mapFirebaseAuthError(exception: Exception?): String {
        if (exception == null) return "حدث خطأ غير متوقع"

        val msg = exception.message ?: ""
        return when {
            exception is FirebaseAuthInvalidUserException || 
            msg.contains("no user record", ignoreCase = true) || 
            msg.contains("user-not-found", ignoreCase = true) -> {
                "البريد الإلكتروني غير مسجل في النظام"
            }
            exception is FirebaseAuthInvalidCredentialsException || 
            msg.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true) || 
            msg.contains("invalid password", ignoreCase = true) ||
            msg.contains("wrong-password", ignoreCase = true) ||
            msg.contains("invalid-credential", ignoreCase = true) -> {
                "كلمة المرور غير صحيحة"
            }
            exception is FirebaseAuthUserCollisionException || 
            msg.contains("email-already-in-use", ignoreCase = true) || 
            msg.contains("already in use", ignoreCase = true) -> {
                "هذا البريد الإلكتروني مسجل مسبقاً، يرجى تسجيل الدخول"
            }
            exception is FirebaseAuthWeakPasswordException || 
            msg.contains("weak-password", ignoreCase = true) -> {
                "كلمة المرور ضعيفة. يجب أن تتكون من 6 خانات على الأقل"
            }
            msg.contains("badly formatted", ignoreCase = true) || 
            msg.contains("invalid-email", ignoreCase = true) -> {
                "صيغة البريد الإلكتروني غير صحيحة"
            }
            msg.contains("network", ignoreCase = true) || 
            msg.contains("timed out", ignoreCase = true) ||
            msg.contains("connection", ignoreCase = true) -> {
                "تعذر الاتصال بالخادم، يرجى التحقق من اتصالك بالإنترنت"
            }
            msg.contains("too-many-requests", ignoreCase = true) -> {
                "تم حظر المحاولات مؤقتاً بسبب المحاولات المتكررة الخاطئة. يرجى الانتظار والمحاولة لاحقاً"
            }
            else -> "تعذر إتمام العملية: ${exception.localizedMessage ?: msg}"
        }
    }
}
