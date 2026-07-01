<template>
  <view class="ledger-page">
    <view v-if="loading && !records.length" class="loading-wrap">
      <uni-load-more status="loading" />
    </view>
    <view v-else-if="records.length" class="list">
      <view v-for="item in records" :key="item.orderNo + item.createdAt + item.bizType" class="item">
        <view class="row">
          <text class="biz">{{ bizLabel(item.bizType) }}</text>
          <text class="amt">{{ formatMoney(item.amount) }}</text>
        </view>
        <view class="row sub">
          <text>单号 {{ item.orderNo }}</text>
          <text>{{ formatDateTime(item.createdAt) }}</text>
        </view>
        <view class="row sub">
          <text>前 {{ formatMoney(item.beforeBalance) }}</text>
          <text>后 {{ formatMoney(item.afterBalance) }}</text>
        </view>
      </view>
      <uni-load-more :status="loadStatus" />
    </view>
    <view v-else class="empty">暂无流水</view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onReachBottom, onShow } from '@dcloudio/uni-app'
import {
  walletApi,
  useUserStore,
  formatMoney,
  formatDateTime,
} from '@sportbet/shared'

const userStore = useUserStore()
const records = ref([])
const page = ref(1)
const total = ref(0)
const loading = ref(false)

const BIZ_LABELS = {
  RECHARGE: '充值',
  WITHDRAW: '提现',
  CASINO_BET: '下注',
  CASINO_SETTLE: '结算',
}

const loadStatus = computed(() => {
  if (loading.value) return 'loading'
  if (records.value.length >= total.value) return 'noMore'
  return 'more'
})

function bizLabel(type) {
  return BIZ_LABELS[type] || type
}

function ensureLogin() {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return false
  }
  return true
}

async function loadRecords(reset = false) {
  if (loading.value) return
  if (reset) {
    page.value = 1
    records.value = []
  }
  loading.value = true
  try {
    const response = await walletApi.queryLedgerHistory({ page: page.value, size: 20 })
    const data = response.data.data
    const list = data?.records ?? []
    total.value = data?.total ?? 0
    records.value = reset ? list : [...records.value, ...list]
  } catch {
    if (reset) records.value = []
  } finally {
    loading.value = false
  }
}

onShow(() => {
  if (!ensureLogin()) return
  loadRecords(true)
})

onReachBottom(() => {
  if (records.value.length < total.value) {
    page.value += 1
    loadRecords(false)
  }
})
</script>

<style scoped lang="scss">
.ledger-page {
  padding: 24rpx;
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
}

.item {
  background: var(--bg-card);
  border: 1px solid var(--border-color);
  border-radius: 12rpx;
  padding: 24rpx;
  margin-bottom: 16rpx;
}

.row {
  display: flex;
  justify-content: space-between;
  align-items: center;

  &.sub {
    margin-top: 8rpx;
    font-size: 22rpx;
    color: var(--text-secondary);
  }
}

.biz {
  font-size: 30rpx;
  font-weight: 600;
  color: var(--text-primary);
}

.amt {
  font-size: 30rpx;
  font-weight: 600;
  color: var(--color-primary);
}

.loading-wrap,
.empty {
  padding: 80rpx;
  text-align: center;
  color: var(--text-secondary);
}
</style>
