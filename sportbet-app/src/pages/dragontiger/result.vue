<template>
  <view class="result-page">
    <view v-if="loading" class="loading-wrap">
      <uni-load-more status="loading" />
    </view>

    <view v-else-if="result" class="result-body">
      <text class="page-title">龙虎开奖结果</text>
      <text class="order-no">单号 {{ result.orderNo }}</text>

      <view class="deal-stage">
        <view class="side">
          <text class="side-label">龙</text>
          <view class="playing-card" :class="cardClass(result.dragonCard)">
            <text>{{ formatCardCode(result.dragonCard) }}</text>
          </view>
          <text class="rank-hint">点数 {{ result.dragonRank }}</text>
        </view>
        <text class="vs-badge">VS</text>
        <view class="side">
          <text class="side-label">虎</text>
          <view class="playing-card" :class="cardClass(result.tigerCard)">
            <text>{{ formatCardCode(result.tigerCard) }}</text>
          </view>
          <text class="rank-hint">点数 {{ result.tigerRank }}</text>
        </view>
      </view>

      <text class="winner-text">{{ DT_WINNER_LABEL[result.winner] }}</text>
      <text class="settle-text" :class="result.settleStatus === 'WIN' ? 'is-win' : 'is-lose'">
        {{ result.settleStatus === 'WIN' ? '中奖' : '未中' }}
        · 下注 {{ formatMoney(result.totalBet) }}
        · 派彩 {{ formatMoney(result.totalPayout) }}
      </text>

      <view v-if="result.betHits?.length" class="hit-list">
        <text class="hit-title">注单明细</text>
        <view v-for="(hit, i) in result.betHits" :key="i" class="hit-row">
          <text>{{ betLabel(hit.betType) }}</text>
          <text :class="hit.hit ? 'is-win' : ''">
            {{ hit.hit ? `+${formatMoney(hit.payoutAmount)}` : '未中' }}
          </text>
        </view>
      </view>

      <button class="back-btn" @click="goBack">返回</button>
    </view>

    <view v-else class="empty">未找到开奖结果</view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useUserStore, formatMoney } from '@sportbet/shared'
import * as dtApi from '@/api/dragontiger.js'
import {
  DT_WINNER_LABEL,
  betLabel,
  formatCardCode,
  isRedCard,
} from '@/constants/dragontiger.js'

const userStore = useUserStore()
const loading = ref(true)
const result = ref(null)
let orderNo = ''

function cardClass(code) {
  if (!code) return ''
  return isRedCard(code) ? 'is-red' : 'is-black'
}

async function loadResult() {
  loading.value = true
  try {
    const res = await dtApi.getResult(orderNo)
    result.value = res.data.data
  } catch {
    result.value = null
  } finally {
    loading.value = false
  }
}

function goBack() {
  uni.navigateBack({ fail: () => uni.redirectTo({ url: '/pages/dragontiger/index' }) })
}

onLoad(async (query) => {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return
  }
  orderNo = query?.orderNo || ''
  if (!orderNo) {
    loading.value = false
    return
  }
  await loadResult()
})
</script>

<style scoped lang="scss">
.result-page {
  min-height: 100vh;
  padding: 24rpx;
  background: var(--bg-page, #0f1115);
}

.page-title {
  display: block;
  font-size: 40rpx;
  font-weight: 700;
  color: var(--text-primary);
}

.order-no {
  display: block;
  font-size: 24rpx;
  color: var(--text-secondary);
  margin: 8rpx 0 24rpx;
}

.deal-stage {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 32rpx;
  padding: 40rpx;
  background: linear-gradient(135deg, #1a2a1a, #0f1f2f);
  border-radius: 16rpx;
  margin-bottom: 24rpx;
}

.side { text-align: center; }

.side-label {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  margin-bottom: 12rpx;
  color: var(--text-primary);
}

.playing-card {
  width: 120rpx;
  height: 168rpx;
  border-radius: 12rpx;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 36rpx;
  font-weight: 700;
}

.playing-card.is-red { color: #c0392b; }
.playing-card.is-black { color: #2c3e50; }

.rank-hint {
  display: block;
  margin-top: 8rpx;
  font-size: 22rpx;
  color: var(--text-secondary);
}

.vs-badge {
  font-size: 32rpx;
  font-weight: 800;
  color: #f1c40f;
}

.winner-text {
  display: block;
  font-size: 36rpx;
  font-weight: 700;
  text-align: center;
  color: var(--color-primary);
}

.settle-text {
  display: block;
  text-align: center;
  margin: 16rpx 0 24rpx;
  font-size: 28rpx;
  color: var(--text-secondary);
}

.settle-text.is-win { color: var(--color-primary); }

.hit-title {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  margin-bottom: 12rpx;
  color: var(--text-primary);
}

.hit-row {
  display: flex;
  justify-content: space-between;
  padding: 12rpx 0;
  border-bottom: 1px dashed rgba(255, 255, 255, 0.08);
  font-size: 26rpx;
  color: var(--text-secondary);
}

.hit-row .is-win { color: var(--color-primary); }

.back-btn {
  margin-top: 32rpx;
  background: var(--color-primary);
  color: #0a0f0a;
  border-radius: 12rpx;
}

.loading-wrap,
.empty {
  padding: 80rpx;
  text-align: center;
  color: var(--text-secondary);
}
</style>
