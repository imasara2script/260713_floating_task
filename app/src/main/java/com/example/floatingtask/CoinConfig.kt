package com.example.floatingtask

import android.content.Context

object CoinConfig {

    fun getTaskLimitUnlockCost(context: Context): Int {
        return context.resources.getInteger(R.integer.coin_cost_task_limit_unlock)
    }

    fun getExportBackupCost(context: Context): Int {
        return context.resources.getInteger(R.integer.coin_cost_export_backup)
    }

    fun getImportRestoreCost(context: Context): Int {
        return context.resources.getInteger(R.integer.coin_cost_import_restore)
    }

    fun getBannerHideCost(context: Context, days: Int): Int {
        return when (days) {
            1 -> context.resources.getInteger(R.integer.coin_cost_banner_hide_1day)
            7 -> context.resources.getInteger(R.integer.coin_cost_banner_hide_7days)
            30 -> context.resources.getInteger(R.integer.coin_cost_banner_hide_30days)
            else -> days * context.resources.getInteger(R.integer.coin_cost_banner_hide_1day)
        }
    }

    fun getAdLimitBoostCost(context: Context, days: Int): Int {
        return when (days) {
            1 -> context.resources.getInteger(R.integer.coin_cost_ad_limit_boost_1day)
            7 -> context.resources.getInteger(R.integer.coin_cost_ad_limit_boost_7days)
            30 -> context.resources.getInteger(R.integer.coin_cost_ad_limit_boost_30days)
            else -> days * context.resources.getInteger(R.integer.coin_cost_ad_limit_boost_1day)
        }
    }

    fun getFloatingCollapsedUnlockCost(context: Context): Int {
        return context.resources.getInteger(R.integer.coin_cost_floating_collapsed_unlock)
    }

    fun getCost(context: Context, featureKey: String): Int {
        return when (featureKey) {
            "task_limit_unlock" -> getTaskLimitUnlockCost(context)
            "export_backup" -> getExportBackupCost(context)
            "import_restore" -> getImportRestoreCost(context)
            "banner_hide_1d", "banner_hide_1day" -> getBannerHideCost(context, 1)
            "banner_hide_7d", "banner_hide_7days" -> getBannerHideCost(context, 7)
            "banner_hide_30d", "banner_hide_30days" -> getBannerHideCost(context, 30)
            "ad_limit_boost_1d", "ad_limit_boost_1day" -> getAdLimitBoostCost(context, 1)
            "ad_limit_boost_7d", "ad_limit_boost_7days" -> getAdLimitBoostCost(context, 7)
            "ad_limit_boost_30d", "ad_limit_boost_30days" -> getAdLimitBoostCost(context, 30)
            "floating_collapsed_unlock" -> getFloatingCollapsedUnlockCost(context)
            else -> 1
        }
    }

    fun getAllConfigsJson(context: Context): String {
        val tUnlock = getTaskLimitUnlockCost(context)
        val expBackup = getExportBackupCost(context)
        val impRestore = getImportRestoreCost(context)
        val bh1 = getBannerHideCost(context, 1)
        val bh7 = getBannerHideCost(context, 7)
        val bh30 = getBannerHideCost(context, 30)
        val alb1 = getAdLimitBoostCost(context, 1)
        val alb7 = getAdLimitBoostCost(context, 7)
        val alb30 = getAdLimitBoostCost(context, 30)
        val fcUnlock = getFloatingCollapsedUnlockCost(context)

        return """
        {
            "task_limit_unlock": $tUnlock,
            "export_backup": $expBackup,
            "import_restore": $impRestore,
            "banner_hide_1d": $bh1,
            "banner_hide_7d": $bh7,
            "banner_hide_30d": $bh30,
            "ad_limit_boost_1d": $alb1,
            "ad_limit_boost_7d": $alb7,
            "ad_limit_boost_30d": $alb30,
            "floating_collapsed_unlock": $fcUnlock
        }
        """.trimIndent()
    }
}
