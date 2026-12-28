# Kotlin - JavaScript 連携規約 (Kt-JS Bridge Contract)

本書は、Android Native 側 (Kotlin) と WebView 内の Web アプリケーション (JavaScript) 間のインターフェースおよび双方向通信を保守・拡張する際、相互の互換性を損なわないための連携規約（契約仕様）を定義します。

---

## 1. 概要

本アプリでは、WebView 制御・Native 機能呼び出しのために **JavascriptBridge (`window.Android`)** を構築しています。
通信は以下の2方向で行われます。

1. **JS → Native**: `window.Android.メソッド名(...)` 呼び出し (`@JavascriptInterface` 経由)
2. **Native → JS**: `webView.evaluateJavascript(...)` 経由での JS グローバル関数・コールバック実行

---

## 2. 変えてはいけないもの (MUST KEEP)

以下のオブジェクト名、メソッド署名、コールバック関数名、データフォーマットは Native (Kotlin) と Web (JS) の間で厳密に約束されているため、**必ず維持** してください。

### 2.1 Bridge オブジェクト名
- **`window.Android`**
  - Native 側で `webView.addJavascriptInterface(..., "Android")` により登録されます。
  - JS 側は必ず `typeof Android !== 'undefined'` の存在判定を行ってから呼び出してください。

---

### 2.2 JS → Native (`@JavascriptInterface`) メソッド一覧

JS 側から呼び出される Native 側メソッド群です。メソッド名、引数の順序・型、戻り値の型を変更しないでください。

#### System & Logging
| メソッド署名 | 役割・用途 |
| :--- | :--- |
| `readAssetFile(fileName: String): String` | `assets/` 直下のファイルを読み込んで文字列を返却 |
| `isLoggingEnabled(): Boolean` | ログ出力の有効/無効状態を取得 |
| `setLoggingEnabled(enabled: Boolean)` | ログ出力の有効/無効を切り替え |
| `getLogContent(): String` | アプリ内ログテキスト全体を取得 |
| `shareLog()` | ログ共有インテントの起動 |
| `shareText(title: String, text: String)` | 任意テキストのシステム共有 |
| `clearLog()` | アプリ内ログのクリア |
| `getLogSize(): Double` | ログファイルサイズ (MB) の取得 |
| `logComment(comment: String)` | ユーザーコメントログの記録 |
| `logToAppLog(message: String)` | アプリ内ログへのメッセージ追加 |
| `logSystemStatus()` | システムステータス情報ログの出力 |
| `getLastNativeError(): String` | 直近の Native クラッシュ/エラーログを取得 |
| `clearLastNativeError()` | 直近の Native クラッシュ/エラーログを消去 |
| `showErrorDialog(details: String)` | Native エラー詳細ダイアログの表示 |

#### Floating Window & Service Control
| メソッド署名 | 役割・用途 |
| :--- | :--- |
| `startFloatingWindow()` | フローティング表示サービスの開始 |
| `stopFloatingWindow()` | フローティング表示サービスの停止 |
| `toggleExpand(expand: Boolean)` | フローティングウィンドウの展開/縮小切り替え |
| `requestHeight(height: Int)` | フローティングウィンドウの高さリクエスト |
| `setFocusable(focusable: Boolean)` | フローティングウィンドウのキーボードフォーカス許可設定 |
| `openMainActivity()` | メイン画面 (`MainActivity`) の起動 |
| `isAutoBackupEnabled(): Boolean` | 自動バックアップ有効状態の取得 |
| `setAutoBackupEnabled(enabled: Boolean)` | 自動バックアップ有効状態の設定 |
| `getAutoBackupCount(): Int` | 保存保持する自動バックアップ世代数の取得 |
| `setAutoBackupCount(count: Int)` | 自動バックアップ世代数の設定 |
| `getAutoBackupList(): String` | 自動バックアップファイル一覧 JSON 文字列の取得 |

#### Timer & Alarm Management
| メソッド署名 | 役割・用途 |
| :--- | :--- |
| `setTimerAlarm(id: String, title: String, durationSec: Long, melody: String, melodyMode: String, audioAttrsJson: String)` | タイマーアラームの登録 (`AlarmScheduler`) |
| `cancelTimerAlarm(id: String)` | 指定タイマーアラームのキャンセル |
| `setReminderAlarms(id: String, title: String, remindersJson: String)` | リマインダー通知群の登録 |
| `cancelReminderAlarms(id: String)` | 指定リマインダー通知群のキャンセル |
| `checkMissedAlarms(tasksJson: String): String` | アプリ起動/復帰時の期限切れアラーム判定と処理結果 JSON 返却 |
| `updateTaskCompletionState(taskId: String, completed: Boolean)` | タスク完了状態の変更通知（通知消去やアラーム停止） |
| `getPendingHistoryItems(): String` | 未処理完了履歴アイテム JSON 配列文字列の取得 |

#### Melody Player Control
| メソッド署名 | 役割・用途 |
| :--- | :--- |
| `isMelodyPlaying(): Boolean` | メロディ再生中判定 |
| `isMelodyLooping(): Boolean` | メロディループ再生中判定 |
| `canSnoozeMelody(): Boolean` | メロディのスヌーズ可能判定 |
| `getCurrentPosition(): Int` | メロディ再生現在位置 (ms) の取得 |
| `getDuration(): Int` | メロディ総再生時間 (ms) の取得 |
| `stopMelody()` | メロディ再生の停止 |
| `snoozeMelody()` | メロディ再生のスヌーズ実行 |

#### Settings & Permissions
| メソッド署名 | 役割・用途 |
| :--- | :--- |
| `checkNotificationPermissionGranted(): Boolean` | 通知権限の許可状態確認 |
| `checkOverlayPermissionGranted(): Boolean` | 重ね合わせ描画 (Overlay) 権限の許可状態確認 |
| `openNotificationSettings()` | OS 通知設定画面の起動 |
| `openOverlaySettings()` | OS オーバーレイ設定画面の起動 |
| `getSystemLanguage(): String` | システム言語設定の取得 |
| `setAppLanguage(lang: String)` | アプリ内表示言語の設定 |
| `setHistorySetting(key: String, value: String)` | 履歴設定値の保存 |
| `loadCustomHtml(code: String): Boolean` | カスタムHTMLを保存して WebView で表示 |
| `resetToDefaultHtml()` | カスタムHTML設定を解除して assets/index.html に復帰 |
| `getCustomHtmlPath(): String` | 現在設定されているカスタムHTMLパスの取得 |
| `onDataChanged()` | タスク・履歴データ更新完了通知（他画面/フローティング間同期） |

#### Ad & Coin System
| メソッド署名 | 役割・用途 |
| :--- | :--- |
| `showRewardedAd()` | リワード広告の表示リクエスト |
| `showRewardedAdWithType(type: String)` | 種別指定リワード広告の表示リクエスト |
| `getCoinCost(key: String): Int` | 指定アイテム/ロック解除に必要なコイン数の取得 |
| `getCoins(): Int` | 現在の所持コイン数の取得 |
| `consumeCoinAmount(amount: Int): Boolean` | 指定枚数のコインを消費 |
| `unlockLimitByCoin(): Boolean` | コイン消費による制限解除の実行 |
| `requestUnlockLimitAd()` | 制限解除用リワード広告の読み込み/表示 |
| `isTaskLimitUnlocked(): Boolean` | タスク作成数制限の解除状態取得 |
| `isPremium(): Boolean` | プレミアム課金状態の取得 |

#### Native Dialog & Picker Triggers
| メソッド署名 | 役割・用途 |
| :--- | :--- |
| `showDurationPicker(h: String, m: String, s: String)` | Native タイマー時間設定ダイアログの表示 |
| `showPeriodPicker(y: String, m: String, w: String, d: String)` | Native 期間指定ダイアログの表示 |
| `showConfirmDialog(title: String, message: String, callbackId: String)` | Native 確認ダイアログの表示 |
| `showThreeChoiceDialog(title: String, message: String, posText: String, neuText: String, negText: String, callbackId: String)` | Native 3択確認ダイアログの表示 |

#### Media & Backup
| メソッド署名 | 役割・用途 |
| :--- | :--- |
| `backupData(fileName: String, jsonData: String, type: String)` | データバックアップ出力インテントの起動 |
| `restoreData()` | バックアップファイル選択・復元インテントの起動 |
| `takePhoto(taskId: String)` | カメラ撮影インテントの起動 |
| `recordVideo(taskId: String)` | 動画撮影インテントの起動 |
| `exportMedia()` | メディアファイル共有/エクスポートインテントの起動 |
| `pickRingtone(selectedUri: String)` | 着信音/通知音選択ダイアログの起動 |

---

### 2.3 Native → JS (`evaluateJavascript`) コールバック一覧

Native 側から JS の関数を呼び出す際、JS 側で定義・保持すべきグローバル関数名です。

#### データ・状態同期
- **`refreshData()`** : タスク一覧・設定データの再読み込みと再描画
- **`switchTab(tabName)`** : 指定タブ (`'manager'`, `'history'`, `'settings'`) への切替
- **`checkDailyReset()`** : 日付切り替わりによるデイリータスク等のリセットチェック
- **`updateAllStatus()`** : 全ステータスの最新化
- **`location.reload()`** : Web 画面の再読み込み

#### フローティングウィンドウ同期
- **`applyFloatingSettings(...)`** : Native からフローティング表示設定一式を反映
- **`toggleFloatingExpand(isExpanded, animated)`** : フローティング枠の展開/縮小状態の同期
- **`onFloatingPositionChanged(x, y, isExpanded)`** : フローティング位置・状態変化の通知
- **`setIsDragging(isDragging)`** : ドラッグ移動中フラグの設定

#### Native ダイアログ結果通知コールバック
- **`onDurationSelected(h, m, s)`** : 時間ピッカーでの決定値通知
- **`onDurationPickerDismissed()`** : 時間ピッカーのキャンセル/破棄通知
- **`onPeriodSelected(y, m, w, d)`** : 期間ピッカーでの決定値通知
- **`onPeriodPickerDismissed()`** : 期間ピッカーのキャンセル/破棄通知
- **`window.onNativeConfirmResult(callbackId, result)`** : Native 確認ダイアログの結果 (`result`: boolean)
- **`window.onNativeThreeChoiceResult(callbackId, choice)`** : Native 3択ダイアログの結果 (`choice`: `'positive'` | `'negative'` | `'neutral'` | `'cancel'`)

#### メディア・バックアップ結果通知
- **`window.onMediaCaptured(taskId, filePath, type)`** : カメラ/動画撮影完了時のメディアパス通知
- **`onMediaExported(count)`** : メディアファイルエクスポート完了通知
- **`onRingtoneSelected(uri, title)`** : 着信音選択結果の通知
- **`applyRestoredData(content, fileName)`** : バックアップファイル復元データの JS 側書き込み
- **`openMediaAttachmentModalForTaskId(taskId)`** : メディア添付モーダルの起動指示

#### 広告・コイン状態通知
- **`onAdFailed(type, errorCode, errorMessage)`** : 広告読み込み/表示失敗通知
- **`onAdCooldown(type, remainingSec)`** : 広告クールダウン中の通知
- **`onAdLoading(type)`** : 広告読み込み中通知
- **`onRewardEarned(rewardType, remainingCoins)`** : 広告リワード獲得成功通知

---

### 2.4 データ伝送フォーマット (JSON Schemas)

#### リマインダー JSON (`remindersJson`)
```json
[
  {
    "id": "reminder_12345",
    "triggerTime": 1700000000000,
    "offsetMinutes": 10,
    "type": "before_due"
  }
]
```

#### オーディオ属性 JSON (`audioAttrsJson`)
```json
{
  "usage": "alarm",
  "contentType": "sonification",
  "volume": 0.8
}
```

---

## 3. 変えてよいもの (SAFE TO CHANGE)

以下の要素は、インターフェース規約を保ったまま自由に変更・拡張が可能です。

### 3.1 Native 内部の実装詳細
- SharedPreferences の保存キーやバックグラウンドアラームのスケジューリングロジック
- Notification, NotificationChannel のデザインや作成ロジック
- MediaPlay, RingtoneManager の再生処理ロジック

### 3.2 JS 側の UI 描画・状態管理
- コールバック関数受け取り後の DOM 更新ロジック、CSS アニメーション、表示レイアウト
- モーダルダイアログのデザインやスタイル

### 3.3 後方互換性を持つ拡張
- **新しい `@JavascriptInterface` メソッドの追加**: 既存メソッドを変更しない新規追加は自由です。
- **新しい JS コールバック関数の追加**: 呼び出し側で `typeof window.newCallback === 'function'` の存在チェックを記述することで自由に追加可能です。

---

## 4. WebView / Native 通信時のルールと注意点

> [!IMPORTANT]
> **スレッドバウンダリの遵守**  
> `@JavascriptInterface` が付与された Kotlin メソッドは、WebKit のバックグラウンドスレッドで実行されます。  
> ダイアログ表示や Toast, View の操作を行う場合は、必ず `activity.runOnUiThread { ... }` または `Handler(Looper.getMainLooper()).post { ... }` を使用してメインスレッドにディスパッチしてください。

> [!WARNING]
> **JS 呼び出し時の存在ガード**  
> Native 側から `evaluateJavascript` を呼び出す際は、未定義エラー (ReferenceError) による JS 停止を防ぐため、可能な限り `if (typeof func === 'function') func();` のガード構文を挿入してください。
