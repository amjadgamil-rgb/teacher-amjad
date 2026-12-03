package com.example.service

import android.Manifest
import android.app.NotificationChannel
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

object LocalNotificationHelper {
    private const val TAG = "LocalNotificationHelper"

    const val CHANNEL_ID_ALERTS = "amjad_alerts_channel"
    const val CHANNEL_ID_EXAMS = "amjad_exams_channel"
    const val CHANNEL_ID_ASSIGNMENTS = "amjad_assignments_channel"
    const val CHANNEL_ID_REMINDERS = "amjad_reminders_channel"

    fun initChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val alertsName = try { context.getString(R.string.channel_alerts_name) } catch (e: Exception) { "تنبيهات وإشعارات الأستاذ أمجد" }
            val alertsDesc = try { context.getString(R.string.channel_alerts_desc) } catch (e: Exception) { "إشعارات عامة وتنبيهات الحضور والإعلانات الفورية العاجلة" }

            val examsName = try { context.getString(R.string.channel_exams_name) } catch (e: Exception) { "اختبارات وجلسات التقييم والتسميع" }
            val examsDesc = try { context.getString(R.string.channel_exams_desc) } catch (e: Exception) { "إشعارات الاختبارات، جلسات التسميع الشفهي والنتائج والتقييمات الفورية" }

            val assignmentsName = try { context.getString(R.string.channel_assignments_name) } catch (e: Exception) { "الواجبات والمهام المدرسية والقرآنية" }
            val assignmentsDesc = try { context.getString(R.string.channel_assignments_desc) } catch (e: Exception) { "إشعارات الواجبات الجديدة، تذكيرات التسليم والمهام المعينة" }

            val remindersName = try { context.getString(R.string.channel_reminders_name) } catch (e: Exception) { "تذكيرات الحصص والمراجعة" }
            val remindersDesc = try { context.getString(R.string.channel_reminders_desc) } catch (e: Exception) { "تذكيرات المواعيد والدروس والمراجعة الدورية" }

            val alertsChannel = NotificationChannel(
                CHANNEL_ID_ALERTS,
                alertsName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = alertsDesc
                enableLights(true)
                lightColor = Color.CYAN
                enableVibration(true)
                setShowBadge(true)
            }

            val examsChannel = NotificationChannel(
                CHANNEL_ID_EXAMS,
                examsName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = examsDesc
                enableLights(true)
                lightColor = Color.CYAN
                enableVibration(true)
                setShowBadge(true)
            }

            val assignmentsChannel = NotificationChannel(
                CHANNEL_ID_ASSIGNMENTS,
                assignmentsName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = assignmentsDesc
                enableLights(true)
                lightColor = Color.YELLOW
                enableVibration(true)
                setShowBadge(true)
            }

            val remindersChannel = NotificationChannel(
                CHANNEL_ID_REMINDERS,
                remindersName,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = remindersDesc
                enableLights(true)
                enableVibration(true)
                setShowBadge(true)
            }

            notificationManager.createNotificationChannel(alertsChannel)
            notificationManager.createNotificationChannel(examsChannel)
            notificationManager.createNotificationChannel(assignmentsChannel)
            notificationManager.createNotificationChannel(remindersChannel)
        }
    }

    fun showNotification(
        context: Context,
        title: String,
        body: String,
        notificationId: String = "",
        type: NotificationType = NotificationType.SYSTEM,
        relatedType: String = "",
        relatedId: String = ""
    ) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    Log.d(TAG, "Notification permission not granted; skipping system notification tray.")
                    return
                }
            }

            initChannels(context)

            val channelId = when (type) {
                NotificationType.EXAM, NotificationType.NEW_EXAM, NotificationType.EXAM_RESULT, NotificationType.EXAM_REMINDER -> CHANNEL_ID_EXAMS
                NotificationType.ASSIGNMENT, NotificationType.NEW_ASSIGNMENT, NotificationType.ASSIGNMENT_REMINDER -> CHANNEL_ID_ASSIGNMENTS
                NotificationType.REMINDER, NotificationType.QURAN_PLAN_REMINDER -> CHANNEL_ID_REMINDERS
                else -> CHANNEL_ID_ALERTS
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("notificationId", notificationId)
                putExtra("type", type.name)
                putExtra("relatedType", relatedType)
                putExtra("relatedId", relatedId)
                putExtra("fromNotification", true)
            }

            val requestCode = (System.currentTimeMillis() % 100000).toInt()
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or (
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
            )

            val pendingIntent = TaskStackBuilder.create(context).run {
                addNextIntentWithParentStack(intent)
                getPendingIntent(requestCode, flags)
            }

            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(Color.parseColor("#00E5FF"))
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)

            val notificationManager = NotificationManagerCompat.from(context)
            notificationManager.notify(requestCode, builder.build())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to display local notification: ${e.message}", e)
        }
    }
}
