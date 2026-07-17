<template>
	<view class="setting-page" :style="gkSafeAreaVars">
		<view class="setting-topbar">
			<view class="setting-topbar__back" @click="goBack">
				<image class="setting-topbar__back-icon" :src="backIcon" mode="aspectFit" />
			</view>
			<text class="setting-topbar__title">修改密码</text>
		</view>

		<scroll-view class="setting-scroll" scroll-y>
			<view class="setting-shell">
				<view class="password-card">
					<text class="password-card__title">更新账号密码</text>
					<text class="password-card__desc">建议使用 8 位以上密码，并同时包含字母和数字。</text>

					<view class="password-form">
						<view class="password-field">
							<text class="password-field__label">当前密码</text>
							<input v-model.trim="form.current_password" class="password-field__input" password placeholder="请输入当前密码" />
						</view>
						<view class="password-field">
							<text class="password-field__label">新密码</text>
							<input v-model.trim="form.new_password" class="password-field__input" password placeholder="请输入新密码" />
						</view>
						<view class="password-field">
							<text class="password-field__label">确认新密码</text>
							<input v-model.trim="form.confirm_password" class="password-field__input" password placeholder="请再次输入新密码" />
						</view>
					</view>

					<button class="password-submit" :disabled="submitting" @click="submitChangePassword">
						{{ submitting ? '提交中...' : '确认修改' }}
					</button>
				</view>
			</view>
		</scroll-view>
	</view>
</template>

<script>
	import backIcon from '../../img/profile-arrow-back.svg';
	import { changePassword } from '../../services/auth';

	export default {
		data() {
			return {
				backIcon,
				form: {
					current_password: '',
					new_password: '',
					confirm_password: ''
				},
				submitting: false
			};
		},
		methods: {
			goBack() {
				uni.navigateBack();
			},
			async submitChangePassword() {
				if (this.submitting) {
					return;
				}
				if (!this.form.current_password || !this.form.new_password || !this.form.confirm_password) {
					uni.showToast({ title: '请完整填写密码信息', icon: 'none' });
					return;
				}
				if (this.form.new_password !== this.form.confirm_password) {
					uni.showToast({ title: '两次输入的新密码不一致', icon: 'none' });
					return;
				}
				this.submitting = true;
				try {
					const payload = await changePassword(this.form);
					uni.showToast({ title: payload?.detail || '密码修改成功', icon: 'success' });
					this.form.current_password = '';
					this.form.new_password = '';
					this.form.confirm_password = '';
					setTimeout(() => {
						uni.navigateBack();
					}, 800);
				} catch (error) {
					uni.showToast({ title: error?.message || '密码修改失败', icon: 'none' });
				} finally {
					this.submitting = false;
				}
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
		border-bottom: 1rpx solid rgba(228, 234, 231, 0.82);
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

	.password-card {
		padding: 30rpx 28rpx 32rpx;
		border: 1rpx solid rgba(228, 234, 231, 0.92);
		border-radius: 30rpx;
		background: linear-gradient(180deg, #fbfdfc 0%, #f7fbf9 100%);
		box-shadow: 0 18rpx 44rpx rgba(19, 78, 67, 0.08);
	}

	.password-card__title {
		display: block;
		font-size: 34rpx;
		font-weight: 900;
		color: var(--gk-ink);
	}

	.password-card__desc {
		display: block;
		margin-top: 12rpx;
		font-size: 22rpx;
		line-height: 1.7;
		color: var(--gk-muted);
	}

	.password-form {
		margin-top: 28rpx;
		display: flex;
		flex-direction: column;
		gap: 22rpx;
	}

	.password-field__label {
		display: block;
		margin-bottom: 12rpx;
		font-size: 24rpx;
		font-weight: 700;
		color: var(--gk-ink);
	}

	.password-field__input {
		height: 92rpx;
		padding: 0 24rpx;
		border-radius: 22rpx;
		background: var(--gk-card-bg);
		border: 1rpx solid rgba(210, 220, 215, 0.9);
		font-size: 26rpx;
		color: var(--gk-ink);
	}

	.password-submit {
		margin-top: 30rpx;
		height: 92rpx;
		border-radius: 24rpx;
		background: linear-gradient(135deg, var(--gk-primary) 0%, var(--gk-primary-deep) 100%);
		color: #ffffff;
		font-size: 28rpx;
		font-weight: 800;
		line-height: 92rpx;
	}

	.password-submit[disabled] {
		opacity: 0.68;
	}
</style>


