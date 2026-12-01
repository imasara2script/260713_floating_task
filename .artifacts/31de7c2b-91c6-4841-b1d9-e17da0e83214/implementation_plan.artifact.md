# Implementation Plan - Floating Window Automatic Task List Update on Date Change

This plan addresses the issue where the floating window task list does not automatically update or reset task completion status when the date changes, causing discrepancies between full-screen mode and floating window mode.

## User Review Required

> [!IMPORTANT]
> No breaking changes. This enhances reliability by ensuring `checkDailyReset()` runs on data refresh, initialization, system date change broadcasts, and periodic JS checks.

## Proposed Changes

### JavaScript Core & Floating Window

#### [MODIFY] [app.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/app.js)
- Call `checkDailyReset()` inside `refreshData()` so any data refresh (including broadcasts and service triggers) re-evaluates daily task resets.
- Add a periodic date check (via `setInterval` every 30 seconds) that compares the current date (`new Date().toDateString()`) with `lastResetDate` (or a cached date string), and if a date change has occurred, runs `checkDailyReset()` and `render()`.

#### [MODIFY] [floating.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/floating.html)
- Add `checkDailyReset()` call inside `initializeV2()` to ensure tasks are correctly reset upon floating window initialization/startup.

### Android Native Services & Activities

#### [MODIFY] [FloatingWindowService.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/FloatingWindowService.kt)
- Register `Intent.ACTION_DATE_CHANGED` in `dataChangeReceiver`'s IntentFilter (or a dedicated date change receiver) so that system date change broadcasts trigger `refreshWebView()` (which runs `checkDailyReset()` and re-renders).

#### [MODIFY] [MainActivity.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/MainActivity.kt)
- Register `Intent.ACTION_DATE_CHANGED` in `dataChangeReceiver`'s IntentFilter so that system date change broadcasts trigger task reset and UI refresh in full-screen mode as well.

## Verification Plan

### Automated Tests
- Build project using gradle (`gradle_build("app:assembleDebug")`) to verify syntax and compilation.

### Manual Verification
- Deploy app to device/emulator.
- Set task completion state or test daily reset behavior by adjusting device date/time or triggering midnight reset / refresh.
- Verify that both full-screen mode and floating window mode reflect task unchecking / resetting correctly when the date changes.
