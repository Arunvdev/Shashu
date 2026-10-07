package com.arun.ammaroutine

import android.Manifest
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
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZonedDateTime

object ReminderScheduler {
    const val EXTRA_SESSION = "session_type"
    private const val MORNING_REQUEST = 1001
    private const val EVENING_REQUEST = 1002

    fun scheduleAll(context: Context) {
        schedule(context, SessionTypes.MORNING)
        schedule(context, SessionTypes.EVENING)
    }

    fun schedule(context: Context, sessionType: String) {
        val hour = if (sessionType == SessionTypes.MORNING) 10 else 21
        val requestCode = if (sessionType == SessionTypes.MORNING) MORNING_REQUEST else EVENING_REQUEST
        val now = ZonedDateTime.now()
        var next = now.withHour(hour).withMinute(0).withSecond(0).withNano(0)
        if (!next.isAfter(now)) next = next.plusDays(1)

        val alarmManager = context.getSystemService(AlarmManager::class.java)
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            next.toInstant().toEpochMilli(),
            pendingIntent(context, sessionType, requestCode)
        )
    }

    private fun pendingIntent(context: Context, sessionType: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, WorkoutReminderReceiver::class.java)
            .putExtra(EXTRA_SESSION, sessionType)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class WorkoutReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val sessionType = intent.getStringExtra(ReminderScheduler.EXTRA_SESSION) ?: return

        // Schedule the following day immediately so the reminder survives normal app inactivity.
        ReminderScheduler.schedule(context, sessionType)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val session = AppDatabase.get(context)
                    .workoutDao()
                    .sessionFor(LocalDate.now().toString(), sessionType)
                if (session?.status != WorkoutStatuses.COMPLETED) {
                    ReminderNotifications.show(context, sessionType)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class ReminderRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.scheduleAll(context)
    }
}

object ReminderNotifications {
    private const val CHANNEL_ID = "workout_reminders"
    private const val MORNING_ID = 2001
    private const val EVENING_ID = 2002

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Workout reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Morning and evening routine reminders"
            }
            context.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    fun show(context: Context, sessionType: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val isMorning = sessionType == SessionTypes.MORNING
        val launchIntent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val contentIntent = PendingIntent.getActivity(
            context,
            if (isMorning) MORNING_ID else EVENING_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(if (isMorning) "Morning routine is still pending" else "Evening routine is still pending")
            .setContentText(
                if (isMorning) "It is after 10:00 AM. Complete today's morning exercises when comfortable."
                else "It is after 9:00 PM. Complete today's evening exercises if it is comfortable to do so."
            )
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    if (isMorning) "It is after 10:00 AM and today's morning routine is not yet complete. Open Shashu when comfortable."
                    else "It is after 9:00 PM and today's evening routine is not yet complete. Open Shashu if it is comfortable to exercise now."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        NotificationManagerCompat.from(context).notify(if (isMorning) MORNING_ID else EVENING_ID, notification)
    }
}
