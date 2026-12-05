package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.model.ChatMessage
import com.example.data.model.NoteType
import com.example.data.model.StudyLanguage
import com.example.data.model.StudyNote
import com.example.data.model.SubjectType
import com.example.data.model.SyllabusChapter
import com.example.ui.components.GlassCard
import com.example.ui.components.SubjectChipBadge
import com.example.ui.components.accentColor
import com.example.ui.theme.CardBorder
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LuminousViolet
import com.example.ui.viewmodel.AiStreamState
import java.io.File
import java.util.Locale

enum class AiHubMode(val label: String) {
    TEACHER("AI Teacher"),
    DOUBT("Doubt Solver"),
    PHOTO_NOTES("Photo to Notes"),
    VOICE("Voice AI"),
    NOTES("Notes & Cards")
}

@Composable
fun AiTutorHubScreen(
    initialMode: AiHubMode,
    initialSubject: SubjectType,
    initialTopicPrompt: String,
    language: StudyLanguage,
    onLanguageChange: (StudyLanguage) -> Unit,
    teacherMessages: List<ChatMessage>,
    teacherState: AiStreamState,
    doubtMessages: List<ChatMessage>,
    doubtState: AiStreamState,
    photoNotesState: AiStreamState,
    generatedNoteState: AiStreamState,
    voiceAnswerState: AiStreamState,
    chapters: List<SyllabusChapter>,
    savedNotes: List<StudyNote>,
    onAskTeacher: (SubjectType, StudyLanguage, String) -> Unit,
    onClearTeacher: () -> Unit,
    onSolveDoubt: (SubjectType?, StudyLanguage, String, Bitmap?, String?) -> Unit,
    onClearDoubts: () -> Unit,
    onProcessPhotoToNotes: (SubjectType, StudyLanguage, String, Bitmap) -> Unit,
    onGenerateNotes: (SubjectType, String, NoteType, StudyLanguage) -> Unit,
    onSaveNote: (String, SubjectType, String, String, NoteType, String, Boolean) -> Unit,
    onDeleteNote: (String) -> Unit,
    onAskVoice: (SubjectType, StudyLanguage, String) -> Unit
) {
    var activeMode by remember(initialMode) { mutableStateOf(initialMode) }
    var selectedSubject by remember(initialSubject) { mutableStateOf(initialSubject) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header + Language Pill
        Row(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Gemini AI Tutor", style = MaterialTheme.typography.headlineMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StudyLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = language == lang,
                        onClick = { onLanguageChange(lang) },
                        label = { Text(if (lang == StudyLanguage.MARATHI) "मराठी" else "EN") },
                        modifier = Modifier.testTag("ai_lang_${lang.name.lowercase()}")
                    )
                }
            }
        }

        ScrollableTabRow(
            selectedTabIndex = AiHubMode.entries.indexOf(activeMode),
            edgePadding = 12.dp,
            containerColor = Color.Transparent
        ) {
            AiHubMode.entries.forEach { mode ->
                Tab(
                    selected = activeMode == mode,
                    onClick = { activeMode = mode },
                    text = { Text(mode.label) },
                    modifier = Modifier.testTag("ai_tab_${mode.name.lowercase()}")
                )
            }
        }

        when (activeMode) {
            AiHubMode.TEACHER -> AiTeacherPane(
                subject = selectedSubject,
                onSubjectChange = { selectedSubject = it },
                initialPrompt = initialTopicPrompt,
                language = language,
                messages = teacherMessages,
                streamState = teacherState,
                onAsk = onAskTeacher,
                onClear = onClearTeacher
            )

            AiHubMode.DOUBT -> DoubtSolverPane(
                subject = selectedSubject,
                onSubjectChange = { selectedSubject = it },
                language = language,
                messages = doubtMessages,
                streamState = doubtState,
                onSolve = onSolveDoubt,
                onClear = onClearDoubts
            )

            AiHubMode.PHOTO_NOTES -> PhotoToNotesPane(
                subject = selectedSubject,
                onSubjectChange = { selectedSubject = it },
                language = language,
                streamState = photoNotesState,
                onAnalyze = onProcessPhotoToNotes,
                onSaveAsNote = { subj, content ->
                    onSaveNote("", subj, "Textbook Capture", "Photo-to-Notes ($subj)", NoteType.PHOTO_NOTES, content, true)
                }
            )

            AiHubMode.VOICE -> VoiceAssistantPane(
                subject = selectedSubject,
                onSubjectChange = { selectedSubject = it },
                language = language,
                streamState = voiceAnswerState,
                onAskVoice = onAskVoice
            )

            AiHubMode.NOTES -> NotesLibraryScreen(
                initialSubject = selectedSubject,
                language = language,
                chapters = chapters,
                savedNotes = savedNotes,
                generatedNoteState = generatedNoteState,
                onGenerateNotes = onGenerateNotes,
                onSaveNote = onSaveNote,
                onDeleteNote = onDeleteNote
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiTeacherPane(
    subject: SubjectType,
    onSubjectChange: (SubjectType) -> Unit,
    initialPrompt: String,
    language: StudyLanguage,
    messages: List<ChatMessage>,
    streamState: AiStreamState,
    onAsk: (SubjectType, StudyLanguage, String) -> Unit,
    onClear: () -> Unit
) {
    var input by remember(initialPrompt) {
        mutableStateOf(
            if (initialPrompt.isNotBlank()) "Explain $initialPrompt step by step with key formulas and revision points." else ""
        )
    }

    Column(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                SubjectType.entries.forEach { s ->
                    FilterChip(
                        selected = subject == s,
                        onClick = { onSubjectChange(s) },
                        label = { Text(s.shortCode) }
                    )
                }
            }
            if (messages.isNotEmpty()) {
                IconButton(onClick = onClear) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear chat")
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && streamState is AiStreamState.Idle) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ElectricBlue)
                            Text("HSC ${subject.displayName} AI Teacher", style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Ask concepts, derivations, numericals, or definitions in English or Marathi. Powered by Gemini.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        val starters = when (subject) {
                            SubjectType.PHYSICS -> listOf("Explain Rotational Dynamics banking of roads", "Solve a numerical on Carnot engine efficiency")
                            SubjectType.CHEMISTRY -> listOf("Explain Nernst equation with example", "Difference between SN1 and SN2 reactions")
                            SubjectType.MATHEMATICS -> listOf("Explain Integration by parts with LIATE rule", "Solve matrix inversion method steps")
                            SubjectType.BIOLOGY -> listOf("Explain double fertilization in angiosperms", "Summarize Lac Operon model for HSC")
                        }
                        starters.forEach { prompt ->
                            OutlinedButton(
                                onClick = { onAsk(subject, language, prompt) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                            ) {
                                Text(prompt)
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                ChatBubble(isUser = msg.isUser, subject = msg.subject, text = msg.text)
            }

            if (streamState is AiStreamState.Loading) {
                item {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("Thinking like your HSC teacher...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else if (streamState is AiStreamState.Streaming) {
                item {
                    ChatBubble(isUser = false, subject = subject, text = streamState.text)
                }
            } else if (streamState is AiStreamState.Error) {
                item {
                    GlassCard(borderColor = MaterialTheme.colorScheme.error) {
                        Text(streamState.message, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(if (language == StudyLanguage.MARATHI) "मराठी किंवा English मध्ये विचारा..." else "Ask ${subject.displayName} question...") },
                maxLines = 3,
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_teacher_input")
            )
            Button(
                onClick = {
                    val q = input
                    input = ""
                    onAsk(subject, language, q)
                },
                enabled = input.isNotBlank() && streamState !is AiStreamState.Loading && streamState !is AiStreamState.Streaming,
                modifier = Modifier
                    .height(54.dp)
                    .testTag("ai_teacher_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
            }
        }
    }
}

@Composable
private fun ChatBubble(isUser: Boolean, subject: SubjectType, text: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (isUser) ElectricBlue.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.widthIn(max = 560.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!isUser) SubjectChipBadge(subject)
                Text(text = text, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DoubtSolverPane(
    subject: SubjectType,
    onSubjectChange: (SubjectType) -> Unit,
    language: StudyLanguage,
    messages: List<ChatMessage>,
    streamState: AiStreamState,
    onSolve: (SubjectType?, StudyLanguage, String, Bitmap?, String?) -> Unit,
    onClear: () -> Unit
) {
    val context = LocalContext.current
    var doubtText by remember { mutableStateOf("") }
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pickedUri by remember { mutableStateOf<String?>(null) }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri.toString()
            pickedBitmap = decodeBitmapFromUri(context, uri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = cameraUri
        if (ok && uri != null) {
            pickedUri = uri.toString()
            pickedBitmap = decodeBitmapFromUri(context, uri)
        }
    }

    val camPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createTempCameraUri(context)
            cameraUri = uri
            cameraLauncher.launch(uri)
        }
    }

    Column(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                SubjectType.entries.forEach { s ->
                    FilterChip(
                        selected = subject == s,
                        onClick = { onSubjectChange(s) },
                        label = { Text(s.shortCode) }
                    )
                }
            }
            if (messages.isNotEmpty()) {
                IconButton(onClick = onClear) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear doubts")
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && streamState is AiStreamState.Idle) {
                item {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Psychology, contentDescription = null, tint = LuminousViolet)
                            Text("Step-by-Step Doubt Solver", style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Type a numerical/conceptual doubt or attach a question photo. Gemini identifies the subject, shows formulas, solves step-by-step, and gives practice questions.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            items(messages, key = { it.id }) { msg ->
                ChatBubble(isUser = msg.isUser, subject = msg.subject, text = msg.text)
            }
            if (streamState is AiStreamState.Loading) {
                item {
                    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("Solving step-by-step...")
                    }
                }
            } else if (streamState is AiStreamState.Streaming) {
                item { ChatBubble(isUser = false, subject = subject, text = streamState.text) }
            } else if (streamState is AiStreamState.Error) {
                item {
                    GlassCard(borderColor = MaterialTheme.colorScheme.error) {
                        Text(streamState.message, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        pickedBitmap?.let { bmp ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Attached question photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Text("Question image ready", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = { pickedBitmap = null; pickedUri = null }) { Text("Remove") }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.testTag("doubt_pick_photo")
            ) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = "Pick Photo")
            }
            IconButton(
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        val uri = createTempCameraUri(context)
                        cameraUri = uri
                        cameraLauncher.launch(uri)
                    } else {
                        camPermLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                modifier = Modifier.testTag("doubt_camera_button")
            ) {
                Icon(Icons.Filled.CameraAlt, contentDescription = "Capture Question")
            }
            OutlinedTextField(
                value = doubtText,
                onValueChange = { doubtText = it },
                placeholder = { Text("Type doubt or leave blank for photo...") },
                maxLines = 3,
                modifier = Modifier
                    .weight(1f)
                    .testTag("doubt_text_input")
            )
            Button(
                onClick = {
                    val q = doubtText
                    val b = pickedBitmap
                    val u = pickedUri
                    doubtText = ""
                    pickedBitmap = null
                    pickedUri = null
                    onSolve(subject, language, q, b, u)
                },
                enabled = (doubtText.isNotBlank() || pickedBitmap != null) &&
                    streamState !is AiStreamState.Loading && streamState !is AiStreamState.Streaming,
                modifier = Modifier
                    .height(54.dp)
                    .testTag("doubt_solve_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Solve Doubt")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhotoToNotesPane(
    subject: SubjectType,
    onSubjectChange: (SubjectType) -> Unit,
    language: StudyLanguage,
    streamState: AiStreamState,
    onAnalyze: (SubjectType, StudyLanguage, String, Bitmap) -> Unit,
    onSaveAsNote: (SubjectType, String) -> Unit
) {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    var actionMode by remember { mutableStateOf("Extract Text, Summary, Revision Points & 3 MCQs") }
    var savedBanner by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            bitmap = decodeBitmapFromUri(context, uri)
            savedBanner = false
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        val u = cameraUri
        if (ok && u != null) {
            bitmap = decodeBitmapFromUri(context, u)
            savedBanner = false
        }
    }

    val camPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val u = createTempCameraUri(context)
            cameraUri = u
            cameraLauncher.launch(u)
        }
    }

    Column(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassCard {
            Text("Photo to Notes (Textbook & Handwritten)", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            Text(
                "Capture or upload a textbook page or handwritten notes. Gemini extracts text, preserves formulas & diagrams, and turns it into structured study notes.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SubjectType.entries.forEach { s ->
                    FilterChip(
                        selected = subject == s,
                        onClick = { onSubjectChange(s) },
                        label = { Text(s.displayName) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "Extract Text, Summary, Revision Points & 3 MCQs",
                    "Extract Formulas & Definitions Only",
                    "Explain Difficult Concepts Simply"
                ).forEach { opt ->
                    FilterChip(
                        selected = actionMode == opt,
                        onClick = { actionMode = opt },
                        label = { Text(opt.substringBefore(",")) }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f).testTag("photo_notes_gallery")
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Upload Image")
                }
                OutlinedButton(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            val u = createTempCameraUri(context)
                            cameraUri = u
                            cameraLauncher.launch(u)
                        } else {
                            camPermLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("photo_notes_camera")
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Camera")
                }
            }
            bitmap?.let { bmp ->
                Spacer(Modifier.height(12.dp))
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Selected textbook image",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        savedBanner = false
                        onAnalyze(subject, language, actionMode, bmp)
                    },
                    enabled = streamState !is AiStreamState.Loading && streamState !is AiStreamState.Streaming,
                    modifier = Modifier.fillMaxWidth().testTag("photo_notes_analyze_button")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Extract & Generate Notes")
                }
            }
        }

        when (streamState) {
            is AiStreamState.Loading -> GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    Text("Reading equations, text, and diagrams...")
                }
            }
            is AiStreamState.Streaming -> GlassCard {
                Text(streamState.text, style = MaterialTheme.typography.bodyLarge)
            }
            is AiStreamState.Success -> GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Extracted Study Notes", style = MaterialTheme.typography.titleLarge)
                    Button(
                        onClick = {
                            onSaveAsNote(subject, streamState.text)
                            savedBanner = true
                        },
                        enabled = !savedBanner
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (savedBanner) "Saved!" else "Save Note")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(streamState.text, style = MaterialTheme.typography.bodyLarge)
            }
            is AiStreamState.Error -> GlassCard(borderColor = MaterialTheme.colorScheme.error) {
                Text(streamState.message, color = MaterialTheme.colorScheme.error)
            }
            AiStreamState.Idle -> {}
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VoiceAssistantPane(
    subject: SubjectType,
    onSubjectChange: (SubjectType) -> Unit,
    language: StudyLanguage,
    streamState: AiStreamState,
    onAskVoice: (SubjectType, StudyLanguage, String) -> Unit
) {
    val context = LocalContext.current
    var transcript by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var speechStatus by remember { mutableStateOf<String?>(null) }

    val speechAvailable = remember { SpeechRecognizer.isRecognitionAvailable(context) }
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context.applicationContext) { status ->
            ttsReady = (status == TextToSpeech.SUCCESS)
        }
        instance
    }

    val recognizer = remember {
        if (speechAvailable) SpeechRecognizer.createSpeechRecognizer(context.applicationContext) else null
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                recognizer?.destroy()
                tts.stop()
                tts.shutdown()
            } catch (_: Exception) {
            }
        }
    }

    fun startListening() {
        if (recognizer == null) {
            speechStatus = "Speech recognition service unavailable on this device. Use the text input below."
            return
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListening = true; speechStatus = "Listening..." }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) {
                isListening = false
                speechStatus = "Could not hear clearly (code $error). Try again or type below."
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (text.isNotBlank()) {
                    transcript = text
                    speechStatus = null
                    onAskVoice(subject, language, text)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.bcp47)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Ask TULE STUDY AI")
        }
        recognizer.startListening(intent)
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startListening()
        else speechStatus = "Microphone permission denied. Type your question below."
    }

    fun speakAnswer(text: String) {
        if (!ttsReady) {
            speechStatus = "Text-to-Speech unavailable on this device."
            return
        }
        tts.language = Locale.forLanguageTag(language.bcp47)
        tts.speak(text.take(3500), TextToSpeech.QUEUE_FLUSH, null, "tule_tts_${System.currentTimeMillis()}")
        isSpeaking = true
    }

    Column(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("AI Voice Assistant (${language.label})", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            Text(
                "Tap the mic to ask in English or Marathi, or type if speech services are unavailable.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SubjectType.entries.forEach { s ->
                    FilterChip(
                        selected = subject == s,
                        onClick = { onSubjectChange(s) },
                        label = { Text(s.shortCode) }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Button(
                    onClick = {
                        if (isListening) {
                            recognizer?.stopListening()
                            isListening = false
                        } else {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (granted) startListening()
                            else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isListening) MaterialTheme.colorScheme.error else ElectricBlue
                    ),
                    modifier = Modifier
                        .size(84.dp)
                        .testTag("voice_mic_button")
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = "Voice Microphone",
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            speechStatus?.let { msg ->
                Spacer(Modifier.height(10.dp))
                Text(msg, style = MaterialTheme.typography.bodyMedium, color = LuminousViolet)
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = transcript,
                    onValueChange = { transcript = it },
                    label = { Text("Voice / Text Fallback Question") },
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { onAskVoice(subject, language, transcript) },
                    enabled = transcript.isNotBlank() && streamState !is AiStreamState.Loading
                ) {
                    Text("Ask")
                }
            }
        }

        val answerText = when (streamState) {
            is AiStreamState.Streaming -> streamState.text
            is AiStreamState.Success -> streamState.text
            else -> ""
        }

        if (streamState is AiStreamState.Loading) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    Text("Preparing spoken explanation...")
                }
            }
        } else if (answerText.isNotBlank()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(onClick = { speakAnswer(answerText) }, modifier = Modifier.testTag("voice_speak_button")) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Read Aloud")
                    }
                    OutlinedButton(onClick = { tts.stop(); isSpeaking = false }) {
                        Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Stop")
                    }
                    OutlinedButton(onClick = { speakAnswer(answerText) }) {
                        Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(answerText, style = MaterialTheme.typography.bodyLarge)
            }
        } else if (streamState is AiStreamState.Error) {
            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = MaterialTheme.colorScheme.error) {
                Text(streamState.message, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

private fun decodeBitmapFromUri(context: android.content.Context, uri: Uri): Bitmap? {
    return try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        }
    } catch (_: Exception) {
        null
    }
}

private fun createTempCameraUri(context: android.content.Context): Uri {
    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
    val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
