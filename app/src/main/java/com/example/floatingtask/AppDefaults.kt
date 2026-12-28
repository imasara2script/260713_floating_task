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
     * Web/HTML表示に関するデフォルト設定
     */
    object WebDefaults {
        const val DEFAULT_HTML_PATH: String = "file:///android_asset/index.html"
        const val PREF_KEY_CUSTOM_HTML_PATH: String = "custom_html_path"
    }
}
