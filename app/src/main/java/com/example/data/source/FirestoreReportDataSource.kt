package com.example.data.source

import android.util.Log
import com.example.data.FirebaseInitializer
import com.example.domain.model.SavedReport
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FirestoreReportDataSource(
    private val firestore: FirebaseFirestore = FirebaseInitializer.firestore,
    private val auth: FirebaseAuth = FirebaseInitializer.auth
) {
    private val tag = "FirestoreReportDS"
    private val reportsCollection by lazy { firestore.collection("saved_reports") }

    private fun parseReportDocs(snapshot: com.google.firebase.firestore.QuerySnapshot?): List<SavedReport> {
        if (snapshot == null) return emptyList()
        return snapshot.documents.mapNotNull { doc ->
            try {
                doc.toObject(SavedReport::class.java)?.copy(id = doc.id)
            } catch (e: Exception) {
                null
            }
        }
    }

    fun getSavedReports(teacherId: String? = null): Flow<List<SavedReport>> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val currentTeacherId = teacherId ?: currentUser.uid
        val listener = try {
            reportsCollection
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(tag, "Firestore getSavedReports note: ${error.message}")
                        reportsCollection.addSnapshotListener { fallbackSnapshot, fallbackError ->
                            if (fallbackError != null) {
                                trySend(emptyList())
                            } else if (fallbackSnapshot != null) {
                                val reports = parseReportDocs(fallbackSnapshot)
                                val filtered = if (currentTeacherId.isNotBlank()) {
                                    reports.filter { it.teacherId.isEmpty() || it.teacherId == "amjad_teacher_default" || it.teacherId == currentTeacherId }
                                } else reports
                                trySend(filtered.sortedByDescending { it.createdAt })
                            }
                        }
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val reports = parseReportDocs(snapshot)
                        val filtered = if (currentTeacherId.isNotBlank()) {
                            reports.filter { it.teacherId.isEmpty() || it.teacherId == "amjad_teacher_default" || it.teacherId == currentTeacherId }
                        } else reports
                        trySend(filtered)
                    }
                }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching getSavedReports listener: ${e.message}")
            trySend(emptyList())
            null
        }

        awaitClose { listener?.remove() }
    }

    suspend fun saveReport(report: SavedReport) {
        try {
            val reportId = if (report.id.isBlank()) UUID.randomUUID().toString() else report.id
            val currentTeacherId = report.teacherId.ifBlank {
                try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" }
            }
            val finalReport = report.copy(
                id = reportId,
                teacherId = currentTeacherId,
                createdAt = if (report.createdAt > 0L) report.createdAt else System.currentTimeMillis()
            )
            reportsCollection.document(reportId).set(finalReport, SetOptions.merge()).await()
        } catch (e: Exception) {
            Log.e(tag, "Error saving report log to Firestore", e)
        }
    }

    suspend fun deleteSavedReport(id: String) {
        try {
            reportsCollection.document(id).delete().await()
        } catch (e: Exception) {
            Log.e(tag, "Error deleting saved report $id", e)
        }
    }
}
