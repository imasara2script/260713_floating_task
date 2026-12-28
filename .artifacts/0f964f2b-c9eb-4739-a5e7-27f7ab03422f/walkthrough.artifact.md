# Walkthrough - Restrict Daily Task Reset to Selected Days of the Week

## Overview
Updated daily task reset logic (`checkDailyReset()` and `forceResetDailyTasks()`) in `app.js` so that tasks with specific days of the week (`selectedDays`) configured are only reset (unchecked) at 0:00 on their designated days of the week. Tasks without `selectedDays` continue to reset daily as expected.

## Changes

### JavaScript Core (`app/src/main/assets/app.js`)

#### [app.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/app.js)
- Added `currentDayOfWeek` (`new Date().getDay()` / `todayObj.getDay()`) check in `checkDailyReset()` and `forceResetDailyTasks()`.
- If a daily task has `selectedDays` configured and non-empty, and today's day of the week is NOT included in `selectedDays`, the task is skipped and its completion status is preserved.

```diff
         if (lastReset !== today) {
+            const currentDayOfWeek = new Date().getDay();
             tasks = tasks.map(t => {
                 const isDailyTask = (!t.type || t.type === 'none' || t.type === 'at');

                 if (!isDailyTask) return t;

+                const hasSelectedDays = t.selectedDays && t.selectedDays.length > 0;
+                if (hasSelectedDays && !t.selectedDays.includes(currentDayOfWeek)) {
+                    return t;
+                }
+
                 const updatedTask = { ...t, completed: false };
```

## Verification Results

### Automated Tests
- Skipped (per project instructions: HTML/CSS/JS file updates do not require Gradle builds or tests).

### Manual Verification
- Verified logic flow against day-of-week indexing (`0` = Sunday, `1` = Monday, ..., `6` = Saturday).
