<template>
  <view class="profile-page">
    <view class="user-card">
      <view class="avatar"><text>{{ avatarLetter }}</text></view>
      <view class="user-info">
        <text class="username">{{ userStore.username || '玩家' }}</text>
        <text class="user-id">ID: {{ userStore.userId || '—' }}</text>
      </view>
    </view>

    <view class="menu-list">
      <view class="menu-item" @click="goOrders">
        <text>注单中心</text>
        <text class="arrow">›</text>
      </view>
      <view class="menu-item" @click="goReport">
        <text>个人报表</text>
        <text class="arrow">›</text>
      </view>
      <view
        v-for="item in PROFILE_MENU_ITEMS"
        :key="item.key"
        class="menu-item"
        :class="{ soon: item.soon }"
        @click="handleMenu(item)"
      >
        <text>{{ item.label }}</text>
        <text v-if="item.soon" class="badge">即将上线</text>
        <text v-else class="arrow">›</text>
      </view>
    </view>

    <button class="btn-logout" @click="handleLogout">退出登录</button>
  </view>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { useUserStore, getPlatform, PROFILE_MENU_ITEMS } from '@sportbet/shared'

const userStore = useUserStore()
const avatarLetter = computed(() => (userStore.username || '?').charAt(0).toUpperCase())

function ensureLogin() {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return false
  }
  return true
}

function goOrders() {
  uni.navigateTo({ url: '/pages/orders/index' })
}

function goReport() {
  uni.navigateTo({ url: '/pages/profile/report/index' })
}

function handleMenu(item) {
  if (item.soon) {
    uni.showToast({ title: `${item.label}即将上线`, icon: 'none' })
    return
  }
  if (item.route) {
    uni.navigateTo({ url: item.route })
  }
}

async function handleLogout() {
  await userStore.logout()
  getPlatform().toast('已退出登录', 'success')
  uni.reLaunch({ url: '/pages/auth/login' })
}

onShow(() => {
  if (!ensureLogin()) return
  userStore.fetchUserCenter().catch(() => {})
})

onMounted(() => ensureLogin())
</script>

<style scoped lang="scss">
.profile-page {
  padding: 24rpx;
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
}

.user-card {
  display: flex;
  align-items: center;
  gap: 24rpx;
  background: linear-gradient(135deg, #2a2218, var(--bg-card));
  border-radius: 20rpx;
  padding: 32rpx;
  border: 1px solid var(--border-color);
  margin-bottom: 32rpx;
  box-shadow: var(--shadow-card);
}

.avatar {
  width: 100rpx;
  height: 100rpx;
  border-radius: 50%;
  background: rgba(212, 175, 55, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 40rpx;
  font-weight: 700;
  color: var(--color-primary);
}

.username {
  display: block;
  font-size: 36rpx;
  font-weight: 600;
  color: var(--text-primary);
}

.user-id {
  display: block;
  margin-top: 8rpx;
  font-size: 24rpx;
  color: var(--text-secondary);
}

.menu-list {
  background: var(--bg-card);
  border-radius: 20rpx;
  overflow: hidden;
  border: 1px solid var(--border-color);
  margin-bottom: 48rpx;
}

.menu-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 32rpx;
  border-bottom: 1px solid var(--border-color);
  font-size: 30rpx;
  color: var(--text-primary);

  &:last-child {
    border-bottom: none;
  }
}

.arrow {
  color: var(--text-secondary);
  font-size: 36rpx;
}

.badge {
  font-size: 22rpx;
  color: var(--color-warning);
}

.btn-logout {
  background: transparent;
  color: var(--color-danger);
  border: 1px solid var(--color-danger);
  border-radius: 12rpx;
}
</style>
