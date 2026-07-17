<template>
	<view class="gk-page home-page" :style="gkSafeAreaVars" @touchstart="onTabSwipeStart" @touchend="onTabSwipeEnd">
		<view class="home-topbar">
			<view class="home-topbar__identity">
				<view class="home-topbar__avatar">
					<image class="home-topbar__avatar-image" :src="brandLogo" mode="aspectFit" />
				</view>
				<text class="home-topbar__brand">Guoke GAME</text>
			</view>
			<view class="home-topbar__search" @click="goSearch">
				<image class="home-topbar__search-icon" :src="searchIcon" mode="aspectFit" />
			</view>
		</view>

		<view class="home-content">
			<view v-if="isLoading && !hasHomeContent" class="home-loading">
				<view class="home-loading__hero"></view>
				<view class="home-loading__section">
					<view v-for="index in 3" :key="`rank-${index}`" class="home-loading__rank-card"></view>
				</view>
			</view>
			<template v-else>
			<view class="home-hero">
				<view class="home-hero__viewport">
					<swiper
						class="home-hero__swiper"
						circular
						autoplay
						interval="4200"
						duration="450"
						@change="onHeroChange"
					>
						<swiper-item v-for="slide in slides" :key="slide.id">
							<view class="home-banner" @click="goDetail(slide)">
								<image class="home-banner__image" :src="slide.image" mode="aspectFill" />
								<view class="home-banner__overlay"></view>
								<view class="home-banner__content">
									<text
										class="home-banner__label"
										:class="{
											'home-banner__label--primary': slide.theme === 'primary',
											'home-banner__label--secondary': slide.theme === 'secondary'
										}"
									>
										{{ slide.label }}
									</text>
									<text class="home-banner__title">{{ slide.title }}</text>
									<text class="home-banner__summary">{{ slide.summary }}</text>
									<button
										class="home-banner__cta"
										:class="{
											'home-banner__cta--secondary': slide.theme === 'secondary'
										}"
										@click.stop="goDetail(slide)"
									>
										<text class="home-banner__cta-text">{{ slide.cta }}</text>
										<text class="gk-icon home-banner__cta-icon">arrow_forward</text>
									</button>
								</view>
							</view>
						</swiper-item>
					</swiper>
				</view>

				<view class="home-hero__dots">
					<view
						v-for="(slide, index) in slides"
						:key="slide.id"
						class="home-hero__dot"
						:class="{ 'home-hero__dot--active': currentSlide === index }"
					></view>
				</view>
			</view>

			<view class="home-section">
				<view class="home-section__head">
					<view class="home-section__title-wrap">
						<text class="home-section__title">热门排行</text>
						<view class="home-section__pulse"></view>
					</view>
					<view class="home-section__link" @click="goHotList">查看全部</view>
				</view>

				<scroll-view class="home-rank-row" scroll-x show-scrollbar="false">
					<view class="home-rank-row__inner">
						<view
							v-for="item in filteredPopularRanks"
							:key="item.id || item.rank"
							class="home-rank-card"
							@click="goDetail(item)"
						>
							<view class="home-rank-card__media">
								<image class="home-rank-card__image" :src="item.image" mode="aspectFill" />
								<view class="home-rank-card__shade"></view>
								<view
									class="home-rank-card__badge"
									:class="[`home-rank-card__badge--rank-${item.rank}`]"
								>
									{{ item.rank }}
								</view>
							</view>
							<text class="home-rank-card__title">{{ truncateTitle(item.title, 10) }}</text>
							<view class="home-rank-card__meta">
								<text class="home-rank-card__players">{{ item.players }}</text>
								<text v-if="item.trending" class="home-rank-card__heat">{{ item.trending }}</text>
							</view>
						</view>
						<view v-if="!filteredPopularRanks.length" class="home-empty-state">
						<text class="home-empty-state__text">暂时还没有热门排行</text>
						</view>
					</view>
				</scroll-view>
			</view>

			<view class="home-section home-section--recommend">
				<view class="home-section__head home-section__head--recommend">
					<text class="home-section__title home-section__title--recommend">为您推荐</text>
					<view class="home-section__badge">
						<text class="home-section__badge-text">按更新时间排序</text>
					</view>
				</view>

				<view v-if="filteredFeatured" class="home-featured" @click="goDetail(filteredFeatured)">
					<view class="home-featured__shell">
						<view class="home-featured__top">
							<image class="home-featured__icon" :src="filteredFeatured.icon" mode="aspectFill" />
							<view class="home-featured__copy">
								<view class="home-featured__tags">
									<view class="home-featured__tag home-featured__tag--gold">
										<text class="gk-icon gk-icon--filled home-featured__tag-icon">star</text>
										<text class="home-featured__tag-text">{{ filteredFeatured.pillA }}</text>
									</view>
									<view class="home-featured__tag home-featured__tag--mint">
										<text class="home-featured__tag-text">{{ filteredFeatured.pillB }}</text>
									</view>
								</view>
								<text class="home-featured__title">{{ filteredFeatured.title }}</text>
								<view class="home-featured__meta">
									<text class="home-featured__meta-primary">{{ filteredFeatured.metaPrimary }}</text>
									<text class="home-featured__meta-divider">|</text>
									<text class="home-featured__meta-secondary">{{ filteredFeatured.metaSecondary }}</text>
								</view>
							</view>
						</view>

						<view class="home-featured__footer">
							<view class="home-featured__footer-copy">
								<text class="home-featured__footer-label">相似游戏</text>
								<text class="home-featured__footer-value">{{ filteredFeatured.similar }}</text>
							</view>
							<button class="home-featured__download" @click.stop="goDetail(filteredFeatured)">
								<text class="gk-icon home-featured__download-icon">downloading</text>
							</button>
						</view>
					</view>
				</view>
				<view v-else class="home-empty-state home-empty-state--recommend">
					<text class="home-empty-state__text">暂时还没有推荐内容</text>
				</view>

				<view class="home-recommend-list">
					<view
						v-for="item in filteredRecommendationList"
						:key="item.id"
						class="home-recommend-item"
						@click="goDetail(item)"
					>
						<image class="home-recommend-item__icon" :src="item.image" mode="aspectFill" />
						<view class="home-recommend-item__body">
							<text class="home-recommend-item__title">{{ truncateTitle(item.title, 13) }}</text>
							<view class="home-recommend-item__meta-row">
								<text
									v-for="meta in item.metaItems"
									:key="`${item.id}-${meta}`"
									class="home-recommend-item__meta-pill"
								>
									{{ meta }}
								</text>
								<view class="home-recommend-item__rating">
									<text class="gk-icon gk-icon--filled home-recommend-item__rating-icon">star</text>
									<text class="home-recommend-item__rating-text">{{ item.rating }}</text>
								</view>
							</view>
						</view>
						<button class="home-recommend-item__download" @click.stop="goDetail(item)">
							<text class="gk-icon home-recommend-item__download-icon">downloading</text>
						</button>
					</view>
					<view v-if="!filteredRecommendationList.length" class="home-empty-state home-empty-state--recommend">
						<text class="home-empty-state__text">暂时还没有推荐列表</text>
					</view>
				</view>
			</view>
			</template>
		</view>

		<GkTabBar current="home" />
		<GkRemoteNoticeDialog
			:notice="remoteNotice"
			:visible="remoteNoticeVisible"
			@close="closeRemoteNotice"
		/>
	</view>
</template>

<script>
	import GkRemoteNoticeDialog from '../../components/GkRemoteNoticeDialog.vue';
	import GkTabBar from '../../components/GkTabBar.vue';
	import brandLogo from '../../img/guoke-topbar.png';
	import searchIcon from '../../img/search-user.svg';
	import { fetchHomeFeed, peekHomeFeedCache } from '../../services/content';
	import {
		dismissRemoteNotice,
		fetchLatestClientRelease,
		peekLatestClientReleaseCache,
		recordRemoteNoticeDisplay,
		shouldDisplayRemoteNotice
	} from '../../services/client';
	import { openExternalLink, sanitizeExternalUrl } from '../../utils/link';
	import { createTabSwipe, handleTabSwipeEnd, recordTabSwipeStart } from '../../utils/tab-swipe';
	import { normalizeMojibakeText } from '../../utils/text';

	const recommendationSummaryLimit = 28;

	export default {
		components: {
			GkRemoteNoticeDialog,
			GkTabBar
		},
		data() {
			return {
				activeCategory: '',
				allPopularRanks: [],
				isLoading: false,
				popularRankGroups: [],
				allRecommendationList: [],
				recommendationGroups: [],
				hasRequestedHomeRefresh: false,
				brandLogo,
				categories: [],
				currentSlide: 0,
				featuredBase: null,
				lastHomeRefreshAt: 0,
				remoteNotice: null,
				remoteNoticeVisible: false,
				searchIcon,
				slides: [],
				tabSwipe: createTabSwipe('home')
			};
		},
		onShow() {
			if (typeof uni.hideTabBar === 'function') {
				uni.hideTabBar({ animation: false });
			}
			this.loadHomeFeed();
			this.loadRemoteNotice();
		},
		computed: {
			hasHomeContent() {
				return this.slides.length || this.categories.length || this.filteredRecommendationList.length || this.filteredPopularRanks.length;
			},
			filteredPopularRanks() {
				return (this.allPopularRanks || [])
					.slice(0, 5)
					.map((item, index) => ({
						...item,
						rank: index + 1
					}));
			},
			filteredRecommendationList() {
				return (this.allRecommendationList || [])
					.slice(0, 40)
					.map((item) => this.normalizeRecommendationItem(item));
			},
			filteredFeatured() {
				if (this.featuredBase) {
					return this.featuredBase;
				}
				const candidate = this.filteredRecommendationList[0] || this.filteredPopularRanks[0];
				return this.buildFeaturedCandidate(candidate);
			}
		},
		methods: {
			applyHomeFeed(payload) {
				const incomingCategories = Array.isArray(payload?.categories) ? payload.categories : [];
				const slides = Array.isArray(payload?.hero_slides) ? payload.hero_slides : [];
				const popularRanks = Array.isArray(payload?.popular_ranks) ? payload.popular_ranks : [];
				const featuredGame = payload?.featured_game && payload.featured_game.id ? payload.featured_game : null;
				const recommendationList = Array.isArray(payload?.recommendation_list)
					? payload.recommendation_list
					: (Array.isArray(payload?.latest_releases) ? payload.latest_releases : []);
				const categories = this.resolveHomeCategories(incomingCategories, [
					featuredGame,
					...slides,
					...popularRanks,
					...recommendationList
				]);

				this.categories = categories;
				this.activeCategory = categories.includes(this.activeCategory) ? this.activeCategory : '全部';
				this.slides = slides.map((slide) => ({
					...slide,
					label: normalizeMojibakeText(slide?.label || ''),
					title: normalizeMojibakeText(slide?.title || ''),
					summary: normalizeMojibakeText(slide?.summary || ''),
					cta: normalizeMojibakeText(slide?.cta || '')
				}));
				this.allPopularRanks = popularRanks;
				this.popularRankGroups = [];
				this.featuredBase = featuredGame;
				this.allRecommendationList = recommendationList;
				this.recommendationGroups = [];
				if (this.currentSlide >= this.slides.length) {
					this.currentSlide = 0;
				}
			},
			async loadHomeFeed() {
				const cachedPayload = peekHomeFeedCache();
				if (cachedPayload) {
					this.applyHomeFeed(cachedPayload);
					this.isLoading = false;
					this.refreshHomeFeedOnce();
					return;
				}
				this.isLoading = true;
				try {
					const payload = await fetchHomeFeed({ force: false });
					this.applyHomeFeed(payload);
				} catch (error) {
				} finally {
					this.isLoading = false;
				}
			},
			async refreshHomeFeed() {
				try {
					const payload = await fetchHomeFeed({ force: true });
					this.applyHomeFeed(payload);
				} catch (error) {}
			},
			refreshHomeFeedOnce() {
				const now = Date.now();
				if (this.hasRequestedHomeRefresh && now - this.lastHomeRefreshAt < 120000) {
					return;
				}
				this.hasRequestedHomeRefresh = true;
				this.lastHomeRefreshAt = now;
				this.refreshHomeFeed();
			},
			async loadRemoteNotice() {
				const cachedPayload = peekLatestClientReleaseCache();
				if (cachedPayload?.remote_notice) {
					this.applyRemoteNotice(cachedPayload.remote_notice);
					return;
				}
				try {
					const payload = await fetchLatestClientRelease();
					this.applyRemoteNotice(payload?.remote_notice || null);
				} catch (error) {}
			},
			applyRemoteNotice(notice) {
				this.remoteNotice = notice || null;
				if (notice && shouldDisplayRemoteNotice(notice)) {
					this.remoteNoticeVisible = true;
					recordRemoteNoticeDisplay(notice);
					return;
				}
				this.remoteNoticeVisible = false;
			},
			closeRemoteNotice() {
				dismissRemoteNotice(this.remoteNotice);
				this.remoteNoticeVisible = false;
			},
			buildFeaturedCandidate(item) {
				if (!item) {
					return null;
				}
				if (item.featured && item.featured.id) {
					return item.featured;
				}
				return {
					id: item.id || item.game_id,
					game_id: item.game_id || item.id,
					category: item.category || '',
					category_tags: Array.isArray(item.category_tags) ? item.category_tags : [],
					title: item.title || '',
					rating: item.rating || '--',
					metaPrimary: item.players || item.version || '查看详情',
					metaSecondary: item.category || '推荐内容',
					pillA: item.badge || item.category || '编辑推荐',
					pillB: '查看详情',
					similar: item.subtitle || '进入详情页查看更多信息',
					icon: item.image || ''
				};
			},
			mergeGameLists(primaryList, fallbackList) {
				const merged = [];
				const seen = new Set();
				[primaryList, fallbackList].forEach((list) => {
					if (!Array.isArray(list)) {
						return;
					}
					list.forEach((item) => {
						const id = item?.game_id || item?.id || item?.title;
						if (!id || seen.has(id)) {
							return;
						}
						seen.add(id);
						merged.push(item);
					});
				});
				return merged;
			},
			resolveHomeCategories(incomingCategories, sourceItems) {
				const categories = [];
				const addCategory = (value) => {
					const category = normalizeMojibakeText(String(value || '').split('·').pop().trim());
					if (!category || categories.includes(category)) {
						return;
					}
					categories.push(category);
				};

				incomingCategories.forEach(addCategory);
				sourceItems
					.filter(Boolean)
					.forEach((item) => {
						addCategory(item?.category);
						addCategory(item?.featured?.category);
						addCategory(item?.metaSecondary);
						addCategory(item?.badge);
						if (Array.isArray(item?.category_tags)) {
							item.category_tags.forEach(addCategory);
						}
					});

				return ['全部', ...categories.filter((category) => category !== '全部')];
			},
			normalizeRecommendationItem(item) {
				const rawTags = Array.isArray(item.category_tags) && item.category_tags.length
					? item.category_tags
					: [item.badge, item.typeLabel]
				const metaItems = rawTags
					.filter(Boolean)
					.filter((value, index, list) => list.indexOf(value) === index)
					.slice(0, 2);
				return {
					...item,
					summary: this.truncateText(item.subtitle, recommendationSummaryLimit),
					metaItems,
					rating: item.rating || '--'
				};
			},
			truncateText(value, maxLength = recommendationSummaryLimit) {
				const text = String(value || '').trim();
				if (!text || text.length <= maxLength) {
					return text;
				}
				return `${text.slice(0, maxLength).trimEnd()}...`;
			},
			truncateTitle(value, maxLength = 13) {
				const text = String(value || '').trim();
				if (!text || text.length <= maxLength) {
					return text;
				}
				return `${text.slice(0, maxLength)}...`;
			},
			filterListByCategory(list) {
				if (!Array.isArray(list)) {
					return [];
				}
				if (this.activeCategory === '全部') {
					return list;
				}
				return list.filter((item) => this.matchesActiveCategory(item));
			},
			resolveGroupedItems(groups) {
				if (!Array.isArray(groups) || !groups.length) {
					return [];
				}
				if (this.activeCategory === '全部') {
					return Array.isArray(groups[0]?.items) ? groups[0].items : [];
				}
				const targetGroup = groups.find((group) => String(group?.category || '').trim() === this.activeCategory);
				return Array.isArray(targetGroup?.items) ? targetGroup.items : [];
			},
			matchesActiveCategory(item) {
				if (this.activeCategory === '全部') {
					return true;
				}
				const activeCategory = (this.activeCategory || '').trim();
				const categoryCandidates = [
					item?.category,
					item?.featured?.category,
					item?.metaSecondary
				]
					.filter(Boolean)
					.map((value) => String(value).split('·').pop().trim());
				const categoryTags = Array.isArray(item?.category_tags)
					? item.category_tags.map((value) => String(value || '').trim()).filter(Boolean)
					: [];
				return categoryCandidates.includes(activeCategory) || categoryTags.includes(activeCategory);
			},
			resolveGameId(target) {
				if (typeof target === 'number') {
					const numericId = Number(target);
					return Number.isInteger(numericId) && numericId > 0 ? numericId : null;
				}
				if (target && typeof target === 'object' && ('target_url' in target || 'source_type' in target)) {
					const linkedGameId = target?.game_id ?? null;
					const numericLinkedId = Number(linkedGameId);
					return Number.isInteger(numericLinkedId) && numericLinkedId > 0 ? numericLinkedId : null;
				}
				const candidate = target?.game_id ?? target?.id ?? null;
				if (candidate === null || candidate === undefined || candidate === '') {
					return null;
				}
				const gameId = Number(candidate);
				return Number.isInteger(gameId) && gameId > 0 ? gameId : null;
			},
			goDetail(target = null) {
				const gameId = this.resolveGameId(target);
				const targetUrl = sanitizeExternalUrl(target?.target_url || '');
				if (!gameId && targetUrl) {
					openExternalLink(targetUrl);
					return;
				}
				const query = gameId ? `?id=${gameId}` : '';
				uni.navigateTo({ url: `/pages/game/detail${query}` });
			},
			goHotList() {
				uni.navigateTo({
					url: '/pages/rank/hot-list',
					fail: () => {
						uni.redirectTo({
							url: '/pages/rank/hot-list',
							fail: () => uni.switchTab({ url: '/pages/rank/index' })
						});
					}
				});
			},
			goSearch() {
				uni.navigateTo({ url: '/pages/search/index' });
			},
			onHeroChange(event) {
				this.currentSlide = event.detail.current;
			},
			selectCategory(chip) {
				this.activeCategory = chip;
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
	.home-page {
		background: var(--gk-page-bg);
	}

	.home-topbar {
		position: fixed;
		top: 0;
		left: 0;
		right: 0;
		z-index: 30;
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: calc(22rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px))) 24rpx 18rpx;
		background: var(--gk-surface);
		backdrop-filter: blur(30rpx);
	}

	.home-topbar__identity {
		flex: 1;
		display: flex;
		align-items: center;
		gap: 16rpx;
		min-width: 0;
	}

	.home-topbar__avatar {
		width: 68rpx;
		height: 68rpx;
		padding: 4rpx;
		overflow: hidden;
		border-radius: 18rpx;
		border: 2rpx solid var(--gk-line);
		box-shadow: 0 6rpx 14rpx rgba(0, 107, 95, 0.05);
		background: var(--gk-card-bg);
	}

	.home-topbar__avatar-image {
		width: 100%;
		height: 100%;
	}

	.home-topbar__brand {
		font-size: 44rpx;
		font-weight: 800;
		letter-spacing: -1.8rpx;
		color: var(--gk-primary-deep);
	}

	.home-topbar__search {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 68rpx;
		height: 68rpx;
		margin-left: auto;
		border-radius: 999rpx;
		background: transparent;
		flex-shrink: 0;
	}

	.home-topbar__search-icon {
		width: 44rpx;
		height: 44rpx;
	}

	.home-content {
		padding: calc(116rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px))) 24rpx 228rpx;
	}

	.home-hero {
		position: relative;
		margin-bottom: 28rpx;
	}

	.home-hero__viewport {
		overflow: hidden;
		border-radius: 36rpx;
		background: var(--gk-card-muted);
	}

	.home-hero__swiper {
		height: 396rpx;
		background: var(--gk-card-muted);
	}

	.home-banner {
		position: relative;
		width: calc(100% + 4rpx);
		height: 100%;
		margin-left: -2rpx;
		overflow: hidden;
		background: var(--gk-card-muted);
	}

	.home-banner__image {
		width: 100%;
		height: 100%;
		transform: scale(1.015);
	}

	.home-banner__overlay {
		position: absolute;
		inset: 0;
		background: linear-gradient(180deg, rgba(7, 14, 17, 0.01) 18%, rgba(4, 15, 18, 0.5) 100%);
	}

	.home-banner__content {
		position: absolute;
		left: 34rpx;
		right: 34rpx;
		bottom: 28rpx;
	}

	.home-banner__label {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		min-height: 34rpx;
		padding: 0 12rpx;
		border-radius: 8rpx;
		font-size: 16rpx;
		font-weight: 800;
		letter-spacing: 0.8rpx;
		color: #ffffff;
	}

	.home-banner__label--primary {
		background: var(--gk-primary);
	}

	.home-banner__label--secondary {
		background: var(--gk-primary);
	}

	.home-banner__title {
		display: block;
		margin-top: 16rpx;
		font-size: 40rpx;
		font-weight: 800;
		line-height: 1.18;
		color: #ffffff;
	}

	.home-banner__summary {
		display: -webkit-box;
		margin-top: 10rpx;
		max-width: 82%;
		overflow: hidden;
		font-size: 20rpx;
		line-height: 1.5;
		color: rgba(255, 255, 255, 0.72);
		-webkit-box-orient: vertical;
		-webkit-line-clamp: 2;
	}

	.home-banner__cta {
		display: inline-flex;
		align-items: center;
		gap: 8rpx;
		height: 58rpx;
		margin-top: 18rpx;
		padding: 0 20rpx;
		border-radius: 999rpx;
		background: var(--gk-primary);
		color: #ffffff;
	}

	.home-banner__cta--secondary {
		background: var(--gk-primary);
	}

	.home-banner__cta-text {
		font-size: 18rpx;
		font-weight: 800;
	}

	.home-banner__cta-icon {
		font-size: 22rpx;
	}

	.home-hero__dots {
		position: absolute;
		left: 50%;
		bottom: 12rpx;
		z-index: 2;
		display: flex;
		gap: 8rpx;
		transform: translateX(-50%);
	}

	.home-hero__dot {
		width: 12rpx;
		height: 12rpx;
		border-radius: 999rpx;
		background: rgba(255, 255, 255, 0.4);
	}

	.home-hero__dot--active {
		background: var(--gk-card-bg);
	}

	.home-section {
		margin-bottom: 42rpx;
	}

	.home-empty-state {
		display: flex;
		align-items: center;
		justify-content: center;
		min-height: 120rpx;
		margin-top: 12rpx;
		border-radius: 24rpx;
		background: var(--gk-card-soft);
	}

	.home-empty-state--recommend {
		margin-top: 14rpx;
	}

	.home-empty-state__text {
		font-size: 22rpx;
		font-weight: 600;
		color: var(--gk-muted);
	}

	.home-section__head {
		display: flex;
		align-items: center;
		justify-content: space-between;
		margin-bottom: 16rpx;
	}

	.home-section__head--recommend {
		align-items: flex-end;
		margin-bottom: 18rpx;
	}

	.home-section__title-wrap {
		display: flex;
		align-items: center;
		gap: 10rpx;
	}

	.home-section__title {
		font-size: 36rpx;
		font-weight: 800;
		line-height: 1.2;
		color: var(--gk-ink);
	}

	.home-section__title--recommend {
		font-size: 40rpx;
	}

	.home-section__pulse {
		width: 10rpx;
		height: 10rpx;
		border-radius: 999rpx;
		background: var(--gk-primary);
	}

	.home-section__link {
		display: inline-flex;
		align-items: center;
		padding: 0;
		font-size: 20rpx;
		font-weight: 800;
		color: var(--gk-primary);
		background: transparent;
		border: 0;
		box-shadow: none;
		margin-left: auto;
		line-height: 1;
	}

	.home-section__badge {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		min-height: 42rpx;
		padding: 0 14rpx;
		border-radius: 999rpx;
		background: var(--gk-card-soft);
	}

	.home-section__badge-text {
		font-size: 16rpx;
		font-weight: 500;
		color: var(--gk-muted);
	}

	.home-rank-row {
		width: 100%;
		white-space: nowrap;
	}

	.home-loading {
		display: flex;
		flex-direction: column;
		gap: 18rpx;
	}

	.home-loading__hero,
	.home-loading__chip,
	.home-loading__rank-card {
		background: linear-gradient(90deg, rgba(234, 242, 239, 0.92) 0%, rgba(244, 249, 247, 1) 48%, rgba(234, 242, 239, 0.92) 100%);
		background-size: 240% 100%;
		animation: homeSkeleton 1.25s ease-in-out infinite;
	}

	.home-loading__hero {
		height: 356rpx;
		border-radius: 36rpx;
	}

	.home-loading__chips {
		display: flex;
		gap: 14rpx;
	}

	.home-loading__chip {
		width: 148rpx;
		height: 64rpx;
		border-radius: 999rpx;
	}

	.home-loading__section {
		display: flex;
		gap: 16rpx;
	}

	.home-loading__rank-card {
		flex: 1;
		height: 330rpx;
		border-radius: 30rpx;
	}

	.home-rank-row__inner {
		display: inline-flex;
		gap: 16rpx;
		padding-right: 24rpx;
	}

	.home-rank-card {
		width: 272rpx;
		flex-shrink: 0;
		min-width: 0;
	}

	.home-rank-card__media {
		position: relative;
		height: 244rpx;
		margin-bottom: 14rpx;
		overflow: hidden;
		border: 1rpx solid var(--gk-line-strong);
		border-radius: 28rpx;
		background: var(--gk-card-muted);
	}

	.home-rank-card__image {
		width: 100%;
		height: 100%;
	}

	.home-rank-card__shade {
		position: absolute;
		left: 0;
		right: 0;
		bottom: 0;
		height: 50%;
		background: linear-gradient(180deg, rgba(0, 0, 0, 0) 0%, rgba(0, 0, 0, 0.35) 100%);
	}

	.home-rank-card__badge {
		position: absolute;
		top: 16rpx;
		left: 16rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		width: 60rpx;
		height: 60rpx;
		border-radius: 20rpx;
		background: linear-gradient(135deg, var(--gk-primary-deep) 0%, var(--gk-primary) 100%);
		box-shadow: 0 8rpx 18rpx rgba(var(--gk-primary-rgb), 0.22);
		transform: rotate(-3deg);
		border: 2rpx solid rgba(255, 255, 255, 0.24);
		font-size: 30rpx;
		font-weight: 800;
		color: #ffffff;
	}

	.home-rank-card__badge--rank-1 {
		background: linear-gradient(135deg, var(--gk-primary-deep) 0%, var(--gk-primary) 62%, var(--gk-accent) 100%);
		box-shadow: 0 10rpx 22rpx rgba(var(--gk-primary-rgb), 0.25);
	}

	.home-rank-card__badge--rank-2 {
		background: linear-gradient(135deg, rgba(var(--gk-primary-rgb), 0.95) 0%, #5fe0cb 100%);
		box-shadow: 0 8rpx 18rpx rgba(var(--gk-primary-rgb), 0.2);
	}

	.home-rank-card__badge--rank-3 {
		background: linear-gradient(135deg, #65d8c5 0%, #a6eadf 100%);
		box-shadow: 0 8rpx 18rpx rgba(var(--gk-primary-rgb), 0.16);
	}

	.home-rank-card__title {
		display: -webkit-box;
		min-height: 50rpx;
		overflow: hidden;
		font-size: 22rpx;
		font-weight: 800;
		line-height: 1.22;
		color: var(--gk-ink);
		-webkit-box-orient: vertical;
		-webkit-line-clamp: 2;
	}

	.home-rank-card__meta {
		display: flex;
		align-items: center;
		flex-wrap: wrap;
		gap: 4rpx 8rpx;
		margin-top: 2rpx;
	}

	.home-rank-card__category {
		display: inline-flex;
		align-items: center;
		padding: 4rpx 12rpx;
		border-radius: 999rpx;
		background: rgba(var(--gk-primary-rgb), 0.08);
		font-size: 16rpx;
		font-weight: 800;
		color: #007e71;
	}

	.home-rank-card__players {
		font-size: 16rpx;
		line-height: 1.2;
		color: var(--gk-muted);
	}

	.home-rank-card__heat {
		font-size: 16rpx;
		font-weight: 800;
		color: var(--gk-primary-deep);
	}

	.home-featured {
		padding: 2rpx;
		border: 1rpx solid var(--gk-line-strong);
		border-radius: 34rpx;
		background: linear-gradient(135deg, rgba(0, 81, 71, 0.08), rgba(181, 234, 224, 0.08));
	}

	.home-featured__shell {
		display: flex;
		flex-direction: column;
		gap: 18rpx;
		padding: 24rpx;
		border-radius: 32rpx;
		background: var(--gk-card-bg);
	}

	.home-featured__top {
		display: flex;
		align-items: center;
		gap: 18rpx;
	}

	.home-featured__icon {
		width: 116rpx;
		height: 116rpx;
		flex-shrink: 0;
		border-radius: 24rpx;
	}

	.home-featured__copy {
		flex: 1;
		min-width: 0;
	}

	.home-featured__tags {
		display: flex;
		flex-wrap: wrap;
		gap: 10rpx;
		margin-bottom: 10rpx;
	}

	.home-featured__tag {
		display: inline-flex;
		align-items: center;
		gap: 6rpx;
		min-height: 36rpx;
		padding: 0 14rpx;
		border-radius: 999rpx;
		border: 1rpx solid rgba(255, 255, 255, 0.72);
		box-shadow: 0 6rpx 14rpx rgba(9, 60, 54, 0.05);
		backdrop-filter: blur(10rpx);
	}

	.home-featured__tag--gold {
		background: linear-gradient(135deg, rgba(255, 231, 220, 0.96), rgba(255, 245, 236, 0.92));
		border-color: rgba(255, 206, 181, 0.8);
	}

	.home-featured__tag--mint {
		background: linear-gradient(135deg, rgba(214, 246, 239, 0.96), rgba(240, 252, 248, 0.92));
		border-color: rgba(138, 231, 214, 0.78);
	}

	.home-featured__tag-icon {
		font-size: 16rpx;
		color: #8c4d28;
	}

	.home-featured__tag-text {
		font-size: 14rpx;
		font-weight: 800;
		letter-spacing: 0.2rpx;
		color: #7b3b17;
	}

	.home-featured__tag--mint .home-featured__tag-text {
		color: var(--gk-primary-deep);
	}

	.home-featured__tag--mint .home-featured__tag-icon {
		color: var(--gk-primary-deep);
	}

	.home-featured__title {
		display: block;
		font-size: 32rpx;
		font-weight: 800;
		line-height: 1.2;
		color: var(--gk-ink);
	}

	.home-featured__meta {
		display: flex;
		align-items: center;
		gap: 8rpx;
		margin-top: 8rpx;
	}

	.home-featured__meta-primary {
		font-size: 18rpx;
		font-weight: 800;
		color: var(--gk-primary-deep);
	}

	.home-featured__meta-divider,
	.home-featured__meta-secondary {
		font-size: 18rpx;
		color: var(--gk-muted);
	}

	.home-featured__footer {
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 18rpx 20rpx;
		border: 1rpx solid var(--gk-line-strong);
		border-radius: 24rpx;
		background: var(--gk-card-bg);
	}

	.home-featured__footer-copy {
		flex: 1;
		min-width: 0;
	}

	.home-featured__footer-label {
		display: block;
		font-size: 18rpx;
		font-weight: 500;
		color: var(--gk-muted);
	}

	.home-featured__footer-value {
		display: block;
		margin-top: 8rpx;
		font-size: 20rpx;
		font-weight: 800;
		line-height: 1.35;
		color: var(--gk-ink);
	}

	.home-featured__download {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 76rpx;
		height: 76rpx;
		margin-left: 16rpx;
		border-radius: 999rpx;
		border: 1rpx solid rgba(255, 255, 255, 0.7);
		background: linear-gradient(135deg, var(--gk-download-start) 0%, var(--gk-download-end) 100%);
		box-shadow: 0 10rpx 22rpx rgba(var(--gk-download-end-rgb), 0.2);
		color: #ffffff;
	}

	.home-featured__download-icon {
		font-size: 36rpx;
	}

	.home-recommend-list {
		display: flex;
		flex-direction: column;
		gap: 12rpx;
		margin-top: 12rpx;
	}

	.home-recommend-item {
		display: flex;
		align-items: center;
		gap: 18rpx;
		padding: 18rpx 20rpx;
		border: 1rpx solid var(--gk-line-strong);
		border-radius: 30rpx;
		background: var(--gk-card-bg);
		box-shadow: 0 12rpx 28rpx rgba(0, 107, 95, 0.05);
	}

	.home-recommend-item__icon {
		width: 108rpx;
		height: 108rpx;
		flex-shrink: 0;
		align-self: center;
		border-radius: 24rpx;
		background: var(--gk-card-muted);
	}

	.home-recommend-item__body {
		flex: 1;
		min-width: 0;
		display: flex;
		flex-direction: column;
		justify-content: center;
		gap: 14rpx;
	}

	.home-recommend-item__title {
		display: block;
		overflow: hidden;
		font-size: 28rpx;
		font-weight: 800;
		line-height: 1.3;
		color: var(--gk-ink);
		white-space: nowrap;
		text-overflow: ellipsis;
	}

	.home-recommend-item__meta-row {
		display: flex;
		align-items: center;
		flex-wrap: nowrap;
		gap: 8rpx;
		overflow: hidden;
	}

	.home-recommend-item__meta-pill {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		min-height: 38rpx;
		padding: 0 14rpx;
		border-radius: 999rpx;
		background: rgba(var(--gk-primary-rgb), 0.1);
		font-size: 15rpx;
		font-weight: 700;
		line-height: 1;
		color: var(--gk-primary-deep);
		white-space: nowrap;
		flex-shrink: 0;
	}

	.home-recommend-item__rating {
		display: inline-flex;
		align-items: center;
		gap: 4rpx;
		min-height: 38rpx;
		padding: 0 12rpx;
		border-radius: 999rpx;
		background: rgba(255, 179, 79, 0.14);
		color: #dd991b;
		flex-shrink: 0;
	}

	.home-recommend-item__rating-icon {
		font-size: 18rpx;
	}

	.home-recommend-item__rating-text {
		font-size: 15rpx;
		font-weight: 900;
	}

	.home-recommend-item__download {
		display: flex;
		align-items: center;
		justify-content: center;
		align-self: center;
		width: 72rpx;
		height: 72rpx;
		border-radius: 999rpx;
		background: linear-gradient(135deg, var(--gk-download-start) 0%, var(--gk-download-end) 100%);
		box-shadow: 0 10rpx 22rpx rgba(var(--gk-download-end-rgb), 0.18);
		color: #ffffff;
		flex-shrink: 0;
	}

	.home-recommend-item__download-icon {
		font-size: 32rpx;
	}

	@keyframes homeSkeleton {
		0% {
			background-position: 100% 0;
		}

		100% {
			background-position: -100% 0;
		}
	}
</style>



