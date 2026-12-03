package com.example.data.source

import android.util.Log
import com.example.data.FirebaseInitializer
import com.example.domain.model.AuditLog
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreAuditLogDataSource(
    private val firestore: FirebaseFirestore = FirebaseInitializer.firestore,
    private val auth: FirebaseAuth = FirebaseInitializer.auth
) {
    private val tag = "FirestoreAuditDS"
    private val collection by lazy { firestore.collection("audit_logs") }

    fun getAuditLogs(): Flow<List<AuditLog>> = callbackFlow {
        val teacherId = try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" }
        if (teacherId.isBlank()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val listener = try {
            collection
                .whereEqualTo("userId", teacherId)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(100)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(tag, "Firestore getAuditLogs note: ${error.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val logs = snapshot?.documents?.mapNotNull { it.toObject(AuditLog::class.java)?.copy(id = it.id) } ?: emptyList()
                    trySend(logs)
                }
        } catch (e: Exception) {
            Log.w(tag, "Exception in getAuditLogs: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    suspend fun logAction(actionType: String, targetId: String, targetName: String, details: String) {
        try {
            val user = auth.currentUser ?: return
            val userName = user.displayName?.removePrefix("TEACHER:") ?: "أستاذ"
            val log = AuditLog(
                id = "",
                actionType = actionType,
                userId = user.uid,
                userName = userName,
                targetId = targetId,
                targetName = targetName,
                timestamp = System.currentTimeMillis(),
                details = details
            )
            collection.add(log).await()
        } catch (e: Exception) {
            Log.e(tag, "Failed to log action", e)
        }
    }
}
