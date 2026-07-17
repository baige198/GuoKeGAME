<template>
	<view v-if="visible && notice" class="gk-remote-notice">
		<view class="gk-remote-notice__mask" @click="close"></view>
		<view class="gk-remote-notice__panel">
			<button class="gk-remote-notice__close" @click="close">
				<text class="gk-icon">close</text>
			</button>

			<image
				v-if="notice.image_url"
				class="gk-remote-notice__image"
				:src="notice.image_url"
				mode="aspectFill"
			/>

			<view class="gk-remote-notice__content">
				<text class="gk-remote-notice__eyebrow">{{ noticeEyebrow }}</text>
				<text class="gk-remote-notice__title">{{ displayText(notice.title, defaultTitle) }}</text>
				<text v-if="notice.summary" class="gk-remote-notice__summary">{{ displayText(notice.summary) }}</text>
				<button
					class="gk-remote-notice__button"
					@click="openTarget"
				>
					<text class="gk-remote-notice__button-text">{{ displayText(notice.button_text, defaultButtonText) }}</text>
					<text class="gk-icon gk-remote-notice__button-icon">arrow_forward</text>
				</button>
			</view>
		</view>
	</view>
</template>

<script>
	import { openExternalLink, sanitizeExternalUrl } from '../utils/link';
	import { normalizeMojibakeText } from '../utils/text';

	const NOTICE_EYEBROW = '\u679c\u58f3\u8fd0\u8425\u63d0\u793a';
	const DEFAULT_TITLE = '\u679c\u58f3\u516c\u544a';
	const DEFAULT_BUTTON_TEXT = '\u7acb\u5373\u67e5\u770b';

	export default {
		props: {
			notice: {
				type: Object,
				default: null
			},
			visible: {
				type: Boolean,
				default: false
			}
		},
		data() {
			return {
				noticeEyebrow: NOTICE_EYEBROW,
				defaultTitle: DEFAULT_TITLE,
				defaultButtonText: DEFAULT_BUTTON_TEXT
			};
		},
		methods: {
			displayText(value, fallback = '') {
				const normalized = normalizeMojibakeText(value);
				return String(normalized || fallback);
			},
			close() {
				this.$emit('close');
			},
			openTarget() {
				const targetUrl = sanitizeExternalUrl(this.notice?.target_url || '');
				if (!targetUrl) {
					this.close();
					return;
				}
				openExternalLink(targetUrl);
				this.close();
			}
		}
	};
</script>

<style lang="scss" scoped>
	.gk-remote-notice {
		position: fixed;
		inset: 0;
		z-index: 1200;
		display: flex;
		align-items: center;
		justify-content: center;
		padding: 48rpx;
	}

	.gk-remote-notice__mask {
		position: absolute;
		inset: 0;
		background: rgba(10, 22, 21, 0.48);
		backdrop-filter: blur(8rpx);
	}

	.gk-remote-notice__panel {
		position: relative;
		z-index: 1;
		width: 100%;
		max-width: 620rpx;
		overflow: hidden;
		border-radius: 36rpx;
		background: var(--gk-card-bg);
		box-shadow: 0 28rpx 72rpx rgba(10, 22, 21, 0.22);
	}

	.gk-remote-notice__close {
		position: absolute;
		top: 18rpx;
		right: 18rpx;
		z-index: 2;
		display: flex;
		align-items: center;
		justify-content: center;
		width: 56rpx;
		height: 56rpx;
		border-radius: 999rpx;
		background: rgba(10, 22, 21, 0.42);
		color: #ffffff;
	}

	.gk-remote-notice__image {
		width: 100%;
		height: 296rpx;
		background: var(--gk-card-muted);
	}

	.gk-remote-notice__content {
		display: flex;
		flex-direction: column;
		gap: 18rpx;
		padding: 30rpx 28rpx 30rpx;
	}

	.gk-remote-notice__eyebrow {
		font-size: 18rpx;
		font-weight: 800;
		letter-spacing: 1.2rpx;
		color: var(--gk-primary-deep);
	}

	.gk-remote-notice__title {
		font-size: 34rpx;
		font-weight: 900;
		line-height: 1.25;
		color: var(--gk-ink);
	}

	.gk-remote-notice__summary {
		font-size: 24rpx;
		line-height: 1.65;
		color: var(--gk-muted);
	}

	.gk-remote-notice__button {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		gap: 10rpx;
		min-height: 88rpx;
		margin-top: 4rpx;
		border-radius: 24rpx;
		background: linear-gradient(135deg, var(--gk-primary) 0%, var(--gk-primary-deep) 100%);
		box-shadow: 0 18rpx 36rpx rgba(var(--gk-primary-rgb), 0.22);
		color: #ffffff;
	}

	.gk-remote-notice__button-text {
		font-size: 28rpx;
		font-weight: 900;
	}

	.gk-remote-notice__button-icon {
		font-size: 24rpx;
	}
</style>
