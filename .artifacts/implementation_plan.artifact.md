# 全画面メディアビューアへの情報表示モーダル追加（詳細情報・共有・削除）

タスク完了時に添付した写真を履歴画面から選択して全画面表示した画面（`fullScreenMediaViewer`）に、情報表示ボタンを追加します。
ボタン押下時に「撮影日時」「ファイルサイズ」「ピクセル数（動画の場合は長さも）」を表示する情報表示モーダルを開き、そのモーダル内に「共有」および「削除」ボタンを配置します。

## User Review Required

> [!IMPORTANT]
> - メディア情報モーダルは `AGENTS.md` のモーダルルールを遵守します（領域外タップ閉じる、バックボタン対応、キャンセル扱い）。
> - メディアの削除操作時には確認ダイアログを表示し、誤操作を防止します。

## Open Questions

- なし

## Proposed Changes

### 1. ユーザインタフェース・アセット

#### [MODIFY] [index.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/index.html)
- `#fullScreenMediaViewer` のヘッダー部分に情報表示ボタン（`ℹ️` または `情報` ボタン）を追加します。
- メディア詳細情報表示用モーダル（`mediaInfoModal`）を定義します。
  - 表示項目：撮影日時、ファイルサイズ、ピクセル数（幅 x 高さ）、動画の長さ（動画の場合）
  - アクションボタン：「共有」「削除」「閉じる」
  - 領域外タップ閉じるイベントリスナーを設定します。

#### [MODIFY] [modal-manager.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/modal-manager.js)
- `openMediaInfoModal()` / `closeMediaInfoModal()` を実装します。
- `getMediaFileInfo(url)`: `Android.getMediaFileInfo(url)` または JS の `Image` / `video` / `fetch` でファイルサイズ・ピクセル数・動画の長さを取得・整形します。
- モーダル内の「共有」ボタン押下処理（`shareCurrentMedia()`）: Native `Android.shareMedia(url)` または `navigator.share` を呼び出します。
- モーダル内の「削除」ボタン押下処理（`deleteCurrentMedia()`）: 確認ダイアログを表示し、承認時に履歴から該当メディアを削除して `saveTasks()` を実行、モーダルおよびビューアを閉じます。
- `ui-core.js` やバックボタン処理に `mediaInfoModal` の対応を追加します。

### 2. Android ネイティブ連携

#### [MODIFY] [WebMediaHandler.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/WebMediaHandler.kt)
- `getMediaFileInfo(url: String): String`: ファイルサイズ、`BitmapFactory` / `MediaMetadataRetriever` によるピクセル数（幅・高さ）、動画の長さを JSON 形式で返します。
- `shareMedia(url: String)`: `FileProvider` を用いた `Intent.ACTION_SEND`（`image/*` または `video/*`）を実行します。

#### [MODIFY] [MainActivity.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/MainActivity.kt) & [FloatingWindowService.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/FloatingWindowService.kt)
- `@JavascriptInterface` として `getMediaFileInfo(url)` および `shareMedia(url)` を追加・公開します。

## Verification Plan

### Automated Tests
- なし（HTML/CSS/JS/KotlinのWebView連携のため、自動テスト対象外）

### Manual Verification
- 履歴画面からタスク完了時の写真/動画をタップして全画面表示する。
- ヘッダーの「情報」ボタンをタップし、情報表示モーダルが開くことを確認する。
- モーダル内に「撮影日時」「ファイルサイズ」「ピクセル数」（動画の場合は「長さ」）が正しく表示されることを確認する。
- モーダル内の「共有」ボタンをタップし、共有インテントが起動することを確認する。
- モーダル内の「削除」ボタンをタップし、確認ダイアログ経由でメディアが削除されることを確認する。
- モーダル領域外タップおよびバックボタンでモーダルが閉じることを確認する。
