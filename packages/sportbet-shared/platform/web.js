export const webPlatform = {
  getStorage(key) {
    return localStorage.getItem(key) || ''
  },

  setStorage(key, value) {
    if (value == null || value === '') {
      localStorage.removeItem(key)
      return
    }
    localStorage.setItem(key, String(value))
  },

  removeStorage(key) {
    localStorage.removeItem(key)
  },

  toast(message, type = 'error') {
    if (!message) {
      return
    }
    if (type === 'success') {
      console.info('[toast:success]', message)
    } else {
      console.error('[toast:error]', message)
    }
  },

  navigateToLogin(redirect = '') {
    const query = redirect ? `?redirect=${encodeURIComponent(redirect)}` : ''
    if (typeof window !== 'undefined') {
      window.location.href = `/login${query}`
    }
  },

  getCurrentPath() {
    if (typeof window === 'undefined') {
      return ''
    }
    return `${window.location.pathname}${window.location.search}`
  },

  onAppShow(handler) {
    if (typeof document === 'undefined') {
      return () => {}
    }
    const listener = () => {
      if (document.visibilityState === 'visible') {
        handler()
      }
    }
    document.addEventListener('visibilitychange', listener)
    return () => document.removeEventListener('visibilitychange', listener)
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
