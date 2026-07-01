<template>
  <view class="vip-page">
    <view v-if="loading" class="loading-hint">加载中...</view>

    <template v-else-if="center">
      <view class="hero-card">
        <view class="hero-badge">{{ center.levelCode }}</view>
        <text class="hero-title">{{ center.levelName }}</text>
        <text class="hero-sub">累计成长值 {{ center.totalGrowth ?? 0 }}</text>
        <view class="progress-wrap">
          <view class="progress-bar">
            <view class="progress-fill" :style="{ width: (center.progressPercent ?? 0) + '%' }" />
          </view>
          <text v-if="center.nextLevelName" class="progress-text">
            距离{{ center.nextLevelName }}还差 {{ center.growthToNext ?? 0 }} 成长值
          </text>
          <text v-else class="progress-text">已达最高等级</text>
        </view>
      </view>

      <view class="stats-card">
        <view class="stat-item">
          <text class="stat-label">升级奖励</text>
          <text class="stat-value gold">{{ fmt(center.upgradeBonus) }}元</text>
        </view>
        <view class="stat-item">
          <text class="stat-label">返水加成</text>
          <text class="stat-value gold">{{ rebateText }}</text>
        </view>
        <view class="stat-item">
          <text class="stat-label">专属客服</text>
          <text class="stat-value">{{ center.dedicatedCs ? '已开通' : '未开通' }}</text>
        </view>
        <view class="stat-item">
          <text class="stat-label">提现额度</text>
          <text class="stat-value">{{ fmt(center.withdrawAmountLimit) }}</text>
        </view>
      </view>

      <view v-if="(center.claimableRewards || []).length" class="reward-card">
        <text class="card-title">可领取礼金</text>
        <view v-for="item in center.claimableRewards" :key="item.recordId" class="reward-row">
          <view>
            <text class="reward-type">{{ item.rewardTypeLabel }}</text>
            <text class="reward-period">{{ item.rewardPeriod }}</text>
          </view>
          <view class="reward-right">
            <text class="reward-amount gold">{{ fmt(item.rewardAmount) }}元</text>
            <button
              v-if="item.canClaim"
              class="claim-btn"
              :loading="claimingId === item.recordId"
              @click="handleClaim(item.recordId)"
            >
              领取
            </button>
            <text v-else class="blocked-hint">暂不可领</text>
          </view>
        </view>
      </view>

      <view class="privilege-card">
        <text class="card-title">VIP权益</text>
        <view
          v-for="lv in center.allLevels || []"
          :key="lv.levelCode"
          class="level-row"
          :class="{ current: lv.current, achieved: lv.achieved }"
        >
          <view class="level-head">
            <text class="level-code">{{ lv.levelCode }}</text>
            <text class="level-name">{{ lv.levelName }}</text>
            <text v-if="lv.current" class="current-tag">当前</text>
          </view>
          <view class="level-detail">
            <text>成长值 {{ lv.requiredGrowth }}</text>
            <text>周礼金 {{ fmt(lv.weeklyBonus) }}</text>
            <text>月礼金 {{ fmt(lv.monthlyBonus) }}</text>
            <text v-if="lv.dedicatedCs">专属客服</text>
          </view>
        </view>
      </view>

      <view v-if="(center.recentRecords || []).length" class="records-card">
        <text class="card-title">领取记录</text>
        <view v-for="rec in center.recentRecords" :key="rec.id" class="record-row">
          <view>
            <text class="rec-type">{{ rec.rewardTypeLabel }}</text>
            <text class="rec-time">{{ rec.claimTime || rec.issueTime || '' }}</text>
          </view>
          <view class="rec-right">
            <text class="rec-amount gold">{{ fmt(rec.rewardAmount) }}元</text>
            <text class="rec-status">{{ rec.statusLabel }}</text>
          </view>
        </view>
      </view>
    </template>

    <view v-else class="empty-hint">暂无VIP数据</view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow, onPullDownRefresh } from '@dcloudio/uni-app'
import { useUserStore, vipApi } from '@sportbet/shared'

const userStore = useUserStore()
const loading = ref(false)
const center = ref(null)
const claimingId = ref(null)

const rebateText = computed(() => {
  const rate = center.value?.rebateBonusRate
  if (rate == null) return '—'
  return `+${(Number(rate) * 100).toFixed(2)}%`
})

function fmt(v) {
  if (v == null) return '0.00'
  return Number(v).toFixed(2)
}

async function loadCenter() {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return
  }
  loading.value = true
  try {
    const res = await vipApi.getVipCenter()
    center.value = res.data?.data ?? res.data ?? null
  } catch (e) {
    uni.showToast({ title: '加载失败', icon: 'none' })
  } finally {
    loading.value = false
    uni.stopPullDownRefresh()
  }
}

async function handleClaim(recordId) {
  claimingId.value = recordId
  try {
    await vipApi.claimVipReward(recordId)
    uni.showToast({ title: '领取成功', icon: 'success' })
    await loadCenter()
  } catch (e) {
    uni.showToast({ title: e?.message || '领取失败', icon: 'none' })
  } finally {
    claimingId.value = null
  }
}

onShow(loadCenter)
onPullDownRefresh(loadCenter)
</script>

<style scoped>
.vip-page {
  min-height: 100vh;
  padding: 24rpx;
  background: #0f1115;
  color: #e8e8ec;
}
.loading-hint, .empty-hint {
  text-align: center;
  padding: 80rpx 0;
  color: #9a9aa8;
}
.hero-card {
  background: linear-gradient(135deg, #1a1d24 0%, #2a2418 100%);
  border: 1rpx solid #3d3520;
  border-radius: 20rpx;
  padding: 32rpx;
  margin-bottom: 24rpx;
}
.hero-badge {
  display: inline-block;
  background: linear-gradient(90deg, #d4af37, #f0d878);
  color: #1a1200;
  font-weight: 700;
  font-size: 24rpx;
  padding: 6rpx 20rpx;
  border-radius: 8rpx;
  margin-bottom: 12rpx;
}
.hero-title {
  display: block;
  font-size: 40rpx;
  font-weight: 700;
  color: #f0d878;
}
.hero-sub {
  display: block;
  font-size: 26rpx;
  color: #9a9aa8;
  margin-top: 8rpx;
}
.progress-wrap { margin-top: 24rpx; }
.progress-bar {
  height: 12rpx;
  background: #2a2d35;
  border-radius: 6rpx;
  overflow: hidden;
}
.progress-fill {
  height: 100%;
  background: linear-gradient(90deg, #d4af37, #f0d878);
  border-radius: 6rpx;
  transition: width 0.3s;
}
.progress-text {
  display: block;
  font-size: 24rpx;
  color: #9a9aa8;
  margin-top: 12rpx;
}
.stats-card, .reward-card, .privilege-card, .records-card {
  background: #1a1d24;
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 24rpx;
}
.stats-card {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20rpx;
}
.stat-label { display: block; font-size: 24rpx; color: #9a9aa8; }
.stat-value { display: block; font-size: 28rpx; margin-top: 6rpx; }
.gold { color: #d4af37; }
.card-title {
  display: block;
  font-size: 30rpx;
  font-weight: 600;
  margin-bottom: 20rpx;
  color: #f0d878;
}
.reward-row, .record-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20rpx 0;
  border-bottom: 1rpx solid #2a2d35;
}
.reward-type, .rec-type { display: block; font-size: 28rpx; }
.reward-period, .rec-time { display: block; font-size: 22rpx; color: #9a9aa8; margin-top: 4rpx; }
.reward-right, .rec-right { text-align: right; }
.reward-amount, .rec-amount { display: block; font-size: 28rpx; font-weight: 600; }
.claim-btn {
  margin-top: 8rpx;
  font-size: 24rpx;
  background: linear-gradient(90deg, #d4af37, #b8941f);
  color: #1a1200;
  border: none;
  border-radius: 8rpx;
  padding: 8rpx 24rpx;
}
.blocked-hint { font-size: 22rpx; color: #e74c3c; }
.level-row {
  padding: 20rpx;
  border-radius: 12rpx;
  margin-bottom: 12rpx;
  background: #14161b;
  opacity: 0.7;
}
.level-row.current { border: 1rpx solid #d4af37; opacity: 1; }
.level-row.achieved { opacity: 1; }
.level-head { display: flex; align-items: center; gap: 12rpx; }
.level-code { font-weight: 700; color: #d4af37; }
.level-name { font-size: 26rpx; }
.current-tag {
  font-size: 20rpx;
  background: #d4af37;
  color: #1a1200;
  padding: 2rpx 10rpx;
  border-radius: 6rpx;
}
.level-detail {
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
  margin-top: 10rpx;
  font-size: 22rpx;
  color: #9a9aa8;
}
.rec-status { font-size: 22rpx; color: #9a9aa8; }
</style>
