export const PERSONALIZATION_STORAGE_KEY = 'gk-personalization-settings';

export const THEME_OPTIONS = [
  {
    key: 'mint',
    name: '果壳绿',
    primary: '#00c0aa',
    primaryDeep: '#109c8f',
    accent: '#ffb34f'
  },
  {
    key: 'blue',
    name: '湖泊蓝',
    primary: '#2388ff',
    primaryDeep: '#1157b8',
    accent: '#65d6ff'
  },
  {
    key: 'violet',
    name: '星云紫',
    primary: '#8b5cf6',
    primaryDeep: '#5b37b7',
    accent: '#f5a3ff'
  },
  {
    key: 'orange',
    name: '能量橙',
    primary: '#ff8a3d',
    primaryDeep: '#b95016',
    accent: '#ffd166'
  }
];

export const DEFAULT_PERSONALIZATION_SETTINGS = {
  downloadPath: '_downloads/',
  darkMode: false,
  themeColor: 'mint'
};

let cachedSettings = null;

function normalizeDownloadPath(value) {
  const rawValue = String(value || '').trim().replace(/\\/g, '/');
  if (!rawValue) {
    return DEFAULT_PERSONALIZATION_SETTINGS.downloadPath;
  }
  return rawValue.endsWith('/') ? rawValue : `${rawValue}/`;
}

export function getPersonalizationSettings() {
  if (cachedSettings) {
    return { ...cachedSettings };
  }
  try {
    const stored = uni.getStorageSync(PERSONALIZATION_STORAGE_KEY);
    const payload = stored && typeof stored === 'object' ? stored : {};
    cachedSettings = {
      ...DEFAULT_PERSONALIZATION_SETTINGS,
      ...payload,
      downloadPath: normalizeDownloadPath(payload.downloadPath || DEFAULT_PERSONALIZATION_SETTINGS.downloadPath),
      darkMode: payload.darkMode === true,
      themeColor: THEME_OPTIONS.some((item) => item.key === payload.themeColor)
        ? payload.themeColor
        : DEFAULT_PERSONALIZATION_SETTINGS.themeColor
    };
    return { ...cachedSettings };
  } catch (error) {
    cachedSettings = { ...DEFAULT_PERSONALIZATION_SETTINGS };
    return { ...cachedSettings };
  }
}

export function savePersonalizationSettings(settings = {}) {
  const next = {
    ...getPersonalizationSettings(),
    ...settings
  };
  next.downloadPath = normalizeDownloadPath(next.downloadPath);
  next.darkMode = next.darkMode === true;
  next.themeColor = THEME_OPTIONS.some((item) => item.key === next.themeColor)
    ? next.themeColor
    : DEFAULT_PERSONALIZATION_SETTINGS.themeColor;
  uni.setStorageSync(PERSONALIZATION_STORAGE_KEY, next);
  cachedSettings = { ...next };
  if (typeof uni.$emit === 'function') {
    uni.$emit('gk:personalization-changed', { ...cachedSettings });
  }
  return { ...cachedSettings };
}

export function resetPersonalizationSettings() {
  cachedSettings = { ...DEFAULT_PERSONALIZATION_SETTINGS };
  uni.setStorageSync(PERSONALIZATION_STORAGE_KEY, { ...cachedSettings });
  if (typeof uni.$emit === 'function') {
    uni.$emit('gk:personalization-changed', { ...cachedSettings });
  }
  return { ...cachedSettings };
}

export function getDownloadRootPath() {
  return getPersonalizationSettings().downloadPath;
}

export function getThemeOption(themeColor) {
  return THEME_OPTIONS.find((item) => item.key === themeColor) || THEME_OPTIONS[0];
}

function hexToRgbTriplet(value) {
  const hex = String(value || '').replace('#', '').trim();
  if (!/^[0-9a-fA-F]{6}$/.test(hex)) {
    return '0, 192, 170';
  }
  const red = parseInt(hex.slice(0, 2), 16);
  const green = parseInt(hex.slice(2, 4), 16);
  const blue = parseInt(hex.slice(4, 6), 16);
  return `${red}, ${green}, ${blue}`;
}

export function buildPersonalizationVars(settings = getPersonalizationSettings()) {
  const theme = getThemeOption(settings.themeColor);
  const darkMode = settings.darkMode === true;
  return {
    '--gk-primary': theme.primary,
    '--gk-primary-deep': theme.primaryDeep,
    '--gk-primary-rgb': hexToRgbTriplet(theme.primary),
    '--gk-primary-deep-rgb': hexToRgbTriplet(theme.primaryDeep),
    '--gk-accent': theme.accent,
    '--gk-download-start': theme.primary,
    '--gk-download-end': settings.themeColor === 'mint' ? '#19ccb4' : theme.accent,
    '--gk-download-deep': settings.themeColor === 'mint' ? '#109c8f' : theme.primaryDeep,
    '--gk-download-rgb': hexToRgbTriplet(theme.primary),
    '--gk-download-end-rgb': hexToRgbTriplet(settings.themeColor === 'mint' ? '#19ccb4' : theme.accent),
    '--gk-ink': darkMode ? '#eef8f5' : '#18211f',
    '--gk-muted': darkMode ? '#a7bbb6' : '#637774',
    '--gk-muted-soft': darkMode ? '#7f918c' : '#8a9692',
    '--gk-line': darkMode ? 'rgba(217, 244, 238, 0.12)' : 'rgba(7, 38, 35, 0.08)',
    '--gk-line-strong': darkMode ? 'rgba(217, 244, 238, 0.18)' : 'rgba(224, 235, 231, 0.95)',
    '--gk-surface': darkMode ? 'rgba(28, 39, 36, 0.94)' : 'rgba(255, 255, 255, 0.9)',
    '--gk-surface-solid': darkMode ? '#1c2724' : '#ffffff',
    '--gk-bg': darkMode ? '#17211f' : '#f4f7f6',
    '--gk-page-bg': darkMode ? '#131c1a' : '#ffffff',
    '--gk-card-bg': darkMode ? '#1c2825' : '#ffffff',
    '--gk-card-soft': darkMode ? '#24322f' : '#f6fbf9',
    '--gk-card-muted': darkMode ? '#2a3a36' : '#eef4f1',
    '--gk-tabbar-bg': darkMode ? 'rgba(24, 35, 32, 0.96)' : 'rgba(255, 255, 255, 0.96)',
    '--gk-tabbar-border': darkMode ? 'rgba(217, 244, 238, 0.12)' : 'rgba(226, 226, 232, 0.96)'
  };
}
