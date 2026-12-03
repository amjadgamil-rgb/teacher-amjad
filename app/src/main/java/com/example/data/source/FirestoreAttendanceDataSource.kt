package com.example.data.source

import android.util.Log
import com.example.data.FirebaseInitializer
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.Notification
import com.example.domain.model.NotificationType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FirestoreAttendanceDataSource(
    private val firestore: FirebaseFirestore = FirebaseInitializer.firestore,
    private val auth: FirebaseAuth = FirebaseInitializer.auth
) {
    private val tag = "FirestoreAttendanceDS"
    private val attendanceCollection by lazy { firestore.collection("attendance") }

    private fun parseAttendanceDocs(snapshot: com.google.firebase.firestore.QuerySnapshot?): List<AttendanceRecord> {
        if (snapshot == null) return emptyList()
        return snapshot.documents.mapNotNull { doc ->
            try {
                val r = doc.toObject(AttendanceRecord::class.java) ?: return@mapNotNull null
                if (r.studentId.startsWith("std_quran_")) return@mapNotNull null
                val canonicalId = if (r.studentId.isNotBlank() && r.date.isNotBlank()) {
                    "${r.studentId}_${r.date}"
                } else {
                    doc.id
                }
                r.copy(id = canonicalId, attendanceId = canonicalId)
            } catch (e: Exception) {
                Log.w(tag, "Skipping malformed attendance doc ${doc.id}: ${e.message}")
                null
            }
        }.distinctBy { "${it.studentId}_${it.date}" }
    }

    fun getAttendanceRecords(classRoomId: String, date: String): Flow<List<AttendanceRecord>> = callbackFlow {
        val teacherId = try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" }
        val listener = try {
            attendanceCollection
                .whereEqualTo("date", date)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(tag, "Firestore getAttendanceRecords note: ${error.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val records = parseAttendanceDocs(snapshot)
                        val filtered = records.filter { record ->
                            val matchClass = classRoomId.isBlank() || 
                                record.classId == classRoomId || 
                                record.classRoomId == classRoomId
                            val matchTeacher = teacherId.isBlank() || 
                                record.teacherId.isBlank() || 
                                record.teacherId == teacherId ||
                                record.teacherId == "amjad_teacher_default" ||
                                record.teacherId == "teacher_rabiah_master"
                            matchClass && matchTeacher
                        }
                        trySend(filtered)
                    }
                }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching getAttendanceRecords listener: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    fun getAttendanceByClass(classRoomId: String): Flow<List<AttendanceRecord>> = callbackFlow {
        val teacherId = try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" }
        if (teacherId.isBlank()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val listener = try {
            attendanceCollection.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(tag, "Firestore getAttendanceByClass note: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val records = parseAttendanceDocs(snapshot)
                    val filtered = records.filter { record ->
                        val matchClass = classRoomId.isBlank() || 
                            record.classId == classRoomId || 
                            record.classRoomId == classRoomId
                        val matchTeacher = teacherId.isBlank() || 
                            record.teacherId.isBlank() || 
                            record.teacherId == teacherId ||
                            record.teacherId == "amjad_teacher_default" ||
                            record.teacherId == "teacher_rabiah_master"
                        matchClass && matchTeacher
                    }
                    trySend(filtered)
                }
            }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching getAttendanceByClass listener: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    fun getStudentAttendance(studentId: String): Flow<List<AttendanceRecord>> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (studentId.isBlank() || currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val listener = try {
            attendanceCollection
                .whereEqualTo("studentId", studentId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(tag, "Firestore getStudentAttendance note: ${error.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val records = parseAttendanceDocs(snapshot)
                        trySend(records)
                    }
                }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching getStudentAttendance listener: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }
    
    fun getAllAttendanceRecords(): Flow<List<AttendanceRecord>> = callbackFlow {
        val teacherId = try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" }
        val listener = try {
            attendanceCollection.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(tag, "Firestore getAllAttendanceRecords note: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val records = parseAttendanceDocs(snapshot)
                    val filtered = if (teacherId.isBlank()) records else {
                        records.filter { record ->
                            record.teacherId.isBlank() || 
                            record.teacherId == teacherId || 
                            record.teacherId == "amjad_teacher_default" ||
                            record.teacherId == "teacher_rabiah_master"
                        }
                    }
                    trySend(filtered)
                }
            }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching getAllAttendanceRecords listener: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    suspend fun saveAttendanceRecords(records: List<AttendanceRecord>) {
        if (records.isEmpty()) return
        val teacherId = try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" }
        val now = System.currentTimeMillis()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val timeFormat = SimpleDateFormat("HH:mm", Locale.US)
        val dateStr = dateFormat.format(Date(now))
        val timeStr = timeFormat.format(Date(now))
        
        val chunks = records.chunked(450)
        for (chunk in chunks) {
            val batch = firestore.batch()
            chunk.forEach { record ->
                val classId = record.classId.ifBlank { record.classRoomId }
                // Use deterministic ID matching OfflineFirstAppRepository: studentId_date
                val id = "${record.studentId}_${record.date}"
                val docRef = attendanceCollection.document(id)
                
                val finalRecord = record.copy(
                    id = id,
                    attendanceId = id,
                    classId = classId,
                    classRoomId = record.classRoomId.ifBlank { classId },
                    teacherId = if (record.teacherId.isNotBlank()) record.teacherId else teacherId,
                    modifiedBy = if (record.modifiedBy.isNotBlank()) record.modifiedBy else teacherId,
                    note = record.note.ifBlank { record.notes },
                    notes = record.notes.ifBlank { record.note },
                    createdAt = if (record.createdAt > 0L) record.createdAt else now,
                    updatedAt = now
                )
                batch.set(docRef, finalRecord, SetOptions.merge())
                
                // Notify if absent or late or excused
                if (record.status == AttendanceStatus.ABSENT || 
                    record.status == AttendanceStatus.LATE ||
                    record.status == AttendanceStatus.EXCUSED) {
                    
                    val (notifTitle, notifContent) = when (record.status) {
                        AttendanceStatus.ABSENT -> "تم تسجيل غيابك اليوم" to "تم تسجيل حالة غياب لك بتاريخ ${record.date}"
                        AttendanceStatus.LATE -> "تم تسجيل حالة تأخر" to "تم تسجيل حالة تأخر لك بتاريخ ${record.date}"
                        AttendanceStatus.EXCUSED -> "تم تسجيل غياب بعذر" to "تم تسجيل غياب بعذر مقبول بتاريخ ${record.date}"
                        else -> "تسجيل حضور" to "تم تسجيل حضورك بتاريخ ${record.date}"
                    }
                    val notifRef = firestore.collection("notifications").document()
                    val notification = Notification(
                        id = notifRef.id,
                        notificationId = notifRef.id,
                        recipientId = record.studentId,
                        title = notifTitle,
                        content = notifContent,
                        message = notifTitle,
                        body = notifContent,
                        type = NotificationType.ATTENDANCE,
                        date = dateStr,
                        time = timeStr,
                        sender = "المعلم",
                        senderId = teacherId,
                        teacherId = teacherId,
                        userId = record.studentId,
                        targetUserId = record.studentId,
                        relatedId = record.id,
                        relatedItemId = record.id,
                        referenceId = record.id,
                        relatedType = "attendance",
                        isRead = false,
                        createdAt = now
                    )
                    batch.set(notifRef, notification)
                }
            }
            batch.commit().await()
        }
    }
}
