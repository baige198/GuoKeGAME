const AUTH_SESSION_KEY = 'gk-auth-session';
let lastRedirectUrl = '';
let lastRedirectAt = 0;

const PUBLIC_ROUTES = new Set([
  'pages/boot/index',
  'pages/auth/login',
  'pages/auth/register'
]);

const AUTH_ROUTES = new Set([
  'pages/auth/login',
  'pages/auth/register'
]);

export function getAuthSession() {
  try {
    return uni.getStorageSync(AUTH_SESSION_KEY) || null;
  } catch (error) {
    return null;
  }
}

export function hasAuthSession() {
  const session = getAuthSession();
  return Boolean(session && session.token);
}

export function saveAuthSession(session) {
  uni.setStorageSync(AUTH_SESSION_KEY, session);
}

export function clearAuthSession() {
  uni.removeStorageSync(AUTH_SESSION_KEY);
}

export function isPublicRoute(route) {
  return PUBLIC_ROUTES.has(route || '');
}

export function isAuthRoute(route) {
  return AUTH_ROUTES.has(route || '');
}

export function getCurrentRoute() {
  const pages = typeof getCurrentPages === 'function' ? getCurrentPages() : [];
  const currentPage = pages[pages.length - 1];
  return currentPage && currentPage.route ? currentPage.route : '';
}

export function normalizeRoute(route) {
  if (!route) {
    return '';
  }
  return route.startsWith('/') ? route.slice(1) : route;
}

export function buildAuthSession(payload, remember = true) {
  return {
    token: payload.token,
    remember,
    loggedInAt: Date.now(),
    user: payload.user
  };
}

export function updateStoredUser(user) {
  const session = getAuthSession();
  if (!session || !session.token) {
    return;
  }

  saveAuthSession({
    ...session,
    user
  });
}

export function ensureAuthAccess() {
  const route = normalizeRoute(getCurrentRoute());
  const loggedIn = hasAuthSession();

  if (!route) {
    return;
  }

  if (!loggedIn && !isPublicRoute(route)) {
    safeReLaunch('/pages/auth/login');
    return;
  }

  if (loggedIn && isAuthRoute(route)) {
    safeReLaunch('/pages/home/index');
  }
}

function safeReLaunch(url) {
  const now = Date.now();
  if (lastRedirectUrl === url && now - lastRedirectAt < 800) {
    return;
  }
  lastRedirectUrl = url;
  lastRedirectAt = now;
  if (url === '/pages/home/index' && typeof uni.switchTab === 'function') {
    uni.switchTab({ url });
    return;
  }
  uni.reLaunch({ url });
}
