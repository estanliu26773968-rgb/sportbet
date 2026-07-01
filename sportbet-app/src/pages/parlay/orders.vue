<template>
  <view class="orders-page">
    <view v-if="detail" class="detail-card">
      <text class="order-no">{{ detail.orderNo }}</text>
      <view class="status-row">
        <text class="status" :class="`status--${detail.status?.toLowerCase()}`">{{ detail.statusDesc || detail.status }}</text>
        <button v-if="detail.orderNo" size="mini" @click="refreshDetail(detail.orderNo)">刷新</button>
      </view>
      <view class="meta">
        <text>投注 {{ formatMoney(detail.stakeAmount) }}</text>
        <text>总赔率 {{ formatOdds(detail.totalOdds) }}</text>
        <text>预计 {{ formatMoney(detail.potentialWin) }}</text>
      </view>
      <view v-if="detail.items?.length" class="items">
        <view v-for="item in detail.items" :key="item.legIndex" class="item">
          <text>{{ item.legIndex }}. {{ item.selection }} @ {{ formatOdds(item.oddsValue) }}</text>
          <text class="item-status">{{ item.resultDesc || item.result || '—' }}</text>
        </view>
      </view>
    </view>

    <view class="list-head">
      <text>串关订单</text>
      <button size="mini" :loading="loading" @click="fetchList">刷新</button>
    </view>

    <scroll-view scroll-y class="order-list" @scrolltolower="loadMore">
      <view v-for="order in orders" :key="order.orderNo" class="order-card" @click="openDetail(order.orderNo)">
        <text class="order-no">{{ order.orderNo }}</text>
        <text class="order-status">{{ order.statusDesc || order.status }}</text>
        <text class="order-meta">{{ formatMoney(order.stakeAmount) }} · {{ order.betCount }}场 · {{ formatOdds(order.totalOdds) }}</text>
      </view>
      <uni-load-more :status="loadStatus" />
    </scroll-view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { useUserStore, formatMoney } from '@sportbet/shared'
import * as parlayApi from '@/api/parlay.js'

const userStore = useUserStore()
const orders = ref([])
const detail = ref(null)
const loading = ref(false)
const pageNum = ref(1)
const pageSize = 10
const total = ref(0)
const loadStatus = ref('more')
let highlightOrderNo = ''

function formatOdds(v) {
  if (v == null) return '—'
  return Number(v).toFixed(2)
}

async function refreshDetail(orderNo) {
  const res = await parlayApi.getParlayOrder(orderNo)
  detail.value = res.data.data
}

async function fetchList(reset = true) {
  if (reset) pageNum.value = 1
  loading.value = true
  loadStatus.value = 'loading'
  try {
    const res = await parlayApi.listParlayOrders({ pageNum: pageNum.value, pageSize })
    const data = res.data.data
    const records = data?.records || []
    orders.value = reset ? records : [...orders.value, ...records]
    total.value = data?.total || orders.value.length
    loadStatus.value = orders.value.length >= total.value ? 'noMore' : 'more'
  } finally {
    loading.value = false
  }
}

function openDetail(orderNo) {
  refreshDetail(orderNo)
}

function loadMore() {
  if (loading.value || orders.value.length >= total.value) return
  pageNum.value += 1
  fetchList(false)
}

onLoad((query) => {
  highlightOrderNo = query?.orderNo || ''
})

onShow(async () => {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return
  }
  await fetchList(true)
  if (highlightOrderNo) {
    await refreshDetail(highlightOrderNo)
    highlightOrderNo = ''
  }
})
</script>

<style scoped lang="scss">
.orders-page {
  min-height: 100vh;
  padding: 24rpx;
  background: var(--bg-page, #0f1115);
}

.detail-card {
  padding: 24rpx;
  margin-bottom: 24rpx;
  background: var(--bg-elevated);
  border-radius: 16rpx;
}

.order-no {
  display: block;
  font-size: 26rpx;
  color: var(--text-primary);
  word-break: break-all;
}

.status-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 12rpx 0;
}

.status {
  font-size: 28rpx;
  font-weight: 700;

  &--pending { color: #fbbf24; }
  &--accepted { color: var(--color-primary); }
  &--settled { color: #60a5fa; }
}

.meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
  font-size: 24rpx;
  color: var(--text-secondary);
}

.items {
  margin-top: 16rpx;
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}

.item {
  font-size: 24rpx;
  color: var(--text-secondary);
  display: flex;
  justify-content: space-between;
}

.list-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16rpx;
  font-size: 30rpx;
  font-weight: 600;
  color: var(--text-primary);
}

.order-card {
  padding: 20rpx;
  margin-bottom: 12rpx;
  background: var(--bg-elevated);
  border-radius: 12rpx;
}

.order-status {
  display: block;
  margin-top: 6rpx;
  color: var(--color-primary);
  font-size: 26rpx;
}

.order-meta {
  display: block;
  margin-top: 6rpx;
  font-size: 24rpx;
  color: var(--text-secondary);
}

.order-list {
  max-height: 60vh;
}
</style>
