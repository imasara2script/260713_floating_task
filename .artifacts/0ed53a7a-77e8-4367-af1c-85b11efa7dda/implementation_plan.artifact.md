# Implementation Plan - Ad Stock Count Setting for Rewarded Ads

Add a "Stock Count" (ストック数) setting item within the "Ad Loading Timing" (広告の読み込みタイミング) group in the reward settings screen. When the load timing is set to app startup, setting the stock count to 2 or 3 will preload multiple rewarded ads so that subsequent ads can be played back-to-back immediately.

## User Review Required

> [!NOTE]
> - **Stock Count Range**: 1 to 3 (default: 1). Max is 3.
> - **Condition**: Stock count setting applies when the ad loading timing is set to app startup (`startup`).

## Proposed Changes

### Kotlin Backend (`app/src/main/java/com/example/floatingtask/`)

#### [MODIFY] [WebAdCoinHandler.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/WebAdCoinHandler.kt)
- Manage multiple loaded rewarded ads in a queue/list (`loadedAds`) instead of a single `rewardedAd` reference.
- Add methods `getAdStockCount()` and `setAdStockCount(count: Int)`.
- Update `loadRewardedAd()`, `ensureAdStock()`, `isRewardedAdReady()`, `isRewardedAdLoading()`, `getRewardedAdExpiryTime()`, and `showRewardedAdWithType()` to support preloading and maintaining up to `adStockCount` rewarded ads when load timing is `startup`.

#### [MODIFY] [MainActivity.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/MainActivity.kt)
- Expose `@JavascriptInterface` methods `getAdStockCount()` and `setAdStockCount(count: Int)`.

### Assets (`app/src/main/assets/`)

#### [MODIFY] [rewards.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/rewards.html)
- Add "ストック数" dropdown select element inside the "広告の読み込みタイミング" group card (visible when timing is `startup`).
- Add JavaScript functions `updateAdStockCount()` and update `updateUI()` and `updateAdLoadTiming()`.

#### [MODIFY] [translations.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/translations.js)
- Add translation keys for `label_ad_stock_count` in Japanese, English, etc.

## Verification Plan

### Automated Tests
- Verify compilation with gradle build (non-web files only; remember agent rules about gradle build).
- Code review and inspection.

### Manual Verification
- Deploy to device/emulator, navigate to Rewards & Coins settings (`rewards.html`), check "広告の読み込みタイミング" group for the "ストック数" setting, change stock count to 2 or 3, and verify preloading behavior.
