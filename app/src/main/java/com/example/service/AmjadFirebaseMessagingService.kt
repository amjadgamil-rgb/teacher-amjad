package com.example.service

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.TaskStackBuilder
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.NotificationType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Background Firebase Cloud Messaging (FCM) Service for Teacher Amjad Educational App.
 * Handles background device tokens, incoming payloads, and synthetic backstack deep-links.
 */
class AmjadFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "FCM onNewToken generated: $token")
        
        try {
            val currentUserId = FirebaseAuth.getInstance().currentUser?.uid
            if (!currentUserId.isNullOrBlank()) {
                updateTokenInFirestore(currentUserId, token)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error in onNewToken: ${e.message}")
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d(TAG, "FCM Message received from: ${remoteMessage.from}")

        // 1. Extract Title and Body
        val title = remoteMessage.notification?.title
            ?: remoteMessage.data["title"]
            ?: getString(R.string.app_name)

        val body = remoteMessage.notification?.body
            ?: remoteMessage.data["body"]
            ?: remoteMessage.data["content"]
            ?: remoteMessage.data["message"]
            ?: ""

        // 2. Extract Deep-link and Payload Metadata
        val notificationId = remoteMessage.data["notificationId"] ?: remoteMessage.data["id"] ?: ""
        val relatedType = remoteMessage.data["relatedType"] ?: remoteMessage.data["type"] ?: ""
        val relatedId = remoteMessage.data["relatedId"] ?: remoteMessage.data["relatedItemId"] ?: ""
        val sectionId = remoteMessage.data["sectionId"] ?: ""
        val conversationId = remoteMessage.data["conversationId"] ?: ""
        val studentId = remoteMessage.data["studentId"] ?: ""

        // 3. Build & Dispatch System Notification
        showSystemNotification(
            title = title,
            body = body,
            notificationId = notificationId,
            relatedType = relatedType,
            relatedId = relatedId,
            sectionId = sectionId,
            conversationId = conversationId,
            studentId = studentId
        )
    }

    private fun showSystemNotification(
        title: String,
        body: String,
        notificationId: String,
        relatedType: String,
        relatedId: String,
        sectionId: String,
        conversationId: String,
        studentId: String
    ) {
        try {
            // Android 13+ Notification Permission Check
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val hasPermission = ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

                if (!hasPermission) {
                    Log.d(TAG, "POST_NOTIFICATIONS permission not granted; suppressing FCM notification tray.")
                    return
                }
            }

            // Ensure notification channels are initialized
            LocalNotificationHelper.initChannels(this)

            // Select channel based on relatedType
            val channelId = when (relatedType.uppercase()) {
                "EXAM", "QUIZ", "ORAL_RECITATION", "EXAM_REMINDER" -> LocalNotificationHelper.CHANNEL_ID_EXAMS
                "ASSIGNMENT", "HOMEWORK", "ASSIGNMENT_REMINDER" -> LocalNotificationHelper.CHANNEL_ID_ASSIGNMENTS
                "REMINDER", "SCHEDULE" -> LocalNotificationHelper.CHANNEL_ID_REMINDERS
                else -> LocalNotificationHelper.CHANNEL_ID_ALERTS
            }

            // Build synthetic backstack Intent targeting MainActivity with deep-link navigation extras
            val mainIntent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("notificationId", notificationId)
                putExtra("relatedType", relatedType)
                putExtra("relatedId", relatedId)
                putExtra("sectionId", sectionId)
                putExtra("conversationId", conversationId)
                putExtra("studentId", studentId)
                putExtra("fromFCM", true)
            }

            val requestCode = (System.currentTimeMillis() % 100000).toInt()
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or (
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
            )

            // Synthetic backstack PendingIntent
            val pendingIntent = TaskStackBuilder.create(this).run {
                addNextIntentWithParentStack(mainIntent)
                getPendingIntent(requestCode, flags)
            }

            // Notification Visual Styling
            val notificationBuilder = NotificationCompat.Builder(this, channelId)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(Color.parseColor("#00E5FF")) // Cyan Theme Accent
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setDefaults(NotificationCompat.DEFAULT_ALL)

            val notificationManager = NotificationManagerCompat.from(this)
            notificationManager.notify(requestCode, notificationBuilder.build())
            Log.d(TAG, "Notification successfully posted for type: $relatedType, id: $relatedId")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to display FCM notification: ${e.message}", e)
        }
    }

    private fun updateTokenInFirestore(userId: String, token: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = FirebaseFirestore.getInstance()
                val tokenPayload = hashMapOf(
                    "userId" to userId,
                    "fcmToken" to token,
                    "deviceModel" to Build.MODEL,
                    "osVersion" to Build.VERSION.RELEASE,
                    "updatedAt" to System.currentTimeMillis()
                )

                // 1. Save in dedicated fcm_tokens collection
                db.collection("fcm_tokens").document(userId).set(tokenPayload, SetOptions.merge()).await()

                // 2. Also update token in users profile collection for direct lookup
                db.collection("users").document(userId).set(
                    hashMapOf("fcmToken" to token, "lastTokenUpdate" to System.currentTimeMillis()),
                    SetOptions.merge()
                ).await()

                Log.d(TAG, "Successfully updated FCM token in Firestore for user: $userId")
            } catch (t: Throwable) {
                Log.w(TAG, "Could not update token in Firestore: ${t.message}")
            }
        }
    }

    companion object {
        private const val TAG = "AmjadFCMService"
    }
}
