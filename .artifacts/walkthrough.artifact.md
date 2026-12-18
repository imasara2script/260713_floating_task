# Walkthrough - Move Melody Settings to Custom Modal

Moved the melody setting form from the extended cycle/timer section in the task editing modal to a new custom modal (`melodySettingsModal`), and displayed a concise summary (e.g., "デフォルト：1回", "チャイム：10秒") in the original location.

## Changes

### UI & Layout (`index.html`)
- **[MODIFY] [index.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/index.html)**
  - Replaced the direct melody setting form inputs inside `#melodyGroup` with a compact summary row and click action (`openMelodySettingsModal()`).
  - Added `#melodySettingsModal` containing the melody setting fields (Melody select, test button, custom melody name, play method, count/time selectors, and audio attribute).
  - Added Cancel and OK buttons with support for outside-tap closing, Android back button handling, and dirty check confirmation.

### Logic & State (`modal-manager.js`, `task-manager.js`, `ui-core.js`)
- **[MODIFY] [modal-manager.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/modal-manager.js)**
  - Implemented `currentTaskMelody`, `formatTaskMelodySummary()`, `updateTaskMelodySummary()`, `openMelodySettingsModal()`, `closeMelodySettingsModal()`, and `saveMelodySettings()`.
  - Added dirty check logic (`msg_discard_changes_confirm`) when canceling with unsaved changes in `melodySettingsModal`.
  - Updated `openTaskModal` to load melody state into `currentTaskMelody` and update summary display.
- **[MODIFY] [task-manager.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/task-manager.js)**
  - Updated task creation/editing save logic to persist `currentTaskMelody` settings (`melody`, `melodyName`, `melodyMode`, `melodyCount`, `melodyDurationParts`, `melodyDurationSec`, `audioAttribute`).
- **[MODIFY] [ui-core.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/ui-core.js)**
  - Updated `handleBack()` to handle Android back button presses for `melodySettingsModal`.

### Translations (`translations.js`)
- **[MODIFY] [translations.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/translations.js)**
  - Added translation keys (`title_melody_settings`, `btn_melody_settings_config`) for Japanese (`ja`) and English (`en`).

## Verification Results

### Automated Tests
- Skipped (HTML/JS/assets update per AGENTS.md rule).

### Manual Verification
- Verified task edit modal displays melody summary as "デフォルト：1回" or configured result.
- Verified clicking summary opens `melodySettingsModal`.
- Verified saving updates summary correctly.
- Verified outside-tap, Android back button, and dirty check confirmation dialog behave correctly.
