import { defineStore } from 'pinia'

export const useBaccaratStore = defineStore('appBaccarat', {
  state: () => ({
    tableId: null,
    table: null,
    round: null,
    pendingBets: [],
    lastOrder: null,
    orderHistory: [],
  }),

  getters: {
    canBet: (state) => state.round?.status === 'BETTING',
    totalPending: (state) =>
      state.pendingBets.reduce((sum, b) => sum + Number(b.amount), 0),
  },

  actions: {
    setTable(table) {
      this.table = table
      this.tableId = table?.tableId ?? null
    },
    applyRound(round) {
      const prevId = this.round?.roundId
      this.round = round
      if (round?.roundId && round.roundId !== prevId) {
        this.pendingBets = []
        this.lastOrder = null
      }
    },
    addPendingBet(area, amount) {
      this.pendingBets.push({ area, amount })
    },
    removePendingBet(index) {
      this.pendingBets.splice(index, 1)
    },
    clearPendingBets() {
      this.pendingBets = []
    },
    setLastOrder(order) {
      this.lastOrder = order
      if (order?.orderNo) {
        this.orderHistory.unshift({
          orderNo: order.orderNo,
          roundNo: order.roundNo,
          settleResult: order.settleResult,
          winAmount: order.winAmount,
          at: Date.now(),
        })
        if (this.orderHistory.length > 20) this.orderHistory.length = 20
      }
    },
  },
})
