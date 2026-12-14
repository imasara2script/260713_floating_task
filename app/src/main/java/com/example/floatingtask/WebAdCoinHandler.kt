package com.example.floatingtask

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.WebView
import androidx.core.content.edit
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TaskLimitManager {
    @Volatile
    var isLimitUnlockedByReward: Boolean = false
}

class WebAdCoinHandler(private val activity: Activity, private val webView: WebView) {
    private val context: Context = activity.applicationContext

    private data class LoadedRewardedAd(
        val ad: RewardedAd,
        val loadedTimestamp: Long
    )

    private val loadedAds = mutableListOf<LoadedRewardedAd>()
    @Volatile
    private var activeLoadingCount = 0

    val isAdLoading: Boolean
        get() = activeLoadingCount > 0

    var isAdFree: Boolean = false
        private set
    val isLimitUnlockedByReward: Boolean
        get() = TaskLimitManager.isLimitUnlockedByReward
    private var lastRewardType: String? = null
    private var pendingShowType: String? = null
    private var lastAdDismissTimestamp: Long = 0L
    
    private val mainHandler = Handler(Looper.getMainLooper())
    private val autoReloadRunnable = Runnable {
        AppLogger.log(context, "Auto-reloading expired rewarded ad")
        ensureAdStock()
    }

    init {
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        isAdFree = prefs.getBoolean("isAdFree", false)
        if (prefs.contains("isLimitUnlockedByReward")) {
            prefs.edit { remove("isLimitUnlockedByReward") }
        }
    }

    private fun cleanupExpiredAds() {
        val now = System.currentTimeMillis()
        val iterator = loadedAds.iterator()
        while (iterator.hasNext()) {
            val item = iterator.next()
            if (now >= item.loadedTimestamp + 30 * 60 * 1000L) {
                AppLogger.log(context, "Rewarded ad expired (30 mins passed). Removing...")
                iterator.remove()
            }
        }
    }

    private fun ensureAdStock() {
        if (isAdFree) return
        activity.runOnUiThread {
            cleanupExpiredAds()
            val targetStock = if (getAdLoadTiming() == "startup") getAdStockCount() else 1
            while (loadedAds.size + activeLoadingCount < targetStock) {
                loadRewardedAdInternal()
            }
        }
    }

    private fun loadRewardedAdInternal() {
        activeLoadingCount++
        val adRequest = AdRequest.Builder().build()
        RewardedAd.load(
            activity,
            BuildConfig.ADMOB_REWARDED_UNIT_ID,
            adRequest,
            object : RewardedAdLoadCallback() {
                override fun onAdFailedToLoad(adError: LoadAdError) {
                    activity.runOnUiThread {
                        activeLoadingCount = (activeLoadingCount - 1).coerceAtLeast(0)
                        pendingShowType?.let { type ->
                            val escapedMsg = adError.message.replace("'", "\\'")
                            webView.evaluateJavascript("onAdFailed('$type', ${adError.code}, '$escapedMsg');", null)
                            pendingShowType = null
                        }
                        
                        cleanupExpiredAds()
                        if (getAdLoadTiming() == "startup" && loadedAds.isEmpty() && activeLoadingCount == 0 && pendingShowType == null) {
                            mainHandler.removeCallbacks(autoReloadRunnable)
                            mainHandler.postDelayed(autoReloadRunnable, 30 * 1000L)
                        } else if (getAdLoadTiming() == "startup") {
                            ensureAdStock()
                        }
                    }
                }

                override fun onAdLoaded(ad: RewardedAd) {
                    activity.runOnUiThread {
                        activeLoadingCount = (activeLoadingCount - 1).coerceAtLeast(0)
                        cleanupExpiredAds()
                        loadedAds.add(LoadedRewardedAd(ad, System.currentTimeMillis()))
                        
                        pendingShowType?.let { type ->
                            showRewardedAdWithType(type)
                            pendingShowType = null
                        }
                        
                        if (getAdLoadTiming() == "startup") {
                            ensureAdStock()
                        }
                    }
                }
            },
        )
    }

    fun loadRewardedAd() {
        if (isAdFree) return
        mainHandler.removeCallbacks(autoReloadRunnable)
        ensureAdStock()
    }

    fun showRewardedAdWithType(type: String) {
        activity.runOnUiThread {
            lastRewardType = type
            val now = System.currentTimeMillis()
            val elapsed = now - lastAdDismissTimestamp
            val cooldown = 10000L // 10 seconds
            if (lastAdDismissTimestamp > 0 && elapsed < cooldown) {
                val remainingSec = ((cooldown - elapsed) / 1000).toInt().coerceAtLeast(1)
                AppLogger.log(context, "Ad cooldown active. Remaining: ${remainingSec}s")
                webView.evaluateJavascript("onAdCooldown('$type', $remainingSec);", null)
                mainHandler.postDelayed({
                    showRewardedAdWithType(type)
                }, cooldown - elapsed)
                return@runOnUiThread
            }

            cleanupExpiredAds()
            if (loadedAds.isNotEmpty()) {
                val loadedItem = loadedAds.removeAt(0)
                val ad = loadedItem.ad
                mainHandler.removeCallbacks(autoReloadRunnable)
                
                ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                    override fun onAdDismissedFullScreenContent() {
                        AppLogger.log(context, "Rewarded ad dismissed: type=$lastRewardType")
                        lastAdDismissTimestamp = System.currentTimeMillis()
                        if (getAdLoadTiming() == "startup") {
                            ensureAdStock()
                        }
                    }

                    override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                        AppLogger.log(context, "Rewarded ad failed to show: ${adError.message}")
                        val escapedMsg = adError.message.replace("'", "\\'")
                        webView.evaluateJavascript("onAdFailed('$lastRewardType', ${adError.code}, '$escapedMsg');", null)
                        if (getAdLoadTiming() == "startup") {
                            ensureAdStock()
                        }
                    }
                }
                
                ad.show(activity) { _ ->
                    AppLogger.log(context, "Rewarded ad reward earned: type=$lastRewardType")
                    if (lastRewardType == "limit") {
                        TaskLimitManager.isLimitUnlockedByReward = true
                        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
                        if (prefs.contains("isLimitUnlockedByReward")) {
                            prefs.edit { remove("isLimitUnlockedByReward") }
                        }
                        webView.evaluateJavascript("onRewardEarned('limit');", null)
                    } else if (lastRewardType == "coin") {
                        val remaining = earnCoin()
                        webView.evaluateJavascript("onRewardEarned('coin', $remaining);", null)
                    } else if (lastRewardType != null) {
                        webView.evaluateJavascript("onRewardEarned('$lastRewardType');", null)
                    }
                }

                if (getAdLoadTiming() == "startup") {
                    ensureAdStock()
                }
            } else {
                if (lastAdDismissTimestamp > 0) {
                    AppLogger.log(context, "Rewarded ad NOT loaded after cooldown: type=$type. Triggering no fill (Code 3).")
                    webView.evaluateJavascript("onAdFailed('$type', 3, 'No fill after cooldown');", null)
                    lastAdDismissTimestamp = 0L
                } else {
                    AppLogger.log(context, "Rewarded ad NOT loaded: type=$type. Setting pendingShowType.")
                    pendingShowType = type
                    webView.evaluateJavascript("onAdLoading('$type');", null)
                    loadRewardedAd()
                }
            }
        }
    }

    fun getAdLoadTiming(): String {
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        return prefs.getString("adLoadTiming", "startup") ?: "startup"
    }

    fun setAdLoadTiming(timing: String) {
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        prefs.edit { putString("adLoadTiming", timing) }
        
        if (timing == "startup") {
            ensureAdStock()
        } else {
            mainHandler.removeCallbacks(autoReloadRunnable)
        }
    }

    fun getAdStockCount(): Int {
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        return prefs.getInt("adStockCount", 1).coerceIn(1, 3)
    }

    fun setAdStockCount(count: Int) {
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        prefs.edit { putInt("adStockCount", count.coerceIn(1, 3)) }
        if (getAdLoadTiming() == "startup") {
            ensureAdStock()
        }
    }

    fun isSystemDateRolledBack(): Boolean {
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val lastBonusDate = prefs.getString("lastBonusDate", "") ?: ""
        val lastAdDate = prefs.getString("lastAdDate", "") ?: ""
        val lastAppDate = prefs.getString("lastAppDate", "") ?: ""

        val dates = listOf(lastBonusDate, lastAdDate, lastAppDate).filter { it.isNotEmpty() }
        for (d in dates) {
            if (today < d) {
                AppLogger.log(context, "System date rollback detected: today ($today) is before recorded date ($d)")
                webView.post {
                    webView.evaluateJavascript("showModal(getTranslation('msg_date_rollback_error'), { hideCancel: true, icon: 'warning' });", null)
                }
                return true
            }
        }
        if (lastAppDate.isEmpty() || today > lastAppDate) {
            prefs.edit { putString("lastAppDate", today) }
        }
        return false
    }

    fun getCoins(): Int {
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        return prefs.getInt("coins", 0)
    }

    fun getMaxDailyAdCount(): Int {
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        val expiry = prefs.getLong("adLimitBoostExpiry", 0L)
        if (expiry > System.currentTimeMillis()) {
            return 20
        }
        return 10
    }

    fun canEarnCoinToday(): Boolean {
        if (isSystemDateRolledBack()) return false
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val lastAdDate = prefs.getString("lastAdDate", "")
        val dailyCount = if (lastAdDate == today) prefs.getInt("dailyAdCount", 0) else 0
        return dailyCount < getMaxDailyAdCount()
    }

    fun getRemainingDailyAdCount(): Int {
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val lastAdDate = prefs.getString("lastAdDate", "")
        val dailyCount = if (lastAdDate == today) prefs.getInt("dailyAdCount", 0) else 0
        return (getMaxDailyAdCount() - dailyCount).coerceAtLeast(0)
    }

    fun earnCoin(): Int {
        val maxLimit = getMaxDailyAdCount()
        if (isSystemDateRolledBack()) return getRemainingDailyAdCount()
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        val coins = prefs.getInt("coins", 0)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val lastAdDate = prefs.getString("lastAdDate", "")
        var dailyCount = if (lastAdDate == today) prefs.getInt("dailyAdCount", 0) else 0

        dailyCount++
        prefs.edit {
            putInt("coins", coins + 1)
            putString("lastAdDate", today)
            putInt("dailyAdCount", dailyCount)
        }
        return maxLimit - dailyCount
    }

    fun consumeCoinAmount(amount: Int): Boolean {
        if (isAdFree) return true
        if (isSystemDateRolledBack()) return false
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        val coins = prefs.getInt("coins", 0)
        if (coins >= amount) {
            prefs.edit { putInt("coins", coins - amount) }
            return true
        }
        webView.post {
            webView.evaluateJavascript("showModal(getTranslation('msg_insufficient_coins'), { hideCancel: true, icon: 'warning' });", null)
        }
        return false
    }

    fun consumeCoin(): Boolean {
        return consumeCoinAmount(1)
    }

    fun isBannerHidden(): Boolean {
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        val expiry = prefs.getLong("bannerHideExpiry", 0L)
        return expiry > System.currentTimeMillis()
    }

    fun hideBannerByCoin(days: Int, cost: Int = 0): Boolean {
        val actualCost = if (cost > 0) cost else CoinConfig.getBannerHideCost(context, days)
        if (!consumeCoinAmount(actualCost)) return false
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val currentExpiry = prefs.getLong("bannerHideExpiry", 0L)
        val baseTime = if (currentExpiry > now) currentExpiry else now
        val newExpiry = baseTime + days * 24L * 60L * 60L * 1000L
        prefs.edit { putLong("bannerHideExpiry", newExpiry) }

        activity.runOnUiThread {
            if (activity is MainActivity) {
                activity.updateBannerVisibility()
            }
        }
        return true
    }

    fun boostAdLimitByCoin(days: Int, cost: Int = 0): Boolean {
        val actualCost = if (cost > 0) cost else CoinConfig.getAdLimitBoostCost(context, days)
        if (!consumeCoinAmount(actualCost)) return false
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val currentExpiry = prefs.getLong("adLimitBoostExpiry", 0L)
        val baseTime = if (currentExpiry > now) currentExpiry else now
        val newExpiry = baseTime + days * 24L * 60L * 60L * 1000L
        prefs.edit { putLong("adLimitBoostExpiry", newExpiry) }
        return true
    }

    fun checkDailyCoinBonus(): Boolean {
        if (isSystemDateRolledBack()) return false
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val lastBonusDate = prefs.getString("lastBonusDate", "")

        if (lastBonusDate != today) {
            val coins = prefs.getInt("coins", 0)
            prefs.edit {
                putInt("coins", coins + 1)
                putString("lastBonusDate", today)
            }
            return true
        }
        return false
    }

    fun isRewardedAdReady(): Boolean {
        cleanupExpiredAds()
        if (loadedAds.isEmpty()) {
            if (getAdLoadTiming() == "startup" && activeLoadingCount == 0) {
                ensureAdStock()
            }
            return false
        }
        return true
    }

    fun isRewardedAdLoading(): Boolean = isAdLoading

    fun getRewardedAdExpiryTime(): Long {
        cleanupExpiredAds()
        val first = loadedAds.firstOrNull() ?: return 0L
        return first.loadedTimestamp + 30 * 60 * 1000L
    }

    fun isTaskLimitUnlocked(): Boolean = isAdFree || TaskLimitManager.isLimitUnlockedByReward

    fun isBannerHiddenEffective(): Boolean = isAdFree || isBannerHidden()

    fun unlockLimitByCoin(): Boolean {
        val cost = CoinConfig.getTaskLimitUnlockCost(context)
        if (consumeCoinAmount(cost)) {
            TaskLimitManager.isLimitUnlockedByReward = true
            val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
            if (prefs.contains("isLimitUnlockedByReward")) {
                prefs.edit { remove("isLimitUnlockedByReward") }
            }
            return true
        }
        return false
    }

    fun getCoinCost(featureKey: String): Int = CoinConfig.getCost(context, featureKey)

    fun getCoinConfigs(): String = CoinConfig.getAllConfigsJson(context)

    fun setAdFree(enabled: Boolean) {
        isAdFree = enabled
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        prefs.edit { putBoolean("isAdFree", enabled) }
    }

    fun getBannerHideExpiry(): Long {
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        return prefs.getLong("bannerHideExpiry", 0L)
    }

    fun getAdLimitBoostExpiry(): Long {
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        return prefs.getLong("adLimitBoostExpiry", 0L)
    }
}
