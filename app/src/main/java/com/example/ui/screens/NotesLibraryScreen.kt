package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.NoteType
import com.example.data.model.StudyLanguage
import com.example.data.model.StudyNote
import com.example.data.model.SubjectType
import com.example.data.model.SyllabusChapter
import com.example.ui.components.GlassCard
import com.example.ui.components.SubjectChipBadge
import com.example.ui.theme.ElectricBlue
import com.example.ui.viewmodel.AiStreamState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotesLibraryScreen(
    initialSubject: SubjectType,
    language: StudyLanguage,
    chapters: List<SyllabusChapter>,
    savedNotes: List<StudyNote>,
    generatedNoteState: AiStreamState,
    onGenerateNotes: (SubjectType, String, NoteType, StudyLanguage) -> Unit,
    onSaveNote: (String, SubjectType, String, String, NoteType, String, Boolean) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    val context = LocalContext.current
    var subject by remember(initialSubject) { mutableStateOf(initialSubject) }
    val subjectChapters = remember(chapters, subject) { chapters.filter { it.subject == subject } }
    var selectedChapter by remember(subjectChapters) {
        mutableStateOf(subjectChapters.firstOrNull()?.title ?: "General")
    }
    var selectedNoteType by remember { mutableStateOf(NoteType.SHORT) }
    var searchQuery by remember { mutableStateOf("") }
    var editingNote by remember { mutableStateOf<StudyNote?>(null) }
    var showCreateManual by remember { mutableStateOf(false) }

    val filteredNotes = remember(savedNotes, searchQuery, subject) {
        savedNotes.filter { note ->
            (searchQuery.isBlank() ||
                note.title.contains(searchQuery, ignoreCase = true) ||
                note.chapter.contains(searchQuery, ignoreCase = true) ||
                note.content.contains(searchQuery, ignoreCase = true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // AI Study Notes Generator Card
        item {
            GlassCard(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("AI Study Notes & Flashcards", style = MaterialTheme.typography.titleLarge)
                    OutlinedButton(onClick = { showCreateManual = true }) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Write")
                    }
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SubjectType.entries.forEach { s ->
                        FilterChip(
                            selected = subject == s,
                            onClick = { subject = s },
                            label = { Text(s.shortCode) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Chapter", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    subjectChapters.take(6).forEach { ch ->
                        FilterChip(
                            selected = selectedChapter == ch.title,
                            onClick = { selectedChapter = ch.title },
                            label = { Text("${ch.chapterNumber}. ${ch.title.take(20)}") }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Note Format", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        NoteType.SHORT,
                        NoteType.DETAILED,
                        NoteType.SUMMARY,
                        NoteType.FORMULAS,
                        NoteType.FLASHCARDS
                    ).forEach { nt ->
                        FilterChip(
                            selected = selectedNoteType == nt,
                            onClick = { selectedNoteType = nt },
                            label = { Text(nt.label) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onGenerateNotes(subject, selectedChapter, selectedNoteType, language) },
                    enabled = generatedNoteState !is AiStreamState.Loading,
                    modifier = Modifier.fillMaxWidth().testTag("generate_ai_notes_button")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Generate ${selectedNoteType.label}")
                }
            }
        }

        when (generatedNoteState) {
            is AiStreamState.Loading -> item {
                GlassCard(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        Text("Creating ${selectedNoteType.label} for $selectedChapter...")
                    }
                }
            }
            is AiStreamState.Success -> item {
                GlassCard(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("AI Preview • $selectedChapter", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "AI-generated study aid (not official board notes)",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricBlue
                            )
                        }
                        Button(onClick = {
                            onSaveNote(
                                "",
                                subject,
                                selectedChapter,
                                "$selectedChapter • ${selectedNoteType.label}",
                                selectedNoteType,
                                generatedNoteState.text,
                                true
                            )
                        }) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(generatedNoteState.text, style = MaterialTheme.typography.bodyMedium)
                }
            }
            is AiStreamState.Error -> item {
                GlassCard(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(), borderColor = MaterialTheme.colorScheme.error) {
                    Text(generatedNoteState.message, color = MaterialTheme.colorScheme.error)
                }
            }
            else -> {}
        }

        // Saved Notes Search & List
        item {
            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Text("Saved Notes Library (${filteredNotes.size})", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search saved notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (filteredNotes.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    Text(
                        "No saved notes yet. Generate AI notes above or tap Write to create your own.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filteredNotes, key = { it.id }) { note ->
                GlassCard(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SubjectChipBadge(note.subject)
                            Text(note.noteType.label, style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                        }
                        Row {
                            IconButton(onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, note.title)
                                    putExtra(Intent.EXTRA_TEXT, "${note.title}\n\n${note.content}")
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Export Study Note"))
                            }) {
                                Icon(Icons.Filled.Share, contentDescription = "Export Note")
                            }
                            IconButton(onClick = { editingNote = note }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit Note")
                            }
                            IconButton(onClick = { onDeleteNote(note.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete Note")
                            }
                        }
                    }
                    Text(note.title, style = MaterialTheme.typography.titleMedium)
                    if (note.aiGenerated) {
                        Text(
                            "AI-Generated Practice Note",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        note.content.take(360) + if (note.content.length > 360) "..." else "",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }

    editingNote?.let { note ->
        var title by remember(note) { mutableStateOf(note.title) }
        var body by remember(note) { mutableStateOf(note.content) }
        AlertDialog(
            onDismissRequest = { editingNote = null },
            title = { Text("Edit Study Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Content") },
                        minLines = 5,
                        maxLines = 10
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveNote(note.id, note.subject, note.chapter, title, note.noteType, body, note.aiGenerated)
                    editingNote = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingNote = null }) { Text("Cancel") }
            }
        )
    }

    if (showCreateManual) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateManual = false },
            title = { Text("New ${subject.displayName} Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Note Title") })
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Study Content / Formulas") },
                        minLines = 4,
                        maxLines = 8
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank() && body.isNotBlank()) {
                        onSaveNote("", subject, selectedChapter, title, NoteType.USER, body, false)
                        showCreateManual = false
                    }
                }) { Text("Save Note") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateManual = false }) { Text("Cancel") }
            }
        )
    }
}
