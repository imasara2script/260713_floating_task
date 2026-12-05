# Implementation Plan - Fix Count Playback & Add Count Behavior Settings

## Problem Description
1. When melody playback was set to "Count" (回数) (e.g. 2 or 3 times), test playback stopped after just 1 time. This was caused by `mediaPlayer?.isPlaying` temporarily evaluating to `false` between play iterations, triggering JS status polling (`checkMelodyStatus()`) to prematurely call `stopMelodyTest()`.
2. The user requested an option in the Melody Settings screen to switch between two count playback modes:
   - **「〇回再生したら止まる」 (Stop after playing N times)**: Play continuously or seamlessly for total duration (`audio duration * count`).
   - **「1回だけ再生する処理を〇回繰り返す」 (Repeat single-play process N times)**: Independently repeat/restart 1 single-play cycle N times.

## Proposed Changes

### UI & Settings
#### [MODIFY] [melody-settings.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/melody-settings.html)
- Add a new setting item in the settings card for selecting the count playback style:
  - Option 1: `repeat_single` ("1回だけ再生する処理を〇回繰り返す") [Default]
  - Option 2: `stop_after_count` ("〇回再生したら止まる")

#### [MODIFY] [settings-manager.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/settings-manager.js)
- Update `loadMelodySettings()` to load `melodyCountPlayStyle` from `localStorage` (default `'repeat_single'`), populate `#countPlayStyleSelect`, and sync with native (`Android.setMelodyCountPlayStyle`).
- Add `updateMelodyCountPlayStyle()` to persist changes and update native settings.

#### [MODIFY] [translations.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/translations.js)
- Add translation strings in Japanese and English for the new count playback style setting.

### Native & Audio Logic
#### [MODIFY] [MelodyPlayer.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/MelodyPlayer.kt)
- Add `isBusyPlaying: Boolean` state flag. Keep `isBusyPlaying = true` from `play()` invocation until all target count iterations complete or `stop()` is explicitly called. This prevents `isPlaying()` from flaking to `false` between count iterations and avoids JS race conditions.
- Implement both count playback styles:
  - **`repeat_single`**: Non-looping per count (`isLooping = false`), handles iterations sequentially via `handlePlayFinished` until `currentPlayCount > targetPlayCount`.
  - **`stop_after_count`**: Sets `isLooping = true`, calculates total duration (`single audio duration * targetPlayCount`), and auto-stops after the total duration elapses.

#### [MODIFY] [FloatingWindowService.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/FloatingWindowService.kt) & [MainActivity.kt](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/java/com/example/floatingtask/MainActivity.kt)
- Expose `@JavascriptInterface fun setMelodyCountPlayStyle(style: String)` to save preference and update `MelodyPlayer`.
- Load `melodyCountPlayStyle` preference on startup.

## Verification Plan

### Automated Tests
- None (per user instructions in AGENTS.md, web/assets changes are tested by the user/manual execution).

### Manual Verification
- In Melody Settings, verify the new dropdown setting "「回数」再生時の動作方式" appears with options "1回だけ再生する処理を〇回繰り返す" and "〇回再生したら止まる".
- In Task Edit screen, test setting melody count to 2 or 3 times and running "テスト再生":
  - Verify with "1回だけ再生する処理を〇回繰り返す": it plays 1 time, restarts, and plays for the exact specified count before stopping.
  - Verify with "〇回再生したら止まる": it plays seamlessly for the total duration of specified count before stopping.
