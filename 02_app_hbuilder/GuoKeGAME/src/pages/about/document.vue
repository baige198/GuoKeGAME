<template>
	<view class="doc-page" :style="gkSafeAreaVars">
		<view class="doc-topbar">
			<view class="doc-topbar__back" @click="goBack">
				<image class="doc-topbar__back-icon" :src="backIcon" mode="aspectFit" />
			</view>
			<text class="doc-topbar__title">{{ documentMeta.title }}</text>
		</view>

		<scroll-view class="doc-scroll" scroll-y>
			<view class="doc-shell">
				<view class="doc-header">
					<text class="doc-header__title">{{ documentMeta.title }}</text>
					<text class="doc-header__subtitle">{{ documentMeta.subtitle }}</text>
				</view>

				<view v-for="section in documentMeta.sections" :key="section.title" class="doc-section">
					<text class="doc-section__title">{{ section.title }}</text>
					<text v-for="paragraph in section.paragraphs" :key="paragraph" class="doc-section__paragraph">{{ paragraph }}</text>
				</view>
			</view>
		</scroll-view>
	</view>
</template>

<script>
	import backIcon from '../../img/profile-arrow-back.svg';

	const DOCUMENTS = {
		agreement: {
			title: '用户协议',
			subtitle: '请在使用果壳 GAME 前认真阅读以下内容。',
			sections: [
				{
					title: '一、平台定位',
					paragraphs: [
						'果壳 GAME 是一个围绕游戏发现、排行展示、资料介绍与下载入口聚合的内容平台，主要为用户提供游戏信息浏览、游戏详情介绍、榜单推荐、分类发现、收藏与游戏库管理等服务。',
						'果壳 GAME 不提供也不存储任何游戏安装包、网盘资源或可执行文件，页面内出现的下载入口、提取码、跳转链接与资源说明，均来自第三方网站或第三方分享页面。'
					]
				},
				{
					title: '二、资源来源与用户责任',
					paragraphs: [
						'平台展示的资源链接由第三方网站或第三方用户公开分享，果壳 GAME 仅对公开信息进行整理、索引与展示，不对第三方资源的合法性、可用性、完整性、稳定性或安全性作出保证。',
						'用户在访问第三方链接、转存网盘资源、下载文件或执行安装前，应自行判断链接安全性、资源来源和使用风险，并遵守对应第三方平台的规则、法律法规及版权要求。'
					]
				},
				{
					title: '三、账号与行为规范',
					paragraphs: [
						'用户在平台内提交的昵称、头像、签名、收藏、游戏库状态、通知设置、隐私设置等内容，应保证真实、合法、不得侵犯他人权益。',
						'不得利用果壳 GAME 从事任何违法违规行为，包括但不限于传播恶意程序、发布违法链接、绕过第三方平台规则或进行任何损害平台正常运行的行为。'
					]
				},
				{
					title: '四、免责声明',
					paragraphs: [
						'因第三方网站变更、资源失效、跳转异常、网盘封禁、第三方公告调整或其他非果壳 GAME 可控因素导致的下载失败、资源失效、内容不符、版本错误等情况，平台不承担责任。',
						'用户因使用第三方资源造成的设备损坏、数据丢失、账号异常或其他损失，应自行承担对应风险。'
					]
				},
				{
					title: '五、协议更新',
					paragraphs: [
						'果壳 GAME 有权根据产品调整、功能变化或法律法规要求更新本协议。更新后的协议会在应用内展示，继续使用平台即视为接受更新后的协议内容。'
					]
				}
			]
		},
		privacy: {
			title: '隐私政策',
			subtitle: '我们尊重你的隐私，并尽量以最小化方式处理数据。',
			sections: [
				{
					title: '一、我们收集的信息',
					paragraphs: [
						'当你注册和使用果壳 GAME 时，我们可能会收集你主动提交的账号资料，例如昵称、头像、个性签名、生日、性别、收藏状态、游戏库记录、通知设置与隐私设置。',
						'为了保障基础功能正常运行，平台还可能记录必要的登录会话、客户端版本、访问时间、基础设备环境以及操作日志。'
					]
				},
				{
					title: '二、信息使用方式',
					paragraphs: [
						'我们使用这些信息来完成账号识别、资料展示、收藏同步、游戏库管理、通知提醒、版本更新提示、远程公告展示及基础运营分析。',
						'我们不会将你的个人资料用于出售，也不会主动向无关第三方披露你的个人身份信息。'
					]
				},
				{
					title: '三、第三方链接说明',
					paragraphs: [
						'果壳 GAME 内部会展示来自第三方网站的资源入口、外部链接和网盘页面。你一旦点击进入第三方页面，即受第三方平台自身的隐私政策和服务条款约束。',
						'我们无法控制第三方页面收集、存储或处理信息的方式，因此建议你在访问对应页面前阅读对方的说明。'
					]
				},
				{
					title: '四、你的控制权',
					paragraphs: [
						'你可以在应用内修改个人资料、通知设置和隐私设置，也可以在账号与安全页中发起账号注销。账号注销后，平台会按当前系统逻辑停用账号并失效登录凭据。',
						'你也可以拒绝点击第三方下载入口或公告跳转链接，以避免向第三方平台暴露更多信息。'
					]
				},
				{
					title: '五、数据安全',
					paragraphs: [
						'我们会尽量采取合理的技术与管理措施保护账号数据与配置数据，但任何互联网传输方式都无法保证绝对安全，请你妥善保管自己的账号和设备环境。',
						'当隐私政策发生调整时，我们会在产品中同步更新展示内容。'
					]
				}
			]
		}
	};

	export default {
		data() {
			return {
				backIcon,
				documentMeta: DOCUMENTS.agreement
			};
		},
		onLoad(query) {
			const type = query?.type === 'privacy' ? 'privacy' : 'agreement';
			this.documentMeta = DOCUMENTS[type];
		},
		methods: {
			goBack() {
				if (getCurrentPages().length > 1) {
					uni.navigateBack();
					return;
				}
				uni.redirectTo({ url: '/pages/about/index' });
			}
		}
	};
</script>

<style lang="scss" scoped>
	.doc-page {
		min-height: 100vh;
		background: var(--gk-page-bg);
		color: var(--gk-ink);
	}

	.doc-topbar {
		position: fixed;
		top: 0;
		left: 0;
		right: 0;
		z-index: 40;
		display: flex;
		align-items: center;
		justify-content: center;
		height: calc(120rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px)));
		padding: var(--gk-safe-top, env(safe-area-inset-top, 0px)) 24rpx 0;
		background: var(--gk-surface);
		backdrop-filter: blur(18rpx);
		border-bottom: 1rpx solid rgba(231, 237, 234, 0.9);
	}

	.doc-topbar__back {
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

	.doc-topbar__back-icon {
		width: 34rpx;
		height: 34rpx;
	}

	.doc-topbar__title {
		font-size: 32rpx;
		font-weight: 800;
		color: var(--gk-ink);
	}

	.doc-shell {
		padding: calc(150rpx + var(--gk-safe-top, env(safe-area-inset-top, 0px))) 28rpx 56rpx;
	}

	.doc-header,
	.doc-section {
		padding: 30rpx;
		border-radius: 28rpx;
		background: var(--gk-card-bg);
		box-shadow: 0 14rpx 34rpx rgba(17, 52, 44, 0.05);
	}

	.doc-header {
		margin-bottom: 18rpx;
	}

	.doc-header__title {
		display: block;
		font-size: 38rpx;
		font-weight: 900;
		color: var(--gk-ink);
	}

	.doc-header__subtitle {
		display: block;
		margin-top: 14rpx;
		font-size: 22rpx;
		line-height: 1.7;
		color: var(--gk-muted);
	}

	.doc-section + .doc-section {
		margin-top: 18rpx;
	}

	.doc-section__title {
		display: block;
		font-size: 28rpx;
		font-weight: 800;
		color: var(--gk-ink);
	}

	.doc-section__paragraph {
		display: block;
		margin-top: 16rpx;
		font-size: 24rpx;
		line-height: 1.88;
		color: var(--gk-muted);
	}
</style>


