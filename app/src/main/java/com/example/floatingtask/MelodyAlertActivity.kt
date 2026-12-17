package com.example.floatingtask

import android.app.KeyguardManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class MelodyAlertActivity : AppCompatActivity() {

    private var taskId: Long = -1L
    private var taskText: String = ""
    private var reminderMsg: String = ""
    private var melody: String = "default"
    private var melodyMode: String = "count"
    private var melodyCount: Int = 1
    private var melodyDurationSec: Int = 300
    private var audioAttribute: String = "alarm"

    private val handler = Handler(Looper.getMainLooper())
    private var secondsElapsed = 0
    private val timerRunnable = object : Runnable {
        override fun run() {
            secondsElapsed++
            updateTimerDisplay()
            handler.postDelayed(this, 1000L)
        }
    }

    private lateinit var timerText: TextView
    private lateinit var titleText: TextView
    private lateinit var snoozeBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 画面ロック上に表示し、画面を点灯させる設定
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(KEYGUARD_SERVICE) as? KeyguardManager
            keyguardManager?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        setContentView(R.layout.activity_melody_alert)

        taskId = intent.getLongExtra("EXTRA_TASK_ID", -1L)
        taskText = intent.getStringExtra("EXTRA_TASK_TEXT") ?: getString(R.string.timer_expired)
        reminderMsg = intent.getStringExtra("EXTRA_REMINDER_MSG") ?: ""
        melody = intent.getStringExtra("EXTRA_MELODY") ?: "default"
        melodyMode = intent.getStringExtra("EXTRA_MELODY_MODE") ?: "count"
        melodyCount = intent.getIntExtra("EXTRA_MELODY_COUNT", 1)
        melodyDurationSec = intent.getIntExtra("EXTRA_MELODY_DURATION", 300)
        audioAttribute = intent.getStringExtra("EXTRA_AUDIO_ATTRIBUTE") ?: "alarm"

        titleText = findViewById(R.id.alertTitleText)
        timerText = findViewById(R.id.alertTimerText)
        val stopBtn = findViewById<Button>(R.id.alertStopBtn)
        snoozeBtn = findViewById<Button>(R.id.alertSnoozeBtn)

        val titleDisplay = if (reminderMsg.isNotEmpty()) {
            "$taskText ($reminderMsg)"
        } else {
            taskText
        }
        titleText.text = titleDisplay

        val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
        val snoozeMinutes = prefs.getInt("snoozeDuration", 1)
        snoozeBtn.text = getString(R.string.btn_snooze, snoozeMinutes).substringBefore(" ") + " +$snoozeMinutes:00"

        stopBtn.setOnClickListener {
            stopAlarm()
        }

        snoozeBtn.setOnClickListener {
            snoozeAlarm(snoozeMinutes)
        }

        // 経過時間タイマー開始
        handler.post(timerRunnable)

        // ストップ・スヌーズ操作がない場合に自動で閉じる (デフォルト値設定ファイルを参照)
        handler.postDelayed({
            if (!isFinishing && !isDestroyed) {
                finish()
            }
        }, AppDefaults.MelodyAlert.AUTO_DISMISS_TIMEOUT_MS)

        // バックボタンで閉じられないように無効化
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Do nothing
            }
        })
    }

    private fun updateTimerDisplay() {
        val mins = secondsElapsed / 60
        val secs = secondsElapsed % 60
        timerText.text = String.format(Locale.US, "-%02d:%02d", mins, secs)
    }

    private fun stopAlarm() {
        handler.removeCallbacksAndMessages(null)
        MelodyPlayer.stop()

        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
        notificationManager.cancelAll()

        if (taskId != -1L) {
            PendingHistoryManager.addPendingHistory(this, taskId, taskText, "ストップ", "stop")
        }
        finish()
    }

    private fun snoozeAlarm(snoozeMinutes: Int) {
        handler.removeCallbacksAndMessages(null)
        MelodyPlayer.stop()

        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
        notificationManager.cancelAll()

        if (taskId != -1L) {
            AlarmScheduler.scheduleTimerAlarm(this, taskId, taskText, snoozeMinutes * 60 * 1000L, melody, melodyMode, audioAttribute, melodyCount, melodyDurationSec)
            val triggerAt = System.currentTimeMillis() + snoozeMinutes * 60 * 1000L
            AlarmReceiver.showSnoozeStatusNotification(this, taskId, taskText, triggerAt)
            PendingHistoryManager.addPendingHistory(this, taskId, taskText, "スヌーズ(${snoozeMinutes}分)", "snooze")
        }
        finish()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
