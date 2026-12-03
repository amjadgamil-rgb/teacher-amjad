package com.example.data.source

import android.util.Log
import com.example.data.FirebaseInitializer
import com.example.domain.model.Notification
import com.example.domain.model.NotificationType
import com.example.domain.model.ScheduleEvent
import com.example.domain.model.ScheduleEventType
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class FirestoreScheduleDataSource(
    private val firestore: FirebaseFirestore = FirebaseInitializer.firestore,
    private val auth: com.google.firebase.auth.FirebaseAuth = FirebaseInitializer.auth,
    private val notificationDataSource: FirestoreNotificationDataSource = FirestoreNotificationDataSource()
) {
    private val collection = firestore.collection("schedule_events")

    fun getScheduleEvents(
        teacherId: String? = null,
        classId: String? = null,
        studentId: String? = null,
        startDate: String? = null,
        endDate: String? = null
    ): Flow<List<ScheduleEvent>> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        var query: Query = collection

        if (!teacherId.isNullOrBlank()) {
            query = query.whereEqualTo("teacherId", teacherId)
        }

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w("FirestoreSchedule", "Firestore schedule events note: ${error.message}")
                trySend(emptyList())
                return@addSnapshotListener
            }

            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    try {
                        val eventTypeStr = doc.getString("type") ?: ScheduleEventType.QURAN_CIRCLE.name
                        val eventType = try {
                            ScheduleEventType.valueOf(eventTypeStr)
                        } catch (e: Exception) {
                            ScheduleEventType.QURAN_CIRCLE
                        }

                        val studentIdsList = (doc.get("studentIds") as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()

                        ScheduleEvent(
                            id = doc.id,
                            teacherId = doc.getString("teacherId") ?: "",
                            teacherName = doc.getString("teacherName") ?: "الأستاذ أمجد",
                            title = doc.getString("title") ?: "",
                            description = doc.getString("description") ?: "",
                            type = eventType,
                            classId = doc.getString("classId") ?: "",
                            className = doc.getString("className") ?: "",
                            studentIds = studentIdsList,
                            date = doc.getString("date") ?: "",
                            startTime = doc.getString("startTime") ?: "16:00",
                            endTime = doc.getString("endTime") ?: "17:00",
                            startAt = doc.getLong("startAt") ?: 0L,
                            endAt = doc.getLong("endAt") ?: 0L,
                            visibleToStudents = doc.getBoolean("visibleToStudents") ?: true,
                            reminderEnabled = doc.getBoolean("reminderEnabled") ?: true,
                            reminderMinutes = doc.getLong("reminderMinutes")?.toInt() ?: 30,
                            relatedType = doc.getString("relatedType") ?: "",
                            relatedId = doc.getString("relatedId") ?: "",
                            relatedTitle = doc.getString("relatedTitle") ?: "",
                            isCancelled = doc.getBoolean("isCancelled") ?: false,
                            cancellationReason = doc.getString("cancellationReason") ?: "",
                            locationOrLink = doc.getString("locationOrLink") ?: "",
                            createdAt = doc.getLong("createdAt") ?: 0L,
                            updatedAt = doc.getLong("updatedAt") ?: 0L
                        )
                    } catch (e: Exception) {
                        Log.e("FirestoreSchedule", "Error parsing schedule event ${doc.id}: ${e.message}")
                        null
                    }
                }

                // Filter in memory for maximum flexibility (students, classes, dates)
                val filtered = list.filter { event ->
                    var match = true

                    // Student filter: event must be visible to students and match studentId or classId
                    if (!studentId.isNullOrBlank()) {
                        if (!event.visibleToStudents) {
                            match = false
                        } else {
                            val matchesClass = classId.isNullOrBlank() || event.classId.isBlank() || event.classId == classId
                            val matchesStudent = event.studentIds.isEmpty() || event.studentIds.contains(studentId)
                            match = matchesClass && matchesStudent
                        }
                    } else if (!classId.isNullOrBlank()) {
                        match = event.classId.isBlank() || event.classId == classId
                    }

                    if (match && !startDate.isNullOrBlank()) {
                        match = event.date >= startDate
                    }
                    if (match && !endDate.isNullOrBlank()) {
                        match = event.date <= endDate
                    }

                    match
                }.sortedWith(compareBy({ it.date }, { it.startTime }))

                trySend(filtered)
            }
        }

        awaitClose { registration.remove() }
    }

    fun getScheduleEventById(id: String): Flow<ScheduleEvent?> = callbackFlow {
        val registration = collection.document(id).addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null || !snapshot.exists()) {
                trySend(null)
                return@addSnapshotListener
            }

            try {
                val eventTypeStr = snapshot.getString("type") ?: ScheduleEventType.QURAN_CIRCLE.name
                val eventType = try {
                    ScheduleEventType.valueOf(eventTypeStr)
                } catch (e: Exception) {
                    ScheduleEventType.QURAN_CIRCLE
                }
                val studentIdsList = (snapshot.get("studentIds") as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()

                val event = ScheduleEvent(
                    id = snapshot.id,
                    teacherId = snapshot.getString("teacherId") ?: "",
                    teacherName = snapshot.getString("teacherName") ?: "الأستاذ أمجد",
                    title = snapshot.getString("title") ?: "",
                    description = snapshot.getString("description") ?: "",
                    type = eventType,
                    classId = snapshot.getString("classId") ?: "",
                    className = snapshot.getString("className") ?: "",
                    studentIds = studentIdsList,
                    date = snapshot.getString("date") ?: "",
                    startTime = snapshot.getString("startTime") ?: "16:00",
                    endTime = snapshot.getString("endTime") ?: "17:00",
                    startAt = snapshot.getLong("startAt") ?: 0L,
                    endAt = snapshot.getLong("endAt") ?: 0L,
                    visibleToStudents = snapshot.getBoolean("visibleToStudents") ?: true,
                    reminderEnabled = snapshot.getBoolean("reminderEnabled") ?: true,
                    reminderMinutes = snapshot.getLong("reminderMinutes")?.toInt() ?: 30,
                    relatedType = snapshot.getString("relatedType") ?: "",
                    relatedId = snapshot.getString("relatedId") ?: "",
                    relatedTitle = snapshot.getString("relatedTitle") ?: "",
                    isCancelled = snapshot.getBoolean("isCancelled") ?: false,
                    cancellationReason = snapshot.getString("cancellationReason") ?: "",
                    locationOrLink = snapshot.getString("locationOrLink") ?: "",
                    createdAt = snapshot.getLong("createdAt") ?: 0L,
                    updatedAt = snapshot.getLong("updatedAt") ?: 0L
                )
                trySend(event)
            } catch (e: Exception) {
                trySend(null)
            }
        }
        awaitClose { registration.remove() }
    }

    suspend fun addScheduleEvent(event: ScheduleEvent) {
        val eventId = event.id.ifBlank { UUID.randomUUID().toString() }
        val now = System.currentTimeMillis()
        val calculatedStartAt = if (event.startAt > 0L) event.startAt else ScheduleEvent.parseToEpoch(event.date, event.startTime)
        val calculatedEndAt = if (event.endAt > 0L) event.endAt else ScheduleEvent.parseToEpoch(event.date, event.endTime)

        val docData = hashMapOf<String, Any?>(
            "id" to eventId,
            "teacherId" to event.teacherId,
            "teacherName" to event.teacherName,
            "title" to event.title,
            "description" to event.description,
            "type" to event.type.name,
            "classId" to event.classId,
            "className" to event.className,
            "studentIds" to event.studentIds,
            "date" to event.date,
            "startTime" to event.startTime,
            "endTime" to event.endTime,
            "startAt" to calculatedStartAt,
            "endAt" to calculatedEndAt,
            "visibleToStudents" to event.visibleToStudents,
            "reminderEnabled" to event.reminderEnabled,
            "reminderMinutes" to event.reminderMinutes,
            "relatedType" to event.relatedType,
            "relatedId" to event.relatedId,
            "relatedTitle" to event.relatedTitle,
            "isCancelled" to event.isCancelled,
            "cancellationReason" to event.cancellationReason,
            "locationOrLink" to event.locationOrLink,
            "createdAt" to if (event.createdAt > 0L) event.createdAt else now,
            "updatedAt" to now
        )

        collection.document(eventId).set(docData).await()

        // Notify students if visible to students
        if (event.visibleToStudents) {
            try {
                val timeFormat = SimpleDateFormat("hh:mm a", Locale("ar"))
                val dateFormatted = try {
                    val df = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    val parsed = df.parse(event.date)
                    SimpleDateFormat("EEEE، dd MMMM", Locale("ar")).format(parsed ?: Date())
                } catch (e: Exception) {
                    event.date
                }

                val notification = Notification(
                    id = UUID.randomUUID().toString(),
                    title = "موعد جديد 📅",
                    content = "تمت إضافة موعد \"${event.title}\" ليوم $dateFormatted من الساعة ${event.startTime} إلى ${event.endTime}",
                    message = "تمت إضافة موعد \"${event.title}\"",
                    type = NotificationType.ADMINISTRATIVE,
                    sender = event.teacherName.ifBlank { "الأستاذ أمجد" },
                    senderId = event.teacherId,
                    teacherId = event.teacherId,
                    targetId = event.classId,
                    relatedId = eventId,
                    relatedItemId = event.relatedId,
                    relatedType = if (event.relatedType.isNotBlank()) event.relatedType else "schedule",
                    createdAt = now
                )
                notificationDataSource.addNotification(notification)
            } catch (e: Exception) {
                Log.e("FirestoreSchedule", "Failed to send event notification: ${e.message}")
            }
        }
    }

    suspend fun updateScheduleEvent(event: ScheduleEvent) {
        val now = System.currentTimeMillis()
        val calculatedStartAt = if (event.startAt > 0L) event.startAt else ScheduleEvent.parseToEpoch(event.date, event.startTime)
        val calculatedEndAt = if (event.endAt > 0L) event.endAt else ScheduleEvent.parseToEpoch(event.date, event.endTime)

        val docData = hashMapOf<String, Any?>(
            "teacherId" to event.teacherId,
            "teacherName" to event.teacherName,
            "title" to event.title,
            "description" to event.description,
            "type" to event.type.name,
            "classId" to event.classId,
            "className" to event.className,
            "studentIds" to event.studentIds,
            "date" to event.date,
            "startTime" to event.startTime,
            "endTime" to event.endTime,
            "startAt" to calculatedStartAt,
            "endAt" to calculatedEndAt,
            "visibleToStudents" to event.visibleToStudents,
            "reminderEnabled" to event.reminderEnabled,
            "reminderMinutes" to event.reminderMinutes,
            "relatedType" to event.relatedType,
            "relatedId" to event.relatedId,
            "relatedTitle" to event.relatedTitle,
            "isCancelled" to event.isCancelled,
            "cancellationReason" to event.cancellationReason,
            "locationOrLink" to event.locationOrLink,
            "updatedAt" to now
        )

        collection.document(event.id).update(docData).await()
    }

    suspend fun cancelScheduleEvent(id: String, reason: String = "") {
        val now = System.currentTimeMillis()
        val updateMap = hashMapOf<String, Any?>(
            "isCancelled" to true,
            "cancellationReason" to reason,
            "updatedAt" to now
        )
        collection.document(id).update(updateMap).await()

        try {
            val doc = collection.document(id).get().await()
            val title = doc.getString("title") ?: "الموعد"
            val classId = doc.getString("classId") ?: ""
            val teacherId = doc.getString("teacherId") ?: ""
            val teacherName = doc.getString("teacherName") ?: "الأستاذ أمجد"

            val notification = Notification(
                id = UUID.randomUUID().toString(),
                title = "تم إلغاء الموعد ⚠️",
                content = "تم إلغاء موعد \"$title\"${if (reason.isNotBlank()) ": $reason" else "."}",
                message = "تم إلغاء موعد \"$title\"",
                type = NotificationType.ADMINISTRATIVE,
                sender = teacherName,
                senderId = teacherId,
                teacherId = teacherId,
                targetId = classId,
                relatedId = id,
                relatedType = "schedule",
                createdAt = now
            )
            notificationDataSource.addNotification(notification)
        } catch (e: Exception) {
            Log.e("FirestoreSchedule", "Failed to send cancellation notification: ${e.message}")
        }
    }

    suspend fun deleteScheduleEvent(id: String) {
        collection.document(id).delete().await()
    }
}
