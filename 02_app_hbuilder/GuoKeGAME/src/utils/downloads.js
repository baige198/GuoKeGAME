const DOWNLOADS_KEY = 'gk-app-download-records';
const FAVORITES_KEY = 'gk-app-favorite-records';

function readStore(key) {
  try {
    const value = uni.getStorageSync(key);
    return value && typeof value === 'object' ? value : {};
  } catch (error) {
    return {};
  }
}

function writeStore(key, value) {
  uni.setStorageSync(key, value || {});
}

function gameId(value) {
  return String(value?.id || value?.game_id || value?.content_id || '').trim();
}

export function buildGameSnapshot(game = {}) {
  const id = gameId(game);
  return {
    id,
    title: game.title || game.content_name || '游戏',
    genre: game.genre || game.category || game.category_name || '未分类',
    size: game.size || game.file_size_text || '',
    image: game.icon_url || game.icon || game.cover_url || game.image || '',
    packageName: game.package_name || game.packageName || '',
    version: game.version || game.version_name || '',
    updatedAt: Date.now()
  };
}

export function getDownloadRecord(id) {
  return readStore(DOWNLOADS_KEY)[String(id)] || null;
}

export function saveDownloadRecord(record = {}) {
  const id = String(record.id || '');
  if (!id) {
    return null;
  }
  const store = readStore(DOWNLOADS_KEY);
  const next = {
    ...(store[id] || {}),
    ...record,
    id,
    updatedAt: Date.now()
  };
  store[id] = next;
  writeStore(DOWNLOADS_KEY, store);
  return next;
}

export function removeDownloadRecord(id) {
  const store = readStore(DOWNLOADS_KEY);
  delete store[String(id)];
  writeStore(DOWNLOADS_KEY, store);
}

export function listDownloadRecords() {
  return Object.values(readStore(DOWNLOADS_KEY)).sort((left, right) => (right.updatedAt || 0) - (left.updatedAt || 0));
}

export function getFavoriteRecord(id) {
  return readStore(FAVORITES_KEY)[String(id)] || null;
}

export function saveFavoriteRecord(game = {}) {
  const snapshot = buildGameSnapshot(game);
  if (!snapshot.id) {
    return null;
  }
  const store = readStore(FAVORITES_KEY);
  store[snapshot.id] = {
    ...store[snapshot.id],
    ...snapshot,
    status: 'favorited',
    updatedAt: Date.now()
  };
  writeStore(FAVORITES_KEY, store);
  return store[snapshot.id];
}

export function removeFavoriteRecord(id) {
  const store = readStore(FAVORITES_KEY);
  delete store[String(id)];
  writeStore(FAVORITES_KEY, store);
}

export function listFavoriteRecords() {
  return Object.values(readStore(FAVORITES_KEY)).sort((left, right) => (right.updatedAt || 0) - (left.updatedAt || 0));
}

export function isPackageInstalled(packageName) {
  if (!packageName || typeof plus === 'undefined' || !plus.runtime || typeof plus.runtime.isApplicationExist !== 'function') {
    return false;
  }
  try {
    return plus.runtime.isApplicationExist({ pname: packageName });
  } catch (error) {
    return false;
  }
}

export function localFileExists(filePath) {
  if (!filePath) {
    return Promise.resolve(false);
  }
  if (typeof plus === 'undefined' || !plus.io || typeof plus.io.resolveLocalFileSystemURL !== 'function') {
    return Promise.resolve(Boolean(filePath));
  }
  return new Promise((resolve) => {
    plus.io.resolveLocalFileSystemURL(filePath, () => resolve(true), () => resolve(false));
  });
}

export function deleteLocalFile(filePath) {
  if (!filePath || typeof plus === 'undefined' || !plus.io || typeof plus.io.resolveLocalFileSystemURL !== 'function') {
    return Promise.resolve(false);
  }
  return new Promise((resolve) => {
    plus.io.resolveLocalFileSystemURL(filePath, (entry) => {
      if (entry && typeof entry.remove === 'function') {
        entry.remove(() => resolve(true), () => resolve(false));
        return;
      }
      resolve(false);
    }, () => resolve(false));
  });
}

export function openInstalledPackage(packageName) {
  return new Promise((resolve, reject) => {
    if (!packageName || typeof plus === 'undefined' || !plus.runtime || typeof plus.runtime.launchApplication !== 'function') {
      reject(new Error('当前环境无法打开已安装应用'));
      return;
    }
    plus.runtime.launchApplication({ pname: packageName }, (error) => {
      reject(new Error(error?.message || '打开游戏失败'));
    });
    resolve();
  });
}
