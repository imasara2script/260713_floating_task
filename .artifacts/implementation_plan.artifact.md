# タスク登録数制限（3件以上でコイン/広告解除、タスクキルまで維持）の復元計画

## 概要
タスクが3つ以上登録されている場合に、コイン消費または広告視聴によってタスク追加制限を解除する機能を復元・調整します。
現状、過去の変更により制限解除状態（`isLimitUnlockedByReward`）が `SharedPreferences` に永続保存されていたため、一度解除するとアプリ再起動後やタスクキル後も永久に制限が無効化される問題が発生していました。
本改修では、制限解除状態をインメモリ（メモリ上のみ）で管理し、アプリのタスクキル（プロセス終了）によって自動的に初期化（再制限）されるように修正します。

---

## ユーザーレビュー確認項目

> [!IMPORTANT]
> - **制限解除の有効期間**: 広告視聴または1コイン消費によるタスク追加制限の解除は、**アプリをタスクキル（プロセス終了）するまでのみ有効**となります。アプリを再起動すると、登録タスクが3件以上の場合は再度コイン消費または広告視聴が必要になります。
> - **プレミアム機能（isAdFree）への影響**: プレミアムコード等による恒久的な広告非表示・制限解除設定（`isAdFree`）は、これまで通り `SharedPreferences` に保存され、永続化されます。
> - **既存データのクリーンアップ**: アプリ起動時に、過去に `SharedPreferences` に保存されてしまった `isLimitUnlockedByReward` キーを自動削除します。

---

## 変更内容

### 1. `TaskLimitManager` (インメモリ管理オブジェクトの導入)
- **新規オブジェクト作成 / 既存クラス拡張** (`WebAdCoinHandler.kt` / `TaskLimitManager.kt`)
  - アプリプロセス全体で共有される `object TaskLimitManager` を定義し、`var isLimitUnlockedByReward: Boolean = false` をメモリ上でのみ保持します。

---

### 2. Android 側ロジックの修正

#### [MODIFY] [WebAdCoinHandler.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/WebAdCoinHandler.kt)
- `init` 処理で `SharedPreferences` から `isLimitUnlockedByReward` を読み込む処理を削除し、過去に保存された `isLimitUnlockedByReward` キーを `remove()` してクリーンアップ。
- `showRewardedAdWithType("limit")` および `unlockLimitByCoin()` 実行時、`TaskLimitManager.isLimitUnlockedByReward = true` に設定（`SharedPreferences` への書き込みは行わない）。
- `isAdFreeEffective()` で `isAdFree || TaskLimitManager.isLimitUnlockedByReward` を返すように変更。

#### [MODIFY] [FloatingWindowService.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/FloatingWindowService.kt)
- `unlockLimitByCoin()` 実行時、`TaskLimitManager.isLimitUnlockedByReward = true` を設定し、`SharedPreferences` から `isLimitUnlockedByReward` キーを削除。
- `isAdFree()` で `prefs.getBoolean("isAdFree", false) || TaskLimitManager.isLimitUnlockedByReward` を返すように変更。

---

## 検証計画

### 自動テスト / ビルド確認
- Gradle ビルドを実行し、コンパイルエラーがないことを確認します。

### 手動確認
1. アプリ起動時（タスクが3件以上ある場合）:
   - 「＋ 新しいタスクを追加」ボタンを押すと、コイン消費または広告視聴を促すモーダルが表示されることを確認。
2. コイン消費または広告視聴による解除時:
   - 制限が解除され、タスク追加モーダルが開くことを確認。
   - 同一セクション（タスクキル前）では、追加で4件目・5件目のタスクを追加する際に再度ダイアログが出ずスムーズに追加できることを確認。
3. タスクキル後の再起動確認:
   - アプリをタスクキルして再起動後、タスクが3件以上ある状態で「＋ 新しいタスクを追加」を押すと、再度解除モーダルが表示されることを確認。
