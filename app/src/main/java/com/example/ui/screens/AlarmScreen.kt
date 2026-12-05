package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AlarmRepeatMode
import com.example.data.model.AlarmToneOption
import com.example.data.model.StudyAlarm
import com.example.data.model.SubjectType
import com.example.ui.components.GlassCard
import com.example.ui.components.SubjectChipBadge
import com.example.ui.theme.ChemistryEmerald
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuminousViolet
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AlarmScreen(
    alarms: List<StudyAlarm>,
    onSaveAlarm: (String, Int, Int, String, SubjectType?, AlarmRepeatMode, Int, Int, AlarmToneOption, Boolean) -> Unit,
    onToggleAlarm: (StudyAlarm) -> Unit,
    onDeleteAlarm: (String) -> Unit,
    onPreviewTone: (AlarmToneOption, Int) -> Unit
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    var showCreate by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<StudyAlarm?>(null) }

    val digitalTime = remember(nowMillis) {
        SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateLabel = remember(nowMillis) {
        SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(Date(nowMillis))
    }
    val nextActive = remember(alarms) { alarms.firstOrNull { it.enabled } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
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
                    Column {
                        Text("SMART STUDY ALARMS", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                        Text(
                            text = digitalTime,
                            style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFamily)
                        )
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showCreate = true },
                        modifier = Modifier.testTag("add_alarm_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Alarm")
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (nextActive != null) {
                            val h12 = if (nextActive.hour % 12 == 0) 12 else nextActive.hour % 12
                            val amPm = if (nextActive.hour < 12) "AM" else "PM"
                            "Next Alarm: $h12:${String.format(Locale.getDefault(), "%02d", nextActive.minute)} $amPm (${nextActive.label})"
                        } else {
                            "No enabled alarms"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChemistryEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { onPreviewTone(AlarmToneOption.DIGITAL_CHIME, 85) },
                        modifier = Modifier.testTag("preview_default_chime_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Chime")
                    }
                }
            }
        }

        items(alarms, key = { it.id }) { alarm ->
            val h12 = if (alarm.hour % 12 == 0) 12 else alarm.hour % 12
            val amPm = if (alarm.hour < 12) "AM" else "PM"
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
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = String.format(Locale.getDefault(), "%d:%02d %s", h12, alarm.minute, amPm),
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFamily),
                                fontWeight = FontWeight.Bold
                            )
                            alarm.subject?.let { SubjectChipBadge(it) }
                        }
                        Text(alarm.label, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${alarm.repeatMode.label} • Snooze ${alarm.snoozeMinutes}m • ${alarm.tone.label} • Vol ${alarm.volumePercent}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Switch(
                            checked = alarm.enabled,
                            onCheckedChange = { onToggleAlarm(alarm) },
                            modifier = Modifier.testTag("toggle_alarm_${alarm.id}")
                        )
                        Row {
                            IconButton(onClick = { onPreviewTone(alarm.tone, alarm.volumePercent) }) {
                                Icon(Icons.Filled.MusicNote, contentDescription = "Preview alarm tone", tint = LuminousViolet)
                            }
                            IconButton(onClick = { editingAlarm = alarm }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit alarm")
                            }
                            IconButton(onClick = { onDeleteAlarm(alarm.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete alarm")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate || editingAlarm != null) {
        AlarmEditorDialog(
            existing = editingAlarm,
            onDismiss = {
                showCreate = false
                editingAlarm = null
            },
            onPreview = onPreviewTone,
            onSave = { id, h, m, label, subj, repeat, snooze, vol, tone, enabled ->
                onSaveAlarm(id, h, m, label, subj, repeat, snooze, vol, tone, enabled)
                showCreate = false
                editingAlarm = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlarmEditorDialog(
    existing: StudyAlarm?,
    onDismiss: () -> Unit,
    onPreview: (AlarmToneOption, Int) -> Unit,
    onSave: (String, Int, Int, String, SubjectType?, AlarmRepeatMode, Int, Int, AlarmToneOption, Boolean) -> Unit
) {
    var hour by remember { mutableIntStateOf(existing?.hour ?: 6) }
    var minute by remember { mutableIntStateOf(existing?.minute ?: 0) }
    var label by remember { mutableStateOf(existing?.label ?: "Morning Study Session") }
    var subject by remember { mutableStateOf(existing?.subject) }
    var repeatMode by remember { mutableStateOf(existing?.repeatMode ?: AlarmRepeatMode.DAILY) }
    var snoozeMins by remember { mutableIntStateOf(existing?.snoozeMinutes ?: 10) }
    var volumePct by remember { mutableIntStateOf(existing?.volumePercent ?: 85) }
    var tone by remember { mutableStateOf(existing?.tone ?: AlarmToneOption.DIGITAL_CHIME) }

    val h12 = if (hour % 12 == 0) 12 else hour % 12
    val amPm = if (hour < 12) "AM" else "PM"

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Alarm, contentDescription = null, tint = ElectricBlue) },
        title = { Text(if (existing == null) "New Study Alarm" else "Edit Study Alarm") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = String.format(Locale.getDefault(), "%d:%02d %s", h12, minute, amPm),
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = ElectricBlue
                )
                Text("Hour: $hour", style = MaterialTheme.typography.labelLarge)
                Slider(value = hour.toFloat(), onValueChange = { hour = it.toInt().coerceIn(0, 23) }, valueRange = 0f..23f)
                Text("Minute: $minute", style = MaterialTheme.typography.labelLarge)
                Slider(value = minute.toFloat(), onValueChange = { minute = it.toInt().coerceIn(0, 59) }, valueRange = 0f..59f)

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Alarm Label") },
                    singleLine = true
                )

                Text("Subject Tag", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = subject == null, onClick = { subject = null }, label = { Text("General") })
                    SubjectType.entries.forEach { s ->
                        FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s.shortCode) })
                    }
                }

                Text("Repeat & Snooze", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AlarmRepeatMode.entries.forEach { rm ->
                        FilterChip(selected = repeatMode == rm, onClick = { repeatMode = rm }, label = { Text(rm.label) })
                    }
                    listOf(5, 10, 15).forEach { sn ->
                        FilterChip(selected = snoozeMins == sn, onClick = { snoozeMins = sn }, label = { Text("${sn}m") })
                    }
                }

                Text("Tone & Volume ($volumePct%)", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AlarmToneOption.entries.forEach { t ->
                        FilterChip(
                            selected = tone == t,
                            onClick = {
                                tone = t
                                onPreview(t, volumePct)
                            },
                            label = { Text(t.label.substringBefore(" ")) }
                        )
                    }
                }
                Slider(value = volumePct.toFloat(), onValueChange = { volumePct = it.toInt().coerceIn(20, 100) }, valueRange = 20f..100f)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        existing?.id.orEmpty(),
                        hour,
                        minute,
                        label,
                        subject,
                        repeatMode,
                        snoozeMins,
                        volumePct,
                        tone,
                        true
                    )
                },
                modifier = Modifier.testTag("save_alarm_dialog_button")
            ) { Text("Save Alarm") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
