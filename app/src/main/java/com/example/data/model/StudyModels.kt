package com.example.data.model

enum class SubjectType(
    val displayName: String,
    val marathiName: String,
    val shortCode: String
) {
    PHYSICS("Physics", "भौतिकशास्त्र", "PHY"),
    CHEMISTRY("Chemistry", "रसायनशास्त्र", "CHEM"),
    MATHEMATICS("Mathematics", "गणित", "MATH"),
    BIOLOGY("Biology", "जीवशास्त्र", "BIO")
}

enum class StudyLanguage(val label: String, val bcp47: String) {
    ENGLISH("English", "en-IN"),
    MARATHI("Marathi", "mr-IN")
}

enum class TaskPriority(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low")
}

enum class TaskType(val label: String) {
    STUDY("Study"),
    REVISION("Revision"),
    TEST("Mock Test")
}

enum class AlarmRepeatMode(val label: String) {
    ONCE("One-time"),
    DAILY("Daily"),
    WEEKDAYS("Weekdays (Mon–Fri)")
}

enum class AlarmToneOption(val label: String) {
    DIGITAL_CHIME("Celestial Digital Chime"),
    SOFT_PULSE("Aurora Soft Pulse"),
    RAIN_WAKE("Gentle Rain Wake")
}

enum class AudioTrackOption(
    val title: String,
    val category: String,
    val subtitle: String
) {
    RAIN_DEEP_FOCUS("Rain + Deep Focus", "Rain sounds", "Warm rainfall with low focus drone"),
    RAIN_ON_WINDOW("Rain on Window", "Rain on window", "Crisp pattering droplets against glass"),
    CALM_NATURE("Calm Nature Breeze", "Calm nature sounds", "Soft evening wind & rustling leaves"),
    DEEP_FOCUS_AMBIENCE("Deep Focus Ambience", "Deep focus ambience", "40Hz-inspired binaural harmonic pad"),
    RELAXING_INSTRUMENTAL("Relaxing Instrumental", "Relaxing instrumental music", "Warm ambient synth chords"),
    PIANO_STUDY("Piano Study Harmonics", "Piano study music", "Gentle soft-hammer arpeggio tones"),
    LOFI_INSTRUMENTAL("Lo-Fi Study Pulse", "Lo-fi instrumental music", "Muted chill chords with subtle vinyl warmth")
}

enum class NotificationCategory(val label: String) {
    DAILY_STUDY("Daily Study Reminder"),
    PHYSICS_STUDY("Physics Study Reminder"),
    CHEMISTRY_STUDY("Chemistry Study Reminder"),
    MATHEMATICS_STUDY("Mathematics Study Reminder"),
    BIOLOGY_STUDY("Biology Study Reminder"),
    REVISION("Revision Reminder"),
    MOCK_TEST("Mock Test Reminder"),
    PENDING_TASK("Pending Task Reminder"),
    ALARM("Alarm Reminder"),
    STUDY_GOAL("Study Goal Reminder")
}

enum class NoteType(val label: String) {
    SHORT("Short Notes"),
    DETAILED("Detailed Notes"),
    SUMMARY("Chapter Summary"),
    FORMULAS("Important Formulas"),
    FLASHCARDS("Flashcards"),
    PHOTO_NOTES("Photo to Notes"),
    USER("Personal Note")
}

enum class TestMode(val label: String) {
    MCQ_PRACTICE("AI MCQ Practice"),
    CHAPTER_TEST("Chapter Mock Test"),
    SUBJECT_TEST("Subject Mock Test"),
    FULL_PCMB("Full PCMB Mock Test")
}

enum class DifficultyLevel(val label: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard")
}

data class StudentProfile(
    val studentName: String = "Student",
    val studentClass: String = "Class 12 HSC",
    val board: String = "Maharashtra State Board",
    val stream: String = "Science (PCMB)",
    val subjects: List<SubjectType> = SubjectType.entries,
    val preferredLanguage: StudyLanguage = StudyLanguage.ENGLISH,
    val dailyTargetMinutes: Int = 240,
    val studyStartHour: Int = 6,
    val studyEndHour: Int = 22,
    val examDateIso: String = "2027-02-20",
    val remindersEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val quietStartHour: Int = 23,
    val quietEndHour: Int = 5,
    val darkThemeEnabled: Boolean = true,
    val onboardingDone: Boolean = false,
    val guestMode: Boolean = false,
    val defaultFocusMinutes: Int = 45,
    val defaultBreakMinutes: Int = 10,
    val defaultMusicTrack: AudioTrackOption = AudioTrackOption.RAIN_DEEP_FOCUS
)

data class SyllabusChapter(
    val id: String,
    val subject: SubjectType,
    val partLabel: String,
    val chapterNumber: Int,
    val title: String,
    val keyTopics: List<String>,
    val keyHighlights: String,
    val completionPercent: Int = 0,
    val revisionCount: Int = 0,
    val customAdded: Boolean = false
)

data class StudyTask(
    val id: String,
    val title: String,
    val subject: SubjectType,
    val chapter: String,
    val topic: String,
    val scheduledAtMillis: Long,
    val durationMinutes: Int,
    val priority: TaskPriority,
    val taskType: TaskType,
    val completed: Boolean = false,
    val reminderAttemptCount: Int = 0,
    val lastNotifiedAtMillis: Long = 0L,
    val nextReminderAtMillis: Long = 0L
) {
    val remainingAttempts: Int get() = (3 - reminderAttemptCount).coerceIn(0, 3)
}

data class StudyAlarm(
    val id: String,
    val hour: Int,
    val minute: Int,
    val label: String,
    val subject: SubjectType?,
    val repeatMode: AlarmRepeatMode,
    val snoozeMinutes: Int = 10,
    val volumePercent: Int = 85,
    val tone: AlarmToneOption = AlarmToneOption.DIGITAL_CHIME,
    val enabled: Boolean = true
)

data class NotificationEntry(
    val id: String,
    val taskId: String?,
    val category: NotificationCategory,
    val subject: SubjectType?,
    val chapter: String,
    val title: String,
    val scheduledTimeText: String,
    val attemptNumber: Int,
    val status: String,
    val createdAtMillis: Long
)

data class StudyNote(
    val id: String,
    val subject: SubjectType,
    val chapter: String,
    val title: String,
    val noteType: NoteType,
    val content: String,
    val aiGenerated: Boolean,
    val updatedAtMillis: Long
)

data class McqQuestion(
    val id: String,
    val subject: String,
    val topic: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class TestAttempt(
    val id: String,
    val mode: TestMode,
    val subject: String,
    val chapter: String,
    val difficulty: DifficultyLevel,
    val score: Int,
    val totalQuestions: Int,
    val durationSeconds: Int,
    val weakTopicsSummary: String,
    val questionsJson: String,
    val aiGenerated: Boolean,
    val createdAtMillis: Long
)

data class StudySessionLog(
    val id: String,
    val subject: SubjectType,
    val chapter: String,
    val minutesStudied: Int,
    val musicTrack: String,
    val createdAtMillis: Long
)

data class ChatMessage(
    val id: String,
    val mode: String, // "TEACHER" or "DOUBT"
    val isUser: Boolean,
    val subject: SubjectType,
    val text: String,
    val imageUri: String? = null,
    val createdAtMillis: Long
)

data class PerformancePrediction(
    val readinessEstimateLabel: String,
    val estimatedScoreBand: String,
    val strengths: List<String>,
    val weakAreas: List<String>,
    val revisionPriorities: List<String>,
    val consistencyInsight: String,
    val disclaimer: String
)
