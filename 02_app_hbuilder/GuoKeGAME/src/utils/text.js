function countCjk(value) {
	let count = 0;
	for (const char of String(value || '')) {
		const code = char.charCodeAt(0);
		if (code >= 0x4e00 && code <= 0x9fff) {
			count += 1;
		}
	}
	return count;
}

function looksLikeMojibake(value) {
	return /[忙莽氓盲茅猫閸氶弻鏉╅弸]/.test(String(value || ''));
}

function decodeUnicodeEscapes(value) {
	return String(value || '').replace(/\\u([0-9a-fA-F]{4})/g, (_, hex) => {
		try {
			return String.fromCharCode(parseInt(hex, 16));
		} catch (error) {
			return _;
		}
	});
}

export function normalizeMojibakeText(value) {
	const source = String(value || '');
	if (!source) {
		return source;
	}
	const unicodeDecoded = decodeUnicodeEscapes(source);
	if (!looksLikeMojibake(unicodeDecoded)) {
		return unicodeDecoded;
	}
	try {
		const repaired = decodeURIComponent(escape(unicodeDecoded));
		if (countCjk(repaired) >= countCjk(unicodeDecoded)) {
			return repaired;
		}
	} catch (error) {}
	return unicodeDecoded;
}
