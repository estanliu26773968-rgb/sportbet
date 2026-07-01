<template>
  <view class="slip-page">
    <scroll-view scroll-y class="legs-scroll">
      <view v-if="legs.length" class="legs-list">
        <view v-for="(leg, index) in legs" :key="leg.oddsId" class="leg-card">
          <view class="leg-head">
            <text class="leg-index">{{ index + 1 }}</text>
            <text class="leg-remove" @click="removeLeg(leg.oddsId)">移除</text>
          </view>
          <text class="leg-match">{{ legMatchTitle(leg) }}</text>
          <text class="leg-market">{{ leg.marketTypeDesc || leg.marketType }}</text>
          <text class="leg-pick">
            {{ leg.selectionDesc || leg.selection }} @ {{ formatOdds(leg.odds) }}
          </text>
        </view>
      </view>
      <view v-else class="empty">
        <text>串关至少选择 2 场</text>
        <button class="btn-link" @click="goSelect">去选盘</button>
      </view>
    </scroll-view>

    <view v-if="legs.length" class="slip-footer">
      <view v-if="legs.length < 2" class="hint warn">还需选择 {{ 2 - legs.length }} 场</view>
      <view v-else class="hint">已选 {{ legs.length }} 场 · 总赔率 {{ formatOdds(totalOdds) }}</view>

      <view class="field">
        <text class="field-label">投注金额</text>
        <uni-easyinput v-model="stakeInput" type="digit" placeholder="最低 10" />
      </view>

      <view class="quick-stakes">
        <button v-for="n in quickStakes" :key="n" size="mini" class="quick-btn" @click="stakeInput = String(n)">{{ n }}</button>
      </view>

      <view class="summary">
        <view class="row"><text>预计可赢</text><text class="win">{{ formatMoney(potentialWin) }}</text></view>
        <view class="row"><text>可用余额</text><text>{{ formatMoney(walletStore.availableBalance) }}</text></view>
      </view>

      <button class="btn-submit" :loading="submitting" :disabled="!canPlace" @click="handleSubmit">
        确认串关 · {{ formatMoney(potentialWin) }}
      </button>
      <button class="btn-clear" @click="handleClear">清空串关</button>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { onShow } from '@dcloudio/uni-app'
import { sportsbookApi, useOddsStore, useUserStore, useWalletStore, formatMoney } from '@sportbet/shared'
import * as parlayApi from '@/api/parlay.js'
import { useParlayStore } from '@/store/parlay.js'

const userStore = useUserStore()
const walletStore = useWalletStore()
const oddsStore = useOddsStore()
const parlayStore = useParlayStore()
const { legs, totalOdds, canPlace } = storeToRefs(parlayStore)

const stakeInput = ref('100')
const submitting = ref(false)
const quickStakes = [10, 20, 50, 100]

const stake = computed(() => Number(stakeInput.value) || 0)
const potentialWin = computed(() => parlayStore.calcPotentialWin(stake.value))

onShow(() => {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return
  }
  walletStore.fetchFiatBalance()
})

function formatOdds(value) {
  if (value == null) return '—'
  return Number(value).toFixed(2)
}

function legMatchTitle(leg) {
  const match = oddsStore.getMatchById(leg.matchId)
  if (match?.homeTeam && match?.awayTeam) return `${match.homeTeam} vs ${match.awayTeam}`
  return `赛事 #${leg.matchId}`
}

function removeLeg(oddsId) {
  parlayStore.removeLeg(oddsId)
}

function handleClear() {
  parlayStore.clearLegs()
}

function goSelect() {
  uni.navigateTo({ url: '/pages/parlay/index' })
}

function genIdempotentKey() {
  return `PL_APP_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`
}

async function fetchAuthoritativeOdd(matchId, oddsId) {
  const res = await sportsbookApi.getOdds(matchId)
  const list = res.data.data ?? []
  const apiOdd = list.find((item) => item.oddsId === oddsId)
  if (apiOdd) oddsStore.mergeApiOdd(apiOdd)
  return apiOdd || null
}

function resolveBetType(validatedLegs) {
  const types = [...new Set(validatedLegs.map((item) => item.betType || 'PRE_MATCH'))]
  if (types.length > 1) return null
  return types[0] || 'PRE_MATCH'
}

async function handleSubmit() {
  if (!canPlace.value) {
    uni.showToast({ title: '串关至少需要 2 场', icon: 'none' })
    return
  }
  if (stake.value < 10) {
    uni.showToast({ title: '最低投注 10', icon: 'none' })
    return
  }

  submitting.value = true
  try {
    const validatedLegs = []
    for (const leg of legs.value) {
      const apiOdd = await fetchAuthoritativeOdd(leg.matchId, leg.oddsId)
      if (!apiOdd) {
        uni.showToast({ title: '盘口已失效', icon: 'none' })
        return
      }
      if (apiOdd.status !== 0 && apiOdd.status !== undefined) {
        uni.showToast({ title: '盘口不可投注', icon: 'none' })
        return
      }
      validatedLegs.push({
        oddsId: apiOdd.oddsId,
        oddsValue: apiOdd.odds,
        oddsVersion: apiOdd.version,
        betType: apiOdd.betType,
      })
    }

    const betType = resolveBetType(validatedLegs)
    if (!betType) {
      uni.showToast({ title: '串关类型需一致', icon: 'none' })
      return
    }

    const res = await parlayApi.placeParlay({
      betType,
      stakeAmount: stake.value,
      legs: validatedLegs.map(({ oddsId, oddsValue, oddsVersion }) => ({
        oddsId, oddsValue, oddsVersion,
      })),
      idempotentKey: genIdempotentKey(),
      oddsChangePolicy: 'REQUIRE_RECONFIRM',
    })

    const result = res.data.data
    parlayStore.setLastOrder(result.orderNo, result.status)
    parlayStore.clearLegs()
    await walletStore.fetchFiatBalance()
    uni.showToast({ title: '串关提交成功', icon: 'success' })
    uni.navigateTo({ url: `/pages/parlay/orders?orderNo=${result.orderNo}` })
  } catch {
    // request interceptor handles toast
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped lang="scss">
.slip-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: var(--bg-page, #0f1115);
}

.legs-scroll {
  flex: 1;
  max-height: 50vh;
  padding: 24rpx;
}

.legs-list {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.leg-card {
  padding: 20rpx;
  background: var(--bg-elevated, #161625);
  border-radius: 16rpx;
}

.leg-head {
  display: flex;
  justify-content: space-between;
  margin-bottom: 8rpx;
}

.leg-index {
  width: 36rpx;
  height: 36rpx;
  line-height: 36rpx;
  text-align: center;
  border-radius: 50%;
  background: rgba(0, 230, 118, 0.15);
  color: var(--color-primary);
  font-size: 22rpx;
  font-weight: 700;
}

.leg-remove {
  font-size: 24rpx;
  color: var(--text-secondary);
}

.leg-match {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  color: var(--text-primary);
}

.leg-market,
.leg-pick {
  display: block;
  font-size: 24rpx;
  color: var(--text-secondary);
  margin-top: 4rpx;
}

.slip-footer {
  padding: 24rpx;
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
  background: #161625;
  border-top: 2rpx solid rgba(255, 255, 255, 0.06);
}

.hint {
  font-size: 24rpx;
  color: var(--text-secondary);
  margin-bottom: 16rpx;

  &.warn { color: #fbbf24; }
}

.field {
  margin-bottom: 16rpx;
}

.field-label {
  display: block;
  font-size: 24rpx;
  color: var(--text-secondary);
  margin-bottom: 8rpx;
}

.quick-stakes {
  display: flex;
  gap: 12rpx;
  margin-bottom: 16rpx;
}

.quick-btn {
  background: var(--bg-elevated);
  color: var(--text-primary);
}

.summary {
  margin-bottom: 20rpx;
  padding: 16rpx;
  background: var(--bg-elevated);
  border-radius: 12rpx;
}

.row {
  display: flex;
  justify-content: space-between;
  font-size: 26rpx;
  color: var(--text-secondary);
  padding: 6rpx 0;

  .win {
    color: var(--color-primary);
    font-weight: 700;
  }
}

.btn-submit {
  width: 100%;
  margin-bottom: 12rpx;
  background: var(--color-primary);
  color: #0a0f0a;
}

.btn-clear {
  width: 100%;
  background: transparent;
  color: var(--text-secondary);
  border: 2rpx solid rgba(255, 255, 255, 0.1);
}

.empty {
  text-align: center;
  padding: 80rpx 0;
  color: var(--text-secondary);
}

.btn-link {
  margin-top: 20rpx;
  background: var(--color-primary);
  color: #0a0f0a;
}
</style>
