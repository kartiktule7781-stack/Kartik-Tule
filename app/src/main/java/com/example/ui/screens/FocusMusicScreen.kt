package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AudioPlayerState
import com.example.data.model.AudioTrackOption
import com.example.data.model.SubjectType
import com.example.data.model.SyllabusChapter
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.GlassCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.PhysicsCyan
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.FocusSessionState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusMusicScreen(
    focusState: FocusSessionState,
    audioState: AudioPlayerState,
    chapters: List<SyllabusChapter>,
    onConfigureFocus: (SubjectType, String, Int, Int, Boolean) -> Unit,
    onStartFocus: () -> Unit,
    onPauseFocus: () -> Unit,
    onResumeFocus: () -> Unit,
    onStopFocus: () -> Unit,
    onPlayTrack: (AudioTrackOption) -> Unit,
    onPauseAudio: () -> Unit,
    onResumeAudio: () -> Unit,
    onStopAudio: () -> Unit,
    onNextTrack: () -> Unit,
    onSetVolume: (Float) -> Unit,
    onToggleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit
) {
    var selectedSubject by remember { mutableStateOf(focusState.subject) }
    val subjChapters = remember(chapters, selectedSubject) { chapters.filter { it.subject == selectedSubject } }
    var selectedChapter by remember(subjChapters) {
        mutableStateOf(subjChapters.firstOrNull()?.title ?: focusState.chapter)
    }
    var focusMins by remember { mutableIntStateOf(focusState.targetMinutes) }
    var breakMins by remember { mutableIntStateOf(focusState.breakMinutes) }
    var playRainWithFocus by remember { mutableStateOf(focusState.playRainAudio) }

    val minsLeft = focusState.remainingSeconds / 60
    val secsLeft = focusState.remainingSeconds % 60
    val totalFocusSecs = (if (focusState.isBreak) focusState.breakMinutes else focusState.targetMinutes) * 60
    val progress = 1f - (focusState.remainingSeconds.toFloat() / totalFocusSecs.coerceAtLeast(1))

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Focus Study Timer Card
        item {
            GlassCard(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_rain_focus),
                        contentDescription = "Rain + Deep Focus background",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .alpha(0.22f)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (focusState.isBreak) "BREAK INTERVAL" else "FOCUS STUDY SESSION MODE",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (focusState.isBreak) SuccessGreen else PhysicsCyan
                        )
                        Spacer(Modifier.height(10.dp))
                        AnimatedProgressRing(
                            progress = if (focusState.active) progress else 0f,
                            color = if (focusState.isBreak) SuccessGreen else PhysicsCyan,
                            centerTitle = String.format(Locale.getDefault(), "%02d:%02d", minsLeft, secsLeft),
                            centerSubtitle = if (focusState.running) "Focusing" else if (focusState.active) "Paused" else "Ready",
                            size = 154.dp,
                            strokeWidth = 12.dp
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "${focusState.subject.displayName} • ${focusState.chapter}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        focusState.lastCompletedSummary?.let { sum ->
                            Spacer(Modifier.height(6.dp))
                            Text(sum, style = MaterialTheme.typography.bodyMedium, color = SuccessGreen)
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!focusState.active) {
                                Button(
                                    onClick = {
                                        onConfigureFocus(selectedSubject, selectedChapter, focusMins, breakMins, playRainWithFocus)
                                        onStartFocus()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                                    modifier = Modifier.testTag("start_focus_session_button")
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Start Focus")
                                }
                            } else {
                                Button(
                                    onClick = { if (focusState.running) onPauseFocus() else onResumeFocus() },
                                    modifier = Modifier.testTag("pause_resume_focus_button")
                                ) {
                                    Icon(
                                        imageVector = if (focusState.running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = null
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (focusState.running) "Pause" else "Resume")
                                }
                                OutlinedButton(
                                    onClick = onStopFocus,
                                    modifier = Modifier.testTag("stop_focus_button")
                                ) {
                                    Icon(Icons.Filled.Stop, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Finish")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Session Configuration
        if (!focusState.active) {
            item {
                GlassCard(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                ) {
                    Text("Configure Focus Session", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SubjectType.entries.forEach { subj ->
                            FilterChip(
                                selected = selectedSubject == subj,
                                onClick = { selectedSubject = subj },
                                label = { Text(subj.displayName) }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        subjChapters.take(5).forEach { ch ->
                            FilterChip(
                                selected = selectedChapter == ch.title,
                                onClick = { selectedChapter = ch.title },
                                label = { Text("${ch.chapterNumber}. ${ch.title.take(18)}") }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Focus Duration: $focusMins min • Break: $breakMins min", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = focusMins.toFloat(),
                        onValueChange = { focusMins = ((it.toInt() / 5) * 5).coerceIn(5, 180) },
                        valueRange = 15f..120f
                    )
                    Slider(
                        value = breakMins.toFloat(),
                        onValueChange = { breakMins = it.toInt().coerceIn(3, 30) },
                        valueRange = 3f..30f
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Auto-play Rain + Deep Focus audio", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = playRainWithFocus, onCheckedChange = { playRainWithFocus = it })
                    }
                }
            }
        }

        // Study Music Player Card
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = if (audioState.isPlaying) PhysicsCyan else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column {
                            Text(audioState.currentTrack.title, style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = when {
                                    audioState.errorMessage != null -> audioState.errorMessage!!
                                    audioState.isPlaying -> "Playing • ${audioState.currentTrack.category}"
                                    audioState.isPaused -> "Paused • ${audioState.currentTrack.category}"
                                    else -> "Ready • Default: RAIN + DEEP FOCUS"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (audioState.isPlaying) PhysicsCyan else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = String.format(
                            Locale.getDefault(),
                            "%02d:%02d",
                            audioState.elapsedSeconds / 60,
                            audioState.elapsedSeconds % 60
                        ),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily)
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleShuffle) {
                        Icon(
                            Icons.Filled.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (audioState.isShuffle) ElectricBlue else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            when {
                                audioState.isPlaying -> onPauseAudio()
                                audioState.isPaused -> onResumeAudio()
                                else -> onPlayTrack(audioState.currentTrack)
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("music_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (audioState.isPlaying) "Pause Audio" else "Play Audio"
                        )
                    }
                    IconButton(
                        onClick = onStopAudio,
                        modifier = Modifier.testTag("music_stop_button")
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = "Stop Audio")
                    }
                    IconButton(onClick = onNextTrack) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Next Track")
                    }
                    IconButton(onClick = onToggleRepeat) {
                        Icon(
                            Icons.Filled.Repeat,
                            contentDescription = "Repeat",
                            tint = if (audioState.isRepeat) LuminousViolet else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Volume", modifier = Modifier.size(18.dp))
                    Slider(
                        value = audioState.volume,
                        onValueChange = onSetVolume,
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f)
                    )
                    Text("${(audioState.volume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // 7 Built-in Audio Categories
        items(AudioTrackOption.entries, key = { it.name }) { track ->
            val selected = audioState.currentTrack == track
            Surface(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onPlayTrack(track) }
                    .testTag("audio_track_${track.name.lowercase()}"),
                shape = RoundedCornerShape(16.dp),
                color = if (selected) ElectricBlue.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (selected) ElectricBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${track.category} • ${track.subtitle}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                Brush.linearGradient(listOf(ElectricBlue, LuminousViolet)),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selected && audioState.isPlaying) Icons.Filled.GraphicEq else Icons.Filled.PlayArrow,
                            contentDescription = "Play ${track.title}",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
