<template>
  <aside class="bet-slip">
    <div class="slip-header">
      <h3 class="slip-title">投注单</h3>
      <el-radio-group
        v-model="parlayStore.mode"
        size="small"
        class="mode-toggle"
        @change="handleModeChange"
      >
        <el-radio-button value="single">单关</el-radio-button>
        <el-radio-button value="parlay">串关</el-radio-button>
      </el-radio-group>
    </div>

    <ParlaySlip
      v-if="isParlayMode"
      @success="(result) => emit('success', result)"
      @clear="emit('clear')"
    />

    <template v-else>
    <div class="slip-title-row">
      <span v-if="displaySelection" class="bet-type-tag" :class="betTypeTagClass">{{ betTypeLabel }}</span>
    </div>

    <div v-if="displaySelection" class="slip-selection" :class="{ 'slip-selection--live': isLiveBet }">
      <p v-if="isLiveBet" class="live-bet-hint">
        <span class="live-dot" /> 当前为滚球投注，赔率可能随时变化
      </p>
      <p class="selection-match">{{ matchTitle }}</p>
      <p class="selection-market">{{ displaySelection.marketTypeDesc || displaySelection.marketType }}</p>
      <p class="selection-pick">
        {{ displaySelection.selectionDesc || displaySelection.selection }}
        <span
          class="selection-odds"
          :class="oddsFlashClass"
        >
          @ {{ formatOdds(displaySelection.odds) }}
        </span>
      </p>
      <p v-if="wsStatusHint" class="odds-ws-hint">{{ wsStatusHint }}</p>
    </div>
    <el-empty v-else description="请选择盘口" :image-size="64" />

    <el-form
      v-if="displaySelection"
      class="slip-form"
      label-position="top"
      @submit.prevent="handleSubmit"
    >
      <el-form-item label="投注金额">
        <el-input-number
          v-model="stake"
          :min="10"
          :max="maxStake"
          :precision="2"
          :step="10"
          class="full-width"
        />
      </el-form-item>

      <div class="quick-stakes">
        <el-button
          v-for="amount in quickStakes"
          :key="amount"
          size="small"
          plain
          @click="stake = amount"
        >
          {{ amount }}
        </el-button>
      </div>

      <div class="slip-summary">
        <div class="summary-row">
          <span>预计可赢</span>
          <span class="summary-value">{{ formatMoney(potentialWin) }}</span>
        </div>
        <div class="summary-row">
          <span>可用余额</span>
          <span>{{ formatMoney(walletStore.availableBalance) }}</span>
        </div>
      </div>

      <el-button
        class="submit-btn"
        type="primary"
        :loading="submitting"
        :disabled="submitting"
        native-type="submit"
      >
        确认下注
      </el-button>
      <el-button class="clear-btn" plain @click="handleClear">清空</el-button>
    </el-form>
    </template>
  </aside>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'
import { ElMessage } from 'element-plus'
import * as sportsbookApi from '@/api/sportsbook'
import ParlaySlip from '@/components/sports/ParlaySlip.vue'
import { useOddsStore } from '@/stores/odds'
import { useParlayStore } from '@/stores/parlay'
import { useWalletStore } from '@/stores/wallet'
import { formatMoney } from '@/utils/format'
import { formatBetTypeLabel, isLiveMatch } from '@/utils/matchStatus'

const props = defineProps({
  match: {
    type: Object,
    default: null,
  },
  selectionOddsId: {
    type: [Number, String],
    default: null,
  },
})

const emit = defineEmits(['success', 'clear'])

const walletStore = useWalletStore()
const oddsStore = useOddsStore()
const parlayStore = useParlayStore()
const { oddsMap } = storeToRefs(oddsStore)
const isParlayMode = computed(() => parlayStore.mode === 'parlay')

const stake = ref(10)
const submitting = ref(false)
const quickStakes = [10, 20, 50, 100]

const displaySelection = computed(() => {
  if (!props.selectionOddsId) {
    return null
  }
  void oddsMap.value
  return oddsStore.toSelectionShape(props.selectionOddsId)
})

const maxStake = computed(() => {
  const balance = Number(walletStore.availableBalance)
  if (Number.isNaN(balance) || balance <= 0) {
    return 999999
  }
  return balance
})

const matchTitle = computed(() => {
  if (!props.match) return ''
  return `${props.match.homeTeam} vs ${props.match.awayTeam}`
})

const isLiveBet = computed(() => {
  if (displaySelection.value?.betType) {
    return displaySelection.value.betType === 'LIVE'
  }
  return isLiveMatch(props.match)
})

const betTypeLabel = computed(() => {
  if (isLiveBet.value) return '滚球投注'
  return formatBetTypeLabel(displaySelection.value?.betType || 'PRE_MATCH') + '投注'
})

const betTypeTagClass = computed(() => (
  isLiveBet.value ? 'bet-type-tag--live' : 'bet-type-tag--prematch'
))

const potentialWin = computed(() => {
  if (!displaySelection.value?.odds || !stake.value) {
    return 0
  }
  return Number((stake.value * displaySelection.value.odds).toFixed(2))
})

const wsStatusHint = computed(() => {
  const wsStatus = displaySelection.value?.wsStatus
  if (wsStatus === 1) {
    return '实时展示：盘口暂停（提交时以服务端校验为准）'
  }
  if (wsStatus === 2) {
    return '实时展示：盘口关闭（提交时以服务端校验为准）'
  }
  return ''
})

const oddsFlashClass = computed(() => {
  const trend = displaySelection.value?.trend
  if (trend === 'up') return 'selection-odds--up'
  if (trend === 'down') return 'selection-odds--down'
  return ''
})

watch(() => props.selectionOddsId, () => {
  stake.value = 10
})

function formatOdds(value) {
  if (value == null) return '—'
  return Number(value).toFixed(2)
}

function genIdempotentKey() {
  return `SB_${Date.now()}_${Math.random().toString(36).slice(2, 10)}`
}

function resolveBetType(apiOdd) {
  if (apiOdd?.betType) {
    return apiOdd.betType
  }
  const storeOdd = oddsStore.getOddById(props.selectionOddsId)
  if (storeOdd?.betType) {
    return storeOdd.betType
  }
  const status = props.match?.matchStatus
  if (status === 1 || (typeof status === 'string' && status.toUpperCase() === 'LIVE')) {
    return 'LIVE'
  }
  return 'PRE_MATCH'
}

function handleClear() {
  emit('clear')
}

function handleModeChange(mode) {
  parlayStore.setMode(mode)
  if (mode === 'single') {
    emit('clear')
  }
}

async function fetchAuthoritativeOdd(oddsId) {
  if (!props.match?.matchId) {
    return null
  }
  const response = await sportsbookApi.getOdds(props.match.matchId)
  const list = response.data.data ?? []
  const apiOdd = list.find((item) => item.oddsId === oddsId)
  if (apiOdd) {
    oddsStore.mergeApiOdd(apiOdd)
  }
  return apiOdd || null
}

async function handleSubmit() {
  if (!props.selectionOddsId || !props.match?.matchId) {
    return
  }
  if (!stake.value || stake.value < 10) {
    ElMessage.warning('最低投注金额为 10')
    return
  }

  submitting.value = true
  try {
    const apiOdd = await fetchAuthoritativeOdd(props.selectionOddsId)
    if (!apiOdd) {
      ElMessage.error('盘口已失效，请重新选择')
      return
    }
    if (apiOdd.status !== 0 && apiOdd.status !== undefined) {
      ElMessage.warning('当前盘口不可投注')
      return
    }

    const response = await sportsbookApi.placeBet({
      betType: resolveBetType(apiOdd),
      totalStake: stake.value,
      selections: [{
        oddsId: apiOdd.oddsId,
        oddsValue: apiOdd.odds,
        oddsVersion: apiOdd.version,
      }],
      idempotentKey: genIdempotentKey(),
    })
    const result = response.data.data
    ElMessage.success(`下注成功，订单号 ${result.orderNo}`)
    await walletStore.fetchBalance()
    emit('success', result)
    emit('clear')
  } catch {
    // request.js 已统一提示
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped lang="scss">
.bet-slip {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 480px;
  padding: 16px;
  background: color-mix(in srgb, var(--bg-card) 88%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: calc(var(--border-radius) + 4px);
  box-shadow: var(--box-shadow);
}

.slip-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.slip-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}

.slip-title-row {
  min-height: 0;
}

.mode-toggle {
  flex-shrink: 0;
}

.bet-type-tag {
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 700;

  &--live {
    color: var(--color-success);
    background: rgba(0, 231, 1, 0.14);
    border: 1px solid rgba(0, 231, 1, 0.3);
  }

  &--prematch {
    color: #60a5fa;
    background: rgba(96, 165, 250, 0.12);
  }
}

.slip-selection {
  padding: 12px;
  background: var(--bg-elevated);
  border-radius: var(--border-radius);

  &--live {
    border: 1px solid rgba(0, 231, 1, 0.22);
    background: linear-gradient(180deg, rgba(0, 231, 1, 0.08), var(--bg-elevated));
  }

  p {
    margin: 0 0 6px;
    font-size: 13px;
    color: var(--text-secondary);

    &:last-child {
      margin-bottom: 0;
    }
  }
}

.selection-match {
  font-weight: 600;
  color: var(--text-primary) !important;
}

.selection-pick {
  color: var(--text-primary) !important;
}

.selection-odds {
  margin-left: 6px;
  color: var(--color-success);
  font-weight: 700;
  transition: color 0.2s;

  &--up {
    animation: slip-odds-up 0.6s ease;
  }

  &--down {
    animation: slip-odds-down 0.6s ease;
  }
}

.live-bet-hint {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 8px !important;
  padding: 6px 8px;
  border-radius: 6px;
  font-size: 12px !important;
  color: var(--color-success) !important;
  background: rgba(0, 231, 1, 0.1);
}

.live-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--color-success);
  animation: live-pulse 1.4s ease-in-out infinite;
}

@keyframes live-pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.4; }
}

.odds-ws-hint {
  color: var(--text-secondary) !important;
  font-size: 12px !important;
}

.slip-form {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.full-width {
  width: 100%;
}

.quick-stakes {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.slip-summary {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 12px;
  background: var(--bg-elevated);
  border-radius: var(--border-radius);
}

.summary-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
  color: var(--text-secondary);
}

.summary-value {
  font-size: 16px;
  font-weight: 700;
  color: var(--color-success);
}

.submit-btn {
  width: 100%;
  --el-button-bg-color: var(--color-success);
  --el-button-border-color: var(--color-success);
  --el-button-hover-bg-color: #1fff20;
  --el-button-hover-border-color: #1fff20;
}

.clear-btn {
  width: 100%;
}

:deep(.el-form-item__label) {
  color: var(--text-secondary);
}

@keyframes slip-odds-up {
  50% {
    color: #1fff20;
  }
}

@keyframes slip-odds-down {
  50% {
    color: var(--color-danger);
  }
}
</style>
