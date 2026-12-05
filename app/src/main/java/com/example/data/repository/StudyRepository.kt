package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.local.AlarmEntity
import com.example.data.local.ChapterEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.NotificationLogEntity
import com.example.data.local.PreferencesStore
import com.example.data.local.StudyDao
import com.example.data.local.StudyNoteEntity
import com.example.data.local.StudySessionLogEntity
import com.example.data.local.StudyTaskEntity
import com.example.data.local.TestAttemptEntity
import com.example.data.local.TuleDatabase
import com.example.data.model.AlarmRepeatMode
import com.example.data.model.AlarmToneOption
import com.example.data.model.ChatMessage
import com.example.data.model.DifficultyLevel
import com.example.data.model.NoteType
import com.example.data.model.NotificationCategory
import com.example.data.model.NotificationEntry
import com.example.data.model.StudentProfile
import com.example.data.model.StudyAlarm
import com.example.data.model.StudyNote
import com.example.data.model.StudySessionLog
import com.example.data.model.StudyTask
import com.example.data.model.SubjectType
import com.example.data.model.SyllabusChapter
import com.example.data.model.TaskPriority
import com.example.data.model.TaskType
import com.example.data.model.TestAttempt
import com.example.data.model.TestMode
import com.example.firebase.FirestoreSyncService
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

private const val TAG = "StudyRepository"

class StudyRepository(
    private val dao: StudyDao,
    private val prefs: PreferencesStore,
    private val cloud: FirestoreSyncService
) {
    constructor(context: Context) : this(
        dao = TuleDatabase.getInstance(context).studyDao(),
        prefs = PreferencesStore(context),
        cloud = FirestoreSyncService(context)
    )

    val profileFlow: Flow<StudentProfile> = prefs.profileFlow

    val chaptersFlow: Flow<List<SyllabusChapter>> = dao.observeChapters().map { list ->
        list.map { e ->
            SyllabusChapter(
                id = e.id,
                subject = SubjectType.entries.firstOrNull { it.name == e.subject } ?: SubjectType.PHYSICS,
                partLabel = e.partLabel,
                chapterNumber = e.chapterNumber,
                title = e.title,
                keyTopics = e.keyTopicsPipe.split("|").filter { it.isNotBlank() },
                keyHighlights = e.keyHighlights,
                completionPercent = e.completionPercent,
                revisionCount = e.revisionCount,
                customAdded = e.customAdded
            )
        }
    }

    val tasksFlow: Flow<List<StudyTask>> = dao.observeTasks().map { list ->
        list.map { e ->
            StudyTask(
                id = e.id,
                title = e.title,
                subject = SubjectType.entries.firstOrNull { it.name == e.subject } ?: SubjectType.PHYSICS,
                chapter = e.chapter,
                topic = e.topic,
                scheduledAtMillis = e.scheduledAtMillis,
                durationMinutes = e.durationMinutes,
                priority = TaskPriority.entries.firstOrNull { it.name == e.priority } ?: TaskPriority.MEDIUM,
                taskType = TaskType.entries.firstOrNull { it.name == e.taskType } ?: TaskType.STUDY,
                completed = e.completed,
                reminderAttemptCount = e.reminderAttemptCount.coerceIn(0, 3),
                lastNotifiedAtMillis = e.lastNotifiedAtMillis,
                nextReminderAtMillis = e.nextReminderAtMillis
            )
        }
    }

    val alarmsFlow: Flow<List<StudyAlarm>> = dao.observeAlarms().map { list ->
        list.map { e ->
            StudyAlarm(
                id = e.id,
                hour = e.hour,
                minute = e.minute,
                label = e.label,
                subject = e.subject?.let { s -> SubjectType.entries.firstOrNull { it.name == s } },
                repeatMode = AlarmRepeatMode.entries.firstOrNull { it.name == e.repeatMode } ?: AlarmRepeatMode.DAILY,
                snoozeMinutes = e.snoozeMinutes,
                volumePercent = e.volumePercent,
                tone = AlarmToneOption.entries.firstOrNull { it.name == e.tone } ?: AlarmToneOption.DIGITAL_CHIME,
                enabled = e.enabled
            )
        }
    }

    val notificationsFlow: Flow<List<NotificationEntry>> = dao.observeNotifications().map { list ->
        list.map { e ->
            NotificationEntry(
                id = e.id,
                taskId = e.taskId,
                category = NotificationCategory.entries.firstOrNull { it.name == e.category }
                    ?: NotificationCategory.DAILY_STUDY,
                subject = e.subject?.let { s -> SubjectType.entries.firstOrNull { it.name == s } },
                chapter = e.chapter,
                title = e.title,
                scheduledTimeText = e.scheduledTimeText,
                attemptNumber = e.attemptNumber,
                status = e.status,
                createdAtMillis = e.createdAtMillis
            )
        }
    }

    val notesFlow: Flow<List<StudyNote>> = dao.observeNotes().map { list ->
        list.map { e ->
            StudyNote(
                id = e.id,
                subject = SubjectType.entries.firstOrNull { it.name == e.subject } ?: SubjectType.PHYSICS,
                chapter = e.chapter,
                title = e.title,
                noteType = NoteType.entries.firstOrNull { it.name == e.noteType } ?: NoteType.USER,
                content = e.content,
                aiGenerated = e.aiGenerated,
                updatedAtMillis = e.updatedAtMillis
            )
        }
    }

    val testAttemptsFlow: Flow<List<TestAttempt>> = dao.observeTestAttempts().map { list ->
        list.map { e ->
            TestAttempt(
                id = e.id,
                mode = TestMode.entries.firstOrNull { it.name == e.mode } ?: TestMode.MCQ_PRACTICE,
                subject = e.subject,
                chapter = e.chapter,
                difficulty = DifficultyLevel.entries.firstOrNull { it.name == e.difficulty } ?: DifficultyLevel.MEDIUM,
                score = e.score,
                totalQuestions = e.totalQuestions,
                durationSeconds = e.durationSeconds,
                weakTopicsSummary = e.weakTopicsSummary,
                questionsJson = e.questionsJson,
                aiGenerated = e.aiGenerated,
                createdAtMillis = e.createdAtMillis
            )
        }
    }

    val studyLogsFlow: Flow<List<StudySessionLog>> = dao.observeStudyLogs().map { list ->
        list.map { e ->
            StudySessionLog(
                id = e.id,
                subject = SubjectType.entries.firstOrNull { it.name == e.subject } ?: SubjectType.PHYSICS,
                chapter = e.chapter,
                minutesStudied = e.minutesStudied,
                musicTrack = e.musicTrack,
                createdAtMillis = e.createdAtMillis
            )
        }
    }

    fun observeChatMessages(mode: String): Flow<List<ChatMessage>> = dao.observeChatMessages(mode).map { list ->
        list.map { e ->
            ChatMessage(
                id = e.id,
                mode = e.mode,
                isUser = e.isUser,
                subject = SubjectType.entries.firstOrNull { it.name == e.subject } ?: SubjectType.PHYSICS,
                text = e.text,
                imageUri = e.imageUri,
                createdAtMillis = e.createdAtMillis
            )
        }
    }

    suspend fun initializeDatabase() {
        TuleDatabase.ensureSeeded(dao)
    }

    suspend fun syncFromCloud(uid: String): Result<Unit> {
        return try {
            TuleDatabase.ensureSeeded(dao)
            val cloudProfile = cloud.getProfile(uid).getOrNull()
            if (cloudProfile != null) {
                prefs.saveProfile(cloudProfile.copy(guestMode = false))
            }
            val snapshot = cloud.pullUserCollections(uid)
            snapshot.tasks.forEach { t ->
                dao.upsertTask(
                    StudyTaskEntity(
                        id = t.id,
                        title = t.title,
                        subject = t.subject.name,
                        chapter = t.chapter,
                        topic = t.topic,
                        scheduledAtMillis = t.scheduledAtMillis,
                        durationMinutes = t.durationMinutes,
                        priority = t.priority.name,
                        taskType = t.taskType.name,
                        completed = t.completed,
                        reminderAttemptCount = t.reminderAttemptCount
                    )
                )
            }
            snapshot.notes.forEach { n ->
                dao.upsertNote(
                    StudyNoteEntity(
                        id = n.id,
                        subject = n.subject.name,
                        chapter = n.chapter,
                        title = n.title,
                        noteType = n.noteType.name,
                        content = n.content,
                        aiGenerated = n.aiGenerated,
                        updatedAtMillis = n.updatedAtMillis
                    )
                )
            }
            snapshot.tests.forEach { a ->
                dao.insertTestAttempt(
                    TestAttemptEntity(
                        id = a.id,
                        mode = a.mode.name,
                        subject = a.subject,
                        chapter = a.chapter,
                        difficulty = a.difficulty.name,
                        score = a.score,
                        totalQuestions = a.totalQuestions,
                        durationSeconds = a.durationSeconds,
                        weakTopicsSummary = a.weakTopicsSummary,
                        questionsJson = a.questionsJson,
                        aiGenerated = a.aiGenerated,
                        createdAtMillis = a.createdAtMillis
                    )
                )
            }
            snapshot.logs.forEach { l ->
                dao.insertStudyLog(
                    StudySessionLogEntity(
                        id = l.id,
                        subject = l.subject.name,
                        chapter = l.chapter,
                        minutesStudied = l.minutesStudied,
                        musicTrack = l.musicTrack,
                        createdAtMillis = l.createdAtMillis
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users/$uid")
            Log.w(TAG, "Cloud sync failed; local cache remains active", e)
            Result.failure(e)
        }
    }

    suspend fun saveProfile(profile: StudentProfile): Result<Unit> {
        prefs.saveProfile(profile)
        return cloud.upsertProfile(profile)
    }

    suspend fun upsertTask(task: StudyTask): Result<Unit> {
        val safeTask = task.copy(id = task.id.ifBlank { UUID.randomUUID().toString() })
        dao.upsertTask(
            StudyTaskEntity(
                id = safeTask.id,
                title = safeTask.title,
                subject = safeTask.subject.name,
                chapter = safeTask.chapter,
                topic = safeTask.topic,
                scheduledAtMillis = safeTask.scheduledAtMillis,
                durationMinutes = safeTask.durationMinutes,
                priority = safeTask.priority.name,
                taskType = safeTask.taskType.name,
                completed = safeTask.completed,
                reminderAttemptCount = safeTask.reminderAttemptCount.coerceIn(0, 3),
                lastNotifiedAtMillis = safeTask.lastNotifiedAtMillis,
                nextReminderAtMillis = safeTask.nextReminderAtMillis
            )
        )
        return cloud.upsertTask(safeTask)
    }

    suspend fun setTaskCompleted(taskId: String, completed: Boolean): Result<Unit> {
        dao.setTaskCompleted(taskId, completed)
        val updated = dao.getTaskById(taskId) ?: return Result.success(Unit)
        return cloud.upsertTask(
            StudyTask(
                id = updated.id,
                title = updated.title,
                subject = SubjectType.entries.firstOrNull { it.name == updated.subject } ?: SubjectType.PHYSICS,
                chapter = updated.chapter,
                topic = updated.topic,
                scheduledAtMillis = updated.scheduledAtMillis,
                durationMinutes = updated.durationMinutes,
                priority = TaskPriority.entries.firstOrNull { it.name == updated.priority } ?: TaskPriority.MEDIUM,
                taskType = TaskType.entries.firstOrNull { it.name == updated.taskType } ?: TaskType.STUDY,
                completed = updated.completed,
                reminderAttemptCount = updated.reminderAttemptCount
            )
        )
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        dao.deleteTask(taskId)
        return cloud.deleteTask(taskId)
    }

    suspend fun upsertAlarm(alarm: StudyAlarm) {
        dao.upsertAlarm(
            AlarmEntity(
                id = alarm.id.ifBlank { UUID.randomUUID().toString() },
                hour = alarm.hour.coerceIn(0, 23),
                minute = alarm.minute.coerceIn(0, 59),
                label = alarm.label.trim().ifBlank { "Study Alarm" },
                subject = alarm.subject?.name,
                repeatMode = alarm.repeatMode.name,
                snoozeMinutes = alarm.snoozeMinutes,
                volumePercent = alarm.volumePercent.coerceIn(10, 100),
                tone = alarm.tone.name,
                enabled = alarm.enabled
            )
        )
    }

    suspend fun deleteAlarm(alarmId: String) {
        dao.deleteAlarm(alarmId)
    }

    suspend fun logNotification(entry: NotificationEntry) {
        dao.insertNotification(
            NotificationLogEntity(
                id = entry.id.ifBlank { UUID.randomUUID().toString() },
                taskId = entry.taskId,
                category = entry.category.name,
                subject = entry.subject?.name,
                chapter = entry.chapter,
                title = entry.title,
                scheduledTimeText = entry.scheduledTimeText,
                attemptNumber = entry.attemptNumber,
                status = entry.status,
                createdAtMillis = entry.createdAtMillis
            )
        )
    }

    suspend fun updateNotificationStatus(id: String, status: String) {
        dao.updateNotificationStatus(id, status)
    }

    suspend fun clearNotifications() = dao.clearNotifications()

    suspend fun upsertNote(note: StudyNote): Result<Unit> {
        val safeNote = note.copy(
            id = note.id.ifBlank { UUID.randomUUID().toString() },
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsertNote(
            StudyNoteEntity(
                id = safeNote.id,
                subject = safeNote.subject.name,
                chapter = safeNote.chapter,
                title = safeNote.title,
                noteType = safeNote.noteType.name,
                content = safeNote.content,
                aiGenerated = safeNote.aiGenerated,
                updatedAtMillis = safeNote.updatedAtMillis
            )
        )
        return cloud.upsertNote(safeNote)
    }

    suspend fun deleteNote(noteId: String): Result<Unit> {
        dao.deleteNote(noteId)
        return cloud.deleteNote(noteId)
    }

    suspend fun saveTestAttempt(attempt: TestAttempt): Result<Unit> {
        val safeAttempt = attempt.copy(id = attempt.id.ifBlank { UUID.randomUUID().toString() })
        dao.insertTestAttempt(
            TestAttemptEntity(
                id = safeAttempt.id,
                mode = safeAttempt.mode.name,
                subject = safeAttempt.subject,
                chapter = safeAttempt.chapter,
                difficulty = safeAttempt.difficulty.name,
                score = safeAttempt.score,
                totalQuestions = safeAttempt.totalQuestions,
                durationSeconds = safeAttempt.durationSeconds,
                weakTopicsSummary = safeAttempt.weakTopicsSummary,
                questionsJson = safeAttempt.questionsJson,
                aiGenerated = safeAttempt.aiGenerated,
                createdAtMillis = safeAttempt.createdAtMillis
            )
        )
        return cloud.createTestAttempt(safeAttempt)
    }

    suspend fun logStudySession(log: StudySessionLog): Result<Unit> {
        val safeLog = log.copy(id = log.id.ifBlank { UUID.randomUUID().toString() })
        dao.insertStudyLog(
            StudySessionLogEntity(
                id = safeLog.id,
                subject = safeLog.subject.name,
                chapter = safeLog.chapter,
                minutesStudied = safeLog.minutesStudied.coerceAtLeast(1),
                musicTrack = safeLog.musicTrack,
                createdAtMillis = safeLog.createdAtMillis
            )
        )
        return cloud.createStudyLog(safeLog)
    }

    suspend fun deleteStudyLog(id: String) = dao.deleteStudyLog(id)

    suspend fun updateChapterProgress(chapter: SyllabusChapter): Result<Unit> {
        dao.upsertChapter(
            ChapterEntity(
                id = chapter.id,
                subject = chapter.subject.name,
                partLabel = chapter.partLabel,
                chapterNumber = chapter.chapterNumber,
                title = chapter.title,
                keyTopicsPipe = chapter.keyTopics.joinToString("|"),
                keyHighlights = chapter.keyHighlights,
                completionPercent = chapter.completionPercent.coerceIn(0, 100),
                revisionCount = chapter.revisionCount.coerceAtLeast(0),
                customAdded = chapter.customAdded
            )
        )
        return cloud.upsertChapterProgress(chapter)
    }

    suspend fun deleteCustomChapter(id: String) = dao.deleteChapter(id)

    suspend fun appendChatMessage(msg: ChatMessage) {
        dao.insertChatMessage(
            ChatMessageEntity(
                id = msg.id.ifBlank { UUID.randomUUID().toString() },
                mode = msg.mode,
                isUser = msg.isUser,
                subject = msg.subject.name,
                text = msg.text,
                imageUri = msg.imageUri,
                createdAtMillis = msg.createdAtMillis
            )
        )
    }

    suspend fun clearChat(mode: String) = dao.clearChatMessages(mode)

    suspend fun clearUserStudyData() {
        dao.clearTasks()
        dao.clearNotes()
        dao.clearTestAttempts()
        dao.clearStudyLogs()
        dao.clearNotifications()
    }
}
