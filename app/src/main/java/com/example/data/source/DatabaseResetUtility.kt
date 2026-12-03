package com.example.data.source

import android.content.Context
import android.util.Log
import com.example.data.FirebaseInitializer
import com.example.data.local.AmjadAppDatabase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Utility responsible for performing a hard reset / complete database wipe
 * for the authenticated teacher across Firestore and local Room cache.
 */
class DatabaseResetUtility(
    private val firestore: FirebaseFirestore = FirebaseInitializer.firestore,
    private val auth: FirebaseAuth = FirebaseInitializer.auth,
    private val context: Context? = null
) {
    companion object {
        private const val TAG = "DatabaseResetUtility"
        private const val BATCH_CHUNK_SIZE = 450

        val TARGET_COLLECTIONS = listOf(
            "classes",
            "classrooms",
            "students",
            "attendance",
            "quran_recitations",
            "quran_plans",
            "assignments",
            "exams",
            "schedule_events"
        )
    }

    /**
     * Completely wipes all classes, students, and operational data for the current teacher.
     */
    suspend fun purgeAllDataForCurrentTeacher(): Result<Unit> = withContext(Dispatchers.IO) {
        val currentUid = auth.currentUser?.uid?.ifBlank { null }
        if (currentUid == null) {
            val errorMsg = "تعذر تحديد هوية المعلم الحالي: المستخدم غير مسجل دخول"
            Log.e(TAG, errorMsg)
            return@withContext Result.failure(IllegalStateException(errorMsg))
        }

        try {
            Log.i(TAG, "Starting hard purge for teacherId: $currentUid across ${TARGET_COLLECTIONS.size} collections...")

            for (collectionName in TARGET_COLLECTIONS) {
                try {
                    val querySnapshot = firestore.collection(collectionName)
                        .get()
                        .await()

                    val documents = querySnapshot.documents.filter { doc ->
                        val docTid = doc.getString("teacherId") ?: ""
                        docTid.isBlank() || docTid == currentUid || docTid == "amjad_teacher_default"
                    }
                    Log.d(TAG, "Found ${documents.size} documents to delete in collection: $collectionName")

                    if (documents.isNotEmpty()) {
                        val chunks = documents.chunked(BATCH_CHUNK_SIZE)
                        for ((chunkIndex, chunk) in chunks.withIndex()) {
                            val batch = firestore.batch()
                            for (doc in chunk) {
                                batch.delete(doc.reference)
                            }
                            batch.commit().await()
                            Log.d(TAG, "Committed deletion batch ${chunkIndex + 1}/${chunks.size} in $collectionName")
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Warning while purging collection '$collectionName': ${e.message}", e)
                }
            }

            // Also clear local Room cache if context is available
            context?.let { ctx ->
                try {
                    val db = AmjadAppDatabase.getDatabase(ctx)
                    db.studentDao().clearAllStudents()
                    db.studentDao().clearAllStudentNotes()
                    db.classRoomDao().clearAllClassRooms()
                    db.attendanceDao().clearAllAttendanceRecords()
                    db.quranDao().clearAllRecitations()
                    db.quranDao().clearAllPlans()
                    Log.i(TAG, "Successfully wiped local database cache.")
                } catch (e: Exception) {
                    Log.w(TAG, "Error clearing local cache during reset: ${e.message}")
                }
            }

            Log.i(TAG, "Hard purge completed successfully for teacherId: $currentUid")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to complete hard purge for teacherId: $currentUid", e)
            Result.failure(e)
        }
    }
}
