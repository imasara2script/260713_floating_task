package com.example.floatingtask

/**
 * アプリ全体のデフォルト値を集中管理するオブジェクト
 */
object AppDefaults {

    /**
     * メロディ/アラート画面 (MelodyAlertActivity) に関するデフォルト設定
     */
    object MelodyAlert {
        /**
         * ストップ・スヌーズ操作がない場合に自動でアクティビティを閉じるまでの時間 (ミリ秒)
         */
        const val AUTO_DISMISS_TIMEOUT_MS: Long = 3 * 60_000L
    }

    /**
     * タスクのリセット方法に関するデフォルト設定
     */
    object TaskResetMethod {
        /**
         * タスクのデフォルトリセット方法 ("auto": 自動, "manual": 手動)
         */
        const val DEFAULT_RESET_METHOD: String = "auto"

        /**
         * 自動リセット選択時のデフォルト周期 ("daily": 毎日, "weekly": 毎週, "monthly": 毎月, "yearly": 毎年)
         */
        const val DEFAULT_AUTO_RESET_INTERVAL: String = "daily"

        /**
         * 毎日自動リセット時のデフォルト時刻
         */
        const val DEFAULT_AUTO_RESET_TIME: String = "--:--"

        /**
         * 手動リセット選択時のデフォルト期間 (年, 月, 週, 日, 時, 分, 秒)
         */
        const val DEFAULT_MANUAL_YEARS: Int = 0
        const val DEFAULT_MANUAL_MONTHS: Int = 0
        const val DEFAULT_MANUAL_WEEKS: Int = 0
        const val DEFAULT_MANUAL_DAYS: Int = 0
        const val DEFAULT_MANUAL_HOURS: Int = 0
        const val DEFAULT_MANUAL_MINUTES: Int = 0
        const val DEFAULT_MANUAL_SECONDS: Int = 0
    }
}
