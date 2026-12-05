package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.DifficultyLevel
import com.example.data.model.McqQuestion
import com.example.data.model.NoteType
import com.example.data.model.PerformancePrediction
import com.example.data.model.StudentProfile
import com.example.data.model.StudyLanguage
import com.example.data.model.StudyTask
import com.example.data.model.SubjectType
import com.example.data.model.SyllabusChapter
import com.example.data.model.TaskPriority
import com.example.data.model.TaskType
import com.example.data.model.TestAttempt
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "AiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class GeneratedTaskSuggestion(
    val title: String,
    val subject: SubjectType,
    val chapter: String,
    val topic: String,
    val durationMinutes: Int,
    val priority: TaskPriority,
    val taskType: TaskType,
    val startHourOffset: Int
)

class AiRepository {

    private fun createTextModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
        systemInstruction = content { text(systemPrompt) }
    )

    private val teacherSystemPrompt = """
        You are an experienced, patient Maharashtra State Board HSC Class 12 Science (PCMB) teacher inside TULE STUDY AI.
        Rules:
        - Support Physics, Chemistry, Mathematics, and Biology accurately for HSC Class 12.
        - Reply in the student's requested language (English or Marathi, including clear Devanagari Marathi when Marathi is selected, keeping standard scientific symbols/SI units).
        - Structure explanations clearly: Concept Overview, Important Formulas / Equations, Step-by-step Derivation or Numerical Solution, Key Definitions, Revision Points, and 1–2 short interactive follow-up questions.
        - Keep tone encouraging and beginner-friendly. Never invent board exam predictions.
    """.trimIndent()

    private val primaryTeacherModel by lazy {
        createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW, teacherSystemPrompt)
    }

    private val fallbackTeacherModel by lazy {
        createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, teacherSystemPrompt)
    }

    private val primaryVisionModel by lazy {
        createTextModel(
            PRIMARY_MODEL,
            ThinkingLevel.LOW,
            "You are an expert HSC Class 12 Science OCR & study assistant. Preserve scientific symbols, chemical equations, mathematical notation, and diagram labels accurately. If an image is blurry, dark, or unreadable, clearly ask the student to capture or upload a clearer photo instead of guessing."
        )
    }

    private val fallbackVisionModel by lazy {
        createTextModel(
            FALLBACK_MODEL,
            ThinkingLevel.MINIMAL,
            "You are an expert HSC Class 12 Science OCR & study assistant. Preserve scientific symbols, chemical equations, mathematical notation, and diagram labels accurately. If an image is blurry, dark, or unreadable, clearly ask the student to capture or upload a clearer photo instead of guessing."
        )
    }

    private val mcqSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "topic" to Schema.string(description = "Sub-topic tested"),
                        "question" to Schema.string(description = "Clear HSC Class 12 Science MCQ question"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 distinct answer choices"
                        ),
                        "correctIndex" to Schema.integer(description = "0-based index (0..3) of the correct option"),
                        "explanation" to Schema.string(description = "Concise step-by-step explanation of the answer")
                    )
                ),
                description = "List of generated practice MCQs"
            )
        )
    )

    private val timetableSchema = Schema.obj(
        properties = mapOf(
            "tasks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Actionable study task title"),
                        "subject" to Schema.enumeration(
                            values = listOf("PHYSICS", "CHEMISTRY", "MATHEMATICS", "BIOLOGY"),
                            description = "Subject enum"
                        ),
                        "chapter" to Schema.string(description = "HSC chapter name"),
                        "topic" to Schema.string(description = "Specific topic to study"),
                        "durationMinutes" to Schema.integer(description = "Realistic duration between 25 and 90 minutes"),
                        "priority" to Schema.enumeration(
                            values = listOf("HIGH", "MEDIUM", "LOW"),
                            description = "Task priority"
                        ),
                        "taskType" to Schema.enumeration(
                            values = listOf("STUDY", "REVISION", "TEST"),
                            description = "Session type"
                        ),
                        "startHourOffset" to Schema.integer(description = "Offset in hours (0..10) from the student's study start hour")
                    )
                ),
                description = "Realistic balanced study sessions for today"
            )
        )
    )

    private val predictionSchema = Schema.obj(
        properties = mapOf(
            "readinessEstimateLabel" to Schema.string(description = "Short descriptive readiness level label"),
            "estimatedScoreBand" to Schema.string(description = "Estimated practice readiness percentage band, clearly an estimate"),
            "strengths" to Schema.array(items = Schema.string(), description = "2-4 observed study strengths"),
            "weakAreas" to Schema.array(items = Schema.string(), description = "2-4 weak topics or low-completion areas"),
            "revisionPriorities" to Schema.array(items = Schema.string(), description = "3 concrete prioritized next revision actions"),
            "consistencyInsight" to Schema.string(description = "Observation on study consistency and target pace")
        )
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun downscaleBitmapForAi(bitmap: Bitmap, maxDim: Int = 1280): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val scale = maxDim.toFloat() / maxOf(w, h).toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (w * scale).toInt().coerceAtLeast(1),
            (h * scale).toInt().coerceAtLeast(1),
            true
        )
    }

    fun streamTeacherChat(
        subject: SubjectType,
        language: StudyLanguage,
        historyPairs: List<Pair<Boolean, String>>,
        userMessage: String
    ): Flow<String> = flow {
        val historyContent: List<Content> = historyPairs.takeLast(8).map { (isUser, msg) ->
            content(if (isUser) "user" else "model") { text(msg) }
        }
        val contextualMessage = "[Subject: ${subject.displayName} | Language: ${language.label} | Maharashtra HSC Class 12]\n$userMessage"

        val emittedAny = booleanArrayOf(false)
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val chat = primaryTeacherModel.startChat(history = historyContent)
                val acc = StringBuilder()
                chat.sendMessageStream(contextualMessage).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        emittedAny[0] = true
                        emit(acc.toString())
                    }
                }
                if (acc.isBlank()) throw IllegalStateException("Empty AI response")
            }
        } catch (e: TimeoutCancellationException) {
            if (emittedAny[0]) throw e
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary teacher chat timed out; trying fallback", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val chat = fallbackTeacherModel.startChat(history = historyContent)
                val acc = StringBuilder()
                chat.sendMessageStream(contextualMessage).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        emit(acc.toString())
                    }
                }
                if (acc.isBlank()) throw IllegalStateException("Empty AI fallback response")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e) || emittedAny[0]) throw e
            Log.w(TAG, "Primary teacher chat transient failure; trying fallback", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val chat = fallbackTeacherModel.startChat(history = historyContent)
                val acc = StringBuilder()
                chat.sendMessageStream(contextualMessage).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        emit(acc.toString())
                    }
                }
                if (acc.isBlank()) throw IllegalStateException("Empty AI fallback response")
            }
        }
    }

    fun streamDoubtSolver(
        subject: SubjectType?,
        language: StudyLanguage,
        questionText: String,
        bitmap: Bitmap?
    ): Flow<String> = flow {
        val scaled = bitmap?.let { downscaleBitmapForAi(it) }
        val prompt = buildString {
            appendLine("Solve this Maharashtra HSC Class 12 Science student doubt.")
            appendLine("Preferred Language: ${language.label}.")
            if (subject != null) appendLine("Hint Subject: ${subject.displayName}.")
            appendLine("Provide:")
            appendLine("1. Identified Subject & Chapter/Topic")
            appendLine("2. Given Data & Key Formulas / Principles")
            appendLine("3. Step-by-Step Solution")
            appendLine("4. Final Answer clearly highlighted")
            appendLine("5. Two Similar Practice Questions")
            if (questionText.isNotBlank()) {
                appendLine("\nStudent Question:\n$questionText")
            } else {
                appendLine("\nRead the question from the attached image carefully. If the image is unclear or illegible, ask for a clearer photo.")
            }
        }
        val inputContent = content {
            if (scaled != null) image(scaled)
            text(prompt)
        }

        val acc = StringBuilder()
        var streamed = false
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                primaryVisionModel.generateContentStream(inputContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        streamed = true
                        emit(acc.toString())
                    }
                }
                if (acc.isBlank()) throw IllegalStateException("Empty doubt solver response")
            }
        } catch (e: TimeoutCancellationException) {
            if (streamed) throw e
            currentCoroutineContext().ensureActive()
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val fb = StringBuilder()
                fallbackVisionModel.generateContentStream(inputContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        fb.append(delta)
                        emit(fb.toString())
                    }
                }
                if (fb.isBlank()) throw IllegalStateException("Empty doubt solver fallback response")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e) || streamed) throw e
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val fb = StringBuilder()
                fallbackVisionModel.generateContentStream(inputContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        fb.append(delta)
                        emit(fb.toString())
                    }
                }
                if (fb.isBlank()) throw IllegalStateException("Empty doubt solver fallback response")
            }
        }
    }

    fun streamPhotoToNotes(
        subject: SubjectType,
        language: StudyLanguage,
        outputAction: String,
        bitmap: Bitmap
    ): Flow<String> = flow {
        val scaled = downscaleBitmapForAi(bitmap)
        val prompt = """
            Analyze this textbook page or handwritten notes image for HSC Class 12 ${subject.displayName}.
            Language: ${language.label}.
            Requested Output: $outputAction (e.g., Extract Clean Text + Summary + Revision Points + Important Formulas/Definitions + 3 Practice MCQs).
            Preserve scientific symbols, chemical equations, and diagram descriptions accurately.
            If the image is too blurry, dark, or cropped to read reliably, state that clearly and ask the student for a clearer image.
        """.trimIndent()
        val inputContent = content {
            image(scaled)
            text(prompt)
        }
        val acc = StringBuilder()
        var streamed = false
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                primaryVisionModel.generateContentStream(inputContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        streamed = true
                        emit(acc.toString())
                    }
                }
                if (acc.isBlank()) throw IllegalStateException("Empty Photo-to-Notes response")
            }
        } catch (e: TimeoutCancellationException) {
            if (streamed) throw e
            currentCoroutineContext().ensureActive()
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val fb = StringBuilder()
                fallbackVisionModel.generateContentStream(inputContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        fb.append(delta)
                        emit(fb.toString())
                    }
                }
                if (fb.isBlank()) throw IllegalStateException("Empty Photo-to-Notes fallback response")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e) || streamed) throw e
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val fb = StringBuilder()
                fallbackVisionModel.generateContentStream(inputContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        fb.append(delta)
                        emit(fb.toString())
                    }
                }
                if (fb.isBlank()) throw IllegalStateException("Empty Photo-to-Notes fallback response")
            }
        }
    }

    suspend fun generateStudyNotes(
        subject: SubjectType,
        chapterTitle: String,
        noteType: NoteType,
        language: StudyLanguage
    ): String {
        val prompt = """
            Create Maharashtra State Board HSC Class 12 Science study material.
            Subject: ${subject.displayName}
            Chapter: $chapterTitle
            Format Requested: ${noteType.label}
            Language: ${language.label}
            Include clear headings, key definitions, important formulas/equations/diagrams to practice, revision bullets, and 3 short practice questions at the end.
            Note clearly at the top: "AI-Generated Study Notes (Verify with Balbharati Textbook)".
        """.trimIndent()

        return runWithFallback(primaryTeacherModel, fallbackTeacherModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            val result = buf.toString().trim()
            if (result.isBlank()) throw IllegalStateException("Empty notes returned by AI.")
            result
        }
    }

    suspend fun generateMcqs(
        subjectLabel: String,
        chapterTitle: String,
        topic: String,
        difficulty: DifficultyLevel,
        count: Int,
        language: StudyLanguage
    ): List<McqQuestion> {
        val safeCount = count.coerceIn(3, 15)
        fun cfg(level: ThinkingLevel) = generationConfig {
            responseMimeType = "application/json"
            responseSchema = mcqSchema
            maxOutputTokens = 8192
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
        val primary = Firebase.ai.generativeModel(PRIMARY_MODEL, generationConfig = cfg(ThinkingLevel.LOW))
        val fallback = Firebase.ai.generativeModel(FALLBACK_MODEL, generationConfig = cfg(ThinkingLevel.MINIMAL))

        val prompt = """
            Generate exactly $safeCount multiple-choice practice questions for Maharashtra State Board HSC Class 12 Science.
            Subject: $subjectLabel
            Chapter: ${chapterTitle.ifBlank { "Mixed High-Yield HSC Chapters" }}
            Topic focus: ${topic.ifBlank { "Core concepts, formulas, and numericals" }}
            Difficulty: ${difficulty.label}
            Language: ${language.label}
            Each question must have exactly 4 plausible options and a clear step-by-step explanation.
        """.trimIndent()

        val jsonText = runWithFallback(primary, fallback) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        if (jsonText.isBlank()) throw IllegalStateException("Model returned empty MCQ JSON.")

        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("questions")
        val list = mutableListOf<McqQuestion>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val optsArr = obj.getJSONArray("options")
            val opts = (0 until optsArr.length()).map { optsArr.getString(it) }.take(4)
            if (opts.size == 4) {
                list.add(
                    McqQuestion(
                        id = UUID.randomUUID().toString(),
                        subject = subjectLabel,
                        topic = obj.optString("topic", topic.ifBlank { chapterTitle }),
                        question = obj.getString("question"),
                        options = opts,
                        correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, 3),
                        explanation = obj.optString("explanation", "")
                    )
                )
            }
        }
        if (list.isEmpty()) throw IllegalStateException("No valid MCQs parsed from AI response.")
        return list
    }

    suspend fun generateSmartTimetable(
        profile: StudentProfile,
        chapters: List<SyllabusChapter>,
        attempts: List<TestAttempt>
    ): List<GeneratedTaskSuggestion> {
        fun cfg(level: ThinkingLevel) = generationConfig {
            responseMimeType = "application/json"
            responseSchema = timetableSchema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
        val primary = Firebase.ai.generativeModel(PRIMARY_MODEL, generationConfig = cfg(ThinkingLevel.LOW))
        val fallback = Firebase.ai.generativeModel(FALLBACK_MODEL, generationConfig = cfg(ThinkingLevel.MINIMAL))

        val availableWindowHours = (profile.studyEndHour - profile.studyStartHour).coerceIn(2, 16)
        val maxMinutes = profile.dailyTargetMinutes.coerceAtMost(availableWindowHours * 60)
        val lowCompletionChapters = chapters
            .filter { it.subject in profile.subjects && it.completionPercent < 80 }
            .sortedBy { it.completionPercent }
            .take(8)
            .joinToString("; ") { "${it.subject.displayName}: ${it.title} (${it.completionPercent}%)" }

        val weakTests = attempts.take(5).joinToString("; ") {
            "${it.subject} ${it.score}/${it.totalQuestions} (${it.weakTopicsSummary.take(60)})"
        }

        val prompt = """
            Create a realistic, balanced daily study plan (3 to 5 sessions) for a Maharashtra HSC Class 12 student.
            Student target: $maxMinutes total minutes today within a ${availableWindowHours}-hour window starting at ${profile.studyStartHour}:00.
            Selected subjects: ${profile.subjects.joinToString { it.name }}.
            Exam Date: ${profile.examDateIso}.
            Chapters needing progress: ${lowCompletionChapters.ifBlank { "All core PCMB chapters" }}.
            Recent test notes: ${weakTests.ifBlank { "No recent tests yet" }}.
            IMPORTANT: Never overload the student. Total durationMinutes across all tasks MUST NOT exceed $maxMinutes minutes. Include breaks implicitly by spacing startHourOffset realistically.
        """.trimIndent()

        val jsonText = runWithFallback(primary, fallback) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        if (jsonText.isBlank()) throw IllegalStateException("Model returned empty timetable JSON.")

        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("tasks")
        val suggestions = mutableListOf<GeneratedTaskSuggestion>()
        var accumulatedMinutes = 0
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val dur = obj.optInt("durationMinutes", 45).coerceIn(25, 90)
            if (accumulatedMinutes + dur > maxMinutes + 15) continue
            accumulatedMinutes += dur
            val subj = SubjectType.entries.firstOrNull { it.name == obj.optString("subject") }
                ?: profile.subjects.firstOrNull()
                ?: SubjectType.PHYSICS
            val prio = TaskPriority.entries.firstOrNull { it.name == obj.optString("priority") }
                ?: TaskPriority.MEDIUM
            val type = TaskType.entries.firstOrNull { it.name == obj.optString("taskType") }
                ?: TaskType.STUDY
            suggestions.add(
                GeneratedTaskSuggestion(
                    title = obj.getString("title"),
                    subject = subj,
                    chapter = obj.optString("chapter", ""),
                    topic = obj.optString("topic", ""),
                    durationMinutes = dur,
                    priority = prio,
                    taskType = type,
                    startHourOffset = obj.optInt("startHourOffset", i * 2).coerceIn(0, availableWindowHours - 1)
                )
            )
        }
        if (suggestions.isEmpty()) throw IllegalStateException("AI timetable returned no tasks.")
        return suggestions
    }

    suspend fun generatePerformancePrediction(
        profile: StudentProfile,
        totalStudyMinutes: Int,
        chapters: List<SyllabusChapter>,
        attempts: List<TestAttempt>
    ): PerformancePrediction {
        fun cfg(level: ThinkingLevel) = generationConfig {
            responseMimeType = "application/json"
            responseSchema = predictionSchema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
        val primary = Firebase.ai.generativeModel(PRIMARY_MODEL, generationConfig = cfg(ThinkingLevel.LOW))
        val fallback = Firebase.ai.generativeModel(FALLBACK_MODEL, generationConfig = cfg(ThinkingLevel.MINIMAL))

        val subjectSummary = SubjectType.entries.joinToString("; ") { subj ->
            val chs = chapters.filter { it.subject == subj }
            val avg = if (chs.isEmpty()) 0 else chs.map { it.completionPercent }.average().toInt()
            val rev = chs.sumOf { it.revisionCount }
            "${subj.displayName}: ${avg}% syllabus, $rev revisions"
        }
        val testSummary = attempts.take(10).joinToString("; ") {
            "${it.subject} (${it.mode.label}): ${it.score}/${it.totalQuestions} [${it.weakTopicsSummary.take(60)}]"
        }

        val prompt = """
            Analyze this Maharashtra HSC Class 12 Science student's logged study metrics and provide an honest preparation estimate.
            Language: ${profile.preferredLanguage.label}.
            Total Logged Study Minutes: $totalStudyMinutes.
            Daily Target: ${profile.dailyTargetMinutes} min/day.
            Syllabus Progress: $subjectSummary.
            Test History: ${testSummary.ifBlank { "No mock tests completed yet" }}.
            Exam Date: ${profile.examDateIso}.
            Remember: Provide constructive, realistic guidance based strictly on the logged data above. Do not claim guaranteed HSC board marks.
        """.trimIndent()

        val jsonText = runWithFallback(primary, fallback) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        if (jsonText.isBlank()) throw IllegalStateException("Model returned empty prediction JSON.")

        val obj = JSONObject(jsonText)
        fun strList(key: String): List<String> {
            val a = obj.optJSONArray(key) ?: return emptyList()
            return (0 until a.length()).map { a.getString(it) }
        }

        return PerformancePrediction(
            readinessEstimateLabel = obj.getString("readinessEstimateLabel"),
            estimatedScoreBand = obj.getString("estimatedScoreBand"),
            strengths = strList("strengths"),
            weakAreas = strList("weakAreas"),
            revisionPriorities = strList("revisionPriorities"),
            consistencyInsight = obj.getString("consistencyInsight"),
            disclaimer = "AI Study Estimate based on your logged TULE STUDY AI activity — not a guaranteed Maharashtra HSC board result."
        )
    }
}
