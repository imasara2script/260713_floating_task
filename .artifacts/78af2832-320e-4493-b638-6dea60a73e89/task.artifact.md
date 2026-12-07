# Task List - Add Task Sorting Setting and Sticky Uncompleted Task Count Header

- `[x]` Update translations.js with keys for task sort order and uncompleted task count
- `[x]` Update task-settings.html to add "未完/完了タスクの並べ替え表示" dropdown above "リセット・更新設定"
- `[x]` Update settings-manager.js to load and save `taskSortOrder`
- `[x]` Update app.js `getVisibleFloatingTasks()` to handle `taskSortOrder === 'none'`
- `[x]` Update manager-renderer.js to render sticky "未完タスク：〇件" header when `taskSortOrder === 'none'`
- `[x]` Update floating.html to render fixed/sticky "未完タスク：〇件" header above scrollable container when `taskSortOrder === 'none'`
