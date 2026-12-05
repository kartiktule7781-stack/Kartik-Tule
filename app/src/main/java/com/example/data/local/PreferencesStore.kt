package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AudioTrackOption
import com.example.data.model.StudentProfile
import com.example.data.model.StudyLanguage
import com.example.data.model.SubjectType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tule_prefs")

class PreferencesStore(private val context: Context) {
    private object Keys {
        val STUDENT_NAME = stringPreferencesKey("student_name")
        val STUDENT_CLASS = stringPreferencesKey("student_class")
        val BOARD = stringPreferencesKey("board")
        val STREAM = stringPreferencesKey("stream")
        val SUBJECTS = stringPreferencesKey("subjects")
        val LANGUAGE = stringPreferencesKey("preferred_language")
        val DAILY_TARGET_MIN = intPreferencesKey("daily_target_minutes")
        val STUDY_START_HOUR = intPreferencesKey("study_start_hour")
        val STUDY_END_HOUR = intPreferencesKey("study_end_hour")
        val EXAM_DATE = stringPreferencesKey("exam_date_iso")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_START = intPreferencesKey("quiet_start_hour")
        val QUIET_END = intPreferencesKey("quiet_end_hour")
        val DARK_THEME = booleanPreferencesKey("dark_theme_enabled")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val GUEST_MODE = booleanPreferencesKey("guest_mode")
        val FOCUS_MINUTES = intPreferencesKey("focus_minutes")
        val BREAK_MINUTES = intPreferencesKey("break_minutes")
        val DEFAULT_MUSIC = stringPreferencesKey("default_music_track")
    }

    val profileFlow: Flow<StudentProfile> = context.dataStore.data.map { prefs ->
        val subjectRaw = prefs[Keys.SUBJECTS].orEmpty()
        val subjects = if (subjectRaw.isBlank()) {
            SubjectType.entries
        } else {
            subjectRaw.split(",").mapNotNull { name ->
                SubjectType.entries.firstOrNull { it.name == name }
            }.ifEmpty { SubjectType.entries }
        }
        val lang = StudyLanguage.entries.firstOrNull {
            it.label == prefs[Keys.LANGUAGE]
        } ?: StudyLanguage.ENGLISH
        val music = AudioTrackOption.entries.firstOrNull {
            it.name == prefs[Keys.DEFAULT_MUSIC]
        } ?: AudioTrackOption.RAIN_DEEP_FOCUS

        StudentProfile(
            studentName = prefs[Keys.STUDENT_NAME] ?: "Student",
            studentClass = prefs[Keys.STUDENT_CLASS] ?: "Class 12 HSC",
            board = prefs[Keys.BOARD] ?: "Maharashtra State Board",
            stream = prefs[Keys.STREAM] ?: "Science (PCMB)",
            subjects = subjects,
            preferredLanguage = lang,
            dailyTargetMinutes = prefs[Keys.DAILY_TARGET_MIN] ?: 240,
            studyStartHour = prefs[Keys.STUDY_START_HOUR] ?: 6,
            studyEndHour = prefs[Keys.STUDY_END_HOUR] ?: 22,
            examDateIso = prefs[Keys.EXAM_DATE] ?: "2027-02-20",
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: false,
            quietStartHour = prefs[Keys.QUIET_START] ?: 23,
            quietEndHour = prefs[Keys.QUIET_END] ?: 5,
            darkThemeEnabled = prefs[Keys.DARK_THEME] ?: true,
            onboardingDone = prefs[Keys.ONBOARDING_DONE] ?: false,
            guestMode = prefs[Keys.GUEST_MODE] ?: false,
            defaultFocusMinutes = prefs[Keys.FOCUS_MINUTES] ?: 45,
            defaultBreakMinutes = prefs[Keys.BREAK_MINUTES] ?: 10,
            defaultMusicTrack = music
        )
    }

    suspend fun saveProfile(profile: StudentProfile) {
        context.dataStore.edit { prefs ->
            prefs[Keys.STUDENT_NAME] = profile.studentName.trim().ifBlank { "Student" }.take(80)
            prefs[Keys.STUDENT_CLASS] = profile.studentClass.take(40)
            prefs[Keys.BOARD] = profile.board.take(60)
            prefs[Keys.STREAM] = profile.stream.take(60)
            prefs[Keys.SUBJECTS] = profile.subjects.joinToString(",") { it.name }
            prefs[Keys.LANGUAGE] = profile.preferredLanguage.label
            prefs[Keys.DAILY_TARGET_MIN] = profile.dailyTargetMinutes.coerceIn(30, 960)
            prefs[Keys.STUDY_START_HOUR] = profile.studyStartHour.coerceIn(0, 23)
            prefs[Keys.STUDY_END_HOUR] = profile.studyEndHour.coerceIn(0, 23)
            prefs[Keys.EXAM_DATE] = profile.examDateIso
            prefs[Keys.REMINDERS_ENABLED] = profile.remindersEnabled
            prefs[Keys.QUIET_HOURS_ENABLED] = profile.quietHoursEnabled
            prefs[Keys.QUIET_START] = profile.quietStartHour.coerceIn(0, 23)
            prefs[Keys.QUIET_END] = profile.quietEndHour.coerceIn(0, 23)
            prefs[Keys.DARK_THEME] = profile.darkThemeEnabled
            prefs[Keys.ONBOARDING_DONE] = profile.onboardingDone
            prefs[Keys.GUEST_MODE] = profile.guestMode
            prefs[Keys.FOCUS_MINUTES] = profile.defaultFocusMinutes.coerceIn(10, 180)
            prefs[Keys.BREAK_MINUTES] = profile.defaultBreakMinutes.coerceIn(3, 45)
            prefs[Keys.DEFAULT_MUSIC] = profile.defaultMusicTrack.name
        }
    }

    suspend fun resetAll() {
        context.dataStore.edit { it.clear() }
    }
}
