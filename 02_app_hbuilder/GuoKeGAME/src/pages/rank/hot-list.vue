<template>
	<view class="hot-page" :style="gkSafeAreaVars">
		<view class="hot-topbar">
			<view class="hot-topbar__back" @click="goBack">
				<image class="hot-topbar__back-icon" :src="backIcon" mode="aspectFit" />
			</view>
			<text class="hot-topbar__title">热门榜单</text>
		</view>

		<scroll-view class="hot-scroll" scroll-y enhanced :show-scrollbar="false">
			<view class="hot-shell">
				<view v-if="isLoading && !hotItems.length" class="hot-loading">
					<view class="hot-loading__champion"></view>
					<view class="hot-loading__duo"></view>
					<view v-for="index in 7" :key="`hot-loading-${index}`" class="hot-loading__card"></view>
				</view>
				<template v-else>
					<view v-if="championItem" class="hot-champion" @click="openDetail(championItem)">
						<image class="hot-champion__cover" :src="coverOf(championItem)" mode="aspectFill" />
						<view class="hot-champion__shade"></view>
						<view class="hot-champion__rank">
							<text class="hot-champion__rank-no">01</text>
							<text class="hot-champion__rank-label">TOP</text>
						</view>
						<view class="hot-champion__copy">
							<view class="hot-champion__badge">
								<text class="gk-icon gk-icon--filled hot-champion__badge-icon">local_fire_department</text>
								<text class="hot-champion__badge-text">{{ heatOf(championItem) }}</text>
							</view>
							<text class="hot-champion__title">{{ championItem.title }}</text>
							<text class="hot-champion__meta">{{ championItem.category || championItem.genre || '移动内容' }}</text>
						</view>
					</view>

					<view v-if="runnerItems.length" class="hot-runners">
						<view
							v-for="(item, index) in runnerItems"
							:key="item.id || item.game_id || index"
							class="hot-runner"
							@click="openDetail(item)"
						>
							<image class="hot-runner__cover" :src="coverOf(item)" mode="aspectFill" />
							<view class="hot-runner__rank">{{ formatRank(index + 2) }}</view>
							<view class="hot-runner__body">
								<text class="hot-runner__title">{{ truncateTitle(item.title, 8) }}</text>
								<text class="hot-runner__heat">{{ heatOf(item) }}</text>
							</view>
						</view>
					</view>

					<view class="hot-list">
						<view
							v-for="(item, index) in trendItems"
							:key="item.id || item.game_id || index"
							class="hot-item"
							@click="openDetail(item)"
						>
							<view class="hot-item__rank">{{ formatRank(index + 4) }}</view>
							<image class="hot-item__icon" :src="iconOf(item)" mode="aspectFill" />
							<view class="hot-item__main">
								<view class="hot-item__title-row">
									<text class="hot-item__title">{{ truncateTitle(item.title, 12) }}</text>
									<text class="hot-item__score">{{ item.rating || '--' }}</text>
								</view>
								<view class="hot-item__meta">
									<text class="hot-item__category">{{ item.category || item.genre || '移动内容' }}</text>
									<text class="hot-item__dot">·</text>
									<text class="hot-item__heat">{{ heatOf(item) }}</text>
								</view>
								<view class="hot-item__meter">
									<view class="hot-item__meter-fill" :style="{ width: heatWidth(item) }"></view>
								</view>
							</view>
						</view>
						<view v-if="!displayedHotItems.length" class="hot-empty">
							<text class="hot-empty__text">暂时还没有热门数据</text>
						</view>
					</view>
				</template>
			</view>
		</scroll-view>
	</view>
</template>

<script>
	import backIcon from '../../img/profile-arrow-back.svg';
	import { fetchHotRankScenes, peekHotRankScenesCache } from '../../services/content';

	function numericHeat(item) {
		return Number(item?.heat_count || item?.view_count || item?.source_heat_count) || 0;
	}

	function compactCount(value) {
		const number = Number(value) || 0;
		if (number >= 10000) {
			return `${(number / 10000).toFixed(number >= 100000 ? 0 : 1)}万`;
		}
		return `${number}`;
	}

	export default {
		data() {
			return {
				backIcon,
				hotItems: [],
				isLoading: false
			};
		},
		onShow() {
			this.loadHotRankScenes();
		},
		computed: {
			displayedHotItems() {
				return (this.hotItems || []).slice(0, 60);
			},
			championItem() {
				return this.displayedHotItems[0] || null;
			},
			runnerItems() {
				return this.displayedHotItems.slice(1, 3);
			},
			trendItems() {
				return this.displayedHotItems.slice(3);
			},
			maxHeat() {
				return Math.max(...this.displayedHotItems.map((item) => numericHeat(item)), 1);
			}
		},
		methods: {
			async loadHotRankScenes() {
				const cachedPayload = peekHotRankScenesCache();
				if (cachedPayload) {
					this.applyHotRankScenes(cachedPayload);
					this.isLoading = false;
					return;
				}
				this.isLoading = true;
				try {
					const payload = await fetchHotRankScenes();
					this.applyHotRankScenes(payload);
				} catch (error) {
				} finally {
					this.isLoading = false;
				}
			},
			applyHotRankScenes(payload) {
				const items = Array.isArray(payload?.items) ? payload.items : [];
				if (items.length) {
					this.hotItems = items;
					return;
				}
				const flattened = [];
				if (Array.isArray(payload?.scenes)) {
					payload.scenes.forEach((scene) => {
						const list = Array.isArray(scene?.items) ? scene.items : (Array.isArray(scene?.listCards) ? scene.listCards : []);
						list.forEach((item) => flattened.push(item));
					});
				}
				this.hotItems = flattened;
			},
			coverOf(item) {
				return item?.image || item?.cover_url || item?.icon || item?.icon_url || '';
			},
			formatRank(index) {
				return index < 10 ? `0${index}` : `${index}`;
			},
			goBack() {
				if (getCurrentPages().length > 1) {
					uni.navigateBack();
					return;
				}
				uni.switchTab({ url: '/pages/home/index' });
			},
			heatOf(item) {
				return item?.trending || `${compactCount(numericHeat(item))} 热度`;
			},
			heatWidth(item) {
				const ratio = numericHeat(item) / this.maxHeat;
				return `${Math.max(8, Math.min(100, ratio * 100))}%`;
			},
			iconOf(item) {
				return item?.icon || item?.icon_url || item?.image || item?.cover_url || '';
			},
			openDetail(target = null) {
				const candidate = target?.game_id ?? target?.id ?? null;
				const gameId = Number(candidate);
				const query = Number.isInteger(gameId) && gameId > 0 ? `?id=${gameId}` : '';
				uni.navigateTo({ url: `/pages/game/detail${query}` });
			},
			truncateTitle(value, maxLength = 12) {
				const text = String(value || '').trim();
				if (!text || text.length <= maxLength) {
					return text;
				}
				return `${text.slice(0, maxLength)}...`;
			}
		}
	};
</script>

<style lang="scss" scoped>
	.hot-page {
		min-height: 100vh;
		background: var(--gk-page-bg);
		color: var(--gk-ink);
	}

	.hot-topbar {
		position: fixed;
		top: 0;
		left: 0;
		right: 0;
		z-index: 50;
		display: flex;
		align-items: center;
		justify-content: center;
		height: calc(120rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px)));
		padding: var(--gk-safe-top, env(safe-area-inset-top, 0px)) 24rpx 0;
		background: var(--gk-surface);
		backdrop-filter: blur(24rpx);
		border-bottom: 1rpx solid rgba(228, 234, 231, 0.72);
	}

	.hot-topbar__back {
		position: absolute;
		left: 24rpx;
		top: calc(var(--gk-safe-top, env(safe-area-inset-top, 0px)) + 24rpx);
		display: flex;
		align-items: center;
		justify-content: center;
		width: 72rpx;
		height: 72rpx;
		border-radius: 999rpx;
		background: var(--gk-card-soft);
	}

	.hot-topbar__back-icon {
		width: 34rpx;
		height: 34rpx;
	}

	.hot-topbar__title {
		font-size: 34rpx;
		font-weight: 900;
		color: var(--gk-ink);
	}

	.hot-scroll {
		height: 100vh;
	}

	.hot-shell {
		padding: calc(148rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px))) 24rpx 70rpx;
	}

	.hot-champion {
		position: relative;
		overflow: hidden;
		height: 390rpx;
		border-radius: 36rpx;
		background: #082b26;
		box-shadow: 0 18rpx 38rpx rgba(7, 46, 40, 0.16);
	}

	.hot-champion__cover,
	.hot-champion__shade {
		position: absolute;
		inset: 0;
		width: 100%;
		height: 100%;
	}

	.hot-champion__shade {
		background:
			linear-gradient(180deg, rgba(7, 31, 28, 0.04) 0%, rgba(7, 31, 28, 0.84) 100%),
			linear-gradient(90deg, rgba(7, 31, 28, 0.88) 0%, rgba(7, 31, 28, 0.16) 68%);
	}

	.hot-champion__rank {
		position: absolute;
		top: 24rpx;
		left: 24rpx;
		width: 92rpx;
		height: 92rpx;
		border-radius: 28rpx;
		background: var(--gk-surface);
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		box-shadow: 0 12rpx 26rpx rgba(0, 0, 0, 0.12);
	}

	.hot-champion__rank-no {
		font-size: 34rpx;
		font-weight: 900;
		line-height: 1;
		color: var(--gk-primary-deep);
	}

	.hot-champion__rank-label {
		margin-top: 4rpx;
		font-size: 16rpx;
		font-weight: 900;
		color: var(--gk-muted);
	}

	.hot-champion__copy {
		position: absolute;
		left: 28rpx;
		right: 28rpx;
		bottom: 26rpx;
	}

	.hot-champion__badge {
		display: inline-flex;
		align-items: center;
		gap: 8rpx;
		height: 42rpx;
		padding: 0 16rpx;
		border-radius: 999rpx;
		background: rgba(255, 255, 255, 0.14);
	}

	.hot-champion__badge-icon,
	.hot-champion__badge-text {
		font-size: 19rpx;
		font-weight: 800;
		color: #d8fff7;
	}

	.hot-champion__title {
		display: block;
		margin-top: 18rpx;
		font-size: 42rpx;
		font-weight: 900;
		color: #ffffff;
		white-space: nowrap;
		overflow: hidden;
		text-overflow: ellipsis;
	}

	.hot-champion__meta {
		display: block;
		margin-top: 8rpx;
		font-size: 22rpx;
		font-weight: 700;
		color: rgba(255, 255, 255, 0.74);
	}

	.hot-runners {
		display: grid;
		grid-template-columns: repeat(2, minmax(0, 1fr));
		gap: 16rpx;
		margin: 18rpx 0 22rpx;
	}

	.hot-runner {
		position: relative;
		display: grid;
		grid-template-columns: 86rpx minmax(0, 1fr);
		gap: 14rpx;
		align-items: center;
		padding: 16rpx;
		border-radius: 28rpx;
		border: 1rpx solid rgba(224, 235, 231, 0.94);
		background: var(--gk-card-bg);
		box-shadow: 0 10rpx 22rpx rgba(10, 46, 41, 0.06);
	}

	.hot-runner__cover {
		width: 86rpx;
		height: 86rpx;
		border-radius: 22rpx;
		background: var(--gk-card-muted);
	}

	.hot-runner__rank {
		position: absolute;
		left: 12rpx;
		top: 10rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		width: 42rpx;
		height: 32rpx;
		border-radius: 999rpx;
		background: var(--gk-primary);
		font-size: 16rpx;
		font-weight: 900;
		color: #ffffff;
	}

	.hot-runner__body {
		min-width: 0;
	}

	.hot-runner__title {
		display: block;
		font-size: 24rpx;
		font-weight: 900;
		color: var(--gk-ink);
		white-space: nowrap;
		overflow: hidden;
		text-overflow: ellipsis;
	}

	.hot-runner__heat {
		display: block;
		margin-top: 10rpx;
		font-size: 18rpx;
		font-weight: 800;
		color: var(--gk-muted);
		white-space: nowrap;
		overflow: hidden;
		text-overflow: ellipsis;
	}

	.hot-list {
		display: flex;
		flex-direction: column;
		gap: 14rpx;
	}

	.hot-item {
		display: grid;
		grid-template-columns: 52rpx 92rpx minmax(0, 1fr);
		column-gap: 14rpx;
		align-items: center;
		padding: 16rpx;
		border-radius: 26rpx;
		border: 1rpx solid rgba(224, 235, 231, 0.94);
		background: var(--gk-card-bg);
		box-shadow: 0 8rpx 18rpx rgba(10, 46, 41, 0.04);
	}

	.hot-item__rank {
		font-size: 24rpx;
		font-weight: 900;
		color: var(--gk-muted-soft);
		text-align: center;
	}

	.hot-item__icon {
		width: 92rpx;
		height: 92rpx;
		border-radius: 22rpx;
		background: var(--gk-card-muted);
	}

	.hot-item__main {
		min-width: 0;
	}

	.hot-item__title-row {
		display: flex;
		align-items: center;
		gap: 10rpx;
		min-width: 0;
	}

	.hot-item__title {
		flex: 1;
		min-width: 0;
		font-size: 25rpx;
		font-weight: 900;
		color: var(--gk-ink);
		white-space: nowrap;
		overflow: hidden;
		text-overflow: ellipsis;
	}

	.hot-item__score {
		flex-shrink: 0;
		font-size: 20rpx;
		font-weight: 900;
		color: #ffb23d;
	}

	.hot-item__meta {
		display: flex;
		align-items: center;
		min-width: 0;
		margin-top: 8rpx;
		font-size: 19rpx;
		color: var(--gk-muted);
	}

	.hot-item__category,
	.hot-item__heat {
		white-space: nowrap;
		overflow: hidden;
		text-overflow: ellipsis;
	}

	.hot-item__dot {
		margin: 0 8rpx;
		color: var(--gk-muted-soft);
	}

	.hot-item__meter {
		height: 8rpx;
		margin-top: 14rpx;
		border-radius: 999rpx;
		background: var(--gk-card-muted);
		overflow: hidden;
	}

	.hot-item__meter-fill {
		height: 100%;
		border-radius: 999rpx;
		background: linear-gradient(90deg, var(--gk-primary) 0%, var(--gk-accent) 100%);
	}

	.hot-empty {
		padding: 86rpx 0;
		text-align: center;
	}

	.hot-empty__text {
		font-size: 24rpx;
		color: var(--gk-muted-soft);
	}

	.hot-loading {
		display: flex;
		flex-direction: column;
		gap: 16rpx;
	}

	.hot-loading__champion,
	.hot-loading__duo,
	.hot-loading__card {
		background: linear-gradient(90deg, rgba(234, 242, 239, 0.92) 0%, rgba(244, 249, 247, 1) 48%, rgba(234, 242, 239, 0.92) 100%);
		background-size: 240% 100%;
		animation: hotSkeleton 1.25s ease-in-out infinite;
	}

	.hot-loading__champion {
		height: 390rpx;
		border-radius: 36rpx;
	}

	.hot-loading__duo {
		height: 120rpx;
		border-radius: 28rpx;
	}

	.hot-loading__card {
		height: 124rpx;
		border-radius: 26rpx;
	}

	@keyframes hotSkeleton {
		0% {
			background-position: 120% 0;
		}
		100% {
			background-position: -120% 0;
		}
	}
</style>


