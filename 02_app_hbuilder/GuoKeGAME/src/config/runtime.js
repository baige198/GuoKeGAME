const API_BASE_URL_KEY = 'gk-api-base-url';
const LOCAL_DEBUG_HOSTS = new Set(['127.0.0.1', 'localhost']);

function readBuildEnv(key, fallback) {
  const value = import.meta.env && import.meta.env[key];
  return String(value || fallback).trim().replace(/\/+$/, '');
}

const PRODUCTION_API_BASE_URL = readBuildEnv('VITE_API_BASE_URL', 'https://guokeyx.com/api');
const APP_DEV_API_BASE_URL = readBuildEnv('VITE_DEV_API_BASE_URL', 'http://127.0.0.1:8081/api');
const RETIRED_API_BASE_URLS = new Set([
  'http://127.0.0.1:8000/api',
  'http://127.0.0.1:8081/api',
  'http://guokeyx.com/api',
  'http://www.guokeyx.com/api'
]);

function canUseBrowserOrigin() {
  return typeof window !== 'undefined'
    && window.location
    && /^https?:$/i.test(window.location.protocol)
    && Boolean(window.location.origin);
}

function shouldUseSameOriginApi() {
  if (!canUseBrowserOrigin()) {
    return false;
  }

  const { hostname = '', port = '', pathname = '' } = window.location;
  if (LOCAL_DEBUG_HOSTS.has(String(hostname).toLowerCase()) && port && port !== '8081') {
    return String(pathname).startsWith('/download');
  }

  return true;
}

function resolveDefaultApiBaseUrl() {
  if (shouldUseSameOriginApi()) {
    return `${window.location.origin}/api`;
  }
  if (isDevRuntime()) {
    return APP_DEV_API_BASE_URL;
  }
  return PRODUCTION_API_BASE_URL;
}

const DEFAULT_API_BASE_URL = resolveDefaultApiBaseUrl();

function normalizeUrl(value) {
  return String(value || '').trim().replace(/\/+$/, '');
}

function parseHttpUrl(url) {
  const value = String(url || '').trim();
  const match = value.match(/^(https?:)\/\/([^/?#]+)([^?#]*)?(\?[^#]*)?/i);
  if (!match) {
    return null;
  }
  const protocol = match[1].toLowerCase();
  const host = match[2];
  const hostname = host.replace(/:\d+$/, '').toLowerCase();
  return {
    protocol,
    host,
    hostname,
    origin: `${protocol}//${host}`,
    pathname: match[3] || '/',
    search: match[4] || ''
  };
}

export function getUrlHostname(url) {
  return parseHttpUrl(url)?.hostname || '';
}

export function getUrlPathname(url) {
  return parseHttpUrl(url)?.pathname || '';
}

export function getUrlSearch(url) {
  return parseHttpUrl(url)?.search || '';
}

function getOrigin(url) {
  return parseHttpUrl(url)?.origin || '';
}

function isApiPath(url) {
  const pathname = parseHttpUrl(url)?.pathname || '';
  return /\/api$/i.test(pathname.replace(/\/+$/, ''));
}

function isDevRuntime() {
  try {
    return typeof process !== 'undefined'
      && process.env
      && process.env.NODE_ENV === 'development';
  } catch (error) {
    return false;
  }
}

function isNativeAppRuntime() {
  return !canUseBrowserOrigin();
}

function isProductionApiBaseUrl(url) {
  const normalized = normalizeUrl(url);
  if (!normalized) {
    return false;
  }
  if (normalized === PRODUCTION_API_BASE_URL) {
    return true;
  }
  return /(^|\.)guokeyx\.com$/i.test(getUrlHostname(normalized));
}

function isRetiredApiBaseUrl(url) {
  const normalized = normalizeUrl(url);
  if (!normalized) {
    return false;
  }
  if (RETIRED_API_BASE_URLS.has(normalized)) {
    return true;
  }
  const parsed = parseHttpUrl(normalized);
  if (!parsed) {
    return false;
  }
  return LOCAL_DEBUG_HOSTS.has(parsed.hostname.toLowerCase())
    || (parsed.protocol === 'http:' && /(^|\.)guokeyx\.com$/i.test(parsed.hostname));
}

export function getApiBaseUrl() {
  const custom = normalizeUrl(uni.getStorageSync(API_BASE_URL_KEY));
  const browserDefault = normalizeUrl(DEFAULT_API_BASE_URL);

  if (isRetiredApiBaseUrl(custom)) {
    uni.removeStorageSync(API_BASE_URL_KEY);
    return browserDefault;
  }

  if (isDevRuntime() && isProductionApiBaseUrl(custom)) {
    uni.removeStorageSync(API_BASE_URL_KEY);
    return browserDefault;
  }

  if (isNativeAppRuntime() && isProductionApiBaseUrl(custom)) {
    uni.removeStorageSync(API_BASE_URL_KEY);
    return browserDefault;
  }

  if (canUseBrowserOrigin() && shouldUseSameOriginApi()) {
    const currentOrigin = window.location.origin;
    if (!custom) {
      return browserDefault;
    }

    const customOrigin = getOrigin(custom);
    if (!customOrigin || customOrigin !== currentOrigin || !isApiPath(custom)) {
      uni.removeStorageSync(API_BASE_URL_KEY);
      return browserDefault;
    }
  }

  const normalized = normalizeUrl(custom || DEFAULT_API_BASE_URL);
  return normalized;
}

export function getBackendBaseUrl() {
  return getApiBaseUrl().replace(/\/api$/, '');
}

export function setApiBaseUrl(url) {
  const normalized = normalizeUrl(url);
  if (!normalized) {
    uni.removeStorageSync(API_BASE_URL_KEY);
    return;
  }
  uni.setStorageSync(API_BASE_URL_KEY, normalized);
}

export function getDefaultApiBaseUrl() {
  return DEFAULT_API_BASE_URL;
}
