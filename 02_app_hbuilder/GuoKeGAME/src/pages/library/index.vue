<template>
	<view class="gk-page library-page" :style="gkSafeAreaVars" @touchstart="onTabSwipeStart" @touchend="onTabSwipeEnd">
		<view class="library-topbar">
			<view class="library-topbar__identity">
				<view class="library-topbar__avatar">
					<image class="library-topbar__avatar-image" :src="brandLogo" mode="aspectFit" />
				</view>
				<text class="library-topbar__brand">Guoke GAME</text>
			</view>
			<view class="library-topbar__search" @click="goSearch">
				<image class="library-topbar__search-icon" :src="searchIcon" mode="aspectFit" />
			</view>
		</view>

		<view class="library-content">
			<view class="library-hero">
				<view class="library-stats">
					<view v-for="item in stats" :key="item.label" class="library-stat" :class="[`library-stat--${item.tone}`]">
						<view class="library-stat__top">
							<view class="library-stat__icon-wrap">
								<text class="gk-icon gk-icon--filled library-stat__icon">{{ item.icon }}</text>
							</view>
							<text class="library-stat__label">{{ item.label }}</text>
						</view>
						<text class="library-stat__value">{{ item.value }}</text>
						<text class="library-stat__hint">{{ item.hint }}</text>
						<view class="library-stat__line"></view>
					</view>
				</view>
			</view>

			<view class="library-grid">
				<view
					v-for="game in displayGames"
					:key="game.id"
					class="library-card"
					:class="{ 'library-card--dim': game.state === 'syncing' }"
					@click="openDetail(game)"
				>
					<view class="library-card__cover">
						<image class="library-card__image" :src="game.image" mode="aspectFill" />
						<view v-if="game.badge" class="library-card__badge" :class="[`library-card__badge--${game.badgeTone}`]">
							{{ game.badge }}
						</view>
						<button
							v-if="game.isFavorite"
							class="library-card__delete"
							:class="{ 'library-card__delete--busy': favoriteBusyGameId === game.id }"
							:disabled="favoriteBusyGameId === game.id"
							@click.stop="deleteFavorite(game)"
						>
							<text class="gk-icon gk-icon--filled library-card__delete-icon">delete</text>
						</button>
						<button
							v-if="game.entryType === 'localDownload'"
							class="library-card__delete library-card__delete--download"
							:class="{ 'library-card__delete--busy': favoriteBusyGameId === game.id, 'library-card__delete--solo': !game.isFavorite }"
							:disabled="favoriteBusyGameId === game.id"
							@click.stop="deleteLocalDownload(game)"
						>
							<text class="gk-icon gk-icon--filled library-card__delete-icon">delete_forever</text>
						</button>
						<view v-if="game.state === 'syncing'" class="library-card__sync">
							<text class="gk-icon gk-icon--filled library-card__sync-icon">sync</text>
							<text class="library-card__sync-text">下载中 {{ game.progress }}%</text>
						</view>
					</view>
					<view class="library-card__body">
						<text class="library-card__title">{{ game.title }}</text>
						<view class="library-card__meta">
							<text class="library-card__meta-text">{{ game.genre }}</text>
							<view class="library-card__meta-dot"></view>
							<text class="library-card__meta-text">{{ game.size }}</text>
						</view>
						<button
							class="library-card__button"
							:class="{ 'library-card__button--disabled': isActionBusy(game) }"
							:disabled="isActionBusy(game)"
							@click.stop="handlePrimaryAction(game)"
						>
							<text class="gk-icon gk-icon--filled library-card__button-icon">
								{{ resolveActionIcon(game) }}
							</text>
							<text class="library-card__button-text">{{ game.action }}</text>
						</button>
					</view>
				</view>
				<view v-if="!displayGames.length" class="library-empty">
					<text class="library-empty__text">还没有收藏或入库的游戏，先去首页挑一款吧</text>
				</view>
			</view>
		</view>

		<GkTabBar current="library" />
	</view>
</template>

<script>
	import GkTabBar from '../../components/GkTabBar.vue';
	import brandLogo from '../../img/guoke-topbar.png';
	import searchIcon from '../../img/search-user.svg';
	import {
		advanceLibraryGame,
		fetchPlayerFavorites,
		fetchPlayerLibrary,
		fetchPlayerOverview,
		peekPlayerFavoritesCache,
		peekPlayerLibraryCache,
		peekPlayerOverviewCache,
		toggleFavorite
	} from '../../services/player';
	import { deleteLocalFile, isPackageInstalled, listDownloadRecords, listFavoriteRecords, openInstalledPackage, removeDownloadRecord, removeFavoriteRecord } from '../../utils/downloads';
	import { abortActiveDownloadTask } from '../../utils/download-tasks';
	import { createTabSwipe, handleTabSwipeEnd, recordTabSwipeStart } from '../../utils/tab-swipe';

	export default {
		components: {
			GkTabBar
		},
		data() {
			return {
				actionBusyGameId: null,
				brandLogo,
				displayGames: [],
				favoriteBusyGameId: null,
				favoriteGames: [],
				libraryGames: [],
				localDownloadGames: [],
				localFavoriteGames: [],
				localRefreshTimer: null,
				searchIcon,
				tabSwipe: createTabSwipe('library'),
				stats: [
					{ label: '已安装', value: '0', hint: '等待同步', icon: 'download_done', tone: 'primary' },
					{ label: '本周时长', value: '0 分钟', hint: '尚无记录', icon: 'schedule', tone: 'secondary' },
					{ label: '成就点', value: '0 点', hint: '持续解锁中', icon: 'military_tech', tone: 'tertiary' }
				]
			};
		},
		onShow() {
			if (typeof uni.hideTabBar === 'function') {
				uni.hideTabBar({ animation: false });
			}
			this.loadOverview();
			this.loadCollections();
			this.loadLocalCollections();
			this.startLocalRefresh();
		},
		onHide() {
			this.stopLocalRefresh();
		},
		onUnload() {
			this.stopLocalRefresh();
		},
		methods: {
			buildLibraryGame(item) {
				return {
					id: item.game_id || item.id,
					entryType: 'library',
					title: item.title || item.name,
					badge: item.badge,
					badgeTone: item.badge_tone || 'primary',
					action: item.action || '启动',
					genre: item.genre || '未分类',
					size: item.size || '未知大小',
					state: item.status === 'downloading' ? 'syncing' : '',
					status: item.status,
					progress: item.progress || 0,
					image: item.image || item.icon || '',
					isFavorite: false
				};
			},
			buildFavoriteGame(item) {
				return {
					id: item.game_id || item.id,
					entryType: 'favorite',
					title: item.title,
					badge: '已收藏',
					badgeTone: 'mint',
					action: '查看详情',
					genre: item.genre || '收藏夹',
					size: item.size || '已收藏',
					state: '',
					status: 'favorited',
					progress: 0,
					image: item.cover || item.icon || '',
					isFavorite: true
				};
			},
			buildLocalDownloadGame(item) {
				const installed = item.packageName && isPackageInstalled(item.packageName);
				const status = installed ? 'installed' : item.status;
				const badgeMap = {
					downloading: '下载中',
					paused: '已暂停',
					completed: '已下载',
					installed: '已安装',
					failed: '下载失败'
				};
				const actionMap = {
					downloading: '查看进度',
					paused: '继续下载',
					completed: '立即安装',
					installed: '打开',
					failed: '重新下载'
				};
				return {
					id: Number(item.id),
					entryType: 'localDownload',
					title: item.title,
					badge: badgeMap[status] || '本地',
					badgeTone: status === 'installed' || status === 'completed' ? 'primary' : 'gold',
					action: actionMap[status] || '查看详情',
					genre: item.genre || '本地下载',
					size: item.size || '',
					state: status === 'downloading' ? 'syncing' : '',
					status,
					progress: Number(item.progress) || 0,
					image: item.image || '',
					packageName: item.packageName || '',
					filePath: item.filePath || '',
					isFavorite: false
				};
			},
			buildLocalFavoriteGame(item) {
				return {
					id: Number(item.id),
					entryType: 'localFavorite',
					title: item.title,
					badge: '已收藏',
					badgeTone: 'mint',
					action: '查看详情',
					genre: item.genre || '收藏夹',
					size: item.size || '已收藏',
					state: '',
					status: 'favorited',
					progress: 0,
					image: item.image || '',
					isFavorite: true
				};
			},
			mergeCollections() {
				const merged = new Map();
				this.favoriteGames.forEach((item) => {
					merged.set(item.id, item);
				});
				this.localFavoriteGames.forEach((item) => {
					merged.set(item.id, item);
				});
				this.libraryGames.forEach((item) => {
					const favorite = merged.get(item.id);
					if (!favorite) {
						merged.set(item.id, item);
						return;
					}
					merged.set(item.id, {
						...item,
						badge: item.badge || favorite.badge,
						badgeTone: item.badge ? item.badgeTone : favorite.badgeTone,
						isFavorite: true
					});
				});
				this.localDownloadGames.forEach((item) => {
					const existing = merged.get(item.id);
					merged.set(item.id, {
						...(existing || {}),
						...item,
						isFavorite: Boolean(existing?.isFavorite)
					});
				});
				this.displayGames = Array.from(merged.values()).sort((left, right) => {
					if (left.entryType === 'localDownload' && right.entryType !== 'localDownload') {
						return -1;
					}
					if (right.entryType === 'localDownload' && left.entryType !== 'localDownload') {
						return 1;
					}
					if (left.entryType === right.entryType) {
						return right.id - left.id;
					}
					return left.entryType === 'library' ? -1 : 1;
				});
			},
			goSearch() {
				uni.navigateTo({ url: '/pages/search/index' });
			},
			async loadOverview() {
				const cachedPayload = peekPlayerOverviewCache();
				if (cachedPayload) {
					this.applyOverview(cachedPayload);
					return;
				}
				try {
					const payload = await fetchPlayerOverview();
					this.applyOverview(payload);
				} catch (error) {}
			},
			applyOverview(payload) {
				const summary = payload.profile_summary || {};
				const libraryCount = payload.stats?.library_count || 0;
				const favoritesCount = payload.stats?.favorites_count || 0;
				this.stats = [
					{
						label: '已安装',
						value: `${summary.installed_game_count || 0}`,
						hint: `${libraryCount} 款已入库 / ${favoritesCount} 款收藏`,
						icon: 'download_done',
						tone: 'primary'
					},
					{
						label: '本周时长',
						value: `${summary.weekly_play_minutes || 0} 分钟`,
						hint: '来自真实用户数据',
						icon: 'schedule',
						tone: 'secondary'
					},
					{
						label: '成就点',
						value: `${summary.achievement_points || 0} 点`,
						hint: `当前徽章 ${summary.badge_level || '新玩家'}`,
						icon: 'military_tech',
						tone: 'tertiary'
					}
				];
			},
			async loadCollections() {
				await Promise.all([this.loadLibrary(), this.loadFavorites()]);
			},
			async loadLibrary() {
				const cachedPayload = peekPlayerLibraryCache();
				if (cachedPayload) {
					const items = cachedPayload.items || [];
					this.libraryGames = items
						.filter((item) => item && (item.title || item.name) && String(item.status || '').toLowerCase() !== 'queued')
						.map((item) => this.buildLibraryGame(item));
					this.mergeCollections();
					return;
				}
				try {
					const payload = await fetchPlayerLibrary();
					const items = payload.items || [];
					this.libraryGames = items
						.filter((item) => item && (item.title || item.name) && String(item.status || '').toLowerCase() !== 'queued')
						.map((item) => this.buildLibraryGame(item));
				} catch (error) {
				}
				this.mergeCollections();
			},
			async loadFavorites() {
				const cachedPayload = peekPlayerFavoritesCache();
				if (cachedPayload) {
					const items = cachedPayload.items || [];
					this.favoriteGames = items.map((item) => this.buildFavoriteGame(item));
					this.mergeCollections();
					return;
				}
				try {
					const payload = await fetchPlayerFavorites();
					const items = payload.items || [];
					this.favoriteGames = items.map((item) => this.buildFavoriteGame(item));
				} catch (error) {
				}
				this.mergeCollections();
			},
			loadLocalCollections() {
				this.localDownloadGames = listDownloadRecords()
					.filter((item) => item && item.id && item.title && item.status && !['failed', 'queued'].includes(String(item.status).toLowerCase()))
					.map((item) => this.buildLocalDownloadGame(item));
				this.localFavoriteGames = listFavoriteRecords()
					.filter((item) => item && item.id)
					.map((item) => this.buildLocalFavoriteGame(item));
				this.mergeCollections();
				this.applyLocalStats();
			},
			applyLocalStats() {
				const installedCount = this.localDownloadGames.filter((item) => item.status === 'installed' || item.status === 'completed').length;
				const downloadingCount = this.localDownloadGames.filter((item) => item.status === 'downloading' || item.status === 'paused').length;
				if (!this.stats.length) {
					return;
				}
				this.stats = this.stats.map((item) => {
					if (item.label !== '已安装') {
						return item;
					}
					return {
						...item,
						value: `${installedCount}`,
						hint: downloadingCount ? `${downloadingCount} 个下载任务进行中` : item.hint
					};
				});
			},
			startLocalRefresh() {
				this.stopLocalRefresh();
				this.localRefreshTimer = setInterval(() => {
					this.loadLocalCollections();
				}, 1000);
			},
			stopLocalRefresh() {
				if (this.localRefreshTimer) {
					clearInterval(this.localRefreshTimer);
					this.localRefreshTimer = null;
				}
			},
			resolveActionIcon(game) {
				if (game.entryType === 'favorite' || game.entryType === 'localFavorite') {
					return 'visibility';
				}
				if (game.status === 'installed') {
					return 'play_arrow';
				}
				if (this.actionBusyGameId === game.id || game.status === 'downloading') {
					return 'sync';
				}
				if (game.status === 'queued') {
					return 'download';
				}
				if (game.status === 'downloaded') {
					return 'download_done';
				}
				if (game.status === 'update_available') {
					return 'system_update';
				}
				return 'play_arrow';
			},
			isActionBusy(game) {
				return game.entryType === 'library' && this.actionBusyGameId === game.id;
			},
			async deleteFavorite(game) {
				if (!game?.id || this.favoriteBusyGameId === game.id) {
					return;
				}
				uni.showModal({
					title: '删除收藏',
					content: `确定从收藏中删除「${game.title || '该游戏'}」吗？`,
					confirmText: '删除',
					confirmColor: '#d14646',
					success: async ({ confirm }) => {
						if (!confirm) {
							return;
						}
						this.favoriteBusyGameId = game.id;
						try {
							await toggleFavorite(game.id);
							removeFavoriteRecord(game.id);
							this.favoriteGames = this.favoriteGames.filter((item) => item.id !== game.id);
							this.localFavoriteGames = this.localFavoriteGames.filter((item) => item.id !== game.id);
							this.mergeCollections();
							await this.loadOverview();
							uni.showToast({
								title: '已删除收藏',
								icon: 'none'
							});
						} catch (error) {
							uni.showToast({
								title: error.message || '删除收藏失败',
								icon: 'none'
							});
						} finally {
							this.favoriteBusyGameId = null;
						}
					}
				});
			},
			async deleteLocalDownload(game) {
				if (!game?.id || this.favoriteBusyGameId === game.id) {
					return;
				}
				uni.showModal({
					title: '删除游戏',
					content: `确定删除「${game.title || '该游戏'}」的本地下载记录吗？`,
					confirmText: '删除',
					confirmColor: '#d14646',
					success: async ({ confirm }) => {
						if (!confirm) {
							return;
						}
						this.favoriteBusyGameId = game.id;
						try {
							abortActiveDownloadTask(game.id);
							if (game.filePath) {
								await deleteLocalFile(game.filePath);
							}
							removeDownloadRecord(game.id);
							this.localDownloadGames = this.localDownloadGames.filter((item) => item.id !== game.id);
							this.mergeCollections();
							this.applyLocalStats();
							uni.showToast({
								title: '已删除游戏',
								icon: 'none'
							});
						} finally {
							this.favoriteBusyGameId = null;
						}
					}
				});
			},
			async handlePrimaryAction(game) {
				if (game.status === 'installed' && game.packageName) {
					openInstalledPackage(game.packageName).catch((error) => {
						uni.showToast({ title: error.message || '打开游戏失败', icon: 'none' });
					});
					return;
				}
				if (game.entryType === 'favorite' || game.entryType === 'localFavorite' || game.entryType === 'localDownload') {
					this.openDetail(game);
					return;
				}
				if (this.actionBusyGameId === game.id) {
					return;
				}
				this.actionBusyGameId = game.id;
				try {
					const payload = await advanceLibraryGame(game.id);
					await Promise.all([this.loadOverview(), this.loadCollections()]);
					uni.showToast({
						title: payload?.detail || '操作已完成',
						icon: 'none'
					});
				} catch (error) {
					uni.showToast({
						title: error.message || '操作失败',
						icon: 'none'
					});
				} finally {
					this.actionBusyGameId = null;
				}
			},
			openDetail(game) {
				const query = game?.id ? `?id=${game.id}` : '';
				uni.navigateTo({ url: `/pages/game/detail${query}` });
			},
			onTabSwipeStart(event) {
				recordTabSwipeStart(this.tabSwipe, event);
			},
			onTabSwipeEnd(event) {
				handleTabSwipeEnd(this.tabSwipe, event);
			}
		}
	};
</script>

<style lang="scss" scoped>
	.library-page {
		background: var(--gk-page-bg);
	}

	.library-topbar {
		position: fixed;
		top: 0;
		left: 0;
		right: 0;
		z-index: 32;
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: calc(22rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px))) 24rpx 18rpx;
		background: var(--gk-surface);
		backdrop-filter: blur(30rpx);
	}

	.library-topbar__identity {
		display: flex;
		align-items: center;
		gap: 16rpx;
		flex: 1;
		min-width: 0;
	}

	.library-topbar__avatar {
		width: 68rpx;
		height: 68rpx;
		padding: 4rpx;
		overflow: hidden;
		border-radius: 18rpx;
		border: 2rpx solid rgba(var(--gk-primary-rgb), 0.14);
		box-shadow: 0 6rpx 14rpx rgba(0, 107, 95, 0.05);
		background: var(--gk-card-bg);
	}

	.library-topbar__avatar-image {
		width: 100%;
		height: 100%;
	}

	.library-topbar__brand {
		font-size: 44rpx;
		font-weight: 800;
		letter-spacing: -1.8rpx;
		color: var(--gk-primary-deep);
	}

	.library-topbar__search {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 68rpx;
		height: 68rpx;
		margin-left: auto;
		border-radius: 999rpx;
		flex-shrink: 0;
	}

	.library-topbar__search-icon {
		width: 44rpx;
		height: 44rpx;
	}

	.library-content {
		padding: calc(118rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px))) 20rpx 228rpx;
	}

	.library-hero {
		margin-bottom: 26rpx;
	}

	.library-stats {
		display: grid;
		grid-template-columns: repeat(3, minmax(0, 1fr));
		gap: 14rpx;
	}

	.library-stat {
		position: relative;
		overflow: hidden;
		padding: 18rpx 16rpx 18rpx;
		border-radius: 24rpx;
		border: 1rpx solid transparent;
		box-shadow: 0 10rpx 20rpx rgba(17, 27, 25, 0.035);
	}

	.library-stat--primary {
		background: linear-gradient(180deg, rgba(234, 252, 248, 0.96) 0%, rgba(239, 250, 248, 0.88) 100%);
		border-color: rgba(var(--gk-primary-rgb), 0.1);
	}

	.library-stat--secondary {
		background: linear-gradient(180deg, rgba(241, 245, 244, 0.96) 0%, rgba(236, 241, 239, 0.9) 100%);
		border-color: rgba(104, 122, 118, 0.08);
	}

	.library-stat--tertiary {
		background: linear-gradient(180deg, rgba(255, 248, 239, 0.98) 0%, rgba(255, 244, 230, 0.92) 100%);
		border-color: rgba(255, 181, 85, 0.14);
	}

	.library-stat__top {
		display: flex;
		align-items: center;
		gap: 8rpx;
	}

	.library-stat__icon-wrap {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 34rpx;
		height: 34rpx;
		border-radius: 10rpx;
		background: rgba(255, 255, 255, 0.62);
	}

	.library-stat__icon {
		font-size: 18rpx;
	}

	.library-stat__label {
		display: block;
		font-size: 14rpx;
		font-weight: 800;
		letter-spacing: 0.3rpx;
	}

	.library-stat--primary .library-stat__label,
	.library-stat--primary .library-stat__value,
	.library-stat--primary .library-stat__icon {
		color: var(--gk-primary-deep);
	}

	.library-stat--secondary .library-stat__label,
	.library-stat--secondary .library-stat__value,
	.library-stat--secondary .library-stat__icon {
		color: var(--gk-muted);
	}

	.library-stat--tertiary .library-stat__label,
	.library-stat--tertiary .library-stat__value,
	.library-stat--tertiary .library-stat__icon {
		color: #c37a12;
	}

	.library-stat__value {
		display: block;
		margin-top: 14rpx;
		font-size: 34rpx;
		font-weight: 800;
		letter-spacing: -1.2rpx;
		line-height: 1;
	}

	.library-stat__hint {
		display: block;
		margin-top: 10rpx;
		font-size: 15rpx;
		font-weight: 600;
		color: var(--gk-muted-soft);
	}

	.library-stat__line {
		position: absolute;
		left: 16rpx;
		right: 16rpx;
		bottom: 0;
		height: 6rpx;
		border-radius: 999rpx 999rpx 0 0;
		opacity: 0.7;
	}

	.library-stat--primary .library-stat__line {
		background: linear-gradient(90deg, rgba(var(--gk-primary-rgb), 0.5) 0%, rgba(var(--gk-primary-rgb), 0.12) 100%);
	}

	.library-stat--secondary .library-stat__line {
		background: linear-gradient(90deg, rgba(48, 104, 93, 0.34) 0%, rgba(137, 161, 155, 0.08) 100%);
	}

	.library-stat--tertiary .library-stat__line {
		background: linear-gradient(90deg, rgba(224, 154, 48, 0.42) 0%, rgba(255, 201, 129, 0.1) 100%);
	}

	.library-grid {
		display: grid;
		grid-template-columns: repeat(2, minmax(0, 1fr));
		gap: 16rpx;
	}

	.library-empty {
		grid-column: 1 / -1;
		display: flex;
		align-items: center;
		justify-content: center;
		min-height: 180rpx;
		border-radius: 24rpx;
		background: var(--gk-card-soft);
	}

	.library-empty__text {
		font-size: 22rpx;
		font-weight: 600;
		color: var(--gk-muted);
	}

	.library-card {
		overflow: hidden;
		border-radius: 22rpx;
		border: 1rpx solid var(--gk-line-strong);
		background: var(--gk-card-bg);
		box-shadow: 0 12rpx 22rpx rgba(17, 27, 25, 0.04);
	}

	.library-card--dim {
		opacity: 0.82;
	}

	.library-card__cover {
		position: relative;
		aspect-ratio: 5 / 6;
		overflow: hidden;
		background: var(--gk-card-muted);
	}

	.library-card__image {
		width: 100%;
		height: 100%;
		transform: scale(1.01);
	}

	.library-card--dim .library-card__image {
		filter: grayscale(1);
		opacity: 0.4;
	}

	.library-card__badge {
		position: absolute;
		z-index: 2;
		top: 14rpx;
		left: 14rpx;
		padding: 8rpx 12rpx;
		border-radius: 999rpx;
		box-shadow: 0 6rpx 12rpx rgba(15, 26, 24, 0.1);
		font-size: 13rpx;
		font-weight: 900;
		letter-spacing: 0.3rpx;
	}

	.library-card__badge--primary {
		background: var(--gk-primary);
		color: #ffffff;
	}

	.library-card__badge--gold {
		background: var(--gk-accent);
		color: #18211f;
	}

	.library-card__badge--mint {
		background: #4efbe0;
		color: #11352f;
	}

	.library-card__delete {
		position: absolute;
		z-index: 4;
		top: 12rpx;
		right: 12rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		width: 54rpx;
		height: 54rpx;
		padding: 0;
		border-radius: 18rpx;
		background: var(--gk-surface);
		box-shadow: 0 8rpx 16rpx rgba(15, 26, 24, 0.14);
		color: #d14646;
	}

	.library-card__delete::after {
		border: 0;
	}

	.library-card__delete--busy {
		opacity: 0.58;
	}

	.library-card__delete--download {
		right: 76rpx;
		color: #c37a12;
	}

	.library-card__delete--solo {
		right: 12rpx;
	}

	.library-card__delete-icon {
		font-size: 26rpx;
	}

	.library-card__sync {
		position: absolute;
		z-index: 3;
		inset: 0;
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		background: rgba(19, 27, 25, 0.16);
		backdrop-filter: blur(4rpx);
	}

	.library-card__sync-icon {
		font-size: 36rpx;
		color: #ffffff;
		animation: gk-spin 1.3s linear infinite;
	}

	.library-card__sync-text {
		margin-top: 8rpx;
		font-size: 16rpx;
		font-weight: 900;
		letter-spacing: 0.7rpx;
		text-transform: uppercase;
		color: #ffffff;
	}

	.library-card__body {
		padding: 14rpx 14rpx 16rpx;
		background: var(--gk-card-bg);
	}

	.library-card__title {
		display: block;
		font-size: 22rpx;
		font-weight: 800;
		line-height: 1.28;
		color: var(--gk-ink);
	}

	.library-card--dim .library-card__title {
		color: var(--gk-muted-soft);
	}

	.library-card__meta {
		display: flex;
		align-items: center;
		gap: 8rpx;
		margin-top: 8rpx;
	}

	.library-card__meta-text {
		font-size: 15rpx;
		font-weight: 600;
		color: var(--gk-muted-soft);
	}

	.library-card__meta-dot {
		width: 6rpx;
		height: 6rpx;
		border-radius: 999rpx;
		background: var(--gk-line-strong);
	}

	.library-card__button {
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 4rpx;
		width: 100%;
		height: 58rpx;
		margin-top: 12rpx;
		border-radius: 16rpx;
		background: linear-gradient(135deg, var(--gk-primary) 0%, var(--gk-primary-deep) 100%);
		box-shadow: 0 6rpx 14rpx rgba(var(--gk-primary-rgb), 0.14);
		color: #ffffff;
	}

	.library-card__button--disabled {
		background: var(--gk-card-soft);
		box-shadow: none;
		color: var(--gk-muted-soft);
	}

	.library-card__button-icon {
		font-size: 20rpx;
	}

	.library-card__button-text {
		font-size: 17rpx;
		font-weight: 800;
	}

	@keyframes gk-spin {
		from {
			transform: rotate(0deg);
		}

		to {
			transform: rotate(360deg);
		}
	}
</style>



