# メロディ設定用ネイティブダイアログへの移行および「リセット方法：手動」への統合計画

メロディ設定フォーム（メロディ選択、再生方法、再生回数/時間、オーディオ属性など）を従来のインラインHTMLフォームから、今後複数の箇所から共通して呼び出し可能な**ネイティブダイアログ形式**へと移行します。これにより、「リセット方法：手動」のタスクを含め、任意の場所から「メロディを設定」ボタン等で共通ダイアログを呼び出して設定できるようにします。

---

## 変更内容の概要

### 1. メロディ設定用ネイティブダイアログ (XML & Kotlin)
- **レイアウト XML (`dialog_melody_settings.xml`)**:
  - メロディ選択（なし、デフォルト、アラーム、チャイム）、再生方法（回数 / 時間）、再生回数入力、再生時間設定ボタン、オーディオ属性選択を含むダイアログ用レイアウトを作成。
- **Android ブリッジ (`WebUIHandler.kt`, `MainActivity.kt`, `FloatingWindowService.kt`)**:
  - `showMelodySettingsDialog(melody, melodyMode, melodyCount, melodyDurationParts, audioAttribute)` メソッドを追加。
  - 決定時に `onMelodySettingsSelected(...)` JavaScript 関数を呼び出して設定結果を反映。

### 2. Web UI & JS 連携 (index.html & modal-manager.js)
- `index.html`:
  - インラインの `melodyGroup` を、ネイティブダイアログを呼び出すための「メロディを設定」ボタン（`<button id="melodySettingsBtn" onclick="requestMelodySettingsDialog()">`）に置き換える（または共通化）。
- `modal-manager.js`:
  - `requestMelodySettingsDialog()` / `onMelodySettingsSelected(...)` を実装。
  - 現在のタスクのメロディ設定状態を保持するオブジェクト `currentMelodySettings` を管理し、ボタンのテキスト（例: `アラーム音 (回数: 3)` 等）を動的に更新。

### 3. タスク保存 & アラーム予約 (`task-manager.js` & `app.js`)
- 「リセット方法：手動」かつ設定期間が有効なタスクについて、設定されたメロディ設定および期間からミリ秒を算出し、`Android.setTimerAlarm` によるタイマー/アラームをスケジュール。

---

## 変更予定ファイル一覧

### 1. ネイティブレイアウト & ブリッジ
#### [NEW] [dialog_melody_settings.xml](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/res/layout/dialog_melody_settings.xml)
#### [MODIFY] [WebUIHandler.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/WebUIHandler.kt)
#### [MODIFY] [MainActivity.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/MainActivity.kt)
#### [MODIFY] [FloatingWindowService.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/FloatingWindowService.kt)

### 2. Web UI & ロジック
#### [MODIFY] [index.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/index.html)
#### [MODIFY] [modal-manager.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/modal-manager.js)
#### [MODIFY] [task-manager.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/task-manager.js)
#### [MODIFY] [app.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/app.js)

---

## 検証計画
1. Gradle ビルドがエラーなく成功することを確認。
2. 「リセット方法：手動」を選択した際、「メロディを設定」ボタンが表示され、タップすると専用のネイティブダイアログが立ち上がることを確認。
3. ダイアログでメロディや再生方法を設定して保存し、期間経過後にアラームが正常に鳴ることを確認。
