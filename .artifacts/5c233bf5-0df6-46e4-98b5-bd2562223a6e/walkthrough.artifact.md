# Walkthrough - Full-Screen Lock Screen Alert Activity for Melodies

Implemented a full-screen alert activity that appears over the lock screen when melodies play due to timer expiration or reminder notifications (only when the device is locked), featuring task name, elapsed timer display, and Stop and Snooze buttons, with a 10-second auto-dismiss timeout if no action is taken.

## Changes

### UI & Layout
#### [NEW] [activity_melody_alert.xml](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/res/layout/activity_melody_alert.xml)
- Created a dark-themed full-screen layout matching the requested design:
  - Rounded container card with task title and timer info.
  - Large elapsed/remaining time display (`-00:00` format).
  - Prominent stop button (`■`).
  - Snooze button (`+1:00` / snooze duration configured in settings).

### Activity & Logic
#### [NEW] [MelodyAlertActivity.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/MelodyAlertActivity.kt)
- Developed `MelodyAlertActivity` configured with `setShowWhenLocked(true)` and `setTurnScreenOn(true)` to wake up the screen and show directly over the lock screen when locked.
- Added a 10-second timeout (`handler.postDelayed`) to automatically call `finish()` if neither stop nor snooze is selected within 10 seconds.
- Includes a live timer ticker running every second to update elapsed time.
- Handles "Stop" (stops melody, records history, cancels notifications) and "Snooze" (reschedules timer/alarm, starts snooze notification, stops melody).
- Disables back button press to ensure user interacts with stop or snooze.

#### [MODIFY] [AlarmReceiver.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/AlarmReceiver.kt)
- Updated `ACTION_TIMER_EXPIRED` and `ACTION_REMINDER` to check `KeyguardManager.isKeyguardLocked` and launch `MelodyAlertActivity` **only when the device is locked**.

#### [MODIFY] [AndroidManifest.xml](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/AndroidManifest.xml)
- Registered `MelodyAlertActivity` with `android:showWhenLocked="true"` and `android:turnScreenOn="true"`.

## Verification Results

### Automated Tests
- Ran Gradle build (`app:assembleDebug`) -> **Build finished successfully.**
