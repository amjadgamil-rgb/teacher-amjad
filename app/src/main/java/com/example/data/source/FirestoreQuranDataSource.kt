package com.example.data.source

import android.util.Log
import com.example.data.FirebaseInitializer
import com.example.domain.model.MemorizationPlanStatus
import com.example.domain.model.Notification
import com.example.domain.model.NotificationType
import com.example.domain.model.PerformanceLevel
import com.example.domain.model.QuranMemorizationPlan
import com.example.domain.model.QuranRecitationRecord
import com.example.domain.model.RecitationType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class FirestoreQuranDataSource(
    private val firestore: FirebaseFirestore = FirebaseInitializer.firestore,
    private val auth: FirebaseAuth = FirebaseInitializer.auth
) {
    private val tag = "FirestoreQuranDS"
    private val recitationsCollection by lazy { firestore.collection("quran_recitations") }
    private val plansCollection by lazy { firestore.collection("quran_plans") }
    private val notificationsCollection by lazy { firestore.collection("notifications") }

    private fun parseRecitationDocs(snapshot: com.google.firebase.firestore.QuerySnapshot?): List<QuranRecitationRecord> {
        if (snapshot == null) return emptyList()
        return snapshot.documents.mapNotNull { doc ->
            try {
                val obj = doc.toObject(QuranRecitationRecord::class.java)?.copy(id = doc.id)
                if (obj != null && obj.studentId.startsWith("std_quran_")) null else obj
            } catch (e: Exception) {
                Log.w(tag, "Skipping malformed QuranRecitationRecord ${doc.id}: ${e.message}")
                null
            }
        }
    }

    fun getRecitations(
        teacherId: String? = null,
        studentId: String? = null,
        classId: String? = null
    ): Flow<List<QuranRecitationRecord>> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val currentTeacherId = teacherId ?: currentUser.uid
        val listener = try {
            recitationsCollection
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(tag, "Firestore getRecitations note: ${error.message}")
                        // Fallback without ordering in case index is building
                        recitationsCollection.addSnapshotListener { fallbackSnapshot, fallbackError ->
                            if (fallbackError != null) {
                                trySend(emptyList())
                            } else if (fallbackSnapshot != null) {
                                val records = parseRecitationDocs(fallbackSnapshot)
                                val filtered = filterRecitations(records, currentTeacherId, studentId, classId)
                                    .sortedByDescending { it.createdAt }
                                trySend(filtered)
                            }
                        }
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val records = parseRecitationDocs(snapshot)
                        val filtered = filterRecitations(records, currentTeacherId, studentId, classId)
                        trySend(filtered)
                    }
                }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching getRecitations listener: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    private fun filterRecitations(
        records: List<QuranRecitationRecord>,
        teacherId: String?,
        studentId: String?,
        classId: String?
    ): List<QuranRecitationRecord> {
        return records.filter { record ->
            val matchTeacher = teacherId.isNullOrBlank() ||
                record.teacherId.isBlank() ||
                record.teacherId == "amjad_teacher_default" ||
                record.teacherId == teacherId
            val matchStudent = studentId.isNullOrBlank() || record.studentId == studentId
            val matchClass = classId.isNullOrBlank() || record.classId == classId
            matchTeacher && matchStudent && matchClass
        }
    }

    fun getStudentRecitations(studentId: String): Flow<List<QuranRecitationRecord>> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (studentId.isBlank() || currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val listener = try {
            recitationsCollection
                .whereEqualTo("studentId", studentId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(tag, "Firestore getStudentRecitations note: ${error.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val records = parseRecitationDocs(snapshot)
                            .sortedByDescending { it.createdAt }
                        trySend(records)
                    }
                }
        } catch (e: Exception) {
            Log.w(tag, "Exception in getStudentRecitations: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    fun getRecitationById(id: String): Flow<QuranRecitationRecord?> = callbackFlow {
        val listener = try {
            recitationsCollection.document(id).addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null || !snapshot.exists()) {
                    trySend(null)
                } else {
                    val rec = try {
                        snapshot.toObject(QuranRecitationRecord::class.java)?.copy(id = snapshot.id)
                    } catch (e: Exception) {
                        null
                    }
                    trySend(rec)
                }
            }
        } catch (e: Exception) {
            trySend(null)
            null
        }
        awaitClose { listener?.remove() }
    }

    suspend fun saveRecitationRecord(record: QuranRecitationRecord) {
        try {
            val teacherId = if (record.teacherId.isNotBlank()) {
                record.teacherId
            } else {
                try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" }
            }

            val docId = if (record.id.isNotBlank()) record.id else recitationsCollection.document().id
            val now = System.currentTimeMillis()
            val memErr = if (record.memorizationErrors > 0) record.memorizationErrors else record.errorBreakdown.memorizationErrors
            val tajErr = if (record.tajweedErrors > 0) record.tajweedErrors else record.errorBreakdown.tajweedErrors
            val recErr = if (record.recitationErrors > 0) record.recitationErrors else record.errorBreakdown.recitationErrors
            val waqfErr = if (record.waqfErrors > 0) record.waqfErrors else record.errorBreakdown.waqfErrors
            val totalErr = if (record.totalErrors > 0) record.totalErrors else (memErr + tajErr + recErr + waqfErr + record.errorBreakdown.totalErrors)
            val sName = record.surahName.ifBlank { record.surah }
            val nText = record.teacherNotes.ifBlank { record.notes }

            val finalRecord = record.copy(
                id = docId,
                teacherId = teacherId,
                surah = sName,
                surahName = sName,
                notes = nText,
                teacherNotes = nText,
                memorizationErrors = memErr,
                tajweedErrors = tajErr,
                recitationErrors = recErr,
                waqfErrors = waqfErr,
                totalErrors = totalErr,
                createdAt = if (record.createdAt > 0) record.createdAt else now,
                updatedAt = now
            )

            recitationsCollection.document(docId).set(finalRecord, SetOptions.merge()).await()
            Log.d(tag, "Saved recitation record $docId for student ${record.studentName}")

            // If linked to a plan, update the plan to completed
            if (!record.planId.isNullOrBlank()) {
                try {
                    plansCollection.document(record.planId).update(
                        mapOf(
                            "status" to MemorizationPlanStatus.COMPLETED.name,
                            "completedDate" to record.date,
                            "updatedAt" to now
                        )
                    ).await()
                } catch (e: Exception) {
                    Log.w(tag, "Could not auto-complete linked plan ${record.planId}", e)
                }
            }

            // Create appropriate notification for the student
            sendRecitationNotification(finalRecord)
        } catch (e: Exception) {
            Log.e(tag, "Error saving recitation record", e)
            throw e
        }
    }

    private suspend fun sendRecitationNotification(record: QuranRecitationRecord) {
        try {
            val notifId = UUID.randomUUID().toString()
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val timeFormat = SimpleDateFormat("HH:mm", Locale.US)
            val currentDate = dateFormat.format(Date())
            val currentTime = timeFormat.format(Date())

            val (title, content, type) = Triple(
                "تم تسجيل جلسة تسميع جديدة",
                "تم تسجيل تسميع سورة ${record.surahName} (الآيات ${record.fromAyah}-${record.toAyah}) بدرجة ${record.score}% بتاريخ ${record.date}",
                NotificationType.QURAN_RECITATION
            )

            val notification = Notification(
                id = notifId,
                notificationId = notifId,
                recipientId = record.studentId,
                recipientRole = "student",
                title = title,
                content = content,
                message = title,
                body = content,
                type = type,
                date = currentDate,
                time = currentTime,
                sender = "الأستاذ أمجد",
                senderId = record.teacherId,
                teacherId = record.teacherId,
                userId = record.studentId,
                targetUserId = record.studentId,
                isRead = false,
                targetId = record.classId,
                relatedId = record.id,
                relatedItemId = record.id,
                referenceId = record.id,
                relatedType = "quran",
                createdAt = System.currentTimeMillis()
            )

            notificationsCollection.document(notifId).set(notification).await()
        } catch (e: Exception) {
            Log.w(tag, "Failed to send recitation notification", e)
        }
    }

    suspend fun deleteRecitationRecord(id: String) {
        try {
            recitationsCollection.document(id).delete().await()
        } catch (e: Exception) {
            Log.e(tag, "Error deleting recitation record", e)
            throw e
        }
    }

    // --- Memorization Plans ---

    private fun parsePlanDocs(snapshot: com.google.firebase.firestore.QuerySnapshot?): List<QuranMemorizationPlan> {
        if (snapshot == null) return emptyList()
        return snapshot.documents.mapNotNull { doc ->
            try {
                val obj = doc.toObject(QuranMemorizationPlan::class.java)?.copy(id = doc.id)
                if (obj != null && obj.studentId.startsWith("std_quran_")) null else obj
            } catch (e: Exception) {
                Log.w(tag, "Skipping malformed QuranMemorizationPlan ${doc.id}: ${e.message}")
                null
            }
        }
    }

    fun getMemorizationPlans(
        teacherId: String? = null,
        studentId: String? = null,
        classId: String? = null
    ): Flow<List<QuranMemorizationPlan>> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val currentTeacherId = teacherId ?: currentUser.uid
        val listener = try {
            plansCollection
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(tag, "Firestore getMemorizationPlans note: ${error.message}")
                        plansCollection.addSnapshotListener { fallbackSnapshot, _ ->
                            if (fallbackSnapshot != null) {
                                val plans = parsePlanDocs(fallbackSnapshot)
                                val filtered = filterPlans(plans, currentTeacherId, studentId, classId)
                                    .sortedByDescending { it.createdAt }
                                trySend(filtered)
                            } else {
                                trySend(emptyList())
                            }
                        }
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val plans = parsePlanDocs(snapshot)
                        val filtered = filterPlans(plans, currentTeacherId, studentId, classId)
                        trySend(filtered)
                    }
                }
        } catch (e: Exception) {
            Log.w(tag, "Exception in getMemorizationPlans: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    private fun filterPlans(
        plans: List<QuranMemorizationPlan>,
        teacherId: String?,
        studentId: String?,
        classId: String?
    ): List<QuranMemorizationPlan> {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = dateFormat.format(Date())

        return plans.map { plan ->
            // Check if plan is delayed dynamically based on date
            if (plan.status != MemorizationPlanStatus.COMPLETED &&
                plan.expectedDate.isNotBlank() &&
                plan.expectedDate < todayStr
            ) {
                plan.copy(status = MemorizationPlanStatus.DELAYED)
            } else {
                plan
            }
        }.filter { plan ->
            val matchTeacher = teacherId.isNullOrBlank() ||
                plan.teacherId.isBlank() ||
                plan.teacherId == "amjad_teacher_default" ||
                plan.teacherId == teacherId
            val matchStudent = studentId.isNullOrBlank() || plan.studentId == studentId
            val matchClass = classId.isNullOrBlank() || plan.classId == classId
            matchTeacher && matchStudent && matchClass
        }
    }

    fun getStudentPlans(studentId: String): Flow<List<QuranMemorizationPlan>> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (studentId.isBlank() || currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val listener = try {
            plansCollection
                .whereEqualTo("studentId", studentId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(tag, "Firestore getStudentPlans note: ${error.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val plans = parsePlanDocs(snapshot)
                            .sortedByDescending { it.createdAt }
                        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                        val todayStr = dateFormat.format(Date())
                        val adjusted = plans.map { plan ->
                            if (plan.status != MemorizationPlanStatus.COMPLETED &&
                                plan.expectedDate.isNotBlank() &&
                                plan.expectedDate < todayStr
                            ) {
                                plan.copy(status = MemorizationPlanStatus.DELAYED)
                            } else {
                                plan
                            }
                        }
                        trySend(adjusted)
                    }
                }
        } catch (e: Exception) {
            Log.w(tag, "Exception in getStudentPlans: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    suspend fun saveMemorizationPlan(plan: QuranMemorizationPlan) {
        try {
            val teacherId = if (plan.teacherId.isNotBlank()) {
                plan.teacherId
            } else {
                try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" }
            }

            val docId = if (plan.id.isNotBlank()) plan.id else plansCollection.document().id
            val now = System.currentTimeMillis()
            val finalPlan = plan.copy(
                id = docId,
                teacherId = teacherId,
                createdAt = if (plan.createdAt > 0) plan.createdAt else now,
                updatedAt = now
            )

            plansCollection.document(docId).set(finalPlan, SetOptions.merge()).await()
            Log.d(tag, "Saved memorization plan $docId")

            // Send notification to student about the new or updated plan
            sendPlanNotification(finalPlan)
        } catch (e: Exception) {
            Log.e(tag, "Error saving memorization plan", e)
            throw e
        }
    }

    private suspend fun sendPlanNotification(plan: QuranMemorizationPlan) {
        try {
            val notifId = UUID.randomUUID().toString()
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val timeFormat = SimpleDateFormat("HH:mm", Locale.US)
            val currentDate = dateFormat.format(Date())
            val currentTime = timeFormat.format(Date())

            val title = "خطة حفظ قرآن جديدة 📖"
            val content = "تم تعيين خطة ${plan.type.displayName} لسورة ${plan.surahName} (الآيات ${plan.fromAyah}-${plan.toAyah})، الموعد المتوقع: ${plan.expectedDate}."

            val notification = Notification(
                id = notifId,
                notificationId = notifId,
                title = title,
                content = content,
                message = content,
                type = NotificationType.QURAN_PLAN_REMINDER,
                date = currentDate,
                time = currentTime,
                sender = "الأستاذ أمجد",
                userId = plan.studentId,
                targetUserId = plan.studentId,
                isRead = false,
                targetId = plan.classId,
                relatedId = plan.id,
                relatedItemId = plan.id,
                relatedType = "quran_plan",
                createdAt = System.currentTimeMillis()
            )

            notificationsCollection.document(notifId).set(notification).await()
        } catch (e: Exception) {
            Log.w(tag, "Failed to send plan notification", e)
        }
    }

    suspend fun deleteMemorizationPlan(id: String) {
        try {
            plansCollection.document(id).delete().await()
        } catch (e: Exception) {
            Log.e(tag, "Error deleting memorization plan", e)
            throw e
        }
    }

    suspend fun updatePlanStatus(planId: String, status: MemorizationPlanStatus) {
        try {
            val now = System.currentTimeMillis()
            val updateMap = mutableMapOf<String, Any>(
                "status" to status.name,
                "updatedAt" to now
            )
            if (status == MemorizationPlanStatus.COMPLETED) {
                val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                updateMap["completedDate"] = dateFormat.format(Date())
            }
            plansCollection.document(planId).update(updateMap).await()
        } catch (e: Exception) {
            Log.e(tag, "Error updating plan status", e)
            throw e
        }
    }
}
