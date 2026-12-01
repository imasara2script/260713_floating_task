# Task List - Floating Window Automatic Task List Update on Date Change

- [x] Modify `app.js` to call `checkDailyReset()` in `refreshData()` and add periodic date-change check `setInterval`
- [x] Modify `floating.html` to call `checkDailyReset()` in `initializeV2()`
- [x] Modify `FloatingWindowService.kt` to listen for `Intent.ACTION_DATE_CHANGED`
- [x] Modify `MainActivity.kt` to listen for `Intent.ACTION_DATE_CHANGED`
- [x] Build and verify project (`gradle_build("app:assembleDebug")`)
