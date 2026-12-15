# タスクリスト: 全画面メディアビューアへの情報表示モーダル追加

- [x] Android ネイティブ層（Kotlin）の実装
  - [x] `WebMediaHandler.kt` に `getMediaFileInfo(url)` および `shareMedia(url)` を実装
  - [x] `MainActivity.kt` に `@JavascriptInterface` を追加
  - [x] `FloatingWindowService.kt` に `@JavascriptInterface` を追加
- [x] UI / Assets（HTML, CSS, JS）の実装
  - [x] `index.html` にヘッダー情報ボタン（`ℹ️`）とメディア詳細情報モーダル（`mediaInfoModal`）を構築
  - [x] `modal-manager.js` に `openMediaInfoModal`, `closeMediaInfoModal`, `getMediaFileInfo`, `shareCurrentMedia`, `deleteCurrentMedia` を実装
  - [x] `ui-core.js` およびバックボタン処理に `mediaInfoModal` の領域外タップ閉じる・バックボタン処理を追加
- [x] 検証と動作確認
  - [x] コード解析確認
  - [x] `walkthrough.artifact.md` の作成
