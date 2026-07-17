<template>
	<view v-if="visible && release" class="gk-client-update">
		<view class="gk-client-update__mask"></view>
		<view class="gk-client-update__panel">
			<view class="gk-client-update__hero">
				<view class="gk-client-update__hero-glow"></view>
				<view class="gk-client-update__icon-wrap">
					<text class="gk-icon gk-icon--filled gk-client-update__icon">system_update</text>
				</view>
				<view class="gk-client-update__version">
					<text class="gk-client-update__version-label">NEW VERSION</text>
					<text class="gk-client-update__version-value">{{ versionName }}</text>
				</view>
			</view>

			<view class="gk-client-update__content">
				<text class="gk-client-update__eyebrow">{{ forceUpdate ? '强制更新' : '版本更新' }}</text>
				<text class="gk-client-update__title">发现新版本 {{ versionName }}</text>
				<text class="gk-client-update__summary">{{ summaryText }}</text>

				<view class="gk-client-update__actions">
					<button
						v-if="!forceUpdate"
						class="gk-client-update__button gk-client-update__button--ghost"
						@click="close"
					>
						<text class="gk-client-update__button-text">稍后再说</text>
					</button>
					<button class="gk-client-update__button gk-client-update__button--primary" @click="download">
						<text class="gk-icon gk-icon--filled gk-client-update__button-icon">open_in_new</text>
						<text class="gk-client-update__button-text">{{ forceUpdate ? '立即更新' : '前往下载' }}</text>
					</button>
				</view>
			</view>
		</view>
	</view>
</template>

<script>
	import { openDownloadUrl } from '../utils/client-release';
	import { normalizeMojibakeText } from '../utils/text';

	export default {
		props: {
			release: {
				type: Object,
				default: null
			},
			visible: {
				type: Boolean,
				default: false
			}
		},
		computed: {
			forceUpdate() {
				return Boolean(this.release?.forceUpdate);
			},
			versionName() {
				return normalizeMojibakeText(this.release?.versionName || '');
			},
			summaryText() {
				const summary = normalizeMojibakeText(this.release?.summary || this.release?.releaseNotes || '');
				return summary || '新版本已经准备好，建议更新后继续使用。';
			}
		},
		methods: {
			close() {
				if (this.forceUpdate) {
					return;
				}
				this.$emit('close');
			},
			download() {
				const opened = openDownloadUrl(this.release?.downloadUrl || '');
				if (!opened) {
					uni.showToast({ title: '下载链接暂不可用', icon: 'none' });
					return;
				}
				this.$emit('download');
			}
		}
	};
</script>

<style lang="scss" scoped>
	.gk-client-update {
		position: fixed;
		inset: 0;
		z-index: 1600;
		display: flex;
		align-items: center;
		justify-content: center;
		padding: 44rpx;
	}

	.gk-client-update__mask {
		position: absolute;
		inset: 0;
		background: rgba(8, 20, 18, 0.54);
		backdrop-filter: blur(10rpx);
	}

	.gk-client-update__panel {
		position: relative;
		z-index: 1;
		width: 100%;
		max-width: 638rpx;
		overflow: hidden;
		border: 1rpx solid rgba(255, 255, 255, 0.72);
		border-radius: 38rpx;
		background: linear-gradient(180deg, #ffffff 0%, #f5fbfa 100%);
		box-shadow: 0 34rpx 86rpx rgba(8, 20, 18, 0.28);
	}

	.gk-client-update__hero {
		position: relative;
		overflow: hidden;
		display: flex;
		align-items: center;
		gap: 22rpx;
		padding: 34rpx 32rpx;
		background:
			linear-gradient(135deg, rgba(var(--gk-primary-rgb), 0.98) 0%, rgba(var(--gk-primary-deep-rgb), 0.96) 100%),
			var(--gk-primary);
	}

	.gk-client-update__hero-glow {
		position: absolute;
		right: -70rpx;
		top: -90rpx;
		width: 240rpx;
		height: 240rpx;
		border-radius: 999rpx;
		background: rgba(255, 255, 255, 0.2);
	}

	.gk-client-update__icon-wrap {
		position: relative;
		z-index: 1;
		display: flex;
		align-items: center;
		justify-content: center;
		width: 92rpx;
		height: 92rpx;
		border-radius: 28rpx;
		background: rgba(255, 255, 255, 0.18);
		box-shadow: inset 0 1rpx 0 rgba(255, 255, 255, 0.32);
	}

	.gk-client-update__icon {
		font-size: 48rpx;
		color: #ffffff;
	}

	.gk-client-update__version {
		position: relative;
		z-index: 1;
		display: flex;
		flex-direction: column;
		gap: 8rpx;
		min-width: 0;
	}

	.gk-client-update__version-label {
		font-size: 18rpx;
		font-weight: 900;
		letter-spacing: 1.8rpx;
		color: rgba(255, 255, 255, 0.72);
	}

	.gk-client-update__version-value {
		font-size: 42rpx;
		font-weight: 900;
		line-height: 1;
		color: #ffffff;
	}

	.gk-client-update__content {
		display: flex;
		flex-direction: column;
		gap: 18rpx;
		padding: 32rpx 30rpx 30rpx;
	}

	.gk-client-update__eyebrow {
		align-self: flex-start;
		padding: 8rpx 14rpx;
		border-radius: 999rpx;
		background: rgba(var(--gk-primary-rgb), 0.12);
		font-size: 18rpx;
		font-weight: 900;
		color: #009685;
	}

	.gk-client-update__title {
		font-size: 34rpx;
		font-weight: 900;
		line-height: 1.28;
		color: var(--gk-ink);
	}

	.gk-client-update__summary {
		white-space: pre-line;
		font-size: 24rpx;
		line-height: 1.62;
		color: var(--gk-muted);
	}

	.gk-client-update__actions {
		display: grid;
		grid-template-columns: repeat(2, minmax(0, 1fr));
		gap: 16rpx;
		margin-top: 10rpx;
	}

	.gk-client-update__button {
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 8rpx;
		min-height: 86rpx;
		border-radius: 24rpx;
	}

	.gk-client-update__button--ghost {
		background: var(--gk-card-soft);
		color: var(--gk-muted);
	}

	.gk-client-update__button--primary {
		background: linear-gradient(135deg, var(--gk-primary) 0%, var(--gk-primary-deep) 100%);
		box-shadow: 0 18rpx 34rpx rgba(var(--gk-primary-rgb), 0.2);
		color: #ffffff;
	}

	.gk-client-update__button:first-child:last-child,
	.gk-client-update__button--primary:last-child:nth-child(1) {
		grid-column: 1 / -1;
	}

	.gk-client-update__button-icon {
		font-size: 24rpx;
	}

	.gk-client-update__button-text {
		font-size: 26rpx;
		font-weight: 900;
	}
</style>
