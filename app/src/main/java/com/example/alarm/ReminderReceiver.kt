package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.data.local.NotificationLogEntity
import com.example.data.local.PreferencesStore
import com.example.data.local.TuleDatabase
import com.example.data.model.NotificationCategory
import com.example.data.model.SubjectType
import com.example.data.model.TaskType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = TuleDatabase.getInstance(appContext)
                val dao = db.studyDao()
                val task = dao.getTaskById(taskId) ?: return@launch

                when (intent.action) {
                    ACTION_COMPLETE_TASK -> {
                        dao.setTaskCompleted(taskId, true)
                        StudyAlarmScheduler.cancelTaskReminder(appContext, taskId)
                        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, ("task_notif_$taskId").hashCode())
                        NotificationManagerCompat.from(appContext).cancel(notifId)
                        dao.insertNotification(
                            NotificationLogEntity(
                                id = UUID.randomUUID().toString(),
                                taskId = taskId,
                                category = NotificationCategory.STUDY_GOAL.name,
                                subject = task.subject,
                                chapter = task.chapter,
                                title = "Completed: ${task.title}",
                                scheduledTimeText = formatTime(task.scheduledAtMillis),
                                attemptNumber = task.reminderAttemptCount,
                                status = "COMPLETED",
                                createdAtMillis = System.currentTimeMillis()
                            )
                        )
                    }

                    ACTION_SNOOZE_TASK -> {
                        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, ("task_notif_$taskId").hashCode())
                        NotificationManagerCompat.from(appContext).cancel(notifId)
                        val now = System.currentTimeMillis()
                        if (!task.completed && task.reminderAttemptCount < 3) {
                            val snoozeAt = now + 10 * 60_000L
                            dao.updateTaskReminderState(taskId, task.reminderAttemptCount, task.lastNotifiedAtMillis, snoozeAt)
                            StudyAlarmScheduler.scheduleTaskReminder(appContext, taskId, snoozeAt)
                        }
                        dao.insertNotification(
                            NotificationLogEntity(
                                id = UUID.randomUUID().toString(),
                                taskId = taskId,
                                category = NotificationCategory.PENDING_TASK.name,
                                subject = task.subject,
                                chapter = task.chapter,
                                title = "Snoozed 10m: ${task.title}",
                                scheduledTimeText = formatTime(task.scheduledAtMillis),
                                attemptNumber = task.reminderAttemptCount,
                                status = "SNOOZED",
                                createdAtMillis = now
                            )
                        )
                    }

                    ACTION_TRIGGER_REMINDER -> {
                        // Strict 3-attempt cap & completed guard: NEVER send a 4th notification
                        if (task.completed || task.reminderAttemptCount >= 3) {
                            StudyAlarmScheduler.cancelTaskReminder(appContext, taskId)
                            return@launch
                        }

                        val prefs = PreferencesStore(appContext).profileFlow.first()
                        if (!prefs.remindersEnabled) return@launch

                        val now = System.currentTimeMillis()
                        if (prefs.quietHoursEnabled && isQuietHour(prefs.quietStartHour, prefs.quietEndHour)) {
                            return@launch
                        }

                        val newAttempt = (task.reminderAttemptCount + 1).coerceAtMost(3)
                        val nextAt = if (newAttempt < 3) now + 15 * 60_000L else 0L
                        dao.updateTaskReminderState(taskId, newAttempt, now, nextAt)

                        val subject = SubjectType.entries.firstOrNull { it.name == task.subject }
                            ?: SubjectType.PHYSICS
                        val category = mapCategory(subject, task.taskType, newAttempt)
                        val timeText = formatTime(task.scheduledAtMillis)

                        NotificationHelper.showTaskReminderNotification(
                            context = appContext,
                            taskId = taskId,
                            subject = subject,
                            chapter = task.chapter,
                            taskTitle = task.title,
                            scheduledTimeText = timeText,
                            attemptNumber = newAttempt
                        )

                        dao.insertNotification(
                            NotificationLogEntity(
                                id = UUID.randomUUID().toString(),
                                taskId = taskId,
                                category = category.name,
                                subject = subject.name,
                                chapter = task.chapter,
                                title = task.title,
                                scheduledTimeText = timeText,
                                attemptNumber = newAttempt,
                                status = "SENT",
                                createdAtMillis = now
                            )
                        )

                        if (newAttempt < 3 && nextAt > 0L) {
                            StudyAlarmScheduler.scheduleTaskReminder(appContext, taskId, nextAt)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun isQuietHour(startHour: Int, endHour: Int): Boolean {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return if (startHour <= endHour) {
            hour in startHour until endHour
        } else {
            hour >= startHour || hour < endHour
        }
    }

    private fun mapCategory(subject: SubjectType, taskTypeRaw: String, attempt: Int): NotificationCategory {
        if (attempt > 1) return NotificationCategory.PENDING_TASK
        if (taskTypeRaw == TaskType.REVISION.name) return NotificationCategory.REVISION
        if (taskTypeRaw == TaskType.TEST.name) return NotificationCategory.MOCK_TEST
        return when (subject) {
            SubjectType.PHYSICS -> NotificationCategory.PHYSICS_STUDY
            SubjectType.CHEMISTRY -> NotificationCategory.CHEMISTRY_STUDY
            SubjectType.MATHEMATICS -> NotificationCategory.MATHEMATICS_STUDY
            SubjectType.BIOLOGY -> NotificationCategory.BIOLOGY_STUDY
        }
    }

    private fun formatTime(millis: Long): String {
        return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(millis))
    }

    companion object {
        const val ACTION_TRIGGER_REMINDER = "com.example.alarm.ACTION_TRIGGER_REMINDER"
        const val ACTION_COMPLETE_TASK = "com.example.alarm.ACTION_COMPLETE_TASK"
        const val ACTION_SNOOZE_TASK = "com.example.alarm.ACTION_SNOOZE_TASK"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_NOTIF_ID = "extra_notif_id"
    }
}
