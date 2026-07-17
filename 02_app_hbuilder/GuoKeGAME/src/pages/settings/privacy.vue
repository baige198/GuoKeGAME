<template>
	<view class="personal-page" :style="gkSafeAreaVars">
		<view class="personal-topbar">
			<view class="personal-topbar__back" @click="goBack">
				<image class="personal-topbar__back-icon" :src="backIcon" mode="aspectFit" />
			</view>
			<text class="personal-topbar__title">个性化设置</text>
		</view>

		<scroll-view class="personal-scroll" scroll-y>
			<view class="personal-shell">
				<view class="personal-section">
					<view class="personal-section__head">
						<text class="gk-icon gk-icon--filled personal-section__icon">folder_open</text>
						<text class="personal-section__title">下载文件管理路径</text>
					</view>
					<view class="personal-path">
						<input
							v-model="form.downloadPath"
							class="personal-path__input"
							placeholder="_downloads/GuoKeGAME/"
							placeholder-class="personal-path__placeholder"
						/>
						<button class="personal-path__reset" @click="resetDownloadPath">默认</button>
					</view>
					<view class="personal-path__quick">
						<view
							v-for="path in quickPaths"
							:key="path"
							class="personal-path__chip"
							:class="{ 'personal-path__chip--active': form.downloadPath === path }"
							@click="form.downloadPath = path"
						>
							{{ path }}
						</view>
					</view>
				</view>

				<view class="personal-section personal-section--row" @click="toggleDarkMode">
					<view class="personal-section__copy">
						<view class="personal-section__head personal-section__head--inline">
							<text class="gk-icon gk-icon--filled personal-section__icon">dark_mode</text>
							<text class="personal-section__title">夜间模式</text>
						</view>
						<text class="personal-section__desc">{{ form.darkMode ? '当前使用深色外观' : '当前使用明亮外观' }}</text>
					</view>
					<view class="personal-switch" :class="{ 'personal-switch--active': form.darkMode }">
						<view class="personal-switch__thumb" :class="{ 'personal-switch__thumb--active': form.darkMode }"></view>
					</view>
				</view>

				<view class="personal-section">
					<view class="personal-section__head">
						<text class="gk-icon gk-icon--filled personal-section__icon">palette</text>
						<text class="personal-section__title">主题色</text>
					</view>
					<view class="personal-theme-grid">
						<view
							v-for="theme in themeOptions"
							:key="theme.key"
							class="personal-theme"
							:class="{ 'personal-theme--active': form.themeColor === theme.key }"
							@click="setTheme(theme.key)"
						>
							<view class="personal-theme__swatch" :style="{ background: theme.primary }"></view>
							<text class="personal-theme__name">{{ theme.name }}</text>
						</view>
					</view>
				</view>

				<view class="personal-actions">
					<button class="personal-actions__reset" @click="resetAll">
						<text class="gk-icon personal-actions__icon">restart_alt</text>
						<text>恢复默认</text>
					</button>
					<button class="personal-actions__save" @click="save">
						<text class="gk-icon gk-icon--filled personal-actions__icon">check_circle</text>
						<text>保存设置</text>
					</button>
				</view>
			</view>
		</scroll-view>
	</view>
</template>

<script>
	import backIcon from '../../img/profile-arrow-back.svg';
	import {
		DEFAULT_PERSONALIZATION_SETTINGS,
		THEME_OPTIONS,
		getPersonalizationSettings,
		resetPersonalizationSettings,
		savePersonalizationSettings
	} from '../../utils/personalization';

	export default {
		data() {
			return {
				backIcon,
				form: { ...DEFAULT_PERSONALIZATION_SETTINGS },
				quickPaths: ['_downloads/', '_downloads/GuoKeGAME/', '_doc/GuoKeGAME/'],
				themeOptions: THEME_OPTIONS
			};
		},
		onShow() {
			this.loadSettings();
		},
		methods: {
			goBack() {
				if (getCurrentPages().length > 1) {
					uni.navigateBack();
					return;
				}
				uni.redirectTo({ url: '/pages/profile/index' });
			},
			loadSettings() {
				this.form = {
					...getPersonalizationSettings()
				};
			},
			resetDownloadPath() {
				this.form.downloadPath = DEFAULT_PERSONALIZATION_SETTINGS.downloadPath;
			},
			resetAll() {
				this.form = resetPersonalizationSettings();
				uni.showToast({ title: '已恢复默认设置', icon: 'none' });
			},
			save() {
				this.form = savePersonalizationSettings(this.form);
				uni.showToast({ title: '个性化设置已保存', icon: 'none' });
			},
			setTheme(themeKey) {
				this.form.themeColor = themeKey;
			},
			toggleDarkMode() {
				this.form.darkMode = !this.form.darkMode;
			}
		}
	};
</script>

<style lang="scss" scoped>
	.personal-page {
		min-height: 100vh;
		background: var(--gk-page-bg);
		color: var(--gk-ink);
	}

	.personal-topbar {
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
	}

	.personal-topbar__back {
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

	.personal-topbar__back-icon {
		width: 34rpx;
		height: 34rpx;
	}

	.personal-topbar__title {
		font-size: 32rpx;
		font-weight: 800;
		color: var(--gk-ink);
	}

	.personal-shell {
		padding: calc(148rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px))) 28rpx 56rpx;
	}

	.personal-section {
		padding: 26rpx;
		border: 1rpx solid var(--gk-line);
		border-radius: 28rpx;
		background: var(--gk-card-bg);
		box-shadow: 0 14rpx 32rpx rgba(0, 0, 0, 0.05);
	}

	.personal-section + .personal-section {
		margin-top: 18rpx;
	}

	.personal-section--row {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 20rpx;
	}

	.personal-section__copy {
		flex: 1;
		min-width: 0;
	}

	.personal-section__head {
		display: flex;
		align-items: center;
		gap: 12rpx;
	}

	.personal-section__head--inline {
		margin-bottom: 8rpx;
	}

	.personal-section__icon {
		width: 42rpx;
		height: 42rpx;
		border-radius: 14rpx;
		background: rgba(var(--gk-primary-rgb), 0.12);
		font-size: 24rpx;
		color: var(--gk-primary);
	}

	.personal-section__title {
		font-size: 28rpx;
		font-weight: 900;
		color: var(--gk-ink);
	}

	.personal-section__desc {
		display: block;
		font-size: 22rpx;
		color: var(--gk-muted);
	}

	.personal-path {
		display: flex;
		align-items: center;
		gap: 12rpx;
		margin-top: 20rpx;
	}

	.personal-path__input {
		flex: 1;
		min-width: 0;
		height: 76rpx;
		padding: 0 20rpx;
		border: 1rpx solid var(--gk-line);
		border-radius: 18rpx;
		background: var(--gk-card-soft);
		font-size: 24rpx;
		color: var(--gk-ink);
	}

	.personal-path__placeholder {
		color: var(--gk-muted);
	}

	.personal-path__reset {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 92rpx;
		height: 76rpx;
		border-radius: 18rpx;
		background: rgba(var(--gk-primary-rgb), 0.1);
		font-size: 24rpx;
		font-weight: 800;
		color: var(--gk-primary-deep);
	}

	.personal-path__quick {
		display: flex;
		flex-wrap: wrap;
		gap: 12rpx;
		margin-top: 18rpx;
	}

	.personal-path__chip {
		padding: 12rpx 18rpx;
		border: 1rpx solid var(--gk-line);
		border-radius: 999rpx;
		background: var(--gk-card-soft);
		font-size: 20rpx;
		font-weight: 800;
		color: var(--gk-muted);
	}

	.personal-path__chip--active {
		border-color: var(--gk-primary);
		background: rgba(var(--gk-primary-rgb), 0.12);
		color: var(--gk-primary-deep);
	}

	.personal-switch {
		position: relative;
		width: 84rpx;
		height: 48rpx;
		border-radius: 999rpx;
		background: var(--gk-card-muted);
		flex-shrink: 0;
		transition: background 0.2s ease;
	}

	.personal-switch--active {
		background: var(--gk-primary);
	}

	.personal-switch__thumb {
		position: absolute;
		top: 4rpx;
		left: 4rpx;
		width: 40rpx;
		height: 40rpx;
		border-radius: 50%;
		background: var(--gk-card-bg);
		box-shadow: 0 6rpx 14rpx rgba(18, 31, 28, 0.14);
		transition: transform 0.2s ease;
	}

	.personal-switch__thumb--active {
		transform: translateX(36rpx);
	}

	.personal-theme-grid {
		display: grid;
		grid-template-columns: repeat(2, minmax(0, 1fr));
		gap: 14rpx;
		margin-top: 20rpx;
	}

	.personal-theme {
		display: flex;
		align-items: center;
		gap: 14rpx;
		min-height: 76rpx;
		padding: 0 18rpx;
		border: 1rpx solid var(--gk-line);
		border-radius: 20rpx;
		background: var(--gk-card-soft);
	}

	.personal-theme--active {
		border-color: var(--gk-primary);
		box-shadow: 0 10rpx 22rpx rgba(var(--gk-primary-rgb), 0.14);
	}

	.personal-theme__swatch {
		width: 34rpx;
		height: 34rpx;
		border-radius: 50%;
		box-shadow: inset 0 0 0 4rpx rgba(255, 255, 255, 0.38);
	}

	.personal-theme__name {
		font-size: 24rpx;
		font-weight: 900;
		color: var(--gk-ink);
	}

	.personal-actions {
		position: sticky;
		bottom: calc(18rpx + var(--gk-safe-bottom, env(safe-area-inset-bottom, 0px)));
		display: grid;
		grid-template-columns: 0.78fr 1fr;
		gap: 16rpx;
		margin-top: 34rpx;
		padding: 14rpx;
		border: 1rpx solid var(--gk-line);
		border-radius: 30rpx;
		background: var(--gk-surface);
		box-shadow: 0 18rpx 42rpx rgba(0, 0, 0, 0.1);
	}

	.personal-actions__save,
	.personal-actions__reset {
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 8rpx;
		height: 82rpx;
		border-radius: 24rpx;
		font-size: 24rpx;
		font-weight: 900;
	}

	.personal-actions__save {
		background: linear-gradient(135deg, var(--gk-primary) 0%, var(--gk-primary-deep) 100%);
		box-shadow: 0 12rpx 26rpx rgba(var(--gk-primary-rgb), 0.28);
		color: #ffffff;
	}

	.personal-actions__reset {
		border: 1rpx solid var(--gk-line);
		background: var(--gk-card-soft);
		color: var(--gk-muted);
	}

	.personal-actions__icon {
		font-size: 28rpx;
	}
</style>

