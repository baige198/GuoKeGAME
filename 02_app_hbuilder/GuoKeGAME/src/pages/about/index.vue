<template>
	<view class="about-page" :style="gkSafeAreaVars">
		<view class="about-topbar">
			<view class="about-topbar__back" @click="goBack">
				<image class="about-topbar__back-icon" :src="backIcon" mode="aspectFit" />
			</view>
			<text class="about-topbar__title">关于果壳 GAME</text>
		</view>

		<scroll-view class="about-scroll" scroll-y>
			<view class="about-shell">
				<view class="about-brand">
					<view class="about-brand__logo-wrap">
						<view class="about-brand__logo-glow"></view>
						<image class="about-brand__logo" :src="guokeLogo" mode="aspectFit" />
					</view>
					<text class="about-brand__name">果壳 GAME</text>
					<text class="about-brand__version">当前版本 {{ currentVersionLabel }}</text>
					<view class="about-brand__status-row">
						<text class="about-brand__status" :class="versionStatusClass">{{ versionStatusText }}</text>
						<text v-if="latestVersionLabel" class="about-brand__latest">最新版本 {{ latestVersionLabel }}</text>
					</view>
				</view>

				<view class="about-card">
					<text class="about-card__title">产品说明</text>
					<text class="about-card__desc">
						果壳 GAME 是一个围绕游戏发现、排行浏览、详情介绍与下载入口聚合的内容平台。我们不存储任何游戏资源文件，页面内展示的下载入口、网盘资源与安装方式均来自第三方网站或第三方分享页面，用户请自行甄别并遵守对应站点规则。
					</text>
				</view>

				<view class="about-list">
					<view class="about-item" @click="openOfficialSite">
						<view class="about-item__left">
							<view class="about-item__icon-wrap about-item__icon-wrap--mint">
								<image class="about-item__icon" :src="globeIcon" mode="aspectFit" />
							</view>
							<view class="about-item__copy">
								<text class="about-item__title">官方网站</text>
								<text class="about-item__desc">www.guokeyx.com</text>
							</view>
						</view>
						<image class="about-item__arrow" :src="chevronIcon" mode="aspectFit" />
					</view>

					<view class="about-item" @click="handleCheckUpdate">
						<view class="about-item__left">
							<view class="about-item__icon-wrap about-item__icon-wrap--amber">
								<image class="about-item__icon" :src="updateIcon" mode="aspectFit" />
							</view>
							<view class="about-item__copy">
								<text class="about-item__title">检查更新</text>
								<text class="about-item__desc about-item__desc--accent">{{ updateStatusText }}</text>
							</view>
						</view>
						<image class="about-item__arrow" :src="chevronIcon" mode="aspectFit" />
					</view>
				</view>

				<view class="about-policy">
					<view class="about-policy__item" @click="openDocument('agreement')">
						<view class="about-policy__left">
							<view class="about-policy__icon-wrap">
								<image class="about-policy__icon" :src="gavelIcon" mode="aspectFit" />
							</view>
							<view class="about-policy__copy">
								<text class="about-policy__title">用户协议</text>
								<text class="about-policy__desc">说明平台使用范围、第三方资源来源与用户责任</text>
							</view>
						</view>
						<image class="about-policy__arrow" :src="chevronIcon" mode="aspectFit" />
					</view>

					<view class="about-policy__item" @click="openDocument('privacy')">
						<view class="about-policy__left">
							<view class="about-policy__icon-wrap">
								<image class="about-policy__icon" :src="privacyIcon" mode="aspectFit" />
							</view>
							<view class="about-policy__copy">
								<text class="about-policy__title">隐私政策</text>
								<text class="about-policy__desc">说明账号资料、通知设置与设备信息的使用方式</text>
							</view>
						</view>
						<image class="about-policy__arrow" :src="chevronIcon" mode="aspectFit" />
					</view>
				</view>

				<view class="about-tip">
					<text class="about-tip__text">若检测到后台已发布更高版本，页面会自动提醒你更新；确认后会直接跳转到对应下载链接。</text>
				</view>
			</view>
		</scroll-view>
		<GkClientUpdateDialog
			:release="clientUpdateRelease"
			:visible="clientUpdateVisible"
			@close="closeClientUpdate"
			@download="handleClientUpdateDownload"
		/>
	</view>
</template>

<script>
	import GkClientUpdateDialog from '../../components/GkClientUpdateDialog.vue';
	import chevronIcon from '../../img/profile-chevron-right.svg';
	import backIcon from '../../img/profile-arrow-back.svg';
	import gavelIcon from '../../img/about-gavel.svg';
	import globeIcon from '../../img/about-globe.svg';
	import guokeLogo from '../../img/guoke.png';
	import privacyIcon from '../../img/profile-shield.svg';
	import updateIcon from '../../img/settings-update.svg';
	import { APP_VERSION_NAME } from '../../config/app';
	import { checkClientRelease, getStoredClientReleaseState, RELEASE_UPDATE_EVENT } from '../../utils/client-release';
	import { openExternalLink } from '../../utils/link';

	export default {
		components: {
			GkClientUpdateDialog
		},
		data() {
			return {
				backIcon,
				chevronIcon,
				clientUpdateRelease: null,
				clientUpdateVisible: false,
				gavelIcon,
				globeIcon,
				guokeLogo,
				privacyIcon,
				updateIcon,
				currentVersionLabel: APP_VERSION_NAME,
				versionStatusText: '正在校验版本状态',
				versionStatusClass: 'about-brand__status--checking',
				latestVersionLabel: '',
				updateStatusText: '正在连接后台客户端版本...'
			};
		},
		onLoad() {
			uni.$on(RELEASE_UPDATE_EVENT, this.showClientUpdate);
		},
		onUnload() {
			uni.$off(RELEASE_UPDATE_EVENT, this.showClientUpdate);
		},
		onShow() {
			this.applyClientReleaseState(getStoredClientReleaseState());
			this.syncClientReleaseState();
		},
		methods: {
			async syncClientReleaseState() {
				const state = await checkClientRelease({
					force: false,
					interactive: false,
					notifyIfLatest: false
				});
				this.applyClientReleaseState(state);
			},
			applyClientReleaseState(state) {
				const release = state?.release || null;
				this.latestVersionLabel = release?.versionName || '';

				if (state?.status === 'update_available' && release?.versionName) {
					this.versionStatusText = `可更新至 ${release.versionName}`;
					this.versionStatusClass = 'about-brand__status--warn';
					this.updateStatusText = `发现新版本 ${release.versionName}`;
					return;
				}

				if (state?.status === 'latest') {
					this.versionStatusText = '当前已是最新版本';
					this.versionStatusClass = 'about-brand__status--ok';
					this.updateStatusText = '当前客户端已是最新版本';
					return;
				}

				if (state?.status === 'unavailable') {
					this.versionStatusText = '后台暂未发布客户端版本';
					this.versionStatusClass = 'about-brand__status--mute';
					this.updateStatusText = '后台暂未配置可检测的客户端版本';
					return;
				}

				if (state?.status === 'unknown') {
					this.versionStatusText = '暂时无法获取版本状态';
					this.versionStatusClass = 'about-brand__status--mute';
					this.updateStatusText = '暂时无法连接版本服务';
					return;
				}

				this.versionStatusText = '正在校验版本状态';
				this.versionStatusClass = 'about-brand__status--checking';
				this.updateStatusText = '正在连接后台客户端版本...';
			},
			async handleCheckUpdate() {
				this.updateStatusText = '正在检查更新...';
				const state = await checkClientRelease({
					force: true,
					interactive: true,
					notifyIfLatest: true
				});
				this.applyClientReleaseState(state);
			},
			showClientUpdate(release) {
				this.clientUpdateRelease = release;
				this.clientUpdateVisible = true;
			},
			closeClientUpdate() {
				if (this.clientUpdateRelease?.forceUpdate) {
					return;
				}
				this.clientUpdateVisible = false;
				this.clientUpdateRelease = null;
			},
			handleClientUpdateDownload() {},
			openOfficialSite() {
				openExternalLink('https://www.guokeyx.com/');
			},
			openDocument(type) {
				uni.navigateTo({
					url: `/pages/about/document?type=${type}`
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
	.about-page {
		min-height: 100vh;
		background: var(--gk-page-bg);
		color: var(--gk-ink);
	}

	.about-topbar {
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
		backdrop-filter: blur(18rpx);
		border-bottom: 1rpx solid var(--gk-line);
	}

	.about-topbar__back {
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

	.about-topbar__back-icon {
		width: 34rpx;
		height: 34rpx;
	}

	.about-topbar__title {
		font-size: 32rpx;
		font-weight: 800;
		color: var(--gk-ink);
	}

	.about-shell {
		padding: calc(150rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px))) 28rpx 64rpx;
	}

	.about-brand {
		display: flex;
		flex-direction: column;
		align-items: center;
		margin-bottom: 40rpx;
		padding: 42rpx 28rpx 34rpx;
		border: 1rpx solid var(--gk-line-strong);
		border-radius: 36rpx;
		background:
			linear-gradient(135deg, rgba(var(--gk-primary-rgb), 0.08) 0%, transparent 58%),
			var(--gk-card-bg);
		box-shadow: 0 20rpx 56rpx rgba(13, 70, 57, 0.08);
		text-align: center;
	}

	.about-brand__logo-wrap {
		position: relative;
		display: flex;
		align-items: center;
		justify-content: center;
		overflow: hidden;
		width: 176rpx;
		height: 176rpx;
		margin-bottom: 22rpx;
		border-radius: 40rpx;
		background: rgba(var(--gk-primary-rgb), 0.1);
	}

	.about-brand__logo-glow {
		position: absolute;
		inset: 28rpx;
		border-radius: 50%;
		background: rgba(var(--gk-primary-rgb), 0.2);
		filter: blur(24rpx);
	}

	.about-brand__logo {
		position: relative;
		z-index: 1;
		width: 104rpx;
		height: 104rpx;
		border-radius: 28rpx;
	}

	.about-brand__name {
		font-size: 42rpx;
		font-weight: 900;
		letter-spacing: -1rpx;
		color: var(--gk-ink);
	}

	.about-brand__version {
		margin-top: 14rpx;
		font-size: 24rpx;
		font-weight: 700;
		color: var(--gk-muted);
	}

	.about-brand__status-row {
		display: flex;
		flex-wrap: wrap;
		align-items: center;
		justify-content: center;
		gap: 12rpx;
		margin-top: 18rpx;
	}

	.about-brand__status,
	.about-brand__latest {
		padding: 10rpx 22rpx;
		border-radius: 999rpx;
		font-size: 20rpx;
		font-weight: 700;
	}

	.about-brand__status--checking,
	.about-brand__status--mute {
		background: var(--gk-card-soft);
		color: var(--gk-muted);
	}

	.about-brand__status--ok {
		background: rgba(var(--gk-primary-rgb), 0.12);
		color: var(--gk-primary-deep);
	}

	.about-brand__status--warn {
		background: rgba(255, 183, 76, 0.16);
		color: #c37a12;
	}

	.about-brand__latest {
		background: var(--gk-card-soft);
		color: var(--gk-muted);
	}

	.about-card,
	.about-list,
	.about-policy,
	.about-tip {
		background: var(--gk-card-bg);
		border-radius: 28rpx;
		box-shadow: 0 14rpx 32rpx rgba(18, 48, 41, 0.04);
	}

	.about-card {
		padding: 28rpx;
		margin-bottom: 18rpx;
	}

	.about-card__title {
		display: block;
		font-size: 28rpx;
		font-weight: 800;
		color: var(--gk-ink);
	}

	.about-card__desc {
		display: block;
		margin-top: 14rpx;
		font-size: 24rpx;
		line-height: 1.8;
		color: var(--gk-muted);
	}

	.about-list {
		display: flex;
		flex-direction: column;
		gap: 16rpx;
		padding: 18rpx;
	}

	.about-item,
	.about-policy__item {
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 24rpx;
		border-radius: 24rpx;
		background: var(--gk-card-soft);
	}

	.about-item__left,
	.about-policy__left {
		display: flex;
		align-items: center;
		gap: 18rpx;
		min-width: 0;
		flex: 1;
	}

	.about-item__icon-wrap,
	.about-policy__icon-wrap {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 80rpx;
		height: 80rpx;
		border-radius: 22rpx;
		flex-shrink: 0;
	}

	.about-item__icon-wrap--mint {
		background: rgba(var(--gk-primary-rgb), 0.14);
	}

	.about-item__icon-wrap--amber {
		background: rgba(255, 181, 85, 0.18);
	}

	.about-policy__icon-wrap {
		background: var(--gk-card-muted);
	}

	.about-item__icon,
	.about-policy__icon {
		width: 34rpx;
		height: 34rpx;
	}

	.about-item__copy,
	.about-policy__copy {
		min-width: 0;
	}

	.about-item__title,
	.about-policy__title {
		display: block;
		font-size: 28rpx;
		font-weight: 800;
		color: var(--gk-ink);
	}

	.about-item__desc,
	.about-policy__desc {
		display: block;
		margin-top: 8rpx;
		font-size: 20rpx;
		color: var(--gk-muted-soft);
	}

	.about-item__desc--accent {
		color: var(--gk-primary-deep);
		font-weight: 700;
	}

	.about-item__arrow,
	.about-policy__arrow {
		width: 26rpx;
		height: 26rpx;
		opacity: 0.55;
	}

	.about-policy {
		display: flex;
		flex-direction: column;
		gap: 2rpx;
		margin-top: 18rpx;
		padding: 18rpx;
	}

	.about-tip {
		margin-top: 18rpx;
		padding: 24rpx 26rpx;
		border: 1rpx solid rgba(var(--gk-primary-rgb), 0.12);
		background:
			linear-gradient(135deg, rgba(var(--gk-primary-rgb), 0.1) 0%, transparent 64%),
			var(--gk-card-bg);
	}

	.about-tip__text {
		font-size: 22rpx;
		line-height: 1.7;
		color: var(--gk-muted);
	}
</style>


