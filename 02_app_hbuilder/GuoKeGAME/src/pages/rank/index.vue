<template>
	<view class="gk-page category-page" :style="gkSafeAreaVars" @touchstart="onCategorySwipeStart" @touchend="onCategorySwipeEnd">
		<view class="category-topbar">
			<view class="category-topbar__identity">
				<view class="category-topbar__avatar">
					<image class="category-topbar__avatar-image" :src="brandLogo" mode="aspectFit" />
				</view>
				<text class="category-topbar__brand">Guoke GAME</text>
			</view>
			<view class="category-topbar__search" @click="goSearch">
				<image class="category-topbar__search-icon" :src="searchIcon" mode="aspectFit" />
			</view>
		</view>

		<view class="category-tabs">
			<view
				v-for="tab in tabs"
				:key="tab"
				class="category-tabs__item"
				:class="{ 'category-tabs__item--active': activeTab === tab }"
				@click="setActiveTab(tab)"
			>
				{{ tab }}
			</view>
		</view>

		<view class="category-content">
			<view v-if="isLoading && !categoryPayloads.length" class="category-loading">
				<view class="category-loading__side"></view>
				<view class="category-loading__main">
					<view v-for="index in 6" :key="`category-loading-${index}`" class="category-loading__card"></view>
				</view>
			</view>
			<template v-else>
				<scroll-view class="category-sidebar" scroll-y>
					<view class="category-sidebar__inner">
						<view
							v-for="category in currentCategories"
							:key="category.name || category.title || category.id"
							class="category-sidebar__item"
							:class="{ 'category-sidebar__item--active': activeCategoryName === resolveCategoryName(category) }"
							@click="setActiveCategory(category)"
						>
							<text class="category-sidebar__title">{{ resolveCategoryName(category) }}</text>
							<text v-if="category.count !== undefined" class="category-sidebar__count">{{ category.count }}</text>
						</view>
					</view>
				</scroll-view>

				<scroll-view class="category-list" scroll-y enhanced :show-scrollbar="false">
					<view class="category-list__inner">
						<view class="category-list__head">
							<text class="category-list__title">{{ activeCategoryName || activeTab }}</text>
							<text class="category-list__subtitle">{{ activeCategoryCount }} 个内容</text>
						</view>

						<view v-if="isLoading && categoryPayloads.length" class="category-inline-loading">
							<view v-for="index in 3" :key="`category-inline-${index}`" class="category-inline-loading__card"></view>
						</view>

						<view
							v-for="item in currentItems"
							:key="item.id || item.game_id"
							class="category-card"
							@click="openDetail(item)"
						>
							<image class="category-card__icon" :src="item.icon || item.image || item.cover_url" mode="aspectFill" />
							<view class="category-card__body">
								<view class="category-card__title-row">
									<text class="category-card__title">{{ truncateTitle(item.title, 11) }}</text>
									<view class="category-card__rating">
										<text class="gk-icon gk-icon--filled category-card__rating-icon">star</text>
										<text class="category-card__rating-text">{{ item.rating || '--' }}</text>
									</view>
								</view>
								<view class="category-card__meta">
									<text class="category-card__category">{{ item.category || item.genre || activeCategoryName }}</text>
									<text class="category-card__dot">·</text>
									<text class="category-card__size">{{ item.size || item.version || '详情' }}</text>
								</view>
							</view>
							<view class="category-card__button">查看</view>
						</view>

						<view v-if="!currentItems.length" class="category-empty">
							<text class="category-empty__title">暂无内容</text>
							<text class="category-empty__desc">这个分类还没有上架内容，采集审核后会显示在这里。</text>
						</view>
					</view>
				</scroll-view>
			</template>
		</view>

		<GkTabBar current="rank" />
	</view>
</template>

<script>
	import GkTabBar from '../../components/GkTabBar.vue';
	import brandLogo from '../../img/guoke-topbar.png';
	import searchIcon from '../../img/search-user.svg';
	import { fetchRankOverview, peekRankOverviewCache } from '../../services/content';
	import { createTabSwipe, handleTabSwipeEnd, recordTabSwipeStart } from '../../utils/tab-swipe';

	const defaultTabs = ['精选游戏', '实用软件'];
	const payloadNameMap = {
		精选游戏: '手机游戏',
		实用软件: '手机软件'
	};
	const tabLabelMap = {
		手机游戏: '精选游戏',
		手机软件: '实用软件'
	};
	const MIN_CHANNEL_SWIPE_DISTANCE = 64;
	const MAX_CHANNEL_VERTICAL_DRIFT = 70;

	export default {
		components: {
			GkTabBar
		},
		data() {
			return {
				activeCategoryName: '',
				activeTab: '精选游戏',
				brandLogo,
				categoryPayloads: [],
				isLoading: false,
				lastRefreshAt: 0,
				hasRequestedRefresh: false,
				searchIcon,
				categorySwipe: {
					startX: 0,
					startY: 0
				},
				tabSwipe: createTabSwipe('rank'),
				tabs: defaultTabs
			};
		},
		onShow() {
			if (typeof uni.hideTabBar === 'function') {
				uni.hideTabBar({ animation: false });
			}
			this.loadRankOverview();
		},
		computed: {
			currentPayload() {
				const candidateNames = [this.activeTab, payloadNameMap[this.activeTab]].filter(Boolean);
				return (this.categoryPayloads || []).find((item) => candidateNames.includes(item.name)) || null;
			},
			currentCategories() {
				const categories = Array.isArray(this.currentPayload?.categories) ? this.currentPayload.categories : [];
				const sourceCategories = categories.length ? categories : [{ name: '全部', title: '全部', count: this.currentPayloadTotal }];
				return sourceCategories.map((category) => ({
					...category,
					count: this.countItemsByCategory(this.resolveCategoryName(category))
				}));
			},
			currentPayloadTotal() {
				const total = Number(this.currentPayload?.total_count);
				return Number.isFinite(total) && total >= 0 ? total : this.allItems.length;
			},
			activeCategoryCount() {
				return this.currentItems.length;
			},
			allItems() {
				return Array.isArray(this.currentPayload?.items) ? this.currentPayload.items : [];
			},
			currentItems() {
				if (this.isAllCategory(this.activeCategoryName)) {
					return this.allItems;
				}
				return this.allItems.filter((item) => (item.category || item.genre || '') === this.activeCategoryName);
			}
		},
		methods: {
			async loadRankOverview() {
				const cachedPayload = peekRankOverviewCache();
				if (cachedPayload) {
					this.applyRankOverview(cachedPayload);
					this.isLoading = false;
					if (!this.hasUsablePayloadForActiveTab() || !this.hasRealtimeCategoryCounts(cachedPayload)) {
						this.refreshRankOverviewOnce();
					}
					return;
				}
				this.isLoading = true;
				try {
					const payload = await fetchRankOverview();
					this.applyRankOverview(payload);
				} catch (error) {
				} finally {
					this.isLoading = false;
				}
			},
			async refreshRankOverview() {
				try {
					const payload = await fetchRankOverview({ force: true });
					this.applyRankOverview(payload);
				} catch (error) {}
			},
			refreshRankOverviewOnce() {
				const now = Date.now();
				if (this.hasRequestedRefresh && now - this.lastRefreshAt < 120000) {
					return;
				}
				this.hasRequestedRefresh = true;
				this.lastRefreshAt = now;
				this.refreshRankOverview();
			},
			applyRankOverview(payload) {
				if (Array.isArray(payload?.tabs) && payload.tabs.length) {
					this.tabs = payload.tabs.slice(0, 2).map((tab) => tabLabelMap[tab] || tab);
				}
				if (!this.tabs.includes(this.activeTab)) {
					this.activeTab = this.tabs[0] || '精选游戏';
				}
				if (Array.isArray(payload?.category_payloads) && payload.category_payloads.length) {
					this.categoryPayloads = payload.category_payloads;
				} else {
					this.categoryPayloads = [];
				}
				this.ensureActiveCategory();
			},
			ensureActiveCategory() {
				const names = this.currentCategories.map((item) => this.resolveCategoryName(item)).filter(Boolean);
				if (!names.includes(this.activeCategoryName)) {
					this.activeCategoryName = names[0] || '全部';
				}
			},
			hasUsablePayloadForActiveTab() {
				return Boolean(this.currentPayload && Array.isArray(this.currentPayload.categories));
			},
			hasRealtimeCategoryCounts(payload) {
				const groups = Array.isArray(payload?.category_payloads) ? payload.category_payloads : [];
				if (!groups.length) {
					return false;
				}
				return groups.every((group) => Number.isFinite(Number(group?.total_count)));
			},
			goSearch() {
				uni.navigateTo({ url: '/pages/search/index' });
			},
			limitedTags(item) {
				const tags = Array.isArray(item?.category_tags) ? item.category_tags : [];
				const cleanTags = tags.filter((tag) => tag && tag !== item.category).slice(0, 2);
				return cleanTags.length ? cleanTags : [item.category || item.genre || '移动内容'].filter(Boolean);
			},
			openDetail(target = null) {
				const candidate = target?.game_id ?? target?.id ?? null;
				const gameId = Number(candidate);
				const query = Number.isInteger(gameId) && gameId > 0 ? `?id=${gameId}` : '';
				uni.navigateTo({ url: `/pages/game/detail${query}` });
			},
			resolveCategoryName(category) {
				return category?.name || category?.title || '';
			},
			isAllCategory(value) {
				const text = String(value || '').trim();
				return !text || text === '全部';
			},
			countItemsByCategory(categoryName) {
				if (this.isAllCategory(categoryName)) {
					return this.allItems.length;
				}
				return this.allItems.filter((item) => (item.category || item.genre || '') === categoryName).length;
			},
			setActiveCategory(category) {
				this.activeCategoryName = this.resolveCategoryName(category);
			},
			setActiveTab(tab) {
				if (this.activeTab === tab) {
					return;
				}
				this.activeTab = tab;
				this.activeCategoryName = '';
				this.ensureActiveCategory();
			},
			switchChannelBySwipe(direction) {
				const currentIndex = this.tabs.indexOf(this.activeTab);
				if (currentIndex < 0) {
					return false;
				}
				const targetIndex = direction === 'next' ? currentIndex + 1 : currentIndex - 1;
				const targetTab = this.tabs[targetIndex];
				if (!targetTab) {
					return false;
				}
				this.setActiveTab(targetTab);
				return true;
			},
			truncateTitle(value, maxLength = 11) {
				const text = String(value || '').trim();
				if (!text || text.length <= maxLength) {
					return text;
				}
				return `${text.slice(0, maxLength)}...`;
			},
			onCategorySwipeStart(event) {
				const touch = event?.changedTouches?.[0] || event?.touches?.[0] || null;
				this.categorySwipe.startX = Number(touch?.clientX) || 0;
				this.categorySwipe.startY = Number(touch?.clientY) || 0;
				recordTabSwipeStart(this.tabSwipe, event);
			},
			onCategorySwipeEnd(event) {
				const touch = event?.changedTouches?.[0] || event?.touches?.[0] || null;
				const endX = Number(touch?.clientX) || 0;
				const endY = Number(touch?.clientY) || 0;
				const deltaX = endX - this.categorySwipe.startX;
				const deltaY = endY - this.categorySwipe.startY;
				if (Math.abs(deltaX) >= MIN_CHANNEL_SWIPE_DISTANCE && Math.abs(deltaY) <= MAX_CHANNEL_VERTICAL_DRIFT) {
					if (this.switchChannelBySwipe(deltaX < 0 ? 'next' : 'prev')) {
						return;
					}
				}
				handleTabSwipeEnd(this.tabSwipe, event);
			}
		}
	};
</script>

<style lang="scss" scoped>
	.category-page {
		background: var(--gk-page-bg);
		color: var(--gk-ink);
	}

	.category-topbar {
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

	.category-topbar__identity {
		display: flex;
		align-items: center;
		gap: 16rpx;
		flex: 1;
		min-width: 0;
	}

	.category-topbar__avatar {
		width: 68rpx;
		height: 68rpx;
		padding: 4rpx;
		overflow: hidden;
		border-radius: 18rpx;
		border: 2rpx solid rgba(var(--gk-primary-rgb), 0.14);
		background: var(--gk-card-bg);
	}

	.category-topbar__avatar-image {
		width: 100%;
		height: 100%;
	}

	.category-topbar__brand {
		font-size: 44rpx;
		font-weight: 800;
		color: var(--gk-primary-deep);
	}

	.category-topbar__search {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 68rpx;
		height: 68rpx;
		margin-left: auto;
		border-radius: 999rpx;
		flex-shrink: 0;
	}

	.category-topbar__search-icon {
		width: 44rpx;
		height: 44rpx;
	}

	.category-tabs {
		position: fixed;
		top: calc(108rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px)));
		left: 0;
		right: 0;
		z-index: 31;
		display: grid;
		grid-template-columns: repeat(2, minmax(0, 1fr));
		height: 84rpx;
		padding: 0 24rpx;
		background: var(--gk-surface);
		backdrop-filter: blur(24rpx);
		border-bottom: 1rpx solid rgba(226, 232, 228, 0.52);
	}

	.category-tabs__item {
		position: relative;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 28rpx;
		font-weight: 900;
		color: var(--gk-muted-soft);
	}

	.category-tabs__item--active {
		color: var(--gk-primary-deep);
	}

	.category-tabs__item--active::after {
		content: '';
		position: absolute;
		left: 50%;
		bottom: 0;
		width: 72rpx;
		height: 6rpx;
		border-radius: 999rpx;
		background: var(--gk-primary);
		transform: translateX(-50%);
	}

	.category-content {
		position: fixed;
		top: calc(192rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px)));
		left: 0;
		right: 0;
		bottom: calc(124rpx + var(--gk-safe-bottom, env(safe-area-inset-bottom, 0px)));
		display: grid;
		grid-template-columns: 25% 75%;
		overflow: hidden;
		background: var(--gk-bg);
	}

	.category-sidebar {
		height: 100%;
		min-height: 0;
		background: var(--gk-card-soft);
	}

	.category-sidebar__inner {
		padding: 18rpx 12rpx 44rpx;
	}

	.category-sidebar__item {
		position: relative;
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		min-height: 92rpx;
		margin-bottom: 10rpx;
		padding: 12rpx 8rpx;
		border-radius: 20rpx;
		border: 1rpx solid transparent;
		color: var(--gk-muted);
		transition: background 160ms ease, color 160ms ease, border-color 160ms ease;
	}

	.category-sidebar__item--active {
		border-color: rgba(var(--gk-primary-rgb), 0.16);
		background: var(--gk-card-bg);
		color: var(--gk-primary-deep);
		box-shadow: 0 10rpx 22rpx rgba(6, 70, 62, 0.07);
	}

	.category-sidebar__item--active::before {
		content: '';
		position: absolute;
		left: 8rpx;
		top: 22rpx;
		bottom: 22rpx;
		width: 5rpx;
		border-radius: 999rpx;
		background: var(--gk-primary);
	}

	.category-sidebar__title {
		max-width: 132rpx;
		font-size: 22rpx;
		font-weight: 800;
		line-height: 1.3;
		text-align: center;
		word-break: break-all;
	}

	.category-sidebar__count {
		margin-top: 6rpx;
		padding: 2rpx 10rpx;
		border-radius: 999rpx;
		background: rgba(var(--gk-primary-rgb), 0.08);
		font-size: 17rpx;
		font-weight: 700;
		color: var(--gk-muted-soft);
		line-height: 1.3;
	}

	.category-list {
		height: 100%;
		min-height: 0;
		background: var(--gk-card-bg);
	}

	.category-list__inner {
		min-height: calc(100vh - 340rpx);
		padding: 20rpx 18rpx 76rpx;
	}

	.category-list__head {
		display: flex;
		align-items: flex-end;
		justify-content: space-between;
		margin-bottom: 16rpx;
	}

	.category-list__title {
		font-size: 32rpx;
		font-weight: 900;
		color: var(--gk-ink);
	}

	.category-list__subtitle {
		font-size: 20rpx;
		font-weight: 700;
		color: var(--gk-muted-soft);
	}

	.category-card {
		display: grid;
		grid-template-columns: 98rpx minmax(0, 1fr);
		column-gap: 16rpx;
		position: relative;
		padding: 16rpx;
		margin-bottom: 16rpx;
		border-radius: 26rpx;
		border: 1rpx solid var(--gk-line-strong);
		background: var(--gk-card-bg);
		box-shadow: 0 8rpx 18rpx rgba(10, 46, 41, 0.04);
	}

	.category-inline-loading {
		display: flex;
		flex-direction: column;
		gap: 12rpx;
		margin-bottom: 16rpx;
		pointer-events: none;
	}

	.category-inline-loading__card {
		height: 18rpx;
		width: 62%;
		border-radius: 999rpx;
		background: linear-gradient(90deg, rgba(234, 242, 239, 0.8) 0%, rgba(244, 249, 247, 1) 48%, rgba(234, 242, 239, 0.8) 100%);
		background-size: 240% 100%;
		animation: categorySkeleton 1.25s ease-in-out infinite;
	}

	.category-inline-loading__card:nth-child(2) {
		width: 46%;
	}

	.category-inline-loading__card:nth-child(3) {
		width: 54%;
	}

	.category-card__icon {
		width: 98rpx;
		height: 98rpx;
		border-radius: 22rpx;
		background: var(--gk-card-muted);
	}

	.category-card__body {
		min-width: 0;
		padding-right: 64rpx;
	}

	.category-card__title-row {
		display: flex;
		align-items: center;
		gap: 8rpx;
		min-width: 0;
	}

	.category-card__title {
		flex: 1;
		min-width: 0;
		font-size: 25rpx;
		font-weight: 900;
		color: var(--gk-ink);
		white-space: nowrap;
		overflow: hidden;
		text-overflow: ellipsis;
	}

	.category-card__rating {
		display: flex;
		align-items: center;
		gap: 4rpx;
		flex-shrink: 0;
	}

	.category-card__rating-icon {
		font-size: 20rpx;
		color: #ffb23d;
	}

	.category-card__rating-text {
		font-size: 20rpx;
		font-weight: 900;
		color: var(--gk-muted);
	}

	.category-card__meta {
		display: flex;
		align-items: center;
		min-width: 0;
		margin-top: 8rpx;
		font-size: 19rpx;
		color: var(--gk-muted);
	}

	.category-card__category,
	.category-card__size {
		white-space: nowrap;
		overflow: hidden;
		text-overflow: ellipsis;
	}

	.category-card__dot {
		margin: 0 8rpx;
		color: var(--gk-muted-soft);
	}

	.category-card__button {
		position: absolute;
		right: 14rpx;
		bottom: 16rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		width: 58rpx;
		height: 42rpx;
		border-radius: 999rpx;
		background: var(--gk-primary);
		font-size: 18rpx;
		font-weight: 800;
		color: #ffffff;
	}

	.category-empty {
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		padding: 92rpx 22rpx;
		text-align: center;
	}

	.category-empty__title {
		font-size: 28rpx;
		font-weight: 900;
		color: var(--gk-ink);
	}

	.category-empty__desc {
		margin-top: 12rpx;
		font-size: 22rpx;
		line-height: 1.55;
		color: var(--gk-muted-soft);
	}

	.category-loading {
		display: grid;
		grid-template-columns: 25% 75%;
		width: 100%;
		height: 100%;
	}

	.category-loading__side {
		margin: 16rpx 10rpx;
		border-radius: 24rpx;
		background: linear-gradient(90deg, rgba(225, 238, 234, 0.9) 0%, rgba(242, 248, 246, 1) 48%, rgba(225, 238, 234, 0.9) 100%);
		background-size: 240% 100%;
		animation: categorySkeleton 1.25s ease-in-out infinite;
	}

	.category-loading__main {
		padding: 18rpx;
	}

	.category-loading__card {
		height: 126rpx;
		margin-bottom: 14rpx;
		border-radius: 24rpx;
		background: linear-gradient(90deg, rgba(234, 242, 239, 0.92) 0%, rgba(244, 249, 247, 1) 48%, rgba(234, 242, 239, 0.92) 100%);
		background-size: 240% 100%;
		animation: categorySkeleton 1.25s ease-in-out infinite;
	}

	@keyframes categorySkeleton {
		0% {
			background-position: 120% 0;
		}
		100% {
			background-position: -120% 0;
		}
	}
</style>


