package com.example.data.source

import android.util.Log
import com.example.data.FirebaseInitializer
import com.example.domain.model.Announcement
import com.example.domain.model.AnnouncementStatus
import com.example.domain.model.AnnouncementTargetType
import com.example.domain.model.Notification
import com.example.domain.model.NotificationSettings
import com.example.domain.model.NotificationType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreNotificationDataSource(
    private val firestore: FirebaseFirestore = FirebaseInitializer.firestore,
    private val auth: FirebaseAuth = FirebaseInitializer.auth
) {
    private val tag = "FirestoreNotifDS"
    private val notificationsCollection by lazy { firestore.collection("notifications") }
    private val announcementsCollection by lazy { firestore.collection("announcements") }
    private val studentsCollection by lazy { firestore.collection("students") }
    private val settingsCollection by lazy { firestore.collection("notification_settings") }

    fun getNotificationSettings(userId: String = ""): Flow<NotificationSettings> = callbackFlow {
        val targetId = userId.ifBlank { try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" } }
        if (targetId.isBlank()) {
            trySend(NotificationSettings())
            awaitClose { }
            return@callbackFlow
        }
        val listener = try {
            settingsCollection.document(targetId).addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(NotificationSettings())
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val settings = try {
                        snapshot.toObject(NotificationSettings::class.java) ?: NotificationSettings()
                    } catch (e: Exception) {
                        NotificationSettings()
                    }
                    trySend(settings)
                } else {
                    trySend(NotificationSettings())
                }
            }
        } catch (e: Exception) {
            trySend(NotificationSettings())
            null
        }
        awaitClose { listener?.remove() }
    }

    suspend fun saveNotificationSettings(userId: String = "", settings: NotificationSettings) {
        try {
            val targetId = userId.ifBlank { try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" } }
            if (targetId.isNotBlank()) {
                settingsCollection.document(targetId).set(settings).await()
            }
        } catch (e: Exception) {
            Log.e(tag, "Error saving notification settings", e)
        }
    }

    fun getNotifications(userId: String? = null): Flow<List<Notification>> = callbackFlow {
        val targetId = userId ?: (try { auth.currentUser?.uid } catch (e: Exception) { null }) ?: ""
        if (targetId.isBlank() || auth.currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }

        val listener = try {
            notificationsCollection
                .whereEqualTo("recipientId", targetId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(tag, "Firestore getNotifications note: ${error.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    if (snapshot == null || snapshot.isEmpty) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val now = System.currentTimeMillis()
                    val notifications = snapshot.documents.mapNotNull { doc ->
                        try {
                            val rId = doc.getString("recipientId") ?: targetId
                            val tId = doc.getString("targetUserId") ?: ""
                            val uId = doc.getString("userId") ?: ""
                            val rRole = doc.getString("recipientRole") ?: ""

                            val base = try {
                                doc.toObject(Notification::class.java)
                            } catch (e: Exception) {
                                Notification(id = doc.id)
                            }
                            val n = base?.copy(
                                id = doc.id,
                                notificationId = doc.id,
                                recipientId = rId.ifBlank { tId.ifBlank { uId.ifBlank { targetId } } },
                                recipientRole = rRole,
                                userId = uId.ifBlank { tId.ifBlank { targetId } },
                                targetUserId = tId.ifBlank { uId.ifBlank { targetId } },
                                studentId = doc.getString("studentId") ?: "",
                                studentName = doc.getString("studentName") ?: "",
                                sectionId = doc.getString("sectionId") ?: "",
                                priority = doc.getString("priority") ?: "NORMAL",
                                teacherId = doc.getString("teacherId") ?: "",
                                message = doc.getString("message") ?: doc.getString("content") ?: doc.getString("body") ?: "",
                                content = doc.getString("content") ?: doc.getString("message") ?: doc.getString("body") ?: "",
                                body = doc.getString("body") ?: doc.getString("content") ?: doc.getString("message") ?: "",
                                relatedId = doc.getString("relatedId") ?: doc.getString("relatedItemId") ?: doc.getString("referenceId"),
                                relatedItemId = doc.getString("relatedItemId") ?: doc.getString("relatedId") ?: doc.getString("referenceId"),
                                referenceId = doc.getString("referenceId") ?: doc.getString("relatedItemId") ?: doc.getString("relatedId") ?: "",
                                relatedType = doc.getString("relatedType") ?: "announcement",
                                expiresAt = doc.getLong("expiresAt") ?: 0L,
                                createdAt = doc.getLong("createdAt") ?: 0L
                            )
                            // Filter out expired notifications if expiresAt is set and past
                            if (n != null && (n.expiresAt == 0L || n.expiresAt > now)) {
                                n
                            } else {
                                null
                            }
                        } catch (e: Exception) {
                            null
                        }
                    }
                    trySend(notifications)
                }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching getNotifications listener: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    suspend fun markNotificationAsRead(id: String) {
        try {
            notificationsCollection.document(id).update("isRead", true).await()
        } catch (e: Exception) {
            Log.e(tag, "Error marking notification as read", e)
        }
    }

    suspend fun markAllNotificationsAsRead(userId: String? = null) {
        try {
            val targetId = userId ?: (try { auth.currentUser?.uid } catch (e: Exception) { null }) ?: ""
            if (targetId.isBlank()) return

            val allDocs = notificationsCollection.get().await()
            val userUnread = allDocs.documents.filter { doc ->
                val rId = doc.getString("recipientId") ?: ""
                val tId = doc.getString("targetUserId") ?: ""
                val uId = doc.getString("userId") ?: ""
                val isRead = doc.getBoolean("isRead") ?: false
                !isRead && (rId == targetId || tId == targetId || uId == targetId)
            }

            if (userUnread.isEmpty()) return

            val batch = firestore.batch()
            for (doc in userUnread) {
                batch.update(doc.reference, "isRead", true)
            }
            batch.commit().await()
        } catch (e: Exception) {
            Log.e(tag, "Error marking all notifications as read", e)
        }
    }

    suspend fun deleteNotification(id: String) {
        try {
            notificationsCollection.document(id).delete().await()
        } catch (e: Exception) {
            Log.e(tag, "Error deleting notification", e)
        }
    }

    suspend fun deleteAllReadNotifications(userId: String? = null) {
        try {
            val targetId = userId ?: (try { auth.currentUser?.uid } catch (e: Exception) { null }) ?: ""
            if (targetId.isBlank()) return

            val allDocs = notificationsCollection.get().await()
            val userRead = allDocs.documents.filter { doc ->
                val rId = doc.getString("recipientId") ?: ""
                val tId = doc.getString("targetUserId") ?: ""
                val uId = doc.getString("userId") ?: ""
                val isRead = doc.getBoolean("isRead") ?: false
                isRead && (rId == targetId || tId == targetId || uId == targetId)
            }

            if (userRead.isEmpty()) return

            val batch = firestore.batch()
            for (doc in userRead) {
                batch.delete(doc.reference)
            }
            batch.commit().await()
        } catch (e: Exception) {
            Log.e(tag, "Error deleting all read notifications", e)
        }
    }

    suspend fun checkAndSendAssignmentDueReminders(studentId: String) {
        try {
            if (studentId.isBlank()) return
            val now = System.currentTimeMillis()
            val sdfDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
            val todayStr = sdfDate.format(java.util.Date(now))

            // Fetch student info to get classId
            val stdDoc = studentsCollection.document(studentId).get().await()
            val classId = stdDoc.getString("classId") ?: stdDoc.getString("classRoomId") ?: ""

            // Get published assignments
            val assignmentsSnap = firestore.collection("assignments").get().await()
            val candidateAssignments = assignmentsSnap.documents.filter { doc ->
                val aClassId = doc.getString("classId") ?: doc.getString("classRoomId") ?: ""
                val matchesClass = classId.isNotBlank() && (aClassId == classId || aClassId.isBlank())
                val dueDate = doc.getString("dueDate") ?: ""
                matchesClass && dueDate.isNotBlank()
            }

            // Check submissions of this student
            val submissionsSnap = firestore.collection("submissions")
                .whereEqualTo("studentId", studentId)
                .get()
                .await()
            val submittedAssignmentIds = submissionsSnap.documents.mapNotNull { it.getString("assignmentId") }.toSet()

            for (assignDoc in candidateAssignments) {
                val assignId = assignDoc.id
                if (submittedAssignmentIds.contains(assignId)) continue // Already submitted

                val dueDate = assignDoc.getString("dueDate") ?: ""
                val assignTitle = assignDoc.getString("title") ?: "الواجب"
                val teacherId = assignDoc.getString("teacherId") ?: ""

                // Check if due date is today or soon
                val isDueSoon = dueDate == todayStr // Today or imminent

                if (isDueSoon) {
                    // Check if reminder was already sent in last 24h to prevent spam
                    val existingNotif = notificationsCollection
                        .whereEqualTo("targetUserId", studentId)
                        .whereEqualTo("relatedId", assignId)
                        .whereEqualTo("type", NotificationType.ASSIGNMENT_REMINDER.name)
                        .get()
                        .await()

                    if (existingNotif.isEmpty) {
                        val notifRef = notificationsCollection.document()
                        val sdfTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                        val timeStr = sdfTime.format(java.util.Date(now))

                        val reminderNotif = Notification(
                            id = notifRef.id,
                            notificationId = notifRef.id,
                            recipientId = studentId,
                            recipientRole = "student",
                            userId = studentId,
                            targetUserId = studentId,
                            teacherId = teacherId,
                            title = "⏰ اقترب موعد التسليم",
                            content = "تذكير: باقي وقت محدد على تسليم واجب \"$assignTitle\" (الموعد: $dueDate)",
                            message = "اقترب موعد تسليم: $assignTitle",
                            body = "تذكير: باقي وقت محدد على تسليم واجب \"$assignTitle\" (الموعد: $dueDate)",
                            type = NotificationType.ASSIGNMENT_REMINDER,
                            date = todayStr,
                            time = timeStr,
                            sender = "تذكير الواجبات",
                            senderId = teacherId,
                            relatedId = assignId,
                            relatedItemId = assignId,
                            referenceId = assignId,
                            relatedType = "assignment",
                            isRead = false,
                            createdAt = now
                        )
                        notifRef.set(reminderNotif).await()
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Error checking assignment reminders", e)
        }
    }

    suspend fun sendFollowUpAlertForTeacher(teacherId: String, studentId: String, studentName: String, reason: String) {
        try {
            if (teacherId.isBlank() || studentId.isBlank()) return
            val now = System.currentTimeMillis()
            val sdfDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
            val todayStr = sdfDate.format(java.util.Date(now))

            // Check if alert already sent today for this student and teacher
            val existing = notificationsCollection
                .whereEqualTo("targetUserId", teacherId)
                .whereEqualTo("relatedId", studentId)
                .whereEqualTo("type", NotificationType.STUDENT_FOLLOWUP_ALERT.name)
                .get()
                .await()

            val recentAlert = existing.documents.any { doc ->
                val createdAt = doc.getLong("createdAt") ?: 0L
                (now - createdAt) < (24 * 60 * 60 * 1000L) // sent within 24 hours
            }

            if (!recentAlert) {
                val notifRef = notificationsCollection.document()
                val sdfTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                val timeStr = sdfTime.format(java.util.Date(now))

                val alertNotif = Notification(
                    id = notifRef.id,
                    notificationId = notifRef.id,
                    recipientId = teacherId,
                    recipientRole = "teacher",
                    userId = teacherId,
                    targetUserId = teacherId,
                    teacherId = teacherId,
                    title = "⚠️ طالب يحتاج إلى متابعة",
                    content = "$studentName - $reason",
                    message = "طالب يحتاج إلى متابعة: $studentName",
                    body = "$studentName - $reason",
                    type = NotificationType.STUDENT_FOLLOWUP_ALERT,
                    date = todayStr,
                    time = timeStr,
                    sender = "نظام المتابعة الأكاديمية",
                    senderId = "system",
                    relatedId = studentId,
                    relatedItemId = studentId,
                    referenceId = studentId,
                    relatedType = "student",
                    isRead = false,
                    createdAt = now
                )
                notifRef.set(alertNotif).await()
            }
        } catch (e: Exception) {
            Log.e(tag, "Error sending follow-up alert", e)
        }
    }

    suspend fun addNotification(notification: Notification) {
        try {
            val docRef = if (notification.id.isNotBlank()) {
                notificationsCollection.document(notification.id)
            } else {
                notificationsCollection.document()
            }
            val now = if (notification.createdAt == 0L) System.currentTimeMillis() else notification.createdAt
            val sdfDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
            val sdfTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
            val dateStr = notification.date.ifBlank { sdfDate.format(java.util.Date(now)) }
            val timeStr = notification.time.ifBlank { sdfTime.format(java.util.Date(now)) }

            val effectiveRecipient = notification.recipientId.ifBlank {
                notification.targetUserId.ifBlank { notification.userId }
            }

            val newNotification = notification.copy(
                id = docRef.id,
                notificationId = docRef.id,
                recipientId = effectiveRecipient,
                recipientRole = notification.recipientRole.ifBlank { if (notification.type == NotificationType.SUBMISSION_RECEIVED || notification.type == NotificationType.STUDENT_FOLLOWUP_ALERT) "teacher" else "student" },
                userId = effectiveRecipient,
                targetUserId = effectiveRecipient,
                teacherId = notification.teacherId,
                title = notification.title,
                content = notification.content.ifBlank { notification.message.ifBlank { notification.body } },
                message = notification.message.ifBlank { notification.content.ifBlank { notification.body } },
                body = notification.body.ifBlank { notification.content.ifBlank { notification.message } },
                date = dateStr,
                time = timeStr,
                relatedId = notification.relatedId ?: notification.relatedItemId ?: notification.referenceId,
                relatedItemId = notification.relatedItemId ?: notification.relatedId ?: notification.referenceId,
                referenceId = notification.referenceId.ifBlank { notification.relatedItemId ?: notification.relatedId ?: "" },
                relatedType = notification.relatedType,
                expiresAt = notification.expiresAt,
                createdAt = now
            )
            docRef.set(newNotification).await()
        } catch (e: Exception) {
            Log.e(tag, "Error adding notification", e)
        }
    }

    fun getAnnouncements(teacherId: String? = null, studentId: String? = null, classId: String? = null): Flow<List<Announcement>> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        var query: Query = announcementsCollection.orderBy("createdAt", Query.Direction.DESCENDING)

        if (teacherId != null && studentId == null) {
            // Teacher mode: fetch this teacher's announcements
            query = query.whereEqualTo("teacherId", teacherId)
        }

        val listener = try {
            query.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(tag, "Firestore getAnnouncements note: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    var announcements = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(Announcement::class.java)?.let { parsed ->
                            val body = doc.getString("body") ?: doc.getString("content") ?: parsed.body.ifBlank { parsed.content }
                            val sectionId = doc.getString("sectionId") ?: parsed.sectionId.ifBlank { "quran" }
                            val priority = doc.getString("priority") ?: parsed.priority.ifBlank { "NORMAL" }
                            val targetStudents = (doc.get("targetStudents") as? List<*>)?.mapNotNull { it?.toString() } ?: parsed.targetStudents
                            val readByStudentIds = (doc.get("readByStudentIds") as? List<*>)?.mapNotNull { it?.toString() } ?: parsed.readByStudentIds
                            val createdBy = doc.getString("createdBy") ?: doc.getString("teacherId") ?: parsed.createdBy.ifBlank { parsed.teacherId }
                            val publishedAt = doc.getLong("publishedAt") ?: parsed.publishedAt
                            val classIdVal = doc.getString("classId") ?: (if (doc.getString("targetType") == AnnouncementTargetType.SPECIFIC_CLASS.name) doc.getString("targetId") ?: "" else parsed.classId)
                            val studentIdVal = doc.getString("studentId") ?: (if (doc.getString("targetType") == AnnouncementTargetType.SPECIFIC_STUDENT.name) doc.getString("targetId") ?: "" else parsed.studentId)

                            parsed.copy(
                                id = doc.id,
                                announcementId = doc.id,
                                body = body,
                                content = body,
                                sectionId = sectionId,
                                priority = priority,
                                targetStudents = targetStudents,
                                readByStudentIds = readByStudentIds,
                                createdBy = createdBy,
                                teacherId = createdBy,
                                publishedAt = publishedAt,
                                classId = classIdVal,
                                studentId = studentIdVal
                            )
                        }
                    }

                    // If student is requesting, filter strictly for PUBLISHED and target audience
                    if (studentId != null) {
                        announcements = announcements.filter { ann ->
                            if (ann.status != AnnouncementStatus.PUBLISHED) {
                                return@filter false
                            }
                            val targetMatch = when (ann.targetType) {
                                AnnouncementTargetType.ALL_STUDENTS -> {
                                    if (ann.targetStudents.isNotEmpty()) {
                                        ann.targetStudents.contains(studentId)
                                    } else {
                                        true
                                    }
                                }
                                AnnouncementTargetType.SPECIFIC_CLASS -> {
                                    val matchClassId = ann.classId.isNotBlank() && (ann.classId == classId)
                                    val matchTargetId = !ann.targetId.isNullOrBlank() && (ann.targetId == classId)
                                    matchClassId || matchTargetId
                                }
                                AnnouncementTargetType.SPECIFIC_STUDENT -> {
                                    val matchStudentId = ann.studentId.isNotBlank() && (ann.studentId == studentId)
                                    val matchTargetId = !ann.targetId.isNullOrBlank() && (ann.targetId == studentId)
                                    val matchInList = ann.targetStudents.contains(studentId)
                                    matchStudentId || matchTargetId || matchInList
                                }
                            }
                            targetMatch
                        }
                    }

                    trySend(announcements)
                }
            }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching getAnnouncements listener: ${e.message}")
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    fun getAnnouncementById(id: String): Flow<Announcement?> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (id.isBlank() || currentUser == null) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val listener = try {
            announcementsCollection.document(id)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(tag, "Firestore getAnnouncementById note: ${error.message}")
                        trySend(null)
                        return@addSnapshotListener
                    }
                    if (snapshot != null && snapshot.exists()) {
                        val parsed = snapshot.toObject(Announcement::class.java)
                        val ann = parsed?.let { p ->
                            val body = snapshot.getString("body") ?: snapshot.getString("content") ?: p.body.ifBlank { p.content }
                            val sectionId = snapshot.getString("sectionId") ?: p.sectionId.ifBlank { "quran" }
                            val priority = snapshot.getString("priority") ?: p.priority.ifBlank { "NORMAL" }
                            val targetStudents = (snapshot.get("targetStudents") as? List<*>)?.mapNotNull { it?.toString() } ?: p.targetStudents
                            val readByStudentIds = (snapshot.get("readByStudentIds") as? List<*>)?.mapNotNull { it?.toString() } ?: p.readByStudentIds
                            val createdBy = snapshot.getString("createdBy") ?: snapshot.getString("teacherId") ?: p.createdBy.ifBlank { p.teacherId }
                            val publishedAt = snapshot.getLong("publishedAt") ?: p.publishedAt

                            p.copy(
                                id = snapshot.id,
                                announcementId = snapshot.id,
                                body = body,
                                content = body,
                                sectionId = sectionId,
                                priority = priority,
                                targetStudents = targetStudents,
                                readByStudentIds = readByStudentIds,
                                createdBy = createdBy,
                                teacherId = createdBy,
                                publishedAt = publishedAt
                            )
                        }
                        trySend(ann)
                    } else {
                        trySend(null)
                    }
                }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching getAnnouncementById listener: ${e.message}")
            trySend(null)
            null
        }
        awaitClose { listener?.remove() }
    }

    suspend fun addAnnouncement(announcement: Announcement) {
        try {
            val docRef = if (announcement.id.isNotBlank()) announcementsCollection.document(announcement.id) else announcementsCollection.document()
            val now = if (announcement.createdAt == 0L) System.currentTimeMillis() else announcement.createdAt
            val effectiveTeacherId = announcement.teacherId.ifBlank { announcement.createdBy.ifBlank { try { auth.currentUser?.uid ?: "" } catch (e: Exception) { "" } } }
            val cId = if (announcement.targetType == AnnouncementTargetType.SPECIFIC_CLASS) {
                announcement.classId.ifBlank { announcement.targetId ?: "" }
            } else ""
            val sId = if (announcement.targetType == AnnouncementTargetType.SPECIFIC_STUDENT) {
                announcement.studentId.ifBlank { announcement.targetId ?: "" }
            } else ""

            val newAnnouncement = announcement.copy(
                id = docRef.id,
                announcementId = docRef.id,
                body = announcement.effectiveBody,
                content = announcement.effectiveBody,
                sectionId = announcement.sectionId.ifBlank { "quran" },
                priority = announcement.priority.ifBlank { "NORMAL" },
                createdBy = effectiveTeacherId,
                teacherId = effectiveTeacherId,
                classId = cId,
                studentId = sId,
                targetId = if (cId.isNotBlank()) cId else if (sId.isNotBlank()) sId else announcement.targetId,
                publishedAt = if (announcement.status == AnnouncementStatus.PUBLISHED && announcement.publishedAt == 0L) now else announcement.publishedAt,
                createdAt = now,
                updatedAt = now
            )
            docRef.set(newAnnouncement).await()

            if (newAnnouncement.status == AnnouncementStatus.PUBLISHED) {
                notifyStudentsForAnnouncement(newAnnouncement)
            }
        } catch (e: Exception) {
            Log.e(tag, "Error adding announcement", e)
        }
    }

    suspend fun updateAnnouncement(announcement: Announcement) {
        try {
            val oldDoc = announcementsCollection.document(announcement.id).get().await()
            val oldStatus = oldDoc.toObject(Announcement::class.java)?.status

            val cId = if (announcement.targetType == AnnouncementTargetType.SPECIFIC_CLASS) {
                announcement.classId.ifBlank { announcement.targetId ?: "" }
            } else ""
            val sId = if (announcement.targetType == AnnouncementTargetType.SPECIFIC_STUDENT) {
                announcement.studentId.ifBlank { announcement.targetId ?: "" }
            } else ""

            val now = System.currentTimeMillis()
            val publishedAt = if (announcement.status == AnnouncementStatus.PUBLISHED && announcement.publishedAt == 0L) now else announcement.publishedAt

            val updatedAnnouncement = announcement.copy(
                announcementId = announcement.id,
                body = announcement.effectiveBody,
                content = announcement.effectiveBody,
                sectionId = announcement.sectionId.ifBlank { "quran" },
                priority = announcement.priority.ifBlank { "NORMAL" },
                classId = cId,
                studentId = sId,
                targetId = if (cId.isNotBlank()) cId else if (sId.isNotBlank()) sId else announcement.targetId,
                publishedAt = publishedAt,
                updatedAt = now
            )

            announcementsCollection.document(announcement.id).set(updatedAnnouncement).await()

            if (oldStatus != AnnouncementStatus.PUBLISHED && announcement.status == AnnouncementStatus.PUBLISHED) {
                notifyStudentsForAnnouncement(updatedAnnouncement)
            }
        } catch (e: Exception) {
            Log.e(tag, "Error updating announcement", e)
        }
    }

    suspend fun deleteAnnouncement(id: String) {
        try {
            announcementsCollection.document(id).delete().await()
        } catch (e: Exception) {
            Log.e(tag, "Error deleting announcement", e)
        }
    }

    suspend fun markAnnouncementAsRead(announcementId: String, studentId: String) {
        if (announcementId.isBlank() || studentId.isBlank()) return
        try {
            announcementsCollection.document(announcementId).update(
                "readByStudentIds", FieldValue.arrayUnion(studentId),
                "updatedAt", System.currentTimeMillis()
            ).await()
        } catch (e: Exception) {
            Log.w(tag, "markAnnouncementAsRead update error: ${e.message}")
            try {
                val doc = announcementsCollection.document(announcementId).get().await()
                val existing = (doc.get("readByStudentIds") as? List<*>)?.mapNotNull { it?.toString() }?.toMutableSet() ?: mutableSetOf()
                if (!existing.contains(studentId)) {
                    existing.add(studentId)
                    announcementsCollection.document(announcementId).set(
                        mapOf("readByStudentIds" to existing.toList()),
                        SetOptions.merge()
                    ).await()
                }
            } catch (e2: Exception) {
                Log.e(tag, "Failed fallback markAnnouncementAsRead", e2)
            }
        }
    }

    private suspend fun notifyStudentsForAnnouncement(announcement: Announcement) {
        try {
            val targetStudentIds = mutableSetOf<String>()

            when (announcement.targetType) {
                AnnouncementTargetType.ALL_STUDENTS -> {
                    val teacherStudents = studentsCollection
                        .whereEqualTo("teacherId", announcement.teacherId)
                        .get()
                        .await()
                    for (doc in teacherStudents.documents) {
                        targetStudentIds.add(doc.id)
                        val uid = doc.getString("uid")
                        if (!uid.isNullOrBlank()) targetStudentIds.add(uid)
                    }
                }
                AnnouncementTargetType.SPECIFIC_CLASS -> {
                    val targetClassId = announcement.classId.ifBlank { announcement.targetId ?: "" }
                    if (targetClassId.isNotBlank()) {
                        val classStudents = studentsCollection
                            .whereEqualTo("classId", targetClassId)
                            .get()
                            .await()
                        for (doc in classStudents.documents) {
                            targetStudentIds.add(doc.id)
                            val uid = doc.getString("uid")
                            if (!uid.isNullOrBlank()) targetStudentIds.add(uid)
                        }
                        // Also check by classRoomId for backward compatibility
                        val classRoomStudents = studentsCollection
                            .whereEqualTo("classRoomId", targetClassId)
                            .get()
                            .await()
                        for (doc in classRoomStudents.documents) {
                            targetStudentIds.add(doc.id)
                            val uid = doc.getString("uid")
                            if (!uid.isNullOrBlank()) targetStudentIds.add(uid)
                        }
                    }
                }
                AnnouncementTargetType.SPECIFIC_STUDENT -> {
                    val targetStudentId = announcement.studentId.ifBlank { announcement.targetId ?: "" }
                    if (targetStudentId.isNotBlank()) {
                        targetStudentIds.add(targetStudentId)
                        // If it's a student doc ID, also try to fetch uid
                        val stdDoc = studentsCollection.document(targetStudentId).get().await()
                        if (stdDoc.exists()) {
                            val uid = stdDoc.getString("uid")
                            if (!uid.isNullOrBlank()) targetStudentIds.add(uid)
                        }
                    }
                }
            }

            if (targetStudentIds.isNotEmpty()) {
                val now = System.currentTimeMillis()
                val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                val timeFormat = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                val dateStr = dateFormat.format(java.util.Date(now))
                val timeStr = timeFormat.format(java.util.Date(now))

                val chunks = targetStudentIds.chunked(450)
                for (chunk in chunks) {
                    val batch = firestore.batch()
                    for (targetUserId in chunk) {
                        val notifRef = notificationsCollection.document()
                        val notification = Notification(
                            id = notifRef.id,
                            notificationId = notifRef.id,
                            recipientId = targetUserId,
                            title = "إعلان جديد: ${announcement.title}",
                            content = announcement.content,
                            message = announcement.title,
                            body = announcement.content,
                            type = NotificationType.NEW_ANNOUNCEMENT,
                            date = dateStr,
                            time = timeStr,
                            sender = "المعلم",
                            senderId = announcement.teacherId,
                            teacherId = announcement.teacherId,
                            userId = targetUserId,
                            targetUserId = targetUserId,
                            targetId = announcement.targetId,
                            relatedId = announcement.id,
                            relatedItemId = announcement.id,
                            referenceId = announcement.id,
                            relatedType = "announcement",
                            expiresAt = announcement.expiresAt,
                            isRead = false,
                            createdAt = now
                        )
                        batch.set(notifRef, notification)
                    }
                    batch.commit().await()
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Error notifying students about announcement", e)
        }
    }
}
