<template>
	<view class="register-page" :style="gkSafeAreaVars">
		<view class="register-bg register-bg--pentagon"></view>
		<view class="register-bg register-bg--triangle"></view>
		<view class="register-bg register-bg--rect"></view>
		<view class="register-bg register-bg--circle"></view>
		<view class="register-bg register-bg--star"></view>

		<view class="register-shell">
			<view class="register-brand">
				<view class="register-brand__badge">
					<view class="register-brand__glow"></view>
					<image class="register-brand__logo" :src="authGamepadIcon" mode="aspectFit" />
				</view>
				<text class="register-brand__title">创建新账户</text>
				<text class="register-brand__subtitle">
					加入 <text class="register-brand__highlight">Guoke GAME</text>，开启您的竞技之旅
				</text>
			</view>

			<view class="register-form">
				<view class="register-field">
					<text class="register-field__label">用户名</text>
					<view class="register-field__control">
						<image class="register-field__icon" :src="authPersonIcon" mode="aspectFit" />
						<input
							v-model="username"
							class="register-field__input"
							placeholder="请输入您的用户名"
							placeholder-class="register-field__placeholder"
						/>
					</view>
				</view>

				<view class="register-field">
					<text class="register-field__label">密码</text>
					<view class="register-field__control">
						<image class="register-field__icon" :src="authLockIcon" mode="aspectFit" />
						<input
							v-model="password"
							class="register-field__input register-field__input--password"
							:password="passwordHidden"
							placeholder="请输入您的密码"
							placeholder-class="register-field__placeholder"
						/>
						<view class="register-field__toggle" @click="togglePassword">
							<image
								class="register-field__toggle-eye"
								:src="passwordHidden ? authVisibilityIcon : authVisibilityOffIcon"
								mode="aspectFit"
							/>
						</view>
					</view>
				</view>

				<view class="register-field">
					<text class="register-field__label">确认密码</text>
					<view class="register-field__control">
						<image class="register-field__icon" :src="authLockIcon" mode="aspectFit" />
						<input
							v-model="confirmPassword"
							class="register-field__input"
							:password="true"
							placeholder="请再次输入您的密码"
							placeholder-class="register-field__placeholder"
						/>
					</view>
				</view>

				<view class="register-terms" @click="agreed = !agreed">
					<view class="register-terms__box" :class="{ 'register-terms__box--checked': agreed }">
						<view v-if="agreed" class="register-terms__tick"></view>
					</view>
					<text class="register-terms__text">
						我已阅读并同意 <text class="register-terms__link">服务条款</text> 和
						<text class="register-terms__link">隐私政策</text>
					</text>
				</view>

				<button class="register-submit" @click="submitRegister">立即注册</button>

				<view class="register-login">
					<text class="register-login__text">已有账号？</text>
					<view class="register-login__link" @click="goLogin">返回登录</view>
				</view>
			</view>

			<view class="register-footer">
				<text class="register-footer__text">Guoke GAME ? 2024</text>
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
	import { register } from '../../services/auth';
	import { buildAuthSession, saveAuthSession } from '../../utils/auth';

	export default {
		data() {
			return {
				agreed: true,
				authGamepadIcon,
				authLockIcon,
				authPersonIcon,
				authVisibilityIcon,
				authVisibilityOffIcon,
				confirmPassword: '',
				password: '',
				passwordHidden: true,
				submitting: false,
				username: ''
			};
		},
		methods: {
			goLogin() {
				if (getCurrentPages().length > 1) {
					uni.navigateBack();
					return;
				}
				uni.navigateTo({ url: '/pages/auth/login' });
			},
			async submitRegister() {
				const username = this.username.trim();
				const password = this.password.trim();
				const confirmPassword = this.confirmPassword.trim();

				if (!username || !password || !confirmPassword) {
					uni.showToast({
						title: '请完整填写注册信息',
						icon: 'none'
					});
					return;
				}

				if (password !== confirmPassword) {
					uni.showToast({
						title: '两次输入的密码不一致',
						icon: 'none'
					});
					return;
				}

				if (!this.agreed) {
					uni.showToast({
						title: '请先同意服务条款和隐私政策',
						icon: 'none'
					});
					return;
				}

				if (this.submitting) {
					return;
				}

				this.submitting = true;
				try {
					const payload = await register({
						username,
						password,
						confirm_password: confirmPassword
					});

					saveAuthSession(buildAuthSession(payload));

					uni.showToast({
						title: '注册成功',
						icon: 'success'
					});

					setTimeout(() => {
						uni.switchTab({ url: '/pages/home/index' });
					}, 250);
				} catch (error) {
					uni.showToast({
						title: error.message || '注册失败，请稍后重试',
						icon: 'none'
					});
				} finally {
					this.submitting = false;
				}
			},
			togglePassword() {
				this.passwordHidden = !this.passwordHidden;
			}
		}
	};
</script>

<style lang="scss" scoped>
	.register-page {
		position: relative;
		min-height: 100vh;
		overflow: hidden;
		background:
			linear-gradient(to right, rgba(var(--gk-primary-rgb), 0.05) 1px, transparent 1px),
			linear-gradient(to bottom, rgba(var(--gk-primary-rgb), 0.05) 1px, transparent 1px),
			#ffffff;
		background-size: 40rpx 40rpx, 40rpx 40rpx, auto;
	}

	.register-bg {
		position: absolute;
		opacity: 0.16;
		pointer-events: none;
	}

	.register-bg--pentagon {
		top: 10%;
		left: 5%;
		width: 50rpx;
		height: 50rpx;
		background: rgba(var(--gk-primary-rgb), 0.9);
		clip-path: polygon(50% 0%, 100% 38%, 81% 100%, 19% 100%, 0% 38%);
	}

	.register-bg--triangle {
		top: 25%;
		right: 8%;
		width: 44rpx;
		height: 44rpx;
		background: rgba(255, 176, 66, 0.9);
		clip-path: polygon(50% 0%, 100% 100%, 0% 100%);
	}

	.register-bg--rect {
		top: 60%;
		left: -2%;
		width: 66rpx;
		height: 38rpx;
		border-radius: 12rpx;
		background: rgba(116, 170, 255, 0.9);
	}

	.register-bg--circle {
		right: 5%;
		bottom: 15%;
		width: 40rpx;
		height: 40rpx;
		border-radius: 50%;
		background: rgba(159, 106, 255, 0.9);
	}

	.register-bg--star {
		left: 10%;
		bottom: 5%;
		width: 42rpx;
		height: 42rpx;
		background: rgba(var(--gk-primary-rgb), 0.9);
		clip-path: polygon(50% 0%, 61% 36%, 100% 36%, 68% 58%, 79% 100%, 50% 74%, 21% 100%, 32% 58%, 0% 36%, 39% 36%);
	}

	.register-shell {
		position: relative;
		z-index: 1;
		display: flex;
		flex-direction: column;
		min-height: 100vh;
		padding: calc(88rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px))) 64rpx 52rpx;
	}

	.register-brand {
		margin-top: auto;
		text-align: center;
	}

	.register-brand__badge {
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

	.register-brand__glow {
		position: absolute;
		inset: 20rpx;
		border-radius: 999rpx;
		background: rgba(var(--gk-primary-rgb), 0.24);
		filter: blur(34rpx);
	}

	.register-brand__logo {
		position: relative;
		z-index: 1;
		width: 98rpx;
		height: 98rpx;
	}

	.register-brand__title {
		display: block;
		font-size: 56rpx;
		font-weight: 800;
		letter-spacing: -1.8rpx;
		color: var(--gk-ink);
	}

	.register-brand__subtitle {
		display: block;
		margin-top: 14rpx;
		font-size: 26rpx;
		font-weight: 600;
		line-height: 1.6;
		color: var(--gk-muted);
	}

	.register-brand__highlight {
		color: var(--gk-primary);
		font-weight: 800;
	}

	.register-form {
		margin-top: 58rpx;
	}

	.register-field + .register-field {
		margin-top: 24rpx;
	}

	.register-field__label {
		display: block;
		margin-bottom: 12rpx;
		padding-left: 8rpx;
		font-size: 20rpx;
		font-weight: 800;
		letter-spacing: 1.2rpx;
		color: var(--gk-ink);
	}

	.register-field__control {
		position: relative;
	}

	.register-field__icon {
		position: absolute;
		top: 50%;
		left: 28rpx;
		width: 28rpx;
		height: 28rpx;
		transform: translateY(-50%);
	}

	.register-field__input {
		width: 100%;
		height: 94rpx;
		padding: 0 30rpx 0 90rpx;
		border: 1rpx solid #b9cbc5;
		border-radius: 22rpx;
		background: var(--gk-surface);
		box-shadow: 0 10rpx 26rpx rgba(16, 33, 29, 0.05);
		font-size: 24rpx;
		font-weight: 500;
		color: var(--gk-muted);
	}

	.register-field__input--password {
		padding-right: 88rpx;
	}

	.register-field__placeholder {
		color: var(--gk-muted-soft);
		font-weight: 500;
	}

	.register-field__toggle {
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

	.register-field__toggle-eye {
		width: 28rpx;
		height: 28rpx;
	}

	.register-terms {
		display: flex;
		align-items: flex-start;
		gap: 12rpx;
		margin-top: 24rpx;
		padding: 0 4rpx;
	}

	.register-terms__box {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 32rpx;
		height: 32rpx;
		margin-top: 3rpx;
		border: 2rpx solid #b8c8c4;
		border-radius: 10rpx;
		background: var(--gk-card-bg);
		flex-shrink: 0;
	}

	.register-terms__box--checked {
		border-color: var(--gk-primary);
		background: var(--gk-primary);
	}

	.register-terms__tick {
		width: 14rpx;
		height: 8rpx;
		border-left: 3rpx solid #ffffff;
		border-bottom: 3rpx solid #ffffff;
		transform: rotate(-45deg) translate(2rpx, -1rpx);
	}

	.register-terms__text {
		font-size: 20rpx;
		font-weight: 600;
		line-height: 1.7;
		color: var(--gk-muted);
	}

	.register-terms__link {
		color: var(--gk-primary);
		font-weight: 800;
	}

	.register-submit {
		display: flex;
		align-items: center;
		justify-content: center;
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

	.register-login {
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 8rpx;
		margin-top: 28rpx;
	}

	.register-login__text,
	.register-login__link {
		font-size: 24rpx;
		font-weight: 600;
		color: #5a6b67;
	}

	.register-login__link {
		color: var(--gk-primary);
		font-weight: 800;
	}

	.register-footer {
		margin-top: auto;
		padding: 40rpx 18rpx 0;
		text-align: center;
	}

	.register-footer__text {
		font-size: 18rpx;
		font-weight: 600;
		color: rgba(107, 122, 118, 0.72);
	}
</style>



