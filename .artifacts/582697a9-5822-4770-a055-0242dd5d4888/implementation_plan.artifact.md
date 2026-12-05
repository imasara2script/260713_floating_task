# Implementation Plan - Melody Auto-Stop Setting & Playback Fix

## Problem Description
- Melody playback set to "count: 1" can occasionally loop infinitely (for 3 hours or more) due to `MediaPlayer` behavior or missing/skipped `OnCompletionListener`.
- The melody settings screen needs an "Auto-stop" (自動停止) setting item with an initial value of **10 minutes** (10分).
- The time input form for auto-stop must reuse the duration input form from the task editing screen (the duration picker dialog / duration button pattern used for task duration or melody duration).
- For count-specified playback, the player should not rely solely on `OnCompletionListener` and instead determine stop timing based on audio duration info and elapsed playback time.

## Proposed Changes

### Melody Settings & UI
#### [MODIFY] [melody-settings.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/melody-settings.html)
- Replace the numeric input for `maxMelodyDuration` with a duration button (`maxMelodyDurationBtn`) that reuses the task edit screen's duration picker form (`requestDurationPicker('max_melody_duration')`).
- Add label and description for Auto-stop ("自動停止") with initial value set to 10 minutes.

#### [MODIFY] [settings-manager.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/settings-manager.js)
- Update `loadMelodySettings()` to load max melody duration (in seconds, default 600 seconds = 10 minutes), convert it to hours/minutes/seconds parts, and update `maxMelodyDurationBtn` text.
- Update duration selection handler to save max melody duration in seconds and call `Android.setMaxMelodyDuration(seconds)`.

#### [MODIFY] [modal-manager.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/modal-manager.js)
- Add support for `max_melody_duration` in `requestDurationPicker` and `onDurationSelected` to correctly manage hours, minutes, and seconds for the auto-stop setting.

#### [MODIFY] [translations.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/translations.js)
- Add translation strings for auto-stop label and description in Japanese and English.

### Melody Player & Native Integration
#### [MODIFY] [MelodyPlayer.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/MelodyPlayer.kt)
- Update default `maxMelodyDurationSec` to `600` (10 minutes).
- Fix playback logic for count mode (`normMode == "count"`): Do not rely solely on `OnCompletionListener`. Use audio duration info (`mp.duration`) and elapsed time / timeout handler to schedule precise stop/restart timings for each count and enforce the auto-stop limit.

#### [MODIFY] [FloatingWindowService.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/FloatingWindowService.kt) & [MainActivity.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/MainActivity.kt)
- Update default shared preference value for `maxMelodyDuration` from `5` to `600`.

## Verification Plan

### Automated Tests
- None (HTML/JS/WebView files and audio player logic modifications; per user instructions, do not run Gradle builds or test suites when updating assets/Web files).

### Manual Verification
- Verify melody settings screen displays the "Auto-stop" setting with initial value "10分0秒".
- Click the duration button to open the duration picker and adjust auto-stop time.
- Verify count-mode melody playback stops correctly after the specified count and auto-stop duration without infinite looping.
