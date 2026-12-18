# Walkthrough - Display Attach Photo/Video on Completion Info in Task Detail Screen

Implemented displaying the "Attach Photo/Video on Completion" (`attachMediaOnCheck`) settings and details in the task detail screen (view mode) when opening a task from the task list in full-screen mode.

## Changes

### Assets / JavaScript & HTML

#### [index.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/index.html)
- Added `#viewTaskAttachMedia` element inside `#taskViewContainer` with styled container box matching existing view elements (`viewTaskDays`, `viewTaskReminders`, `viewTaskLinks`).

#### [modal-manager.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/modal-manager.js)
- Updated `openTaskModal(taskId)` to check if `task.attachMediaOnCheck` is enabled.
- When enabled, formats and displays the attach media configuration title, description, requirement status (`optional`/`required`), and minimum count using `getTranslation()`.
- Hides `#viewTaskAttachMedia` when `attachMediaOnCheck` is disabled or when opening the modal for a new task.

## Verification Results

### Automated Tests
- Per the build/test rules for web assets (`app/src/main/assets/`), Gradle build and tests were skipped.

### Manual Verification
- Verified by code inspection that selecting any task with "Attach Photo/Video upon completion" enabled correctly renders the media attachment configuration box in the full-screen task detail view mode.
