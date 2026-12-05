package com.example.floatingtask

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.util.Log

object MelodyPlayer {
    private var mediaPlayer: MediaPlayer? = null
    private val timeoutHandler = Handler(Looper.getMainLooper())

    var currentTaskId: Long = -1L
    var currentTaskText: String = ""
    var currentMelody: String = "default"
    var currentMelodyMode: String = "count"
    var currentAudioAttribute: String = "alarm"
    var maxMelodyDurationSec: Int = 600
    var melodyCountPlayStyle: String = "repeat_single"
        private set
    var currentPlayCount: Int = 1
    var targetPlayCount: Int = 1
    var currentMelodyDurationSec: Int = 300
    private var isBusyPlaying: Boolean = false

    fun setMaxMelodyDuration(seconds: Int) {
        maxMelodyDurationSec = if (seconds < 0) 0 else seconds
    }

    fun setMelodyCountPlayStyle(style: String) {
        melodyCountPlayStyle = style
    }

    fun play(
        context: Context,
        melody: String,
        looping: Boolean = false,
        taskId: Long = -1L,
        taskText: String = "",
        audioAttribute: String = "alarm"
    ) {
        val mode = if (looping) "time" else "count"
        play(
            context = context,
            melody = melody,
            melodyMode = mode,
            melodyCount = 1,
            melodyDurationSec = 300,
            taskId = taskId,
            taskText = taskText,
            audioAttribute = audioAttribute
        )
    }

    fun play(
        context: Context,
        melody: String,
        melodyMode: String = "count",
        melodyCount: Int = 1,
        melodyDurationSec: Int = 300,
        taskId: Long = -1L,
        taskText: String = "",
        audioAttribute: String = "alarm"
    ) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val alarmVol = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
        val alarmMax = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        val ringVol = audioManager.getStreamVolume(AudioManager.STREAM_RING)
        val ringMax = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING)
        val notifVol = audioManager.getStreamVolume(AudioManager.STREAM_NOTIFICATION)
        val notifMax = audioManager.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION)
        val musicVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val musicMax = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

        val ringerMode = when (audioManager.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> "SILENT"
            AudioManager.RINGER_MODE_VIBRATE -> "VIBRATE"
            else -> "NORMAL"
        }

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val isPowerSaveMode = powerManager.isPowerSaveMode

        val normMode = when (melodyMode) {
            "once" -> "count"
            "loop" -> "time"
            else -> melodyMode
        }
        val safeCount = if (melodyMode == "once") 1 else (if (melodyCount < 1) 1 else melodyCount)
        val safeDurationSec = if (melodyMode == "loop") 300 else (if (melodyDurationSec <= 0) 300 else melodyDurationSec)

        Log.d(
            "MelodyPlayer",
            "play: $melody, mode: $normMode, count: $safeCount, durSec: $safeDurationSec, taskId: $taskId, audioAttr: $audioAttribute | Volume[Alarm: $alarmVol/$alarmMax, Ring: $ringVol/$ringMax, Notification: $notifVol/$notifMax, Music: $musicVol/$musicMax] | RingerMode: $ringerMode | PowerSaveMode: $isPowerSaveMode"
        )
        AppLogger.log(
            context,
            "MelodyPlayer.play: melody=$melody, mode=$normMode, count=$safeCount, durSec=$safeDurationSec, audioAttribute=$audioAttribute, taskId=$taskId"
        )

        stop() // 既に再生中の場合は停止
        isBusyPlaying = true

        currentTaskId = taskId
        currentTaskText = taskText
        currentMelody = melody
        currentMelodyMode = normMode
        currentAudioAttribute = audioAttribute
        currentPlayCount = 1
        targetPlayCount = safeCount
        currentMelodyDurationSec = safeDurationSec

        try {
            val soundUri: Uri = when {
                melody == "alarm" -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                melody == "chime" -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                melody.startsWith("content://") -> Uri.parse(melody)
                else -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            }

            val isTimeMode = (normMode == "time")

            val usage = when (audioAttribute) {
                "notification" -> AudioAttributes.USAGE_NOTIFICATION
                "media" -> AudioAttributes.USAGE_MEDIA
                else -> AudioAttributes.USAGE_ALARM
            }

            val audioAttributes = AudioAttributes.Builder()
                .setUsage(usage)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            var setupPlayerCallbacks: ((MediaPlayer) -> Unit)? = null
            var handlePlayFinished: (() -> Unit)? = null

            handlePlayFinished = {
                timeoutHandler.removeCallbacksAndMessages(null)
                currentPlayCount++
                if (currentPlayCount <= targetPlayCount) {
                    try {
                        mediaPlayer?.let { mp ->
                            mp.reset()
                            mp.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
                            mp.setDataSource(context, soundUri)
                            mp.setAudioAttributes(audioAttributes)
                            mp.prepare()
                            setupPlayerCallbacks?.invoke(mp)
                            mp.start()
                        } ?: run {
                            stop()
                        }
                    } catch (e: Exception) {
                        Log.e("MelodyPlayer", "Error restarting melody: ${e.message}")
                        stop()
                    }
                } else {
                    stop()
                }
            }

            setupPlayerCallbacks = { mp ->
                timeoutHandler.removeCallbacksAndMessages(null)

                if (isTimeMode) {
                    mp.isLooping = true
                    mp.setOnCompletionListener {
                        stop()
                    }
                    val timeoutMs = safeDurationSec * 1000L
                    if (timeoutMs > 0) {
                        timeoutHandler.postDelayed({
                            if (mediaPlayer == mp) {
                                stop()
                            }
                        }, timeoutMs)
                    }
                } else {
                    // Count mode
                    if (melodyCountPlayStyle == "stop_after_count") {
                        // Mode A: "〇回再生したら止まる" (Seamless looping for audio duration * count)
                        mp.isLooping = true
                        mp.setOnCompletionListener {
                            stop()
                        }
                        val dur = try { mp.duration } catch (_: Exception) { 0 }
                        val audioDur = if (dur > 0) dur.toLong() else 3000L
                        val totalCountDur = audioDur * targetPlayCount
                        val maxDur = if (maxMelodyDurationSec > 0) maxMelodyDurationSec * 1000L else Long.MAX_VALUE
                        val playDurationMs = minOf(totalCountDur, maxDur)

                        if (playDurationMs > 0) {
                            timeoutHandler.postDelayed({
                                if (mediaPlayer == mp) {
                                    stop()
                                }
                            }, playDurationMs)
                        }
                    } else {
                        // Mode B: "1回だけ再生する処理を〇回繰り返す" (repeat_single)
                        mp.isLooping = false
                        mp.setOnCompletionListener {
                            handlePlayFinished?.invoke()
                        }

                        val dur = try { mp.duration } catch (_: Exception) { 0 }
                        val audioDur = if (dur > 0) dur.toLong() else 3000L
                        val maxDur = if (maxMelodyDurationSec > 0) maxMelodyDurationSec * 1000L else Long.MAX_VALUE
                        val playDurationMs = minOf(audioDur, maxDur)

                        if (playDurationMs > 0) {
                            timeoutHandler.postDelayed({
                                if (mediaPlayer == mp) {
                                    try {
                                        if (mp.isPlaying) {
                                            mp.stop()
                                        }
                                    } catch (_: Exception) {}
                                    handlePlayFinished?.invoke()
                                }
                            }, playDurationMs)
                        }
                    }
                }
            }

            mediaPlayer = MediaPlayer().apply {
                setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
                setDataSource(context, soundUri)
                setAudioAttributes(audioAttributes)
                prepare()
                setupPlayerCallbacks?.invoke(this)
                start()
            }
        } catch (e: Exception) {
            Log.e("MelodyPlayer", "Error playing melody: ${e.message}")
            stop()
        }
    }

    fun stop() {
        isBusyPlaying = false
        timeoutHandler.removeCallbacksAndMessages(null)
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
            }
        } catch (e: Exception) {
            Log.e("MelodyPlayer", "Error stopping melody: ${e.message}")
        } finally {
            mediaPlayer = null
            currentTaskId = -1L
            currentTaskText = ""
            currentPlayCount = 1
            targetPlayCount = 1
        }
    }

    fun isPlaying(): Boolean = try {
        isBusyPlaying || mediaPlayer?.isPlaying == true
    } catch (e: Exception) {
        false
    }

    fun isLooping(): Boolean = try {
        mediaPlayer?.isLooping == true
    } catch (e: Exception) {
        false
    }

    fun canSnooze(): Boolean = try {
        isPlaying() && (currentTaskId != -1L || isLooping())
    } catch (e: Exception) {
        false
    }

    fun getCurrentPosition(): Int = try { mediaPlayer?.currentPosition ?: 0 } catch (e: Exception) { 0 }

    fun getDuration(): Int = try { mediaPlayer?.duration ?: 0 } catch (e: Exception) { 0 }
}
