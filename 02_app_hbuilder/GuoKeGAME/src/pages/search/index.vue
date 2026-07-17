<template>
	<view class="search-page" :style="gkSafeAreaVars">
		<view class="search-topbar">
			<view class="search-topbar__back" @click="goBack">
				<view class="search-topbar__icon"></view>
			</view>
			<view class="search-topbar__field">
				<view class="search-topbar__field-icon">
					<view class="search-topbar__field-icon-circle"></view>
				</view>
				<input
					v-model="query"
					class="search-topbar__input"
					placeholder="搜索游戏、开发者或世界观..."
					placeholder-class="search-topbar__placeholder"
					confirm-type="search"
					@confirm="submitQuery"
				/>
				<view v-if="query" class="search-topbar__clear" @click="query = ''">
					<view class="search-topbar__clear-icon"></view>
				</view>
			</view>
			<view class="search-topbar__cancel" @click="goBack">取消</view>
		</view>

		<scroll-view class="search-scroll" scroll-y>
			<view class="search-shell">
				<view v-if="isLoading && !showSearchResults && !hasDiscoveryContent" class="search-loading">
					<view class="search-loading__panel"></view>
					<view class="search-loading__panel search-loading__panel--short"></view>
					<view v-for="index in 3" :key="`loading-${index}`" class="search-loading__card"></view>
				</view>
				<template v-if="showSearchResults">
					<view class="search-section search-section--results">
						<view class="search-section__head search-section__head--results">
							<text class="search-section__title">搜索结果</text>
							<text v-if="!searchLoading" class="search-results__count">{{ resultList.length }} 个结果</text>
						</view>
						<view v-if="searchLoading" class="search-results__status">正在搜索相关游戏...</view>
						<view v-else-if="resultList.length" class="search-results">
							<view
								v-for="item in resultList"
								:key="item.id"
								class="search-result-card"
								@click="openDetail(item)"
							>
								<image class="search-result-card__image" :src="item.image" mode="aspectFill" />
								<view class="search-result-card__body">
									<text class="search-result-card__title">{{ truncateTitle(item.title, 13) }}</text>
									<view class="search-result-card__meta-row">
										<text
											v-for="meta in item.metaItems"
											:key="`${item.id}-${meta}`"
											class="search-result-card__meta-pill"
										>
											{{ meta }}
										</text>
										<view class="search-result-card__rating">
											<text class="gk-icon gk-icon--filled search-result-card__rating-icon">star</text>
											<text class="search-result-card__rating-text">{{ item.rating }}</text>
										</view>
									</view>
								</view>
								<button class="search-result-card__download" @click.stop="openDetail(item)">
									<text class="gk-icon search-result-card__download-icon">downloading</text>
								</button>
							</view>
						</view>
						<view v-else class="search-empty">
							<text class="search-empty__title">没有找到相关游戏</text>
							<text class="search-empty__copy">试试更短的关键词，或者返回看看热门搜索。</text>
						</view>
					</view>
				</template>
				<template v-else>
					<view class="search-section">
						<view class="search-section__head">
							<text class="search-section__label">最近搜索</text>
							<view
								class="search-section__action"
								:class="{ 'search-section__action--active': recentEditMode }"
								@click="toggleRecentEdit"
							>
								<image
									class="search-section__action-icon"
									:src="recentEditMode ? deleteHistoryActiveIcon : deleteHistoryIcon"
									mode="aspectFit"
								/>
							</view>
						</view>
						<text v-if="recentEditMode" class="search-section__hint">点击关键词删除</text>
						<view v-if="searchHistory.length" class="search-history">
							<view
								v-for="keyword in searchHistory"
								:key="keyword"
								class="search-history__chip"
								:class="{ 'search-history__chip--editing': recentEditMode }"
								@click="handleRecentKeyword(keyword)"
							>
								{{ keyword }}
								<view v-if="recentEditMode" class="search-history__chip-delete"></view>
							</view>
						</view>
						<view v-else class="search-history__empty">暂无搜索记录</view>
					</view>

					<view class="search-section search-section--trend">
						<view class="search-section__trend-head">
							<view class="search-section__trend-left">
								<view class="search-section__trend-icon"></view>
								<text class="search-section__title">热门搜索榜</text>
							</view>
						</view>
						<view class="search-trending">
							<view
								v-for="item in displayedTrendingList"
								:key="item.id || item.rank"
								class="search-trending__item"
								@click="handleTrendingSelect(item)"
							>
								<view class="search-trending__rank-wrap">
									<text class="search-trending__rank" :class="[`search-trending__rank--${item.tone}`]">
										{{ item.rank }}
									</text>
								</view>
								<image
									v-if="item.image"
									class="search-trending__cover"
									:src="item.image"
									mode="aspectFill"
								/>
								<view class="search-trending__body">
									<view class="search-trending__body-top">
										<text class="search-trending__name">{{ truncateTitle(item.title, 12) }}</text>
										<text v-if="item.flag === 'up'" class="search-trending__flag search-trending__flag--up">↗</text>
										<text v-else-if="item.flag === 'new'" class="search-trending__new">NEW</text>
									</view>
									<view v-if="item.genre || item.heat" class="search-trending__subline">
										<text v-if="item.genre" class="search-trending__genre">{{ item.genre }}</text>
										<text v-if="item.genre && item.heat" class="search-trending__subdot">·</text>
										<text v-if="item.heat" class="search-trending__heat">{{ item.heat }}</text>
									</view>
								</view>
								<view class="search-trending__cta">详情</view>
							</view>
						</view>
					</view>

					<view class="search-section">
						<text class="search-section__title">热门分类</text>
						<view class="search-categories">
							<view
								v-for="item in categoryCards"
								:key="item.id || item.title"
								class="search-category"
								@click="handleCategorySelect(item)"
							>
								<image v-if="item.image" class="search-category__image" :src="item.image" mode="aspectFill" />
								<view class="search-category__overlay" :class="{ 'search-category__overlay--fallback': !item.image }"></view>
								<text class="search-category__title">{{ item.title }}</text>
							</view>
						</view>
					</view>
				</template>
			</view>
		</scroll-view>
	</view>
</template>

<script>
	import deleteHistoryActiveIcon from '../../img/delete-history-active.svg';
	import deleteHistoryIcon from '../../img/delete-history.svg';
	import { fetchSearchDiscovery, fetchSearchResults, peekSearchDiscoveryCache } from '../../services/content';

	const SEARCH_HISTORY_KEY = 'gk-search-history';

	const trendingList = [
		{ rank: '01', title: '黑神话：悟空', heat: '342.1k 搜索量', tone: 'primary', flag: 'up' },
		{ rank: '02', title: '艾尔登法环：黄金树幽影', heat: '218.4k 搜索量', tone: 'gold', flag: 'up' },
		{ rank: '03', title: '永劫无间手游', heat: '156.9k 搜索量', tone: 'orange', flag: 'new' },
		{ rank: '04', title: '赛博朋克 2077', tone: 'plain' },
		{ rank: '05', title: '无畏契约', tone: 'plain' },
		{ rank: '06', title: '最后生还者：第二部', tone: 'plain' },
		{ rank: '07', title: '博德之门 3', tone: 'plain' },
		{ rank: '08', title: '王者荣耀', tone: 'plain' }
	];

	const categoryCards = [
		{
			title: '动作冒险',
			image:
				'https://lh3.googleusercontent.com/aida-public/AB6AXuB2oxD-UnIOoEptxLYYdKsqw9YXffAy7mBAvkW1rLRwUUTS11MhTosCOPcuQZz0i6pokqefrv4m0opb7pfNLFe8en8qMZWWKL5F2DnHqbE4teXqEqHN27-dnj1JXCeinQlyeYpxC-6KnYk5_qDlJLLuPETIb3DinqCnUOxH91ZXXO9ParoKNGKl6un6MW2w5oLWyiTSi24XKAvjKsXNJSIeaTTSW-wm8j1IiYLA7FXJIZkaFn5oIWie8SEn_ViA6s3J7kmqIwqz9lA'
		},
		{
			title: '角色扮演',
			image:
				'https://lh3.googleusercontent.com/aida-public/AB6AXuBdOAg4hm4QVebKz14fiV3noQhPjY8aQpOi3FM7iVDRBi8EXlbADkg-4XqSHkSIaWhfZo-qifmVFb_ojBgadg3A6L1T0eDbu3FZWR2jl2NCX-houFFLckQjJbt0aQtwk2IEkkfX86Cs2eVGetNdfjcRDeXZ_YfgSn3fl4fiAwIl-PEcYoSr917XzCEXn2GYIxNXPWVRM7UveeRYbPl3C_ZVc4p7QY-97kWC_cCy5eZdhZA9YYlMQbv0zoD2GSuhtb6w-KWaIXJmHmQ'
		},
		{
			title: '策略模拟',
			image:
				'https://lh3.googleusercontent.com/aida-public/AB6AXuDuJgDC0OCkde1HXcZHisAFVPeoGaPmNv0_YUtqel9Fsw7gCC_z1kCTtAkYZw-lQG11zkRK_FjFB9OmnV8HIrO6uBUgjNKARKgt2xVMEn19z9tM4ljFrKthEVJ5haoBOwCJTyLAvwF0c00bLuxyUNB_C8hLHXD_AII-xkIrZJncwe43_10N5C_Mk-p6GGbIQLy_70jK1AY_Sd3qmj9VdoN6gLUhuF7fAULjpXd2ZDhEJiliYs2isK7mEzP6iYH83Flv5x_8uOUK5WU'
		},
		{
			title: '竞技运动',
			image:
				'https://lh3.googleusercontent.com/aida-public/AB6AXuDOLgHN9wT4AyXEN0hOuszjcJ0cKdMj9sJfpGzLCxrdeub8SiWY4U3YjcMp9JNjlgjdzIbD6mSN9BRNF1BachGak6oQDAT2amPD87eH8Rd0Ys861Ie4hE2hmw6Y9zXULH886HE8YYWM8ok8UbUhO-qYaQ67N5GHX64_x3z9Zn1SQ4AB3UqwzET6JDaowWxBUkXBMHxOIvZ7G7PBHg2Z2c3QGRQty6WqkjL6crXf9Sue1z0bG9KOcqZ8JYVSqNqz7KH4nfbgrMP5b8Y'
		}
	];

	const discoverList = [
		{
			id: 'discover-1',
			title: '荒野之息：天际',
			rating: '4.9',
			note: '冒险 · 1.2G',
			action: '获取',
			image:
				'https://lh3.googleusercontent.com/aida-public/AB6AXuDTyyk2qWg-iTBRutEcLWnoBjJCQww05oW-u5PQHP7FngmU6avgWJDhdULDvX8rdjcXqsASYVkbvgD7jHe_QxfAnxFzmqA47uvihDKjHGrLqUr_DUIikWyEvUozYYpZWVeXEpb9gTbJRcp3kErP2ewXEwalEvSufcVfuErdO0wIu8NQUi3Mjposs3EBf2Ss1SvEZ6X9boL0mxFDejEtOaeUEB_-EnpCJ9BkYjgJ3oGQl6gPPCFaqEBO1YBXvXQpPihc6oWpPajzP4Q'
		},
		{
			id: 'discover-2',
			title: '极速边缘：零号任务',
			rating: '4.7',
			note: '竞速 · 840M',
			action: '预约',
			image:
				'https://lh3.googleusercontent.com/aida-public/AB6AXuCI18-5i2XnshYWuTAKH3AD8Ewbh3vAiz1Emnxatbkwr1L_i3nQLKEkjRUgOXDa-GlG_ig6F9s1W2yWYKKKOHxlJ84cyZ26PQBi89DZThQt1QYPPBY3AXd5Zn_8Nbtgw6u-WDZz67Ca7LcwWTzqbAZRQRaJ4H2lOVO_l4MPbQG2JC_KLlN5EwzobcqXYDiGLBHLyGUfPi4vHPj5xR-Z31n3BvhbqwQvbHU0JynqkIRZCRWZOIPEmVUxi0l75X3bvoFEhlkrjm_VVy0'
		},
		{
			id: 'discover-3',
			title: '萌宠大作战',
			rating: '4.5',
			note: '休闲 · 450M',
			action: '获取',
			image:
				'https://lh3.googleusercontent.com/aida-public/AB6AXuAG_p9oNw4vDg1i7o8MsGZIf-V8Wn2ALe4NiORQQdTJ9H_JKRA9Df0AQFLFSSAXz1rwC1RLxXCcfVRtUJsm5UmpJAI45aozC1xTkg-om13ERZTj-lVox22X69WWVCwYe6CiR0i6ROvP01C6CWlwMTRbVONi2VQFCa-8vnYl_0GT3k1Gr8ZK9SlzCBeNQPNqXaaKG3ll-Ti_EekCiJs0p-QNJvTrYwS9AtFGhFlMIcXL7w9hpuvD2EwKQP98ykk2MgI64QZxYh148SU'
		}
	];

	export default {
		computed: {
			displayedTrendingList() {
				return this.trendingList.slice(0, 5);
			},
			trimmedQuery() {
				return this.query.trim();
			},
			showSearchResults() {
				return Boolean(this.trimmedQuery);
			},
			hasDiscoveryContent() {
				return this.trendingList.length || this.categoryCards.length || this.searchHistory.length;
			}
		},
		data() {
			return {
				categoryCards: [],
				deleteHistoryActiveIcon,
				deleteHistoryIcon,
				discoverList: [],
				isLoading: false,
				lastSearchedKeyword: '',
				query: '',
				recentEditMode: false,
				resultList: [],
				searchHistory: [],
				searchLoading: false,
				searchRequestToken: 0,
				searchTimer: null,
				trendingList: []
			};
		},
		watch: {
			query() {
				this.scheduleSearch();
			}
		},
		onShow() {
			this.loadSearchHistory();
			this.loadSearchDiscovery();
		},
		onUnload() {
			this.clearSearchTimer();
		},
		methods: {
			applySearchDiscovery(payload) {
				this.trendingList = Array.isArray(payload?.trending_list) ? payload.trending_list.slice(0, 5) : [];
				this.categoryCards = Array.isArray(payload?.category_cards) ? payload.category_cards : [];
				this.discoverList = [];
			},
			loadSearchHistory() {
				const history = uni.getStorageSync(SEARCH_HISTORY_KEY);
				this.searchHistory = Array.isArray(history) ? history.filter(Boolean).slice(0, 8) : [];
			},
			persistSearchHistory() {
				uni.setStorageSync(SEARCH_HISTORY_KEY, this.searchHistory.slice(0, 8));
			},
			applySearchResults(payload, fallbackKeyword = '') {
				this.lastSearchedKeyword = payload?.keyword || fallbackKeyword;
				this.resultList = Array.isArray(payload?.results)
					? payload.results.map((item) => this.normalizeSearchResultItem(item))
					: [];
			},
			async loadSearchDiscovery() {
				const cachedPayload = peekSearchDiscoveryCache();
				if (cachedPayload) {
					this.applySearchDiscovery(cachedPayload);
					this.isLoading = false;
					return;
				}
				this.isLoading = true;
				this.trendingList = [];
				this.categoryCards = [];
				this.discoverList = [];
				try {
					const payload = await fetchSearchDiscovery();
					this.applySearchDiscovery(payload);
				} catch (error) {
				} finally {
					this.isLoading = false;
				}
			},
			clearSearchTimer() {
				if (!this.searchTimer) {
					return;
				}
				clearTimeout(this.searchTimer);
				this.searchTimer = null;
			},
			scheduleSearch() {
				const keyword = this.trimmedQuery;
				this.clearSearchTimer();
				if (!keyword) {
					this.resetSearchResults();
					return;
				}
				this.searchTimer = setTimeout(() => {
					this.loadSearchResults(keyword);
				}, 220);
			},
			async loadSearchResults(keyword) {
				const token = ++this.searchRequestToken;
				this.searchLoading = true;
				try {
					const payload = await fetchSearchResults(keyword);
					if (token !== this.searchRequestToken) {
						return;
					}
					this.applySearchResults(payload, keyword);
				} catch (error) {
					if (token !== this.searchRequestToken) {
						return;
					}
					this.applySearchResults({ results: [], keyword }, keyword);
				} finally {
					if (token === this.searchRequestToken) {
						this.searchLoading = false;
					}
				}
			},
			resetSearchResults() {
				this.searchRequestToken += 1;
				this.searchLoading = false;
				this.lastSearchedKeyword = '';
				this.resultList = [];
			},
			pushSearchHistory(keyword) {
				const value = (keyword || '').trim();
				if (!value) {
					return;
				}
				this.searchHistory = [value, ...this.searchHistory.filter((item) => item !== value)].slice(0, 8);
				this.persistSearchHistory();
			},
			submitQuery() {
				if (!this.trimmedQuery) {
					return;
				}
				this.pushSearchHistory(this.trimmedQuery);
				this.loadSearchResults(this.trimmedQuery);
			},
			handleRecentKeyword(keyword) {
				if (this.recentEditMode) {
					this.searchHistory = this.searchHistory.filter((item) => item !== keyword);
					this.persistSearchHistory();
					if (!this.searchHistory.length) {
						this.recentEditMode = false;
					}
					return;
				}
				this.query = keyword;
				this.pushSearchHistory(keyword);
			},
			handleTrendingSelect(item) {
				this.query = item?.title || '';
				this.pushSearchHistory(this.query);
			},
			handleCategorySelect(item) {
				this.query = item?.title || '';
				this.pushSearchHistory(this.query);
			},
			normalizeSearchResultItem(item) {
				const rawTags = Array.isArray(item?.category_tags) && item.category_tags.length
					? item.category_tags
					: [item?.badge, item?.category, item?.genre, item?.version].filter(Boolean);
				const metaItems = rawTags
					.filter(Boolean)
					.filter((value, index, list) => list.indexOf(value) === index)
					.slice(0, 2);
				return {
					...item,
					image: item?.image || item?.icon || item?.cover_url || item?.icon_url || '',
					metaItems,
					rating: item?.rating || '--'
				};
			},
			truncateTitle(value, maxLength = 10) {
				const text = String(value || '').trim();
				if (!text || text.length <= maxLength) {
					return text;
				}
				return `${text.slice(0, maxLength)}...`;
			},
			toggleRecentEdit() {
				if (!this.searchHistory.length) {
					return;
				}
				this.recentEditMode = !this.recentEditMode;
			},
			resolveGameId(target) {
				const candidate = typeof target === 'number' ? target : target?.game_id ?? target?.id ?? null;
				if (candidate === null || candidate === undefined || candidate === '') {
					return null;
				}
				const gameId = Number(candidate);
				return Number.isInteger(gameId) && gameId > 0 ? gameId : null;
			},
			openDetail(target = null) {
				const gameId = this.resolveGameId(target);
				this.pushSearchHistory(target?.title || this.trimmedQuery);
				const query = gameId ? `?id=${gameId}` : '';
				uni.navigateTo({ url: `/pages/game/detail${query}` });
			},
			goBack() {
				if (getCurrentPages().length > 1) {
					uni.navigateBack();
					return;
				}
				uni.switchTab({ url: '/pages/home/index' });
			}
		}
	};
</script>

<style lang="scss" scoped>
	.search-page {
		min-height: 100vh;
		background: var(--gk-page-bg);
		color: var(--gk-ink);
	}

	.search-topbar {
		position: sticky;
		top: 0;
		z-index: 30;
		display: flex;
		align-items: center;
		gap: 10rpx;
		padding: calc(20rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px))) 24rpx 18rpx;
		background: var(--gk-surface);
		border-bottom: 1rpx solid var(--gk-line);
		backdrop-filter: blur(12rpx);
	}

	.search-topbar__back {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 72rpx;
		height: 72rpx;
		border-radius: 999rpx;
		background: var(--gk-card-soft);
		flex-shrink: 0;
	}

	.search-topbar__icon {
		width: 22rpx;
		height: 22rpx;
		border-left: 4rpx solid var(--gk-ink);
		border-bottom: 4rpx solid var(--gk-ink);
		transform: rotate(45deg) translate(4rpx, -2rpx);
	}

	.search-topbar__field {
		position: relative;
		display: flex;
		align-items: center;
		flex: 1;
		min-width: 0;
	}

	.search-topbar__field-icon {
		position: absolute;
		left: 24rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		width: 28rpx;
		height: 28rpx;
	}

	.search-topbar__field-icon-circle {
		position: relative;
		width: 18rpx;
		height: 18rpx;
		border: 3rpx solid #98a39f;
		border-radius: 50%;
	}

	.search-topbar__field-icon-circle::after {
		content: '';
		position: absolute;
		right: -7rpx;
		bottom: -5rpx;
		width: 8rpx;
		height: 3rpx;
		border-radius: 999rpx;
		background: #98a39f;
		transform: rotate(45deg);
	}

	.search-topbar__input {
		width: 100%;
		height: 84rpx;
		padding: 0 78rpx 0 68rpx;
		border: 1rpx solid var(--gk-line-strong);
		border-radius: 30rpx;
		background: var(--gk-card-soft);
		font-size: 24rpx;
		font-weight: 600;
		color: var(--gk-ink);
	}

	.search-topbar__placeholder {
		color: var(--gk-muted-soft);
	}

	.search-topbar__clear {
		position: absolute;
		right: 22rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		width: 36rpx;
		height: 36rpx;
	}

	.search-topbar__clear-icon {
		position: relative;
		width: 20rpx;
		height: 20rpx;
	}

	.search-topbar__clear-icon::before,
	.search-topbar__clear-icon::after {
		content: '';
		position: absolute;
		top: 8rpx;
		left: 0;
		width: 20rpx;
		height: 3rpx;
		border-radius: 999rpx;
		background: #a4afab;
	}

	.search-topbar__clear-icon::before {
		transform: rotate(45deg);
	}

	.search-topbar__clear-icon::after {
		transform: rotate(-45deg);
	}

	.search-topbar__cancel {
		font-size: 24rpx;
		font-weight: 800;
		color: var(--gk-primary);
		flex-shrink: 0;
	}

	.search-scroll {
		min-height: calc(100vh - 128rpx - var(--gk-safe-top, env(safe-area-inset-top, 0px)));
	}

	.search-shell {
		padding: 12rpx 24rpx 88rpx;
	}

	.search-loading {
		display: flex;
		flex-direction: column;
		gap: 16rpx;
		padding-top: 12rpx;
	}

	.search-loading__panel,
	.search-loading__card {
		border-radius: 28rpx;
		background: linear-gradient(90deg, #eef3f1 0%, #f7fbfa 50%, #eef3f1 100%);
		background-size: 200% 100%;
		animation: searchSkeleton 1.2s ease-in-out infinite;
	}

	.search-loading__panel {
		height: 92rpx;
	}

	.search-loading__panel--short {
		width: 72%;
	}

	.search-loading__card {
		height: 142rpx;
	}

	@keyframes searchSkeleton {
		0% {
			background-position: 200% 0;
		}
		100% {
			background-position: -200% 0;
		}
	}

	.search-section {
		margin-top: 30rpx;
	}

	.search-section--trend {
		margin-top: 40rpx;
	}

	.search-section--results {
		margin-top: 18rpx;
	}

	.search-section__head,
	.search-section__trend-head {
		display: flex;
		align-items: center;
		justify-content: space-between;
		margin-bottom: 18rpx;
	}

	.search-section__label {
		font-size: 24rpx;
		font-weight: 900;
		color: var(--gk-ink);
	}

	.search-section__head--results {
		margin-bottom: 22rpx;
	}

	.search-section__action {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 40rpx;
		height: 40rpx;
		border-radius: 999rpx;
		transition: background-color 0.2s ease;
	}

	.search-section__action--active {
		background: rgba(var(--gk-primary-rgb), 0.08);
	}

	.search-section__action-icon {
		width: 28rpx;
		height: 28rpx;
	}

	.search-section__hint {
		display: block;
		margin-bottom: 12rpx;
		font-size: 16rpx;
		font-weight: 700;
		color: var(--gk-muted-soft);
	}

	.search-history {
		display: flex;
		flex-wrap: wrap;
		gap: 14rpx;
	}

	.search-history__chip {
		position: relative;
		padding: 14rpx 24rpx;
		border: 1rpx solid var(--gk-line-strong);
		border-radius: 999rpx;
		background: var(--gk-card-bg);
		box-shadow: 0 3rpx 8rpx rgba(18, 24, 22, 0.025);
		font-size: 20rpx;
		font-weight: 600;
		color: var(--gk-muted);
	}

	.search-history__chip--editing {
		padding-right: 50rpx;
		border-color: var(--gk-line-strong);
		background: var(--gk-card-soft);
	}

	.search-history__chip-delete {
		position: absolute;
		top: 50%;
		right: 14rpx;
		width: 18rpx;
		height: 18rpx;
		margin-top: -9rpx;
		border-radius: 50%;
		background: var(--gk-primary);
	}

	.search-history__chip-delete::before,
	.search-history__chip-delete::after {
		content: '';
		position: absolute;
		top: 8rpx;
		left: 4rpx;
		width: 10rpx;
		height: 2rpx;
		border-radius: 999rpx;
		background: var(--gk-card-bg);
	}

	.search-history__chip-delete::before {
		transform: rotate(45deg);
	}

	.search-history__chip-delete::after {
		transform: rotate(-45deg);
	}

	.search-history__empty {
		padding: 18rpx 0 2rpx;
		font-size: 18rpx;
		font-weight: 700;
		color: var(--gk-muted-soft);
	}

	.search-section__trend-left {
		display: flex;
		align-items: center;
		gap: 8rpx;
	}

	.search-section__trend-icon {
		position: relative;
		width: 20rpx;
		height: 28rpx;
		border-radius: 14rpx 14rpx 14rpx 0;
		background: linear-gradient(180deg, var(--gk-primary) 0%, var(--gk-primary-deep) 100%);
		transform: rotate(-45deg);
	}

	.search-section__trend-icon::after {
		content: '';
		position: absolute;
		top: 7rpx;
		left: 7rpx;
		width: 7rpx;
		height: 10rpx;
		border-radius: 10rpx 10rpx 10rpx 0;
		background: rgba(255, 255, 255, 0.72);
	}

	.search-section__title {
		font-size: 32rpx;
		font-weight: 900;
		letter-spacing: 0;
		color: var(--gk-ink);
	}

	.search-trending {
		border: 1rpx solid var(--gk-line-strong);
		border-radius: 30rpx;
		background: var(--gk-card-bg);
		box-shadow: 0 10rpx 22rpx rgba(17, 27, 25, 0.035);
		padding: 12rpx 18rpx;
	}

	.search-trending__item {
		display: flex;
		align-items: center;
		gap: 10rpx;
		padding: 16rpx 4rpx;
	}

	.search-trending__rank-wrap {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 36rpx;
		flex-shrink: 0;
	}

	.search-trending__item + .search-trending__item {
		border-top: 1rpx solid var(--gk-line);
	}

	.search-trending__rank {
		width: 36rpx;
		font-size: 28rpx;
		font-weight: 900;
		font-style: italic;
		text-align: center;
	}

	.search-trending__rank--primary {
		color: var(--gk-primary);
	}

	.search-trending__rank--gold {
		color: #97c6ff;
	}

	.search-trending__rank--orange {
		color: #ff8b45;
	}

	.search-trending__rank--plain {
		color: #a1aba8;
	}

	.search-trending__body {
		flex: 1;
		min-width: 0;
		display: flex;
		flex-direction: column;
		gap: 6rpx;
	}

	.search-trending__cover {
		width: 70rpx;
		height: 70rpx;
		border-radius: 20rpx;
		flex-shrink: 0;
		box-shadow: 0 8rpx 16rpx rgba(13, 24, 22, 0.08);
	}

	.search-trending__body-top {
		display: flex;
		align-items: center;
		gap: 8rpx;
		min-width: 0;
	}

	.search-trending__subline {
		display: flex;
		align-items: center;
		gap: 6rpx;
		min-width: 0;
	}

	.search-trending__name {
		display: block;
		font-size: 22rpx;
		font-weight: 800;
		color: var(--gk-ink);
		flex: 1;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.search-trending__genre {
		font-size: 16rpx;
		font-weight: 700;
		color: var(--gk-primary-deep);
		white-space: nowrap;
		flex-shrink: 0;
	}

	.search-trending__heat {
		font-size: 15rpx;
		font-weight: 800;
		color: var(--gk-muted-soft);
		letter-spacing: 0.6rpx;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.search-trending__subdot {
		font-size: 14rpx;
		color: var(--gk-muted-soft);
		flex-shrink: 0;
	}

	.search-trending__flag--up {
		font-size: 22rpx;
		font-weight: 900;
		color: #ff5a5a;
	}

	.search-trending__new {
		padding: 1rpx 5rpx;
		border-radius: 5rpx;
		background: #ffddb8;
		font-size: 10rpx;
		font-weight: 900;
		color: #2a1700;
		line-height: 1.2;
	}

	.search-trending__cta {
		display: flex;
		align-items: center;
		justify-content: center;
		min-width: 64rpx;
		height: 42rpx;
		padding: 0 12rpx;
		border-radius: 999rpx;
		background: rgba(var(--gk-primary-rgb), 0.1);
		font-size: 15rpx;
		font-weight: 800;
		color: var(--gk-download-deep);
		flex-shrink: 0;
	}

	.search-categories {
		display: grid;
		grid-template-columns: repeat(2, minmax(0, 1fr));
		gap: 14rpx;
		margin-top: 18rpx;
	}

	.search-category {
		position: relative;
		height: 184rpx;
		overflow: hidden;
		border-radius: 24rpx;
		box-shadow: 0 10rpx 22rpx rgba(16, 25, 23, 0.08);
	}

	.search-category__image {
		width: 100%;
		height: 100%;
	}

	.search-category__overlay {
		position: absolute;
		inset: 0;
		background: linear-gradient(180deg, rgba(12, 18, 17, 0.2) 0%, rgba(12, 18, 17, 0.52) 100%);
	}

	.search-category__overlay--fallback {
		background:
			radial-gradient(circle at 24% 18%, rgba(var(--gk-primary-rgb), 0.24) 0, transparent 30%),
			radial-gradient(circle at 78% 82%, rgba(255, 179, 79, 0.22) 0, transparent 34%),
			linear-gradient(135deg, var(--gk-primary-deep) 0%, var(--gk-primary) 48%, var(--gk-ink) 100%);
	}

	.search-category__title {
		position: absolute;
		inset: 0;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 24rpx;
		font-weight: 900;
		color: #ffffff;
		letter-spacing: 1rpx;
	}

	.search-discover {
		display: flex;
		flex-direction: column;
		gap: 16rpx;
		margin-top: 20rpx;
	}

	.search-discover__item {
		display: flex;
		align-items: center;
		gap: 14rpx;
		padding: 16rpx;
		border: 1rpx solid var(--gk-line-strong);
		border-radius: 28rpx;
		background: var(--gk-card-bg);
		box-shadow: 0 12rpx 26rpx rgba(17, 27, 25, 0.045);
	}

	.search-discover__media {
		position: relative;
		width: 88rpx;
		height: 88rpx;
		flex-shrink: 0;
	}

	.search-discover__image {
		width: 100%;
		height: 100%;
		border-radius: 22rpx;
	}

	.search-discover__body {
		flex: 1;
		min-width: 0;
		display: flex;
		flex-direction: column;
		gap: 10rpx;
	}

	.search-discover__name {
		display: block;
		font-size: 24rpx;
		font-weight: 900;
		color: var(--gk-ink);
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.search-discover__summary {
		display: -webkit-box;
		overflow: hidden;
		font-size: 17rpx;
		line-height: 1.5;
		color: var(--gk-muted);
		-webkit-box-orient: vertical;
		-webkit-line-clamp: 2;
	}

	.search-discover__meta {
		display: flex;
		align-items: center;
		flex-wrap: nowrap;
		gap: 6rpx;
		overflow: hidden;
	}

	.search-discover__meta-tag {
		padding: 4rpx 10rpx;
		border-radius: 999rpx;
		background: rgba(var(--gk-primary-rgb), 0.08);
		font-size: 15rpx;
		font-weight: 700;
		color: var(--gk-primary-deep);
		white-space: nowrap;
		flex-shrink: 0;
	}

	.search-discover__meta-star {
		font-size: 18rpx;
		color: #ffb555;
	}

	.search-discover__meta-score {
		font-size: 16rpx;
		font-weight: 900;
		color: var(--gk-muted);
	}

	.search-discover__meta-note {
		margin-left: 4rpx;
		font-size: 15rpx;
		font-weight: 700;
		color: var(--gk-muted-soft);
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.search-discover__action {
		display: flex;
		align-items: center;
		justify-content: center;
		align-self: center;
		min-width: 64rpx;
		height: 42rpx;
		padding: 0 12rpx;
		border-radius: 999rpx;
		background: linear-gradient(135deg, var(--gk-primary) 0%, var(--gk-primary-deep) 100%);
		font-size: 14rpx;
		font-weight: 900;
		color: #ffffff;
		flex-shrink: 0;
	}

	.search-discover__action--ghost {
		background: rgba(var(--gk-primary-rgb), 0.12);
		color: var(--gk-download-deep);
	}

	.search-results__count,
	.search-results__status {
		font-size: 18rpx;
		font-weight: 700;
		color: var(--gk-muted-soft);
	}

	.search-results {
		display: flex;
		flex-direction: column;
		gap: 14rpx;
	}

	.search-result-card {
		display: flex;
		align-items: center;
		gap: 18rpx;
		padding: 18rpx 20rpx;
		border: 1rpx solid var(--gk-line-strong);
		border-radius: 30rpx;
		background: var(--gk-card-bg);
		box-shadow: 0 12rpx 28rpx rgba(0, 107, 95, 0.05);
	}

	.search-result-card__image {
		width: 108rpx;
		height: 108rpx;
		flex-shrink: 0;
		align-self: center;
		border-radius: 24rpx;
		background: var(--gk-card-muted);
	}

	.search-result-card__body {
		flex: 1;
		min-width: 0;
		display: flex;
		flex-direction: column;
		justify-content: center;
		gap: 14rpx;
	}

	.search-result-card__title {
		display: block;
		overflow: hidden;
		font-size: 28rpx;
		font-weight: 800;
		line-height: 1.3;
		color: var(--gk-ink);
		white-space: nowrap;
		text-overflow: ellipsis;
	}

	.search-result-card__meta-row {
		display: flex;
		align-items: center;
		flex-wrap: nowrap;
		gap: 8rpx;
		overflow: hidden;
	}

	.search-result-card__meta-pill {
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

	.search-result-card__rating {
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

	.search-result-card__rating-icon {
		font-size: 18rpx;
	}

	.search-result-card__rating-text {
		font-size: 15rpx;
		font-weight: 900;
	}

	.search-result-card__download {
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

	.search-result-card__download-icon {
		font-size: 32rpx;
	}

	.search-empty {
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		padding: 80rpx 32rpx;
		border: 1rpx solid var(--gk-line-strong);
		border-radius: 32rpx;
		background: var(--gk-card-bg);
	}

	.search-empty__title {
		font-size: 28rpx;
		font-weight: 900;
		color: var(--gk-ink);
	}

	.search-empty__copy {
		margin-top: 12rpx;
		font-size: 18rpx;
		line-height: 1.6;
		text-align: center;
		color: var(--gk-muted-soft);
	}
</style>



