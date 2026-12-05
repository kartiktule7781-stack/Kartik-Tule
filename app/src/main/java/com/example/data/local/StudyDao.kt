package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyDao {
    // Chapters
    @Query("SELECT * FROM chapters ORDER BY subject, chapterNumber")
    fun observeChapters(): Flow<List<ChapterEntity>>

    @Query("SELECT COUNT(*) FROM chapters")
    suspend fun getChapterCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapters(chapters: List<ChapterEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapter(chapter: ChapterEntity)

    @Query("DELETE FROM chapters WHERE id = :id")
    suspend fun deleteChapter(id: String)

    // Tasks
    @Query("SELECT * FROM study_tasks ORDER BY completed ASC, scheduledAtMillis ASC")
    fun observeTasks(): Flow<List<StudyTaskEntity>>

    @Query("SELECT * FROM study_tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: String): StudyTaskEntity?

    @Query("SELECT * FROM study_tasks WHERE completed = 0 AND reminderAttemptCount < 3")
    suspend fun getPendingTasksWithRemainingReminders(): List<StudyTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: StudyTaskEntity)

    @Query("DELETE FROM study_tasks WHERE id = :id")
    suspend fun deleteTask(id: String)

    @Query("UPDATE study_tasks SET completed = :completed, nextReminderAtMillis = CASE WHEN :completed = 1 THEN 0 ELSE nextReminderAtMillis END WHERE id = :id")
    suspend fun setTaskCompleted(id: String, completed: Boolean)

    @Query("UPDATE study_tasks SET reminderAttemptCount = :attemptCount, lastNotifiedAtMillis = :notifiedAt, nextReminderAtMillis = :nextAt WHERE id = :id")
    suspend fun updateTaskReminderState(id: String, attemptCount: Int, notifiedAt: Long, nextAt: Long)

    // Alarms
    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC")
    fun observeAlarms(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms WHERE enabled = 1")
    suspend fun getEnabledAlarms(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id LIMIT 1")
    suspend fun getAlarmById(id: String): AlarmEntity?

    @Query("SELECT COUNT(*) FROM alarms")
    suspend fun getAlarmCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlarm(alarm: AlarmEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlarms(alarms: List<AlarmEntity>)

    @Query("DELETE FROM alarms WHERE id = :id")
    suspend fun deleteAlarm(id: String)

    // Notifications
    @Query("SELECT * FROM notification_logs ORDER BY createdAtMillis DESC LIMIT 100")
    fun observeNotifications(): Flow<List<NotificationLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(entry: NotificationLogEntity)

    @Query("UPDATE notification_logs SET status = :status WHERE id = :id")
    suspend fun updateNotificationStatus(id: String, status: String)

    @Query("DELETE FROM notification_logs")
    suspend fun clearNotifications()

    // Notes
    @Query("SELECT * FROM study_notes ORDER BY updatedAtMillis DESC")
    fun observeNotes(): Flow<List<StudyNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: StudyNoteEntity)

    @Query("DELETE FROM study_notes WHERE id = :id")
    suspend fun deleteNote(id: String)

    // Test Attempts
    @Query("SELECT * FROM test_attempts ORDER BY createdAtMillis DESC")
    fun observeTestAttempts(): Flow<List<TestAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTestAttempt(attempt: TestAttemptEntity)

    @Query("DELETE FROM test_attempts WHERE id = :id")
    suspend fun deleteTestAttempt(id: String)

    // Study Session Logs
    @Query("SELECT * FROM study_session_logs ORDER BY createdAtMillis DESC")
    fun observeStudyLogs(): Flow<List<StudySessionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyLog(log: StudySessionLogEntity)

    @Query("DELETE FROM study_session_logs WHERE id = :id")
    suspend fun deleteStudyLog(id: String)

    // Chat Messages
    @Query("SELECT * FROM chat_messages WHERE mode = :mode ORDER BY createdAtMillis ASC")
    fun observeChatMessages(mode: String): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(msg: ChatMessageEntity)

    @Query("DELETE FROM chat_messages WHERE mode = :mode")
    suspend fun clearChatMessages(mode: String)

    // Wipe all user local records on reset
    @Query("DELETE FROM study_tasks")
    suspend fun clearTasks()
    @Query("DELETE FROM study_notes")
    suspend fun clearNotes()
    @Query("DELETE FROM test_attempts")
    suspend fun clearTestAttempts()
    @Query("DELETE FROM study_session_logs")
    suspend fun clearStudyLogs()
}
