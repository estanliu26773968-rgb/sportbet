import * as sportsbookApi from '../api/sportsbook.js'
import * as userApi from '../api/user.js'
import * as walletApi from '../api/wallet.js'
import { resolveUserId } from '../utils/userId.js'
import { getUserStateSnapshot } from '../api/snapshot.js'

/**
 * Build user-state snapshot by aggregating existing REST APIs (client-side fallback).
 * Used when GET /snapshot/user-state is unavailable or for drift checks.
 */
export async function aggregateUserStateSnapshot(userStore, options = {}) {
  const userId = resolveUserId(userStore.userId)
  const matchPageSize = options.matchPageSize ?? 10
  const betPageSize = options.betPageSize ?? 20
  const ledgerSize = options.ledgerSize ?? 20
  const oddsMatchIds = options.oddsMatchIds ?? []

  const [profileRes, infoRes, balanceRes, ledgerRes, matchRes, orderRes] = await Promise.all([
    userApi.getProfile(),
    userApi.getUserInfo(),
    walletApi.queryBalance({ userId, accountType: 'FIAT', currency: 'CNY' }),
    walletApi.queryLedger({ userId, page: 1, size: ledgerSize }),
    sportsbookApi.listMatches({ pageNum: 1, pageSize: matchPageSize }),
    sportsbookApi.listOrders({ pageNum: 1, pageSize: betPageSize }),
  ])

  const matches = matchRes.data.data?.records ?? []
  const matchIds = oddsMatchIds.length
    ? oddsMatchIds
    : matches.slice(0, 5).map((m) => m.matchId)

  const oddsEntries = await Promise.all(
    matchIds.map(async (matchId) => {
      const res = await sportsbookApi.getOdds(matchId)
      return [String(matchId), res.data.data ?? []]
    }),
  )

  const oddsByMatch = Object.fromEntries(oddsEntries)

  return {
    snapshotId: `client-${Date.now()}`,
    generatedAt: new Date().toISOString(),
    source: 'client-aggregate',
    schemaVersion: '1.0',
    user: {
      profile: profileRes.data.data,
      info: infoRes.data.data,
      userId,
      username: infoRes.data.data?.username ?? userStore.username,
    },
    wallet: {
      fiat: balanceRes.data.data,
    },
    ledger: {
      total: ledgerRes.data.data?.total ?? ledgerRes.data.data?.records?.length ?? 0,
      records: ledgerRes.data.data?.records ?? [],
    },
    bets: {
      total: orderRes.data.data?.total ?? 0,
      records: orderRes.data.data?.records ?? [],
    },
    activeMatches: {
      total: matchRes.data.data?.total ?? matches.length,
      records: matches,
    },
    oddsByMatch,
  }
}

/**
 * Prefer server snapshot endpoint; fallback to client aggregation.
 * @deprecated CI — use fetchUserStateSnapshotStrict() instead. Dev/App runtime only.
 */
export async function fetchUserStateSnapshotSafe(userStore, options = {}) {
  try {
    const res = await getUserStateSnapshot(options)
    return {
      ...res.data.data,
      source: 'server-snapshot',
    }
  } catch {
    const aggregated = await aggregateUserStateSnapshot(userStore, options)
    return {
      ...aggregated,
      source: aggregated.source ?? 'client-aggregate-fallback',
    }
  }
}

/**
 * Build snapshot projection from in-memory Pinia stores + optional server wallet/bets refresh.
 */
export function buildStoreProjection({ userStore, walletStore, oddsStore, matchIds = [] }) {
  const oddsByMatch = {}
  for (const matchId of matchIds) {
    oddsByMatch[String(matchId)] = oddsStore.getOddsForMatch(matchId)
  }

  return {
    snapshotId: `store-${Date.now()}`,
    generatedAt: new Date().toISOString(),
    source: 'client-store',
    schemaVersion: '1.0',
    user: {
      userId: userStore.userId,
      username: userStore.username,
    },
    wallet: {
      fiat: {
        availableBalance: walletStore.availableBalance,
        frozenBalance: walletStore.frozenBalance,
        totalBalance: walletStore.totalBalance,
        currency: walletStore.currency,
        accountType: walletStore.accountType,
      },
    },
    oddsByMatch,
  }
}
