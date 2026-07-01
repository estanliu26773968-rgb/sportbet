<template>
  <view class="team-page">
    <view v-if="teamLoading" class="loading-hint">加载中...</view>
    <template v-else-if="report">
      <view class="stats-grid">
        <view v-for="item in statItems" :key="item.label" class="stat-card">
          <text class="stat-value">{{ item.value }}</text>
          <text class="stat-label">{{ item.label }}</text>
        </view>
      </view>

      <view class="summary-card">
        <text class="card-title">资金与投注</text>
        <view v-for="item in fundItems" :key="item.label" class="summary-row">
          <text class="label">{{ item.label }}</text>
          <text class="value gold">{{ item.value }}</text>
        </view>
      </view>

      <view class="commission-card">
        <text class="card-title">佣金概况</text>
        <view class="commission-row">
          <view>
            <text class="sub-label">累计佣金</text>
            <text class="gold big">{{ fmt(report.totalCommission) }}</text>
          </view>
          <view>
            <text class="sub-label">待结算佣金</text>
            <text class="gold big">{{ fmt(report.pendingCommission) }}</text>
          </view>
        </view>
      </view>

      <view v-if="(report.members || []).length" class="member-card">
        <text class="card-title">团队成员</text>
        <view v-for="m in report.members" :key="m.userId" class="member-row">
          <view>
            <text class="member-name">{{ m.username || m.userId }}</text>
            <text class="member-level">{{ m.levelDesc }}</text>
          </view>
          <text class="member-time">{{ m.bindAt || '' }}</text>
        </view>
      </view>
    </template>
    <view v-else class="empty-hint">暂无团队数据</view>
  </view>
</template>

<script setup>
import { computed } from 'vue'
import { onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import { usePromotionStore, useUserStore, formatMoney } from '@sportbet/shared'

const promotionStore = usePromotionStore()
const userStore = useUserStore()

const report = computed(() => promotionStore.teamReport)
const teamLoading = computed(() => promotionStore.teamLoading)

const statItems = computed(() => {
  const r = report.value || {}
  return [
    { label: '直属人数', value: r.directCount ?? 0 },
    { label: '团队总人数', value: r.teamCount ?? 0 },
    { label: '今日新增', value: r.todayNew ?? 0 },
    { label: '活跃人数', value: r.activeCount ?? 0 },
  ]
})

const fundItems = computed(() => {
  const r = report.value || {}
  return [
    { label: '总充值', value: fmt(r.totalRecharge) },
    { label: '总提现', value: fmt(r.totalWithdraw) },
    { label: '总投注', value: fmt(r.totalBet) },
    { label: '总输赢', value: fmt(r.totalWinLoss) },
  ]
})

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

onShow(() => {
  if (!ensureLogin()) return
  promotionStore.fetchTeamReport()
})

onPullDownRefresh(async () => {
  await promotionStore.fetchTeamReport()
  uni.stopPullDownRefresh()
})
</script>

<style scoped lang="scss">
.team-page {
  padding: 24rpx;
  display: flex;
  flex-direction: column;
  gap: 24rpx;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16rpx;
}

.stat-card, .summary-card, .commission-card, .member-card {
  background: var(--bg-card);
  border: 1px solid var(--border-color);
  border-radius: 20rpx;
  padding: 28rpx;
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

.card-title {
  display: block;
  font-size: 32rpx;
  font-weight: 600;
  margin-bottom: 16rpx;
  color: var(--text-primary);
}

.summary-row {
  display: flex;
  justify-content: space-between;
  padding: 12rpx 0;
  font-size: 28rpx;
}

.label { color: var(--text-secondary); }
.value.gold { color: var(--color-primary); font-weight: 600; }

.commission-row {
  display: flex;
  justify-content: space-between;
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

.member-row {
  display: flex;
  justify-content: space-between;
  padding: 16rpx 0;
  border-bottom: 1px solid var(--border-color);
  &:last-child { border-bottom: none; }
}

.member-name { display: block; font-size: 28rpx; color: var(--text-primary); }
.member-level { display: block; font-size: 22rpx; color: var(--text-secondary); }
.member-time { font-size: 22rpx; color: var(--text-secondary); }

.loading-hint, .empty-hint {
  text-align: center;
  color: var(--text-secondary);
  padding: 60rpx 0;
}
</style>
