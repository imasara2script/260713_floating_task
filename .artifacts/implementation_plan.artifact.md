# Move Melody Settings to Custom Modal in Task Edit Screen

Move the melody setting form located inside the extended item "Cycle/Timer" (`melodyGroup`) in the task editing screen to a new custom modal (`melodySettingsModal`), and display the configured result in the original place (e.g., "デフォルト：1回", "チャイム：10秒").

## User Review Required

> [!IMPORTANT]
> - A new custom modal (`melodySettingsModal`) will be added to `index.html`.
> - It includes support for outside-tap closing, Android back button closing, cancel action mapping, and dirty checking (confirm discard changes if settings are edited).
> - The task edit modal will show a summary row/button (e.g. "デフォルト：1回") which opens the melody settings custom modal when clicked.

## Proposed Changes

### UI & Modal (`index.html`)
- **[MODIFY] [index.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/index.html)**
  - Replace the direct melody form inputs inside `#melodyGroup` with a clickable summary element (e.g., `<div id="taskMelodySummaryContainer" onclick="openMelodySettingsModal()">...</div>`).
  - Add `<div id="melodySettingsModal" class="modal-overlay">` containing the melody setting form (Melody select, test button, custom melody name, play method, count/duration pickers, audio attribute).
  - Add action buttons (Cancel with dirty check / Confirm OK).

### Logic & State Management (`modal-manager.js`, `task-manager.js`, `ui-core.js`)
- **[MODIFY] [modal-manager.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/modal-manager.js)**
  - Implement `openMelodySettingsModal()`, `closeMelodySettingsModal(force)`, `saveMelodySettings()`, `updateTaskMelodySummary()`, and helper function `formatTaskMelodySummary()`.
  - Wire up outside-tap closing and dirty check for `melodySettingsModal`.
  - Update task modal open/load/reset logic to initialize and save melody settings.
- **[MODIFY] [task-manager.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/task-manager.js)**
  - Include melody configuration (`melody`, `melodyMode`, `melodyCount`, `melodyDurationParts`, `melodyDurationSec`, `melodyName`, `audioAttribute`) when saving or adding tasks.
- **[MODIFY] [ui-core.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/ui-core.js)**
  - Update `handleBack()` to handle `melodySettingsModal` with highest priority among custom modals.

## Verification Plan

### Automated Tests
- None (HTML/JS/assets update per AGENTS.md rule: do not run gradle build or build tests for asset changes).

### Manual Verification
- Open task add/edit modal.
- Set timer (e.g. Duration or Period).
- Verify the melody summary is displayed as "デフォルト：1回" or similar.
- Click the melody summary to open the new custom modal (`melodySettingsModal`).
- Change melody settings (e.g., Chime, 10 seconds / time mode), click OK, and verify the summary updates to "チャイム：10秒".
- Test outside-tap closing, Android back button closing, and dirty check confirmation dialog when canceling with unsaved changes.
