<template>
	<view class="detail-page" :style="gkSafeAreaVars">
		<view class="detail-topbar">
			<view class="detail-topbar__button" @click="goBack">
				<text class="gk-icon detail-topbar__icon">arrow_back</text>
			</view>
			<view class="detail-topbar__button" @click="shareGame">
				<text class="gk-icon detail-topbar__icon">share</text>
			</view>
		</view>

		<scroll-view class="detail-scroll" scroll-y>
			<view class="detail-hero">
				<image class="detail-hero__image" :src="hero.image" mode="aspectFill" />
				<view class="detail-hero__overlay"></view>
			</view>

			<view class="detail-shell">
				<view class="detail-identity">
					<image class="detail-identity__icon" :src="game.cover" mode="aspectFill" />
					<view class="detail-identity__body">
						<view class="detail-identity__meta">
							<view class="detail-identity__badge">
								<text class="gk-icon gk-icon--filled detail-identity__badge-icon">auto_awesome</text>
								<text class="detail-identity__badge-text">编辑精选</text>
							</view>
							<view class="detail-identity__rating">
								<text class="gk-icon gk-icon--filled detail-identity__rating-star">star</text>
								<text class="detail-identity__rating-text">{{ hero.rating }}</text>
							</view>
						</view>
						<text class="detail-identity__title">{{ hero.title }}</text>
						<text class="detail-identity__genre">{{ hero.genre }}</text>
					</view>
				</view>

				<view class="detail-download-row">
				<button class="detail-download" :class="[`detail-download--${downloadStatus}`]" :disabled="downloadStatus === 'installing'" @click="handlePrimaryAction">
					<text class="gk-icon gk-icon--filled detail-download__icon">{{ downloadIcon }}</text>
					<text class="detail-download__text">{{ downloadLabel }}</text>
				</button>
					<button v-if="canCancelDownload" class="detail-download-cancel" @click="cancelDownload">
						<text class="gk-icon detail-download-cancel__icon">close</text>
					</button>
				</view>
				<view v-if="showDownloadProgress" class="detail-download-progress">
					<view class="detail-download-progress__track">
						<view class="detail-download-progress__bar" :style="{ width: `${downloadProgress}%` }"></view>
					</view>
					<text class="detail-download-progress__text">{{ downloadProgress }}%</text>
				</view>

				<view class="detail-section detail-section--shots">
					<view class="detail-section__head">
						<text class="detail-section__title">精选截图</text>
						<text class="detail-section__link">{{ detailShots.length }} 张</text>
					</view>
					<scroll-view class="detail-shot-row" scroll-x show-scrollbar="false">
						<view class="detail-shot-row__inner">
							<image
								v-for="(shot, index) in detailShots"
								:key="`${shot}-${index}`"
								class="detail-shot"
								:src="shot"
								mode="aspectFill"
								@click="previewShot(index)"
							/>
							<view v-if="!detailShots.length" class="detail-shot-empty">
								<text class="gk-icon detail-shot-empty__icon">image</text>
								<text class="detail-shot-empty__text">暂无精选截图</text>
							</view>
						</view>
					</scroll-view>
				</view>

				<view class="detail-section">
					<text class="detail-section__title">关于游戏</text>
					<text class="detail-about" :class="{ 'detail-about--collapsed': !aboutExpanded && isAboutLong }">{{ detailAbout }}</text>
					<button v-if="isAboutLong" class="detail-about-toggle" @click="toggleAbout">
						{{ aboutExpanded ? '收起' : '展开' }}
					</button>
					<view class="detail-tags">
						<view v-for="tag in detailTags" :key="tag" class="detail-tag">{{ tag }}</view>
					</view>
				</view>

				<view class="detail-section">
					<text class="detail-section__title">详细信息</text>
					<view class="detail-meta-grid">
						<view v-for="item in detailMeta" :key="item.label" class="detail-meta-card">
							<text class="gk-icon detail-meta-card__icon" :class="[`detail-meta-card__icon--${item.tone}`]">
								{{ item.icon }}
							</text>
							<text class="detail-meta-card__label">{{ item.label }}</text>
							<text class="detail-meta-card__value">{{ item.value }}</text>
						</view>
					</view>
				</view>

					<view class="detail-section">
					<view class="detail-section__head">
						<text class="detail-section__title">评分与热度</text>
					</view>
					<view class="detail-rating">
						<view class="detail-rating__summary">
							<text class="detail-rating__score">{{ hero.rating }}</text>
							<view class="detail-rating__stars">
								<text v-for="index in 5" :key="index" class="gk-icon gk-icon--filled detail-rating__star">
									{{ index <= roundedRatingStars ? 'star' : 'star_border' }}
								</text>
							</view>
							<text class="detail-rating__count">{{ ratingCountText }}</text>
						</view>
						<view class="detail-rating__bars">
							<view v-for="item in ratingMetrics" :key="item.label" class="detail-rating__bar-row">
								<text class="detail-rating__bar-label">{{ item.label }}</text>
								<view class="detail-rating__bar-track">
									<view class="detail-rating__bar-fill" :style="{ width: item.width }"></view>
								</view>
								<text class="detail-rating__bar-value">{{ item.value }}</text>
							</view>
						</view>
					</view>
					<view class="detail-stat-row">
						<view class="detail-stat">
							<text class="detail-stat__value">{{ heatText }}</text>
							<text class="detail-stat__label">热度</text>
						</view>
						<view class="detail-stat">
							<text class="detail-stat__value">{{ downloadCountText }}</text>
							<text class="detail-stat__label">转存</text>
						</view>
						<view class="detail-stat">
							<text class="detail-stat__value">{{ favoriteCountText }}</text>
							<text class="detail-stat__label">收藏</text>
						</view>
					</view>
				</view>
			</view>
		</scroll-view>

		<view class="detail-footer">
			<button
				class="detail-footer__wishlist"
				:class="{ 'detail-footer__wishlist--active': isFavorite }"
				@click="toggleCurrentFavorite"
			>
				<text class="gk-icon gk-icon--filled detail-footer__wishlist-icon">bookmark</text>
				<text class="detail-footer__wishlist-text">{{ isFavorite ? '已加入收藏' : '加入收藏' }}</text>
			</button>
		</view>

		<view v-if="showShareSheet" class="detail-share" @click="closeShareSheet">
			<view class="detail-share__backdrop"></view>
			<view class="detail-share__sheet" @click.stop>
				<view class="detail-share__handle"></view>
				<text class="detail-share__title">分享到</text>
				<view class="detail-share__grid">
					<view v-for="item in shareOptions" :key="item.type" class="detail-share__option" @click="shareTo(item.type)">
						<view class="detail-share__icon-wrap" :class="[`detail-share__icon-wrap--${item.type}`]">
							<text class="gk-icon detail-share__link-icon">{{ item.icon }}</text>
						</view>
						<text class="detail-share__label">{{ item.label }}</text>
					</view>
				</view>
				<button class="detail-share__cancel" @click="closeShareSheet">取消</button>
			</view>
		</view>
	</view>
</template>

<script>
	import { fetchDownloadHub } from '../../services/client';
	import { fetchGameDetail, recordGameTransfer, toggleAppFavorite } from '../../services/games';
	import { getApiBaseUrl } from '../../config/runtime';
	import { hasAuthSession } from '../../utils/auth';
	import {
		buildGameSnapshot,
		getDownloadRecord,
		isPackageInstalled,
		localFileExists,
		openInstalledPackage,
		removeDownloadRecord,
		removeFavoriteRecord,
		saveDownloadRecord,
		saveFavoriteRecord
	} from '../../utils/downloads';
	import { getActiveDownloadTask, removeActiveDownloadTask, setActiveDownloadTask } from '../../utils/download-tasks';
	import {
		bindDownloadNotificationActions,
		cancelDownloadNotification,
		completeDownloadNotification,
		failDownloadNotification,
		unbindDownloadNotificationActions,
		updateDownloadNotification
	} from '../../utils/download-notifications';
	import { openExternalLink, sanitizeExternalUrl } from '../../utils/link';
	import { getDownloadRootPath } from '../../utils/personalization';

	const fallbackHero = {
		title: '游戏详情',
		genre: '精选游戏',
		size: '',
		rating: '0.0',
		image: ''
	};

	const internalDownloadPathPattern = /^\/api\/games\/catalog\/\d+\/download\/?$/i;
	const appDownloadPathPattern = /^\/api\/app\/content\/\d+\/download\/?$/i;

	function extractExternalDownloadUrl(value) {
		const rawValue = String(value || '').trim();
		if (!rawValue || internalDownloadPathPattern.test(rawValue) || /^(\/|\.\/|\.\.\/)/.test(rawValue) && !appDownloadPathPattern.test(rawValue)) {
			return '';
		}
		if (appDownloadPathPattern.test(rawValue)) {
			return '';
		}
		const matchedUrl = rawValue.match(/(?:https?:)?\/\/[^\s"'<>]+|(?:www\.)?[a-z0-9.-]+\.[a-z]{2,}[^\s"'<>]*/i);
		const candidate = (matchedUrl ? matchedUrl[0] : rawValue).replace(/[\]),.;\u3002\uff0c\uff1b]+$/g, '');
		return sanitizeExternalUrl(candidate);
	}

	function resolveExternalDownloadUrl(remoteGame) {
		const candidates = [
			remoteGame?.direct_download_url,
			remoteGame?.primary_download_url,
			remoteGame?.download_url,
			remoteGame?.netdisk_url,
			remoteGame?.pan_url,
			remoteGame?.share_url
		];
		for (const candidate of candidates) {
			const resolvedUrl = extractExternalDownloadUrl(candidate);
			if (resolvedUrl) {
				return resolvedUrl;
			}
		}
		return '';
	}

	function resolveDownloadUrl(value) {
		const rawValue = String(value || '').trim();
		if (!rawValue) {
			return '';
		}
		if (/^\/api\//i.test(rawValue)) {
			return `${getApiBaseUrl().replace(/\/api$/, '')}${rawValue}`;
		}
		if (/^\//.test(rawValue)) {
			return `${getApiBaseUrl()}${rawValue}`;
		}
		return sanitizeExternalUrl(rawValue);
	}

	function isDirectPackageUrl(value) {
		const targetUrl = sanitizeExternalUrl(value);
		if (!targetUrl) {
			return false;
		}
		const path = targetUrl.split('#')[0].split('?')[0].toLowerCase();
		return /\.(apk|xapk|apks|apkm)$/.test(path);
	}

	function buildDownloadFilename(targetUrl) {
		const rootPath = getDownloadRootPath();
		const cleanUrl = String(targetUrl || '').split('?')[0].split('#')[0];
		const matchedName = cleanUrl.match(/([^/]+)$/);
		const rawName = matchedName ? matchedName[1] : '';
		const filename = rawName && /\.[a-z0-9]{2,6}$/i.test(rawName)
			? rawName
			: `guoke-${Date.now()}.apk`;
		try {
			return `${rootPath}${decodeURIComponent(filename)}`;
		} catch (error) {
			return `${rootPath}${filename}`;
		}
	}

	function normalizeImageKey(value) {
		return String(value || '').split('?')[0].replace(/^https?:/, '').replace(/\/+$/, '').toLowerCase();
	}

	function parseSizeToBytes(value) {
		const text = String(value || '').trim();
		if (!text) {
			return 0;
		}
		const match = text.match(/([\d.]+)\s*(GB|G|MB|M|KB|K)/i);
		if (!match) {
			return 0;
		}
		const amount = Number(match[1]) || 0;
		const unit = match[2].toUpperCase();
		if (unit === 'GB' || unit === 'G') {
			return amount * 1024 * 1024 * 1024;
		}
		if (unit === 'MB' || unit === 'M') {
			return amount * 1024 * 1024;
		}
		return amount * 1024;
	}

	function isSuspiciousDownloadedSize(downloadedSize, expectedSize) {
		const size = Number(downloadedSize) || 0;
		if (expectedSize > 0) {
			return size > 0 && size < Math.min(expectedSize * 0.1, 1024 * 1024);
		}
		return size > 0 && size < 256 * 1024;
	}

	function uniqueTextList(values) {
		const seen = new Set();
		return (values || []).map((item) => String(item || '').trim()).filter((item) => {
			if (!item || seen.has(item)) {
				return false;
			}
			seen.add(item);
			return true;
		});
	}

	function compactCount(value) {
		const number = Number(value) || 0;
		if (number >= 10000) {
			return `${(number / 10000).toFixed(number >= 100000 ? 0 : 1)}万`;
		}
		return String(number);
	}

	function clampPercent(value, minimum = 0) {
		const percent = Math.max(minimum, Math.min(100, Number(value) || 0));
		return `${percent.toFixed(percent % 1 === 0 ? 0 : 1)}%`;
	}

	function truncateShareText(value, maxLength = 34) {
		const text = String(value || '')
			.replace(/\s+/g, ' ')
			.replace(/[#*_`~<>]/g, '')
			.trim();
		if (!text) {
			return '发现一款值得看看玩的移动内容。';
		}
		return text.length > maxLength ? `${text.slice(0, maxLength)}...` : text;
	}

	function collectScreenshotUrls(remoteGame) {
		const buckets = [
			remoteGame?.screenshots,
			remoteGame?.screenshot_urls,
			remoteGame?.screenshotUrls,
			remoteGame?.screenshot_urls_text,
			remoteGame?.screenshotUrlsText,
			remoteGame?.images,
			remoteGame?.image_urls
		];
		const result = [];
		buckets.forEach((bucket) => {
			if (!bucket) {
				return;
			}
			if (Array.isArray(bucket)) {
				bucket.forEach((item) => {
					const value = typeof item === 'string' ? item : (item?.image_url || item?.url || item?.src || '');
					if (value) {
						result.push(value);
					}
				});
				return;
			}
			String(bucket)
				.split(/[\r\n,，;；]+/)
				.map((item) => item.trim())
				.filter(Boolean)
				.forEach((item) => result.push(item));
		});
		return uniqueTextList(result);
	}

	export default {
		data() {
			return {
				currentGameId: null,
				aboutExpanded: false,
				detailAbout: '正在加载游戏详情...',
				detailMeta: [],
				detailShots: [],
				detailTags: [],
				downloadLabel: '\u7acb\u5373\u4e0b\u8f7d',
				downloadProgress: 0,
				downloadStatus: 'idle',
				downloadTask: null,
				downloadedFilePath: '',
				isCancellingDownload: false,
				game: {
					id: null,
					cover: ''
				},
				hero: { ...fallbackHero },
				downloadUrl: '',
				downloadProvider: '',
				expectedDownloadSize: 0,
				currentSnapshot: null,
				isActionBusy: false,
				isFavorite: false,
				isFavoriteBusy: false,
				libraryStatus: '',
				primaryActionLabel: '\u7acb\u5373\u4e0b\u8f7d',
				downloadLandingUrl: '',
				ratingCount: 0,
				viewCount: 0,
				downloadCount: 0,
				favoriteCount: 0,
				shareOptions: [
					{ type: 'wechat', label: '微信', icon: 'forum' },
					{ type: 'qq', label: 'QQ', icon: 'chat' },
					{ type: 'weibo', label: '微博', icon: 'public' },
					{ type: 'link', label: '复制链接', icon: 'link' }
				],
				showShareSheet: false
			};
		},
		onLoad(options) {
			if (options && options.share === '1') {
				this.showShareSheet = true;
			}
			if (options && options.id) {
				const parsedId = Number(options.id);
				if (!Number.isNaN(parsedId) && parsedId > 0) {
					this.currentGameId = parsedId;
					this.game.id = parsedId;
				}
			}
			this.refreshDetailMeta();
			this.refreshDownloadLabel();
		},
		onShow() {
			if (this.currentGameId) {
				this.loadRemoteGame();
			}
		},
		onUnload() {
			if (this.currentGameId) {
				unbindDownloadNotificationActions(this.currentGameId);
			}
		},
		computed: {
			canCancelDownload() {
				return this.downloadStatus === 'downloading' || this.downloadStatus === 'paused';
			},
			downloadCountText() {
				return compactCount(this.downloadCount);
			},
			downloadIcon() {
				if (this.downloadStatus === 'downloading') {
					return 'pause';
				}
				if (this.downloadStatus === 'paused') {
					return 'play_arrow';
				}
				if (this.downloadStatus === 'completed') {
					return 'download_done';
				}
				if (this.downloadStatus === 'installed') {
					return 'play_arrow';
				}
				return 'download';
			},
			favoriteCountText() {
				return compactCount(this.favoriteCount);
			},
			heatText() {
				return compactCount(this.viewCount);
			},
			isAboutLong() {
				return String(this.detailAbout || '').length > 80;
			},
			ratingCountText() {
				const count = Number(this.ratingCount) || 0;
				return `${count.toLocaleString('zh-CN')} 条评价`;
			},
			ratingMetrics() {
				const score = Math.max(0, Math.min(10, Number(this.hero.rating) || 0));
				return [10, 8, 6, 4].map((level) => {
					const progress = Math.min(100, (score / level) * 100);
					return {
						label: `${level}分`,
						value: `${Math.round(progress)}%`,
						width: clampPercent(progress)
					};
				});
			},
			roundedRatingStars() {
				const score = Math.max(0, Math.min(10, Number(this.hero.rating) || 0));
				return Math.max(0, Math.min(5, Math.round(score / 2)));
			},
			shareHref() {
				const id = this.currentGameId || this.game.id || '';
				return `${getApiBaseUrl().replace(/\/api$/, '')}/download/app-game-detail.html?id=${encodeURIComponent(id)}`;
			},
			shareDownloadUrl() {
				return this.downloadLandingUrl || `${getApiBaseUrl().replace(/\/api$/, '')}/download`;
			},
			showDownloadProgress() {
				return ['downloading', 'paused', 'completed'].includes(this.downloadStatus);
			}
		},
		methods: {
			applyRemoteGame(remoteGame) {
				if (!remoteGame) {
					return;
				}

				const cover = remoteGame.cover_url || remoteGame.icon_url || '';
				const icon = remoteGame.icon_url || remoteGame.cover_url || '';
				const rawShots = collectScreenshotUrls(remoteGame);
				const iconKey = normalizeImageKey(icon || cover);
				const shots = rawShots.filter((shot, index, list) => {
					const key = normalizeImageKey(shot);
					return key && key !== iconKey && list.findIndex((candidate) => normalizeImageKey(candidate) === key) === index;
				});

				this.currentGameId = remoteGame.id;
				this.aboutExpanded = false;
				this.game = {
					id: remoteGame.id,
					cover: icon || cover
				};
				this.hero = {
					title: remoteGame.title || fallbackHero.title,
					genre: remoteGame.genre || remoteGame.category || fallbackHero.genre,
					size: remoteGame.size || '',
					rating: remoteGame.rating || fallbackHero.rating,
					image: cover || icon
				};
				this.downloadUrl = resolveExternalDownloadUrl(remoteGame);
				this.downloadProvider = remoteGame.download_provider || '';
				this.expectedDownloadSize = parseSizeToBytes(remoteGame.size || remoteGame.file_size_text || '');
				this.currentSnapshot = buildGameSnapshot(remoteGame);
				this.ratingCount = Number(remoteGame.rating_count || remoteGame.source_like_count) || 0;
				this.viewCount = Number(remoteGame.heat_count || remoteGame.view_count || remoteGame.source_heat_count) || 0;
				this.downloadCount = Number(remoteGame.download_count) || 0;
				this.favoriteCount = Number(remoteGame.favorite_count) || 0;
				this.detailAbout = remoteGame.description || remoteGame.summary || '暂无简介，后续会在后台补充更完整的游戏介绍。';
				const remoteTags = Array.isArray(remoteGame.tags) && remoteGame.tags.length
					? remoteGame.tags
					: (Array.isArray(remoteGame.category_tags) && remoteGame.category_tags.length
						? remoteGame.category_tags
						: [remoteGame.category, remoteGame.genre].filter(Boolean));
				this.detailTags = uniqueTextList(remoteTags);
				this.detailShots = shots.length ? shots : rawShots;
				this.isFavorite = Boolean(remoteGame.is_favorited);
				this.libraryStatus = remoteGame.library_status || '';
				this.restoreDownloadState(remoteGame);
				this.bindCurrentDownloadNotification();
				this.primaryActionLabel = this.resolvePrimaryActionLabel();
				this.refreshDetailMeta(remoteGame);
				this.refreshDownloadLabel();
			},
			closeShareSheet() {
				this.showShareSheet = false;
			},
			ensureSignedIn(actionText = '继续操作') {
				if (hasAuthSession()) {
					return true;
				}
				uni.showToast({
					title: `请先登录后再${actionText}`,
					icon: 'none'
				});
				setTimeout(() => {
					uni.reLaunch({ url: '/pages/auth/login' });
				}, 300);
				return false;
			},
			formatDateText(value) {
				if (!value) {
					return '待同步';
				}
				const date = new Date(value);
				if (Number.isNaN(date.getTime())) {
					return '待同步';
				}
				return date.toLocaleDateString('zh-CN');
			},
			goBack() {
				if (getCurrentPages().length > 1) {
					uni.navigateBack();
					return;
				}
				uni.switchTab({ url: '/pages/home/index' });
			},
			async loadRemoteGame() {
				try {
					const payload = await fetchGameDetail(this.currentGameId);
					if (payload && payload.game) {
						this.applyRemoteGame(payload.game);
					}
				} catch (error) {
					uni.showToast({
						title: error.message || '详情加载失败',
						icon: 'none'
					});
				}
			},
			refreshDetailMeta(remoteGame = null) {
				const currentGame = remoteGame || {};
				this.detailMeta = [
					{ label: '大小', value: currentGame.size || this.hero.size || '待同步', icon: 'database', tone: 'blue' },
					{ label: '版本', value: currentGame.version || '待同步', icon: 'update', tone: 'green' },
					{ label: '更新', value: this.formatDateText(currentGame.updated_at), icon: 'calendar_today', tone: 'orange' },
					{
						label: '收藏状态',
						value: this.isFavorite ? '已收藏' : '未收藏',
						icon: 'favorite',
						tone: 'teal'
					}
				];
			},
			refreshDownloadLabel() {
				if (this.downloadStatus === 'downloading') {
					this.downloadLabel = `下载中 ${this.downloadProgress}%`;
					return;
				}
				if (this.downloadStatus === 'paused') {
					this.downloadLabel = `继续下载 ${this.downloadProgress}%`;
					return;
				}
				if (this.downloadStatus === 'completed') {
					this.downloadLabel = '安装 / 打开文件';
					return;
				}
				if (this.downloadStatus === 'installed') {
					this.downloadLabel = '打开游戏';
					return;
				}
				if (this.downloadStatus === 'installing') {
					this.downloadLabel = '正在安装';
					return;
				}
				this.downloadLabel = this.hero.size
					? `${this.primaryActionLabel} (${this.hero.size})`
					: this.primaryActionLabel;
			},
			resolvePrimaryActionLabel() {
				return '\u7acb\u5373\u4e0b\u8f7d';
			},
			shareGame() {
				this.showShareSheet = true;
				this.ensureDownloadLandingUrl();
			},
			async shareTo(type) {
				this.showShareSheet = false;
				await this.ensureDownloadLandingUrl();
				const title = this.hero.title || '果壳 GAME';
				const summary = this.buildShareSummary();
				const imageUrl = this.game.cover || this.hero.image || '';
				if (type === 'link') {
					this.copyShareLink('分享内容已复制');
					return;
				}
				const providerMap = {
					wechat: { provider: 'weixin', scene: 'WXSceneSession' },
					qq: { provider: 'qq' },
					weibo: { provider: 'sinaweibo' }
				};
				const config = providerMap[type];
				if (typeof uni.shareWithSystem === 'function') {
					uni.shareWithSystem({
						type: 'text',
						summary,
						href: this.shareDownloadUrl,
						success: () => uni.showToast({ title: '已唤起分享', icon: 'none' }),
						fail: () => this.copyShareLink('当前环境无法直接分享，链接已复制')
					});
					return;
				}
				if (typeof uni.share === 'function' && config) {
					uni.share({
						...config,
						type: 0,
						href: this.shareDownloadUrl,
						title,
						summary,
						imageUrl,
						success: () => uni.showToast({ title: '已唤起分享', icon: 'none' }),
						fail: () => this.copyShareLink('当前环境无法直接分享，链接已复制')
					});
					return;
				}
				if (typeof navigator !== 'undefined' && navigator.share) {
					navigator.share({ title, text: summary, url: this.shareDownloadUrl }).catch(() => this.copyShareLink());
					return;
				}
				this.copyShareLink('当前环境无法直接分享，链接已复制');
			},
			buildShareSummary() {
				const title = this.hero.title || '果壳 GAME';
				const brief = truncateShareText(this.detailAbout || this.hero.genre || '');
				return `${title}\n${brief}\n- GUOKEGAME\n下载APP：${this.shareDownloadUrl}`;
			},
			async ensureDownloadLandingUrl() {
				if (this.downloadLandingUrl) {
					return this.downloadLandingUrl;
				}
				try {
					const payload = await fetchDownloadHub({ force: false });
					const candidate = payload?.download_page_url || payload?.page_url || payload?.landing_url || '';
					this.downloadLandingUrl = this.resolveLandingUrl(candidate);
				} catch (error) {
					this.downloadLandingUrl = this.resolveLandingUrl('');
				}
				return this.downloadLandingUrl;
			},
			resolveLandingUrl(value) {
				const baseUrl = getApiBaseUrl().replace(/\/api$/, '');
				const rawValue = String(value || '').trim();
				if (/^https?:\/\//i.test(rawValue)) {
					return rawValue;
				}
				if (rawValue && rawValue.startsWith('/')) {
					return `${baseUrl}${rawValue}`;
				}
				return `${baseUrl}/download`;
			},
			async handlePrimaryAction() {
				const activeTask = getActiveDownloadTask(this.currentGameId);
				if (!this.downloadTask && activeTask?.task) {
					this.downloadTask = activeTask.task;
				}
				if (!this.currentGameId) {
					uni.showToast({ title: '请先从游戏列表进入详情页', icon: 'none' });
					return;
				}
				if (this.downloadStatus === 'downloading') {
					this.pauseDownload();
					return;
				}
				if (this.downloadStatus === 'completed') {
					this.installDownloadedFile();
					return;
				}
				if (this.downloadStatus === 'installed') {
					this.openInstalledGame();
					return;
				}
				if (this.downloadStatus === 'paused') {
					this.resumeDownload();
					return;
				}
				if (this.isActionBusy || this.downloadStatus === 'installing') {
					return;
				}
				let targetUrl = resolveDownloadUrl(this.downloadUrl);
				if (!targetUrl) {
					uni.showToast({
						title: '\u6682\u65e0\u53ef\u7528\u4e0b\u8f7d\u94fe\u63a5',
						icon: 'none'
					});
					return;
				}
				const shouldUseBackendProxy = true;
				targetUrl = `${getApiBaseUrl().replace(/\/api$/, '')}/api/app/content/${this.currentGameId}/download/`;
				this.isActionBusy = true;
				try {
					try {
						await recordGameTransfer(this.currentGameId);
					} catch (trackError) {
						// Tracking failure should not block the configured app download.
					}
					try {
						await this.downloadAndInstall(targetUrl);
					} catch (downloadError) {
						if (shouldUseBackendProxy) {
							uni.showToast({
								title: downloadError.message || '\u672a\u83b7\u53d6\u5230\u771f\u5b9e\u5b89\u88c5\u5305',
								icon: 'none'
							});
							return;
						}
						throw downloadError;
					}
				} catch (error) {
					uni.showToast({
						title: error.message || '\u4e0b\u8f7d\u5931\u8d25',
						icon: 'none'
					});
				} finally {
					this.isActionBusy = false;
					this.refreshDownloadLabel();
				}
			},
			downloadAndInstall(targetUrl) {
				return new Promise((resolve, reject) => {
					if (typeof plus !== 'undefined' && plus.downloader && typeof plus.downloader.createDownload === 'function') {
						this.downloadWithPlus(targetUrl, resolve, reject);
						return;
					}
					if (typeof uni.downloadFile !== 'function') {
						openExternalLink(targetUrl);
						resolve();
						return;
					}
					this.isCancellingDownload = false;
					this.downloadStatus = 'downloading';
					this.persistDownloadState('downloading');
					this.refreshDownloadLabel();
					this.syncDownloadNotification('downloading');
					const task = uni.downloadFile({
						url: targetUrl,
						filePath: buildDownloadFilename(targetUrl),
						success: (response) => {
							this.downloadTask = null;
							removeActiveDownloadTask(this.currentGameId);
							if (response.statusCode < 200 || response.statusCode >= 300) {
								this.downloadStatus = 'idle';
								this.persistDownloadState('failed');
								reject(new Error('\u4e0b\u8f7d\u670d\u52a1\u6682\u4e0d\u53ef\u7528'));
								return;
							}
							const filePath = response.tempFilePath || response.filePath;
							const downloadedSize = Number(response.fileSize || response.totalBytesWritten) || 0;
							if (isSuspiciousDownloadedSize(downloadedSize, this.expectedDownloadSize)) {
								this.downloadStatus = 'idle';
								this.downloadProgress = 0;
								this.persistDownloadState('failed');
								reject(new Error('下载链接异常，未获取到安装包'));
								return;
							}
							this.downloadedFilePath = filePath;
							this.downloadProgress = 100;
							this.downloadStatus = 'completed';
							this.persistDownloadState('completed', { filePath });
							completeDownloadNotification(this.currentGameId, this.buildDownloadNotificationPayload({ filePath }));
							this.refreshDownloadLabel();
							uni.showToast({ title: '下载完成', icon: 'none' });
							resolve();
						},
						fail: (error) => {
							this.downloadTask = null;
							removeActiveDownloadTask(this.currentGameId);
							if (this.isCancellingDownload) {
								this.isCancellingDownload = false;
								resolve();
								return;
							}
							if (this.downloadStatus === 'paused') {
								this.persistDownloadState('paused');
								resolve();
								return;
							}
							this.downloadStatus = 'idle';
							this.persistDownloadState('failed');
							reject(new Error(error?.errMsg || '\u4e0b\u8f7d\u5931\u8d25'));
						}
					});
					this.downloadTask = task;
					setActiveDownloadTask(this.currentGameId, {
						task,
						type: 'uni',
						targetUrl
					});
					if (task && typeof task.onProgressUpdate === 'function') {
						task.onProgressUpdate((progress) => {
							const downloadedSize = Number(progress.totalBytesWritten || progress.downloadedSize) || 0;
							const totalSize = Number(progress.totalBytesExpectedToWrite || progress.totalSize) || this.expectedDownloadSize || 0;
							this.downloadProgress = this.resolveDownloadProgress(progress.progress, downloadedSize, totalSize);
							this.persistDownloadState('downloading');
							this.syncDownloadNotification('downloading');
							this.refreshDownloadLabel();
						});
					}
				});
			},
			downloadWithPlus(targetUrl, resolve, reject) {
				this.isCancellingDownload = false;
				this.downloadStatus = 'downloading';
				this.persistDownloadState('downloading');
				this.refreshDownloadLabel();
				this.syncDownloadNotification('downloading');
				const task = plus.downloader.createDownload(targetUrl, { filename: getDownloadRootPath() }, (download, status) => {
					if (this.isCancellingDownload) {
						this.isCancellingDownload = false;
						resolve();
						return;
					}
					if (this.downloadStatus === 'paused') {
						return;
					}
					this.downloadTask = null;
					removeActiveDownloadTask(this.currentGameId);
					if (status === 200) {
						if (isSuspiciousDownloadedSize(download.downloadedSize, this.expectedDownloadSize)) {
							this.downloadStatus = 'idle';
							this.downloadProgress = 0;
							this.persistDownloadState('failed');
							reject(new Error('下载链接异常，未获取到安装包'));
							return;
						}
						this.downloadedFilePath = download.filename;
						this.downloadProgress = 100;
						this.downloadStatus = 'completed';
						this.persistDownloadState('completed', { filePath: download.filename });
						completeDownloadNotification(this.currentGameId, this.buildDownloadNotificationPayload({ filePath: download.filename }));
						this.refreshDownloadLabel();
						uni.showToast({ title: '下载完成', icon: 'none' });
						resolve();
						return;
					}
					this.downloadStatus = 'idle';
					this.persistDownloadState('failed');
					reject(new Error('下载服务暂不可用'));
				});
				setActiveDownloadTask(this.currentGameId, {
					task,
					type: 'plus',
					targetUrl
				});
				task.addEventListener('statechanged', (download) => {
					const downloadedSize = Number(download.downloadedSize) || 0;
					const totalSize = Number(download.totalSize) || this.expectedDownloadSize || 0;
					if (downloadedSize > 0 || totalSize > 0) {
						this.downloadProgress = this.resolveDownloadProgress(0, downloadedSize, totalSize);
						this.persistDownloadState('downloading');
						this.syncDownloadNotification('downloading');
						this.refreshDownloadLabel();
					}
				});
				this.downloadTask = task;
				task.start();
			},
			cancelDownload(options = {}) {
				const silent = options && options.silent === true;
				this.isCancellingDownload = true;
				const activeTask = getActiveDownloadTask(this.currentGameId);
				const task = this.downloadTask || activeTask?.task;
				if (task && typeof task.abort === 'function') {
					task.abort();
				}
				removeActiveDownloadTask(this.currentGameId);
				this.downloadTask = null;
				this.downloadProgress = 0;
				this.downloadStatus = 'idle';
				this.isActionBusy = false;
				removeDownloadRecord(this.currentGameId);
				cancelDownloadNotification(this.currentGameId);
				this.refreshDownloadLabel();
				if (!silent) {
					uni.showToast({ title: '已取消下载', icon: 'none' });
				}
			},
			resolveDownloadProgress(rawProgress, downloadedSize = 0, totalSize = 0) {
				const directProgress = Number(rawProgress) || 0;
				if (directProgress > 0) {
					return Math.max(1, Math.min(99, Math.floor(directProgress)));
				}
				const downloaded = Number(downloadedSize) || 0;
				const total = Number(totalSize) || 0;
				if (downloaded > 0 && total > 0) {
					return Math.max(1, Math.min(99, Math.floor(downloaded * 100 / total)));
				}
				if (downloaded > 0) {
					const downloadedMb = downloaded / (1024 * 1024);
					return Math.max(this.downloadProgress || 1, Math.min(95, Math.floor(8 + downloadedMb * 3)));
				}
				return this.downloadProgress || 1;
			},
			copyShareLink(message = '链接已复制') {
				const shareText = this.buildShareSummary();
				if (typeof uni.setClipboardData === 'function') {
					uni.setClipboardData({
						data: shareText,
						success: () => uni.showToast({ title: message, icon: 'none' }),
						fail: () => uni.showToast({ title: this.shareDownloadUrl, icon: 'none' })
					});
					return;
				}
				uni.showToast({ title: this.shareDownloadUrl, icon: 'none' });
			},
			installDownloadedFile() {
				if (!this.downloadedFilePath) {
					this.downloadStatus = 'idle';
					this.refreshDownloadLabel();
					return;
				}
				if (typeof plus !== 'undefined' && plus.runtime && typeof plus.runtime.install === 'function') {
					this.downloadStatus = 'installing';
					this.refreshDownloadLabel();
					plus.runtime.install(this.downloadedFilePath, {}, () => {
						this.downloadStatus = isPackageInstalled(this.currentSnapshot?.packageName) ? 'installed' : 'completed';
						this.persistDownloadState(this.downloadStatus, { filePath: this.downloadedFilePath });
						this.refreshDownloadLabel();
						uni.showToast({ title: '已开始安装', icon: 'none' });
					}, () => {
						this.downloadStatus = 'completed';
						this.persistDownloadState('completed', { filePath: this.downloadedFilePath });
						this.refreshDownloadLabel();
						uni.showToast({ title: '已下载，请按系统提示完成安装', icon: 'none' });
					});
					return;
				}
				openExternalLink(this.downloadedFilePath);
			},
			pauseDownload(options = {}) {
				const silent = options && options.silent === true;
				const activeTask = getActiveDownloadTask(this.currentGameId);
				const task = this.downloadTask || activeTask?.task;
				if (task && typeof task.pause === 'function') {
					this.downloadTask = task;
					this.downloadStatus = 'paused';
					this.isActionBusy = false;
					this.persistDownloadState('paused');
					this.refreshDownloadLabel();
					if (!silent) {
						uni.showToast({ title: '已暂停下载', icon: 'none' });
					}
					task.pause();
					return;
				}
				if (task && typeof task.abort === 'function') {
					this.downloadStatus = 'paused';
					task.abort();
					this.downloadTask = null;
					this.isActionBusy = false;
					this.persistDownloadState('paused');
					removeActiveDownloadTask(this.currentGameId);
					this.refreshDownloadLabel();
					if (!silent) {
						uni.showToast({ title: '已暂停下载', icon: 'none' });
					}
				}
			},
			resumeDownload(options = {}) {
				const silent = options && options.silent === true;
				const pausedTask = this.downloadTask || getActiveDownloadTask(this.currentGameId)?.task;
				if (pausedTask) {
					this.downloadTask = pausedTask;
				}
				if (this.downloadTask && typeof this.downloadTask.resume === 'function') {
					this.downloadStatus = 'downloading';
					this.persistDownloadState('downloading');
					this.downloadTask.resume();
					this.refreshDownloadLabel();
					if (!silent) {
						uni.showToast({ title: '继续下载中', icon: 'none' });
					}
					return true;
				}
				if (!silent) {
					uni.showToast({ title: '请重新点击立即下载', icon: 'none' });
				}
				return false;
			},
			bindCurrentDownloadNotification() {
				if (!this.currentGameId) {
					return;
				}
				bindDownloadNotificationActions(this.currentGameId, {
					pause: (options) => this.pauseDownload(options),
					resume: (options) => this.resumeDownload(options),
					cancel: (options) => this.cancelDownload(options),
					open: () => this.refreshDownloadLabel()
				});
			},
			buildDownloadNotificationPayload(extra = {}) {
				const snapshot = this.currentSnapshot || {};
				return {
					...snapshot,
					...extra,
					id: this.currentGameId,
					title: this.hero.title || snapshot.title || 'GUOKEGAME 下载任务',
					progress: this.downloadProgress,
					status: this.downloadStatus,
					filePath: extra.filePath || this.downloadedFilePath || ''
				};
			},
			syncDownloadNotification(status) {
				if (!this.currentGameId) {
					return;
				}
				this.bindCurrentDownloadNotification();
				updateDownloadNotification(this.buildDownloadNotificationPayload({ status }));
			},
			openInstalledGame() {
				openInstalledPackage(this.currentSnapshot?.packageName).catch((error) => {
					uni.showToast({ title: error.message || '打开游戏失败', icon: 'none' });
				});
			},
			persistDownloadState(status, extra = {}) {
				if (!this.currentGameId || !this.currentSnapshot) {
					return;
				}
				const record = {
					...this.currentSnapshot,
					...extra,
					id: this.currentGameId,
					status,
					progress: this.downloadProgress,
					filePath: extra.filePath || this.downloadedFilePath || ''
				};
				saveDownloadRecord(record);
				if (status === 'downloading' || status === 'paused') {
					this.bindCurrentDownloadNotification();
					updateDownloadNotification(record);
				} else if (status === 'completed') {
					completeDownloadNotification(this.currentGameId, record);
				} else if (status === 'failed') {
					failDownloadNotification(this.currentGameId, record);
				}
			},
			previewShot(index = 0) {
				if (!this.detailShots.length || typeof uni.previewImage !== 'function') {
					return;
				}
				const safeIndex = Math.max(0, Math.min(Number(index) || 0, this.detailShots.length - 1));
				uni.previewImage({
					current: this.detailShots[safeIndex],
					urls: this.detailShots,
					indicator: 'number',
					loop: true
				});
			},
			toggleAbout() {
				this.aboutExpanded = !this.aboutExpanded;
			},
			restoreDownloadState(remoteGame) {
				const snapshot = buildGameSnapshot(remoteGame);
				const record = getDownloadRecord(snapshot.id);
				if (snapshot.packageName && isPackageInstalled(snapshot.packageName)) {
					this.downloadStatus = 'installed';
					this.downloadProgress = 100;
					this.downloadedFilePath = record?.filePath || '';
					saveDownloadRecord({
						...snapshot,
						status: 'installed',
						progress: 100,
						filePath: this.downloadedFilePath
					});
					return;
				}
				if (!record) {
					return;
				}
				this.downloadProgress = Number(record.progress) || 0;
				this.downloadedFilePath = record.filePath || '';
				const activeTask = getActiveDownloadTask(snapshot.id);
				if (['downloading', 'paused', 'completed', 'installed'].includes(record.status)) {
					this.downloadStatus = record.status === 'downloading' && !activeTask?.task ? 'paused' : record.status;
				}
				if (activeTask?.task) {
					this.downloadTask = activeTask.task;
				}
				if (record.status === 'completed' && record.filePath) {
					this.verifyDownloadedFile(record.filePath);
				}
				if (record.status === 'downloading' && !activeTask?.task) {
					this.persistDownloadState('paused');
				}
				this.refreshDownloadLabel();
			},
			verifyDownloadedFile(filePath) {
				localFileExists(filePath).then((exists) => {
					if (exists || this.downloadStatus !== 'completed') {
						return;
					}
					removeDownloadRecord(this.currentGameId);
					this.downloadedFilePath = '';
					this.downloadProgress = 0;
					this.downloadStatus = 'idle';
					this.refreshDownloadLabel();
				});
			},
			async toggleCurrentFavorite() {
				if (!this.ensureSignedIn('收藏游戏')) {
					return;
				}
				if (!this.currentGameId || this.isFavoriteBusy) {
					if (!this.currentGameId) {
						uni.showToast({ title: '请先从游戏列表进入详情页', icon: 'none' });
					}
					return;
				}

				this.isFavoriteBusy = true;
				try {
					const payload = await toggleAppFavorite(this.currentGameId);
					const wasFavorite = this.isFavorite;
					this.isFavorite = Boolean(payload.active);
					if (this.isFavorite) {
						saveFavoriteRecord(this.currentSnapshot || { id: this.currentGameId, title: this.hero.title });
					} else {
						removeFavoriteRecord(this.currentGameId);
					}
					if (payload && payload.favorite_count !== undefined) {
						this.favoriteCount = Math.max(0, Number(payload.favorite_count) || 0);
					} else {
						if (this.isFavorite && !wasFavorite) {
							this.favoriteCount += 1;
						}
						if (!this.isFavorite && wasFavorite && this.favoriteCount > 0) {
							this.favoriteCount -= 1;
						}
					}
					this.refreshDetailMeta();
					const favoriteMessage = typeof payload?.active === 'boolean'
						? (payload.active ? '已加入收藏' : '已取消收藏')
						: (payload.detail || (this.isFavorite ? '已加入收藏' : '已取消收藏'));
					uni.showToast({
						title: favoriteMessage,
						icon: 'none'
					});
				} catch (error) {
					if (/authentication required|登录|请先登录/i.test(error.message || '')) {
						uni.showToast({ title: '登录已失效，请重新登录', icon: 'none' });
						setTimeout(() => {
							uni.reLaunch({ url: '/pages/auth/login' });
						}, 300);
						return;
					}
					uni.showToast({ title: error.message || '收藏操作失败', icon: 'none' });
				} finally {
					this.isFavoriteBusy = false;
				}
			},
		}
	};
</script>

<style lang="scss" scoped>
	.detail-page {
		position: relative;
		min-height: 100vh;
		background: var(--gk-page-bg);
		color: var(--gk-ink);
	}

	.detail-topbar {
		position: fixed;
		top: 0;
		left: 0;
		right: 0;
		z-index: 40;
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: calc(22rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px))) 24rpx 0;
	}

	.detail-topbar__button {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 72rpx;
		height: 72rpx;
		border-radius: 999rpx;
		background: var(--gk-surface);
		backdrop-filter: blur(14rpx);
		box-shadow: 0 10rpx 24rpx rgba(13, 34, 31, 0.08);
	}

	.detail-topbar__icon {
		font-size: 32rpx;
		color: var(--gk-muted);
	}

	.detail-scroll {
		min-height: 100vh;
	}

	.detail-hero {
		position: relative;
		height: 640rpx;
		overflow: hidden;
		background: linear-gradient(135deg, #dff6f1 0%, #f7fbf9 100%);
	}

	.detail-hero__image {
		width: 100%;
		height: 100%;
	}

	.detail-hero__overlay {
		position: absolute;
		inset: 0;
		background: linear-gradient(180deg, rgba(255, 255, 255, 0) 0%, rgba(255, 255, 255, 0.2) 54%, #ffffff 100%);
	}

	.detail-shell {
		position: relative;
		z-index: 1;
		margin-top: -138rpx;
		padding: 0 20rpx 182rpx;
	}

	.detail-identity {
		display: flex;
		align-items: center;
		gap: 20rpx;
		padding: 24rpx;
		border: 1rpx solid var(--gk-line-strong);
		border-radius: 28rpx;
		background: var(--gk-card-bg);
		box-shadow: 0 18rpx 34rpx rgba(0, 81, 71, 0.08);
	}

	.detail-identity__icon {
		width: 144rpx;
		height: 144rpx;
		border-radius: 22rpx;
		flex-shrink: 0;
		background: var(--gk-card-muted);
		box-shadow: 0 10rpx 20rpx rgba(17, 27, 25, 0.1);
	}

	.detail-identity__body {
		flex: 1;
		min-width: 0;
	}

	.detail-identity__meta {
		display: flex;
		align-items: center;
		gap: 12rpx;
		margin-bottom: 10rpx;
	}

	.detail-identity__badge,
	.detail-identity__rating {
		display: inline-flex;
		align-items: center;
		gap: 4rpx;
		padding: 8rpx 12rpx;
		border-radius: 12rpx;
	}

	.detail-identity__badge {
		background: linear-gradient(135deg, #d8f8f1 0%, #b8efe5 100%);
		color: var(--gk-primary-deep);
	}

	.detail-identity__rating {
		background: rgba(255, 248, 220, 0.8);
		color: #6c5508;
	}

	.detail-identity__badge-icon,
	.detail-identity__rating-star {
		font-size: 16rpx;
	}

	.detail-identity__badge-text,
	.detail-identity__rating-text {
		font-size: 14rpx;
		font-weight: 900;
	}

	.detail-identity__rating-star {
		color: #f4bf2a;
	}

	.detail-identity__title {
		display: block;
		font-size: 38rpx;
		font-weight: 900;
		letter-spacing: -1rpx;
		color: var(--gk-ink);
	}

	.detail-identity__genre {
		display: block;
		margin-top: 8rpx;
		font-size: 20rpx;
		font-weight: 600;
		color: var(--gk-muted);
	}

	.detail-download-row {
		display: flex;
		align-items: center;
		gap: 14rpx;
		margin-top: 26rpx;
	}

	.detail-download {
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 10rpx;
		flex: 1;
		height: 92rpx;
		border-radius: 24rpx;
		background: linear-gradient(90deg, var(--gk-download-start) 0%, var(--gk-download-end) 100%);
		box-shadow: 0 14rpx 24rpx rgba(var(--gk-download-rgb), 0.22);
		color: #ffffff;
	}

	.detail-download--paused {
		background: linear-gradient(90deg, var(--gk-primary-deep) 0%, var(--gk-download-deep) 100%);
	}

	.detail-download--completed {
		background: linear-gradient(90deg, var(--gk-primary-deep) 0%, var(--gk-primary) 100%);
	}

	.detail-download-cancel {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 92rpx;
		height: 92rpx;
		border-radius: 24rpx;
		background: var(--gk-card-soft);
		color: var(--gk-muted);
	}

	.detail-download-cancel__icon {
		font-size: 30rpx;
	}

	.detail-download-progress {
		display: flex;
		align-items: center;
		gap: 14rpx;
		margin-top: 14rpx;
	}

	.detail-download-progress__track {
		flex: 1;
		height: 12rpx;
		border-radius: 999rpx;
		background: var(--gk-card-muted);
		overflow: hidden;
	}

	.detail-download-progress__bar {
		height: 100%;
		border-radius: 999rpx;
		background: var(--gk-primary);
		transition: width 0.18s ease;
	}

	.detail-download-progress__text {
		width: 70rpx;
		text-align: right;
		font-size: 20rpx;
		font-weight: 800;
		color: var(--gk-muted);
	}

	.detail-download__icon {
		font-size: 28rpx;
	}

	.detail-download__text {
		font-size: 28rpx;
		font-weight: 900;
	}

	.detail-section {
		margin-top: 42rpx;
	}

	.detail-section__head {
		display: flex;
		align-items: center;
		justify-content: space-between;
		margin-bottom: 18rpx;
	}

	.detail-section__title {
		font-size: 32rpx;
		font-weight: 900;
		letter-spacing: -0.6rpx;
		color: var(--gk-ink);
	}

	.detail-section__link {
		font-size: 20rpx;
		font-weight: 800;
		color: var(--gk-download-deep);
	}

	.detail-shot-row {
		white-space: nowrap;
	}

	.detail-shot-row__inner {
		display: inline-flex;
		gap: 16rpx;
		padding-right: 20rpx;
	}

	.detail-shot {
		width: 520rpx;
		height: 294rpx;
		border-radius: 22rpx;
		flex-shrink: 0;
		background: var(--gk-card-muted);
	}

	.detail-shot-empty {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		gap: 12rpx;
		width: 520rpx;
		height: 294rpx;
		border-radius: 22rpx;
		background: var(--gk-card-muted);
		color: var(--gk-muted-soft);
	}

	.detail-shot-empty__icon {
		font-size: 32rpx;
	}

	.detail-shot-empty__text {
		font-size: 22rpx;
		font-weight: 800;
	}

	.detail-about {
		display: block;
		margin-top: 18rpx;
		font-size: 24rpx;
		line-height: 1.74;
		color: var(--gk-muted);
	}

	.detail-about--collapsed {
		overflow: hidden;
		display: -webkit-box;
		-webkit-line-clamp: 3;
		-webkit-box-orient: vertical;
	}

	.detail-about-toggle {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		height: 52rpx;
		margin-top: 12rpx;
		padding: 0 24rpx;
		border-radius: 999rpx;
		background: rgba(var(--gk-primary-rgb), 0.12);
		font-size: 20rpx;
		font-weight: 900;
		color: var(--gk-download-deep);
	}

	.detail-tags {
		display: flex;
		flex-wrap: wrap;
		gap: 12rpx;
		margin-top: 20rpx;
	}

	.detail-tag {
		padding: 12rpx 22rpx;
		border: 1rpx solid var(--gk-line);
		border-radius: 999rpx;
		background: var(--gk-card-soft);
		font-size: 18rpx;
		font-weight: 800;
		color: var(--gk-muted);
	}

	.detail-meta-grid {
		display: grid;
		grid-template-columns: repeat(2, minmax(0, 1fr));
		gap: 14rpx;
		margin-top: 18rpx;
	}

	.detail-meta-card {
		display: flex;
		flex-direction: column;
		align-items: flex-start;
		gap: 8rpx;
		padding: 24rpx 22rpx;
		border: 1rpx solid var(--gk-line);
		border-radius: 20rpx;
		background: var(--gk-card-soft);
	}

	.detail-meta-card__icon {
		font-size: 34rpx;
	}

	.detail-meta-card__icon--blue {
		color: #007bff;
	}

	.detail-meta-card__icon--green {
		color: #28a745;
	}

	.detail-meta-card__icon--orange {
		color: #fd7e14;
	}

	.detail-meta-card__icon--teal {
		color: var(--gk-primary);
	}

	.detail-meta-card__label {
		font-size: 16rpx;
		font-weight: 800;
		letter-spacing: 0.8rpx;
		color: var(--gk-muted-soft);
	}

	.detail-meta-card__value {
		font-size: 24rpx;
		font-weight: 900;
		color: var(--gk-ink);
	}

	.detail-rating {
		display: flex;
		align-items: center;
		gap: 28rpx;
		margin-top: 18rpx;
	}

	.detail-rating__summary {
		width: 176rpx;
		text-align: center;
		flex-shrink: 0;
	}

	.detail-rating__score {
		display: block;
		font-size: 66rpx;
		font-weight: 900;
		letter-spacing: -2rpx;
		color: var(--gk-ink);
	}

	.detail-rating__stars {
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 2rpx;
		margin: 8rpx 0;
	}

	.detail-rating__star {
		font-size: 22rpx;
		color: #ffd54d;
	}

	.detail-rating__count {
		font-size: 14rpx;
		font-weight: 800;
		letter-spacing: 0.8rpx;
		color: var(--gk-muted-soft);
	}

	.detail-rating__bars {
		flex: 1;
	}

	.detail-rating__bar-row {
		display: flex;
		align-items: center;
		gap: 10rpx;
	}

	.detail-rating__bar-row + .detail-rating__bar-row {
		margin-top: 10rpx;
	}

	.detail-rating__bar-label {
		width: 54rpx;
		font-size: 16rpx;
		font-weight: 800;
		color: var(--gk-muted);
	}

	.detail-rating__bar-track {
		flex: 1;
		height: 12rpx;
		border-radius: 999rpx;
		background: var(--gk-card-muted);
		overflow: hidden;
	}

	.detail-rating__bar-fill {
		height: 100%;
		border-radius: 999rpx;
		background: var(--gk-primary-deep);
	}

	.detail-rating__bar-value {
		width: 76rpx;
		font-size: 16rpx;
		font-weight: 800;
		color: var(--gk-muted);
		text-align: right;
		white-space: nowrap;
	}

	.detail-stat-row {
		display: grid;
		grid-template-columns: repeat(3, minmax(0, 1fr));
		gap: 12rpx;
		margin-top: 22rpx;
	}

	.detail-stat {
		padding: 18rpx 12rpx;
		border-radius: 18rpx;
		background: var(--gk-card-soft);
		text-align: center;
	}

	.detail-stat__value {
		display: block;
		font-size: 26rpx;
		font-weight: 900;
		color: var(--gk-ink);
	}

	.detail-stat__label {
		display: block;
		margin-top: 4rpx;
		font-size: 18rpx;
		font-weight: 700;
		color: var(--gk-muted-soft);
	}

	.detail-footer {
		position: fixed;
		left: 0;
		right: 0;
		bottom: 0;
		z-index: 35;
		display: flex;
		align-items: center;
		gap: 16rpx;
		padding: 16rpx 20rpx calc(24rpx + env(safe-area-inset-bottom));
		background: var(--gk-surface);
		backdrop-filter: blur(18rpx);
		border-top: 1rpx solid var(--gk-line);
	}

	.detail-footer__favorite {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 88rpx;
		height: 88rpx;
		border-radius: 20rpx;
		background: var(--gk-card-soft);
		flex-shrink: 0;
	}

	.detail-footer__favorite--active {
		background: rgba(255, 75, 75, 0.14);
	}

	.detail-footer__favorite-icon {
		font-size: 30rpx;
		color: var(--gk-muted-soft);
	}

	.detail-footer__favorite-icon--active {
		color: #ff4b4b;
	}

	.detail-footer__wishlist {
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 10rpx;
		flex: 1;
		height: 88rpx;
		border-radius: 20rpx;
		background: rgba(var(--gk-primary-rgb), 0.22);
		color: var(--gk-download-deep);
	}

	.detail-footer__wishlist--active {
		background: rgba(var(--gk-primary-rgb), 0.16);
		color: var(--gk-download-deep);
	}

	.detail-footer__wishlist-icon {
		font-size: 26rpx;
	}

	.detail-footer__wishlist-text {
		font-size: 24rpx;
		font-weight: 900;
	}

	.detail-share {
		position: fixed;
		inset: 0;
		z-index: 60;
		display: flex;
		align-items: flex-end;
		justify-content: center;
	}

	.detail-share__backdrop {
		position: absolute;
		inset: 0;
		background: rgba(0, 0, 0, 0.4);
		backdrop-filter: blur(4rpx);
	}

	.detail-share__sheet {
		position: relative;
		width: 100%;
		padding: 24rpx 24rpx calc(40rpx + env(safe-area-inset-bottom));
		border-radius: 32rpx 32rpx 0 0;
		background: var(--gk-card-bg);
		box-shadow: 0 -12rpx 34rpx rgba(18, 24, 22, 0.12);
	}

	.detail-share__handle {
		width: 96rpx;
		height: 8rpx;
		margin: 0 auto 28rpx;
		border-radius: 999rpx;
		background: rgba(186, 202, 197, 0.3);
	}

	.detail-share__title {
		display: block;
		text-align: center;
		font-size: 32rpx;
		font-weight: 900;
		color: var(--gk-ink);
	}

	.detail-share__grid {
		display: grid;
		grid-template-columns: repeat(4, minmax(0, 1fr));
		row-gap: 34rpx;
		margin-top: 38rpx;
	}

	.detail-share__option {
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: 10rpx;
	}

	.detail-share__icon-wrap {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 112rpx;
		height: 112rpx;
		border-radius: 28rpx;
		background: var(--gk-card-soft);
		color: var(--gk-ink);
	}

	.detail-share__icon-wrap--wechat {
		background: rgba(34, 197, 94, 0.1);
		color: #16a34a;
	}

	.detail-share__icon-wrap--qq {
		background: rgba(59, 130, 246, 0.1);
		color: #2563eb;
	}

	.detail-share__icon-wrap--weibo {
		background: rgba(239, 68, 68, 0.1);
		color: #dc2626;
	}

	.detail-share__link-icon {
		font-size: 42rpx;
	}

	.detail-share__label {
		font-size: 18rpx;
		font-weight: 800;
		color: var(--gk-muted);
	}

	.detail-share__cancel {
		width: 100%;
		height: 88rpx;
		margin-top: 38rpx;
		border-radius: 24rpx;
		background: var(--gk-card-soft);
		font-size: 24rpx;
		font-weight: 900;
		color: var(--gk-ink);
	}
</style>

