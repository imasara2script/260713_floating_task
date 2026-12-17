package com.example.floatingtask

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.edit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AlarmReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_CANCEL_SNOOZE = "ACTION_CANCEL_SNOOZE"

        fun showSnoozeStatusNotification(context: Context, taskId: Long, taskText: String, triggerAt: Long) {
            val channelId = "snooze_status_channel"
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    channelId,
                    context.getString(R.string.channel_timer_notifications),
                    NotificationManager.IMPORTANCE_LOW
                )
                manager.createNotificationChannel(channel)
            }

            val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
            val timeStr = sdf.format(Date(triggerAt))

            val title = context.getString(R.string.snoozing_prefix, taskText)
            val message = context.getString(R.string.renotify_at_format, timeStr)

            val cancelIntent = Intent(context, AlarmReceiver::class.java).apply {
                action = ACTION_CANCEL_SNOOZE
                putExtra("EXTRA_TASK_ID", taskId)
            }
            val cancelPendingIntent = android.app.PendingIntent.getBroadcast(
                context,
                (taskId % Int.MAX_VALUE).toInt() + 1000000,
                cancelIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .setAutoCancel(false)
                .addAction(0, context.getString(R.string.btn_cancel_snooze), cancelPendingIntent)

            manager.notify("SNOOZE", (taskId % Int.MAX_VALUE).toInt(), builder.build())
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        AppLogger.log(context, "AlarmReceiver: onReceive called with action=$action")

        if (action == Intent.ACTION_BOOT_COMPLETED || action == "android.intent.action.QUICKBOOT_POWERON") {
            // 端末起動時にアラームを再設定
            AlarmScheduler.scheduleMidnightAlarm(context)
            AlarmScheduler.scheduleNoonAlarm(context)

            // 保存されているインターバルアラームを復元
            val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
            val minutes = prefs.getInt("recheckInterval", 0)
            if (minutes > 0) {
                AlarmScheduler.scheduleIntervalAlarm(context, minutes)
            }

            // 未完了タスク通知アラームを復元
            val pendingTaskNotificationsJson = prefs.getString("pendingTaskNotificationsJson", "[]") ?: "[]"
            if (pendingTaskNotificationsJson != "[]") {
                AlarmScheduler.schedulePendingTaskNotifications(context, pendingTaskNotificationsJson)
            }

            // タスクのリマインダーアラームを復元
            try {
                val tasksJson = prefs.getString("tasks", "[]") ?: "[]"
                val jsonArray = org.json.JSONArray(tasksJson)
                val compPrefs = context.getSharedPreferences("task_completion_prefs", Context.MODE_PRIVATE)
                for (i in 0 until jsonArray.length()) {
                    val taskObj = jsonArray.getJSONObject(i)
                    val taskId = taskObj.optLong("id", -1L)
                    val taskText = taskObj.optString("text", "")
                    val completed = taskObj.optBoolean("completed", false)
                    val isCompleted = compPrefs.getBoolean(taskId.toString(), completed)
                    if (taskId != -1L && !isCompleted) {
                        val reminders = taskObj.optJSONArray("reminders")
                        if (reminders != null) {
                            for (j in 0 until reminders.length()) {
                                val rem = reminders.getJSONObject(j)
                                val time = rem.getString("time")
                                val message = rem.optString("message", "")
                                val melody = rem.optString("melody", "default")
                                val melodyMode = rem.optString("melodyMode", "count")
                                val melodyCount = rem.optInt("melodyCount", 1)
                                val melodyDurationSec = rem.optInt("melodyDurationSec", 300)
                                AlarmScheduler.scheduleReminderAlarm(context, taskId, taskText, time, message, melody, melodyMode, melodyCount, melodyDurationSec)
                            }
                        }
                    }
                }
                AppLogger.log(context, "AlarmReceiver: Restored reminder alarms on boot")
            } catch (e: Exception) {
                AppLogger.log(context, "AlarmReceiver: Error restoring reminder alarms on boot: ${e.message}")
            }

            // タイマーの復元は WebView 起動時の checkDailyReset() で行われるため、
            // ここで FloatingWindowService を起動して WebView をロードさせる
            if (Settings.canDrawOverlays(context)) {
                val serviceIntent = Intent(context, FloatingWindowService::class.java).apply {
                    this.action = "ACTION_SHOW"
                }
                context.startForegroundService(serviceIntent)
            }
        } else if (action == "ACTION_TIMER_EXPIRED") {
            val taskId = intent.getLongExtra("EXTRA_TASK_ID", -1L)

            if (taskId != -1L) {
                val firedPrefs = context.getSharedPreferences("alarm_fired_prefs", Context.MODE_PRIVATE)
                firedPrefs.edit().putBoolean("timer_$taskId", true).apply()
            }

            // スヌーズ状態通知を消去
            if (taskId != -1L) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.cancel("SNOOZE", (taskId % Int.MAX_VALUE).toInt())
            }

            // 完了状態をチェック
            val compPrefs = context.getSharedPreferences("task_completion_prefs", Context.MODE_PRIVATE)
            if (compPrefs.getBoolean(taskId.toString(), false)) {
                AppLogger.log(context, "AlarmReceiver: Timer expired but task $taskId is already completed. Skipping notification.")
                return
            }

            val taskText = intent.getStringExtra("EXTRA_TASK_TEXT") ?: context.getString(R.string.timer_expired)
            val melody = intent.getStringExtra("EXTRA_MELODY") ?: "default"
            val melodyMode = intent.getStringExtra("EXTRA_MELODY_MODE") ?: "count"
            val melodyCount = intent.getIntExtra("EXTRA_MELODY_COUNT", 1)
            val melodyDurationSec = intent.getIntExtra("EXTRA_MELODY_DURATION", 300)
            val audioAttribute = intent.getStringExtra("EXTRA_AUDIO_ATTRIBUTE") ?: context.getSharedPreferences("prefs", Context.MODE_PRIVATE).getString("melodyAudioAttribute", "alarm") ?: "alarm"

            val isJa = Locale.getDefault().language == "ja"
            val attrLabel = when (audioAttribute) {
                "notification" -> if (isJa) "通知" else "Notification"
                "media" -> if (isJa) "メディア" else "Media"
                else -> if (isJa) "アラーム" else "Alarm"
            }
            val eventTitle = if (isJa) "通知(オーディオ属性:$attrLabel)" else "Notification (Audio attr: $attrLabel)"

            AppLogger.log(context, "AlarmReceiver: Timer expired, taskText=$taskText, audioAttribute=$audioAttribute, eventTitle=$eventTitle")

            addPendingHistory(context, taskId, taskText, eventTitle, "timer_expired")

            // 完了日時を取得
            val sdf = SimpleDateFormat("MM/dd (E) HH:mm", Locale.getDefault())
            val timestamp = sdf.format(Date())
            val messageWithTime = taskText + context.getString(R.string.timer_completion_time_format, timestamp)

            showNotification(context, context.getString(R.string.timer_expired), messageWithTime, melody, melodyMode, taskId, taskText, audioAttribute, melodyCount, melodyDurationSec)

            val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? android.app.KeyguardManager
            if (keyguardManager?.isKeyguardLocked == true) {
                val alertIntent = Intent(context, MelodyAlertActivity::class.java).apply {
                    putExtra("EXTRA_TASK_ID", taskId)
                    putExtra("EXTRA_TASK_TEXT", taskText)
                    putExtra("EXTRA_MELODY", melody)
                    putExtra("EXTRA_MELODY_MODE", melodyMode)
                    putExtra("EXTRA_MELODY_COUNT", melodyCount)
                    putExtra("EXTRA_MELODY_DURATION", melodyDurationSec)
                    putExtra("EXTRA_AUDIO_ATTRIBUTE", audioAttribute)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                context.startActivity(alertIntent)
            }
        } else if (action == "ACTION_NOON_CHECK" || action == "ACTION_INTERVAL_CHECK") {
            // 正午またはインターバルチェック: 未完了タスクがある場合のみ表示
            val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
            val pendingTaskCount = prefs.getInt("pendingTaskCount", 0)
            val showWhenEmpty = prefs.getBoolean("showWhenEmpty", false)

            AppLogger.log(context, "AlarmReceiver: Processing action=$action, pending=$pendingTaskCount, showWhenEmpty=$showWhenEmpty")

            if (pendingTaskCount > 0 || showWhenEmpty) {
                val isAppInForeground = prefs.getBoolean("isAppInForeground", false)
                val isFloatingVisible = prefs.getBoolean("isFloatingVisible", false)

                // アプリもウィンドウも表示されていない時のみ通知
                if (!isAppInForeground && !isFloatingVisible) {
                    showIntervalNotification(context)
                } else {
                    AppLogger.log(context, "AlarmReceiver: Skip notification (InForeground=$isAppInForeground, FloatVisible=$isFloatingVisible)")
                }

                if (Settings.canDrawOverlays(context)) {
                    try {
                        AppLogger.log(context, "AlarmReceiver: Attempting auto-show service")
                        val serviceIntent = Intent(context, FloatingWindowService::class.java).apply {
                            this.action = "ACTION_SHOW"
                        }
                        context.startForegroundService(serviceIntent)
                    } catch (e: Exception) {
                        AppLogger.log(context, "AlarmReceiver: Auto-show blocked: ${e.message}")
                    }
                } else {
                    AppLogger.log(context, "AlarmReceiver: Skip auto-show (No Overlay permission)")
                }
            } else {
                AppLogger.log(context, "AlarmReceiver: No tasks to show. Rescheduling only.")
            }

            // 次のアラームをスケジュール
            if (action == "ACTION_NOON_CHECK") {
                AlarmScheduler.scheduleNoonAlarm(context)
            } else if (action == "ACTION_INTERVAL_CHECK") {
                val minutes = prefs.getInt("recheckInterval", 0)
                if (minutes > 0) {
                    AlarmScheduler.scheduleIntervalAlarm(context, minutes)
                }
            }
        } else if (action == "ACTION_PENDING_TASKS_CHECK") {
            val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
            val customMessage = intent.getStringExtra("EXTRA_MESSAGE") ?: ""
            val showWhenEmpty = prefs.getBoolean("showWhenEmpty", false)

            // 「経過時間 (duration)」タイプを除外した未完了タスクの有無を判定
            var hasPendingTasks = false
            try {
                val tasksJson = prefs.getString("tasks", "[]") ?: "[]"
                val jsonArray = org.json.JSONArray(tasksJson)
                for (i in 0 until jsonArray.length()) {
                    val taskObj = jsonArray.getJSONObject(i)
                    val type = taskObj.optString("type", "none")
                    val completed = taskObj.optBoolean("completed", false)
                    if (type != "duration" && !completed) {
                        hasPendingTasks = true
                        break
                    }
                }
            } catch (e: Exception) {
                AppLogger.log(context, "AlarmReceiver: Error checking pending tasks: ${e.message}")
            }

            AppLogger.log(context, "AlarmReceiver: ACTION_PENDING_TASKS_CHECK fired. hasPendingTasks=$hasPendingTasks, msg=$customMessage")

            if (hasPendingTasks || showWhenEmpty) {
                val isAppInForeground = prefs.getBoolean("isAppInForeground", false)
                val isFloatingVisible = prefs.getBoolean("isFloatingVisible", false)

                if (!isAppInForeground && !isFloatingVisible) {
                    val title = context.getString(R.string.pending_tasks_notification_title)
                    val body = if (customMessage.isNotEmpty()) customMessage else context.getString(R.string.pending_tasks_notification_body)
                    showSilentNotification(context, title, body)
                }
            }

            // 次回（翌日）の定刻アラームを再スケジュール
            val notificationsJson = prefs.getString("pendingTaskNotificationsJson", "[]") ?: "[]"
            AlarmScheduler.schedulePendingTaskNotifications(context, notificationsJson)
        } else if (action == "ACTION_MIDNIGHT_RESET") {
            AppLogger.log(context, "AlarmReceiver: Midnight reset triggered")
            // AM0時の処理: フローティングサービスを開始してリセットを実行
            if (Settings.canDrawOverlays(context)) {
                val serviceIntent = Intent(context, FloatingWindowService::class.java).apply {
                    putExtra("TRIGGER_RESET", true)
                    this.action = "ACTION_SHOW"
                }
                context.startForegroundService(serviceIntent)
            }

            // 次の日の AM0時を再スケジュール
            AlarmScheduler.scheduleMidnightAlarm(context)
        } else if (intent.action == "ACTION_REMINDER") {
            val taskId = intent.getLongExtra("EXTRA_TASK_ID", -1L)
            val taskText = intent.getStringExtra("EXTRA_TASK_TEXT") ?: ""
            val message = intent.getStringExtra("EXTRA_REMINDER_MSG") ?: ""
            val timeStr = intent.getStringExtra("EXTRA_TIME_STR") ?: ""
            val melody = intent.getStringExtra("EXTRA_MELODY") ?: "default"
            val melodyMode = intent.getStringExtra("EXTRA_MELODY_MODE") ?: "count"
            val melodyCount = intent.getIntExtra("EXTRA_MELODY_COUNT", 1)
            val melodyDurationSec = intent.getIntExtra("EXTRA_MELODY_DURATION", 300)

            val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            AppLogger.log(
                context,
                "AlarmReceiver: ACTION_REMINDER received at $nowStr for taskId=$taskId ($taskText), " +
                "timeStr=$timeStr, msg=$message, melody=$melody, mode=$melodyMode, count=$melodyCount, durSec=$melodyDurationSec"
            )

            if (taskId != -1L && timeStr.isNotEmpty()) {
                val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val firedKey = "reminder_${taskId}_${todayStr}_$timeStr"
                val firedPrefs = context.getSharedPreferences("alarm_fired_prefs", Context.MODE_PRIVATE)
                firedPrefs.edit { putBoolean(firedKey, true) }
                AppLogger.log(context, "AlarmReceiver: Set fired flag $firedKey = true")
            }

            // 完了状態を SharedPreferences からチェック
            val prefs = context.getSharedPreferences("task_completion_prefs", Context.MODE_PRIVATE)
            val isCompleted = prefs.getBoolean(taskId.toString(), false)
            AppLogger.log(context, "AlarmReceiver: Checking completion state for taskId=$taskId -> isCompleted=$isCompleted")

            if (!isCompleted) {
                AppLogger.log(context, "AlarmReceiver: Showing reminder notification for taskId=$taskId ($taskText)")
                showReminderNotification(context, taskText, message, melody, melodyMode, taskId, melodyCount, melodyDurationSec)
                addPendingHistory(context, taskId, taskText + if (message.isNotEmpty()) " ($message)" else "", "リピート", "reminder")

                val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? android.app.KeyguardManager
                if (keyguardManager?.isKeyguardLocked == true) {
                    val alertIntent = Intent(context, MelodyAlertActivity::class.java).apply {
                        putExtra("EXTRA_TASK_ID", taskId)
                        putExtra("EXTRA_TASK_TEXT", taskText)
                        putExtra("EXTRA_REMINDER_MSG", message)
                        putExtra("EXTRA_MELODY", melody)
                        putExtra("EXTRA_MELODY_MODE", melodyMode)
                        putExtra("EXTRA_MELODY_COUNT", melodyCount)
                        putExtra("EXTRA_MELODY_DURATION", melodyDurationSec)
                        putExtra("EXTRA_AUDIO_ATTRIBUTE", "alarm")
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                    context.startActivity(alertIntent)
                }
            } else {
                AppLogger.log(context, "AlarmReceiver: Task $taskId is already completed. Skipping reminder notification.")
            }

            // 翌日のアラームを再スケジュール
            if (timeStr.isNotEmpty()) {
                AppLogger.log(context, "AlarmReceiver: Rescheduling reminder for next day: taskId=$taskId, timeStr=$timeStr")
                AlarmScheduler.scheduleReminderAlarm(context, taskId, taskText, timeStr, message, melody, melodyMode, melodyCount, melodyDurationSec)
            }
        } else if (action == "ACTION_STOP_ALARM") {
            MelodyPlayer.stop()
            val notificationId = intent.getIntExtra("EXTRA_NOTIFICATION_ID", -1)
            val taskId = intent.getLongExtra("EXTRA_TASK_ID", -1L)
            val taskText = intent.getStringExtra("EXTRA_TASK_TEXT") ?: ""
            if (notificationId != -1) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.cancel(notificationId)
            }
            if (taskId != -1L) {
                addPendingHistory(context, taskId, taskText, "ストップ", "stop")
            }
        } else if (action == "ACTION_SNOOZE_ALARM") {
            MelodyPlayer.stop()
            val notificationId = intent.getIntExtra("EXTRA_NOTIFICATION_ID", -1)
            val taskId = intent.getLongExtra("EXTRA_TASK_ID", -1L)
            val taskText = intent.getStringExtra("EXTRA_TASK_TEXT") ?: ""
            val melody = intent.getStringExtra("EXTRA_MELODY") ?: "default"
            val melodyMode = intent.getStringExtra("EXTRA_MELODY_MODE") ?: "count"
            val melodyCount = intent.getIntExtra("EXTRA_MELODY_COUNT", 1)
            val melodyDurationSec = intent.getIntExtra("EXTRA_MELODY_DURATION", 300)

            val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
            val snoozeMinutes = prefs.getInt("snoozeDuration", 5)

            if (notificationId != -1) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.cancel(notificationId)
            }

            if (taskId != -1L) {
                val triggerAt = System.currentTimeMillis() + snoozeMinutes * 60 * 1000L
                // 設定された分後にスヌーズ
                AlarmScheduler.scheduleTimerAlarm(context, taskId, taskText, snoozeMinutes * 60 * 1000L, melody, melodyMode, "alarm", melodyCount, melodyDurationSec)
                showSnoozeStatusNotification(context, taskId, taskText, triggerAt)
                addPendingHistory(context, taskId, taskText, "スヌーズ(${snoozeMinutes}分)", "snooze")
            }
        } else if (action == ACTION_CANCEL_SNOOZE) {
            val taskId = intent.getLongExtra("EXTRA_TASK_ID", -1L)
            if (taskId != -1L) {
                AlarmScheduler.cancelTimerAlarm(context, taskId)
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.cancel("SNOOZE", (taskId % Int.MAX_VALUE).toInt())
            }
        }
    }

    private fun addPendingHistory(context: Context, taskId: Long, text: String, eventName: String, type: String) {
        PendingHistoryManager.addPendingHistory(context, taskId, text, eventName, type)
    }

    private fun showReminderNotification(
        context: Context,
        taskText: String,
        message: String,
        melody: String,
        melodyMode: String,
        taskId: Long,
        melodyCount: Int = 1,
        melodyDurationSec: Int = 300
    ) {
        val title = context.getString(R.string.reminder_title)
        val body = if (message.isNotEmpty()) {
            context.getString(R.string.reminder_body_with_msg, taskText, message)
        } else {
            context.getString(R.string.reminder_body_no_msg, taskText)
        }

        showNotification(context, title, body, melody, melodyMode, taskId, taskText, "alarm", melodyCount, melodyDurationSec)
    }

    private fun showNotification(
        context: Context,
        title: String,
        message: String,
        melody: String,
        melodyMode: String = "count",
        taskId: Long = -1L,
        rawTaskText: String = "",
        audioAttribute: String = "alarm",
        melodyCount: Int = 1,
        melodyDurationSec: Int = 300
    ) {
        if (melody == "none") {
            showSilentNotification(context, title, message)
            return
        }

        val taskName = if (rawTaskText.isNotEmpty()) rawTaskText else message

        val notificationId = System.currentTimeMillis().toInt()
        val channelId = "timer_notifications_${melody.hashCode()}_${melodyMode}_${melodyCount}_$melodyDurationSec"
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelName = when {
                melody == "alarm" -> context.getString(R.string.channel_timer_alarm)
                melody == "chime" -> context.getString(R.string.channel_timer_chime)
                melody.startsWith("content://") -> context.getString(R.string.channel_timer_custom)
                else -> context.getString(R.string.channel_timer_notifications)
            }
            val channel = NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(null, null)
                if (melodyMode == "loop" || melodyMode == "time") {
                    enableVibration(true)
                }
            }
            manager.createNotificationChannel(channel)
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)

        // フルスクリーンインテント（画面ロック時のアラート表示用）
        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? android.app.KeyguardManager
        if (keyguardManager?.isKeyguardLocked == true) {
            val fullScreenIntent = Intent(context, MelodyAlertActivity::class.java).apply {
                putExtra("EXTRA_TASK_ID", taskId)
                putExtra("EXTRA_TASK_TEXT", taskName)
                putExtra("EXTRA_MELODY", melody)
                putExtra("EXTRA_MELODY_MODE", melodyMode)
                putExtra("EXTRA_MELODY_COUNT", melodyCount)
                putExtra("EXTRA_MELODY_DURATION", melodyDurationSec)
                putExtra("EXTRA_AUDIO_ATTRIBUTE", audioAttribute)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val fullScreenPendingIntent = android.app.PendingIntent.getActivity(
                context,
                notificationId + 10,
                fullScreenIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
            builder.setFullScreenIntent(fullScreenPendingIntent, true)
        }

        // MelodyPlayerで再生開始
        MelodyPlayer.play(
            context = context,
            melody = melody,
            melodyMode = melodyMode,
            melodyCount = melodyCount,
            melodyDurationSec = melodyDurationSec,
            taskId = taskId,
            taskText = taskName,
            audioAttribute = audioAttribute
        )

        val isJa = Locale.getDefault().language == "ja"
        if (melodyMode == "loop" || melodyMode == "time") {
            builder.setOngoing(true)
            val minStr = melodyDurationSec / 60
            val secStr = melodyDurationSec % 60
            val timeDesc = if (minStr > 0 && secStr > 0) "${minStr}分${secStr}秒" else if (minStr > 0) "${minStr}分" else "${secStr}秒"
            builder.setSubText(if (isJa) "指定時間(${timeDesc})または停止まで再生" else "Playing until stopped")
        } else {
            builder.setSubText(if (isJa) "指定回数(${melodyCount}回)再生中" else "Playing specified count")
        }

        // 停止ボタン（すべてのモードで表示）
        val stopIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = "ACTION_STOP_ALARM"
            putExtra("EXTRA_NOTIFICATION_ID", notificationId)
            putExtra("EXTRA_TASK_ID", taskId)
            putExtra("EXTRA_TASK_TEXT", taskName)
        }
        val stopPendingIntent = android.app.PendingIntent.getBroadcast(
            context, notificationId + 1, stopIntent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
        builder.addAction(0, context.getString(R.string.btn_stop), stopPendingIntent)

        // スヌーズボタン（taskId が有効な場合のみ表示）
        if (taskId != -1L) {
            val snoozeIntent = Intent(context, AlarmReceiver::class.java).apply {
                action = "ACTION_SNOOZE_ALARM"
                putExtra("EXTRA_NOTIFICATION_ID", notificationId)
                putExtra("EXTRA_TASK_ID", taskId)
                putExtra("EXTRA_TASK_TEXT", taskName)
                putExtra("EXTRA_MELODY", melody)
                putExtra("EXTRA_MELODY_MODE", melodyMode)
                putExtra("EXTRA_MELODY_COUNT", melodyCount)
                putExtra("EXTRA_MELODY_DURATION", melodyDurationSec)
            }
            val snoozePendingIntent = android.app.PendingIntent.getBroadcast(
                context, notificationId + 2, snoozeIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
            val snoozeMinutes = context.getSharedPreferences("prefs", Context.MODE_PRIVATE).getInt("snoozeDuration", 5)
            builder.addAction(0, context.getString(R.string.btn_snooze, snoozeMinutes), snoozePendingIntent)
        }

        val notification = builder.build()
        manager.notify(notificationId, notification)
    }

    private fun showSilentNotification(context: Context, title: String, message: String) {
        val channelId = "timer_notifications_silent"
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, context.getString(R.string.channel_timer_silent), NotificationManager.IMPORTANCE_LOW).apply {
                setSound(null, null)
            }
            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()

        manager.notify(System.currentTimeMillis().toInt(), notification)
    }

    internal fun showIntervalNotification(context: Context) {
        AppLogger.log(context, "AlarmReceiver: showIntervalNotification called")
        val channelId = "interval_notification_channel"
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                context.getString(R.string.floating_window_service_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_interval_body)
                enableLights(true)
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            action = "ACTION_SHOW_FLOATING"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_SHOW_FLOATING", true)
        }
        val pendingIntent = android.app.PendingIntent.getActivity(
            context,
            1001,
            intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(context.getString(R.string.notification_interval_title))
            .setContentText(context.getString(R.string.notification_interval_body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setDefaults(Notification.DEFAULT_ALL)
            .build()

        try {
            manager.notify(1001, notification)
            AppLogger.log(context, "AlarmReceiver: manager.notify successful (ID: 1001)")
        } catch (e: Exception) {
            AppLogger.log(context, "AlarmReceiver: manager.notify failed: ${e.message}")
        }
    }
}