# Implementation Plan - Full-Screen Lock Screen Alert Activity for Melodies

Display a full-screen alert activity over the lock screen when melodies play due to timer expiration or reminder notifications, featuring Stop and Snooze buttons, task name, and elapsed/remaining timer display (matching stock alarm/timer apps like Google Clock).

## User Review Required

> [!IMPORTANT]
> - Implement `MelodyAlertActivity` with `setShowWhenLocked(true)` and `setTurnScreenOn(true)` to appear over the lock screen when an alarm/timer or reminder triggers.
> - Design `activity_melody_alert.xml` to match the requested screenshot: dark container, task name/info, large timer display, Stop button (`■`), and Snooze button (`+1:00`).

## Proposed Changes

### Kotlin Components & Layouts

#### [NEW] [MelodyAlertActivity.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/MelodyAlertActivity.kt)
- Full-screen activity configured to show over the lock screen and turn the screen on.
- Displays task name, elapsed/remaining timer count, and handles Stop and Snooze button actions.

#### [NEW] [activity_melody_alert.xml](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/res/layout/activity_melody_alert.xml)
- UI layout matching the attached screenshot: dark background, rounded container card, task title, large timer badge/text, stop button, and snooze (+1:00) button.

#### [MODIFY] [AlarmReceiver.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/AlarmReceiver.kt)
- In `ACTION_TIMER_EXPIRED` and `ACTION_REMINDER`, launch `MelodyAlertActivity` as a new task with high priority so it appears over the lock screen immediately when melody plays.

#### [MODIFY] [AndroidManifest.xml](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/AndroidManifest.xml)
- Register `MelodyAlertActivity` with `android:showWhenLocked="true"` and `android:turnScreenOn="true"`.

## Verification Plan

### Automated Tests
- None.

### Manual Verification
- Deploy app, set a timer or reminder, lock the screen, and verify that when the timer expires or reminder triggers, the full-screen alert activity appears directly over the lock screen with Stop and Snooze buttons, task name, and timer display.
