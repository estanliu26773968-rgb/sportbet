<template>
  <div class="sports-page">
    <header class="page-header">
      <div class="header-row">
        <div>
          <h1 class="page-title">体育赛事</h1>
          <p class="page-desc">浏览赛事盘口，选择赔率并提交投注</p>
        </div>
        <span class="ws-status" :class="`ws-status--${wsStatus}`">
          <i class="ws-dot" />
          {{ wsStatusLabel }}
        </span>
      </div>
    </header>

    <MatchDevPanel
      :match-id="selectedMatchBase?.matchId"
      :match="selectedMatch"
      @updated="handleSimulatorUpdate"
    />

    <div class="sports-layout">
      <MatchListPanel
        ref="listRef"
        :matches="displayMatches"
        :selected-match-id="selectedMatch?.matchId"
        @select="handleSelectMatch"
        @loaded="handleMatchesLoaded"
      />

      <OddsBoard
        :match="selectedMatch"
        :odds="displayOdds"
        :loading="oddsLoading"
        :bet-mode="parlayStore.mode"
        :selected-odds-id="selectedOddsId"
        :parlay-odds-ids="parlayStore.legOddsIds"
        @select-odd="handleSelectOdd"
      />

      <BetSlip
        :match="selectedMatch"
        :selection-odds-id="selectedOddsId"
        @clear="selectedOddsId = null"
        @success="handleBetSuccess"
      />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'
import * as sportsbookApi from '@/api/sportsbook'
import BetSlip from '@/components/BetSlip.vue'
import MatchDevPanel from '@/components/sports/MatchDevPanel.vue'
import MatchListPanel from '@/components/sports/MatchListPanel.vue'
import OddsBoard from '@/components/sports/OddsBoard.vue'
import { useOddsStore } from '@/stores/odds'
import { useParlayStore } from '@/stores/parlay'
import { useWalletStore } from '@/stores/wallet'
import { formatMoney } from '@/utils/format'
import { isLiveMatch } from '@/utils/matchStatus'
import { getWsManager } from '@/websocket/wsManager'
import { ElMessage } from 'element-plus'

const oddsStore = useOddsStore()
const parlayStore = useParlayStore()
const walletStore = useWalletStore()
const { oddsMap, matchMap } = storeToRefs(oddsStore)

const listRef = ref()
const matches = ref([])
const selectedMatchBase = ref(null)
const selectedOddsId = ref(null)
const oddsLoading = ref(false)
const wsStatus = ref('disconnected')

const wsManager = getWsManager()
let unsubscribeWsStatus = null

const WS_STATUS_LABELS = {
  idle: '未连接',
  connecting: '连接中…',
  connected: '实时已连接',
  reconnecting: '重连中…',
  disconnected: '已断开',
}

const wsStatusLabel = computed(() => WS_STATUS_LABELS[wsStatus.value] || wsStatus.value)

const displayMatches = computed(() => {
  void matchMap.value
  return matches.value.map((match) => oddsStore.mergeMatchPatch(match))
})

const selectedMatch = computed(() => {
  if (!selectedMatchBase.value) {
    return null
  }
  void matchMap.value
  return oddsStore.mergeMatchPatch(selectedMatchBase.value)
})

const displayOdds = computed(() => {
  if (!selectedMatchBase.value?.matchId) {
    return []
  }
  void oddsMap.value
  const betType = isLiveMatch(selectedMatch.value) ? 'LIVE' : 'PRE_MATCH'
  return oddsStore.getOddsForMatch(selectedMatchBase.value.matchId).filter((odd) => {
    const status = odd.wsStatus ?? odd.status ?? 0
    return (odd.betType || 'PRE_MATCH') === betType && status === 0
  })
})

watch(displayOdds, (odds) => {
  if (!selectedOddsId.value) {
    return
  }
  if (!odds.some((odd) => odd.oddsId === selectedOddsId.value)) {
    selectedOddsId.value = null
  }
})

async function loadOdds(matchId) {
  if (!matchId) {
    return
  }

  oddsLoading.value = true
  try {
    const response = await sportsbookApi.getOdds(matchId)
    const list = response.data.data ?? []
    oddsStore.seedOdds(matchId, list)
  } catch {
    oddsStore.seedOdds(matchId, [])
  } finally {
    oddsLoading.value = false
  }
}

async function handleSelectMatch(match) {
  const base = matches.value.find((item) => item.matchId === match.matchId) || match
  selectedMatchBase.value = base
  selectedOddsId.value = null
  oddsStore.mergeMatchPatch(base)
  await loadOdds(base.matchId)
}

function handleSelectOdd(odd) {
  if (parlayStore.mode === 'parlay') {
    const result = parlayStore.toggleLeg(odd.oddsId, selectedMatch.value)
    if (result?.limited) {
      ElMessage.warning('串关最多 8 场')
    }
    if (selectedMatch.value) {
      oddsStore.mergeMatchPatch(selectedMatch.value)
    }
    return
  }
  selectedOddsId.value = odd.oddsId
}

function handleMatchesLoaded(list) {
  matches.value = list
  for (const match of list) {
    oddsStore.mergeMatchPatch(match)
  }
  oddsStore.retainMatches(list.map((item) => item.matchId))
  if (!selectedMatchBase.value && list.length) {
    handleSelectMatch(list[0])
  }
}

function handleBetSuccess() {
  selectedOddsId.value = null
  if (parlayStore.mode === 'parlay') {
    parlayStore.clearLegs()
  }
}

function patchMatchInList(match) {
  if (!match?.matchId) {
    return
  }
  const index = matches.value.findIndex((item) => String(item.matchId) === String(match.matchId))
  if (index >= 0) {
    matches.value[index] = { ...matches.value[index], ...match }
  }
  if (selectedMatchBase.value && String(selectedMatchBase.value.matchId) === String(match.matchId)) {
    selectedMatchBase.value = { ...selectedMatchBase.value, ...match }
  }
}

async function handleSimulatorUpdate(payload) {
  const state = payload?.state ?? payload
  const action = payload?.action
  if (!state?.match) {
    return
  }
  oddsStore.applySimulatorState(state)
  patchMatchInList(state.match)
  await loadOdds(state.match.matchId)
  listRef.value?.reload()

  if (action === 'finish') {
    const beforeAvailable = Number(walletStore.availableBalance) || 0
    const beforeFrozen = Number(walletStore.frozenBalance) || 0
    const { after } = await walletStore.waitForSettlementStable()
    const delta = after.available - beforeAvailable
    if (delta > 0.001) {
      ElMessage.success(`结算完成，可用余额 ${formatMoney(after.available, 'CNY')}（+${formatMoney(delta, 'CNY')}）`)
    } else if (beforeFrozen > after.frozen + 0.001) {
      ElMessage.info(`结算完成，可用余额 ${formatMoney(after.available, 'CNY')}（输掉注单：下注时已扣款，结算不再扣可用余额）`)
    } else {
      ElMessage.success(`结算完成，当前可用余额 ${formatMoney(after.available, 'CNY')}`)
    }
  } else {
    walletStore.fetchFiatBalance()
  }
}

onMounted(() => {
  unsubscribeWsStatus = wsManager.onStatusChange((status) => {
    wsStatus.value = status
  })
  wsManager.connect()
})

onUnmounted(() => {
  unsubscribeWsStatus?.()
  wsManager.disconnect()
  selectedOddsId.value = null
  selectedMatchBase.value = null
  oddsStore.clear()
})
</script>

<style scoped lang="scss">
.sports-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-header {
  padding: 4px 0;
}

.header-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.page-title {
  margin: 0 0 6px;
  font-size: 22px;
  font-weight: 700;
  color: var(--text-primary);
}

.page-desc {
  margin: 0;
  font-size: 14px;
  color: var(--text-secondary);
}

.ws-status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 12px;
  color: var(--text-secondary);
  background: var(--bg-elevated);
  white-space: nowrap;

  &--connected {
    color: var(--color-success);
  }

  &--reconnecting,
  &--connecting {
    color: #fbbf24;
  }
}

.ws-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: currentColor;
}

.sports-layout {
  display: grid;
  grid-template-columns: minmax(260px, 300px) minmax(0, 1fr) minmax(260px, 300px);
  gap: 16px;
  align-items: start;
}

@media (max-width: 1200px) {
  .sports-layout {
    grid-template-columns: 1fr;
  }
}
</style>
