import { APP_VERSION_CODE, APP_VERSION_NAME } from '../config/app';
import { fetchLatestClientRelease } from '../services/client';
import { openExternalLink } from './link';

const RELEASE_STATE_KEY = 'gk-client-release-state';
const RELEASE_NOTIFIED_KEY = 'gk-client-release-notified-code';
const CHECK_INTERVAL_MS = 5 * 60 * 1000;

export const RELEASE_UPDATE_EVENT = 'gk-client-update-release';

let lastCheckedAt = 0;
let inflightRequest = null;

function getNow() {
	return Date.now();
}

function readStorage(key, fallback = null) {
	try {
		const value = uni.getStorageSync(key);
		return value || fallback;
	} catch (error) {
		return fallback;
	}
}

function writeStorage(key, value) {
	try {
		uni.setStorageSync(key, value);
	} catch (error) {}
}

function normalizeRelease(payload) {
	const release = payload?.release;
	if (!release || !release.version_code) {
		return null;
	}

	return {
		id: release.id,
		versionName: release.version_name,
		versionCode: Number(release.version_code) || 0,
		downloadUrl: release.download_url || '',
		releaseNotes: release.release_notes || '',
		forceUpdate: Boolean(release.force_update),
		publishedAt: release.published_at || ''
	};
}

function normalizeVersionName(value) {
	return String(value || '')
		.trim()
		.replace(/^[^\d]*/, '')
		.split(/[^\d]+/)
		.map((part) => Number(part) || 0);
}

function compareVersionName(left, right) {
	const leftParts = normalizeVersionName(left);
	const rightParts = normalizeVersionName(right);
	const length = Math.max(leftParts.length, rightParts.length, 3);
	for (let index = 0; index < length; index += 1) {
		const leftValue = leftParts[index] || 0;
		const rightValue = rightParts[index] || 0;
		if (leftValue !== rightValue) {
			return leftValue > rightValue ? 1 : -1;
		}
	}
	return 0;
}

function isNewerRelease(release) {
	if (!release) {
		return false;
	}
	if (release.versionCode > APP_VERSION_CODE) {
		return true;
	}
	return compareVersionName(release.versionName, APP_VERSION_NAME) > 0;
}

function getStoredNotifiedCode() {
	return Number(readStorage(RELEASE_NOTIFIED_KEY, 0)) || 0;
}

function markReleaseNotified(release) {
	if (!release) {
		return;
	}
	writeStorage(RELEASE_NOTIFIED_KEY, release.versionCode);
}

function buildState(release) {
	const status = !release ? 'unavailable' : (isNewerRelease(release) ? 'update_available' : 'latest');
	return {
		checkedAt: getNow(),
		currentVersionCode: APP_VERSION_CODE,
		currentVersionName: APP_VERSION_NAME,
		release,
		status
	};
}

export function getStoredClientReleaseState() {
	const state = readStorage(RELEASE_STATE_KEY, null);
	return state && typeof state === 'object' ? state : null;
}

function persistState(state) {
	writeStorage(RELEASE_STATE_KEY, state);
	lastCheckedAt = state?.checkedAt || getNow();
	return state;
}

export function openDownloadUrl(downloadUrl) {
	if (!downloadUrl) {
		return false;
	}
	return openExternalLink(downloadUrl);
}

function summarizeReleaseNotes(release) {
	const lines = (release?.releaseNotes || '')
		.split(/\r?\n/)
		.map((line) => line.trim())
		.filter(Boolean);
	if (!lines.length) {
		return `\u53d1\u73b0\u65b0\u7248\u672c ${release.versionName}\uff0c\u5efa\u8bae\u5c3d\u5feb\u66f4\u65b0\u3002`;
	}
	return lines.slice(0, 3).join('\n');
}

function emitUpdateDialog(release) {
	uni.$emit(RELEASE_UPDATE_EVENT, {
		...release,
		summary: summarizeReleaseNotes(release)
	});
	return Promise.resolve(true);
}

function shouldShowUpdateDialog(release, interactive) {
	if (!release || !isNewerRelease(release)) {
		return false;
	}
	if (release.forceUpdate || interactive) {
		return true;
	}
	return getStoredNotifiedCode() !== release.versionCode;
}

async function maybeShowUpdateDialog(release, interactive) {
	if (!shouldShowUpdateDialog(release, interactive)) {
		return false;
	}
	markReleaseNotified(release);
	await emitUpdateDialog(release);
	return true;
}

export async function checkClientRelease(options = {}) {
	const { notifyIfLatest = false, force = false, interactive = false } = options;
	const storedState = getStoredClientReleaseState();
	const now = getNow();

	if (!force && storedState && now - (storedState.checkedAt || 0) < CHECK_INTERVAL_MS) {
		if (storedState.status === 'update_available') {
			await maybeShowUpdateDialog(storedState.release, interactive);
		}
		if (notifyIfLatest && storedState.status === 'latest') {
			uni.showToast({ title: '\u5f53\u524d\u5df2\u662f\u6700\u65b0\u7248\u672c', icon: 'none' });
		}
		return storedState;
	}

	if (!force && lastCheckedAt && now - lastCheckedAt < CHECK_INTERVAL_MS && storedState) {
		if (storedState.status === 'update_available') {
			await maybeShowUpdateDialog(storedState.release, interactive);
		}
		if (notifyIfLatest && storedState.status === 'latest') {
			uni.showToast({ title: '\u5f53\u524d\u5df2\u662f\u6700\u65b0\u7248\u672c', icon: 'none' });
		}
		return storedState;
	}

	if (inflightRequest) {
		return inflightRequest;
	}

	inflightRequest = fetchLatestClientRelease({ force })
		.then(async (payload) => {
			const release = normalizeRelease(payload);
			const state = persistState(buildState(release));

			if (!release) {
				if (notifyIfLatest) {
					uni.showToast({ title: '\u540e\u53f0\u6682\u672a\u53d1\u5e03\u5ba2\u6237\u7aef\u7248\u672c', icon: 'none' });
				}
				return state;
			}

			if (!isNewerRelease(release)) {
				if (notifyIfLatest) {
					uni.showToast({ title: '\u5f53\u524d\u5df2\u662f\u6700\u65b0\u7248\u672c', icon: 'none' });
				}
				return state;
			}

			await maybeShowUpdateDialog(release, interactive);
			return state;
		})
		.catch((error) => {
			if (interactive) {
				uni.showToast({ title: error.message || '\u68c0\u67e5\u66f4\u65b0\u5931\u8d25', icon: 'none' });
			}
			const fallbackState = storedState || {
				checkedAt: now,
				currentVersionCode: APP_VERSION_CODE,
				currentVersionName: APP_VERSION_NAME,
				release: null,
				status: 'unknown'
			};
			return persistState(fallbackState);
		})
		.finally(() => {
			inflightRequest = null;
		});

	return inflightRequest;
}
