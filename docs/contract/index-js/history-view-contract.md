# History Manager 画面連携規約 (View Contract)

本書は、`index.html` のデザイン（HTML構造・CSS）を差し替える際、`history-manager.js` の動的機能やデータ連動を壊さないための連携規約（契約仕様）を定義します。

---

## 1. 概要

`index.html` の見た目（レイアウト、カラー、スタイル、SVG等）を自由に差し替えることができますが、`history-manager.js` が操作する **必須要素ID**, **イベントハンドラー名**, **フォーム属性**, **生成クラス名** は維持する必要があります。

---

## 2. 変えてはいけないもの (MUST KEEP)

以下の要素・属性・関数名・クラス名は `history-manager.js` と密結合しているため、`index.html` 差し替え時にも **必ず維持** してください。

### 2.1 必須 DOM ID 一覧

| ID | 役割・用途 | 注意点 |
| :--- | :--- | :--- |
| `history-content` | 履歴タブ表示エリア全体のメインコンテナ | `display: block / none` が切り替えられます |
| `manager-view` | 画面全体のメインスクロール親コンテナ | JS内で表示モードに応じて `style.paddingTop` が変更されます |
| `calendar-view` | タスク個別カレンダーの描画先コンテナ | 内側にカレンダーGridが動的挿入されます |
| `calendar-mark-settings` | カレンダーマーク変更入力欄カード | 表示/非表示が動的に制御されます |
| `calendarMarkInput` | カレンダーのマーク（絵文字や記号）入力欄 | `oninput="updateCalendarMark()"` が必須 |
| `history-title` | 履歴画面ヘッダーのタイトル表示要素 | 表示モードに応じて動的にテキストが書き換えられます |
| `btn-back-history` | カレンダー表示から全体履歴に戻るボタン | `display: inline-block / none` が切り替えられます |
| `history-filter` | 期間・検索キーワード指定用の固定フィルターバー | 表示/非表示が動的に制御されます |
| `filter-date` | 日別フィルター日付指定 `input[type="date"]` | `onchange="updateHistoryFilterValue(this.value)"` |
| `filter-week` | 週別フィルター指定 `input[type="week"]` | `onchange="updateHistoryFilterValue(this.value)"` |
| `filter-month` | 月別フィルター指定 `input[type="month"]` | `onchange="updateHistoryFilterValue(this.value)"` |
| `filter-task-query` | タスク名絞り込み `input[type="text"]` | `oninput="updateHistoryQueryFilter(this.value)"` |
| `history-summary` | フィルター該当件数の件数表示テキストノード | テキストが動的に挿入されます |
| `historyList` | 履歴カード一覧の描画先コンテナ | 内側に `renderHistoryItemHtml` の結果が挿入されます |
| `btn-clear-history` | 履歴全削除ボタン | `onclick="clearHistory()"` |

### 2.2 フォーム属性・値

- **ラジオボタン `name="filter-period"`**
  - 表示期間切替用のラジオボタン群の `name` 属性は `filter-period` に揃えてください。
  - 各ラジオボタンの `value` は以下の値に設定してください：
    - `all` (全期間)
    - `day` (日)
    - `week` (週)
    - `month` (月)
  - 切替イベントとして `onchange="setHistoryPeriodFilter('種別')"` を記述してください。

### 2.3 HTML側から呼び出す JavaScript グローバル関数名

`index.html` 内のインラインイベントハンドラー (`onclick`, `onchange`, `oninput`) で呼び出される以下の関数名は変更しないでください。

- `setHistoryPeriodFilter(type)` : 期間フィルター（all / day / week / month）切り替え
- `updateHistoryFilterValue(value)` : 日付/週/月インプット値の変更通知
- `updateHistoryQueryFilter(query)` : タスク名検索キーワード入力
- `updateCalendarMark()` : カレンダーマーク変更
- `clearHistory()` : 履歴全削除モーダルの起動
- `renderHistory()` : 戻るボタンタップ時等の全体履歴再描画

### 2.4 JS内部で動的生成・参照される CSS クラス名

`history-manager.js` は内部で HTML 文字列を生成して描画します。これらのクラス名は CSS 側でスタイル定義を付け替えることは自由ですが、クラス名自体はJSの生成出力と一致させる必要があります。

#### カレンダー関連クラス
- `.calendar-month` : カレンダーの年月ヘッダー領域
- `.calendar-grid` : カレンダー日付のGrid親要素
- `.calendar-day` : カレンダーの各日付セル
- `.calendar-header` : 曜日ヘッダーセル (日～土)
- `.other-month` : 前月・次月の空白セル
- `.has-mark` : 完了履歴が存在する日付セル (`data-mark` 属性が付与されます)
- `.streak-badge` : タイトル横の継続ストリークバッジ (`onclick="editStreak(taskId)"` が付与されます)

#### 履歴カード関連クラス
- `.history-item` : 履歴1件カード (`onclick="editHistoryMemo(id)"` が付与されます)
- `.history-meta-row` : バッジ・ドットが並ぶ行
- `.history-dot` : 履歴種別カラーの丸ドット
- `.history-badge` : 履歴種別テキストバッジ
- `.history-title-text` : タスク名表示テキスト
- `.history-date` : 完了日時テキスト
- `.history-memo` : メモ文章表示領域
- `.history-media-row` : 添付写真/動画のサムネイル行
- `.history-media-thumb` : 添付メディアサムネイル枠 (`onclick="openMediaViewer(...)"`)
- `.history-media-play` : 動画サムネイル上の再生マークアイコン

---

## 3. 変えてよいもの (SAFE TO CHANGE)

`index.html` 差し替え時、以下の要素は制約を受けず自由にデザイン・カスタマイズが可能です。

### 3.1 スタイル・CSS デザイン全般
- 色彩体系（プライマリカラー、背景色、文字色など）
- フォントサイズ、ウェイト、行高
- 余白（margin, padding）、ボーダー、影（box-shadow）、角丸（border-radius）
- レスポンシブレイアウト・CSS Flexbox / Grid 設定
- CSS変数（Design Tokens）の定義

### 3.2 HTML構造・レイアウト
- ラッパー要素（`div`, `section`, `main` 等）の自由な追加・削除・入れ子構造変更
- 必須IDを保持した状態での要素の表示位置・並び順の変更
- 装飾用SVGアイコン、ヘッダー装飾、ディバイダー（区切り線）等の自由な挿入
- モーダルやフィルター領域のカード化・フラット化・アコーディオン化

### 3.3 多言語化 (i18n) 属性
- `data-i18n="キー名"` や `data-i18n-placeholder="キー名"` の属性を記述する場所や親タグは自由に変更可能です。

---

## 4. 将来のビュー分離に向けた技術的留意点

現在の `history-manager.js` には、ビュー（HTML/CSS）とロジック（JS）が一部混在している箇所があります。今後さらに `index.html` 差し替えの自由度を高めるためのリファクタリング方針を以下に記します。

> [!NOTE]
> **直書きスタイル操作の解消（対応完了）**  
> 以前は `renderCalendar()` や `renderHistory()` 内で `managerView.style.paddingTop` がハードコーディングされていましたが、現在は JS 側で `#manager-view` にデータ属性 (`data-view-mode`, `data-history-mode`) を付与し、`padding-top` の値は `index.html` の CSS 側で一元管理されるようにリファクタリングが完了しています。

> [!NOTE]
> **JS内 HTML テンプレートの抽出**  
> 履歴アイテムカード (`renderHistoryItemHtml`) やカレンダーのHTML構造が JS 内の文字列で固定されています。  
> **将来の改善案**: HTML側に `<template id="history-item-template">` を定義し、JS側はテンプレートを複製・データ挿入する方式へ移行することで、履歴アイテム自体のデザインも `index.html` 側でコントロール可能になります。
