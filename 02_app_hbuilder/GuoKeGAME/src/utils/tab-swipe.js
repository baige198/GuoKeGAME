import { preloadCoreContent } from '../services/content';

const TAB_ORDER = [
  { key: 'home', url: '/pages/home/index' },
  { key: 'rank', url: '/pages/rank/index' },
  { key: 'library', url: '/pages/library/index' },
  { key: 'profile', url: '/pages/profile/index' }
];

const MIN_SWIPE_DISTANCE = 70;
const MAX_VERTICAL_DRIFT = 55;
const NAVIGATION_LOCK_MS = 450;

export function createTabSwipe(currentKey) {
  return {
    currentKey,
    startX: 0,
    startY: 0,
    startedAt: 0,
    navigatingUntil: 0
  };
}

function readTouch(event) {
  const touch = event?.changedTouches?.[0] || event?.touches?.[0] || null;
  return {
    x: Number(touch?.clientX) || 0,
    y: Number(touch?.clientY) || 0
  };
}

export function recordTabSwipeStart(state, event) {
  if (state.navigatingUntil && Date.now() < state.navigatingUntil) {
    return;
  }
  const point = readTouch(event);
  state.startX = point.x;
  state.startY = point.y;
  state.startedAt = Date.now();
}

export function navigateTabPage(currentKey, targetKey, options = {}) {
  if (!targetKey || currentKey === targetKey) {
    return false;
  }
  const currentIndex = TAB_ORDER.findIndex((item) => item.key === currentKey);
  const targetIndex = TAB_ORDER.findIndex((item) => item.key === targetKey);
  const target = TAB_ORDER[targetIndex];
  if (!target) {
    return false;
  }

  preloadCoreContent({ force: false }).catch(() => {});
  if (typeof uni.hideTabBar === 'function') {
    uni.hideTabBar({ animation: false });
  }
  uni.switchTab({ url: target.url });
  return true;
}

export function handleTabSwipeEnd(state, event) {
  if (state.navigatingUntil && Date.now() < state.navigatingUntil) {
    return false;
  }
  const point = readTouch(event);
  const deltaX = point.x - state.startX;
  const deltaY = point.y - state.startY;
  if (Math.abs(deltaX) < MIN_SWIPE_DISTANCE || Math.abs(deltaY) > MAX_VERTICAL_DRIFT) {
    return false;
  }
  const currentIndex = TAB_ORDER.findIndex((item) => item.key === state.currentKey);
  if (currentIndex < 0) {
    return false;
  }
  const targetIndex = deltaX < 0 ? currentIndex + 1 : currentIndex - 1;
  const target = TAB_ORDER[targetIndex];
  if (!target) {
    return false;
  }
  state.navigatingUntil = Date.now() + NAVIGATION_LOCK_MS;
  return navigateTabPage(state.currentKey, target.key, {
    animated: true,
    direction: deltaX < 0 ? 'forward' : 'back'
  });
}
