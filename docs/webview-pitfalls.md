# Android WebView / JavaScript Pitfalls & Solutions

This document records failure cases and gotchas regarding differences in behavior between standard desktop/mobile browsers and Android WebView in the Floating Task project.

When adding or modifying HTML/CSS/JavaScript, always consult this document before implementation to avoid repeating past mistakes.

---

## テンプレート（今後の追記用フォーマット）
新規に不具合や挙動差の事例を追記する場合は、必ず以下の項目・形式に従うこと。

- **症状（Symptom）**: アプリで何が起きたか（例：特定処理が動かない、描画が止まる）
- **原因（Root Cause）**: 標準ブラウザと WebView の何が違ったか（例：APIサポート差、ストレージ/ファイルアクセス制限、イベント発火タイミングやセキュリティ制約）
- **NG例（Avoid）**: エージェントがやりがちな書き方
- **OK例（Do instead）**: このプロジェクトで採用する安全な書き方・確認方法

---

## 失敗事例 1: Android `@JavascriptInterface` メソッドの `.length` プロパティの挙動差

### 症状（Symptom）
タスク編集画面や設定で行った「再生回数」や「再生時間（Melody Duration）」の設定が、アラーム完了時（タイマー発動時）に反映されず、常にデフォルト値（回数: 1、再生時間: 300秒 / 5分）でメロディが鳴り続けてしまう。

### 原因（Root Cause）
Android WebView の `@JavascriptInterface` を介して JavaScript に公開された Java メソッドは、JS側（V8エンジン）からはネイティブプロキシ関数として扱われるため、関数オブジェクトの `.length` プロパティ（仮引数の数）が**常に `0`** になる。
そのため、引数の数でオーバーロード（多重定義されたメソッド）を切り替えるために `.length` をチェックするコードを書くと、常に条件が `false` になり、意図したオーバーロードではなくフォールバック側（引数の少ない古いシグネチャ）が呼び出されてしまっていた。

### NG例（Avoid）
```javascript
// JS側で Java メソッドのオーバーロードを引数の数で判定しようとする
if (Android.setTimerAlarm.length >= 8) {
    Android.setTimerAlarm(id, text, dur, melody, mode, attr, count, durSec);
} else {
    Android.setTimerAlarm(id, text, dur, melody, mode, attr);
}
```

### OK例（Do instead）
引数の数（`.length`）で動的に判定するのではなく、`try-catch` を用いて、より新しいシグネチャ（拡張版パラメータ）を直接呼び出し、例外が発生した場合や対応していない場合に安全にフォールバック（旧シグネチャの呼び出し）を行う。
```javascript
// try-catch による機能検出（Feature Detection）
try {
    Android.setTimerAlarm(id, text, dur, melody, mode, attr, count, durSec);
} catch (e) {
    Android.setTimerAlarm(id, text, dur, melody, mode, attr);
}
```

---

## 失敗事例 2: Android `@JavascriptInterface` メソッドの引数型に `Any?` (`Object`) を使用した場合の `null` 渡し

### 症状（Symptom）
JavaScript 側から `Android.setAdStockCount(2)` や `Android.setAdStockCount(3)` のように数値（`2` や `3`）を渡して呼び出したにもかかわらず、`Error invoking setAdStockCount: Java exception was raised during method invocation` が発生し、設定値が反映されない。

### 原因（Root Cause）
Android WebView の `@JavascriptInterface` ブリッジは、JavaScript から Java/Kotlin メソッドを呼び出す際のリフレクションによる引数型変換を行う。Kotlin 側で引数の型を `Any?` や `Any`（Java における `java.lang.Object`）に指定すると、WebView ブリッジが数値型の適切なマッピングを行えず、値を `null` として渡そうとして例外を発生させる。

### NG例（Avoid）
```kotlin
// Kotlin 側: 引数型を Any? や Any にする
@JavascriptInterface
fun setAdStockCount(count: Any?) {
    val intCount = (count as? Number)?.toInt() ?: 1
    adCoinHandler.setAdStockCount(intCount)
}
```

### OK例（Do instead）
`@JavascriptInterface` メソッドの引数には、曖昧な汎用型（`Any?`, `Object`）を使わず、`Int` などの具象型を明示的に指定する。
```kotlin
// Kotlin 側: 具象型 Int を明示的に指定する
@JavascriptInterface
fun setAdStockCount(count: Int) = adCoinHandler.setAdStockCount(count)
```

---

## 失敗事例 3: フローティングウィンドウの `setFocusable(true)` 実行時の WindowManager タッチイベントブロックとフォーカス解除漏れ

### 症状（Symptom）
フローティングウィンドウでタスク追加画面やメモ入力画面を開き、キーボード入力のために `setFocusable(true)` を呼び出すと、それ以降フローティングウィンドウの外側（他アプリやAndroidのホーム画面など）が一切タッチ操作できなくなる。

### 原因（Root Cause）
1. Android WindowManager の仕様上、`TYPE_APPLICATION_OVERLAY` ウィンドウから `FLAG_NOT_FOCUSABLE` を除去した際、`FLAG_NOT_TOUCH_MODAL` が設定されていないと、OSがそのウィンドウをモーダルウィンドウとみなして画面全体のタッチイベントをブロックしてしまう。
2. JS側でタスク追加の保存・キャンセル時に `Android.setFocusable(isFloatingExpanded)` を呼び出していたため、展開モード時 (`isFloatingExpanded = true`) は入力完了後も `setFocusable(true)` が解除されず継続していた。

### NG例（Avoid）
```kotlin
// Kotlin 側: FLAG_NOT_TOUCH_MODAL を指定せず FLAG_NOT_FOCUSABLE だけを切り替える
if (focusable) {
    params.flags = params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
}
```
```javascript
// JS側: タスク入力終了時に isFloatingExpanded を渡してしまう
function cancelFloatingAddTask() {
    ...
    if (typeof Android !== 'undefined' && Android.setFocusable) Android.setFocusable(isFloatingExpanded);
}
```

### OK例（Do instead）
```kotlin
// Kotlin 側: FLAG_NOT_TOUCH_MODAL を常に保持する
if (focusable) {
    params.flags = (params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()) or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
} else {
    params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
}
```
```javascript
// JS側: タスク入力終了時は明示的に false を渡してフォーカスを解除する
function cancelFloatingAddTask() {
    ...
    if (typeof Android !== 'undefined' && Android.setFocusable) Android.setFocusable(false);
}
```

---

## 失敗事例 4: Android WebView における `file:///android_asset/` に対する `fetch()` によるローカルファイル取得失敗

### 症状（Symptom）
JavaScript 内で `fetch('index.html')` を実行してアセット内のソースコードファイルを取得しようとした際、標準ブラウザでは動作するが、Android WebView 上では常に `Failed to fetch` エラー（CORS / file:// スキーム制約）が発生してファイル内容が読み込めない。

### 原因（Root Cause）
Android WebView のセキュリティ制約および Chromium の `file://` スキームに関する仕様上、`file:///android_asset/` 内のファイルに対して JavaScript から `fetch()` や `XMLHttpRequest` を実行すると、オリジンポリシーやCORS制約によりネットワークリクエストがブロックされる場合がある。

### NG例（Avoid）
```javascript
// WebView 上で file:// スキームに対して fetch を直接呼び出す
const response = await fetch('index.html');
const text = await response.text();
```

### OK例（Do instead）
Android の `@JavascriptInterface` ブリッジ経由で Kotlin 側の `context.assets.open()` を直接呼び出してファイルテキストを取得するメソッド（例: `Android.readAssetFile(fileName)`）を用意し、ブラウザテスト用のフォールバックとして `fetch()` を併用する。
```javascript
let text = '';
if (typeof Android !== 'undefined' && Android.readAssetFile) {
    text = Android.readAssetFile(fileName);
} else {
    const response = await fetch(fileName);
    text = await response.text();
}
```
```kotlin
// Kotlin 側: assets.open で安全に読み込む
@JavascriptInterface
fun readAssetFile(fileName: String): String {
    return try {
        val safeName = fileName.replace("..", "").replace("/", "").replace("\\", "")
        mContext.assets.open(safeName).bufferedReader().use { it.readText() }
    } catch (e: Exception) {
        "Error reading asset: ${e.message}"
    }
}
```

---

## 失敗事例 5: Android WebView における `blob:` URL を用いたファイルダウンロード (`<a> download`) および `navigator.share` の機能制限

### 症状（Symptom）
JavaScript 内で `Blob` と `<a>` タグの `download` 属性 (`blob:` URL) を使用してテキストやコードをファイル保存しようとしたり、`navigator.share()` を呼び出してテキストをシェアしようとした際、Android WebView 上ではボタンを押しても何も起きない（ダウンロードが開始されない・シェアダイアログが開かない）。

### 原因（Root Cause）
Android WebView は標準ブラウザとは異なり、`blob:` URL や `data:` URL の `<a>` ダウンロード属性によるファイルダウンロードをネイティブサポートしていない場合が多く、また Web Share API (`navigator.share`) も WebView のバージョンやコンテキストによって動作しない場合がある。

### NG例（Avoid）
```javascript
// WebView 上で blob URL によるダウンロードを試みる
const blob = new Blob([text], { type: 'text/plain' });
const url = URL.createObjectURL(blob);
const a = document.createElement('a');
a.href = url;
a.download = 'export.txt';
a.click();
```

### OK例（Do instead）
Android のネイティブブリッジ（`Android.backupData` や `Android.shareText` 等）を優先的に呼び出し、Androidシステムのファイル保存（Storage Access Framework）や共有インテント (`Intent.ACTION_SEND`) を活用する。ブラウザ環境用として `blob:` ダウンロードや `navigator.share` をフォールバックとして配置する。
```javascript
function saveCodeAsFile(text, filename) {
    if (typeof Android !== 'undefined' && Android.backupData) {
        Android.backupData(text, "code_export");
        return;
    }
    // Browser fallback
    ...
}

async function shareCodeContent(filename, text) {
    if (typeof Android !== 'undefined' && Android.shareText) {
        Android.shareText("Code Export", text);
        return;
    }
    if (navigator.share) {
        ...
    }
}
```
```kotlin
// Kotlin 側: Intent.ACTION_SEND によるネイティブ共有
@JavascriptInterface
fun shareText(title: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(intent, title).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    mContext.startActivity(chooser)
}
```

---

## 失敗事例 6: Android WebView における非表示 `<input type="file">` に対するプログラムからの `.click()` 実行の無視

### 症状（Symptom）
JSから別のボタンの `onclick` で非表示の `<input type="file">` に対して `.click()` をプログラムから呼び出してファイル選択ダイアログを開こうとした際、Android WebView ではユーザーの直接タップとみなされないため、何も起きずにファイルピッカーが起動しない。

### 原因（Root Cause）
Android WebView のセキュリティ設計上、ファイル選択ダイアログの起動（file picker）には**ユーザーによる直接的なジェスチャー（タップ操作）**が `<input type="file">` 要素自体に対して行われる必要がある。プログラムによる `.click()` 呼び出しはセキュリティ上無視される。

### NG例（Avoid）
```javascript
// 非表示の input を作り、別ボタンのクリックで .click() を呼ぶ
<input type="file" id="fileInput" style="display:none;" />
<button onclick="document.getElementById('fileInput').click()">ファイルを選択</button>
```

### OK例（Do instead）
`<input type="file">` を直接画面上に表示・配置し、ユーザーが直接要素をタップしてファイル選択できるようにする。
```html
<!-- 直接タップ可能なファイル入力要素 -->
<input type="file" id="fileInput" accept=".html,.css,.js,.txt" style="font-size: 12px; width: 100%; padding: 8px; cursor: pointer;">
```

---

## 失敗事例 7: Android WebView における `<input type="file">` の動作には `WebChromeClient.onShowFileChooser` の実装が必須

### 症状（Symptom）
HTML内に `<input type="file">` を配置し、ユーザーが要素をタップしてファイル選択を試みても、Android WebView 上ではファイルピッカー（ファイル選択ダイアログ）が全く起動せず何も起きない。

### 原因（Root Cause）
Android WebView は標準ブラウザとは異なり、HTMLのファイル入力（`<input type="file">`）からのファイル選択リクエストをデフォルトではハンドリングしない。アプリ側で `WebChromeClient` の `onShowFileChooser` をオーバーライドしてファイルの取得・インテント起動処理を実装する必要がある。

### NG例（Avoid）
Kotlin 側で `WebChromeClient` をデフォルトのままにする、または `onShowFileChooser` をオーバーライドしない。
```kotlin
webView.webChromeClient = WebChromeClient() // onShowFileChooser 未実装
```

### OK例（Do instead）
`WebChromeClient` の `onShowFileChooser` をオーバーライドし、ActivityResultLauncher 等を使用してファイル選択インテントを起動し、結果をコールバックに渡す。
```kotlin
override fun onShowFileChooser(
    webView: WebView?,
    callback: android.webkit.ValueCallback<Array<Uri>>?,
    fileChooserParams: FileChooserParams?
): Boolean {
    filePathCallback?.onReceiveValue(null)
    filePathCallback = callback
    val intent = fileChooserParams?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = "*/*"
    }
    fileChooserLauncher.launch(intent)
    return true
}
```

---

## 失敗事例 8: Android WebView におけるファイルピッカーでストレージ内ファイルがグレーアウトして選択できない問題

### 症状（Symptom）
ファイルピッカー（`onShowFileChooser`）は表示されるようになったが、ストレージ内のファイル（特に `.json` やテキストファイルなど）がすべてグレーアウト（非活性）になっておりタップして選択できない。

### 原因（Root Cause）
HTML側の `<input type="file">` の `accept` 属性や、Kotlin側の `onShowFileChooser` で指定するインテントのMIMEタイプ（`type` / `EXTRA_MIME_TYPES`）が厳格すぎる場合、Android システムファイルピッカーが該当拡張子以外のファイルをすべてグレーアウトさせてしまう。

### NG例（Avoid）
```kotlin
// 特定のMIMEタイプのみを指定すると、他のファイルやJSONファイルが選択不可（グレーアウト）になる
intent.type = "text/html"
```

### OK例（Do instead）
HTML側の `accept` 属性に `.json` などの必要な拡張子を含めるとともに、Kotlin側の `onShowFileChooser` で `intent.type = "*/*"` と `EXTRA_MIME_TYPES` に主要なコード・テキスト・JSON形式（`application/json`, `text/plain`, `text/html` 等）を明示的に指定して開放する。
```html
<input type="file" accept=".html,.htm,.css,.js,.txt,.json">
```
```kotlin
val intent = fileChooserParams?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT)
intent.addCategory(Intent.CATEGORY_OPENABLE)
intent.type = "*/*"
intent.putExtra(Intent.EXTRA_MIME_TYPES, arrayOf(
    "text/html",
    "text/css",
    "text/plain",
    "application/javascript",
    "text/javascript",
    "application/json",
    "*/*"
))
```

---

## 失敗事例 9: Android WebView におけるカスタムHTML/JSプレビュー時のグローバル変数重複エラー（`Identifier 'urlParams' has already been declared` 等）

### 症状（Symptom）
インポートしたアプリコード（`index.html` および `app.js`）を全画面プレビューとしてDOM内に動的に挿入・スクリプト実行した際、`Uncaught SyntaxError: Identifier 'urlParams' has already been declared` などの変数重複宣言エラーが発生し、正しく動作しない。

### 原因（Root Cause）
プレビューを表示している親画面（親ページ）自身も共通スクリプト（`app.js` 等）を読み込んでおり、動的に挿入したプレビューのスクリプトタグが**親画面と同じグローバルスコープ（同一の `window` オブジェクト）**上で再度実行されてしまうため、`const` や `let` で定義されたグローバル変数や定数が重複宣言となり構文エラーになる。

### NG例（Avoid）
親画面のDOM内に直接HTML文字列を注入し、含まれる `<script>` タグを再生成して親画面のDOMにアタッチして実行する。
```javascript
content.innerHTML = importedHtml;
// content 内の script を再実行 (親画面の window スコープで実行されるため変数衝突が発生)
```

### OK例（Do instead）
プレビュー表示には独立したスコープを持つ **`<iframe>`** を使用し、`iframe.contentDocument.write(code)` を用いて完全に独立したサンドボックス環境内でスクリプトを実行させる。
```javascript
content.innerHTML = `<iframe id="previewIframe" style="width: 100%; height: 100%; border: none;"></iframe>`;
const iframe = document.getElementById('previewIframe');
const doc = iframe.contentDocument || iframe.contentWindow.document;
doc.open();
doc.write(code);
doc.close();
```

