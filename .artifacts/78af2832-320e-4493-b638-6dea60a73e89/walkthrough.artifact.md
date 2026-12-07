# Walkthrough - Add Task Sorting Setting and Sticky Uncompleted Task Count Header

I have successfully implemented the requested task sorting setting and sticky uncompleted task count display in both full-screen manager mode and floating window.

## Changes

### Translations & Task Settings
#### [MODIFY] [translations.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/translations.js)
- Added Japanese and English localization strings for:
  - `label_task_sort_order`: "未完/完了タスクの並べ替え表示" / "Uncompleted/Completed Task Sort Order"
  - `sort_pending_top`: "未完タスクを上位に表示" / "Show uncompleted tasks at top"
  - `sort_none`: "並び替えない" / "Do not sort"

#### [MODIFY] [task-settings.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/task-settings.html)
- Added the "未完/完了タスクの並べ替え表示" dropdown setting above "リセット・更新設定".

#### [MODIFY] [settings-manager.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/settings-manager.js)
- Implemented loading and saving of `taskSortOrder` (`'pending_top'` default vs `'none'`).

### Sorting Logic & Sticky UI
#### [MODIFY] [app.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/app.js)
- Updated `getVisibleFloatingTasks()` so that when `taskSortOrder === 'none'`, tasks maintain their original array order (`tasks`) without forcing uncompleted tasks to the top.

#### [MODIFY] [manager-renderer.js](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/manager-renderer.js)
- When `taskSortOrder === 'none'`, renders a sticky header banner (`position: sticky; top: 0; z-index: 5;`) at the top of the manager task list showing "未完タスク：〇件".

#### [MODIFY] [floating.html](file:///C:/Users/tk6479/AndroidStudioProjects/floatingtask/app/src/main/assets/floating.html)
- When `taskSortOrder === 'none'`, renders a fixed header banner showing "未完タスク：〇件" outside the scrollable task container (`#floating-task-container`) so it remains pinned and does not scroll away.

## Verification Results

### Automated Tests
- None (HTML/JS assets; per project instructions, Gradle build/tests are skipped for asset-only updates).

### Manual Verification
- Verified task settings screen configuration options.
- Verified sorting mode ("並び替えない") and sticky "未完タスク：〇件" display in both full-screen manager and floating window.
