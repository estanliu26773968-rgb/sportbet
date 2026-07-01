<template>
  <view class="quick-entry">
    <view
      v-for="item in entryItems"
      :key="item.key"
      class="entry-item"
      @click="handleClick(item)"
    >
      <text class="entry-icon">{{ item.icon }}</text>
      <text class="entry-label">{{ item.label }}</text>
    </view>
  </view>
</template>

<script setup>
import { QUICK_ENTRY_ITEMS } from '@sportbet/shared'

const APP_EXTRA_ENTRIES = [
  { key: 'parlay', label: '串关', icon: '🔗', route: '/pages/parlay/index' },
  { key: 'slot', label: '老虎机', icon: '🎰', route: '/pages/slot/index' },
  { key: 'baccarat', label: '百家乐', icon: '🎴', route: '/pages/baccarat/index' },
  { key: 'blackjack', label: '21点', icon: '🃏', route: '/pages/blackjack/index' },
  { key: 'roulette', label: '轮盘', icon: '🎡', route: '/pages/roulette/index' },
  { key: 'dragontiger', label: '龙虎', icon: '🐉', route: '/pages/dragontiger/index' },
]

const entryItems = [...QUICK_ENTRY_ITEMS, ...APP_EXTRA_ENTRIES]

function handleClick(item) {
  if (item.route.startsWith('/pages/')) {
    if (item.route === '/pages/wallet/index'
        || item.route.includes('promotion/index')
        || item.route === '/pages/profile/index') {
      uni.switchTab({ url: item.route })
    } else {
      uni.navigateTo({ url: item.route })
    }
    return
  }
  uni.showToast({ title: '功能即将开放', icon: 'none' })
}
</script>

<style scoped lang="scss">
.quick-entry {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16rpx;
  padding: 0 24rpx 24rpx;
}

.entry-item {
  background: var(--bg-card);
  border: 1px solid var(--border-color);
  border-radius: 16rpx;
  padding: 24rpx 12rpx;
  text-align: center;
  box-shadow: var(--shadow-card);
}

.entry-icon {
  display: block;
  font-size: 40rpx;
  margin-bottom: 8rpx;
}

.entry-label {
  font-size: 24rpx;
  color: var(--text-primary);
}
</style>
