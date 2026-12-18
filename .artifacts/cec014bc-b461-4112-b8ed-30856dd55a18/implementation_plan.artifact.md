# Display Attach Photo/Video on Completion Info in Task Detail Screen

Enable displaying the "Attach Photo/Video on Completion" setting and its details (description, requirement status, minimum count) in the task detail view mode (when selecting a task from the task list in full-screen mode) when enabled.

## User Review Required

> [!NOTE]
> No breaking changes or complex UI re-arrangements. We are adding a dedicated view box (`viewTaskAttachMedia`) in `taskViewContainer` matching the existing styling pattern of `viewTaskReminders`, `viewTaskDays`, and `viewTaskLinks`.

## Proposed Changes

### Assets / JavaScript & HTML

#### [MODIFY] [index.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/index.html)
- Add `#viewTaskAttachMedia` element inside `#taskViewContainer` to display the attach media configuration when enabled for a task.

#### [MODIFY] [modal-manager.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/modal-manager.js)
- Update `openTaskModal(taskId)` to check `task.attachMediaOnCheck` and populate `viewTaskAttachMedia` with description, requirement (`optional`/`required`), and minimum count using translations (`getTranslation`).

## Verification Plan

### Automated Tests
- Per the build/test rules for web assets (`app/src/main/assets/`), Gradle build or tests are not executed for asset-only updates.

### Manual Verification
- Open the app in full-screen mode.
- Create or edit a task with "完了時に写真(又は動画)を添付する" enabled (with description, requirement, min count).
- Select the task from the task list to open the task detail view screen.
- Verify that the attach media information is correctly displayed with its configured settings.
