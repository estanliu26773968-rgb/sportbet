<template>
  <view class="sports-page">
    <view class="mode-bar">
      <text class="mode-link" @click="goParlay">串关模式 →</text>
    </view>
    <view class="ws-bar">
      <view class="ws-dot" :class="`ws-dot--${wsStatus}`" />
      <text class="ws-text">{{ wsStatusLabel }}</text>
    </view>

    <scroll-view scroll-y class="match-list" @scrolltolower="loadMore">
      <view v-if="listLoading && !matches.length" class="loading-wrap">
        <uni-load-more status="loading" />
      </view>

      <MatchCard
        v-for="match in displayMatches"
        :key="match.matchId"
        :match="match"
        :class="{ 'match-card--active': selectedMatch?.matchId === match.matchId }"
        @select="handleSelectMatch"
      />

      <uni-load-more v-if="matches.length" :status="loadMoreStatus" />
    </scroll-view>

    <view v-if="selectedMatch" class="odds-panel">
      <view class="panel-head">
        <text class="panel-title">{{ selectedMatch.homeTeam }} vs {{ selectedMatch.awayTeam }}</text>
        <text class="panel-sub">{{ selectedMatch.leagueName }}</text>
      </view>

      <view v-if="oddsLoading" class="loading-wrap">
        <uni-load-more status="loading" />
      </view>
      <OddsMarketBoard
        v-else
        :odds="displayOdds"
        :selected-odds-id="selectedOddsId"
        @select="handleSelectOdd"
      />

      <button
        v-if="selectedOddsId"
        class="btn-bet"
        @click="betSlipOpen = true"
      >
        打开投注单
      </button>
    </view>

    <BetSlipSheet
      v-model="betSlipOpen"
      :match="selectedMatch"
      :selection-odds-id="selectedOddsId"
      @clear="selectedOddsId = null"
      @success="handleBetSuccess"
    />
  </view>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { onPullDownRefresh, onShow, onHide } from '@dcloudio/uni-app'
import {
  sportsbookApi,
  useOddsStore,
  useUserStore,
  useWalletStore,
  getWsManager,
} from '@sportbet/shared'
import { useConsistencySync } from '@/composables/useConsistencySync.js'
import MatchCard from '@/components/sports/MatchCard.vue'
import OddsMarketBoard from '@/components/sports/OddsMarketBoard.vue'
import BetSlipSheet from '@/components/sports/BetSlipSheet.vue'

const userStore = useUserStore()
const walletStore = useWalletStore()
const oddsStore = useOddsStore()
const { oddsMap, matchMap } = storeToRefs(oddsStore)

const matches = ref([])
const selectedMatchBase = ref(null)
const selectedOddsId = ref(null)
const listLoading = ref(false)
const oddsLoading = ref(false)
const betSlipOpen = ref(false)
const wsStatus = ref('disconnected')
const pageNum = ref(1)
const total = ref(0)
const pageSize = 10

const wsManager = getWsManager()
let unsubscribeWsStatus = null

const { onReconnect } = useConsistencySync({
  getMatchIds: () => (selectedMatchBase.value?.matchId ? [selectedMatchBase.value.matchId] : []),
  autoOnShow: false,
})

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
  if (!selectedMatchBase.value) return null
  void matchMap.value
  return oddsStore.mergeMatchPatch(selectedMatchBase.value)
})

function isLiveMatch(match) {
  const status = match?.matchStatus
  if (status === 1) return true
  if (typeof status === 'string' && status.toUpperCase() === 'LIVE') return true
  return false
}

const displayOdds = computed(() => {
  if (!selectedMatchBase.value?.matchId) return []
  void oddsMap.value
  const betType = isLiveMatch(selectedMatch.value) ? 'LIVE' : 'PRE_MATCH'
  return oddsStore.getOddsForMatch(selectedMatchBase.value.matchId).filter((odd) => {
    const status = odd.wsStatus ?? odd.status ?? 0
    return (odd.betType || 'PRE_MATCH') === betType && status === 0
  })
})

const loadMoreStatus = computed(() => {
  if (listLoading.value) return 'loading'
  if (matches.value.length >= total.value) return 'noMore'
  return 'more'
})

function ensureLogin() {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return false
  }
  return true
}

async function loadMatches(reset = false) {
  if (reset) {
    pageNum.value = 1
  }
  listLoading.value = true
  try {
    const response = await sportsbookApi.listMatches({
      pageNum: pageNum.value,
      pageSize,
    })
    const data = response.data.data
    total.value = data?.total ?? 0
    const records = data?.records ?? []
    if (reset) {
      matches.value = records
      oddsStore.retainMatches(records.map((item) => item.matchId))
    } else {
      matches.value = [...matches.value, ...records]
    }
    if (!selectedMatchBase.value && matches.value.length) {
      await handleSelectMatch(matches.value[0])
    }
  } catch {
    if (reset) matches.value = []
  } finally {
    listLoading.value = false
  }
}

async function loadMore() {
  if (listLoading.value || matches.value.length >= total.value) return
  pageNum.value += 1
  await loadMatches(false)
}

async function loadOdds(matchId) {
  if (!matchId) return
  oddsLoading.value = true
  try {
    const response = await sportsbookApi.getOdds(matchId)
    oddsStore.seedOdds(matchId, response.data.data ?? [])
  } catch {
    oddsStore.seedOdds(matchId, [])
  } finally {
    oddsLoading.value = false
  }
}

async function handleSelectMatch(match) {
  selectedMatchBase.value = match
  selectedOddsId.value = null
  await loadOdds(match.matchId)
}

function handleSelectOdd(odd) {
  selectedOddsId.value = odd.oddsId
  betSlipOpen.value = true
}

function handleBetSuccess() {
  selectedOddsId.value = null
  walletStore.fetchFiatBalance()
}

function goParlay() {
  uni.navigateTo({ url: '/pages/parlay/index' })
}

function connectWs() {
  wsManager.connect()
  unsubscribeWsStatus = wsManager.onStatusChange((status) => {
    wsStatus.value = status
    if (status === 'connected' && selectedMatchBase.value?.matchId) {
      onReconnect().catch(() => {})
    }
  })
}

onShow(() => {
  if (!ensureLogin()) return
  connectWs()
  walletStore.fetchFiatBalance()
})

onHide(() => {
  wsManager.disconnect()
})

onMounted(async () => {
  if (!ensureLogin()) return
  await loadMatches(true)
})

onUnmounted(() => {
  unsubscribeWsStatus?.()
  wsManager.disconnect()
})

onPullDownRefresh(async () => {
  await loadMatches(true)
  if (selectedMatchBase.value?.matchId) {
    await loadOdds(selectedMatchBase.value.matchId)
  }
  uni.stopPullDownRefresh()
})
</script>

<style scoped lang="scss">
.sports-page {
  display: flex;
  flex-direction: column;
  height: calc(100vh - var(--window-top, 0px) - 50px - env(safe-area-inset-bottom));
  background: var(--bg-page);
}

.mode-bar {
  padding: 12rpx 24rpx;
  background: rgba(0, 230, 118, 0.08);
  border-bottom: 1px solid var(--border-color);
}

.mode-link {
  font-size: 26rpx;
  color: var(--color-primary);
  font-weight: 600;
}

.ws-bar {
  display: flex;
  align-items: center;
  gap: 12rpx;
  padding: 16rpx 24rpx;
  background: var(--bg-card);
  border-bottom: 1px solid var(--border-color);
}

.ws-dot {
  width: 16rpx;
  height: 16rpx;
  border-radius: 50%;
  background: var(--text-secondary);

  &--connected {
    background: var(--color-primary);
  }

  &--reconnecting,
  &--connecting {
    background: var(--color-warning);
  }
}

.ws-text {
  font-size: 24rpx;
  color: var(--text-secondary);
}

.match-list {
  flex: 1;
  padding: 16rpx 24rpx;
  max-height: 42vh;
}

.match-card--active {
  border-color: var(--color-primary) !important;
}

.odds-panel {
  flex: 1;
  padding: 24rpx;
  background: var(--bg-card);
  border-top: 1px solid var(--border-color);
  overflow-y: auto;
}

.panel-head {
  margin-bottom: 20rpx;
}

.panel-title {
  display: block;
  font-size: 30rpx;
  font-weight: 600;
  color: var(--text-primary);
}

.panel-sub {
  font-size: 24rpx;
  color: var(--text-secondary);
}

.btn-bet {
  margin-top: 24rpx;
  background: var(--color-primary);
  color: #0d0d18;
  border: none;
  border-radius: 12rpx;
  font-weight: 600;
}

.loading-wrap {
  padding: 24rpx;
  text-align: center;
}
</style>
