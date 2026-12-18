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
    private var appContext: Context? = null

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
        if (melody == "none") {
            stop("melody is none")
            return
        }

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

        appContext = context.applicationContext
        stop("new play request") // 既に再生中の場合は停止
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
                        Log.d("MelodyPlayer", "Time mode OnCompletionListener fired -> stop()")
                        AppLogger.log(context, "MelodyPlayer: Time mode completion listener fired -> stop()")
                        stop("OnCompletionListener (time mode)")
                    }
                    val effectiveSec = if (maxMelodyDurationSec > 0) minOf(safeDurationSec, maxMelodyDurationSec) else safeDurationSec
                    val timeoutMs = effectiveSec * 1000L
                    Log.d("MelodyPlayer", "Time mode timeout scheduled: safeDurationSec=$safeDurationSec, maxMelodyDurationSec=$maxMelodyDurationSec, effectiveSec=$effectiveSec, timeoutMs=$timeoutMs")
                    AppLogger.log(context, "MelodyPlayer: Time mode timeout scheduled for $effectiveSec sec ($timeoutMs ms)")
                    if (timeoutMs > 0) {
                        timeoutHandler.postDelayed({
                            Log.d("MelodyPlayer", "Time mode timeout triggered ($timeoutMs ms)! Calling stop().")
                            AppLogger.log(context, "MelodyPlayer: Time mode timeout triggered ($timeoutMs ms) -> stop()")
                            stop("Timeout (time mode)")
                        }, timeoutMs)
                    }
                } else {
                    // Count mode
                    if (melodyCountPlayStyle == "stop_after_count") {
                        // Mode A: "〇回再生したら止まる" (Seamless looping for audio duration * count)
                        mp.isLooping = true
                        mp.setOnCompletionListener {
                            Log.d("MelodyPlayer", "Count mode (stop_after_count) OnCompletionListener fired -> stop()")
                            AppLogger.log(context, "MelodyPlayer: Count mode (stop_after_count) completion listener fired -> stop()")
                            stop("OnCompletionListener (count mode stop_after_count)")
                        }
                        val dur = try { mp.duration } catch (_: Exception) { 0 }
                        val audioDur = if (dur > 0) dur.toLong() else 3000L
                        val totalCountDur = audioDur * targetPlayCount
                        val maxDur = if (maxMelodyDurationSec > 0) maxMelodyDurationSec * 1000L else Long.MAX_VALUE
                        val playDurationMs = minOf(totalCountDur, maxDur)

                        Log.d("MelodyPlayer", "Count mode (stop_after_count) scheduled: audioDur=$audioDur, targetCount=$targetPlayCount, totalCountDur=$totalCountDur, maxDur=$maxDur, playDurationMs=$playDurationMs")
                        AppLogger.log(context, "MelodyPlayer: Count mode (stop_after_count) scheduled for $playDurationMs ms")

                        if (playDurationMs > 0) {
                            timeoutHandler.postDelayed({
                                Log.d("MelodyPlayer", "Count mode (stop_after_count) timeout triggered ($playDurationMs ms)! Calling stop()")
                                AppLogger.log(context, "MelodyPlayer: Count mode (stop_after_count) timeout triggered ($playDurationMs ms) -> stop()")
                                stop("Timeout (count mode stop_after_count)")
                            }, playDurationMs)
                        }
                    } else {
                        // Mode B: "1回だけ再生する処理を〇回繰り返す" (repeat_single)
                        mp.isLooping = false
                        mp.setOnCompletionListener {
                            Log.d("MelodyPlayer", "Count mode (repeat_single) OnCompletionListener fired -> handlePlayFinished()")
                            AppLogger.log(context, "MelodyPlayer: Count mode (repeat_single) completion listener fired -> handlePlayFinished()")
                            handlePlayFinished?.invoke()
                        }

                        val dur = try { mp.duration } catch (_: Exception) { 0 }
                        val audioDur = if (dur > 0) dur.toLong() else 3000L
                        val maxDur = if (maxMelodyDurationSec > 0) maxMelodyDurationSec * 1000L else Long.MAX_VALUE
                        val playDurationMs = minOf(audioDur, maxDur)

                        Log.d("MelodyPlayer", "Count mode (repeat_single) single-play timeout scheduled: audioDur=$audioDur, playDurationMs=$playDurationMs, currentCount=$currentPlayCount/$targetPlayCount")
                        AppLogger.log(context, "MelodyPlayer: Count mode (repeat_single) single play scheduled for $playDurationMs ms (count $currentPlayCount/$targetPlayCount)")

                        if (playDurationMs > 0) {
                            timeoutHandler.postDelayed({
                                Log.d("MelodyPlayer", "Count mode (repeat_single) single-play timeout triggered ($playDurationMs ms)!")
                                try {
                                    if (mp.isPlaying) {
                                        mp.stop()
                                    }
                                } catch (_: Exception) {}
                                handlePlayFinished?.invoke()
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
            stop("Error during play")
        }
    }

    fun stop(reason: String = "manual") {
        Log.d("MelodyPlayer", "stop() called. Reason: $reason, currentTaskId=$currentTaskId, isBusyPlaying=$isBusyPlaying, mediaPlayerNotNull=${mediaPlayer != null}")
        AppLogger.log(appContext, "MelodyPlayer.stop: reason=$reason, taskId=$currentTaskId, isBusyPlaying=$isBusyPlaying")
        isBusyPlaying = false
        timeoutHandler.removeCallbacksAndMessages(null)
        try {
            mediaPlayer?.let { mp ->
                try {
                    if (mp.isPlaying) {
                        mp.pause()
                    }
                } catch (_: Exception) {}
                try {
                    mp.stop()
                } catch (_: Exception) {}
                try {
                    mp.reset()
                } catch (_: Exception) {}
                try {
                    mp.release()
                } catch (_: Exception) {}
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
