<template>
  <div class="blackjack-play">
    <header class="play-header">
      <el-button text @click="router.push('/casino/blackjack')">← 返回</el-button>
      <div class="play-title">
        <h1>{{ table?.tableName || '21点' }}</h1>
        <p>限红 {{ formatMoney(table?.minBet) }} - {{ formatMoney(table?.maxBet) }}</p>
      </div>
      <div class="wallet-chip">
        余额 {{ formatMoney(walletStore.availableBalance) }}
      </div>
    </header>

    <section v-loading="loading" class="play-body">
      <div class="felt-table">
        <div class="hand-block hand-block--dealer">
          <div class="hand-label">
            <span>庄家</span>
            <strong v-if="game?.dealerHand">{{ game.dealerHand.handValue || '?' }}</strong>
          </div>
          <div class="hand-cards">
            <PlayingCard
              v-for="(code, i) in dealerCards"
              :key="`d-${i}-${code ?? 'hole'}`"
              :code="code || ''"
              :hidden="code == null"
              :dealing="dealingAnim"
            />
          </div>
        </div>

        <div class="hand-block hand-block--player">
          <div class="hand-label">
            <span>玩家</span>
            <strong v-if="game?.playerHand">{{ game.playerHand.handValue }}</strong>
          </div>
          <div class="hand-cards">
            <PlayingCard
              v-for="(code, i) in playerCards"
              :key="`p-${i}-${code}`"
              :code="code"
              :dealing="dealingAnim"
            />
          </div>
          <div v-if="game?.playerHand?.blackjack" class="hand-badge">Blackjack!</div>
          <div v-else-if="game?.playerHand?.bust" class="hand-badge hand-badge--bust">爆牌</div>
        </div>
      </div>

      <div v-if="phase === 'bet'" class="control-panel">
        <el-form label-position="top">
          <el-form-item label="下注金额">
            <el-input-number
              v-model="betAmount"
              :min="minBet"
              :max="maxBet"
              :step="10"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>
        </el-form>
        <el-button type="primary" class="action-btn" :loading="busy" @click="handleStart">
          发牌开始
        </el-button>
      </div>

      <div v-else-if="phase === 'playing'" class="control-panel control-panel--actions">
        <el-button
          type="primary"
          class="action-btn"
          :disabled="!game?.canHit || busy"
          :loading="busy && pendingAction === 'HIT'"
          @click="handleAction('HIT')"
        >
          HIT 要牌
        </el-button>
        <el-button
          type="warning"
          class="action-btn"
          :disabled="!game?.canStand || busy"
          :loading="busy && pendingAction === 'STAND'"
          @click="handleAction('STAND')"
        >
          STAND 停牌
        </el-button>
        <el-button
          type="danger"
          class="action-btn"
          :disabled="!game?.canDouble || busy"
          :loading="busy && pendingAction === 'DOUBLE'"
          @click="handleAction('DOUBLE')"
        >
          DOUBLE 加倍
        </el-button>
      </div>

      <div v-else-if="phase === 'settled'" class="control-panel">
        <el-button type="primary" class="action-btn" @click="resetRound">再来一局</el-button>
      </div>
    </section>

    <Transition name="settle-fade">
      <div v-if="settlementVisible" class="settlement-overlay" @click="dismissSettlement">
        <div class="settlement-card" :class="`settlement-card--${settlementTone}`" @click.stop>
          <p class="settlement-label">本局结算</p>
          <h2>{{ settlementTitle }}</h2>
          <p v-if="settlement?.payoutAmount != null" class="settlement-payout">
            派彩 {{ formatMoney(settlement.payoutAmount) }}
          </p>
          <p class="settlement-meta">
            有效投注 {{ formatMoney(settlement?.effectiveBet ?? settlement?.betAmount) }}
          </p>
          <el-button type="primary" @click="dismissSettlement">继续</el-button>
        </div>
      </div>
    </Transition>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import * as blackjackApi from '@/api/blackjack'
import * as casinoApi from '@/api/casino'
import PlayingCard from '@/components/casino/PlayingCard.vue'
import { BJ_OUTCOME_LABEL, BJ_STATUS } from '@/constants/blackjack'
import { useWalletStore } from '@/stores/wallet'
import { formatMoney } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const walletStore = useWalletStore()

const tableId = computed(() => Number(route.params.tableId))
const table = ref(null)
const loading = ref(false)
const busy = ref(false)
const pendingAction = ref('')
const betAmount = ref(100)
const game = ref(null)
const settlement = ref(null)
const settlementVisible = ref(false)
const dealingAnim = ref(false)

const minBet = computed(() => Number(table.value?.minBet) || 10)
const maxBet = computed(() => Number(table.value?.maxBet) || 5000)

const phase = computed(() => {
  if (!game.value) return 'bet'
  if (game.value.status === BJ_STATUS.SETTLED) return 'settled'
  if (game.value.status === BJ_STATUS.PLAYING) return 'playing'
  return 'bet'
})

const playerCards = computed(() => game.value?.playerHand?.cards?.filter(Boolean) || [])
const dealerCards = computed(() => {
  const cards = game.value?.dealerHand?.cards?.filter(Boolean) || []
  if (game.value?.status === BJ_STATUS.PLAYING && cards.length === 1) {
    return [...cards, null]
  }
  return cards
})

const settlementTitle = computed(() => {
  const outcome = settlement.value?.handOutcome
  return BJ_OUTCOME_LABEL[outcome] || outcome || '结算完成'
})

const settlementTone = computed(() => {
  const s = settlement.value?.settleStatus || settlement.value?.handOutcome
  if (s === 'WIN' || s === 'BLACKJACK') return 'win'
  if (s === 'PUSH') return 'push'
  return 'lose'
})

function newIdem(prefix) {
  return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`
}

async function loadTable() {
  loading.value = true
  try {
    const res = await casinoApi.listTables()
    const list = res.data.data || []
    table.value = list.find((t) => t.tableId === tableId.value) || { tableId: tableId.value, tableName: '21点桌台' }
    betAmount.value = Math.max(minBet.value, Math.min(betAmount.value, maxBet.value))
  } finally {
    loading.value = false
  }
}

async function handleStart() {
  if (busy.value) return
  busy.value = true
  dealingAnim.value = true
  try {
    const res = await blackjackApi.startGame({
      tableId: tableId.value,
      betAmount: betAmount.value,
      idempotentKey: newIdem('bj-start'),
    })
    game.value = res.data.data
    await walletStore.fetchBalance()
    if (game.value?.status === BJ_STATUS.SETTLED) {
      await loadSettlement(game.value.orderNo)
    }
  } catch (err) {
    ElMessage.error(err?.message || '开局失败')
  } finally {
    busy.value = false
    setTimeout(() => { dealingAnim.value = false }, 600)
  }
}

async function handleAction(action) {
  if (!game.value?.orderNo || busy.value) return
  busy.value = true
  pendingAction.value = action
  dealingAnim.value = true
  try {
    const res = await blackjackApi.action({
      orderNo: game.value.orderNo,
      action,
      idempotentKey: newIdem(`bj-${action.toLowerCase()}`),
    })
    game.value = res.data.data
    await walletStore.fetchBalance()
    if (game.value?.status === BJ_STATUS.SETTLED) {
      await loadSettlement(game.value.orderNo)
    }
  } catch (err) {
    ElMessage.error(err?.message || '操作失败')
  } finally {
    busy.value = false
    pendingAction.value = ''
    setTimeout(() => { dealingAnim.value = false }, 500)
  }
}

async function loadSettlement(orderNo) {
  try {
    const res = await blackjackApi.getResult(orderNo)
    settlement.value = res.data.data
    settlementVisible.value = true
  } catch {
    settlement.value = null
  }
}

function dismissSettlement() {
  settlementVisible.value = false
}

function resetRound() {
  game.value = null
  settlement.value = null
  settlementVisible.value = false
}

onMounted(async () => {
  await walletStore.fetchBalance()
  await loadTable()
})
</script>

<style scoped lang="scss">
.blackjack-play {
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
    color: var(--text-primary);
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
  max-width: 720px;
  margin: 0 auto;
}

.felt-table {
  padding: 28px 20px;
  border-radius: 16px;
  background: radial-gradient(ellipse at center, #1b5e3a 0%, #0d3320 100%);
  border: 3px solid rgba(184, 134, 11, 0.45);
  box-shadow: inset 0 0 40px rgba(0, 0, 0, 0.35);
  display: flex;
  flex-direction: column;
  gap: 32px;
  min-height: 320px;
}

.hand-block {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.hand-label {
  display: flex;
  align-items: center;
  gap: 10px;
  color: rgba(255, 255, 255, 0.85);
  font-size: 14px;

  strong {
    font-size: 20px;
    color: #ffd54f;
  }
}

.hand-cards {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  min-height: 108px;
}

.hand-badge {
  align-self: flex-start;
  padding: 4px 10px;
  border-radius: 6px;
  background: rgba(255, 213, 79, 0.2);
  color: #ffd54f;
  font-size: 12px;
  font-weight: 700;

  &--bust {
    background: rgba(229, 57, 53, 0.25);
    color: #ef9a9a;
  }
}

.control-panel {
  padding: 20px;
  background: color-mix(in srgb, var(--bg-card) 90%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 12px;

  &--actions {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(120px, 1fr));
    gap: 12px;
  }
}

.action-btn {
  width: 100%;
}

.settlement-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.65);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2000;
  backdrop-filter: blur(4px);
}

.settlement-card {
  min-width: 280px;
  padding: 32px 28px;
  border-radius: 16px;
  text-align: center;
  animation: settle-pop 0.45s cubic-bezier(0.34, 1.56, 0.64, 1);

  &--win {
    background: linear-gradient(160deg, #1b5e20, #0d3311);
    border: 2px solid #66bb6a;
  }

  &--lose {
    background: linear-gradient(160deg, #4a1515, #2d0a0a);
    border: 2px solid #ef5350;
  }

  &--push {
    background: linear-gradient(160deg, #37474f, #263238);
    border: 2px solid #90a4ae;
  }

  h2 {
    margin: 8px 0 16px;
    font-size: 32px;
    color: #fff;
  }
}

.settlement-label {
  margin: 0;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.7);
  text-transform: uppercase;
  letter-spacing: 0.08em;
}

.settlement-payout {
  margin: 0 0 8px;
  font-size: 22px;
  font-weight: 700;
  color: #ffd54f;
}

.settlement-meta {
  margin: 0 0 20px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.65);
}

.settle-fade-enter-active,
.settle-fade-leave-active {
  transition: opacity 0.3s ease;
}

.settle-fade-enter-from,
.settle-fade-leave-to {
  opacity: 0;
}

@keyframes settle-pop {
  from {
    opacity: 0;
    transform: scale(0.7);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}
</style>
