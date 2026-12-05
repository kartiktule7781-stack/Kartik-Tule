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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AudioPlayerState
import com.example.data.model.NotificationEntry
import com.example.data.model.StudentProfile
import com.example.data.model.StudyAlarm
import com.example.data.model.StudySessionLog
import com.example.data.model.StudyTask
import com.example.data.model.SubjectType
import com.example.data.model.SyllabusChapter
import com.example.data.model.TaskType
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.GlassCard
import com.example.ui.components.SubjectChipBadge
import com.example.ui.components.WeeklyStudyBarChart
import com.example.ui.components.accentColor
import com.example.ui.theme.ChemistryEmerald
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.MathsAmber
import com.example.ui.theme.PhysicsCyan
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeDashboardScreen(
    profile: StudentProfile,
    chapters: List<SyllabusChapter>,
    tasks: List<StudyTask>,
    alarms: List<StudyAlarm>,
    studyLogs: List<StudySessionLog>,
    notifications: List<NotificationEntry>,
    audioState: AudioPlayerState,
    onOpenAiTeacher: () -> Unit,
    onOpenDoubtSolver: () -> Unit,
    onOpenAlarms: () -> Unit,
    onOpenFocusSession: () -> Unit,
    onOpenSubjects: (SubjectType) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMockTests: () -> Unit
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    val dateStr = remember(nowMillis) {
        SimpleDateFormat("EEE, dd MMM • hh:mm a", Locale.getDefault()).format(Date(nowMillis))
    }

    val todayStart = remember(nowMillis) {
        Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val todayStudyMins = remember(studyLogs, todayStart) {
        studyLogs.filter { it.createdAtMillis >= todayStart }.sumOf { it.minutesStudied }
    }
    val completedTasksCount = remember(tasks) { tasks.count { it.completed } }
    val pendingTasks = remember(tasks) { tasks.filter { !it.completed }.sortedBy { it.scheduledAtMillis } }
    val nextSession = pendingTasks.firstOrNull()
    val upcomingTests = pendingTasks.filter { it.taskType == TaskType.TEST }
    val nextAlarm = remember(alarms) { alarms.firstOrNull { it.enabled } }

    val daysToExam = remember(profile.examDateIso, nowMillis) {
        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val target = sdf.parse(profile.examDateIso)?.time ?: nowMillis
            TimeUnit.MILLISECONDS.toDays(target - nowMillis).coerceAtLeast(0)
        } catch (_: Exception) {
            0L
        }
    }

    // 7-day chart buckets
    val (dayLabels, weeklyMinutes) = remember(studyLogs, todayStart) {
        val labels = mutableListOf<String>()
        val mins = mutableListOf<Int>()
        val df = SimpleDateFormat("EEE", Locale.getDefault())
        for (offset in 6 downTo 0) {
            val start = todayStart - offset * 86_400_000L
            val end = start + 86_400_000L
            labels.add(df.format(Date(start)).take(2))
            mins.add(studyLogs.filter { it.createdAtMillis in start until end }.sumOf { it.minutesStudied })
        }
        labels to mins
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 720.dp)) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Namaste, ${profile.studentName}",
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = dateStr,
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlue
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("home_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (notifications.isNotEmpty()) {
                                        Badge { Text("${notifications.size.coerceAtMost(99)}") }
                                    }
                                }
                            ) {
                                Icon(Icons.Filled.Notifications, contentDescription = "Notification History")
                            }
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("home_settings_button")
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings")
                        }
                    }
                }
            }
        }

        // Hero Daily Target Card
        item {
            GlassCard(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_banner),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .alpha(0.18f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedProgressRing(
                            progress = todayStudyMins.toFloat() / profile.dailyTargetMinutes.coerceAtLeast(1),
                            color = ElectricBlue,
                            centerTitle = "${todayStudyMins}m",
                            centerSubtitle = "of ${profile.dailyTargetMinutes}m"
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = LuminousViolet.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = if (daysToExam > 0) "$daysToExam days to HSC" else "HSC Exam Ready",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFC4B5FD),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                StatMiniPill(
                                    icon = Icons.Filled.CheckCircle,
                                    label = "Done",
                                    value = "$completedTasksCount",
                                    tint = SuccessGreen
                                )
                                StatMiniPill(
                                    icon = Icons.Filled.Schedule,
                                    label = "Pending",
                                    value = "${pendingTasks.size}",
                                    tint = MathsAmber
                                )
                            }
                            if (audioState.isPlaying) {
                                AssistChip(
                                    onClick = onOpenFocusSession,
                                    label = { Text("Playing: ${audioState.currentTrack.title}") },
                                    leadingIcon = {
                                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = PhysicsCyan)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Actions Grid
        item {
            FlowRow(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                maxItemsInEachRow = 2
            ) {
                QuickActionCard(
                    title = "AI Teacher",
                    subtitle = "EN / मराठी",
                    icon = Icons.Filled.AutoAwesome,
                    accent = ElectricBlue,
                    onClick = onOpenAiTeacher,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_ai_teacher")
                )
                QuickActionCard(
                    title = "Doubt Solver",
                    subtitle = "Text & Photo",
                    icon = Icons.Filled.Psychology,
                    accent = LuminousViolet,
                    onClick = onOpenDoubtSolver,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_doubt_solver")
                )
                QuickActionCard(
                    title = "Smart Alarm",
                    subtitle = nextAlarm?.let { String.format(Locale.getDefault(), "%02d:%02d", it.hour, it.minute) } ?: "Off",
                    icon = Icons.Filled.Alarm,
                    accent = ChemistryEmerald,
                    onClick = onOpenAlarms,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_alarm_button")
                )
                QuickActionCard(
                    title = "Focus + Rain",
                    subtitle = "Study Mode",
                    icon = Icons.Filled.Timer,
                    accent = PhysicsCyan,
                    onClick = onOpenFocusSession,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_focus_button")
                )
            }
        }

        // Next Session + Next Alarm
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCard(
                    modifier = Modifier.weight(1f),
                    onClick = onOpenFocusSession
                ) {
                    Text("NEXT STUDY SESSION", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                    Spacer(Modifier.height(6.dp))
                    if (nextSession != null) {
                        SubjectChipBadge(nextSession.subject)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            nextSession.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(nextSession.scheduledAtMillis)) +
                                " • ${nextSession.durationMinutes}m",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text("No pending tasks", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Tap to start a Focus session or generate an AI plan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                GlassCard(
                    modifier = Modifier.weight(1f),
                    onClick = onOpenAlarms
                ) {
                    Text("NEXT ALARM", style = MaterialTheme.typography.labelSmall, color = ChemistryEmerald)
                    Spacer(Modifier.height(6.dp))
                    if (nextAlarm != null) {
                        val h12 = if (nextAlarm.hour % 12 == 0) 12 else nextAlarm.hour % 12
                        val amPm = if (nextAlarm.hour < 12) "AM" else "PM"
                        Text(
                            text = String.format(Locale.getDefault(), "%d:%02d %s", h12, nextAlarm.minute, amPm),
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = Color.White
                        )
                        Text(
                            text = nextAlarm.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text("No active alarm", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Tap to enable morning or evening alarms.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Weekly Study Progress Chart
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
                    Text("Weekly Study Progress", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${weeklyMinutes.sum()} min / 7d",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue
                    )
                }
                Spacer(Modifier.height(12.dp))
                WeeklyStudyBarChart(
                    dayLabels = dayLabels,
                    minutesPerDay = weeklyMinutes,
                    targetMinutes = profile.dailyTargetMinutes
                )
            }
        }

        // PCMB Subject Progress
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
                    Text("HSC PCMB Mastery", style = MaterialTheme.typography.titleLarge)
                    Icon(Icons.Filled.MenuBook, contentDescription = null, tint = ElectricBlue)
                }
                Spacer(Modifier.height(12.dp))
                profile.subjects.forEach { subj ->
                    val subjCh = chapters.filter { it.subject == subj }
                    val avgPct = if (subjCh.isEmpty()) 0 else subjCh.map { it.completionPercent }.average().toInt()
                    val accent = subj.accentColor()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenSubjects(subj) }
                            .padding(vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${subj.displayName} (${subjCh.size} ch.)",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "$avgPct%",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { avgPct / 100f },
                            color = accent,
                            trackColor = accent.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }

        // Upcoming Tests
        item {
            GlassCard(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                onClick = onOpenMockTests
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Quiz, contentDescription = null, tint = LuminousViolet)
                        Text("Upcoming Mock Tests", style = MaterialTheme.typography.titleLarge)
                    }
                    Text("Start Test →", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                }
                Spacer(Modifier.height(8.dp))
                if (upcomingTests.isEmpty()) {
                    Text(
                        "No scheduled mock tests yet. Tap to launch an AI MCQ or Full PCMB Mock Test.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    upcomingTests.take(3).forEach { test ->
                        Text(
                            "• ${test.subject.displayName}: ${test.title}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniPill(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text("$value $label", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = accent.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Brush.linearGradient(listOf(accent, LuminousViolet)), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1)
            }
        }
    }
}
