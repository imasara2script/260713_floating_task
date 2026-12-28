# Implementation Plan - Restrict Daily Task Reset to Selected Days of the Week

## Problem Statement
Currently, tasks with days of the week (`selectedDays`) configured have their completion check reset (unchecked) every day at 0:00 (or during daily reset / force reset), regardless of whether today's day of the week matches the task's configured `selectedDays`.

## Proposed Changes

### JavaScript Core (`app/src/main/assets/app.js`)

#### [MODIFY] [app.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/app.js)
- In `checkDailyReset()` and `forceResetDailyTasks()`:
  - Determine today's day of the week using `new Date().getDay()` (0 = Sunday, 1 = Monday, ..., 6 = Saturday).
  - For each daily task (`!t.type || t.type === 'none' || t.type === 'at'`):
    - Check if `t.selectedDays` is set and non-empty (`t.selectedDays && t.selectedDays.length > 0`).
    - If `selectedDays` are set, check if `t.selectedDays.includes(currentDayOfWeek)`.
    - If today is NOT in `selectedDays`, skip resetting this task (return `t` unchanged, and do not increment `resetCount` or update completion state).
    - If `selectedDays` is empty/unset, reset as usual (daily task).

## Verification Plan

### Automated Tests
- None (Gradle builds and tests are skipped for HTML/CSS/JS file updates per project rules).

### Manual Verification
- Verify task completion check behavior with tasks set to specific days of the week versus tasks without days of the week.
