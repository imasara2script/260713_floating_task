# Walkthrough - Date Tampering Prevention & Rewards Notice

Implemented protection against fraudulent coin acquisition and usage via system date rollback (time travel) along with an informative warning note on the rewards settings screen.

## Changes

### [UI & Assets]
#### [MODIFY] [rewards.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/rewards.html)
- Added a warning note box at the top of the rewards screen container.

#### [MODIFY] [translations.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/translations.js)
- Added Japanese and English translation keys for:
  - `rewards_notice_date_tampering`: Warning notice text for the rewards screen.
  - `msg_date_rollback_error`: Error modal message when system date rollback is detected.

### [Backend Logic]
#### [MODIFY] [WebAdCoinHandler.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/WebAdCoinHandler.kt)
- Implemented `isSystemDateRolledBack()` to compare the current system date (`today`) with recorded date keys (`lastBonusDate`, `lastAdDate`, `lastAppDate`).
- Integrated rollback checks into `earnCoin()`, `consumeCoin()`, `checkDailyCoinBonus()`, and `canEarnCoinToday()`.
- Automatically pops up a warning modal (`showModal`) and logs the event if date rollback is detected.

#### [MODIFY] [FloatingWindowService.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/FloatingWindowService.kt)
- Added date rollback check to `unlockLimitByCoin()` in the floating window interface.

## Verification Results

### Automated Tests
- Executed `gradle_build` (`app:assembleDebug`) -> **SUCCESS** (Build finished successfully).
