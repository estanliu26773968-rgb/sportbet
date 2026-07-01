<template>
  <view class="play-page">
    <view class="play-header">
      <text class="table-title">{{ rlStore.table?.tableName || '欧式轮盘' }}</text>
      <text class="table-limit">
        限红 {{ formatMoney(rlStore.table?.minBet) }} - {{ formatMoney(rlStore.table?.maxBet) }}
      </text>
      <text class="wallet-chip">余额 {{ formatMoney(walletStore.availableBalance) }}</text>
    </view>

    <RouletteWheel
      :spinning="rlStore.spinning"
      :result-number="rlStore.result?.spinResult ?? null"
    />

    <RouletteBoard
      :selected-zones="rlStore.selectedZones"
      :chip-amount="rlStore.chipAmount"
      :straight-number="rlStore.straightNumber"
      :pending-bets="rlStore.pendingBets"
      :total-pending="rlStore.totalPending"
      :disabled="rlStore.spinning || rlStore.busy"
      :busy="rlStore.busy"
      :spinning="rlStore.spinning"
      @toggle-zone="rlStore.toggleZone"
      @update:chip-amount="rlStore.setChipAmount"
      @update:straight-number="rlStore.setStraightNumber"
      @add-bets="rlStore.addSelectedBets"
      @remove-bet="rlStore.removeBet"
      @clear-bets="rlStore.clearPendingBets"
      @spin="handleSpin"
    />

    <view v-if="rlStore.history.length" class="history-panel">
      <text class="history-title">历史开奖</text>
      <scroll-view scroll-x class="history-scroll">
        <view
          v-for="item in rlStore.history"
          :key="item.orderNo"
          class="history-chip"
          :class="historyChipClass(item.spinResult)"
          @click="goHistoryResult(item.orderNo)"
        >
          <text>{{ item.spinResult }}</text>
        </view>
      </scroll-view>
    </view>

    <view v-if="rlStore.resultVisible && rlStore.result" class="result-panel">
      <view class="result-number" :class="resultNumberClass">
        {{ rlStore.result.spinResult }}
      </view>
      <view class="result-details">
        <text>{{ RL_COLOR_LABEL[rlStore.result.color] || rlStore.result.color }}</text>
        <text>{{ RL_PARITY_LABEL[rlStore.result.parity] || rlStore.result.parity }}</text>
        <text>{{ RL_DOZEN_LABEL[rlStore.result.dozen] || rlStore.result.dozen }}</text>
      </view>
      <text class="result-settle" :class="rlStore.result.settleStatus === 'WIN' ? 'is-win' : 'is-lose'">
        {{ rlStore.result.settleStatus === 'WIN' ? '中奖' : '未中' }}
        · 派彩 {{ formatMoney(rlStore.result.totalPayout) }}
      </text>
      <view v-if="rlStore.result.betHits?.length" class="hit-list">
        <text
          v-for="(hit, i) in rlStore.result.betHits"
          :key="i"
          class="hit-row"
        >
          {{ betLabel(hit.betType, hit.number) }}
          {{ hit.hit ? `+${formatMoney(hit.payoutAmount)}` : '未中' }}
        </text>
      </view>
      <button class="action-btn" @click="goResult">查看详情</button>
      <button class="action-btn secondary" @click="startNewRound">再来一局</button>
    </view>
  </view>
</template>

<script setup>
import { computed } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { useUserStore, useWalletStore, formatMoney } from '@sportbet/shared'
import * as rouletteApi from '@/api/roulette.js'
import * as casinoApi from '@/api/casino.js'
import {
  RL_COLOR_LABEL,
  RL_DOZEN_LABEL,
  RL_PARITY_LABEL,
  RED_NUMBERS,
  betZoneLabel,
  newIdem,
} from '@/constants/roulette.js'
import { useRouletteStore } from '@/stores/roulette.js'
import RouletteWheel from '@/components/casino/RouletteWheel.vue'
import RouletteBoard from '@/components/casino/RouletteBoard.vue'

const userStore = useUserStore()
const walletStore = useWalletStore()
const rlStore = useRouletteStore()

let tableId = 72001

const resultNumberClass = computed(() => {
  const n = rlStore.result?.spinResult
  if (n === 0) return 'is-green'
  if (RED_NUMBERS.has(n)) return 'is-red'
  return 'is-black'
})

function betLabel(type, number) {
  if (type === 'STRAIGHT' && number != null) return `${betZoneLabel(type)} ${number}`
  return betZoneLabel(type)
}

function historyChipClass(n) {
  if (n === 0) return 'is-green'
  if (RED_NUMBERS.has(n)) return 'is-red'
  return 'is-black'
}

async function loadTable() {
  const res = await casinoApi.listTables()
  const list = res.data.data || []
  const table = list.find((t) => t.tableId === tableId) || { tableId, tableName: '轮盘桌台', minBet: 1, maxBet: 10000 }
  rlStore.setTable(table)
  rlStore.setChipAmount(Math.max(Number(table.minBet) || 1, rlStore.chipAmount))
}

async function handleSpin() {
  if (rlStore.busy || !rlStore.pendingBets.length) return
  rlStore.setBusy(true)
  rlStore.setSpinning(true)
  rlStore.setResultVisible(false)

  try {
    const res = await rouletteApi.placeBets({
      tableId,
      bets: rlStore.pendingBets.map((b) => {
        const item = { betType: b.betType, amount: b.amount }
        if (b.betType === 'STRAIGHT') item.number = b.number
        return item
      }),
      idempotentKey: newIdem('RL_APP_PLACE'),
    })
    const data = res.data.data
    if (!data?.orderNo?.startsWith('RL')) throw new Error('无效订单')
    rlStore.applySpinResult(data)
    await walletStore.fetchFiatBalance()
    setTimeout(() => {
      rlStore.setSpinning(false)
      rlStore.setResultVisible(true)
    }, 3000)
  } catch (err) {
    rlStore.setSpinning(false)
    uni.showToast({ title: err?.message || '下注失败', icon: 'none' })
  } finally {
    rlStore.setBusy(false)
  }
}

function startNewRound() {
  rlStore.startNewRound()
}

function goResult() {
  if (!rlStore.orderNo) return
  uni.navigateTo({ url: `/pages/roulette/result?orderNo=${rlStore.orderNo}` })
}

function goHistoryResult(orderNo) {
  uni.navigateTo({ url: `/pages/roulette/result?orderNo=${orderNo}` })
}

onLoad((query) => {
  tableId = Number(query?.tableId) || 72001
})

onShow(async () => {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return
  }
  await walletStore.fetchFiatBalance()
  await loadTable()
})
</script>

<style scoped lang="scss">
.play-page {
  min-height: 100vh;
  padding: 24rpx;
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
  background: var(--bg-page, #0f1115);
}

.play-header {
  margin-bottom: 16rpx;
}

.table-title {
  display: block;
  font-size: 36rpx;
  font-weight: 700;
  color: var(--text-primary);
}

.table-limit {
  display: block;
  margin-top: 6rpx;
  font-size: 24rpx;
  color: var(--text-secondary);
}

.wallet-chip {
  display: inline-block;
  margin-top: 12rpx;
  padding: 6rpx 16rpx;
  border-radius: 999rpx;
  background: rgba(0, 231, 1, 0.1);
  color: var(--color-primary);
  font-size: 24rpx;
  font-weight: 600;
}

.history-panel {
  margin-top: 24rpx;
  padding: 20rpx;
  background: var(--bg-elevated);
  border-radius: 12rpx;
}

.history-title {
  display: block;
  margin-bottom: 12rpx;
  font-size: 26rpx;
  font-weight: 600;
  color: var(--text-primary);
}

.history-scroll {
  white-space: nowrap;
}

.history-chip {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 56rpx;
  height: 56rpx;
  margin-right: 12rpx;
  border-radius: 50%;
  font-size: 24rpx;
  font-weight: 700;
  color: #fff;

  &.is-red { background: #c62828; }
  &.is-black { background: #212121; }
  &.is-green { background: #2e7d32; }
}

.result-panel {
  margin-top: 24rpx;
  padding: 24rpx;
  border-radius: 16rpx;
  background: linear-gradient(160deg, #1a237e, #0d1642);
  border: 1px solid rgba(255, 255, 255, 0.12);
  text-align: center;
}

.result-number {
  width: 120rpx;
  height: 120rpx;
  margin: 0 auto 16rpx;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 48rpx;
  font-weight: 800;
  color: #fff;
  border: 4rpx solid rgba(255, 255, 255, 0.3);

  &.is-red { background: #c62828; }
  &.is-black { background: #212121; }
  &.is-green { background: #2e7d32; }
}

.result-details {
  display: flex;
  justify-content: center;
  gap: 24rpx;
  margin-bottom: 12rpx;
  font-size: 26rpx;
  color: rgba(255, 255, 255, 0.85);
}

.result-settle {
  display: block;
  margin-bottom: 16rpx;
  font-size: 32rpx;
  font-weight: 700;

  &.is-win { color: #69f0ae; }
  &.is-lose { color: #ef9a9a; }
}

.hit-list {
  margin-bottom: 16rpx;
}

.hit-row {
  display: block;
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.75);
  margin-bottom: 4rpx;
}

.action-btn {
  width: 100%;
  margin-top: 8rpx;
  background: var(--color-primary);
  color: #0a0f0a;
  font-weight: 700;

  &.secondary {
    background: rgba(255, 255, 255, 0.1);
    color: #fff;
  }
}
</style>
