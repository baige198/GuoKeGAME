<template>
	<view class="login-page" :style="gkSafeAreaVars">
		<view class="login-bg login-bg--triangle"></view>
		<view class="login-bg login-bg--circle"></view>
		<view class="login-bg login-bg--cross"></view>
		<view class="login-bg login-bg--square"></view>
		<view class="login-bg login-bg--pad">
			<image class="login-bg__logo" :src="guokeLogo" mode="aspectFit" />
		</view>

		<view class="login-shell">
			<view class="login-brand">
				<view class="login-brand__badge">
					<view class="login-brand__glow"></view>
					<image class="login-brand__logo" :src="authGamepadIcon" mode="aspectFit" />
				</view>
				<text class="login-brand__title">欢迎回来</text>
				<text class="login-brand__subtitle">
					请登录您的 <text class="login-brand__highlight">Guoke GAME</text> 账号
				</text>
			</view>

			<view class="login-form">
				<view class="login-field">
					<text class="login-field__label">账号</text>
					<view class="login-field__control">
						<image class="login-field__icon" :src="authPersonIcon" mode="aspectFit" />
						<input
							v-model="account"
							class="login-field__input"
							placeholder="请输入用户名或邮箱"
							placeholder-class="login-field__placeholder"
							:disabled="submitting"
						/>
					</view>
				</view>

				<view class="login-field">
					<text class="login-field__label">密码</text>
					<view class="login-field__control">
						<image class="login-field__icon" :src="authLockIcon" mode="aspectFit" />
						<input
							v-model="password"
							class="login-field__input login-field__input--password"
							:password="passwordHidden"
							placeholder="请输入您的密码"
							placeholder-class="login-field__placeholder"
							:disabled="submitting"
						/>
						<view class="login-field__toggle" @click="togglePassword">
							<image
								class="login-field__toggle-eye"
								:src="passwordHidden ? authVisibilityIcon : authVisibilityOffIcon"
								mode="aspectFit"
							/>
						</view>
					</view>
				</view>

				<view class="login-options">
					<view class="login-remember" @click="toggleRemember">
						<view class="login-remember__box" :class="{ 'login-remember__box--checked': remember }">
							<view v-if="remember" class="login-remember__tick"></view>
						</view>
						<text class="login-remember__text">记住登录状态</text>
					</view>
					<view class="login-options__link">忘记密码？</view>
				</view>

				<button
					class="login-submit"
					:class="{ 'login-submit--loading': submitting }"
					:disabled="submitting"
					@click="submitLogin"
				>
					<text>{{ submitting ? '正在登录...' : '立即登录' }}</text>
				</button>

				<view class="login-register">
					<text class="login-register__text">还没有账号？</text>
					<view class="login-register__link" @click="goRegister">立即注册</view>
				</view>
			</view>

			<view class="login-agreement">
				<text class="login-agreement__text">
					登录即代表您同意 <text class="login-agreement__link">服务协议</text> 和
					<text class="login-agreement__link">隐私政策</text>
				</text>
			</view>
		</view>
	</view>
</template>

<script>
	import authGamepadIcon from '../../img/auth-gamepad.svg';
	import authLockIcon from '../../img/auth-lock.svg';
	import authPersonIcon from '../../img/auth-person.svg';
	import authVisibilityIcon from '../../img/auth-visibility.svg';
	import authVisibilityOffIcon from '../../img/auth-visibility-off.svg';
	import guokeLogo from '../../img/guoke.png';
	import { login, preloadCurrentUser } from '../../services/auth';
	import { preloadLatestClientRelease } from '../../services/client';
	import { preloadFirstScreenContent } from '../../services/content';
	import { buildAuthSession, saveAuthSession } from '../../utils/auth';

	export default {
		data() {
			return {
				account: '',
				authGamepadIcon,
				authLockIcon,
				authPersonIcon,
				authVisibilityIcon,
				authVisibilityOffIcon,
				guokeLogo,
				password: '',
				passwordHidden: true,
				remember: true,
				submitting: false
			};
		},
		onLoad() {
			this.prewarmLoginRuntime();
		},
		methods: {
			prewarmLoginRuntime() {
				setTimeout(() => {
					preloadLatestClientRelease({ force: false }).catch(() => {});
					preloadFirstScreenContent({ force: false }).catch(() => {});
				}, 120);
			},
			goRegister() {
				if (!this.submitting) {
					uni.navigateTo({ url: '/pages/auth/register' });
				}
			},
			toggleRemember() {
				if (!this.submitting) {
					this.remember = !this.remember;
				}
			},
			async submitLogin() {
				const account = this.account.trim();
				const password = this.password.trim();
				if (!account || !password) {
					uni.showToast({
						title: '请输入账号和密码',
						icon: 'none'
					});
					return;
				}

				if (this.submitting) {
					return;
				}

				this.submitting = true;
				uni.showLoading({
					title: '登录中...',
					mask: true
				});
				try {
					const payload = await login({ account, password });
					saveAuthSession(buildAuthSession(payload, this.remember));
					preloadCurrentUser({ force: true }).catch(() => {});
					preloadFirstScreenContent({ force: false }).catch(() => {});
					uni.hideLoading();
					uni.switchTab({ url: '/pages/home/index' });
				} catch (error) {
					uni.hideLoading();
					this.submitting = false;
					uni.showToast({
						title: error.message || '登录失败，请稍后重试',
						icon: 'none'
					});
				}
			},
			togglePassword() {
				if (!this.submitting) {
					this.passwordHidden = !this.passwordHidden;
				}
			}
		}
	};
</script>

<style lang="scss" scoped>
	.login-page {
		position: relative;
		min-height: 100vh;
		overflow: hidden;
		background:
			linear-gradient(to right, rgba(var(--gk-primary-rgb), 0.05) 1px, transparent 1px),
			linear-gradient(to bottom, rgba(var(--gk-primary-rgb), 0.05) 1px, transparent 1px),
			var(--gk-page-bg);
		background-size: 40rpx 40rpx, 40rpx 40rpx, auto;
	}

	.login-bg {
		position: absolute;
		opacity: 0.16;
		pointer-events: none;
	}

	.login-bg--triangle {
		top: 11%;
		left: 10%;
		width: 50rpx;
		height: 50rpx;
		border-left: 25rpx solid transparent;
		border-right: 25rpx solid transparent;
		border-bottom: 44rpx solid rgba(var(--gk-primary-rgb), 0.8);
		transform: rotate(8deg);
	}

	.login-bg--circle {
		top: 18%;
		right: 13%;
		width: 36rpx;
		height: 36rpx;
		border-radius: 50%;
		background: rgba(116, 170, 255, 0.9);
	}

	.login-bg--cross {
		left: 12%;
		bottom: 25%;
		width: 48rpx;
		height: 48rpx;
	}

	.login-bg--cross::before,
	.login-bg--cross::after {
		content: '';
		position: absolute;
		top: 22rpx;
		left: 0;
		width: 48rpx;
		height: 6rpx;
		border-radius: 999rpx;
		background: rgba(159, 106, 255, 0.9);
	}

	.login-bg--cross::before {
		transform: rotate(45deg);
	}

	.login-bg--cross::after {
		transform: rotate(-45deg);
	}

	.login-bg--square {
		right: 10%;
		bottom: 14%;
		width: 42rpx;
		height: 42rpx;
		background: rgba(255, 176, 66, 0.9);
		border-radius: 10rpx;
	}

	.login-bg--pad {
		top: 45%;
		right: 2%;
		width: 120rpx;
		height: 120rpx;
		opacity: 0.1;
	}

	.login-bg__logo {
		width: 100%;
		height: 100%;
		filter: saturate(0) brightness(1.4);
	}

	.login-shell {
		position: relative;
		z-index: 1;
		display: flex;
		flex-direction: column;
		min-height: 100vh;
		padding: calc(88rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px))) 64rpx 52rpx;
	}

	.login-brand {
		margin-top: auto;
		text-align: center;
	}

	.login-brand__badge {
		position: relative;
		display: inline-flex;
		align-items: center;
		justify-content: center;
		width: 176rpx;
		height: 176rpx;
		margin-bottom: 46rpx;
		border-radius: 38rpx;
		background: rgba(var(--gk-primary-rgb), 0.06);
	}

	.login-brand__glow {
		position: absolute;
		inset: 20rpx;
		border-radius: 999rpx;
		background: rgba(var(--gk-primary-rgb), 0.24);
		filter: blur(34rpx);
	}

	.login-brand__logo {
		position: relative;
		z-index: 1;
		width: 98rpx;
		height: 98rpx;
	}

	.login-brand__title {
		display: block;
		font-size: 58rpx;
		font-weight: 800;
		letter-spacing: 0;
		color: var(--gk-ink);
	}

	.login-brand__subtitle {
		display: block;
		margin-top: 14rpx;
		font-size: 26rpx;
		font-weight: 600;
		line-height: 1.6;
		color: var(--gk-muted);
	}

	.login-brand__highlight {
		color: var(--gk-primary);
		font-weight: 800;
	}

	.login-form {
		margin-top: 64rpx;
	}

	.login-field + .login-field {
		margin-top: 26rpx;
	}

	.login-field__label {
		display: block;
		margin-bottom: 12rpx;
		padding-left: 8rpx;
		font-size: 20rpx;
		font-weight: 800;
		letter-spacing: 0;
		color: var(--gk-ink);
	}

	.login-field__control {
		position: relative;
	}

	.login-field__icon {
		position: absolute;
		top: 50%;
		left: 28rpx;
		width: 28rpx;
		height: 28rpx;
		transform: translateY(-50%);
	}

	.login-field__input {
		width: 100%;
		height: 94rpx;
		padding: 0 30rpx 0 90rpx;
		border: 1rpx solid var(--gk-line-strong);
		border-radius: 22rpx;
		background: var(--gk-surface);
		box-shadow: 0 10rpx 26rpx rgba(16, 33, 29, 0.05);
		font-size: 24rpx;
		font-weight: 500;
		color: var(--gk-ink);
	}

	.login-field__input--password {
		padding-right: 88rpx;
	}

	.login-field__placeholder {
		color: var(--gk-muted-soft);
		font-weight: 500;
	}

	.login-field__toggle {
		position: absolute;
		top: 50%;
		right: 24rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		width: 44rpx;
		height: 44rpx;
		transform: translateY(-50%);
	}

	.login-field__toggle-eye {
		width: 28rpx;
		height: 28rpx;
	}

	.login-options {
		display: flex;
		align-items: center;
		justify-content: space-between;
		margin-top: 24rpx;
		padding: 0 6rpx;
	}

	.login-remember {
		display: flex;
		align-items: center;
		gap: 12rpx;
	}

	.login-remember__box {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 32rpx;
		height: 32rpx;
		border: 2rpx solid var(--gk-line-strong);
		border-radius: 10rpx;
		background: var(--gk-card-bg);
	}

	.login-remember__box--checked {
		border-color: var(--gk-primary);
		background: var(--gk-primary);
	}

	.login-remember__tick {
		width: 14rpx;
		height: 8rpx;
		border-left: 3rpx solid #ffffff;
		border-bottom: 3rpx solid #ffffff;
		transform: rotate(-45deg) translate(2rpx, -1rpx);
	}

	.login-remember__text,
	.login-options__link {
		font-size: 20rpx;
		font-weight: 600;
		color: var(--gk-muted);
	}

	.login-options__link {
		color: var(--gk-primary);
		font-weight: 800;
		text-align: right;
	}

	.login-submit {
		display: flex;
		align-items: center;
		justify-content: center;
		position: relative;
		width: 100%;
		height: 96rpx;
		margin-top: 30rpx;
		border-radius: 22rpx;
		background: linear-gradient(90deg, var(--gk-primary) 0%, var(--gk-primary-deep) 100%);
		box-shadow: 0 18rpx 34rpx rgba(var(--gk-primary-rgb), 0.28);
		font-size: 28rpx;
		font-weight: 800;
		line-height: 1;
		text-align: center;
		color: #ffffff;
	}

	.login-submit--loading {
		opacity: 0.82;
	}

	.login-register {
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 8rpx;
		margin-top: 28rpx;
	}

	.login-register__text,
	.login-register__link {
		font-size: 24rpx;
		font-weight: 600;
		color: var(--gk-muted);
	}

	.login-register__link {
		color: var(--gk-primary);
		font-weight: 800;
	}

	.login-agreement {
		margin-top: auto;
		padding: 42rpx 18rpx 0;
		text-align: center;
	}

	.login-agreement__text {
		font-size: 18rpx;
		font-weight: 600;
		line-height: 1.7;
		color: rgba(107, 122, 118, 0.72);
	}

	.login-agreement__link {
		text-decoration: underline;
		color: rgba(107, 122, 118, 0.9);
	}
</style>
