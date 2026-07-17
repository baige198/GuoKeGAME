import { request } from '../utils/http';

const PLAYER_CACHE_TTL_MS = 2 * 60 * 1000;
const playerCache = {
  overview: null,
  library: null,
  favorites: null
};
const inflightRequests = {
  overview: null,
  library: null,
  favorites: null
};

function clonePayload(payload) {
  if (payload === null || payload === undefined) {
    return payload;
  }
  return JSON.parse(JSON.stringify(payload));
}

function getCachedPayload(key) {
  const entry = playerCache[key];
  if (!entry || Date.now() - entry.cachedAt > PLAYER_CACHE_TTL_MS) {
    return null;
  }
  return clonePayload(entry.payload);
}

function setCachedPayload(key, payload) {
  playerCache[key] = {
    cachedAt: Date.now(),
    payload: clonePayload(payload)
  };
}

function fetchWithCache(key, executor, { force = false } = {}) {
  if (!force) {
    const cached = getCachedPayload(key);
    if (cached) {
      return Promise.resolve(cached);
    }
  }
  if (inflightRequests[key]) {
    return inflightRequests[key];
  }
  inflightRequests[key] = executor()
    .then((payload) => {
      setCachedPayload(key, payload);
      return clonePayload(payload);
    })
    .finally(() => {
      inflightRequests[key] = null;
    });
  return inflightRequests[key];
}

export function fetchPlayerOverview(options = {}) {
  return fetchWithCache('overview', () =>
    request({
      url: '/player/overview/',
      method: 'GET',
      auth: true
    }),
    options
  );
}

export function fetchPlayerLibrary(options = {}) {
  return fetchWithCache('library', () =>
    request({
      url: '/player/library/',
      method: 'GET',
      auth: true
    }),
    options
  );
}

export function fetchPlayerNotifications() {
  return request({
    url: '/player/notifications/',
    method: 'GET',
    auth: true
  });
}

export function fetchNotificationSettings() {
  return request({
    url: '/player/notification-settings/',
    method: 'GET',
    auth: true
  });
}

export function updateNotificationSettings(payload) {
  return request({
    url: '/player/notification-settings/',
    method: 'POST',
    data: payload,
    auth: true
  });
}

export function markNotificationRead(announcementId) {
  return request({
    url: `/player/notifications/${announcementId}/read/`,
    method: 'POST',
    data: {},
    auth: true
  });
}

export function fetchPlayerFavorites(options = {}) {
  return fetchWithCache('favorites', () =>
    request({
      url: '/player/favorites/',
      method: 'GET',
      auth: true
    }),
    options
  );
}

export function preloadPlayerContent(options = {}) {
  return Promise.allSettled([
    fetchPlayerOverview(options),
    fetchPlayerLibrary(options),
    fetchPlayerFavorites(options)
  ]);
}

export function peekPlayerOverviewCache() {
  return getCachedPayload('overview');
}

export function peekPlayerLibraryCache() {
  return getCachedPayload('library');
}

export function peekPlayerFavoritesCache() {
  return getCachedPayload('favorites');
}

export function queueLibraryGame(gameId) {
  return request({
    url: '/player/library/queue/',
    method: 'POST',
    data: { game_id: gameId },
    auth: true
  });
}

export function advanceLibraryGame(gameId) {
  return request({
    url: `/player/library/${gameId}/action/`,
    method: 'POST',
    data: {},
    auth: true
  });
}

export function toggleFavorite(gameId) {
  return request({
    url: '/player/favorites/toggle/',
    method: 'POST',
    data: { game_id: gameId },
    auth: true
  });
}
