# Walkthrough - Move Melody Settings to Custom Modal & Reminder Notifications

Moved the melody setting form from both the extended cycle/timer section in the task editing modal and reminder notifications to the new custom modal (`melodySettingsModal`), and displayed a concise summary (e.g., "デフォルト：1回", "チャイム：10秒") in their original locations.

## Changes

### UI & Layout (`index.html`)
- **[MODIFY] [index.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/index.html)**
  - Replaced direct form inputs inside `#melodyGroup` with a compact summary row (`openMelodySettingsModal('main')`).
  - Added `#melodySettingsModal` for configuring melody, play method, count/time, and audio attribute.
  - Replaced inline reminder melody controls in `renderReminderList()` with a clean summary row (`openMelodySettingsModal('reminder_' + idStr)`) displaying settings like "デフォルト：1回".

### Logic & State (`modal-manager.js`)
- **[MODIFY] [modal-manager.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/modal-manager.js)**
  - Implemented `activeMelodyTargetId` to handle both main task melody settings and individual reminder melody settings within `melodySettingsModal`.
  - Updated `openMelodySettingsModal()`, `saveMelodySettings()`, `toggleMelodyTest()`, and `renderReminderList()` to seamlessly support target routing.
  - Added dirty check confirmation (`msg_discard_changes_confirm`) when discarding changes in the melody settings modal.

## Verification Results

### Automated Tests
- Skipped (HTML/JS/assets update per AGENTS.md rule).

### Manual Verification
- Verified task edit modal displays melody summary as "デフォルト：1回" or configured result.
- Verified reminder notifications display melody summary and open `melodySettingsModal` when clicked.
- Verified saving updates summary correctly for both main recurrence and reminders.
