<template>
  <view class="result-page">
    <view v-if="loading" class="loading">
      <uni-load-more status="loading" />
    </view>

    <template v-else-if="order">
      <text class="order-no">{{ order.orderNo }}</text>
      <text class="status">{{ order.statusDesc }} / {{ order.settleStatusDesc }}</text>

      <SlotReelMachine
        ui-state="SETTLED"
        :final-grid="order.reelGrid"
        :payline-hits="order.paylineHits || []"
        :scatter-count="order.scatterCount || 0"
        :wild-count="order.wildCount || 0"
      />

      <view class="stats">
        <view class="row"><text>下注</text><text>{{ formatMoney(order.betAmount) }}</text></view>
        <view class="row"><text>倍率</text><text>×{{ order.totalMultiplier }}</text></view>
        <view class="row win"><text>派彩</text><text>{{ formatMoney(order.winAmount) }}</text></view>
      </view>

      <view v-if="order.paylineHits?.length" class="hits">
        <text class="hits-title">命中线路</text>
        <view v-for="hit in order.paylineHits" :key="`${hit.paylineIndex}-${hit.symbolCode}`" class="hit-row">
          <text>线 {{ hit.paylineIndex > 0 ? hit.paylineIndex : 'SCATTER' }}</text>
          <text>{{ hit.symbolCode }} ×{{ hit.matchCount }}</text>
          <text>{{ formatMoney(hit.payoutAmount) }}</text>
        </view>
      </view>

      <button class="btn-back" @click="goPlay">再玩一次</button>
    </template>

    <view v-else class="empty">订单不存在</view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useUserStore, formatMoney } from '@sportbet/shared'
import * as slotApi from '@/api/slot.js'
import SlotReelMachine from '@/components/slot/SlotReelMachine.vue'

const userStore = useUserStore()
const order = ref(null)
const loading = ref(false)
let orderNo = ''

async function loadOrder() {
  if (!orderNo) return
  loading.value = true
  try {
    const res = await slotApi.getReelResult(orderNo)
    order.value = res.data.data
  } finally {
    loading.value = false
  }
}

function goPlay() {
  uni.navigateTo({ url: '/pages/slot/index' })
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

.status {
  display: block;
  margin: 12rpx 0 24rpx;
  font-size: 28rpx;
  color: var(--color-primary);
}

.stats {
  margin-top: 24rpx;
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
  color: var(--text-primary);
}

.hit-row {
  display: flex;
  justify-content: space-between;
  font-size: 24rpx;
  color: var(--text-secondary);
  padding: 6rpx 0;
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
