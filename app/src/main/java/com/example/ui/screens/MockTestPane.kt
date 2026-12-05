package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DifficultyLevel
import com.example.data.model.StudyLanguage
import com.example.data.model.SubjectType
import com.example.data.model.SyllabusChapter
import com.example.data.model.TestAttempt
import com.example.data.model.TestMode
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.GlassCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.MathsAmber
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.ActiveTestSession
import com.example.ui.viewmodel.AsyncResult
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MockTestPane(
    initialSubject: SubjectType,
    initialChapter: String,
    language: StudyLanguage,
    chapters: List<SyllabusChapter>,
    testAttempts: List<TestAttempt>,
    activeSession: ActiveTestSession?,
    generationState: AsyncResult<Unit>,
    onStartTest: (TestMode, String, String, String, DifficultyLevel, Int, StudyLanguage) -> Unit,
    onSelectAnswer: (Int, Int) -> Unit,
    onToggleReview: (Int) -> Unit,
    onNavigateQuestion: (Int) -> Unit,
    onSubmitTest: () -> Unit,
    onExitTest: () -> Unit
) {
    if (activeSession != null) {
        if (!activeSession.submitted) {
            ActiveTestView(
                session = activeSession,
                onSelectAnswer = onSelectAnswer,
                onToggleReview = onToggleReview,
                onNavigateQuestion = onNavigateQuestion,
                onSubmit = onSubmitTest,
                onExit = onExitTest
            )
        } else {
            SubmittedScorecardView(
                session = activeSession,
                onDone = onExitTest
            )
        }
        return
    }

    var mode by remember { mutableStateOf(TestMode.MCQ_PRACTICE) }
    var subject by remember(initialSubject) { mutableStateOf(initialSubject) }
    val subjChapters = remember(chapters, subject) { chapters.filter { it.subject == subject } }
    var selectedChapter by remember(subjChapters, initialChapter) {
        mutableStateOf(
            if (initialChapter.isNotBlank() && subjChapters.any { it.title == initialChapter }) initialChapter
            else subjChapters.firstOrNull()?.title.orEmpty()
        )
    }
    var topicFilter by remember { mutableStateOf("") }
    var difficulty by remember { mutableStateOf(DifficultyLevel.MEDIUM) }
    var count by remember { mutableIntStateOf(5) }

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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Quiz, contentDescription = null, tint = ElectricBlue)
                    Text("AI MCQ & Timed Mock Test Center", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "AI-generated HSC Class 12 practice questions (not official board papers). Answers stay hidden until submission.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))

                Text("Test Format", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TestMode.entries.forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = {
                                mode = m
                                if (m == TestMode.FULL_PCMB && count < 10) count = 12
                            },
                            label = { Text(m.label) },
                            modifier = Modifier.testTag("test_mode_${m.name.lowercase()}")
                        )
                    }
                }

                if (mode != TestMode.FULL_PCMB) {
                    Spacer(Modifier.height(8.dp))
                    Text("Subject", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SubjectType.entries.forEach { s ->
                            FilterChip(
                                selected = subject == s,
                                onClick = { subject = s },
                                label = { Text(s.displayName) }
                            )
                        }
                    }
                }

                if (mode == TestMode.MCQ_PRACTICE || mode == TestMode.CHAPTER_TEST) {
                    Spacer(Modifier.height(8.dp))
                    Text("Chapter", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        subjChapters.take(6).forEach { ch ->
                            FilterChip(
                                selected = selectedChapter == ch.title,
                                onClick = { selectedChapter = ch.title },
                                label = { Text("${ch.chapterNumber}. ${ch.title.take(18)}") }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = topicFilter,
                        onValueChange = { topicFilter = it },
                        label = { Text("Specific Topic (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text("Difficulty & Questions", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DifficultyLevel.entries.forEach { d ->
                        FilterChip(selected = difficulty == d, onClick = { difficulty = d }, label = { Text(d.label) })
                    }
                    listOf(5, 10, 15, 20).forEach { qCount ->
                        FilterChip(selected = count == qCount, onClick = { count = qCount }, label = { Text("$qCount Qs") })
                    }
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        val subjLabel = if (mode == TestMode.FULL_PCMB) "Full PCMB" else subject.displayName
                        val chLabel = when (mode) {
                            TestMode.FULL_PCMB -> "All HSC Science Chapters"
                            TestMode.SUBJECT_TEST -> "${subject.displayName} Complete"
                            else -> selectedChapter.ifBlank { subject.displayName }
                        }
                        onStartTest(mode, subjLabel, chLabel, topicFilter, difficulty, count, language)
                    },
                    enabled = generationState !is AsyncResult.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("start_ai_test_button")
                ) {
                    if (generationState is AsyncResult.Loading) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Generating $count HSC Questions...")
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Generate & Start ${mode.label}")
                    }
                }

                if (generationState is AsyncResult.Error) {
                    Spacer(Modifier.height(8.dp))
                    Text(generationState.message, color = MaterialTheme.colorScheme.error)
                }
            }
        }

        item {
            Text(
                text = "Recent Test Attempts (${testAttempts.size})",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
            )
        }

        if (testAttempts.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                ) {
                    Text(
                        "No test history yet. Generate your first AI practice quiz or mock test above.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(testAttempts, key = { it.id }) { attempt ->
                val pct = ((attempt.score.toFloat() / attempt.totalQuestions.coerceAtLeast(1)) * 100).toInt()
                val dateTxt = SimpleDateFormat("dd MMM • hh:mm a", Locale.getDefault()).format(Date(attempt.createdAtMillis))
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
                            Text("${attempt.subject} • ${attempt.mode.label}", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                            Text(attempt.chapter, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${attempt.difficulty.label} • $dateTxt",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                attempt.weakTopicsSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = LuminousViolet
                            )
                        }
                        Text(
                            text = "${attempt.score}/${attempt.totalQuestions}\n($pct%)",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = if (pct >= 70) SuccessGreen else MathsAmber
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveTestView(
    session: ActiveTestSession,
    onSelectAnswer: (Int, Int) -> Unit,
    onToggleReview: (Int) -> Unit,
    onNavigateQuestion: (Int) -> Unit,
    onSubmit: () -> Unit,
    onExit: () -> Unit
) {
    val q = session.questions.getOrNull(session.currentIndex) ?: return
    val remaining = (session.timeLimitSeconds - session.elapsedSeconds).coerceAtLeast(0)
    val timerSecs = if (session.mode == TestMode.MCQ_PRACTICE) session.elapsedSeconds else remaining
    val timerText = String.format(Locale.getDefault(), "%02d:%02d", timerSecs / 60, timerSecs % 60)
    val selectedOpt = session.selectedAnswers[session.currentIndex]
    val marked = session.currentIndex in session.markedForReview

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
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${session.subjectLabel} • Q${session.currentIndex + 1}/${session.questions.size}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Answered: ${session.selectedAnswers.size}/${session.questions.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlue
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Timer, contentDescription = null, tint = MathsAmber, modifier = Modifier.size(18.dp))
                        Text(
                            text = timerText,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = MathsAmber
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    session.questions.indices.forEach { idx ->
                        val isCurrent = idx == session.currentIndex
                        val isAnswered = idx in session.selectedAnswers
                        val isMarked = idx in session.markedForReview
                        val chipColor = when {
                            isMarked -> MathsAmber.copy(alpha = 0.28f)
                            isAnswered -> ElectricBlue.copy(alpha = 0.28f)
                            else -> Color.Transparent
                        }
                        Surface(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onNavigateQuestion(idx) },
                            shape = RoundedCornerShape(10.dp),
                            color = chipColor,
                            border = BorderStroke(
                                width = if (isCurrent) 2.dp else 1.dp,
                                color = if (isCurrent) LuminousViolet else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("${idx + 1}", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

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
                    Text("${q.subject} • ${q.topic}", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                    OutlinedButton(onClick = { onToggleReview(session.currentIndex) }) {
                        Icon(
                            imageVector = if (marked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "Mark for review",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (marked) "Marked" else "Review")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(q.question, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                q.options.forEachIndexed { optIdx, optText ->
                    val picked = selectedOpt == optIdx
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectAnswer(session.currentIndex, optIdx) }
                            .testTag("test_option_${session.currentIndex}_$optIdx"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (picked) ElectricBlue.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            1.dp,
                            if (picked) ElectricBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "${'A' + optIdx}.",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (picked) ElectricBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                            Text(optText, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onExit,
                    modifier = Modifier.weight(1f)
                ) { Text("Exit") }
                OutlinedButton(
                    onClick = { onNavigateQuestion(session.currentIndex - 1) },
                    enabled = session.currentIndex > 0,
                    modifier = Modifier.weight(1f)
                ) { Text("Prev") }
                if (session.currentIndex < session.questions.lastIndex) {
                    Button(
                        onClick = { onNavigateQuestion(session.currentIndex + 1) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Next") }
                } else {
                    Button(
                        onClick = onSubmit,
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("submit_test_button")
                    ) { Text("Submit") }
                }
            }
        }
    }
}

@Composable
private fun SubmittedScorecardView(
    session: ActiveTestSession,
    onDone: () -> Unit
) {
    val score = session.questions.indices.count { idx ->
        session.selectedAnswers[idx] == session.questions[idx].correctIndex
    }
    val pct = (score.toFloat() / session.questions.size.coerceAtLeast(1))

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
                    AnimatedProgressRing(
                        progress = pct,
                        color = if (pct >= 0.7f) SuccessGreen else MathsAmber,
                        centerTitle = "$score/${session.questions.size}",
                        centerSubtitle = "${(pct * 100).toInt()}%"
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Test Scorecard", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "${session.subjectLabel} • ${session.chapterLabel}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Time taken: ${session.elapsedSeconds / 60}m ${session.elapsedSeconds % 60}s",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricBlue
                        )
                        Button(
                            onClick = onDone,
                            modifier = Modifier.testTag("finish_review_button")
                        ) { Text("Back to Tests") }
                    }
                }
            }
        }

        items(session.questions.withIndex().toList(), key = { it.value.id }) { (idx, q) ->
            val picked = session.selectedAnswers[idx]
            val correct = picked == q.correctIndex
            GlassCard(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                borderColor = if (correct) SuccessGreen.copy(alpha = 0.6f) else ErrorCoral.copy(alpha = 0.6f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = if (correct) Icons.Filled.CheckCircle else Icons.Filled.Close,
                        contentDescription = null,
                        tint = if (correct) SuccessGreen else ErrorCoral
                    )
                    Text("Q${idx + 1} • ${q.topic}", style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.height(4.dp))
                Text(q.question, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Your Answer: ${if (picked != null) q.options.getOrElse(picked) { "-" } else "Unanswered"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (correct) SuccessGreen else ErrorCoral
                )
                Text(
                    text = "Correct Answer: ${q.options.getOrElse(q.correctIndex) { "-" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SuccessGreen,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(q.explanation, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
