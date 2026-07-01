<template>
  <div class="casino-page">
    <header class="page-header">
      <h1 class="page-title">老虎机</h1>
      <p class="page-desc">浏览热门老虎机，按厂商筛选并进入游戏</p>
    </header>

    <section class="page-section native-reel-banner">
      <div class="native-reel-banner__body">
        <div>
          <h2>SportBet Classic 3×3</h2>
          <p>自研转轴 · 服务端 RNG · Outbox 资金闭环</p>
        </div>
        <router-link to="/casino/slots/classic" class="native-reel-banner__btn">
          立即游玩
        </router-link>
      </div>
    </section>

    <section class="filter-bar">
      <button
        type="button"
        class="filter-chip"
        :class="{ 'is-active': !providerCode }"
        @click="providerCode = ''"
      >
        全部厂商
      </button>
      <button
        v-for="provider in SLOT_PROVIDERS"
        :key="provider.code"
        type="button"
        class="filter-chip"
        :class="{ 'is-active': providerCode === provider.code }"
        @click="providerCode = provider.code"
      >
        {{ provider.label }}
      </button>
    </section>

    <section v-if="hotGames.length" class="page-section">
      <div class="section-header">
        <h2>热门游戏</h2>
      </div>
      <div class="card-grid">
        <SlotGameCard
          v-for="game in hotGames"
          :key="`hot-${game.gameId}`"
          :game="game"
          :favorite="isFavorite(game.gameId)"
          :entering="enteringId === game.gameId"
          @enter="handleEnterGame"
          @toggle-favorite="handleToggleFavorite"
        />
      </div>
    </section>

    <section class="page-section">
      <div class="section-header">
        <h2>收藏游戏</h2>
      </div>
      <div v-if="favoriteGames.length" class="card-grid">
        <SlotGameCard
          v-for="game in favoriteGames"
          :key="`fav-${game.gameId}`"
          :game="game"
          :favorite="true"
          :entering="enteringId === game.gameId"
          @enter="handleEnterGame"
          @toggle-favorite="handleToggleFavorite"
        />
      </div>
      <DevPanel
        v-else
        title="暂无收藏"
        description="点击游戏卡片右上角星标即可收藏。收藏数据保存在本地浏览器，无需后端接口。"
      />
    </section>

    <section class="page-section">
      <div class="section-header">
        <h2>最近游玩</h2>
      </div>
      <div v-loading="recentLoading" class="card-grid">
        <template v-if="recentGames.length">
          <SlotGameCard
            v-for="game in recentGames"
            :key="`recent-${game.gameId}`"
            :game="game"
            :favorite="isFavorite(game.gameId)"
            :entering="enteringId === game.gameId"
            @enter="handleEnterGame"
            @toggle-favorite="handleToggleFavorite"
          />
        </template>
        <DevPanel
          v-else-if="!recentLoading"
          title="暂无游玩记录"
          description="进入游戏并完成 Spin 后，可通过 /api/slot/history 在此展示最近游玩。"
        />
      </div>
    </section>

    <section v-loading="loading" class="page-section">
      <div class="section-header">
        <h2>全部游戏</h2>
        <span class="section-count">共 {{ filteredGames.length }} 款</span>
      </div>
      <div v-if="filteredGames.length" class="card-grid">
        <SlotGameCard
          v-for="game in filteredGames"
          :key="game.gameId"
          :game="game"
          :favorite="isFavorite(game.gameId)"
          :entering="enteringId === game.gameId"
          @enter="handleEnterGame"
          @toggle-favorite="handleToggleFavorite"
        />
      </div>
      <el-empty v-else-if="!loading" description="暂无游戏数据" />
    </section>

    <SlotPlayDrawer
      v-model="playVisible"
      :game="activeGame"
      :session="activeSession"
      @spun="fetchRecentGames"
    />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as slotApi from '@/api/slot'
import DevPanel from '@/components/casino/DevPanel.vue'
import SlotGameCard from '@/components/casino/SlotGameCard.vue'
import SlotPlayDrawer from '@/components/casino/SlotPlayDrawer.vue'
import { SLOT_PROVIDERS } from '@/constants/casino'
import { useSlotGames } from '@/composables/useSlotGames'
import { isFavoriteGame, toggleFavoriteGame } from '@/utils/slotFavorites'

const {
  filteredGames,
  favoriteGames,
  hotGames,
  recentGames,
  loading,
  recentLoading,
  providerCode,
  fetchGames,
  fetchRecentGames,
  refreshFavorites,
} = useSlotGames()

const playVisible = ref(false)
const activeGame = ref(null)
const activeSession = ref(null)
const enteringId = ref(null)

function isFavorite(gameId) {
  return isFavoriteGame(gameId)
}

function handleToggleFavorite(game) {
  toggleFavoriteGame(game.gameId)
  refreshFavorites()
}

async function handleEnterGame(game) {
  enteringId.value = game.gameId
  try {
    const response = await slotApi.createSession({ gameId: game.gameId })
    activeGame.value = game
    activeSession.value = response.data.data
    playVisible.value = true
    ElMessage.success('游戏会话已创建')
  } finally {
    enteringId.value = null
  }
}

onMounted(async () => {
  await fetchGames()
  await fetchRecentGames()
})
</script>

<style scoped lang="scss">
@import '@/styles/casino-page.scss';

.native-reel-banner {
  margin-bottom: 8px;
}

.native-reel-banner__body {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 18px 20px;
  border-radius: calc(var(--border-radius) + 2px);
  background: linear-gradient(135deg, rgba(0, 231, 1, 0.12), rgba(80, 120, 255, 0.1));
  border: 1px solid rgba(0, 231, 1, 0.25);

  h2 {
    margin: 0 0 6px;
    font-size: 18px;
  }

  p {
    margin: 0;
    font-size: 13px;
    color: var(--text-secondary);
  }
}

.native-reel-banner__btn {
  flex-shrink: 0;
  padding: 10px 20px;
  border-radius: 999px;
  background: var(--color-primary, #00e701);
  color: #0a0f0a;
  font-weight: 700;
  font-size: 14px;
  text-decoration: none;
  transition: opacity 0.2s;

  &:hover {
    opacity: 0.9;
  }
}
</style>
