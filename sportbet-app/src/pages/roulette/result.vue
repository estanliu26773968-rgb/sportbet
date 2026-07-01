<template>
  <view class="result-page">
    <view v-if="loading" class="loading">
      <uni-load-more status="loading" />
    </view>

    <template v-else-if="result">
      <text class="order-no">{{ result.orderNo }}</text>
      <view class="result-number" :class="numberClass">{{ result.spinResult }}</view>

      <view class="tags">
        <text>{{ RL_COLOR_LABEL[result.color] || result.color }}</text>
        <text>{{ RL_PARITY_LABEL[result.parity] || result.parity }}</text>
        <text>{{ RL_DOZEN_LABEL[result.dozen] || result.dozen }}</text>
      </view>

      <view class="stats">
        <view class="row"><text>总下注</text><text>{{ formatMoney(result.totalBet) }}</text></view>
        <view class="row win"><text>派彩</text><text>{{ formatMoney(result.totalPayout) }}</text></view>
        <view class="row"><text>结算</text><text>{{ result.settleStatus }}</text></view>
      </view>

      <view v-if="result.betHits?.length" class="hits">
        <text class="hits-title">注单明细</text>
        <view v-for="(hit, i) in result.betHits" :key="i" class="hit-row">
          <text>{{ formatHit(hit) }}</text>
          <text :class="hit.hit ? 'win-text' : ''">
            {{ hit.hit ? formatMoney(hit.payoutAmount) : '未中' }}
          </text>
        </view>
      </view>

      <button class="btn-back" @click="goPlay">再玩一局</button>
    </template>

    <view v-else class="empty">订单不存在</view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useUserStore, formatMoney } from '@sportbet/shared'
import * as rouletteApi from '@/api/roulette.js'
import {
  RL_COLOR_LABEL,
  RL_DOZEN_LABEL,
  RL_PARITY_LABEL,
  RED_NUMBERS,
  betZoneLabel,
} from '@/constants/roulette.js'

const userStore = useUserStore()
const result = ref(null)
const loading = ref(false)
let orderNo = ''

const numberClass = computed(() => {
  const n = result.value?.spinResult
  if (n === 0) return 'is-green'
  if (RED_NUMBERS.has(n)) return 'is-red'
  return 'is-black'
})

function formatHit(hit) {
  if (hit.betType === 'STRAIGHT' && hit.number != null) {
    return `${betZoneLabel(hit.betType)} ${hit.number}`
  }
  return betZoneLabel(hit.betType)
}

async function loadOrder() {
  if (!orderNo) return
  loading.value = true
  try {
    const res = await rouletteApi.getResult(orderNo)
    result.value = res.data.data
  } finally {
    loading.value = false
  }
}

function goPlay() {
  uni.navigateBack({ fail: () => uni.redirectTo({ url: '/pages/roulette/index' }) })
}

onLoad((query) => {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return
  }
  orderNo = query?.orderNo || ''
  loadOrder()
})
</script>

<style scoped lang="scss">
.result-page {
  min-height: 100vh;
  padding: 24rpx;
  background: var(--bg-page, #0f1115);
}

.order-no {
  display: block;
  font-size: 26rpx;
  color: var(--text-primary);
  word-break: break-all;
}

.result-number {
  width: 140rpx;
  height: 140rpx;
  margin: 24rpx auto;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 56rpx;
  font-weight: 800;
  color: #fff;

  &.is-red { background: #c62828; }
  &.is-black { background: #212121; }
  &.is-green { background: #2e7d32; }
}

.tags {
  display: flex;
  justify-content: center;
  gap: 24rpx;
  margin-bottom: 24rpx;
  font-size: 26rpx;
  color: var(--text-secondary);
}

.stats {
  padding: 20rpx;
  background: var(--bg-elevated);
  border-radius: 12rpx;
}

.row {
  display: flex;
  justify-content: space-between;
  padding: 8rpx 0;
  font-size: 26rpx;
  color: var(--text-secondary);

  &.win text:last-child {
    color: var(--color-primary);
    font-weight: 700;
  }
}

.hits {
  margin-top: 20rpx;
}

.hits-title {
  display: block;
  margin-bottom: 12rpx;
  font-size: 28rpx;
  font-weight: 600;
}

.hit-row {
  display: flex;
  justify-content: space-between;
  padding: 6rpx 0;
  font-size: 24rpx;
  color: var(--text-secondary);
}

.win-text {
  color: var(--color-primary);
  font-weight: 700;
}

.btn-back {
  width: 100%;
  margin-top: 32rpx;
  background: var(--color-primary);
  color: #0a0f0a;
}

.loading,
.empty {
  padding: 80rpx;
  text-align: center;
  color: var(--text-secondary);
}
</style>
