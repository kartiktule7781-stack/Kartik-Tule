package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.alarm.NotificationHelper
import com.example.data.model.SubjectType
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.ui.components.ActiveAlarmOverlayDialog
import com.example.ui.screens.AiHubMode
import com.example.ui.screens.AiTutorHubScreen
import com.example.ui.screens.AlarmScreen
import com.example.ui.screens.FocusMusicScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.OnboardingAndAuthScreen
import com.example.ui.screens.PlannerHubScreen
import com.example.ui.screens.PlannerSubTab
import com.example.ui.screens.PracticeHubScreen
import com.example.ui.screens.PracticeSubTab
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TuleSplashScreen
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.TuleStudyTheme
import com.example.ui.viewmodel.AiTutorViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.PracticeViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

enum class PrimaryHub(val label: String, val icon: ImageVector, val routeTag: String) {
    HOME("Home", Icons.Filled.Home, "nav_home"),
    AI_TUTOR("AI Tutor", Icons.Filled.AutoAwesome, "nav_ai_tutor"),
    PLANNER("Planner", Icons.Filled.CalendarMonth, "nav_planner"),
    PRACTICE("Practice", Icons.Filled.Quiz, "nav_practice")
}

enum class SecondaryOverlay(val title: String) {
    NONE(""),
    ALARMS("Smart Study Alarms"),
    FOCUS("Focus & Rain Study Music"),
    SETTINGS("Settings & Permissions")
}

class MainActivity : ComponentActivity() {
    private var launchIntent by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // MUST initialize App Check before any Compose/ViewModel triggers Firebase AI or Firestore
        configureAppCheck(this, intent)
        launchIntent = intent
        enableEdgeToEdge()
        setContent {
            TuleStudyRoot(launchIntent = launchIntent)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchIntent = intent
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TuleStudyRoot(launchIntent: Intent? = null) {
    val mainVm: MainViewModel = viewModel()
    val aiVm: AiTutorViewModel = viewModel()
    val practiceVm: PracticeViewModel = viewModel()

    val profile by mainVm.profile.collectAsStateWithLifecycle()
    val chapters by mainVm.chapters.collectAsStateWithLifecycle()
    val tasks by mainVm.tasks.collectAsStateWithLifecycle()
    val alarms by mainVm.alarms.collectAsStateWithLifecycle()
    val notifications by mainVm.notifications.collectAsStateWithLifecycle()
    val notes by mainVm.notes.collectAsStateWithLifecycle()
    val testAttempts by mainVm.testAttempts.collectAsStateWithLifecycle()
    val studyLogs by mainVm.studyLogs.collectAsStateWithLifecycle()
    val audioState by mainVm.audioState.collectAsStateWithLifecycle()
    val focusState by mainVm.focusState.collectAsStateWithLifecycle()
    val statusBanner by mainVm.statusBanner.collectAsStateWithLifecycle()

    val teacherMessages by aiVm.teacherMessages.collectAsStateWithLifecycle()
    val teacherState by aiVm.teacherState.collectAsStateWithLifecycle()
    val doubtMessages by aiVm.doubtMessages.collectAsStateWithLifecycle()
    val doubtState by aiVm.doubtState.collectAsStateWithLifecycle()
    val photoNotesState by aiVm.photoNotesState.collectAsStateWithLifecycle()
    val generatedNoteState by aiVm.generatedNoteState.collectAsStateWithLifecycle()
    val voiceAnswerState by aiVm.voiceAnswerState.collectAsStateWithLifecycle()

    val activeTestSession by practiceVm.testSession.collectAsStateWithLifecycle()
    val testGenerationState by practiceVm.generationState.collectAsStateWithLifecycle()
    val timetableState by practiceVm.timetableState.collectAsStateWithLifecycle()
    val predictionState by practiceVm.predictionState.collectAsStateWithLifecycle()

    val firebaseUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    LaunchedEffect(firebaseUser?.uid) {
        val uid = firebaseUser?.uid
        if (!uid.isNullOrBlank()) {
            mainVm.syncCloudForUser(uid)
        }
    }

    var showSplash by remember { mutableStateOf(true) }
    var activeHub by remember { mutableStateOf(PrimaryHub.HOME) }
    var overlay by remember { mutableStateOf(SecondaryOverlay.NONE) }

    var aiInitialMode by remember { mutableStateOf(AiHubMode.TEACHER) }
    var aiInitialSubject by remember { mutableStateOf(SubjectType.PHYSICS) }
    var aiInitialPrompt by remember { mutableStateOf("") }

    var plannerInitialTab by remember { mutableStateOf(PlannerSubTab.SCHEDULE) }
    var practiceInitialTab by remember { mutableStateOf(PracticeSubTab.SUBJECTS) }
    var practiceInitialSubject by remember { mutableStateOf(SubjectType.PHYSICS) }
    var practiceInitialChapter by remember { mutableStateOf("") }

    LaunchedEffect(launchIntent) {
        val intent = launchIntent ?: return@LaunchedEffect
        if (intent.hasExtra(NotificationHelper.EXTRA_OPEN_ALARM_ID)) {
            showSplash = false
            overlay = SecondaryOverlay.ALARMS
        } else if (intent.hasExtra(NotificationHelper.EXTRA_OPEN_TASK_ID)) {
            showSplash = false
            overlay = SecondaryOverlay.NONE
            activeHub = PrimaryHub.PLANNER
            plannerInitialTab = PlannerSubTab.SCHEDULE
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            mainVm.clearBanner()
        }
    }

    TuleStudyTheme(darkTheme = profile.darkThemeEnabled) {
        when {
            showSplash -> {
                TuleSplashScreen(onFinished = { showSplash = false })
            }

            !profile.onboardingDone -> {
                OnboardingAndAuthScreen(
                    existingProfile = profile,
                    isSignedInWithGoogle = firebaseUser != null,
                    googleDisplayName = firebaseUser?.displayName,
                    onGoogleSignedIn = {
                        firebaseUser?.uid?.let { mainVm.syncCloudForUser(it) }
                    },
                    onCompleteOnboarding = { completedProfile ->
                        mainVm.saveProfile(completedProfile)
                    }
                )
            }

            else -> {
                if (overlay != SecondaryOverlay.NONE) {
                    BackHandler { overlay = SecondaryOverlay.NONE }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    val useRail = maxWidth >= 600.dp

                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            if (overlay != SecondaryOverlay.NONE) {
                                TopAppBar(
                                    title = { Text(overlay.title) },
                                    navigationIcon = {
                                        IconButton(
                                            onClick = { overlay = SecondaryOverlay.NONE },
                                            modifier = Modifier.testTag("overlay_back_button")
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                        }
                                    },
                                    actions = {
                                        if (overlay != SecondaryOverlay.ALARMS) {
                                            IconButton(onClick = { overlay = SecondaryOverlay.ALARMS }) {
                                                Icon(Icons.Filled.Alarm, contentDescription = "Alarms")
                                            }
                                        }
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = Color.Transparent
                                    )
                                )
                            }
                        },
                        bottomBar = {
                            if (!useRail && overlay == SecondaryOverlay.NONE) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    PrimaryHub.entries.forEach { hub ->
                                        NavigationBarItem(
                                            selected = activeHub == hub,
                                            onClick = { activeHub = hub },
                                            icon = { Icon(hub.icon, contentDescription = hub.label) },
                                            label = { Text(hub.label) },
                                            modifier = Modifier.testTag(hub.routeTag)
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail && overlay == SecondaryOverlay.NONE) {
                                NavigationRail(
                                    modifier = Modifier.fillMaxHeight(),
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    Spacer(Modifier.padding(top = 12.dp))
                                    PrimaryHub.entries.forEach { hub ->
                                        NavigationRailItem(
                                            selected = activeHub == hub,
                                            onClick = { activeHub = hub },
                                            icon = { Icon(hub.icon, contentDescription = hub.label) },
                                            label = { Text(hub.label) },
                                            modifier = Modifier.testTag(hub.routeTag)
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                when (overlay) {
                                    SecondaryOverlay.ALARMS -> AlarmScreen(
                                        alarms = alarms,
                                        onSaveAlarm = mainVm::saveAlarm,
                                        onToggleAlarm = mainVm::toggleAlarm,
                                        onDeleteAlarm = mainVm::deleteAlarm,
                                        onPreviewTone = mainVm::previewAlarmTone
                                    )

                                    SecondaryOverlay.FOCUS -> FocusMusicScreen(
                                        focusState = focusState,
                                        audioState = audioState,
                                        chapters = chapters,
                                        onConfigureFocus = mainVm::configureFocusSession,
                                        onStartFocus = mainVm::startFocusSession,
                                        onPauseFocus = mainVm::pauseFocusSession,
                                        onResumeFocus = mainVm::resumeFocusSession,
                                        onStopFocus = { mainVm.stopFocusSession(true) },
                                        onPlayTrack = mainVm::playTrack,
                                        onPauseAudio = mainVm::pauseAudio,
                                        onResumeAudio = mainVm::resumeAudio,
                                        onStopAudio = mainVm::stopAudio,
                                        onNextTrack = mainVm::nextTrack,
                                        onSetVolume = mainVm::setAudioVolume,
                                        onToggleRepeat = mainVm::toggleRepeat,
                                        onToggleShuffle = mainVm::toggleShuffle
                                    )

                                    SecondaryOverlay.SETTINGS -> SettingsScreen(
                                        profile = profile,
                                        isSignedInWithGoogle = firebaseUser != null,
                                        googleEmailOrName = firebaseUser?.email ?: firebaseUser?.displayName,
                                        onSaveProfile = mainVm::saveProfile,
                                        onPreviewNotifChime = mainVm::previewNotifChime,
                                        onResetLocalData = mainVm::resetAllLocalData
                                    )

                                    SecondaryOverlay.NONE -> when (activeHub) {
                                        PrimaryHub.HOME -> HomeDashboardScreen(
                                            profile = profile,
                                            chapters = chapters,
                                            tasks = tasks,
                                            alarms = alarms,
                                            studyLogs = studyLogs,
                                            notifications = notifications,
                                            audioState = audioState,
                                            onOpenAiTeacher = {
                                                aiInitialMode = AiHubMode.TEACHER
                                                activeHub = PrimaryHub.AI_TUTOR
                                            },
                                            onOpenDoubtSolver = {
                                                aiInitialMode = AiHubMode.DOUBT
                                                activeHub = PrimaryHub.AI_TUTOR
                                            },
                                            onOpenAlarms = { overlay = SecondaryOverlay.ALARMS },
                                            onOpenFocusSession = { overlay = SecondaryOverlay.FOCUS },
                                            onOpenSubjects = { subj ->
                                                practiceInitialSubject = subj
                                                practiceInitialTab = PracticeSubTab.SUBJECTS
                                                activeHub = PrimaryHub.PRACTICE
                                            },
                                            onOpenNotifications = {
                                                plannerInitialTab = PlannerSubTab.NOTIFICATIONS
                                                activeHub = PrimaryHub.PLANNER
                                            },
                                            onOpenSettings = { overlay = SecondaryOverlay.SETTINGS },
                                            onOpenMockTests = {
                                                practiceInitialTab = PracticeSubTab.TESTS
                                                activeHub = PrimaryHub.PRACTICE
                                            }
                                        )

                                        PrimaryHub.AI_TUTOR -> AiTutorHubScreen(
                                            initialMode = aiInitialMode,
                                            initialSubject = aiInitialSubject,
                                            initialTopicPrompt = aiInitialPrompt,
                                            language = profile.preferredLanguage,
                                            onLanguageChange = mainVm::switchLanguage,
                                            teacherMessages = teacherMessages,
                                            teacherState = teacherState,
                                            doubtMessages = doubtMessages,
                                            doubtState = doubtState,
                                            photoNotesState = photoNotesState,
                                            generatedNoteState = generatedNoteState,
                                            voiceAnswerState = voiceAnswerState,
                                            chapters = chapters,
                                            savedNotes = notes,
                                            onAskTeacher = aiVm::askTeacher,
                                            onClearTeacher = aiVm::clearTeacherChat,
                                            onSolveDoubt = aiVm::solveDoubt,
                                            onClearDoubts = aiVm::clearDoubtHistory,
                                            onProcessPhotoToNotes = aiVm::processPhotoToNotes,
                                            onGenerateNotes = aiVm::generateStudyNotes,
                                            onSaveNote = aiVm::saveStudyNote,
                                            onDeleteNote = aiVm::deleteNote,
                                            onAskVoice = aiVm::askVoiceAssistant
                                        )

                                        PrimaryHub.PLANNER -> PlannerHubScreen(
                                            initialTab = plannerInitialTab,
                                            profile = profile,
                                            chapters = chapters,
                                            tasks = tasks,
                                            notifications = notifications,
                                            testAttempts = testAttempts,
                                            timetableState = timetableState,
                                            onGenerateAiSchedule = practiceVm::generateAiTimetable,
                                            onAddOrUpdateTask = { id, subj, ch, topic, schedMillis, mins, prio, type, reset, title ->
                                                mainVm.addOrUpdateTask(
                                                    id = id,
                                                    title = title,
                                                    subject = subj,
                                                    chapter = ch,
                                                    topic = topic,
                                                    scheduledAtMillis = schedMillis,
                                                    durationMinutes = mins,
                                                    priority = prio,
                                                    taskType = type,
                                                    resetReminderAttempts = reset
                                                )
                                            },
                                            onToggleTask = mainVm::toggleTaskCompleted,
                                            onRescheduleTask = mainVm::rescheduleAndResetTaskReminder,
                                            onDeleteTask = mainVm::deleteTask,
                                            onMarkNotificationCompleted = mainVm::markNotificationCompleted,
                                            onClearNotifications = mainVm::clearNotifications,
                                            onOpenAlarms = { overlay = SecondaryOverlay.ALARMS },
                                            onOpenFocus = { overlay = SecondaryOverlay.FOCUS }
                                        )

                                        PrimaryHub.PRACTICE -> PracticeHubScreen(
                                            initialTab = practiceInitialTab,
                                            initialSubject = practiceInitialSubject,
                                            initialTestChapter = practiceInitialChapter,
                                            profile = profile,
                                            chapters = chapters,
                                            tasks = tasks,
                                            studyLogs = studyLogs,
                                            testAttempts = testAttempts,
                                            activeTestSession = activeTestSession,
                                            testGenerationState = testGenerationState,
                                            predictionState = predictionState,
                                            onUpdateChapter = mainVm::updateChapter,
                                            onAddCustomChapter = mainVm::addCustomChapter,
                                            onDeleteCustomChapter = mainVm::deleteCustomChapter,
                                            onAskAiTeacher = { subj, chapterTitle ->
                                                aiInitialSubject = subj
                                                aiInitialPrompt = chapterTitle
                                                aiInitialMode = AiHubMode.TEACHER
                                                activeHub = PrimaryHub.AI_TUTOR
                                            },
                                            onGenerateNotes = { subj, chapterTitle ->
                                                aiInitialSubject = subj
                                                aiInitialPrompt = chapterTitle
                                                aiInitialMode = AiHubMode.NOTES
                                                activeHub = PrimaryHub.AI_TUTOR
                                            },
                                            onStartTest = practiceVm::startMcqOrMockTest,
                                            onSelectAnswer = practiceVm::selectAnswer,
                                            onToggleReview = practiceVm::toggleMarkForReview,
                                            onNavigateQuestion = practiceVm::navigateToQuestion,
                                            onSubmitTest = practiceVm::submitTest,
                                            onExitTest = practiceVm::exitTestSession,
                                            onLogManualStudy = mainVm::logManualStudyTime,
                                            onDeleteStudyLog = mainVm::deleteStudyLog,
                                            onGeneratePrediction = practiceVm::generatePerformancePrediction
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        audioState.alarmRingingLabel?.let { label ->
            ActiveAlarmOverlayDialog(
                alarmLabel = label,
                onStop = mainVm::stopRingingAlarm,
                onSnooze = { mins -> mainVm.snoozeRingingAlarm(mins) }
            )
        }
    }
}
