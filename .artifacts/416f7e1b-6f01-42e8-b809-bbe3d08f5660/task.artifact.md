# メロディ設定ネイティブダイアログ化および手動リセット統合タスク

- [x] 1. ネイティブダイアログの作成 (XML & Kotlin)
  - [x] `dialog_melody_settings.xml` の作成
  - [x] `WebUIHandler.kt` に `showMelodySettingsDialog` とリスナー・コールバックを追加
  - [x] `MainActivity.kt` と `FloatingWindowService.kt` に JavascriptInterface とコールバックを追加
- [x] 2. Web UI (HTML & JS) の更新
  - [x] `index.html` に「メロディを設定」ボタン (`melodySettingsBtn`) を追加し、インライン `melodyGroup` を整理
  - [x] `modal-manager.js` に `requestMelodySettingsDialog`, `onMelodySettingsSelected`, ボタンテキスト更新関数を追加
- [x] 3. タスク保存とアラーム設定の拡張
  - [x] `task-manager.js` で「リセット方法：手動」のタスクにおける `durationMs`, `startTime`, メロディ設定の保存・アラーム登録 (`Android.setTimerAlarm`) を実装
  - [x] `app.js` での手動リセット時のタイマー再予約処理の確認
- [x] 4. ビルド確認とウォークスルーの作成
  - [x] Gradle ビルドの実行確認
  - [x] `walkthrough.artifact.md` の作成
