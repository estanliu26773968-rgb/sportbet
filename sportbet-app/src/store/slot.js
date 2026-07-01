import { defineStore } from 'pinia'

export const REEL_SLOT_STATES = {
  IDLE: 'IDLE',
  SPINNING: 'SPINNING',
  STOPPING: 'STOPPING',
  SETTLED: 'SETTLED',
}

export const useSlotStore = defineStore('appSlot', {
  state: () => ({
    uiState: REEL_SLOT_STATES.IDLE,
    betAmount: 100,
    lastResult: null,
    finalGrid: [],
    paylineHits: [],
    scatterCount: 0,
    wildCount: 0,
  }),

  getters: {
    orderNo: (state) => state.lastResult?.orderNo || '',
    winAmount: (state) => Number(state.lastResult?.winAmount || 0),
    totalMultiplier: (state) => Number(state.lastResult?.totalMultiplier || 0),
    settleStatus: (state) => state.lastResult?.settleStatus || '',
  },

  actions: {
    setUiState(state) {
      this.uiState = state
    },

    setBetAmount(amount) {
      this.betAmount = amount
    },

    applySpinResult(data) {
      this.lastResult = data
      this.finalGrid = data?.reelGrid || []
      this.paylineHits = data?.paylineHits || []
      this.scatterCount = data?.scatterCount || 0
      this.wildCount = data?.wildCount || 0
    },

    resetSpin() {
      this.uiState = REEL_SLOT_STATES.IDLE
      this.lastResult = null
      this.finalGrid = []
      this.paylineHits = []
      this.scatterCount = 0
      this.wildCount = 0
    },
  },
})
