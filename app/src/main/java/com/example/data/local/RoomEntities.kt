package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chapters")
data class ChapterEntity(
    @PrimaryKey val id: String,
    val subject: String,
    val partLabel: String,
    val chapterNumber: Int,
    val title: String,
    val keyTopicsPipe: String,
    val keyHighlights: String,
    val completionPercent: Int = 0,
    val revisionCount: Int = 0,
    val customAdded: Boolean = false
)

@Entity(tableName = "study_tasks")
data class StudyTaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subject: String,
    val chapter: String,
    val topic: String,
    val scheduledAtMillis: Long,
    val durationMinutes: Int,
    val priority: String,
    val taskType: String,
    val completed: Boolean = false,
    val reminderAttemptCount: Int = 0,
    val lastNotifiedAtMillis: Long = 0L,
    val nextReminderAtMillis: Long = 0L
)

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey val id: String,
    val hour: Int,
    val minute: Int,
    val label: String,
    val subject: String?,
    val repeatMode: String,
    val snoozeMinutes: Int,
    val volumePercent: Int,
    val tone: String,
    val enabled: Boolean
)

@Entity(tableName = "notification_logs")
data class NotificationLogEntity(
    @PrimaryKey val id: String,
    val taskId: String?,
    val category: String,
    val subject: String?,
    val chapter: String,
    val title: String,
    val scheduledTimeText: String,
    val attemptNumber: Int,
    val status: String,
    val createdAtMillis: Long
)

@Entity(tableName = "study_notes")
data class StudyNoteEntity(
    @PrimaryKey val id: String,
    val subject: String,
    val chapter: String,
    val title: String,
    val noteType: String,
    val content: String,
    val aiGenerated: Boolean,
    val updatedAtMillis: Long
)

@Entity(tableName = "test_attempts")
data class TestAttemptEntity(
    @PrimaryKey val id: String,
    val mode: String,
    val subject: String,
    val chapter: String,
    val difficulty: String,
    val score: Int,
    val totalQuestions: Int,
    val durationSeconds: Int,
    val weakTopicsSummary: String,
    val questionsJson: String,
    val aiGenerated: Boolean,
    val createdAtMillis: Long
)

@Entity(tableName = "study_session_logs")
data class StudySessionLogEntity(
    @PrimaryKey val id: String,
    val subject: String,
    val chapter: String,
    val minutesStudied: Int,
    val musicTrack: String,
    val createdAtMillis: Long
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val mode: String,
    val isUser: Boolean,
    val subject: String,
    val text: String,
    val imageUri: String?,
    val createdAtMillis: Long
)
