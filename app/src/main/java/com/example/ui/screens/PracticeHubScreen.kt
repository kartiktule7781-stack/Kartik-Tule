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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.unit.dp
import com.example.data.model.DifficultyLevel
import com.example.data.model.PerformancePrediction
import com.example.data.model.StudentProfile
import com.example.data.model.StudyLanguage
import com.example.data.model.StudySessionLog
import com.example.data.model.StudyTask
import com.example.data.model.SubjectType
import com.example.data.model.SyllabusChapter
import com.example.data.model.TestAttempt
import com.example.data.model.TestMode
import com.example.ui.components.GlassCard
import com.example.ui.components.SubjectChipBadge
import com.example.ui.components.WeeklyStudyBarChart
import com.example.ui.theme.ChemistryEmerald
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.MathsAmber
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.ActiveTestSession
import com.example.ui.viewmodel.AsyncResult
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class PracticeSubTab(val label: String) {
    SUBJECTS("PCMB Syllabus"),
    TESTS("MCQ & Mock Tests"),
    ANALYTICS("Progress & AI Predictor")
}

@Composable
fun PracticeHubScreen(
    initialTab: PracticeSubTab = PracticeSubTab.SUBJECTS,
    initialSubject: SubjectType = SubjectType.PHYSICS,
    initialTestChapter: String = "",
    profile: StudentProfile,
    chapters: List<SyllabusChapter>,
    tasks: List<StudyTask>,
    studyLogs: List<StudySessionLog>,
    testAttempts: List<TestAttempt>,
    activeTestSession: ActiveTestSession?,
    testGenerationState: AsyncResult<Unit>,
    predictionState: AsyncResult<PerformancePrediction>,
    onUpdateChapter: (SyllabusChapter) -> Unit,
    onAddCustomChapter: (SubjectType, String, String, String) -> Unit,
    onDeleteCustomChapter: (String) -> Unit,
    onAskAiTeacher: (SubjectType, String) -> Unit,
    onGenerateNotes: (SubjectType, String) -> Unit,
    onStartTest: (TestMode, String, String, String, DifficultyLevel, Int, StudyLanguage) -> Unit,
    onSelectAnswer: (Int, Int) -> Unit,
    onToggleReview: (Int) -> Unit,
    onNavigateQuestion: (Int) -> Unit,
    onSubmitTest: () -> Unit,
    onExitTest: () -> Unit,
    onLogManualStudy: (SubjectType, String, Int) -> Unit,
    onDeleteStudyLog: (String) -> Unit,
    onGeneratePrediction: (StudentProfile, Int, List<SyllabusChapter>, List<TestAttempt>) -> Unit
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var testSubject by remember(initialSubject) { mutableStateOf(initialSubject) }
    var testChapter by remember(initialTestChapter) { mutableStateOf(initialTestChapter) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ScrollableTabRow(
            selectedTabIndex = PracticeSubTab.entries.indexOf(activeTab),
            containerColor = Color.Transparent,
            edgePadding = 12.dp
        ) {
            PracticeSubTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    text = { Text(tab.label) },
                    modifier = Modifier.testTag("practice_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (activeTab) {
            PracticeSubTab.SUBJECTS -> PcmbSubjectsScreen(
                initialSubject = initialSubject,
                chapters = chapters,
                onUpdateChapter = onUpdateChapter,
                onAddCustomChapter = onAddCustomChapter,
                onDeleteCustomChapter = onDeleteCustomChapter,
                onAskAiTeacher = onAskAiTeacher,
                onGenerateNotes = onGenerateNotes,
                onPracticeMcq = { subj, ch ->
                    testSubject = subj
                    testChapter = ch
                    activeTab = PracticeSubTab.TESTS
                }
            )

            PracticeSubTab.TESTS -> MockTestPane(
                initialSubject = testSubject,
                initialChapter = testChapter,
                language = profile.preferredLanguage,
                chapters = chapters,
                testAttempts = testAttempts,
                activeSession = activeTestSession,
                generationState = testGenerationState,
                onStartTest = onStartTest,
                onSelectAnswer = onSelectAnswer,
                onToggleReview = onToggleReview,
                onNavigateQuestion = onNavigateQuestion,
                onSubmitTest = onSubmitTest,
                onExitTest = onExitTest
            )

            PracticeSubTab.ANALYTICS -> ProgressPredictorPane(
                profile = profile,
                chapters = chapters,
                tasks = tasks,
                studyLogs = studyLogs,
                testAttempts = testAttempts,
                predictionState = predictionState,
                onLogManualStudy = onLogManualStudy,
                onDeleteStudyLog = onDeleteStudyLog,
                onGeneratePrediction = onGeneratePrediction
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProgressPredictorPane(
    profile: StudentProfile,
    chapters: List<SyllabusChapter>,
    tasks: List<StudyTask>,
    studyLogs: List<StudySessionLog>,
    testAttempts: List<TestAttempt>,
    predictionState: AsyncResult<PerformancePrediction>,
    onLogManualStudy: (SubjectType, String, Int) -> Unit,
    onDeleteStudyLog: (String) -> Unit,
    onGeneratePrediction: (StudentProfile, Int, List<SyllabusChapter>, List<TestAttempt>) -> Unit
) {
    var showLogDialog by remember { mutableStateOf(false) }

    val now = System.currentTimeMillis()
    val todayStart = remember(now) {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val todayMins = remember(studyLogs, todayStart) { studyLogs.filter { it.createdAtMillis >= todayStart }.sumOf { it.minutesStudied } }
    val weekMins = remember(studyLogs, todayStart) { studyLogs.filter { it.createdAtMillis >= todayStart - 6L * 86_400_000L }.sumOf { it.minutesStudied } }
    val monthMins = remember(studyLogs, todayStart) { studyLogs.filter { it.createdAtMillis >= todayStart - 29L * 86_400_000L }.sumOf { it.minutesStudied } }
    val totalMins = remember(studyLogs) { studyLogs.sumOf { it.minutesStudied } }
    val completedTasks = remember(tasks) { tasks.count { it.completed } }
    val completedChapters = remember(chapters) { chapters.count { it.completionPercent >= 80 } }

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
                    Text("Study Analytics", style = MaterialTheme.typography.titleLarge)
                    OutlinedButton(
                        onClick = { showLogDialog = true },
                        modifier = Modifier.testTag("add_manual_study_log_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Log Hours")
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricBlock("Today", "${todayMins}m", ElectricBlue)
                    MetricBlock("7 Days", "${weekMins}m", LuminousViolet)
                    MetricBlock("30 Days", "${monthMins}m", ChemistryEmerald)
                    MetricBlock("Ch. Done", "$completedChapters/${chapters.size}", MathsAmber)
                }
                Spacer(Modifier.height(12.dp))
                WeeklyStudyBarChart(
                    dayLabels = dayLabels,
                    minutesPerDay = weeklyMinutes,
                    targetMinutes = profile.dailyTargetMinutes
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Tasks Completed: $completedTasks • Mock Tests Taken: ${testAttempts.size}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // AI Performance Prediction Card
        item {
            GlassCard(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Insights, contentDescription = null, tint = LuminousViolet)
                    Text("AI Study Performance Predictor", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Generates an estimated readiness band based strictly on your recorded study hours, chapter completion, and mock test history.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onGeneratePrediction(profile, totalMins, chapters, testAttempts) },
                    enabled = predictionState !is AsyncResult.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = LuminousViolet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("generate_ai_prediction_button")
                ) {
                    if (predictionState is AsyncResult.Loading) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Analyzing Study Records...")
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Analyze My HSC Readiness")
                    }
                }

                when (predictionState) {
                    is AsyncResult.Error -> {
                        Spacer(Modifier.height(8.dp))
                        Text(predictionState.message, color = MaterialTheme.colorScheme.error)
                    }
                    is AsyncResult.Success -> {
                        val pred = predictionState.data
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "${pred.readinessEstimateLabel} • Est. Band: ${pred.estimatedScoreBand}",
                            style = MaterialTheme.typography.titleLarge,
                            color = SuccessGreen
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(pred.consistencyInsight, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(6.dp))
                        Text("Strengths: ${pred.strengths.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium, color = ChemistryEmerald)
                        Text("Weak Areas: ${pred.weakAreas.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium, color = MathsAmber)
                        Text("Priority Revisions: ${pred.revisionPriorities.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium, color = ElectricBlue)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            pred.disclaimer,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    else -> {}
                }
            }
        }

        if (studyLogs.isNotEmpty()) {
            item {
                Text(
                    "Recent Study Session Logs",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                )
            }
            items(studyLogs.take(20), key = { it.id }) { log ->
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
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SubjectChipBadge(log.subject)
                                Text("${log.minutesStudied} min", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                            }
                            Text(log.chapter.ifBlank { "General Study" }, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${log.musicTrack} • ${SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(log.createdAtMillis))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteStudyLog(log.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete log")
                        }
                    }
                }
            }
        }
    }

    if (showLogDialog) {
        var subject by remember { mutableStateOf(SubjectType.PHYSICS) }
        var chapter by remember { mutableStateOf("") }
        var mins by remember { mutableIntStateOf(30) }
        AlertDialog(
            onDismissRequest = { showLogDialog = false },
            title = { Text("Add Study Time Manually") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SubjectType.entries.forEach { s ->
                            FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s.shortCode) })
                        }
                    }
                    OutlinedTextField(
                        value = chapter,
                        onValueChange = { chapter = it },
                        label = { Text("Chapter / Topic") },
                        singleLine = true
                    )
                    Text("Minutes studied: $mins min", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(15, 30, 45, 60, 90).forEach { m ->
                            FilterChip(selected = mins == m, onClick = { mins = m }, label = { Text("${m}m") })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onLogManualStudy(subject, chapter.ifBlank { "${subject.displayName} Study" }, mins)
                    showLogDialog = false
                }) { Text("Save Log") }
            },
            dismissButton = {
                TextButton(onClick = { showLogDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MetricBlock(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
