package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.audio.StudyAudioEngine
import com.example.data.local.NotificationLogEntity
import com.example.data.local.TuleDatabase
import com.example.data.model.AlarmRepeatMode
import com.example.data.model.AlarmToneOption
import com.example.data.model.NotificationCategory
import com.example.data.model.StudyAlarm
import com.example.data.model.SubjectType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getStringExtra(EXTRA_ALARM_ID) ?: return
        val appContext = context.applicationContext
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = TuleDatabase.getInstance(appContext)
                val dao = db.studyDao()
                val entity = dao.getAlarmById(alarmId)

                when (intent.action) {
                    ACTION_STOP_ALARM -> {
                        StudyAudioEngine.stopAlarmChime()
                        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, ("alarm_notif_$alarmId").hashCode())
                        NotificationManagerCompat.from(appContext).cancel(notifId)
                    }

                    ACTION_SNOOZE_ALARM -> {
                        StudyAudioEngine.stopAlarmChime()
                        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, ("alarm_notif_$alarmId").hashCode())
                        NotificationManagerCompat.from(appContext).cancel(notifId)
                        val snoozeMins = intent.getIntExtra(EXTRA_SNOOZE_MINUTES, entity?.snoozeMinutes ?: 10)
                        StudyAlarmScheduler.scheduleSnoozeAlarm(appContext, alarmId, snoozeMins)
                    }

                    ACTION_TRIGGER_ALARM -> {
                        if (entity == null || !entity.enabled) return@launch
                        val isSnooze = intent.getBooleanExtra(EXTRA_IS_SNOOZE, false)
                        val subject = entity.subject?.let { s -> SubjectType.entries.firstOrNull { it.name == s } }
                        val repeat = AlarmRepeatMode.entries.firstOrNull { it.name == entity.repeatMode }
                            ?: AlarmRepeatMode.DAILY
                        val tone = AlarmToneOption.entries.firstOrNull { it.name == entity.tone }
                            ?: AlarmToneOption.DIGITAL_CHIME

                        val hour12 = if (entity.hour % 12 == 0) 12 else entity.hour % 12
                        val amPm = if (entity.hour < 12) "AM" else "PM"
                        val timeText = String.format(Locale.getDefault(), "%d:%02d %s", hour12, entity.minute, amPm)

                        StudyAudioEngine.startAlarmChime(
                            context = appContext,
                            alarmId = alarmId,
                            label = "${entity.label} ($timeText)",
                            volumePercent = entity.volumePercent
                        )

                        NotificationHelper.showAlarmNotification(
                            context = appContext,
                            alarmId = alarmId,
                            label = entity.label,
                            subject = subject,
                            timeText = timeText,
                            snoozeMinutes = entity.snoozeMinutes
                        )

                        dao.insertNotification(
                            NotificationLogEntity(
                                id = UUID.randomUUID().toString(),
                                taskId = null,
                                category = NotificationCategory.ALARM.name,
                                subject = subject?.name,
                                chapter = "",
                                title = if (isSnooze) "Snoozed Alarm: ${entity.label}" else "Alarm: ${entity.label}",
                                scheduledTimeText = timeText,
                                attemptNumber = 1,
                                status = "SENT",
                                createdAtMillis = System.currentTimeMillis()
                            )
                        )

                        if (!isSnooze) {
                            if (repeat == AlarmRepeatMode.ONCE) {
                                dao.upsertAlarm(entity.copy(enabled = false))
                            } else {
                                StudyAlarmScheduler.scheduleAlarm(
                                    appContext,
                                    StudyAlarm(
                                        id = entity.id,
                                        hour = entity.hour,
                                        minute = entity.minute,
                                        label = entity.label,
                                        subject = subject,
                                        repeatMode = repeat,
                                        snoozeMinutes = entity.snoozeMinutes,
                                        volumePercent = entity.volumePercent,
                                        tone = tone,
                                        enabled = true
                                    )
                                )
                            }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER_ALARM = "com.example.alarm.ACTION_TRIGGER_ALARM"
        const val ACTION_STOP_ALARM = "com.example.alarm.ACTION_STOP_ALARM"
        const val ACTION_SNOOZE_ALARM = "com.example.alarm.ACTION_SNOOZE_ALARM"
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_NOTIF_ID = "extra_notif_id"
        const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
        const val EXTRA_IS_SNOOZE = "extra_is_snooze"
    }
}
