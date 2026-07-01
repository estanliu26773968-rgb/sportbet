import { defineStore } from 'pinia'
import { useOddsStore } from '@sportbet/shared'

const MIN_LEGS = 2
const MAX_LEGS = 8

function multiplyOdds(values) {
  if (!values.length) return 1
  return values.reduce((acc, value) => acc * Number(value), 1)
}

export const useParlayStore = defineStore('appParlay', {
  state: () => ({
    legOddsIds: [],
    lastOrderNo: '',
    lastOrderStatus: '',
  }),

  getters: {
    legCount: (state) => state.legOddsIds.length,

    legs(state) {
      const oddsStore = useOddsStore()
      return state.legOddsIds
        .map((oddsId) => oddsStore.toSelectionShape(oddsId))
        .filter(Boolean)
    },

    totalOdds() {
      const odds = this.legs.map((leg) => Number(leg.odds)).filter((v) => !Number.isNaN(v))
      if (!odds.length) return 0
      return Number(multiplyOdds(odds).toFixed(4))
    },

    canPlace(state) {
      return state.legOddsIds.length >= MIN_LEGS && state.legOddsIds.length <= MAX_LEGS
    },
  },

  actions: {
    toggleLeg(oddsId, match) {
      const oddsStore = useOddsStore()
      const odd = oddsStore.getOddById(oddsId)
      if (!odd) return

      const index = this.legOddsIds.indexOf(oddsId)
      if (index >= 0) {
        this.legOddsIds.splice(index, 1)
        return { removed: true }
      }

      const matchId = odd.matchId ?? match?.matchId
      if (matchId != null) {
        const sameMatchIndex = this.legOddsIds.findIndex((id) => {
          const existing = oddsStore.getOddById(id)
          return existing?.matchId === matchId
        })
        if (sameMatchIndex >= 0) {
          this.legOddsIds.splice(sameMatchIndex, 1, oddsId)
          return { replaced: true }
        }
      }

      if (this.legOddsIds.length >= MAX_LEGS) {
        return { limited: true }
      }

      this.legOddsIds.push(oddsId)
      return { added: true }
    },

    removeLeg(oddsId) {
      const index = this.legOddsIds.indexOf(oddsId)
      if (index >= 0) this.legOddsIds.splice(index, 1)
    },

    clearLegs() {
      this.legOddsIds = []
    },

    setLastOrder(orderNo, status) {
      this.lastOrderNo = orderNo || ''
      this.lastOrderStatus = status || ''
    },

    calcPotentialWin(stake) {
      const amount = Number(stake)
      if (!amount || !this.totalOdds) return 0
      return Number((amount * this.totalOdds).toFixed(2))
    },
  },
})
