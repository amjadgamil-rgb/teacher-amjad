package com.example.data.source

import android.util.Log
import com.example.data.FirebaseInitializer
import com.example.domain.model.DirectMessage
import com.example.domain.model.MessageCategory
import com.example.domain.model.MessagePriority
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreDirectMessageDataSource(
    private val firestore: FirebaseFirestore = FirebaseInitializer.firestore,
    private val auth: FirebaseAuth = FirebaseInitializer.auth
) {
    private val tag = "FirestoreMsgDS"
    private val messagesCollection by lazy { firestore.collection("direct_messages") }

    fun getMessages(sectionId: String = ""): Flow<List<DirectMessage>> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }

        val listener = try {
            val query = if (sectionId.isNotBlank()) {
                messagesCollection.whereEqualTo("sectionId", sectionId)
            } else {
                messagesCollection
            }

            query.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(tag, "Firestore getMessages error: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val messages = snapshot.documents.mapNotNull { doc ->
                        try {
                            val id = doc.getString("id") ?: doc.id
                            val convId = doc.getString("conversationId") ?: ""
                            val secId = doc.getString("sectionId") ?: "quran"
                            val sId = doc.getString("senderId") ?: ""
                            val sName = doc.getString("senderName") ?: ""
                            val sRole = doc.getString("senderRole") ?: "TEACHER"
                            val rId = doc.getString("recipientId") ?: ""
                            val rName = doc.getString("recipientName") ?: ""
                            val rRole = doc.getString("recipientRole") ?: "STUDENT"
                            val stId = doc.getString("studentId") ?: ""
                            val stName = doc.getString("studentName") ?: ""
                            val title = doc.getString("title") ?: ""
                            val body = doc.getString("body") ?: ""
                            val category = MessageCategory.fromString(doc.getString("category") ?: "GENERAL")
                            val priority = MessagePriority.fromString(doc.getString("priority") ?: "NORMAL")
                            val relType = doc.getString("relatedType") ?: ""
                            val relId = doc.getString("relatedId") ?: ""
                            val relTitle = doc.getString("relatedTitle") ?: ""
                            val isRead = doc.getBoolean("isRead") ?: false
                            val readAt = doc.getLong("readAt") ?: 0L
                            val isStarred = doc.getBoolean("isStarred") ?: false
                            val isPinned = doc.getBoolean("isPinned") ?: false
                            val isArchived = doc.getBoolean("isArchived") ?: false
                            val date = doc.getString("date") ?: ""
                            val time = doc.getString("time") ?: ""
                            val createdAt = doc.getLong("createdAt") ?: 0L

                            DirectMessage(
                                id = id,
                                conversationId = convId,
                                sectionId = secId,
                                senderId = sId,
                                senderName = sName,
                                senderRole = sRole,
                                recipientId = rId,
                                recipientName = rName,
                                recipientRole = rRole,
                                studentId = stId,
                                studentName = stName,
                                title = title,
                                body = body,
                                category = category,
                                priority = priority,
                                relatedType = relType,
                                relatedId = relId,
                                relatedTitle = relTitle,
                                isRead = isRead,
                                readAt = readAt,
                                isStarred = isStarred,
                                isPinned = isPinned,
                                isArchived = isArchived,
                                date = date,
                                time = time,
                                createdAt = createdAt
                            )
                        } catch (e: Exception) {
                            null
                        }
                    }
                    trySend(messages.sortedBy { it.createdAt })
                }
            }
        } catch (e: Exception) {
            trySend(emptyList())
            null
        }

        awaitClose { listener?.remove() }
    }

    suspend fun saveMessage(message: DirectMessage) {
        try {
            if (message.id.isBlank()) return
            val data = hashMapOf(
                "id" to message.id,
                "conversationId" to message.conversationId,
                "sectionId" to message.sectionId,
                "senderId" to message.senderId,
                "senderName" to message.senderName,
                "senderRole" to message.senderRole,
                "recipientId" to message.recipientId,
                "recipientName" to message.recipientName,
                "recipientRole" to message.recipientRole,
                "studentId" to message.studentId,
                "studentName" to message.studentName,
                "title" to message.title,
                "body" to message.body,
                "category" to message.category.name,
                "priority" to message.priority.name,
                "relatedType" to message.relatedType,
                "relatedId" to message.relatedId,
                "relatedTitle" to message.relatedTitle,
                "isRead" to message.isRead,
                "readAt" to message.readAt,
                "isStarred" to message.isStarred,
                "isPinned" to message.isPinned,
                "isArchived" to message.isArchived,
                "date" to message.date,
                "time" to message.time,
                "createdAt" to message.createdAt
            )
            messagesCollection.document(message.id).set(data, SetOptions.merge()).await()
        } catch (e: Exception) {
            Log.e(tag, "Error saving direct message: ${message.id}", e)
        }
    }

    suspend fun deleteMessage(id: String) {
        try {
            if (id.isNotBlank()) {
                messagesCollection.document(id).delete().await()
            }
        } catch (e: Exception) {
            Log.e(tag, "Error deleting direct message: $id", e)
        }
    }

    suspend fun markMessagesAsRead(conversationId: String, readByRole: String) {
        try {
            if (conversationId.isBlank()) return
            val snapshot = messagesCollection
                .whereEqualTo("conversationId", conversationId)
                .get()
                .await()

            val now = System.currentTimeMillis()
            val batch = firestore.batch()
            var count = 0

            for (doc in snapshot.documents) {
                val isRead = doc.getBoolean("isRead") ?: false
                val recipientRole = doc.getString("recipientRole") ?: ""
                val shouldMark = if (readByRole == "TEACHER") {
                    recipientRole == "TEACHER"
                } else {
                    recipientRole == "STUDENT" || recipientRole == "PARENT"
                }

                if (!isRead && shouldMark) {
                    batch.update(doc.reference, mapOf(
                        "isRead" to true,
                        "readAt" to now
                    ))
                    count++
                }
            }

            if (count > 0) {
                batch.commit().await()
                Log.d(tag, "Marked $count messages as read in conversation: $conversationId")
            }
        } catch (e: Exception) {
            Log.e(tag, "Error marking messages as read for conversation: $conversationId", e)
        }
    }

    suspend fun togglePinConversation(conversationId: String, isPinned: Boolean) {
        try {
            if (conversationId.isBlank()) return
            val snapshot = messagesCollection
                .whereEqualTo("conversationId", conversationId)
                .get()
                .await()

            val batch = firestore.batch()
            for (doc in snapshot.documents) {
                batch.update(doc.reference, "isPinned", isPinned)
            }
            batch.commit().await()
            Log.d(tag, "Toggled pin ($isPinned) for conversation: $conversationId")
        } catch (e: Exception) {
            Log.e(tag, "Error toggling pin for conversation: $conversationId", e)
        }
    }

    suspend fun toggleArchiveConversation(conversationId: String, isArchived: Boolean) {
        try {
            if (conversationId.isBlank()) return
            val snapshot = messagesCollection
                .whereEqualTo("conversationId", conversationId)
                .get()
                .await()

            val batch = firestore.batch()
            for (doc in snapshot.documents) {
                batch.update(doc.reference, "isArchived", isArchived)
            }
            batch.commit().await()
            Log.d(tag, "Toggled archive ($isArchived) for conversation: $conversationId")
        } catch (e: Exception) {
            Log.e(tag, "Error toggling archive for conversation: $conversationId", e)
        }
    }
}
