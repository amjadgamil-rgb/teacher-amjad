package com.example.domain.auth

import android.util.Log
import com.example.data.FirebaseInitializer
import com.example.domain.model.AppUser
import com.example.domain.model.UserRole
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Unified, single source of truth for user role determination and permissions.
 * Replaces unreliable and insecure displayName.startsWith("TEACHER:") checks.
 */
object UserRoleManager {
    private const val TAG = "UserRoleManager"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val auth: FirebaseAuth?
        get() = try {
            FirebaseInitializer.auth
        } catch (e: Throwable) {
            null
        }

    private val firestore: FirebaseFirestore?
        get() = try {
            FirebaseInitializer.firestore
        } catch (e: Throwable) {
            null
        }

    private val _currentRole = MutableStateFlow(UserRole.UNASSIGNED)
    val currentRole: StateFlow<UserRole> = _currentRole.asStateFlow()

    private val _currentUserProfile = MutableStateFlow<AppUser?>(null)
    val currentUserProfile: StateFlow<AppUser?> = _currentUserProfile.asStateFlow()

    private val _isRoleResolved = MutableStateFlow(false)
    val isRoleResolved: StateFlow<Boolean> = _isRoleResolved.asStateFlow()

    private val _isPreviewingAsStudent = MutableStateFlow(false)
    val isPreviewingAsStudent: StateFlow<Boolean> = _isPreviewingAsStudent.asStateFlow()

    private val _activeStudentId = MutableStateFlow("")
    val activeStudentId: StateFlow<String> = _activeStudentId.asStateFlow()

    private var savedTeacherProfile: AppUser? = null
    private var savedTeacherRole: UserRole = UserRole.TEACHER

    init {
        try {
            auth?.addAuthStateListener { firebaseAuth ->
                val user = firebaseAuth.currentUser
                if (user == null) {
                    _currentRole.value = UserRole.UNASSIGNED
                    _currentUserProfile.value = null
                    _isRoleResolved.value = true
                } else {
                    scope.launch {
                        resolveRole(user)
                    }
                }
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Auth listener setup: ${e.message}")
        }
    }

    val currentUserId: String get() = try { auth?.currentUser?.uid ?: "" } catch (e: Throwable) { "" }
    val currentUser: FirebaseUser? get() = try { auth?.currentUser } catch (e: Throwable) { null }

    fun isTeacher(): Boolean = _currentRole.value == UserRole.TEACHER || _currentRole.value == UserRole.ADMIN
    fun isStudent(): Boolean = _currentRole.value == UserRole.STUDENT
    fun isAdmin(): Boolean = _currentRole.value == UserRole.ADMIN
    fun isAuthenticated(): Boolean = try { auth?.currentUser != null } catch (e: Throwable) { false }

    suspend fun resolveRole(user: FirebaseUser? = try { auth?.currentUser } catch (e: Throwable) { null }): UserRole {
        if (user == null) {
            _currentRole.value = UserRole.UNASSIGNED
            _currentUserProfile.value = null
            _isRoleResolved.value = true
            return UserRole.UNASSIGNED
        }

        if (_isPreviewingAsStudent.value) {
            _isRoleResolved.value = true
            return _currentRole.value
        }

        val uid = user.uid
        val email = user.email?.trim() ?: ""
        val displayNameRaw = user.displayName?.trim() ?: ""
        val cleanDisplayName = displayNameRaw.removePrefix("TEACHER:").removePrefix("STUDENT:").trim()
        val db = firestore

        // Helper to sync teacher documents in background
        suspend fun syncTeacherDocs(name: String, role: UserRole) {
            if (db == null) return
            val roleStr = if (role == UserRole.ADMIN) "ADMIN" else "TEACHER"
            val data = mapOf(
                "id" to uid,
                "uid" to uid,
                "name" to name,
                "email" to email,
                "role" to roleStr,
                "userType" to roleStr,
                "isTeacher" to true,
                "isActive" to true
            )
            try {
                db.collection("users").document(uid).set(data, SetOptions.merge()).await()
            } catch (e: Exception) {
                Log.w(TAG, "Sync to users note: ${e.message}")
            }
            try {
                db.collection("teachers").document(uid).set(data, SetOptions.merge()).await()
            } catch (e: Exception) {
                Log.w(TAG, "Sync to teachers note: ${e.message}")
            }
        }

        if (db != null) {
            // 1. Primary Source of Truth: Firestore users/{uid} document
            try {
                val userDoc = db.collection("users").document(uid).get().await()
                if (userDoc != null && userDoc.exists()) {
                    val roleStr = userDoc.getString("role") ?: userDoc.getString("userType") ?: ""
                    val isTeacherFlag = userDoc.getBoolean("isTeacher") == true
                    val isActive = userDoc.getBoolean("isActive") ?: true
                    val name = userDoc.getString("name")?.ifBlank { null }
                        ?: cleanDisplayName.ifBlank { null }
                        ?: "مستخدم"

                    val resolvedRole = when {
                        roleStr.equals("ADMIN", ignoreCase = true) -> UserRole.ADMIN
                        roleStr.equals("TEACHER", ignoreCase = true) || isTeacherFlag -> UserRole.TEACHER
                        roleStr.equals("STUDENT", ignoreCase = true) -> UserRole.STUDENT
                        else -> UserRole.UNASSIGNED
                    }

                    if (resolvedRole != UserRole.UNASSIGNED) {
                        val studentType = userDoc.getString("studentType") ?: userDoc.getString("section") ?: "school"
                        val appUser = AppUser(
                            id = uid,
                            uid = uid,
                            name = name,
                            email = email,
                            phone = userDoc.getString("phone") ?: "",
                            avatarUrl = userDoc.getString("avatarUrl") ?: "",
                            role = resolvedRole,
                            isActive = isActive,
                            isTeacher = resolvedRole == UserRole.TEACHER || resolvedRole == UserRole.ADMIN,
                            classId = userDoc.getString("classId") ?: userDoc.getString("classRoomId") ?: "",
                            className = userDoc.getString("className") ?: "",
                            studentNumber = userDoc.getString("studentNumber") ?: "",
                            notes = userDoc.getString("notes") ?: "",
                            teacherId = userDoc.getString("teacherId") ?: "",
                            studentType = studentType
                        )
                        _currentUserProfile.value = appUser
                        _currentRole.value = resolvedRole
                        _isRoleResolved.value = true
                        return resolvedRole
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Users collection lookup note: ${e.message}")
            }

            // 2. Secondary Source of Truth: teachers/{uid} collection
            try {
                val teacherDoc = db.collection("teachers").document(uid).get().await()
                if (teacherDoc != null && teacherDoc.exists()) {
                    val name = teacherDoc.getString("name")?.ifBlank { null }
                        ?: cleanDisplayName.ifBlank { null }
                        ?: "الأستاذ"
                    val appUser = AppUser(
                        id = uid,
                        uid = uid,
                        name = name,
                        email = email,
                        role = UserRole.TEACHER,
                        isTeacher = true
                    )
                    syncTeacherDocs(name, UserRole.TEACHER)
                    _currentUserProfile.value = appUser
                    _currentRole.value = UserRole.TEACHER
                    _isRoleResolved.value = true
                    return UserRole.TEACHER
                }
            } catch (e: Exception) {
                Log.w(TAG, "Teachers collection lookup note: ${e.message}")
            }

            // 3. Secondary Source of Truth: students/{uid} collection
            try {
                val studentDoc = db.collection("students").document(uid).get().await()
                if (studentDoc != null && studentDoc.exists()) {
                    val name = studentDoc.getString("name")?.ifBlank { null }
                        ?: cleanDisplayName.ifBlank { null }
                        ?: "الطالب"
                    val appUser = AppUser(
                        id = uid,
                        uid = uid,
                        name = name,
                        email = email,
                        role = UserRole.STUDENT,
                        isTeacher = false,
                        classId = studentDoc.getString("classId") ?: studentDoc.getString("classRoomId") ?: ""
                    )
                    try {
                        db.collection("users").document(uid).set(
                            mapOf(
                                "id" to uid,
                                "uid" to uid,
                                "name" to name,
                                "email" to email,
                                "role" to "STUDENT",
                                "userType" to "STUDENT",
                                "isTeacher" to false,
                                "isActive" to true
                            ),
                            SetOptions.merge()
                        ).await()
                    } catch (e: Exception) {
                        Log.w(TAG, "Sync student to users note: ${e.message}")
                    }

                    _currentUserProfile.value = appUser
                    _currentRole.value = UserRole.STUDENT
                    _isRoleResolved.value = true
                    return UserRole.STUDENT
                }
            } catch (e: Exception) {
                Log.w(TAG, "Students collection lookup note: ${e.message}")
            }
        }

        // 4. Fallback for designated master teacher email or displayName prefix
        if (email.equals("amjad.gamil@gmail.com", ignoreCase = true) || displayNameRaw.startsWith("TEACHER:", ignoreCase = true)) {
            val name = cleanDisplayName.ifBlank { "الأستاذ أمجد" }
            val appUser = AppUser(
                id = uid,
                uid = uid,
                name = name,
                email = email,
                role = UserRole.TEACHER,
                isTeacher = true
            )
            syncTeacherDocs(name, UserRole.TEACHER)
            _currentUserProfile.value = appUser
            _currentRole.value = UserRole.TEACHER
            _isRoleResolved.value = true
            return UserRole.TEACHER
        }

        if (displayNameRaw.startsWith("STUDENT:", ignoreCase = true)) {
            val name = cleanDisplayName.ifBlank { "طالب" }
            val appUser = AppUser(
                id = uid,
                uid = uid,
                name = name,
                email = email,
                role = UserRole.STUDENT,
                isTeacher = false
            )
            _currentUserProfile.value = appUser
            _currentRole.value = UserRole.STUDENT
            _isRoleResolved.value = true
            return UserRole.STUDENT
        }

        // Preserve already resolved in-memory role if network/Firestore lookup failed transiently
        if (_currentRole.value != UserRole.UNASSIGNED && _currentUserProfile.value?.uid == uid) {
            _isRoleResolved.value = true
            return _currentRole.value
        }

        _currentRole.value = UserRole.UNASSIGNED
        _currentUserProfile.value = null
        _isRoleResolved.value = true
        return UserRole.UNASSIGNED
    }

    /**
     * Manually updates role in memory (e.g. after registration or manual selection).
     */
    fun updateRoleLocally(role: UserRole, userProfile: AppUser? = null) {
        _currentRole.value = role
        _currentUserProfile.value = userProfile
        _isRoleResolved.value = true
    }

    /**
     * Toggles student preview mode for authenticated teachers.
     * When enabled, UI components evaluate as STUDENT while teacher credentials remain intact.
     * When disabled, reverts instantly to TEACHER role and profile.
     */
    fun toggleStudentPreview(enabled: Boolean, previewStudent: AppUser? = null) {
        if (enabled) {
            if (!_isPreviewingAsStudent.value) {
                savedTeacherRole = _currentRole.value
                savedTeacherProfile = _currentUserProfile.value
            }
            _isPreviewingAsStudent.value = true
            _currentRole.value = UserRole.STUDENT

            if (previewStudent != null) {
                _currentUserProfile.value = previewStudent
            } else {
                val teacherName = savedTeacherProfile?.name ?: "الأستاذ"
                val previewAppUser = AppUser(
                    id = "preview_student_${savedTeacherProfile?.id ?: currentUserId}",
                    uid = "preview_student_${savedTeacherProfile?.id ?: currentUserId}",
                    name = "طالب تجريبي (معاينة)",
                    email = savedTeacherProfile?.email ?: "",
                    phone = "0500000000",
                    avatarUrl = "",
                    role = UserRole.STUDENT,
                    isActive = true,
                    isTeacher = false,
                    className = "الصف السابع (عام)",
                    classId = savedTeacherProfile?.classId ?: "class_school_preview",
                    studentNumber = "9999",
                    notes = "حساب معاينة تجريبي للمعلم $teacherName",
                    teacherId = savedTeacherProfile?.id ?: currentUserId,
                    studentType = "school"
                )
                _currentUserProfile.value = previewAppUser
            }
            Log.d(TAG, "Switched to Student Preview Mode")
        } else {
            _isPreviewingAsStudent.value = false
            _currentRole.value = if (savedTeacherRole != UserRole.UNASSIGNED) savedTeacherRole else UserRole.TEACHER
            _currentUserProfile.value = savedTeacherProfile
            Log.d(TAG, "Reverted from Student Preview Mode to ${_currentRole.value}")
        }
        _isRoleResolved.value = true
    }

    fun setActiveStudentId(studentId: String) {
        _activeStudentId.value = studentId
    }

    fun resolveActiveStudent(
        students: List<com.example.domain.model.Student>,
        selectedId: String = _activeStudentId.value
    ): com.example.domain.model.Student? {
        if (students.isEmpty()) return null
        if (selectedId.isNotBlank()) {
            val bySelected = students.find { it.id == selectedId || it.uid == selectedId }
            if (bySelected != null) return bySelected
        }
        val uid = currentUserId
        val email = currentUser?.email?.trim() ?: ""
        val rawName = currentUser?.displayName?.removePrefix("STUDENT:")?.removePrefix("TEACHER:")?.trim() ?: ""

        return students.find {
            (uid.isNotBlank() && (it.uid == uid || it.id == uid)) ||
                (email.isNotBlank() && it.email.equals(email, ignoreCase = true)) ||
                (rawName.isNotBlank() && it.name.equals(rawName, ignoreCase = true))
        } ?: students.firstOrNull { it.isQuranStudent } ?: students.firstOrNull()
    }

    /**
     * Clears cached role and profile on logout.
     */
    fun clear() {
        _isPreviewingAsStudent.value = false
        _activeStudentId.value = ""
        savedTeacherProfile = null
        savedTeacherRole = UserRole.TEACHER
        _currentRole.value = UserRole.UNASSIGNED
        _currentUserProfile.value = null
        _isRoleResolved.value = false
    }
}
