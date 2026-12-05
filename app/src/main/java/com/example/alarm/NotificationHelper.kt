package com.example.alarm

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.SubjectType

object NotificationHelper {
    const val CHANNEL_REMINDERS = "tule_study_reminders_v1"
    const val CHANNEL_ALARMS = "tule_study_alarms_v1"
    const val CHANNEL_AUDIO = "tule_study_audio_v1"

    const val EXTRA_OPEN_TASK_ID = "extra_open_task_id"
    const val EXTRA_OPEN_ALARM_ID = "extra_open_alarm_id"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val notifSound = Uri.parse("android.resource://${context.packageName}/${R.raw.tule_notif_chime}")
        val notifAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            "Study Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Smart 3-attempt study task and revision reminders"
            setSound(notifSound, notifAttrs)
            enableVibration(true)
        }

        val alarmSound = Uri.parse("android.resource://${context.packageName}/${R.raw.tule_alarm_chime}")
        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        val alarmChannel = NotificationChannel(
            CHANNEL_ALARMS,
            "Study Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Scheduled study alarms with original celestial chime"
            setSound(alarmSound, alarmAttrs)
            enableVibration(true)
        }

        val audioChannel = NotificationChannel(
            CHANNEL_AUDIO,
            "Study Music Player",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Background playback for Rain + Deep Focus study audio"
            setSound(null, null)
        }

        nm.createNotificationChannels(listOf(reminderChannel, alarmChannel, audioChannel))
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showTaskReminderNotification(
        context: Context,
        taskId: String,
        subject: SubjectType,
        chapter: String,
        taskTitle: String,
        scheduledTimeText: String,
        attemptNumber: Int
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val notifId = ("task_notif_$taskId").hashCode()

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_TASK_ID, taskId)
        }
        val openPending = PendingIntent.getActivity(
            context,
            notifId + 1,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val completeIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_COMPLETE_TASK
            putExtra(ReminderReceiver.EXTRA_TASK_ID, taskId)
            putExtra(ReminderReceiver.EXTRA_NOTIF_ID, notifId)
        }
        val completePending = PendingIntent.getBroadcast(
            context,
            notifId + 2,
            completeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_SNOOZE_TASK
            putExtra(ReminderReceiver.EXTRA_TASK_ID, taskId)
            putExtra(ReminderReceiver.EXTRA_NOTIF_ID, notifId)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            notifId + 3,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val chapterLine = if (chapter.isNotBlank()) " • $chapter" else ""
        val body = "${subject.displayName}$chapterLine\n$taskTitle • $scheduledTimeText (Attempt $attemptNumber/3)"

        val builder = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("TULE STUDY AI • ${subject.displayName} Reminder")
            .setContentText("$taskTitle ($scheduledTimeText) • Attempt $attemptNumber/3")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(0, "Open Study", openPending)
            .addAction(0, "Mark Completed", completePending)
            .addAction(0, "Snooze 10m", snoozePending)

        try {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        } catch (_: SecurityException) {
        }
    }

    fun showAlarmNotification(
        context: Context,
        alarmId: String,
        label: String,
        subject: SubjectType?,
        timeText: String,
        snoozeMinutes: Int
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val notifId = ("alarm_notif_$alarmId").hashCode()

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_ALARM_ID, alarmId)
        }
        val openPending = PendingIntent.getActivity(
            context,
            notifId + 1,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_STOP_ALARM
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmReceiver.EXTRA_NOTIF_ID, notifId)
        }
        val stopPending = PendingIntent.getBroadcast(
            context,
            notifId + 2,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_SNOOZE_ALARM
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmReceiver.EXTRA_NOTIF_ID, notifId)
            putExtra(AlarmReceiver.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            notifId + 3,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val subjPrefix = subject?.let { "${it.displayName} • " }.orEmpty()
        val builder = NotificationCompat.Builder(context, CHANNEL_ALARMS)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("TULE STUDY AI • $timeText")
            .setContentText("$subjPrefix$label")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setContentIntent(openPending)
            .setFullScreenIntent(openPending, true)
            .addAction(0, "Stop", stopPending)
            .addAction(0, "Snooze ${snoozeMinutes}m", snoozePending)

        try {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        } catch (_: SecurityException) {
        }
    }
}
