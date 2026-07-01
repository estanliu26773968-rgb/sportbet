import { defineStore } from 'pinia'
import * as lobbyApi from '../api/lobby.js'
import { MOCK_CATEGORIES, MOCK_PROVIDERS, MOCK_RECOMMEND } from '../mock/lobby.js'

export const useLobbyStore = defineStore('lobby', {
  state: () => ({
    categories: [],
    providers: [],
    recommend: {},
    activeCategory: 'LOTTERY',
    loading: false,
    initialized: false,
  }),

  getters: {
    activeProviders(state) {
      return state.providers.filter((p) => p.categoryCode === state.activeCategory)
    },
    banners(state) {
      return state.recommend.BANNER ?? []
    },
    notices(state) {
      return state.recommend.NOTICE ?? []
    },
    hotLottery(state) {
      return state.recommend.LOTTERY ?? []
    },
    hotSports(state) {
      return state.recommend.SPORTS ?? []
    },
    hotGames(state) {
      return state.recommend.GAME ?? []
    },
  },

  actions: {
    setCategory(code) {
      this.activeCategory = code
    },

    async fetchCategories() {
      try {
        const res = await lobbyApi.getCategories()
        this.categories = res.data.data ?? []
      } catch {
        this.categories = MOCK_CATEGORIES
      }
    },

    async fetchProviders(categoryCode) {
      const code = categoryCode || this.activeCategory
      this.loading = true
      try {
        const res = await lobbyApi.getProviders({ categoryCode: code })
        const rows = res.data.data ?? []
        this.providers = rows.map((row) => ({ ...row, categoryCode: row.categoryCode || code }))
      } catch {
        this.providers = (MOCK_PROVIDERS[code] ?? []).map((row) => ({ ...row, categoryCode: code }))
      } finally {
        this.loading = false
      }
    },

    async fetchRecommend() {
      try {
        const res = await lobbyApi.getRecommend()
        this.recommend = res.data.data ?? {}
      } catch {
        this.recommend = MOCK_RECOMMEND
      }
    },

    async bootstrap(categoryCode) {
      if (categoryCode) {
        this.activeCategory = categoryCode
      }
      await Promise.all([
        this.fetchCategories(),
        this.fetchProviders(this.activeCategory),
        this.fetchRecommend(),
      ])
      this.initialized = true
    },
  },
})
