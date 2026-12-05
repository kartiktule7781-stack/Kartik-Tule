package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.alarm.NotificationHelper
import com.example.alarm.StudyAlarmScheduler
import com.example.data.model.StudentProfile
import com.example.data.model.StudyLanguage
import com.example.data.model.SubjectType
import com.example.firebase.onGoogleSignInClicked
import com.example.ui.components.GlassCard
import com.example.ui.components.accentColor
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.VoidNavy
import kotlinx.coroutines.delay

@Composable
fun TuleSplashScreen(
    onFinished: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "splashPulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    var showTagline by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(220)
        showTagline = true
        delay(1500)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidNavy)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_banner),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.32f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            VoidNavy.copy(alpha = 0.65f),
                            VoidNavy.copy(alpha = 0.85f),
                            VoidNavy
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .scale(pulse)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(ElectricBlue, LuminousViolet)))
                    .padding(3.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_app_icon_foreground),
                    contentDescription = "TULE STUDY AI Emblem",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(25.dp))
                )
            }
            Spacer(Modifier.height(28.dp))
            Text(
                text = "TULE STUDY AI",
                style = MaterialTheme.typography.displayLarge,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            AnimatedVisibility(visible = showTagline, enter = fadeIn(tween(500))) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "\"Study Smart. Learn Better. Achieve More.\"",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFC4B5FD),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "TULE TECHNOLOGIES • HSC CLASS 12 PCMB",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingAndAuthScreen(
    existingProfile: StudentProfile,
    isSignedInWithGoogle: Boolean,
    googleDisplayName: String?,
    onGoogleSignedIn: () -> Unit,
    onCompleteOnboarding: (StudentProfile) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var authLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    var name by remember {
        mutableStateOf(
            if (existingProfile.studentName != "Student") existingProfile.studentName
            else googleDisplayName.orEmpty()
        )
    }
    var selectedClass by remember { mutableStateOf(existingProfile.studentClass) }
    var selectedBoard by remember { mutableStateOf(existingProfile.board) }
    var selectedStream by remember { mutableStateOf(existingProfile.stream) }
    var selectedSubjects by remember { mutableStateOf(existingProfile.subjects.toSet()) }
    var language by remember { mutableStateOf(existingProfile.preferredLanguage) }
    var dailyTargetMins by remember { mutableIntStateOf(existingProfile.dailyTargetMinutes) }
    var startHour by remember { mutableIntStateOf(existingProfile.studyStartHour) }
    var endHour by remember { mutableIntStateOf(existingProfile.studyEndHour) }
    var examDate by remember { mutableStateOf(existingProfile.examDateIso) }
    var remindersEnabled by remember { mutableStateOf(existingProfile.remindersEnabled) }

    var hasNotifPermission by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
    val exactAlarmAllowed = StudyAlarmScheduler.canScheduleExactAlarms(context)

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidNavy)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_banner),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .alpha(0.35f)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(ElectricBlue, LuminousViolet))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.White)
                    }
                    Column {
                        Text("Welcome to TULE STUDY AI", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Maharashtra HSC Class 12 Science Companion",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Auth Card
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Account & Sync", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    if (isSignedInWithGoogle) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SuccessGreen)
                            Text(
                                "Signed in with Google (${googleDisplayName ?: "Connected"}) — cloud backup active.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SuccessGreen
                            )
                        }
                    } else {
                        Text(
                            "Sign in with Google to sync study plans, notes, and test history across devices, or explore right away in Guest Mode.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                authLoading = true
                                authError = null
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        authLoading = false
                                        onGoogleSignedIn()
                                    },
                                    onAuthError = { msg ->
                                        authLoading = false
                                        authError = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = { authLoading = false }
                                )
                            },
                            enabled = !authLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("google_sign_in_button")
                        ) {
                            if (authLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Sign in with Google")
                            }
                        }
                        if (!authError.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = authError!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                // Student Profile Setup
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Student Profile & PCMB Setup", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Student Name") },
                        placeholder = { Text("e.g., Aarav Deshmukh") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("student_name_input")
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Class, Board & Stream", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Class 12 HSC", "Class 11 FYJC").forEach { cls ->
                            FilterChip(
                                selected = selectedClass == cls,
                                onClick = { selectedClass = cls },
                                label = { Text(cls) }
                            )
                        }
                        FilterChip(
                            selected = selectedBoard == "Maharashtra State Board",
                            onClick = { selectedBoard = "Maharashtra State Board" },
                            label = { Text("Maharashtra State Board") }
                        )
                        listOf("Science (PCMB)", "Science (PCM)", "Science (PCB)").forEach { st ->
                            FilterChip(
                                selected = selectedStream == st,
                                onClick = {
                                    selectedStream = st
                                    selectedSubjects = when (st) {
                                        "Science (PCM)" -> setOf(SubjectType.PHYSICS, SubjectType.CHEMISTRY, SubjectType.MATHEMATICS)
                                        "Science (PCB)" -> setOf(SubjectType.PHYSICS, SubjectType.CHEMISTRY, SubjectType.BIOLOGY)
                                        else -> SubjectType.entries.toSet()
                                    }
                                },
                                label = { Text(st) }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("PCMB Subjects", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SubjectType.entries.forEach { subj ->
                            val active = subj in selectedSubjects
                            FilterChip(
                                selected = active,
                                onClick = {
                                    selectedSubjects = if (active && selectedSubjects.size > 1) {
                                        selectedSubjects - subj
                                    } else {
                                        selectedSubjects + subj
                                    }
                                },
                                label = { Text(subj.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = subj.accentColor().copy(alpha = 0.22f),
                                    selectedLabelColor = subj.accentColor()
                                )
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Preferred Language", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StudyLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = language == lang,
                                onClick = { language = lang },
                                label = { Text(if (lang == StudyLanguage.MARATHI) "Marathi (मराठी)" else "English") }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Daily Study Target: ${dailyTargetMins / 60}h ${dailyTargetMins % 60}m ($dailyTargetMins min)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = dailyTargetMins.toFloat(),
                        onValueChange = { dailyTargetMins = (it.toInt() / 30) * 30 },
                        valueRange = 60f..480f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Study Starts: ${startHour}:00", style = MaterialTheme.typography.bodyMedium)
                            Slider(
                                value = startHour.toFloat(),
                                onValueChange = { startHour = it.toInt().coerceAtMost(endHour - 2) },
                                valueRange = 4f..12f
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Study Ends: ${endHour}:00", style = MaterialTheme.typography.bodyMedium)
                            Slider(
                                value = endHour.toFloat(),
                                onValueChange = { endHour = it.toInt().coerceAtLeast(startHour + 2) },
                                valueRange = 16f..23f
                            )
                        }
                    }

                    OutlinedTextField(
                        value = examDate,
                        onValueChange = { examDate = it },
                        label = { Text("Target HSC Exam Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("3-Attempt Smart Reminders", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Up to 3 alerts per task (at time, +15m, +30m)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = remindersEnabled, onCheckedChange = { remindersEnabled = it })
                    }
                }

                // Android Permissions Card
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Android Notifications & Alarms", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            enabled = !hasNotifPermission,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (hasNotifPermission) "Notifs Ready" else "Allow Notifs")
                        }
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                                }
                            },
                            enabled = !exactAlarmAllowed,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (exactAlarmAllowed) "Alarms Exact" else "Exact Alarm")
                        }
                    }
                }

                Button(
                    onClick = {
                        onCompleteOnboarding(
                            existingProfile.copy(
                                studentName = name.trim().ifBlank { googleDisplayName ?: "Scholar" },
                                studentClass = selectedClass,
                                board = selectedBoard,
                                stream = selectedStream,
                                subjects = selectedSubjects.toList(),
                                preferredLanguage = language,
                                dailyTargetMinutes = dailyTargetMins,
                                studyStartHour = startHour,
                                studyEndHour = endHour,
                                examDateIso = examDate.ifBlank { "2027-02-20" },
                                remindersEnabled = remindersEnabled,
                                onboardingDone = true,
                                guestMode = !isSignedInWithGoogle
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("complete_onboarding_button")
                ) {
                    Icon(
                        imageVector = if (isSignedInWithGoogle) Icons.Filled.RocketLaunch else Icons.Filled.PersonOutline,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isSignedInWithGoogle) "Launch Study Workspace" else "Continue in Guest Mode",
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
