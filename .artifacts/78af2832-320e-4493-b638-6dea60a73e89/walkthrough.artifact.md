# Walkthrough - Active Perks Status & Button Disabling for Coin Usage

Added active benefit status indicators with live remaining time countdowns and automatic disabling of purchase buttons when a perk (banner ad hiding or ad limit boost) is already active.

## Changes

### UI & Assets

#### [rewards.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/rewards.html)
- Added `.btn-reward-small:disabled` styling for disabled buttons.
- Added `#banner-active-status` and `#boost-active-status` display banners inside the "コインを使用" group card.
- Implemented `formatRemainingTime()` and updated `updateUI()` to dynamically check expiry timestamps every second, display live remaining times, and toggle button disabled states.

#### [translations.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/translations.js)
- Added translation keys `msg_banner_hide_active` and `msg_boost_limit_active` for both Japanese and English.

---

### Backend & Bridge (Kotlin)

#### [WebAdCoinHandler.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/WebAdCoinHandler.kt)
- Implemented `getBannerHideExpiry()` and `getAdLimitBoostExpiry()`.

#### [MainActivity.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/MainActivity.kt)
- Exposed `getBannerHideExpiry()` and `getAdLimitBoostExpiry()` via `WebAppInterface`.

## Verification Results

### Automated Tests
- Gradle build (`app:assembleDebug`) completed successfully without errors.
