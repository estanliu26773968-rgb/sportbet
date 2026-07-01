<template>
  <view class="auth-page">
    <view class="auth-header">
      <text class="brand">SportBet</text>
      <text class="title">创建账号</text>
    </view>

    <view class="auth-card">
      <uni-forms ref="formRef" :model="form" :rules="rules">
        <uni-forms-item label="用户名" name="username">
          <uni-easyinput v-model="form.username" placeholder="请输入用户名" />
        </uni-forms-item>
        <uni-forms-item label="密码" name="password">
          <uni-easyinput v-model="form.password" type="password" placeholder="至少 6 位" />
        </uni-forms-item>
        <uni-forms-item label="邀请码" name="inviteCode">
          <uni-easyinput v-model="form.inviteCode" placeholder="选填" />
        </uni-forms-item>
      </uni-forms>

      <button class="btn-primary" :loading="loading" @click="handleSubmit">注册</button>

      <view class="auth-footer">
        <text class="hint">已有账号？</text>
        <text class="link" @click="goLogin">去登录</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useUserStore, getPlatform } from '@sportbet/shared'

const userStore = useUserStore()
const formRef = ref()
const loading = ref(false)

const form = reactive({
  username: '',
  password: '',
  inviteCode: '',
})

const rules = {
  username: { rules: [{ required: true, errorMessage: '请输入用户名' }] },
  password: {
    rules: [
      { required: true, errorMessage: '请输入密码' },
      { minLength: 6, errorMessage: '密码至少 6 位' },
    ],
  },
}

async function handleSubmit() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  loading.value = true
  try {
    await userStore.register({
      username: form.username.trim(),
      password: form.password,
      inviteCode: form.inviteCode.trim() || undefined,
    })
    getPlatform().toast('注册成功，请登录', 'success')
    uni.redirectTo({
      url: `/pages/auth/login?account=${encodeURIComponent(form.username.trim())}`,
    })
  } catch {
    // handled by request
  } finally {
    loading.value = false
  }
}

function goLogin() {
  uni.navigateBack()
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
