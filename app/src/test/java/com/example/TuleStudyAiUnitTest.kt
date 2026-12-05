package com.example

import com.example.alarm.StudyAlarmScheduler
import com.example.data.model.AlarmRepeatMode
import com.example.data.model.AudioTrackOption
import com.example.data.model.MaharashtraHscSyllabus
import com.example.data.model.NotificationCategory
import com.example.data.model.StudentProfile
import com.example.data.model.StudyAlarm
import com.example.data.model.StudyLanguage
import com.example.data.model.StudyTask
import com.example.data.model.SubjectType
import com.example.data.model.TaskPriority
import com.example.data.model.TaskType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class TuleStudyAiUnitTest {

    @Test
    fun `maharashtra hsc class 12 syllabus covers exact PCMB chapter counts`() {
        val all = MaharashtraHscSyllabus.defaultChapters()
        assertEquals(16, all.count { it.subject == SubjectType.PHYSICS })
        assertEquals(16, all.count { it.subject == SubjectType.CHEMISTRY })
        assertEquals(15, all.count { it.subject == SubjectType.MATHEMATICS })
        assertEquals(15, all.count { it.subject == SubjectType.BIOLOGY })
        assertEquals(62, all.size)
        assertEquals(62, all.map { it.id }.distinct().size)
        assertTrue(all.all { it.title.isNotBlank() && it.keyTopics.isNotEmpty() })
    }

    @Test
    fun `alarm scheduler skips weekends when repeat mode is WEEKDAYS`() {
        // Friday 22:00 -> next 06:00 weekday alarm must land on Monday (skipping Sat/Sun)
        val fridayNight = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 4, 22, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val alarm = StudyAlarm(
            id = "weekday_test",
            hour = 6,
            minute = 0,
            label = "Maths Practice",
            subject = SubjectType.MATHEMATICS,
            repeatMode = AlarmRepeatMode.WEEKDAYS,
            enabled = true
        )
        val nextMillis = StudyAlarmScheduler.computeNextTriggerMillis(alarm, fridayNight.timeInMillis)
        val resultCal = Calendar.getInstance().apply { timeInMillis = nextMillis }
        assertEquals(Calendar.MONDAY, resultCal.get(Calendar.DAY_OF_WEEK))
        assertEquals(6, resultCal.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun `alarm scheduler advances daily alarm to tomorrow when time already passed`() {
        val evening = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 7, 19, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val alarm = StudyAlarm(
            id = "daily_test",
            hour = 6,
            minute = 30,
            label = "Physics Study",
            subject = SubjectType.PHYSICS,
            repeatMode = AlarmRepeatMode.DAILY,
            enabled = true
        )
        val nextMillis = StudyAlarmScheduler.computeNextTriggerMillis(alarm, evening.timeInMillis)
        val resultCal = Calendar.getInstance().apply { timeInMillis = nextMillis }
        assertEquals(8, resultCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(6, resultCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, resultCal.get(Calendar.MINUTE))
    }

    @Test
    fun `study task 3-attempt reminder invariant caps remainingAttempts at 0 after 3 triggers`() {
        var task = StudyTask(
            id = "t_3attempt",
            title = "Nernst Equation",
            subject = SubjectType.CHEMISTRY,
            chapter = "Electrochemistry",
            topic = "Cell Potential",
            scheduledAtMillis = 1_700_000_000_000L,
            durationMinutes = 45,
            priority = TaskPriority.HIGH,
            taskType = TaskType.STUDY,
            completed = false,
            reminderAttemptCount = 0
        )
        assertEquals(3, task.remainingAttempts)

        // Attempt 1 (T+0), Attempt 2 (+15m), Attempt 3 (+30m)
        repeat(3) {
            assertTrue(task.reminderAttemptCount < 3)
            task = task.copy(reminderAttemptCount = task.reminderAttemptCount + 1)
        }
        assertEquals(3, task.reminderAttemptCount)
        assertEquals(0, task.remainingAttempts)
        assertFalse(task.reminderAttemptCount < 3)

        // Rescheduling explicitly resets attempt counter
        task = task.copy(reminderAttemptCount = 0, scheduledAtMillis = task.scheduledAtMillis + 3_600_000L)
        assertEquals(3, task.remainingAttempts)
    }

    @Test
    fun `default profile and notification categories meet product defaults`() {
        val profile = StudentProfile()
        assertEquals(AudioTrackOption.RAIN_DEEP_FOCUS, profile.defaultMusicTrack)
        assertEquals(StudyLanguage.ENGLISH, profile.preferredLanguage)
        assertEquals("Maharashtra State Board", profile.board)
        assertEquals(10, NotificationCategory.entries.size)
        assertEquals(7, AudioTrackOption.entries.size)
    }
}
