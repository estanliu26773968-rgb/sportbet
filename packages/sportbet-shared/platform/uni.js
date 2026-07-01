export const uniPlatform = {
  getStorage(key) {
    try {
      const value = uni.getStorageSync(key)
      return value == null || value === '' ? '' : String(value)
    } catch {
      return ''
    }
  },

  setStorage(key, value) {
    if (value == null || value === '') {
      uni.removeStorageSync(key)
      return
    }
    uni.setStorageSync(key, String(value))
  },

  removeStorage(key) {
    uni.removeStorageSync(key)
  },

  toast(message, type = 'error') {
    if (!message) {
      return
    }
    uni.showToast({
      title: String(message).slice(0, 40),
      icon: type === 'success' ? 'success' : 'none',
      duration: 2500,
    })
  },

  navigateToLogin(redirect = '') {
    const query = redirect ? `?redirect=${encodeURIComponent(redirect)}` : ''
    uni.reLaunch({ url: `/pages/auth/login${query}` })
  },

  getCurrentPath() {
    const pages = getCurrentPages()
    const current = pages[pages.length - 1]
    if (!current) {
      return ''
    }
    const route = current.route ? `/${current.route}` : ''
    const options = current.options || {}
    const query = Object.keys(options)
      .map((key) => `${key}=${options[key]}`)
      .join('&')
    return query ? `${route}?${query}` : route
  },

  onAppShow(handler) {
    uni.onAppShow(handler)
    return () => uni.offAppShow(handler)
  },

  scheduleFrame(callback) {
    if (typeof requestAnimationFrame === 'function') {
      return requestAnimationFrame(callback)
    }
    return setTimeout(callback, 16)
  },

  cancelFrame(id) {
    if (typeof cancelAnimationFrame === 'function') {
      cancelAnimationFrame(id)
      return
    }
    clearTimeout(id)
  },

  delay(ms) {
    return new Promise((resolve) => setTimeout(resolve, ms))
  },

  isDev() {
    return Boolean(import.meta.env?.DEV)
  },

  getApiBaseUrl() {
    return import.meta.env.VITE_API_BASE_URL || '/api'
  },

  getStaticBaseUrl() {
    return import.meta.env.VITE_STATIC_BASE_URL || ''
  },

  getStaticVersion() {
    return import.meta.env.VITE_STATIC_VERSION || (import.meta.env.DEV ? 'dev' : '1.0.0')
  },

  resolveWsOddsUrl() {
    const envUrl = import.meta.env.VITE_WS_ODDS_URL
    if (envUrl) {
      return envUrl
    }
    if (typeof window !== 'undefined' && window.location?.host) {
      const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
      return `${protocol}//${window.location.host}/ws/odds`
    }
    return 'ws://localhost:8080/ws/odds'
  },
}
