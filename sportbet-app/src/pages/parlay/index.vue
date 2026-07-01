<template>
  <view class="parlay-page">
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
        <text class="panel-sub">点击盘口加入串关（同场替换）</text>
      </view>
      <view v-if="oddsLoading" class="loading-wrap">
        <uni-load-more status="loading" />
      </view>
      <OddsMarketBoard
        v-else
        :odds="displayOdds"
        :parlay-odds-ids="parlayStore.legOddsIds"
        @select="handleParlaySelect"
      />
    </view>

    <view v-if="parlayStore.legCount > 0" class="slip-fixed">
      <ParlaySlipBar :stake="defaultStake" />
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import { sportsbookApi, useOddsStore, useUserStore } from '@sportbet/shared'
import { useParlayStore } from '@/store/parlay.js'
import MatchCard from '@/components/sports/MatchCard.vue'
import OddsMarketBoard from '@/components/sports/OddsMarketBoard.vue'
import ParlaySlipBar from '@/components/parlay/ParlaySlipBar.vue'

const userStore = useUserStore()
const oddsStore = useOddsStore()
const parlayStore = useParlayStore()
const { oddsMap, matchMap } = storeToRefs(oddsStore)

const matches = ref([])
const selectedMatchBase = ref(null)
const listLoading = ref(false)
const oddsLoading = ref(false)
const pageNum = ref(1)
const total = ref(0)
const pageSize = 10
const defaultStake = 100

const displayMatches = computed(() => {
  void matchMap.value
  return matches.value.map((m) => oddsStore.mergeMatchPatch(m))
})

const selectedMatch = computed(() => {
  if (!selectedMatchBase.value) return null
  void matchMap.value
  return oddsStore.mergeMatchPatch(selectedMatchBase.value)
})

const displayOdds = computed(() => {
  if (!selectedMatch.value?.matchId) return []
  void oddsMap.value
  return oddsStore.getOddsForMatch(selectedMatch.value.matchId)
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

async function fetchMatches(reset = false) {
  if (reset) {
    pageNum.value = 1
    matches.value = []
  }
  listLoading.value = true
  try {
    const res = await sportsbookApi.listMatches({ pageNum: pageNum.value, pageSize })
    const data = res.data.data
    const records = data?.records || data?.list || []
    matches.value = reset ? records : [...matches.value, ...records]
    total.value = data?.total || matches.value.length
  } finally {
    listLoading.value = false
  }
}

async function handleSelectMatch(match) {
  selectedMatchBase.value = match
  oddsLoading.value = true
  try {
    const res = await sportsbookApi.getOdds(match.matchId)
    oddsStore.seedOdds(match.matchId, res.data.data ?? [])
  } finally {
    oddsLoading.value = false
  }
}

function handleParlaySelect(odd) {
  const result = parlayStore.toggleLeg(odd.oddsId, selectedMatch.value)
  if (result?.limited) {
    uni.showToast({ title: '串关最多 8 场', icon: 'none' })
  } else if (result?.added) {
    uni.showToast({ title: '已加入串关', icon: 'none' })
  } else if (result?.replaced) {
    uni.showToast({ title: '已替换同场选项', icon: 'none' })
  }
}

function loadMore() {
  if (listLoading.value || matches.value.length >= total.value) return
  pageNum.value += 1
  fetchMatches()
}

onShow(() => {
  if (!ensureLogin()) return
  if (!matches.length) fetchMatches(true)
})

onPullDownRefresh(async () => {
  await fetchMatches(true)
  uni.stopPullDownRefresh()
})
</script>

<style scoped lang="scss">
.parlay-page {
  min-height: 100vh;
  padding-bottom: 160rpx;
  background: var(--bg-page, #0f1115);
}

.match-list {
  max-height: 42vh;
}

.odds-panel {
  padding: 24rpx;
}

.panel-head {
  margin-bottom: 20rpx;
}

.panel-title {
  display: block;
  font-size: 30rpx;
  font-weight: 700;
  color: var(--text-primary);
}

.panel-sub {
  display: block;
  margin-top: 8rpx;
  font-size: 24rpx;
  color: var(--text-secondary);
}

.slip-fixed {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 100;
}

.loading-wrap {
  padding: 40rpx;
}
</style>
