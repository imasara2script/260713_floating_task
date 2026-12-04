# Fix Bug: Restart Countdown from Current Date/Time on Repeat Button Press

## Problem Description

When pressing the repeat button on tasks with periodicity ("日、週、月、年" / `period`) or duration timers, the previous logic advanced `targetRefNow` to future end times (`task.startTime + task.durationMs + 1000`). This caused periodic tasks to jump to subsequent periods on every click, increasing the remaining duration cumulatively.
User requirement: **"When the repeat button is pressed, restart the countdown from zero based on the current date/time."** ("リピートボタンを押したら「現在の日時を基準としてカウントをゼロから再スタートする」という動作にしてください。")

## Proposed Changes

### App Logic (`app/src/main/assets/app.js`)

#### [MODIFY] [app.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/app.js)

- Update `repeatTimerCore(taskId)`:
  - For `duration` tasks: Reset `startTime = Date.now()` and update `referenceDate` to the current local time.
  - For `period` / `periodParts` tasks: Set `referenceDate` to today (`formatLocalDateTime(Date.now()).substring(0, 10)`), and recalculate `cycle` using `calculatePeriodCycle` with `Date.now()`. This ensures the cycle restarts from the current date/time without accumulating future periods.

## Verification Plan

### Manual Verification
- Deploy/run the app and test:
  1. Create a periodic task (e.g. Day, Week, Month, Year).
  2. Press the repeat button.
  3. Verify that the countdown/remaining duration restarts from zero/current time and does not increase or accumulate on subsequent repeat presses.
