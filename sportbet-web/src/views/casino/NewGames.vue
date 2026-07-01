<template>
  <div class="casino-page">
    <header class="page-header">
      <h1 class="page-title">新游戏</h1>
      <p class="page-desc">最近上线的老虎机游戏</p>
    </header>

    <section class="filter-bar">
      <button
        type="button"
        class="filter-chip"
        :class="{ 'is-active': sortBy === 'time' }"
        @click="handleSort('time')"
      >
        按上线时间
      </button>
      <button
        type="button"
        class="filter-chip"
        :class="{ 'is-active': sortBy === 'hot' }"
        @click="handleSort('hot')"
      >
        按热度
      </button>
    </section>

    <DevPanel
      v-if="sortUnavailable"
      title="排序接口开发中"
      description="OpenAPI 的 SlotGameVO 暂未提供上线时间与热度字段，当前展示游戏列表默认顺序。"
    />

    <section v-loading="loading" class="page-section">
      <div class="section-header">
        <h2>最近上线</h2>
        <span class="section-count">共 {{ sortedGames.length }} 款</span>
      </div>
      <div v-if="sortedGames.length" class="card-grid">
        <SlotGameCard
          v-for="game in sortedGames"
          :key="game.gameId"
          :game="game"
          :favorite="isFavorite(game.gameId)"
          :entering="enteringId === game.gameId"
          @enter="handleEnterGame"
          @toggle-favorite="handleToggleFavorite"
        />
      </div>
      <el-empty v-else-if="!loading" description="暂无新游戏数据" />
    </section>

    <SlotPlayDrawer v-model="playVisible" :game="activeGame" :session="activeSession" />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as slotApi from '@/api/slot'
import DevPanel from '@/components/casino/DevPanel.vue'
import SlotGameCard from '@/components/casino/SlotGameCard.vue'
import SlotPlayDrawer from '@/components/casino/SlotPlayDrawer.vue'
import { useSlotGames } from '@/composables/useSlotGames'
import { isFavoriteGame, toggleFavoriteGame } from '@/utils/slotFavorites'

const { games, loading, fetchGames, refreshFavorites } = useSlotGames()
const sortBy = ref('time')
const sortUnavailable = ref(false)
const playVisible = ref(false)
const activeGame = ref(null)
const activeSession = ref(null)
const enteringId = ref(null)

const sortedGames = computed(() => {
  const list = [...games.value]
  if (sortBy.value === 'hot') {
    return list.sort((a, b) => Number(b.jackpotPool || 0) - Number(a.jackpotPool || 0))
  }
  return list
})

function isFavorite(gameId) {
  return isFavoriteGame(gameId)
}

function handleToggleFavorite(game) {
  toggleFavoriteGame(game.gameId)
  refreshFavorites()
}

function handleSort(type) {
  sortBy.value = type
  sortUnavailable.value = true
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

onMounted(fetchGames)
</script>

<style scoped lang="scss">
@import '@/styles/casino-page.scss';
</style>
