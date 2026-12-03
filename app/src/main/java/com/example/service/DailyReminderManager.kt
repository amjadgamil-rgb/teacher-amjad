package com.example.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Calendar

/**
 * Schedules daily offline local reminders (attendance / Quran circle follow-up)
 * using Play-Policy-compliant inexact repeating alarms (no restricted exact-alarm permission).
 */
object DailyReminderManager {
    private const val PREFS_NAME = "amjad_daily_reminder_prefs"
    private const val KEY_ENABLED = "reminder_enabled"
    private const val KEY_HOUR = "reminder_hour"
    private const val KEY_MINUTE = "reminder_minute"
    private const val REQUEST_CODE = 4401

    var isEnabled by mutableStateOf(false)
        private set
    var reminderHour by mutableIntStateOf(16)
        private set
    var reminderMinute by mutableIntStateOf(0)
        private set

    fun init(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        isEnabled = prefs.getBoolean(KEY_ENABLED, false)
        reminderHour = prefs.getInt(KEY_HOUR, 16)
        reminderMinute = prefs.getInt(KEY_MINUTE, 0)
        if (isEnabled) {
            scheduleReminder(context, reminderHour, reminderMinute)
        }
    }

    fun setReminder(context: Context, enabled: Boolean, hour: Int = reminderHour, minute: Int = reminderMinute) {
        val appCtx = context.applicationContext
        isEnabled = enabled
        reminderHour = hour
        reminderMinute = minute
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .putInt(KEY_HOUR, hour)
            .putInt(KEY_MINUTE, minute)
            .apply()

        if (enabled) {
            scheduleReminder(appCtx, hour, minute)
        } else {
            cancelReminder(appCtx)
        }
    }

    fun formattedTime(): String {
        val isPm = reminderHour >= 12
        val hour12 = when {
            reminderHour == 0 -> 12
            reminderHour > 12 -> reminderHour - 12
            else -> reminderHour
        }
        val minStr = reminderMinute.toString().padStart(2, '0')
        return "$hour12:$minStr ${if (isPm) "مساءً" else "صباحاً"}"
    }

    fun sendTestReminderNow(context: Context) {
        LocalNotificationHelper.initChannels(context)
        LocalNotificationHelper.showNotification(
            context = context,
            title = "تذكير يومي — تطبيق الأستاذ أمجد",
            body = "حان وقت تسجيل الحضور اليومي ومتابعة تسميع الطلاب وإنجازات الحلقة.",
            notificationId = "daily_reminder_test_$REQUEST_CODE",
            type = com.example.domain.model.NotificationType.REMINDER
        )
    }

    private fun scheduleReminder(context: Context, hour: Int, minute: Int) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pendingIntent = buildPendingIntent(context)
            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pendingIntent
            )
            Log.d("DailyReminderManager", "Scheduled daily reminder at $hour:$minute")
        } catch (e: Exception) {
            Log.w("DailyReminderManager", "Could not schedule reminder: ${e.message}")
        }
    }

    private fun cancelReminder(context: Context) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            alarmManager.cancel(buildPendingIntent(context))
        } catch (e: Exception) {
            Log.w("DailyReminderManager", "Could not cancel reminder: ${e.message}")
        }
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DailyReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        try {
            LocalNotificationHelper.initChannels(context)
            LocalNotificationHelper.showNotification(
                context = context,
                title = "تذكير المتابعة اليومية",
                body = "لا تنسَ تسجيل حضور الطلاب ومتابعة الحفظ والمراجعة اليوم في تطبيق الأستاذ أمجد.",
                notificationId = "daily_reminder_4401",
                type = com.example.domain.model.NotificationType.REMINDER
            )
        } catch (e: Exception) {
            Log.w("DailyReminderReceiver", "Reminder broadcast error: ${e.message}")
        }
    }
}
