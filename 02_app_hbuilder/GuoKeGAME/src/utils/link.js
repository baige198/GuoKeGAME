function normalizeExternalUrl(url) {
	const rawUrl = String(url || '').trim();
	if (!rawUrl) {
		return '';
	}
	if (/^(\/|\.\/|\.\.\/)/.test(rawUrl)) {
		return '';
	}
	if (/^(https?:)?\/\//i.test(rawUrl)) {
		return rawUrl.startsWith('//') ? `https:${rawUrl}` : rawUrl;
	}
	return `https://${rawUrl}`;
}

export function openExternalLink(url) {
	const targetUrl = normalizeExternalUrl(url);
	if (!targetUrl) {
		return false;
	}
	// #ifdef APP-PLUS
	if (typeof plus !== 'undefined' && plus.runtime && typeof plus.runtime.openURL === 'function') {
		plus.runtime.openURL(targetUrl, () => {
			uni.setClipboardData({
				data: targetUrl
			});
		});
		return true;
	}
	// #endif
	// #ifdef H5
	if (typeof window !== 'undefined' && typeof window.open === 'function') {
		const openedWindow = window.open(targetUrl, '_blank');
		if (!openedWindow && window.location) {
			window.location.href = targetUrl;
		}
		return true;
	}
	// #endif
	uni.setClipboardData({
		data: targetUrl
	});
	return true;
}

export function sanitizeExternalUrl(url) {
	return normalizeExternalUrl(url);
}
