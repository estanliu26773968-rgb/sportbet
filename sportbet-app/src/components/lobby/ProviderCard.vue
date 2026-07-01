<template>
  <view class="provider-card" @click="$emit('click', provider)">
    <view class="logo-wrap">
      <text class="logo-text">{{ logoLetter }}</text>
    </view>
    <view class="info">
      <view class="title-row">
        <text class="name">{{ provider.name }}</text>
        <text v-if="provider.hotLabel" class="hot">{{ provider.hotLabel }}</text>
      </view>
      <text class="status" :class="provider.status">{{ provider.statusLabel || '开放中' }}</text>
      <view class="stats">
        <text v-if="provider.onlineCount">在线 {{ provider.onlineCount }}</text>
        <text v-if="provider.gameCount">游戏 {{ provider.gameCount }}</text>
        <text v-if="provider.liveMatchCount">滚球 {{ provider.liveMatchCount }}</text>
        <text v-if="provider.todayIssueCount">今日 {{ provider.todayIssueCount }} 期</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  provider: { type: Object, required: true },
})

defineEmits(['click'])

const logoLetter = computed(() => (props.provider.name || '?').charAt(0))
</script>

<style scoped lang="scss">
.provider-card {
  display: flex;
  gap: 16rpx;
  padding: 20rpx;
  background: var(--bg-card);
  border: 1px solid var(--border-color);
  border-radius: 16rpx;
  box-shadow: var(--shadow-card);
}

.logo-wrap {
  width: 88rpx;
  height: 88rpx;
  border-radius: 16rpx;
  background: linear-gradient(135deg, rgba(212, 175, 55, 0.25), rgba(212, 175, 55, 0.05));
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.logo-text {
  font-size: 36rpx;
  font-weight: 700;
  color: var(--color-primary);
}

.info {
  flex: 1;
  min-width: 0;
}

.title-row {
  display: flex;
  align-items: center;
  gap: 8rpx;
}

.name {
  font-size: 28rpx;
  font-weight: 600;
  color: var(--text-primary);
}

.hot {
  font-size: 20rpx;
  color: #0f1115;
  background: var(--color-primary);
  padding: 2rpx 10rpx;
  border-radius: 8rpx;
}

.status {
  display: block;
  margin-top: 6rpx;
  font-size: 22rpx;
  color: var(--text-secondary);

  &.OPEN {
    color: #7dcea0;
  }

  &.MAINTENANCE {
    color: var(--color-warning);
  }
}

.stats {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
  margin-top: 10rpx;
  font-size: 22rpx;
  color: var(--text-secondary);
}
</style>
