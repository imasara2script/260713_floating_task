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

