/**
 * Manager View Rendering Logic
 */

const REPEAT_ICON_SVG = `
    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <polyline points="17 1 21 5 17 9"></polyline>
        <path d="M3 11V9a4 4 0 0 1 4-4h14"></path>
        <polyline points="7 23 3 19 7 15"></polyline>
        <path d="M21 13v2a4 4 0 0 1-4 4H3"></path>
    </svg>
`;

const EDIT_SMALL_ICON_SVG = `
    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"></path>
        <path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"></path>
    </svg>
`;

const DRAG_HANDLE_SVG = `
    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" aria-hidden="true">
        <line x1="4" y1="7" x2="20" y2="7"></line>
        <line x1="4" y1="12" x2="20" y2="12"></line>
        <line x1="4" y1="17" x2="20" y2="17"></line>
    </svg>
`;

function getTaskColorRule(t) {
    if (!t.durationMs || t.completed) return { bgColor: '', textColor: '' };
    if (typeof bgThresholds === 'undefined' || !Array.isArray(bgThresholds) || bgThresholds.length === 0) return { bgColor: '', textColor: '' };
    const remainingSec = Math.max(0, (t.startTime + t.durationMs) - Date.now()) / 1000;
    if (remainingSec <= 0) return { bgColor: '', textColor: '' };
    const sortedRules = [...bgThresholds].sort((a, b) => a.threshold - b.threshold);
    const rule = sortedRules.find(r => remainingSec <= r.threshold);
    return rule ? { bgColor: rule.bgColor, textColor: rule.textColor } : { bgColor: '', textColor: '' };
}

function renderTaskItemElement(t, isEditMode) {
    const template = document.getElementById('manager-task-item-template');
    if (!template) {
        const fallback = document.createElement('li');
        fallback.className = 'task-item';
        fallback.dataset.id = t.id;
        fallback.textContent = t.text;
        return fallback;
    }

    const clone = template.content.cloneNode(true);
    const itemEl = clone.querySelector('.task-item');
    itemEl.dataset.id = t.id;

    const isTimer = !!t.durationMs;
    const isExpired = isTimer && (t.startTime + t.durationMs <= Date.now());
    if (isTimer && !t.completed) {
        itemEl.classList.add('timer-active');
    }

    const colorRule = getTaskColorRule(t);
    if (colorRule.bgColor) {
        itemEl.style.backgroundColor = colorRule.bgColor;
        itemEl.style.padding = '4px 6px';
        itemEl.style.borderRadius = '6px';
    }

    const dragHandle = itemEl.querySelector('.drag-handle');
    const controlSlot = itemEl.querySelector('.task-control-slot');
    const textEl = itemEl.querySelector('.task-text');
    const timerBadge = itemEl.querySelector('.timer-badge');
    const repeatBtn = itemEl.querySelector('.task-repeat-btn');

    if (textEl) {
        textEl.textContent = t.text;
        if (t.completed) textEl.classList.add('completed');
        else if (colorRule.textColor) textEl.style.color = colorRule.textColor;
    }

    const timerDisplay = (isTimer && !t.completed) ?
        (timerDisplayMode === 'countdown' ? (t.type === 'at' ? getRemainingTimeTextDetailed(t) : `${getRemainingTimeTextDetailed(t)} / ${getTotalTimeText(t)}`) : getEndTimeText(t)) : '';

    if (timerBadge && isTimer && !t.completed) {
        timerBadge.style.display = 'inline-block';
        timerBadge.dataset.taskId = t.id;
        timerBadge.textContent = timerDisplay;
        if (isExpired) timerBadge.classList.add('timer-expired');
        timerBadge.onclick = () => toggleTimerDisplayMode();
    } else if (timerBadge) {
        timerBadge.style.display = 'none';
    }

    if (isEditMode) {
        if (dragHandle) dragHandle.style.display = 'inline-flex';
        if (controlSlot) controlSlot.style.display = 'none';
        if (textEl) textEl.onclick = () => editTask(t.id);
        if (repeatBtn) repeatBtn.style.display = 'none';
    } else {
        if (dragHandle) dragHandle.style.display = 'none';
        if (controlSlot) {
            controlSlot.style.display = 'inline-flex';
            controlSlot.innerHTML = '';

            if (typeof isExportMode !== 'undefined' && isExportMode) {
                const chk = document.createElement('input');
                chk.type = 'checkbox';
                chk.className = 'task-checkbox';
                chk.checked = selectedExportIds.has(t.id);
                chk.onchange = () => { toggleExportSelection(t.id); render(); };
                controlSlot.appendChild(chk);
            } else if (typeof isDeleteMode !== 'undefined' && isDeleteMode) {
                const chk = document.createElement('input');
                chk.type = 'checkbox';
                chk.className = 'task-checkbox';
                chk.checked = selectedDeleteIds.has(t.id);
                chk.onchange = () => { toggleDeleteSelection(t.id); render(); };
                controlSlot.appendChild(chk);
            } else if (t.showCommentOnCheck && !t.completed) {
                const btn = document.createElement('button');
                btn.type = 'button';
                btn.className = 'btn-icon task-comment-btn';
                btn.title = 'コメント';
                btn.innerHTML = EDIT_SMALL_ICON_SVG;
                btn.onclick = () => toggleTask(t.id);
                controlSlot.appendChild(btn);
            } else {
                const chk = document.createElement('input');
                chk.type = 'checkbox';
                chk.className = 'task-checkbox';
                chk.checked = !!t.completed;
                chk.onchange = () => toggleTask(t.id);
                controlSlot.appendChild(chk);
            }
        }

        if (textEl) {
            if (typeof isExportMode !== 'undefined' && isExportMode) {
                textEl.onclick = () => { toggleExportSelection(t.id); render(); };
            } else if (typeof isDeleteMode !== 'undefined' && isDeleteMode) {
                textEl.onclick = () => { toggleDeleteSelection(t.id); render(); };
            } else {
                textEl.onclick = () => editTask(t.id);
            }
        }

        const canRepeat = isTimer && t.type !== 'at' && (!window.isExportMode) && (!window.isDeleteMode);
        if (repeatBtn && canRepeat) {
            repeatBtn.style.display = 'inline-flex';
            repeatBtn.onclick = () => repeatTimer(t.id);
        } else if (repeatBtn) {
            repeatBtn.style.display = 'none';
        }
    }

    return itemEl;
}

function render() {
    if (typeof draggingElement !== 'undefined' && draggingElement) return;
    if (typeof checkTaskLimitUnlocked === 'function') checkTaskLimitUnlocked();

    const btnToggleEdit = document.getElementById('btn-toggle-edit');
    if (btnToggleEdit) {
        if (isEditMode) btnToggleEdit.textContent = getTranslation('btn_edit_sort');
        else if (isExportMode || isDeleteMode) btnToggleEdit.textContent = getTranslation('btn_edit_menu');
        else btnToggleEdit.textContent = getTranslation('btn_edit_list');
        btnToggleEdit.classList.toggle('btn-secondary', !isEditMode);
        btnToggleEdit.classList.toggle('btn-primary', isEditMode);
    }

    // FABのSVGを壊さないよう、textContentは上書きせず状態属性と色だけ更新
    const addBtn = document.querySelector('#addTaskTrigger button');
    if (addBtn) {
        const isLimitReached = !isTaskLimitUnlocked && tasks.length >= 3;
        addBtn.dataset.limitReached = isLimitReached ? '1' : '0';
        const label = getTranslation(isLimitReached ? 'btn_add_task_limit' : 'btn_add_task');
        addBtn.setAttribute('aria-label', label);
        addBtn.setAttribute('title', label);
        addBtn.style.background = isLimitReached ? '#E11D48' : '#4F46E5';
        addBtn.style.borderColor = isLimitReached ? '#E11D48' : '#4F46E5';
        addBtn.style.color = '#FFFFFF';
    }

    const sortOrder = localStorage.getItem('taskSortOrder') || 'pending_top';
    const managerTasks = isEditMode ? tasks : (
        sortOrder === 'none' ? tasks : [
            ...tasks.filter(t => isPendingForDisplay(t)),
            ...tasks.filter(t => !isPendingForDisplay(t))
        ]
    );

    const pendingTasks = tasks.filter(t => isPendingForDisplay(t));
    if (typeof Android !== 'undefined' && Android.updatePendingTaskCount) {
        try { Android.updatePendingTaskCount(pendingTasks.length); } catch(e) {}
    }

    const managerList = document.getElementById('managerTaskList');
    if (managerList) {
        const nodes = [];
        if (sortOrder === 'none' && !isEditMode) {
            const summaryLi = document.createElement('li');
            summaryLi.className = 'pending-summary-banner';
            summaryLi.style.cssText = 'list-style: none; position: sticky; top: 0; z-index: 5; margin-bottom: 10px; padding: 10px 14px; background: #EEF2FF; border: 1px solid #C7D2FE; border-radius: 12px; font-weight: 700; color: #4338CA; font-size: 13px; display: flex; align-items: center; justify-content: space-between;';
            summaryLi.innerHTML = `<span>未完タスク：${pendingTasks.length}件</span>`;
            nodes.push(summaryLi);
        }

        if (isEditMode) {
            managerTasks.forEach(t => {
                nodes.push(renderTaskItemElement(t, true));
            });
        } else {
            const groups = [];
            const getGroupKey = (t) => {
                if (!t.selectedDays || t.selectedDays.length === 0) return 'daily';
                return t.selectedDays.sort((a, b) => a - b).join(',');
            };

            const groupedTasks = managerTasks.reduce((acc, t) => {
                const key = getGroupKey(t);
                if (!acc[key]) { acc[key] = []; groups.push(key); }
                acc[key].push(t);
                return acc;
            }, {});

            if (groups.includes('daily')) {
                const idx = groups.indexOf('daily');
                groups.splice(idx, 1);
                groups.unshift('daily');
            }

            groups.forEach((key, groupIdx) => {
                const tasksInGroup = groupedTasks[key];
                if (key !== 'daily' || groupIdx > 0) {
                    const headerText = key === 'daily' ? getTranslation('header_title') : getTaskDaysText(tasksInGroup[0]);
                    const headerLi = document.createElement('li');
                    headerLi.className = 'group-header';
                    headerLi.style.cssText = 'list-style: none; margin-top: 18px; margin-bottom: 6px; padding: 0 6px;';
                    headerLi.innerHTML = `<div style="font-weight: 700; font-size: 12px; color: #64748B; letter-spacing: 0.02em;">${headerText}</div>`;
                    nodes.push(headerLi);
                }

                tasksInGroup.forEach(t => {
                    nodes.push(renderTaskItemElement(t, false));
                });
            });
        }
        managerList.replaceChildren(...nodes);
    }

    const historyContent = document.getElementById('history-content');
    if (historyContent && historyContent.style.display === 'block' && currentCalendarTaskId === null) {
        if (typeof renderHistory === 'function') renderHistory();
    }

    if (typeof updateStorageUsage === 'function') {
        updateStorageUsage();
    }
}

function updateTimersOnly() {
    if (typeof draggingElement !== 'undefined' && draggingElement) return;
    tasks.forEach(t => {
        if (t.durationMs && !t.completed) {
            const isExpired = (t.startTime + t.durationMs <= Date.now());
            const timerDisplay = (timerDisplayMode === 'countdown' ? (t.type === 'at' ? getRemainingTimeTextDetailed(t) : `${getRemainingTimeTextDetailed(t)} / ${getTotalTimeText(t)}`) : getEndTimeText(t));
            document.querySelectorAll(`.manager-timer-badge[data-task-id="${t.id}"]`).forEach(el => {
                if (el.textContent !== timerDisplay) el.textContent = timerDisplay;
                el.classList.toggle('timer-expired', isExpired);
            });

            const colorRule = getTaskColorRule(t);
            const itemEl = document.querySelector(`.task-item[data-id="${t.id}"]`);
            if (itemEl) {
                itemEl.style.backgroundColor = colorRule.bgColor || '';
                itemEl.style.borderRadius = colorRule.bgColor ? '6px' : '';
                itemEl.style.padding = colorRule.bgColor ? '4px 6px' : '';
                const textEl = itemEl.querySelector('.task-text');
                if (textEl && !t.completed) {
                    textEl.style.color = colorRule.textColor || '';
                }
            }
        }
    });
}

// 定期的にUIを更新
setInterval(() => {
    const hasActiveTimers = tasks.some(t => t.durationMs && !t.completed);
    if (hasActiveTimers) updateTimersOnly();
}, 1000);