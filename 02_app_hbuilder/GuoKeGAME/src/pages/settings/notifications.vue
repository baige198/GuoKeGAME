<template>
	<view class="message-page" :style="gkSafeAreaVars">
		<view class="message-topbar">
			<view class="message-topbar__back" @click="goBack">
				<image class="message-topbar__back-icon" :src="backIcon" mode="aspectFit" />
			</view>
			<text class="message-topbar__title">我要留言</text>
		</view>

		<scroll-view class="message-scroll" scroll-y>
			<view class="message-shell">
				<view class="message-hero">
					<view class="message-hero__glow"></view>
					<view class="message-hero__content">
						<text class="message-hero__eyebrow">GUOKEGAME</text>
						<text class="message-hero__title">把想玩的、想修的、想说的留给我们</text>
						<text class="message-hero__desc">留言会同步到后台留言管理，运营回复后也会在这里展示。</text>
					</view>
					<view class="message-hero__icon">
						<text class="gk-icon gk-icon--filled message-hero__icon-text">forum</text>
					</view>
				</view>

				<view class="message-topics">
					<view
						v-for="topic in quickTopics"
						:key="topic.title"
						class="message-topic"
						:class="{ 'message-topic--active': form.title === topic.title }"
						@click="selectTopic(topic)"
					>
						<text class="message-topic__title">{{ topic.title }}</text>
						<text class="message-topic__desc">{{ topic.desc }}</text>
					</view>
				</view>

				<view class="message-form-card">
					<view class="message-form-card__head">
						<text class="message-form-card__title">写一条留言</text>
						<text class="message-form-card__count">{{ contentLength }}/180</text>
					</view>
					<view class="message-field message-field--title">
						<input class="message-field__input" v-model="form.title" maxlength="24" placeholder="选择或填写留言类型" placeholder-class="message-field__placeholder" />
					</view>
					<view class="message-field message-field--textarea">
						<textarea class="message-field__textarea" v-model="form.content" maxlength="180" placeholder="例如：某个游戏链接失效、想补某个软件、或者希望新增什么功能" placeholder-class="message-field__placeholder" />
					</view>
					<view class="message-field message-field--author">
						<input class="message-field__input" v-model="form.author" maxlength="24" placeholder="昵称，可不填" placeholder-class="message-field__placeholder" />
					</view>
					<view class="message-submit" :class="{ 'message-submit--disabled': !canSubmit || submitting }" @tap="submitMessage" @click="submitMessage">
						<text class="message-submit__text">{{ submitting ? '提交中' : '提交留言' }}</text>
						<text class="gk-icon message-submit__icon">send</text>
					</view>
				</view>

				<view class="message-list-section">
					<view class="message-section-head">
						<text class="message-section-head__title">最近留言</text>
						<view class="message-section-head__refresh" @click="loadMessages(true)">
							<text class="gk-icon message-section-head__refresh-icon">refresh</text>
						</view>
					</view>

					<view v-if="loading && !messageItems.length" class="message-loading">
						<view v-for="index in 3" :key="index" class="message-loading__item"></view>
					</view>

					<view v-else-if="!messageItems.length" class="message-empty">
						<text class="gk-icon message-empty__icon">chat_bubble</text>
						<text class="message-empty__title">还没有留言</text>
						<text class="message-empty__desc">第一条建议就等你来写。</text>
					</view>

					<view v-else class="message-list">
						<view v-for="item in messageItems" :key="item.id" class="message-item">
							<view class="message-item__head">
								<view class="message-item__avatar">
									<text class="message-item__avatar-text">{{ avatarText(item.author) }}</text>
								</view>
								<view class="message-item__meta">
									<text class="message-item__title">{{ item.title }}</text>
									<text class="message-item__author">{{ item.author || '果壳玩家' }} · {{ shortTime(item.time) }}</text>
								</view>
							</view>
							<text class="message-item__content">{{ item.content }}</text>
							<view v-if="item.reply" class="message-item__reply">
								<text class="message-item__reply-label">{{ item.reply_author || '果壳运营' }}</text>
								<text class="message-item__reply-text">{{ item.reply }}</text>
							</view>
						</view>
					</view>

					<view v-if="messageTotal > messagePageSize" class="message-pager">
						<view class="message-pager__button" :class="{ 'message-pager__button--disabled': !messageHasPrev || loading }" @tap="changeMessagePage(-1)">
							<text class="gk-icon message-pager__icon">chevron_left</text>
							<text>上一页</text>
						</view>
						<text class="message-pager__text">{{ messagePage }}/{{ messageTotalPages }}</text>
						<view class="message-pager__button" :class="{ 'message-pager__button--disabled': !messageHasNext || loading }" @tap="changeMessagePage(1)">
							<text>下一页</text>
							<text class="gk-icon message-pager__icon">chevron_right</text>
						</view>
					</view>
				</view>
			</view>
		</scroll-view>
	</view>
</template>

<script>
	import backIcon from '../../img/profile-arrow-back.svg';
	import { fetchMessageBoard, submitMessageBoard } from '../../services/content';
	import { getAuthSession } from '../../utils/auth';

	const defaultTopics = [
		{ title: '资源求补', desc: '想要的游戏或软件' },
		{ title: '下载反馈', desc: '链接失效、安装异常' },
		{ title: '功能建议', desc: '体验优化和新功能' },
		{ title: '其他留言', desc: '和果壳说几句' }
	];

	export default {
		data() {
			return {
				backIcon,
				form: {
					title: '资源求补',
					content: '',
					author: ''
				},
				loading: false,
				messageItems: [],
				messagePage: 1,
				messagePageSize: 5,
				messageTotal: 0,
				messageTotalPages: 1,
				messageHasNext: false,
				messageHasPrev: false,
				quickTopics: defaultTopics.map((item) => ({ ...item })),
				submitting: false
			};
		},
		computed: {
			contentLength() {
				return String(this.form.content || '').length;
			},
			canSubmit() {
				return String(this.form.title || '').trim() && String(this.form.content || '').trim().length >= 4;
			}
		},
		onShow() {
			this.hydrateAuthor();
			this.loadMessages();
		},
		methods: {
			avatarText(author) {
				const text = String(author || '果').trim();
				return text.slice(0, 1).toUpperCase();
			},
			goBack() {
				if (getCurrentPages().length > 1) {
					uni.navigateBack();
					return;
				}
				uni.redirectTo({ url: '/pages/profile/index' });
			},
			hydrateAuthor() {
				if (this.form.author) {
					return;
				}
				const session = getAuthSession();
				const user = session?.user || {};
				const profile = user.profile || {};
				this.form.author = profile.display_name || user.username || '';
			},
			async loadMessages(force = false) {
				if (this.loading && !force) {
					return;
				}
				this.loading = true;
				try {
					const payload = await fetchMessageBoard({
						page: this.messagePage,
						pageSize: this.messagePageSize
					});
					this.messageItems = Array.isArray(payload?.items) ? payload.items : [];
					this.messagePage = Number(payload?.page || this.messagePage || 1);
					this.messagePageSize = Number(payload?.page_size || this.messagePageSize || 5);
					this.messageTotal = Number(payload?.total || this.messageItems.length || 0);
					this.messageTotalPages = Math.max(1, Number(payload?.total_pages || 1));
					this.messageHasNext = payload?.has_next === true;
					this.messageHasPrev = payload?.has_prev === true;
					this.quickTopics = Array.isArray(payload?.quick_topics) && payload.quick_topics.length
						? payload.quick_topics
						: defaultTopics.map((item) => ({ ...item }));
				} catch (error) {
					uni.showToast({ title: error?.message || '留言加载失败', icon: 'none' });
				} finally {
					this.loading = false;
				}
			},
			selectTopic(topic) {
				this.form.title = topic.title;
			},
			changeMessagePage(delta) {
				if (this.loading) {
					return;
				}
				const nextPage = this.messagePage + delta;
				if (nextPage < 1 || nextPage > this.messageTotalPages) {
					return;
				}
				this.messagePage = nextPage;
				this.loadMessages(true);
			},
			shortTime(value) {
				const text = String(value || '').trim();
				if (!text) {
					return '刚刚';
				}
				return text.replace(/^\d{4}-/, '').slice(0, 11);
			},
			async submitMessage() {
				if (this.submitting) {
					return;
				}
				if (!this.canSubmit) {
					uni.showToast({ title: '请填写至少 4 个字的留言内容', icon: 'none' });
					return;
				}
				this.submitting = true;
				uni.showLoading({ title: '提交中', mask: true });
				try {
					const payload = await submitMessageBoard({
						title: String(this.form.title || '').trim(),
						content: String(this.form.content || '').trim(),
						author: String(this.form.author || '').trim()
					});
					if (Array.isArray(payload?.items)) {
						this.messageItems = payload.items;
					} else if (payload?.created) {
						this.messageItems = [payload.created, ...this.messageItems].slice(0, 30);
					}
					this.form.content = '';
					this.messagePage = 1;
					await this.loadMessages(true);
					uni.hideLoading();
					uni.showToast({ title: payload?.detail || '留言已提交', icon: 'none' });
				} catch (error) {
					uni.hideLoading();
					uni.showToast({ title: error?.message || '留言提交失败', icon: 'none' });
				} finally {
					this.submitting = false;
				}
			}
		}
	};
</script>

<style lang="scss" scoped>
	.message-page {
		min-height: 100vh;
		background: var(--gk-page-bg);
		color: var(--gk-ink);
	}

	.message-topbar {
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
		border-bottom: 1rpx solid var(--gk-line);
		backdrop-filter: blur(22rpx);
	}

	.message-topbar__back {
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

	.message-topbar__back-icon {
		width: 34rpx;
		height: 34rpx;
	}

	.message-topbar__title {
		font-size: 32rpx;
		font-weight: 900;
		color: var(--gk-ink);
	}

	.message-scroll {
		min-height: 100vh;
	}

	.message-shell {
		padding: calc(144rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px))) 28rpx 58rpx;
	}

	.message-hero {
		position: relative;
		display: flex;
		align-items: center;
		gap: 24rpx;
		overflow: hidden;
		padding: 34rpx 30rpx;
		border: 1rpx solid var(--gk-line-strong);
		border-radius: 34rpx;
		background:
			linear-gradient(135deg, rgba(var(--gk-primary-rgb), 0.15) 0%, transparent 58%),
			var(--gk-card-bg);
		box-shadow: 0 20rpx 42rpx rgba(12, 36, 32, 0.06);
	}

	.message-hero__glow {
		position: absolute;
		right: -90rpx;
		top: -100rpx;
		width: 260rpx;
		height: 260rpx;
		border-radius: 50%;
		background: rgba(var(--gk-primary-rgb), 0.18);
		filter: blur(12rpx);
	}

	.message-hero__content {
		position: relative;
		z-index: 1;
		flex: 1;
		min-width: 0;
	}

	.message-hero__eyebrow {
		display: block;
		font-size: 18rpx;
		font-weight: 900;
		letter-spacing: 2rpx;
		color: var(--gk-primary-deep);
	}

	.message-hero__title {
		display: block;
		margin-top: 12rpx;
		font-size: 34rpx;
		font-weight: 900;
		line-height: 1.28;
		color: var(--gk-ink);
	}

	.message-hero__desc {
		display: block;
		margin-top: 14rpx;
		font-size: 22rpx;
		line-height: 1.68;
		color: var(--gk-muted);
	}

	.message-hero__icon {
		position: relative;
		z-index: 1;
		display: flex;
		align-items: center;
		justify-content: center;
		width: 112rpx;
		height: 112rpx;
		border-radius: 30rpx;
		background: rgba(var(--gk-primary-rgb), 0.14);
		color: var(--gk-primary-deep);
		flex-shrink: 0;
	}

	.message-hero__icon-text {
		font-size: 56rpx;
	}

	.message-topics {
		display: grid;
		grid-template-columns: repeat(2, minmax(0, 1fr));
		gap: 16rpx;
		margin-top: 22rpx;
	}

	.message-topic {
		padding: 22rpx;
		border: 1rpx solid var(--gk-line-strong);
		border-radius: 26rpx;
		background: var(--gk-card-bg);
	}

	.message-topic--active {
		border-color: rgba(var(--gk-primary-rgb), 0.42);
		background: rgba(var(--gk-primary-rgb), 0.1);
	}

	.message-topic__title {
		display: block;
		font-size: 24rpx;
		font-weight: 900;
		color: var(--gk-ink);
	}

	.message-topic__desc {
		display: block;
		margin-top: 8rpx;
		font-size: 19rpx;
		line-height: 1.45;
		color: var(--gk-muted);
	}

	.message-form-card,
	.message-item,
	.message-empty {
		border: 1rpx solid var(--gk-line-strong);
		border-radius: 30rpx;
		background: var(--gk-card-bg);
		box-shadow: 0 12rpx 28rpx rgba(12, 36, 32, 0.04);
	}

	.message-form-card {
		margin-top: 24rpx;
		padding: 28rpx;
	}

	.message-form-card__head,
	.message-section-head,
	.message-item__head {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 18rpx;
	}

	.message-form-card__title,
	.message-section-head__title {
		font-size: 28rpx;
		font-weight: 900;
		color: var(--gk-ink);
	}

	.message-form-card__count {
		font-size: 20rpx;
		font-weight: 800;
		color: var(--gk-muted-soft);
	}

	.message-field {
		margin-top: 18rpx;
		padding: 0 22rpx;
		border: 1rpx solid var(--gk-line);
		border-radius: 22rpx;
		background: var(--gk-card-soft);
	}

	.message-field--title,
	.message-field--author {
		height: 84rpx;
	}

	.message-field--textarea {
		padding-top: 18rpx;
		padding-bottom: 18rpx;
	}

	.message-field__input,
	.message-field__textarea {
		width: 100%;
		font-size: 26rpx;
		font-weight: 700;
		line-height: 1.55;
		color: var(--gk-ink);
	}

	.message-field__input {
		height: 84rpx;
	}

	.message-field__textarea {
		height: 172rpx;
	}

	.message-field__placeholder {
		color: var(--gk-muted-soft);
		font-weight: 500;
	}

	.message-submit {
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 10rpx;
		width: 100%;
		height: 88rpx;
		margin-top: 22rpx;
		border-radius: 999rpx;
		background: linear-gradient(135deg, var(--gk-primary) 0%, var(--gk-primary-deep) 100%);
		box-shadow: 0 16rpx 30rpx rgba(var(--gk-primary-rgb), 0.28);
		color: #ffffff;
	}

	.message-submit--disabled {
		opacity: 0.52;
	}

	.message-submit__text {
		font-size: 27rpx;
		font-weight: 900;
	}

	.message-submit__icon {
		font-size: 30rpx;
	}

	.message-list-section {
		margin-top: 30rpx;
	}

	.message-section-head {
		margin-bottom: 18rpx;
		padding: 0 8rpx;
	}

	.message-section-head__refresh {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 64rpx;
		height: 64rpx;
		border-radius: 999rpx;
		background: var(--gk-card-soft);
		color: var(--gk-primary-deep);
	}

	.message-section-head__refresh-icon {
		font-size: 30rpx;
	}

	.message-loading {
		display: grid;
		gap: 16rpx;
	}

	.message-loading__item {
		height: 156rpx;
		border-radius: 28rpx;
		background: linear-gradient(90deg, var(--gk-card-bg) 0%, var(--gk-card-soft) 50%, var(--gk-card-bg) 100%);
		background-size: 200% 100%;
		animation: messageSkeleton 1.2s ease-in-out infinite;
	}

	.message-empty {
		display: flex;
		flex-direction: column;
		align-items: center;
		padding: 46rpx 28rpx;
		text-align: center;
	}

	.message-empty__icon {
		font-size: 54rpx;
		color: var(--gk-primary-deep);
	}

	.message-empty__title {
		margin-top: 14rpx;
		font-size: 28rpx;
		font-weight: 900;
		color: var(--gk-ink);
	}

	.message-empty__desc {
		margin-top: 8rpx;
		font-size: 21rpx;
		color: var(--gk-muted);
	}

	.message-list {
		display: grid;
		gap: 16rpx;
	}

	.message-pager {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 18rpx;
		margin-top: 18rpx;
		padding: 8rpx 4rpx 0;
	}

	.message-pager__button {
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 4rpx;
		min-width: 150rpx;
		height: 64rpx;
		border-radius: 999rpx;
		background: rgba(var(--gk-primary-rgb), 0.1);
		color: var(--gk-primary-deep);
		font-size: 22rpx;
		font-weight: 900;
	}

	.message-pager__button--disabled {
		opacity: 0.38;
	}

	.message-pager__icon {
		font-size: 28rpx;
	}

	.message-pager__text {
		flex: 1;
		text-align: center;
		font-size: 21rpx;
		font-weight: 900;
		color: var(--gk-muted-soft);
	}

	.message-item {
		padding: 24rpx;
	}

	.message-item__head {
		justify-content: flex-start;
	}

	.message-item__avatar {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 72rpx;
		height: 72rpx;
		border-radius: 22rpx;
		background: rgba(var(--gk-primary-rgb), 0.14);
		color: var(--gk-primary-deep);
		flex-shrink: 0;
	}

	.message-item__avatar-text {
		font-size: 26rpx;
		font-weight: 900;
	}

	.message-item__meta {
		min-width: 0;
		flex: 1;
	}

	.message-item__title {
		display: block;
		overflow: hidden;
		font-size: 26rpx;
		font-weight: 900;
		color: var(--gk-ink);
		white-space: nowrap;
		text-overflow: ellipsis;
	}

	.message-item__author {
		display: block;
		margin-top: 6rpx;
		font-size: 19rpx;
		color: var(--gk-muted-soft);
	}

	.message-item__content {
		display: block;
		margin-top: 18rpx;
		font-size: 24rpx;
		line-height: 1.72;
		color: var(--gk-muted);
	}

	.message-item__reply {
		margin-top: 18rpx;
		padding: 18rpx 20rpx;
		border-radius: 22rpx;
		background: rgba(var(--gk-primary-rgb), 0.1);
	}

	.message-item__reply-label {
		display: block;
		font-size: 20rpx;
		font-weight: 900;
		color: var(--gk-primary-deep);
	}

	.message-item__reply-text {
		display: block;
		margin-top: 8rpx;
		font-size: 22rpx;
		line-height: 1.65;
		color: var(--gk-ink);
	}

	@keyframes messageSkeleton {
		0% {
			background-position: 100% 0;
		}
		100% {
			background-position: -100% 0;
		}
	}
</style>
