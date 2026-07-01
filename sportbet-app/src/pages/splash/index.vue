<template>
  <view class="splash">
    <view class="logo-wrap">
      <text class="logo-text">SportBet</text>
      <text class="logo-sub">用户端</text>
    </view>
    <uni-load-more status="loading" :content-text="{ contentrefresh: '加载中...' }" />
  </view>
</template>

<script setup>
import { onMounted } from 'vue'
import { useUserStore } from '@sportbet/shared'

onMounted(() => {
  const userStore = useUserStore()
  userStore.restoreFromStorage()

  setTimeout(() => {
    if (userStore.isLogin) {
      uni.switchTab({ url: '/pages/home/index' })
    } else {
      uni.reLaunch({ url: '/pages/auth/login' })
    }
  }, 1200)
})
</script>

<style scoped lang="scss">
.splash {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: linear-gradient(160deg, #0d0d18 0%, #12121f 50%, #1a1a2e 100%);
  padding-top: env(safe-area-inset-top);
}

.logo-wrap {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-bottom: 80rpx;
}

.logo-text {
  font-size: 64rpx;
  font-weight: 700;
  color: #00e676;
  letter-spacing: 4rpx;
}

.logo-sub {
  margin-top: 16rpx;
  font-size: 28rpx;
  color: #8b8b9e;
}
</style>
