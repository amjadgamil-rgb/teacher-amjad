package com.example.service

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

object FcmTokenManager {
    private const val TAG = "FcmTokenManager"

    fun syncTokenForCurrentUser(userId: String) {
        if (userId.isBlank()) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Ensure Firebase is initialized before calling FirebaseMessaging
                if (FirebaseApp.getApps(com.example.data.FirebaseInitializer.firestore.app.applicationContext).isEmpty()) {
                    Log.d(TAG, "FirebaseApp is not yet initialized. Skipping FCM token sync.")
                    return@launch
                }
                
                val messaging = try {
                    FirebaseMessaging.getInstance()
                } catch (t: Throwable) {
                    Log.w(TAG, "FirebaseMessaging instance not available: ${t.message}")
                    null
                } ?: return@launch

                val token = try {
                    messaging.token.await()
                } catch (t: Throwable) {
                    Log.w(TAG, "FCM token retrieval skipped or failed gracefully (e.g. no Google Play Services): ${t.message}")
                    null
                }

                if (!token.isNullOrBlank()) {
                    saveToken(userId, token)
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Handled FCM token retrieval note: ${t.message}")
            }
        }
    }

    fun saveToken(userId: String, token: String) {
        if (userId.isBlank() || token.isBlank()) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = FirebaseFirestore.getInstance()
                val tokenData = hashMapOf(
                    "userId" to userId,
                    "fcmToken" to token,
                    "deviceModel" to android.os.Build.MODEL,
                    "updatedAt" to System.currentTimeMillis()
                )
                db.collection("fcm_tokens").document(userId).set(tokenData).await()
                Log.d(TAG, "Successfully synced FCM token for user: $userId")
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to save FCM token to Firestore: ${t.message}")
            }
        }
    }
}

