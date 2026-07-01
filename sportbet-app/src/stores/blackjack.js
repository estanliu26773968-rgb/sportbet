import { defineStore } from 'pinia'
import { BJ_STATUS } from '@/constants/blackjack.js'

export const BJ_PHASE = {
  BET: 'bet',
  PLAYING: 'playing',
  SETTLED: 'settled',
}

export const useBlackjackStore = defineStore('appBlackjack', {
  state: () => ({
    tableId: null,
    table: null,
    betAmount: 100,
    game: null,
    settlement: null,
    settlementVisible: false,
    busy: false,
    pendingAction: '',
    dealingAnim: false,
    lastOrderNo: '',
  }),

  getters: {
    orderNo: (state) => state.game?.orderNo || state.lastOrderNo || '',
    phase(state) {
      if (!state.game) return BJ_PHASE.BET
      if (state.game.status === BJ_STATUS.SETTLED) return BJ_PHASE.SETTLED
      if (state.game.status === BJ_STATUS.PLAYING) return BJ_PHASE.PLAYING
      return BJ_PHASE.BET
    },
    playerCards: (state) => state.game?.playerHand?.cards?.filter(Boolean) || [],
    dealerCards(state) {
      const cards = state.game?.dealerHand?.cards?.filter(Boolean) || []
      if (state.game?.status === BJ_STATUS.PLAYING && cards.length === 1) {
        return [...cards, null]
      }
      return cards
    },
    canHit: (state) => Boolean(state.game?.canHit),
    canStand: (state) => Boolean(state.game?.canStand),
    canDouble: (state) => Boolean(state.game?.canDouble),
  },

  actions: {
    setTable(table) {
      this.table = table
      this.tableId = table?.tableId ?? null
    },
    setBetAmount(amount) {
      this.betAmount = amount
    },
    applyGameState(data) {
      this.game = data
      if (data?.orderNo) this.lastOrderNo = data.orderNo
    },
    applySettlement(data) {
      this.settlement = data
      this.settlementVisible = true
    },
    dismissSettlement() {
      this.settlementVisible = false
    },
    setBusy(flag, action = '') {
      this.busy = flag
      this.pendingAction = action
    },
    setDealingAnim(flag) {
      this.dealingAnim = flag
    },
    resetRound() {
      this.game = null
      this.settlement = null
      this.settlementVisible = false
      this.pendingAction = ''
      this.dealingAnim = false
    },
  },
})
