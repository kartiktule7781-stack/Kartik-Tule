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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.NotificationEntry
import com.example.data.model.StudentProfile
import com.example.data.model.StudyTask
import com.example.data.model.SubjectType
import com.example.data.model.SyllabusChapter
import com.example.data.model.TaskPriority
import com.example.data.model.TaskType
import com.example.data.model.TestAttempt
import com.example.ui.components.GlassCard
import com.example.ui.components.SubjectChipBadge
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.MathsAmber
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.AsyncResult
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class PlannerSubTab(val label: String) {
    SCHEDULE("Study Planner"),
    NOTIFICATIONS("Reminders Log")
}

enum class PlannerRange(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlannerHubScreen(
    initialTab: PlannerSubTab = PlannerSubTab.SCHEDULE,
    profile: StudentProfile,
    chapters: List<SyllabusChapter>,
    tasks: List<StudyTask>,
    notifications: List<NotificationEntry>,
    testAttempts: List<TestAttempt>,
    timetableState: AsyncResult<Int>,
    onGenerateAiSchedule: (StudentProfile, List<SyllabusChapter>, List<TestAttempt>) -> Unit,
    onAddOrUpdateTask: (String, SubjectType, String, String, Long, Int, TaskPriority, TaskType, Boolean, String) -> Unit,
    onToggleTask: (StudyTask) -> Unit,
    onRescheduleTask: (StudyTask, Long) -> Unit,
    onDeleteTask: (String) -> Unit,
    onMarkNotificationCompleted: (NotificationEntry) -> Unit,
    onClearNotifications: () -> Unit,
    onOpenAlarms: () -> Unit,
    onOpenFocus: () -> Unit
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var range by remember { mutableStateOf(PlannerRange.DAILY) }
    var editingTask by remember { mutableStateOf<StudyTask?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val now = System.currentTimeMillis()
    val rangeEndMillis = remember(range, now) {
        val cal = Calendar.getInstance()
        when (range) {
            PlannerRange.DAILY -> {
                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.timeInMillis
            }
            PlannerRange.WEEKLY -> now + 7L * 86_400_000L
            PlannerRange.MONTHLY -> now + 30L * 86_400_000L
        }
    }

    val filteredTasks = remember(tasks, range, rangeEndMillis) {
        tasks.filter { task ->
            when (range) {
                PlannerRange.DAILY -> task.scheduledAtMillis <= rangeEndMillis || !task.completed
                PlannerRange.WEEKLY -> task.scheduledAtMillis <= rangeEndMillis
                PlannerRange.MONTHLY -> true
            }
        }.sortedWith(compareBy<StudyTask> { it.completed }.thenBy { it.scheduledAtMillis })
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Smart Study Planner", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Max 3-attempt reminders • AI schedule helper",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onOpenFocus,
                    modifier = Modifier.testTag("planner_open_focus_button")
                ) {
                    Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Focus")
                }
                OutlinedButton(
                    onClick = onOpenAlarms,
                    modifier = Modifier.testTag("planner_open_alarms_button")
                ) {
                    Icon(Icons.Filled.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }

        ScrollableTabRow(
            selectedTabIndex = PlannerSubTab.entries.indexOf(activeTab),
            containerColor = Color.Transparent,
            edgePadding = 12.dp
        ) {
            PlannerSubTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    text = {
                        Text(
                            if (tab == PlannerSubTab.NOTIFICATIONS) "${tab.label} (${notifications.size})"
                            else tab.label
                        )
                    },
                    modifier = Modifier.testTag("planner_tab_${tab.name.lowercase()}")
                )
            }
        }

        if (activeTab == PlannerSubTab.SCHEDULE) {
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
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PlannerRange.entries.forEach { r ->
                                    FilterChip(
                                        selected = range == r,
                                        onClick = { range = r },
                                        label = { Text(r.label) },
                                        modifier = Modifier.testTag("planner_range_${r.name.lowercase()}")
                                    )
                                }
                            }
                            Button(
                                onClick = { showCreateDialog = true },
                                modifier = Modifier.testTag("add_task_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Task")
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { onGenerateAiSchedule(profile, chapters, testAttempts) },
                            enabled = timetableState !is AsyncResult.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = LuminousViolet),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_build_schedule_button")
                        ) {
                            if (timetableState is AsyncResult.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Balancing PCMB hours...")
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("AI Build Realistic Timetable (${profile.dailyTargetMinutes / 60}h Goal)")
                            }
                        }
                        when (timetableState) {
                            is AsyncResult.Success -> {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Added ${timetableState.data} balanced study blocks within your ${profile.studyStartHour}:00–${profile.studyEndHour}:00 window.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SuccessGreen
                                )
                            }
                            is AsyncResult.Error -> {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    timetableState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            else -> {}
                        }
                    }
                }

                if (filteredTasks.isEmpty()) {
                    item {
                        GlassCard(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                        ) {
                            Text("No study tasks for this range.", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Tap + Task to schedule a chapter or let Gemini build a realistic timetable above.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(filteredTasks, key = { it.id }) { task ->
                        TaskCardItem(
                            task = task,
                            onToggle = { onToggleTask(task) },
                            onEdit = { editingTask = task },
                            onRescheduleNextHour = {
                                val nextMillis = maxOf(System.currentTimeMillis() + 60 * 60_000L, task.scheduledAtMillis + 60 * 60_000L)
                                onRescheduleTask(task, nextMillis)
                            },
                            onDelete = { onDeleteTask(task.id) }
                        )
                    }
                }
            }
        } else {
            NotificationsHistoryPane(
                notifications = notifications,
                onMarkCompleted = onMarkNotificationCompleted,
                onClearAll = onClearNotifications
            )
        }
    }

    if (showCreateDialog || editingTask != null) {
        TaskEditorDialog(
            existing = editingTask,
            chapters = chapters,
            onDismiss = {
                showCreateDialog = false
                editingTask = null
            },
            onSave = { taskId, subj, chapter, topic, scheduledMillis, mins, prio, type, resetAttempts, title ->
                onAddOrUpdateTask(taskId, subj, chapter, topic, scheduledMillis, mins, prio, type, resetAttempts, title)
                showCreateDialog = false
                editingTask = null
            }
        )
    }
}

@Composable
private fun TaskCardItem(
    task: StudyTask,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onRescheduleNextHour: () -> Unit,
    onDelete: () -> Unit
) {
    val timeLabel = remember(task.scheduledAtMillis) {
        SimpleDateFormat("EEE, dd MMM • hh:mm a", Locale.getDefault()).format(Date(task.scheduledAtMillis))
    }
    GlassCard(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggle,
                modifier = Modifier.testTag("toggle_task_${task.id}")
            ) {
                Icon(
                    imageVector = if (task.completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = if (task.completed) "Completed" else "Mark completed",
                    tint = if (task.completed) SuccessGreen else ElectricBlue
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SubjectChipBadge(task.subject)
                    Text(
                        text = "${task.taskType.label} • ${task.priority.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (task.priority == TaskPriority.HIGH) MathsAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                    fontWeight = FontWeight.SemiBold
                )
                if (task.chapter.isNotBlank()) {
                    Text(
                        text = "${task.chapter}${if (task.topic.isNotBlank()) " — ${task.topic}" else ""}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = ElectricBlue)
                    Text(
                        text = "$timeLabel (${task.durationMinutes}m)",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue
                    )
                    Text(
                        text = if (task.completed) "Done" else "Alerts: ${task.reminderAttemptCount}/3",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (task.reminderAttemptCount >= 3 && !task.completed) MaterialTheme.colorScheme.error else LuminousViolet
                    )
                }
            }
            Column {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit task")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete task")
                }
            }
        }
        if (!task.completed) {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onRescheduleNextHour,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reschedule +1h & Reset 3-Attempt Counter")
            }
        }
    }
}

@Composable
private fun NotificationsHistoryPane(
    notifications: List<NotificationEntry>,
    onMarkCompleted: (NotificationEntry) -> Unit,
    onClearAll: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, tint = ElectricBlue)
                        Text("3-Attempt Smart Reminder Log", style = MaterialTheme.typography.titleLarge)
                    }
                    if (notifications.isNotEmpty()) {
                        IconButton(onClick = onClearAll, modifier = Modifier.testTag("clear_notifications_button")) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear notifications")
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Each pending task triggers at most 3 reminders (scheduled time, +15m, +30m). Dismissing does not mark complete; completing or rescheduling stops/resets alerts cleanly.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (notifications.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                ) {
                    Text(
                        "No delivered reminders or alarm logs yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(notifications, key = { it.id }) { entry ->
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
                        Text(entry.category.label, style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                        Text(
                            text = "Attempt ${entry.attemptNumber}/3 • ${entry.status}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (entry.status == "COMPLETED") SuccessGreen else LuminousViolet
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(entry.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${entry.subject?.displayName ?: "Study"}${if (entry.chapter.isNotBlank()) " • ${entry.chapter}" else ""} • ${entry.scheduledTimeText}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (entry.status != "COMPLETED" && entry.taskId != null) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { onMarkCompleted(entry) }) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Mark Task Completed")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskEditorDialog(
    existing: StudyTask?,
    chapters: List<SyllabusChapter>,
    onDismiss: () -> Unit,
    onSave: (String, SubjectType, String, String, Long, Int, TaskPriority, TaskType, Boolean, String) -> Unit
) {
    var subject by remember { mutableStateOf(existing?.subject ?: SubjectType.PHYSICS) }
    val subjChapters = remember(chapters, subject) { chapters.filter { it.subject == subject } }
    var chapter by remember { mutableStateOf(existing?.chapter ?: subjChapters.firstOrNull()?.title.orEmpty()) }
    var topic by remember { mutableStateOf(existing?.topic.orEmpty()) }
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var durationMins by remember { mutableIntStateOf(existing?.durationMinutes ?: 45) }
    var priority by remember { mutableStateOf(existing?.priority ?: TaskPriority.HIGH) }
    var taskType by remember { mutableStateOf(existing?.taskType ?: TaskType.STUDY) }
    var offsetHours by remember { mutableIntStateOf(1) }
    var resetAttempts by remember { mutableStateOf(existing != null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Schedule Study Task" else "Edit / Reschedule Task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SubjectType.entries.forEach { s ->
                        FilterChip(
                            selected = subject == s,
                            onClick = {
                                subject = s
                                chapter = chapters.firstOrNull { it.subject == s }?.title.orEmpty()
                            },
                            label = { Text(s.shortCode) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Title") },
                    placeholder = { Text("e.g., Rotational Dynamics Numericals") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = chapter,
                    onValueChange = { chapter = it },
                    label = { Text("Chapter") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Topic (Optional)") },
                    singleLine = true
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskType.entries.forEach { t ->
                        FilterChip(selected = taskType == t, onClick = { taskType = t }, label = { Text(t.label) })
                    }
                    TaskPriority.entries.forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.label) })
                    }
                }
                Text("Duration: $durationMins min", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = durationMins.toFloat(),
                    onValueChange = { durationMins = ((it.toInt() / 15) * 15).coerceAtLeast(15) },
                    valueRange = 15f..180f
                )
                Text("Schedule in: +$offsetHours hour(s) from now", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = offsetHours.toFloat(),
                    onValueChange = { offsetHours = it.toInt().coerceIn(0, 72) },
                    valueRange = 0f..24f
                )
                if (existing != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = resetAttempts, onCheckedChange = { resetAttempts = it })
                        Text("Reset 3-attempt reminder counter", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val targetMillis = System.currentTimeMillis() + offsetHours * 3_600_000L + 60_000L
                    onSave(
                        existing?.id.orEmpty(),
                        subject,
                        chapter,
                        topic,
                        targetMillis,
                        durationMins,
                        priority,
                        taskType,
                        resetAttempts,
                        title.ifBlank { "${subject.displayName}: ${chapter.ifBlank { taskType.label }}" }
                    )
                },
                modifier = Modifier.testTag("save_task_dialog_button")
            ) {
                Text("Save Task")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
