package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alarm.NotificationHelper
import com.example.alarm.StudyAlarmScheduler
import com.example.audio.AudioPlayerState
import com.example.audio.StudyAudioEngine
import com.example.audio.StudyAudioService
import com.example.data.model.AlarmRepeatMode
import com.example.data.model.AlarmToneOption
import com.example.data.model.AudioTrackOption
import com.example.data.model.NotificationEntry
import com.example.data.model.StudentProfile
import com.example.data.model.StudyAlarm
import com.example.data.model.StudyLanguage
import com.example.data.model.StudyNote
import com.example.data.model.StudySessionLog
import com.example.data.model.StudyTask
import com.example.data.model.SubjectType
import com.example.data.model.SyllabusChapter
import com.example.data.model.TaskPriority
import com.example.data.model.TaskType
import com.example.data.model.TestAttempt
import com.example.data.repository.StudyRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

data class FocusSessionState(
    val active: Boolean = false,
    val running: Boolean = false,
    val isBreak: Boolean = false,
    val subject: SubjectType = SubjectType.PHYSICS,
    val chapter: String = "Rotational Dynamics",
    val targetMinutes: Int = 45,
    val breakMinutes: Int = 10,
    val remainingSeconds: Int = 45 * 60,
    val elapsedStudySeconds: Int = 0,
    val playRainAudio: Boolean = true,
    val lastCompletedSummary: String? = null
)

class MainViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val appContext: Context = application.applicationContext
    val repository = StudyRepository(appContext)

    val profile: StateFlow<StudentProfile> = repository.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudentProfile())

    val chapters: StateFlow<List<SyllabusChapter>> = repository.chaptersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<StudyTask>> = repository.tasksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alarms: StateFlow<List<StudyAlarm>> = repository.alarmsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationEntry>> = repository.notificationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<StudyNote>> = repository.notesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val testAttempts: StateFlow<List<TestAttempt>> = repository.testAttemptsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studyLogs: StateFlow<List<StudySessionLog>> = repository.studyLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val audioState: StateFlow<AudioPlayerState> = StudyAudioEngine.state

    private val _focusState = MutableStateFlow(FocusSessionState())
    val focusState: StateFlow<FocusSessionState> = _focusState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private var focusTimerJob: Job? = null

    init {
        NotificationHelper.ensureChannels(appContext)
        viewModelScope.launch {
            repository.initializeDatabase()
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun showBanner(msg: String) {
        _statusBanner.value = msg
    }

    fun syncCloudForUser(uid: String) {
        viewModelScope.launch {
            val res = repository.syncFromCloud(uid)
            if (res.isFailure) {
                _statusBanner.value = "Offline mode active (cloud sync will retry when online)."
            }
        }
    }

    fun saveProfile(updated: StudentProfile) {
        viewModelScope.launch {
            val res = repository.saveProfile(updated)
            if (res.isFailure) {
                _statusBanner.value = "Saved locally; cloud sync pending."
            }
        }
    }

    fun switchLanguage(language: StudyLanguage) {
        saveProfile(profile.value.copy(preferredLanguage = language))
    }

    fun addOrUpdateTask(
        id: String = "",
        title: String,
        subject: SubjectType,
        chapter: String,
        topic: String,
        scheduledAtMillis: Long,
        durationMinutes: Int,
        priority: TaskPriority,
        taskType: TaskType,
        resetReminderAttempts: Boolean = false
    ) {
        viewModelScope.launch {
            val existing = if (id.isNotBlank()) tasks.value.firstOrNull { it.id == id } else null
            val taskId = id.ifBlank { UUID.randomUUID().toString() }
            val attempts = if (resetReminderAttempts || existing == null) 0 else existing.reminderAttemptCount
            val nextRem = if (!((existing?.completed) == true) && attempts < 3) scheduledAtMillis else 0L

            val task = StudyTask(
                id = taskId,
                title = title.trim().ifBlank { "${subject.displayName} Study" },
                subject = subject,
                chapter = chapter.trim(),
                topic = topic.trim(),
                scheduledAtMillis = scheduledAtMillis,
                durationMinutes = durationMinutes.coerceIn(5, 480),
                priority = priority,
                taskType = taskType,
                completed = existing?.completed ?: false,
                reminderAttemptCount = attempts,
                lastNotifiedAtMillis = existing?.lastNotifiedAtMillis ?: 0L,
                nextReminderAtMillis = nextRem
            )
            repository.upsertTask(task)
            if (!task.completed && task.reminderAttemptCount < 3 && profile.value.remindersEnabled) {
                StudyAlarmScheduler.scheduleTaskReminder(appContext, task.id, scheduledAtMillis)
            } else {
                StudyAlarmScheduler.cancelTaskReminder(appContext, task.id)
            }
        }
    }

    fun toggleTaskCompleted(task: StudyTask) {
        viewModelScope.launch {
            val nowCompleted = !task.completed
            repository.setTaskCompleted(task.id, nowCompleted)
            if (nowCompleted) {
                StudyAlarmScheduler.cancelTaskReminder(appContext, task.id)
                _statusBanner.value = "Task completed! Pending reminders stopped."
            } else if (task.reminderAttemptCount < 3 && task.scheduledAtMillis > System.currentTimeMillis()) {
                StudyAlarmScheduler.scheduleTaskReminder(appContext, task.id, task.scheduledAtMillis)
            }
        }
    }

    fun rescheduleAndResetTaskReminder(task: StudyTask, newScheduledAtMillis: Long) {
        viewModelScope.launch {
            val updated = task.copy(
                scheduledAtMillis = newScheduledAtMillis,
                completed = false,
                reminderAttemptCount = 0,
                nextReminderAtMillis = newScheduledAtMillis
            )
            repository.upsertTask(updated)
            StudyAlarmScheduler.scheduleTaskReminder(appContext, updated.id, newScheduledAtMillis)
            _statusBanner.value = "Task rescheduled. 3-attempt reminder counter reset."
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            StudyAlarmScheduler.cancelTaskReminder(appContext, taskId)
            repository.deleteTask(taskId)
        }
    }

    fun saveAlarm(
        id: String = "",
        hour: Int,
        minute: Int,
        label: String,
        subject: SubjectType?,
        repeatMode: AlarmRepeatMode,
        snoozeMinutes: Int,
        volumePercent: Int,
        tone: AlarmToneOption,
        enabled: Boolean
    ) {
        viewModelScope.launch {
            val alarm = StudyAlarm(
                id = id.ifBlank { UUID.randomUUID().toString() },
                hour = hour,
                minute = minute,
                label = label.trim().ifBlank { "Study Alarm" },
                subject = subject,
                repeatMode = repeatMode,
                snoozeMinutes = snoozeMinutes,
                volumePercent = volumePercent,
                tone = tone,
                enabled = enabled
            )
            repository.upsertAlarm(alarm)
            if (alarm.enabled) {
                StudyAlarmScheduler.scheduleAlarm(appContext, alarm)
            } else {
                StudyAlarmScheduler.cancelAlarm(appContext, alarm.id)
            }
        }
    }

    fun toggleAlarm(alarm: StudyAlarm) {
        saveAlarm(
            id = alarm.id,
            hour = alarm.hour,
            minute = alarm.minute,
            label = alarm.label,
            subject = alarm.subject,
            repeatMode = alarm.repeatMode,
            snoozeMinutes = alarm.snoozeMinutes,
            volumePercent = alarm.volumePercent,
            tone = alarm.tone,
            enabled = !alarm.enabled
        )
    }

    fun deleteAlarm(alarmId: String) {
        viewModelScope.launch {
            StudyAlarmScheduler.cancelAlarm(appContext, alarmId)
            repository.deleteAlarm(alarmId)
        }
    }

    fun stopRingingAlarm() {
        StudyAudioEngine.stopAlarmChime()
    }

    fun snoozeRingingAlarm(minutes: Int = 10) {
        val activeId = audioState.value.activeAlarmId
        StudyAudioEngine.stopAlarmChime()
        if (activeId != null) {
            StudyAlarmScheduler.scheduleSnoozeAlarm(appContext, activeId, minutes)
            _statusBanner.value = "Alarm snoozed for $minutes minutes."
        }
    }

    fun markNotificationCompleted(entry: NotificationEntry) {
        viewModelScope.launch {
            repository.updateNotificationStatus(entry.id, "COMPLETED")
            entry.taskId?.let { tid ->
                repository.setTaskCompleted(tid, true)
                StudyAlarmScheduler.cancelTaskReminder(appContext, tid)
            }
        }
    }

    fun clearNotifications() {
        viewModelScope.launch { repository.clearNotifications() }
    }

    // Audio player controls
    fun playTrack(track: AudioTrackOption) = StudyAudioService.startPlayback(appContext, track)
    fun pauseAudio() = StudyAudioService.pausePlayback(appContext)
    fun resumeAudio() = StudyAudioService.startPlayback(appContext, audioState.value.currentTrack)
    fun stopAudio() = StudyAudioService.stopPlayback(appContext)
    fun nextTrack() = StudyAudioEngine.playNextTrack(appContext)
    fun setAudioVolume(vol: Float) = StudyAudioEngine.setVolume(vol)
    fun toggleRepeat() = StudyAudioEngine.toggleRepeat()
    fun toggleShuffle() = StudyAudioEngine.toggleShuffle()
    fun previewAlarmTone(tone: AlarmToneOption, volume: Int) = StudyAudioEngine.previewTone(appContext, tone, volume)
    fun previewNotifChime() = StudyAudioEngine.previewNotificationChime(appContext)

    // Chapter management
    fun updateChapter(chapter: SyllabusChapter) {
        viewModelScope.launch {
            repository.updateChapterProgress(chapter)
        }
    }

    fun addCustomChapter(subject: SubjectType, title: String, partLabel: String, topicsCsv: String) {
        viewModelScope.launch {
            val subjectChapters = chapters.value.filter { it.subject == subject }
            val nextNum = (subjectChapters.maxOfOrNull { it.chapterNumber } ?: 0) + 1
            val newChapter = SyllabusChapter(
                id = "custom_${subject.name.lowercase()}_${System.currentTimeMillis()}",
                subject = subject,
                partLabel = partLabel.ifBlank { "Custom HSC Syllabus" },
                chapterNumber = nextNum,
                title = title.trim(),
                keyTopics = topicsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() },
                keyHighlights = "Student-added syllabus chapter",
                completionPercent = 0,
                revisionCount = 0,
                customAdded = true
            )
            repository.updateChapterProgress(newChapter)
        }
    }

    fun deleteCustomChapter(id: String) {
        viewModelScope.launch { repository.deleteCustomChapter(id) }
    }

    // Manual study log correction
    fun logManualStudyTime(subject: SubjectType, chapter: String, minutes: Int) {
        if (minutes <= 0) return
        viewModelScope.launch {
            repository.logStudySession(
                StudySessionLog(
                    id = UUID.randomUUID().toString(),
                    subject = subject,
                    chapter = chapter,
                    minutesStudied = minutes.coerceIn(1, 720),
                    musicTrack = "Manual Entry",
                    createdAtMillis = System.currentTimeMillis()
                )
            )
            _statusBanner.value = "Logged $minutes min for ${subject.displayName}."
        }
    }

    fun deleteStudyLog(id: String) {
        viewModelScope.launch { repository.deleteStudyLog(id) }
    }

    // Focus Study Session Mode
    fun configureFocusSession(subject: SubjectType, chapter: String, focusMins: Int, breakMins: Int, playRain: Boolean) {
        _focusState.value = FocusSessionState(
            active = false,
            running = false,
            isBreak = false,
            subject = subject,
            chapter = chapter,
            targetMinutes = focusMins.coerceIn(5, 180),
            breakMinutes = breakMins.coerceIn(3, 45),
            remainingSeconds = focusMins.coerceIn(5, 180) * 60,
            elapsedStudySeconds = 0,
            playRainAudio = playRain,
            lastCompletedSummary = null
        )
    }

    fun startFocusSession() {
        val current = _focusState.value
        _focusState.value = current.copy(active = true, running = true, lastCompletedSummary = null)
        if (current.playRainAudio && !audioState.value.isPlaying) {
            playTrack(profile.value.defaultMusicTrack)
        }
        startFocusTicker()
    }

    fun pauseFocusSession() {
        focusTimerJob?.cancel()
        _focusState.value = _focusState.value.copy(running = false)
        if (audioState.value.isPlaying) pauseAudio()
    }

    fun resumeFocusSession() {
        val current = _focusState.value
        if (!current.active) return
        _focusState.value = current.copy(running = true)
        if (current.playRainAudio && !audioState.value.isPlaying) {
            resumeAudio()
        }
        startFocusTicker()
    }

    fun stopFocusSession(saveProgress: Boolean = true) {
        focusTimerJob?.cancel()
        val current = _focusState.value
        val studiedMins = (current.elapsedStudySeconds / 60).coerceAtLeast(if (current.elapsedStudySeconds >= 30) 1 else 0)
        if (saveProgress && studiedMins > 0) {
            viewModelScope.launch {
                val trackLabel = if (current.playRainAudio) audioState.value.currentTrack.title else "Silent"
                repository.logStudySession(
                    StudySessionLog(
                        id = UUID.randomUUID().toString(),
                        subject = current.subject,
                        chapter = current.chapter,
                        minutesStudied = studiedMins,
                        musicTrack = trackLabel,
                        createdAtMillis = System.currentTimeMillis()
                    )
                )
            }
        }
        if (audioState.value.isPlaying) stopAudio()
        val summary = if (studiedMins > 0) {
            "Completed $studiedMins min on ${current.subject.displayName} (${current.chapter})."
        } else {
            "Session ended."
        }
        _focusState.value = current.copy(
            active = false,
            running = false,
            remainingSeconds = current.targetMinutes * 60,
            elapsedStudySeconds = 0,
            lastCompletedSummary = summary
        )
    }

    private fun startFocusTicker() {
        focusTimerJob?.cancel()
        focusTimerJob = viewModelScope.launch {
            while (isActive && _focusState.value.running) {
                delay(1000L)
                val s = _focusState.value
                if (!s.running) break
                val newElapsed = if (!s.isBreak) s.elapsedStudySeconds + 1 else s.elapsedStudySeconds
                if (s.remainingSeconds <= 1) {
                    if (!s.isBreak) {
                        // Switch to break
                        _focusState.value = s.copy(
                            isBreak = true,
                            remainingSeconds = s.breakMinutes * 60,
                            elapsedStudySeconds = newElapsed
                        )
                    } else {
                        stopFocusSession(saveProgress = true)
                        break
                    }
                } else {
                    _focusState.value = s.copy(
                        remainingSeconds = s.remainingSeconds - 1,
                        elapsedStudySeconds = newElapsed
                    )
                }
            }
        }
    }

    fun resetAllLocalData() {
        viewModelScope.launch {
            repository.clearUserStudyData()
            _statusBanner.value = "Local study records cleared."
        }
    }

    override fun onCleared() {
        focusTimerJob?.cancel()
        super.onCleared()
    }
}
