import { defineStore } from 'pinia'

const MATCH_STATUS_MAP = {
  NOT_STARTED: 0,
  LIVE: 1,
  FINISHED: 2,
}

const MATCH_STATUS_DESC = {
  NOT_STARTED: '未开始',
  LIVE: '滚球·进行中',
  FINISHED: '已结束',
}

const ODDS_STATUS_MAP = {
  OPEN: 0,
  SUSPENDED: 1,
  CLOSED: 2,
}

function normalizeOddsStatus(status) {
  if (typeof status === 'number') {
    return status
  }
  if (typeof status === 'string') {
    return ODDS_STATUS_MAP[status.toUpperCase()] ?? 0
  }
  return 0
}

function normalizeMatchStatus(status) {
  if (typeof status === 'number') {
    return status
  }
  if (typeof status === 'string') {
    return MATCH_STATUS_MAP[status.toUpperCase()] ?? 0
  }
  return 0
}

function calcTrend(newOdds, prevOdds) {
  const next = Number(newOdds)
  const prev = Number(prevOdds)
  if (Number.isNaN(next) || Number.isNaN(prev)) {
    return 'same'
  }
  if (next > prev) {
    return 'up'
  }
  if (next < prev) {
    return 'down'
  }
  return 'same'
}

function oddsEqual(a, b) {
  return Number(a).toFixed(2) === Number(b).toFixed(2)
}

export const useOddsStore = defineStore('odds', {
  state: () => ({
    oddsMap: {},
    matchMap: {},
    matchOddsOrder: {},
  }),

  getters: {
    getOddById: (state) => (oddsId) => state.oddsMap[oddsId] ?? null,

    getOddsForMatch: (state) => (matchId) => {
      const order = state.matchOddsOrder[matchId]
      if (order?.length) {
        return order
          .map((id) => state.oddsMap[id])
          .filter(Boolean)
      }
      return Object.values(state.oddsMap).filter((item) => item.matchId === matchId)
    },

    getMatchById: (state) => (matchId) => state.matchMap[matchId] ?? null,
  },

  actions: {
    seedOdds(matchId, oddsList = []) {
      const order = [...(this.matchOddsOrder[matchId] || [])]

      for (const odd of oddsList) {
        const oddsId = odd.oddsId
        if (!order.includes(oddsId)) {
          order.push(oddsId)
        }

        const existing = this.oddsMap[oddsId]
        if (existing?.source === 'ws') {
          const apiStatus = odd.status ?? existing.status ?? 0
          this.oddsMap[oddsId] = {
            ...existing,
            marketType: odd.marketType || existing.marketType,
            marketTypeDesc: odd.marketTypeDesc || existing.marketTypeDesc,
            selectionDesc: odd.selectionDesc || existing.selectionDesc,
            handicap: odd.handicap ?? existing.handicap,
            betType: odd.betType || existing.betType,
            status: apiStatus,
            apiVersion: odd.version,
          }
          continue
        }

        this.oddsMap[oddsId] = {
          oddsId,
          matchId,
          market: odd.marketType,
          marketType: odd.marketType,
          marketTypeDesc: odd.marketTypeDesc,
          selection: odd.selection,
          selectionDesc: odd.selectionDesc,
          handicap: odd.handicap,
          odds: odd.odds,
          prevOdds: odd.odds,
          status: odd.status ?? 0,
          wsStatus: odd.status ?? 0,
          version: odd.version,
          apiVersion: odd.version,
          betType: odd.betType,
          trend: 'same',
          flashToken: 0,
          source: 'api',
        }
      }

      this.matchOddsOrder[matchId] = order
    },

    mergeApiOdd(odd) {
      if (!odd?.oddsId) {
        return
      }
      const existing = this.oddsMap[odd.oddsId] || {}
      const trend = existing.odds != null && !oddsEqual(existing.odds, odd.odds)
        ? calcTrend(odd.odds, existing.odds)
        : (existing.trend || 'same')

      this.oddsMap[odd.oddsId] = {
        ...existing,
        oddsId: odd.oddsId,
        matchId: odd.matchId ?? existing.matchId,
        marketType: odd.marketType || existing.marketType,
        marketTypeDesc: odd.marketTypeDesc || existing.marketTypeDesc,
        selection: odd.selection ?? existing.selection,
        selectionDesc: odd.selectionDesc || existing.selectionDesc,
        handicap: odd.handicap ?? existing.handicap,
        odds: odd.odds,
        prevOdds: existing.odds ?? odd.odds,
        status: odd.status ?? existing.status ?? 0,
        wsStatus: existing.wsStatus ?? odd.status ?? 0,
        version: odd.version,
        apiVersion: odd.version,
        betType: odd.betType || existing.betType,
        trend,
        flashToken: trend === 'same' ? (existing.flashToken || 0) : Date.now(),
        source: 'api',
      }
    },

    updateOdds(data) {
      const oddsId = data.oddsId
      if (!oddsId) {
        return
      }

      const existing = this.oddsMap[oddsId]
      if (!existing?.oddsId) {
        return
      }

      const newOdds = data.odds ?? existing.odds
      const prevOdds = data.prevOdds ?? existing.odds ?? newOdds
      const wsStatus = normalizeOddsStatus(data.status ?? existing.wsStatus ?? existing.status)
      const nextVersion = data.version ?? existing.version
      const hasApi = existing.apiVersion != null || existing.source === 'api'

      if (
        existing.version === nextVersion
        && oddsEqual(existing.odds, newOdds)
        && (existing.wsStatus ?? existing.status) === wsStatus
      ) {
        return
      }

      const trend = calcTrend(newOdds, prevOdds)
      this.oddsMap[oddsId] = {
        ...existing,
        oddsId,
        matchId: data.matchId ?? existing.matchId,
        market: data.market ?? existing.market ?? existing.marketType,
        marketType: data.market ?? existing.marketType ?? existing.market,
        selection: data.selection ?? existing.selection,
        odds: newOdds,
        prevOdds,
        wsStatus,
        status: hasApi ? (existing.status ?? 0) : wsStatus,
        version: nextVersion,
        trend,
        flashToken: trend === 'same' ? (existing.flashToken || 0) : Date.now(),
        source: 'ws',
      }
    },

    updateMatchStatus(data) {
      const matchId = data.matchId
      if (!matchId || !this.matchOddsOrder[matchId]) {
        return
      }

      const existing = this.matchMap[matchId] || {}
      const statusCode = data.matchStatus != null
        ? normalizeMatchStatus(data.matchStatus)
        : existing.matchStatus

      const statusKey = typeof data.matchStatus === 'string'
        ? data.matchStatus.toUpperCase()
        : null

      this.matchMap[matchId] = {
        ...existing,
        matchId,
        matchStatus: statusCode,
        matchStatusDesc: data.matchStatusDesc
          || (statusKey ? MATCH_STATUS_DESC[statusKey] : undefined)
          || existing.matchStatusDesc,
        homeScore: data.homeScore ?? existing.homeScore,
        awayScore: data.awayScore ?? existing.awayScore,
      }
    },

    mergeMatchPatch(match) {
      if (!match?.matchId) {
        return match
      }
      const patch = this.matchMap[match.matchId]
      if (!patch) {
        return match
      }
      return {
        ...match,
        ...patch,
        homeTeam: match.homeTeam,
        awayTeam: match.awayTeam,
        leagueName: match.leagueName,
      }
    },

    /** Sync match + odds from simulator API response. */
    applySimulatorState(state) {
      const match = state?.match
      if (!match?.matchId) {
        return
      }
      const matchId = match.matchId
      this.matchMap[matchId] = {
        ...(this.matchMap[matchId] || {}),
        matchId,
        matchStatus: normalizeMatchStatus(match.matchStatus),
        matchStatusDesc: match.matchStatusDesc,
        homeScore: match.homeScore,
        awayScore: match.awayScore,
      }
      if (Array.isArray(state.odds) && state.odds.length) {
        this.seedOdds(matchId, state.odds)
      }
    },

    toSelectionShape(oddsId, fallback = {}) {
      const item = this.oddsMap[oddsId]
      if (!item) {
        return fallback?.oddsId ? fallback : null
      }
      return {
        ...fallback,
        oddsId: item.oddsId,
        matchId: item.matchId,
        marketType: item.marketType || item.market,
        marketTypeDesc: item.marketTypeDesc || fallback.marketTypeDesc,
        selection: item.selection,
        selectionDesc: item.selectionDesc || fallback.selectionDesc,
        handicap: item.handicap,
        odds: item.odds,
        version: item.apiVersion ?? item.version,
        displayVersion: item.version,
        betType: item.betType,
        status: item.apiVersion != null ? (item.status ?? 0) : (item.wsStatus ?? item.status),
        wsStatus: item.wsStatus ?? item.status,
        trend: item.trend,
      }
    },

    retainMatches(matchIds = []) {
      const keep = new Set(matchIds.map((id) => String(id)))
      for (const matchId of Object.keys(this.matchOddsOrder)) {
        if (keep.has(matchId)) {
          continue
        }
        for (const oddsId of this.matchOddsOrder[matchId] || []) {
          delete this.oddsMap[oddsId]
        }
        delete this.matchOddsOrder[matchId]
        delete this.matchMap[matchId]
      }
    },

    clear() {
      this.oddsMap = {}
      this.matchMap = {}
      this.matchOddsOrder = {}
    },
  },
})
