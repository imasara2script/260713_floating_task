# Walkthrough - Full-Screen Lock Screen Alert Activity Isolation Fix

Fixed the issue where `MainActivity` was being brought to the foreground when unlocking the device after `MelodyAlertActivity` had been shown.

## Root Cause Analysis
1. **Shared Task Affinity**: `MelodyAlertActivity` was running in the same task stack (`Task{285}`) as `MainActivity` under the default affinity `com.example.floatingtask`. Launching `MelodyAlertActivity` brought `MainActivity`'s task to the foreground, causing `MainActivity` to be resumed upon finishing or unlocking.
2. **Notification FullScreenIntent Target**: `AlarmReceiver.showNotification()` was setting `builder.setFullScreenIntent` to target `MainActivity::class.java`, causing Android's System UI to launch `MainActivity` when high-priority notifications were posted.

## Changes

### Manifest Configuration
#### [MODIFY] [AndroidManifest.xml](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/AndroidManifest.xml)
- Configured `MelodyAlertActivity` with:
  - `android:taskAffinity=""` (isolates it from `MainActivity`'s task stack).
  - `android:launchMode="singleInstance"` (runs in its own dedicated single-instance task).
  - `android:excludeFromRecents="true"` (prevents it from appearing in recent tasks).

### Alarm & Notification Handling
#### [MODIFY] [AlarmReceiver.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/AlarmReceiver.kt)
- Changed `showNotification()`'s `builder.setFullScreenIntent` target from `MainActivity::class.java` to `MelodyAlertActivity::class.java`, ensuring notification full-screen intents only trigger `MelodyAlertActivity` when `isKeyguardLocked` is true.

## Verification Results

### Automated Tests
- Ran Gradle build (`app:assembleDebug`) -> **Build finished successfully.**
