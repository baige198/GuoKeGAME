<template>
	<view class="gk-page profile-page" :style="gkSafeAreaVars" @touchstart="onTabSwipeStart" @touchend="onTabSwipeEnd">
		<view class="profile-topbar">
			<view class="profile-topbar__identity">
				<view class="profile-topbar__avatar">
					<image class="profile-topbar__avatar-image" :src="brandLogo" mode="aspectFit" />
				</view>
				<text class="profile-topbar__brand">Guoke GAME</text>
			</view>
			<view class="profile-topbar__search" @click="goSearch">
				<image class="profile-topbar__search-icon" :src="searchIcon" mode="aspectFit" />
			</view>
		</view>

		<view class="profile-content">
			<view class="profile-hero">
				<view class="profile-hero__bg"></view>
				<view class="profile-hero__float profile-hero__float--triangle">
					<text class="gk-icon profile-hero__float-icon">change_history</text>
				</view>
				<view class="profile-hero__float profile-hero__float--circle">
					<text class="gk-icon profile-hero__float-icon">circle</text>
				</view>
				<view class="profile-hero__float profile-hero__float--gamepad">
					<text class="gk-icon profile-hero__float-icon">sports_esports</text>
				</view>
				<view class="profile-hero__main">
					<view class="profile-hero__portrait-wrap">
						<view class="profile-hero__portrait">
							<image class="profile-hero__portrait-image" :src="profile.avatar" mode="aspectFill" />
						</view>
						<view class="profile-hero__verified">
							<text class="gk-icon gk-icon--filled profile-hero__verified-icon">verified</text>
						</view>
					</view>
					<view class="profile-hero__info">
						<view class="profile-hero__heading">
							<text class="profile-hero__name">{{ profile.name }}</text>
							<view class="profile-hero__badge">
								<text class="gk-icon gk-icon--filled profile-hero__badge-icon">workspace_premium</text>
								<text class="profile-hero__badge-text">{{ profile.badge }}</text>
							</view>
						</view>
						<view class="profile-hero__stats">
							<view
								v-for="(item, index) in quickStats"
								:key="item.label"
								class="profile-hero__stat"
								:class="[`profile-hero__stat--${index === 0 ? 'time' : 'points'}`]"
							>
								<text class="gk-icon gk-icon--filled profile-hero__stat-icon">{{ item.icon }}</text>
								<view class="profile-hero__stat-body">
									<text class="profile-hero__stat-label">{{ item.label }}</text>
									<text class="profile-hero__stat-value">{{ item.value }}</text>
								</view>
							</view>
						</view>
					</view>
				</view>
			</view>

			<view class="profile-signature">
				<view class="profile-section-title">
					<view class="profile-section-title__left">
						<text class="gk-icon gk-icon--filled profile-section-title__icon">edit_note</text>
						<text class="profile-section-title__text">个性签名</text>
					</view>
					<view class="profile-signature__edit" @click="openPage('/pages/profile/edit')">编辑</view>
				</view>
				<view class="profile-signature__card">
					<view class="profile-signature__mark">
						<text class="gk-icon gk-icon--filled profile-signature__mark-icon">format_quote</text>
					</view>
					<text class="profile-signature__text">{{ displaySignature }}</text>
				</view>
			</view>

			<view class="profile-settings">
				<view class="profile-section-title profile-section-title--settings">
					<view class="profile-section-title__left">
						<text class="gk-icon gk-icon--filled profile-section-title__icon">settings</text>
						<text class="profile-section-title__text">系统设置</text>
					</view>
				</view>
				<view class="profile-settings__card">
					<view
						v-for="(item, index) in profileSettings"
						:key="item.title"
						class="profile-settings__item"
						@click="openPage(item.url)"
					>
						<view class="profile-settings__item-left">
							<view class="profile-settings__item-icon" :class="[`profile-settings__item-icon--${item.tone || 'mint'}`]">
								<text class="gk-icon gk-icon--filled profile-settings__item-icon-text">{{ item.icon }}</text>
							</view>
							<view class="profile-settings__item-copy">
								<text class="profile-settings__item-title">{{ item.title }}</text>
								<text v-if="item.desc" class="profile-settings__item-desc">{{ item.desc }}</text>
							</view>
						</view>
						<view class="profile-settings__item-right">
							<text v-if="item.title === '关于果壳 GAME'" class="profile-settings__version">v{{ appVersionName }}</text>
							<text class="gk-icon profile-settings__item-arrow">chevron_right</text>
						</view>
					</view>
				</view>
			</view>

			<view class="profile-logout" @click="logout">
				<text class="gk-icon profile-logout__icon">logout</text>
				<text class="profile-logout__text">退出登录</text>
			</view>
		</view>

		<GkTabBar current="profile" />
	</view>
</template>

<script>
	import GkTabBar from '../../components/GkTabBar.vue';
	import { APP_VERSION_NAME } from '../../config/app';
	import brandLogo from '../../img/guoke-topbar.png';
	import searchIcon from '../../img/search-user.svg';
	import { fetchCurrentUser, logout as logoutRequest, peekCurrentUserCache } from '../../services/auth';
	import { fetchPlayerOverview } from '../../services/player';
	import { clearAuthSession, getAuthSession, updateStoredUser } from '../../utils/auth';
	import { createTabSwipe, handleTabSwipeEnd, recordTabSwipeStart } from '../../utils/tab-swipe';
	const profileSettings = [
		{ title: '我要留言', desc: '反馈问题、求补资源与功能建议', url: '/pages/settings/notifications', icon: 'edit_note', tone: 'primary-warm' },
		{ title: '编辑资料', desc: '管理昵称、头像与个性签名', url: '/pages/profile/edit', icon: 'person', tone: 'primary' },
		{ title: '账号与安全', desc: '密码修改与账号安全状态', url: '/pages/settings/account-security', icon: 'shield_person', tone: 'primary-soft' },
		{ title: '个性化设置', desc: '下载路径、夜间模式与主题色', url: '/pages/settings/privacy', icon: 'palette', tone: 'primary-soft' },
		{ title: '关于果壳 GAME', desc: '版本与平台支持信息', url: '/pages/about/index', icon: 'info', tone: 'primary-soft' }
	].sort((left, right) => left.title.length - right.title.length || left.title.localeCompare(right.title, 'zh-CN'));

	export default {
		components: {
			GkTabBar
		},
		data() {
			return {
				brandLogo,
				profile: {
					name: '果壳玩家',
					badge: '新玩家',
					avatar: brandLogo,
					signature: ''
				},
				profileSettings: profileSettings.map((item) => ({ ...item })),
				quickStats: [
					{ label: '本周游戏时长', value: '0 分钟', icon: 'schedule' },
					{ label: '成就点', value: '0 点', icon: 'stars' }
				],
				appVersionName: APP_VERSION_NAME,
				searchIcon,
				tabSwipe: createTabSwipe('profile')
			};
		},
		computed: {
			displaySignature() {
				const signature = String(this.profile.signature || '').trim();
				return signature || '这个玩家还没有写下个性签名';
			}
		},
		onShow() {
			if (typeof uni.hideTabBar === 'function') {
				uni.hideTabBar({ animation: false });
			}
			this.hydrateFromSession();
			this.loadCurrentUser();
			this.loadPlayerOverview();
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
			applyUserState(user) {
				if (!user) {
					return;
				}

				const profile = user.profile || {};
				this.profile = {
					name: profile.display_name || user.username || '果壳玩家',
					badge: profile.badge_level || '新玩家',
					avatar: this.appendCacheBust(profile.avatar_url || this.brandLogo),
					signature: profile.bio || ''
				};
				this.quickStats = [
					{
						label: '本周游戏时长',
						value: `${profile.weekly_play_minutes || 0} 分钟`,
						icon: 'schedule'
					},
					{
						label: '成就点',
						value: `${profile.achievement_points || 0} 点`,
						icon: 'stars'
					}
				];
			},
			applyOverviewState(payload) {
				const stats = payload?.stats || {};
				const profileSummary = payload?.profile_summary || {};
				this.quickStats = [
					{
						label: '本周游戏时长',
						value: `${profileSummary.weekly_play_minutes || 0} 分钟`,
						icon: 'schedule'
					},
					{
						label: '成就点',
						value: `${profileSummary.achievement_points || 0} 点`,
						icon: 'stars'
					}
				];
				this.profileSettings = profileSettings.map((item) => {
					if (item.title === '我要留言') {
						return {
							...item,
							desc: '反馈问题、求补资源与功能建议'
						};
					}
					return { ...item };
				});
			},
			goSearch() {
				uni.navigateTo({ url: '/pages/search/index' });
			},
			hydrateFromSession() {
				const session = getAuthSession();
				if (session && session.user) {
					this.applyUserState(session.user);
				}
			},
			async loadCurrentUser() {
				const cachedPayload = peekCurrentUserCache();
				if (cachedPayload?.user) {
					this.applyUserState(cachedPayload.user);
					updateStoredUser(cachedPayload.user);
					return;
				}
				try {
					const payload = await fetchCurrentUser();
					this.applyUserState(payload.user);
					updateStoredUser(payload.user);
				} catch (error) {
					if (error.message && error.message.includes('认证')) {
						clearAuthSession();
						uni.reLaunch({ url: '/pages/auth/login' });
					}
				}
			},
			async loadPlayerOverview() {
				try {
					const payload = await fetchPlayerOverview();
					this.applyOverviewState(payload);
				} catch (error) {}
			},
			async logout() {
				try {
					await logoutRequest();
				} catch (error) {}
				clearAuthSession();
				uni.reLaunch({ url: '/pages/auth/login' });
			},
			openPage(url) {
				uni.navigateTo({ url });
			},
			onTabSwipeStart(event) {
				recordTabSwipeStart(this.tabSwipe, event);
			},
			onTabSwipeEnd(event) {
				handleTabSwipeEnd(this.tabSwipe, event);
			}
		}
	};
</script>

<style lang="scss" scoped>
	.profile-page {
		background: var(--gk-page-bg);
	}

	.profile-topbar {
		position: fixed;
		top: 0;
		left: 0;
		right: 0;
		z-index: 32;
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: calc(22rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px))) 24rpx 18rpx;
		background: var(--gk-surface);
		backdrop-filter: blur(30rpx);
	}

	.profile-topbar__identity {
		display: flex;
		align-items: center;
		gap: 16rpx;
		flex: 1;
		min-width: 0;
	}

	.profile-topbar__avatar {
		width: 68rpx;
		height: 68rpx;
		padding: 4rpx;
		overflow: hidden;
		border-radius: 18rpx;
		border: 2rpx solid var(--gk-line);
		box-shadow: 0 6rpx 14rpx rgba(0, 107, 95, 0.05);
		background: var(--gk-card-bg);
	}

	.profile-topbar__avatar-image {
		width: 100%;
		height: 100%;
	}

	.profile-topbar__brand {
		font-size: 44rpx;
		font-weight: 800;
		letter-spacing: -1.8rpx;
		color: var(--gk-primary-deep);
	}

	.profile-topbar__search {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 68rpx;
		height: 68rpx;
		margin-left: auto;
		border-radius: 999rpx;
		flex-shrink: 0;
	}

	.profile-topbar__search-icon {
		width: 44rpx;
		height: 44rpx;
	}

	.profile-content {
		padding: calc(118rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px))) 24rpx 228rpx;
	}

	.profile-hero {
		position: relative;
		overflow: hidden;
		margin-bottom: 30rpx;
		padding: 24rpx;
		border: 1rpx solid var(--gk-line);
		border-radius: 32rpx;
		background: var(--gk-card-bg);
		box-shadow: 0 10rpx 24rpx rgba(0, 107, 94, 0.05);
	}

	.profile-hero__bg {
		position: absolute;
		inset: 0;
		background:
			linear-gradient(to right, rgba(var(--gk-primary-rgb), 0.045) 1rpx, transparent 1rpx),
			linear-gradient(to bottom, rgba(var(--gk-primary-rgb), 0.045) 1rpx, transparent 1rpx),
			radial-gradient(circle at 18% 20%, rgba(var(--gk-primary-rgb), 0.06) 0, transparent 28%),
			radial-gradient(circle at 80% 18%, rgba(var(--gk-primary-rgb), 0.08) 0, transparent 24%),
			var(--gk-card-bg);
		background-size: 20rpx 20rpx, 20rpx 20rpx, auto, auto, auto;
	}

	.profile-hero__float {
		position: absolute;
		opacity: 0.14;
		pointer-events: none;
		z-index: 0;
	}

	.profile-hero__float-icon {
		color: var(--gk-primary);
	}

	.profile-hero__float--triangle {
		top: 18rpx;
		right: 26rpx;
		animation: gk-float-slow 8s ease-in-out infinite;
	}

	.profile-hero__float--triangle .profile-hero__float-icon {
		font-size: 38rpx;
		color: var(--gk-accent);
	}

	.profile-hero__float--circle {
		left: -2rpx;
		bottom: 30rpx;
		animation: gk-float-medium 6s ease-in-out infinite;
	}

	.profile-hero__float--circle .profile-hero__float-icon {
		font-size: 54rpx;
		color: #5a9dff;
	}

	.profile-hero__float--gamepad {
		right: 46rpx;
		bottom: 18rpx;
		animation: gk-float-fast 4.6s ease-in-out infinite;
	}

	.profile-hero__float--gamepad .profile-hero__float-icon {
		font-size: 46rpx;
		color: var(--gk-primary);
	}

	.profile-hero__main {
		position: relative;
		z-index: 1;
		display: flex;
		align-items: flex-start;
		gap: 26rpx;
	}

	.profile-hero__portrait-wrap {
		position: relative;
		flex-shrink: 0;
	}

	.profile-hero__portrait {
		width: 132rpx;
		height: 132rpx;
		overflow: hidden;
		border: 6rpx solid var(--gk-surface-solid);
		border-radius: 28rpx;
		box-shadow: 0 22rpx 34rpx rgba(15, 40, 35, 0.16);
		background: var(--gk-card-muted);
	}

	.profile-hero__portrait-image {
		width: 100%;
		height: 100%;
	}

	.profile-hero__verified {
		position: absolute;
		right: -8rpx;
		bottom: -6rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		width: 40rpx;
		height: 40rpx;
		border: 4rpx solid var(--gk-surface-solid);
		border-radius: 14rpx;
		background: linear-gradient(135deg, #00d2ff 0%, #3a7bd5 100%);
		box-shadow: 0 10rpx 18rpx rgba(58, 123, 213, 0.24);
	}

	.profile-hero__verified-icon {
		font-size: 20rpx;
		color: #ffffff;
	}

	.profile-hero__info {
		flex: 1;
		min-width: 0;
		padding-top: 4rpx;
	}

	.profile-hero__heading {
		display: flex;
		align-items: center;
		flex-wrap: wrap;
		gap: 10rpx 12rpx;
		margin-bottom: 10rpx;
	}

	.profile-hero__signature {
		display: block;
		margin-bottom: 14rpx;
		font-size: 22rpx;
		line-height: 1.55;
		color: var(--gk-muted);
		max-width: 100%;
	}

	.profile-hero__name {
		font-size: 36rpx;
		font-weight: 900;
		letter-spacing: -1.2rpx;
		color: var(--gk-primary-deep);
		line-height: 1.15;
	}

	.profile-hero__badge {
		display: inline-flex;
		align-items: center;
		gap: 6rpx;
		padding: 8rpx 14rpx;
		border-radius: 14rpx;
		background: linear-gradient(135deg, #ff7b34 0%, #ffaf38 52%, #ffd55f 100%);
		box-shadow: 0 10rpx 18rpx rgba(255, 153, 49, 0.22);
	}

	.profile-hero__badge-icon {
		font-size: 16rpx;
		color: #ffffff;
	}

	.profile-hero__badge-text {
		font-size: 14rpx;
		font-weight: 900;
		letter-spacing: 0.8rpx;
		color: #ffffff;
	}

	.profile-hero__stats {
		display: grid;
		grid-template-columns: repeat(2, minmax(0, 1fr));
		gap: 14rpx;
	}

	.profile-hero__stat {
		display: flex;
		align-items: flex-start;
		gap: 14rpx;
		padding: 18rpx 16rpx;
		border: 1rpx solid var(--gk-line);
		border-radius: 24rpx;
		backdrop-filter: blur(14rpx);
		box-shadow: inset 0 1rpx 0 rgba(255, 255, 255, 0.1);
	}

	.profile-hero__stat--time {
		background: var(--gk-card-soft);
	}

	.profile-hero__stat--points {
		background: var(--gk-card-soft);
	}

	.profile-hero__stat-icon {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 54rpx;
		height: 54rpx;
		border-radius: 18rpx;
		font-size: 28rpx;
		flex-shrink: 0;
	}

	.profile-hero__stat--time .profile-hero__stat-icon {
		background: rgba(var(--gk-primary-rgb), 0.12);
		color: #009685;
	}

	.profile-hero__stat--points .profile-hero__stat-icon {
		background: rgba(255, 181, 79, 0.16);
		color: #d18d17;
	}

	.profile-hero__stat-body {
		min-width: 0;
		flex: 1;
	}

	.profile-hero__stat-label {
		display: block;
		font-size: 16rpx;
		font-weight: 800;
		color: var(--gk-muted);
	}

	.profile-hero__stat-value {
		display: block;
		margin-top: 8rpx;
		font-size: 24rpx;
		font-weight: 900;
		color: var(--gk-ink);
		line-height: 1.2;
	}

	.profile-signature,
	.profile-settings {
		margin-bottom: 28rpx;
	}

	.profile-section-title {
		display: flex;
		align-items: center;
		justify-content: space-between;
		margin-bottom: 16rpx;
		padding: 0 2rpx;
	}

	.profile-section-title__left {
		display: flex;
		align-items: center;
		gap: 10rpx;
	}

	.profile-section-title__icon {
		font-size: 28rpx;
		color: var(--gk-primary);
	}

	.profile-section-title__text {
		font-size: 28rpx;
		font-weight: 900;
		color: var(--gk-primary);
	}

	.profile-signature__edit {
		padding: 7rpx 16rpx;
		border-radius: 999rpx;
		background: var(--gk-card-soft);
		font-size: 18rpx;
		font-weight: 900;
		color: var(--gk-primary-deep);
	}

	.profile-signature__card,
	.profile-settings__card {
		border: 1rpx solid var(--gk-line);
		border-radius: 30rpx;
		background: var(--gk-card-bg);
		box-shadow: 0 10rpx 22rpx rgba(0, 107, 94, 0.04);
	}

	.profile-signature__card {
		position: relative;
		overflow: hidden;
		padding: 30rpx 28rpx;
		background:
			linear-gradient(135deg, rgba(var(--gk-primary-rgb), 0.08) 0%, var(--gk-card-bg) 58%),
			var(--gk-card-bg);
	}

	.profile-signature__mark {
		position: absolute;
		right: 22rpx;
		bottom: 14rpx;
		opacity: 0.08;
	}

	.profile-signature__mark-icon {
		font-size: 92rpx;
		color: var(--gk-primary-deep);
	}

	.profile-signature__text {
		position: relative;
		z-index: 1;
		display: block;
		min-height: 68rpx;
		font-size: 26rpx;
		font-weight: 700;
		line-height: 1.55;
		color: var(--gk-ink);
	}

	.profile-settings__item {
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 24rpx;
	}

	.profile-settings__item + .profile-settings__item {
		border-top: 1rpx solid var(--gk-line);
	}

	.profile-settings__item-left {
		display: flex;
		align-items: center;
		gap: 18rpx;
		flex: 1;
		min-width: 0;
	}

	.profile-settings__item-icon {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 76rpx;
		height: 76rpx;
		border-radius: 24rpx;
		flex-shrink: 0;
	}

	.profile-settings__item-icon--primary {
		background: linear-gradient(180deg, #e8fcf7 0%, #eefaf7 100%);
		color: var(--gk-primary);
	}

	.profile-settings__item-icon--primary-soft {
		background: linear-gradient(180deg, #edf9f6 0%, #f4fbf9 100%);
		color: var(--gk-primary-deep);
	}

	.profile-settings__item-icon--primary-warm {
		background: linear-gradient(180deg, #f0fffb 0%, #f8fffd 100%);
		color: var(--gk-primary);
	}

	.profile-settings__item-icon-text {
		font-size: 34rpx;
	}

	.profile-settings__item-copy {
		min-width: 0;
	}

	.profile-settings__item-title {
		display: block;
		font-size: 26rpx;
		font-weight: 800;
		color: var(--gk-ink);
	}

	.profile-settings__item-desc {
		display: block;
		margin-top: 8rpx;
		font-size: 20rpx;
		color: var(--gk-muted);
	}

	.profile-settings__item-right {
		display: flex;
		align-items: center;
		gap: 6rpx;
		flex-shrink: 0;
	}

	.profile-settings__version {
		font-size: 16rpx;
		font-weight: 700;
		color: var(--gk-muted-soft);
	}

	.profile-settings__item-arrow {
		font-size: 28rpx;
		color: var(--gk-muted-soft);
	}

	.profile-logout {
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 10rpx;
		padding: 26rpx 20rpx;
		border: 1rpx solid rgba(220, 72, 72, 0.16);
		border-radius: 24rpx;
		background: var(--gk-card-bg);
		box-shadow: 0 10rpx 20rpx rgba(20, 24, 23, 0.035);
	}

	.profile-logout__icon,
	.profile-logout__text {
		color: #d14646;
	}

	.profile-logout__icon {
		font-size: 26rpx;
	}

	.profile-logout__text {
		font-size: 24rpx;
		font-weight: 800;
	}

	@keyframes gk-float-slow {
		0%, 100% {
			transform: translateY(0) rotate(0deg);
		}

		50% {
			transform: translateY(-12rpx) rotate(6deg);
		}
	}

	@keyframes gk-float-medium {
		0%, 100% {
			transform: translateY(0) rotate(0deg);
		}

		50% {
			transform: translateY(-14rpx) rotate(8deg);
		}
	}

	@keyframes gk-float-fast {
		0%, 100% {
			transform: translateY(0) rotate(0deg);
		}

		50% {
			transform: translateY(-10rpx) rotate(5deg);
		}
	}
</style>



