package com.qinglv.health.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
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

        // Schedule the next *local* wall-clock occurrence, not a fixed 24-hour
        // interval (which drifts by an hour across DST). This uses no restricted
        // exact-alarm permission; Android may delay for power management.
        cancelLegacy(context, item.id)
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            pendingIntent
        )
    }

    fun cancel(context: Context, reminderId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            context,
            reminderId.hashCode(),
            reminderIntent(context, reminderId),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) { alarmManager.cancel(pi); pi.cancel() }
        cancelLegacy(context, reminderId)
    }

    /** Remove inexact repeating alarms created by <=2.0.1. */
    private fun cancelLegacy(context: Context, reminderId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            context,
            reminderId.hashCode(),
            Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) { alarmManager.cancel(pi); pi.cancel() }
    }

    private fun reminderIntent(context: Context, id: String): Intent =
        Intent(context, ReminderReceiver::class.java).apply {
            data = Uri.Builder().scheme("qinglv").authority("reminder").appendPath(id).build()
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
        val intent = reminderIntent(context, item.id).apply {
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
        val id = intent.getStringExtra(ReminderManager.EXTRA_REMINDER_ID) ?: return
        val pending = goAsync()
        val app = context.applicationContext
        Thread {
            var repository: HealthRepository? = null
            try {
                val repo = HealthRepository(app).also { repository = it }
                // Re-read instead of trusting stale title/time/enabled extras.
                val item = repo.getReminders().find { it.id == id && it.enabled }
                if (item != null) {
                    ReminderManager.showNotificationNow(app, item.id, item.title, item.subtitle)
                    ReminderManager.schedule(app, item)
                } else {
                    ReminderManager.cancel(app, id)
                }
            } catch (e: Exception) {
                android.util.Log.w("QingLvReminder", "Unable to deliver reminder", e)
            } finally {
                runCatching { repository?.close() }
                pending.finish()
            }
        }.start()
    }
}

/** System alarms do not survive reboot; also recalculate local clock changes. */
class ReminderRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in setOf(
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_MY_PACKAGE_REPLACED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED
            )) return
        val pending = goAsync()
        val app = context.applicationContext
        Thread {
            var repository: HealthRepository? = null
            try {
                val repo = HealthRepository(app).also { repository = it }
                ReminderManager.syncAll(app, repo.getReminders())
            } catch (e: Exception) {
                android.util.Log.w("QingLvReminder", "Unable to restore reminders", e)
            } finally {
                runCatching { repository?.close() }
                pending.finish()
            }
        }.start()
    }
}
