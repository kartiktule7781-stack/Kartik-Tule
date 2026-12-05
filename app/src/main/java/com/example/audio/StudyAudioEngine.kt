package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.util.Log
import com.example.R
import com.example.data.model.AlarmToneOption
import com.example.data.model.AudioTrackOption
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private const val TAG = "StudyAudioEngine"
private const val SAMPLE_RATE = 22050

data class AudioPlayerState(
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val currentTrack: AudioTrackOption = AudioTrackOption.RAIN_DEEP_FOCUS,
    val volume: Float = 0.72f,
    val isRepeat: Boolean = true,
    val isShuffle: Boolean = false,
    val elapsedSeconds: Int = 0,
    val alarmRingingLabel: String? = null,
    val activeAlarmId: String? = null,
    val errorMessage: String? = null
)

object StudyAudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(AudioPlayerState())
    val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    private var musicJob: Job? = null
    private var timerJob: Job? = null
    private var alarmPlayer: MediaPlayer? = null
    private var previewPlayer: MediaPlayer? = null

    fun selectTrack(track: AudioTrackOption, autoPlay: Boolean = false, context: Context? = null) {
        val wasPlaying = _state.value.isPlaying
        _state.value = _state.value.copy(
            currentTrack = track,
            elapsedSeconds = 0,
            errorMessage = null
        )
        if (wasPlaying || autoPlay) {
            if (context != null) {
                StudyAudioService.startPlayback(context, track)
            } else {
                startMusicSynthesis(track)
            }
        }
    }

    fun setVolume(volume: Float) {
        _state.value = _state.value.copy(volume = volume.coerceIn(0f, 1f))
    }

    fun toggleRepeat() {
        _state.value = _state.value.copy(isRepeat = !_state.value.isRepeat)
    }

    fun toggleShuffle() {
        _state.value = _state.value.copy(isShuffle = !_state.value.isShuffle)
    }

    fun playNextTrack(context: Context? = null) {
        val tracks = AudioTrackOption.entries
        val current = _state.value.currentTrack
        val next = if (_state.value.isShuffle) {
            tracks.filter { it != current }.randomOrNull() ?: tracks.first()
        } else {
            val idx = (tracks.indexOf(current) + 1) % tracks.size
            tracks[idx]
        }
        selectTrack(next, autoPlay = true, context = context)
    }

    fun startMusicSynthesis(track: AudioTrackOption = _state.value.currentTrack) {
        stopMusicInternal(resetElapsed = false, markPaused = false)
        _state.value = _state.value.copy(
            currentTrack = track,
            isPlaying = false,
            isPaused = false,
            errorMessage = null
        )

        musicJob = scope.launch {
            var audioTrack: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)

                audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                audioTrack.play()
                if (audioTrack.playState != AudioTrack.PLAYSTATE_PLAYING) {
                    throw IllegalStateException("AudioTrack failed to enter playing state")
                }

                _state.value = _state.value.copy(isPlaying = true, isPaused = false, errorMessage = null)
                startElapsedTimer()

                val chunk = ShortArray(2048)
                var b0 = 0.0; var b1 = 0.0; var b2 = 0.0
                var lp = 0.0
                var phase1 = 0.0; var phase2 = 0.0; var phase3 = 0.0
                var noteTimer = 0
                var chordIndex = 0
                val pianoChords = arrayOf(
                    doubleArrayOf(261.63, 329.63, 392.00, 493.88),
                    doubleArrayOf(220.00, 261.63, 329.63, 392.00),
                    doubleArrayOf(174.61, 220.00, 261.63, 349.23),
                    doubleArrayOf(196.00, 246.94, 293.66, 392.00)
                )
                var env = 0.0

                while (isActive) {
                    val activeTrack = _state.value.currentTrack
                    val vol = _state.value.volume
                    for (i in chunk.indices) {
                        val white = Random.nextDouble(-1.0, 1.0)
                        b0 = 0.99765 * b0 + white * 0.0990460
                        b1 = 0.96300 * b1 + white * 0.2965164
                        b2 = 0.57000 * b2 + white * 1.0526913
                        val pink = (b0 + b1 + b2 + white * 0.1848) * 0.16
                        lp = lp * 0.92 + pink * 0.08

                        val sampleVal = when (activeTrack) {
                            AudioTrackOption.RAIN_DEEP_FOCUS -> {
                                phase1 += 2.0 * PI * 110.0 / SAMPLE_RATE
                                phase2 += 2.0 * PI * 164.81 / SAMPLE_RATE
                                val pad = 0.08 * sin(phase1) + 0.05 * sin(phase2)
                                val droplet = if (Random.nextDouble() < 0.0009) Random.nextDouble(-0.25, 0.25) else 0.0
                                lp * 1.15 + pink * 0.35 + pad + droplet
                            }
                            AudioTrackOption.RAIN_ON_WINDOW -> {
                                val droplet = if (Random.nextDouble() < 0.0022) Random.nextDouble(-0.32, 0.32) else 0.0
                                lp * 0.8 + pink * 0.55 + droplet
                            }
                            AudioTrackOption.CALM_NATURE -> {
                                phase1 += 2.0 * PI * 0.12 / SAMPLE_RATE
                                val swell = 0.45 + 0.35 * sin(phase1)
                                lp * swell + pink * 0.22 * swell
                            }
                            AudioTrackOption.DEEP_FOCUS_AMBIENCE -> {
                                phase1 += 2.0 * PI * 136.1 / SAMPLE_RATE
                                phase2 += 2.0 * PI * 204.15 / SAMPLE_RATE
                                phase3 += 2.0 * PI * 272.2 / SAMPLE_RATE
                                (0.28 * sin(phase1) + 0.16 * sin(phase2) + 0.10 * sin(phase3)) + lp * 0.2
                            }
                            AudioTrackOption.RELAXING_INSTRUMENTAL,
                            AudioTrackOption.PIANO_STUDY,
                            AudioTrackOption.LOFI_INSTRUMENTAL -> {
                                if (noteTimer <= 0) {
                                    noteTimer = SAMPLE_RATE * 2
                                    chordIndex = (chordIndex + 1) % pianoChords.size
                                    env = 1.0
                                }
                                noteTimer--
                                env *= 0.99982
                                val freqs = pianoChords[chordIndex]
                                phase1 += 2.0 * PI * freqs[0] / SAMPLE_RATE
                                phase2 += 2.0 * PI * freqs[1] / SAMPLE_RATE
                                phase3 += 2.0 * PI * freqs[2] / SAMPLE_RATE
                                val chord = (0.22 * sin(phase1) + 0.16 * sin(phase2) + 0.12 * sin(phase3)) * env
                                val warmth = if (activeTrack == AudioTrackOption.LOFI_INSTRUMENTAL) lp * 0.35 else lp * 0.12
                                chord + warmth
                            }
                        }

                        val scaled = (sampleVal * vol * 0.75).coerceIn(-0.98, 0.98)
                        chunk[i] = (scaled * 32767).toInt().toShort()
                    }
                    audioTrack.write(chunk, 0, chunk.size)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Audio synthesis failed", e)
                _state.value = _state.value.copy(
                    isPlaying = false,
                    isPaused = false,
                    errorMessage = "Audio playback unavailable: ${e.localizedMessage ?: "error"}"
                )
            } finally {
                timerJob?.cancel()
                try {
                    audioTrack?.stop()
                    audioTrack?.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun startElapsedTimer() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (isActive) {
                delay(1000L)
                if (_state.value.isPlaying) {
                    _state.value = _state.value.copy(elapsedSeconds = _state.value.elapsedSeconds + 1)
                }
            }
        }
    }

    fun pauseMusic() {
        stopMusicInternal(resetElapsed = false, markPaused = true)
    }

    fun stopMusic() {
        stopMusicInternal(resetElapsed = true, markPaused = false)
    }

    private fun stopMusicInternal(resetElapsed: Boolean, markPaused: Boolean) {
        musicJob?.cancel()
        musicJob = null
        timerJob?.cancel()
        timerJob = null
        _state.value = _state.value.copy(
            isPlaying = false,
            isPaused = markPaused,
            elapsedSeconds = if (resetElapsed) 0 else _state.value.elapsedSeconds
        )
    }

    fun previewTone(context: Context, tone: AlarmToneOption, volumePercent: Int) {
        stopTonePreview()
        val resId = when (tone) {
            AlarmToneOption.DIGITAL_CHIME -> R.raw.tule_alarm_chime
            AlarmToneOption.SOFT_PULSE -> R.raw.tule_notif_chime
            AlarmToneOption.RAIN_WAKE -> R.raw.tule_alarm_chime
        }
        try {
            val vol = (volumePercent.coerceIn(10, 100) / 100f)
            previewPlayer = MediaPlayer.create(context.applicationContext, resId)?.apply {
                setVolume(vol, vol)
                setOnCompletionListener { mp ->
                    mp.release()
                    if (previewPlayer == mp) previewPlayer = null
                }
                start()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to preview tone", e)
        }
    }

    fun previewNotificationChime(context: Context) {
        stopTonePreview()
        try {
            previewPlayer = MediaPlayer.create(context.applicationContext, R.raw.tule_notif_chime)?.apply {
                setVolume(0.85f, 0.85f)
                setOnCompletionListener { mp ->
                    mp.release()
                    if (previewPlayer == mp) previewPlayer = null
                }
                start()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to preview notification chime", e)
        }
    }

    fun stopTonePreview() {
        try {
            previewPlayer?.stop()
            previewPlayer?.release()
        } catch (_: Exception) {
        }
        previewPlayer = null
    }

    fun startAlarmChime(context: Context, alarmId: String, label: String, volumePercent: Int) {
        stopAlarmChime()
        _state.value = _state.value.copy(
            alarmRingingLabel = label,
            activeAlarmId = alarmId
        )
        try {
            val vol = (volumePercent.coerceIn(15, 100) / 100f)
            val player = MediaPlayer()
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            val afd = context.applicationContext.resources.openRawResourceFd(R.raw.tule_alarm_chime)
            player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            player.isLooping = true
            player.setVolume(vol, vol)
            player.prepare()
            player.start()
            alarmPlayer = player
        } catch (e: Exception) {
            Log.e(TAG, "Failed to play alarm chime", e)
        }
    }

    fun stopAlarmChime() {
        try {
            alarmPlayer?.stop()
            alarmPlayer?.release()
        } catch (_: Exception) {
        }
        alarmPlayer = null
        _state.value = _state.value.copy(
            alarmRingingLabel = null,
            activeAlarmId = null
        )
    }
}
