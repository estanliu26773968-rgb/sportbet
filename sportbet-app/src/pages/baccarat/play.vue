<template>
  <view class="play-page">
    <view class="head">
      <text class="title">{{ bcStore.table?.tableName || '百家乐' }}</text>
      <text class="sub">局号 {{ bcStore.round?.roundNo || '—' }} · {{ phaseLabel }}</text>
      <text class="wallet">余额 {{ formatMoney(walletStore.availableBalance) }}</text>
    </view>

    <view class="round-panel">
      <view class="points">
        <view class="side" :class="{ win: bcStore.round?.result === 'PLAYER' }">
          <text>闲</text>
          <text class="pt">{{ bcStore.round?.playerPoint ?? '—' }}</text>
        </view>
        <view class="side banker" :class="{ win: bcStore.round?.result === 'BANKER' }">
          <text>庄</text>
          <text class="pt">{{ bcStore.round?.bankerPoint ?? '—' }}</text>
        </view>
      </view>
      <view v-if="bcStore.round?.result" class="result">
        <text>{{ resultLabel }}</text>
        <text v-for="tag in sideTags" :key="tag" class="tag">{{ tag }}</text>
      </view>
      <view v-if="bcStore.lastOrder" class="settle">
        <text>派彩 {{ formatMoney(bcStore.lastOrder.winAmount) }}</text>
        <view v-for="area in bcStore.lastOrder.betAreas" :key="area.area" class="settle-row">
          <text>{{ area.areaDesc }} {{ formatMoney(area.amount) }}</text>
          <text :class="area.payout > 0 ? 'win' : ''">
            {{ area.payout > 0 ? formatMoney(area.payout) : '未中' }}
          </text>
        </view>
      </view>
    </view>

    <view class="bet-panel">
      <text class="section-title">主注</text>
      <view class="chips">
        <button v-for="a in BC_MAIN_BETS" :key="a.code" size="mini" class="chip"
          :class="{ active: selectedArea === a.code }" :disabled="!bcStore.canBet" @click="selectedArea = a.code">
          {{ a.label }} 1:{{ a.oddsHint }}
        </button>
      </view>
      <text class="section-title">对子</text>
      <view class="chips">
        <button v-for="a in BC_PAIR_BETS" :key="a.code" size="mini" class="chip"
          :class="{ active: selectedArea === a.code }" :disabled="!bcStore.canBet" @click="selectedArea = a.code">
          {{ a.label }} 1:{{ a.oddsHint }}
        </button>
      </view>
      <text class="section-title">边注</text>
      <view class="chips">
        <button v-for="a in BC_BONUS_BETS" :key="a.code" size="mini" class="chip"
          :class="{ active: selectedArea === a.code }" :disabled="!bcStore.canBet" @click="selectedArea = a.code">
          {{ a.label }} 1:{{ a.oddsHint }}
        </button>
      </view>

      <uni-easyinput v-model="stakeInput" type="digit" :disabled="!bcStore.canBet" placeholder="下注金额" />
      <button size="mini" :disabled="!bcStore.canBet || !selectedArea" @click="addBet">添加注单</button>

      <view v-if="bcStore.pendingBets.length" class="pending">
        <view v-for="(b, i) in bcStore.pendingBets" :key="i" class="pending-row">
          <text>{{ label(b.area) }} {{ formatMoney(b.amount) }}</text>
          <text class="rm" @click="bcStore.removePendingBet(i)">×</text>
        </view>
        <text>合计 {{ formatMoney(bcStore.totalPending) }}</text>
        <button class="submit" :loading="submitting" :disabled="!bcStore.canBet" @click="submitBet">确认下注</button>
      </view>
    </view>

    <view v-if="bcStore.orderHistory.length" class="history">
      <text class="section-title">历史记录</text>
      <view v-for="h in bcStore.orderHistory" :key="h.orderNo" class="hist-row" @click="goResult(h.orderNo)">
        <text>{{ h.roundNo }} · {{ h.settleResult }}</text>
        <text>{{ formatMoney(h.winAmount) }}</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad, onShow, onUnload } from '@dcloudio/uni-app'
import { useUserStore, useWalletStore, formatMoney } from '@sportbet/shared'
import * as baccaratApi from '@/api/baccarat.js'
import { BC_BONUS_BETS, BC_MAIN_BETS, BC_PAIR_BETS, BC_ALL_BET_AREAS, BC_RESULT_LABEL } from '@/constants/baccarat.js'
import { useBaccaratStore } from '@/stores/baccarat.js'

const userStore = useUserStore()
const walletStore = useWalletStore()
const bcStore = useBaccaratStore()

const selectedArea = ref('PLAYER')
const stakeInput = ref('50')
const submitting = ref(false)
let tableId = 70001
let pollTimer = null

const phaseLabel = computed(() => {
  const map = { BETTING: '下注中', CLOSING: '封盘', DEALING: '发牌', SETTLING: '结算', COMPLETE: '已开奖' }
  return map[bcStore.round?.status] || bcStore.round?.status || '等待'
})

const resultLabel = computed(() => BC_RESULT_LABEL[bcStore.round?.result] || bcStore.round?.result || '')

const sideTags = computed(() => {
  const r = bcStore.round
  if (!r) return []
  const tags = []
  if (r.bankerPair) tags.push('庄对')
  if (r.playerPair) tags.push('闲对')
  if (r.anyPair) tags.push('任意对')
  if (r.perfectPair) tags.push('完美对')
  if (r.luckySix) tags.push('幸运6')
  if (r.superSix) tags.push('超级6')
  if (r.pandaEight) tags.push('熊猫8')
  return tags
})

function label(code) {
  return BC_ALL_BET_AREAS.find((a) => a.code === code)?.label || code
}

async function loadTable() {
  const res = await baccaratApi.listTables()
  const table = (res.data.data || []).find((t) => t.tableId === tableId)
  bcStore.setTable(table || { tableId, tableName: '百家乐' })
}

async function loadRound() {
  const res = await baccaratApi.getRound(tableId)
  bcStore.applyRound(res.data.data)
  if (res.data.data?.status === 'COMPLETE') {
    await loadLastOrder(res.data.data.roundId)
  }
}

async function loadLastOrder(roundId) {
  try {
    const res = await baccaratApi.listOrders({ pageNum: 1, pageSize: 5, roundId })
    const order = (res.data.data?.records || []).find((o) => o.roundId === roundId && o.settleResult)
    if (order) {
      const detail = await baccaratApi.getOrderDetail(order.orderNo)
      bcStore.setLastOrder(detail.data.data)
    }
  } catch { /* ignore */ }
}

function addBet() {
  const amount = Number(stakeInput.value)
  if (!selectedArea.value || !amount) return
  bcStore.addPendingBet(selectedArea.value, amount)
}

async function submitBet() {
  if (!bcStore.pendingBets.length || !bcStore.round?.roundId) return
  submitting.value = true
  try {
    await baccaratApi.placeBet({
      tableId,
      roundId: bcStore.round.roundId,
      betAreas: bcStore.pendingBets.map((b) => ({ area: b.area, amount: b.amount })),
      idempotentKey: `BB_APP_${Date.now()}`,
    })
    bcStore.clearPendingBets()
    await walletStore.fetchFiatBalance()
    uni.showToast({ title: '下注已提交', icon: 'none' })
  } catch (err) {
    uni.showToast({ title: err?.message || '下注失败', icon: 'none' })
  } finally {
    submitting.value = false
  }
}

function goResult(orderNo) {
  uni.navigateTo({ url: `/pages/baccarat/result?orderNo=${orderNo}` })
}

onLoad((q) => { tableId = Number(q?.tableId) || 70001 })

onShow(async () => {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return
  }
  await walletStore.fetchFiatBalance()
  await loadTable()
  await loadRound()
  pollTimer = setInterval(loadRound, 1500)
})

onUnload(() => { if (pollTimer) clearInterval(pollTimer) })
</script>

<style scoped lang="scss">
.play-page { min-height: 100vh; padding: 24rpx; background: var(--bg-page, #0f1115); }
.head { margin-bottom: 20rpx; }
.title { display: block; font-size: 36rpx; font-weight: 700; }
.sub, .wallet { display: block; margin-top: 8rpx; font-size: 24rpx; color: var(--text-secondary); }
.round-panel, .bet-panel, .history { margin-top: 20rpx; padding: 20rpx; background: var(--bg-elevated); border-radius: 16rpx; }
.points { display: flex; gap: 16rpx; }
.side { flex: 1; text-align: center; padding: 20rpx; border-radius: 12rpx; background: rgba(255,255,255,0.04); }
.side.win { border: 2rpx solid var(--color-primary); }
.pt { display: block; font-size: 48rpx; font-weight: 700; color: var(--color-primary); }
.result { margin-top: 16rpx; text-align: center; }
.tag { display: inline-block; margin: 4rpx; padding: 4rpx 12rpx; border-radius: 999rpx; background: rgba(255,255,255,0.08); font-size: 22rpx; }
.settle-row, .pending-row, .hist-row { display: flex; justify-content: space-between; padding: 8rpx 0; font-size: 24rpx; color: var(--text-secondary); }
.win { color: var(--color-primary); font-weight: 700; }
.section-title { display: block; margin: 16rpx 0 8rpx; font-size: 26rpx; font-weight: 600; }
.chips { display: flex; flex-wrap: wrap; gap: 8rpx; margin-bottom: 12rpx; }
.chip { background: rgba(255,255,255,0.06); color: var(--text-primary); }
.chip.active { background: rgba(0,230,118,0.15); color: var(--color-primary); }
.submit { width: 100%; margin-top: 12rpx; background: var(--color-primary); color: #0a0f0a; font-weight: 700; }
.rm { color: #ef5350; padding: 0 8rpx; }
</style>
