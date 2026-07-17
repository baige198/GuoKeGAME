<template>
	<view class="profile-edit-page" :style="gkSafeAreaVars">
		<view class="profile-edit-topbar">
			<view class="profile-edit-topbar__back" @click="goBack">
				<image class="profile-edit-topbar__back-icon" :src="backIcon" mode="aspectFit" />
			</view>
			<view class="profile-edit-topbar__center">
				<text class="profile-edit-topbar__title">编辑资料</text>
			</view>
		</view>

		<scroll-view class="profile-edit-scroll" scroll-y>
			<view class="profile-edit-shell">
				<view class="profile-edit-hero">
				<view class="profile-edit-hero__grid"></view>
				<view class="profile-edit-hero__avatar-wrap" @click="chooseAvatar">
					<image class="profile-edit-hero__avatar" :src="avatarUrl" mode="aspectFill" />
						<view class="profile-edit-hero__camera">
							<image class="profile-edit-hero__camera-icon" :src="cameraIcon" mode="aspectFit" />
						</view>
					</view>
					<view class="profile-edit-hero__content">
						<text class="profile-edit-hero__title">头像展示</text>
						<text class="profile-edit-hero__subtitle">头像会同步显示在你的主页、评论与收藏记录中</text>
						<view class="profile-edit-hero__action" @click="chooseAvatar">
							<image class="profile-edit-hero__action-icon" :src="editIcon" mode="aspectFit" />
							<text class="profile-edit-hero__action-text">点击更换</text>
						</view>
					</view>
				</view>

				<view class="profile-edit-panel">
					<view class="profile-edit-field">
						<text class="profile-edit-field__label">昵称</text>
						<view class="profile-edit-field__card">
							<input
								v-model="nickname"
								class="profile-edit-field__input"
								placeholder="请输入你的昵称"
								placeholder-class="profile-edit-field__placeholder"
							/>
						</view>
					</view>

					<view class="profile-edit-field">
						<text class="profile-edit-field__label">个性签名</text>
						<view class="profile-edit-field__card profile-edit-field__card--textarea">
							<textarea
								v-model="signature"
								class="profile-edit-field__textarea"
								placeholder="用一句话介绍你自己"
								placeholder-class="profile-edit-field__placeholder"
							/>
						</view>
					</view>

					<view class="profile-edit-inline-grid">
						<text class="profile-edit-inline-grid__label">性别</text>
						<text class="profile-edit-inline-grid__label">生日</text>

						<view class="profile-edit-field__card profile-edit-field__card--compact">
							<picker
								class="profile-edit-field__picker-host"
								:range="genderOptions"
								:value="genderIndex"
								@change="handleGenderChange"
							>
								<view class="profile-edit-field__picker">
									<text class="profile-edit-field__picker-text">{{ genderOptions[genderIndex] }}</text>
									<image class="profile-edit-field__picker-icon" :src="unfoldMoreIcon" mode="aspectFit" />
								</view>
							</picker>
						</view>

						<view class="profile-edit-field__card profile-edit-field__card--compact">
							<picker
								class="profile-edit-field__picker-host"
								mode="date"
								:value="birthday"
								@change="handleBirthdayChange"
							>
								<view class="profile-edit-field__picker">
									<text class="profile-edit-field__picker-text">{{ birthday }}</text>
									<image class="profile-edit-field__picker-icon" :src="calendarIcon" mode="aspectFit" />
								</view>
							</picker>
						</view>
					</view>
				</view>
			</view>
		</scroll-view>

		<view class="profile-edit-savebar">
			<button class="profile-edit-savebar__button" @click="saveProfile">
				<text class="profile-edit-savebar__text">保存资料</text>
			</button>
		</view>
	</view>
</template>

<script>
	import backIcon from '../../img/profile-arrow-back.svg';
	import calendarIcon from '../../img/profile-calendar.svg';
	import cameraIcon from '../../img/profile-camera.svg';
	import editIcon from '../../img/profile-edit.svg';
	import unfoldMoreIcon from '../../img/profile-unfold-more.svg';
	import { fetchCurrentUser, updateProfile, uploadAvatar } from '../../services/auth';
	import { updateStoredUser } from '../../utils/auth';

	const genderValueMap = ['male', 'female', 'unknown'];
	const genderIndexMap = {
		male: 0,
		female: 1,
		unknown: 2,
		other: 2
	};

	export default {
		data() {
			return {
				avatarUrl:
					'https://lh3.googleusercontent.com/aida-public/AB6AXuDVyDst67Cco8WOZApS3n4dKDfbZIVyWfMdCG6OXhwZIYe8Alv-P1lN9pHn-yQXsI8CE7VzzP6WeRr-B8MFofzL1jHQQhYbZGcQ7oRbla2D0WIgHiSpuXv5-XN03_anDkd6IDrBL9ryebUrjNWqaxnjYHoIdli_-epGW6xY0-Bp8Z3YhECSDUsneNGXjUpMSIAPMT-tBYaH_uVExhx403l4VNGjUpkvREooXjLKVpB2vpzHHC3vTEO4vh1h0dqkhfQ_7as0re7KMWo',
				backIcon,
				birthday: '',
				calendarIcon,
				cameraIcon,
				editIcon,
				genderIndex: 1,
				genderOptions: ['男', '女', '保密'],
				nickname: '',
				signature: '',
				uploadingAvatar: false,
				saving: false,
				unfoldMoreIcon
			};
		},
		onShow() {
			this.loadCurrentUser();
		},
		methods: {
			appendCacheBust(url) {
				const value = String(url || '').trim();
				if (!value) {
					return value;
				}
				const separator = value.includes('?') ? '&' : '?';
				return `${value}${separator}t=${Date.now()}`;
			},
			stripCacheBust(url) {
				const value = String(url || '').trim();
				if (!value) {
					return value;
				}
				return value.replace(/([?&])t=\d+(&|$)/g, '$1').replace(/[?&]$/, '');
			},
			goBack() {
				if (getCurrentPages().length > 1) {
					uni.navigateBack();
					return;
				}
				uni.redirectTo({ url: '/pages/profile/index' });
			},
			handleBirthdayChange(event) {
				this.birthday = event.detail.value;
			},
			handleGenderChange(event) {
				this.genderIndex = Number(event.detail.value);
			},
			async chooseAvatar() {
				if (this.uploadingAvatar) {
					return;
				}

				try {
					const result = await new Promise((resolve, reject) => {
						uni.chooseImage({
							count: 1,
							sizeType: ['compressed'],
							sourceType: ['album', 'camera'],
							success: resolve,
							fail: reject
						});
					});

					const filePath = result?.tempFilePaths?.[0];
					if (!filePath) {
						return;
					}

					this.uploadingAvatar = true;
					const payload = await uploadAvatar(filePath);
					this.avatarUrl = this.appendCacheBust(payload.avatar_url || this.avatarUrl);
					updateStoredUser(payload.user);
					uni.showToast({
						title: '头像已更新',
						icon: 'success'
					});
				} catch (error) {
					if (error?.errMsg && error.errMsg.includes('cancel')) {
						return;
					}
					uni.showToast({
						title: error.message || '头像上传失败',
						icon: 'none'
					});
				} finally {
					this.uploadingAvatar = false;
				}
			},
			async loadCurrentUser() {
				try {
					const payload = await fetchCurrentUser();
					const user = payload.user || {};
					const profile = user.profile || {};
					this.nickname = profile.display_name || user.username || '';
					this.signature = profile.bio || '';
					this.birthday = profile.birthday || '';
					this.genderIndex = genderIndexMap[profile.gender] ?? 2;
					this.avatarUrl = this.appendCacheBust(profile.avatar_url || this.avatarUrl);
				} catch (error) {}
			},
			async saveProfile() {
				if (this.saving) {
					return;
				}

				this.saving = true;
				try {
					const payload = await updateProfile({
						display_name: this.nickname.trim(),
						bio: this.signature.trim(),
						gender: genderValueMap[this.genderIndex] || 'unknown',
						birthday: this.birthday || null,
						avatar_url: this.stripCacheBust(this.avatarUrl)
					});
					if (payload?.user) {
						const profile = payload.user.profile || {};
						this.nickname = profile.display_name || payload.user.username || this.nickname;
						this.signature = profile.bio || '';
						this.birthday = profile.birthday || this.birthday;
						this.genderIndex = genderIndexMap[profile.gender] ?? this.genderIndex;
						this.avatarUrl = this.appendCacheBust(profile.avatar_url || this.avatarUrl);
					}
					updateStoredUser(payload.user);
					await this.loadCurrentUser();
					uni.showToast({
						title: '资料已保存',
						icon: 'success'
					});
				} catch (error) {
					uni.showToast({
						title: error.message || '保存失败，请稍后重试',
						icon: 'none'
					});
				} finally {
					this.saving = false;
				}
			}
		}
	};
</script>

<style lang="scss" scoped>
	.profile-edit-page {
		min-height: 100vh;
		background: var(--gk-page-bg);
		color: var(--gk-ink);
	}

	.profile-edit-topbar {
		position: fixed;
		top: 0;
		left: 0;
		right: 0;
		z-index: 40;
		display: flex;
		align-items: center;
		height: calc(122rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px)));
		padding: var(--gk-safe-top, env(safe-area-inset-top, 0px)) 24rpx 0;
		background: var(--gk-surface);
		backdrop-filter: blur(24rpx);
	}

	.profile-edit-topbar__back {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 72rpx;
		height: 72rpx;
		border-radius: 999rpx;
		background: var(--gk-card-soft);
		flex-shrink: 0;
	}

	.profile-edit-topbar__back-icon {
		width: 34rpx;
		height: 34rpx;
	}

	.profile-edit-topbar__center {
		flex: 1;
		padding-right: 72rpx;
		text-align: center;
	}

	.profile-edit-topbar__title {
		font-size: 32rpx;
		font-weight: 800;
		color: var(--gk-ink);
	}

	.profile-edit-scroll {
		min-height: 100vh;
	}

	.profile-edit-shell {
		padding: calc(144rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px))) 30rpx 214rpx;
	}

	.profile-edit-hero {
		position: relative;
		display: flex;
		align-items: center;
		gap: 28rpx;
		overflow: hidden;
		padding: 30rpx;
		border: 1rpx solid var(--gk-line-strong);
		border-radius: 34rpx;
		background: var(--gk-card-bg);
		box-shadow: 0 18rpx 38rpx rgba(12, 36, 32, 0.055);
	}

	.profile-edit-hero__grid {
		position: absolute;
		inset: 0;
		background:
			linear-gradient(to right, rgba(var(--gk-primary-rgb), 0.05) 1rpx, transparent 1rpx),
			linear-gradient(to bottom, rgba(var(--gk-primary-rgb), 0.05) 1rpx, transparent 1rpx),
			radial-gradient(circle at 82% 18%, rgba(var(--gk-primary-rgb), 0.12) 0, transparent 28%);
		background-size: 24rpx 24rpx, 24rpx 24rpx, auto;
	}

	.profile-edit-hero__avatar-wrap {
		position: relative;
		z-index: 1;
		width: 168rpx;
		height: 168rpx;
		flex-shrink: 0;
	}

	.profile-edit-hero__avatar {
		width: 100%;
		height: 100%;
		border: 6rpx solid var(--gk-surface-solid);
		border-radius: 32rpx;
		box-shadow: 0 18rpx 32rpx rgba(25, 33, 31, 0.14);
		background: var(--gk-card-soft);
	}

	.profile-edit-hero__camera {
		position: absolute;
		inset: 0;
		display: flex;
		align-items: center;
		justify-content: center;
		border-radius: 32rpx;
		background: linear-gradient(180deg, rgba(7, 20, 18, 0.04) 0%, rgba(7, 20, 18, 0.14) 100%);
	}

	.profile-edit-hero__camera-icon {
		width: 44rpx;
		height: 44rpx;
		opacity: 0.96;
	}

	.profile-edit-hero__content {
		position: relative;
		z-index: 1;
		flex: 1;
		min-width: 0;
	}

	.profile-edit-hero__title {
		display: block;
		font-size: 34rpx;
		font-weight: 900;
		letter-spacing: -1rpx;
		color: var(--gk-ink);
	}

	.profile-edit-hero__subtitle {
		display: block;
		margin-top: 12rpx;
		font-size: 22rpx;
		line-height: 1.7;
		color: var(--gk-muted);
	}

	.profile-edit-hero__action {
		display: inline-flex;
		align-items: center;
		gap: 10rpx;
		margin-top: 22rpx;
		padding: 12rpx 20rpx;
		border-radius: 999rpx;
		background: rgba(var(--gk-primary-rgb), 0.12);
	}

	.profile-edit-hero__action-icon {
		width: 24rpx;
		height: 24rpx;
	}

	.profile-edit-hero__action-text {
		font-size: 20rpx;
		font-weight: 800;
		color: var(--gk-primary-deep);
	}

	.profile-edit-panel {
		margin-top: 24rpx;
		padding: 30rpx 26rpx 28rpx;
		border: 1rpx solid var(--gk-line-strong);
		border-radius: 34rpx;
		background: var(--gk-card-bg);
		box-shadow: 0 14rpx 30rpx rgba(12, 36, 32, 0.045);
	}

	.profile-edit-field + .profile-edit-field {
		margin-top: 22rpx;
	}

	.profile-edit-field__label {
		display: block;
		margin-bottom: 12rpx;
		padding-left: 6rpx;
		font-size: 22rpx;
		font-weight: 800;
		color: var(--gk-muted);
	}

	.profile-edit-field__card {
		padding: 24rpx 28rpx;
		border: 1rpx solid var(--gk-line-strong);
		border-radius: 26rpx;
		background: var(--gk-card-soft);
		box-shadow: inset 0 1rpx 0 rgba(255, 255, 255, 0.08);
	}

	.profile-edit-field__card--textarea {
		padding-top: 22rpx;
		padding-bottom: 22rpx;
	}

	.profile-edit-field__card--compact {
		height: 96rpx;
		padding: 0 28rpx;
	}

	.profile-edit-field__input,
	.profile-edit-field__textarea,
	.profile-edit-field__picker-text {
		width: 100%;
		font-size: 28rpx;
		font-weight: 700;
		line-height: 1.6;
		color: var(--gk-ink);
	}

	.profile-edit-field__textarea {
		min-height: 176rpx;
	}

	.profile-edit-field__placeholder {
		color: var(--gk-muted-soft);
		font-weight: 500;
	}

	.profile-edit-inline-grid {
		display: grid;
		grid-template-columns: repeat(2, minmax(0, 1fr));
		gap: 18rpx;
		margin-top: 22rpx;
	}

	.profile-edit-inline-grid__label {
		display: flex;
		align-items: center;
		height: 28rpx;
		min-height: 28rpx;
		padding-left: 6rpx;
		font-size: 22rpx;
		font-weight: 800;
		color: var(--gk-muted);
		line-height: 28rpx;
	}

	.profile-edit-inline-grid .profile-edit-field__card {
		height: 96rpx;
		min-height: 96rpx;
	}

	.profile-edit-field__picker-host {
		display: flex;
		align-items: center;
		width: 100%;
		height: 100%;
	}

	.profile-edit-field__picker {
		position: relative;
		display: flex;
		align-items: center;
		height: 100%;
		width: 100%;
		padding-right: 42rpx;
	}

	.profile-edit-field__picker-text {
		display: flex;
		align-items: center;
		height: 100%;
		line-height: 1;
	}

	.profile-edit-field__picker-icon {
		position: absolute;
		right: 0;
		width: 34rpx;
		height: 34rpx;
	}

	.profile-edit-savebar {
		position: fixed;
		left: 0;
		right: 0;
		bottom: 0;
		z-index: 40;
		padding: 22rpx 30rpx calc(26rpx + env(safe-area-inset-bottom));
		background: var(--gk-surface);
		border-top: 1rpx solid var(--gk-line);
		backdrop-filter: blur(18rpx);
	}

	.profile-edit-savebar__button {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 100%;
		height: 96rpx;
		border-radius: 22rpx;
		background: linear-gradient(90deg, var(--gk-primary) 0%, var(--gk-primary-deep) 100%);
		box-shadow: 0 18rpx 34rpx rgba(var(--gk-primary-rgb), 0.28);
	}

	.profile-edit-savebar__text {
		font-size: 28rpx;
		font-weight: 800;
		line-height: 1;
		color: #ffffff;
	}
</style>



