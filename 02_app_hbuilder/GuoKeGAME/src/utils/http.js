import { getApiBaseUrl, getBackendBaseUrl, getUrlHostname } from '../config/runtime';
import { clearAuthSession } from './auth';

const AUTH_SESSION_KEY = 'gk-auth-session';
const IMAGE_FIELD_NAMES = new Set([
  'image',
  'icon',
  'cover',
  'image_url',
  'icon_url',
  'cover_url',
  'avatar',
  'avatar_url',
  'poster',
  'poster_url',
  'thumbnail',
  'thumbnail_url'
]);
const IMAGE_COLLECTION_FIELD_NAMES = new Set([
  'screenshots',
  'screenshot_urls',
  'screenshot_urls_text',
  'images',
  'image_urls'
]);

function buildHeaders(auth) {
  const headers = {
    'Content-Type': 'application/json'
  };

  if (auth) {
    const session = uni.getStorageSync(AUTH_SESSION_KEY);
    if (session && session.token) {
      headers.Authorization = `Token ${session.token}`;
    }
  }

  return headers;
}

function normalizeImageUrl(value) {
  const rawValue = String(value || '').trim();
  if (!rawValue || /^data:/i.test(rawValue)) {
    return rawValue;
  }
  if (/^\/api\/app\/image\/proxy\/?/i.test(rawValue)) {
    return `${getBackendBaseUrl()}${rawValue}`;
  }
  if (/^\//.test(rawValue)) {
    return `${getBackendBaseUrl()}${rawValue}`;
  }
  if (!/^https?:\/\//i.test(rawValue)) {
    return rawValue;
  }
  const backendBase = getBackendBaseUrl();
  if (rawValue.indexOf(`${backendBase}/api/app/image/proxy`) === 0) {
    return rawValue;
  }
  const imageHost = getUrlHostname(rawValue);
  const backendHost = getUrlHostname(backendBase);
  if (!imageHost || !backendHost) {
    return rawValue;
  }
  if (imageHost === backendHost) {
    return rawValue;
  }
  return `${backendBase}/api/app/image/proxy/?url=${encodeURIComponent(rawValue)}`;
}

function shouldNormalizeImageField(key) {
  const normalized = String(key || '').replace(/[A-Z]/g, (letter) => `_${letter.toLowerCase()}`).toLowerCase();
  return IMAGE_FIELD_NAMES.has(normalized);
}

function shouldNormalizeImageCollectionField(key) {
  const normalized = String(key || '').replace(/[A-Z]/g, (letter) => `_${letter.toLowerCase()}`).toLowerCase();
  return IMAGE_COLLECTION_FIELD_NAMES.has(normalized);
}

function normalizeResponseImages(value, key = '') {
  if (Array.isArray(value)) {
    return value.map((item) => (
      shouldNormalizeImageCollectionField(key) && typeof item === 'string'
        ? normalizeImageUrl(item)
        : normalizeResponseImages(item, key)
    ));
  }
  if (value && typeof value === 'object') {
    Object.keys(value).forEach((itemKey) => {
      const itemValue = value[itemKey];
      if (typeof itemValue === 'string' && shouldNormalizeImageField(itemKey)) {
        value[itemKey] = normalizeImageUrl(itemValue);
        return;
      }
      value[itemKey] = normalizeResponseImages(itemValue, itemKey);
    });
  }
  return value;
}

export function request({ url, method = 'GET', data, auth = false }) {
  return new Promise((resolve, reject) => {
    uni.request({
      url: `${getApiBaseUrl()}${url}`,
      method,
      data,
      header: buildHeaders(auth),
      success: (response) => {
        const { statusCode, data: payload } = response;
        if (statusCode >= 200 && statusCode < 300) {
          resolve(normalizeResponseImages(payload));
          return;
        }

        if (auth && statusCode === 401) {
          clearAuthSession();
        }

        let fieldError = '';
        if (payload && typeof payload === 'object') {
          Object.keys(payload).some((key) => {
            const value = payload[key];
            if (typeof value === 'string') {
              fieldError = value;
              return true;
            }
            if (Array.isArray(value)) {
              const firstText = value.find((item) => typeof item === 'string');
              if (firstText) {
                fieldError = firstText;
                return true;
              }
            }
            return false;
          });
        }
        const detail =
          payload?.detail ||
          payload?.message ||
          payload?.non_field_errors?.[0] ||
          fieldError ||
          '请求失败，请稍后重试';
        reject(new Error(detail));
      },
      fail: (error) => {
        reject(new Error(error?.errMsg || '网络连接失败'));
      }
    });
  });
}
