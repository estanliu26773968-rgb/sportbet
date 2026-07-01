<template>
  <view class="orders-page">
    <view class="order-tabs">
      <text class="tab active">单关注单</text>
      <text class="tab" @click="goParlayOrders">串关订单</text>
    </view>
    <view v-if="loading && !orders.length" class="loading-wrap">
      <uni-load-more status="loading" />
    </view>

    <view v-else-if="orders.length" class="order-list">
      <view v-for="order in orders" :key="order.orderNo" class="order-item">
        <view class="order-head">
          <text class="order-no">{{ order.orderNo }}</text>
          <text class="order-status" :class="`status--${order.status}`">{{ statusLabel(order) }}</text>
        </view>
        <text class="order-match">{{ order.matchDesc || formatMatch(order) }}</text>
        <view class="order-foot">
          <text>投注 {{ formatMoney(order.totalStake) }}</text>
          <text v-if="order.potentialWin != null">可赢 {{ formatMoney(order.potentialWin) }}</text>
        </view>
        <text class="order-time">{{ formatDateTime(order.createdAt || order.createTime) }}</text>
      </view>
      <uni-load-more :status="loadMoreStatus" @clickLoadMore="loadMore" />
    </view>

    <view v-else class="empty">
      <text>暂无注单</text>
      <button size="mini" class="go-sports" @click="goSports">去投注</button>
    </view>
  </view>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { onPullDownRefresh, onReachBottom, onShow } from '@dcloudio/uni-app'
import {
  sportsbookApi,
  useUserStore,
  formatMoney,
  formatDateTime,
} from '@sportbet/shared'

const userStore = useUserStore()
const orders = ref([])
const loading = ref(false)
const pageNum = ref(1)
const total = ref(0)
const pageSize = 15

const STATUS_MAP = {
  0: '待结算',
  1: '已中奖',
  2: '未中奖',
  3: '已取消',
  4: '已退款',
}

const loadMoreStatus = computed(() => {
  if (loading.value) return 'loading'
  if (orders.value.length >= total.value) return 'noMore'
  return 'more'
})

function ensureLogin() {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return false
  }
  return true
}

function statusLabel(order) {
  return order.statusDesc || STATUS_MAP[order.status] || '—'
}

function formatMatch(order) {
  if (order.homeTeam && order.awayTeam) {
    return `${order.homeTeam} vs ${order.awayTeam}`
  }
  return order.betType || '体育投注'
}

async function loadOrders(reset = false) {
  if (reset) pageNum.value = 1
  loading.value = true
  try {
    const response = await sportsbookApi.listOrders({
      pageNum: pageNum.value,
      pageSize,
    })
    const data = response.data.data
    total.value = data?.total ?? 0
    const records = data?.records ?? []
    orders.value = reset ? records : [...orders.value, ...records]
  } catch {
    if (reset) orders.value = []
  } finally {
    loading.value = false
  }
}

function goParlayOrders() {
  uni.navigateTo({ url: '/pages/parlay/orders' })
}

function loadMore() {
  if (loading.value || orders.value.length >= total.value) return
  pageNum.value += 1
  loadOrders(false)
}

function goSports() {
  uni.switchTab({ url: '/pages/sports/index' })
}

onShow(() => {
  if (!ensureLogin()) return
})

onMounted(() => {
  if (!ensureLogin()) return
  loadOrders(true)
})

onPullDownRefresh(async () => {
  await loadOrders(true)
  uni.stopPullDownRefresh()
})

onReachBottom(() => {
  loadMore()
})
</script>

<style scoped lang="scss">
.orders-page {
  padding: 24rpx;
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
  min-height: 100vh;
  background: var(--bg-page);
}

.order-tabs {
  display: flex;
  gap: 24rpx;
  margin-bottom: 20rpx;
}

.tab {
  font-size: 28rpx;
  color: var(--text-secondary);
  padding-bottom: 8rpx;

  &.active {
    color: var(--color-primary);
    font-weight: 700;
    border-bottom: 4rpx solid var(--color-primary);
  }
}

.order-item {
  background: var(--bg-card);
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 20rpx;
  border: 1px solid var(--border-color);
}

.order-head {
  display: flex;
  justify-content: space-between;
  margin-bottom: 12rpx;
}

.order-no {
  font-size: 24rpx;
  color: var(--text-secondary);
}

.order-status {
  font-size: 24rpx;
  color: var(--color-warning);

  &.status--1 {
    color: var(--color-primary);
  }
}

.order-match {
  display: block;
  font-size: 30rpx;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 12rpx;
}

.order-foot {
  display: flex;
  gap: 24rpx;
  font-size: 26rpx;
  color: var(--text-secondary);
}

.order-time {
  display: block;
  margin-top: 8rpx;
  font-size: 22rpx;
  color: var(--text-secondary);
}

.loading-wrap,
.empty {
  padding: 80rpx 24rpx;
  text-align: center;
  color: var(--text-secondary);
}

.go-sports {
  margin-top: 24rpx;
  background: var(--color-primary);
  color: #0d0d18;
  border: none;
}
</style>
