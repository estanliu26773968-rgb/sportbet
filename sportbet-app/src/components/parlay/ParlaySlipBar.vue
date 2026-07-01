<template>
  <view class="parlay-bar" @click="goSlip">
    <view class="parlay-bar__info">
      <text class="parlay-bar__count">串关 {{ legCount }} 场</text>
      <text class="parlay-bar__odds">总赔率 {{ formatOdds(totalOdds) }}</text>
    </view>
    <view class="parlay-bar__win">
      <text class="label">预计可赢</text>
      <text class="value">{{ formatMoney(potentialWin) }}</text>
    </view>
    <text class="parlay-bar__arrow">›</text>
  </view>
</template>

<script setup>
import { computed } from 'vue'
import { storeToRefs } from 'pinia'
import { formatMoney } from '@sportbet/shared'
import { useParlayStore } from '@/store/parlay.js'

const props = defineProps({
  stake: { type: Number, default: 10 },
})

const parlayStore = useParlayStore()
const { legCount, totalOdds } = storeToRefs(parlayStore)

const potentialWin = computed(() => parlayStore.calcPotentialWin(props.stake))

function formatOdds(value) {
  if (!value) return '—'
  return Number(value).toFixed(2)
}

function goSlip() {
  uni.navigateTo({ url: '/pages/parlay/slip' })
}
</script>

<style scoped lang="scss">
.parlay-bar {
  display: flex;
  align-items: center;
  gap: 20rpx;
  padding: 24rpx 28rpx;
  background: linear-gradient(135deg, #1a2a1a, #161625);
  border-top: 2rpx solid rgba(0, 230, 118, 0.35);
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
}

.parlay-bar__info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6rpx;
}

.parlay-bar__count {
  font-size: 28rpx;
  font-weight: 700;
  color: var(--text-primary);
}

.parlay-bar__odds {
  font-size: 24rpx;
  color: var(--color-primary);
}

.parlay-bar__win {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 4rpx;

  .label {
    font-size: 22rpx;
    color: var(--text-secondary);
  }

  .value {
    font-size: 30rpx;
    font-weight: 700;
    color: var(--color-primary);
  }
}

.parlay-bar__arrow {
  font-size: 40rpx;
  color: var(--text-secondary);
}
</style>
