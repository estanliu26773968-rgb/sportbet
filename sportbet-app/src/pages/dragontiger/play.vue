<template>
  <view class="play-page">
    <view class="play-header">
      <text class="table-title">{{ dtStore.table?.tableName || '龙虎' }}</text>
      <text class="table-limit">
        限红 {{ formatMoney(dtStore.table?.minBet) }} - {{ formatMoney(dtStore.table?.maxBet) }}
      </text>
      <text class="wallet-chip">余额 {{ formatMoney(walletStore.availableBalance) }}</text>
    </view>

    <view class="deal-stage">
      <view class="side side--dragon" :class="{ 'is-winner': dtStore.result?.winner === 'DRAGON' }">
        <text class="side-label">龙</text>
        <view class="playing-card" :class="cardClass(dtStore.result?.dragonCard)">
          <text v-if="dtStore.dealing || dtStore.result?.dragonCard">
            {{ formatCardCode(dtStore.result?.dragonCard) }}
          </text>
          <text v-else class="card-back">?</text>
        </view>
      </view>
      <text class="vs-badge">VS</text>
      <view class="side side--tiger" :class="{ 'is-winner': dtStore.result?.winner === 'TIGER' }">
        <text class="side-label">虎</text>
        <view class="playing-card" :class="cardClass(dtStore.result?.tigerCard)">
          <text v-if="dtStore.dealing || dtStore.result?.tigerCard">
            {{ formatCardCode(dtStore.result?.tigerCard) }}
          </text>
          <text v-else class="card-back">?</text>
        </view>
      </view>
    </view>

    <DragonTigerBoard
      :selected-zones="dtStore.selectedZones"
      :chip-amount="dtStore.chipAmount"
      :pending-bets="dtStore.pendingBets"
      :total-pending="dtStore.totalPending"
      :disabled="dtStore.dealing || dtStore.busy"
      :busy="dtStore.busy"
      :dealing="dtStore.dealing"
      @toggle-zone="dtStore.toggleZone"
      @update:chip-amount="dtStore.setChipAmount"
      @add-bets="dtStore.addSelectedBets"
      @remove-bet="dtStore.removeBet"
      @clear-bets="dtStore.clearPendingBets"
      @deal="handleDeal"
    />

    <view v-if="dtStore.history.length" class="history-panel">
      <text class="history-title">历史开奖</text>
      <scroll-view scroll-x class="history-scroll">
        <view
          v-for="item in dtStore.history"
          :key="item.orderNo"
          class="history-chip"
          :class="`winner--${item.winner?.toLowerCase()}`"
          @click="goHistoryResult(item.orderNo)"
        >
          <text>{{ DT_WINNER_LABEL[item.winner] || item.winner }}</text>
          <text class="history-cards">
            {{ formatCardCode(item.dragonCard) }}/{{ formatCardCode(item.tigerCard) }}
          </text>
        </view>
      </scroll-view>
    </view>

    <view v-if="dtStore.resultVisible && dtStore.result" class="result-panel">
      <text class="result-winner">{{ DT_WINNER_LABEL[dtStore.result.winner] }}</text>
      <text class="result-settle" :class="dtStore.result.settleStatus === 'WIN' ? 'is-win' : 'is-lose'">
        {{ dtStore.result.settleStatus === 'WIN' ? '中奖' : '未中' }}
        · 派彩 {{ formatMoney(dtStore.result.totalPayout) }}
      </text>
      <view v-if="dtStore.result.betHits?.length" class="hit-list">
        <text
          v-for="(hit, i) in dtStore.result.betHits"
          :key="i"
          class="hit-row"
        >
          {{ betLabel(hit.betType) }}
          {{ hit.hit ? `+${formatMoney(hit.payoutAmount)}` : '未中' }}
        </text>
      </view>
      <button class="action-btn" @click="goResult">查看详情</button>
      <button class="action-btn secondary" @click="startNewRound">再来一局</button>
    </view>
  </view>
</template>

<script setup>
import { onLoad, onShow } from '@dcloudio/uni-app'
import { useUserStore, useWalletStore, formatMoney } from '@sportbet/shared'
import * as dtApi from '@/api/dragontiger.js'
import * as casinoApi from '@/api/casino.js'
import {
  DT_WINNER_LABEL,
  betLabel,
  formatCardCode,
  isRedCard,
  newIdem,
} from '@/constants/dragontiger.js'
import { useDragonTigerStore } from '@/stores/dragontiger.js'
import DragonTigerBoard from '@/components/casino/DragonTigerBoard.vue'

const userStore = useUserStore()
const walletStore = useWalletStore()
const dtStore = useDragonTigerStore()

let tableId = 73001

function cardClass(code) {
  if (!code) return ''
  return isRedCard(code) ? 'is-red' : 'is-black'
}

async function loadTable() {
  const res = await casinoApi.listTables()
  const list = res.data.data || []
  const table = list.find((t) => t.tableId === tableId) || {
    tableId,
    tableName: '龙虎桌台',
    minBet: 10,
    maxBet: 5000,
  }
  dtStore.setTable(table)
  dtStore.setChipAmount(Math.max(Number(table.minBet) || 10, dtStore.chipAmount))
}

async function loadHistory() {
  try {
    const res = await dtApi.getHistory({ tableId, limit: 15 })
    dtStore.setHistory(res.data.data || [])
  } catch {
    dtStore.setHistory([])
  }
}

async function handleDeal() {
  if (dtStore.busy || !dtStore.pendingBets.length) return
  dtStore.setBusy(true)
  dtStore.setDealing(true)
  dtStore.setResultVisible(false)

  try {
    const res = await dtApi.placeBets({
      tableId,
      bets: dtStore.pendingBets.map((b) => ({
        betType: b.betType,
        amount: b.amount,
      })),
      idempotentKey: newIdem('dt-place'),
    })
    dtStore.applyDealResult(res.data.data)
    await walletStore.fetchBalance()
    await loadHistory()
    setTimeout(() => {
      dtStore.setDealing(false)
      dtStore.setResultVisible(true)
    }, 1200)
  } catch (err) {
    dtStore.setDealing(false)
    uni.showToast({ title: err?.message || '下注失败', icon: 'none' })
  } finally {
    dtStore.setBusy(false)
  }
}

function goResult() {
  uni.navigateTo({ url: `/pages/dragontiger/result?orderNo=${dtStore.orderNo}` })
}

function goHistoryResult(orderNo) {
  uni.navigateTo({ url: `/pages/dragontiger/result?orderNo=${orderNo}` })
}

function startNewRound() {
  dtStore.resetRound()
}

onLoad((query) => {
  if (query?.tableId) tableId = Number(query.tableId)
})

onShow(async () => {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return
  }
  await walletStore.fetchBalance()
  await loadTable()
  await loadHistory()
})
</script>

<style scoped lang="scss">
.play-page {
  min-height: 100vh;
  padding: 24rpx;
  background: var(--bg-page, #0f1115);
}

.play-header { margin-bottom: 24rpx; }

.table-title {
  display: block;
  font-size: 36rpx;
  font-weight: 700;
  color: var(--text-primary);
}

.table-limit,
.wallet-chip {
  display: block;
  font-size: 24rpx;
  color: var(--text-secondary);
  margin-top: 4rpx;
}

.wallet-chip { color: var(--color-primary); }

.deal-stage {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 32rpx;
  padding: 40rpx 24rpx;
  margin-bottom: 24rpx;
  background: linear-gradient(135deg, #1a2a1a, #0f1f2f);
  border-radius: 16rpx;
}

.side { text-align: center; opacity: 0.75; }
.side.is-winner { opacity: 1; transform: scale(1.05); }

.side-label {
  display: block;
  font-size: 32rpx;
  font-weight: 700;
  margin-bottom: 16rpx;
}

.side--dragon .side-label { color: #e74c3c; }
.side--tiger .side-label { color: #3498db; }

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

.card-back { color: #95a5a6; font-size: 48rpx; }

.vs-badge {
  font-size: 36rpx;
  font-weight: 800;
  color: #f1c40f;
}

.history-panel { margin-top: 24rpx; }

.history-title {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  margin-bottom: 12rpx;
  color: var(--text-primary);
}

.history-scroll {
  white-space: nowrap;
}

.history-chip {
  display: inline-flex;
  flex-direction: column;
  padding: 16rpx 20rpx;
  margin-right: 12rpx;
  background: var(--bg-elevated);
  border-radius: 12rpx;
  font-size: 24rpx;
}

.history-cards {
  font-size: 20rpx;
  color: var(--text-secondary);
}

.winner--dragon { color: #e74c3c; }
.winner--tiger { color: #3498db; }
.winner--tie { color: #f39c12; }

.result-panel {
  margin-top: 24rpx;
  padding: 24rpx;
  background: var(--bg-elevated);
  border-radius: 16rpx;
  text-align: center;
}

.result-winner {
  display: block;
  font-size: 36rpx;
  font-weight: 700;
  color: var(--text-primary);
}

.result-settle {
  display: block;
  margin: 12rpx 0;
  font-size: 28rpx;
}

.result-settle.is-win { color: var(--color-primary); }
.result-settle.is-lose { color: var(--text-secondary); }

.hit-row {
  display: block;
  font-size: 24rpx;
  color: var(--text-secondary);
  text-align: left;
  padding: 8rpx 0;
}

.action-btn {
  margin-top: 12rpx;
  background: var(--color-primary);
  color: #0a0f0a;
  border-radius: 12rpx;
}

.action-btn.secondary {
  background: transparent;
  border: 1px solid rgba(255, 255, 255, 0.15);
  color: var(--text-primary);
}
</style>
