package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.TuleDatabase
import com.example.data.model.AlarmRepeatMode
import com.example.data.model.AlarmToneOption
import com.example.data.model.StudyAlarm
import com.example.data.model.SubjectType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return

        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = TuleDatabase.getInstance(appContext).studyDao()
                dao.getEnabledAlarms().forEach { e ->
                    StudyAlarmScheduler.scheduleAlarm(
                        appContext,
                        StudyAlarm(
                            id = e.id,
                            hour = e.hour,
                            minute = e.minute,
                            label = e.label,
                            subject = e.subject?.let { s -> SubjectType.entries.firstOrNull { it.name == s } },
                            repeatMode = AlarmRepeatMode.entries.firstOrNull { it.name == e.repeatMode }
                                ?: AlarmRepeatMode.DAILY,
                            snoozeMinutes = e.snoozeMinutes,
                            volumePercent = e.volumePercent,
                            tone = AlarmToneOption.entries.firstOrNull { it.name == e.tone }
                                ?: AlarmToneOption.DIGITAL_CHIME,
                            enabled = true
                        )
                    )
                }
                val now = System.currentTimeMillis()
                dao.getPendingTasksWithRemainingReminders().forEach { t ->
                    val nextAt = when {
                        t.nextReminderAtMillis > now -> t.nextReminderAtMillis
                        t.scheduledAtMillis > now && t.reminderAttemptCount == 0 -> t.scheduledAtMillis
                        else -> 0L
                    }
                    if (nextAt > 0L) {
                        StudyAlarmScheduler.scheduleTaskReminder(appContext, t.id, nextAt)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
