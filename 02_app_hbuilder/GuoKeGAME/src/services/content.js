import { request } from '../utils/http';

const CONTENT_CACHE_TTL_MS = 5 * 60 * 1000;
const CONTENT_STALE_TTL_MS = 24 * 60 * 60 * 1000;

const contentCache = {
  home: null,
  rank: null,
  hotList: null,
  searchDiscovery: null
};

const inflightRequests = {
  home: null,
  rank: null,
  hotList: null,
  searchDiscovery: null
};

function clonePayload(payload) {
  if (payload === null || payload === undefined) {
    return payload;
  }
  return JSON.parse(JSON.stringify(payload));
}

function getCachedPayload(key, { allowStale = false } = {}) {
  const entry = contentCache[key];
  if (!entry) {
    return null;
  }
  const age = Date.now() - entry.cachedAt;
  const ttl = allowStale ? CONTENT_STALE_TTL_MS : CONTENT_CACHE_TTL_MS;
  if (age > ttl) {
    if (age > CONTENT_STALE_TTL_MS) {
      contentCache[key] = null;
    }
    return null;
  }
  return clonePayload(entry.payload);
}

function peekCachedPayload(key) {
  return getCachedPayload(key, { allowStale: true });
}

function setCachedPayload(key, payload) {
  contentCache[key] = {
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

export function fetchHomeFeed(options = {}) {
  const { force = false } = options;
  return fetchWithCache(
    'home',
    () =>
      request({
        url: '/app/home/feed/',
        method: 'GET'
      }),
    { force }
  );
}

export function fetchRankOverview(options = {}) {
  const { force = false } = options;
  return fetchWithCache('rank', () =>
    request({
      url: '/app/rank/overview/',
      method: 'GET'
    }),
    { force }
  );
}

export function fetchHotRankScenes() {
  return fetchWithCache('hotList', () =>
    request({
      url: '/app/rank/hot-list/',
      method: 'GET'
    })
  );
}

export function fetchSearchDiscovery() {
  return fetchWithCache('searchDiscovery', () =>
    request({
      url: '/app/search/discovery/',
      method: 'GET'
    })
  );
}

export function fetchSearchResults(keyword) {
  return request({
    url: '/app/search/results/',
    method: 'GET',
    data: {
      q: keyword
    }
  });
}

export function fetchMessageBoard(options = {}) {
  const { page = 1, pageSize = 5 } = options;
  return request({
    url: '/app/messages/',
    method: 'GET',
    data: {
      page,
      page_size: pageSize
    }
  });
}

export function submitMessageBoard(payload) {
  return request({
    url: '/app/messages/',
    method: 'POST',
    data: payload || {}
  });
}

export function preloadCoreContent(options = {}) {
  const { force = false } = options;
  return Promise.allSettled([
    preloadFirstScreenContent({ force }),
    preloadSecondaryContent({ force })
  ]);
}

export function preloadFirstScreenContent(options = {}) {
  const { force = false } = options;
  return Promise.allSettled([
    fetchHomeFeed({ force })
  ]);
}

export function preloadSecondaryContent(options = {}) {
  const { force = false } = options;
  return Promise.allSettled([
    fetchRankOverview({ force }),
    fetchHotRankScenes(),
    fetchSearchDiscovery()
  ]);
}

export function clearContentCache() {
  Object.keys(contentCache).forEach((key) => {
    contentCache[key] = null;
  });
}

export function peekHomeFeedCache() {
  return peekCachedPayload('home');
}

export function peekRankOverviewCache() {
  return peekCachedPayload('rank');
}

export function peekHotRankScenesCache() {
  return peekCachedPayload('hotList');
}

export function peekSearchDiscoveryCache() {
  return peekCachedPayload('searchDiscovery');
}
