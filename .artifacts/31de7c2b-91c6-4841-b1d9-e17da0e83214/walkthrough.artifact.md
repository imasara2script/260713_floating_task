# Walkthrough - Floating Window Automatic Task List Update on Date Change

Implemented automatic updates and daily resets for the floating window task list when the date changes, resolving any display discrepancies between full-screen mode and floating window mode.

## Changes

### JavaScript Core & Floating Window
#### [app.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/app.js)
- Added `checkDailyReset()` invocation at the start of `refreshData()` and added a re-entrancy/recursion guard (`isCheckingDailyReset`) to prevent infinite recursion between `checkDailyReset()` and `refreshData()`.
- Removed redundant `refreshData()` call from the end of `checkDailyReset()`.
- Added a periodic background monitor (`setInterval` every 30 seconds) that detects date changes (`new Date().toDateString() !== lastResetDate`) and triggers `checkDailyReset()`.

#### [floating.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/floating.html)
- Added `checkDailyReset()` call inside `initializeV2()` so tasks are correctly reset upon floating window initialization/startup.

### Android Native Services & Activities
#### [FloatingWindowService.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/FloatingWindowService.kt)
- Registered a dynamic broadcast receiver for `Intent.ACTION_DATE_CHANGED` (`RECEIVER_EXPORTED`) to trigger `checkDailyReset()` and `refreshData()` in the floating window WebView when the system date changes.

#### [MainActivity.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/MainActivity.kt)
- Registered a dynamic broadcast receiver for `Intent.ACTION_DATE_CHANGED` (`RECEIVER_EXPORTED`) to trigger `checkDailyReset()` and `refreshData()` in full-screen mode as well.

## Verification Results

### Automated Tests
- Successfully built project with `gradle_build("app:assembleDebug")`.
