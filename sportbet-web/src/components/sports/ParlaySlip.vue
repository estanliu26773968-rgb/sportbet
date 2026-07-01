<template>
  <div class="parlay-slip">
    <div v-if="legs.length" class="parlay-legs">
      <div
        v-for="(leg, index) in legs"
        :key="leg.oddsId"
        class="parlay-leg"
      >
        <div class="leg-head">
          <span class="leg-index">{{ index + 1 }}</span>
          <button class="leg-remove" type="button" @click="removeLeg(leg.oddsId)">移除</button>
        </div>
        <p class="leg-match">{{ legMatchTitle(leg) }}</p>
        <p class="leg-market">{{ leg.marketTypeDesc || leg.marketType }}</p>
        <p class="leg-pick">
          {{ leg.selectionDesc || leg.selection }}
          <span class="leg-odds">@ {{ formatOdds(leg.odds) }}</span>
        </p>
      </div>
    </div>
    <el-empty v-else description="串关至少选择 2 场，点击盘口加入购物车" :image-size="64" />

    <p v-if="legs.length && legs.length < 2" class="parlay-hint parlay-hint--warn">
      还需选择 {{ 2 - legs.length }} 场才可提交串关
    </p>
    <p v-else-if="legs.length >= 2" class="parlay-hint">
      已选 {{ legs.length }} 场 · 总赔率 {{ formatOdds(totalOdds) }}
    </p>

    <el-form
      v-if="legs.length"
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
          <span>串关总赔率</span>
          <span class="summary-odds">{{ formatOdds(totalOdds) }}</span>
        </div>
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
        :disabled="submitting || !canPlace"
        native-type="submit"
      >
        确认串关
      </el-button>
      <el-button class="clear-btn" plain @click="handleClear">清空串关</el-button>
    </el-form>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { ElMessage } from 'element-plus'
import * as parlayApi from '@/api/parlay'
import * as sportsbookApi from '@/api/sportsbook'
import { useOddsStore } from '@/stores/odds'
import { useParlayStore } from '@/stores/parlay'
import { useWalletStore } from '@/stores/wallet'
import { formatMoney } from '@/utils/format'
import { isLiveMatch } from '@/utils/matchStatus'

const emit = defineEmits(['success', 'clear'])

const walletStore = useWalletStore()
const oddsStore = useOddsStore()
const parlayStore = useParlayStore()
const { legs, totalOdds, canPlace } = storeToRefs(parlayStore)

const stake = ref(10)
const submitting = ref(false)
const quickStakes = [10, 20, 50, 100]

const maxStake = computed(() => {
  const balance = Number(walletStore.availableBalance)
  if (Number.isNaN(balance) || balance <= 0) {
    return 999999
  }
  return balance
})

const potentialWin = computed(() => parlayStore.calcPotentialWin(stake.value))

function formatOdds(value) {
  if (value == null || Number(value) === 0) return '—'
  return Number(value).toFixed(2)
}

function legMatchTitle(leg) {
  const match = oddsStore.getMatchById(leg.matchId)
  if (match?.homeTeam && match?.awayTeam) {
    return `${match.homeTeam} vs ${match.awayTeam}`
  }
  return `赛事 #${leg.matchId}`
}

function removeLeg(oddsId) {
  parlayStore.removeLeg(oddsId)
}

function handleClear() {
  parlayStore.clearLegs()
  emit('clear')
}

function genIdempotentKey() {
  return `PL_${Date.now()}_${Math.random().toString(36).slice(2, 10)}`
}

async function fetchAuthoritativeOdd(matchId, oddsId) {
  const response = await sportsbookApi.getOdds(matchId)
  const list = response.data.data ?? []
  const apiOdd = list.find((item) => item.oddsId === oddsId)
  if (apiOdd) {
    oddsStore.mergeApiOdd(apiOdd)
  }
  return apiOdd || null
}

function resolveBetType(apiOdds) {
  const types = [...new Set(apiOdds.map((item) => item.betType || 'PRE_MATCH'))]
  if (types.length > 1) {
    return null
  }
  if (types[0]) {
    return types[0]
  }
  const firstLeg = legs.value[0]
  const match = oddsStore.getMatchById(firstLeg?.matchId)
  return isLiveMatch(match) ? 'LIVE' : 'PRE_MATCH'
}

async function handleSubmit() {
  if (!canPlace.value) {
    ElMessage.warning('串关至少需要 2 场')
    return
  }
  if (!stake.value || stake.value < 10) {
    ElMessage.warning('最低投注金额为 10')
    return
  }

  submitting.value = true
  try {
    const validatedLegs = []
    for (const leg of legs.value) {
      const apiOdd = await fetchAuthoritativeOdd(leg.matchId, leg.oddsId)
      if (!apiOdd) {
        ElMessage.error(`盘口 ${leg.oddsId} 已失效，请重新选择`)
        return
      }
      if (apiOdd.status !== 0 && apiOdd.status !== undefined) {
        ElMessage.warning('当前盘口不可投注')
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
      ElMessage.warning('串关各场投注类型需一致（均为赛前或均为滚球）')
      return
    }

    const response = await parlayApi.placeParlay({
      betType,
      stakeAmount: stake.value,
      legs: validatedLegs.map(({ oddsId, oddsValue, oddsVersion }) => ({
        oddsId,
        oddsValue,
        oddsVersion,
      })),
      idempotentKey: genIdempotentKey(),
      oddsChangePolicy: 'REQUIRE_RECONFIRM',
    })

    const result = response.data.data
    ElMessage.success(`串关提交成功，订单号 ${result.orderNo}`)
    await walletStore.fetchBalance()
    emit('success', result)
    parlayStore.clearLegs()
    emit('clear')
  } catch {
    // request.js 已统一提示
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped lang="scss">
.parlay-slip {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.parlay-legs {
  display: flex;
  flex-direction: column;
  gap: 8px;
  max-height: 280px;
  overflow-y: auto;
}

.parlay-leg {
  padding: 10px 12px;
  background: var(--bg-elevated);
  border: 1px solid rgba(255, 255, 255, 0.06);
  border-radius: var(--border-radius);
}

.leg-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.leg-index {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  font-size: 11px;
  font-weight: 700;
  color: var(--color-success);
  background: rgba(0, 231, 1, 0.12);
}

.leg-remove {
  padding: 0;
  border: none;
  background: none;
  font-size: 12px;
  color: var(--text-secondary);
  cursor: pointer;

  &:hover {
    color: var(--color-danger);
  }
}

.leg-match {
  margin: 0 0 4px;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.leg-market,
.leg-pick {
  margin: 0 0 4px;
  font-size: 12px;
  color: var(--text-secondary);
}

.leg-odds {
  margin-left: 4px;
  color: var(--color-success);
  font-weight: 700;
}

.parlay-hint {
  margin: 0;
  font-size: 12px;
  color: var(--text-secondary);

  &--warn {
    color: #fbbf24;
  }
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

.summary-odds {
  font-size: 15px;
  font-weight: 700;
  color: var(--text-primary);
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
</style>
