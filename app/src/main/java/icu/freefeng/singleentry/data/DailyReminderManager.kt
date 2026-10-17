package icu.freefeng.singleentry.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import icu.freefeng.singleentry.MainActivity
import icu.freefeng.singleentry.R
import java.time.Instant
import java.time.ZoneId

private const val REMINDER_REQUEST_CODE = 2741
private const val NOTIFICATION_REQUEST_CODE = 2742
private const val CHANNEL_ID = "daily_reminder"
private const val TAG = "DailyReminder"

object DailyReminderManager {
    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
    }

    fun sync(context: Context, preferences: AppPreferences) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = pendingIntent(context)
        alarmManager.cancel(pendingIntent)
        ensureChannel(context)
        if (!preferences.dailyReminderEnabled) {
            Log.i(TAG, "Daily reminder disabled; pending alarm cancelled")
            return
        }
        val trigger = nextReminderTriggerMillis(
            nowMillis = System.currentTimeMillis(),
            zoneId = ZoneId.systemDefault(),
            hour = preferences.dailyReminderHour,
            minute = preferences.dailyReminderMinute
        )
        scheduleOneShot(alarmManager, trigger, pendingIntent)
        Log.i(TAG, "Daily reminder scheduled for $trigger")
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "每日提醒", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
    }

    private fun pendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        REMINDER_REQUEST_CODE,
        Intent(context, DailyReminderReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun scheduleOneShot(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
                return
            } catch (error: SecurityException) {
                Log.w(TAG, "Exact alarm permission unavailable; using an inexact idle alarm", error)
            }
        }
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }
}

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val preferences = PreferencesStore(context).load()
        if (!preferences.dailyReminderEnabled) {
            DailyReminderManager.sync(context, preferences)
            return
        }
        DailyReminderManager.ensureChannel(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context, NOTIFICATION_REQUEST_CODE, launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("小橘账本")
            .setContentText("记一笔今天的账吧")
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        context.getSystemService(NotificationManager::class.java)?.notify(2741, notification)
        // One-shot alarms are rescheduled after delivery. This avoids the large
        // batching delays that repeating alarms can accumulate while the phone is idle.
        DailyReminderManager.sync(context, preferences)
    }
}

/** Restores a persisted reminder after reboot, app replacement or clock changes. */
class DailyReminderRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> DailyReminderManager.sync(
                context,
                PreferencesStore(context).load()
            )
        }
    }
}

internal fun nextReminderTriggerMillis(
    nowMillis: Long,
    zoneId: ZoneId,
    hour: Int,
    minute: Int
): Long {
    val now = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
    var next = now.toLocalDate()
        .atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        .atZone(zoneId)
    if (!next.toInstant().isAfter(now.toInstant())) next = next.plusDays(1)
    return next.toInstant().toEpochMilli()
}
