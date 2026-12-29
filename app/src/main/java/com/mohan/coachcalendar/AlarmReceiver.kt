package com.mohan.coachcalendar

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(AlarmScheduler.EXTRA_ID) ?: "alarm"
        val title = intent.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: "Coach Calendar"
        val detail = intent.getStringExtra(AlarmScheduler.EXTRA_DETAIL) ?: ""
        val category = intent.getStringExtra(AlarmScheduler.EXTRA_CATEGORY) ?: Category.FOOD.name

        // Safety: routine alarms never ring before the start date (a stale
        // alarm from before the date was changed). Test alarm always rings.
        if (id != "test" && Prefs.daysUntilStart(context) > 0) {
            AlarmScheduler.scheduleAll(context)
            return
        }

        val alarmIntent = Intent(context, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmScheduler.EXTRA_ID, id)
            putExtra(AlarmScheduler.EXTRA_TITLE, title)
            putExtra(AlarmScheduler.EXTRA_DETAIL, detail)
            putExtra(AlarmScheduler.EXTRA_CATEGORY, category)
        }

        // Full-screen intent notification: required on Android 14+ to launch
        // the alarm screen from background / locked state.
        val fullScreenPi = PendingIntent.getActivity(
            context,
            7000 + (id.hashCode() and 0xFFF),
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Coach alarms (exercise & food)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Ringing alarms for exercise and food only. Sleep never rings."
                setBypassDnd(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(channel)
        }

        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText("Coach alarm - tap Done in the app")
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPi, true)
            .setContentIntent(fullScreenPi)
            .build()

        nm.notify(NOTIFICATION_ID, notification)

        // Also try direct launch (works on many devices / when app is in foreground).
        try {
            context.startActivity(alarmIntent)
        } catch (e: Exception) {
            // Full-screen intent notification above is the fallback path.
        }

        // Schedule tomorrow's occurrences now so the chain never breaks.
        AlarmScheduler.scheduleAll(context)
    }

    companion object {
        const val CHANNEL_ID = "coach_alarms"
        const val NOTIFICATION_ID = 1001

        fun cancelNotification(context: Context) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(NOTIFICATION_ID)
        }
    }
}
