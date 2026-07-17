<template>
	<view class="gk-page">
		<GkTopBar :title="title" :subtitle="subtitle" :back="back" :action-text="actionText" @action="$emit('action')" />
		<view class="gk-shell gk-stack-page__content">
			<slot />
		</view>
	</view>
</template>

<script>
	export default {
		name: 'GkStackPage',
		props: {
			title: { type: String, default: '' },
			subtitle: { type: String, default: '' },
			actionText: { type: String, default: '' },
			back: { type: Boolean, default: true }
		}
	};
</script>

<style lang="scss" scoped>
	.gk-stack-page__content {
		padding-top: 8rpx;
	}
</style>
