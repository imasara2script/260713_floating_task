/**
 * Settings and Configuration Management Logic
 */

function updateStorageUsage() {
    var infoEl = document.getElementById('storage-usage-info');
    var barEl = document.getElementById('storage-usage-bar');
    if (!infoEl) return;

    var total = 0;
    try {
        for (var i = 0; i < localStorage.length; i++) {
            var key = localStorage.key(i);
            if (key) {
                var value = localStorage.getItem(key) || "";
                total += (key.length + value.length) * 2;
            }
        }
    } catch (e) {
        console.error("Error calculating storage usage:", e);
    }

    var usedKB = (total / 1024).toFixed(2);
    var quotaKB = 5120;
    var percent = Math.min(100, (parseFloat(usedKB) / quotaKB * 100)).toFixed(1);

    var mediaBytes = 0;
    if (typeof Android !== 'undefined' && typeof Android.getMediaStorageSize === 'function') {
        try {
            mediaBytes = Android.getMediaStorageSize();
        } catch (e) {
            console.error("Error getting media storage size:", e);
        }
    }

    var mediaKB = (mediaBytes / 1024).toFixed(2);
    var mediaMB = (mediaBytes / (1024 * 1024)).toFixed(2);
    var mediaDisplay = mediaBytes >= 1024 * 1024 ? (mediaMB + " MB") : (mediaKB + " KB");

    try {
        var localText = getTranslation('storage_info', usedKB, quotaKB, percent) || (usedKB + " KB / " + quotaKB + " KB (" + percent + "%)");
        var mediaText = getTranslation('storage_media_info', mediaDisplay) || ("添付メディア (写真・動画): " + mediaDisplay);
        infoEl.innerHTML = '<div style="margin-bottom: 4px;">LocalStorage: ' + localText + '</div><div>' + mediaText + '</div>';
    } catch (e) {
        infoEl.innerHTML = '<div style="margin-bottom: 4px;">LocalStorage: ' + usedKB + ' KB / ' + quotaKB + ' KB (' + percent + '%)</div><div>添付メディア (写真・動画): ' + mediaDisplay + '</div>';
    }

    if (barEl) {
        barEl.style.width = percent + '%';
        if (parseFloat(percent) > 90) barEl.style.backgroundColor = '#dc3545';
        else if (parseFloat(percent) > 70) barEl.style.backgroundColor = '#ffc107';
        else barEl.style.backgroundColor = '#007bff';
    }
}

function exportMediaFiles() {
    if (typeof Android !== 'undefined' && typeof Android.exportMedia === 'function') {
        Android.exportMedia();
    } else {
        if (typeof showModal === 'function') {
            showModal("お使いの環境ではメディアのエクスポートに対応していません。", { hideCancel: true });
        }
    }
}

window.onMediaExported = function(count) {
    if (typeof updateStorageUsage === 'function') updateStorageUsage();
    if (typeof showModal === 'function') {
        if (count >= 0) {
            var msg = (typeof getTranslation === 'function') ? getTranslation('msg_media_exported', count) : ("添付メディアをフォルダに保存しました（" + count + "件）。");
            showModal(msg, { hideCancel: true });
        } else {
            showModal("エクスポート中にエラーが発生しました。", { hideCancel: true });
        }
    }
};

function deleteAllMediaFiles() {
    var confirmMsg = (typeof getTranslation === 'function') ? getTranslation('msg_delete_all_media_confirm') : "すべての添付メディア（写真・動画）を削除してもよろしいですか？この操作は元に戻せません。";
    if (typeof showModal === 'function') {
        showModal(confirmMsg, {
            onConfirm: function() {
                if (typeof Android !== 'undefined' && typeof Android.deleteAllMediaFiles === 'function') {
                    var deletedCount = Android.deleteAllMediaFiles();
                    if (typeof updateStorageUsage === 'function') updateStorageUsage();
                    var doneMsg = (typeof getTranslation === 'function') ? getTranslation('msg_media_deleted', deletedCount) : ("添付メディアを削除しました（" + deletedCount + "件）。");
                    showModal(doneMsg, { hideCancel: true });
                }
            }
        });
    } else {
        if (confirm(confirmMsg)) {
            if (typeof Android !== 'undefined' && typeof Android.deleteAllMediaFiles === 'function') {
                var deletedCount = Android.deleteAllMediaFiles();
                if (typeof updateStorageUsage === 'function') updateStorageUsage();
                var doneMsg = (typeof getTranslation === 'function') ? getTranslation('msg_media_deleted', deletedCount) : ("添付メディアを削除しました（" + deletedCount + "件）。");
                alert(doneMsg);
            }
        }
    }
}

window.exportMediaFiles = exportMediaFiles;
window.deleteAllMediaFiles = deleteAllMediaFiles;

function openFloatingSettings() {
    location.href = 'floating-settings.html';
}

function openAdRetryInfo() {
    var title = getTranslation('label_ad_retry_interval');
    var desc = getTranslation('desc_ad_retry_interval');
    var fullHtml = '<div style="font-size: 16px; font-weight: bold; margin-bottom: 12px;">' + title + '</div><div style="font-size: 14px; line-height: 1.6; font-weight: normal; color: #333; white-space: normal;">' + desc + '</div>';
    if (typeof showModal === 'function') {
        showModal(fullHtml, {
            useHTML: true,
            hideCancel: true
        });
    }
}

function openNewTaskSettings() {
    location.href = 'task-settings.html';
}

function openMelodySettings() {
    location.href = 'melody-settings.html';
}

function openHistorySettings() {
    location.href = 'history-settings.html';
}

function openPermissionsScreen() {
    location.href = 'permissions.html?from=settings';
}

function openDataManagementScreen() {
    location.href = 'data-management.html';
}

function openRewardsScreen() {
    location.href = 'rewards.html';
}

function openDeveloperSettings() {
    location.href = 'developer-settings.html';
}

function openTroubleshootingScreen() {
    location.href = 'troubleshooting.html';
}

function executeManualDailyReset() {
    if (typeof showModal === 'function') {
        showModal(getTranslation('msg_daily_reset_confirm'), {
            onConfirm: function() {
                var resetCount = 0;
                if (typeof forceResetDailyTasks === 'function') {
                    resetCount = forceResetDailyTasks();
                }
                showModal(getTranslation('msg_daily_reset_executed'), { hideCancel: true });
            }
        });
    } else {
        if (typeof forceResetDailyTasks === 'function') {
            forceResetDailyTasks();
        }
        alert(getTranslation('msg_daily_reset_executed'));
    }
}

function unlockPremium() {
    if (typeof showModal === 'function') {
        showModal(getTranslation('msg_input_code'), {
            showInput: true,
            confirmText: getTranslation('btn_unlock_code'),
            onConfirm: function(code) {
                if (typeof Android !== 'undefined' && Android.submitUnlockCode) {
                    var success = Android.submitUnlockCode(code);
                    if (success) {
                        showModal(getTranslation('msg_reward_earned'), { hideCancel: true });
                    } else {
                        showModal(getTranslation('msg_invalid_code'), { hideCancel: true });
                    }
                }
            }
        });
    }
}

function deactivatePremium() {
    if (typeof showModal === 'function') {
        showModal(getTranslation('msg_confirm_deactivate_premium') || 'プレミアムモードを解除しますか？', {
            onConfirm: function() {
                if (typeof Android !== 'undefined' && Android.deactivatePremium) {
                    Android.deactivatePremium();
                } else if (typeof Android !== 'undefined' && Android.setAdFree) {
                    Android.setAdFree(false);
                }
                showModal(getTranslation('msg_premium_deactivated') || 'プレミアムモードを解除しました', {
                    hideCancel: true,
                    onConfirm: function() {
                        location.reload();
                    }
                });
            }
        });
    } else {
        if (confirm(getTranslation('msg_confirm_deactivate_premium') || 'プレミアムモードを解除しますか？')) {
            if (typeof Android !== 'undefined' && Android.deactivatePremium) {
                Android.deactivatePremium();
            } else if (typeof Android !== 'undefined' && Android.setAdFree) {
                Android.setAdFree(false);
            }
            alert(getTranslation('msg_premium_deactivated') || 'プレミアムモードを解除しました');
            location.reload();
        }
    }
}

function loadNewTaskSettings() {
    var showTimer = localStorage.getItem('showTimerOnCreate') === 'true';
    var showRemind = localStorage.getItem('showRemindOnCreate') === 'true';
    var showDays = localStorage.getItem('showDaysOnCreate') === 'true';
    var showComment = localStorage.getItem('showCommentOnCreate') === 'true';
    var showNote = localStorage.getItem('showNoteOnCreate') === 'true';
    var showHyperlink = localStorage.getItem('showHyperlinkOnCreate') === 'true';
    var showAttachMedia = localStorage.getItem('showAttachMediaOnCreate') === 'true';
    var keepDuration = (localStorage.getItem('keepDurationTaskOnReset') !== 'false');
    var taskSortOrder = localStorage.getItem('taskSortOrder') || 'pending_top';

    var chkTimer = document.getElementById('showTimerOnCreate');
    var chkRemind = document.getElementById('showRemindOnCreate');
    var chkDays = document.getElementById('showDaysOnCreate');
    var chkComment = document.getElementById('showCommentOnCreate');
    var chkNote = document.getElementById('showNoteOnCreate');
    var chkHyperlink = document.getElementById('showHyperlinkOnCreate');
    var chkAttachMedia = document.getElementById('showAttachMediaOnCreate');
    var chkKeepDuration = document.getElementById('keepDurationTaskOnReset');
    var selSort = document.getElementById('taskSortOrder');

    if (chkTimer) chkTimer.checked = showTimer;
    if (chkRemind) chkRemind.checked = showRemind;
    if (chkDays) chkDays.checked = showDays;
    if (chkComment) chkComment.checked = showComment;
    if (chkNote) chkNote.checked = showNote;
    if (chkHyperlink) chkHyperlink.checked = showHyperlink;
    if (chkAttachMedia) chkAttachMedia.checked = showAttachMedia;
    if (chkKeepDuration) chkKeepDuration.checked = keepDuration;
    if (selSort) selSort.value = taskSortOrder;
}

function updateNewTaskSettings() {
    var chkTimer = document.getElementById('showTimerOnCreate');
    var chkRemind = document.getElementById('showRemindOnCreate');
    var chkDays = document.getElementById('showDaysOnCreate');
    var chkComment = document.getElementById('showCommentOnCreate');
    var chkNote = document.getElementById('showNoteOnCreate');
    var chkHyperlink = document.getElementById('showHyperlinkOnCreate');
    var chkAttachMedia = document.getElementById('showAttachMediaOnCreate');
    var chkKeepDuration = document.getElementById('keepDurationTaskOnReset');
    var selSort = document.getElementById('taskSortOrder');

    var showTimer = chkTimer ? chkTimer.checked : false;
    var showRemind = chkRemind ? chkRemind.checked : false;
    var showDays = chkDays ? chkDays.checked : false;
    var showComment = chkComment ? chkComment.checked : false;
    var showNote = chkNote ? chkNote.checked : false;
    var showHyperlink = chkHyperlink ? chkHyperlink.checked : false;
    var showAttachMedia = chkAttachMedia ? chkAttachMedia.checked : false;
    var keepDuration = chkKeepDuration ? chkKeepDuration.checked : true;
    var taskSortOrder = selSort ? selSort.value : 'pending_top';

    if (chkTimer) localStorage.setItem('showTimerOnCreate', showTimer);
    if (chkRemind) localStorage.setItem('showRemindOnCreate', showRemind);
    if (chkDays) localStorage.setItem('showDaysOnCreate', showDays);
    if (chkComment) localStorage.setItem('showCommentOnCreate', showComment);
    if (chkNote) localStorage.setItem('showNoteOnCreate', showNote);
    if (chkHyperlink) localStorage.setItem('showHyperlinkOnCreate', showHyperlink);
    if (chkAttachMedia) localStorage.setItem('showAttachMediaOnCreate', showAttachMedia);
    if (chkKeepDuration) localStorage.setItem('keepDurationTaskOnReset', keepDuration);
    if (selSort) localStorage.setItem('taskSortOrder', taskSortOrder);
}

var pendingTaskNotifications = [];

function loadPendingTaskNotificationSettings() {
    try {
        pendingTaskNotifications = JSON.parse(localStorage.getItem('pendingTaskNotifications') || '[]');
    } catch(e) {
        pendingTaskNotifications = [];
    }
    renderPendingTaskNotificationList();
}

function renderPendingTaskNotificationList() {
    var container = document.getElementById('pendingTaskNotificationList');
    if (!container) return;

    if (!pendingTaskNotifications || pendingTaskNotifications.length === 0) {
        container.innerHTML = '';
        return;
    }

    var html = '';
    pendingTaskNotifications.forEach(function(item, index) {
        var idStr = String(item.id || index);
        html += '<div style="background: #f8f9fa; border: 1px solid #ddd; border-radius: 8px; padding: 12px; margin-bottom: 12px; position: relative;">';
        html += '  <button class="btn btn-secondary" onclick="deletePendingTaskNotificationItem(' + index + ')" style="position: absolute; top: 8px; right: 8px; padding: 2px 8px; font-size: 12px; background: #fff5f5; color: #dc3545; border: 1px solid #ffdada;">🗑️</button>';
        html += '  <div style="margin-bottom: 8px;">';
        html += '    <label style="display: block; font-size: 12px; color: #666; margin-bottom: 4px;" data-i18n="label_notification_time">通知時刻:</label>';
        html += '    <input type="time" value="' + (item.time || '20:00') + '" onchange="updatePendingTaskNotificationItem(' + index + ', \'time\', this.value)" style="padding: 6px; border-radius: 6px; border: 1px solid #ddd; background: white; font-size: 14px; width: 100%; box-sizing: border-box;">';
        html += '  </div>';
        html += '  <div>';
        html += '    <label style="display: block; font-size: 12px; color: #666; margin-bottom: 4px;" data-i18n="label_notification_message">通知文章:</label>';
        html += '    <input type="text" value="' + (item.message || '') + '" placeholder="' + (getTranslation('placeholder_notification_message') || '例: 未完了のタスクが残っています！') + '" oninput="updatePendingTaskNotificationItem(' + index + ', \'message\', this.value)" style="padding: 8px; border-radius: 6px; border: 1px solid #ddd; background: white; font-size: 14px; width: 100%; box-sizing: border-box;">';
        html += '  </div>';
        html += '</div>';
    });

    container.innerHTML = html;
    if (typeof applyLanguage === 'function') applyLanguage();
}

function addPendingTaskNotificationItem() {
    if (!pendingTaskNotifications) pendingTaskNotifications = [];
    pendingTaskNotifications.push({
        id: Date.now() + Math.floor(Math.random() * 1000),
        time: '20:00',
        message: ''
    });
    savePendingTaskNotificationSettings();
    renderPendingTaskNotificationList();
}

function updatePendingTaskNotificationItem(index, field, value) {
    if (!pendingTaskNotifications || !pendingTaskNotifications[index]) return;
    pendingTaskNotifications[index][field] = value;
    savePendingTaskNotificationSettings();
}

function deletePendingTaskNotificationItem(index) {
    if (!pendingTaskNotifications || !pendingTaskNotifications[index]) return;
    pendingTaskNotifications.splice(index, 1);
    savePendingTaskNotificationSettings();
    renderPendingTaskNotificationList();
}

function savePendingTaskNotificationSettings() {
    localStorage.setItem('pendingTaskNotifications', JSON.stringify(pendingTaskNotifications));
    if (typeof Android !== 'undefined' && Android.schedulePendingTaskNotifications) {
        Android.schedulePendingTaskNotifications(JSON.stringify(pendingTaskNotifications));
    }
}

window.loadPendingTaskNotificationSettings = loadPendingTaskNotificationSettings;
window.addPendingTaskNotificationItem = addPendingTaskNotificationItem;
window.updatePendingTaskNotificationItem = updatePendingTaskNotificationItem;
window.deletePendingTaskNotificationItem = deletePendingTaskNotificationItem;
window.savePendingTaskNotificationSettings = savePendingTaskNotificationSettings;

function loadMelodySettings() {
    var snoozeDuration = localStorage.getItem('snoozeDuration') || '5';
    var elSnooze = document.getElementById('snoozeDuration');
    if (elSnooze) elSnooze.value = snoozeDuration;

    var maxDurationSec = parseInt(localStorage.getItem('maxMelodyDuration'));
    if (isNaN(maxDurationSec)) maxDurationSec = 600; // 10 minutes default
    var h = Math.floor(maxDurationSec / 3600);
    var m = Math.floor((maxDurationSec % 3600) / 60);
    var s = maxDurationSec % 60;
    window.maxMelodyDurationParts = { h: h.toString(), m: m.toString(), s: s.toString() };
    var btn = document.getElementById('maxMelodyDurationBtn');
    if (btn && typeof formatDurationText === 'function') {
        btn.textContent = formatDurationText(h, m, s);
    }
    if (typeof Android !== 'undefined' && Android.setMaxMelodyDuration) {
        Android.setMaxMelodyDuration(maxDurationSec);
    }

    var audioAttr = localStorage.getItem('melodyAudioAttribute') || 'alarm';
    var audioMode = localStorage.getItem('melodyAudioApplyMode') || 'global';
    var elAudioAttr = document.getElementById('audioAttributeSelect');
    var elAudioMode = document.getElementById('audioApplyModeSelect');
    if (elAudioAttr) elAudioAttr.value = audioAttr;
    if (elAudioMode) elAudioMode.value = audioMode;

    if (typeof Android !== 'undefined' && Android.setMelodyAudioAttribute) {
        Android.setMelodyAudioAttribute(audioAttr);
    }

    var countStyle = localStorage.getItem('melodyCountPlayStyle') || 'repeat_single';
    var elCountStyle = document.getElementById('countPlayStyleSelect');
    if (elCountStyle) elCountStyle.value = countStyle;
    if (typeof Android !== 'undefined' && Android.setMelodyCountPlayStyle) {
        Android.setMelodyCountPlayStyle(countStyle);
    }

    var testMelody = localStorage.getItem('volumeTestMelody') || 'none';
    var elTestMelody = document.getElementById('volumeTestMelodySelect');
    if (elTestMelody) elTestMelody.value = testMelody;

    updateVolumeDisplay();
}

var isUserInteracting = false;
var currentVolumes = { notification: 0, alarm: 0, media: 0 };
var maxVolumes = { notification: 15, alarm: 15, media: 15 };

function updateVolumeDisplay() {
    if (window.isUserInteracting) return;
    if (typeof Android !== 'undefined' && typeof Android.getAudioVolumeInfo === 'function') {
        try {
            var infoJson = Android.getAudioVolumeInfo();
            var info = JSON.parse(infoJson);

            // Notification
            currentVolumes.notification = info.notificationVolume ?? 0;
            maxVolumes.notification = info.notificationMaxVolume ?? 15;
            var rNotif = document.getElementById('volNotifRange');
            if (rNotif) {
                rNotif.max = maxVolumes.notification;
                rNotif.value = currentVolumes.notification;
            }
            var txtNotif = document.getElementById('volNotifText');
            if (txtNotif) {
                txtNotif.textContent = currentVolumes.notification + ' / ' + maxVolumes.notification;
            }

            // Alarm
            currentVolumes.alarm = info.alarmVolume ?? 0;
            maxVolumes.alarm = info.alarmMaxVolume ?? 15;
            var rAlarm = document.getElementById('volAlarmRange');
            if (rAlarm) {
                rAlarm.max = maxVolumes.alarm;
                rAlarm.value = currentVolumes.alarm;
            }
            var txtAlarm = document.getElementById('volAlarmText');
            if (txtAlarm) {
                txtAlarm.textContent = currentVolumes.alarm + ' / ' + maxVolumes.alarm;
            }

            // Media
            currentVolumes.media = info.mediaVolume ?? 0;
            maxVolumes.media = info.mediaMaxVolume ?? 15;
            var rMedia = document.getElementById('volMediaRange');
            if (rMedia) {
                rMedia.max = maxVolumes.media;
                rMedia.value = currentVolumes.media;
            }
            var txtMedia = document.getElementById('volMediaText');
            if (txtMedia) {
                txtMedia.textContent = currentVolumes.media + ' / ' + maxVolumes.media;
            }
        } catch (e) {
            console.error('Error reading volume info:', e);
        }
    }
}

function updateVolumeTestMelody() {
    var elMelody = document.getElementById('volumeTestMelodySelect');
    if (!elMelody) return;
    var val = elMelody.value || 'none';
    localStorage.setItem('volumeTestMelody', val);
    if (val === 'none' && typeof Android !== 'undefined' && Android.stopMelody) {
        Android.stopMelody();
    }
}

function playVolumeTestMelody(type) {
    var elMelody = document.getElementById('volumeTestMelodySelect');
    var melody = elMelody ? elMelody.value : (localStorage.getItem('volumeTestMelody') || 'none');
    if (melody && melody !== 'none') {
        if (typeof Android !== 'undefined' && typeof Android.playMelody === 'function') {
            try {
                Android.playMelody(melody, false, type);
            } catch (e) {
                console.error('Error playing volume test melody:', e);
            }
        }
    }
}

function onVolumeSliderInput(type, val) {
    window.isUserInteracting = true;
    var targetVal = parseInt(val) || 0;
    currentVolumes[type] = targetVal;

    if (type === 'notification') {
        var txtNotif = document.getElementById('volNotifText');
        if (txtNotif) txtNotif.textContent = targetVal + ' / ' + maxVolumes.notification;
    } else if (type === 'alarm') {
        var txtAlarm = document.getElementById('volAlarmText');
        if (txtAlarm) txtAlarm.textContent = targetVal + ' / ' + maxVolumes.alarm;
    } else if (type === 'media') {
        var txtMedia = document.getElementById('volMediaText');
        if (txtMedia) txtMedia.textContent = targetVal + ' / ' + maxVolumes.media;
    }

    if (typeof Android !== 'undefined' && typeof Android.setAudioVolume === 'function') {
        Android.setAudioVolume(type, targetVal);
    }
}

function onVolumeSliderChange(type, val) {
    onVolumeSliderInput(type, val);
    playVolumeTestMelody(type);
    setTimeout(function() { window.isUserInteracting = false; }, 300);
}

function adjustVolume(type, delta) {
    var current = currentVolumes[type] ?? 0;
    var max = maxVolumes[type] ?? 15;
    var nextVal = Math.max(0, Math.min(max, current + delta));
    onVolumeSliderInput(type, nextVal);
    playVolumeTestMelody(type);
    setTimeout(function() { window.isUserInteracting = false; }, 300);
}

window.isUserInteracting = isUserInteracting;
window.updateVolumeDisplay = updateVolumeDisplay;
window.updateVolumeTestMelody = updateVolumeTestMelody;
window.playVolumeTestMelody = playVolumeTestMelody;
window.onVolumeSliderInput = onVolumeSliderInput;
window.onVolumeSliderChange = onVolumeSliderChange;
window.adjustVolume = adjustVolume;

function updateMelodyCountPlayStyle() {
    var elStyle = document.getElementById('countPlayStyleSelect');
    if (!elStyle) return;
    var val = elStyle.value || 'repeat_single';
    localStorage.setItem('melodyCountPlayStyle', val);
    if (typeof Android !== 'undefined' && Android.setMelodyCountPlayStyle) {
        Android.setMelodyCountPlayStyle(val);
    }
}
window.updateMelodyCountPlayStyle = updateMelodyCountPlayStyle;

function updateMelodyAudioSettings() {
    var elAudioAttr = document.getElementById('audioAttributeSelect');
    var elAudioMode = document.getElementById('audioApplyModeSelect');
    if (elAudioAttr) {
        localStorage.setItem('melodyAudioAttribute', elAudioAttr.value);
        if (typeof Android !== 'undefined' && Android.setMelodyAudioAttribute) {
            Android.setMelodyAudioAttribute(elAudioAttr.value);
        }
    }
    if (elAudioMode) localStorage.setItem('melodyAudioApplyMode', elAudioMode.value);
}

function updateMaxMelodyDuration() {
    var elMax = document.getElementById('maxMelodyDuration');
    if (!elMax) return;
    var val = parseInt(elMax.value);
    if (isNaN(val) || val < 0) val = 0;
    val = Math.min(300, val);
    elMax.value = val;
    localStorage.setItem('maxMelodyDuration', val.toString());
    if (typeof Android !== 'undefined' && Android.setMaxMelodyDuration) {
        Android.setMaxMelodyDuration(val);
    }
}

function adjustMaxMelodyDuration(delta) {
    var elMax = document.getElementById('maxMelodyDuration');
    if (!elMax) return;
    var val = parseInt(elMax.value);
    if (isNaN(val) || val < 0) val = 0;
    val = Math.max(0, Math.min(300, val + delta));
    elMax.value = val;
    updateMaxMelodyDuration();
}

function updateSnoozeDuration() {
    var elSnooze = document.getElementById('snoozeDuration');
    if (!elSnooze) return;
    var val = parseInt(elSnooze.value) || 5;
    val = Math.max(1, Math.min(60, val));
    elSnooze.value = val;
    localStorage.setItem('snoozeDuration', val.toString());
    if (typeof Android !== 'undefined' && Android.setSnoozeDuration) {
        Android.setSnoozeDuration(val);
    }
}

function adjustSnoozeDuration(delta) {
    var elSnooze = document.getElementById('snoozeDuration');
    if (!elSnooze) return;
    var val = parseInt(elSnooze.value) || 5;
    val = Math.max(1, Math.min(60, val + delta));
    elSnooze.value = val;
    updateSnoozeDuration();
}

function loadFloatingSettings() {
    var cScale = localStorage.getItem('floatCollapsedScale') || '1.0';
    var cFormat = localStorage.getItem('collapsedTimerFormat') || 'default';
    var showEmpty = localStorage.getItem('showWhenEmpty') === 'true';
    var moveC = localStorage.getItem('alwaysMoveCollapsed') === 'true';
    var allowDragC = localStorage.getItem('allowDragCollapsed') !== 'false';
    var cX = localStorage.getItem('floatCollapsedX') || '100';
    var cY = localStorage.getItem('floatCollapsedY') || '100';

    var elCScale = document.getElementById('floatCollapsedScale');
    var elCFormat = document.getElementById('collapsedTimerFormat');
    var elCScaleVal = document.getElementById('collapsedScaleVal');
    var elShowEmpty = document.getElementById('showWhenEmpty');
    var elMoveC = document.getElementById('alwaysMoveCollapsed');
    var elAllowDragC = document.getElementById('allowDragCollapsed');
    var elCX = document.getElementById('floatCollapsedX');
    var elCY = document.getElementById('floatCollapsedY');

    if (elCScale) elCScale.value = cScale;
    if (elCFormat) elCFormat.value = cFormat;
    if (elCScaleVal) elCScaleVal.innerText = cScale;
    if (elShowEmpty) elShowEmpty.checked = showEmpty;
    if (elMoveC) elMoveC.checked = moveC;
    if (elAllowDragC) elAllowDragC.checked = allowDragC;
    if (elCX) elCX.value = cX;
    if (elCY) elCY.value = cY;
    if (typeof toggleFixedPositionInputs === 'function') toggleFixedPositionInputs('collapsed');

    var defaults = getDefaultFloatDimensions();
    var isCustomized = localStorage.getItem('isFloatingSizeCustomized') === 'true';
    var rawWidth = localStorage.getItem('floatWidth');
    var eWidth = (isCustomized && rawWidth) ? rawWidth : defaults.defaultWidth;
    var rawHeight = localStorage.getItem('floatHeight');
    var eHeight = (isCustomized && rawHeight) ? rawHeight : defaults.defaultHeight;
    var eScale = localStorage.getItem('floatExpandedScale') || '1.0';
    var expandOnUnlock = localStorage.getItem('expandOnUnlock') === 'true';
    var expandOnMelody = localStorage.getItem('expandOnMelody') === 'true';
    var moveE = localStorage.getItem('alwaysMoveExpanded') === 'true';
    var eX = localStorage.getItem('floatExpandedX') || '100';
    var eY = localStorage.getItem('floatExpandedY') || '100';
    var showClose = localStorage.getItem('showCloseButtonExpanded') === 'true';
    var keepService = localStorage.getItem('keepServiceOnClose') === 'true';
    var showCheckedToggle = localStorage.getItem('showCheckedToggle') === 'true';
    var showHistoryButton = localStorage.getItem('showHistoryButton') === 'true';
    var navType = localStorage.getItem('navType') || 'button';
    var menuActionDelay = localStorage.getItem('menuActionDelay') || '0';
    var allowDrag = localStorage.getItem('allowDrag') !== 'false';
    var scrollButtonType = localStorage.getItem('scrollButtonType') || 'scroll';
    var dCount = localStorage.getItem('displayTaskCount') || '3';
    var sCount = localStorage.getItem('scrollTaskCount') || '1';
    var hDelay = localStorage.getItem('checkedHideDelay') || '2';
    var retryInterval = localStorage.getItem('adRetryBaseInterval') || '5';

    var elEWidth = document.getElementById('floatWidth');
    var elEHeight = document.getElementById('floatHeight');
    var elEScale = document.getElementById('floatExpandedScale');
    var elEScaleVal = document.getElementById('expandedScaleVal');
    var elExpandOnUnlock = document.getElementById('expandOnUnlock');
    var elExpandOnMelody = document.getElementById('expandOnMelody');
    var elMoveE = document.getElementById('alwaysMoveExpanded');
    var elEX = document.getElementById('floatExpandedX');
    var elEY = document.getElementById('floatExpandedY');
    var elShowClose = document.getElementById('showCloseButtonExpanded');
    var elKeepService = document.getElementById('keepServiceOnClose');
    var elShowCheckedToggle = document.getElementById('showCheckedToggle');
    var elShowHistoryButton = document.getElementById('showHistoryButton');
    var elNavType = document.getElementById('navType');
    var elMenuDelay = document.getElementById('menuActionDelay');
    var elAllowDrag = document.getElementById('allowDrag');
    var elScrollBtnType = document.getElementById('scrollButtonType');
    var elDCount = document.getElementById('displayTaskCount');
    var elSCount = document.getElementById('scrollTaskCount');
    var elHDelay = document.getElementById('checkedHideDelay');
    var elRetryInterval = document.getElementById('adRetryBaseInterval');

    if (elEWidth) elEWidth.value = eWidth;
    if (elEHeight) elEHeight.value = eHeight;
    if (elEScale) elEScale.value = eScale;
    if (elEScaleVal) elEScaleVal.innerText = eScale;
    if (elExpandOnUnlock) elExpandOnUnlock.checked = expandOnUnlock;
    if (elExpandOnMelody) elExpandOnMelody.checked = expandOnMelody;
    if (elMoveE) elMoveE.checked = moveE;
    if (elEX) elEX.value = eX;
    if (elEY) elEY.value = eY;
    if (elShowClose) elShowClose.checked = showClose;
    if (elKeepService) elKeepService.checked = keepService;
    if (elShowCheckedToggle) elShowCheckedToggle.checked = showCheckedToggle;
    if (elShowHistoryButton) elShowHistoryButton.checked = showHistoryButton;
    if (elNavType) elNavType.value = navType;
    if (elMenuDelay) elMenuDelay.value = menuActionDelay;
    if (elAllowDrag) elAllowDrag.checked = allowDrag;
    if (elScrollBtnType) elScrollBtnType.value = scrollButtonType;
    if (elDCount) elDCount.value = dCount;
    if (elSCount) elSCount.value = sCount;
    if (elHDelay) elHDelay.value = hDelay;
    if (elRetryInterval) elRetryInterval.value = retryInterval;
    var elRecheckInterval = document.getElementById('recheckInterval');
    if (elRecheckInterval) elRecheckInterval.value = localStorage.getItem('recheckInterval') || '0';
    if (typeof toggleFixedPositionInputs === 'function') toggleFixedPositionInputs('expanded');

    if (typeof setupDraggableLabel === 'function') {
        setupDraggableLabel('labelFloatCollapsedX', 'floatCollapsedX', 'collapsed');
        setupDraggableLabel('labelFloatCollapsedY', 'floatCollapsedY', 'collapsed');
        setupDraggableLabel('labelFloatWidth', 'floatWidth', 'expanded');
        setupDraggableLabel('labelFloatHeight', 'floatHeight', 'expanded');
        setupDraggableLabel('labelFloatExpandedX', 'floatExpandedX', 'expanded');
        setupDraggableLabel('labelFloatExpandedY', 'floatExpandedY', 'expanded');
    }

    if (typeof updateFloatingSettingsVisibility === 'function') updateFloatingSettingsVisibility();
    updateStorageUsage();
    if (typeof renderColorRules === 'function') renderColorRules();
}

function updateFloatingSettingsVisibility() {
    var scrollButtonType = document.getElementById('scrollButtonType') ? document.getElementById('scrollButtonType').value : null;
    var navType = document.getElementById('navType') ? document.getElementById('navType').value : null;
    var displayTaskCountContainer = document.getElementById('displayTaskCountContainer');
    var scrollTaskCountContainer = document.getElementById('scrollTaskCountContainer');
    var menuActionDelayContainer = document.getElementById('menuActionDelayContainer');

    if (scrollButtonType === 'scroll') {
        if (displayTaskCountContainer) displayTaskCountContainer.style.display = 'none';
        if (scrollTaskCountContainer) scrollTaskCountContainer.style.display = 'none';
    } else {
        if (displayTaskCountContainer) displayTaskCountContainer.style.display = 'block';
        if (scrollTaskCountContainer) scrollTaskCountContainer.style.display = 'block';
    }

    if (menuActionDelayContainer) {
        menuActionDelayContainer.style.display = (navType === 'menu') ? 'block' : 'none';
    }
}

function setupDraggableLabel(labelId, inputId, mode) {
    var label = document.getElementById(labelId);
    var input = document.getElementById(inputId);
    if (!label || !input) return;
    var startY, startVal;

    var onMove = function(e) {
        var clientY = e.touches ? e.touches[0].clientY : e.clientY;
        var delta = startY - clientY;
        input.value = Math.max(0, startVal + delta);
        saveFloatingSettings(mode);
    };

    var onEnd = function() {
        document.removeEventListener('mousemove', onMove);
        document.removeEventListener('mouseup', onEnd);
        document.removeEventListener('touchmove', onMove);
        document.removeEventListener('touchend', onEnd);
    };

    label.onmousedown = label.ontouchstart = function(e) {
        startY = e.touches ? e.touches[0].clientY : e.clientY;
        startVal = parseInt(input.value) || 0;

        if (typeof Android !== 'undefined' && Android.startFloatingWindow) {
            Android.startFloatingWindow();
            if (typeof toggleFloatingExpand === 'function') toggleFloatingExpand(mode === 'expanded');
        }

        document.addEventListener('mousemove', onMove);
        document.addEventListener('mouseup', onEnd);
        document.addEventListener('touchmove', onMove, { passive: false });
        document.addEventListener('touchend', onEnd);
        if (e.cancelable) e.preventDefault();
    };
}

function adjustDisplayTaskCount(delta) {
    var input = document.getElementById('displayTaskCount');
    if (!input) return;
    var val = parseInt(input.value) || 1;
    val = Math.max(1, Math.min(10, val + delta));
    input.value = val;

    var scrollInput = document.getElementById('scrollTaskCount');
    if (scrollInput) {
        scrollInput.max = val;
        if (parseInt(scrollInput.value) > val) scrollInput.value = val;
    }
    saveFloatingSettings('expanded');
}

function adjustScrollTaskCount(delta) {
    var input = document.getElementById('scrollTaskCount');
    var displayInput = document.getElementById('displayTaskCount');
    if (!input || !displayInput) return;
    var dVal = parseInt(displayInput.value) || 1;
    var val = parseInt(input.value) || 1;
    val = Math.max(1, Math.min(dVal, val + delta));
    input.value = val;
    saveFloatingSettings('expanded');
}

function adjustMenuActionDelay(delta) {
    var input = document.getElementById('menuActionDelay');
    if (!input) return;
    var val = parseInt(input.value) || 0;
    val = Math.max(0, Math.min(10, val + delta));
    input.value = val;
    saveFloatingSettings('expanded');
}

function adjustCheckedHideDelay(delta) {
    var input = document.getElementById('checkedHideDelay');
    if (!input) return;
    var val = parseInt(input.value) || 0;
    val = Math.max(0, Math.min(60, val + delta));
    input.value = val;
    saveFloatingSettings('expanded', true);
}

function adjustAdRetryInterval(delta) {
    var input = document.getElementById('adRetryBaseInterval');
    if (!input) return;
    var val = parseInt(input.value) || 2;
    val = Math.max(2, Math.min(60, val + delta));
    input.value = val;
    saveFloatingSettings(undefined, true);
}

function adjustRecheckInterval(delta) {
    var input = document.getElementById('recheckInterval');
    if (!input) return;
    var val = parseInt(input.value) || 0;
    val = Math.max(0, Math.min(1440, val + delta));
    input.value = val;
    updateInterval();
}

function saveFloatingSettings(targetMode, skipStartWindow) {
    if (skipStartWindow === undefined) skipStartWindow = false;
    var elCScale = document.getElementById('floatCollapsedScale');
    var elCFormat = document.getElementById('collapsedTimerFormat');
    var elShowEmpty = document.getElementById('showWhenEmpty');
    var elMoveC = document.getElementById('alwaysMoveCollapsed');
    var elAllowDragC = document.getElementById('allowDragCollapsed');
    var elCX = document.getElementById('floatCollapsedX');
    var elCY = document.getElementById('floatCollapsedY');

    if (elCScale) localStorage.setItem('floatCollapsedScale', elCScale.value);
    if (elCFormat) localStorage.setItem('collapsedTimerFormat', elCFormat.value);
    if (elShowEmpty) localStorage.setItem('showWhenEmpty', elShowEmpty.checked);
    if (elMoveC) localStorage.setItem('alwaysMoveCollapsed', elMoveC.checked);
    if (elAllowDragC) localStorage.setItem('allowDragCollapsed', elAllowDragC.checked);
    if (elCX) localStorage.setItem('floatCollapsedX', elCX.value);
    if (elCY) localStorage.setItem('floatCollapsedY', elCY.value);

    var elWidth = document.getElementById('floatWidth');
    var elHeight = document.getElementById('floatHeight');
    var elEScale = document.getElementById('floatExpandedScale');
    var elMoveE = document.getElementById('alwaysMoveExpanded');
    var elEX = document.getElementById('floatExpandedX');
    var elEY = document.getElementById('floatExpandedY');
    var elShowClose = document.getElementById('showCloseButtonExpanded');
    var elKeepService = document.getElementById('keepServiceOnClose');
    var elShowCheckedToggle = document.getElementById('showCheckedToggle');
    var elShowHistoryButton = document.getElementById('showHistoryButton');
    var elNavType = document.getElementById('navType');
    var elMenuDelay = document.getElementById('menuActionDelay');
    var elAllowDrag = document.getElementById('allowDrag');
    var elScrollBtnType = document.getElementById('scrollButtonType');
    var elExpandOnUnlock = document.getElementById('expandOnUnlock');
    var elExpandOnMelody = document.getElementById('expandOnMelody');

    if (elWidth) {
        localStorage.setItem('floatWidth', elWidth.value);
        localStorage.setItem('isFloatingSizeCustomized', 'true');
    }
    if (elHeight) {
        localStorage.setItem('floatHeight', elHeight.value);
        localStorage.setItem('isFloatingSizeCustomized', 'true');
    }
    if (elEScale) localStorage.setItem('floatExpandedScale', elEScale.value);
    if (elExpandOnUnlock) localStorage.setItem('expandOnUnlock', elExpandOnUnlock.checked);
    if (elExpandOnMelody) localStorage.setItem('expandOnMelody', elExpandOnMelody.checked);
    if (elMoveE) localStorage.setItem('alwaysMoveExpanded', elMoveE.checked);
    if (elEX) localStorage.setItem('floatExpandedX', elEX.value);
    if (elEY) localStorage.setItem('floatExpandedY', elEY.value);
    if (elShowClose) localStorage.setItem('showCloseButtonExpanded', elShowClose.checked);
    if (elKeepService) localStorage.setItem('keepServiceOnClose', elKeepService.checked);
    if (elShowCheckedToggle) localStorage.setItem('showCheckedToggle', elShowCheckedToggle.checked);
    if (elShowHistoryButton) localStorage.setItem('showHistoryButton', elShowHistoryButton.checked);
    if (elNavType) localStorage.setItem('navType', elNavType.value);
    if (elMenuDelay) localStorage.setItem('menuActionDelay', elMenuDelay.value.toString());
    if (elAllowDrag) localStorage.setItem('allowDrag', elAllowDrag.checked);
    if (elScrollBtnType) localStorage.setItem('scrollButtonType', elScrollBtnType.value);

    var dInput = document.getElementById('displayTaskCount');
    var sInput = document.getElementById('scrollTaskCount');
    var hInput = document.getElementById('checkedHideDelay');
    var retryInput = document.getElementById('adRetryBaseInterval');
    var recheckInput = document.getElementById('recheckInterval');

    var dCount = parseInt(localStorage.getItem('displayTaskCount') || "3");
    var sCount = parseInt(localStorage.getItem('scrollTaskCount') || "1");
    var hDelay = parseInt(localStorage.getItem('checkedHideDelay') || "2");
    var retryInterval = parseInt(localStorage.getItem('adRetryBaseInterval') || "5");
    var recheckIntervalVal = parseInt(localStorage.getItem('recheckInterval') || "0");

    if (dInput) {
        dCount = Math.max(1, Math.min(10, parseInt(dInput.value) || 1));
        dInput.value = dCount;
        localStorage.setItem('displayTaskCount', dCount.toString());
    }
    if (sInput) {
        sCount = Math.max(1, Math.min(dCount, parseInt(sInput.value) || 1));
        sInput.value = sCount; sInput.max = dCount;
        localStorage.setItem('scrollTaskCount', sCount.toString());
    }
    if (hInput) {
        hDelay = Math.max(0, Math.min(60, parseInt(hInput.value) || 0));
        hInput.value = hDelay;
        localStorage.setItem('checkedHideDelay', hDelay.toString());
    }
    if (retryInput) {
        retryInterval = Math.max(2, Math.min(60, parseInt(retryInput.value) || 5));
        retryInput.value = retryInterval;
        localStorage.setItem('adRetryBaseInterval', retryInterval.toString());
    }
    if (recheckInput) {
        recheckIntervalVal = Math.max(0, Math.min(1440, parseInt(recheckInput.value) || 0));
        recheckInput.value = recheckIntervalVal;
        localStorage.setItem('recheckInterval', recheckIntervalVal.toString());
    }

    if (typeof displayTaskCount !== 'undefined') displayTaskCount = dCount;
    if (typeof scrollTaskCount !== 'undefined') scrollTaskCount = sCount;
    if (typeof checkedHideDelay !== 'undefined') checkedHideDelay = hDelay;
    if (typeof adRetryBaseInterval !== 'undefined') adRetryBaseInterval = retryInterval;

    if (typeof Android !== 'undefined' && Android.setIntervalAlarm) {
        Android.setIntervalAlarm(recheckIntervalVal);
    }

    updateFloatingSettingsVisibility();
    updateStorageUsage();

    if (typeof Android !== 'undefined') {
        if (Android.updateFloatingSettingsExtended) {
            Android.updateFloatingSettingsExtended(
                parseInt(localStorage.getItem('floatCollapsedX') || "100"),
                parseInt(localStorage.getItem('floatCollapsedY') || "100"),
                parseFloat(localStorage.getItem('floatCollapsedScale') || "1.0"),
                localStorage.getItem('showWhenEmpty') === 'true',
                localStorage.getItem('alwaysMoveCollapsed') === 'true',
                parseInt(localStorage.getItem('floatExpandedX') || "100"),
                parseInt(localStorage.getItem('floatExpandedY') || "100"),
                parseFloat(localStorage.getItem('floatExpandedScale') || "1.0"),
                localStorage.getItem('alwaysMoveExpanded') === 'true',
                (function() {
                    var defaults = getDefaultFloatDimensions();
                    var isC = localStorage.getItem('isFloatingSizeCustomized') === 'true';
                    var w = localStorage.getItem('floatWidth');
                    return (isC && w) ? parseInt(w) : defaults.defaultWidth;
                })(),
                (function() {
                    var defaults = getDefaultFloatDimensions();
                    var isC = localStorage.getItem('isFloatingSizeCustomized') === 'true';
                    var h = localStorage.getItem('floatHeight');
                    return (isC && h) ? parseInt(h) : defaults.defaultHeight;
                })(),
                localStorage.getItem('showCloseButtonExpanded') === 'true',
                dCount, sCount,
                localStorage.getItem('showCheckedToggle') === 'true',
                localStorage.getItem('scrollButtonType') || 'scroll',
                localStorage.getItem('allowDrag') !== 'false',
                localStorage.getItem('allowDragCollapsed') !== 'false',
                localStorage.getItem('showHistoryButton') === 'true',
                localStorage.getItem('navType') || 'button',
                localStorage.getItem('keepServiceOnClose') === 'true',
                parseInt(localStorage.getItem('menuActionDelay') || "0"),
                hDelay,
                localStorage.getItem('expandOnUnlock') === 'true',
                localStorage.getItem('expandOnMelody') === 'true',
                localStorage.getItem('isFloatingSizeCustomized') === 'true',
                localStorage.getItem('collapsedTimerFormat') || 'default'
            );
        }
        if (!skipStartWindow && Android.startFloatingWindow) Android.startFloatingWindow();
        if (targetMode === 'collapsed') {
            if (typeof toggleFloatingExpand === 'function') toggleFloatingExpand(false);
        } else if (targetMode === 'expanded') {
            if (typeof toggleFloatingExpand === 'function') toggleFloatingExpand(true);
        }
    }
}

function getDefaultFloatDimensions() {
    var defaultX = 100; var defaultY = 100; var defaultWidth = 300; var defaultHeight = 180;
    if (typeof Android !== 'undefined' && Android.getDisplayMetrics) {
        try {
            var metrics = JSON.parse(Android.getDisplayMetrics());
            var density = metrics.density || 1;
            var widthPx = metrics.widthPixels;
            defaultWidth = Math.floor(widthPx * 0.9);
            defaultX = Math.floor((widthPx - defaultWidth) / 2);
            defaultY = Math.floor(100 * density);
            defaultHeight = Math.floor(180 * density);
        } catch(e) {}
    }
    return { defaultX: defaultX, defaultY: defaultY, defaultWidth: defaultWidth, defaultHeight: defaultHeight };
}

function resetFloatingSettings() {
    localStorage.setItem('isFloatingSizeCustomized', 'false');
    var defaults = getDefaultFloatDimensions();
    var defaultX = defaults.defaultX;
    var defaultY = defaults.defaultY;
    var defaultWidth = defaults.defaultWidth;
    var defaultHeight = defaults.defaultHeight;
    var setVal = function(id, val) { var el = document.getElementById(id); if (el) el.value = val; };
    var setChecked = function(id, val) { var el = document.getElementById(id); if (el) el.checked = val; };
    setVal('floatCollapsedScale', 1.0); setVal('collapsedTimerFormat', 'default'); setChecked('showWhenEmpty', false); setChecked('alwaysMoveCollapsed', false); setChecked('allowDragCollapsed', true);
    setVal('floatCollapsedX', defaultX); setVal('floatCollapsedY', defaultY);
    setVal('floatWidth', defaultWidth); setVal('floatHeight', defaultHeight); setVal('floatExpandedScale', 1.0);
    setChecked('alwaysMoveExpanded', false); setVal('floatExpandedX', defaultX); setVal('floatExpandedY', defaultY);
    setChecked('showCloseButtonExpanded', false); setChecked('keepServiceOnClose', false); setChecked('showCheckedToggle', false); setChecked('showHistoryButton', false);
    setVal('navType', 'button'); setVal('menuActionDelay', 0); setChecked('allowDrag', true);
    setVal('scrollButtonType', 'scroll'); setVal('displayTaskCount', 1); setVal('scrollTaskCount', 1); setVal('checkedHideDelay', 2);
    setVal('adRetryBaseInterval', 5); setVal('recheckInterval', 0);
    updateFloatingSettingsVisibility(); updateStorageUsage(); saveFloatingSettings();
}

function updateInterval() {
    var input = document.getElementById('recheckInterval');
    if (!input) return;
    var interval = input.value;
    localStorage.setItem('recheckInterval', interval);
    if (typeof Android !== 'undefined' && Android.setIntervalAlarm) {
        Android.setIntervalAlarm(parseInt(interval));
    }
}

function updateCalendarMark() {
    var input = document.getElementById('calendarMarkInput');
    var mark = (input ? input.value : "") || '⭕';
    calendarMark = mark;
    localStorage.setItem('calendarMark', mark);
    if (typeof currentCalendarTaskId !== 'undefined' && currentCalendarTaskId !== null) {
        if (typeof renderCalendar === 'function') renderCalendar(currentCalendarTaskId, currentCalendarDate);
    }
}

function addColorRule() {
    if (typeof bgThresholds !== 'undefined') {
        bgThresholds.push({ threshold: 300, bgColor: '#ffffff', textColor: '#333333' });
        saveColorRules();
    }
}

function removeColorRule(index) {
    showModal(getTranslation('msg_rule_delete_confirm'), {
        onConfirm: function() {
            if (typeof bgThresholds !== 'undefined') {
                bgThresholds.splice(index, 1);
                saveColorRules();
            }
        }
    });
}

function saveColorRules() {
    if (typeof bgThresholds !== 'undefined') {
        bgThresholds.sort(function(a, b) { return a.threshold - b.threshold; });
        localStorage.setItem('bgThresholds', JSON.stringify(bgThresholds));
    }
    if (typeof render === 'function') render();
    renderColorRules();
}

function updateColorRule(index, field, value) {
    if (typeof bgThresholds !== 'undefined') {
        if (field === 'threshold') bgThresholds[index][field] = parseInt(value) || 0;
        else bgThresholds[index][field] = value;
        localStorage.setItem('bgThresholds', JSON.stringify(bgThresholds));
    }
    if (typeof render === 'function') render();
    var previews = document.querySelectorAll('.color-preview-hex');
    if (previews[index] && typeof bgThresholds !== 'undefined') {
        previews[index].style.backgroundColor = bgThresholds[index].bgColor;
        previews[index].style.color = bgThresholds[index].textColor;
        previews[index].innerHTML = '<div>' + bgThresholds[index].bgColor.toUpperCase() + '</div><div>' + bgThresholds[index].textColor.toUpperCase() + '</div>';
    }
}

function renderColorRules() {
    var list = document.getElementById('colorRulesList');
    if (!list || typeof bgThresholds === 'undefined') return;
    list.innerHTML = bgThresholds.map(function(rule, index) {
        var mins = Math.floor(rule.threshold / 60);
        return '<div class="color-rule-item">' +
            '<div class="color-input-wrapper"><span class="color-input-label">' + getTranslation('label_bg_color') + '</span><input type="color" value="' + rule.bgColor + '" onchange="updateColorRule(' + index + ', \'bgColor\', this.value)"></div>' +
            '<div class="color-input-wrapper"><span class="color-input-label">' + getTranslation('label_text_color') + '</span><input type="color" value="' + rule.textColor + '" onchange="updateColorRule(' + index + ', \'textColor\', this.value)"></div>' +
            '<div class="threshold-input-group"><input type="number" class="threshold-input" value="' + mins + '" onchange="updateColorRule(' + index + ', \'threshold\', this.value * 60)" onblur="saveColorRules()"><span style="font-size: 12px;">' + getTranslation('label_threshold') + '</span></div>' +
            '<div class="color-preview-hex" style="background-color: ' + rule.bgColor + '; color: ' + rule.textColor + '; border: 1px solid #ddd;"><div>' + rule.bgColor.toUpperCase() + '</div><div>' + rule.textColor.toUpperCase() + '</div></div>' +
            '<button class="btn-icon" onclick="removeColorRule(' + index + ')">🗑️</button></div>';
    }).join('');
}

function toggleFixedPositionInputs(mode) {
    var checkbox = document.getElementById(mode === 'collapsed' ? 'alwaysMoveCollapsed' : 'alwaysMoveExpanded');
    var container = document.getElementById(mode === 'collapsed' ? 'collapsedPositionInputs' : 'expandedPositionInputs');
    if (checkbox && container) container.style.display = checkbox.checked ? 'flex' : 'none';
}

window.updateStorageUsage = updateStorageUsage;
window.openFloatingSettings = openFloatingSettings;
window.openAdRetryInfo = openAdRetryInfo;
window.openNewTaskSettings = openNewTaskSettings;
window.openMelodySettings = openMelodySettings;
window.openPermissionsScreen = openPermissionsScreen;
window.openDataManagementScreen = openDataManagementScreen;
window.openRewardsScreen = openRewardsScreen;
window.openDeveloperSettings = openDeveloperSettings;
window.unlockPremium = unlockPremium;
window.deactivatePremium = deactivatePremium;
function getHistorySettingValue(key) {
    const val = localStorage.getItem(key);
    if (val === 'hide') return 'hide';
    if (val === 'delete') return 'delete';
    return 'show';
}
window.getHistorySettingValue = getHistorySettingValue;

function loadHistorySettings() {
    const setSelected = (id, key) => {
        const el = document.getElementById(id);
        if (el) {
            el.value = getHistorySettingValue(key);
        }
    };
    setSelected('historyCoin', 'history_setting_coin');
    setSelected('historyRepeat', 'history_setting_repeat');
    setSelected('historyNotification', 'history_setting_notification');
    setSelected('historySnooze', 'history_setting_snooze');
    setSelected('historyStop', 'history_setting_stop');
}
window.loadHistorySettings = loadHistorySettings;

function purgeAutoDeletedHistory() {
    if (typeof history === 'undefined' || !Array.isArray(history)) return;
    const initialLen = history.length;
    history = history.filter(h => {
        const type = h.type || '';
        const eventName = h.eventName || '';

        if ((type.includes('coin') || eventName.includes('コイン')) && getHistorySettingValue('history_setting_coin') === 'delete') return false;
        if ((type === 'reminder' || type === 'repeat' || eventName.includes('リピート')) && getHistorySettingValue('history_setting_repeat') === 'delete') return false;
        if ((type === 'timer_expired' || eventName.includes('通知')) && getHistorySettingValue('history_setting_notification') === 'delete') return false;
        if ((type === 'snooze' || eventName.includes('スヌーズ')) && getHistorySettingValue('history_setting_snooze') === 'delete') return false;
        if ((type === 'stop' || eventName.includes('ストップ')) && getHistorySettingValue('history_setting_stop') === 'delete') return false;
        return true;
    });
    if (history.length !== initialLen) {
        window.history = history;
        if (typeof saveTasks === 'function') saveTasks();
        if (typeof renderHistory === 'function') renderHistory();
    }
}
window.purgeAutoDeletedHistory = purgeAutoDeletedHistory;

function saveHistorySettings() {
    const getSelected = (id, key) => {
        const el = document.getElementById(id);
        if (el) {
            const val = el.value || 'show';
            localStorage.setItem(key, val);
            if (typeof Android !== 'undefined' && Android.setHistorySetting) {
                Android.setHistorySetting(key, val);
            }
        }
    };
    getSelected('historyCoin', 'history_setting_coin');
    getSelected('historyRepeat', 'history_setting_repeat');
    getSelected('historyNotification', 'history_setting_notification');
    getSelected('historySnooze', 'history_setting_snooze');
    getSelected('historyStop', 'history_setting_stop');

    purgeAutoDeletedHistory();
}
window.saveHistorySettings = saveHistorySettings;

window.openHistorySettings = openHistorySettings;
window.updateNewTaskSettings = updateNewTaskSettings;
window.loadMelodySettings = loadMelodySettings;
window.updateMaxMelodyDuration = updateMaxMelodyDuration;
window.adjustMaxMelodyDuration = adjustMaxMelodyDuration;
window.updateMelodyAudioSettings = updateMelodyAudioSettings;
window.updateSnoozeDuration = updateSnoozeDuration;
window.loadDebugModeSettings = function() {
    var isDebug = localStorage.getItem('debugMode') === 'true';
    var toggle = document.getElementById('debugModeToggle');
    if (toggle) toggle.checked = isDebug;
};
window.toggleDebugMode = function() {
    var toggle = document.getElementById('debugModeToggle');
    if (toggle) {
        localStorage.setItem('debugMode', toggle.checked.toString());
    }
};
window.adjustSnoozeDuration = adjustSnoozeDuration;
window.loadFloatingSettings = loadFloatingSettings;
window.updateFloatingSettingsVisibility = updateFloatingSettingsVisibility;
window.adjustDisplayTaskCount = adjustDisplayTaskCount;
window.adjustScrollTaskCount = adjustScrollTaskCount;
window.adjustMenuActionDelay = adjustMenuActionDelay;
window.adjustCheckedHideDelay = adjustCheckedHideDelay;
window.adjustAdRetryInterval = adjustAdRetryInterval;
window.adjustRecheckInterval = adjustRecheckInterval;
window.saveFloatingSettings = saveFloatingSettings;
window.resetFloatingSettings = resetFloatingSettings;
window.updateInterval = updateInterval;
window.updateCalendarMark = updateCalendarMark;
window.addColorRule = addColorRule;
window.removeColorRule = removeColorRule;
window.saveColorRules = saveColorRules;
window.updateColorRule = updateColorRule;
window.renderColorRules = renderColorRules;
window.toggleFixedPositionInputs = toggleFixedPositionInputs;
