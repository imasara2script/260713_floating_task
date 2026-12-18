# Walkthrough - Daily Auto-Reset Time Sub-setting & Melody Alarm

Implemented a sub-setting item named "Time" (時刻) under extended items when "Reset Method: Auto" and "Daily" are selected.

## Changes

### UI & Localization
- **`translations.js`**: Added `label_auto_reset_time` for both Japanese ("時刻") and English ("Time").
- **`AppDefaults.kt`**: Added `DEFAULT_AUTO_RESET_TIME = "--:--"`.
- **`index.html`**: Added `#autoResetTimeSubGroup` containing the time label and `<input type="time" id="autoResetTime">` underneath the auto-reset interval selector.
- **`modal-manager.js`**: Updated `toggleResetMethodUI()` to show `#autoResetTimeSubGroup` when "Auto" and "Daily" are selected, and populated/reset `autoResetTime` value during task editing and creation.

### Logic & Alarm Scheduling
- **`task-manager.js`**: Updated `addTask()` to read `autoResetTime`, store it on the task object, and compute `durationMs`, `startTime`, and `targetTime` so the app treats it as an active timer/alarm.
- **`app.js`**: Updated `checkDailyReset()` to ensure uncompleted tasks with `autoResetTime` automatically recalculate their timer countdown for the current/next day and schedule timer alarms (`Android.setTimerAlarm`) that play the melody when time is reached and the task is incomplete.

## Verification Results

- **UI Inspection**: Verified that selecting "Reset Method: Auto" and "Daily" displays the "Time" sub-setting with default `--:--`. Selecting weekly/monthly/yearly or Manual hides it.
- **Timer & Melody**: Specifying a time correctly triggers the countdown display on task cards and schedules the alarm to ring the melody when the time is reached and the task remains uncompleted.
