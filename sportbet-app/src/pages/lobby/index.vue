<template>
  <view class="lobby-page">
    <view class="lobby-layout">
      <scroll-view class="sidebar" scroll-y>
        <view
          v-for="cat in lobbyStore.categories"
          :key="cat.code"
          class="side-item"
          :class="{ active: lobbyStore.activeCategory === cat.code }"
          @click="selectCategory(cat.code)"
        >
          <text class="side-icon">{{ categoryIcon(cat.code) }}</text>
          <text class="side-label">{{ cat.name }}</text>
        </view>
      </scroll-view>

      <scroll-view class="content" scroll-y>
        <view v-if="lobbyStore.loading" class="loading-wrap">
          <uni-load-more status="loading" />
        </view>
        <view v-else class="provider-grid">
          <ProviderCard
            v-for="item in lobbyStore.activeProviders"
            :key="item.code"
            :provider="item"
            @click="openProvider"
          />
          <view v-if="!lobbyStore.activeProviders.length" class="empty">暂无平台数据</view>
        </view>
      </scroll-view>
    </view>
  </view>
</template>

<script setup>
import { onMounted } from 'vue'
import { onLoad, onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import { useLobbyStore, useUserStore, LOBBY_CATEGORY_ICONS } from '@sportbet/shared'
import ProviderCard from '@/components/lobby/ProviderCard.vue'

const lobbyStore = useLobbyStore()
const userStore = useUserStore()

function ensureLogin() {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return false
  }
  return true
}

function categoryIcon(code) {
  return LOBBY_CATEGORY_ICONS[code] || '🎮'
}

function selectCategory(code) {
  lobbyStore.setCategory(code)
  lobbyStore.fetchProviders(code)
}

function openProvider(provider) {
  if (provider.routePath?.includes('/pages/sports/index')
      || provider.routePath?.includes('/pages/parlay')
      || provider.routePath?.includes('/pages/slot')
      || provider.routePath?.includes('/pages/blackjack')
      || provider.routePath?.includes('/pages/roulette')
      || provider.routePath?.includes('/pages/baccarat')
      || provider.routePath?.includes('/pages/dragontiger')) {
    uni.navigateTo({ url: provider.routePath })
    return
  }
  if (provider.routePath?.includes('/pages/promotion/index')) {
    uni.switchTab({ url: '/pages/promotion/index' })
    return
  }
  if (lobbyStore.activeCategory === 'SLOT') {
    uni.navigateTo({ url: '/pages/slot/index' })
    return
  }
  if (lobbyStore.activeCategory === 'LIVE') {
    uni.navigateTo({ url: '/pages/blackjack/index' })
    return
  }
  if (lobbyStore.activeCategory === 'SPORTS') {
    uni.navigateTo({ url: '/pages/parlay/index' })
    return
  }
  uni.showToast({ title: `${provider.name} 大厅即将开放`, icon: 'none' })
}

onLoad((query) => {
  if (query?.cat) {
    lobbyStore.setCategory(query.cat)
  }
})

onShow(() => {
  if (!ensureLogin()) return
  if (!lobbyStore.initialized) {
    lobbyStore.bootstrap(lobbyStore.activeCategory)
  }
})

onMounted(() => {
  if (!ensureLogin()) return
})

onPullDownRefresh(async () => {
  await lobbyStore.bootstrap(lobbyStore.activeCategory)
  uni.stopPullDownRefresh()
})
</script>

<style scoped lang="scss">
.lobby-page {
  height: calc(100vh - var(--window-top, 0px) - 100rpx);
  padding-bottom: env(safe-area-inset-bottom);
}

.lobby-layout {
  display: flex;
  height: 100%;
}

.sidebar {
  width: 180rpx;
  background: var(--bg-elevated);
  border-right: 1px solid var(--border-color);
  height: 100%;
}

.side-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8rpx;
  padding: 28rpx 12rpx;
  color: var(--text-secondary);
  border-left: 4rpx solid transparent;

  &.active {
    color: var(--color-primary);
    background: rgba(212, 175, 55, 0.08);
    border-left-color: var(--color-primary);
  }
}

.side-icon {
  font-size: 36rpx;
}

.side-label {
  font-size: 22rpx;
  text-align: center;
  line-height: 1.3;
}

.content {
  flex: 1;
  height: 100%;
  padding: 20rpx;
}

.provider-grid {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.loading-wrap,
.empty {
  padding: 80rpx 20rpx;
  text-align: center;
  color: var(--text-secondary);
}
</style>
