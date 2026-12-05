package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.AlarmRepeatMode
import com.example.data.model.AlarmToneOption
import com.example.data.model.MaharashtraHscSyllabus
import com.example.data.model.SubjectType

@Database(
    entities = [
        ChapterEntity::class,
        StudyTaskEntity::class,
        AlarmEntity::class,
        NotificationLogEntity::class,
        StudyNoteEntity::class,
        TestAttemptEntity::class,
        StudySessionLogEntity::class,
        ChatMessageEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TuleDatabase : RoomDatabase() {
    abstract fun studyDao(): StudyDao

    companion object {
        @Volatile
        private var INSTANCE: TuleDatabase? = null

        fun getInstance(context: Context): TuleDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TuleDatabase::class.java,
                    "tule_study_ai.db"
                ).build().also { INSTANCE = it }
            }
        }

        suspend fun ensureSeeded(dao: StudyDao) {
            if (dao.getChapterCount() == 0) {
                val entities = MaharashtraHscSyllabus.defaultChapters().map { ch ->
                    ChapterEntity(
                        id = ch.id,
                        subject = ch.subject.name,
                        partLabel = ch.partLabel,
                        chapterNumber = ch.chapterNumber,
                        title = ch.title,
                        keyTopicsPipe = ch.keyTopics.joinToString("|"),
                        keyHighlights = ch.keyHighlights,
                        completionPercent = 0,
                        revisionCount = 0,
                        customAdded = false
                    )
                }
                dao.insertChapters(entities)
            }
            if (dao.getAlarmCount() == 0) {
                val starterAlarms = listOf(
                    AlarmEntity(
                        id = "starter_alarm_phy",
                        hour = 6,
                        minute = 0,
                        label = "Physics Study",
                        subject = SubjectType.PHYSICS.name,
                        repeatMode = AlarmRepeatMode.DAILY.name,
                        snoozeMinutes = 10,
                        volumePercent = 85,
                        tone = AlarmToneOption.DIGITAL_CHIME.name,
                        enabled = false
                    ),
                    AlarmEntity(
                        id = "starter_alarm_chem",
                        hour = 7,
                        minute = 0,
                        label = "Chemistry Revision",
                        subject = SubjectType.CHEMISTRY.name,
                        repeatMode = AlarmRepeatMode.DAILY.name,
                        snoozeMinutes = 10,
                        volumePercent = 85,
                        tone = AlarmToneOption.DIGITAL_CHIME.name,
                        enabled = false
                    ),
                    AlarmEntity(
                        id = "starter_alarm_math",
                        hour = 17,
                        minute = 0,
                        label = "Mathematics Practice",
                        subject = SubjectType.MATHEMATICS.name,
                        repeatMode = AlarmRepeatMode.WEEKDAYS.name,
                        snoozeMinutes = 10,
                        volumePercent = 85,
                        tone = AlarmToneOption.SOFT_PULSE.name,
                        enabled = false
                    ),
                    AlarmEntity(
                        id = "starter_alarm_bio",
                        hour = 20,
                        minute = 0,
                        label = "Biology Revision",
                        subject = SubjectType.BIOLOGY.name,
                        repeatMode = AlarmRepeatMode.DAILY.name,
                        snoozeMinutes = 10,
                        volumePercent = 85,
                        tone = AlarmToneOption.RAIN_WAKE.name,
                        enabled = false
                    )
                )
                dao.insertAlarms(starterAlarms)
            }
        }
    }
}
