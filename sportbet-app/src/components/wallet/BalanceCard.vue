<template>
  <view class="balance-card">
    <text class="label">可用余额 (CNY)</text>
    <text class="amount">{{ formatMoney(walletStore.availableBalance) }}</text>
    <view class="sub-row">
      <text>冻结 {{ formatMoney(walletStore.frozenBalance) }}</text>
      <text>总计 {{ formatMoney(walletStore.totalBalance) }}</text>
    </view>
    <button v-if="showRefresh" size="mini" class="refresh-btn" :loading="walletStore.balanceLoading" @click="refresh">
      刷新
    </button>
  </view>
</template>

<script setup>
import { useWalletStore, formatMoney } from '@sportbet/shared'

defineProps({
  showRefresh: { type: Boolean, default: true },
})

const walletStore = useWalletStore()

function refresh() {
  walletStore.fetchFiatBalance()
}

defineExpose({ refresh })
</script>

<style scoped lang="scss">
.balance-card {
  background: linear-gradient(135deg, #2a2218 0%, #171a21 100%);
  border-radius: 20rpx;
  padding: 32rpx;
  margin: 24rpx;
  border: 1px solid var(--border-color);
  box-shadow: var(--shadow-card);
  position: relative;
}

.label {
  display: block;
  font-size: 26rpx;
  color: var(--text-secondary);
}

.amount {
  display: block;
  font-size: 56rpx;
  font-weight: 700;
  color: var(--color-primary);
  margin: 12rpx 0 20rpx;
}

.sub-row {
  display: flex;
  gap: 32rpx;
  font-size: 24rpx;
  color: var(--text-secondary);
}

.refresh-btn {
  position: absolute;
  top: 24rpx;
  right: 24rpx;
  background: rgba(255, 255, 255, 0.08);
  color: var(--text-primary);
  border: none;
}
</style>
