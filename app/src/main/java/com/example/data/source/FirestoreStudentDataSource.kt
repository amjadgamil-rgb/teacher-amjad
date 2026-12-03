package com.example.data.source

import android.util.Log
import com.example.data.FirebaseInitializer
import com.example.domain.model.Student
import com.example.domain.model.StudentNote
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreStudentDataSource(
    private val firestore: FirebaseFirestore = FirebaseInitializer.firestore,
    private val auth: FirebaseAuth = FirebaseInitializer.auth
) {
    private val tag = "FirestoreStudentDS"
    private val collection by lazy { firestore.collection("students") }
    private val notesCollection by lazy { firestore.collection("student_notes") }

    fun getStudents(): Flow<List<Student>> = callbackFlow {
        val teacherId = try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" }
        if (teacherId.isBlank()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        
        val listener = try {
            collection.whereEqualTo("teacherId", teacherId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(tag, "Firestore getStudents note: ${error.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    
                    val students = snapshot?.documents?.mapNotNull { doc ->
                        if (doc.id.startsWith("std_quran_")) return@mapNotNull null
                        try {
                            val obj = try {
                                doc.toObject(Student::class.java)
                            } catch (e: Exception) {
                                // Fallback manual parse if enum field like status has Arabic text ("نشط")
                                Student(
                                    id = doc.id,
                                    name = doc.getString("name") ?: "",
                                    grade = doc.getString("grade") ?: "",
                                    classRoom = doc.getString("classRoom") ?: "",
                                    parentName = doc.getString("parentName") ?: "",
                                    phone = doc.getString("phone") ?: "",
                                    email = doc.getString("email") ?: "",
                                    notes = doc.getString("notes") ?: "",
                                    averageScore = doc.getDouble("averageScore") ?: 0.0,
                                    studentNumber = doc.getString("studentNumber") ?: "",
                                    classId = doc.getString("classId") ?: "",
                                    teacherId = doc.getString("teacherId") ?: "",
                                    studentType = doc.getString("studentType") ?: "school",
                                    createdAt = doc.getLong("createdAt") ?: 0L
                                )
                            }
                            val explicitType = doc.getString("studentType") ?: doc.getString("section") ?: doc.getString("type")
                            val finalType = if (!explicitType.isNullOrBlank()) explicitType else obj?.studentType ?: "school"
                            val candidate = obj?.copy(
                                id = doc.id,
                                studentType = finalType
                            )
                            val name = candidate?.name?.trim() ?: ""
                            if (name.isNotBlank() && !name.contains("توفيق") && !name.contains("علي")) {
                                candidate
                            } else {
                                null
                            }
                        } catch (e: Exception) {
                            Log.w(tag, "Skipping malformed student doc ${doc.id}: ${e.message}")
                            null
                        }
                    } ?: emptyList()
                    
                    trySend(students)
                }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching getStudents listener: ${e.message}")
            trySend(emptyList())
            null
        }
            
        awaitClose { listener?.remove() }
    }

    fun getStudentById(id: String): Flow<Student?> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (id.isBlank() || currentUser == null) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val listener = try {
            collection.document(id)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(tag, "Firestore getStudentById note: ${error.message}")
                        trySend(null)
                        return@addSnapshotListener
                    }
                    
                    val student = try {
                        snapshot?.toObject(Student::class.java)?.copy(id = snapshot.id)
                    } catch (e: Exception) {
                        Log.w(tag, "Error parsing student ${snapshot?.id}: ${e.message}")
                        null
                    }
                    trySend(student)
                }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching getStudentById listener: ${e.message}")
            trySend(null)
            null
        }
            
        awaitClose { listener?.remove() }
    }

    suspend fun addStudent(student: Student) {
        try {
            val teacherId = auth.currentUser?.uid ?: return
            val docRef = if (student.id.isNotBlank()) collection.document(student.id) else collection.document()
            val newStudent = student.copy(
                id = docRef.id,
                teacherId = teacherId,
                createdAt = System.currentTimeMillis()
            )
            docRef.set(newStudent).await()
        } catch (e: Exception) {
            Log.e(tag, "Error adding student", e)
        }
    }

    suspend fun updateStudent(student: Student) {
        try {
            if (student.id.isBlank()) return
            collection.document(student.id).set(student).await()
        } catch (e: Exception) {
            Log.e(tag, "Error updating student", e)
        }
    }

    suspend fun deleteStudent(id: String) {
        try {
            collection.document(id).delete().await()
        } catch (e: Exception) {
            Log.e(tag, "Error deleting student", e)
        }
    }

    fun getStudentNotes(studentId: String): Flow<List<StudentNote>> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (studentId.isBlank() || currentUser == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = try {
            notesCollection.whereEqualTo("studentId", studentId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(tag, "Firestore getStudentNotes note: ${error.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val notes = snapshot?.documents?.mapNotNull { doc ->
                        try {
                            doc.toObject(StudentNote::class.java)?.copy(id = doc.id)
                        } catch (e: Exception) {
                            null
                        }
                    }?.sortedByDescending { it.createdAt } ?: emptyList()
                    trySend(notes)
                }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching getStudentNotes listener: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    suspend fun addStudentNote(note: StudentNote) {
        try {
            val teacherId = auth.currentUser?.uid ?: ""
            val docRef = notesCollection.document()
            val now = System.currentTimeMillis()
            val sdfDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
            val sdfTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
            val dateStr = note.date.ifBlank { sdfDate.format(java.util.Date(now)) }
            val timeStr = note.time.ifBlank { sdfTime.format(java.util.Date(now)) }

            val newNote = note.copy(
                id = docRef.id,
                teacherId = if (note.teacherId.isNotBlank()) note.teacherId else teacherId,
                date = dateStr,
                time = timeStr,
                createdAt = if (note.createdAt > 0L) note.createdAt else now,
                updatedAt = now
            )
            docRef.set(newNote).await()
        } catch (e: Exception) {
            Log.e(tag, "Error adding student note", e)
        }
    }

    suspend fun updateStudentNote(note: StudentNote) {
        try {
            if (note.id.isBlank()) return
            val now = System.currentTimeMillis()
            notesCollection.document(note.id).set(note.copy(updatedAt = now)).await()
        } catch (e: Exception) {
            Log.e(tag, "Error updating student note", e)
        }
    }

    suspend fun deleteStudentNote(noteId: String) {
        try {
            if (noteId.isBlank()) return
            notesCollection.document(noteId).delete().await()
        } catch (e: Exception) {
            Log.e(tag, "Error deleting student note", e)
        }
    }
}
