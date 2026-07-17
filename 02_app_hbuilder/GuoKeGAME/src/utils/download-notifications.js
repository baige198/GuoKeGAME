import { getActiveDownloadTask, removeActiveDownloadTask } from './download-tasks';
import { removeDownloadRecord, saveDownloadRecord } from './downloads';

const CHANNEL_ID = 'guoke_game_downloads_v2';
const CHANNEL_NAME = '\u6e38\u620f\u4e0b\u8f7d';
const ACTION_PREFIX = 'com.guokegame.download.';
const ACTION_OPEN = `${ACTION_PREFIX}OPEN`;
const ACTION_PAUSE = `${ACTION_PREFIX}PAUSE`;
const ACTION_RESUME = `${ACTION_PREFIX}RESUME`;
const ACTION_CANCEL = `${ACTION_PREFIX}CANCEL`;

const registry = {};

let androidReady = false;
let androidFailed = false;
let androidContext = null;
let androidContextClass = null;
let notificationManager = null;
let notificationBuilderClass = null;
let pendingIntentClass = null;
let intentClass = null;
let intentFilterClass = null;
let receiver = null;
let pendingPermissionRecord = null;
const pushFallbackShown = {};

function downloadId(value) {
  return String(value || '').trim();
}

function notificationId(id) {
  const text = downloadId(id);
  let hash = 0;
  for (let index = 0; index < text.length; index += 1) {
    hash = ((hash << 5) - hash + text.charCodeAt(index)) | 0;
  }
  return Math.abs(hash || 1) + 43000;
}

function isAndroidApp() {
  return typeof plus !== 'undefined'
    && plus.android
    && plus.os
    && String(plus.os.name || '').toLowerCase() === 'android';
}

function getSdkInt() {
  try {
    const version = plus.android.importClass('android.os.Build$VERSION');
    return Number(version.SDK_INT) || 0;
  } catch (error) {
    return 0;
  }
}

function hasNotificationPermission() {
  try {
    if (getSdkInt() < 33) {
      return true;
    }
    const permission = 'android.permission.POST_NOTIFICATIONS';
    const activity = plus.android.runtimeMainActivity();
    if (activity && typeof activity.checkSelfPermission === 'function') {
      return activity.checkSelfPermission(permission) === 0;
    }
    if (androidContext && typeof androidContext.checkSelfPermission === 'function') {
      return androidContext.checkSelfPermission(permission) === 0;
    }
    if (plus.android && typeof plus.android.checkPermission === 'function') {
      const state = plus.android.checkPermission(permission);
      return state === 'authorized' || state === 'granted';
    }
  } catch (error) {
  }
  return getSdkInt() < 33;
}

function requestNotificationPermission(record = null) {
  try {
    const sdk = getSdkInt();
    if (sdk < 33 || hasNotificationPermission()) {
      return;
    }
    const permission = 'android.permission.POST_NOTIFICATIONS';
    pendingPermissionRecord = record || pendingPermissionRecord;
    if (plus.android && typeof plus.android.requestPermissions === 'function') {
      plus.android.requestPermissions([permission], () => {
        setTimeout(() => {
          if (pendingPermissionRecord && hasNotificationPermission()) {
            const next = pendingPermissionRecord;
            pendingPermissionRecord = null;
            renderAndroidNotification(next);
          }
        }, 300);
      }, () => {});
      return;
    }
    const activity = plus.android.runtimeMainActivity();
    if (activity && typeof activity.requestPermissions === 'function') {
      activity.requestPermissions([permission], 7108);
      setTimeout(() => {
        if (pendingPermissionRecord && hasNotificationPermission()) {
          const next = pendingPermissionRecord;
          pendingPermissionRecord = null;
          renderAndroidNotification(next);
        }
      }, 1200);
    }
  } catch (error) {
  }
}

function ensureAndroidNotification() {
  if (androidReady) {
    return true;
  }
  if (androidFailed || !isAndroidApp()) {
    return false;
  }
  try {
    const main = plus.android.runtimeMainActivity();
    androidContext = main.getApplicationContext ? main.getApplicationContext() : main;
    intentClass = plus.android.importClass('android.content.Intent');
    intentFilterClass = plus.android.importClass('android.content.IntentFilter');
    pendingIntentClass = plus.android.importClass('android.app.PendingIntent');
    notificationBuilderClass = plus.android.importClass('android.app.Notification$Builder');
    androidContextClass = plus.android.importClass('android.content.Context');
    notificationManager = androidContext.getSystemService(androidContextClass.NOTIFICATION_SERVICE);

    if (getSdkInt() >= 26) {
      const channelClass = plus.android.importClass('android.app.NotificationChannel');
      const managerClass = plus.android.importClass('android.app.NotificationManager');
      const channel = new channelClass(CHANNEL_ID, CHANNEL_NAME, managerClass.IMPORTANCE_DEFAULT);
      channel.setDescription('GUOKEGAME \u6e38\u620f\u4e0b\u8f7d\u8fdb\u5ea6');
      channel.enableVibration(false);
      notificationManager.createNotificationChannel(channel);
    }
    ensureReceiver();
    requestNotificationPermission();
    androidReady = true;
    return true;
  } catch (error) {
    androidFailed = true;
    return false;
  }
}

function ensureReceiver() {
  if (receiver || !intentFilterClass || !androidContext) {
    return;
  }
  const filter = new intentFilterClass();
  [ACTION_OPEN, ACTION_PAUSE, ACTION_RESUME, ACTION_CANCEL].forEach((action) => filter.addAction(action));
  try {
    receiver = plus.android.implements('android.content.BroadcastReceiver', {
      onReceive: (context, intent) => {
        const action = intent.getAction();
        const id = intent.getStringExtra('downloadId');
        handleNotificationAction(action, id);
      }
    });
    if (getSdkInt() >= 33 && androidContextClass) {
      androidContext.registerReceiver(receiver, filter, androidContextClass.RECEIVER_NOT_EXPORTED || 4);
    } else {
      androidContext.registerReceiver(receiver, filter);
    }
  } catch (error) {
    receiver = null;
  }
}

function pendingFlags() {
  const updateCurrent = pendingIntentClass.FLAG_UPDATE_CURRENT || 134217728;
  const immutable = getSdkInt() >= 23 ? (pendingIntentClass.FLAG_IMMUTABLE || 67108864) : 0;
  return updateCurrent | immutable;
}

function createBroadcastIntent(action, id, requestOffset = 0) {
  const intent = new intentClass(action);
  intent.setPackage(androidContext.getPackageName());
  intent.putExtra('downloadId', downloadId(id));
  return pendingIntentClass.getBroadcast(androidContext, notificationId(id) + requestOffset, intent, pendingFlags());
}

function createOpenIntent(id) {
  try {
    const launchIntent = androidContext.getPackageManager().getLaunchIntentForPackage(androidContext.getPackageName());
    if (launchIntent) {
      launchIntent.putExtra('downloadId', downloadId(id));
      launchIntent.addFlags(intentClass.FLAG_ACTIVITY_SINGLE_TOP || 536870912);
      return pendingIntentClass.getActivity(androidContext, notificationId(id), launchIntent, pendingFlags());
    }
  } catch (error) {
  }
  return createBroadcastIntent(ACTION_OPEN, id, 9);
}

function getAppIconResource() {
  try {
    const appInfo = androidContext.getApplicationInfo();
    if (appInfo && appInfo.icon) {
      return appInfo.icon;
    }
    return androidContext.getResources().getIdentifier('icon', 'drawable', androidContext.getPackageName());
  } catch (error) {
    return 0;
  }
}

function getSmallIcon() {
  return getAppIconResource() || 17301633;
}

function getLargeIcon() {
  try {
    const iconId = getAppIconResource();
    if (!iconId) {
      return null;
    }
    const bitmapFactory = plus.android.importClass('android.graphics.BitmapFactory');
    return bitmapFactory.decodeResource(androidContext.getResources(), iconId);
  } catch (error) {
    return null;
  }
}

function buildBuilder() {
  if (getSdkInt() >= 26) {
    return new notificationBuilderClass(androidContext, CHANNEL_ID);
  }
  return new notificationBuilderClass(androidContext);
}

function statusText(status, progress) {
  if (status === 'paused') {
    return `\u5df2\u6682\u505c ${progress || 0}%`;
  }
  if (status === 'completed') {
    return '\u4e0b\u8f7d\u5b8c\u6210\uff0c\u70b9\u51fb\u8fdb\u5165\u5b89\u88c5';
  }
  if (status === 'failed') {
    return '\u4e0b\u8f7d\u5931\u8d25\uff0c\u8bf7\u56de\u5230\u5e94\u7528\u91cd\u8bd5';
  }
  if (status === 'cancelled') {
    return '\u4e0b\u8f7d\u5df2\u53d6\u6d88';
  }
  return `\u4e0b\u8f7d\u4e2d ${progress || 0}%`;
}

function renderAndroidNotification(record = {}) {
  if (!ensureAndroidNotification()) {
    return;
  }
  const id = downloadId(record.id);
  if (!id) {
    return;
  }
  if (!hasNotificationPermission()) {
    requestNotificationPermission(record);
    return;
  }
  try {
    const progress = Math.max(0, Math.min(100, Number(record.progress) || 0));
    const status = record.status || 'downloading';
    const title = record.title || 'GUOKEGAME \u4e0b\u8f7d\u4efb\u52a1';
    const builder = buildBuilder();
    const icon = getSmallIcon();
    const largeIcon = getLargeIcon();
    builder.setSmallIcon(icon);
    if (largeIcon && typeof builder.setLargeIcon === 'function') {
      builder.setLargeIcon(largeIcon);
    }
    builder.setContentTitle(title);
    builder.setContentText(statusText(status, progress));
    builder.setTicker(title);
    builder.setOnlyAlertOnce(true);
    builder.setShowWhen(false);
    try {
      const colorClass = plus.android.importClass('android.graphics.Color');
      builder.setColor(colorClass.rgb(0, 192, 170));
      if (typeof builder.setSubText === 'function') {
        builder.setSubText('GUOKEGAME');
      }
    } catch (colorError) {
    }
    if (typeof builder.setPriority === 'function') {
      builder.setPriority(-1);
    }
    if (typeof builder.setCategory === 'function') {
      builder.setCategory('progress');
    }
    builder.setContentIntent(createOpenIntent(id));
    builder.setOngoing(status === 'downloading');
    builder.setAutoCancel(status === 'completed' || status === 'failed' || status === 'cancelled');

    if (status === 'downloading' || status === 'paused') {
      builder.setProgress(100, progress, false);
    } else {
      builder.setProgress(0, 0, false);
    }

    try {
      if (status === 'downloading') {
        builder.addAction(icon, '\u6682\u505c', createBroadcastIntent(ACTION_PAUSE, id, 1));
        builder.addAction(icon, '\u53d6\u6d88', createBroadcastIntent(ACTION_CANCEL, id, 2));
      } else if (status === 'paused') {
        builder.addAction(icon, '\u7ee7\u7eed', createBroadcastIntent(ACTION_RESUME, id, 3));
        builder.addAction(icon, '\u53d6\u6d88', createBroadcastIntent(ACTION_CANCEL, id, 4));
      } else if (status === 'completed') {
        builder.addAction(icon, '\u6253\u5f00', createBroadcastIntent(ACTION_OPEN, id, 5));
      }
    } catch (actionError) {
    }

    notificationManager.notify(notificationId(id), builder.build());
  } catch (error) {
    try {
      console.warn('[GUOKEGAME] Android download notification failed:', error && (error.message || error));
    } catch (logError) {
    }
  }
}

function renderPushFallback(record = {}, allowActiveDownload = false) {
  // The quick APK shell may not include the native Push module. Do not call
  // plus.push here, otherwise Android shows "push module not packaged" during downloads.
}

function cancelAndroidNotification(id) {
  if (!ensureAndroidNotification()) {
    return;
  }
  try {
    notificationManager.cancel(notificationId(id));
  } catch (error) {
  }
}

function updateRecord(id, patch = {}) {
  const key = downloadId(id);
  if (!key) {
    return null;
  }
  const current = registry[key]?.record || {};
  const record = {
    ...current,
    ...patch,
    id: key,
    updatedAt: Date.now()
  };
  registry[key] = {
    ...(registry[key] || {}),
    record
  };
  return record;
}

function applyTaskPatch(id, patch = {}) {
  const record = updateRecord(id, patch);
  if (record) {
    saveDownloadRecord(record);
    renderAndroidNotification(record);
  }
}

function handleNotificationAction(action, id) {
  const key = downloadId(id);
  const entry = registry[key] || {};
  const handlers = entry.handlers || {};
  if (action === ACTION_OPEN) {
    if (typeof handlers.open === 'function') {
      handlers.open();
    }
    return;
  }
  if (action === ACTION_PAUSE) {
    if (typeof handlers.pause === 'function') {
      handlers.pause({ silent: true });
      return;
    }
    const active = getActiveDownloadTask(key);
    if (active?.task && typeof active.task.pause === 'function') {
      active.task.pause();
      applyTaskPatch(key, { status: 'paused' });
    }
    return;
  }
  if (action === ACTION_RESUME) {
    if (typeof handlers.resume === 'function') {
      handlers.resume({ silent: true });
      return;
    }
    const active = getActiveDownloadTask(key);
    if (active?.task && typeof active.task.resume === 'function') {
      active.task.resume();
      applyTaskPatch(key, { status: 'downloading' });
    }
    return;
  }
  if (action === ACTION_CANCEL) {
    if (typeof handlers.cancel === 'function') {
      handlers.cancel({ silent: true });
      return;
    }
    const active = getActiveDownloadTask(key);
    if (active?.task && typeof active.task.abort === 'function') {
      active.task.abort();
    }
    removeActiveDownloadTask(key);
    removeDownloadRecord(key);
    cancelAndroidNotification(key);
  }
}

export function bindDownloadNotificationActions(id, handlers = {}) {
  const key = downloadId(id);
  if (!key) {
    return;
  }
  registry[key] = {
    ...(registry[key] || {}),
    handlers
  };
  ensureAndroidNotification();
}

export function unbindDownloadNotificationActions(id) {
  const key = downloadId(id);
  if (!key || !registry[key]) {
    return;
  }
  delete registry[key].handlers;
}

export function updateDownloadNotification(record = {}) {
  const key = downloadId(record.id);
  if (!key) {
    return;
  }
  const next = updateRecord(key, record);
  if (next) {
    renderAndroidNotification(next);
  }
}

export function completeDownloadNotification(id, patch = {}) {
  updateDownloadNotification({ ...patch, id, status: 'completed', progress: 100 });
}

export function failDownloadNotification(id, patch = {}) {
  updateDownloadNotification({ ...patch, id, status: 'failed' });
}

export function cancelDownloadNotification(id) {
  const key = downloadId(id);
  delete registry[key];
  cancelAndroidNotification(key);
}
