package com.example.data.source

import android.util.Log
import com.example.data.FirebaseInitializer
import com.example.domain.model.AppUser
import com.example.domain.model.InstitutionSettings
import com.example.domain.model.UserRole
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreSettingsDataSource(
    private val firestore: FirebaseFirestore = FirebaseInitializer.firestore,
    private val auth: FirebaseAuth = FirebaseInitializer.auth
) {
    private val tag = "FirestoreSettingsDS"
    private val settingsCollection by lazy { firestore.collection("settings") }
    private val usersCollection by lazy { firestore.collection("users") }
    private val teachersCollection by lazy { firestore.collection("teachers") }
    private val studentsCollection by lazy { firestore.collection("students") }

    fun getInstitutionSettings(): Flow<InstitutionSettings> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (currentUser == null) {
            trySend(InstitutionSettings())
            awaitClose { }
            return@callbackFlow
        }
        val docRef = settingsCollection.document("institution")
        val listener = try {
            docRef.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(tag, "Firestore getInstitutionSettings note: ${error.message}")
                    trySend(InstitutionSettings())
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val settings = snapshot.toObject(InstitutionSettings::class.java) ?: InstitutionSettings()
                    trySend(settings)
                } else {
                    trySend(InstitutionSettings())
                }
            }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching institution settings listener: ${e.message}")
            trySend(InstitutionSettings())
            null
        }
        awaitClose { listener?.remove() }
    }

    suspend fun saveInstitutionSettings(settings: InstitutionSettings) {
        try {
            val updated = settings.copy(
                id = "institution",
                updatedAt = System.currentTimeMillis()
            )
            settingsCollection.document("institution").set(updated, SetOptions.merge()).await()
        } catch (e: Exception) {
            Log.e(tag, "Error saving institution settings", e)
            throw e
        }
    }

    fun getUserProfile(userId: String = ""): Flow<AppUser?> = callbackFlow {
        val targetId = userId.ifBlank { try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" } }
        if (targetId.isBlank() || auth.currentUser == null) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }

        val listener = try {
            usersCollection.document(targetId).addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(tag, "Firestore getUserProfile note: ${error.message}")
                    trySend(null)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val roleStr = snapshot.getString("role") ?: "STUDENT"
                    val role = try {
                        UserRole.valueOf(roleStr.uppercase())
                    } catch (e: Exception) {
                        if (snapshot.getBoolean("isTeacher") == true) UserRole.TEACHER else UserRole.STUDENT
                    }
                    val user = AppUser(
                        id = snapshot.id,
                        uid = snapshot.getString("uid") ?: snapshot.id,
                        name = snapshot.getString("name") ?: snapshot.getString("displayName") ?: "",
                        email = snapshot.getString("email") ?: "",
                        phone = snapshot.getString("phone") ?: "",
                        avatarUrl = snapshot.getString("avatarUrl") ?: snapshot.getString("photoUrl") ?: "",
                        role = role,
                        isActive = snapshot.getBoolean("isActive") ?: true,
                        isTeacher = snapshot.getBoolean("isTeacher") ?: (role == UserRole.TEACHER || role == UserRole.ADMIN),
                        classId = snapshot.getString("classId") ?: "",
                        className = snapshot.getString("className") ?: snapshot.getString("classRoom") ?: "",
                        studentNumber = snapshot.getString("studentNumber") ?: "",
                        notes = snapshot.getString("notes") ?: "",
                        teacherId = snapshot.getString("teacherId") ?: "",
                        createdAt = snapshot.getLong("createdAt") ?: 0L,
                        updatedAt = snapshot.getLong("updatedAt") ?: 0L
                    )
                    trySend(user)
                } else {
                    // Fallback to auth current user
                    val authUser = try { auth.currentUser } catch (e: Exception) { null }
                    if (authUser != null && authUser.uid == targetId) {
                        val isTeacher = authUser.displayName?.startsWith("TEACHER:") == true
                        trySend(
                            AppUser(
                                id = authUser.uid,
                                uid = authUser.uid,
                                name = authUser.displayName?.removePrefix("TEACHER:")?.removePrefix("STUDENT:") ?: "",
                                email = authUser.email ?: "",
                                role = if (isTeacher) UserRole.TEACHER else UserRole.STUDENT,
                                isTeacher = isTeacher,
                                isActive = true
                            )
                        )
                    } else {
                        trySend(null)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching user profile listener: ${e.message}")
            trySend(null)
            null
        }
        awaitClose { listener?.remove() }
    }

    suspend fun updateUserProfile(user: AppUser) {
        try {
            val targetId = user.effectiveUid.ifBlank { auth.currentUser?.uid ?: return }
            val updates = mutableMapOf<String, Any>(
                "name" to user.name,
                "phone" to user.phone,
                "avatarUrl" to user.avatarUrl,
                "updatedAt" to System.currentTimeMillis()
            )
            if (user.notes.isNotBlank()) {
                updates["notes"] = user.notes
            }
            usersCollection.document(targetId).set(updates, SetOptions.merge()).await()
            
            // Also update teachers or students collection if relevant
            if (user.isTeacherOrAdmin) {
                teachersCollection.document(targetId).set(
                    mapOf(
                        "name" to user.name,
                        "phone" to user.phone,
                        "avatarUrl" to user.avatarUrl,
                        "updatedAt" to System.currentTimeMillis()
                    ),
                    SetOptions.merge()
                ).await()
            }
        } catch (e: Exception) {
            Log.e(tag, "Error updating user profile", e)
            throw e
        }
    }

    fun getAllUsers(teacherId: String = ""): Flow<List<AppUser>> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val targetTeacherId = teacherId.ifBlank { currentUser.uid }
        
        val listener = try {
            usersCollection.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(tag, "Firestore getAllUsers note: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val users = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        val roleStr = doc.getString("role") ?: "STUDENT"
                        val role = try {
                            UserRole.valueOf(roleStr.uppercase())
                        } catch (e: Exception) {
                            if (doc.getBoolean("isTeacher") == true) UserRole.TEACHER else UserRole.STUDENT
                        }
                        val userTeacherId = doc.getString("teacherId") ?: ""
                        // Filter by teacher if teacherId is present, or return all if admin/unrestricted
                        if (targetTeacherId.isBlank() || userTeacherId.isBlank() || userTeacherId == targetTeacherId || doc.id == targetTeacherId) {
                            AppUser(
                                id = doc.id,
                                uid = doc.getString("uid") ?: doc.id,
                                name = doc.getString("name") ?: doc.getString("displayName") ?: "",
                                email = doc.getString("email") ?: "",
                                phone = doc.getString("phone") ?: "",
                                avatarUrl = doc.getString("avatarUrl") ?: doc.getString("photoUrl") ?: "",
                                role = role,
                                isActive = doc.getBoolean("isActive") ?: true,
                                isTeacher = doc.getBoolean("isTeacher") ?: (role == UserRole.TEACHER || role == UserRole.ADMIN),
                                classId = doc.getString("classId") ?: "",
                                className = doc.getString("className") ?: doc.getString("classRoom") ?: "",
                                studentNumber = doc.getString("studentNumber") ?: "",
                                notes = doc.getString("notes") ?: "",
                                teacherId = userTeacherId,
                                createdAt = doc.getLong("createdAt") ?: 0L,
                                updatedAt = doc.getLong("updatedAt") ?: 0L
                            )
                        } else null
                    } catch (e: Exception) {
                        null
                    }
                } ?: emptyList()
                trySend(users)
            }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching all users listener: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    suspend fun setUserActiveStatus(userId: String, isActive: Boolean) {
        try {
            usersCollection.document(userId).update(
                mapOf(
                    "isActive" to isActive,
                    "updatedAt" to System.currentTimeMillis()
                )
            ).await()
            // Also sync in students collection if student doc exists with matching id or uid
            try {
                studentsCollection.document(userId).update(
                    mapOf(
                        "status" to if (isActive) "ACTIVE" else "INACTIVE",
                        "updatedAt" to System.currentTimeMillis()
                    )
                ).await()
            } catch (e: Exception) {
                // Ignore if not present in students collection
            }
        } catch (e: Exception) {
            Log.e(tag, "Error setting user active status", e)
            throw e
        }
    }
}
