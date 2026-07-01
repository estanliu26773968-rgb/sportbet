import { defineStore } from 'pinia'
import * as reportApi from '@/api/report'

const DATE_PRESETS = ['today', 'yesterday', 'week', 'month', 'lastMonth', 'custom']

function resolveDateRange(preset, custom = {}) {
  const now = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  const fmt = (d, endOfDay = false) => {
    const y = d.getFullYear()
    const m = pad(d.getMonth() + 1)
    const day = pad(d.getDate())
    return endOfDay ? `${y}-${m}-${day} 23:59:59` : `${y}-${m}-${day} 00:00:00`
  }
  const startOfWeek = () => {
    const d = new Date(now)
    const day = d.getDay() || 7
    d.setDate(d.getDate() - day + 1)
    return d
  }
  switch (preset) {
    case 'today':
      return { startTime: fmt(now), endTime: fmt(now, true) }
    case 'yesterday': {
      const y = new Date(now)
      y.setDate(y.getDate() - 1)
      return { startTime: fmt(y), endTime: fmt(y, true) }
    }
    case 'week':
      return { startTime: fmt(startOfWeek()), endTime: fmt(now, true) }
    case 'month':
      return { startTime: fmt(new Date(now.getFullYear(), now.getMonth(), 1)), endTime: fmt(now, true) }
    case 'lastMonth':
      return {
        startTime: fmt(new Date(now.getFullYear(), now.getMonth() - 1, 1)),
        endTime: fmt(new Date(now.getFullYear(), now.getMonth(), 0), true),
      }
    case 'custom':
      return {
        startTime: custom.start ? `${custom.start} 00:00:00` : undefined,
        endTime: custom.end ? `${custom.end} 23:59:59` : undefined,
      }
    default:
      return {}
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
    rebate: { total: 0, records: [], summary: {} },
    activeMembers: { total: 0, records: [], summary: {} },
    thirdParty: { total: 0, records: [], summary: {} },
  }),
  getters: {
    queryParams(state) {
      return {
        page: state.page,
        size: state.size,
        ...resolveDateRange(state.datePreset, { start: state.customStart, end: state.customEnd }),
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
      if (DATE_PRESETS.includes(preset)) this.datePreset = preset
      this.page = 1
    },
    setPage(page) {
      this.page = page
    },
    setFilters(payload = {}) {
      Object.assign(this, payload)
      this.page = 1
    },
    async fetchCurrentTab() {
      if (this.activeTab === 'rebate') return this.fetchRebate()
      if (this.activeTab === 'activeMembers') return this.fetchActiveMembers()
      return this.fetchThirdParty()
    },
    async fetchRebate() {
      this.loading = true
      try {
        const res = await reportApi.getRebateReport(this.queryParams)
        this.rebate = res.data.data ?? { total: 0, records: [], summary: {} }
      } finally {
        this.loading = false
      }
    },
    async fetchActiveMembers() {
      this.loading = true
      try {
        const res = await reportApi.getActiveMemberReport(this.queryParams)
        this.activeMembers = res.data.data ?? { total: 0, records: [], summary: {} }
      } finally {
        this.loading = false
      }
    },
    async fetchThirdParty() {
      this.loading = true
      try {
        const res = await reportApi.getThirdPartyGameReport(this.queryParams)
        this.thirdParty = res.data.data ?? { total: 0, records: [], summary: {} }
      } finally {
        this.loading = false
      }
    },
  },
})
