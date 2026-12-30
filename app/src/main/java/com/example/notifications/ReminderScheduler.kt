package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.widget.RemansoWidgetProvider
import java.util.Calendar

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra(ReminderScheduler.EXTRA_TYPE) ?: return
        ReminderScheduler.ensureChannel(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val isSleep = type == ReminderScheduler.TYPE_SLEEP
        val title = context.getString(
            if (isSleep) R.string.notif_sleep_title else R.string.notif_checkin_title
        )
        val body = context.getString(
            if (isSleep) R.string.notif_sleep_body else R.string.notif_checkin_body
        )
        val openTab = if (isSleep) RemansoWidgetProvider.TAB_CALM else RemansoWidgetProvider.TAB_CHAT

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(RemansoWidgetProvider.EXTRA_OPEN_TAB, openTab)
        }
        val pi = PendingIntent.getActivity(
            context,
            if (isSleep) 201 else 202,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_remanso)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(if (isSleep) 1001 else 1002, notification)
    }
}

object ReminderScheduler {
    const val CHANNEL_ID = "remanso_gentle_reminders"
    const val EXTRA_TYPE = "reminder_type"
    const val TYPE_SLEEP = "sleep"
    const val TYPE_CHECKIN = "checkin"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notif_channel_desc)
                enableVibration(false)
                setSound(null, null)
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun scheduleDaily(context: Context, type: String, hour: Int, minute: Int, enabled: Boolean) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val reqCode = if (type == TYPE_SLEEP) 301 else 302
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, type)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!enabled) {
            alarmManager.cancel(pending)
            return
        }

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        // Gentle inexact repeating saves battery (respects apagones & Android doze)
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pending
        )
    }
}

/**
 * Restores local light & evening dim-light reminders after a reboot, power outage, or app update.
 */
class BootReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val prefs = com.example.data.PreferencesStore(context.applicationContext)
        val s = prefs.settings.value
        if (s.sleepReminderEnabled) {
            ReminderScheduler.scheduleDaily(
                context,
                ReminderScheduler.TYPE_SLEEP,
                s.sleepReminderHour,
                s.sleepReminderMinute,
                true
            )
        }
        if (s.checkinReminderEnabled) {
            ReminderScheduler.scheduleDaily(
                context,
                ReminderScheduler.TYPE_CHECKIN,
                s.checkinReminderHour,
                s.checkinReminderMinute,
                true
            )
        }
    }
}
