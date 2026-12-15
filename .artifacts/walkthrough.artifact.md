# 全画面メディアビューアへの情報表示モーダル追加 Walkthrough

履歴画面からタスク完了時の写真／動画を選択して全画面表示した画面（`fullScreenMediaViewer`）に「情報表示ボタン（ℹ️）」を追加し、詳細情報（撮影日時、ファイルサイズ、ピクセル数、動画の長さ）を表示するモーダルと、そのモーダル内からの「共有」および「削除」機能を実装しました。

## 変更内容

### 1. Android ネイティブ層（Kotlin）

#### [WebMediaHandler.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/WebMediaHandler.kt)
- `getMediaFileInfo(url: String): String` を追加: ファイル情報を JSON で返却。
- `shareMedia(url: String)` を追加: 共有インテントを起動。
- `deleteMediaFile(url: String): Boolean` を追加: アプリ内ストレージ（`task_media`）にある実際のファイルの実体を削除し、ストレージ容量の圧迫を防ぎます。

#### [MainActivity.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/MainActivity.kt) & [FloatingWindowService.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/FloatingWindowService.kt)
- `@JavascriptInterface` として `getMediaFileInfo`, `shareMedia`, `deleteMediaFile` を公開しました。

---

### 2. UI / Assets（HTML, CSS, JS）

#### [translations.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/translations.js)
- モーダルタイトル、各情報ラベル、ボタン名、確認ダイアログ文字列を `ja` / `en` 辞書に追加登録（`AGENTS.md` ルール準拠）。

#### [index.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/index.html)
- `#fullScreenMediaViewer` のヘッダーに情報ボタン（`ℹ️`）を追加。
- メディア詳細情報モーダル（`#mediaInfoModal`）を定義。

#### [modal-manager.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/modal-manager.js)
- `deleteCurrentMedia()`: 削除確認モーダル（`zIndex: 11000`）でユーザーが同意した際、履歴データからの削除（`splice` & `saveTasks()`）に加え、ネイティブの `Android.deleteMediaFile(mediaItem.url)` を呼び出して実際のファイルの実体をストレージから削除するように対応しました。

---

## 検証結果

> [!NOTE]
> - **ストレージ実体削除**: 履歴から非表示になるだけでなく、アプリ内ストレージ（`task_media`）の画像／動画ファイル自体も確実に削除される仕様に変更しました。
