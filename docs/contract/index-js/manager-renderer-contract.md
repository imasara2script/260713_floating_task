# Manager Renderer 画面連携規約 (View Contract)

本書は、`index.html` のデザイン（HTML構造・CSS）を差し替える際、メインのタスク一覧描画およびタイマー更新を担う `manager-renderer.js` の動的機能やデータ連動を壊さないための連携規約（契約仕様）を定義します。

---

## 1. 概要

`index.html` のタスク一覧画面の見た目（レイアウト、カードデザイン、カラー、SVGアイコン等）を自由に差し替えることができますが、`manager-renderer.js` が参照・操作する **必須要素ID**, **データ属性**, **イベントハンドラー名**, **動的生成クラス名** は維持する必要があります。

---

## 2. 変えてはいけないもの (MUST KEEP)

以下の要素・属性・関数名・クラス名は `manager-renderer.js` と密結合しているため、`index.html` 差し替え時にも **必ず維持** してください。

### 2.1 必須 DOM ID 一覧

| ID | 役割・用途 | 注意点 |
| :--- | :--- | :--- |
| `managerTaskList` | タスク一覧 (`<ul>`) の描画・動的挿入先コンテナ | 内側にタスク項目 `<li>` やグループヘッダーが動的挿入されます |
| `btn-toggle-edit` | リスト編集/完了切り替えボタン | JSからテキスト表記および `btn-secondary` / `btn-primary` クラスが切替制御されます |
| `#addTaskTrigger button` | タスク追加ボタン（右下FAB等） | JSから `data-limit-reached`, `aria-label`, `title`, スタイル属性が動的に更新されます |
| `history-content` | 履歴表示領域コンテナ | 表示状態 (`display === 'block'`) の判定で参照されます |

### 2.2 必須データ属性 (Data Attributes)

JSが要素の識別やピンポイント更新（毎秒のタイマー数値書き換え）を行うために参照する必須属性です。

- **`data-id="${t.id}"`** : 各タスクの `<li>` 要素に必須。並べ替え、ドラッグ操作、クリックイベントのターゲット特定に使用されます。
- **`data-task-id="${t.id}"`** : タイマーバッジ `<span class="timer-badge">` に必須。1秒ごとのタイマー更新 (`updateTimersOnly`) で特定のバッジをピンポイント更新するために参照されます。

### 2.3 HTML側から呼び出す JavaScript グローバル関数名

`manager-renderer.js` が生成するHTMLや周辺UIから呼び出される以下の関数名は変更しないでください。

- `render()` : タスク一覧全体の再描画
- `updateTimersOnly()` : 1秒ごとのタイマーテキスト・期限切れ状態のみの高速更新
- `editTask(taskId)` : タスク編集モーダルの起動
- `toggleTask(taskId)` : タスク完了/未完了の切り替え（またはコメント入力モーダル起動）
- `repeatTimer(taskId)` : タイマーの手動リピート実行
- `toggleTimerDisplayMode()` : カウントダウン ⇔ 終了予定時刻 の表示モード切り替え
- `toggleExportSelection(taskId)` : エクスポートモード時の選択チェック切り替え
- `toggleDeleteSelection(taskId)` : まめて削除モード時の選択チェック切り替え

### 2.4 JS内部で動的生成・参照される CSS クラス名

`manager-renderer.js` はタスク一覧描画時に以下のクラス名を動的に付与・判定します。CSS 側でスタイル定義を変更することは自由ですが、クラス名自体は維持してください。

#### タスクカード・アイテム関連クラス
- `.task-item` : 各タスクの `<li>` 要素
- `.timer-active` : タイマーが動いている未完了タスクに付与されるクラス
- `.task-text` : タスク名テキストを表示する `<span>`
- `.completed` : 完了済みタスクテキストに付与されるクラス
- `.editable` : 編集可能なタスクテキスト要素
- `.drag-handle` : 並べ替えモード時のドラッグ用ハンドル要素 (`<span class="drag-handle">`)

#### タイマー・状態バッジ関連クラス
- `.timer-badge` / `.manager-timer-badge` : タイマー時間を表示するバッジ要素
- `.timer-expired` : タイマーが期限切れ（0秒経過）した際にバッジに付与される警戒クラス

#### 操作・入力コントロール関連クラス
- `.task-checkbox` : タスク完了/選択用チェックボックス (`<input type="checkbox">`)
- `.task-comment-btn` : チェック時にコメント記入モーダルを起動するアイコンボタン
- `.task-repeat-btn` : リピート実行用アイコンボタン

#### ヘッダー・グループ関連クラス
- `.pending-summary-banner` : ソート順「なし」選択時に最上部に固定表示される未完タスク件数バナー
- `.group-header` : 曜日・デイリーごとのグループ見出し `<li>`

---

## 3. 変えてよいもの (SAFE TO CHANGE)

`index.html` 差し替え時、以下の要素は自由に変更・カスタマイズが可能です。

### 3.1 スタイル・CSS デザイン全般
- タスクカード（`.task-item`）の背景色、文字色、フォント、余白、影（box-shadow）、角丸（border-radius）
- 並べ替え時のアニメーションやドラッグ中のスタイル
- タイマーバッジ（`.timer-badge`）や期限切れ（`.timer-expired`）の配色・デザイン
- CSS変数（Design Tokens）の定義

### 3.2 HTML構造・レイアウト
- `#managerTaskList` を囲む親要素（`.card` や `.task-container` 等）の自由な配置・デザイン
- タスク追加ボタン (`#addTaskTrigger`) やリスト編集ボタン (`#btn-toggle-edit`) の配置場所・サイズ・固定設定
- 多言語化 (`data-i18n`) 属性の記述位置

### 3.3 アイコンデザイン
- ドラッグハンドル (`DRAG_HANDLE_SVG`)、リピートボタン (`REPEAT_ICON_SVG`)、コメントボタン (`EDIT_SMALL_ICON_SVG`) 等の SVG アイコン自体のデザイン（クリックイベント等の機能属性が保たれていれば変更可能です）

---

## 4. 将来のビュー分離に向けた技術的留意点

現在の `manager-renderer.js` には、以下のようにビューとロジックが一部混在している箇所があります。今後さらに `index.html` 差し替えの自由度を高めるためのリファクタリング方針を以下に記します。

> [!NOTE]
> **タスクアイテムの HTML テンプレート化（対応完了）**  
> 以前は `manager-renderer.js` 内で `<li class="task-item">` の HTML が文字列結合で生成されていましたが、現在は `index.html` 側に `<template id="manager-task-item-template">` を定義し、`cloneNode(true)` による DOM クローン＆データバインド方式に移行が完了しています。これにより、タスクカード自体の HTML 構造も `index.html` 側で一括管理できるようになりました。

> [!NOTE]
> **JSによる直接インラインスタイルの解消**  
> `addBtn.style.background` や `itemEl.style.backgroundColor = colorRule.bgColor` など、JS 側からインラインスタイルが設定されています。  
> **将来の改善案**: JS 側では `data-limit-reached="1"` や `data-color-rule="red"` などのデータ属性の切り替えのみを行い、具体的なカラーやスタイル指定は `style.css` 側で行う構成に移行することを推奨します。
