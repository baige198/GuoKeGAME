<script>
	import { ensureAuthAccess } from './utils/auth';

	export default {
		onLaunch() {
			setTimeout(() => {
				ensureAuthAccess();
			}, 200);
		},
		onShow() {},
		onHide() {}
	};
</script>

<style lang="scss">
	@font-face {
		font-family: 'Manrope';
		font-style: normal;
		font-weight: 400;
		font-display: swap;
		src: url('./static/fonts/manrope-400.ttf') format('truetype');
	}

	@font-face {
		font-family: 'Manrope';
		font-style: normal;
		font-weight: 500;
		font-display: swap;
		src: url('./static/fonts/manrope-500.ttf') format('truetype');
	}

	@font-face {
		font-family: 'Manrope';
		font-style: normal;
		font-weight: 600;
		font-display: swap;
		src: url('./static/fonts/manrope-600.ttf') format('truetype');
	}

	@font-face {
		font-family: 'Manrope';
		font-style: normal;
		font-weight: 700;
		font-display: swap;
		src: url('./static/fonts/manrope-700.ttf') format('truetype');
	}

	@font-face {
		font-family: 'Manrope';
		font-style: normal;
		font-weight: 800;
		font-display: swap;
		src: url('./static/fonts/manrope-800.ttf') format('truetype');
	}

	@font-face {
		font-family: 'Material Symbols Outlined';
		font-style: normal;
		font-weight: 400;
		font-display: block;
		src: url('./static/fonts/material-symbols-outlined.ttf') format('truetype');
	}

	page,
	view,
	text,
	button,
	input,
	textarea,
	image,
	swiper,
	swiper-item {
		box-sizing: border-box;
	}

	page {
		--gk-safe-top: env(safe-area-inset-top, 0px);
		--gk-safe-bottom: env(safe-area-inset-bottom, 0px);
		--gk-primary: #00c0aa;
		--gk-primary-deep: #109c8f;
		--gk-primary-rgb: 0, 192, 170;
		--gk-primary-deep-rgb: 16, 156, 143;
		--gk-accent: #ffb34f;
		--gk-download-start: #00c0aa;
		--gk-download-end: #19ccb4;
		--gk-download-deep: #109c8f;
		--gk-download-rgb: 0, 192, 170;
		--gk-download-end-rgb: 25, 204, 180;
		--gk-ink: #18211f;
		--gk-muted: #637774;
		--gk-muted-soft: #8a9692;
		--gk-line: rgba(7, 38, 35, 0.08);
		--gk-line-strong: rgba(224, 235, 231, 0.95);
		--gk-surface: rgba(255, 255, 255, 0.9);
		--gk-surface-solid: #ffffff;
		--gk-bg: #f4f7f6;
		--gk-page-bg: #ffffff;
		--gk-card-bg: #ffffff;
		--gk-card-soft: #f6fbf9;
		--gk-card-muted: #eef4f1;
		--gk-tabbar-bg: rgba(255, 255, 255, 0.96);
		--gk-tabbar-border: rgba(226, 226, 232, 0.96);
		--gk-shadow: 0 20rpx 60rpx rgba(10, 39, 35, 0.08);
		--gk-radius-xl: 32rpx;
		--gk-radius-lg: 24rpx;
		background: var(--gk-page-bg, #ffffff);
		color: var(--gk-ink);
		font-family: 'Manrope', 'Noto Sans SC', 'PingFang SC', 'Microsoft YaHei', sans-serif;
		overscroll-behavior-y: none;
	}

	button {
		border: 0;
		padding: 0;
		background: transparent;
		line-height: 1;
	}

	button::after {
		border: 0;
	}

	image {
		display: block;
	}

	.gk-page {
		min-height: 100vh;
		padding-bottom: 0;
		overscroll-behavior-y: none;
		background: var(--gk-bg);
	}

	.gk-shell {
		padding: 32rpx 28rpx 0;
	}

	.gk-card {
		background: var(--gk-surface);
		border: 1rpx solid var(--gk-line);
		border-radius: var(--gk-radius-xl);
		box-shadow: var(--gk-shadow);
		backdrop-filter: blur(20rpx);
	}

	.gk-soft-card {
		background: var(--gk-surface);
		border: 1rpx solid var(--gk-line);
		border-radius: var(--gk-radius-lg);
		box-shadow: 0 14rpx 40rpx rgba(10, 39, 35, 0.05);
	}

	.gk-section-title {
		font-size: 40rpx;
		font-weight: 800;
		letter-spacing: -1rpx;
		color: var(--gk-ink);
	}

	.gk-section-subtitle {
		margin-top: 8rpx;
		font-size: 24rpx;
		line-height: 1.6;
		color: var(--gk-muted);
	}

	.gk-pill {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		padding: 12rpx 24rpx;
		border-radius: 999rpx;
		font-size: 22rpx;
		font-weight: 700;
		background: rgba(var(--gk-primary-rgb), 0.12);
		color: var(--gk-primary-deep);
	}

	.gk-button-primary {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		min-height: 88rpx;
		padding: 0 32rpx;
		border-radius: 28rpx;
		background: linear-gradient(135deg, var(--gk-primary) 0%, var(--gk-primary-deep) 100%);
		color: #ffffff;
		font-size: 28rpx;
		font-weight: 800;
		box-shadow: 0 18rpx 40rpx rgba(var(--gk-primary-rgb), 0.28);
	}

	.gk-button-secondary {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		min-height: 88rpx;
		padding: 0 30rpx;
		border-radius: 28rpx;
		border: 1rpx solid var(--gk-line);
		background: var(--gk-card-soft);
		color: var(--gk-ink);
		font-size: 28rpx;
		font-weight: 700;
	}

	.gk-grid-2 {
		display: grid;
		grid-template-columns: repeat(2, minmax(0, 1fr));
		gap: 22rpx;
	}

	.gk-grid-3 {
		display: grid;
		grid-template-columns: repeat(3, minmax(0, 1fr));
		gap: 18rpx;
	}

	.gk-cover {
		position: relative;
		overflow: hidden;
		border-radius: 28rpx;
		background: linear-gradient(160deg, rgba(var(--gk-primary-rgb), 0.92), rgba(var(--gk-primary-deep-rgb), 0.96));
	}

	.gk-cover::after {
		content: '';
		position: absolute;
		inset: auto -10% -35% auto;
		width: 220rpx;
		height: 220rpx;
		border-radius: 999rpx;
		background: rgba(255, 255, 255, 0.12);
		filter: blur(6rpx);
	}

	.gk-input {
		width: 100%;
		min-height: 92rpx;
		padding: 0 28rpx;
		border: 1rpx solid var(--gk-line);
		border-radius: 26rpx;
		background: var(--gk-card-bg);
		font-size: 28rpx;
		color: var(--gk-ink);
	}

	.gk-field-label {
		margin-bottom: 14rpx;
		font-size: 24rpx;
		font-weight: 700;
		color: var(--gk-muted);
	}

	.gk-icon {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		font-family: 'Material Symbols Outlined';
		font-size: 24px;
		line-height: 1;
		font-style: normal;
		font-weight: normal;
		letter-spacing: normal;
		text-transform: none;
		white-space: nowrap;
		word-wrap: normal;
		direction: ltr;
		font-variation-settings:
			'FILL' 0,
			'wght' 500,
			'GRAD' 0,
			'opsz' 24;
	}

	.gk-icon--filled {
		font-variation-settings:
			'FILL' 1,
			'wght' 500,
			'GRAD' 0,
			'opsz' 24;
	}
</style>
