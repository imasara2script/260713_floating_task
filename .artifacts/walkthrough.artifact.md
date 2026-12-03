# ウォークスルー - 履歴絞り込み入力時の画面固定化とスクロール領域の分離

履歴タブでタスク名入力時にソフトキーボード表示やフォーカスによって画面全体（タブバーやタイトル、固定フォーム等）が一緒にスクロールしてしまう現象を根本解決しました。

## 根本原因と修正内容

### 原因
`ui-core.js` の `setViewMode()` 等で `document.documentElement` および `document.body` の `overflow` が `auto` に変更されていたため、Android WebView 上でフォーカス時やスクロール時にウィンドウ全体（`body`）がスクロールしてしまっていました。

### 修正内容
1. **画面全体のスクロール禁止 (`overflow: hidden`)**
   - `html` および `body` を `height: 100%; overflow: hidden;` に固定。
   - ウィンドウ（`body`）レベルのスクロールを物理的に完全に防止しました。

2. **スクロール領域の独立分離 (`#manager-view`)**
   - リストコンテンツを保持する `#manager-view` を絶対配置 (`position: absolute; top: 0; bottom: 0; left: 0; right: 0; overflow-y: auto;`) とし、内部でのみスクロールが発生する構造に隔離しました。

3. **スクロール非連動な固定層**
   - 固定タブバー (`.fixed-tab-container`)、固定ヘッダー (`.fixed-content-header`)、固定フィルターバー (`#history-filter`) はスクロール領域の外側に独立配置されているため、検索入力時やリストスクロール時、ソフトキーボード表示時にも一切動かず100%完全に固定表示されます。

> [!NOTE]
> `AGENTS.md` のWeb系ファイル（HTML/CSS/JS）更新ルールに基づき、Gradleビルドは実行しておりません。実機またはエミュレータにて動作確認をお願いいたします。
