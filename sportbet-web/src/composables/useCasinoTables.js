import { ref } from 'vue'
import * as casinoApi from '@/api/casino'

export function useCasinoTables() {
  const tables = ref([])
  const loading = ref(false)
  const error = ref(null)

  async function fetchTables() {
    loading.value = true
    error.value = null
    try {
      const response = await casinoApi.listTables()
      tables.value = response.data.data ?? []
    } catch (err) {
      tables.value = []
      error.value = err
    } finally {
      loading.value = false
    }
  }

  function filterByGameType(gameTypes) {
    const codes = Array.isArray(gameTypes) ? gameTypes : [gameTypes]
    return tables.value.filter((table) => codes.includes(table.gameType))
  }

  return {
    tables,
    loading,
    error,
    fetchTables,
    filterByGameType,
  }
}
