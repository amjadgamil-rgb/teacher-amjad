package com.example.data.repository

import android.util.Log
import com.example.data.FirebaseInitializer
import com.example.domain.model.Assignment
import com.example.domain.model.AssignmentStatus
import com.example.domain.model.Submission
import com.example.domain.model.SubmissionStatus
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FirestoreAssignmentDataSource(private val firestore: FirebaseFirestore = FirebaseInitializer.firestore) {

    private val tag = "FirestoreAssignmentDS"
    private val assignmentsCollection by lazy { firestore.collection("assignments") }
    private val submissionsCollection by lazy { firestore.collection("submissions") }

    fun getAssignments(): Flow<List<Assignment>> = callbackFlow {
        val listener = try {
            assignmentsCollection.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(tag, "Error in getAssignments snapshot listener", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val assignments = snapshot.toObjects(Assignment::class.java)
                    trySend(assignments)
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Exception attaching getAssignments listener", e)
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    fun getAssignmentById(id: String): Flow<Assignment?> = callbackFlow {
        val listener = try {
            assignmentsCollection.document(id).addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(tag, "Error in getAssignmentById snapshot listener", error)
                    trySend(null)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val assignment = snapshot.toObject(Assignment::class.java)
                    trySend(assignment)
                } else {
                    trySend(null)
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Exception attaching getAssignmentById listener", e)
            trySend(null)
            null
        }
        awaitClose { listener?.remove() }
    }

    suspend fun addAssignment(assignment: Assignment) {
        try {
            val docRef = if (assignment.id.isNotBlank()) assignmentsCollection.document(assignment.id) else assignmentsCollection.document()
            val assignmentWithId = assignment.copy(id = docRef.id, createdAt = System.currentTimeMillis())
            docRef.set(assignmentWithId).await()
            
            if (assignment.isPublished) {
                notifyStudentsAboutAssignment(assignmentWithId)
            }
        } catch (e: Exception) {
            Log.e(tag, "Error adding assignment", e)
        }
    }

    suspend fun updateAssignment(assignment: Assignment) {
        try {
            val oldDoc = assignmentsCollection.document(assignment.id).get().await()
            val oldStatus = oldDoc.getString("status")
            val updateData = assignment.copy(updatedAt = System.currentTimeMillis())
            assignmentsCollection.document(assignment.id).set(updateData).await()
            
            // If newly published from draft, notify students
            if (assignment.isPublished && oldStatus == AssignmentStatus.DRAFT.name) {
                notifyStudentsAboutAssignment(assignment)
            }
        } catch (e: Exception) {
            Log.e(tag, "Error updating assignment", e)
        }
    }

    suspend fun deleteAssignment(id: String) {
        try {
            // Delete assignment document
            assignmentsCollection.document(id).delete().await()
            // Delete associated submissions
            val subs = submissionsCollection.whereEqualTo("assignmentId", id).get().await()
            val batch = firestore.batch()
            for (doc in subs.documents) {
                batch.delete(doc.reference)
            }
            batch.commit().await()
        } catch (e: Exception) {
            Log.e(tag, "Error deleting assignment", e)
        }
    }

    private suspend fun notifyStudentsAboutAssignment(assignment: Assignment) {
        try {
            val db = FirebaseInitializer.firestore
            val now = System.currentTimeMillis()
            val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(now))
            val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now))
            val teacherId = assignment.teacherId

            val targetStudentIds: List<String> = if (assignment.studentIds.isNotEmpty()) {
                assignment.studentIds
            } else {
                val allStudentsSnap = db.collection("students").get().await()
                allStudentsSnap.documents.filter { doc ->
                    val sType = doc.getString("studentType") ?: ""
                    val cRoom = doc.getString("classRoom") ?: ""
                    val cId = doc.getString("classId") ?: ""
                    val isQuran = sType.equals("quran", ignoreCase = true) || cRoom.contains("حلقة") || cRoom.contains("ربيعة")
                    
                    if (assignment.isQuranAssignment) {
                        isQuran && (assignment.classId.isBlank() || cId == assignment.classId || cRoom == assignment.classRoom)
                    } else {
                        !isQuran && (assignment.classId.isBlank() || cId == assignment.classId || cRoom == assignment.classRoom)
                    }
                }.map { it.id }
            }

            val chunks = targetStudentIds.chunked(450)
            for (chunk in chunks) {
                val batch = db.batch()
                for (studentId in chunk) {
                    val notifRef = db.collection("notifications").document()
                    val notification = com.example.domain.model.Notification(
                        id = notifRef.id,
                        notificationId = notifRef.id,
                        recipientId = studentId,
                        title = "تم إضافة واجب جديد",
                        content = "تم إضافة واجب جديد: ${assignment.title} (${assignment.subject}) - موعد التسليم: ${assignment.dueDate}",
                        message = "تم إضافة واجب جديد: ${assignment.title}",
                        body = "تم إضافة واجب جديد: ${assignment.title} (${assignment.subject}) - موعد التسليم: ${assignment.dueDate}",
                        type = com.example.domain.model.NotificationType.NEW_ASSIGNMENT,
                        date = dateStr,
                        time = timeStr,
                        sender = "المعلم",
                        senderId = teacherId,
                        teacherId = teacherId,
                        userId = studentId,
                        targetUserId = studentId,
                        targetId = assignment.classId,
                        relatedId = assignment.id,
                        relatedItemId = assignment.id,
                        referenceId = assignment.id,
                        relatedType = "assignment",
                        isRead = false,
                        createdAt = now
                    )
                    batch.set(notifRef, notification)
                }
                batch.commit().await()
            }
        } catch (e: Exception) {
            Log.e(tag, "Error notifying students about assignment", e)
        }
    }

    fun getSubmissionsForAssignment(assignmentId: String): Flow<List<Submission>> = callbackFlow {
        val listener = try {
            submissionsCollection.whereEqualTo("assignmentId", assignmentId).addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(tag, "Error in getSubmissionsForAssignment listener", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val submissions = snapshot.toObjects(Submission::class.java)
                    trySend(submissions)
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Exception attaching getSubmissionsForAssignment listener", e)
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    fun getStudentSubmission(assignmentId: String, studentId: String): Flow<Submission?> = callbackFlow {
        val docId = "${assignmentId}_${studentId}"
        val listener = try {
            submissionsCollection.document(docId).addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(tag, "Error in getStudentSubmission listener", error)
                    trySend(null)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val submission = snapshot.toObject(Submission::class.java)
                    trySend(submission)
                } else {
                    // Try fallback query by assignmentId and studentId
                    submissionsCollection.whereEqualTo("assignmentId", assignmentId)
                        .whereEqualTo("studentId", studentId)
                        .limit(1)
                        .get()
                        .addOnSuccessListener { querySnap ->
                            if (!querySnap.isEmpty) {
                                trySend(querySnap.documents[0].toObject(Submission::class.java))
                            } else {
                                trySend(null)
                            }
                        }
                        .addOnFailureListener {
                            trySend(null)
                        }
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Exception attaching getStudentSubmission listener", e)
            trySend(null)
            null
        }
        awaitClose { listener?.remove() }
    }

    fun getStudentSubmissions(studentId: String): Flow<List<Submission>> = callbackFlow {
        val listener = try {
            submissionsCollection.whereEqualTo("studentId", studentId).addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(tag, "Error in getStudentSubmissions listener", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val submissions = snapshot.toObjects(Submission::class.java)
                    trySend(submissions)
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Exception attaching getStudentSubmissions listener", e)
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    fun getAllSubmissions(): Flow<List<Submission>> = callbackFlow {
        val teacherId = try { FirebaseInitializer.auth.currentUser?.uid ?: "" } catch (e: Exception) { "" }
        val listener = try {
            submissionsCollection.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(tag, "Error in getAllSubmissions listener", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val submissions = snapshot.toObjects(Submission::class.java)
                    val filtered = if (teacherId.isNotBlank()) {
                        submissions.filter { it.teacherId.isBlank() || it.teacherId == teacherId }
                    } else {
                        submissions
                    }
                    trySend(filtered)
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Exception attaching getAllSubmissions listener", e)
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    suspend fun addSubmission(submission: Submission) {
        try {
            val docId = if (submission.id.isNotBlank()) submission.id else "${submission.assignmentId}_${submission.studentId}"
            val submissionWithId = submission.copy(
                id = docId,
                submittedAt = if (submission.submittedAt > 0L) submission.submittedAt else System.currentTimeMillis()
            )
            submissionsCollection.document(docId).set(submissionWithId).await()
            updateAssignmentSubmissionCount(submission.assignmentId)

            // Notify teacher about new submission
            try {
                val db = FirebaseInitializer.firestore
                val assignDoc = assignmentsCollection.document(submission.assignmentId).get().await()
                val assignTitle = assignDoc.getString("title") ?: "الواجب"
                val teacherId = assignDoc.getString("teacherId") ?: submission.teacherId
                
                if (teacherId.isNotBlank()) {
                    val now = System.currentTimeMillis()
                    val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                    val timeFormat = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                    val dateStr = dateFormat.format(java.util.Date(now))
                    val timeStr = timeFormat.format(java.util.Date(now))

                    val studentName = submission.studentName.ifBlank { "طالب" }
                    val notifRef = db.collection("notifications").document()
                    val notification = com.example.domain.model.Notification(
                        id = notifRef.id,
                        notificationId = notifRef.id,
                        recipientId = teacherId,
                        recipientRole = "teacher",
                        title = "تم تسليم واجب",
                        content = "قام الطالب \"$studentName\" بتسليم \"$assignTitle\"",
                        message = "تم تسليم واجب: $assignTitle",
                        body = "قام الطالب \"$studentName\" بتسليم \"$assignTitle\"",
                        type = com.example.domain.model.NotificationType.SUBMISSION_RECEIVED,
                        date = dateStr,
                        time = timeStr,
                        sender = studentName,
                        senderId = submission.studentId,
                        teacherId = teacherId,
                        userId = teacherId,
                        targetUserId = teacherId,
                        relatedId = submission.assignmentId,
                        relatedItemId = submission.assignmentId,
                        referenceId = submission.assignmentId,
                        relatedType = "assignment",
                        isRead = false,
                        createdAt = now
                    )
                    notifRef.set(notification).await()
                }
            } catch (e: Exception) {
                Log.e(tag, "Error notifying teacher about submission", e)
            }
        } catch (e: Exception) {
            Log.e(tag, "Error adding submission", e)
        }
    }

    suspend fun updateSubmission(submission: Submission) {
        try {
            val docId = if (submission.id.isNotBlank()) submission.id else "${submission.assignmentId}_${submission.studentId}"
            val submissionWithId = submission.copy(id = docId)
            submissionsCollection.document(docId).set(submissionWithId).await()
            updateAssignmentSubmissionCount(submission.assignmentId)
            
            // Notify student about assignment grade if it has a score or is graded
            if (submission.status == SubmissionStatus.GRADED || submission.score != null) {
                try {
                    val db = FirebaseInitializer.firestore
                    val assignDoc = assignmentsCollection.document(submission.assignmentId).get().await()
                    val assignTitle = assignDoc.getString("title") ?: "الواجب"
                    val teacherId = try { FirebaseInitializer.auth.currentUser?.uid ?: submission.teacherId } catch (e: Exception) { submission.teacherId }
                    val now = System.currentTimeMillis()
                    val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                    val timeFormat = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                    val dateStr = dateFormat.format(java.util.Date(now))
                    val timeStr = timeFormat.format(java.util.Date(now))
                    
                    val gradeText = if (submission.score != null) "الدرجة: ${submission.score}" else "تم رصد التقييم"
                    val feedbackText = if (submission.feedback.isNotBlank()) " - ملاحظات: ${submission.feedback}" else ""
                    val notifBody = "تم تصحيح واجب \"$assignTitle\" ($gradeText$feedbackText)"

                    val notifRef = db.collection("notifications").document()
                    val notification = com.example.domain.model.Notification(
                        id = notifRef.id,
                        notificationId = notifRef.id,
                        recipientId = submission.studentId,
                        recipientRole = "student",
                        title = "تم تصحيح واجبك",
                        content = notifBody,
                        message = "تم تصحيح واجب \"$assignTitle\"",
                        body = notifBody,
                        type = com.example.domain.model.NotificationType.EXAM_RESULT,
                        date = dateStr,
                        time = timeStr,
                        sender = "المعلم",
                        senderId = teacherId,
                        teacherId = teacherId,
                        userId = submission.studentId,
                        targetUserId = submission.studentId,
                        relatedId = submission.assignmentId,
                        relatedItemId = submission.assignmentId,
                        referenceId = submission.assignmentId,
                        relatedType = "assignment",
                        isRead = false,
                        createdAt = now
                    )
                    notifRef.set(notification).await()
                } catch (e: Exception) {
                    Log.e(tag, "Error sending submission grade notification", e)
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Error updating submission", e)
        }
    }

    private suspend fun updateAssignmentSubmissionCount(assignmentId: String) {
        try {
            if (assignmentId.isBlank()) return
            val snap = submissionsCollection.whereEqualTo("assignmentId", assignmentId).get().await()
            val count = snap.documents.count { 
                val status = it.getString("status") ?: ""
                status == SubmissionStatus.SUBMITTED.name || status == SubmissionStatus.GRADED.name || status == SubmissionStatus.LATE.name
            }
            assignmentsCollection.document(assignmentId).update("submittedCount", count).await()
        } catch (e: Exception) {
            Log.e(tag, "Error updating assignment count", e)
        }
    }
}
