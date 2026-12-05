package com.example.audio

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.alarm.NotificationHelper
import com.example.data.model.AudioTrackOption

class StudyAudioService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> {
                val trackName = intent.getStringExtra(EXTRA_TRACK) ?: AudioTrackOption.RAIN_DEEP_FOCUS.name
                val track = AudioTrackOption.entries.firstOrNull { it.name == trackName }
                    ?: AudioTrackOption.RAIN_DEEP_FOCUS
                NotificationHelper.ensureChannels(this)
                startForeground(NOTIF_ID, buildNotification(track.title, true))
                StudyAudioEngine.startMusicSynthesis(track)
            }
            ACTION_PAUSE -> {
                StudyAudioEngine.pauseMusic()
                val title = StudyAudioEngine.state.value.currentTrack.title
                startForeground(NOTIF_ID, buildNotification(title, false))
            }
            ACTION_STOP -> {
                StudyAudioEngine.stopMusic()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(trackTitle: String, playing: Boolean): android.app.Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPending = PendingIntent.getActivity(
            this, 101, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleIntent = Intent(this, StudyAudioService::class.java).apply {
            action = if (playing) ACTION_PAUSE else ACTION_PLAY
            putExtra(EXTRA_TRACK, StudyAudioEngine.state.value.currentTrack.name)
        }
        val togglePending = PendingIntent.getService(
            this, 102, toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, StudyAudioService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this, 103, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, NotificationHelper.CHANNEL_AUDIO)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("TULE STUDY AI • Study Audio")
            .setContentText(if (playing) "Playing: $trackTitle" else "Paused: $trackTitle")
            .setContentIntent(openPending)
            .setOngoing(playing)
            .addAction(0, if (playing) "Pause" else "Resume", togglePending)
            .addAction(0, "Stop", stopPending)
            .build()
    }

    override fun onDestroy() {
        StudyAudioEngine.stopMusic()
        super.onDestroy()
    }

    companion object {
        private const val NOTIF_ID = 4401
        const val ACTION_PLAY = "com.example.audio.ACTION_PLAY"
        const val ACTION_PAUSE = "com.example.audio.ACTION_PAUSE"
        const val ACTION_STOP = "com.example.audio.ACTION_STOP"
        const val EXTRA_TRACK = "extra_track"

        fun startPlayback(context: Context, track: AudioTrackOption) {
            val intent = Intent(context, StudyAudioService::class.java).apply {
                action = ACTION_PLAY
                putExtra(EXTRA_TRACK, track.name)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun pausePlayback(context: Context) {
            val intent = Intent(context, StudyAudioService::class.java).apply {
                action = ACTION_PAUSE
            }
            context.startService(intent)
        }

        fun stopPlayback(context: Context) {
            val intent = Intent(context, StudyAudioService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
