package com.example.floatingtask

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import androidx.core.content.edit
import org.json.JSONObject
import java.security.MessageDigest

class WebSettingsHandler(
    private val context: Context,
    private val adCoinHandler: WebAdCoinHandler,
    private val listener: SettingsActionListener
) {

    interface SettingsActionListener {
        fun onPremiumUnlocked()
    }

    fun updateFloatingSettingsExtended(
        cX: Int, cY: Int, cScale: Float, showEmpty: Boolean, moveC: Boolean,
        eX: Int, eY: Int, eScale: Float, moveE: Boolean,
        width: Int, height: Int, showClose: Boolean,
        displayTaskCount: Int, scrollTaskCount: Int,
        showCheckedToggle: Boolean, scrollButtonType: String,
        allowDrag: Boolean, allowDragCollapsed: Boolean,
        showHistoryButton: Boolean, navType: String, keepService: Boolean,
        menuActionDelay: Int, checkedHideDelay: Int,
        expandOnUnlock: Boolean,
        expandOnMelody: Boolean = false,
        isCustomized: Boolean = true,
        collapsedTimerFormat: String = "default"
    ) {
        android.util.Log.d("WebSettingsHandler", "updateFloatingSettingsExtended: menuActionDelay=$menuActionDelay, checkedHideDelay=$checkedHideDelay, expandOnUnlock=$expandOnUnlock, expandOnMelody=$expandOnMelody, isCustomized=$isCustomized, collapsedTimerFormat=$collapsedTimerFormat")
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        prefs.edit {
            putInt("floatCollapsedX", cX)
            putInt("floatCollapsedY", cY)
            putFloat("floatCollapsedScale", cScale)
            putString("collapsedTimerFormat", collapsedTimerFormat)
            putBoolean("showWhenEmpty", showEmpty)
            putBoolean("alwaysMoveCollapsed", moveC)
            putBoolean("allowDragCollapsed", allowDragCollapsed)
            putBoolean("isFloatingSizeCustomized", isCustomized)

            putInt("floatExpandedX", eX)
            putInt("floatExpandedY", eY)
            putFloat("floatExpandedScale", eScale)
            putBoolean("alwaysMoveExpanded", moveE)

            putInt("floatWidth", width)
            putInt("floatHeight", height)
            putBoolean("showCloseButtonExpanded", showClose)
            putBoolean("keepServiceOnClose", keepService)
            putBoolean("showCheckedToggle", showCheckedToggle)
            putBoolean("showHistoryButton", showHistoryButton)
            putString("navType", navType)
            putInt("menuActionDelay", menuActionDelay)
            putInt("checkedHideDelay", checkedHideDelay)
            putBoolean("expandOnUnlock", expandOnUnlock)
            putBoolean("expandOnMelody", expandOnMelody)
            putInt("floatHeight", height)
            putBoolean("showCloseButtonExpanded", showClose)
            putBoolean("keepServiceOnClose", keepService)
            putBoolean("showCheckedToggle", showCheckedToggle)
            putBoolean("showHistoryButton", showHistoryButton)
            putString("navType", navType)
            putInt("menuActionDelay", menuActionDelay)
            putInt("checkedHideDelay", checkedHideDelay)
            putBoolean("allowDrag", allowDrag)
            putString("scrollButtonType", scrollButtonType)
            putInt("displayTaskCount", displayTaskCount)
            putInt("scrollTaskCount", scrollTaskCount)

            // 互換性のための古いキーも更新しておく
            putInt("floatX", eX)
            putInt("floatY", eY)
            putFloat("floatScale", eScale)
        }.let { 
            // KTX edit has no commit parameter in this version? 
            // Let's use the standard API for a guaranteed sync save.
            prefs.edit()
                .putInt("menuActionDelay", menuActionDelay)
                .putInt("checkedHideDelay", checkedHideDelay)
                .commit()
        }
        // サービスが実行中なら更新を通知
        val intent = Intent(context, FloatingWindowService::class.java)
        intent.action = "ACTION_UPDATE_SETTINGS"
        context.startService(intent)
    }

    fun updateFloatingSettings(x: Int, y: Int, width: Int, height: Int, scale: Float) {
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        prefs.edit {
            putInt("floatX", x)
            putInt("floatY", y)
            putInt("floatWidth", width)
            putInt("floatHeight", height)
            putFloat("floatScale", scale)
        }
        // サービスが実行中なら更新を通知
        val intent = Intent(context, FloatingWindowService::class.java)
        intent.action = "ACTION_UPDATE_SETTINGS"
        context.startService(intent)
    }

    fun getDisplayMetrics(): String {
        val dm = Resources.getSystem().displayMetrics
        val json = JSONObject()
        json.put("widthPixels", dm.widthPixels)
        json.put("heightPixels", dm.heightPixels)
        json.put("density", dm.density)
        return json.toString()
    }

    fun schedulePendingTaskNotifications(jsonStr: String) {
        AlarmScheduler.schedulePendingTaskNotifications(context, jsonStr)
    }

    fun submitUnlockCode(code: String): Boolean {
        val salt = BuildConfig.PREMIUM_CODE_SALT
        val expectedHash = BuildConfig.PREMIUM_CODE_HASH

        val inputWithSalt = code + salt
        val hashedInput = sha256(inputWithSalt)

        if (hashedInput == expectedHash) {
            adCoinHandler.setAdFree(true)
            listener.onPremiumUnlocked()
            return true
        }
        return false
    }

    fun setAppLanguage(languageCode: String) {
        val appLocale: androidx.core.os.LocaleListCompat = if (languageCode == "system") {
            androidx.core.os.LocaleListCompat.getEmptyLocaleList()
        } else {
            androidx.core.os.LocaleListCompat.forLanguageTags(languageCode)
        }
        androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(appLocale)
    }

    fun getSystemLanguage(): String {
        return java.util.Locale.getDefault().language
    }

    fun setHistorySetting(key: String, value: String) {
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        prefs.edit { putString(key, value) }
    }

    fun getAudioVolumeInfo(): String {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
        val json = JSONObject()
        json.put("notificationVolume", audioManager.getStreamVolume(android.media.AudioManager.STREAM_NOTIFICATION))
        json.put("notificationMaxVolume", audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_NOTIFICATION))
        json.put("alarmVolume", audioManager.getStreamVolume(android.media.AudioManager.STREAM_ALARM))
        json.put("alarmMaxVolume", audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_ALARM))
        json.put("mediaVolume", audioManager.getStreamVolume(android.media.AudioManager.STREAM_MUSIC))
        json.put("mediaMaxVolume", audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC))
        return json.toString()
    }

    fun setAudioVolume(streamTypeStr: String, volume: Int): Boolean {
        return try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
            val streamType = when (streamTypeStr) {
                "notification" -> android.media.AudioManager.STREAM_NOTIFICATION
                "alarm" -> android.media.AudioManager.STREAM_ALARM
                "media" -> android.media.AudioManager.STREAM_MUSIC
                else -> return false
            }
            val maxVol = audioManager.getStreamMaxVolume(streamType)
            val targetVol = volume.coerceIn(0, maxVol)
            audioManager.setStreamVolume(streamType, targetVol, android.media.AudioManager.FLAG_SHOW_UI)
            true
        } catch (e: Exception) {
            AppLogger.log(context, "Error setting audio volume: ${e.message}")
            false
        }
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
