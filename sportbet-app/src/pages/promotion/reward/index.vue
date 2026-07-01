<template>
  <view class="reward-page">
    <view v-if="rewardLoading" class="loading-hint">加载中...</view>

    <view v-for="block in progressList" :key="block.activityId || block.activityName" class="activity-block">
      <view class="hero-card">
        <text class="hero-title">{{ block.activityName || '推荐奖励计划' }}</text>
        <text class="hero-sub">邀请好友即可领取奖励</text>
        <view v-if="block.countdownSeconds != null" class="countdown-row">
          <text class="countdown-label">活动倒计时</text>
          <text class="countdown-value gold">{{ formatCountdown(block.countdownSeconds) }}</text>
        </view>
      </view>

      <view class="progress-card">
        <text class="card-title">我的进度</text>
        <view class="progress-grid">
          <view class="progress-item">
            <text class="p-label">直属会员</text>
            <text class="p-value gold">{{ block.directMemberCount ?? 0 }}人</text>
          </view>
          <view class="progress-item">
            <text class="p-label">达标人数</text>
            <text class="p-value gold">{{ block.qualifiedCount ?? 0 }}人</text>
          </view>
          <view class="progress-item">
            <text class="p-label">预计可获得</text>
            <text class="p-value gold">{{ fmt(block.estimatedRewardAmount) }}元</text>
          </view>
          <view class="progress-item">
            <text class="p-label">最高完成档位</text>
            <text class="p-value">{{ block.highestCompletedLevelName || '—' }}</text>
          </view>
          <view v-if="block.nextLevelName" class="progress-item full">
            <text class="p-label">距离{{ block.nextLevelName }}</text>
            <text class="p-value gold">还差{{ block.referralsGap ?? 0 }}人</text>
          </view>
        </view>
      </view>

      <view class="rules-card">
        <text class="card-title">奖励档位</text>
        <view
          v-for="tier in block.tiers || []"
          :key="tier.configId"
          class="tier-card"
        >
          <view class="tier-head">
            <text class="tier-name">{{ tier.levelName }}</text>
            <text class="tier-status" :class="statusClass(tier.displayStatus)">
              {{ tier.displayStatusLabel }}
            </text>
          </view>
          <view class="tier-row">
            <text class="tier-label">推荐人数</text>
            <text class="tier-value">推荐{{ tier.requiredReferrals }}人</text>
          </view>
          <view class="tier-row">
            <text class="tier-label">流水要求</text>
            <text class="tier-value">每人流水{{ fmt(tier.requiredTurnover) }}</text>
          </view>
          <view class="tier-row">
            <text class="tier-label">奖励金额</text>
            <text class="tier-value gold">奖励{{ fmt(tier.rewardAmount) }}元</text>
          </view>
          <view class="tier-row">
            <text class="tier-label">达标状态</text>
            <text class="tier-value">{{ tier.achievementLabel }}</text>
          </view>
          <button
            v-if="tier.canClaim"
            class="claim-btn"
            :loading="claimingId === tier.configId"
            @click="handleClaim(tier, block.activityId)"
          >
            立即领取
          </button>
        </view>
        <view v-if="!(block.tiers || []).length" class="empty-hint">暂无活动档位</view>
      </view>

      <view v-if="(block.claimedRecords || []).length" class="records-card">
        <text class="card-title">已领取记录</text>
        <view v-for="rec in block.claimedRecords" :key="rec.id" class="record-row">
          <view>
            <text class="rec-level">{{ rec.levelName }}</text>
            <text class="rec-time">{{ rec.applyTime || '' }}</text>
          </view>
          <view class="rec-right">
            <text class="rec-amount gold">{{ fmt(rec.rewardAmount) }}元</text>
            <text class="rec-status">{{ rec.statusLabel }}</text>
          </view>
        </view>
      </view>
    </view>

    <view v-if="!rewardLoading && !progressList.length" class="empty-hint">暂无进行中的推荐活动</view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import { usePromotionStore, useUserStore, formatMoney } from '@sportbet/shared'

const promotionStore = usePromotionStore()
const userStore = useUserStore()
const claimingId = ref(null)

const progressList = computed(() => promotionStore.rewardProgressList)
const rewardLoading = computed(() => promotionStore.rewardLoading)

function fmt(v) {
  const text = formatMoney(v, 'CNY')
  return text === '—' ? text : text.replace('¥', '')
}

function formatCountdown(seconds) {
  const s = Number(seconds) || 0
  const d = Math.floor(s / 86400)
  const h = Math.floor((s % 86400) / 3600)
  const m = Math.floor((s % 3600) / 60)
  if (d > 0) return `${d}天${h}时${m}分`
  if (h > 0) return `${h}时${m}分`
  return `${m}分钟`
}

function statusClass(status) {
  if (status === 'CLAIMABLE') return 'status-claim'
  if (status === 'ISSUED') return 'status-done'
  if (status === 'PENDING_REVIEW') return 'status-pending'
  return ''
}

function ensureLogin() {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return false
  }
  return true
}

async function handleClaim(tier, activityId) {
  if (!tier?.configId) return
  claimingId.value = tier.configId
  try {
    await promotionStore.claimReward(tier.configId, activityId)
    uni.showToast({ title: '已提交审核', icon: 'success' })
  } catch (e) {
    uni.showToast({ title: e?.message || '领取失败', icon: 'none' })
  } finally {
    claimingId.value = null
  }
}

onShow(() => {
  if (!ensureLogin()) return
  promotionStore.fetchRewardData()
})

onPullDownRefresh(async () => {
  await promotionStore.fetchRewardData()
  uni.stopPullDownRefresh()
})
</script>

<style scoped lang="scss">
.reward-page {
  padding: 24rpx;
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
  display: flex;
  flex-direction: column;
  gap: 24rpx;
}

.activity-block {
  display: flex;
  flex-direction: column;
  gap: 24rpx;
}

.hero-card,
.progress-card,
.rules-card,
.records-card {
  background: var(--bg-card);
  border: 1px solid var(--border-color);
  border-radius: 20rpx;
  padding: 28rpx;
  box-shadow: var(--shadow-card);
}

.hero-title {
  display: block;
  font-size: 36rpx;
  font-weight: 700;
  color: var(--color-primary);
}

.hero-sub {
  display: block;
  margin-top: 8rpx;
  font-size: 26rpx;
  color: var(--text-secondary);
}

.countdown-row {
  margin-top: 16rpx;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.countdown-label {
  font-size: 24rpx;
  color: var(--text-secondary);
}

.countdown-value {
  font-size: 28rpx;
  font-weight: 600;
}

.card-title {
  display: block;
  font-size: 32rpx;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 20rpx;
}

.progress-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16rpx;
}

.progress-item {
  background: rgba(212, 175, 55, 0.06);
  border-radius: 12rpx;
  padding: 20rpx;

  &.full {
    grid-column: 1 / -1;
  }
}

.p-label {
  display: block;
  font-size: 24rpx;
  color: var(--text-secondary);
}

.p-value {
  display: block;
  margin-top: 8rpx;
  font-size: 30rpx;
  font-weight: 600;
  color: var(--text-primary);

  &.gold {
    color: var(--color-primary);
  }
}

.tier-card {
  border: 1px solid var(--border-color);
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 20rpx;

  &:last-child {
    margin-bottom: 0;
  }
}

.tier-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16rpx;
}

.tier-name {
  font-size: 30rpx;
  font-weight: 600;
  color: var(--text-primary);
}

.tier-status {
  font-size: 24rpx;
  color: var(--text-secondary);

  &.status-claim { color: #4caf50; }
  &.status-done { color: var(--color-primary); }
  &.status-pending { color: #ff9800; }
}

.tier-row {
  display: flex;
  justify-content: space-between;
  padding: 8rpx 0;
  font-size: 26rpx;
}

.tier-label { color: var(--text-secondary); }
.tier-value { color: var(--text-primary); }
.tier-value.gold { color: var(--color-primary); font-weight: 600; }

.claim-btn {
  margin-top: 16rpx;
  background: linear-gradient(135deg, #d4af37, #b8962e);
  color: #0f1115;
  border: none;
  border-radius: 12rpx;
  font-size: 28rpx;
  font-weight: 600;
}

.record-row {
  display: flex;
  justify-content: space-between;
  padding: 16rpx 0;
  border-bottom: 1px solid var(--border-color);

  &:last-child { border-bottom: none; }
}

.rec-level {
  display: block;
  font-size: 28rpx;
  color: var(--text-primary);
}

.rec-time {
  display: block;
  margin-top: 4rpx;
  font-size: 22rpx;
  color: var(--text-secondary);
}

.rec-right { text-align: right; }

.rec-amount {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
}

.rec-status {
  display: block;
  margin-top: 4rpx;
  font-size: 22rpx;
  color: var(--text-secondary);
}

.gold { color: var(--color-primary); }

.loading-hint,
.empty-hint {
  text-align: center;
  color: var(--text-secondary);
  font-size: 26rpx;
  padding: 40rpx 0;
}
</style>
