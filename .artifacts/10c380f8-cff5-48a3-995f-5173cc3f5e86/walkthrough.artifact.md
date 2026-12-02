# 全画面モードおよびフローティングウィンドウでの「停止」「スヌーズ」ボタン表示機能の修復結果

アラームやメロディ再生時に、全画面モード（`MainActivity` / `index.html`）およびフローティングウィンドウモード（`FloatingWindowService` / `floating.html`）の画面上に「停止」ボタンと「スヌーズ」ボタンが正しく表示され、ボタン押下時に通知と連携して操作を完了するよう修復しました。

---

## 変更内容の概要

### 1. ネイティブ判定・操作処理の共通化
- **[MelodyPlayer.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/MelodyPlayer.kt)**: `canSnooze(): Boolean` を追加し、アラームタスク発火時（`currentTaskId != -1L`）またはループ再生時にスヌーズ可能であると判定できるように統一しました。
- **[AlarmReceiver.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/AlarmReceiver.kt)**: `showSnoozeStatusNotification` を Companion Object に移動し、全画面およびフローティングウィンドウからのスヌーズ操作時にもスヌーズ通知を生成可能にしました。
- **[MainActivity.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/MainActivity.kt) / [FloatingWindowService.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/FloatingWindowService.kt)**:
  - `@JavascriptInterface fun canSnoozeMelody()` を追加。
  - `stopMelody()` および `snoozeMelody()` で通知のキャンセルの実施、履歴ログ（`PendingHistoryManager`）の書き込み、再生時間の保持を行なうように処理を統一しました。

### 2. Web UI (JavaScript) のスヌーズ表示とDOM同期
- **[app.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/app.js)**:
  - `checkMelodyStatus()` のスヌーズボタン表示判定を `canSnoozeMelody()` に変更し、回数指定（`count`）モードのアラーム再生時でも「スヌーズ」ボタンを表示するように修復しました。
  - メロディ再生時にフローティングウィンドウが折りたたまれている場合は自動的に展開（`toggleFloatingExpand(true)`）し、ユーザーが「停止」「スヌーズ」ボタンを即座に操作できるように変更しました。
- **[floating.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/floating.html)**:
  - `#floatingMelodyBanner` をテンプレート全体で共通化し、履歴モード表示中やタスク0件時を含めて常時DOM上に存在する構造へ変更しました。
  - `render()` 実行直後に `checkMelodyStatus()` を即時評価するように修正し、タスク更新やタイマーカウントダウンによる再描画時にもバナーが消去・非表示にリセットされる問題を解消しました。

---

## 検証結果

### ビルド検証
`app:assembleDebug` を実行し、コンパイルエラーなくビルドが成功することを確認しました。

```text
BUILD SUCCESSFUL in 13s
```
