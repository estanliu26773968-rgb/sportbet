<template>
  <view class="result-page">
    <view v-if="loading" class="loading">
      <uni-load-more status="loading" />
    </view>

    <template v-else-if="settlement">
      <text class="order-no">{{ settlement.orderNo }}</text>
      <text class="outcome" :class="`outcome--${tone}`">{{ outcomeLabel }}</text>

      <view class="stats">
        <view class="row"><text>下注</text><text>{{ formatMoney(settlement.betAmount) }}</text></view>
        <view class="row"><text>有效投注</text><text>{{ formatMoney(settlement.effectiveBet) }}</text></view>
        <view class="row win"><text>派彩</text><text>{{ formatMoney(settlement.payoutAmount) }}</text></view>
        <view class="row"><text>倍率</text><text>×{{ settlement.totalMultiplier }}</text></view>
      </view>

      <view class="detail">
        <text>结算：{{ settlement.settleStatus }}</text>
        <text>结果：{{ settlement.handOutcome }}</text>
      </view>

      <button class="btn-back" @click="goPlay">再玩一局</button>
    </template>

    <view v-else class="empty">订单不存在</view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useUserStore, formatMoney } from '@sportbet/shared'
import * as blackjackApi from '@/api/blackjack.js'
import { BJ_OUTCOME_LABEL } from '@/constants/blackjack.js'

const userStore = useUserStore()
const settlement = ref(null)
const loading = ref(false)
let orderNo = ''

const outcomeLabel = computed(() =>
  BJ_OUTCOME_LABEL[settlement.value?.handOutcome] || settlement.value?.handOutcome || '—',
)

const tone = computed(() => {
  const s = settlement.value?.handOutcome || settlement.value?.settleStatus
  if (s === 'WIN' || s === 'BLACKJACK') return 'win'
  if (s === 'PUSH') return 'push'
  return 'lose'
})

async function loadOrder() {
  if (!orderNo) return
  loading.value = true
  try {
    const res = await blackjackApi.getResult(orderNo)
    settlement.value = res.data.data
  } finally {
    loading.value = false
  }
}

function goPlay() {
  uni.navigateBack({ fail: () => uni.redirectTo({ url: '/pages/blackjack/index' }) })
}

onLoad((query) => {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return
  }
  orderNo = query?.orderNo || ''
  loadOrder()
})
</script>

<style scoped lang="scss">
.result-page {
  min-height: 100vh;
  padding: 24rpx;
  background: var(--bg-page, #0f1115);
}

.order-no {
  display: block;
  font-size: 26rpx;
  color: var(--text-primary);
  word-break: break-all;
}

.outcome {
  display: block;
  margin: 16rpx 0 24rpx;
  font-size: 48rpx;
  font-weight: 800;

  &--win { color: var(--color-primary); }
  &--push { color: #90a4ae; }
  &--lose { color: #ef5350; }
}

.stats {
  padding: 20rpx;
  background: var(--bg-elevated);
  border-radius: 12rpx;
}

.row {
  display: flex;
  justify-content: space-between;
  padding: 8rpx 0;
  font-size: 26rpx;
  color: var(--text-secondary);

  &.win text:last-child {
    color: var(--color-primary);
    font-weight: 700;
  }
}

.detail {
  margin-top: 20rpx;
  font-size: 24rpx;
  color: var(--text-secondary);

  text {
    display: block;
    margin-bottom: 6rpx;
  }
}

.btn-back {
  width: 100%;
  margin-top: 32rpx;
  background: var(--color-primary);
  color: #0a0f0a;
}

.loading,
.empty {
  padding: 80rpx;
  text-align: center;
  color: var(--text-secondary);
}
</style>
