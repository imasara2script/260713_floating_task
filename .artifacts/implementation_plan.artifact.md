# Implementation Plan - Date Tampering Prevention for Coins & Rewards Notice

Prevent fraudulent coin acquisition/usage when the device system date is rolled back (time travel) and display a warning note on the rewards settings screen.

## User Review Required

> [!IMPORTANT]
> - We will record `lastAppDate` (or check against `lastBonusDate` and `lastAdDate`) upon app launch and coin operations. If the current system date (`today`) is earlier than any previously recorded date, coin acquisition and usage will be blocked with an informative error message.
> - A warning note will be added at the top of the rewards settings screen (`rewards.html`).

## Proposed Changes

### [UI & Assets]

#### [MODIFY] [rewards.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/rewards.html)
- Add a warning note section at the top of the rewards container explaining that coin acquisition and usage are disabled if the current system date is before the recorded last launch/activity date due to date settings changes.

#### [MODIFY] [translations.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/translations.js)
- Add translation keys for the warning note and error messages regarding system date rollback (`msg_date_rollback_error`, `rewards_warning_date_tampering`, etc.).

### [Backend Logic]

#### [MODIFY] [WebAdCoinHandler.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/WebAdCoinHandler.kt)
- Add check function `isSystemDateRolledBack(): Boolean` that compares current `today` ("yyyy-MM-dd") with stored date keys (`lastBonusDate`, `lastAdDate`, `lastAppDate`).
- Update `earnCoin()`, `consumeCoin()`, `checkDailyCoinBonus()`, `unlockLimitByCoin()` to check `isSystemDateRolledBack()` first. If true, block the operation and notify the UI / log error.
- Record `lastAppDate = today` in `init` or when methods are called.

## Verification Plan

### Automated Tests
- Build project (`gradle_build`) to ensure no compilation errors.

### Manual Verification
- Verify the warning note appears at the top of `rewards.html`.
- Test date rollback scenario (advance device date, earn/bonus coin, roll back date, try to use or earn coin, verify error message is shown).
