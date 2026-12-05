package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.alarm.NotificationHelper
import com.example.alarm.StudyAlarmScheduler
import com.example.data.model.StudentProfile
import com.example.data.model.StudyLanguage
import com.example.firebase.onGoogleSignInClicked
import com.example.firebase.signOutUser
import com.example.ui.components.GlassCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.SuccessGreen

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    profile: StudentProfile,
    isSignedInWithGoogle: Boolean,
    googleEmailOrName: String?,
    onSaveProfile: (StudentProfile) -> Unit,
    onPreviewNotifChime: () -> Unit,
    onResetLocalData: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var name by remember(profile.studentName) { mutableStateOf(profile.studentName) }
    var examDate by remember(profile.examDateIso) { mutableStateOf(profile.examDateIso) }
    var dailyMins by remember(profile.dailyTargetMinutes) { mutableIntStateOf(profile.dailyTargetMinutes) }
    var quietHours by remember(profile.quietHoursEnabled) { mutableStateOf(profile.quietHoursEnabled) }
    var quietStart by remember(profile.quietStartHour) { mutableIntStateOf(profile.quietStartHour) }
    var quietEnd by remember(profile.quietEndHour) { mutableIntStateOf(profile.quietEndHour) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var authMsg by remember { mutableStateOf<String?>(null) }

    var hasNotifPerm by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
    val exactAlarmOk = StudyAlarmScheduler.canScheduleExactAlarms(context)
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasNotifPerm = it
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            GlassCard(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Text("Student Profile & Preferences", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Student Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = examDate,
                    onValueChange = { examDate = it },
                    label = { Text("HSC Exam Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Text("Daily Target: ${dailyMins / 60}h ${dailyMins % 60}m", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = dailyMins.toFloat(),
                    onValueChange = { dailyMins = (it.toInt() / 30) * 30 },
                    valueRange = 60f..480f
                )
                Text("Language", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudyLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = profile.preferredLanguage == lang,
                            onClick = { onSaveProfile(profile.copy(preferredLanguage = lang)) },
                            label = { Text(if (lang == StudyLanguage.MARATHI) "Marathi (मराठी)" else "English") },
                            modifier = Modifier.testTag("settings_lang_${lang.name.lowercase()}")
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Futuristic Dark Blue Theme", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = profile.darkThemeEnabled,
                        onCheckedChange = { onSaveProfile(profile.copy(darkThemeEnabled = it)) },
                        modifier = Modifier.testTag("settings_dark_theme_switch")
                    )
                }
                Button(
                    onClick = {
                        onSaveProfile(
                            profile.copy(
                                studentName = name.trim().ifBlank { "Student" },
                                examDateIso = examDate.trim().ifBlank { "2027-02-20" },
                                dailyTargetMinutes = dailyMins
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_profile_settings_button")
                ) { Text("Save Profile Changes") }
            }
        }

        // Reminders & Quiet Hours + Sound Preview
        item {
            GlassCard(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Text("Smart Reminders & Chime", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable 3-Attempt Task Reminders", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = profile.remindersEnabled,
                        onCheckedChange = { onSaveProfile(profile.copy(remindersEnabled = it)) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Quiet Hours (No alerts overnight)", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = quietHours,
                        onCheckedChange = {
                            quietHours = it
                            onSaveProfile(profile.copy(quietHoursEnabled = it))
                        }
                    )
                }
                if (quietHours) {
                    Text("Quiet Window: ${quietStart}:00 to ${quietEnd}:00", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = quietStart.toFloat(),
                        onValueChange = {
                            quietStart = it.toInt()
                            onSaveProfile(profile.copy(quietStartHour = quietStart))
                        },
                        valueRange = 20f..23f
                    )
                    Slider(
                        value = quietEnd.toFloat(),
                        onValueChange = {
                            quietEnd = it.toInt()
                            onSaveProfile(profile.copy(quietEndHour = quietEnd))
                        },
                        valueRange = 4f..8f
                    )
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onPreviewNotifChime,
                    modifier = Modifier.fillMaxWidth().testTag("preview_notif_chime_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Preview Original Notification Chime")
                }
            }
        }

        // Android System Permissions & Limitations
        item {
            GlassCard(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = ElectricBlue)
                    Text("Android Permissions & Limitations", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        enabled = !hasNotifPerm,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (hasNotifPerm) "Notifications OK" else "Allow Notifs")
                    }
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                            }
                        },
                        enabled = !exactAlarmOk,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (exactAlarmOk) "Exact Alarms OK" else "Exact Alarm")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Note: Android Do Not Disturb, OEM battery-saver modes, and manually force-stopping the app in System Settings can delay background alarms until reopened.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Cloud Auth & Data Management
        item {
            GlassCard(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Text("Account & Cloud Sync", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                if (isSignedInWithGoogle) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SuccessGreen)
                        Text("Signed in: ${googleEmailOrName ?: "Google Account"}", color = SuccessGreen)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            signOutUser(credentialManager, scope) {
                                authMsg = "Signed out cleanly."
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                } else {
                    Button(
                        onClick = {
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = { authMsg = "Connected Google Cloud Sync!" },
                                onAuthError = { authMsg = it },
                                scope = scope
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("settings_google_sign_in")
                    ) { Text("Connect Google Account for Sync") }
                }
                authMsg?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = ElectricBlue)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showClearConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorCoral),
                    modifier = Modifier.fillMaxWidth().testTag("clear_local_data_button")
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear Local Study Data")
                }
            }
        }

        // Beginner APK Build Guide & Brand Info
        item {
            GlassCard(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Build, contentDescription = null, tint = ElectricBlue)
                    Text("Export APK & About TULE STUDY AI", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "To install on a physical Android phone: Export the project from AI Studio (Settings > Export ZIP or Push to GitHub), open it in Android Studio, wait for Gradle sync, and select Build > Build Bundle(s) / APK(s) > Build APK(s).",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "TULE STUDY AI • TULE TECHNOLOGIES\n\"Study Smart. Learn Better. Achieve More.\"",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricBlue
                )
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Local Study Records?") },
            text = { Text("This deletes locally cached tasks, notes, alarms, and session logs on this device.") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetLocalData()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorCoral)
                ) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
