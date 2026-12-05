package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ChatMessage
import com.example.data.model.NoteType
import com.example.data.model.StudyLanguage
import com.example.data.model.StudyNote
import com.example.data.model.SubjectType
import com.example.data.repository.AiRepository
import com.example.data.repository.StudyRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "AiTutorVM"

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Success(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

class AiTutorViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val repository = StudyRepository(application.applicationContext)
    private val aiRepository = AiRepository()

    val teacherMessages: StateFlow<List<ChatMessage>> = repository.observeChatMessages("TEACHER")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val doubtMessages: StateFlow<List<ChatMessage>> = repository.observeChatMessages("DOUBT")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _teacherState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val teacherState: StateFlow<AiStreamState> = _teacherState.asStateFlow()

    private val _doubtState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val doubtState: StateFlow<AiStreamState> = _doubtState.asStateFlow()

    private val _photoNotesState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val photoNotesState: StateFlow<AiStreamState> = _photoNotesState.asStateFlow()

    private val _generatedNoteState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val generatedNoteState: StateFlow<AiStreamState> = _generatedNoteState.asStateFlow()

    private val _voiceAnswerState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val voiceAnswerState: StateFlow<AiStreamState> = _voiceAnswerState.asStateFlow()

    fun askTeacher(subject: SubjectType, language: StudyLanguage, question: String) {
        val clean = question.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            val historySnapshot = teacherMessages.value.map { it.isUser to it.text }
            repository.appendChatMessage(
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    mode = "TEACHER",
                    isUser = true,
                    subject = subject,
                    text = clean,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
            _teacherState.value = AiStreamState.Loading
            try {
                var latest = ""
                aiRepository.streamTeacherChat(subject, language, historySnapshot, clean).collect { acc ->
                    latest = acc
                    _teacherState.value = AiStreamState.Streaming(acc)
                }
                if (latest.isNotBlank()) {
                    repository.appendChatMessage(
                        ChatMessage(
                            id = UUID.randomUUID().toString(),
                            mode = "TEACHER",
                            isUser = false,
                            subject = subject,
                            text = latest,
                            createdAtMillis = System.currentTimeMillis()
                        )
                    )
                    _teacherState.value = AiStreamState.Success(latest)
                } else {
                    _teacherState.value = AiStreamState.Error("Gemini returned an empty reply.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Teacher chat timed out", e)
                _teacherState.value = AiStreamState.Error("Request timed out. Please try a shorter question.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Teacher chat failed", e)
                _teacherState.value = AiStreamState.Error(e.localizedMessage ?: "AI Teacher failed to respond.")
            }
        }
    }

    fun clearTeacherChat() {
        viewModelScope.launch {
            repository.clearChat("TEACHER")
            _teacherState.value = AiStreamState.Idle
        }
    }

    fun solveDoubt(
        subject: SubjectType?,
        language: StudyLanguage,
        questionText: String,
        bitmap: Bitmap?,
        imageUriString: String?
    ) {
        if (questionText.isBlank() && bitmap == null) return
        viewModelScope.launch {
            val subj = subject ?: SubjectType.PHYSICS
            val userDisplay = questionText.trim().ifBlank { "[Attached question image]" }
            repository.appendChatMessage(
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    mode = "DOUBT",
                    isUser = true,
                    subject = subj,
                    text = userDisplay,
                    imageUri = imageUriString,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
            _doubtState.value = AiStreamState.Loading
            try {
                var latest = ""
                aiRepository.streamDoubtSolver(subject, language, questionText, bitmap).collect { acc ->
                    latest = acc
                    _doubtState.value = AiStreamState.Streaming(acc)
                }
                if (latest.isNotBlank()) {
                    repository.appendChatMessage(
                        ChatMessage(
                            id = UUID.randomUUID().toString(),
                            mode = "DOUBT",
                            isUser = false,
                            subject = subj,
                            text = latest,
                            createdAtMillis = System.currentTimeMillis()
                        )
                    )
                    _doubtState.value = AiStreamState.Success(latest)
                } else {
                    _doubtState.value = AiStreamState.Error("Unable to extract doubt solution.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Doubt solver timed out", e)
                _doubtState.value = AiStreamState.Error("Doubt solver timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Doubt solver failed", e)
                _doubtState.value = AiStreamState.Error(e.localizedMessage ?: "Doubt solver failed.")
            }
        }
    }

    fun clearDoubtHistory() {
        viewModelScope.launch {
            repository.clearChat("DOUBT")
            _doubtState.value = AiStreamState.Idle
        }
    }

    fun processPhotoToNotes(
        subject: SubjectType,
        language: StudyLanguage,
        outputAction: String,
        bitmap: Bitmap
    ) {
        viewModelScope.launch {
            _photoNotesState.value = AiStreamState.Loading
            try {
                var latest = ""
                aiRepository.streamPhotoToNotes(subject, language, outputAction, bitmap).collect { acc ->
                    latest = acc
                    _photoNotesState.value = AiStreamState.Streaming(acc)
                }
                _photoNotesState.value = if (latest.isNotBlank()) {
                    AiStreamState.Success(latest)
                } else {
                    AiStreamState.Error("Could not extract text from image. Please capture a clearer photo.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Photo to notes timed out", e)
                _photoNotesState.value = AiStreamState.Error("Image analysis timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Photo to notes failed", e)
                _photoNotesState.value = AiStreamState.Error(e.localizedMessage ?: "Photo analysis failed.")
            }
        }
    }

    fun generateStudyNotes(
        subject: SubjectType,
        chapterTitle: String,
        noteType: NoteType,
        language: StudyLanguage
    ) {
        viewModelScope.launch {
            _generatedNoteState.value = AiStreamState.Loading
            try {
                val text = aiRepository.generateStudyNotes(subject, chapterTitle, noteType, language)
                _generatedNoteState.value = AiStreamState.Success(text)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Notes generation timed out", e)
                _generatedNoteState.value = AiStreamState.Error("Notes generation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Notes generation failed", e)
                _generatedNoteState.value = AiStreamState.Error(e.localizedMessage ?: "Failed to generate notes.")
            }
        }
    }

    fun saveStudyNote(
        id: String = "",
        subject: SubjectType,
        chapter: String,
        title: String,
        noteType: NoteType,
        content: String,
        aiGenerated: Boolean
    ) {
        viewModelScope.launch {
            repository.upsertNote(
                StudyNote(
                    id = id.ifBlank { UUID.randomUUID().toString() },
                    subject = subject,
                    chapter = chapter.ifBlank { "General" },
                    title = title.ifBlank { "$chapter • ${noteType.label}" },
                    noteType = noteType,
                    content = content,
                    aiGenerated = aiGenerated,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch { repository.deleteNote(noteId) }
    }

    fun askVoiceAssistant(subject: SubjectType, language: StudyLanguage, spokenOrTypedQuery: String) {
        val clean = spokenOrTypedQuery.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            _voiceAnswerState.value = AiStreamState.Loading
            try {
                var latest = ""
                aiRepository.streamTeacherChat(subject, language, emptyList(), clean).collect { acc ->
                    latest = acc
                    _voiceAnswerState.value = AiStreamState.Streaming(acc)
                }
                _voiceAnswerState.value = if (latest.isNotBlank()) {
                    AiStreamState.Success(latest)
                } else {
                    AiStreamState.Error("No spoken response generated.")
                }
            } catch (e: TimeoutCancellationException) {
                _voiceAnswerState.value = AiStreamState.Error("Voice assistant timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice assistant failed", e)
                _voiceAnswerState.value = AiStreamState.Error(e.localizedMessage ?: "Voice assistant failed.")
            }
        }
    }
}
