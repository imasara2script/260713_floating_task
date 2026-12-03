# 全画面モードにおける「ページのタイトル」と「戻るボタン」の固定表示化の計画

全画面モード（MainActivity / WebView）で表示される各画面において、現在は画面全体がスクロールするため「ページのタイトル」や「戻るボタン」がスクロールアウトしてしまいます。
本計画では、どの画面でも「ページのタイトル」と「戻るボタン」が常に上部に固定表示され、その下部のコンテンツ部分のみがスクロールするように修正します。

## ユーザー確認事項
> [!NOTE]
> 各設定・管理画面（`floating-settings.html`, `task-settings.html`, `melody-settings.html`, `history-settings.html`, `permissions.html`, `data-management.html`, `rewards.html`, `developer-settings.html`, `timer-id-list.html`, `design-proposals.html`, `floating-guide.html`）およびメイン画面（`index.html`）のヘッダー部分（タイトルおよび戻るボタン）に CSS の `position: sticky`（または固定ヘッダー構造）を適用し、スクロール時にタイトルと戻るボタンが固定されるようにします。

## 修正対象ファイル

### 各種設定・管理画面 / サブ画面
- [MODIFY] [floating-settings.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/floating-settings.html)
- [MODIFY] [task-settings.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/task-settings.html)
- [MODIFY] [melody-settings.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/melody-settings.html)
- [MODIFY] [history-settings.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/history-settings.html)
- [MODIFY] [permissions.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/permissions.html)
- [MODIFY] [data-management.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/data-management.html)
- [MODIFY] [rewards.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/rewards.html)
- [MODIFY] [developer-settings.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/developer-settings.html)
- [MODIFY] [timer-id-list.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/timer-id-list.html)
- [MODIFY] [design-proposals.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/design-proposals.html)
- [MODIFY] [floating-guide.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/floating-guide.html)

### メイン画面（管理画面 / 各タブ）
- [MODIFY] [index.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/index.html)

## 実装の詳細
1. **サブ画面（設定・管理画面等）**
   - `.header` クラス（または対応するヘッダー要素）に `position: sticky; top: -24px; background: white; z-index: 10; margin: -24px -24px 16px -24px; padding: 24px 24px 12px 24px; border-bottom: 1px solid #eee;` を適用する。
   - これにより、コンテナのパディング内トップにヘッダー（タイトル＆戻るボタン）が固定され、コンテンツのみがスクロールするようになります。

2. **メイン画面（`index.html`）**
   - タスク・履歴・設定の各タブにおけるタイトル、リスト編集ボタン、戻るボタン、およびタブコンテナ（`.tab-container`）を同様に sticky または固定表示させ、スクロール時にタイトルや戻るボタンが隠れないようにします。

## 検証計画
### 手動検証
- アプリをビルド・デプロイし、各画面（メイン画面の各タブ、各種設定画面、データ管理、権限設定、ガイド等）を開き、長くスクロールした際に「ページのタイトル」と「戻るボタン」が常に上部に固定表示され、下のコンテンツのみがスクロールすることを確認する。
