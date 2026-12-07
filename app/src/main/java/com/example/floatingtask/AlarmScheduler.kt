package com.example.floatingtask

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object AlarmScheduler {
    fun scheduleMidnightAlarm(context: Context) {
        scheduleAlarmAt(context, 0, 0, "ACTION_MIDNIGHT_RESET", 0)
    }

    fun scheduleNoonAlarm(context: Context) {
        scheduleAlarmAt(context, 12, 0, "ACTION_NOON_CHECK", 1)
    }

    fun schedulePendingTaskNotifications(context: Context, jsonStr: String) {
        AppLogger.log(context, "AlarmScheduler: schedulePendingTaskNotifications jsonStr=$jsonStr")
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("pendingTaskNotificationsJson", jsonStr).apply()

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        try {
            val jsonArray = org.json.JSONArray(jsonStr)
            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.getJSONObject(i)
                val id = item.optLong("id", i.toLong())
                val timeStr = item.optString("time", "20:00")
                val message = item.optString("message", "")

                val parts = timeStr.split(":")
                if (parts.size == 2) {
                    val hour = parts[0].toIntOrNull() ?: 20
                    val minute = parts[1].toIntOrNull() ?: 0

                    val intent = Intent(context, AlarmReceiver::class.java).apply {
                        action = "ACTION_PENDING_TASKS_CHECK"
                        putExtra("EXTRA_NOTIFICATION_ID", id)
                        putExtra("EXTRA_MESSAGE", message)
                        putExtra("EXTRA_TIME", timeStr)
                    }

                    val requestCode = (id % Int.MAX_VALUE).toInt() + 200000
                    val pendingIntent = PendingIntent.getBroadcast(
                        context,
                        requestCode,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    val calendar = Calendar.getInstance().apply {
                        timeInMillis = System.currentTimeMillis()
                        set(Calendar.HOUR_OF_DAY, hour)
                        set(Calendar.MINUTE, minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                        if (before(Calendar.getInstance())) {
                            add(Calendar.DAY_OF_MONTH, 1)
                        }
                    }

                    setExactAlarm(context, alarmManager, calendar.timeInMillis, pendingIntent)
                }
            }
        } catch (e: Exception) {
            AppLogger.log(context, "AlarmScheduler: Error scheduling pending task notifications: ${e.message}")
        }
    }

    fun scheduleIntervalAlarm(context: Context, minutes: Int) {
        AppLogger.log(context, "AlarmScheduler: Scheduling interval alarm. minutes=$minutes")
        // 設定を保存
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        prefs.edit().putInt("recheckInterval", minutes).apply()

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "ACTION_INTERVAL_CHECK"
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            2,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // minutesが0ならアラームをキャンセル
        if (minutes <= 0) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val triggerAt = System.currentTimeMillis() + minutes * 60 * 1000
        AppLogger.log(context, "AlarmScheduler: Trigger set at ${java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date(triggerAt))}")
        setExactAlarm(context, alarmManager, triggerAt, pendingIntent)
    }

    fun cancelIntervalAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "ACTION_INTERVAL_CHECK"
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            2,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    fun scheduleTimerAlarm(
        context: Context,
        taskId: Long,
        taskText: String,
        durationMs: Long,
        melody: String,
        melodyMode: String = "count",
        audioAttribute: String = "alarm",
        melodyCount: Int = 1,
        melodyDurationSec: Int = 300
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "ACTION_TIMER_EXPIRED"
            putExtra("EXTRA_TASK_ID", taskId)
            putExtra("EXTRA_TASK_TEXT", taskText)
            putExtra("EXTRA_MELODY", melody)
            putExtra("EXTRA_MELODY_MODE", melodyMode)
            putExtra("EXTRA_MELODY_COUNT", melodyCount)
            putExtra("EXTRA_MELODY_DURATION", melodyDurationSec)
            putExtra("EXTRA_AUDIO_ATTRIBUTE", audioAttribute)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (taskId % Int.MAX_VALUE).toInt(), // requestCodeとしてtaskIdの剰余を使用
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerAt = System.currentTimeMillis() + durationMs
        setExactAlarm(context, alarmManager, triggerAt, pendingIntent)
    }

    fun cancelTimerAlarm(context: Context, taskId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "ACTION_TIMER_EXPIRED"
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (taskId % Int.MAX_VALUE).toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun scheduleReminderAlarm(
        context: Context,
        taskId: Long,
        taskText: String,
        timeStr: String,
        message: String,
        melody: String = "default",
        melodyMode: String = "count",
        melodyCount: Int = 1,
        melodyDurationSec: Int = 300
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "ACTION_REMINDER"
            putExtra("EXTRA_TASK_ID", taskId)
            putExtra("EXTRA_TASK_TEXT", taskText)
            putExtra("EXTRA_REMINDER_MSG", message)
            putExtra("EXTRA_TIME_STR", timeStr)
            putExtra("EXTRA_MELODY", melody)
            putExtra("EXTRA_MELODY_MODE", melodyMode)
            putExtra("EXTRA_MELODY_COUNT", melodyCount)
            putExtra("EXTRA_MELODY_DURATION", melodyDurationSec)
        }
        
        // requestCodeは taskId と時刻文字列のハッシュを組み合わせて一意にする
        val requestCode = (taskId.toString() + timeStr).hashCode()
        
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val parts = timeStr.split(":").map { it.toInt() }
        val hour = parts[0]
        val minute = parts[1]
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val triggerAt = calendar.timeInMillis
        val now = System.currentTimeMillis()
        val delaySec = (triggerAt - now) / 1000
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) alarmManager.canScheduleExactAlarms() else true

        AppLogger.log(
            context,
            "AlarmScheduler: scheduleReminderAlarm for taskId=$taskId ($taskText), timeStr=$timeStr, " +
            "targetTime=${sdf.format(java.util.Date(triggerAt))}, delaySec=${delaySec}s, requestCode=$requestCode, " +
            "canScheduleExactAlarms=$canExact"
        )

        setExactAlarm(context, alarmManager, triggerAt, pendingIntent)
    }

    fun cancelReminderAlarms(context: Context, taskId: Long, timeStrings: List<String>) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        timeStrings.forEach { timeStr ->
            val intent = Intent(context, AlarmReceiver::class.java).apply {
                action = "ACTION_REMINDER"
            }
            val requestCode = (taskId.toString() + timeStr).hashCode()
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            val exists = pendingIntent != null
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
            AppLogger.log(
                context,
                "AlarmScheduler: cancelReminderAlarms for taskId=$taskId, timeStr=$timeStr, " +
                "requestCode=$requestCode, pendingIntentExisted=$exists"
            )
        }
    }

    private fun setExactAlarm(context: Context, alarmManager: AlarmManager, triggerAt: Long, pendingIntent: PendingIntent) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) alarmManager.canScheduleExactAlarms() else true
        val methodUsed: String
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (canExact) {
                methodUsed = "setExactAndAllowWhileIdle"
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            } else {
                methodUsed = "setAndAllowWhileIdle(EXACT_PERMISSION_MISSING)"
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        } else {
            methodUsed = "setExactAndAllowWhileIdle"
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pendingIntent
            )
        }
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
        AppLogger.log(context, "AlarmScheduler: setExactAlarm executed using $methodUsed for triggerAt=${sdf.format(java.util.Date(triggerAt))}")
    }

    private fun scheduleAlarmAt(context: Context, hour: Int, minute: Int, actionStr: String, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = actionStr
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val calendar = Calendar.getInstance().apply {
            timeInMillis = System.currentTimeMillis()
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            // 指定時刻を過ぎている場合は翌日に設定
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        }
    }
}
