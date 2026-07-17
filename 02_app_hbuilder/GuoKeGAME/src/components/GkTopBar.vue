<template>
	<view class="gk-topbar" :class="{ 'gk-topbar--overlay': overlay }">
		<view class="gk-topbar__side">
			<button v-if="back" class="gk-topbar__icon" @click="handleBack">
				<text class="gk-icon gk-topbar__icon-symbol">arrow_back</text>
			</button>
			<view v-else class="gk-topbar__brand-mark">
				<image class="gk-topbar__brand-image" :src="brandLogo" mode="aspectFit" />
			</view>
		</view>
		<view class="gk-topbar__center">
			<text class="gk-topbar__title">{{ title }}</text>
			<text v-if="subtitle" class="gk-topbar__subtitle">{{ subtitle }}</text>
		</view>
		<view class="gk-topbar__side gk-topbar__side--right">
			<button v-if="actionText" class="gk-topbar__action" @click="$emit('action')">
				<text class="gk-topbar__action-text">{{ actionText }}</text>
			</button>
		</view>
	</view>
</template>

<script>
	import brandLogo from '../img/guoke-topbar.png';

	export default {
		name: 'GkTopBar',
		props: {
			title: { type: String, default: '' },
			subtitle: { type: String, default: '' },
			actionText: { type: String, default: '' },
			back: { type: Boolean, default: false },
			overlay: { type: Boolean, default: false }
		},
		data() {
			return {
				brandLogo
			};
		},
		methods: {
			handleBack() {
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
	.gk-topbar {
		position: sticky;
		top: 0;
		z-index: 20;
		display: flex;
		align-items: center;
		padding: calc(24rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px))) 28rpx 18rpx;
		background: var(--gk-surface);
		backdrop-filter: blur(22rpx);
	}

	.gk-topbar--overlay {
		background: linear-gradient(180deg, rgba(255, 255, 255, 0.94), rgba(255, 255, 255, 0));
	}

	.gk-topbar__side {
		display: flex;
		align-items: center;
		width: 120rpx;
	}

	.gk-topbar__side--right {
		justify-content: flex-end;
	}

	.gk-topbar__brand-mark {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 70rpx;
		height: 70rpx;
		padding: 4rpx;
		overflow: hidden;
		border-radius: 20rpx;
		border: 2rpx solid rgba(var(--gk-primary-rgb), 0.14);
		background: var(--gk-card-bg);
		box-shadow: 0 6rpx 16rpx rgba(0, 107, 95, 0.05);
	}

	.gk-topbar__brand-image {
		width: 100%;
		height: 100%;
	}

	.gk-topbar__center {
		flex: 1;
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: 4rpx;
	}

	.gk-topbar__title {
		font-size: 32rpx;
		font-weight: 800;
		color: var(--gk-ink);
	}

	.gk-topbar__subtitle {
		font-size: 20rpx;
		color: var(--gk-muted);
	}

	.gk-topbar__icon,
	.gk-topbar__action {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		min-width: 72rpx;
		height: 72rpx;
		padding: 0 18rpx;
		border-radius: 999rpx;
		background: var(--gk-card-soft);
		border: 1rpx solid var(--gk-line);
		box-shadow: 0 10rpx 24rpx rgba(10, 39, 35, 0.05);
	}

	.gk-topbar__icon-symbol {
		font-size: 36rpx;
		color: var(--gk-primary-deep);
	}

	.gk-topbar__action-text {
		font-size: 24rpx;
		font-weight: 800;
		color: var(--gk-primary-deep);
	}
</style>

