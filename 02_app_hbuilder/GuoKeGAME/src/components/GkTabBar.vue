<template>
	<view class="gk-tabbar">
		<view class="gk-tabbar__inner">
			<view
				v-for="item in items"
				:key="item.key"
				class="gk-tabbar__item"
				@click="switchPage(item)"
			>
				<view class="gk-tabbar__shell" :class="{ 'gk-tabbar__shell--active': current === item.key }">
					<text
						class="gk-icon gk-tabbar__icon"
						:class="{ 'gk-icon--filled': current === item.key }"
					>
						{{ item.icon }}
					</text>
					<text class="gk-tabbar__label">{{ item.label }}</text>
				</view>
			</view>
		</view>
	</view>
</template>

<script>
	import { navigateTabPage } from '../utils/tab-swipe';

	const items = [
		{ key: 'home', label: '\u9996\u9875', icon: 'home', url: '/pages/home/index' },
		{ key: 'rank', label: '\u6e38\u620f\u5206\u7c7b', icon: 'category', url: '/pages/rank/index' },
		{ key: 'library', label: '\u6211\u7684\u6e38\u620f', icon: 'sports_esports', url: '/pages/library/index' },
		{ key: 'profile', label: '\u4e2a\u4eba\u4e2d\u5fc3', icon: 'person', url: '/pages/profile/index' }
	];

	export default {
		name: 'GkTabBar',
		props: {
			current: {
				type: String,
				default: 'home'
			}
		},
		data() {
			return {
				items
			};
		},
		methods: {
			switchPage(item) {
				if (item.key === this.current) {
					return;
				}
				navigateTabPage(this.current, item.key, { animated: false });
			}
		}
	};
</script>

<style lang="scss" scoped>
	.gk-tabbar {
		position: fixed;
		left: 0;
		right: 0;
		bottom: 0;
		z-index: 50;
		backface-visibility: hidden;
	}

	.gk-tabbar__inner {
		display: grid;
		grid-template-columns: repeat(4, minmax(0, 1fr));
		align-items: end;
		gap: 8rpx;
		padding: 14rpx 14rpx calc(14rpx + var(--gk-safe-bottom, 0px));
		background: var(--gk-tabbar-bg);
		border-top: 1rpx solid var(--gk-tabbar-border);
		border-radius: 28rpx 28rpx 0 0;
		box-shadow: 0 -6rpx 18rpx rgba(0, 0, 0, 0.03);
		backdrop-filter: blur(24rpx);
	}

	.gk-tabbar__item {
		flex: 1;
		display: flex;
		align-items: center;
		justify-content: center;
		min-width: 0;
		padding: 0;
		border: 0;
		border-radius: 0;
		background: transparent;
		box-shadow: none;
		color: var(--gk-muted-soft);
	}

	.gk-tabbar__shell {
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		gap: 6rpx;
		width: 100%;
		min-height: 82rpx;
		padding: 10rpx 4rpx 8rpx;
		border-radius: 0;
		color: var(--gk-muted-soft);
		transition: transform 180ms ease, background 180ms ease, color 180ms ease, box-shadow 180ms ease;
	}

	.gk-tabbar__shell--active {
		min-height: 86rpx;
		padding: 12rpx 4rpx 10rpx;
		border-radius: 24rpx;
		background: linear-gradient(135deg, var(--gk-primary) 0%, var(--gk-primary-deep) 100%);
		box-shadow: 0 10rpx 20rpx rgba(var(--gk-primary-rgb), 0.18);
		transform: translateY(-4rpx);
		color: #ffffff;
	}

	.gk-tabbar__icon {
		font-size: 34rpx;
	}

	.gk-tabbar__label {
		font-size: 20rpx;
		font-weight: 700;
		line-height: 1.2;
		white-space: nowrap;
		color: inherit;
	}
</style>
