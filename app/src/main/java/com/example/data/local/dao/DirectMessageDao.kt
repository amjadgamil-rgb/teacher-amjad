package com.example.data.local.dao

import androidx.room.*
import com.example.data.local.entity.DirectMessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DirectMessageDao {

    @Query("SELECT * FROM direct_messages WHERE sectionId = :sectionId ORDER BY createdAt DESC")
    fun getMessagesBySection(sectionId: String): Flow<List<DirectMessageEntity>>

    @Query("SELECT * FROM direct_messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    fun getMessagesByConversation(conversationId: String): Flow<List<DirectMessageEntity>>

    @Query("SELECT * FROM direct_messages WHERE studentId = :studentId AND sectionId = :sectionId ORDER BY createdAt ASC")
    fun getMessagesForStudent(studentId: String, sectionId: String): Flow<List<DirectMessageEntity>>

    @Query("SELECT * FROM direct_messages WHERE id = :id LIMIT 1")
    suspend fun getMessageById(id: String): DirectMessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: DirectMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<DirectMessageEntity>)

    @Query("UPDATE direct_messages SET isRead = 1, readAt = :readAt WHERE conversationId = :conversationId AND recipientRole = :role")
    suspend fun markConversationAsRead(conversationId: String, role: String, readAt: Long = System.currentTimeMillis())

    @Query("UPDATE direct_messages SET isPinned = :isPinned WHERE conversationId = :conversationId")
    suspend fun togglePinConversation(conversationId: String, isPinned: Boolean)

    @Query("UPDATE direct_messages SET isArchived = :isArchived WHERE conversationId = :conversationId")
    suspend fun toggleArchiveConversation(conversationId: String, isArchived: Boolean)

    @Query("DELETE FROM direct_messages WHERE id = :messageId")
    suspend fun deleteMessageById(messageId: String)

    @Query("DELETE FROM direct_messages WHERE conversationId = :conversationId")
    suspend fun deleteConversation(conversationId: String)
}
