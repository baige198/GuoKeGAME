import { createSSRApp } from 'vue'
import App from './App.vue'
import { buildPersonalizationVars, getPersonalizationSettings } from './utils/personalization'

function getGkSafeTop() {
  const systemInfo = uni.getSystemInfoSync ? uni.getSystemInfoSync() : {}
  const safeInsetTop = systemInfo.safeAreaInsets && typeof systemInfo.safeAreaInsets.top === 'number'
    ? systemInfo.safeAreaInsets.top
    : 0
  const statusBarHeight = typeof systemInfo.statusBarHeight === 'number'
    ? systemInfo.statusBarHeight
    : 0
  const top = safeInsetTop || statusBarHeight || 0
  return `${top}px`
}

function getGkSafeBottom() {
  const systemInfo = uni.getSystemInfoSync ? uni.getSystemInfoSync() : {}
  const safeInsetBottom = systemInfo.safeAreaInsets && typeof systemInfo.safeAreaInsets.bottom === 'number'
    ? systemInfo.safeAreaInsets.bottom
    : 0
  const derivedBottom = systemInfo.safeArea && typeof systemInfo.screenHeight === 'number'
    ? Math.max(systemInfo.screenHeight - systemInfo.safeArea.bottom, 0)
    : 0
  const bottom = safeInsetBottom || derivedBottom || 0
  return `${bottom}px`
}

export function createApp() {
  const app = createSSRApp(App)
  app.mixin({
    data() {
      return {
        gkPersonalizationVersion: 0
      }
    },
    created() {
      this.__gkPersonalizationListener = () => {
        this.gkPersonalizationVersion += 1
      }
      if (typeof uni.$on === 'function') {
        uni.$on('gk:personalization-changed', this.__gkPersonalizationListener)
      }
    },
    beforeUnmount() {
      if (this.__gkPersonalizationListener && typeof uni.$off === 'function') {
        uni.$off('gk:personalization-changed', this.__gkPersonalizationListener)
      }
    },
    computed: {
      gkSafeAreaVars() {
        this.gkPersonalizationVersion
        return {
          '--gk-safe-top': getGkSafeTop(),
          '--gk-safe-bottom': getGkSafeBottom(),
          ...buildPersonalizationVars(getPersonalizationSettings())
        }
      }
    }
  })
  return {
    app
  }
}
