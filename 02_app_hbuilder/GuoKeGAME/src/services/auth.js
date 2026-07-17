import { request } from '../utils/http';
import { getBackendBaseUrl } from '../config/runtime';
import { getAuthSession } from '../utils/auth';

const CURRENT_USER_CACHE_TTL_MS = 2 * 60 * 1000;
let currentUserCache = null;
let currentUserRequest = null;

export function login(payload) {
  return request({
    url: '/auth/login/',
    method: 'POST',
    data: payload
  });
}

export function register(payload) {
  return request({
    url: '/auth/register/',
    method: 'POST',
    data: payload
  });
}

function clonePayload(payload) {
  if (payload === null || payload === undefined) {
    return payload;
  }
  return JSON.parse(JSON.stringify(payload));
}

export function fetchCurrentUser(options = {}) {
  const { force = false } = options;
  if (!force && currentUserCache && Date.now() - currentUserCache.cachedAt <= CURRENT_USER_CACHE_TTL_MS) {
    return Promise.resolve(clonePayload(currentUserCache.payload));
  }
  if (currentUserRequest) {
    return currentUserRequest;
  }
  currentUserRequest = request({
    url: '/auth/me/',
    method: 'GET',
    auth: true
  })
    .then((payload) => {
      currentUserCache = {
        cachedAt: Date.now(),
        payload: clonePayload(payload)
      };
      return clonePayload(payload);
    })
    .finally(() => {
      currentUserRequest = null;
    });
  return currentUserRequest;
}

export function preloadCurrentUser(options = {}) {
  return fetchCurrentUser(options).catch(() => null);
}

export function peekCurrentUserCache() {
  if (!currentUserCache || Date.now() - currentUserCache.cachedAt > CURRENT_USER_CACHE_TTL_MS) {
    return null;
  }
  return clonePayload(currentUserCache.payload);
}

export function updateProfile(payload) {
  const session = getAuthSession();
  return new Promise((resolve, reject) => {
    uni.request({
      url: `${getBackendBaseUrl()}/api/auth/me/update/`,
      method: 'POST',
      data: payload,
      header: {
        'Content-Type': 'application/x-www-form-urlencoded',
        Authorization: `Token ${session?.token || ''}`
      },
      success: (response) => {
        const { statusCode, data } = response;
        if (statusCode >= 200 && statusCode < 300) {
          resolve(data);
          return;
        }
        reject(new Error(data?.detail || data?.message || '资料保存失败'));
      },
      fail: (error) => {
        reject(new Error(error?.errMsg || '资料保存失败'));
      }
    });
  });
}

export function fetchSecurityProfile() {
  return request({
    url: '/auth/security/',
    method: 'GET',
    auth: true
  });
}

export function fetchPrivacySettings() {
  return request({
    url: '/auth/privacy/',
    method: 'GET',
    auth: true
  });
}

export function updatePrivacySettings(payload) {
  return request({
    url: '/auth/privacy/',
    method: 'POST',
    data: payload,
    auth: true
  });
}

export function changePassword(payload) {
  return request({
    url: '/auth/password/',
    method: 'POST',
    data: payload,
    auth: true
  });
}

export function deleteAccount() {
  return request({
    url: '/auth/account-delete/',
    method: 'POST',
    data: {},
    auth: true
  });
}

export function logout() {
  return request({
    url: '/auth/logout/',
    method: 'POST',
    data: {},
    auth: true
  });
}

export function uploadAvatar(filePath) {
  const session = getAuthSession();
  return new Promise((resolve, reject) => {
    uni.uploadFile({
      url: `${getBackendBaseUrl()}/api/auth/avatar/`,
      filePath,
      name: 'file',
      header: {
        Authorization: `Token ${session?.token || ''}`
      },
      success: (response) => {
        try {
          const payload = JSON.parse(response.data || '{}');
          if (response.statusCode >= 200 && response.statusCode < 300) {
            resolve(payload);
            return;
          }
          reject(new Error(payload.detail || '头像上传失败'));
        } catch (error) {
          reject(new Error('头像上传响应解析失败'));
        }
      },
      fail: (error) => {
        reject(new Error(error?.errMsg || '头像上传失败'));
      }
    });
  });
}
