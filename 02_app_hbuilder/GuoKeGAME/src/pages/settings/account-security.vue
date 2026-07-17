<template>
	<view class="setting-page" :style="gkSafeAreaVars">
		<view class="setting-topbar">
			<view class="setting-topbar__back" @click="goBack">
				<image class="setting-topbar__back-icon" :src="backIcon" mode="aspectFit" />
			</view>
			<text class="setting-topbar__title">账号与安全</text>
		</view>

		<scroll-view class="setting-scroll" scroll-y>
			<view class="setting-shell">
				<view class="security-overview">
					<view class="security-overview__main">
						<view class="security-overview__copy">
							<text class="security-overview__eyebrow">当前状态</text>
							<text class="security-overview__title">基础安全等级</text>
							<text class="security-overview__desc">建议定期更新密码并关注账号安全状态，保持账号更稳妥。</text>
						</view>
						<view class="security-score">
							<view class="security-score__ring" :style="ringStyle"></view>
							<view class="security-score__inner">
								<text class="security-score__value">{{ securityScore }}%</text>
							</view>
						</view>
					</view>

				<view class="security-overview__side">
					<view class="security-overview__badge">
						<image class="security-overview__badge-icon" :src="verifiedIcon" mode="aspectFit" />
					</view>
					<text class="security-overview__side-desc">{{ verifiedDesc }}</text>
				</view>
				</view>

				<view class="security-list">
				<view v-for="item in securityItems" :key="item.title" class="security-item" @click="handleSecurityAction(item)">
						<view class="security-item__left">
							<view class="security-item__icon-wrap" :class="[`security-item__icon-wrap--${item.tone}`]">
								<image class="security-item__icon" :src="item.icon" mode="aspectFit" />
							</view>
							<view class="security-item__copy">
								<text class="security-item__title">{{ item.title }}</text>
								<text class="security-item__desc">{{ item.desc }}</text>
							</view>
						</view>
						<image class="security-item__arrow" :src="chevronIcon" mode="aspectFit" />
					</view>
				</view>

				<view class="security-tip">
					<view class="security-tip__head">
						<image class="security-tip__icon" :src="shieldIcon" mode="aspectFit" />
						<text class="security-tip__title">安全提示</text>
					</view>
					<text class="security-tip__text">果壳 GAME 不会通过私信索要验证码、支付密码或网盘登录凭证，请谨慎识别异常链接。</text>
				</view>
			</view>
		</scroll-view>
	</view>
</template>

<script>
	import authLockIcon from '../../img/auth-lock.svg';
	import authPersonIcon from '../../img/auth-person.svg';
	import backIcon from '../../img/profile-arrow-back.svg';
	import chevronIcon from '../../img/profile-chevron-right.svg';
	import { deleteAccount, fetchSecurityProfile } from '../../services/auth';
	import shieldIcon from '../../img/profile-shield.svg';
	import verifiedIcon from '../../img/profile-check-circle.svg';
	import userRemoveIcon from '../../img/settings-user-remove.svg';

	export default {
		data() {
			const securityScore = 75;
			return {
				backIcon,
				chevronIcon,
				securityItems: [
					{ title: '账号名', desc: '当前登录账号', icon: authPersonIcon, tone: 'blue', action: '' },
					{ title: '修改密码', desc: '定期更换密码会更安全', icon: authLockIcon, tone: 'amber', action: 'change-password' },
					{ title: '账号注销', desc: '注销后账号资料将不可恢复', icon: userRemoveIcon, tone: 'rose', action: '' }
				],
				securityScore,
				verifiedDesc: '当前已完成',
				shieldIcon,
				verifiedIcon
			};
		},
		onShow() {
			this.loadSecurityProfile();
		},
		computed: {
			ringStyle() {
				return {
					background: `conic-gradient(var(--gk-primary) 0deg, var(--gk-primary) ${this.securityScore * 3.6}deg, var(--gk-card-muted) ${this.securityScore * 3.6}deg, var(--gk-card-muted) 360deg)`
				};
			}
		},
		methods: {
			async loadSecurityProfile() {
				try {
					const payload = await fetchSecurityProfile();
					this.securityScore = Number(payload?.security_score) || 0;
					this.verifiedDesc = payload?.verified ? '当前已完成' : '建议完善信息';
					this.securityItems = [
						{ title: '账号名', desc: payload?.username || '当前登录账号', icon: authPersonIcon, tone: 'blue', action: '' },
						{ title: '修改密码', desc: '定期更换密码会更安全', icon: authLockIcon, tone: 'amber', action: 'change-password' },
						{ title: '账号注销', desc: '注销后账号资料将不可恢复', icon: userRemoveIcon, tone: 'rose', action: 'delete-account' }
					];
				} catch (error) {}
			},
			handleSecurityAction(item) {
				if (!item || !item.action) {
					return;
				}
				if (item.action === 'change-password') {
					uni.navigateTo({ url: '/pages/settings/change-password' });
					return;
				}
				if (item.action === 'delete-account') {
					this.confirmDeleteAccount();
					return;
				}
			},
			confirmDeleteAccount() {
				uni.showModal({
					title: '确认注销账号',
					content: '注销后你的账号资料、收藏和游戏库将无法恢复，是否继续？',
					confirmColor: '#d14646',
					success: async (result) => {
						if (!result.confirm) {
							return;
						}
						try {
							const payload = await deleteAccount();
							uni.showToast({ title: payload?.detail || '账号已注销', icon: 'none' });
							uni.removeStorageSync('gk-auth-session');
							setTimeout(() => {
								uni.reLaunch({ url: '/pages/auth/login' });
							}, 500);
						} catch (error) {
							uni.showToast({ title: error?.message || '账号注销失败', icon: 'none' });
						}
					}
				});
			},
			goBack() {
				if (getCurrentPages().length > 1) {
					uni.navigateBack();
					return;
				}
				uni.redirectTo({ url: '/pages/profile/index' });
			}
		}
	};
</script>

<style lang="scss" scoped>
	.setting-page {
		min-height: 100vh;
		background: var(--gk-page-bg);
		color: var(--gk-ink);
	}

	.setting-topbar {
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
		backdrop-filter: blur(22rpx);
		border-bottom: 1rpx solid var(--gk-line);
	}

	.setting-topbar__back {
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

	.setting-topbar__back-icon {
		width: 34rpx;
		height: 34rpx;
	}

	.setting-topbar__title {
		font-size: 32rpx;
		font-weight: 800;
		color: var(--gk-ink);
	}

	.setting-scroll {
		min-height: 100vh;
	}

	.setting-shell {
		padding: calc(148rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px))) 28rpx 56rpx;
	}

	.security-overview {
		display: grid;
		grid-template-columns: 2fr 1fr;
		gap: 16rpx;
		margin-bottom: 28rpx;
	}

	.security-overview__main,
	.security-overview__side {
		border-radius: 30rpx;
	}

	.security-overview__main {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 18rpx;
		padding: 28rpx 26rpx;
		border: 1rpx solid var(--gk-line-strong);
		background: var(--gk-card-bg);
	}

	.security-overview__copy {
		flex: 1;
		min-width: 0;
	}

	.security-overview__eyebrow {
		display: block;
		font-size: 18rpx;
		font-weight: 800;
		letter-spacing: 1.8rpx;
		color: var(--gk-primary-deep);
	}

	.security-overview__title {
		display: block;
		margin-top: 10rpx;
		font-size: 34rpx;
		font-weight: 900;
		color: var(--gk-ink);
	}

	.security-overview__desc {
		display: block;
		margin-top: 10rpx;
		font-size: 20rpx;
		line-height: 1.65;
		color: var(--gk-muted);
	}

	.security-score {
		position: relative;
		width: 128rpx;
		height: 128rpx;
		flex-shrink: 0;
	}

	.security-score__ring {
		position: absolute;
		inset: 0;
		border-radius: 50%;
	}

	.security-score__ring::after {
		content: '';
		position: absolute;
		inset: 12rpx;
		border-radius: 50%;
		background: var(--gk-card-bg);
	}

	.security-score__inner {
		position: absolute;
		inset: 0;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.security-score__value {
		position: relative;
		z-index: 1;
		font-size: 24rpx;
		font-weight: 900;
		color: var(--gk-ink);
	}

	.security-overview__side {
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		padding: 24rpx 16rpx;
		background: rgba(var(--gk-primary-rgb), 0.08);
		border: 1rpx solid rgba(var(--gk-primary-rgb), 0.12);
		text-align: center;
	}

	.security-overview__badge {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 72rpx;
		height: 72rpx;
		border-radius: 999rpx;
		background: rgba(var(--gk-primary-rgb), 0.12);
	}

	.security-overview__badge-icon {
		width: 34rpx;
		height: 34rpx;
	}

	.security-overview__side-title {
		display: none;
	}

	.security-overview__side-desc {
		margin-top: 16rpx;
		font-size: 18rpx;
		color: var(--gk-primary-deep);
	}

	.security-list {
		border: 1rpx solid var(--gk-line-strong);
		border-radius: 30rpx;
		background: var(--gk-card-bg);
		overflow: hidden;
	}

	.security-item {
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 24rpx;
	}

	.security-item + .security-item {
		border-top: 1rpx solid var(--gk-line);
	}

	.security-item__left {
		display: flex;
		align-items: center;
		gap: 18rpx;
		min-width: 0;
		flex: 1;
	}

	.security-item__icon-wrap {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 84rpx;
		height: 84rpx;
		border-radius: 24rpx;
		flex-shrink: 0;
	}

	.security-item__icon-wrap--blue {
		background: rgba(59, 130, 246, 0.14);
	}

	.security-item__icon-wrap--mint {
		background: rgba(var(--gk-primary-rgb), 0.12);
	}

	.security-item__icon-wrap--amber {
		background: rgba(255, 179, 79, 0.16);
	}

	.security-item__icon-wrap--rose {
		background: rgba(255, 75, 75, 0.12);
	}

	.security-item__icon {
		width: 36rpx;
		height: 36rpx;
	}

	.security-item__copy {
		min-width: 0;
	}

	.security-item__title {
		display: block;
		font-size: 26rpx;
		font-weight: 800;
		color: var(--gk-ink);
	}

	.security-item__desc {
		display: block;
		margin-top: 8rpx;
		font-size: 20rpx;
		line-height: 1.55;
		color: var(--gk-muted);
	}

	.security-item__arrow {
		width: 26rpx;
		height: 26rpx;
		opacity: 0.55;
	}

	.security-tip {
		position: relative;
		overflow: hidden;
		margin-top: 28rpx;
		padding: 28rpx;
		border: 1rpx solid var(--gk-line-strong);
		border-radius: 30rpx;
		background:
			linear-gradient(135deg, rgba(var(--gk-primary-rgb), 0.1) 0%, transparent 62%),
			var(--gk-card-bg);
	}

	.security-tip::after {
		content: '';
		position: absolute;
		right: -28rpx;
		bottom: -28rpx;
		width: 200rpx;
		height: 200rpx;
		border-radius: 50%;
		background: rgba(var(--gk-primary-rgb), 0.12);
		filter: blur(8rpx);
	}

	.security-tip__head {
		position: relative;
		z-index: 1;
		display: flex;
		align-items: center;
	}

	.security-tip__head {
		gap: 10rpx;
	}

	.security-tip__icon {
		width: 28rpx;
		height: 28rpx;
	}

	.security-tip__title {
		font-size: 28rpx;
		font-weight: 800;
		color: var(--gk-ink);
	}

	.security-tip__text {
		position: relative;
		z-index: 1;
		display: block;
		margin-top: 16rpx;
		max-width: 88%;
		font-size: 20rpx;
		line-height: 1.72;
		color: var(--gk-muted);
	}

</style>



