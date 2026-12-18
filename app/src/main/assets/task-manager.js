/**
 * Task Data and Operation Management Logic
 */

function addTask() {
    console.log("addTask called");
    const input = document.getElementById('taskInput');
    const text = input ? input.value.trim() : "";
    const noteInput = document.getElementById('taskNote');
    const note = noteInput ? noteInput.value.trim() : "";
    const referenceDateInput = document.getElementById('referenceDate');
    let referenceDate = referenceDateInput ? referenceDateInput.value : "";
    const unitSelect = document.getElementById('timerUnit');
    const melodySelect = document.getElementById('melodySelect');
    const melodyModeSelect = document.getElementById('melodyMode');

    const resetMethodSelect = document.getElementById('resetMethod');
    const resetMethodVal = resetMethodSelect ? resetMethodSelect.value : "auto";
    const autoResetIntervalSelect = document.getElementById('autoResetInterval');
    const autoResetIntervalVal = autoResetIntervalSelect ? autoResetIntervalSelect.value : "daily";
    const autoResetTimeInput = document.getElementById('autoResetTime');
    const autoResetTimeVal = (resetMethodVal === 'auto' && autoResetIntervalVal === 'daily' && autoResetTimeInput) ? autoResetTimeInput.value.trim() : "";

    const manualParts = (typeof currentManualResetParts !== 'undefined' && currentManualResetParts) ? {
        y: parseInt(currentManualResetParts.y) || 0,
        m: parseInt(currentManualResetParts.m) || 0,
        w: parseInt(currentManualResetParts.w) || 0,
        d: parseInt(currentManualResetParts.d) || 0,
        h: parseInt(currentManualResetParts.h) || 0,
        min: parseInt(currentManualResetParts.min) || 0,
        s: parseInt(currentManualResetParts.s) || 0
    } : { y: 0, m: 0, w: 0, d: 0, h: 0, min: 0, s: 0 };

    let manualDurationMs = 0;
    if (resetMethodVal === 'manual') {
        const totalDays = (manualParts.y * 365) + (manualParts.m * 30) + (manualParts.w * 7) + manualParts.d;
        manualDurationMs = (totalDays * 24 * 3600 + manualParts.h * 3600 + manualParts.min * 60 + manualParts.s) * 1000;
    }

    if ((resetMethodVal === 'manual' && manualDurationMs > 0) && !referenceDate) {
        referenceDate = typeof formatLocalDateTime === 'function' ? formatLocalDateTime(Date.now()) : '';
        if (referenceDateInput) {
            referenceDateInput.value = referenceDate;
        }
    }

    if (unitSelect && unitSelect.value === 'duration' && !referenceDate) {
        referenceDate = typeof formatLocalDateTime === 'function' ? formatLocalDateTime(Date.now()) : '';
        if (referenceDateInput) {
            referenceDateInput.value = referenceDate;
        }
    }

    if (!text) {
        showModal(getTranslation('msg_input_task_name'), {
            hideCancel: true,
            onConfirm: () => { if (input) input.focus(); }
        });
        return;
    }

    const audioAttrSelect = document.getElementById('taskAudioAttribute');
    const applyMode = localStorage.getItem('melodyAudioApplyMode') || 'global';
    const defaultAttr = localStorage.getItem('melodyAudioAttribute') || 'alarm';
    const audioAttr = (applyMode === 'per_task' && audioAttrSelect) ? audioAttrSelect.value : defaultAttr;

    const melodyCountInput = document.getElementById('melodyCount');
    const mCount = melodyCountInput ? Math.max(1, parseInt(melodyCountInput.value) || 1) : 1;
    const mDurParts = (typeof currentMelodyDuration !== 'undefined' && currentMelodyDuration) ? { ...currentMelodyDuration } : { h: "0", m: "5", s: "0" };
    const mSecCalc = (parseInt(mDurParts.h)||0)*3600 + (parseInt(mDurParts.m)||0)*60 + (parseInt(mDurParts.s)||0);
    const mSec = mSecCalc > 0 ? mSecCalc : 300;
    const selectedMelodyMode = melodyModeSelect ? melodyModeSelect.value : "count";

    const manualMelody = (typeof currentManualMelodySettings !== 'undefined' && currentManualMelodySettings) ? currentManualMelodySettings : { melody: 'default', melodyMode: 'count', melodyCount: '1', audioAttribute: 'default' };

    let effectiveMelody = melodySelect ? melodySelect.value : 'default';
    let effectiveMelodyMode = selectedMelodyMode;
    let effectiveMelodyCount = mCount;
    let effectiveAudioAttr = audioAttr;

    if (resetMethodVal === 'manual') {
        effectiveMelody = manualMelody.melody;
        effectiveMelodyMode = manualMelody.melodyMode;
        effectiveMelodyCount = parseInt(manualMelody.melodyCount) || 1;
        effectiveAudioAttr = manualMelody.audioAttribute;
    }

    let targetTask;
    if (editingTaskId) {
        targetTask = tasks.find(t => t.id === editingTaskId);
        if (targetTask) {
            targetTask.text = text;
            targetTask.note = note;
            targetTask.type = unitSelect ? unitSelect.value : "none";
            targetTask.referenceDate = referenceDate;
            targetTask.showCommentOnCheck = document.getElementById('showCommentOnCheck').checked;
            targetTask.attachMediaOnCheck = document.getElementById('attachMediaOnCheck').checked;
            targetTask.attachMediaDescription = document.getElementById('attachMediaDescription').value.trim();
            targetTask.attachMediaRequirement = document.getElementById('attachMediaRequirement').value;
            targetTask.attachMediaMinCount = Math.max(1, parseInt(document.getElementById('attachMediaMinCount').value) || 1);
            targetTask.resetMethod = resetMethodVal;
            targetTask.autoResetInterval = autoResetIntervalVal;
            targetTask.autoResetTime = autoResetTimeVal;
            targetTask.manualResetParts = manualParts;
            targetTask.selectedDays = Array.from(document.querySelectorAll('.reset-day-check:checked')).map(el => parseInt(el.value));
            targetTask.melodyMode = effectiveMelodyMode;
            targetTask.melodyCount = effectiveMelodyCount;
            targetTask.melodyDurationParts = mDurParts;
            targetTask.melodyDurationSec = mSec;
            targetTask.audioAttribute = effectiveAudioAttr;
            targetTask.melody = effectiveMelody;
        }
    } else {
        const id = Date.now();
        targetTask = {
            id: id,
            text: text,
            note: note,
            type: unitSelect ? unitSelect.value : "none",
            referenceDate: referenceDate,
            completed: false,
            showCommentOnCheck: document.getElementById('showCommentOnCheck').checked,
            attachMediaOnCheck: document.getElementById('attachMediaOnCheck').checked,
            attachMediaDescription: document.getElementById('attachMediaDescription').value.trim(),
            attachMediaRequirement: document.getElementById('attachMediaRequirement').value,
            attachMediaMinCount: Math.max(1, parseInt(document.getElementById('attachMediaMinCount').value) || 1),
            resetMethod: resetMethodVal,
            autoResetInterval: autoResetIntervalVal,
            autoResetTime: autoResetTimeVal,
            manualResetParts: manualParts,
            selectedDays: Array.from(document.querySelectorAll('.reset-day-check:checked')).map(el => parseInt(el.value)),
            melodyMode: effectiveMelodyMode,
            melodyCount: effectiveMelodyCount,
            melodyDurationParts: mDurParts,
            melodyDurationSec: mSec,
            audioAttribute: effectiveAudioAttr,
            melody: effectiveMelody
        };
    }

    if (!targetTask) return;

    // ハイパーリンクの収集 (全タスク共通)
    const validLinks = (currentTaskLinks || []).filter(l => l.url).map(l => ({ url: l.url, text: l.text }));
    targetTask.links = validLinks;

    let autoResetDurationMs = 0;
    let autoResetTargetTimeStr = null;
    if (resetMethodVal === 'auto' && autoResetIntervalVal === 'daily' && autoResetTimeVal) {
        const [hours, minutes] = autoResetTimeVal.split(':').map(Number);
        const now = new Date();
        const target = new Date();
        target.setHours(hours, minutes, 0, 0);
        if (target <= now) {
            target.setDate(target.getDate() + 1);
        }
        autoResetDurationMs = target.getTime() - now.getTime();
        autoResetTargetTimeStr = autoResetTimeVal;
    }

    if ((unitSelect && unitSelect.value !== 'none') || (resetMethodVal === 'manual' && manualDurationMs > 0) || autoResetDurationMs > 0) {
        let durationMs = 0;
        let startTime = Date.now();
        let targetTimeStr = null;

        if (autoResetDurationMs > 0 && (!unitSelect || unitSelect.value === 'none')) {
            durationMs = autoResetDurationMs;
            targetTimeStr = autoResetTargetTimeStr;
        } else if (unitSelect && unitSelect.value === 'at') {
            const timeVal = timeInput ? timeInput.value : "";
            if (!timeVal) {
                showModal(getTranslation('msg_input_timer_val'), { hideCancel: true });
                return;
            }
            targetTimeStr = timeVal;
            const [hours, minutes] = timeVal.split(':').map(Number);
            const now = new Date();
            const target = new Date();
            target.setHours(hours, minutes, 0, 0);

            if (target <= now) {
                target.setDate(target.getDate() + 1);
            }
            durationMs = target.getTime() - now.getTime();
        } else if (unitSelect && unitSelect.value === 'duration') {
            const h = parseInt(currentDuration.h) || 0;
            const m = parseInt(currentDuration.m) || 0;
            const s = parseInt(currentDuration.s) || 0;
            durationMs = (h * 3600 + m * 60 + s) * 1000;
            if (durationMs <= 0) {
                showModal(getTranslation('msg_input_timer_val'), { hideCancel: true });
                return;
            }
            if (referenceDate && typeof calculateDurationCycle === 'function') {
                const cycle = calculateDurationCycle(referenceDate, durationMs);
                if (cycle) {
                    startTime = cycle.startTime;
                    durationMs = cycle.durationMs;
                }
            }
        } else if (unitSelect && unitSelect.value === 'period') {
            const y = parseInt(currentPeriod.y) || 0;
            const m = parseInt(currentPeriod.m) || 0;
            const w = parseInt(currentPeriod.w) || 0;
            const d = parseInt(currentPeriod.d) || 0;
            const totalDays = y * 365 + m * 30 + w * 7 + d;
            durationMs = totalDays * 24 * 3600 * 1000;
            if (durationMs <= 0) {
                showModal(getTranslation('msg_input_timer_val'), { hideCancel: true });
                return;
            }
            if (referenceDate && typeof calculatePeriodCycle === 'function') {
                const cycle = calculatePeriodCycle(referenceDate, currentPeriod);
                if (cycle) {
                    startTime = cycle.startTime;
                    durationMs = cycle.durationMs;
                }
            }
        } else if (resetMethodVal === 'manual') {
            durationMs = manualDurationMs;
            if (referenceDate) {
                const parsed = new Date(referenceDate.replace(' ', 'T'));
                startTime = isNaN(parsed.getTime()) ? Date.now() : parsed.getTime();
            } else {
                startTime = Date.now();
            }
        }

        targetTask.durationMs = durationMs;
        targetTask.startTime = startTime;
        targetTask.lastScheduledAt = Date.now();
        targetTask.targetTime = targetTimeStr;
        if (unitSelect && unitSelect.value === 'duration') {
            targetTask.durationParts = { ...currentDuration };
            delete targetTask.periodParts;
        } else if (unitSelect && unitSelect.value === 'period') {
            targetTask.periodParts = { ...currentPeriod };
            delete targetTask.durationParts;
        } else {
            delete targetTask.durationParts;
            delete targetTask.periodParts;
        }
        targetTask.melody = effectiveMelody;
        if (targetTask.melody === 'custom') {
            targetTask.melody = selectedCustomUri;
            targetTask.melodyName = selectedCustomName;
        }

        if (typeof checkAndWarnNotificationPermission === 'function') {
            checkAndWarnNotificationPermission();
        }

        if (typeof Android !== 'undefined' && Android.setTimerAlarm) {
            const currentAudioAttr = (typeof getEffectiveAudioAttribute === 'function') ? getEffectiveAudioAttribute(targetTask) : (targetTask.audioAttribute || localStorage.getItem('melodyAudioAttribute') || 'alarm');
            const alarmDuration = Math.max(0, (startTime + durationMs) - Date.now());
            if (alarmDuration > 0) {
                try {
                    Android.setTimerAlarm(targetTask.id, targetTask.text, alarmDuration, targetTask.melody || 'default', targetTask.melodyMode || 'count', currentAudioAttr, targetTask.melodyCount || 1, targetTask.melodyDurationSec || 300);
                } catch (e) {
                    Android.setTimerAlarm(targetTask.id, targetTask.text, alarmDuration, targetTask.melody || 'default', targetTask.melodyMode || 'count', currentAudioAttr);
                }
            }
        }
    } else {
        targetTask.durationMs = 0;
        targetTask.startTime = 0;
        targetTask.targetTime = null;
        delete targetTask.durationParts;
    }

    if (!editingTaskId) {
        tasks.push(targetTask);
    }

    // リマインド通知の設定
    if (typeof Android !== 'undefined' && Android.setReminderAlarms) {
        const reminders = (currentTaskReminders || []).map(r => {
            const rMode = (r.melodyMode === 'once' ? 'count' : (r.melodyMode === 'loop' ? 'time' : (r.melodyMode || 'count')));
            const rCount = Math.max(1, parseInt(r.melodyCount) || 1);
            const rParts = r.melodyDurationParts || { h: "0", m: "5", s: "0" };
            const rSecCalc = (parseInt(rParts.h)||0)*3600 + (parseInt(rParts.m)||0)*60 + (parseInt(rParts.s)||0);
            const rSec = rSecCalc > 0 ? rSecCalc : 300;
            return {
                time: r.time,
                message: r.message,
                melody: r.melody || 'default',
                melodyName: r.melodyName || '',
                melodyMode: rMode,
                melodyCount: rCount,
                melodyDurationParts: rParts,
                melodyDurationSec: rSec
            };
        });
        targetTask.reminders = reminders;
        Android.setReminderAlarms(targetTask.id, targetTask.text, JSON.stringify(reminders));
    }

    saveTasks();
    closeTaskModal(true);
}
window.addTask = addTask;

function toggleTask(id) {
    toggleTaskCore(id, (task) => {
        if (task.attachMediaOnCheck) {
            openMediaAttachmentModal(task);
            return;
        }
        showModal(task.text, {
            showTextarea: true,
            inputValue: task.note || "",
            placeholder: getTranslation('placeholder_history_memo'),
            confirmText: getTranslation('btn_save_comment'),
            cancelText: getTranslation('btn_no_comment'),
            onConfirm: (memo) => {
                completeTaskWithMemo(task.id, memo);
            }
        });
    });
}
window.toggleTask = toggleTask;

function editTask(id) {
    openTaskModal(id);
}
window.editTask = editTask;

function repeatTimer(id) {
    if (typeof repeatTimerCore === 'function') {
        repeatTimerCore(id);
    }
}
window.repeatTimer = repeatTimer;

function openEditMenu() {
    if (isEditMode) {
        finishSortMode();
        return;
    }
    const modal = document.getElementById('editMenuModal');
    if (modal) {
        modal.style.display = 'flex';
        modal.onclick = function(e) {
            if (e.target === modal) closeEditMenu();
        };
    }
}
window.openEditMenu = openEditMenu;

function closeEditMenu() {
    const modal = document.getElementById('editMenuModal');
    if (modal) modal.style.display = 'none';
}
window.closeEditMenu = closeEditMenu;

function startSortMode() {
    closeEditMenu();
    originalTasksBeforeSort = JSON.parse(JSON.stringify(tasks));
    isEditMode = true;
    if (typeof render === 'function') render();
}
window.startSortMode = startSortMode;

function finishSortMode() {
    isEditMode = false;
    if (typeof render === 'function') render();
}
window.finishSortMode = finishSortMode;

function startExportMode() {
    closeEditMenu();
    isExportMode = true;
    selectedExportIds.clear();
    const title = document.getElementById('export-panel-title');
    const btn = document.getElementById('btn-execute-action');
    const ctrl = document.getElementById('export-controls');
    const trigger = document.getElementById('addTaskTrigger');
    if (title) title.textContent = getTranslation('panel_export_title');
    if (btn) {
        btn.textContent = getTranslation('btn_export_exec');
        btn.classList.replace('btn-danger', 'btn-primary');
        btn.onclick = executeExportTasks;
    }
    if (ctrl) {
        ctrl.style.display = 'block';
        ctrl.style.background = '#e7f3ff';
        ctrl.style.borderColor = '#b3d7ff';
    }
    if (trigger) trigger.style.display = 'none';
    if (typeof render === 'function') render();
}
window.startExportMode = startExportMode;

function cancelBulkMode() {
    isExportMode = false;
    isDeleteMode = false;
    selectedExportIds.clear();
    selectedDeleteIds.clear();

    const ctrl = document.getElementById('export-controls');
    const trigger = document.getElementById('addTaskTrigger');
    const title = document.getElementById('export-panel-title');
    const btn = document.getElementById('btn-execute-action');

    if (ctrl) {
        ctrl.style.display = 'none';
        ctrl.style.background = '#e7f3ff';
        ctrl.style.borderColor = '#b3d7ff';
    }
    if (trigger) trigger.style.display = 'block';
    if (title) title.textContent = getTranslation('panel_export_title');
    if (btn) {
        btn.textContent = getTranslation('btn_export_exec');
        btn.classList.replace('btn-danger', 'btn-primary');
        btn.onclick = executeExportTasks;
    }
    if (typeof render === 'function') render();
}
window.cancelBulkMode = cancelBulkMode;

function cancelExportMode() {
    cancelBulkMode();
}
window.cancelExportMode = cancelExportMode;

function toggleExportSelection(id) {
    if (selectedExportIds.has(id)) selectedExportIds.delete(id);
    else selectedExportIds.add(id);
}
window.toggleExportSelection = toggleExportSelection;

function toggleSelectAll() {
    const currentIds = isExportMode ? selectedExportIds : selectedDeleteIds;
    // 全タスクが既に選択されているかチェック
    const isAllSelected = tasks.every(t => currentIds.has(t.id));

    if (isAllSelected) {
        // 全解除
        currentIds.clear();
    } else {
        // 全選択
        tasks.forEach(t => currentIds.add(t.id));
    }
    if (typeof render === 'function') render();
}
window.toggleSelectAll = toggleSelectAll;

function executeExportTasks() {
    if (selectedExportIds.size === 0) {
        showModal(getTranslation('msg_export_select'), { hideCancel: true });
        return;
    }
    const selectedTasks = tasks.filter(t => selectedExportIds.has(t.id));
    const data = { type: 'partial_tasks', tasks: selectedTasks };
    if (typeof performBackup === 'function') {
        performBackup('export', JSON.stringify(data));
    }
    cancelExportMode();
}
window.executeExportTasks = executeExportTasks;

function startDeleteMode() {
    closeEditMenu();
    isDeleteMode = true;
    selectedDeleteIds.clear();
    const title = document.getElementById('export-panel-title');
    const btn = document.getElementById('btn-execute-action');
    const ctrl = document.getElementById('export-controls');
    const trigger = document.getElementById('addTaskTrigger');
    if (title) title.textContent = getTranslation('panel_delete_title');
    if (btn) {
        btn.textContent = getTranslation('btn_delete_exec');
        btn.classList.replace('btn-primary', 'btn-danger');
        btn.onclick = executeDeleteTasks;
    }
    if (ctrl) {
        ctrl.style.display = 'block';
        ctrl.style.background = '#fff5f5';
        ctrl.style.borderColor = '#ffdada';
    }
    if (trigger) trigger.style.display = 'none';
    if (typeof render === 'function') render();
}
window.startDeleteMode = startDeleteMode;

function cancelDeleteMode() {
    cancelBulkMode();
}
window.cancelDeleteMode = cancelDeleteMode;

function toggleDeleteSelection(id) {
    if (selectedDeleteIds.has(id)) selectedDeleteIds.delete(id);
    else selectedDeleteIds.add(id);
}
window.toggleDeleteSelection = toggleDeleteSelection;

function executeDeleteTasks() {
    if (selectedDeleteIds.size === 0) {
        showModal(getTranslation('msg_delete_select'), { hideCancel: true });
        return;
    }
    showModal(getTranslation('msg_delete_bulk_confirm', selectedDeleteIds.size), {
        onConfirm: () => {
            tasks = tasks.filter(t => !selectedDeleteIds.has(t.id));
            saveTasks();
            cancelDeleteMode();
        }
    });
}
window.executeDeleteTasks = executeDeleteTasks;

function deleteTaskFromModal() {
    if (!editingTaskId) return;
    const task = tasks.find(t => t.id === editingTaskId);
    if (!task) return;

    showModal(getTranslation('msg_delete_confirm', task.text), {
        onConfirm: () => {
            tasks = tasks.filter(t => t.id !== editingTaskId);
            saveTasks();
            closeTaskModal(true);
        }
    });
}
window.deleteTaskFromModal = deleteTaskFromModal;

function viewHistoryFromModal() {
    if (!editingTaskId) return;
    const task = tasks.find(t => t.id === editingTaskId);
    if (!task) return;

    closeTaskModal(true);
    renderTaskHistory(task.id);
}
window.viewHistoryFromModal = viewHistoryFromModal;

