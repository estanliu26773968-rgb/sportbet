<template>
  <view class="withdraw-page">
    <view class="balance-card">
      <text class="label">可提现余额</text>
      <text class="amount">{{ formatMoney(walletStore.availableBalance) }}</text>
      <text class="frozen">冻结 {{ formatMoney(walletStore.frozenBalance) }}</text>
    </view>

    <view class="form-card">
      <text class="label">提现金额</text>
      <input
        v-model="amount"
        class="amount-input"
        type="digit"
        placeholder="请输入提现金额"
      />
      <button class="all-btn" @click="withdrawAll">全部提现</button>
      <button class="submit-btn" :loading="submitting" @click="submit">提交提现</button>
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
} from '@sportbet/shared'

const userStore = useUserStore()
const walletStore = useWalletStore()
const amount = ref('')
const submitting = ref(false)

function ensureLogin() {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return false
  }
  return true
}

function withdrawAll() {
  const available = Number(walletStore.availableBalance) || 0
  if (available <= 0) {
    uni.showToast({ title: '无可提现余额', icon: 'none' })
    return
  }
  amount.value = String(available)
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
    const response = await paymentApi.createWithdraw({ amount: value })
    const data = response.data.data
    if (data?.status === 'SUCCESS') {
      await walletStore.fetchFiatBalance()
      uni.showToast({ title: '提现成功', icon: 'success' })
      setTimeout(() => uni.navigateBack(), 800)
    } else {
      uni.showToast({ title: '提现处理中', icon: 'none' })
    }
  } catch (err) {
    uni.showToast({ title: err?.message || '提现失败', icon: 'none' })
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
.withdraw-page {
  padding: 24rpx;
}

.balance-card {
  background: linear-gradient(135deg, #2a2218, #171a21);
  border: 1px solid var(--border-color);
  border-radius: 16rpx;
  padding: 32rpx;
  margin-bottom: 24rpx;
}

.balance-card .label {
  display: block;
  font-size: 26rpx;
  color: var(--text-secondary);
}

.balance-card .amount {
  display: block;
  margin-top: 8rpx;
  font-size: 48rpx;
  font-weight: 700;
  color: var(--color-primary);
}

.frozen {
  display: block;
  margin-top: 8rpx;
  font-size: 24rpx;
  color: var(--text-secondary);
}

.form-card {
  background: var(--bg-card);
  border: 1px solid var(--border-color);
  border-radius: 16rpx;
  padding: 32rpx;
}

.form-card .label {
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
  margin-bottom: 16rpx;
}

.all-btn {
  background: transparent;
  color: var(--color-primary);
  border: 1px solid var(--color-primary);
  border-radius: 12rpx;
  font-size: 28rpx;
  margin-bottom: 24rpx;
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
