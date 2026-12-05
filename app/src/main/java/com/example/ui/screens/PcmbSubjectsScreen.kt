package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.SubjectType
import com.example.data.model.SyllabusChapter
import com.example.ui.components.GlassCard
import com.example.ui.components.accentColor
import com.example.ui.theme.ElectricBlue

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PcmbSubjectsScreen(
    initialSubject: SubjectType,
    chapters: List<SyllabusChapter>,
    onUpdateChapter: (SyllabusChapter) -> Unit,
    onAddCustomChapter: (SubjectType, String, String, String) -> Unit,
    onDeleteCustomChapter: (String) -> Unit,
    onAskAiTeacher: (SubjectType, String) -> Unit,
    onGenerateNotes: (SubjectType, String) -> Unit,
    onPracticeMcq: (SubjectType, String) -> Unit
) {
    var selectedSubject by remember(initialSubject) { mutableStateOf(initialSubject) }
    var searchQuery by remember { mutableStateOf("") }
    var expandedChapterId by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filteredChapters = remember(chapters, selectedSubject, searchQuery) {
        chapters.filter {
            it.subject == selectedSubject && (searchQuery.isBlank() ||
                it.title.contains(searchQuery, ignoreCase = true) ||
                it.keyTopics.any { t -> t.contains(searchQuery, ignoreCase = true) })
        }
    }

    val subjectAvg = remember(filteredChapters) {
        if (filteredChapters.isEmpty()) 0 else filteredChapters.map { it.completionPercent }.average().toInt()
    }
    val totalRevisions = remember(filteredChapters) { filteredChapters.sumOf { it.revisionCount } }
    val accent = selectedSubject.accentColor()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("HSC Class 12 PCMB Syllabus", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Maharashtra State Board • Editable Syllabus",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("add_custom_chapter_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Ch.")
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SubjectType.entries.forEach { subj ->
                        val c = subj.accentColor()
                        FilterChip(
                            selected = selectedSubject == subj,
                            onClick = { selectedSubject = subj },
                            label = { Text(subj.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = c.copy(alpha = 0.22f),
                                selectedLabelColor = c
                            ),
                            modifier = Modifier.testTag("subject_chip_${subj.name.lowercase()}")
                        )
                    }
                }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${selectedSubject.displayName} (${selectedSubject.marathiName})", style = MaterialTheme.typography.titleLarge)
                        Text("$subjectAvg% Mastered", style = MaterialTheme.typography.labelLarge, color = accent)
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { subjectAvg / 100f },
                        color = accent,
                        trackColor = accent.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${filteredChapters.size} Chapters • $totalRevisions Total Revisions Logged",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search ${selectedSubject.displayName} chapters or topics") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        items(filteredChapters, key = { it.id }) { chapter ->
            val isExpanded = expandedChapterId == chapter.id
            GlassCard(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                onClick = { expandedChapterId = if (isExpanded) null else chapter.id }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${chapter.partLabel} • Ch. ${chapter.chapterNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                        Text(
                            text = chapter.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${chapter.completionPercent}%", style = MaterialTheme.typography.labelLarge, color = accent)
                        Icon(
                            imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Expand chapter"
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { chapter.completionPercent / 100f },
                    color = accent,
                    trackColor = accent.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                )

                AnimatedVisibility(visible = isExpanded) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (chapter.keyTopics.isNotEmpty()) {
                            Text("Key Topics:", style = MaterialTheme.typography.labelLarge)
                            Text(
                                chapter.keyTopics.joinToString(" • "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (chapter.keyHighlights.isNotBlank()) {
                            val label = when (chapter.subject) {
                                SubjectType.CHEMISTRY -> "Key Reactions & Concepts:"
                                SubjectType.BIOLOGY -> "Key Diagrams & Concepts:"
                                else -> "Key Formulas & Theorems:"
                            }
                            Text(label, style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                            Text(chapter.keyHighlights, style = MaterialTheme.typography.bodyMedium)
                        }

                        Text("Completion: ${chapter.completionPercent}%", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = chapter.completionPercent.toFloat(),
                            onValueChange = { newVal ->
                                onUpdateChapter(chapter.copy(completionPercent = ((newVal.toInt() / 5) * 5)))
                            },
                            valueRange = 0f..100f
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Revisions: ${chapter.revisionCount}", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        onUpdateChapter(chapter.copy(revisionCount = chapter.revisionCount + 1))
                                    }
                                ) {
                                    Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("+1 Revision")
                                }
                                if (chapter.customAdded) {
                                    IconButton(onClick = { onDeleteCustomChapter(chapter.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete custom chapter")
                                    }
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(onClick = { onAskAiTeacher(chapter.subject, chapter.title) }) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Teach Me")
                            }
                            OutlinedButton(onClick = { onGenerateNotes(chapter.subject, chapter.title) }) {
                                Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("AI Notes")
                            }
                            OutlinedButton(onClick = { onPracticeMcq(chapter.subject, chapter.title) }) {
                                Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("MCQs")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var newTitle by remember { mutableStateOf("") }
        var newPart by remember { mutableStateOf("Maharashtra HSC Update") }
        var newTopics by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add ${selectedSubject.displayName} Chapter") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("Chapter Title") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newPart,
                        onValueChange = { newPart = it },
                        label = { Text("Section / Part") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newTopics,
                        onValueChange = { newTopics = it },
                        label = { Text("Topics (comma separated)") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newTitle.isNotBlank()) {
                            onAddCustomChapter(selectedSubject, newTitle, newPart, newTopics)
                            showAddDialog = false
                        }
                    }
                ) { Text("Save Chapter") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}
