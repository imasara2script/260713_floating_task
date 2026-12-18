/**
 * Modal and Dialog Management Logic
 */

var initialTaskNote = '';
var isExtendedExpanded = false;
var collapsedExtendedGroups = {};

function showModal(title, options) {
    if (!options) options = {};
    var modal = document.getElementById('customModal');
    var titleEl = document.getElementById('modalTitle');
    var inputEl = document.getElementById('modalInput');
    var textareaEl = document.getElementById('modalTextarea');
    var confirmBtn = document.getElementById('modalConfirmBtn');
    var cancelBtn = document.getElementById('modalCancelBtn');
    var neutralBtn = document.getElementById('modalNeutralBtn');
    if (!modal || !titleEl || !inputEl || !textareaEl || !confirmBtn || !cancelBtn) return;

    var existingIcon = document.getElementById('customModalIcon');
    if (existingIcon) existingIcon.remove();

    var iconType = options.icon;
    if (!iconType && typeof title === 'string') {
        if (title.includes('コイン') || title.includes('ログインボーナス') || title.includes('coin')) {
            iconType = 'coin';
        } else if (title.includes('アラーム') || title.includes('システム側') || title.includes('alarm') || title.includes('warning') || title.includes('不具合')) {
            iconType = 'warning';
        }
    }

    if (iconType) {
        var iconContainer = document.createElement('div');
        iconContainer.id = 'customModalIcon';
        iconContainer.style.cssText = 'text-align: center; margin-bottom: 16px; display: flex; justify-content: center; align-items: center;';

        if (iconType === 'coin') {
            iconContainer.innerHTML = `<div style="width: 64px; height: 64px; border-radius: 50%; background: #fff9e6; display: flex; align-items: center; justify-content: center; box-shadow: 0 4px 12px rgba(255,193,7,0.3); border: 2px solid #ffc107;">
                <svg viewBox="0 0 24 24" width="36" height="36" fill="#ffc107"><path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8zm.31-13c-2.38 0-4.31 1.93-4.31 4.31 0 1.16.45 2.22 1.19 3.01l-1.42 1.42c-.93-1.07-1.5-2.48-1.5-4.03 0-3.31 2.69-6 6-6 1.55 0 2.96.57 4.03 1.5l-1.42 1.42c-.79-.74-1.85-1.19-3.01-1.19z"/></svg>
            </div>`;
        } else if (iconType === 'warning' || iconType === 'alarm') {
            iconContainer.innerHTML = `<div style="width: 64px; height: 64px; border-radius: 50%; background: #fff5f5; display: flex; align-items: center; justify-content: center; box-shadow: 0 4px 12px rgba(220,53,69,0.3); border: 2px solid #dc3545;">
                <svg viewBox="0 0 24 24" width="36" height="36" fill="#dc3545"><path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm1 15h-2v-2h2v2zm0-4h-2V7h2v6z"/></svg>
            </div>`;
        } else if (typeof iconType === 'string') {
            iconContainer.innerHTML = iconType;
        }
        titleEl.parentNode.insertBefore(iconContainer, titleEl);
    }

    if (options.useHTML) titleEl.innerHTML = title;
    else titleEl.textContent = title;
    inputEl.style.display = options.showInput ? 'block' : 'none';
    textareaEl.style.display = options.showTextarea ? 'block' : 'none';
    var initialValue = '';
    if (options.showInput) {
        inputEl.value = options.inputValue || '';
        inputEl.type = options.inputType || 'text';
        initialValue = inputEl.value;
    }
    if (options.showTextarea) {
        textareaEl.value = options.inputValue || '';
        textareaEl.placeholder = options.placeholder || '';
        initialValue = textareaEl.value;
    }
    cancelBtn.style.display = options.hideCancel ? 'none' : 'inline-block';
    confirmBtn.textContent = options.confirmText || 'OK';
    cancelBtn.textContent = options.cancelText || getTranslation('btn_cancel');

    var existingCards = document.getElementById('customChoiceCardsContainer');
    if (existingCards) existingCards.remove();
    var existingEarnLink = document.getElementById('customEarnCoinContainer');
    if (existingEarnLink) existingEarnLink.remove();

    var isInsufficientCoins = (title === getTranslation('msg_insufficient_coins') || title === 'Insufficient coins' || (typeof title === 'string' && title.includes('コインが不足しています')));
    if (isInsufficientCoins) {
        options.neutralText = getTranslation('btn_earn_coin');
        options.onNeutral = function() {
            location.href = 'rewards.html';
        };
    }

    var isCoinUsageModal = !isInsufficientCoins && (
        options.showEarnCoinLink ||
        (options.confirmText && (options.confirmText.includes('コイン') || options.confirmText.includes('coin') || options.confirmText.includes('(-'))) ||
        (typeof title === 'string' && (title.includes('コイン') || title.includes('coin') || title.includes('消費') || title.includes('アンロック')))
    );

    if (isCoinUsageModal) {
        var earnLinkContainer = document.createElement('div');
        earnLinkContainer.id = 'customEarnCoinContainer';
        earnLinkContainer.style.cssText = 'text-align: center; margin: 20px 0; font-size: 13px;';
        earnLinkContainer.innerHTML = `<a href="rewards.html" onclick="event.preventDefault(); closeModal(); location.href='rewards.html';" style="color: #007bff; text-decoration: underline; cursor: pointer; font-weight: bold; padding: 4px 8px;">${getTranslation('link_earn_coin')}</a>`;
        titleEl.parentNode.insertBefore(earnLinkContainer, titleEl.nextSibling);
    }

    var isChoiceCardMode = options.neutralText && options.confirmText && !options.showInput && !options.showTextarea;
    if (isChoiceCardMode) {
        confirmBtn.style.display = 'none';
        if (neutralBtn) neutralBtn.style.display = 'none';

        var choiceContainer = document.createElement('div');
        choiceContainer.id = 'customChoiceCardsContainer';
        choiceContainer.style.cssText = 'display: flex; gap: 12px; margin: 20px 0; justify-content: center;';

        // 左カード (広告視聴 / onNeutral)
        var cardLeft = document.createElement('div');
        cardLeft.style.cssText = 'flex: 1; border: 2px solid #333; border-radius: 12px; padding: 16px; text-align: center; cursor: pointer; background: #fff; box-shadow: 0 2px 6px rgba(0,0,0,0.05); transition: background 0.2s;';
        cardLeft.innerHTML = `
            <div style="margin-bottom: 8px; display: flex; justify-content: center;">
                <svg viewBox="0 0 24 24" width="32" height="32" fill="#007bff"><path d="M21 3H3c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h5v2h8v-2h5c1.1 0 1.99-.9 1.99-2L23 5c0-1.1-.9-2-2-2zm0 14H3V5h18v12z"/></svg>
            </div>
            <div style="font-weight: bold; font-size: 14px; color: #333;">${options.neutralText}</div>
        `;
        cardLeft.onmouseover = function() { cardLeft.style.background = '#f8f9fa'; };
        cardLeft.onmouseout = function() { cardLeft.style.background = '#fff'; };
        cardLeft.onclick = function() {
            closeModal();
            if (options.onNeutral) options.onNeutral();
        };

        // 右カード (コイン使用 / onConfirm)
        var cardRight = document.createElement('div');
        cardRight.style.cssText = 'flex: 1; border: 2px solid #333; border-radius: 12px; padding: 16px; text-align: center; cursor: pointer; background: #fff; box-shadow: 0 2px 6px rgba(0,0,0,0.05); transition: background 0.2s;';
        cardRight.innerHTML = `
            <div style="margin-bottom: 8px; display: flex; justify-content: center;">
                <svg viewBox="0 0 24 24" width="32" height="32" fill="#ffc107"><path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8zm.31-13c-2.38 0-4.31 1.93-4.31 4.31 0 1.16.45 2.22 1.19 3.01l-1.42 1.42c-.93-1.07-1.5-2.48-1.5-4.03 0-3.31 2.69-6 6-6 1.55 0 2.96.57 4.03 1.5l-1.42 1.42c-.79-.74-1.85-1.19-3.01-1.19z"/></svg>
            </div>
            <div style="font-weight: bold; font-size: 14px; color: #333;">${options.confirmText}</div>
        `;
        cardRight.onmouseover = function() { cardRight.style.background = '#f8f9fa'; };
        cardRight.onmouseout = function() { cardRight.style.background = '#fff'; };
        cardRight.onclick = function() {
            closeModal();
            var val = options.showTextarea ? textareaEl.value : inputEl.value;
            if (options.onConfirm) options.onConfirm(val);
        };

        choiceContainer.appendChild(cardLeft);
        choiceContainer.appendChild(cardRight);

        textareaEl.parentNode.insertBefore(choiceContainer, textareaEl.nextSibling);
    } else {
        confirmBtn.style.display = options.hideConfirm ? 'none' : 'inline-block';
        if (neutralBtn) {
            if (options.neutralText) {
                neutralBtn.style.display = 'inline-block';
                neutralBtn.textContent = options.neutralText;
                neutralBtn.onclick = function() {
                    closeModal();
                    if (options.onNeutral) options.onNeutral();
                };
            } else {
                neutralBtn.style.display = 'none';
            }
        }
    }
    confirmBtn.onclick = function() {
        var val = options.showTextarea ? textareaEl.value : inputEl.value;
        var onConfirm = options.onConfirm;
        var previousContent = titleEl.innerHTML;
        var result = onConfirm ? onConfirm(val) : undefined;
        if (result !== false && titleEl.innerHTML === previousContent) {
            closeModal();
        }
    };
    var handleCancel = function() {
        if (options.confirmDiscard) {
            var currentVal = options.showTextarea ? textareaEl.value : inputEl.value;
            if (currentVal !== initialValue) {
                window.nativeConfirm(getTranslation('msg_confirm_discard'), function(ok) {
                    if (ok) { closeModal(); if (options.onCancel) options.onCancel(); }
                });
                return;
            }
        }
        closeModal();
        if (options.onCancel) options.onCancel();
    };
    cancelBtn.onclick = handleCancel;
    modal.onclick = function(e) {
        if (e.target === modal) {
            if (options.hideCancel) { if (confirmBtn.onclick) confirmBtn.onclick(); }
            else handleCancel();
        }
    };
    modal.style.zIndex = options.zIndex || '11000';
    modal.style.display = 'flex';
    if (options.showInput || options.showTextarea) {
        setTimeout(function() {
            var el = options.showTextarea ? textareaEl : inputEl;
            el.focus();
            if (typeof Android !== 'undefined' && Android.showKeyboard) Android.showKeyboard();
        }, 100);
    }
}

function closeModal() {
    var modal = document.getElementById('customModal');
    if (modal) {
        modal.style.display = 'none';
        modal.style.zIndex = '';
    }
    var existingCards = document.getElementById('customChoiceCardsContainer');
    if (existingCards) existingCards.remove();
    var existingEarnLink = document.getElementById('customEarnCoinContainer');
    if (existingEarnLink) existingEarnLink.remove();
}

function switchToViewMode() {
    var viewContainer = document.getElementById('taskViewContainer');
    var editContainer = document.getElementById('taskEditContainer');
    var confirmBtn = document.getElementById('taskModalConfirmBtn');
    var editBtn = document.getElementById('modalEditBtn');
    if (viewContainer) viewContainer.style.display = 'block';
    if (editContainer) editContainer.style.display = 'none';
    if (confirmBtn) confirmBtn.style.display = 'none';
    if (editingTaskId && editBtn) editBtn.style.display = 'block';
}

function switchToEditMode() {
    var viewContainer = document.getElementById('taskViewContainer');
    var editContainer = document.getElementById('taskEditContainer');
    var confirmBtn = document.getElementById('taskModalConfirmBtn');
    var editBtn = document.getElementById('modalEditBtn');
    if (viewContainer) viewContainer.style.display = 'none';
    if (editContainer) editContainer.style.display = 'block';
    if (confirmBtn) confirmBtn.style.display = 'block';
    if (editBtn) editBtn.style.display = 'none';
    var titleEl = document.getElementById('taskModalTitle');
    if (titleEl) titleEl.textContent = getTranslation(editingTaskId ? 'task_modal_edit' : 'task_modal_add');
    var input = document.getElementById('taskInput');
    if (input) setTimeout(function() { input.focus(); }, 100);
}

function openTaskModal(taskId) {
    if (taskId === undefined) taskId = null;
    if (typeof checkTaskLimitUnlocked === 'function') checkTaskLimitUnlocked();
    if (!isTaskLimitUnlocked && !taskId && tasks.length >= 3) {
        const coins = (typeof Android !== 'undefined' && Android.getCoins) ? Android.getCoins() : 0;
        const cost = (typeof Android !== 'undefined' && Android.getCoinCost) ? Android.getCoinCost('task_limit_unlock') : 1;
        const msg = getTranslation('msg_ad_confirm');

        if (coins >= cost) {
            showModal(msg, {
                confirmText: cost === 1 ? getTranslation('btn_use_coin') : getTranslation('btn_use_coin_cost', cost),
                neutralText: getTranslation('btn_watch_ad'),
                onConfirm: () => {
                    if (typeof Android !== 'undefined' && Android.unlockLimitByCoin()) {
                        if (typeof updateCoinDisplay === 'function') updateCoinDisplay();
                        if (typeof checkTaskLimitUnlocked === 'function') checkTaskLimitUnlocked();
                        if (typeof render === 'function') render();
                        showModal(getTranslation('msg_reward_earned'), { hideCancel: true });
                        openTaskModal(taskId);
                    }
                },
                onNeutral: () => {
                    pendingAction = 'unlock_limit';
                    pendingUnlockTaskId = taskId;
                    if (typeof Android !== 'undefined' && Android.showRewardedAd) {
                        Android.showRewardedAd();
                    }
                }
            });
            return;
        }

        showModal(msg, {
            confirmText: getTranslation('btn_watch_ad'),
            onConfirm: () => {
                pendingAction = 'unlock_limit';
                pendingUnlockTaskId = taskId;
                if (typeof Android !== 'undefined' && Android.showRewardedAd) {
                    Android.showRewardedAd();
                }
            }
        });
        return;
    }
    editingTaskId = taskId;
    var titleEl = document.getElementById('taskModalTitle');
    var confirmBtn = document.getElementById('taskModalConfirmBtn');
    var historyBtn = document.getElementById('modalHistoryBtn');
    var deleteBtn = document.getElementById('modalDeleteBtn');
    var editBtn = document.getElementById('modalEditBtn');
    isExtendedExpanded = false;
    collapsedExtendedGroups = {};
    var extBtn = document.getElementById('btn-toggle-extended');
    if (extBtn) extBtn.textContent = getTranslation('btn_show_extended_items');
    currentTaskReminders = [];
    currentTaskLinks = [];
    if (taskId) {
        var task = tasks.find(function(t) { return t.id === taskId; });
        if (!task) return;
        if (historyBtn) historyBtn.style.display = task.durationMs ? 'none' : 'block';
        if (deleteBtn) deleteBtn.style.display = 'block';
        if (titleEl) titleEl.textContent = getTranslation('task_modal_detail');
        if (confirmBtn) confirmBtn.textContent = getTranslation('btn_save');
        var taskInput = document.getElementById('taskInput');
        var taskNote = document.getElementById('taskNote');
        var referenceDateInput = document.getElementById('referenceDate');
        var showCommentOnCheck = document.getElementById('showCommentOnCheck');
        var attachMediaOnCheck = document.getElementById('attachMediaOnCheck');
        var attachMediaDescription = document.getElementById('attachMediaDescription');
        var attachMediaRequirement = document.getElementById('attachMediaRequirement');
        var attachMediaMinCount = document.getElementById('attachMediaMinCount');

        var resetMethodSelect = document.getElementById('resetMethod');
        var autoResetIntervalSelect = document.getElementById('autoResetInterval');
        var autoResetTimeInput = document.getElementById('autoResetTime');

        if (resetMethodSelect) resetMethodSelect.value = task.resetMethod || 'auto';
        if (autoResetIntervalSelect) autoResetIntervalSelect.value = task.autoResetInterval || 'daily';
        if (autoResetTimeInput) autoResetTimeInput.value = (task.autoResetTime && task.autoResetTime !== '--:--') ? task.autoResetTime : '';
        currentManualResetParts = task.manualResetParts ? {
            y: (task.manualResetParts.y || "0").toString(),
            m: (task.manualResetParts.m || "0").toString(),
            w: (task.manualResetParts.w || "0").toString(),
            d: (task.manualResetParts.d || "0").toString(),
            h: (task.manualResetParts.h || "0").toString(),
            min: (task.manualResetParts.min || "0").toString(),
            s: (task.manualResetParts.s || "0").toString()
        } : { y: "0", m: "0", w: "0", d: "0", h: "0", min: "0", s: "0" };
        updateManualResetButtonText();
        currentManualMelodySettings = {
            melody: task.melody || 'default',
            melodyMode: task.melodyMode || 'count',
            melodyCount: String(task.melodyCount || 1),
            audioAttribute: task.audioAttribute || 'default'
        };
        updateMelodySettingsButtonText();
        toggleResetMethodUI();

        if (taskInput) taskInput.value = task.text;
        if (taskNote) taskNote.value = task.note || '';
        if (referenceDateInput) referenceDateInput.value = task.referenceDate || '';
        if (showCommentOnCheck) showCommentOnCheck.checked = !!task.showCommentOnCheck;
        if (attachMediaOnCheck) attachMediaOnCheck.checked = !!task.attachMediaOnCheck;
        if (attachMediaDescription) attachMediaDescription.value = task.attachMediaDescription || '';
        if (attachMediaRequirement) attachMediaRequirement.value = task.attachMediaRequirement || 'optional';
        if (attachMediaMinCount) attachMediaMinCount.value = task.attachMediaMinCount || 1;
        toggleAttachMediaSubSettings();
        var checks = document.querySelectorAll('.reset-day-check');
        for(var i=0; i<checks.length; i++) checks[i].checked = false;
        if (task.selectedDays) {
            task.selectedDays.forEach(function(day) {
                var cb = document.querySelector('.reset-day-check[value="' + day + '"]');
                if (cb) cb.checked = true;
            });
        }
        currentTaskReminders = (task.reminders || []).map(function(r) {
            var newR = {};
            for(var key in r) newR[key] = r[key];
            newR.id = Math.random();
            return newR;
        });
        currentTaskLinks = (task.links || []).map(function(l) {
            var newL = {};
            for(var key in l) newL[key] = l[key];
            newL.id = Math.random();
            return newL;
        });
        if (typeof renderReminderList === 'function') renderReminderList();
        if (typeof renderHyperlinkList === 'function') renderHyperlinkList();
        updateTaskModalVisibility(task);
        var viewTaskText = document.getElementById('viewTaskText');
        var viewTaskNote = document.getElementById('viewTaskNote');
        var viewTaskReminders = document.getElementById('viewTaskReminders');
        var viewTaskDays = document.getElementById('viewTaskDays');
        var viewTaskTimer = document.getElementById('viewTaskTimer');
        var viewTaskLinks = document.getElementById('viewTaskLinks');
        if (viewTaskText) viewTaskText.textContent = task.text;
        if (viewTaskNote) viewTaskNote.textContent = task.note || getTranslation('none');
        if (viewTaskReminders) {
            if (task.reminders && task.reminders.length > 0) {
                var reminderText = task.reminders.map(function(r) {
                    var msgPart = r.message ? " (" + r.message + ")" : "";
                    return "⏰ " + r.time + msgPart;
                }).join('\n');
                viewTaskReminders.innerHTML = '<div style="font-weight:bold; margin-bottom:4px;">' + getTranslation('label_reminder_notifications') + '</div><div style="white-space:pre-wrap;">' + reminderText + '</div>';
                viewTaskReminders.style.display = 'block';
            } else viewTaskReminders.style.display = 'none';
        }
        if (viewTaskDays) {
            if (task.selectedDays && task.selectedDays.length > 0) {
                var daysText = (typeof getTaskDaysText === 'function') ? getTaskDaysText(task) : '';
                viewTaskDays.innerHTML = '<div style="font-weight:bold; margin-bottom:4px;">' + getTranslation('label_reset_days') + '</div><div>' + daysText + '</div>';
                viewTaskDays.style.display = 'block';
            } else viewTaskDays.style.display = 'none';
        }
        if (task.durationMs) {
            var timerUnit = document.getElementById('timerUnit');
            var timeValue = document.getElementById('timeValue');
            var timerValue = document.getElementById('timerValue');
            if (task.targetTime) {
                if (timerUnit) timerUnit.value = 'at';
                if (timeValue) timeValue.value = task.targetTime;
                if (timerValue) timerValue.value = '';
            } else if (task.periodParts) {
                if (timerUnit) timerUnit.value = 'period';
                currentPeriod = {};
                for(var k in task.periodParts) currentPeriod[k] = task.periodParts[k];
                onPeriodSelected(currentPeriod.y, currentPeriod.m, currentPeriod.w, currentPeriod.d, currentPeriod.h);
            } else if (task.durationParts) {
                if (timerUnit) timerUnit.value = 'duration';
                currentDuration = {};
                for(var k in task.durationParts) currentDuration[k] = task.durationParts[k];
                onDurationSelected(currentDuration.h, currentDuration.m, currentDuration.s);
            } else {
                if (timerUnit) timerUnit.value = 'duration';
                var totalSec = Math.floor(task.durationMs / 1000);
                var h = Math.floor(totalSec / 3600);
                var m = Math.floor((totalSec % 3600) / 60);
                var s = totalSec % 60;
                onDurationSelected(h, m, s);
            }
            var melody = task.melody || 'default';
            var melodyMode = task.melodyMode || 'count';
            if (melodyMode === 'once') melodyMode = 'count';
            if (melodyMode === 'loop') melodyMode = 'time';
            var melodyCount = task.melodyCount || 1;
            var countInput = document.getElementById('melodyCount');
            if (countInput) countInput.value = melodyCount;

            if (task.melodyDurationParts) {
                currentMelodyDuration = { h: (task.melodyDurationParts.h || "0").toString(), m: (task.melodyDurationParts.m || "0").toString(), s: (task.melodyDurationParts.s || "0").toString() };
            } else if (task.melodyDurationSec) {
                var totalMelSec = task.melodyDurationSec;
                var melH = Math.floor(totalMelSec / 3600);
                var melM = Math.floor((totalMelSec % 3600) / 60);
                var melS = totalMelSec % 60;
                currentMelodyDuration = { h: melH.toString(), m: melM.toString(), s: melS.toString() };
            } else {
                currentMelodyDuration = { h: "0", m: "0", s: "10" };
            }
            var melodyBtn = document.getElementById('melodyDurationBtn');
            if (melodyBtn && typeof formatDurationText === 'function') {
                melodyBtn.textContent = formatDurationText(currentMelodyDuration.h, currentMelodyDuration.m, currentMelodyDuration.s);
            }

            var audioAttr = task.audioAttribute || 'default';
            var applyMode = localStorage.getItem('melodyAudioApplyMode') || 'global';
            var select = document.getElementById('melodySelect');
            var modeSelect = document.getElementById('melodyMode');
            var attrSelect = document.getElementById('taskAudioAttribute');
            var attrGroup = document.getElementById('taskAudioAttributeGroup');
            var nameEl = document.getElementById('customMelodyName');
            if (attrGroup) attrGroup.style.display = (applyMode === 'per_task') ? 'block' : 'none';
            if (attrSelect) attrSelect.value = audioAttr;
            if (melody.startsWith('content://')) {
                if (select) select.value = 'custom';
                selectedCustomUri = melody;
                selectedCustomName = task.melodyName || getTranslation('none');
                if (nameEl) { nameEl.textContent = '選択中: ' + selectedCustomName; nameEl.style.display = 'block'; }
            } else {
                if (select) select.value = melody;
                selectedCustomUri = null; selectedCustomName = null;
                if (nameEl) nameEl.style.display = 'none';
            }
            if (modeSelect) modeSelect.value = melodyMode;
            if (typeof handleMelodyModeChange === 'function') handleMelodyModeChange('main');
            if (viewTaskTimer) {
                var timerText = task.targetTime ? task.targetTime : ((typeof getTotalTimeText === 'function') ? getTotalTimeText(task) : '');
                if (task.referenceDate) {
                    timerText += ' (' + getTranslation('label_reference_date') + task.referenceDate + ')';
                }
                viewTaskTimer.textContent = getTranslation('label_timer') + " " + timerText;
                viewTaskTimer.style.display = 'block';
            }
        } else {
            var timerUnit = document.getElementById('timerUnit');
            var timerValue = document.getElementById('timerValue');
            var referenceDateInput = document.getElementById('referenceDate');
            var melodySelect = document.getElementById('melodySelect');
            var melodyModeSelect = document.getElementById('melodyMode');
            if (timerUnit) timerUnit.value = 'none';
            if (timerValue) timerValue.value = '';
            if (referenceDateInput) referenceDateInput.value = '';
            if (melodySelect) melodySelect.value = 'default';
            if (melodyModeSelect) melodyModeSelect.value = 'count';
            currentMelodyDuration = { h: "0", m: "0", s: "10" };
            var countInput = document.getElementById('melodyCount');
            if (countInput) countInput.value = 1;
            var melodyBtn = document.getElementById('melodyDurationBtn');
            if (melodyBtn && typeof formatDurationText === 'function') {
                melodyBtn.textContent = formatDurationText("0", "0", "10");
            }
            if (typeof handleMelodyModeChange === 'function') handleMelodyModeChange('main');
            if (viewTaskTimer) viewTaskTimer.style.display = 'none';
        }
        if (viewTaskLinks) {
            if (task.links && task.links.length > 0) {
                var linksHtml = task.links.map(function(l) {
                    return '<div style="margin-bottom: 8px;"><button onclick="openExternalUrl(\'' + l.url + '\')" style="background: none; border: none; padding: 0; color: #007bff; text-decoration: underline; font-weight: bold; cursor: pointer; text-align: left; font-size: inherit; font-family: inherit; word-break: break-all;">' + (l.text || l.url) + '</button></div>';
                }).join('');
                viewTaskLinks.innerHTML = '<div style="font-weight:bold; margin-bottom:4px;">' + getTranslation('label_hyperlinks') + '</div>' + linksHtml;
                viewTaskLinks.style.display = 'block';
            } else viewTaskLinks.style.display = 'none';
        }
        switchToViewMode();
    } else {
        if (titleEl) titleEl.textContent = getTranslation('task_modal_add');
        if (confirmBtn) confirmBtn.textContent = getTranslation('btn_add');
        var taskInput = document.getElementById('taskInput');
        var taskNote = document.getElementById('taskNote');
        var showCommentOnCheck = document.getElementById('showCommentOnCheck');
        var timerValue = document.getElementById('timerValue');
        var timerUnit = document.getElementById('timerUnit');
        var melodySelect = document.getElementById('melodySelect');
        var melodyModeSelect = document.getElementById('melodyMode');
        var durationBtn = document.getElementById('durationBtn');
        var attachMediaOnCheck = document.getElementById('attachMediaOnCheck');
        var attachMediaDescription = document.getElementById('attachMediaDescription');
        var attachMediaRequirement = document.getElementById('attachMediaRequirement');
        var attachMediaMinCount = document.getElementById('attachMediaMinCount');
        var resetMethodSelect = document.getElementById('resetMethod');
        var autoResetIntervalSelect = document.getElementById('autoResetInterval');
        var autoResetTimeInput = document.getElementById('autoResetTime');
        var manualY = document.getElementById('manualResetY');
        var manualM = document.getElementById('manualResetM');
        var manualW = document.getElementById('manualResetW');
        var manualD = document.getElementById('manualResetD');
        var manualH = document.getElementById('manualResetH');
        var manualMin = document.getElementById('manualResetMin');
        var manualS = document.getElementById('manualResetS');

        if (resetMethodSelect) resetMethodSelect.value = 'auto';
        if (autoResetIntervalSelect) autoResetIntervalSelect.value = 'daily';
        if (autoResetTimeInput) autoResetTimeInput.value = '';
        if (manualY) manualY.value = 0;
        if (manualM) manualM.value = 0;
        if (manualW) manualW.value = 0;
        if (manualD) manualD.value = 0;
        if (manualH) manualH.value = 0;
        if (manualMin) manualMin.value = 0;
        if (manualS) manualS.value = 0;
        toggleResetMethodUI();

        if (taskInput) taskInput.value = '';
        if (taskNote) taskNote.value = '';
        if (showCommentOnCheck) showCommentOnCheck.checked = false;
        if (attachMediaOnCheck) attachMediaOnCheck.checked = false;
        if (attachMediaDescription) attachMediaDescription.value = '';
        if (attachMediaRequirement) attachMediaRequirement.value = 'optional';
        if (attachMediaMinCount) attachMediaMinCount.value = 1;
        toggleAttachMediaSubSettings();
        if (timerValue) timerValue.value = '';
        if (timerUnit) timerUnit.value = 'none';
        var resetMethodSelect = document.getElementById('resetMethod');
        var autoResetIntervalSelect = document.getElementById('autoResetInterval');
        var autoResetTimeInput = document.getElementById('autoResetTime');
        if (resetMethodSelect) resetMethodSelect.value = 'auto';
        if (autoResetIntervalSelect) autoResetIntervalSelect.value = 'daily';
        if (autoResetTimeInput) autoResetTimeInput.value = '';
        currentManualResetParts = { y: "0", m: "0", w: "0", d: "0", h: "0", min: "0", s: "0" };
        updateManualResetButtonText();
        currentManualMelodySettings = { melody: 'default', melodyMode: 'count', melodyCount: '1', audioAttribute: 'default' };
        updateMelodySettingsButtonText();
        toggleResetMethodUI();
        if (melodySelect) melodySelect.value = 'default';
        if (melodyModeSelect) melodyModeSelect.value = 'count';
        currentMelodyDuration = { h: "0", m: "0", s: "10" };
        var countInput = document.getElementById('melodyCount');
        if (countInput) countInput.value = 1;
        var melodyBtn = document.getElementById('melodyDurationBtn');
        if (melodyBtn && typeof formatDurationText === 'function') {
            melodyBtn.textContent = formatDurationText("0", "0", "10");
        }
        if (typeof handleMelodyModeChange === 'function') handleMelodyModeChange('main');
        var attrSelect = document.getElementById('taskAudioAttribute');
        var attrGroup = document.getElementById('taskAudioAttributeGroup');
        var applyMode = localStorage.getItem('melodyAudioApplyMode') || 'global';
        var defaultAttr = 'default';
        if (attrGroup) attrGroup.style.display = (applyMode === 'per_task') ? 'block' : 'none';
        if (attrSelect) attrSelect.value = defaultAttr;
        var checks = document.querySelectorAll('.reset-day-check');
        for(var i=0; i<checks.length; i++) checks[i].checked = false;
        currentDuration = { h: "0", m: "0", s: "0" };
        currentPeriod = { y: "0", m: "0", w: "0", d: "0", h: "0" };
        var periodBtn = document.getElementById('periodBtn');
        if (durationBtn) durationBtn.textContent = getTranslation('btn_set_duration');
        if (periodBtn) periodBtn.textContent = getTranslation('btn_set_period');
        if (typeof renderReminderList === 'function') renderReminderList();
        if (typeof renderHyperlinkList === 'function') renderHyperlinkList();
        if (historyBtn) historyBtn.style.display = 'none';
        if (deleteBtn) deleteBtn.style.display = 'none';
        if (editBtn) editBtn.style.display = 'none';
        updateTaskModalVisibility();
        switchToEditMode();
    }
    if (typeof toggleTimerInput === 'function') toggleTimerInput();
    if (typeof toggleResetMethodUI === 'function') toggleResetMethodUI();
    var taskNote = document.getElementById('taskNote');
    initialTaskNote = taskNote ? taskNote.value : '';
    var modal = document.getElementById('taskModal');
    if (modal) {
        modal.style.display = 'flex';
        modal.onclick = function(e) { if (e.target === modal) closeTaskModal(); };
    }
}

function openExternalUrl(url) {
    if (typeof Android !== 'undefined' && Android.openExternalUrl) {
        Android.openExternalUrl(url);
    } else {
        window.open(url, '_blank');
    }
}
window.openExternalUrl = openExternalUrl;

function closeTaskModal(force) {
    if (!force) {
        var taskNote = document.getElementById('taskNote');
        var currentNote = taskNote ? taskNote.value : '';
        if (currentNote !== initialTaskNote) {
            showModal(getTranslation('msg_discard_changes_confirm'), {
                confirmText: getTranslation('btn_discard') || '破棄する',
                cancelText: getTranslation('btn_cancel'),
                onConfirm: function() {
                    initialTaskNote = '';
                    closeTaskModal(true);
                }
            });
            return;
        }
    }
    if (isMelodyTesting) { if (typeof stopMelodyTest === 'function') stopMelodyTest(); }
    var modal = document.getElementById('taskModal');
    if (modal) modal.style.display = 'none';
    var historyBtn = document.getElementById('modalHistoryBtn');
    var deleteBtn = document.getElementById('modalDeleteBtn');
    var editBtn = document.getElementById('modalEditBtn');
    if (historyBtn) historyBtn.style.display = 'none';
    if (deleteBtn) deleteBtn.style.display = 'none';
    if (editBtn) editBtn.style.display = 'none';
    editingTaskId = null;
    initialTaskNote = '';
}

function toggleResetMethodUI() {
    var select = document.getElementById('resetMethod');
    var autoGroup = document.getElementById('autoResetIntervalSubGroup');
    var manualGroup = document.getElementById('manualResetPeriodSubGroup');
    var autoIntervalSelect = document.getElementById('autoResetInterval');
    var timeSubGroup = document.getElementById('autoResetTimeSubGroup');
    if (!select) return;
    var val = select.value;
    if (val === 'manual') {
        if (autoGroup) autoGroup.style.display = 'none';
        if (manualGroup) manualGroup.style.display = 'block';
    } else {
        if (autoGroup) autoGroup.style.display = 'block';
        if (manualGroup) manualGroup.style.display = 'none';
        if (autoIntervalSelect && timeSubGroup) {
            if (autoIntervalSelect.value === 'daily') {
                timeSubGroup.style.display = 'flex';
            } else {
                timeSubGroup.style.display = 'none';
            }
        }
    }
}
window.toggleResetMethodUI = toggleResetMethodUI;

function toggleExtendedItems() {
    isExtendedExpanded = !isExtendedExpanded;
    var btn = document.getElementById('btn-toggle-extended');
    if (btn) {
        btn.textContent = getTranslation(isExtendedExpanded ? 'btn_hide_extended_items' : 'btn_show_extended_items');
    }
    if (!isExtendedExpanded) {
        collapsedExtendedGroups = {};
    }
    updateTaskModalVisibility(editingTaskId ? tasks.find(function(t) { return t.id === editingTaskId; }) : null);
}
window.toggleExtendedItems = toggleExtendedItems;

function updateTaskModalVisibility(task) {
    var showResetMethodSetting = localStorage.getItem('showResetMethodOnCreate') === 'true';
    var showTimerSetting = localStorage.getItem('showTimerOnCreate') === 'true';
    var showRemindSetting = localStorage.getItem('showRemindOnCreate') === 'true';
    var showDaysSetting = localStorage.getItem('showDaysOnCreate') === 'true';
    var showCommentSetting = localStorage.getItem('showCommentOnCheck') === 'true';
    var showAttachMediaSetting = localStorage.getItem('showAttachMediaOnCreate') === 'true';
    var showNoteSetting = localStorage.getItem('showNoteOnCreate') === 'true';
    var showHyperlinkSetting = localStorage.getItem('showHyperlinkOnCreate') === 'true';
    var hasResetMethod = task ? (!!task.resetMethod && task.resetMethod !== 'auto') : false;
    var hasTimer = task ? !!task.durationMs : false;
    var hasReminders = task ? (task.reminders && task.reminders.length > 0) : false;
    var hasDays = task ? (task.selectedDays && task.selectedDays.length > 0) : false;
    var hasCommentConfig = task ? !!task.showCommentOnCheck : false;
    var hasAttachMedia = task ? !!task.attachMediaOnCheck : false;
    var hasNote = task ? !!task.note : false;
    var hasLinks = task ? (task.links && task.links.length > 0) : false;
    var isBiweekly = task ? task.type === 'biweekly' : false;

    var groups = [
        { id: 'resetMethodGroup', natural: showResetMethodSetting || hasResetMethod, collapsible: true },
        { id: 'timerGroup', natural: showTimerSetting || hasTimer || isBiweekly, collapsible: true },
        { id: 'reminderGroup', natural: showRemindSetting || hasReminders, collapsible: true },
        { id: 'daysGroup', natural: showDaysSetting || hasDays, collapsible: true },
        { id: 'commentConfigGroup', natural: showCommentSetting || hasCommentConfig, collapsible: true },
        { id: 'attachMediaConfigGroup', natural: showAttachMediaSetting || hasAttachMedia, collapsible: true },
        { id: 'hyperlinkGroup', natural: showHyperlinkSetting || hasLinks, collapsible: true },
        { id: 'noteGroup', natural: showNoteSetting || hasNote, collapsible: true }
    ];

    groups.forEach(function(g) {
        var el = document.getElementById(g.id);
        if (!el) return;
        if (g.natural) {
            el.style.display = 'block';
            if (g.collapsible) setGroupCollapsed(el, false);
        } else if (isExtendedExpanded) {
            el.style.display = 'block';
            if (g.collapsible) {
                var isCollapsed = collapsedExtendedGroups[g.id] !== undefined ? collapsedExtendedGroups[g.id] : true;
                setGroupCollapsed(el, isCollapsed);
            } else {
                var children = el.children;
                for (var i = 0; i < children.length; i++) {
                    children[i].style.display = '';
                }
            }
        } else {
            el.style.display = 'none';
        }
    });

    var viewDays = document.getElementById('viewTaskDays');
    var viewNoteGroup = document.getElementById('viewNoteGroup');
    var viewLinks = document.getElementById('viewTaskLinks');
    if (viewDays) viewDays.style.display = (showDaysSetting || hasDays) ? 'block' : 'none';
    if (viewNoteGroup) viewNoteGroup.style.display = (showNoteSetting || hasNote) ? 'block' : 'none';
    if (viewLinks) viewLinks.style.display = hasLinks ? 'block' : 'none';
}

function setGroupCollapsed(groupEl, collapsed) {
    collapsedExtendedGroups[groupEl.id] = collapsed;
    var headerLabel = groupEl.querySelector('label');
    var children = groupEl.children;
    for (var i = 0; i < children.length; i++) {
        var child = children[i];
        if (child === headerLabel) {
            child.style.cursor = 'pointer';
            child.style.userSelect = 'none';
            var text = child.textContent.replace(/^▶ |^▼ /, '');
            child.textContent = (collapsed ? '▶ ' : '▼ ') + text;
            child.onclick = function(el, gId) {
                return function() {
                    var current = collapsedExtendedGroups[gId];
                    setGroupCollapsed(el, !current);
                };
            }(groupEl, groupEl.id);
        } else {
            if (collapsed) {
                child.style.display = 'none';
            } else {
                var styleStr = child.getAttribute('style') || '';
                if (styleStr.indexOf('display: flex') !== -1) {
                    child.style.display = 'flex';
                } else {
                    child.style.display = '';
                }
            }
        }
    }
    if (!collapsed && groupEl.id === 'timerGroup') {
        if (typeof toggleTimerInput === 'function') toggleTimerInput(false);
    }
    if (!collapsed && groupEl.id === 'resetMethodGroup') {
        if (typeof toggleResetMethodUI === 'function') toggleResetMethodUI();
    }
}

function toggleTimerInput(isManualChange) {
    if (isManualChange === undefined) isManualChange = false;
    var unitSelect = document.getElementById('timerUnit');
    if (!unitSelect) return;
    var unit = unitSelect.value;
    var input = document.getElementById('timerValue');
    var durationBtn = document.getElementById('durationBtn');
    var periodBtn = document.getElementById('periodBtn');
    var timeInput = document.getElementById('timeValue');
    var biweeklyGroup = document.getElementById('biweeklyGroup');
    var referenceDateInput = document.getElementById('referenceDate');
    var referenceDateLabel = document.getElementById('referenceDateLabel');
    var currentDateTimeBtn = document.getElementById('currentDateTimeBtn');
    var melodyGroup = document.getElementById('melodyGroup');
    var isVisible = (unit !== 'none');
    if (input) input.style.display = 'none';
    if (durationBtn) durationBtn.style.display = (unit === 'duration') ? 'inline-block' : 'none';
    if (periodBtn) periodBtn.style.display = (unit === 'period') ? 'inline-block' : 'none';
    if (timeInput) timeInput.style.display = (unit === 'at') ? 'inline-block' : 'none';

    if (biweeklyGroup) {
        if (unit === 'duration') {
            biweeklyGroup.style.display = 'grid';
            if (referenceDateInput) referenceDateInput.type = 'datetime-local';
            if (currentDateTimeBtn) currentDateTimeBtn.style.display = 'inline-block';
            if (referenceDateLabel) referenceDateLabel.textContent = getTranslation('label_reference_datetime');
        } else if (unit === 'period' || unit === 'biweekly') {
            biweeklyGroup.style.display = 'grid';
            if (referenceDateInput) referenceDateInput.type = 'date';
            if (currentDateTimeBtn) currentDateTimeBtn.style.display = 'none';
            if (referenceDateLabel) referenceDateLabel.textContent = getTranslation('label_reference_date');
        } else {
            biweeklyGroup.style.display = 'none';
        }
    }

    if (melodyGroup) melodyGroup.style.display = (isVisible && unit !== 'biweekly') ? 'block' : 'none';
    if (!isManualChange) return;
    if (unit === 'at' && timeInput) setTimeout(function() { timeInput.focus(); }, 50);
    else if (unit === 'duration') requestDurationPicker();
    else if (unit === 'period') requestPeriodPicker();
}

var currentMelodyDuration = { h: "0", m: "0", s: "10" };
var activeDurationPickerTarget = 'task';

function formatDurationText(h, m, s) {
    var text = "";
    var hNum = parseInt(h) || 0;
    var mNum = parseInt(m) || 0;
    var sNum = parseInt(s) || 0;
    if (hNum > 0) text += hNum + getTranslation('unit_hour');
    if (mNum > 0 || hNum > 0) text += mNum + getTranslation('unit_min');
    text += sNum + getTranslation('unit_sec');
    return text || ("0" + getTranslation('unit_sec'));
}
window.formatDurationText = formatDurationText;

function handleMelodyModeChange(targetId) {
    if (targetId === undefined || targetId === 'main') {
        var modeSelect = document.getElementById('melodyMode');
        var mode = modeSelect ? modeSelect.value : 'count';
        var countGroup = document.getElementById('melodyCountGroup');
        var timeGroup = document.getElementById('melodyTimeGroup');
        if (countGroup) countGroup.style.display = (mode === 'count') ? 'grid' : 'none';
        if (timeGroup) timeGroup.style.display = (mode === 'time') ? 'grid' : 'none';
    } else {
        var modeSelect = document.getElementById('melodyMode-' + targetId);
        var mode = modeSelect ? modeSelect.value : 'count';
        updateReminderData(targetId, 'melodyMode', mode);
        var countGroup = document.getElementById('reminderCountGroup-' + targetId);
        var timeGroup = document.getElementById('reminderTimeGroup-' + targetId);
        if (countGroup) countGroup.style.display = (mode === 'count') ? 'flex' : 'none';
        if (timeGroup) timeGroup.style.display = (mode === 'time') ? 'flex' : 'none';
    }
}
window.handleMelodyModeChange = handleMelodyModeChange;

function requestDurationPicker(target) {
    if (isDurationPickerRequested) return;
    isDurationPickerRequested = true;
    activeDurationPickerTarget = target || 'task';

    var h = "0", m = "0", s = "0";
    if (activeDurationPickerTarget === 'task') {
        h = (currentDuration.h || "0").toString();
        m = (currentDuration.m || "0").toString();
        s = (currentDuration.s || "0").toString();
    } else if (activeDurationPickerTarget === 'melody') {
        h = (currentMelodyDuration.h || "0").toString();
        m = (currentMelodyDuration.m || "0").toString();
        s = (currentMelodyDuration.s || "0").toString();
    } else if (activeDurationPickerTarget === 'max_melody_duration') {
        var parts = window.maxMelodyDurationParts || { h: "0", m: "10", s: "0" };
        h = (parts.h || "0").toString();
        m = (parts.m || "10").toString();
        s = (parts.s || "0").toString();
    } else if (activeDurationPickerTarget.startsWith('reminder_')) {
        var rId = activeDurationPickerTarget.replace('reminder_', '');
        var reminder = currentTaskReminders.find(function(r) { return String(r.id) === String(rId); });
        var parts = reminder && reminder.melodyDurationParts ? reminder.melodyDurationParts : { h: "0", m: "5", s: "0" };
        h = (parts.h || "0").toString();
        m = (parts.m || "0").toString();
        s = (parts.s || "0").toString();
    }

    if (typeof Android !== 'undefined' && Android.showDurationPicker) {
        Android.showDurationPicker(h, m, s);
    } else {
        var resH = prompt("時", (h === "0" ? "" : h));
        var resM = prompt("分", (m === "0" ? "" : m));
        var resS = prompt("秒", (s === "0" ? "" : s));
        if (resH !== null && resM !== null && resS !== null) onDurationSelected(resH, resM, resS);
        onDurationPickerDismissed();
    }
}

function requestMelodyDurationPicker(target) {
    requestDurationPicker(target);
}
window.requestMelodyDurationPicker = requestMelodyDurationPicker;

function onDurationPickerDismissed() { isDurationPickerRequested = false; }

function onDurationSelected(h, m, s) {
    var formattedH = (h || "0").toString();
    var formattedM = (m || "0").toString();
    var formattedS = (s || "0").toString();
    if (activeDurationPickerTarget === 'task') {
        currentDuration = { h: formattedH, m: formattedM, s: formattedS };
        var btn = document.getElementById('durationBtn');
        if (btn) btn.textContent = formatDurationText(formattedH, formattedM, formattedS);
    } else if (activeDurationPickerTarget === 'melody') {
        currentMelodyDuration = { h: formattedH, m: formattedM, s: formattedS };
        var btn = document.getElementById('melodyDurationBtn');
        if (btn) btn.textContent = formatDurationText(formattedH, formattedM, formattedS);
    } else if (activeDurationPickerTarget === 'max_melody_duration') {
        window.maxMelodyDurationParts = { h: formattedH, m: formattedM, s: formattedS };
        var btn = document.getElementById('maxMelodyDurationBtn');
        if (btn) btn.textContent = formatDurationText(formattedH, formattedM, formattedS);
        var totalSec = (parseInt(formattedH) || 0) * 3600 + (parseInt(formattedM) || 0) * 60 + (parseInt(formattedS) || 0);
        localStorage.setItem('maxMelodyDuration', totalSec.toString());
        if (typeof Android !== 'undefined' && Android.setMaxMelodyDuration) {
            Android.setMaxMelodyDuration(totalSec);
        }
    } else if (activeDurationPickerTarget.startsWith('reminder_')) {
        var rId = activeDurationPickerTarget.replace('reminder_', '');
        var reminder = currentTaskReminders.find(function(r) { return String(r.id) === String(rId); });
        if (reminder) {
            reminder.melodyDurationParts = { h: formattedH, m: formattedM, s: formattedS };
        }
        var btn = document.getElementById('reminderMelodyDurationBtn-' + rId);
        if (btn) btn.textContent = formatDurationText(formattedH, formattedM, formattedS);
    }
}
window.onDurationSelected = onDurationSelected;

function requestPeriodPicker() {
    if (isPeriodPickerRequested) return;
    isPeriodPickerRequested = true;
    if (typeof Android !== 'undefined' && Android.showPeriodPicker) {
        Android.showPeriodPicker((currentPeriod.y || "0").toString(), (currentPeriod.m || "0").toString(), (currentPeriod.w || "0").toString(), (currentPeriod.d || "0").toString());
    } else {
        var y = prompt("年", (currentPeriod.y === "0" ? "" : currentPeriod.y));
        var m = prompt("月", (currentPeriod.m === "0" ? "" : currentPeriod.m));
        var w = prompt("週", (currentPeriod.w === "0" ? "" : currentPeriod.w));
        var d = prompt("日", (currentPeriod.d === "0" ? "" : currentPeriod.d));
        if (y !== null && m !== null && w !== null && d !== null) onPeriodSelected(y, m, w, d);
        onPeriodPickerDismissed();
    }
}

function onPeriodPickerDismissed() { isPeriodPickerRequested = false; }

function onPeriodSelected(y, m, w, d) {
    currentPeriod = { y: (y || "0").toString(), m: (m || "0").toString(), w: (w || "0").toString(), d: (d || "0").toString() };
    var btn = document.getElementById('periodBtn');
    if (!btn) return;
    var text = "";
    var yNum = parseInt(y) || 0;
    var mNum = parseInt(m) || 0;
    var wNum = parseInt(w) || 0;
    var dNum = parseInt(d) || 0;
    if (yNum > 0) text += yNum + getTranslation('unit_year');
    if (mNum > 0) text += mNum + getTranslation('unit_month');
    if (wNum > 0) text += wNum + getTranslation('unit_week');
    if (dNum > 0) text += dNum + getTranslation('unit_day');
    if (!text) text = getTranslation('btn_set_period');
    btn.textContent = text;
}
window.onPeriodSelected = onPeriodSelected;

function setReferenceDateCurrentTime() {
    const el = document.getElementById('referenceDate');
    if (!el) return;
    const now = new Date();
    const y = now.getFullYear();
    const m = String(now.getMonth() + 1).padStart(2, '0');
    const d = String(now.getDate()).padStart(2, '0');
    const h = String(now.getHours()).padStart(2, '0');
    const min = String(now.getMinutes()).padStart(2, '0');
    el.value = `${y}-${m}-${d}T${h}:${min}`;
}
window.setReferenceDateCurrentTime = setReferenceDateCurrentTime;

function handleMelodyChange(targetId) {
    if (targetId === undefined) targetId = 'main';
    var select;
    if (targetId === 'main') {
        select = document.getElementById('melodySelect');
    } else {
        select = document.getElementById('melody-' + targetId);
    }
    if (!select) return;
    if (select.value === 'custom') {
        melodyEditingTarget = targetId;
        if (typeof Android !== 'undefined' && Android.pickRingtone) {
            Android.pickRingtone();
        }
    } else {
        updateMelodyData(targetId, select.value);
    }
}
window.handleMelodyChange = handleMelodyChange;

function onRingtoneSelected(uri, title) {
    if (melodyEditingTarget === 'main') {
        selectedCustomUri = uri;
        selectedCustomName = title;
        var nameEl = document.getElementById('customMelodyName');
        if (nameEl) {
            nameEl.textContent = '選択中: ' + title;
            nameEl.style.display = 'block';
        }
    } else {
        updateMelodyData(melodyEditingTarget, uri, title);
    }
}
window.onRingtoneSelected = onRingtoneSelected;

function updateMelodyData(targetId, melody, melodyName) {
    if (melodyName === undefined) melodyName = null;
    if (targetId === 'main') {
        // Main
    } else {
        var reminder = currentTaskReminders.find(function(r) { return String(r.id) === String(targetId); });
        if (reminder) {
            reminder.melody = melody;
            if (melodyName) reminder.melodyName = melodyName;
            renderReminderList();
        }
    }
}

function toggleMelodyTest(targetId) {
    if (targetId === undefined) targetId = 'main';
    if (isMelodyTesting) {
        stopMelodyTest();
    } else {
        var melody, mode, count, durSec;
        if (targetId === 'main') {
            var select = document.getElementById('melodySelect');
            var modeSelect = document.getElementById('melodyMode');
            var countInput = document.getElementById('melodyCount');
            melody = select.value === 'custom' ? selectedCustomUri : select.value;
            mode = modeSelect ? modeSelect.value : 'count';
            count = countInput ? (parseInt(countInput.value) || 1) : 1;
            var parts = currentMelodyDuration || { h: "0", m: "0", s: "10" };
            durSec = (parseInt(parts.h)||0)*3600 + (parseInt(parts.m)||0)*60 + (parseInt(parts.s)||0);
        } else {
            var reminder = currentTaskReminders.find(function(r) { return String(r.id) === String(targetId); });
            melody = reminder ? (reminder.melody || 'default') : 'default';
            mode = reminder ? (reminder.melodyMode || 'count') : 'count';
            if (mode === 'once') mode = 'count';
            if (mode === 'loop') mode = 'time';
            count = reminder ? (parseInt(reminder.melodyCount) || 1) : 1;
            var parts = reminder && reminder.melodyDurationParts ? reminder.melodyDurationParts : { h: "0", m: "5", s: "0" };
            durSec = (parseInt(parts.h)||0)*3600 + (parseInt(parts.m)||0)*60 + (parseInt(parts.s)||0);
        }
        if (durSec <= 0) durSec = 300;
        if (melody && melody !== 'none') {
            startMelodyTest(melody, targetId, mode === 'time', mode, count, durSec);
        }
    }
}
window.toggleMelodyTest = toggleMelodyTest;

function startMelodyTest(melody, targetId, looping, mode, count, durSec) {
    if (!melody || melody === 'none') {
        if (typeof stopMelodyTest === 'function') stopMelodyTest();
        return;
    }
    if (looping === undefined) looping = false;
    var audioAttr = (typeof getEffectiveAudioAttribute === 'function') ? getEffectiveAudioAttribute(editingTaskId ? tasks.find(function(t) { return t.id === editingTaskId; }) : null) : (localStorage.getItem('melodyAudioAttribute') || 'alarm');
    if (targetId === 'main' && document.getElementById('taskAudioAttribute') && localStorage.getItem('melodyAudioApplyMode') === 'per_task') {
        audioAttr = document.getElementById('taskAudioAttribute').value;
    }
    if (typeof Android !== 'undefined' && Android.playMelody) {
        try {
            Android.playMelody(melody, looping, audioAttr, mode, count, durSec);
        } catch (e) {
            Android.playMelody(melody, looping, audioAttr);
        }
        isMelodyTesting = true;
        var btnId = targetId === 'main' ? 'btn-test-melody' : 'btn-test-' + targetId;
        var btn = document.getElementById(btnId);
        if (btn) btn.textContent = getTranslation('btn_stop_melody');
    }
}

function stopMelodyTest() {
    if (typeof Android !== 'undefined' && Android.stopMelody) {
        Android.stopMelody();
    }
    isMelodyTesting = false;
    var btns = document.querySelectorAll('[id^="btn-test-"]');
    for(var i=0; i<btns.length; i++) {
        btns[i].textContent = getTranslation('btn_test_melody');
    }
    var mainBtn = document.getElementById('btn-test-melody');
    if (mainBtn) mainBtn.textContent = getTranslation('btn_test_melody');
}
window.stopMelodyTest = stopMelodyTest;

function addReminderItem(time, message) {
    if (typeof checkAndWarnNotificationPermission === 'function') {
        checkAndWarnNotificationPermission();
    }
    if (time === undefined) time = "";
    if (message === undefined) message = "";
    var id = Date.now() + Math.random();
    currentTaskReminders.push({ id: id, time: time, message: message, melody: 'default', melodyMode: 'count', melodyCount: 1, melodyDurationParts: { h: "0", m: "5", s: "0" } });
    renderReminderList();
}
window.addReminderItem = addReminderItem;

function removeReminderItem(id) {
    currentTaskReminders = currentTaskReminders.filter(function(r) { return String(r.id) !== String(id); });
    renderReminderList();
}
window.removeReminderItem = removeReminderItem;

function updateReminderData(id, field, value) {
    var reminder = currentTaskReminders.find(function(r) { return String(r.id) === String(id); });
    if (reminder) reminder[field] = value;
}
window.updateReminderData = updateReminderData;

function renderReminderList() {
    var list = document.getElementById('reminderList');
    if (!list) return;
    list.innerHTML = currentTaskReminders.map(function(r) {
        var melody = r.melody || 'default';
        var isCustom = melody.startsWith('content://');
        var displayMelodyName = isCustom ? (r.melodyName || getTranslation('none')) : '';
        var idStr = String(r.id);
        var rMode = r.melodyMode || 'count';
        if (rMode === 'once') rMode = 'count';
        if (rMode === 'loop') rMode = 'time';
        var rCount = parseInt(r.melodyCount) || 1;
        var rDurParts = r.melodyDurationParts || { h: "0", m: "5", s: "0" };

        var html = '<div style="display: flex; flex-direction: column; gap: 8px; margin-bottom: 12px; padding: 12px; background: #f8f9fa; border-radius: 8px; border: 1px solid #eee;">';
        html += '<div style="display: flex; gap: 4px; align-items: center;">';
        html += '<input type="time" value="' + r.time + '" oninput="updateReminderData(\'' + idStr + '\', \'time\', this.value)" style="flex: 1; padding: 6px; border: 1px solid #ddd; border-radius: 4px; font-size: 13px;">';
        html += '<button class="btn-icon" onclick="removeReminderItem(\'' + idStr + '\')" style="margin-left: auto;">🗑️</button>';
        html += '</div>';
        html += '<input type="text" value="' + r.message + '" placeholder="' + getTranslation('placeholder_reminder_msg') + '" oninput="updateReminderData(\'' + idStr + '\', \'message\', this.value)" style="width: 100%; padding: 6px; border: 1px solid #ddd; border-radius: 4px; font-size: 13px; box-sizing: border-box;">';
        html += '<div style="display: flex; gap: 6px; align-items: center; border-top: 1px solid #f0f0f0; padding-top: 8px;">';
        html += '<select id="melody-' + idStr + '" onchange="handleMelodyChange(\'' + idStr + '\')" style="flex: 1; padding: 6px; border-radius: 4px; border: 1px solid #ddd; background: white; font-size: 12px;">';
        html += '<option value="none" ' + (melody === 'none' ? 'selected' : '') + '>' + getTranslation('melody_none') + '</option>';
        html += '<option value="default" ' + (melody === 'default' ? 'selected' : '') + '>' + getTranslation('melody_default') + '</option>';
        html += '<option value="alarm" ' + (melody === 'alarm' ? 'selected' : '') + '>' + getTranslation('melody_alarm') + '</option>';
        html += '<option value="chime" ' + (melody === 'chime' ? 'selected' : '') + '>' + getTranslation('melody_chime') + '</option>';
        html += '<option value="custom" ' + (isCustom ? 'selected' : '') + '>' + getTranslation('melody_custom') + '</option>';
        html += '</select>';
        html += '<button id="btn-test-' + idStr + '" class="btn btn-secondary" style="padding: 6px 10px; font-size: 11px; white-space: nowrap;" onclick="toggleMelodyTest(\'' + idStr + '\')">' + getTranslation('btn_test_melody') + '</button>';
        html += '</div>';
        html += '<div style="margin-top: 6px; display: flex; align-items: center; gap: 6px;">';
        html += '<label style="font-size: 11px; color: #666; margin: 0;">' + getTranslation('label_melody_mode') + '</label>';
        html += '<select id="melodyMode-' + idStr + '" onchange="handleMelodyModeChange(\'' + idStr + '\')" style="flex: 1; padding: 4px; border-radius: 4px; border: 1px solid #ddd; background: white; font-size: 12px;">';
        html += '<option value="count" ' + (rMode === 'count' ? 'selected' : '') + '>' + getTranslation('melody_mode_count') + '</option>';
        html += '<option value="time" ' + (rMode === 'time' ? 'selected' : '') + '>' + getTranslation('melody_mode_time') + '</option>';
        html += '</select>';
        html += '</div>';
        html += '<div id="reminderCountGroup-' + idStr + '" style="display: ' + (rMode === 'count' ? 'flex' : 'none') + '; align-items: center; gap: 4px; margin-top: 4px;">';
        html += '<label style="font-size: 11px; color: #666; margin: 0;">' + getTranslation('label_melody_count') + '</label>';
        html += '<input type="number" value="' + rCount + '" min="1" step="1" oninput="updateReminderData(\'' + idStr + '\', \'melodyCount\', Math.max(1, parseInt(this.value)||1))" style="width: 50px; padding: 2px 4px; font-size: 12px; border: 1px solid #ddd; border-radius: 4px;"> <span style="font-size: 11px; color: #666;">' + getTranslation('unit_times') + '</span>';
        html += '</div>';
        html += '<div id="reminderTimeGroup-' + idStr + '" style="display: ' + (rMode === 'time' ? 'flex' : 'none') + '; align-items: center; gap: 4px; margin-top: 4px;">';
        html += '<label style="font-size: 11px; color: #666; margin: 0;">' + getTranslation('label_melody_time') + '</label>';
        html += '<button type="button" id="reminderMelodyDurationBtn-' + idStr + '" class="btn btn-secondary" style="padding: 2px 6px; font-size: 11px;" onclick="requestMelodyDurationPicker(\'reminder_' + idStr + '\')">' + (typeof formatDurationText === 'function' ? formatDurationText(rDurParts.h, rDurParts.m, rDurParts.s) : '5分0秒') + '</button>';
        html += '</div>';
        if (isCustom) html += '<div style="font-size: 10px; color: #666; margin-top: 2px;">選択中: ' + displayMelodyName + '</div>';
        html += '</div>';
        return html;
    }).join('');
}
window.renderReminderList = renderReminderList;

function addHyperlinkItem(url, text) {
    if (url === undefined) url = "";
    if (text === undefined) text = "";
    var id = Date.now() + Math.random();
    currentTaskLinks.push({ id: id, url: url, text: text });
    renderHyperlinkList();
}
window.addHyperlinkItem = addHyperlinkItem;

function toggleAttachMediaSubSettings() {
    var chk = document.getElementById('attachMediaOnCheck');
    var sub = document.getElementById('attachMediaSubSettings');
    if (chk && sub) {
        sub.style.display = chk.checked ? 'block' : 'none';
    }
}
window.toggleAttachMediaSubSettings = toggleAttachMediaSubSettings;

var activeMediaTask = null;
var currentCapturedMediaList = [];

function openMediaAttachmentModal(task, autoCapture) {
    activeMediaTask = task;
    currentCapturedMediaList = [];
    var modal = document.getElementById('attachMediaModal');
    var descEl = document.getElementById('attachMediaDescriptionText');
    var badgeEl = document.getElementById('attachMediaRequirementBadge');
    var commentContainer = document.getElementById('attachMediaCommentContainer');
    if (!modal) return;

    if (descEl) {
        descEl.textContent = task.attachMediaDescription || getTranslation('placeholder_attach_media_desc') || 'どんな写真が必要かを説明する文字列';
    }
    if (badgeEl) {
        var isReq = task.attachMediaRequirement === 'required';
        badgeEl.textContent = isReq ? getTranslation('option_media_required') : getTranslation('option_media_optional');
        badgeEl.style.backgroundColor = isReq ? '#dc3545' : '#6c757d';
        badgeEl.style.color = '#fff';
    }
    if (commentContainer) {
        commentContainer.style.display = task.showCommentOnCheck ? 'block' : 'none';
        var commentInput = document.getElementById('attachMediaCommentInput');
        if (commentInput) commentInput.value = task.note || '';
    }
    updateMediaProgressUI();
    renderCapturedThumbnails();
    modal.style.display = 'flex';
    modal.onclick = function(e) {
        if (e.target === modal) {
            closeMediaAttachmentModal();
        }
    };

    if (autoCapture && task.attachMediaOnCheck) {
        setTimeout(function() {
            captureMedia('photo');
        }, 150);
    }
}
window.openMediaAttachmentModal = openMediaAttachmentModal;

function closeMediaAttachmentModal() {
    var modal = document.getElementById('attachMediaModal');
    if (modal) modal.style.display = 'none';
    if (activeMediaTask && !activeMediaTask.completed) {
        activeMediaTask.completed = false;
        if (typeof Android !== 'undefined' && Android.updateTaskCompletionState) {
            Android.updateTaskCompletionState(activeMediaTask.id, false);
        }
        if (typeof saveTasks === 'function') saveTasks();
        if (typeof renderTasks === 'function') renderTasks();
    }
    activeMediaTask = null;
    currentCapturedMediaList = [];
}
window.closeMediaAttachmentModal = closeMediaAttachmentModal;

function captureMedia(type) {
    console.log("[CAM_FLOW] captureMedia start: type=" + type + ", hasAndroid=" + (typeof Android !== 'undefined') + ", hasTakePhoto=" + (typeof Android !== 'undefined' && !!Android.takePhoto));
    if (typeof Android !== 'undefined') {
        if (type === 'photo' && Android.takePhoto) {
            Android.takePhoto();
        } else if (type === 'video' && Android.recordVideo) {
            Android.recordVideo();
        }
    } else {
        var mockUrl = type === 'photo' ? 'https://picsum.photos/300/200' : 'https://www.w3schools.com/html/mov_bbb.mp4';
        onMediaCaptured(mockUrl, type === 'photo' ? 'image' : 'video');
    }
}
window.captureMedia = captureMedia;

window.onMediaCaptured = function(url, type) {
    currentCapturedMediaList.push({ url: url, type: type });
    updateMediaProgressUI();
    renderCapturedThumbnails();
};

function updateMediaProgressUI() {
    var progressEl = document.getElementById('attachMediaProgressStatus');
    if (!progressEl || !activeMediaTask) return;
    var minCount = parseInt(activeMediaTask.attachMediaMinCount) || 1;
    var count = currentCapturedMediaList.length;
    progressEl.textContent = `撮影枚数: ${count} / 最低 ${minCount} 枚`;
    progressEl.style.color = count >= minCount ? '#28a745' : '#007bff';
}

function renderCapturedThumbnails() {
    var grid = document.getElementById('attachMediaThumbnailsGrid');
    if (!grid) return;
    grid.innerHTML = currentCapturedMediaList.map((m, idx) => `
        <div style="position: relative; width: 100%; height: 80px; background: #000; border-radius: 6px; overflow: hidden;">
            ${m.type === 'video' ? `<video src="${m.url}" style="width:100%; height:100%; object-fit:cover;"></video><div style="position:absolute; inset:0; display:flex; align-items:center; justify-content:center; color:white; font-size:16px;">▶</div>` : `<img src="${m.url}" style="width:100%; height:100%; object-fit:cover;">`}
            <button onclick="removeCapturedMedia(${idx})" style="position: absolute; top: 2px; right: 2px; background: rgba(0,0,0,0.6); color: white; border: none; border-radius: 50%; width: 20px; height: 20px; font-size: 10px; cursor: pointer; display: flex; align-items: center; justify-content: center;">✕</button>
        </div>
    `).join('');
}

function removeCapturedMedia(index) {
    currentCapturedMediaList.splice(index, 1);
    updateMediaProgressUI();
    renderCapturedThumbnails();
}
window.removeCapturedMedia = removeCapturedMedia;

function confirmCompleteTaskWithMedia() {
    if (!activeMediaTask) return;
    var minCount = parseInt(activeMediaTask.attachMediaMinCount) || 1;
    var isReq = activeMediaTask.attachMediaRequirement === 'required';
    if (isReq && currentCapturedMediaList.length < minCount) {
        showModal(getTranslation('msg_media_required_error', minCount) || `最低 ${minCount} 枚の撮影が必要です。`, { hideCancel: true, icon: 'warning' });
        return;
    }
    var commentInput = document.getElementById('attachMediaCommentInput');
    var memo = commentInput ? commentInput.value.trim() : "";
    var taskId = activeMediaTask.id;
    var mediaList = [...currentCapturedMediaList];
    activeMediaTask = null;
    closeMediaAttachmentModal();
    if (typeof completeTaskWithMediaAndMemo === 'function') {
        completeTaskWithMediaAndMemo(taskId, memo, mediaList);
    }
}
window.confirmCompleteTaskWithMedia = confirmCompleteTaskWithMedia;



function removeHyperlinkItem(id) {
    showModal(getTranslation('msg_confirm_delete_link'), {
        onConfirm: function() {
            currentTaskLinks = currentTaskLinks.filter(function(l) { return String(l.id) !== String(id); });
            renderHyperlinkList();
        }
    });
}
window.removeHyperlinkItem = removeHyperlinkItem;

function renderHyperlinkList() {
    var list = document.getElementById('hyperlinkList');
    if (!list) return;
    list.innerHTML = currentTaskLinks.map(function(l) {
        var idStr = String(l.id);
        var html = '<div style="display: flex; flex-direction: column; gap: 4px; margin-bottom: 8px; padding: 8px; background: #f0f7ff; border-radius: 6px; border: 1px solid #cce5ff;">';
        html += '<div style="display: flex; gap: 4px; align-items: center;">';
        html += '<input type="text" value="' + l.text + '" placeholder="' + getTranslation('placeholder_link_text') + '" oninput="updateHyperlinkData(\'' + idStr + '\', \'text\', this.value)" style="flex: 1; padding: 4px; border: 1px solid #ddd; border-radius: 4px; font-size: 13px;">';
        html += '<button class="btn-icon" onclick="removeHyperlinkItem(\'' + idStr + '\')" style="margin-left: auto;">🗑️</button>';
        html += '</div>';
        html += '<input type="text" value="' + l.url + '" placeholder="' + getTranslation('placeholder_link_url') + '" oninput="updateHyperlinkData(\'' + idStr + '\', \'url\', this.value)" style="width: 100%; padding: 4px; border: 1px solid #ddd; border-radius: 4px; font-size: 13px; box-sizing: border-box;">';
        html += '</div>';
        return html;
    }).join('');
}
window.renderHyperlinkList = renderHyperlinkList;

function updateHyperlinkData(id, field, value) {
    var l = currentTaskLinks.find(function(x) { return String(x.id) === String(id); });
    if (l) l[field] = value;
}
window.updateHyperlinkData = updateHyperlinkData;

var mediaViewerList = [];
var currentViewerHistoryIndex = 0;
var currentViewerMediaIndex = 0;
var touchStartX = 0;
var touchStartY = 0;
var isDragging = false;
var isAnimatingSlide = false;
var dragDirection = null;
var currentSwipeTarget = null; // { direction: 'next'|'prev'|'nextHistory'|'prevHistory', mediaItem: Object }

function openMediaViewer(historyId, mediaIndex) {
    mediaViewerList = history.filter(h => h.media && h.media.length > 0);
    var hIndex = mediaViewerList.findIndex(h => h.id === historyId);
    if (hIndex === -1) return;

    currentViewerHistoryIndex = hIndex;
    currentViewerMediaIndex = mediaIndex || 0;
    isDragging = false;
    isAnimatingSlide = false;
    dragDirection = null;
    currentSwipeTarget = null;

    var viewer = document.getElementById('fullScreenMediaViewer');
    if (viewer) {
        viewer.style.display = 'flex';
        renderCurrentViewerMedia();
        setupViewerGestures();
    }
}
window.openMediaViewer = openMediaViewer;

function closeMediaViewer() {
    closeMediaInfoModal();
    var viewer = document.getElementById('fullScreenMediaViewer');
    if (viewer) {
        viewer.style.display = 'none';
    }
    var container = document.getElementById('mediaViewerContentContainer');
    if (container) {
        container.innerHTML = '';
    }
    mediaViewerList = [];
    isDragging = false;
    isAnimatingSlide = false;
    dragDirection = null;
    currentSwipeTarget = null;
}
window.closeMediaViewer = closeMediaViewer;

function formatMediaFileSize(bytes) {
    if (!bytes || isNaN(bytes) || bytes <= 0) return getTranslation('val_unknown');
    if (bytes >= 1024 * 1024) {
        return (bytes / (1024 * 1024)).toFixed(2) + ' MB';
    }
    return (bytes / 1024).toFixed(1) + ' KB';
}

function formatMediaDuration(ms) {
    if (!ms || isNaN(ms) || ms <= 0) return getTranslation('val_unknown');
    var totalSeconds = Math.floor(ms / 1000);
    var minutes = Math.floor(totalSeconds / 60);
    var seconds = totalSeconds % 60;
    if (minutes > 0) {
        return `${minutes}分${seconds < 10 ? '0' : ''}${seconds}秒`;
    }
    return `${seconds}秒`;
}

function openMediaInfoModal() {
    if (mediaViewerList.length === 0) return;
    var currentHistory = mediaViewerList[currentViewerHistoryIndex];
    if (!currentHistory || !currentHistory.media || currentHistory.media.length === 0) return;
    var mediaItem = currentHistory.media[currentViewerMediaIndex];
    if (!mediaItem) return;

    var detailsEl = document.getElementById('mediaInfoDetails');
    var modal = document.getElementById('mediaInfoModal');
    if (!detailsEl || !modal) return;

    var captureDateStr = new Date(currentHistory.completedAt).toLocaleString();
    var isVideo = mediaItem.type === 'video' || (mediaItem.url && (mediaItem.url.endsWith('.mp4') || mediaItem.url.endsWith('.mkv') || mediaItem.url.endsWith('.webm')));

    var renderDetailsHtml = function(size, width, height, durationMs) {
        var sizeText = formatMediaFileSize(size);
        var resText = (width > 0 && height > 0) ? `${width} × ${height} px` : getTranslation('val_unknown');
        var html = `
            <div style="display: flex; flex-direction: column; gap: 8px;">
                <div><strong>${getTranslation('label_media_task_name')}:</strong> ${escapeHtml(currentHistory.text || '')}</div>
                <div><strong>${getTranslation('label_media_capture_date')}:</strong> ${captureDateStr}</div>
                <div><strong>${getTranslation('label_media_file_size')}:</strong> ${sizeText}</div>
                <div><strong>${getTranslation('label_media_pixel_size')}:</strong> ${resText}</div>
                ${isVideo ? `<div><strong>${getTranslation('label_media_duration')}:</strong> ${formatMediaDuration(durationMs)}</div>` : ''}
            </div>
        `;
        detailsEl.innerHTML = html;
    };

    renderDetailsHtml(0, 0, 0, 0);
    modal.style.display = 'flex';

    if (typeof Android !== 'undefined' && Android.getMediaFileInfo) {
        try {
            var infoJson = Android.getMediaFileInfo(mediaItem.url);
            var info = JSON.parse(infoJson || '{}');
            if (info && info.exists) {
                renderDetailsHtml(info.size || 0, info.width || 0, info.height || 0, info.durationMs || 0);
                return;
            }
        } catch (e) {
            console.error('Error parsing Android media file info:', e);
        }
    }

    if (isVideo) {
        var videoEl = document.querySelector('#mediaSlideCurrent video');
        if (videoEl) {
            var w = videoEl.videoWidth || 0;
            var h = videoEl.videoHeight || 0;
            var d = (videoEl.duration && !isNaN(videoEl.duration)) ? Math.round(videoEl.duration * 1000) : 0;
            renderDetailsHtml(0, w, h, d);
        }
    } else {
        var imgEl = document.querySelector('#mediaSlideCurrent img');
        if (imgEl) {
            renderDetailsHtml(0, imgEl.naturalWidth || 0, imgEl.naturalHeight || 0, 0);
        }
    }
}
window.openMediaInfoModal = openMediaInfoModal;

function closeMediaInfoModal() {
    var modal = document.getElementById('mediaInfoModal');
    if (modal) {
        modal.style.display = 'none';
    }
}
window.closeMediaInfoModal = closeMediaInfoModal;

function closeMediaInfoModalOnBackdrop(e) {
    if (e.target === document.getElementById('mediaInfoModal')) {
        closeMediaInfoModal();
    }
}
window.closeMediaInfoModalOnBackdrop = closeMediaInfoModalOnBackdrop;

function shareCurrentMedia() {
    if (mediaViewerList.length === 0) return;
    var currentHistory = mediaViewerList[currentViewerHistoryIndex];
    if (!currentHistory || !currentHistory.media || currentHistory.media.length === 0) return;
    var mediaItem = currentHistory.media[currentViewerMediaIndex];
    if (!mediaItem) return;

    if (typeof Android !== 'undefined' && Android.shareMedia) {
        Android.shareMedia(mediaItem.url);
    } else if (navigator.share) {
        navigator.share({
            title: currentHistory.text || 'Task Media',
            url: mediaItem.url
        }).catch(err => console.log('Share canceled or error:', err));
    } else {
        if (typeof showModal === 'function') {
            showModal(getTranslation('msg_share_not_supported'), { hideCancel: true, zIndex: 11000 });
        }
    }
}
window.shareCurrentMedia = shareCurrentMedia;

function deleteCurrentMedia() {
    if (mediaViewerList.length === 0) return;
    var currentHistory = mediaViewerList[currentViewerHistoryIndex];
    if (!currentHistory || !currentHistory.media || currentHistory.media.length === 0) return;
    var mediaItem = currentHistory.media[currentViewerMediaIndex];

    if (typeof showModal === 'function') {
        showModal(getTranslation('msg_delete_media_confirm'), {
            cancelText: getTranslation('btn_cancel'),
            zIndex: 11000,
            onConfirm: () => {
                if (mediaItem && mediaItem.url && typeof Android !== 'undefined' && Android.deleteMediaFile) {
                    try {
                        Android.deleteMediaFile(mediaItem.url);
                    } catch (e) {
                        console.error('Error deleting media file:', e);
                    }
                }

                currentHistory.media.splice(currentViewerMediaIndex, 1);

                if (typeof saveTasks === 'function') {
                    saveTasks();
                }

                closeMediaInfoModal();

                if (currentHistory.media.length > 0) {
                    if (currentViewerMediaIndex >= currentHistory.media.length) {
                        currentViewerMediaIndex = currentHistory.media.length - 1;
                    }
                    renderCurrentViewerMedia();
                } else {
                    mediaViewerList = history.filter(h => h.media && h.media.length > 0);
                    if (mediaViewerList.length === 0) {
                        closeMediaViewer();
                    } else {
                        if (currentViewerHistoryIndex >= mediaViewerList.length) {
                            currentViewerHistoryIndex = mediaViewerList.length - 1;
                        }
                        currentViewerMediaIndex = 0;
                        renderCurrentViewerMedia();
                    }
                }

                if (typeof renderHistory === 'function') {
                    renderHistory();
                }
                if (typeof renderTaskHistory === 'function' && typeof currentCalendarTaskId !== 'undefined' && currentCalendarTaskId) {
                    renderTaskHistory(currentCalendarTaskId);
                }
            }
        });
    }
}
window.deleteCurrentMedia = deleteCurrentMedia;

function buildMediaElementHtml(mediaItem, autoplayVideo) {
    if (!mediaItem) return '';
    if (mediaItem.type === 'video') {
        var autoplayAttr = autoplayVideo ? 'controls autoplay playsinline' : 'playsinline preload="metadata"';
        return `<video src="${mediaItem.url}" ${autoplayAttr} style="max-width:100%; max-height:100%; object-fit:contain;"></video>`;
    }
    return `<img src="${mediaItem.url}" style="max-width:100%; max-height:100%; object-fit:contain; user-select:none; -webkit-user-drag:none;">`;
}

function getAdjacentMediaTarget(direction) {
    if (mediaViewerList.length === 0) return null;
    var currentHistory = mediaViewerList[currentViewerHistoryIndex];
    if (!currentHistory) return null;

    if (direction === 'next') {
        if (currentViewerMediaIndex < currentHistory.media.length - 1) {
            return {
                direction: 'next',
                mediaItem: currentHistory.media[currentViewerMediaIndex + 1]
            };
        }
    } else if (direction === 'prev') {
        if (currentViewerMediaIndex > 0) {
            return {
                direction: 'prev',
                mediaItem: currentHistory.media[currentViewerMediaIndex - 1]
            };
        }
    } else if (direction === 'nextHistory') {
        if (currentViewerHistoryIndex < mediaViewerList.length - 1) {
            var nextHist = mediaViewerList[currentViewerHistoryIndex + 1];
            if (nextHist && nextHist.media && nextHist.media.length > 0) {
                return {
                    direction: 'nextHistory',
                    mediaItem: nextHist.media[0]
                };
            }
        }
    } else if (direction === 'prevHistory') {
        if (currentViewerHistoryIndex > 0) {
            var prevHist = mediaViewerList[currentViewerHistoryIndex - 1];
            if (prevHist && prevHist.media && prevHist.media.length > 0) {
                return {
                    direction: 'prevHistory',
                    mediaItem: prevHist.media[0]
                };
            }
        }
    }
    return null;
}

function renderCurrentViewerMedia() {
    if (mediaViewerList.length === 0) return;
    var currentHistory = mediaViewerList[currentViewerHistoryIndex];
    if (!currentHistory || !currentHistory.media || currentHistory.media.length === 0) return;

    if (currentViewerMediaIndex >= currentHistory.media.length) {
        currentViewerMediaIndex = currentHistory.media.length - 1;
    }
    if (currentViewerMediaIndex < 0) currentViewerMediaIndex = 0;

    var mediaItem = currentHistory.media[currentViewerMediaIndex];
    var container = document.getElementById('mediaViewerContentContainer');
    var infoEl = document.getElementById('mediaViewerInfo');
    if (!container || !infoEl) return;

    container.style.overflow = 'hidden';
    container.innerHTML = `
        <div id="mediaSlideCurrent" style="position: absolute; inset: 0; display: flex; align-items: center; justify-content: center; will-change: transform; transform: translate3d(0, 0, 0);">
            ${buildMediaElementHtml(mediaItem, true)}
        </div>
        <div id="mediaSlideAdjacent" style="position: absolute; inset: 0; display: none; align-items: center; justify-content: center; will-change: transform;"></div>
    `;

    currentSwipeTarget = null;
    infoEl.textContent = `${currentHistory.text} | ${new Date(currentHistory.completedAt).toLocaleString()} (メディア ${currentViewerMediaIndex + 1}/${currentHistory.media.length}, 履歴 ${currentViewerHistoryIndex + 1}/${mediaViewerList.length})`;
}

function prepareAdjacentSlide(direction) {
    var adjEl = document.getElementById('mediaSlideAdjacent');
    if (!adjEl) return null;

    var target = getAdjacentMediaTarget(direction);
    if (!target) {
        currentSwipeTarget = null;
        adjEl.style.display = 'none';
        adjEl.innerHTML = '';
        return null;
    }

    if (!currentSwipeTarget || currentSwipeTarget.direction !== direction) {
        currentSwipeTarget = target;
        adjEl.style.transition = 'none';
        adjEl.innerHTML = buildMediaElementHtml(target.mediaItem, false);
        adjEl.style.display = 'flex';
    }
    return currentSwipeTarget;
}

function setupViewerGestures() {
    var viewer = document.getElementById('fullScreenMediaViewer');
    if (!viewer || viewer.dataset.gestureSetup === 'true') return;
    viewer.dataset.gestureSetup = 'true';

    viewer.addEventListener('touchstart', (e) => {
        if (isAnimatingSlide) return;
        if (e.touches.length === 1) {
            touchStartX = e.touches[0].clientX;
            touchStartY = e.touches[0].clientY;
            isDragging = true;
            dragDirection = null;
            currentSwipeTarget = null;

            var currEl = document.getElementById('mediaSlideCurrent');
            var adjEl = document.getElementById('mediaSlideAdjacent');
            if (currEl) currEl.style.transition = 'none';
            if (adjEl) {
                adjEl.style.transition = 'none';
                adjEl.style.display = 'none';
            }
        }
    }, { passive: true });

    viewer.addEventListener('touchmove', (e) => {
        if (!isDragging || isAnimatingSlide || e.touches.length !== 1) return;
        var currentX = e.touches[0].clientX;
        var currentY = e.touches[0].clientY;
        var deltaX = currentX - touchStartX;
        var deltaY = currentY - touchStartY;

        if (!dragDirection) {
            if (Math.abs(deltaX) > 10 || Math.abs(deltaY) > 10) {
                dragDirection = Math.abs(deltaX) > Math.abs(deltaY) ? 'horizontal' : 'vertical';
            } else {
                return;
            }
        }

        var currEl = document.getElementById('mediaSlideCurrent');
        var adjEl = document.getElementById('mediaSlideAdjacent');
        if (!currEl || !adjEl) return;

        if (dragDirection === 'horizontal') {
            var dir = deltaX < 0 ? 'next' : 'prev';
            var target = prepareAdjacentSlide(dir);
            if (target) {
                currEl.style.transform = `translate3d(${deltaX}px, 0, 0)`;
                var offsetPct = dir === 'next' ? '100%' : '-100%';
                adjEl.style.transform = `translate3d(calc(${offsetPct} + ${deltaX}px), 0, 0)`;
            } else {
                // 端に達している場合は抵抗感をつけて少しだけ動かす
                currEl.style.transform = `translate3d(${deltaX * 0.3}px, 0, 0)`;
            }
        } else if (dragDirection === 'vertical') {
            var vDir = deltaY < 0 ? 'nextHistory' : 'prevHistory';
            var vTarget = prepareAdjacentSlide(vDir);
            if (vTarget) {
                currEl.style.transform = `translate3d(0, ${deltaY}px, 0)`;
                var vOffsetPct = vDir === 'nextHistory' ? '100%' : '-100%';
                adjEl.style.transform = `translate3d(0, calc(${vOffsetPct} + ${deltaY}px), 0)`;
            } else {
                currEl.style.transform = `translate3d(0, ${deltaY * 0.3}px, 0)`;
            }
        }
    }, { passive: true });

    viewer.addEventListener('touchend', (e) => {
        if (!isDragging || isAnimatingSlide) return;
        isDragging = false;

        var currEl = document.getElementById('mediaSlideCurrent');
        var adjEl = document.getElementById('mediaSlideAdjacent');
        if (!currEl) return;

        var deltaX = e.changedTouches[0].clientX - touchStartX;
        var deltaY = e.changedTouches[0].clientY - touchStartY;
        var threshold = 60;
        var transitionStyle = 'transform 0.22s cubic-bezier(0.25, 0.8, 0.25, 1)';

        if (dragDirection === 'horizontal' && Math.abs(deltaX) > threshold && currentSwipeTarget) {
            isAnimatingSlide = true;
            currEl.style.transition = transitionStyle;
            if (adjEl) adjEl.style.transition = transitionStyle;

            if (currentSwipeTarget.direction === 'next') {
                currEl.style.transform = 'translate3d(-100%, 0, 0)';
                if (adjEl) adjEl.style.transform = 'translate3d(0, 0, 0)';
                setTimeout(() => {
                    currentViewerMediaIndex++;
                    isAnimatingSlide = false;
                    renderCurrentViewerMedia();
                }, 220);
                return;
            } else if (currentSwipeTarget.direction === 'prev') {
                currEl.style.transform = 'translate3d(100%, 0, 0)';
                if (adjEl) adjEl.style.transform = 'translate3d(0, 0, 0)';
                setTimeout(() => {
                    currentViewerMediaIndex--;
                    isAnimatingSlide = false;
                    renderCurrentViewerMedia();
                }, 220);
                return;
            }
        } else if (dragDirection === 'vertical' && Math.abs(deltaY) > threshold && currentSwipeTarget) {
            isAnimatingSlide = true;
            currEl.style.transition = transitionStyle;
            if (adjEl) adjEl.style.transition = transitionStyle;

            if (currentSwipeTarget.direction === 'nextHistory') {
                currEl.style.transform = 'translate3d(0, -100%, 0)';
                if (adjEl) adjEl.style.transform = 'translate3d(0, 0, 0)';
                setTimeout(() => {
                    currentViewerHistoryIndex++;
                    currentViewerMediaIndex = 0;
                    isAnimatingSlide = false;
                    renderCurrentViewerMedia();
                }, 220);
                return;
            } else if (currentSwipeTarget.direction === 'prevHistory') {
                currEl.style.transform = 'translate3d(0, 100%, 0)';
                if (adjEl) adjEl.style.transform = 'translate3d(0, 0, 0)';
                setTimeout(() => {
                    currentViewerHistoryIndex--;
                    currentViewerMediaIndex = 0;
                    isAnimatingSlide = false;
                    renderCurrentViewerMedia();
                }, 220);
                return;
            }
        }

        // しきい値未満または端の場合は元の位置へ戻す
        isAnimatingSlide = true;
        currEl.style.transition = transitionStyle;
        currEl.style.transform = 'translate3d(0, 0, 0)';
        if (adjEl && currentSwipeTarget) {
            adjEl.style.transition = transitionStyle;
            if (currentSwipeTarget.direction === 'next') adjEl.style.transform = 'translate3d(100%, 0, 0)';
            else if (currentSwipeTarget.direction === 'prev') adjEl.style.transform = 'translate3d(-100%, 0, 0)';
            else if (currentSwipeTarget.direction === 'nextHistory') adjEl.style.transform = 'translate3d(0, 100%, 0)';
            else if (currentSwipeTarget.direction === 'prevHistory') adjEl.style.transform = 'translate3d(0, -100%, 0)';
        }
        setTimeout(() => {
            if (adjEl) {
                adjEl.style.display = 'none';
                adjEl.innerHTML = '';
            }
            currentSwipeTarget = null;
            isAnimatingSlide = false;
        }, 220);
    }, { passive: true });
}

function openMediaAttachmentModalForTaskId(taskId, autoCapture) {
    console.log("[CAM_FLOW] openMediaAttachmentModalForTaskId start: taskId=" + taskId + " (" + typeof taskId + "), autoCapture=" + autoCapture + ", tasksLen=" + (typeof tasks !== 'undefined' && tasks ? tasks.length : -1));
    if (typeof tasks === 'undefined' || !tasks) return;
    var numericId = Number(taskId);
    var task = tasks.find(function(t) { return t.id === taskId || t.id === numericId; });
    console.log("[CAM_FLOW] found task=" + (task ? JSON.stringify({ id: task.id, text: task.text, attachMediaOnCheck: task.attachMediaOnCheck }) : "null"));
    if (task) {
        openMediaAttachmentModal(task, !!autoCapture);
    }
}
window.openMediaAttachmentModalForTaskId = openMediaAttachmentModalForTaskId;

window.showModal = showModal;
window.closeModal = closeModal;
window.switchToViewMode = switchToViewMode;
window.switchToEditMode = switchToEditMode;
window.openTaskModal = openTaskModal;
window.closeTaskModal = closeTaskModal;
window.updateTaskModalVisibility = updateTaskModalVisibility;
window.toggleTimerInput = toggleTimerInput;
window.requestDurationPicker = requestDurationPicker;
window.onDurationPickerDismissed = onDurationPickerDismissed;
window.onDurationSelected = onDurationSelected;
window.requestPeriodPicker = requestPeriodPicker;
window.onPeriodPickerDismissed = onPeriodPickerDismissed;
window.onPeriodSelected = onPeriodSelected;
window.onDurationPickerDismissed = onDurationPickerDismissed;
window.onDurationSelected = onDurationSelected;
window.updateMelodyData = updateMelodyData;
window.startMelodyTest = startMelodyTest;

let currentManualResetParts = { y: "0", m: "0", w: "0", d: "0", h: "0", min: "0", s: "0" };
let isManualResetPickerRequested = false;

function requestManualResetPicker() {
    if (isManualResetPickerRequested) return;
    isManualResetPickerRequested = true;
    const p = currentManualResetParts || { y: "0", m: "0", w: "0", d: "0", h: "0", min: "0", s: "0" };
    if (typeof Android !== 'undefined' && Android.showManualResetPicker) {
        Android.showManualResetPicker(p.y, p.m, p.w, p.d, p.h, p.min, p.s);
    } else {
        const y = prompt("年", p.y === "0" ? "" : p.y);
        const m = prompt("月", p.m === "0" ? "" : p.m);
        const w = prompt("週", p.w === "0" ? "" : p.w);
        const d = prompt("日", p.d === "0" ? "" : p.d);
        const h = prompt("時", p.h === "0" ? "" : p.h);
        const min = prompt("分", p.min === "0" ? "" : p.min);
        const s = prompt("秒", p.s === "0" ? "" : p.s);
        if (y !== null && m !== null && w !== null && d !== null && h !== null && min !== null && s !== null) {
            onManualResetSelected(y, m, w, d, h, min, s);
        }
        onManualResetPickerDismissed();
    }
}
window.requestManualResetPicker = requestManualResetPicker;

function onManualResetPickerDismissed() { isManualResetPickerRequested = false; }
window.onManualResetPickerDismissed = onManualResetPickerDismissed;

function onManualResetSelected(y, m, w, d, h, min, s) {
    currentManualResetParts = {
        y: (y || "0").toString(),
        m: (m || "0").toString(),
        w: (w || "0").toString(),
        d: (d || "0").toString(),
        h: (h || "0").toString(),
        min: (min || "0").toString(),
        s: (s || "0").toString()
    };
    updateManualResetButtonText();
}
window.onManualResetSelected = onManualResetSelected;

function updateManualResetButtonText() {
    const btn = document.getElementById('manualResetPeriodBtn');
    if (!btn) return;
    let text = "";
    const y = parseInt(currentManualResetParts.y) || 0;
    const m = parseInt(currentManualResetParts.m) || 0;
    const w = parseInt(currentManualResetParts.w) || 0;
    const d = parseInt(currentManualResetParts.d) || 0;
    const hr = parseInt(currentManualResetParts.h) || 0;
    const min = parseInt(currentManualResetParts.min) || 0;
    const sec = parseInt(currentManualResetParts.s) || 0;

    if (y > 0) text += y + getTranslation('unit_year');
    if (m > 0) text += m + getTranslation('unit_month');
    if (w > 0) text += w + getTranslation('unit_week');
    if (d > 0) text += d + getTranslation('unit_day');
    if (hr > 0) text += hr + getTranslation('unit_hour');
    if (min > 0) text += min + getTranslation('unit_min');
    if (sec > 0) text += sec + getTranslation('unit_sec');

    if (!text) text = getTranslation('btn_set_period');
    btn.textContent = text;
}
window.updateManualResetButtonText = updateManualResetButtonText;

let currentManualMelodySettings = {
    melody: 'default',
    melodyMode: 'count',
    melodyCount: '1',
    audioAttribute: 'default'
};
let isMelodySettingsPickerRequested = false;

function requestMelodySettingsDialog() {
    if (isMelodySettingsPickerRequested) return;
    isMelodySettingsPickerRequested = true;
    const s = currentManualMelodySettings || { melody: 'default', melodyMode: 'count', melodyCount: '1', audioAttribute: 'default' };
    if (typeof Android !== 'undefined' && Android.showMelodySettingsDialog) {
        Android.showMelodySettingsDialog(s.melody, s.melodyMode, String(s.melodyCount), s.audioAttribute);
    } else {
        const melody = prompt("メロディ (default, alarm, chime, none)", s.melody) || 'default';
        const mode = prompt("再生方法 (count, time)", s.melodyMode) || 'count';
        const count = prompt("再生回数", s.melodyCount) || '1';
        const attr = prompt("オーディオ属性 (default, alarm, notification, media)", s.audioAttribute) || 'default';
        onMelodySettingsSelected(melody, mode, count, attr);
        onMelodySettingsPickerDismissed();
    }
}
window.requestMelodySettingsDialog = requestMelodySettingsDialog;

function onMelodySettingsPickerDismissed() { isMelodySettingsPickerRequested = false; }
window.onMelodySettingsPickerDismissed = onMelodySettingsPickerDismissed;

function onMelodySettingsSelected(melody, melodyMode, melodyCount, audioAttribute) {
    currentManualMelodySettings = {
        melody: melody || 'default',
        melodyMode: melodyMode || 'count',
        melodyCount: melodyCount || '1',
        audioAttribute: audioAttribute || 'default'
    };
    updateMelodySettingsButtonText();
}
window.onMelodySettingsSelected = onMelodySettingsSelected;

function onTestMelodyClicked(melody, melodyMode, melodyCount, audioAttribute) {
    if (typeof startMelodyTest === 'function') {
        const count = parseInt(melodyCount) || 1;
        const durParts = (typeof currentMelodyDuration !== 'undefined' && currentMelodyDuration) ? currentMelodyDuration : { h: "0", m: "0", s: "10" };
        const durSec = (parseInt(durParts.h) || 0) * 3600 + (parseInt(durParts.m) || 0) * 60 + (parseInt(durParts.s) || 0);
        startMelodyTest(melody, 'main', melodyMode === 'time', melodyMode, count, durSec > 0 ? durSec : 10);
    }
}
window.onTestMelodyClicked = onTestMelodyClicked;

function updateMelodySettingsButtonText() {
    const btn = document.getElementById('melodySettingsBtn');
    if (!btn) return;
    const s = currentManualMelodySettings;
    let melodyLabel = s.melody;
    if (s.melody === 'none') melodyLabel = getTranslation('melody_none');
    else if (s.melody === 'default') melodyLabel = getTranslation('melody_default');
    else if (s.melody === 'alarm') melodyLabel = getTranslation('melody_alarm');
    else if (s.melody === 'chime') melodyLabel = getTranslation('melody_chime');

    btn.textContent = melodyLabel + " (" + (s.melodyMode === 'count' ? (s.melodyCount + getTranslation('unit_times')) : getTranslation('melody_mode_time')) + ")";
}
window.updateMelodySettingsButtonText = updateMelodySettingsButtonText;
