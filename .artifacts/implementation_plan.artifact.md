# Implementation Plan - Daily Auto-Reset Time Sub-setting & Melody Alarm

Add a "Time" (時刻) sub-setting item under extended items when "Reset Method: Auto" and "Daily" are selected. If a time is specified, display remaining time and trigger melody when the time is reached and task is incomplete.

## User Review Required

- **UI Placement**: The "Time" sub-setting will appear right below the "Auto Reset Interval" dropdown when "Auto" and "Daily" are selected.
- **Default Value**: `--:--`. When specified (e.g. `18:00`), it acts as a daily timer/alarm target.

## Proposed Changes

### UI and Localization
#### [MODIFY] [translations.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/translations.js)
- Add `label_auto_reset_time: "時刻"` (JA) and `"Time"` (EN).

#### [MODIFY] [AppDefaults.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/AppDefaults.kt)
- Add `DEFAULT_AUTO_RESET_TIME = "--:--"`.

#### [MODIFY] [index.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/index.html)
- Add `#autoResetTimeSubGroup` containing time label and `<input type="time" id="autoResetTime">` inside `#autoResetIntervalSubGroup`.

#### [MODIFY] [modal-manager.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/modal-manager.js)
- Update `toggleResetMethodUI()` (and `autoResetInterval` change listener) to show/hide `#autoResetTimeSubGroup` based on `resetMethod === 'auto'` and `autoResetInterval === 'daily'`.
- Populate `autoResetTime` value when editing tasks.

### Logic and Alarm Scheduling
#### [MODIFY] [task-manager.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/task-manager.js)
- In `addTask()`, when `resetMethod === 'auto'` and `autoResetInterval === 'daily'` and `autoResetTime` is specified, calculate `durationMs`, `startTime`, and `targetTime`. Save `autoResetTime` to task object.

#### [MODIFY] [app.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/app.js)
- Ensure daily auto-reset tasks with `autoResetTime` correctly schedule timer alarms and reset/recalculate on new days.

## Verification Plan

### Automated Tests
- Gradle build test (Kotlin side only). JS files are verified by app deployment/runtime.

### Manual Verification
- Open task add/edit modal, select Reset Method: Auto and Daily -> verify "時刻" (Time) field appears with default `--:--`.
- Select weekly/monthly/yearly or Manual -> verify "時刻" field is hidden.
- Specify a time (e.g., 1 minute later) -> verify remaining time is displayed on task list/badge.
- Wait until time is reached with task incomplete -> verify melody plays.
