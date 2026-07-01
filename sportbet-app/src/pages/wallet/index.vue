<template>
  <view class="wallet-page">
    <view class="total-card">
      <text class="total-label">可用余额 (CNY)</text>
      <text class="total-value">{{ formatMoney(walletStore.availableBalance) }}</text>
      <text class="frozen-label">冻结 {{ formatMoney(walletStore.frozenBalance) }}</text>
    </view>

    <view class="actions">
      <button class="action-btn" @click="goDeposit">充值</button>
      <button class="action-btn outline" @click="goWithdraw">提现</button>
      <button class="action-btn outline" @click="goLedger">资金流水</button>
    </view>

    <view class="section">
      <view class="section-head">
        <text class="section-title">最近流水</text>
        <text class="section-more" @click="goLedger">全部 →</text>
      </view>
      <view v-if="ledgerLoading" class="loading-wrap"><uni-load-more status="loading" /></view>
      <view v-else-if="ledger.length" class="ledger-list">
        <view v-for="item in ledger" :key="item.orderNo + item.createdAt" class="ledger-item">
          <view class="ledger-main">
            <text class="ledger-biz">{{ bizLabel(item.bizType) }}</text>
            <text class="ledger-amount">{{ formatMoney(item.amount) }}</text>
          </view>
          <text class="ledger-time">{{ formatDateTime(item.createdAt) }}</text>
        </view>
      </view>
      <view v-else class="empty"><text>暂无流水记录</text></view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import {
  walletApi,
  useUserStore,
  useWalletStore,
  formatMoney,
  formatDateTime,
  resolveUserId,
} from '@sportbet/shared'

const userStore = useUserStore()
const walletStore = useWalletStore()
const ledger = ref([])
const ledgerLoading = ref(false)

const BIZ_LABELS = {
  RECHARGE: '充值',
  WITHDRAW: '提现',
  CASINO_BET: '下注',
  CASINO_SETTLE: '结算',
}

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

async function loadLedger() {
  ledgerLoading.value = true
  try {
    const response = await walletApi.queryLedgerHistory({ page: 1, size: 5 })
    ledger.value = response.data.data?.records ?? []
  } catch {
    ledger.value = []
  } finally {
    ledgerLoading.value = false
  }
}

function goDeposit() {
  uni.navigateTo({ url: '/pages/wallet/deposit' })
}

function goWithdraw() {
  uni.navigateTo({ url: '/pages/wallet/withdraw' })
}

function goLedger() {
  uni.navigateTo({ url: '/pages/wallet/ledger' })
}

onShow(() => {
  if (!ensureLogin()) return
  walletStore.fetchFiatBalance()
  loadLedger()
})

onPullDownRefresh(async () => {
  await Promise.all([walletStore.fetchFiatBalance(), loadLedger()])
  uni.stopPullDownRefresh()
})
</script>

<style scoped lang="scss">
.wallet-page {
  padding: 24rpx;
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
}

.total-card {
  background: linear-gradient(135deg, #2a2218, #171a21);
  border: 1px solid var(--border-color);
  border-radius: 20rpx;
  padding: 36rpx;
  margin-bottom: 24rpx;
  box-shadow: var(--shadow-card);
}

.total-label {
  display: block;
  font-size: 26rpx;
  color: var(--text-secondary);
}

.total-value {
  display: block;
  margin-top: 12rpx;
  font-size: 52rpx;
  font-weight: 700;
  color: var(--color-primary);
}

.frozen-label {
  display: block;
  margin-top: 12rpx;
  font-size: 24rpx;
  color: var(--text-secondary);
}

.actions {
  display: flex;
  gap: 16rpx;
  margin-bottom: 32rpx;
}

.action-btn {
  flex: 1;
  background: var(--color-primary);
  color: #0f1115;
  border: none;
  border-radius: 12rpx;
  font-size: 28rpx;
  font-weight: 600;

  &.outline {
    background: transparent;
    color: var(--color-primary);
    border: 1px solid var(--color-primary);
  }
}

.section-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20rpx;
}

.section-title {
  font-size: 32rpx;
  font-weight: 600;
  color: var(--text-primary);
}

.section-more {
  font-size: 24rpx;
  color: var(--color-primary);
}

.ledger-item {
  background: var(--bg-card);
  border-radius: 12rpx;
  padding: 24rpx;
  margin-bottom: 16rpx;
  border: 1px solid var(--border-color);
}

.ledger-main {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.ledger-biz {
  font-size: 28rpx;
  color: var(--text-primary);
}

.ledger-amount {
  font-size: 30rpx;
  font-weight: 600;
  color: var(--color-primary);
}

.ledger-time {
  display: block;
  margin-top: 8rpx;
  font-size: 22rpx;
  color: var(--text-secondary);
}

.loading-wrap,
.empty {
  padding: 40rpx;
  text-align: center;
  color: var(--text-secondary);
}
</style>
