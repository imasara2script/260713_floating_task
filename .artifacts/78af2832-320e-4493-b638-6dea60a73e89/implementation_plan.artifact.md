# Implementation Plan - Coin Usage Features for Banner Hiding and Ad Limit Boost

Add a "コインを使用" (Use Coins) section to the rewards/coin settings screen (`rewards.html`) with 6 buttons allowing users to spend coins to hide banner ads or increase daily reward ad limits for 1, 7, or 30 days.

## User Review Required

> [!IMPORTANT]
> - **Coin Costs & Durations**:
>   - Hide banner for 1 day: 1 coin
>   - Hide banner for 7 days: 5 coins
>   - Hide banner for 30 days: 15 coins
>   - Boost daily reward ad limit to 20 for 1 day: 2 coins
>   - Boost daily reward ad limit to 20 for 7 days: 10 coins
>   - Boost daily reward ad limit to 20 for 30 days: 30 coins
> - **Persistence**: Expiry timestamps for banner hiding (`bannerHideExpiry`) and ad limit boost (`adLimitBoostExpiry`) will be securely saved in SharedPreferences and checked against system date tampering (`isSystemDateRolledBack`).

## Open Questions

- None. All requirements and logic are clearly defined.

## Proposed Changes

### UI & Assets

#### [MODIFY] [rewards.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/rewards.html)
- Add "🪙 コインを使用" group section right above "広告の読み込みタイミング".
- Add 6 buttons for hiding banner ads (1, 7, 30 days) and boosting daily ad limits (1, 7, 30 days) with their respective coin costs.
- Update `updateUI()` to display dynamic max daily ad limits.

#### [MODIFY] [translations.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/translations.js)
- Add Japanese and English translation keys for:
  - Group title: `label_use_coins` ("🪙 コインを使用" / "🪙 Use Coins")
  - Button texts for the 6 coin usage options.
  - Success messages (`msg_banner_hidden_success`, `msg_ad_limit_boost_success`) and insufficient coins warning (`msg_insufficient_coins`).
  - Updated `label_daily_ad_limit` with parameter support (`{0}回`).

---

### Backend / Bridge (Kotlin)

#### [MODIFY] [WebAdCoinHandler.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/WebAdCoinHandler.kt)
- Implement `consumeCoinAmount(amount: Int)` with date rollback check and balance validation.
- Implement `hideBannerByCoin(days: Int, cost: Int): Boolean` and `isBannerHidden(): Boolean`.
- Update `isAdFreeEffective()` to include `isBannerHidden()`.
- Implement `boostAdLimitByCoin(days: Int, cost: Int): Boolean` and `getMaxDailyAdCount(): Int`.
- Update `canEarnCoinToday()`, `getRemainingDailyAdCount()`, and `earnCoin()` to use `getMaxDailyAdCount()`.

#### [MODIFY] [MainActivity.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/MainActivity.kt)
- Expose `hideBannerByCoin`, `boostAdLimitByCoin`, and `getMaxDailyAdCount` via `WebAppInterface`.
- Implement `updateBannerVisibility()` and ensure `isAdFreeEffective()` is checked at startup.

## Verification Plan

### Automated Tests
- None required for asset/JS-only or bridge additions per project rules.

### Manual Verification
- Open rewards screen (`rewards.html`), verify presence of "コインを使用" group and 6 buttons.
- Test coin consumption and success/insufficient coin modals.
- Verify banner hiding and ad limit boost functionality.
