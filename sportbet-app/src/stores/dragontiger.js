import { defineStore } from 'pinia'

const HISTORY_MAX = 20

export const useDragonTigerStore = defineStore('appDragonTiger', {
  state: () => ({
    tableId: null,
    table: null,
    chipAmount: 50,
    selectedZones: [],
    pendingBets: [],
    result: null,
    dealing: false,
    resultVisible: false,
    busy: false,
    history: [],
    lastOrderNo: '',
  }),

  getters: {
    orderNo: (state) => state.result?.orderNo || state.lastOrderNo || '',
    totalPending: (state) =>
      state.pendingBets.reduce((sum, b) => sum + Number(b.amount), 0),
  },

  actions: {
    setTable(table) {
      this.table = table
      this.tableId = table?.tableId ?? null
    },
    setChipAmount(amount) {
      this.chipAmount = amount
    },
    toggleZone(type) {
      const idx = this.selectedZones.indexOf(type)
      if (idx >= 0) this.selectedZones.splice(idx, 1)
      else this.selectedZones.push(type)
    },
    clearSelectedZones() {
      this.selectedZones = []
    },
    addSelectedBets() {
      for (const type of this.selectedZones) {
        this.pendingBets.push({ betType: type, amount: this.chipAmount })
      }
      this.selectedZones = []
    },
    removeBet(index) {
      this.pendingBets.splice(index, 1)
    },
    clearPendingBets() {
      this.pendingBets = []
      this.selectedZones = []
    },
    setHistory(items) {
      this.history = (items || []).slice(0, HISTORY_MAX)
    },
    applyDealResult(data) {
      this.result = data
      if (data?.orderNo) this.lastOrderNo = data.orderNo
    },
    setDealing(flag) {
      this.dealing = flag
    },
    setResultVisible(flag) {
      this.resultVisible = flag
    },
    setBusy(flag) {
      this.busy = flag
    },
    resetRound() {
      this.result = null
      this.resultVisible = false
      this.pendingBets = []
      this.selectedZones = []
    },
  },
})
