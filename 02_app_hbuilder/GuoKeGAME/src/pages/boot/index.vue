<template>
	<view class="boot-page" :style="gkSafeAreaVars">
		<view class="boot-page__hero" @click="openSplashTarget">
			<view class="boot-page__hero-fallback"></view>
			<image class="boot-page__hero-image" :src="heroImage" mode="aspectFill" @error="handleHeroImageError" />
			<view class="boot-page__hero-shade"></view>
			<view class="boot-page__countdown">
				<text class="boot-page__countdown-number">{{ countdownLabel }}</text>
				<text class="boot-page__countdown-text">s</text>
			</view>
		</view>

		<view class="boot-page__footer">
			<view class="boot-page__brand">
				<image class="boot-page__brand-icon" :src="brandIcon" mode="aspectFit" />
				<view class="boot-page__brand-copy">
					<text class="boot-page__brand-title">{{ brandTitle }}</text>
					<text class="boot-page__brand-subtitle">{{ brandSubtitle }}</text>
				</view>
			</view>

			<view class="boot-page__progress">
				<view class="boot-page__progress-track">
					<view class="boot-page__progress-fill" :style="{ width: `${progress}%` }"></view>
				</view>
				<text class="boot-page__progress-text">{{ progressText }}</text>
			</view>
		</view>
		<GkClientUpdateDialog
			:release="clientUpdateRelease"
			:visible="clientUpdateVisible"
			@close="closeClientUpdate"
			@download="handleClientUpdateDownload"
		/>
	</view>
</template>

<script>
	import GkClientUpdateDialog from '../../components/GkClientUpdateDialog.vue';
	import brandIcon from '../../img/guoke-topbar.png';
	import { preloadCurrentUser } from '../../services/auth';
	import { preloadLatestClientRelease } from '../../services/client';
	import { preloadFirstScreenContent, preloadSecondaryContent } from '../../services/content';
	import { preloadPlayerContent } from '../../services/player';
	import { getBackendBaseUrl, getUrlHostname, getUrlPathname, getUrlSearch } from '../../config/runtime';
	import { hasAuthSession } from '../../utils/auth';
	import { checkClientRelease, RELEASE_UPDATE_EVENT } from '../../utils/client-release';
	import { openExternalLink, sanitizeExternalUrl } from '../../utils/link';

	const BOOT_DURATION_MS = 3000;
	const INITIAL_COUNTDOWN = 3;
	const HERO_IMAGE_API = 'https://www.baozangtuku.com/d/file/p/20250715/small957ff69c25e0b51c5fa35a6f32dbcbac.jpg';
	const LEGACY_HERO_IMAGE_API = 'https://t.alcy.cc/moemp';
	const BAOZANGTUKU_PHONE_SOURCE_URL = 'https://www.baozangtuku.com/shouji/';
	const PLAYFUL_PROGRESS_TEXTS = [
		'果壳正在挑选好内容...',
		'热门榜单马上排好队...',
		'新鲜游戏正在整理...',
		'马上进入果壳 GAME...'
	];

	function encodeImageUrl(url) {
		const value = String(url || '').trim();
		if (!value) {
			return '';
		}
		try {
			return encodeURI(value);
		} catch (error) {
			return value;
		}
	}

	export default {
		components: {
			GkClientUpdateDialog
		},
		data() {
			return {
				brandIcon,
				clientUpdateRelease: null,
				clientUpdateVisible: false,
				brandSubtitle: '\u7cbe\u9009\u6e38\u620f \u00b7 \u6392\u884c\u53d1\u73b0 \u00b7 \u5373\u5f00\u5373\u73a9',
				brandTitle: '\u679c\u58f3 GAME',
				countdownLabel: INITIAL_COUNTDOWN,
				bootStartedAt: 0,
				heroImage: HERO_IMAGE_API,
				heroTargetUrl: '',
				hasEnteredApp: false,
				shouldSkipAutoEnter: false,
				progress: 0,
				progressText: PLAYFUL_PROGRESS_TEXTS[0]
			};
		},
		onLoad() {
			uni.$on(RELEASE_UPDATE_EVENT, this.showClientUpdate);
			setTimeout(() => {
				this.startBoot();
			}, 60);
		},
		onUnload() {
			uni.$off(RELEASE_UPDATE_EVENT, this.showClientUpdate);
		},
		methods: {
			startBoot() {
				this.bootStartedAt = Date.now();
				this.countdownLabel = INITIAL_COUNTDOWN;
				this.progress = 0;
				this.progressText = PLAYFUL_PROGRESS_TEXTS[0];
				this.startBootPreload();

				const ticker = setInterval(() => {
					this.syncBootProgress();
				}, 50);
				const enterTimer = setTimeout(() => {
					this.finishBoot(ticker, enterTimer);
				}, BOOT_DURATION_MS);
				this.syncBootProgress();
			},
			finishBoot(ticker, enterTimer) {
				if (this.hasEnteredApp) {
					return;
				}
				this.hasEnteredApp = true;
				clearInterval(ticker);
				clearTimeout(enterTimer);
				this.countdownLabel = 0;
				this.progress = 100;
				this.progressText = '\u52a0\u8f7d\u5b8c\u6210\uff0c\u6b63\u5728\u8fdb\u5165...';

				if (this.shouldSkipAutoEnter) {
					return;
				}
				this.startBackgroundPreload();
				this.enterApp();
			},
			enterApp() {
				const target = hasAuthSession() ? '/pages/home/index' : '/pages/auth/login';
				if (target === '/pages/home/index' && typeof uni.switchTab === 'function') {
					uni.switchTab({ url: target });
					return;
				}
				uni.reLaunch({ url: target });
			},
			startBootPreload() {
				this.loadSplashConfig();
				this.preloadBootCriticalContent();
			},
			preloadBootCriticalContent() {
				setTimeout(() => {
					preloadFirstScreenContent({ force: false }).catch(() => {});
				}, 180);
			},
			startBackgroundPreload() {
				setTimeout(() => {
					preloadSecondaryContent({ force: false }).catch(() => {});
				}, 260);
				setTimeout(() => {
					this.preloadTabPages().catch(() => {});
				}, 900);
				setTimeout(() => {
					this.checkUpdateOnBoot().catch(() => {});
				}, 1400);
			},
			syncBootProgress() {
				const elapsed = Math.max(0, Date.now() - this.bootStartedAt);
				const ratio = Math.min(1, elapsed / BOOT_DURATION_MS);
				this.progress = Math.min(99, Math.floor(ratio * 100));
				this.countdownLabel = Math.max(0, Math.ceil((BOOT_DURATION_MS - elapsed) / 1000));
				const textIndex = Math.min(
					PLAYFUL_PROGRESS_TEXTS.length - 1,
					Math.floor(ratio * PLAYFUL_PROGRESS_TEXTS.length)
				);
				this.progressText = PLAYFUL_PROGRESS_TEXTS[textIndex];
			},
			async loadSplashConfig() {
				try {
					const payload = await preloadLatestClientRelease({ force: false });
					const splash = payload?.boot_splash || {};
					if (splash?.image_url) {
						this.heroImage = this.normalizeHeroImage(splash.image_url);
					}
					this.heroTargetUrl = sanitizeExternalUrl(splash?.target_url || '');
				} catch (error) {}
			},
			async preloadTabPages() {
				if (!hasAuthSession()) {
					return;
				}
				await Promise.allSettled([
					preloadCurrentUser({ force: false }),
					preloadPlayerContent({ force: false })
				]);
			},
			normalizeHeroImage(imageUrl) {
				const value = String(imageUrl || '').trim();
				if (!value || value === LEGACY_HERO_IMAGE_API || value === BAOZANGTUKU_PHONE_SOURCE_URL) {
					return HERO_IMAGE_API;
				}
				if (/^https?:\/\//i.test(value)) {
					const hostname = getUrlHostname(value);
					const pathname = getUrlPathname(value);
					const search = getUrlSearch(value);
					const isLocalhost = hostname === 'localhost' || hostname === '127.0.0.1' || hostname === '0.0.0.0' || hostname === '::1';
					if (isLocalhost && pathname.startsWith('/profile/upload/')) {
						return encodeImageUrl(`${getBackendBaseUrl()}${pathname}${search}`);
					}
					return encodeImageUrl(value);
				}
				if (value.startsWith('//')) {
					return encodeImageUrl(`https:${value}`);
				}
				if (value.startsWith('/')) {
					return encodeImageUrl(`${getBackendBaseUrl()}${value}`);
				}
				return encodeImageUrl(value);
			},
			handleHeroImageError() {
				if (this.heroImage !== HERO_IMAGE_API) {
					this.heroImage = HERO_IMAGE_API;
				}
			},
			async checkUpdateOnBoot() {
				try {
					await checkClientRelease({
						force: true,
						interactive: false,
						notifyIfLatest: false
					});
				} catch (error) {}
			},
			showClientUpdate(release) {
				this.clientUpdateRelease = release;
				this.clientUpdateVisible = true;
				this.shouldSkipAutoEnter = true;
			},
			closeClientUpdate() {
				if (this.clientUpdateRelease?.forceUpdate) {
					return;
				}
				this.clientUpdateVisible = false;
				this.clientUpdateRelease = null;
				this.shouldSkipAutoEnter = false;
				this.enterApp();
			},
			handleClientUpdateDownload() {
				this.shouldSkipAutoEnter = true;
			},
			openSplashTarget() {
				if (!this.heroTargetUrl) {
					return;
				}
				this.shouldSkipAutoEnter = true;
				openExternalLink(this.heroTargetUrl);
			}
		}
	};
</script>

<style lang="scss" scoped>
	.boot-page {
		display: flex;
		flex-direction: column;
		min-height: 100vh;
		background: var(--gk-card-soft);
	}

	.boot-page__hero {
		position: relative;
		flex: 0 0 80vh;
		min-height: 80vh;
		overflow: hidden;
	}

	.boot-page__hero-fallback {
		position: absolute;
		inset: 0;
		background:
			linear-gradient(135deg, rgba(6, 41, 36, 0.96) 0%, rgba(14, 109, 95, 0.92) 52%, rgba(52, 201, 180, 0.84) 100%),
			radial-gradient(circle at 80% 18%, rgba(255, 255, 255, 0.18) 0, transparent 20%);
	}

	.boot-page__hero-image {
		position: absolute;
		inset: 0;
		z-index: 1;
		width: 100%;
		height: 100%;
		display: block;
	}

	.boot-page__hero-shade {
		position: absolute;
		inset: 0;
		z-index: 2;
		background:
			linear-gradient(180deg, rgba(10, 22, 21, 0.08) 0%, rgba(10, 22, 21, 0.18) 58%, rgba(10, 22, 21, 0.42) 100%),
			radial-gradient(circle at 82% 16%, rgba(var(--gk-primary-rgb), 0.24) 0, transparent 22%);
	}

	.boot-page__countdown {
		position: absolute;
		z-index: 3;
		top: calc(28rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px)));
		right: 26rpx;
		display: inline-flex;
		align-items: center;
		justify-content: center;
		gap: 4rpx;
		min-width: 86rpx;
		height: 54rpx;
		padding: 0 18rpx;
		border-radius: 999rpx;
		background: rgba(10, 22, 21, 0.44);
		backdrop-filter: blur(16rpx);
	}

	.boot-page__countdown-number {
		font-size: 24rpx;
		font-weight: 900;
		color: #ffffff;
	}

	.boot-page__countdown-text {
		font-size: 18rpx;
		font-weight: 800;
		color: rgba(255, 255, 255, 0.78);
	}

	.boot-page__footer {
		position: relative;
		z-index: 3;
		flex: 1 1 auto;
		display: flex;
		flex-direction: column;
		justify-content: center;
		gap: 26rpx;
		padding: 24rpx 30rpx calc(28rpx + var(--gk-safe-bottom, env(safe-area-inset-bottom, 0px)));
		background: var(--gk-card-bg);
		border-top-left-radius: 32rpx;
		border-top-right-radius: 32rpx;
		margin-top: -18rpx;
		box-shadow: 0 -10rpx 26rpx rgba(15, 33, 30, 0.05);
	}

	.boot-page__brand {
		display: flex;
		align-items: center;
		gap: 18rpx;
	}

	.boot-page__brand-icon {
		width: 72rpx;
		height: 72rpx;
		flex-shrink: 0;
		opacity: 1;
	}

	.boot-page__brand-copy {
		flex: 1;
		min-width: 0;
		display: flex;
		flex-direction: column;
		gap: 6rpx;
	}

	.boot-page__brand-title {
		font-size: 30rpx;
		font-weight: 900;
		color: var(--gk-ink);
		letter-spacing: 0.6rpx;
	}

	.boot-page__brand-subtitle {
		font-size: 18rpx;
		font-weight: 700;
		color: var(--gk-muted);
	}

	.boot-page__progress {
		display: flex;
		flex-direction: column;
		gap: 12rpx;
	}

	.boot-page__progress-track {
		overflow: hidden;
		height: 10rpx;
		border-radius: 999rpx;
		background: var(--gk-card-muted);
	}

	.boot-page__progress-fill {
		height: 100%;
		border-radius: inherit;
		background: linear-gradient(90deg, var(--gk-primary) 0%, var(--gk-primary-deep) 100%);
		box-shadow: 0 8rpx 16rpx rgba(var(--gk-primary-rgb), 0.18);
		transition: width 0.24s ease;
	}

	.boot-page__progress-text {
		font-size: 18rpx;
		font-weight: 700;
		color: var(--gk-muted);
	}
</style>


