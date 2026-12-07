# Implementation Plan - Add Task Sorting Setting and Sticky Uncompleted Task Count Header

## Problem Statement
Users requested the ability to configure task sorting/display behavior in the Task Settings screen (`task-settings.html`). Specifically:
1. Add a setting item titled "未完/完了タスクの並べ替え表示" above "リセット・更新設定".
2. Default option: "未完タスクを上位に表示" (`pending_top`).
3. Alternative option: "並び替えない" (`none`).
4. When "並び替えない" is selected, display "未完タスク：〇件" at the top of the list in both full-screen mode and floating window.
5. **Additional requirement**: "未完タスク：〇件" must **not scroll away** (remain sticky/pinned at the top) when scrolling the task list in both full-screen mode and floating window.

## Proposed Changes

### Task Settings & Settings Manager
#### [MODIFY] [task-settings.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/task-settings.html)
- Add a new section/dropdown for "未完/完了タスクの並べ替え表示" above "リセット・更新設定".
  - Options:
    - `pending_top`: "未完タスクを上位に表示" (default)
    - `none`: "並び替えない"

#### [MODIFY] [settings-manager.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/settings-manager.js)
- Update `loadNewTaskSettings()` to load `taskSortOrder` from `localStorage` (default `'pending_top'`).
- Update `updateNewTaskSettings()` to save `taskSortOrder` to `localStorage`.

#### [MODIFY] [translations.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/translations.js)
- Add translation keys for:
  - `label_task_sort_order`: "未完/完了タスクの並べ替え表示"
  - `sort_pending_top`: "未完タスクを上位に表示"
  - `sort_none`: "並び替えない"

### Full-Screen Manager & Floating Window Rendering
#### [MODIFY] [app.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/app.js)
- Update `getVisibleFloatingTasks()` to check `taskSortOrder`. If `'none'`, keep tasks in `tasks` order without separating pending and completed.

#### [MODIFY] [manager-renderer.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/manager-renderer.js)
- When `taskSortOrder === 'none'`, render a sticky header banner at the top of the task card (`position: sticky; top: 0; z-index: 5;`) showing "未完タスク：〇件".

#### [MODIFY] [floating.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/floating.html)
- When `taskSortOrder === 'none'`, render "未完タスク：〇件" outside the scrollable task container (`#floating-task-container`), keeping it fixed at the top of the expanded floating window.

## Verification Plan

### Automated Tests
- None (HTML/JS assets; per project instructions, do not run Gradle build/tests for asset-only updates).

### Manual Verification
- Open Task Settings, select "並び替えない".
- Verify "未完タスク：〇件" appears at the top of the task list in both full-screen manager mode and floating window, and remains pinned/sticky when scrolling the list.
