package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alarm.StudyAlarmScheduler
import com.example.data.model.DifficultyLevel
import com.example.data.model.McqQuestion
import com.example.data.model.PerformancePrediction
import com.example.data.model.StudentProfile
import com.example.data.model.StudyLanguage
import com.example.data.model.StudyTask
import com.example.data.model.SyllabusChapter
import com.example.data.model.TestAttempt
import com.example.data.model.TestMode
import com.example.data.repository.AiRepository
import com.example.data.repository.StudyRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

private const val TAG = "PracticeVM"

sealed interface AsyncResult<out T> {
    data object Idle : AsyncResult<Nothing>
    data object Loading : AsyncResult<Nothing>
    data class Success<T>(val data: T) : AsyncResult<T>
    data class Error(val message: String) : AsyncResult<Nothing>
}

data class ActiveTestSession(
    val mode: TestMode,
    val subjectLabel: String,
    val chapterLabel: String,
    val difficulty: DifficultyLevel,
    val questions: List<McqQuestion>,
    val selectedAnswers: Map<Int, Int> = emptyMap(),
    val markedForReview: Set<Int> = emptySet(),
    val currentIndex: Int = 0,
    val elapsedSeconds: Int = 0,
    val timeLimitSeconds: Int = 0,
    val submitted: Boolean = false
)

class PracticeViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = StudyRepository(appContext)
    private val aiRepository = AiRepository()

    private val _testSession = MutableStateFlow<ActiveTestSession?>(null)
    val testSession: StateFlow<ActiveTestSession?> = _testSession.asStateFlow()

    private val _generationState = MutableStateFlow<AsyncResult<Unit>>(AsyncResult.Idle)
    val generationState: StateFlow<AsyncResult<Unit>> = _generationState.asStateFlow()

    private val _timetableState = MutableStateFlow<AsyncResult<Int>>(AsyncResult.Idle)
    val timetableState: StateFlow<AsyncResult<Int>> = _timetableState.asStateFlow()

    private val _predictionState = MutableStateFlow<AsyncResult<PerformancePrediction>>(AsyncResult.Idle)
    val predictionState: StateFlow<AsyncResult<PerformancePrediction>> = _predictionState.asStateFlow()

    private var testTimerJob: Job? = null

    fun startMcqOrMockTest(
        mode: TestMode,
        subjectLabel: String,
        chapterTitle: String,
        topic: String,
        difficulty: DifficultyLevel,
        questionCount: Int,
        language: StudyLanguage
    ) {
        viewModelScope.launch {
            _generationState.value = AsyncResult.Loading
            try {
                val questions = aiRepository.generateMcqs(
                    subjectLabel = subjectLabel,
                    chapterTitle = chapterTitle,
                    topic = topic,
                    difficulty = difficulty,
                    count = questionCount,
                    language = language
                )
                val timeLimit = questions.size * 60
                _testSession.value = ActiveTestSession(
                    mode = mode,
                    subjectLabel = subjectLabel,
                    chapterLabel = chapterTitle.ifBlank { subjectLabel },
                    difficulty = difficulty,
                    questions = questions,
                    timeLimitSeconds = timeLimit
                )
                _generationState.value = AsyncResult.Success(Unit)
                startTestTimer()
            } catch (e: TimeoutCancellationException) {
                _generationState.value = AsyncResult.Error("Question generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "MCQ/Test generation failed", e)
                _generationState.value = AsyncResult.Error(e.localizedMessage ?: "Failed to generate questions.")
            }
        }
    }

    private fun startTestTimer() {
        testTimerJob?.cancel()
        testTimerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val session = _testSession.value ?: break
                if (session.submitted) break
                val nextElapsed = session.elapsedSeconds + 1
                _testSession.value = session.copy(elapsedSeconds = nextElapsed)
                if (session.mode != TestMode.MCQ_PRACTICE &&
                    session.timeLimitSeconds > 0 &&
                    nextElapsed >= session.timeLimitSeconds
                ) {
                    submitTest()
                    break
                }
            }
        }
    }

    fun selectAnswer(questionIndex: Int, optionIndex: Int) {
        val s = _testSession.value ?: return
        if (s.submitted) return
        val updated = s.selectedAnswers.toMutableMap().apply { put(questionIndex, optionIndex) }
        _testSession.value = s.copy(selectedAnswers = updated)
    }

    fun toggleMarkForReview(questionIndex: Int) {
        val s = _testSession.value ?: return
        if (s.submitted) return
        val updated = s.markedForReview.toMutableSet().apply {
            if (contains(questionIndex)) remove(questionIndex) else add(questionIndex)
        }
        _testSession.value = s.copy(markedForReview = updated)
    }

    fun navigateToQuestion(index: Int) {
        val s = _testSession.value ?: return
        if (index in s.questions.indices) {
            _testSession.value = s.copy(currentIndex = index)
        }
    }

    fun submitTest() {
        val s = _testSession.value ?: return
        if (s.submitted) return
        testTimerJob?.cancel()

        var score = 0
        val weakTopics = mutableSetOf<String>()
        val qArr = JSONArray()
        s.questions.forEachIndexed { idx, q ->
            val picked = s.selectedAnswers[idx] ?: -1
            if (picked == q.correctIndex) {
                score++
            } else {
                weakTopics.add(q.topic.ifBlank { q.subject })
            }
            qArr.put(
                JSONObject().apply {
                    put("question", q.question)
                    put("picked", picked)
                    put("correct", q.correctIndex)
                    put("explanation", q.explanation)
                    put("topic", q.topic)
                }
            )
        }

        val weakSummary = if (weakTopics.isEmpty()) {
            "Strong accuracy across tested topics!"
        } else {
            "Focus on: ${weakTopics.take(5).joinToString(", ")}"
        }

        _testSession.value = s.copy(submitted = true)

        viewModelScope.launch {
            repository.saveTestAttempt(
                TestAttempt(
                    id = UUID.randomUUID().toString(),
                    mode = s.mode,
                    subject = s.subjectLabel,
                    chapter = s.chapterLabel,
                    difficulty = s.difficulty,
                    score = score,
                    totalQuestions = s.questions.size,
                    durationSeconds = s.elapsedSeconds,
                    weakTopicsSummary = weakSummary,
                    questionsJson = qArr.toString(),
                    aiGenerated = true,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun exitTestSession() {
        testTimerJob?.cancel()
        _testSession.value = null
        _generationState.value = AsyncResult.Idle
    }

    fun generateAiTimetable(
        profile: StudentProfile,
        chapters: List<SyllabusChapter>,
        attempts: List<TestAttempt>
    ) {
        viewModelScope.launch {
            _timetableState.value = AsyncResult.Loading
            try {
                val suggestions = aiRepository.generateSmartTimetable(profile, chapters, attempts)
                val nowCal = Calendar.getInstance()
                val baseCal = Calendar.getInstance().apply {
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                suggestions.forEach { sug ->
                    val targetHour = (profile.studyStartHour + sug.startHourOffset).coerceIn(0, 23)
                    val schedCal = (baseCal.clone() as Calendar).apply {
                        set(Calendar.HOUR_OF_DAY, targetHour)
                        if (timeInMillis <= nowCal.timeInMillis) {
                            add(Calendar.DAY_OF_YEAR, 1)
                        }
                    }
                    val task = StudyTask(
                        id = UUID.randomUUID().toString(),
                        title = sug.title,
                        subject = sug.subject,
                        chapter = sug.chapter,
                        topic = sug.topic,
                        scheduledAtMillis = schedCal.timeInMillis,
                        durationMinutes = sug.durationMinutes,
                        priority = sug.priority,
                        taskType = sug.taskType,
                        completed = false,
                        reminderAttemptCount = 0,
                        nextReminderAtMillis = schedCal.timeInMillis
                    )
                    repository.upsertTask(task)
                    if (profile.remindersEnabled) {
                        StudyAlarmScheduler.scheduleTaskReminder(appContext, task.id, task.scheduledAtMillis)
                    }
                }
                _timetableState.value = AsyncResult.Success(suggestions.size)
            } catch (e: TimeoutCancellationException) {
                _timetableState.value = AsyncResult.Error("Timetable AI timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Timetable generation failed", e)
                _timetableState.value = AsyncResult.Error(e.localizedMessage ?: "Failed to build AI schedule.")
            }
        }
    }

    fun generatePerformancePrediction(
        profile: StudentProfile,
        totalStudyMinutes: Int,
        chapters: List<SyllabusChapter>,
        attempts: List<TestAttempt>
    ) {
        val hasEnoughData = totalStudyMinutes >= 15 || attempts.isNotEmpty() || chapters.any { it.completionPercent > 0 }
        if (!hasEnoughData) {
            _predictionState.value = AsyncResult.Error(
                "Log at least 15 minutes of study, mark a chapter's progress, or complete 1 practice test before generating an AI performance estimate."
            )
            return
        }
        viewModelScope.launch {
            _predictionState.value = AsyncResult.Loading
            try {
                val prediction = aiRepository.generatePerformancePrediction(
                    profile,
                    totalStudyMinutes,
                    chapters,
                    attempts
                )
                _predictionState.value = AsyncResult.Success(prediction)
            } catch (e: TimeoutCancellationException) {
                _predictionState.value = AsyncResult.Error("Prediction analysis timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Prediction failed", e)
                _predictionState.value = AsyncResult.Error(e.localizedMessage ?: "Performance analysis failed.")
            }
        }
    }

    override fun onCleared() {
        testTimerJob?.cancel()
        super.onCleared()
    }
}
