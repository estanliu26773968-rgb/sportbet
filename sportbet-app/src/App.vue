<script setup>
import { onLaunch, onShow } from '@dcloudio/uni-app'
import { useUserStore, useWalletStore } from '@sportbet/shared'

const THEME_KEY = 'sportbet:theme'

onLaunch(() => {
  const userStore = useUserStore()
  userStore.restoreFromStorage()
  applyTheme(uni.getStorageSync(THEME_KEY) || 'dark')
})

onShow(() => {
  const userStore = useUserStore()
  if (userStore.isLogin) {
    useWalletStore().fetchFiatBalance().catch(() => {})
  }
})

function applyTheme(mode) {
  uni.setStorageSync(THEME_KEY, mode)
  // #ifdef H5
  if (typeof document !== 'undefined') {
    document.documentElement.setAttribute('data-theme', mode)
  }
  // #endif
}
</script>

<style lang="scss">
@import './uni.scss';

page {
  background-color: var(--bg-page);
  color: var(--text-primary);
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', sans-serif;
  min-height: 100%;
}

:root,
page {
  --bg-page: #0f1115;
  --bg-card: #171a21;
  --bg-elevated: #1f2430;
  --text-primary: #f5f3eb;
  --text-secondary: #9a9aa8;
  --color-primary: #d4af37;
  --color-primary-dark: #b8942d;
  --color-danger: #ff5252;
  --color-warning: #ffb300;
  --border-color: rgba(212, 175, 55, 0.12);
  --shadow-card: 0 8rpx 32rpx rgba(0, 0, 0, 0.35);
  --safe-top: env(safe-area-inset-top);
  --safe-bottom: env(safe-area-inset-bottom);
}

[data-theme='light'] page,
page[data-theme='light'] {
  --bg-page: #f5f5f8;
  --bg-card: #ffffff;
  --bg-elevated: #f0f0f4;
  --text-primary: #1a1a2e;
  --text-secondary: #666680;
  --border-color: rgba(0, 0, 0, 0.08);
}
</style>
