import { computed, ref } from 'vue'
import * as slotApi from '@/api/slot'
import { getFavoriteGameIds } from '@/utils/slotFavorites'

export function useSlotGames() {
  const games = ref([])
  const recentGames = ref([])
  const loading = ref(false)
  const recentLoading = ref(false)
  const providerCode = ref('')
  const favoriteIds = ref(getFavoriteGameIds())

  const filteredGames = computed(() => {
    if (!providerCode.value) {
      return games.value
    }
    return games.value.filter((game) => game.providerCode === providerCode.value)
  })

  const favoriteGames = computed(() => {
    const ids = new Set(favoriteIds.value.map(Number))
    return games.value.filter((game) => ids.has(Number(game.gameId)))
  })

  const hotGames = computed(() => {
    return [...games.value]
      .sort((a, b) => Number(b.jackpotPool || 0) - Number(a.jackpotPool || 0))
      .slice(0, 8)
  })

  async function fetchGames() {
    loading.value = true
    try {
      const response = await slotApi.listGames()
      games.value = response.data.data ?? []
    } catch {
      games.value = []
    } finally {
      loading.value = false
    }
  }

  async function fetchRecentGames() {
    recentLoading.value = true
    try {
      const response = await slotApi.listSpinHistory({ pageNum: 1, pageSize: 20 })
      const records = response.data.data?.records ?? []
      const seen = new Set()
      const list = []
      for (const record of records) {
        const gameId = Number(record.gameId)
        if (!gameId || seen.has(gameId)) {
          continue
        }
        seen.add(gameId)
        const game = games.value.find((item) => Number(item.gameId) === gameId)
        list.push(
          game || {
            gameId,
            gameName: record.gameName,
            gameCode: String(gameId),
            providerCode: '',
          },
        )
        if (list.length >= 8) {
          break
        }
      }
      recentGames.value = list
    } catch {
      recentGames.value = []
    } finally {
      recentLoading.value = false
    }
  }

  function refreshFavorites() {
    favoriteIds.value = getFavoriteGameIds()
  }

  return {
    games,
    filteredGames,
    favoriteGames,
    hotGames,
    recentGames,
    loading,
    recentLoading,
    providerCode,
    favoriteIds,
    fetchGames,
    fetchRecentGames,
    refreshFavorites,
  }
}
