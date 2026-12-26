package com.qinglv.health.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.qinglv.health.MainActivity
import com.qinglv.health.R
import java.util.Calendar

object ReminderManager {
    const val CHANNEL_ID = "qinglv_reminders"
    const val EXTRA_REMINDER_ID = "reminder_id"
    const val EXTRA_TITLE = "reminder_title"
    const val EXTRA_SUBTITLE = "reminder_subtitle"

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "轻律健康提醒",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "称重、喝水与日常运动打卡提醒"
        }
        nm.createNotificationChannel(channel)
    }

    fun syncAll(context: Context, reminders: List<ReminderItem>) {
        ensureChannel(context)
        reminders.forEach { item ->
            if (item.enabled) schedule(context, item) else cancel(context, item.id)
        }
    }

    fun schedule(context: Context, item: ReminderItem) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(context, item)

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, item.hour)
            set(Calendar.MINUTE, item.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    fun cancel(context: Context, reminderId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            reminderId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
    }

    fun showNotificationNow(context: Context, id: String, title: String, subtitle: String) {
        ensureChannel(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            id.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        runCatching { nm.notify(id.hashCode(), notification) }
    }

    private fun buildPendingIntent(context: Context, item: ReminderItem): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_ID, item.id)
            putExtra(EXTRA_TITLE, item.title)
            putExtra(EXTRA_SUBTITLE, item.subtitle)
        }
        return PendingIntent.getBroadcast(
            context,
            item.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(ReminderManager.EXTRA_REMINDER_ID) ?: "qinglv_default"
        val title = intent.getStringExtra(ReminderManager.EXTRA_TITLE) ?: "轻律健康提醒"
        val subtitle = intent.getStringExtra(ReminderManager.EXTRA_SUBTITLE) ?: "每天，好一点。"
        ReminderManager.showNotificationNow(context, id, title, subtitle)
    }
}
