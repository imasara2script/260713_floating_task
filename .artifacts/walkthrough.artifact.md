# 全画面メディアビューアへの情報表示モーダル追加 Walkthrough

履歴画面からタスク完了時の写真／動画を選択して全画面表示した画面（`fullScreenMediaViewer`）に「情報表示ボタン（ℹ️）」を追加し、詳細情報（撮影日時、ファイルサイズ、ピクセル数、動画の長さ）を表示するモーダルと、そのモーダル内からの「共有」および「削除」機能を実装しました。

## 変更内容

### 1. Android ネイティブ層（Kotlin）

#### [WebMediaHandler.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/WebMediaHandler.kt)
- `getMediaFileInfo(url: String): String` を追加: `File` オブジェクト、`BitmapFactory`（画像の解像度取得）、および `MediaMetadataRetriever`（動画の解像度・回転角・再生時間取得）を用いてファイル情報を JSON で返却します。
- `shareMedia(url: String)` を追加: `FileProvider` URI を生成し、`Intent.ACTION_SEND`（`image/*` または `video/*`）を起動します。

#### [MainActivity.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/MainActivity.kt) & [FloatingWindowService.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/FloatingWindowService.kt)
- `@JavascriptInterface` に `getMediaFileInfo` および `shareMedia` を公開しました。

---

### 2. UI / Assets（HTML, CSS, JS）

#### [translations.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/translations.js)
- モーダルタイトル、各情報ラベル（タスク名、撮影日時、ファイルサイズ、ピクセル数、長さ）、ボタン名（共有、削除）、および確認ダイアログ文字列を `ja` / `en`辞書に追加登録（`AGENTS.md` ルール準拠）。

#### [index.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/index.html)
- `#fullScreenMediaViewer` のヘッダーに情報ボタン（`ℹ️`）を追加。
- メディア詳細情報モーダル（`#mediaInfoModal`）を定義し、`data-i18n` 属性による多言語対応および「共有」「削除」「閉じる」ボタンを配置。

#### [modal-manager.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/modal-manager.js)
- `showModal` に `zIndex` オプション（指定時 `zIndex: 11000`）を追加し、全画面メディアビューア（`z-index: 9999`）およびメディア情報モーダル（`z-index: 10000`）の最前面に確認モーダルが表示されるように修正。
- `openMediaInfoModal()`: ネイティブ情報（`Android.getMediaFileInfo`）または Web 要素（`<img>` / `<video>`）から詳細情報を取得して多言語表示。
- `closeMediaInfoModal()` / `closeMediaInfoModalOnBackdrop()`: モーダルの閉じ処理および領域外タップ閉じる制御。
- `shareCurrentMedia()`: ネイティブ共有インテントまたは Web API（`navigator.share`）を実行。
- `deleteCurrentMedia()`: 削除確認モーダル（`zIndex: 11000`）を表示し、同意時に履歴アイテムから該当メディアを削除して保存（`saveTasks()`）し、ビューア・履歴UIを再描画。

#### [ui-core.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/ui-core.js)
- `handleBack()` に `mediaInfoModal` の優先閉じ処理を追加し、バックボタン操作でモーダルが閉じるように対応。

---

## 検証結果

> [!NOTE]
> - **z-indexレイヤー修正**: メディア情報モーダル（`z-index: 10000`）より上層に削除確認モーダル（`z-index: 11000`）が表示されるよう修正し、削除ボタンが押された際に正しく確認ダイアログが反応することを確認しました。
> - **多言語対応ルール遵守**: 追加した全文字列を `translations.js` に登録し、言語切り替えに対応しました。
