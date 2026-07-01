<template>
  <view class="auth-page">
    <view class="auth-header">
      <text class="brand">SportBet</text>
      <text class="title">欢迎回来</text>
    </view>

    <view class="auth-card">
      <uni-forms ref="formRef" :model="form" :rules="rules">
        <uni-forms-item label="账号" name="account">
          <uni-easyinput v-model="form.account" placeholder="用户名 / 手机号 / 邮箱" />
        </uni-forms-item>
        <uni-forms-item label="密码" name="password">
          <uni-easyinput v-model="form.password" type="password" placeholder="请输入密码" />
        </uni-forms-item>
      </uni-forms>

      <button class="btn-primary" :loading="loading" @click="handleSubmit">登录</button>

      <view class="auth-footer">
        <text class="hint">还没有账号？</text>
        <text class="link" @click="goRegister">立即注册</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useUserStore, useWalletStore, getPlatform } from '@sportbet/shared'

const userStore = useUserStore()
const walletStore = useWalletStore()
const formRef = ref()
const loading = ref(false)

const form = reactive({
  account: '',
  password: '',
})

const rules = {
  account: { rules: [{ required: true, errorMessage: '请输入账号' }] },
  password: { rules: [{ required: true, errorMessage: '请输入密码' }] },
}

async function handleSubmit() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  loading.value = true
  try {
    await userStore.login({
      account: form.account.trim(),
      password: form.password,
    })
    await walletStore.fetchFiatBalance()
    getPlatform().toast('登录成功', 'success')
    uni.switchTab({ url: '/pages/home/index' })
  } catch {
    // request interceptor handles toast
  } finally {
    loading.value = false
  }
}

function goRegister() {
  uni.navigateTo({ url: '/pages/auth/register' })
}
</script>

<style scoped lang="scss">
.auth-page {
  min-height: 100vh;
  padding: calc(80rpx + env(safe-area-inset-top)) 40rpx 40rpx;
  background: var(--bg-page);
}

.auth-header {
  margin-bottom: 60rpx;

  .brand {
    display: block;
    font-size: 40rpx;
    font-weight: 700;
    color: var(--color-primary);
    margin-bottom: 16rpx;
  }

  .title {
    font-size: 48rpx;
    font-weight: 600;
    color: var(--text-primary);
  }
}

.auth-card {
  background: var(--bg-card);
  border-radius: 24rpx;
  padding: 40rpx 32rpx;
  border: 1px solid var(--border-color);
}

.btn-primary {
  margin-top: 32rpx;
  background: var(--color-primary);
  color: #0d0d18;
  border: none;
  border-radius: 12rpx;
  font-size: 32rpx;
  font-weight: 600;
}

.auth-footer {
  display: flex;
  justify-content: center;
  gap: 8rpx;
  margin-top: 32rpx;
  font-size: 28rpx;

  .hint {
    color: var(--text-secondary);
  }

  .link {
    color: var(--color-primary);
  }
}
</style>
