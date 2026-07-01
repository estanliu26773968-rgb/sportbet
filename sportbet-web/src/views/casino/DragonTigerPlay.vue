<template>
  <div class="dt-play">
    <header class="play-header">
      <el-button text @click="router.push('/casino/dragontiger')">← 返回</el-button>
      <div class="play-title">
        <h1>{{ table?.tableName || '龙虎' }}</h1>
        <p>限红 {{ formatMoney(table?.minBet) }} - {{ formatMoney(table?.maxBet) }}</p>
      </div>
      <div class="wallet-chip">余额 {{ formatMoney(walletStore.availableBalance) }}</div>
    </header>

    <section v-loading="loading" class="play-body">
      <div class="deal-stage">
        <div class="side side--dragon" :class="{ 'is-winner': result?.winner === 'DRAGON' }">
          <span class="side-label">龙</span>
          <div class="playing-card" :class="cardClass(result?.dragonCard)">
            <span v-if="dealing || result?.dragonCard">{{ formatCardCode(result?.dragonCard) }}</span>
            <span v-else class="card-back">?</span>
          </div>
          <span v-if="result?.dragonRank" class="rank-hint">点数 {{ result.dragonRank }}</span>
        </div>

        <div class="vs-badge">VS</div>

        <div class="side side--tiger" :class="{ 'is-winner': result?.winner === 'TIGER' }">
          <span class="side-label">虎</span>
          <div class="playing-card" :class="cardClass(result?.tigerCard)">
            <span v-if="dealing || result?.tigerCard">{{ formatCardCode(result?.tigerCard) }}</span>
            <span v-else class="card-back">?</span>
          </div>
          <span v-if="result?.tigerRank" class="rank-hint">点数 {{ result.tigerRank }}</span>
        </div>
      </div>

      <div class="bet-board">
        <h2>主玩法</h2>
        <div class="bet-zones bet-zones--main">
          <button
            v-for="zone in DT_MAIN_BETS"
            :key="zone.type"
            type="button"
            class="bet-zone"
            :class="[`bet-zone--${zone.color}`, { 'bet-zone--active': selectedZones.has(zone.type) }]"
            :disabled="dealing || busy"
            @click="toggleZone(zone.type)"
          >
            <span class="bet-zone__label">{{ zone.label }}</span>
            <span class="bet-zone__odds">{{ zone.odds }}</span>
          </button>
        </div>

        <h2>边注</h2>
        <div class="bet-zones bet-zones--side">
          <button
            v-for="zone in DT_SIDE_BETS"
            :key="zone.type"
            type="button"
            class="bet-zone bet-zone--side"
            :class="{ 'bet-zone--active': selectedZones.has(zone.type) }"
            :disabled="dealing || busy"
            @click="toggleZone(zone.type)"
          >
            <span class="bet-zone__label">{{ zone.label }}</span>
            <span class="bet-zone__odds">{{ zone.odds }}</span>
          </button>
        </div>

        <div class="bet-controls">
          <el-form label-position="top" class="bet-form">
            <el-form-item label="每注金额">
              <el-input-number
                v-model="chipAmount"
                :min="minBet"
                :max="maxBet"
                :step="10"
                :disabled="dealing || busy"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-form>

          <div v-if="pendingBets.length" class="pending-bets">
            <h3>本局下注</h3>
            <ul>
              <li v-for="(bet, i) in pendingBets" :key="`${bet.betType}-${i}`">
                {{ betLabel(bet.betType) }} · {{ formatMoney(bet.amount) }}
                <button type="button" class="remove-bet" @click="removeBet(i)">×</button>
              </li>
            </ul>
            <p class="pending-total">合计 {{ formatMoney(totalPending) }}</p>
          </div>

          <div class="bet-actions">
            <el-button :disabled="dealing || busy || !selectedZones.size" @click="addSelectedBets">
              添加选中注
            </el-button>
            <el-button
              type="primary"
              class="deal-btn"
              :loading="busy"
              :disabled="dealing || !pendingBets.length"
              @click="handleDeal"
            >
              {{ dealing ? '开牌中…' : '下注开牌' }}
            </el-button>
            <el-button v-if="pendingBets.length" :disabled="dealing || busy" @click="clearBets">
              清空
            </el-button>
          </div>
        </div>
      </div>

      <aside v-if="history.length" class="history-panel">
        <h3>历史开奖</h3>
        <ul>
          <li v-for="item in history" :key="item.orderNo" class="history-item">
            <span class="history-winner" :class="`winner--${item.winner?.toLowerCase()}`">
              {{ DT_WINNER_LABEL[item.winner] || item.winner }}
            </span>
            <span class="history-cards">
              {{ formatCardCode(item.dragonCard) }} vs {{ formatCardCode(item.tigerCard) }}
            </span>
          </li>
        </ul>
      </aside>

      <Transition name="result-slide">
        <div v-if="resultVisible && result" class="result-panel">
          <h3>{{ DT_WINNER_LABEL[result.winner] || result.winner }}</h3>
          <p class="result-settle" :class="result.settleStatus === 'WIN' ? 'is-win' : 'is-lose'">
            {{ result.settleStatus === 'WIN' ? '中奖' : '未中' }}
            · 派彩 {{ formatMoney(result.totalPayout) }}
          </p>
          <ul v-if="result.betHits?.length" class="hit-list">
            <li v-for="(hit, i) in result.betHits" :key="i">
              {{ betLabel(hit.betType) }}
              {{ hit.hit ? `+${formatMoney(hit.payoutAmount)}` : '未中' }}
            </li>
          </ul>
          <el-button type="primary" @click="startNewRound">再来一局</el-button>
        </div>
      </Transition>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import * as dtApi from '@/api/dragontiger'
import * as casinoApi from '@/api/casino'
import {
  DT_MAIN_BETS,
  DT_SIDE_BETS,
  DT_WINNER_LABEL,
  betLabel,
  formatCardCode,
  isRedCard,
  newIdem,
} from '@/constants/dragontiger'
import { useWalletStore } from '@/stores/wallet'
import { formatMoney } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const walletStore = useWalletStore()

const tableId = computed(() => Number(route.params.tableId))
const table = ref(null)
const loading = ref(false)
const busy = ref(false)
const dealing = ref(false)
const chipAmount = ref(50)
const selectedZones = ref(new Set())
const pendingBets = ref([])
const result = ref(null)
const resultVisible = ref(false)
const history = ref([])

const minBet = computed(() => Number(table.value?.minBet) || 10)
const maxBet = computed(() => Number(table.value?.maxBet) || 5000)

const totalPending = computed(() =>
  pendingBets.value.reduce((sum, b) => sum + Number(b.amount), 0),
)

function cardClass(code) {
  if (!code) return ''
  return isRedCard(code) ? 'is-red' : 'is-black'
}

function toggleZone(type) {
  const next = new Set(selectedZones.value)
  if (next.has(type)) next.delete(type)
  else next.add(type)
  selectedZones.value = next
}

function addSelectedBets() {
  if (!selectedZones.value.size) return
  for (const type of selectedZones.value) {
    pendingBets.value.push({ betType: type, amount: chipAmount.value })
  }
  selectedZones.value = new Set()
}

function removeBet(index) {
  pendingBets.value.splice(index, 1)
}

function clearBets() {
  pendingBets.value = []
  selectedZones.value = new Set()
}

async function loadTable() {
  loading.value = true
  try {
    const res = await casinoApi.listTables()
    const list = res.data.data || []
    table.value = list.find((t) => t.tableId === tableId.value) || {
      tableId: tableId.value,
      tableName: '龙虎桌台',
    }
    chipAmount.value = Math.max(minBet.value, Math.min(chipAmount.value, maxBet.value))
  } finally {
    loading.value = false
  }
}

async function loadHistory() {
  try {
    const res = await dtApi.getHistory({ tableId: tableId.value, limit: 15 })
    history.value = res.data.data || []
  } catch {
    history.value = []
  }
}

async function handleDeal() {
  if (busy.value || !pendingBets.value.length) return
  busy.value = true
  dealing.value = true
  resultVisible.value = false
  result.value = null

  try {
    const res = await dtApi.placeBets({
      tableId: tableId.value,
      bets: pendingBets.value.map((b) => ({
        betType: b.betType,
        amount: b.amount,
      })),
      idempotentKey: newIdem('dt-place'),
    })
    result.value = res.data.data
    await walletStore.fetchBalance()
    await loadHistory()
    setTimeout(() => {
      dealing.value = false
      resultVisible.value = true
    }, 1200)
  } catch (err) {
    dealing.value = false
    ElMessage.error(err?.message || '下注失败')
  } finally {
    busy.value = false
  }
}

function startNewRound() {
  result.value = null
  resultVisible.value = false
  pendingBets.value = []
  selectedZones.value = new Set()
}

onMounted(async () => {
  await walletStore.fetchBalance()
  await loadTable()
  await loadHistory()
})
</script>

<style scoped lang="scss">
.dt-play {
  min-height: 100%;
  padding-bottom: 32px;
}

.play-header {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px 24px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.play-title {
  flex: 1;
  h1 { margin: 0; font-size: 1.25rem; }
  p { margin: 4px 0 0; color: var(--el-text-color-secondary); font-size: 0.875rem; }
}

.wallet-chip {
  font-weight: 600;
  color: var(--el-color-primary);
}

.play-body {
  padding: 24px;
  display: grid;
  gap: 24px;
}

.deal-stage {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 32px;
  padding: 32px;
  background: linear-gradient(135deg, #1a2a1a, #0f1f2f);
  border-radius: 16px;
}

.side {
  text-align: center;
  opacity: 0.75;
  transition: opacity 0.3s, transform 0.3s;
  &.is-winner { opacity: 1; transform: scale(1.05); }
}

.side-label {
  display: block;
  font-size: 1.25rem;
  font-weight: 700;
  margin-bottom: 12px;
}

.side--dragon .side-label { color: #e74c3c; }
.side--tiger .side-label { color: #3498db; }

.playing-card {
  width: 88px;
  height: 124px;
  border-radius: 8px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 1.5rem;
  font-weight: 700;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.3);
  &.is-red { color: #c0392b; }
  &.is-black { color: #2c3e50; }
}

.card-back {
  color: #95a5a6;
  font-size: 2rem;
}

.vs-badge {
  font-size: 1.5rem;
  font-weight: 800;
  color: #f1c40f;
}

.rank-hint {
  display: block;
  margin-top: 8px;
  font-size: 0.8rem;
  color: #bdc3c7;
}

.bet-board h2 {
  margin: 0 0 12px;
  font-size: 1rem;
}

.bet-zones {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 20px;
}

.bet-zone {
  border: 2px solid var(--el-border-color);
  border-radius: 10px;
  padding: 12px 16px;
  background: var(--el-fill-color-blank);
  cursor: pointer;
  transition: border-color 0.2s, background 0.2s;
  &:hover:not(:disabled) { border-color: var(--el-color-primary); }
  &--active { border-color: var(--el-color-primary); background: var(--el-color-primary-light-9); }
  &:disabled { opacity: 0.5; cursor: not-allowed; }
}

.bet-zone--dragon { border-color: #e74c3c55; }
.bet-zone--tiger { border-color: #3498db55; }
.bet-zone--tie { border-color: #f1c40f55; }

.bet-zone__label { display: block; font-weight: 600; }
.bet-zone__odds { font-size: 0.75rem; color: var(--el-text-color-secondary); }

.pending-bets ul { list-style: none; padding: 0; margin: 0; }
.pending-bets li {
  display: flex;
  justify-content: space-between;
  padding: 6px 0;
  border-bottom: 1px dashed var(--el-border-color-lighter);
}

.remove-bet {
  border: none;
  background: none;
  color: var(--el-color-danger);
  cursor: pointer;
  font-size: 1.1rem;
}

.bet-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-top: 16px;
}

.history-panel {
  background: var(--el-fill-color-light);
  border-radius: 12px;
  padding: 16px;
  h3 { margin: 0 0 12px; }
  ul { list-style: none; padding: 0; margin: 0; }
}

.history-item {
  display: flex;
  justify-content: space-between;
  padding: 8px 0;
  border-bottom: 1px solid var(--el-border-color-lighter);
  font-size: 0.875rem;
}

.winner--dragon { color: #e74c3c; font-weight: 600; }
.winner--tiger { color: #3498db; font-weight: 600; }
.winner--tie { color: #f39c12; font-weight: 600; }

.result-panel {
  padding: 20px;
  background: var(--el-fill-color-light);
  border-radius: 12px;
  text-align: center;
}

.result-settle.is-win { color: var(--el-color-success); font-weight: 700; }
.result-settle.is-lose { color: var(--el-text-color-secondary); }

.hit-list {
  list-style: none;
  padding: 0;
  margin: 12px 0;
  text-align: left;
}

.result-slide-enter-active,
.result-slide-leave-active {
  transition: opacity 0.3s, transform 0.3s;
}
.result-slide-enter-from,
.result-slide-leave-to {
  opacity: 0;
  transform: translateY(12px);
}
</style>
