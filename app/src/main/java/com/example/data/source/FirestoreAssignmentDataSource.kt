package com.example.data.source

import android.util.Log
import com.example.data.FirebaseInitializer
import com.example.domain.model.Assignment
import com.example.domain.model.Submission
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreAssignmentDataSource(
    private val firestore: FirebaseFirestore = FirebaseInitializer.firestore,
    private val auth: FirebaseAuth = FirebaseInitializer.auth
) {
    private val tag = "FirestoreAssignmentDS"
    private val assignmentsCollection by lazy { firestore.collection("assignments") }
    private val submissionsCollection by lazy { firestore.collection("submissions") }

    fun getAssignments(): Flow<List<Assignment>> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val listener = try {
            assignmentsCollection.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(tag, "Firestore getAssignments note: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        doc.toObject(Assignment::class.java)?.copy(id = doc.id)
                    } catch (e: Exception) {
                        Log.w(tag, "Skipping malformed Assignment ${doc.id}: ${e.message}")
                        null
                    }
                } ?: emptyList()
                trySend(list)
            }
        } catch (e: Exception) {
            Log.w(tag, "Exception in getAssignments: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    fun getAssignmentById(id: String): Flow<Assignment?> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (id.isBlank() || currentUser == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val listener = try {
            assignmentsCollection.document(id).addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(tag, "Firestore getAssignmentById note: ${error.message}")
                    trySend(null)
                    return@addSnapshotListener
                }
                val assignment = try {
                    snapshot?.toObject(Assignment::class.java)?.copy(id = snapshot.id)
                } catch (e: Exception) {
                    null
                }
                trySend(assignment)
            }
        } catch (e: Exception) {
            Log.w(tag, "Exception in getAssignmentById: ${e.message}")
            trySend(null)
            null
        }
        awaitClose { listener?.remove() }
    }

    suspend fun addAssignment(assignment: Assignment) {
        try {
            val docRef = if (assignment.id.isBlank()) assignmentsCollection.document() else assignmentsCollection.document(assignment.id)
            val teacherId = try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" }
            val toSave = assignment.copy(
                id = docRef.id,
                teacherId = if (assignment.teacherId.isBlank()) teacherId else assignment.teacherId,
                createdAt = if (assignment.createdAt == 0L) System.currentTimeMillis() else assignment.createdAt,
                updatedAt = System.currentTimeMillis()
            )
            docRef.set(toSave).await()
        } catch (e: Exception) {
            Log.e(tag, "Error adding assignment", e)
        }
    }

    suspend fun updateAssignment(assignment: Assignment) {
        try {
            if (assignment.id.isBlank()) return
            assignmentsCollection.document(assignment.id).set(assignment.copy(updatedAt = System.currentTimeMillis())).await()
        } catch (e: Exception) {
            Log.e(tag, "Error updating assignment", e)
        }
    }

    suspend fun deleteAssignment(id: String) {
        try {
            if (id.isBlank()) return
            assignmentsCollection.document(id).delete().await()
        } catch (e: Exception) {
            Log.e(tag, "Error deleting assignment", e)
        }
    }

    // Submissions
    fun getSubmissionsForAssignment(assignmentId: String): Flow<List<Submission>> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (assignmentId.isBlank() || currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val listener = try {
            submissionsCollection.whereEqualTo("assignmentId", assignmentId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(tag, "Firestore getSubmissionsForAssignment note: ${error.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snapshot?.documents?.mapNotNull { doc ->
                        try {
                            doc.toObject(Submission::class.java)?.copy(id = doc.id)
                        } catch (e: Exception) {
                            null
                        }
                    } ?: emptyList()
                    trySend(list)
                }
        } catch (e: Exception) {
            Log.w(tag, "Exception in getSubmissionsForAssignment: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    fun getStudentSubmission(assignmentId: String, studentId: String): Flow<Submission?> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (assignmentId.isBlank() || studentId.isBlank() || currentUser == null) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val listener = try {
            submissionsCollection.whereEqualTo("assignmentId", assignmentId)
                .whereEqualTo("studentId", studentId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(tag, "Firestore getStudentSubmission note: ${error.message}")
                        trySend(null)
                        return@addSnapshotListener
                    }
                    val submission = snapshot?.documents?.firstOrNull()?.let { doc ->
                        try {
                            doc.toObject(Submission::class.java)?.copy(id = doc.id)
                        } catch (e: Exception) {
                            null
                        }
                    }
                    trySend(submission)
                }
        } catch (e: Exception) {
            Log.w(tag, "Exception in getStudentSubmission: ${e.message}")
            trySend(null)
            null
        }
        awaitClose { listener?.remove() }
    }

    fun getStudentSubmissions(studentId: String): Flow<List<Submission>> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (studentId.isBlank() || currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val listener = try {
            submissionsCollection.whereEqualTo("studentId", studentId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(tag, "Firestore getStudentSubmissions note: ${error.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snapshot?.documents?.mapNotNull { doc ->
                        try {
                            doc.toObject(Submission::class.java)?.copy(id = doc.id)
                        } catch (e: Exception) {
                            null
                        }
                    } ?: emptyList()
                    trySend(list)
                }
        } catch (e: Exception) {
            Log.w(tag, "Exception in getStudentSubmissions: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    fun getAllSubmissions(): Flow<List<Submission>> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val listener = try {
            submissionsCollection.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(tag, "Firestore getAllSubmissions note: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        doc.toObject(Submission::class.java)?.copy(id = doc.id)
                    } catch (e: Exception) {
                        null
                    }
                } ?: emptyList()
                trySend(list)
            }
        } catch (e: Exception) {
            Log.w(tag, "Exception in getAllSubmissions: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    suspend fun addSubmission(submission: Submission) {
        try {
            val docRef = if (submission.id.isBlank()) submissionsCollection.document() else submissionsCollection.document(submission.id)
            val toSave = submission.copy(
                id = docRef.id,
                submittedAt = if (submission.submittedAt == 0L) System.currentTimeMillis() else submission.submittedAt
            )
            docRef.set(toSave).await()
        } catch (e: Exception) {
            Log.e(tag, "Error adding submission", e)
        }
    }

    suspend fun updateSubmission(submission: Submission) {
        try {
            if (submission.id.isBlank()) return
            submissionsCollection.document(submission.id).set(submission).await()
        } catch (e: Exception) {
            Log.e(tag, "Error updating submission", e)
        }
    }
}
