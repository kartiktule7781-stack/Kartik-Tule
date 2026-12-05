package com.example.firebase

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.model.DifficultyLevel
import com.example.data.model.NoteType
import com.example.data.model.StudentProfile
import com.example.data.model.StudyLanguage
import com.example.data.model.StudyNote
import com.example.data.model.StudySessionLog
import com.example.data.model.StudyTask
import com.example.data.model.SubjectType
import com.example.data.model.SyllabusChapter
import com.example.data.model.TaskPriority
import com.example.data.model.TaskType
import com.example.data.model.TestAttempt
import com.example.data.model.TestMode
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class FirestoreProfileDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "Student",
    val studentClass: String = "Class 12 HSC",
    val board: String = "Maharashtra State Board",
    val stream: String = "Science (PCMB)",
    val subjects: List<String> = listOf("PHYSICS", "CHEMISTRY", "MATHEMATICS", "BIOLOGY"),
    val preferredLanguage: String = "English",
    val dailyTargetMinutes: Long = 240L,
    val studyStartHour: Long = 6L,
    val studyEndHour: Long = 22L,
    val examDateIso: String = "2027-02-20",
    val remindersEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val onboardingDone: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreTaskDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "PHYSICS",
    val chapter: String = "",
    val topic: String = "",
    val scheduledAtMillis: Long = 0L,
    val durationMinutes: Long = 45L,
    val priority: String = "MEDIUM",
    val taskType: String = "STUDY",
    val completed: Boolean = false,
    val reminderAttemptCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreNoteDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "PHYSICS",
    val chapter: String = "",
    val title: String = "",
    val noteType: String = "SHORT",
    val content: String = "",
    val aiGenerated: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreTestAttemptDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = "MCQ_PRACTICE",
    val subject: String = "PHYSICS",
    val chapter: String = "",
    val difficulty: String = "Medium",
    val score: Long = 0L,
    val totalQuestions: Long = 1L,
    val durationSeconds: Long = 0L,
    val weakTopicsSummary: String = "",
    val aiGenerated: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreStudyLogDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "PHYSICS",
    val chapter: String = "",
    val minutesStudied: Long = 25L,
    val musicTrack: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreChapterDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "PHYSICS",
    val chapterNumber: Long = 1L,
    val title: String = "",
    val partLabel: String = "",
    val completionPercent: Long = 0L,
    val revisionCount: Long = 0L,
    val customAdded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class FirestoreSyncService(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun currentUidOrNull(): String? = auth.currentUser?.uid?.takeIf { it.isNotBlank() }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.ifBlank { "doc_${System.currentTimeMillis()}" }.take(128)
    }

    suspend fun getProfile(uid: String): Result<StudentProfile?> = try {
        val doc = db.collection("users").document(uid).get().await()
        val dto = doc.toObject(FirestoreProfileDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val mapped = dto?.let {
            StudentProfile(
                studentName = it.studentName,
                studentClass = it.studentClass,
                board = it.board,
                stream = it.stream,
                subjects = it.subjects.mapNotNull { s -> SubjectType.entries.firstOrNull { e -> e.name == s } }
                    .ifEmpty { SubjectType.entries },
                preferredLanguage = StudyLanguage.entries.firstOrNull { e -> e.label == it.preferredLanguage }
                    ?: StudyLanguage.ENGLISH,
                dailyTargetMinutes = it.dailyTargetMinutes.toInt().coerceIn(30, 960),
                studyStartHour = it.studyStartHour.toInt().coerceIn(0, 23),
                studyEndHour = it.studyEndHour.toInt().coerceIn(0, 23),
                examDateIso = it.examDateIso,
                remindersEnabled = it.remindersEnabled,
                quietHoursEnabled = it.quietHoursEnabled,
                onboardingDone = it.onboardingDone,
                guestMode = false
            )
        }
        Result.success(mapped)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "users/$uid")
        Result.failure(e)
    }

    suspend fun upsertProfile(profile: StudentProfile): Result<Unit> {
        val uid = currentUidOrNull() ?: return Result.success(Unit)
        val docPath = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val safeName = profile.studentName.trim().ifBlank { "Student" }.take(80)
            val safeSubjects = profile.subjects.map { it.name }.ifEmpty { listOf("PHYSICS") }.take(6)
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "studentName" to safeName,
                        "studentClass" to profile.studentClass.take(40),
                        "board" to profile.board.take(60),
                        "stream" to profile.stream.take(60),
                        "subjects" to safeSubjects,
                        "preferredLanguage" to profile.preferredLanguage.label,
                        "dailyTargetMinutes" to profile.dailyTargetMinutes.coerceIn(30, 960),
                        "studyStartHour" to profile.studyStartHour.coerceIn(0, 23),
                        "studyEndHour" to profile.studyEndHour.coerceIn(0, 23),
                        "examDateIso" to profile.examDateIso.take(20),
                        "remindersEnabled" to profile.remindersEnabled,
                        "quietHoursEnabled" to profile.quietHoursEnabled,
                        "onboardingDone" to profile.onboardingDone,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "studentName" to safeName,
                        "studentClass" to profile.studentClass.take(40),
                        "board" to profile.board.take(60),
                        "stream" to profile.stream.take(60),
                        "subjects" to safeSubjects,
                        "preferredLanguage" to profile.preferredLanguage.label,
                        "dailyTargetMinutes" to profile.dailyTargetMinutes.coerceIn(30, 960),
                        "studyStartHour" to profile.studyStartHour.coerceIn(0, 23),
                        "studyEndHour" to profile.studyEndHour.coerceIn(0, 23),
                        "examDateIso" to profile.examDateIso.take(20),
                        "remindersEnabled" to profile.remindersEnabled,
                        "quietHoursEnabled" to profile.quietHoursEnabled,
                        "onboardingDone" to profile.onboardingDone,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertTask(task: StudyTask): Result<Unit> {
        val uid = currentUidOrNull() ?: return Result.success(Unit)
        val safeId = sanitizeId(task.id)
        val docPath = "users/$uid/tasks/$safeId"
        return try {
            val docRef = db.collection("users").document(uid).collection("tasks").document(safeId)
            val snap = docRef.get().await()
            val safeTitle = task.title.trim().ifBlank { "Study Task" }.take(140)
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "title" to safeTitle,
                        "subject" to task.subject.name,
                        "chapter" to task.chapter.take(160),
                        "topic" to task.topic.take(160),
                        "scheduledAtMillis" to task.scheduledAtMillis.coerceAtLeast(0L),
                        "durationMinutes" to task.durationMinutes.coerceIn(5, 480),
                        "priority" to task.priority.name,
                        "taskType" to task.taskType.name,
                        "completed" to task.completed,
                        "reminderAttemptCount" to task.reminderAttemptCount.coerceIn(0, 3),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to safeTitle,
                        "subject" to task.subject.name,
                        "chapter" to task.chapter.take(160),
                        "topic" to task.topic.take(160),
                        "scheduledAtMillis" to task.scheduledAtMillis.coerceAtLeast(0L),
                        "durationMinutes" to task.durationMinutes.coerceIn(5, 480),
                        "priority" to task.priority.name,
                        "taskType" to task.taskType.name,
                        "completed" to task.completed,
                        "reminderAttemptCount" to task.reminderAttemptCount.coerceIn(0, 3),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        val uid = currentUidOrNull() ?: return Result.success(Unit)
        val safeId = sanitizeId(taskId)
        val docPath = "users/$uid/tasks/$safeId"
        return try {
            db.collection("users").document(uid).collection("tasks").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertNote(note: StudyNote): Result<Unit> {
        val uid = currentUidOrNull() ?: return Result.success(Unit)
        val safeId = sanitizeId(note.id)
        val docPath = "users/$uid/notes/$safeId"
        return try {
            val docRef = db.collection("users").document(uid).collection("notes").document(safeId)
            val snap = docRef.get().await()
            val safeChapter = note.chapter.trim().ifBlank { "General" }.take(160)
            val safeTitle = note.title.trim().ifBlank { "Study Note" }.take(160)
            val safeContent = note.content.trim().ifBlank { "-" }.take(30000)
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "subject" to note.subject.name,
                        "chapter" to safeChapter,
                        "title" to safeTitle,
                        "noteType" to note.noteType.name,
                        "content" to safeContent,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "subject" to note.subject.name,
                        "chapter" to safeChapter,
                        "title" to safeTitle,
                        "noteType" to note.noteType.name,
                        "content" to safeContent,
                        "aiGenerated" to note.aiGenerated,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> {
        val uid = currentUidOrNull() ?: return Result.success(Unit)
        val safeId = sanitizeId(noteId)
        val docPath = "users/$uid/notes/$safeId"
        return try {
            db.collection("users").document(uid).collection("notes").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createTestAttempt(attempt: TestAttempt): Result<Unit> {
        val uid = currentUidOrNull() ?: return Result.success(Unit)
        val safeId = sanitizeId(attempt.id)
        val docPath = "users/$uid/testAttempts/$safeId"
        return try {
            db.collection("users").document(uid).collection("testAttempts").document(safeId).set(
                mapOf(
                    "userId" to uid,
                    "mode" to attempt.mode.name,
                    "subject" to attempt.subject.take(40),
                    "chapter" to attempt.chapter.take(160),
                    "difficulty" to attempt.difficulty.label,
                    "score" to attempt.score.coerceIn(0, 200),
                    "totalQuestions" to attempt.totalQuestions.coerceIn(1, 200),
                    "durationSeconds" to attempt.durationSeconds.coerceIn(0, 36000),
                    "weakTopicsSummary" to attempt.weakTopicsSummary.take(2000),
                    "aiGenerated" to attempt.aiGenerated,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createStudyLog(log: StudySessionLog): Result<Unit> {
        val uid = currentUidOrNull() ?: return Result.success(Unit)
        val safeId = sanitizeId(log.id)
        val docPath = "users/$uid/studyLogs/$safeId"
        return try {
            db.collection("users").document(uid).collection("studyLogs").document(safeId).set(
                mapOf(
                    "userId" to uid,
                    "subject" to log.subject.name,
                    "chapter" to log.chapter.take(160),
                    "minutesStudied" to log.minutesStudied.coerceIn(1, 720),
                    "musicTrack" to log.musicTrack.take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertChapterProgress(chapter: SyllabusChapter): Result<Unit> {
        val uid = currentUidOrNull() ?: return Result.success(Unit)
        val safeId = sanitizeId(chapter.id)
        val docPath = "users/$uid/chapters/$safeId"
        return try {
            val docRef = db.collection("users").document(uid).collection("chapters").document(safeId)
            val snap = docRef.get().await()
            val safeTitle = chapter.title.trim().ifBlank { "Chapter" }.take(180)
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "title" to safeTitle,
                        "partLabel" to chapter.partLabel.take(40),
                        "completionPercent" to chapter.completionPercent.coerceIn(0, 100),
                        "revisionCount" to chapter.revisionCount.coerceIn(0, 500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "subject" to chapter.subject.name,
                        "chapterNumber" to chapter.chapterNumber.coerceIn(1, 50),
                        "title" to safeTitle,
                        "partLabel" to chapter.partLabel.take(40),
                        "completionPercent" to chapter.completionPercent.coerceIn(0, 100),
                        "revisionCount" to chapter.revisionCount.coerceIn(0, 500),
                        "customAdded" to chapter.customAdded,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeTasks(uid: String): Flow<List<StudyTask>> = flow {
        val path = "users/$uid/tasks"
        emitAll(
            db.collection("users").document(uid).collection("tasks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreTaskDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { dto ->
                        StudyTask(
                            id = dto.id,
                            title = dto.title,
                            subject = SubjectType.entries.firstOrNull { it.name == dto.subject } ?: SubjectType.PHYSICS,
                            chapter = dto.chapter,
                            topic = dto.topic,
                            scheduledAtMillis = dto.scheduledAtMillis,
                            durationMinutes = dto.durationMinutes.toInt().coerceIn(5, 480),
                            priority = TaskPriority.entries.firstOrNull { it.name == dto.priority } ?: TaskPriority.MEDIUM,
                            taskType = TaskType.entries.firstOrNull { it.name == dto.taskType } ?: TaskType.STUDY,
                            completed = dto.completed,
                            reminderAttemptCount = dto.reminderAttemptCount.toInt().coerceIn(0, 3)
                        )
                    }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun pullUserCollections(uid: String): CloudSnapshot {
        val tasksSnap = db.collection("users").document(uid).collection("tasks").get().await()
        val notesSnap = db.collection("users").document(uid).collection("notes").get().await()
        val testsSnap = db.collection("users").document(uid).collection("testAttempts").get().await()
        val logsSnap = db.collection("users").document(uid).collection("studyLogs").get().await()
        val chaptersSnap = db.collection("users").document(uid).collection("chapters").get().await()

        val tasks = tasksSnap.toObjects(FirestoreTaskDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).map { dto ->
            StudyTask(
                id = dto.id,
                title = dto.title,
                subject = SubjectType.entries.firstOrNull { it.name == dto.subject } ?: SubjectType.PHYSICS,
                chapter = dto.chapter,
                topic = dto.topic,
                scheduledAtMillis = dto.scheduledAtMillis,
                durationMinutes = dto.durationMinutes.toInt().coerceIn(5, 480),
                priority = TaskPriority.entries.firstOrNull { it.name == dto.priority } ?: TaskPriority.MEDIUM,
                taskType = TaskType.entries.firstOrNull { it.name == dto.taskType } ?: TaskType.STUDY,
                completed = dto.completed,
                reminderAttemptCount = dto.reminderAttemptCount.toInt().coerceIn(0, 3)
            )
        }
        val notes = notesSnap.toObjects(FirestoreNoteDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).map { dto ->
            StudyNote(
                id = dto.id,
                subject = SubjectType.entries.firstOrNull { it.name == dto.subject } ?: SubjectType.PHYSICS,
                chapter = dto.chapter,
                title = dto.title,
                noteType = NoteType.entries.firstOrNull { it.name == dto.noteType } ?: NoteType.USER,
                content = dto.content,
                aiGenerated = dto.aiGenerated,
                updatedAtMillis = (dto.updatedAt ?: dto.createdAt)?.toDate()?.time ?: System.currentTimeMillis()
            )
        }
        val tests = testsSnap.toObjects(FirestoreTestAttemptDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).map { dto ->
            TestAttempt(
                id = dto.id,
                mode = TestMode.entries.firstOrNull { it.name == dto.mode } ?: TestMode.MCQ_PRACTICE,
                subject = dto.subject,
                chapter = dto.chapter,
                difficulty = DifficultyLevel.entries.firstOrNull { it.label == dto.difficulty } ?: DifficultyLevel.MEDIUM,
                score = dto.score.toInt(),
                totalQuestions = dto.totalQuestions.toInt().coerceAtLeast(1),
                durationSeconds = dto.durationSeconds.toInt(),
                weakTopicsSummary = dto.weakTopicsSummary,
                questionsJson = "[]",
                aiGenerated = dto.aiGenerated,
                createdAtMillis = (dto.createdAt)?.toDate()?.time ?: System.currentTimeMillis()
            )
        }
        val logs = logsSnap.toObjects(FirestoreStudyLogDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).map { dto ->
            StudySessionLog(
                id = dto.id,
                subject = SubjectType.entries.firstOrNull { it.name == dto.subject } ?: SubjectType.PHYSICS,
                chapter = dto.chapter,
                minutesStudied = dto.minutesStudied.toInt().coerceAtLeast(1),
                musicTrack = dto.musicTrack,
                createdAtMillis = (dto.createdAt)?.toDate()?.time ?: System.currentTimeMillis()
            )
        }
        val chapters = chaptersSnap.toObjects(FirestoreChapterDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        return CloudSnapshot(tasks, notes, tests, logs, chapters)
    }

    data class CloudSnapshot(
        val tasks: List<StudyTask>,
        val notes: List<StudyNote>,
        val tests: List<TestAttempt>,
        val logs: List<StudySessionLog>,
        val chapters: List<FirestoreChapterDto>
    )
}
