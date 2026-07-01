<template>
  <view class="promotion-page">
    <view class="invite-card">
      <text class="card-title">我的推广</text>
      <view class="invite-row">
        <text class="label">邀请码</text>
        <text class="value gold">{{ team.inviteCode || '—' }}</text>
        <text class="copy-btn" @click="copyText(team.inviteCode)">复制</text>
      </view>
      <view class="invite-row">
        <text class="label">邀请链接</text>
        <text class="value link">{{ team.inviteLink || '—' }}</text>
        <text class="copy-btn" @click="copyText(team.inviteLink)">复制</text>
      </view>
      <view class="qr-placeholder">
        <text>推广二维码</text>
        <text class="qr-hint">{{ team.qrCodeUrl ? '扫码注册' : '登录后生成' }}</text>
      </view>
    </view>

    <view class="stats-grid">
      <view v-for="item in statItems" :key="item.label" class="stat-card">
        <text class="stat-value">{{ item.value }}</text>
        <text class="stat-label">{{ item.label }}</text>
      </view>
    </view>

    <view class="commission-card">
      <text class="card-title">推广佣金</text>
      <view class="commission-row">
        <view>
          <text class="sub-label">累计佣金</text>
          <text class="gold big">{{ fmt(team.totalCommission) }}</text>
        </view>
        <view>
          <text class="sub-label">今日佣金</text>
          <text class="gold big">{{ fmt(team.todayCommission) }}</text>
        </view>
      </view>
    </view>

    <view class="menu-card">
      <text class="card-title">报表中心</text>
      <view
        v-for="menu in PROMOTION_REPORT_MENUS"
        :key="menu.key"
        class="menu-item"
        @click="goReport(menu)"
      >
        <text>{{ menu.label }}</text>
        <text class="arrow">›</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed } from 'vue'
import { onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import {
  usePromotionStore,
  useUserStore,
  formatMoney,
  PROMOTION_REPORT_MENUS,
} from '@sportbet/shared'

const promotionStore = usePromotionStore()
const userStore = useUserStore()
const team = computed(() => promotionStore.team)

const statItems = computed(() => [
  { label: '直属会员', value: team.value.directMemberCount ?? 0 },
  { label: '团队人数', value: team.value.teamCount ?? 0 },
  { label: '今日新增', value: team.value.todayNewMembers ?? 0 },
  { label: '活跃会员', value: team.value.activeMemberCount ?? 0 },
])

function fmt(v) {
  return formatMoney(v, 'CNY')
}

function ensureLogin() {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return false
  }
  return true
}

function copyText(text) {
  if (!text) {
    uni.showToast({ title: '暂无可复制内容', icon: 'none' })
    return
  }
  uni.setClipboardData({
    data: text,
    success: () => uni.showToast({ title: '已复制', icon: 'success' }),
  })
}

function goReport(menu) {
  if (menu.route) {
    uni.navigateTo({ url: menu.route })
  }
}

onShow(() => {
  if (!ensureLogin()) return
  promotionStore.fetchTeam()
})

onPullDownRefresh(async () => {
  await promotionStore.fetchTeam()
  uni.stopPullDownRefresh()
})
</script>

<style scoped lang="scss">
.promotion-page {
  padding: 24rpx;
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
  display: flex;
  flex-direction: column;
  gap: 24rpx;
}

.invite-card,
.commission-card,
.menu-card {
  background: var(--bg-card);
  border: 1px solid var(--border-color);
  border-radius: 20rpx;
  padding: 28rpx;
  box-shadow: var(--shadow-card);
}

.card-title {
  display: block;
  font-size: 32rpx;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 20rpx;
}

.invite-row {
  display: flex;
  align-items: center;
  gap: 12rpx;
  margin-bottom: 16rpx;
  font-size: 26rpx;
}

.label {
  color: var(--text-secondary);
  width: 120rpx;
  flex-shrink: 0;
}

.value {
  flex: 1;
  color: var(--text-primary);
  word-break: break-all;

  &.gold {
    color: var(--color-primary);
    font-weight: 600;
  }

  &.link {
    font-size: 22rpx;
  }
}

.copy-btn {
  color: var(--color-primary);
  font-size: 24rpx;
}

.qr-placeholder {
  margin-top: 12rpx;
  padding: 40rpx;
  border: 1px dashed var(--border-color);
  border-radius: 16rpx;
  text-align: center;
  color: var(--text-secondary);
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16rpx;
}

.stat-card {
  background: var(--bg-card);
  border: 1px solid var(--border-color);
  border-radius: 16rpx;
  padding: 24rpx;
  text-align: center;
  box-shadow: var(--shadow-card);
}

.stat-value {
  display: block;
  font-size: 40rpx;
  font-weight: 700;
  color: var(--color-primary);
}

.stat-label {
  display: block;
  margin-top: 8rpx;
  font-size: 24rpx;
  color: var(--text-secondary);
}

.commission-row {
  display: flex;
  justify-content: space-between;
  gap: 24rpx;
}

.sub-label {
  display: block;
  font-size: 24rpx;
  color: var(--text-secondary);
  margin-bottom: 8rpx;
}

.gold.big {
  font-size: 36rpx;
  font-weight: 700;
  color: var(--color-primary);
}

.menu-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 24rpx 0;
  border-bottom: 1px solid var(--border-color);
  font-size: 28rpx;
  color: var(--text-primary);

  &:last-child {
    border-bottom: none;
  }
}

.arrow {
  color: var(--text-secondary);
}
</style>
