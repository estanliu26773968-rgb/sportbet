<template>

  <div class="baccarat-play">

    <header class="play-header">

      <el-button text @click="router.back()">← 返回</el-button>

      <div class="play-title">

        <h1>{{ table?.tableName || '百家乐' }}</h1>

        <p>{{ table?.tableTypeDesc }} · 局号 {{ round?.roundNo || '—' }}</p>

      </div>

      <span class="ws-badge" :class="`ws-badge--${wsStatus}`">{{ wsLabel }}</span>

    </header>



    <section v-loading="loading" class="play-body">

      <div class="round-panel">

        <div class="countdown" v-if="showCountdown">

          <span class="countdown-label">{{ phaseLabel }}</span>

          <span class="countdown-value">{{ round.countdownSeconds }}s</span>

        </div>



        <div class="cards-row">

          <div class="card-side" :class="{ 'card-side--win': displayResult === 'PLAYER' }">

            <h3>闲 PLAYER</h3>

            <p class="point">{{ displayPlayerPoint }}</p>

          </div>

          <div class="card-side card-side--banker" :class="{ 'card-side--win': displayResult === 'BANKER' }">

            <h3>庄 BANKER</h3>

            <p class="point">{{ displayBankerPoint }}</p>

          </div>

        </div>



        <div v-if="showResultBanner" class="result-banner" :class="`result-banner--${displayResult?.toLowerCase()}`">

          <span class="result-banner__title">开奖结果</span>

          <span class="result-banner__value">{{ resultLabel }}</span>

          <div class="result-banner__extras">

            <span v-for="tag in sideHitTags" :key="tag" class="result-banner__extra">{{ tag }}</span>

          </div>

        </div>



        <div v-if="lastOrder" class="settle-panel">

          <h3>本局结算 · {{ lastOrder.orderNo }}</h3>

          <p class="settle-summary">

            {{ lastOrder.settleResult }} · 派彩 {{ formatMoney(lastOrder.winAmount) }}

          </p>

          <ul class="settle-areas">

            <li v-for="area in lastOrder.betAreas" :key="area.area">

              {{ area.areaDesc || area.area }} · 下注 {{ formatMoney(area.amount) }}

              <span v-if="area.payout != null" :class="area.payout > 0 ? 'is-win' : ''">

                → {{ area.payout > 0 ? formatMoney(area.payout) : '未中' }}

              </span>

            </li>

          </ul>

        </div>

      </div>



      <div class="bet-panel">

        <h2>下注区</h2>



        <div v-for="group in betGroups" :key="group.title" class="bet-group">

          <h3>{{ group.title }}</h3>

          <div class="bet-areas">

            <button

              v-for="area in group.areas"

              :key="area.code"

              class="bet-chip"

              :class="{ active: selectedArea === area.code, disabled: !canBet }"

              :disabled="!canBet"

              @click="selectedArea = area.code"

            >

              <span class="bet-chip__label">{{ area.label }}</span>

              <span class="bet-chip__odds">1:{{ area.oddsHint }}</span>

            </button>

          </div>

        </div>



        <el-form v-if="canBet" class="bet-form" @submit.prevent="addPendingBet">

          <el-form-item label="投注金额">

            <el-input-number v-model="stake" :min="10" :max="maxStake" :step="10" />

          </el-form-item>

          <el-button :disabled="!selectedArea" @click="addPendingBet">添加注单</el-button>

        </el-form>

        <p v-else class="bet-hint">当前阶段不可下注（{{ phaseLabel }}）</p>



        <div v-if="pendingBets.length" class="pending-bets">

          <h3>待提交注单</h3>

          <ul>

            <li v-for="(bet, i) in pendingBets" :key="`${bet.area}-${i}`">

              {{ betLabel(bet.area) }} · {{ formatMoney(bet.amount) }}

              <button type="button" class="remove" @click="removePending(i)">×</button>

            </li>

          </ul>

          <p>合计 {{ formatMoney(totalPending) }}</p>

          <el-button type="primary" :loading="submitting" :disabled="!canBet" @click="handleBet">

            确认下注

          </el-button>

          <el-button @click="clearPending">清空</el-button>

        </div>

      </div>

    </section>

  </div>

</template>



<script setup>

import { computed, onMounted, onUnmounted, ref, watch } from 'vue'

import { useRoute, useRouter } from 'vue-router'

import { ElMessage } from 'element-plus'

import * as baccaratApi from '@/api/baccarat'

import {

  BC_ALL_BET_AREAS,

  BC_BONUS_BETS,

  BC_MAIN_BETS,

  BC_PAIR_BETS,

  BC_RESULT_LABEL,

  BC_SIDE_HIT_LABEL,

} from '@/constants/baccarat'

import { useWalletStore } from '@/stores/wallet'

import { formatMoney } from '@/utils/format'



const route = useRoute()

const router = useRouter()

const walletStore = useWalletStore()



const tableId = computed(() => Number(route.params.tableId))

const loading = ref(false)

const table = ref(null)

const round = ref(null)

const selectedArea = ref('PLAYER')

const stake = ref(10)

const pendingBets = ref([])

const submitting = ref(false)

const wsStatus = ref('disconnected')

const lastOrder = ref(null)

const lastOrderRoundId = ref(null)



const betGroups = [

  { title: '主注', areas: BC_MAIN_BETS },

  { title: '对子', areas: BC_PAIR_BETS },

  { title: '边注', areas: BC_BONUS_BETS },

]



const RESULT_PHASES = ['DEALING', 'SETTLING', 'COMPLETE']



const phaseLabel = computed(() => {

  const s = round.value?.status

  const map = {

    BETTING: '下注中',

    CLOSING: '封盘中',

    DEALING: '发牌中',

    SETTLING: '结算中',

    COMPLETE: '开奖结果',

  }

  return map[s] || s || '等待'

})



const canBet = computed(() => round.value?.status === 'BETTING')



const showCountdown = computed(() => round.value?.countdownSeconds != null && round.value.countdownSeconds >= 0)



const displayResult = computed(() => round.value?.result || null)



const showResultBanner = computed(() => {

  if (!displayResult.value) return false

  return RESULT_PHASES.includes(round.value?.status) || round.value?.status === 'COMPLETE'

})



const displayPlayerPoint = computed(() => {

  const point = round.value?.playerPoint

  return point != null ? point : (showResultBanner.value ? 0 : '—')

})



const displayBankerPoint = computed(() => {

  const point = round.value?.bankerPoint

  return point != null ? point : (showResultBanner.value ? 0 : '—')

})



const resultLabel = computed(() => BC_RESULT_LABEL[displayResult.value] || displayResult.value)



const sideHitTags = computed(() => {

  const r = round.value

  if (!r) return []

  const tags = []

  if (r.bankerPair) tags.push(BC_SIDE_HIT_LABEL.bankerPair)

  if (r.playerPair) tags.push(BC_SIDE_HIT_LABEL.playerPair)

  if (r.anyPair) tags.push(BC_SIDE_HIT_LABEL.anyPair)

  if (r.perfectPair) tags.push(BC_SIDE_HIT_LABEL.perfectPair)

  if (r.luckySix) tags.push(BC_SIDE_HIT_LABEL.luckySix)

  if (r.superSix) tags.push(BC_SIDE_HIT_LABEL.superSix)

  if (r.pandaEight) tags.push(BC_SIDE_HIT_LABEL.pandaEight)

  return tags

})



const totalPending = computed(() =>

  pendingBets.value.reduce((sum, b) => sum + Number(b.amount), 0),

)



const maxStake = computed(() => {

  const bal = Number(walletStore.availableBalance)

  return Number.isNaN(bal) || bal <= 0 ? 5000 : bal

})



const wsLabel = computed(() => ({

  connected: '实时已连接',

  connecting: '连接中',

  disconnected: '未连接',

}[wsStatus.value] || wsStatus.value))



let pollTimer = null

let ws = null



function betLabel(code) {

  return BC_ALL_BET_AREAS.find((a) => a.code === code)?.label || code

}



function addPendingBet() {

  if (!selectedArea.value || !stake.value) return

  pendingBets.value.push({ area: selectedArea.value, amount: stake.value })

}



function removePending(index) {

  pendingBets.value.splice(index, 1)

}



function clearPending() {

  pendingBets.value = []

}



async function loadTable() {

  const res = await baccaratApi.listTables()

  table.value = (res.data.data || []).find((t) => t.tableId === tableId.value)

}



function applyRoundUpdate(payload) {

  if (!payload) return

  const prevRoundId = round.value?.roundId

  round.value = { ...(round.value || {}), ...payload }

  if (payload.roundId && payload.roundId !== prevRoundId) {

    lastOrder.value = null

    pendingBets.value = []

  }

  if (payload.status === 'COMPLETE' && payload.roundId) {

    loadLastOrder(payload.roundId)

  }

}



async function loadRound() {

  if (!tableId.value) return

  const res = await baccaratApi.getRound(tableId.value)

  applyRoundUpdate(res.data.data)

}



async function loadLastOrder(roundId) {

  if (!roundId || lastOrderRoundId.value === roundId) return

  try {

    const res = await baccaratApi.listOrders({ pageNum: 1, pageSize: 5, roundId })

    const orders = res.data.data?.records || []

    const hit = orders.find((o) => o.roundId === roundId && o.settleResult)

    if (hit) {

      const detail = await baccaratApi.getOrderDetail(hit.orderNo)

      lastOrder.value = detail.data.data

      lastOrderRoundId.value = roundId

    }

  } catch {

    // ignore

  }

}



async function handleBet() {

  if (!round.value?.roundId || !pendingBets.value.length) return

  submitting.value = true

  try {

    await baccaratApi.placeBet({

      tableId: tableId.value,

      roundId: round.value.roundId,

      betAreas: pendingBets.value.map((b) => ({ area: b.area, amount: b.amount })),

      idempotentKey: `BB_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`,

    })

    ElMessage.success('下注已提交，等待钱包确认')

    pendingBets.value = []

    await walletStore.fetchBalance()

  } finally {

    submitting.value = false

  }

}



function connectWs() {

  const protocol = location.protocol === 'https:' ? 'wss:' : 'ws:'

  const url = `${protocol}//${location.host}/ws/baccarat?tableId=${tableId.value}`

  wsStatus.value = 'connecting'

  ws = new WebSocket(url)

  ws.onopen = () => { wsStatus.value = 'connected' }

  ws.onclose = () => { wsStatus.value = 'disconnected' }

  ws.onmessage = (ev) => {

    try {

      const msg = JSON.parse(ev.data)

      applyRoundUpdate(msg.data)

    } catch { /* ignore */ }

  }

}



onMounted(async () => {

  loading.value = true

  try {

    await Promise.all([loadTable(), loadRound(), walletStore.fetchBalance()])

    connectWs()

    pollTimer = setInterval(loadRound, 1000)

  } finally {

    loading.value = false

  }

})



onUnmounted(() => {

  if (pollTimer) clearInterval(pollTimer)

  if (ws) ws.close()

})



watch(tableId, () => {

  loadTable()

  loadRound()

})

</script>



<style scoped lang="scss">

.baccarat-play {

  display: flex;

  flex-direction: column;

  gap: 16px;

  padding: 16px;

}



.play-header {

  display: flex;

  align-items: center;

  gap: 16px;

}



.play-title {

  flex: 1;

  h1 { margin: 0; font-size: 20px; }

  p { margin: 4px 0 0; color: var(--text-secondary); font-size: 13px; }

}



.ws-badge {

  padding: 4px 10px;

  border-radius: 999px;

  font-size: 12px;

  background: var(--bg-elevated);

  &--connected { color: var(--color-success); }

}



.play-body {

  display: grid;

  grid-template-columns: 1fr 1fr;

  gap: 16px;

}



.round-panel, .bet-panel {

  padding: 16px;

  background: var(--bg-card);

  border-radius: var(--border-radius);

  border: 1px solid rgba(255,255,255,0.08);

}



.countdown {

  text-align: center;

  margin-bottom: 16px;

  .countdown-value { font-size: 32px; font-weight: 700; color: var(--color-success); }

}



.cards-row {

  display: grid;

  grid-template-columns: 1fr 1fr;

  gap: 12px;

}



.card-side {

  text-align: center;

  padding: 16px;

  border-radius: 8px;

  background: var(--bg-elevated);

  border: 1px solid transparent;

  &--banker { border-color: rgba(255, 80, 80, 0.3); }

  &--win {

    border-color: var(--color-success);

    box-shadow: 0 0 12px rgba(0, 231, 1, 0.25);

  }

  .point { font-size: 36px; font-weight: 700; color: var(--color-success); }

}



.result-banner {

  margin-top: 16px;

  padding: 16px;

  text-align: center;

  background: rgba(0, 231, 1, 0.1);

  border-radius: 8px;

  color: var(--color-success);

  &__value { font-size: 28px; font-weight: 700; }

  &__extras { display: flex; flex-wrap: wrap; justify-content: center; gap: 6px; margin-top: 8px; }

  &__extra {

    padding: 2px 8px;

    border-radius: 999px;

    background: rgba(255, 255, 255, 0.08);

    font-size: 12px;

  }

  &--tie { background: rgba(255, 193, 7, 0.12); color: #ffc107; }

  &--banker { background: rgba(255, 80, 80, 0.12); color: #ff6b6b; }

  &--player { background: rgba(64, 158, 255, 0.12); color: #409eff; }

}



.settle-panel {

  margin-top: 16px;

  padding: 12px;

  border-radius: 8px;

  background: rgba(255, 255, 255, 0.04);

  h3 { margin: 0 0 8px; font-size: 14px; }

  ul { margin: 0; padding: 0; list-style: none; font-size: 13px; }

  li { padding: 4px 0; display: flex; justify-content: space-between; gap: 8px; }

  .is-win { color: var(--color-success); font-weight: 600; }

}



.bet-group {

  margin-bottom: 16px;

  h3 { margin: 0 0 8px; font-size: 13px; color: var(--text-secondary); }

}



.bet-areas {

  display: grid;

  grid-template-columns: repeat(3, 1fr);

  gap: 8px;

}



.bet-chip {

  padding: 10px 6px;

  border: 1px solid rgba(255,255,255,0.1);

  border-radius: 8px;

  background: var(--bg-elevated);

  cursor: pointer;

  &.active { border-color: var(--color-success); background: rgba(0,231,1,0.1); }

  &.disabled { opacity: 0.5; cursor: not-allowed; }

  &__label { display: block; font-weight: 600; font-size: 13px; }

  &__odds { font-size: 11px; color: var(--text-secondary); }

}



.pending-bets {

  margin-top: 16px;

  ul { list-style: none; padding: 0; margin: 0; }

  li { display: flex; justify-content: space-between; padding: 6px 0; font-size: 13px; }

  .remove { border: none; background: transparent; color: #ef5350; cursor: pointer; }

}



.bet-hint { color: var(--text-secondary); font-size: 13px; }



@media (max-width: 900px) {

  .play-body { grid-template-columns: 1fr; }

}

</style>


