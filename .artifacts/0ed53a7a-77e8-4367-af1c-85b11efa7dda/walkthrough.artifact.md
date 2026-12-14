# Walkthrough - Ad Stock Count Setting for Rewarded Ads

Added a "Stock Count" (ストック数) setting item within the "Ad Loading Timing" (広告の読み込みタイミング) section on the reward settings screen. When ad loading timing is set to app startup, setting the stock count to 2 or 3 preloads multiple rewarded ads so they can be played back-to-back immediately.

## Changes

### Kotlin Backend

#### [WebAdCoinHandler.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/WebAdCoinHandler.kt)
- Replaced single `rewardedAd` reference with a multi-ad list (`loadedAds`) to support keeping up to `adStockCount` ads (1 to 3) in memory.
- Added `getAdStockCount()` and `setAdStockCount(count: Int)` persistence methods.
- Updated `ensureAdStock()`, `loadRewardedAdInternal()`, `isRewardedAdReady()`, `getRewardedAdExpiryTime()`, and `showRewardedAdWithType()` so that when an ad is loaded or dismissed, subsequent ad loading automatically triggers until the target stock count is reached.

#### [MainActivity.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/MainActivity.kt)
- Exposed `@JavascriptInterface` methods:
  - `getAdStockCount()`
  - `setAdStockCount(count: Any)` (handles safe conversion from JS number/double to Int to prevent `ClassCastException` in WebView bridge).

### Assets & UI

#### [translations.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/translations.js)
- Added translation key `label_ad_stock_count` ("ストック数" / "Ad Stock Count") across language definitions.

#### [rewards.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/rewards.html)
- Added a "ストック数" dropdown selector (options: 1, 2, 3) inside the "広告の読み込みタイミング" group card (visible when load timing is `startup`).
- Added JavaScript handlers `updateAdStockCount()`, and updated `updateUI()` and `updateAdLoadTiming()` to sync and display the stock setting properly.

## Verification Results

### Automated Tests
- Successfully built project with `app:assembleDebug` via Gradle (build finished successfully with 0 errors).
