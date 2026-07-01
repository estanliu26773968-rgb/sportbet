<template>
  <div class="roulette-play">
    <header class="play-header">
      <el-button text @click="router.push('/casino/roulette')">← 返回</el-button>
      <div class="play-title">
        <h1>{{ table?.tableName || '欧式轮盘' }}</h1>
        <p>限红 {{ formatMoney(table?.minBet) }} - {{ formatMoney(table?.maxBet) }}</p>
      </div>
      <div class="wallet-chip">
        余额 {{ formatMoney(walletStore.availableBalance) }}
      </div>
    </header>

    <section v-loading="loading" class="play-body">
      <RouletteWheel :spinning="spinning" :result-number="result?.spinResult ?? null" />

      <div class="bet-board">
        <h2>下注区域</h2>
        <div class="bet-zones">
          <button
            v-for="zone in RL_BET_ZONES"
            :key="zone.type"
            type="button"
            class="bet-zone"
            :class="[
              `bet-zone--${zone.type.toLowerCase()}`,
              { 'bet-zone--active': selectedZones.has(zone.type) },
            ]"
            :disabled="spinning || busy"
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
                :step="5"
                :disabled="spinning || busy"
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
            <el-button :disabled="spinning || busy || !selectedZones.size" @click="addSelectedBets">
              添加选中注
            </el-button>
            <el-button
              type="primary"
              class="spin-btn"
              :loading="busy"
              :disabled="spinning || !pendingBets.length"
              @click="handleSpin"
            >
              {{ spinning ? '开奖中…' : '转动轮盘' }}
            </el-button>
            <el-button v-if="pendingBets.length" :disabled="spinning || busy" @click="clearBets">
              清空
            </el-button>
          </div>
        </div>
      </div>

      <Transition name="result-slide">
        <div v-if="resultVisible && result" class="result-panel">
          <div class="result-number" :class="resultNumberClass">
            {{ result.spinResult }}
          </div>
          <div class="result-details">
            <span>{{ RL_COLOR_LABEL[result.color] || result.color }}</span>
            <span>{{ RL_PARITY_LABEL[result.parity] || result.parity }}</span>
            <span>{{ RL_DOZEN_LABEL[result.dozen] || result.dozen }}</span>
          </div>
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
import * as rouletteApi from '@/api/roulette'
import * as casinoApi from '@/api/casino'
import RouletteWheel from '@/components/casino/RouletteWheel.vue'
import {
  RL_BET_ZONES,
  RL_COLOR_LABEL,
  RL_DOZEN_LABEL,
  RL_PARITY_LABEL,
  RED_NUMBERS,
} from '@/constants/roulette'
import { useWalletStore } from '@/stores/wallet'
import { formatMoney } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const walletStore = useWalletStore()

const tableId = computed(() => Number(route.params.tableId))
const table = ref(null)
const loading = ref(false)
const busy = ref(false)
const spinning = ref(false)
const chipAmount = ref(50)
const selectedZones = ref(new Set())
const pendingBets = ref([])
const result = ref(null)
const resultVisible = ref(false)

const minBet = computed(() => Number(table.value?.minBet) || 1)
const maxBet = computed(() => Number(table.value?.maxBet) || 10000)

const totalPending = computed(() =>
  pendingBets.value.reduce((sum, b) => sum + Number(b.amount), 0),
)

const resultNumberClass = computed(() => {
  const n = result.value?.spinResult
  if (n === 0) return 'is-green'
  if (RED_NUMBERS.has(n)) return 'is-red'
  return 'is-black'
})

function betLabel(type) {
  return RL_BET_ZONES.find((z) => z.type === type)?.label || type
}

function newIdem(prefix) {
  return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`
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
    table.value = list.find((t) => t.tableId === tableId.value) || { tableId: tableId.value, tableName: '轮盘桌台' }
    chipAmount.value = Math.max(minBet.value, Math.min(chipAmount.value, maxBet.value))
  } finally {
    loading.value = false
  }
}

async function handleSpin() {
  if (busy.value || !pendingBets.value.length) return
  busy.value = true
  spinning.value = true
  resultVisible.value = false
  result.value = null

  try {
    const res = await rouletteApi.placeBets({
      tableId: tableId.value,
      bets: pendingBets.value.map((b) => ({
        betType: b.betType,
        amount: b.amount,
      })),
      idempotentKey: newIdem('rl-place'),
    })
    result.value = res.data.data
    await walletStore.fetchBalance()
    setTimeout(() => {
      spinning.value = false
      resultVisible.value = true
    }, 3000)
  } catch (err) {
    spinning.value = false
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
})
</script>

<style scoped lang="scss">
.roulette-play {
  min-height: 100%;
  padding-bottom: 32px;
}

.play-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.play-title {
  flex: 1;

  h1 {
    margin: 0;
    font-size: 22px;
  }

  p {
    margin: 4px 0 0;
    font-size: 13px;
    color: var(--text-secondary);
  }
}

.wallet-chip {
  padding: 6px 12px;
  border-radius: 999px;
  background: rgba(0, 231, 1, 0.1);
  color: var(--color-success);
  font-size: 13px;
  font-weight: 600;
}

.play-body {
  display: grid;
  gap: 24px;
  max-width: 800px;
  margin: 0 auto;
}

.bet-board {
  padding: 20px;
  background: color-mix(in srgb, var(--bg-card) 90%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 12px;

  h2 {
    margin: 0 0 16px;
    font-size: 16px;
  }
}

.bet-zones {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(100px, 1fr));
  gap: 10px;
  margin-bottom: 20px;
}

.bet-zone {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 14px 8px;
  border-radius: 10px;
  border: 2px solid rgba(255, 255, 255, 0.12);
  background: rgba(255, 255, 255, 0.04);
  cursor: pointer;
  transition: border-color 0.2s, transform 0.15s, background 0.2s;
  color: var(--text-primary);

  &:hover:not(:disabled) {
    transform: translateY(-2px);
    border-color: rgba(0, 231, 1, 0.35);
  }

  &--active {
    border-color: var(--color-success);
    background: rgba(0, 231, 1, 0.08);
  }

  &--red {
    border-color: rgba(229, 57, 53, 0.35);
  }

  &--black {
    border-color: rgba(66, 66, 66, 0.6);
  }

  &:disabled {
    opacity: 0.5;
    cursor: not-allowed;
  }
}

.bet-zone__label {
  font-size: 15px;
  font-weight: 700;
}

.bet-zone__odds {
  font-size: 11px;
  color: var(--text-secondary);
}

.bet-controls {
  display: grid;
  gap: 16px;
}

.pending-bets {
  h3 {
    margin: 0 0 8px;
    font-size: 14px;
  }

  ul {
    margin: 0;
    padding: 0;
    list-style: none;
  }

  li {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 6px 0;
    font-size: 13px;
    border-bottom: 1px solid rgba(255, 255, 255, 0.06);
  }
}

.remove-bet {
  border: none;
  background: transparent;
  color: #ef5350;
  font-size: 18px;
  cursor: pointer;
  padding: 0 4px;
}

.pending-total {
  margin: 8px 0 0;
  font-weight: 600;
  color: var(--color-success);
}

.bet-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.spin-btn {
  flex: 1;
  min-width: 140px;
}

.result-panel {
  padding: 24px;
  border-radius: 12px;
  background: linear-gradient(160deg, #1a237e 0%, #0d1642 100%);
  border: 1px solid rgba(255, 255, 255, 0.12);
  text-align: center;
  animation: result-in 0.5s ease-out;
}

.result-number {
  width: 80px;
  height: 80px;
  margin: 0 auto 16px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 32px;
  font-weight: 800;
  color: #fff;
  border: 3px solid rgba(255, 255, 255, 0.3);

  &.is-red {
    background: #c62828;
  }

  &.is-black {
    background: #212121;
  }

  &.is-green {
    background: #2e7d32;
  }
}

.result-details {
  display: flex;
  justify-content: center;
  gap: 16px;
  margin-bottom: 12px;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.85);
}

.result-settle {
  margin: 0 0 16px;
  font-size: 18px;
  font-weight: 700;

  &.is-win {
    color: #69f0ae;
  }

  &.is-lose {
    color: #ef9a9a;
  }
}

.hit-list {
  margin: 0 0 16px;
  padding: 0;
  list-style: none;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.75);

  li + li {
    margin-top: 4px;
  }
}

.result-slide-enter-active {
  transition: all 0.4s ease-out;
}

.result-slide-enter-from {
  opacity: 0;
  transform: translateY(16px);
}

@keyframes result-in {
  from {
    opacity: 0;
    transform: scale(0.95);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}
</style>
