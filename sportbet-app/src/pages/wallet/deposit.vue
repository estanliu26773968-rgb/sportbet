<template>
  <view class="deposit-page">
    <view class="balance-tip">
      当前余额：<text class="highlight">{{ formatMoney(walletStore.availableBalance) }}</text> CNY
    </view>

    <view class="form-card">
      <text class="label">充值金额</text>
      <input
        v-model="amount"
        class="amount-input"
        type="digit"
        placeholder="请输入充值金额"
      />

      <view class="quick-grid">
        <button
          v-for="item in quickAmounts"
          :key="item"
          class="quick-btn"
          :class="{ active: Number(amount) === item }"
          @click="amount = String(item)"
        >
          {{ item }}
        </button>
      </view>

      <text class="label">支付渠道</text>
      <view class="channel-row">
        <text class="channel-tag">银行卡 (BANK)</text>
      </view>

      <button class="submit-btn" :loading="submitting" @click="submit">提交充值</button>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import {
  paymentApi,
  useUserStore,
  useWalletStore,
  formatMoney,
  resolveUserId,
} from '@sportbet/shared'

const userStore = useUserStore()
const walletStore = useWalletStore()
const amount = ref('')
const submitting = ref(false)
const quickAmounts = [100, 500, 1000, 5000]

function ensureLogin() {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return false
  }
  return true
}

async function submit() {
  const value = Number(amount.value)
  if (!value || value <= 0) {
    uni.showToast({ title: '请输入有效金额', icon: 'none' })
    return
  }
  if (!ensureLogin()) return

  submitting.value = true
  try {
    const response = await paymentApi.createDeposit({
      amount: value,
      currency: 'CNY',
      channel: 'BANK',
    })
    const data = response.data.data
    if (data?.status === 'SUCCESS') {
      await walletStore.fetchFiatBalance()
      uni.showToast({ title: '充值成功', icon: 'success' })
      setTimeout(() => uni.navigateBack(), 800)
    } else {
      uni.showToast({ title: '充值处理中', icon: 'none' })
    }
  } catch (err) {
    uni.showToast({ title: err?.message || '充值失败', icon: 'none' })
  } finally {
    submitting.value = false
  }
}

onShow(() => {
  if (!ensureLogin()) return
  walletStore.fetchFiatBalance()
})
</script>

<style scoped lang="scss">
.deposit-page {
  padding: 24rpx;
}

.balance-tip {
  font-size: 26rpx;
  color: var(--text-secondary);
  margin-bottom: 24rpx;
}

.highlight {
  color: var(--color-primary);
  font-weight: 600;
}

.form-card {
  background: var(--bg-card);
  border: 1px solid var(--border-color);
  border-radius: 16rpx;
  padding: 32rpx;
}

.label {
  display: block;
  font-size: 26rpx;
  color: var(--text-secondary);
  margin-bottom: 12rpx;
}

.amount-input {
  background: var(--bg-page);
  border: 1px solid var(--border-color);
  border-radius: 12rpx;
  padding: 24rpx;
  font-size: 36rpx;
  color: var(--text-primary);
  margin-bottom: 24rpx;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12rpx;
  margin-bottom: 32rpx;
}

.quick-btn {
  background: var(--bg-page);
  border: 1px solid var(--border-color);
  border-radius: 12rpx;
  font-size: 28rpx;
  color: var(--text-primary);

  &.active {
    border-color: var(--color-primary);
    color: var(--color-primary);
  }
}

.channel-row {
  margin-bottom: 32rpx;
}

.channel-tag {
  display: inline-block;
  padding: 12rpx 24rpx;
  background: rgba(212, 175, 55, 0.12);
  border-radius: 8rpx;
  color: var(--color-primary);
  font-size: 26rpx;
}

.submit-btn {
  background: var(--color-primary);
  color: #0f1115;
  border: none;
  border-radius: 12rpx;
  font-size: 30rpx;
  font-weight: 600;
}
</style>
