<template>
  <view class="home-page">
    <swiper v-if="banners.length" class="banner" circular autoplay indicator-dots>
      <swiper-item v-for="(b, i) in banners" :key="i" @click="openRoute(b.routePath)">
        <view class="banner-item">
          <text class="banner-title">{{ b.title }}</text>
          <text class="banner-sub">{{ b.subtitle }}</text>
        </view>
      </swiper-item>
    </swiper>

    <view v-if="notice" class="notice-bar" @click="openRoute(notice.routePath)">
      <text class="notice-tag">公告</text>
      <text class="notice-text">{{ notice.title }} · {{ notice.subtitle }}</text>
    </view>

    <BalanceCard :show-refresh="false" />

    <view class="wallet-entry" @click="goWallet">
      <text class="wallet-entry-label">钱包</text>
      <text class="wallet-entry-arrow">进入 →</text>
    </view>

    <QuickEntry />

    <view class="section">
      <view class="section-head">
        <text class="section-title">热门彩种</text>
        <text class="section-more" @click="goLobby('LOTTERY')">更多 →</text>
      </view>
      <scroll-view class="h-scroll" scroll-x>
        <view
          v-for="item in hotLottery"
          :key="item.refCode"
          class="chip-card"
          @click="openRoute(item.routePath)"
        >
          <text class="chip-name">{{ item.title }}</text>
          <text class="chip-sub">{{ item.subtitle }}</text>
        </view>
      </scroll-view>
    </view>

    <view class="section">
      <view class="section-head">
        <text class="section-title">热门体育赛事</text>
        <text class="section-more" @click="goSports">更多 →</text>
      </view>
      <view v-if="matchLoading" class="loading-wrap"><uni-load-more status="loading" /></view>
      <template v-else-if="matches.length">
        <MatchCard v-for="match in matches" :key="match.matchId" :match="match" @select="goSports" />
      </template>
      <scroll-view v-else class="h-scroll" scroll-x>
        <view v-for="item in hotSports" :key="item.refCode" class="chip-card" @click="goSports">
          <text class="chip-name">{{ item.title }}</text>
          <text class="chip-sub">{{ item.subtitle }}</text>
        </view>
      </scroll-view>
    </view>

    <view class="section">
      <view class="section-head">
        <text class="section-title">热门游戏推荐</text>
        <text class="section-more" @click="goLobby('SLOT')">更多 →</text>
      </view>
      <view class="game-grid">
        <view
          v-for="item in hotGames"
          :key="item.refCode"
          class="game-card"
          @click="openRoute(item.routePath)"
        >
          <text class="game-name">{{ item.title }}</text>
          <text class="game-sub">{{ item.subtitle }}</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import {
  sportsbookApi,
  useUserStore,
  useWalletStore,
  useLobbyStore,
} from '@sportbet/shared'
import BalanceCard from '@/components/wallet/BalanceCard.vue'
import QuickEntry from '@/components/home/QuickEntry.vue'
import MatchCard from '@/components/sports/MatchCard.vue'

const userStore = useUserStore()
const walletStore = useWalletStore()
const lobbyStore = useLobbyStore()
const matches = ref([])
const matchLoading = ref(false)

const banners = computed(() => lobbyStore.banners)
const notice = computed(() => lobbyStore.notices[0])
const hotLottery = computed(() => lobbyStore.hotLottery)
const hotSports = computed(() => lobbyStore.hotSports)
const hotGames = computed(() => lobbyStore.hotGames)

function ensureLogin() {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return false
  }
  return true
}

async function loadMatches() {
  matchLoading.value = true
  try {
    const response = await sportsbookApi.listMatches({ pageNum: 1, pageSize: 3 })
    matches.value = response.data.data?.records ?? []
  } catch {
    matches.value = []
  } finally {
    matchLoading.value = false
  }
}

function goSports() {
  uni.navigateTo({ url: '/pages/sports/index' })
}

function goLobby(cat) {
  lobbyStore.setCategory(cat)
  uni.switchTab({ url: '/pages/lobby/index' })
}

function goWallet() {
  uni.switchTab({ url: '/pages/wallet/index' })
}

function openRoute(path) {
  if (!path) return
  if (path.startsWith('/pages/sports')
      || path.startsWith('/pages/parlay')
      || path.startsWith('/pages/slot')
      || path.startsWith('/pages/blackjack')
      || path.startsWith('/pages/roulette')
      || path.startsWith('/pages/baccarat')
      || path.startsWith('/pages/dragontiger')
      || path.startsWith('/pages/wallet/deposit')
      || path.startsWith('/pages/wallet/withdraw')
      || path.startsWith('/pages/wallet/ledger')) {
    uni.navigateTo({ url: path })
    return
  }
  if (path === '/pages/wallet/index' || path.includes('lobby') || path.includes('promotion')) {
    uni.switchTab({ url: path.split('?')[0] })
    return
  }
  uni.showToast({ title: '即将开放', icon: 'none' })
}

onShow(() => {
  if (!ensureLogin()) return
  walletStore.fetchFiatBalance()
  if (!lobbyStore.initialized) {
    lobbyStore.bootstrap()
  }
})

onMounted(() => {
  if (!ensureLogin()) return
  loadMatches()
})

onPullDownRefresh(async () => {
  await Promise.all([loadMatches(), walletStore.fetchFiatBalance(), lobbyStore.bootstrap()])
  uni.stopPullDownRefresh()
})
</script>

<style scoped lang="scss">
.home-page {
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
}

.wallet-entry {
  margin: 0 24rpx 16rpx;
  padding: 24rpx 28rpx;
  background: var(--bg-card);
  border: 1px solid var(--border-color);
  border-radius: 16rpx;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.wallet-entry-label {
  font-size: 30rpx;
  font-weight: 600;
  color: var(--text-primary);
}

.wallet-entry-arrow {
  font-size: 26rpx;
  color: var(--color-primary);
}

.banner {
  height: 280rpx;
  margin: 24rpx 24rpx 0;
  border-radius: 20rpx;
  overflow: hidden;
}

.banner-item {
  height: 100%;
  padding: 40rpx;
  background: linear-gradient(135deg, #1f2430, #2a2218);
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.banner-title {
  font-size: 36rpx;
  font-weight: 700;
  color: var(--color-primary);
}

.banner-sub {
  margin-top: 12rpx;
  font-size: 26rpx;
  color: var(--text-secondary);
}

.notice-bar {
  display: flex;
  align-items: center;
  gap: 12rpx;
  margin: 16rpx 24rpx 0;
  padding: 16rpx 20rpx;
  background: var(--bg-card);
  border-radius: 12rpx;
  border: 1px solid var(--border-color);
}

.notice-tag {
  font-size: 22rpx;
  color: #0f1115;
  background: var(--color-primary);
  padding: 4rpx 12rpx;
  border-radius: 8rpx;
}

.notice-text {
  flex: 1;
  font-size: 24rpx;
  color: var(--text-secondary);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.section {
  padding: 24rpx;
}

.section-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20rpx;
}

.section-title {
  font-size: 32rpx;
  font-weight: 600;
  color: var(--text-primary);
}

.section-more {
  font-size: 26rpx;
  color: var(--color-primary);
}

.h-scroll {
  white-space: nowrap;
}

.chip-card {
  display: inline-block;
  min-width: 200rpx;
  margin-right: 16rpx;
  padding: 20rpx;
  background: var(--bg-card);
  border: 1px solid var(--border-color);
  border-radius: 16rpx;
  vertical-align: top;
}

.chip-name {
  display: block;
  font-size: 28rpx;
  color: var(--text-primary);
  font-weight: 600;
}

.chip-sub {
  display: block;
  margin-top: 8rpx;
  font-size: 22rpx;
  color: var(--text-secondary);
}

.game-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16rpx;
}

.game-card {
  background: var(--bg-card);
  border: 1px solid var(--border-color);
  border-radius: 16rpx;
  padding: 24rpx;
  box-shadow: var(--shadow-card);
}

.game-name {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  color: var(--color-primary);
}

.game-sub {
  display: block;
  margin-top: 8rpx;
  font-size: 22rpx;
  color: var(--text-secondary);
}

.loading-wrap {
  padding: 40rpx;
  text-align: center;
}
</style>
