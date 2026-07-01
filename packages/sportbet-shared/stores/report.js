import { defineStore } from 'pinia'
import * as reportApi from '../api/report.js'
import { resolveDateRange } from '../types/report.js'

function emptyRebateSummary() {
  return {
    totalBetAmount: 0,
    totalValidBet: 0,
    totalRebateAmount: 0,
    totalPaidRebate: 0,
    totalPendingRebate: 0,
  }
}

function emptyActiveSummary() {
  return {
    totalNewMembers: 0,
    totalActiveMembers: 0,
    totalDeposit: 0,
    totalBetAmount: 0,
  }
}

function emptyThirdPartySummary() {
  return {
    totalBetAmount: 0,
    totalValidBet: 0,
    totalWinLoss: 0,
    totalRebateAmount: 0,
  }
}

export const useReportStore = defineStore('report', {
  state: () => ({
    activeTab: 'rebate',
    datePreset: 'today',
    customStart: '',
    customEnd: '',
    productType: '',
    gamePlatform: '',
    gameCategory: '',
    page: 1,
    size: 10,
    loading: false,
    rebate: { total: 0, records: [], summary: emptyRebateSummary() },
    activeMembers: { total: 0, records: [], summary: emptyActiveSummary() },
    thirdParty: { total: 0, records: [], summary: emptyThirdPartySummary() },
  }),

  getters: {
    dateRange(state) {
      return resolveDateRange(state.datePreset, {
        start: state.customStart,
        end: state.customEnd,
      })
    },
    queryParams(state) {
      return {
        page: state.page,
        size: state.size,
        ...resolveDateRange(state.datePreset, {
          start: state.customStart,
          end: state.customEnd,
        }),
        productType: state.productType || undefined,
        gamePlatform: state.gamePlatform || undefined,
        gameCategory: state.gameCategory || undefined,
      }
    },
  },

  actions: {
    setTab(tab) {
      this.activeTab = tab
      this.page = 1
    },
    setDatePreset(preset) {
      this.datePreset = preset
      this.page = 1
    },
    setFilters(filters = {}) {
      if (filters.productType !== undefined) this.productType = filters.productType
      if (filters.gamePlatform !== undefined) this.gamePlatform = filters.gamePlatform
      if (filters.gameCategory !== undefined) this.gameCategory = filters.gameCategory
      if (filters.customStart !== undefined) this.customStart = filters.customStart
      if (filters.customEnd !== undefined) this.customEnd = filters.customEnd
      this.page = 1
    },
    setPage(page) {
      this.page = page
    },

    async fetchCurrentTab() {
      if (this.activeTab === 'rebate') return this.fetchRebate()
      if (this.activeTab === 'activeMembers') return this.fetchActiveMembers()
      return this.fetchThirdParty()
    },

    async fetchRebate(append = false) {
      this.loading = true
      try {
        const res = await reportApi.getRebateReport(this.queryParams)
        const data = res.data.data ?? {}
        const records = data.records ?? []
        this.rebate = {
          total: data.total ?? 0,
          records: append ? [...this.rebate.records, ...records] : records,
          summary: data.summary ?? emptyRebateSummary(),
        }
        return this.rebate
      } finally {
        this.loading = false
      }
    },

    async fetchActiveMembers(append = false) {
      this.loading = true
      try {
        const res = await reportApi.getActiveMemberReport(this.queryParams)
        const data = res.data.data ?? {}
        const records = data.records ?? []
        this.activeMembers = {
          total: data.total ?? 0,
          records: append ? [...this.activeMembers.records, ...records] : records,
          summary: data.summary ?? emptyActiveSummary(),
        }
        return this.activeMembers
      } finally {
        this.loading = false
      }
    },

    async fetchThirdParty() {
      this.loading = true
      try {
        const res = await reportApi.getThirdPartyGameReport(this.queryParams)
        const data = res.data.data ?? {}
        this.thirdParty = {
          total: data.total ?? 0,
          records: data.records ?? [],
          summary: data.summary ?? emptyThirdPartySummary(),
        }
        return this.thirdParty
      } finally {
        this.loading = false
      }
    },

    async loadMoreThirdParty() {
      if (this.loading) return false
      const nextPage = this.page + 1
      const maxPage = Math.ceil((this.thirdParty.total || 0) / this.size)
      if (nextPage > maxPage) return false
      this.page = nextPage
      this.loading = true
      try {
        const res = await reportApi.getThirdPartyGameReport(this.queryParams)
        const data = res.data.data ?? {}
        this.thirdParty.records.push(...(data.records ?? []))
        this.thirdParty.summary = data.summary ?? this.thirdParty.summary
        return true
      } finally {
        this.loading = false
      }
    },

    async loadMoreCurrent() {
      if (this.loading) return false
      const total = this.activeTab === 'rebate'
        ? this.rebate.total
        : this.activeTab === 'activeMembers'
          ? this.activeMembers.total
          : this.thirdParty.total
      if (this.page * this.size >= total) return false
      this.page += 1
      if (this.activeTab === 'rebate') {
        await this.fetchRebate(true)
      } else if (this.activeTab === 'activeMembers') {
        await this.fetchActiveMembers(true)
      } else {
        return this.loadMoreThirdParty()
      }
      return true
    },
  },
})
