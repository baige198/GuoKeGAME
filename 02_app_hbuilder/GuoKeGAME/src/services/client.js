import { request } from '../utils/http';

const CLIENT_CACHE_TTL_MS = 5 * 60 * 1000;
const CLIENT_STALE_TTL_MS = 24 * 60 * 60 * 1000;
const NOTICE_DISPLAY_PREFIX = 'gk-remote-notice';

let latestReleaseCache = null;
let latestReleaseInflight = null;
let downloadHubCache = null;
let downloadHubInflight = null;
const sessionNoticeShownMap = new Map();

function clonePayload(payload) {
  if (payload === null || payload === undefined) {
    return payload;
  }
  return JSON.parse(JSON.stringify(payload));
}

function buildTodayKey(noticeId) {
  const now = new Date();
  const yyyy = now.getFullYear();
  const mm = String(now.getMonth() + 1).padStart(2, '0');
  const dd = String(now.getDate()).padStart(2, '0');
  return `${NOTICE_DISPLAY_PREFIX}:${noticeId}:${yyyy}-${mm}-${dd}`;
}

function getCachedPayload({ allowStale = false } = {}) {
  if (!latestReleaseCache) {
    return null;
  }
  const age = Date.now() - latestReleaseCache.cachedAt;
  const ttl = allowStale ? CLIENT_STALE_TTL_MS : CLIENT_CACHE_TTL_MS;
  if (age > ttl) {
    if (age > CLIENT_STALE_TTL_MS) {
      latestReleaseCache = null;
    }
    return null;
  }
  return clonePayload(latestReleaseCache.payload);
}

function setCachedPayload(payload) {
  latestReleaseCache = {
    cachedAt: Date.now(),
    payload: clonePayload(payload)
  };
}

export function fetchLatestClientRelease(options = {}) {
  const { force = false } = options;
  if (!force) {
    const cached = getCachedPayload();
    if (cached) {
      return Promise.resolve(cached);
    }
  }

  if (latestReleaseInflight) {
    return latestReleaseInflight;
  }

  latestReleaseInflight = request({
    url: '/client/releases/latest/',
    method: 'GET'
  })
    .then((payload) => {
      setCachedPayload(payload);
      return clonePayload(payload);
    })
    .finally(() => {
      latestReleaseInflight = null;
    });

  return latestReleaseInflight;
}

export function preloadLatestClientRelease(options = {}) {
  return fetchLatestClientRelease(options).catch(() => null);
}

export function peekLatestClientReleaseCache() {
  return getCachedPayload({ allowStale: true });
}

export function fetchDownloadHub(options = {}) {
  const { force = false } = options;
  if (!force && downloadHubCache) {
    return Promise.resolve(clonePayload(downloadHubCache));
  }

  if (downloadHubInflight) {
    return downloadHubInflight;
  }

  downloadHubInflight = requestDownloadHub()
    .then((payload) => {
      downloadHubCache = clonePayload(payload);
      return clonePayload(payload);
    })
    .finally(() => {
      downloadHubInflight = null;
    });

  return downloadHubInflight;
}

function requestDownloadHub() {
  if (canUseBrowserOriginApi()) {
    return requestDownloadHubViaOriginApi();
  }
  return request({
    url: '/client/releases/download-hub/',
    method: 'GET'
  }).catch((error) => fallbackFetchDownloadHub(error));
}

function canUseBrowserOriginApi() {
  return (
    typeof window !== 'undefined' &&
    window.location &&
    /^https?:$/i.test(window.location.protocol) &&
    Boolean(window.location.origin)
  );
}

function requestDownloadHubViaOriginApi() {
  return new Promise((resolve, reject) => {
    uni.request({
      url: `${window.location.origin}/api/client/releases/download-hub/`,
      method: 'GET',
      success: (response) => {
        const { statusCode, data } = response;
        if (statusCode >= 200 && statusCode < 300) {
          resolve(data);
          return;
        }
        reject(new Error('下载中心加载失败'));
      },
      fail: () => {
        reject(new Error('下载中心加载失败'));
      }
    });
  }).catch((error) => fallbackFetchDownloadHub(error));
}

function fallbackFetchDownloadHub(originalError) {
  const canUseBrowserOrigin =
    typeof window !== 'undefined' &&
    window.location &&
    /^https?:$/i.test(window.location.protocol) &&
    Boolean(window.location.origin);

  if (!canUseBrowserOrigin) {
    return Promise.reject(originalError);
  }

  return new Promise((resolve, reject) => {
    uni.request({
      url: `${window.location.origin}/api/client/releases/download-hub/`,
      method: 'GET',
      success: (response) => {
        const { statusCode, data } = response;
        if (statusCode >= 200 && statusCode < 300) {
          resolve(data);
          return;
        }
        reject(originalError || new Error('下载中心加载失败'));
      },
      fail: () => {
        reject(originalError || new Error('下载中心加载失败'));
      }
    });
  });
}

export function shouldDisplayRemoteNotice(notice) {
  const noticeId = notice?.id;
  if (!noticeId) {
    return false;
  }
  const frequencyMode = String(notice?.frequency_mode || 'once').trim().toLowerCase();
  const normalizedMode = frequencyMode === 'three' ? 'thrice' : frequencyMode;
  const storageKey = buildTodayKey(noticeId);
  const shownCount = Number(uni.getStorageSync(storageKey) || 0);
  const sessionShownCount = Number(sessionNoticeShownMap.get(storageKey) || 0);

  if (normalizedMode === 'always') {
    return sessionShownCount < 1;
  }
  if (normalizedMode === 'thrice') {
    return shownCount < 3;
  }
  return shownCount < 1;
}

export function recordRemoteNoticeDisplay(notice) {
  const noticeId = notice?.id;
  if (!noticeId) {
    return;
  }
  const storageKey = buildTodayKey(noticeId);
  const shownCount = Number(uni.getStorageSync(storageKey) || 0);
  uni.setStorageSync(storageKey, shownCount + 1);
  const sessionShownCount = Number(sessionNoticeShownMap.get(storageKey) || 0);
  sessionNoticeShownMap.set(storageKey, sessionShownCount + 1);
}

export function dismissRemoteNotice(notice) {
  const noticeId = notice?.id;
  if (!noticeId) {
    return;
  }
  const storageKey = buildTodayKey(noticeId);
  const frequencyMode = String(notice?.frequency_mode || 'once').trim().toLowerCase();
  const normalizedMode = frequencyMode === 'three' ? 'thrice' : frequencyMode;
  const dismissCount = normalizedMode === 'thrice' ? 3 : 1;
  uni.setStorageSync(storageKey, Math.max(Number(uni.getStorageSync(storageKey) || 0), dismissCount));
  sessionNoticeShownMap.set(storageKey, Math.max(Number(sessionNoticeShownMap.get(storageKey) || 0), 1));
}
