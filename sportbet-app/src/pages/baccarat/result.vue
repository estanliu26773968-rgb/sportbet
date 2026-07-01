<template>
  <view class="result-page">
    <view v-if="loading" class="loading"><uni-load-more status="loading" /></view>
    <template v-else-if="order">
      <text class="order-no">{{ order.orderNo }}</text>
      <text class="meta">{{ order.roundNo }} · {{ order.settleResult }}</text>
      <view class="stats">
        <view class="row"><text>总下注</text><text>{{ formatMoney(order.totalStake) }}</text></view>
        <view class="row win"><text>派彩</text><text>{{ formatMoney(order.winAmount) }}</text></view>
        <view class="row"><text>净额</text><text>{{ formatMoney(order.netAmount) }}</text></view>
      </view>
      <view class="areas">
        <text class="title">注单明细</text>
        <view v-for="area in order.betAreas" :key="area.area" class="area-row">
          <text>{{ area.areaDesc || area.area }}</text>
          <text>下注 {{ formatMoney(area.amount) }}</text>
          <text :class="area.payout > 0 ? 'win' : ''">
            {{ area.payout != null ? (area.payout > 0 ? formatMoney(area.payout) : '未中') : '—' }}
          </text>
        </view>
      </view>
      <button class="btn" @click="goPlay">返回桌台</button>
    </template>
    <view v-else class="empty">订单不存在</view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useUserStore, formatMoney } from '@sportbet/shared'
import * as baccaratApi from '@/api/baccarat.js'

const userStore = useUserStore()
const order = ref(null)
const loading = ref(false)
let orderNo = ''

async function loadOrder() {
  if (!orderNo) return
  loading.value = true
  try {
    const res = await baccaratApi.getOrderDetail(orderNo)
    order.value = res.data.data
  } finally {
    loading.value = false
  }
}

function goPlay() {
  const tableId = order.value?.tableId || 70001
  uni.navigateBack({ fail: () => uni.redirectTo({ url: `/pages/baccarat/play?tableId=${tableId}` }) })
}

onLoad((q) => {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return
  }
  orderNo = q?.orderNo || ''
  loadOrder()
})
</script>

<style scoped lang="scss">
.result-page { min-height: 100vh; padding: 24rpx; background: var(--bg-page, #0f1115); }
.order-no { display: block; font-size: 26rpx; word-break: break-all; }
.meta { display: block; margin: 12rpx 0 24rpx; color: var(--color-primary); }
.stats { padding: 20rpx; background: var(--bg-elevated); border-radius: 12rpx; }
.row { display: flex; justify-content: space-between; padding: 8rpx 0; font-size: 26rpx; color: var(--text-secondary); }
.row.win text:last-child { color: var(--color-primary); font-weight: 700; }
.areas { margin-top: 20rpx; }
.title { display: block; margin-bottom: 12rpx; font-weight: 600; }
.area-row { display: flex; justify-content: space-between; gap: 8rpx; padding: 8rpx 0; font-size: 24rpx; color: var(--text-secondary); }
.win { color: var(--color-primary); font-weight: 700; }
.btn { width: 100%; margin-top: 32rpx; background: var(--color-primary); color: #0a0f0a; }
.loading, .empty { padding: 80rpx; text-align: center; color: var(--text-secondary); }
</style>
