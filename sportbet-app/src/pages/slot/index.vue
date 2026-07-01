<template>
  <view class="slot-page">
    <view class="head">
      <text class="title">SportBet Classic 3×3</text>
      <text class="sub">服务端 RNG · SL* 订单</text>
      <text class="state" :class="`state--${slotStore.uiState.toLowerCase()}`">{{ stateLabel }}</text>
    </view>

    <SlotReelMachine
      :ui-state="slotStore.uiState"
      :final-grid="slotStore.finalGrid"
      :payline-hits="slotStore.paylineHits"
      :scatter-count="slotStore.scatterCount"
      :wild-count="slotStore.wildCount"
    />

    <view class="bet-panel">
      <text class="field-label">下注金额</text>
      <uni-easyinput
        v-model="betInput"
        type="digit"
        :disabled="isBusy"
        placeholder="1 - 10000"
      />
      <view class="quick-row">
        <button v-for="n in quickBets" :key="n" size="mini" class="quick-btn" :disabled="isBusy" @click="betInput = String(n)">{{ n }}</button>
      </view>
      <button class="spin-btn" :loading="slotStore.uiState === 'SPINNING'" :disabled="isBusy" @click="handleSpin">
        {{ spinLabel }}
      </button>
    </view>

    <view v-if="slotStore.lastResult" class="result-brief" @click="goResult">
      <text>订单 {{ slotStore.orderNo }}</text>
      <text>派彩 {{ formatMoney(slotStore.winAmount) }} · ×{{ slotStore.totalMultiplier }}</text>
      <text class="link">查看详情 ›</text>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { useUserStore, useWalletStore, formatMoney } from '@sportbet/shared'
import * as slotApi from '@/api/slot.js'
import { useSlotStore, REEL_SLOT_STATES } from '@/store/slot.js'
import SlotReelMachine from '@/components/slot/SlotReelMachine.vue'

const userStore = useUserStore()
const walletStore = useWalletStore()
const slotStore = useSlotStore()

const betInput = ref('100')
const quickBets = [10, 50, 100, 500]

const isBusy = computed(() =>
  slotStore.uiState === REEL_SLOT_STATES.SPINNING || slotStore.uiState === REEL_SLOT_STATES.STOPPING,
)

const stateLabel = computed(() => {
  const map = {
    IDLE: '就绪',
    SPINNING: 'SPINNING',
    STOPPING: 'STOPPING',
    SETTLED: 'SETTLED',
  }
  return map[slotStore.uiState] || slotStore.uiState
})

const spinLabel = computed(() => {
  if (slotStore.uiState === REEL_SLOT_STATES.SPINNING) return '转动中…'
  if (slotStore.uiState === REEL_SLOT_STATES.STOPPING) return '停轴中…'
  return 'SPIN'
})

onShow(() => {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return
  }
  walletStore.fetchFiatBalance()
})

function wait(ms) {
  return new Promise((r) => setTimeout(r, ms))
}

async function handleSpin() {
  if (isBusy.value) return
  const bet = Number(betInput.value)
  if (!bet || bet < 1) {
    uni.showToast({ title: '请输入有效金额', icon: 'none' })
    return
  }

  slotStore.setUiState(REEL_SLOT_STATES.SPINNING)
  try {
    const res = await slotApi.reelSpin({
      gameType: 'CLASSIC_3X3',
      betAmount: bet,
      idempotentKey: `SL_APP_${Date.now()}`,
    })
    const data = res.data.data
    if (!data?.orderNo?.startsWith('SL')) {
      throw new Error('无效订单')
    }
    slotStore.applySpinResult(data)
    slotStore.setUiState(REEL_SLOT_STATES.STOPPING)
    await wait(3 * 520 + 200)
    slotStore.setUiState(REEL_SLOT_STATES.SETTLED)
    await walletStore.fetchFiatBalance()
    uni.showToast({
      title: data.settleStatus === 'WIN' ? '恭喜中奖' : '已结算',
      icon: 'none',
    })
  } catch (err) {
    slotStore.setUiState(REEL_SLOT_STATES.IDLE)
    uni.showToast({ title: err?.message || 'Spin 失败', icon: 'none' })
  }
}

function goResult() {
  if (!slotStore.orderNo) return
  uni.navigateTo({ url: `/pages/slot/result?orderNo=${slotStore.orderNo}` })
}
</script>

<style scoped lang="scss">
.slot-page {
  min-height: 100vh;
  padding: 24rpx;
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
  background: var(--bg-page, #0f1115);
}

.head {
  margin-bottom: 24rpx;
}

.title {
  display: block;
  font-size: 36rpx;
  font-weight: 700;
  color: var(--text-primary);
}

.sub {
  display: block;
  margin-top: 8rpx;
  font-size: 24rpx;
  color: var(--text-secondary);
}

.state {
  display: inline-block;
  margin-top: 12rpx;
  padding: 6rpx 16rpx;
  border-radius: 999rpx;
  font-size: 22rpx;
  font-weight: 700;

  &--spinning { background: rgba(255, 180, 0, 0.2); color: #ffb400; }
  &--stopping { background: rgba(100, 160, 255, 0.2); color: #7eb6ff; }
  &--settled { background: rgba(0, 230, 118, 0.15); color: var(--color-primary); }
  &--idle { background: rgba(255, 255, 255, 0.08); color: var(--text-secondary); }
}

.bet-panel {
  margin-top: 28rpx;
  padding: 24rpx;
  background: var(--bg-elevated);
  border-radius: 16rpx;
}

.field-label {
  display: block;
  margin-bottom: 12rpx;
  font-size: 24rpx;
  color: var(--text-secondary);
}

.quick-row {
  display: flex;
  gap: 12rpx;
  margin: 16rpx 0;
}

.quick-btn {
  background: rgba(255, 255, 255, 0.06);
  color: var(--text-primary);
}

.spin-btn {
  width: 100%;
  margin-top: 8rpx;
  background: var(--color-primary);
  color: #0a0f0a;
  font-weight: 700;
}

.result-brief {
  margin-top: 24rpx;
  padding: 20rpx;
  background: rgba(0, 230, 118, 0.08);
  border-radius: 12rpx;
  font-size: 24rpx;
  color: var(--text-secondary);

  text {
    display: block;
    margin-bottom: 6rpx;
  }

  .link {
    color: var(--color-primary);
    margin-top: 8rpx;
  }
}
</style>
