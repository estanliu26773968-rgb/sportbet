<template>
  <view class="play-page">
    <view class="play-header">
      <text class="table-title">{{ bjStore.table?.tableName || '21点' }}</text>
      <text class="table-limit">
        限红 {{ formatMoney(bjStore.table?.minBet) }} - {{ formatMoney(bjStore.table?.maxBet) }}
      </text>
      <text class="wallet-chip">余额 {{ formatMoney(walletStore.availableBalance) }}</text>
    </view>

    <BlackjackTable
      :dealer-cards="bjStore.dealerCards"
      :player-cards="bjStore.playerCards"
      :dealer-value="dealerValue"
      :player-value="bjStore.game?.playerHand?.handValue ?? 0"
      :player-blackjack="Boolean(bjStore.game?.playerHand?.blackjack)"
      :player-bust="Boolean(bjStore.game?.playerHand?.bust)"
      :dealing="bjStore.dealingAnim"
    />

    <view v-if="bjStore.phase === 'bet'" class="control-panel">
      <text class="field-label">下注金额</text>
      <uni-easyinput v-model="betInput" type="digit" :disabled="bjStore.busy" />
      <view class="quick-row">
        <button
          v-for="n in quickBets"
          :key="n"
          size="mini"
          :disabled="bjStore.busy"
          @click="betInput = String(n)"
        >
          {{ n }}
        </button>
      </view>
      <button class="action-btn" :loading="bjStore.busy" @click="handleStart">发牌开始</button>
    </view>

    <view v-else-if="bjStore.phase === 'playing'" class="control-panel actions">
      <button
        class="action-btn"
        :disabled="!bjStore.canHit || bjStore.busy"
        :loading="bjStore.busy && bjStore.pendingAction === 'HIT'"
        @click="handleAction('HIT')"
      >
        HIT 要牌
      </button>
      <button
        class="action-btn stand"
        :disabled="!bjStore.canStand || bjStore.busy"
        :loading="bjStore.busy && bjStore.pendingAction === 'STAND'"
        @click="handleAction('STAND')"
      >
        STAND 停牌
      </button>
      <button
        class="action-btn double"
        :disabled="!bjStore.canDouble || bjStore.busy"
        :loading="bjStore.busy && bjStore.pendingAction === 'DOUBLE'"
        @click="handleAction('DOUBLE')"
      >
        DOUBLE 加倍
      </button>
    </view>

    <view v-else-if="bjStore.phase === 'settled'" class="control-panel">
      <button class="action-btn" @click="goResult">查看结算</button>
      <button class="action-btn secondary" @click="resetRound">再来一局</button>
    </view>

    <CasinoResultDialog
      :visible="bjStore.settlementVisible"
      :title="settlementTitle"
      :payout="bjStore.settlement?.payoutAmount"
      :meta="settlementMeta"
      :tone="settlementTone"
      @close="onDismissSettlement"
    />
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { useUserStore, useWalletStore, formatMoney } from '@sportbet/shared'
import * as blackjackApi from '@/api/blackjack.js'
import * as casinoApi from '@/api/casino.js'
import { BJ_OUTCOME_LABEL, BJ_STATUS, newIdem } from '@/constants/blackjack.js'
import { useBlackjackStore } from '@/stores/blackjack.js'
import BlackjackTable from '@/components/casino/BlackjackTable.vue'
import CasinoResultDialog from '@/components/casino/CasinoResultDialog.vue'

const userStore = useUserStore()
const walletStore = useWalletStore()
const bjStore = useBlackjackStore()

const betInput = ref('100')
const quickBets = [10, 50, 100, 500]
let tableId = 71001

const dealerValue = computed(() => {
  if (!bjStore.game?.dealerHand) return '?'
  if (bjStore.game.status === BJ_STATUS.PLAYING) return '?'
  return bjStore.game.dealerHand.handValue ?? '?'
})

const settlementTitle = computed(() => {
  const outcome = bjStore.settlement?.handOutcome
  return BJ_OUTCOME_LABEL[outcome] || outcome || '结算完成'
})

const settlementTone = computed(() => {
  const s = bjStore.settlement?.settleStatus || bjStore.settlement?.handOutcome
  if (s === 'WIN' || s === 'BLACKJACK') return 'win'
  if (s === 'PUSH') return 'push'
  return 'lose'
})

const settlementMeta = computed(() => {
  const s = bjStore.settlement
  if (!s) return ''
  return `有效投注 ${formatMoney(s.effectiveBet ?? s.betAmount)}`
})

async function loadTable() {
  const res = await casinoApi.listTables()
  const list = res.data.data || []
  const table = list.find((t) => t.tableId === tableId) || { tableId, tableName: '21点桌台', minBet: 10, maxBet: 5000 }
  bjStore.setTable(table)
  betInput.value = String(Math.max(Number(table.minBet) || 10, Number(betInput.value) || 100))
}

async function loadSettlement(orderNo) {
  const res = await blackjackApi.getResult(orderNo)
  bjStore.applySettlement(res.data.data)
}

async function handleStart() {
  if (bjStore.busy) return
  const bet = Number(betInput.value)
  const min = Number(bjStore.table?.minBet) || 10
  const max = Number(bjStore.table?.maxBet) || 5000
  if (!bet || bet < min || bet > max) {
    uni.showToast({ title: `下注范围 ${min}-${max}`, icon: 'none' })
    return
  }

  bjStore.setBusy(true)
  bjStore.setDealingAnim(true)
  try {
    const res = await blackjackApi.startGame({
      tableId,
      betAmount: bet,
      idempotentKey: newIdem('BJ_APP_START'),
    })
    const data = res.data.data
    if (!data?.orderNo?.startsWith('BJ')) throw new Error('无效订单')
    bjStore.applyGameState(data)
    await walletStore.fetchFiatBalance()
    if (data.status === BJ_STATUS.SETTLED) {
      await loadSettlement(data.orderNo)
    }
  } catch (err) {
    uni.showToast({ title: err?.message || '开局失败', icon: 'none' })
  } finally {
    bjStore.setBusy(false)
    setTimeout(() => bjStore.setDealingAnim(false), 600)
  }
}

async function handleAction(action) {
  if (!bjStore.game?.orderNo || bjStore.busy) return
  bjStore.setBusy(true, action)
  bjStore.setDealingAnim(true)
  try {
    const res = await blackjackApi.action({
      orderNo: bjStore.game.orderNo,
      action,
      idempotentKey: newIdem(`BJ_APP_${action}`),
    })
    const data = res.data.data
    bjStore.applyGameState(data)
    await walletStore.fetchFiatBalance()
    if (data.status === BJ_STATUS.SETTLED) {
      await loadSettlement(data.orderNo)
    }
  } catch (err) {
    uni.showToast({ title: err?.message || '操作失败', icon: 'none' })
  } finally {
    bjStore.setBusy(false)
    setTimeout(() => bjStore.setDealingAnim(false), 500)
  }
}

function onDismissSettlement() {
  bjStore.dismissSettlement()
}

function resetRound() {
  bjStore.resetRound()
}

function goResult() {
  if (!bjStore.orderNo) return
  uni.navigateTo({ url: `/pages/blackjack/result?orderNo=${bjStore.orderNo}` })
}

onLoad((query) => {
  tableId = Number(query?.tableId) || 71001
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
  margin-bottom: 24rpx;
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

.control-panel {
  margin-top: 24rpx;
  padding: 24rpx;
  background: var(--bg-elevated);
  border-radius: 16rpx;

  &.actions {
    display: flex;
    flex-direction: column;
    gap: 12rpx;
  }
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

.action-btn {
  width: 100%;
  background: var(--color-primary);
  color: #0a0f0a;
  font-weight: 700;

  &.stand {
    background: #ffb300;
  }

  &.double {
    background: #ef5350;
    color: #fff;
  }

  &.secondary {
    margin-top: 12rpx;
    background: rgba(255, 255, 255, 0.08);
    color: var(--text-primary);
  }
}
</style>
