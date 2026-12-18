const urlParams = new URLSearchParams(window.location.search);
const mode = urlParams.get('mode') || 'manager';
window.urlParams = urlParams;
window.mode = mode;
let currentLang = 'ja';
window.currentLang = currentLang;

// デバッグモード用エラーキャッチ
function checkNativeError() {
    if (localStorage.getItem('debugMode') !== 'true') return;
    if (typeof Android !== 'undefined' && typeof Android.getLastNativeError === 'function') {
        const err = Android.getLastNativeError();
        if (err && err.trim().length > 0) {
            showDebugErrorOverlay(err, 'Android Native', 0, 0, true);
        }
    }
}

function showDebugErrorOverlay(errorMsg, source, lineno, colno, isNative = false, stackTrace = '') {
    if (localStorage.getItem('debugMode') !== 'true') return;

    let details = "";
    if (isNative) {
        details = errorMsg;
    } else {
        details = `Message: ${errorMsg}\nSource: ${source || 'Unknown'}\nLine: ${lineno || '?'}, Col: ${colno || '?'}\nTime: ${new Date().toLocaleTimeString()}`;
        if (stackTrace) {
            details += `\n\nStack Trace:\n${stackTrace}`;
        }
    }

    if (mode === 'floating' || urlParams.get('mode') === 'floating') {
        if (typeof Android !== 'undefined' && typeof Android.showErrorDialog === 'function') {
            Android.showErrorDialog(details);
            return;
        }
    }

    // 既存のオーバーレイがあれば削除
    const existing = document.getElementById('debugErrorOverlay');
    if (existing) existing.remove();

    const titleText = isNative ? '⚠️ Android Native Error (Debug Mode)' : '⚠️ WebView Error (Debug Mode)';

    const overlay = document.createElement('div');
    overlay.id = 'debugErrorOverlay';
    overlay.style.cssText = 'position:fixed; top:0; left:0; width:100%; height:100%; background:rgba(0,0,0,0.85); z-index:99999; display:flex; flex-direction:column; align-items:center; justify-content:center; padding:20px; box-sizing:border-box; font-family:monospace;';

    overlay.innerHTML = `
        <div style="background:#fff; color:#333; width:100%; max-width:500px; border-radius:8px; padding:20px; box-sizing:border-box; display:flex; flex-direction:column; max-height:80vh;">
            <div style="font-weight:bold; color:#dc3545; font-size:16px; margin-bottom:12px; display:flex; align-items:center; gap:8px;">
                <span>${titleText}</span>
            </div>
            <textarea id="debugErrorText" readonly style="flex-grow:1; width:100%; height:220px; padding:10px; border:1px solid #ddd; border-radius:4px; font-family:monospace; font-size:12px; background:#f8f9fa; resize:none; box-sizing:border-box; margin-bottom:16px;">${details}</textarea>
            <div style="display:flex; gap:8px; justify-content:flex-end;">
                <button id="debugCopyBtn" class="btn btn-primary" style="padding:8px 16px; font-size:14px; background:#007bff; color:white; border:none; border-radius:4px; cursor:pointer;" data-i18n="btn_copy_error">エラーをコピー</button>
                <button id="debugCloseBtn" class="btn btn-secondary" style="padding:8px 16px; font-size:14px; background:#6c757d; color:white; border:none; border-radius:4px; cursor:pointer;" data-i18n="btn_close">閉じる</button>
            </div>
        </div>
    `;

    document.body.appendChild(overlay);

    const copyBtn = overlay.querySelector('#debugCopyBtn');
    if (copyBtn) {
        copyBtn.textContent = typeof getTranslation === 'function' ? getTranslation('btn_copy_error') : 'Copy Error';
        copyBtn.onclick = function() {
            const ta = overlay.querySelector('#debugErrorText');
            ta.select();
            try {
                if (navigator.clipboard && navigator.clipboard.writeText) {
                    navigator.clipboard.writeText(ta.value).then(() => {
                        alert(typeof getTranslation === 'function' ? getTranslation('msg_error_copied') : 'Error copied to clipboard');
                    }).catch(() => {
                        document.execCommand('copy');
                        alert(typeof getTranslation === 'function' ? getTranslation('msg_error_copied') : 'Error copied to clipboard');
                    });
                } else {
                    document.execCommand('copy');
                    alert(typeof getTranslation === 'function' ? getTranslation('msg_error_copied') : 'Error copied to clipboard');
                }
            } catch (e) {
                document.execCommand('copy');
                alert(typeof getTranslation === 'function' ? getTranslation('msg_error_copied') : 'Error copied to clipboard');
            }
        };
    }

    const closeBtn = overlay.querySelector('#debugCloseBtn');
    if (closeBtn) {
        closeBtn.textContent = typeof getTranslation === 'function' ? getTranslation('btn_close') : 'Close';
        closeBtn.onclick = function() {
            overlay.remove();
            if (isNative && typeof Android !== 'undefined' && typeof Android.clearLastNativeError === 'function') {
                Android.clearLastNativeError();
            }
        };
    }
}

window.onerror = function(msg, source, lineno, colno, error) {
    let stack = (error && error.stack) ? error.stack : '';
    if (!stack) {
        try {
            throw new Error(msg);
        } catch (e) {
            stack = e.stack || '';
        }
    }
    let line = lineno;
    let col = colno;
    if ((!line || line === 0 || line === '?') && stack) {
        const match = stack.match(/:(\d+):(\d+)/);
        if (match) {
            line = match[1];
            col = match[2];
        }
    }
    showDebugErrorOverlay(msg, source, line || '?', col || '?', false, stack);
    return false;
};

window.addEventListener('unhandledrejection', function(event) {
    const reason = event.reason;
    const msg = reason ? (reason.message || reason.toString()) : 'Unhandled Promise Rejection';
    let stack = (reason && reason.stack) ? reason.stack : '';
    if (!stack && reason instanceof Error) {
        stack = reason.stack || '';
    }
    if (!stack) {
        try {
            throw new Error(msg);
        } catch (e) {
            stack = e.stack || '';
        }
    }
    let line = 0;
    let col = 0;
    const match = stack.match(/:(\d+):(\d+)/);
    if (match) {
        line = match[1];
        col = match[2];
    }
    showDebugErrorOverlay(msg, 'Promise', line || '?', col || '?', false, stack);
});

function getTranslation(key, ...args) {
    let text = (translations[currentLang] && translations[currentLang][key]) || translations['en'][key] || key;
    args.forEach((arg, i) => {
        text = text.replace(`{${i}}`, arg);
    });
    return text;
}
window.getTranslation = getTranslation;

function getEffectiveAudioAttribute(task) {
    const applyMode = localStorage.getItem('melodyAudioApplyMode') || 'global';
    const globalAttr = localStorage.getItem('melodyAudioAttribute') || 'alarm';
    if (applyMode === 'per_task') {
        const attr = task ? task.audioAttribute : null;
        if (attr && attr !== 'default') {
            return attr;
        }
        return globalAttr;
    } else {
        return globalAttr;
    }
}
window.getEffectiveAudioAttribute = getEffectiveAudioAttribute;

window.activeHideTimeouts = window.activeHideTimeouts || {};

function scheduleTaskRenderDelay(task, newState) {
    if (window.activeHideTimeouts[task.id]) {
        clearTimeout(window.activeHideTimeouts[task.id]);
        delete window.activeHideTimeouts[task.id];

        if (task.completed === task.initialCompletedBeforeDelay) {
            delete task.justCompletedUntil;
            delete task.justUncompletedUntil;
            return;
        }
    } else {
        task.initialCompletedBeforeDelay = !newState;
    }

    if (task.completed === task.initialCompletedBeforeDelay) {
        delete task.justCompletedUntil;
        delete task.justUncompletedUntil;
        return;
    }

    window.activeHideTimeouts[task.id] = setTimeout(() => {
        delete window.activeHideTimeouts[task.id];
        delete task.justCompletedUntil;
        delete task.justUncompletedUntil;
        if (typeof render === 'function') render();
    }, checkedHideDelay * 1000);
}
window.scheduleTaskRenderDelay = scheduleTaskRenderDelay;

function checkMelodyStatus() {
    if (typeof Android !== 'undefined' && typeof Android.isMelodyPlaying === 'function') {
        const playing = Android.isMelodyPlaying();
        if (typeof isMelodyTesting !== 'undefined' && isMelodyTesting && !playing) {
            if (typeof stopMelodyTest === 'function') {
                stopMelodyTest();
            }
        }
        const isLooping = (typeof Android.isMelodyLooping === 'function') ? Android.isMelodyLooping() : false;
        const canSnooze = (typeof Android.canSnoozeMelody === 'function') ? Android.canSnoozeMelody() : (isLooping || playing);
        const snoozeDuration = localStorage.getItem('snoozeDuration') || '5';

        const expandOnMelody = localStorage.getItem('expandOnMelody') === 'true';
        if (playing && expandOnMelody && typeof isFloatingExpanded !== 'undefined' && !isFloatingExpanded && typeof toggleFloatingExpand === 'function') {
            toggleFloatingExpand(true);
        }

        let posStr = "";
        if (playing && typeof Android.getCurrentPosition === 'function' && typeof Android.getDuration === 'function') {
            const pos = Android.getCurrentPosition();
            const dur = Android.getDuration();
            if (dur > 0) {
                const formatTime = (ms) => {
                    const sec = Math.floor(ms / 1000);
                    const m = Math.floor(sec / 60);
                    const s = sec % 60;
                    return m + ":" + (s < 10 ? "0" : "") + s;
                };
                posStr = ` (${formatTime(pos)} / ${formatTime(dur)})`;
            }
        }

        const banner = document.getElementById('melodyPlayingBanner');
        const fBanner = document.getElementById('floatingMelodyBanner');
        if (banner) {
            banner.style.display = playing ? 'flex' : 'none';
            if (playing && typeof getTranslation === 'function') {
                const msgSpan = banner.querySelector('span > span');
                if (msgSpan) msgSpan.textContent = getTranslation('msg_melody_playing') + posStr;
                const stopBtn = banner.querySelector('button:last-child');
                if (stopBtn) stopBtn.textContent = getTranslation('btn_stop');
                const snoozeBtn = document.getElementById('snoozeMelodyBtn');
                if (snoozeBtn) {
                    snoozeBtn.style.display = canSnooze ? 'inline-block' : 'none';
                    snoozeBtn.textContent = getTranslation('btn_snooze', snoozeDuration);
                }
            }
        }
        if (fBanner) {
            fBanner.style.display = playing ? 'flex' : 'none';
            if (playing && typeof getTranslation === 'function') {
                const fMsgSpan = fBanner.querySelector('span > span');
                if (fMsgSpan) fMsgSpan.textContent = getTranslation('msg_melody_playing') + posStr;
                const fStopBtn = fBanner.querySelector('button:last-child');
                if (fStopBtn) fStopBtn.textContent = getTranslation('btn_stop');
                const fSnoozeBtn = document.getElementById('floatingSnoozeMelodyBtn');
                if (fSnoozeBtn) {
                    fSnoozeBtn.style.display = canSnooze ? 'inline-block' : 'none';
                    fSnoozeBtn.textContent = getTranslation('btn_snooze', snoozeDuration);
                }
            }
        }
    }
}
window.checkMelodyStatus = checkMelodyStatus;
setInterval(checkMelodyStatus, 1000);
setInterval(checkNativeError, 2000);

function stopMelodyFromBanner() {
    if (typeof Android !== 'undefined' && typeof Android.stopMelody === 'function') {
        Android.stopMelody();
    }
    checkMelodyStatus();
}
window.stopMelodyFromBanner = stopMelodyFromBanner;

function snoozeMelodyFromBanner() {
    if (typeof Android !== 'undefined' && typeof Android.snoozeMelody === 'function') {
        Android.snoozeMelody();
    }
    checkMelodyStatus();
}
window.snoozeMelodyFromBanner = snoozeMelodyFromBanner;

function initHistorySettingsDefaults() {
    const keys = ['history_setting_coin', 'history_setting_repeat', 'history_setting_notification', 'history_setting_snooze', 'history_setting_stop'];
    keys.forEach(k => {
        const val = localStorage.getItem(k);
        if (!val || val === 'true' || val === 'false') {
            localStorage.setItem(k, 'show');
            if (typeof Android !== 'undefined' && Android.setHistorySetting) {
                Android.setHistorySetting(k, 'show');
            }
        }
    });
}
window.initHistorySettingsDefaults = initHistorySettingsDefaults;

function getHistorySettingMode(key) {
    if (typeof getHistorySettingValue === 'function') {
        return getHistorySettingValue(key);
    }
    const val = localStorage.getItem(key);
    if (val === 'hide') return 'hide';
    if (val === 'delete') return 'delete';
    return 'show';
}
window.getHistorySettingMode = getHistorySettingMode;

function shouldShowHistoryItem(h) {
    const type = h.type || '';
    const eventName = h.eventName || '';

    if (type.includes('coin') || eventName.includes('コイン')) {
        return getHistorySettingMode('history_setting_coin') === 'show';
    }
    if (type === 'reminder' || type === 'repeat' || eventName.includes('リピート')) {
        return getHistorySettingMode('history_setting_repeat') === 'show';
    }
    if (type === 'timer_expired' || eventName.includes('通知')) {
        return getHistorySettingMode('history_setting_notification') === 'show';
    }
    if (type === 'snooze' || eventName.includes('スヌーズ')) {
        return getHistorySettingMode('history_setting_snooze') === 'show';
    }
    if (type === 'stop' || eventName.includes('ストップ')) {
        return getHistorySettingMode('history_setting_stop') === 'show';
    }
    return true;
}
window.shouldShowHistoryItem = shouldShowHistoryItem;

function shouldRecordHistory(type) {
    let key = 'history_setting_coin';
    if (type === 'repeat' || type === 'reminder') key = 'history_setting_repeat';
    if (type === 'notification' || type === 'timer_expired') key = 'history_setting_notification';
    if (type === 'snooze') key = 'history_setting_snooze';
    if (type === 'stop') key = 'history_setting_stop';
    return getHistorySettingMode(key) !== 'delete';
}
window.shouldRecordHistory = shouldRecordHistory;

function updateLanguagePreference() {
    const select = document.getElementById('languageSelect');
    const lang = select.value;
    localStorage.setItem('appLanguage', lang);
    applyLanguage();
    if (typeof Android !== 'undefined' && Android.setAppLanguage) {
        Android.setAppLanguage(lang);
    }
}
window.updateLanguagePreference = updateLanguagePreference;

function setLanguageInitial(lang) {
    localStorage.setItem('appLanguage', lang);
    applyLanguage();
    if (typeof Android !== 'undefined' && Android.setAppLanguage) {
        Android.setAppLanguage(lang);
    }
    const modal = document.getElementById('languageModal');
    if (modal) modal.style.display = 'none';
}
window.setLanguageInitial = setLanguageInitial;

function applyLanguage() {
    const savedLang = localStorage.getItem('appLanguage') || 'system';
    if (savedLang === 'system') {
        const sysLang = (typeof Android !== 'undefined' && Android.getSystemLanguage) ? Android.getSystemLanguage() : navigator.language;
        currentLang = sysLang.startsWith('ja') ? 'ja' : 'en';
    } else {
        currentLang = savedLang;
    }
    window.currentLang = currentLang;

    const select = document.getElementById('languageSelect');
    if (select) select.value = savedLang;

    // Translate static elements
    document.querySelectorAll('[data-i18n]').forEach(el => {
        const key = el.getAttribute('data-i18n');
        el.textContent = getTranslation(key);
    });

    // Translate placeholders
    document.querySelectorAll('[data-i18n-placeholder]').forEach(el => {
        const key = el.getAttribute('data-i18n-placeholder');
        el.placeholder = getTranslation(key);
    });

    if (typeof render === 'function') {
        render();
    }
}
window.applyLanguage = applyLanguage;

let isTaskLimitUnlocked = false;
let isPremium = false;
window.isTaskLimitUnlocked = isTaskLimitUnlocked;
window.isPremium = isPremium;

function checkTaskLimitUnlocked() {
    if (typeof Android !== 'undefined') {
        if (Android.isTaskLimitUnlocked) isTaskLimitUnlocked = Android.isTaskLimitUnlocked();
        if (Android.isPremium) isPremium = Android.isPremium();
    }
    window.isTaskLimitUnlocked = isTaskLimitUnlocked;
    window.isPremium = isPremium;
}
window.checkTaskLimitUnlocked = checkTaskLimitUnlocked;

let tasks = JSON.parse(localStorage.getItem('tasks') || '[]');
let history = JSON.parse(localStorage.getItem('taskHistory') || '[]');
let calendarMark = localStorage.getItem('calendarMark') || '⭕';
let bgThresholds = JSON.parse(localStorage.getItem('bgThresholds') || '[]');
window.tasks = tasks;
window.history = history;
window.calendarMark = calendarMark;
window.bgThresholds = bgThresholds;

if (bgThresholds.length === 0 && localStorage.getItem('bgThresholds') === null) {
    bgThresholds = [
        { threshold: 3600, bgColor: '#ffff00', textColor: '#000000' }, // 60分以下 -> 黄
        { threshold: 600, bgColor: '#ffc0cb', textColor: '#d9534f' }   // 10分以下 -> ピンク
    ];
    localStorage.setItem('bgThresholds', JSON.stringify(bgThresholds));
    window.bgThresholds = bgThresholds;
}

let showAllInFloating = localStorage.getItem('showAllInFloating') === 'true';
let displayTaskCount = parseInt(localStorage.getItem('displayTaskCount') || '3');
let scrollTaskCount = parseInt(localStorage.getItem('scrollTaskCount') || '1');
let checkedHideDelay = parseInt(localStorage.getItem('checkedHideDelay') || '2');
let taskTypeFilter = localStorage.getItem('taskTypeFilter') || 'all'; // 'all', 'task', 'timer'
let timerDisplayMode = 'countdown'; // 'countdown' or 'endtime'
window.showAllInFloating = showAllInFloating;
window.displayTaskCount = displayTaskCount;
window.scrollTaskCount = scrollTaskCount;
window.checkedHideDelay = checkedHideDelay;
window.taskTypeFilter = taskTypeFilter;
window.timerDisplayMode = timerDisplayMode;

function toggleTimerDisplayMode() {
    timerDisplayMode = (timerDisplayMode === 'countdown') ? 'endtime' : 'countdown';
    window.timerDisplayMode = timerDisplayMode;
    if (typeof render === 'function') render();
}
window.toggleTimerDisplayMode = toggleTimerDisplayMode;

function saveTasks() {
    localStorage.setItem('tasks', JSON.stringify(tasks));
    localStorage.setItem('taskHistory', JSON.stringify(history));
    if (typeof render === 'function') render();
    if (typeof Android !== 'undefined' && Android.onDataChanged) {
        Android.onDataChanged();
    }
}
window.saveTasks = saveTasks;

function refreshData() {
    tasks = JSON.parse(localStorage.getItem('tasks') || '[]');
    history = JSON.parse(localStorage.getItem('taskHistory') || '[]');
    if (typeof checkDailyReset === 'function') checkDailyReset();
    displayTaskCount = parseInt(localStorage.getItem('displayTaskCount') || '3');
    scrollTaskCount = parseInt(localStorage.getItem('scrollTaskCount') || '1');
    taskTypeFilter = localStorage.getItem('taskTypeFilter') || 'all';
    window.tasks = tasks;
    window.history = history;
    window.displayTaskCount = displayTaskCount;
    window.scrollTaskCount = scrollTaskCount;
    window.taskTypeFilter = taskTypeFilter;

    if (typeof window.renderHistory === 'function' && document.getElementById('history-content') && document.getElementById('history-content').style.display === 'block') {
        window.renderHistory();
    }

    checkTaskLimitUnlocked();

    if (typeof updateBatteryStatus === 'function') updateBatteryStatus();
    if (typeof updateAlarmStatus === 'function') updateAlarmStatus();
    if (typeof updateNotificationStatus === 'function') updateNotificationStatus();
    if (typeof updateOverlayStatus === 'function') updateOverlayStatus();
    if (typeof render === 'function') render();
}
window.refreshData = refreshData;

function getTaskDaysText(task) {
    if (!task.selectedDays || task.selectedDays.length === 0) return '';
    const daysMap = ['sun', 'mon', 'tue', 'wed', 'thu', 'fri', 'sat'];
    return task.selectedDays.map(d => getTranslation('calendar_' + daysMap[d])).join(', ');
}
window.getTaskDaysText = getTaskDaysText;

function getTaskTimerInfo(t) {
    if (t.targetTime) return '⏰ ' + t.targetTime;
    if (t.durationMs) return '⏳ ' + getTotalTimeText(t);
    return '';
}
window.getTaskTimerInfo = getTaskTimerInfo;

function formatDurationMs(ms) {
    if (ms <= 0) return `0${getTranslation('unit_sec')}`;
    const totalSecs = Math.floor(ms / 1000);
    const totalMins = Math.floor(totalSecs / 60);
    const totalHours = totalMins / 60;
    const totalDays = totalHours / 24;

    if (totalDays >= 365) {
        const years = totalDays / 365;
        return `${years.toFixed(1)}${getTranslation('unit_year')}`.replace('.0', '');
    }
    if (totalDays >= 30) {
        const months = totalDays / 30;
        return `${months.toFixed(1)}${getTranslation('unit_month')}`.replace('.0', '');
    }
    if (totalDays >= 7) {
        const weeks = totalDays / 7;
        return `${weeks.toFixed(1)}${getTranslation('unit_week')}`.replace('.0', '');
    }
    if (totalDays >= 1) {
        return `${totalDays.toFixed(1)}${getTranslation('unit_day')}`.replace('.0', '');
    }
    if (totalHours >= 1) {
        return `${totalHours.toFixed(1)}${getTranslation('unit_hour')}`.replace('.0', '');
    }
    if (totalMins >= 1) {
        return `${totalMins}${getTranslation('unit_min')}`;
    }
    return `${totalSecs}${getTranslation('unit_sec')}`;
}
window.formatDurationMs = formatDurationMs;

function getTotalTimeText(t) {
    if (!t.durationMs) return '';
    return formatDurationMs(t.durationMs);
}
window.getTotalTimeText = getTotalTimeText;

function getRemainingTimeText(t, format) {
    if (!t.durationMs) return '';
    const remaining = (t.startTime + t.durationMs) - Date.now();
    const fmt = format || (typeof localStorage !== 'undefined' ? localStorage.getItem('collapsedTimerFormat') : null) || 'default';

    if (remaining <= 0) {
        if (fmt === 'colon') return '0:00';
        if (fmt === 'unit') return '0s';
        return `0${getTranslation('unit_sec')}`;
    }

    if (fmt === 'unit') {
        const totalSecs = Math.floor(remaining / 1000);
        const hours = Math.floor(totalSecs / 3600);
        if (hours >= 24) {
            return formatDurationMs(remaining);
        }
        const mins = Math.floor((totalSecs % 3600) / 60);
        const secs = totalSecs % 60;
        if (hours >= 1) {
            return `${hours}h${String(mins).padStart(2, '0')}`;
        }
        if (mins >= 1) {
            return `${mins}m${String(secs).padStart(2, '0')}`;
        }
        return `${secs}s`;
    }

    if (fmt === 'colon') {
        const totalSecs = Math.floor(remaining / 1000);
        const hours = Math.floor(totalSecs / 3600);
        if (hours >= 24) {
            return formatDurationMs(remaining);
        }
        const mins = Math.floor((totalSecs % 3600) / 60);
        const secs = totalSecs % 60;
        const mm = String(mins).padStart(2, '0');
        const ss = String(secs).padStart(2, '0');
        if (hours >= 1) {
            return `${hours}:${mm}:${ss}`;
        }
        return `${mins}:${ss}`;
    }

    return formatDurationMs(remaining);
}
window.getRemainingTimeText = getRemainingTimeText;

function getRemainingTimeTextDetailed(t) {
    if (!t.durationMs) return '';
    const remaining = (t.startTime + t.durationMs) - Date.now();
    if (remaining <= 0) return `0${getTranslation('unit_sec')}`;
    return formatDurationMs(remaining);
}
window.getRemainingTimeTextDetailed = getRemainingTimeTextDetailed;

function getEndTimeText(t) {
    if (!t.startTime || !t.durationMs) return '';
    const endTime = new Date(t.startTime + t.durationMs);
    const now = Date.now();
    const remaining = endTime.getTime() - now;
    const oneDayMs = 24 * 60 * 60 * 1000;

    const suffix = currentLang === 'ja' ? '終了' : 'End';

    if (remaining >= oneDayMs) {
        const yyyy = endTime.getFullYear();
        const mm = String(endTime.getMonth() + 1).padStart(2, '0');
        const dd = String(endTime.getDate()).padStart(2, '0');
        return `${yyyy}/${mm}/${dd} ${suffix}`;
    }

    const hh = String(endTime.getHours()).padStart(2, '0');
    const mmMin = String(endTime.getMinutes()).padStart(2, '0');
    const ss = String(endTime.getSeconds()).padStart(2, '0');
    return `${hh}:${mmMin}:${ss} ${suffix}`;
}
window.getEndTimeText = getEndTimeText;

function isPendingForDisplay(t) {
    const now = Date.now();
    const justCompleted = t.justCompletedUntil && now < t.justCompletedUntil;
    const justUncompleted = t.justUncompletedUntil && now < t.justUncompletedUntil;
    if (t.completed) return justCompleted;
    return !justUncompleted;
}
window.isPendingForDisplay = isPendingForDisplay;

function formatLocalDateTime(date) {
    const d = new Date(date);
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    const h = String(d.getHours()).padStart(2, '0');
    const min = String(d.getMinutes()).padStart(2, '0');
    return `${y}-${m}-${day}T${h}:${min}`;
}
window.formatLocalDateTime = formatLocalDateTime;

function calculateDurationCycle(refDateStr, durationMs, targetNow) {
    if (!refDateStr || !durationMs || durationMs <= 0) return null;
    let curStart = new Date(refDateStr).getTime();
    if (isNaN(curStart)) return null;

    const refNow = targetNow ? new Date(targetNow) : Date.now();

    while (curStart + durationMs <= refNow) {
        curStart += durationMs;
    }

    return {
        startTime: curStart,
        durationMs: durationMs
    };
}
window.calculateDurationCycle = calculateDurationCycle;

/**
 * 基準日(refDateStr)と期間(periodParts)から、現在日時に適したサイクルの開始時刻(startTime)と期間(durationMs)を計算する
 */
function calculatePeriodCycle(refDateStr, periodParts, targetNow) {
    if (!refDateStr || !periodParts) return null;
    const y = parseInt(periodParts.y) || 0;
    const m = parseInt(periodParts.m) || 0;
    const w = parseInt(periodParts.w) || 0;
    const d = parseInt(periodParts.d) || 0;

    if (y <= 0 && m <= 0 && w <= 0 && d <= 0) return null;

    let curStart = new Date(refDateStr + 'T00:00:00');
    if (isNaN(curStart.getTime())) {
        curStart = new Date(refDateStr);
    }
    if (isNaN(curStart.getTime())) return null;

    const refNow = targetNow ? new Date(targetNow) : new Date();

    function addPeriodStep(date) {
        const next = new Date(date.getTime());
        if (y > 0) next.setFullYear(next.getFullYear() + y);
        if (m > 0) next.setMonth(next.getMonth() + m);
        if (w > 0) next.setDate(next.getDate() + w * 7);
        if (d > 0) next.setDate(next.getDate() + d);
        return next;
    }

    let curEnd = addPeriodStep(curStart);
    if (curEnd.getTime() <= curStart.getTime()) return null;

    while (curEnd.getTime() <= refNow.getTime()) {
        curStart = curEnd;
        curEnd = addPeriodStep(curStart);
    }

    return {
        startTime: curStart.getTime(),
        durationMs: curEnd.getTime() - curStart.getTime()
    };
}
window.calculatePeriodCycle = calculatePeriodCycle;

function getVisibleFloatingTasks() {
    const sortOrder = localStorage.getItem('taskSortOrder') || 'pending_top';
    const getGroupKey = (t) => {
        if (!t.selectedDays || t.selectedDays.length === 0) return '0_daily';
        return '1_' + t.selectedDays.sort((a, b) => a - b).join(',');
    };

    // 共通のフィルタリングロジック
    const typeFilter = (t) => {
        if (taskTypeFilter === 'task') return !t.durationMs;
        if (taskTypeFilter === 'timer') return !!t.durationMs;
        return true;
    };

    if (sortOrder === 'none') {
        if (showAllInFloating) {
            return tasks.filter(t => typeFilter(t));
        } else {
            return tasks.filter(t => isPendingForDisplay(t) && typeFilter(t));
        }
    }

    const pendingSorted = tasks.filter(t => isPendingForDisplay(t) && typeFilter(t)).sort((a, b) => {
        // 1. タイマー優先
        const aIsTimer = !!a.durationMs;
        const bIsTimer = !!b.durationMs;
        if (aIsTimer !== bIsTimer) return aIsTimer ? -1 : 1;

        // 2. 曜日設定でグループ化
        const aKey = getGroupKey(a);
        const bKey = getGroupKey(b);
        if (aKey !== bKey) return aKey.localeCompare(bKey);

        return 0;
    });
    if (showAllInFloating) {
        const completedSorted = tasks.filter(t => !isPendingForDisplay(t) && typeFilter(t)).sort((a, b) => {
            const aKey = getGroupKey(a);
            const bKey = getGroupKey(b);
            return aKey.localeCompare(bKey);
        });
        return [...pendingSorted, ...completedSorted];
    }
    return pendingSorted;
}
window.getVisibleFloatingTasks = getVisibleFloatingTasks;

function toggleShowAllInFloating() {
    showAllInFloating = !showAllInFloating;
    window.showAllInFloating = showAllInFloating;
    localStorage.setItem('showAllInFloating', showAllInFloating);
    if (typeof render === 'function') render();
}
window.toggleShowAllInFloating = toggleShowAllInFloating;

function shouldAutoResetTask(t, now, lastResetDateStr) {
    if (!t.completed) return false;
    const resetMethod = t.resetMethod || 'auto';
    if (resetMethod !== 'auto') return false;

    const interval = t.autoResetInterval || 'daily';
    const lastTaskResetStr = t.lastAutoResetDate || lastResetDateStr;

    if (!lastTaskResetStr) return true;

    const lastReset = new Date(lastTaskResetStr);
    if (isNaN(lastReset.getTime())) return true;

    if (interval === 'daily') {
        return now.toDateString() !== lastReset.toDateString() && now > lastReset;
    } else if (interval === 'weekly') {
        const getMonday = (d) => {
            const date = new Date(d);
            const day = date.getDay();
            const diff = date.getDate() - day + (day === 0 ? -6 : 1);
            date.setDate(diff);
            date.setHours(0, 0, 0, 0);
            return date;
        };
        const currentMonday = getMonday(now);
        const lastMonday = getMonday(lastReset);
        return currentMonday.getTime() > lastMonday.getTime();
    } else if (interval === 'monthly') {
        const currentMonthKey = `${now.getFullYear()}-${now.getMonth()}`;
        const lastMonthKey = `${lastReset.getFullYear()}-${lastReset.getMonth()}`;
        return currentMonthKey !== lastMonthKey && now > lastReset;
    } else if (interval === 'yearly') {
        return now.getFullYear() > lastReset.getFullYear() && now > lastReset;
    }
    return false;
}

let isCheckingDailyReset = false;
function checkDailyReset() {
    if (isCheckingDailyReset) return;
    isCheckingDailyReset = true;
    try {
        initHistorySettingsDefaults();
        tasks = JSON.parse(localStorage.getItem('tasks') || '[]');
        const lastReset = localStorage.getItem('lastResetDate');
        const now = new Date();
        const today = now.toDateString();
        let tasksUpdated = false;

        tasks = tasks.map(t => {
            const resetMethod = t.resetMethod || 'auto';
            let tObj = t;
            if (resetMethod === 'auto') {
                if (shouldAutoResetTask(t, now, lastReset)) {
                    tasksUpdated = true;
                    tObj = { ...tObj, completed: false, lastAutoResetDate: now.toISOString() };
                    if (typeof Android !== 'undefined' && Android.updateTaskCompletionState) {
                        Android.updateTaskCompletionState(t.id, false);
                    }
                }
            } else if (!t.type || t.type === 'none') {
                // 既存互換：リセット方法が指定されておらず、タイプがなしの場合
                if (lastReset !== today && t.completed) {
                    tasksUpdated = true;
                    tObj = { ...tObj, completed: false, lastAutoResetDate: now.toISOString() };
                    if (typeof Android !== 'undefined' && Android.updateTaskCompletionState) {
                        Android.updateTaskCompletionState(t.id, false);
                    }
                }
            }

            if (tObj.resetMethod === 'auto' && tObj.autoResetInterval === 'daily' && tObj.autoResetTime && tObj.autoResetTime !== '--:--' && !tObj.completed) {
                const [hours, minutes] = tObj.autoResetTime.split(':').map(Number);
                const target = new Date(now);
                target.setHours(hours, minutes, 0, 0);
                if (target <= now) {
                    target.setDate(target.getDate() + 1);
                }
                const newDuration = target.getTime() - now.getTime();
                if (tObj.durationMs !== newDuration || !tObj.startTime) {
                    tasksUpdated = true;
                    tObj = { ...tObj, durationMs: newDuration, startTime: now.getTime(), targetTime: tObj.autoResetTime };
                }
            }
            return tObj;
        });

        if (lastReset !== today || tasksUpdated) {
            window.tasks = tasks;
            localStorage.setItem('lastResetDate', today);
            saveTasks();
        }

        tasks.forEach(t => {
            if (t.durationMs && !t.completed) {
                const remaining = (t.startTime + t.durationMs) - Date.now();
                if (remaining > 0) {
                    if (typeof Android !== 'undefined' && Android.setTimerAlarm) {
                        const audioAttr = getEffectiveAudioAttribute(t);
                        try {
                            Android.setTimerAlarm(t.id, t.text, remaining, t.melody || 'default', t.melodyMode || 'once', audioAttr, t.melodyCount || 1, t.melodyDurationSec || 300);
                        } catch (e) {
                            Android.setTimerAlarm(t.id, t.text, remaining, t.melody || 'default', t.melodyMode || 'once', audioAttr);
                        }
                    }
                }
            }
            if (t.reminders && t.reminders.length > 0 && !t.completed) {
                if (typeof Android !== 'undefined' && Android.setReminderAlarms) {
                    Android.setReminderAlarms(t.id, t.text, JSON.stringify(t.reminders));
                }
            }
        });

        if (typeof Android !== 'undefined' && Android.checkMissedAlarms) {
            try {
                const missedJson = Android.checkMissedAlarms(JSON.stringify(tasks));
                const missedArray = JSON.parse(missedJson);
                if (missedArray && missedArray.length > 0) {
                    missedArray.forEach(m => {
                        const msg = getTranslation('history_system_alarm_missed', m.text);
                        history.unshift({
                            id: Date.now() + Math.random(),
                            type: 'system_alarm_missed',
                            text: msg,
                            memo: "",
                            completedAt: new Date().toISOString()
                        });
                        if (history.length > 500) history.pop();
                    });
                    window.history = history;
                    saveTasks();
                    const alertMsg = getTranslation('msg_system_alarm_missed', missedArray.map(m => m.text).join(', '));
                    setTimeout(() => {
                        if (typeof showModal === 'function') {
                            showModal(alertMsg, { hideCancel: true, icon: 'warning' });
                        }
                    }, 500);
                }
            } catch (e) {
                console.error("Failed to check missed alarms:", e);
            }
        }

        if (typeof Android !== 'undefined' && Android.checkDailyCoinBonus) {
            if (Android.checkDailyCoinBonus() && shouldRecordHistory('coin')) {
                history.unshift({
                    id: Date.now(),
                    type: 'coin_daily',
                    eventName: 'コイン獲得',
                    text: getTranslation('history_coin_daily'),
                    memo: "",
                    completedAt: new Date().toISOString()
                });
                if (history.length > 500) history.pop();
                window.history = history;
                saveTasks();
                if (typeof updateCoinDisplay === 'function') updateCoinDisplay();

                if (typeof showModal === 'function') {
                    showModal(getTranslation('msg_daily_bonus_earned'), { hideCancel: true, icon: 'coin' });
                }
            }
        }
    } finally {
        isCheckingDailyReset = false;
    }
}
window.checkDailyReset = checkDailyReset;

function forceResetDailyTasks() {
    try {
        tasks = JSON.parse(localStorage.getItem('tasks') || '[]');
        const todayObj = new Date();

        let resetCount = 0;
        tasks = tasks.map(t => {
            const isDailyTask = (!t.type || t.type === 'none');

            if (!isDailyTask) return t;

            if (t.completed) {
                resetCount++;
            }

            const updatedTask = { ...t, completed: false };

            if (typeof Android !== 'undefined' && Android.updateTaskCompletionState) {
                Android.updateTaskCompletionState(t.id, false);
            }

            return updatedTask;
        });

        window.tasks = tasks;
        localStorage.setItem('lastResetDate', todayObj.toDateString());
        saveTasks();
        return resetCount;
    } catch (e) {
        console.error("Failed to force reset daily tasks:", e);
        return 0;
    }
}
window.forceResetDailyTasks = forceResetDailyTasks;

function checkAndSyncPendingHistory() {
    if (typeof Android !== 'undefined' && Android.getPendingHistoryItems) {
        try {
            const pendingJson = Android.getPendingHistoryItems();
            const pendingArray = JSON.parse(pendingJson);
            if (pendingArray && pendingArray.length > 0) {
                let updated = false;
                pendingArray.forEach(p => {
                    if (!history.some(h => String(h.id) === String(p.id))) {
                        if (shouldRecordHistory(p.type)) {
                            history.unshift({
                                id: p.id || (Date.now() + Math.random()),
                                taskId: p.taskId,
                                text: p.text,
                                eventName: p.eventName || "通知",
                                type: p.type || "timer",
                                memo: p.memo || "",
                                completedAt: p.completedAt || new Date().toISOString()
                            });
                            updated = true;
                        }
                    }
                });
                if (updated) {
                    if (history.length > 500) history.splice(500);
                    window.history = history;
                    saveTasks();
                    if (typeof window.renderHistory === 'function') {
                        window.renderHistory();
                    }
                    if (typeof render === 'function') render();
                }
            }
        } catch (e) {
            console.error("Failed to get pending history items:", e);
        }
    }
}
window.checkAndSyncPendingHistory = checkAndSyncPendingHistory;

document.addEventListener('visibilitychange', () => {
    if (!document.hidden) {
        checkAndSyncPendingHistory();
    }
});
window.addEventListener('focus', () => {
    checkAndSyncPendingHistory();
});

function completeTaskWithMemo(taskId, memo) {
    if (typeof Android !== 'undefined' && Android.stopMelody) {
        Android.stopMelody();
    }
    tasks = tasks.map(t => {
        if (t.id === taskId) {
            // 履歴の作成
            const historyId = Date.now();
            history.unshift({
                id: historyId,
                taskId: t.id,
                text: t.text,
                eventName: "完了",
                memo: memo,
                completedAt: new Date().toISOString()
            });
            if (history.length > 500) history.pop();

            t.justCompletedUntil = Date.now() + (checkedHideDelay * 1000);
            delete t.justUncompletedUntil;
            scheduleTaskRenderDelay(t, true);

            // 連続実行回数の更新 (タイマーなしタスクのみ)
            if (!t.durationMs) {
                const today = new Date().toDateString();
                const yesterday = new Date(Date.now() - 86400000).toDateString();
                if (t.lastCompletedDate === yesterday) {
                    t.streak = (t.streak || 0) + 1;
                } else if (t.lastCompletedDate !== today) {
                    t.streak = 1;
                }
                t.lastCompletedDate = today;
            }

            if (typeof Android !== 'undefined' && Android.updateTaskCompletionState) {
                Android.updateTaskCompletionState(t.id, true);
            }
            return { ...t, completed: true };
        }
        return t;
    });
    window.tasks = tasks;
    window.history = history;
    saveTasks();
}
window.completeTaskWithMemo = completeTaskWithMemo;

function completeTaskWithMediaAndMemo(taskId, memo, mediaList) {
    if (typeof Android !== 'undefined' && Android.stopMelody) {
        Android.stopMelody();
    }
    tasks = tasks.map(t => {
        if (t.id === taskId) {
            const historyId = Date.now();
            history.unshift({
                id: historyId,
                taskId: t.id,
                text: t.text,
                eventName: "完了",
                memo: memo,
                media: mediaList || [],
                completedAt: new Date().toISOString()
            });
            if (history.length > 500) history.pop();

            t.justCompletedUntil = Date.now() + (checkedHideDelay * 1000);
            delete t.justUncompletedUntil;
            scheduleTaskRenderDelay(t, true);

            if (!t.durationMs) {
                const today = new Date().toDateString();
                const yesterday = new Date(Date.now() - 86400000).toDateString();
                if (t.lastCompletedDate === yesterday) {
                    t.streak = (t.streak || 0) + 1;
                } else if (t.lastCompletedDate !== today) {
                    t.streak = 1;
                }
                t.lastCompletedDate = today;
            }

            if (typeof Android !== 'undefined' && Android.updateTaskCompletionState) {
                Android.updateTaskCompletionState(t.id, true);
            }
            return { ...t, completed: true };
        }
        return t;
    });
    window.tasks = tasks;
    window.history = history;
    saveTasks();
}
window.completeTaskWithMediaAndMemo = completeTaskWithMediaAndMemo;

/**
 * タスクの完了状態を切り替える共通ロジック
 */
function toggleTaskCore(taskId, onCommentRequired) {
    const task = tasks.find(t => t.id === taskId);
    if (!task) return;

    const newState = !task.completed;

    if (newState && (task.attachMediaOnCheck || task.showCommentOnCheck)) {
        if (typeof onCommentRequired === 'function') {
            onCommentRequired(task);
        }
        return;
    }

    if (newState) {
        if (typeof Android !== 'undefined' && Android.stopMelody) {
            Android.stopMelody();
        }
        // 完了処理
        const historyId = Date.now();
        history.unshift({
            id: historyId,
            taskId: task.id,
            text: task.text,
            eventName: "完了",
            memo: "",
            completedAt: new Date().toISOString()
        });
        if (history.length > 500) history.pop();

        task.justCompletedUntil = Date.now() + (checkedHideDelay * 1000);
        delete task.justUncompletedUntil;

        // 連続実行回数の更新 (タイマーなしタスクのみ)
        if (!task.durationMs) {
            const today = new Date().toDateString();
            const yesterday = new Date(Date.now() - 86400000).toDateString();
            if (task.lastCompletedDate === yesterday) {
                task.streak = (task.streak || 0) + 1;
            } else if (task.lastCompletedDate !== today) {
                task.streak = 1;
            }
            task.lastCompletedDate = today;
        }
    } else {
        // チェック解除
        task.justUncompletedUntil = Date.now() + (checkedHideDelay * 1000);
        delete task.justCompletedUntil;
    }

    task.completed = newState;

    if (typeof Android !== 'undefined' && Android.updateTaskCompletionState) {
        Android.updateTaskCompletionState(task.id, task.completed);
    }

    scheduleTaskRenderDelay(task, newState);

    saveTasks();
}
window.toggleTaskCore = toggleTaskCore;

function checkAndWarnNotificationPermission() {
    if (typeof Android !== 'undefined' && typeof Android.checkNotificationPermissionGranted === 'function') {
        if (!Android.checkNotificationPermissionGranted()) {
            if (typeof showModal === 'function') {
                showModal(getTranslation('msg_notification_permission_missing'), { hideCancel: true });
            }
        }
    }
}
window.checkAndWarnNotificationPermission = checkAndWarnNotificationPermission;

/**
 * タイマーリピートの共通ロジック
 */
function repeatTimerCore(taskId) {
    const task = tasks.find(t => t.id === taskId);
    if (!task) return;

    checkAndWarnNotificationPermission();

    if (task.resetMethod === 'manual') {
        const parts = task.manualResetParts || { y: 0, m: 0, w: 0, d: 0, h: 0, min: 0, s: 0 };
        let baseDate;
        if (task.referenceDate) {
            const parsed = new Date(task.referenceDate.replace(' ', 'T'));
            baseDate = isNaN(parsed.getTime()) ? new Date() : parsed;
        } else {
            baseDate = new Date();
        }

        if (parts.y) baseDate.setFullYear(baseDate.getFullYear() + (parseInt(parts.y) || 0));
        if (parts.m) baseDate.setMonth(baseDate.getMonth() + (parseInt(parts.m) || 0));

        const extraDays = ((parseInt(parts.w) || 0) * 7) + (parseInt(parts.d) || 0);
        if (extraDays) baseDate.setDate(baseDate.getDate() + extraDays);
        if (parts.h) baseDate.setHours(baseDate.getHours() + (parseInt(parts.h) || 0));
        if (parts.min) baseDate.setMinutes(baseDate.getMinutes() + (parseInt(parts.min) || 0));
        if (parts.s) baseDate.setSeconds(baseDate.getSeconds() + (parseInt(parts.s) || 0));

        task.referenceDate = typeof formatLocalDateTime === 'function' ? formatLocalDateTime(baseDate.getTime()) : baseDate.toISOString();
        task.startTime = baseDate.getTime();
    } else if (task.type === 'duration' && task.durationMs) {
        task.startTime = Date.now();
        task.referenceDate = formatLocalDateTime(task.startTime);
    } else if (task.type === 'period' || task.periodParts) {
        const nowStr = formatLocalDateTime(Date.now()).substring(0, 10);
        task.referenceDate = nowStr;
        const cycle = calculatePeriodCycle(task.referenceDate, task.periodParts, Date.now());
        if (cycle) {
            task.startTime = cycle.startTime;
            task.durationMs = cycle.durationMs;
        } else {
            task.startTime = Date.now();
        }
    } else {
        task.startTime = Date.now();
    }
    task.lastScheduledAt = Date.now();

    if (task.durationMs) {
        const melody = task.melody || 'default';
        const melodyMode = task.melodyMode || 'once';
        const alarmDuration = Math.max(0, (task.startTime + task.durationMs) - Date.now());
        if (typeof Android !== 'undefined' && Android.setTimerAlarm && alarmDuration > 0) {
            try {
                Android.setTimerAlarm(task.id, task.text, alarmDuration, melody, melodyMode, getEffectiveAudioAttribute(task), task.melodyCount || 1, task.melodyDurationSec || 300);
            } catch (e) {
                Android.setTimerAlarm(task.id, task.text, alarmDuration, melody, melodyMode, getEffectiveAudioAttribute(task));
            }
        }
    }

    history.unshift({
        id: Date.now(),
        taskId: task.id,
        text: task.text,
        eventName: "リピート",
        memo: "",
        completedAt: new Date().toISOString()
    });
    if (history.length > 500) history.pop();

    const isCurrentlyAtTop = isPendingForDisplay(task);

    task.completed = false;
    delete task.justCompletedUntil;

    if (isCurrentlyAtTop) {
        // すでに上部にある場合は、フラグを立てずにそのまま留まらせる
        delete task.justUncompletedUntil;
    } else {
        // 下部（完了済み側）にある場合は、フラグを立てて移動を遅延させる
        task.justUncompletedUntil = Date.now() + (checkedHideDelay * 1000);

        // 指定秒数後に位置を更新（上部に移動）
        setTimeout(() => {
            if (typeof render === 'function') render();
        }, checkedHideDelay * 1000);
    }

    if (typeof Android !== 'undefined' && Android.updateTaskCompletionState) {
        Android.updateTaskCompletionState(task.id, false);
    }

    if (typeof render === 'function') {
        render();
    }

    saveTasks();
}
window.repeatTimerCore = repeatTimerCore;

// ネイティブダイアログ用のコールバック管理
window._nativeConfirmCallbacks = {};

window.nativeConfirm = function(message, onResult) {
    if (typeof Android === 'undefined' || !Android.showConfirmDialog) {
        // ネイティブ機能が使えない場合は標準の confirm をフォールバックとして使用
        const res = confirm(message);
        if (onResult) onResult(res);
        return;
    }
    const callbackId = 'confirm_' + Date.now() + '_' + Math.random().toString(36).substr(2, 9);
    window._nativeConfirmCallbacks[callbackId] = onResult;
    Android.showConfirmDialog(getTranslation('header_title'), message, callbackId);
};

window.onNativeConfirmResult = function(callbackId, result) {
    const callback = window._nativeConfirmCallbacks[callbackId];
    if (callback) {
        callback(result);
        delete window._nativeConfirmCallbacks[callbackId];
    }
};

window._nativeThreeChoiceCallbacks = {};

window.nativeThreeChoice = function(title, message, posText, neuText, negText, onResult) {
    if (typeof Android === 'undefined' || !Android.showThreeChoiceDialog) {
        const res = confirm(message);
        if (onResult) onResult(res ? 'positive' : 'negative');
        return;
    }
    const callbackId = 'choice_' + Date.now() + '_' + Math.random().toString(36).substr(2, 9);
    window._nativeThreeChoiceCallbacks[callbackId] = onResult;
    Android.showThreeChoiceDialog(title, message, posText, neuText, negText, callbackId);
};

window.onNativeThreeChoiceResult = function(callbackId, result) {
    const callback = window._nativeThreeChoiceCallbacks[callbackId];
    if (callback) {
        callback(result);
        delete window._nativeThreeChoiceCallbacks[callbackId];
    }
};

// Periodic date change monitor
setInterval(() => {
    const lastReset = localStorage.getItem('lastResetDate');
    const today = new Date().toDateString();
    if (lastReset !== today) {
        if (typeof checkDailyReset === 'function') {
            checkDailyReset();
        }
    }
}, 30000);

function escapeHtml(str) {
    if (!str) return '';
    return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;');
}
