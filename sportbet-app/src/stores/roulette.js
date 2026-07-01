import { defineStore } from 'pinia'

const HISTORY_MAX = 20

export const useRouletteStore = defineStore('appRoulette', {
  state: () => ({
    tableId: null,
    table: null,
    chipAmount: 50,
    straightNumber: 7,
    selectedZones: [],
    pendingBets: [],
    result: null,
    spinning: false,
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
    setStraightNumber(num) {
      this.straightNumber = num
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
        const bet = { betType: type, amount: this.chipAmount }
        if (type === 'STRAIGHT') bet.number = this.straightNumber
        this.pendingBets.push(bet)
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
    applySpinResult(data) {
      this.result = data
      if (data?.orderNo) this.lastOrderNo = data.orderNo
      if (data) {
        this.history.unshift({
          orderNo: data.orderNo,
          spinResult: data.spinResult,
          color: data.color,
          parity: data.parity,
          dozen: data.dozen,
          totalPayout: data.totalPayout,
          settleStatus: data.settleStatus,
          at: Date.now(),
        })
        if (this.history.length > HISTORY_MAX) this.history.length = HISTORY_MAX
      }
    },
    setSpinning(flag) {
      this.spinning = flag
    },
    setResultVisible(flag) {
      this.resultVisible = flag
    },
    setBusy(flag) {
      this.busy = flag
    },
    startNewRound() {
      this.result = null
      this.resultVisible = false
      this.pendingBets = []
      this.selectedZones = []
      this.spinning = false
    },
  },
})
