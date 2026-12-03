package com.example.data.source

import android.util.Log
import com.example.data.FirebaseInitializer
import com.example.domain.model.ClassRoom
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreClassDataSource(
    private val firestore: FirebaseFirestore = FirebaseInitializer.firestore,
    private val auth: FirebaseAuth = FirebaseInitializer.auth
) {
    private val tag = "FirestoreClassDS"
    private val collection by lazy { firestore.collection("classes") }

    fun getClassRooms(): Flow<List<ClassRoom>> = callbackFlow {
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
                        Log.w(tag, "Firestore getClassRooms note: ${error.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    
                    val classes = snapshot?.documents?.mapNotNull { doc ->
                        try {
                            doc.toObject(ClassRoom::class.java)?.copy(id = doc.id)
                        } catch (e: Exception) {
                            Log.w(tag, "Skipping malformed classRoom doc ${doc.id}: ${e.message}")
                            null
                        }
                    } ?: emptyList()
                    
                    trySend(classes)
                }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching getClassRooms listener: ${e.message}")
            trySend(emptyList())
            null
        }
            
        awaitClose { listener?.remove() }
    }

    fun getClassRoomById(id: String): Flow<ClassRoom?> = callbackFlow {
        val currentUser = try { auth.currentUser } catch (e: Exception) { null }
        if (id.isBlank() || currentUser == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val listener = try {
            collection.document(id)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(tag, "Firestore getClassRoomById note: ${error.message}")
                        trySend(null)
                        return@addSnapshotListener
                    }
                    val classRoom = try {
                        snapshot?.toObject(ClassRoom::class.java)?.copy(id = snapshot.id)
                    } catch (e: Exception) {
                        null
                    }
                    trySend(classRoom)
                }
        } catch (e: Exception) {
            Log.w(tag, "Exception attaching getClassRoomById listener: ${e.message}")
            trySend(null)
            null
        }
        awaitClose { listener?.remove() }
    }

    suspend fun addClassRoom(classRoom: ClassRoom) {
        try {
            val teacherId = auth.currentUser?.uid ?: return
            val docRef = collection.document()
            val newClass = classRoom.copy(
                id = docRef.id,
                teacherId = teacherId,
                createdAt = System.currentTimeMillis()
            )
            docRef.set(newClass).await()
        } catch (e: Exception) {
            Log.e(tag, "Error adding classRoom", e)
        }
    }

    suspend fun updateClassRoom(classRoom: ClassRoom) {
        try {
            if (classRoom.id.isBlank()) return
            collection.document(classRoom.id).set(classRoom).await()
        } catch (e: Exception) {
            Log.e(tag, "Error updating classRoom", e)
        }
    }

    suspend fun deleteClassRoom(id: String) {
        try {
            collection.document(id).delete().await()
        } catch (e: Exception) {
            Log.e(tag, "Error deleting classRoom", e)
        }
    }
}
