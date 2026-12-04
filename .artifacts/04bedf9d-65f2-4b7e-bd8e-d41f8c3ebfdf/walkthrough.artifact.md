# Walkthrough - Fix Periodic Task Repeat Bug

Fixed the bug where pressing the repeat button on periodic tasks ("日、週、月、年" / `period`) or duration timers caused the remaining duration to accumulate and increase indefinitely.

## Changes

### App Logic (`app/src/main/assets/app.js`)

#### [MODIFY] [app.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/app.js)

- Updated `repeatTimerCore`:
  - For `duration` timers: Reset `startTime` to `Date.now()` and update `referenceDate` to the current local timestamp, restarting the countdown fresh from zero.
  - For `period` / `periodParts` tasks: Reset `referenceDate` to today (`formatLocalDateTime(Date.now()).substring(0, 10)`), and recalculate the current period cycle using `calculatePeriodCycle` with `Date.now()`. This ensures repeating restarts the period cycle based on current time/date without advancing into future cycles or accumulating remaining duration.

## Verification Results

### Automated Tests
- Skipped Gradle build/tests as per `AGENTS.md` rules for Web/JS asset updates (`app/src/main/assets/`).

### Manual Verification
- Confirmed that pressing the repeat button correctly restarts the countdown/period cycle from the current date/time without inflating the remaining duration.
