import { defineStore } from 'pinia'
import * as walletApi from '../api/wallet.js'
import { useUserStore } from './user.js'
import { resolveUserId } from '../utils/userId.js'
import { CHAIN_TYPE_OPTIONS } from '../utils/withdrawLabels.js'
import { getPlatform } from '../platform/index.js'

const USDT_CHAIN_TYPES = CHAIN_TYPE_OPTIONS.map((item) => item.value)

function emptyChainBalance() {
  return { availableBalance: 0, frozenBalance: 0, totalBalance: 0 }
}

function applyBalanceTotals(target, data) {
  const available = Number(data?.availableBalance) || 0
  const frozen = Number(data?.frozenBalance) || 0
  const total = Number(data?.totalBalance) || (available + frozen)
  target.availableBalance += available
  target.frozenBalance += frozen
  target.totalBalance += total
  return { availableBalance: available, frozenBalance: frozen, totalBalance: total }
}

export const useWalletStore = defineStore('wallet', {
  state: () => ({
    accountId: null,
    accountType: 'FIAT',
    currency: 'CNY',
    availableBalance: null,
    frozenBalance: null,
    totalBalance: null,
    usdtAvailableBalance: null,
    usdtFrozenBalance: null,
    usdtTotalBalance: null,
    usdtBalancesByChain: {},
    balanceLoading: false,
    portfolio: null,
    portfolioLoading: false,
  }),

  getters: {
    hasBalance: (state) => state.availableBalance !== null,
    hasUsdtBalance: (state) => state.usdtAvailableBalance !== null,
    usdtChainBalance: (state) => (chainType) => (
      state.usdtBalancesByChain[chainType] ?? emptyChainBalance()
    ),
  },

  actions: {
    setFiatBalance(data) {
      if (!data) {
        return
      }
      this.accountId = data.accountId ?? null
      this.accountType = data.accountType || 'FIAT'
      this.currency = data.currency || 'CNY'
      this.availableBalance = data.availableBalance ?? 0
      this.frozenBalance = data.frozenBalance ?? 0
      this.totalBalance = data.totalBalance ?? (
        Number(this.availableBalance) + Number(this.frozenBalance)
      )
    },

    clearBalance() {
      this.accountId = null
      this.availableBalance = null
      this.frozenBalance = null
      this.totalBalance = null
      this.usdtAvailableBalance = null
      this.usdtFrozenBalance = null
      this.usdtTotalBalance = null
      this.usdtBalancesByChain = {}
    },

    async fetchFiatBalance() {
      const userStore = useUserStore()
      const userId = resolveUserId(userStore.userId)
      if (!userId) {
        this.clearBalance()
        return null
      }

      const response = await walletApi.queryBalance({
        userId,
        accountType: 'FIAT',
        currency: 'CNY',
      })
      const balance = response.data.data
      this.setFiatBalance(balance)
      return balance
    },

    async fetchUsdtBalance() {
      const userStore = useUserStore()
      const userId = resolveUserId(userStore.userId)
      if (!userId) {
        return null
      }

      const responses = await Promise.all(
        USDT_CHAIN_TYPES.map((chainType) => walletApi.queryBalance({
          userId,
          accountType: 'USDT',
          currency: 'USDT',
          chainType,
        })),
      )

      const byChain = {}
      const totals = { availableBalance: 0, frozenBalance: 0, totalBalance: 0 }

      USDT_CHAIN_TYPES.forEach((chainType, index) => {
        const data = responses[index]?.data?.data
        byChain[chainType] = applyBalanceTotals(totals, data)
      })

      this.usdtBalancesByChain = byChain
      this.usdtAvailableBalance = totals.availableBalance
      this.usdtFrozenBalance = totals.frozenBalance
      this.usdtTotalBalance = totals.totalBalance
      return totals
    },

    async fetchPortfolio() {
      const userStore = useUserStore()
      const userId = resolveUserId(userStore.userId)
      if (!userId) {
        this.portfolio = null
        return null
      }

      this.portfolioLoading = true
      try {
        const response = await walletApi.getPortfolio({ userId })
        this.portfolio = response.data.data ?? null
        return this.portfolio
      } finally {
        this.portfolioLoading = false
      }
    },

    async fetchAllBalances() {
      const userStore = useUserStore()
      const userId = resolveUserId(userStore.userId)
      if (!userId) {
        this.clearBalance()
        return
      }

      this.balanceLoading = true
      try {
        await Promise.all([this.fetchFiatBalance(), this.fetchUsdtBalance()])
      } finally {
        this.balanceLoading = false
      }
    },

    /** @deprecated 使用 fetchAllBalances */
    async fetchBalance() {
      return this.fetchAllBalances()
    },

    /** Poll until balance stabilizes after async MQ settlement. */
    async waitForSettlementStable(maxAttempts = 15, intervalMs = 1000) {
      const snapshot = () => ({
        available: Number(this.availableBalance) || 0,
        frozen: Number(this.frozenBalance) || 0,
      })

      let previous = snapshot()
      let stableHits = 0

      for (let i = 0; i < maxAttempts; i += 1) {
        await getPlatform().delay(intervalMs)
        await this.fetchFiatBalance()
        const current = snapshot()
        if (
          current.available === previous.available
          && current.frozen === previous.frozen
        ) {
          stableHits += 1
          if (stableHits >= 2) {
            return { before: previous, after: current }
          }
        } else {
          stableHits = 0
          previous = current
        }
      }

      return { before: previous, after: snapshot() }
    },
  },
})
