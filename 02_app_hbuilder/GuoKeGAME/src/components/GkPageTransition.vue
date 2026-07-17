<template>
	<view v-if="visible" class="gk-transition">
		<view class="gk-transition__panel">
			<view class="gk-transition__pulse"></view>
			<text class="gk-transition__brand">果壳游戏</text>
			<text class="gk-transition__text">{{ text }}</text>
			<view class="gk-transition__bars">
				<view v-for="index in 3" :key="index" class="gk-transition__bar"></view>
			</view>
		</view>
	</view>
</template>

<script>
	export default {
		name: 'GkPageTransition',
		props: {
			visible: {
				type: Boolean,
				default: false
			},
			text: {
				type: String,
				default: '正在准备内容...'
			}
		}
	};
</script>

<style lang="scss" scoped>
	.gk-transition {
		position: fixed;
		inset: 0;
		z-index: 999;
		display: flex;
		align-items: center;
		justify-content: center;
		padding: 48rpx;
		background:
			radial-gradient(circle at 18% 16%, rgba(var(--gk-primary-rgb), 0.16) 0, transparent 28%),
			radial-gradient(circle at 82% 18%, rgba(255, 187, 95, 0.18) 0, transparent 24%),
			linear-gradient(180deg, rgba(250, 253, 252, 0.98) 0%, rgba(244, 249, 247, 0.98) 100%);
		backdrop-filter: blur(18rpx);
	}

	.gk-transition__panel {
		width: 100%;
		max-width: 520rpx;
		padding: 40rpx 34rpx;
		border-radius: 34rpx;
		border: 1rpx solid var(--gk-line-strong);
		background: var(--gk-surface);
		box-shadow: 0 20rpx 46rpx rgba(12, 41, 37, 0.07);
		display: flex;
		flex-direction: column;
		align-items: center;
	}

	.gk-transition__pulse {
		width: 88rpx;
		height: 88rpx;
		border-radius: 28rpx;
		background: linear-gradient(135deg, var(--gk-primary) 0%, var(--gk-primary-deep) 100%);
		box-shadow: 0 16rpx 34rpx rgba(var(--gk-primary-rgb), 0.22);
		position: relative;
		overflow: hidden;
	}

	.gk-transition__pulse::after {
		content: '';
		position: absolute;
		inset: 0;
		background: linear-gradient(90deg, transparent 0%, rgba(255, 255, 255, 0.46) 50%, transparent 100%);
		transform: translateX(-100%);
		animation: gkTransitionSweep 1.4s ease-in-out infinite;
	}

	.gk-transition__brand {
		margin-top: 24rpx;
		font-size: 30rpx;
		font-weight: 900;
		color: var(--gk-ink);
		letter-spacing: 1rpx;
	}

	.gk-transition__text {
		margin-top: 10rpx;
		font-size: 20rpx;
		font-weight: 700;
		color: var(--gk-muted);
	}

	.gk-transition__bars {
		width: 100%;
		display: flex;
		flex-direction: column;
		gap: 12rpx;
		margin-top: 30rpx;
	}

	.gk-transition__bar {
		height: 20rpx;
		border-radius: 999rpx;
		background: linear-gradient(90deg, rgba(226, 240, 237, 0.96) 0%, rgba(242, 248, 246, 1) 50%, rgba(226, 240, 237, 0.96) 100%);
		background-size: 220% 100%;
		animation: gkTransitionPulse 1.25s ease-in-out infinite;
	}

	.gk-transition__bar:nth-child(2) {
		width: 82%;
	}

	.gk-transition__bar:nth-child(3) {
		width: 68%;
	}

	@keyframes gkTransitionSweep {
		0% { transform: translateX(-100%); }
		100% { transform: translateX(100%); }
	}

	@keyframes gkTransitionPulse {
		0% { background-position: 0 0; }
		100% { background-position: 220% 0; }
	}
</style>
