import {
  diffById,
  diffValues,
  formatDiffReport,
  normalizeOdds,
} from './diffUtils.js'
import { createConsistencyLogger } from './consistencyLog.js'

const log = createConsistencyLogger('oddsConsistency')

function normalizeOddsList(list = []) {
  return list.map((item) => ({
    oddsId: String(item.oddsId),
    matchId: String(item.matchId),
    marketType: item.marketType,
    selection: item.selection,
    odds: normalizeOdds(item.odds),
    status: Number(item.status ?? 0),
    version: Number(item.version ?? 0),
  }))
}

function normalizeOddsMap(oddsByMatch = {}) {
  const out = {}
  for (const [matchId, list] of Object.entries(oddsByMatch)) {
    out[String(matchId)] = normalizeOddsList(list).sort((a, b) => a.oddsId.localeCompare(b.oddsId))
  }
  return out
}

/**
 * Compare odds between two snapshots or WS-hydrated store projection.
 */
export function compareOddsSnapshots(left, right) {
  const leftMap = normalizeOddsMap(left?.oddsByMatch ?? left)
  const rightMap = normalizeOddsMap(right?.oddsByMatch ?? right)
  const diffs = diffValues(leftMap, rightMap, '$.oddsByMatch')
  return {
    scope: 'odds',
    passed: diffs.length === 0,
    diffs,
    report: formatDiffReport(diffs, { title: 'Odds Consistency' }),
  }
}

/**
 * Compare WS store projection vs REST snapshot for one match.
 */
export function compareOddsForMatch(storeOdds = [], snapshotOdds = [], matchId) {
  const left = normalizeOddsList(storeOdds)
  const right = normalizeOddsList(snapshotOdds)
  const diffs = diffById(left, right, 'oddsId', `$.oddsByMatch.${matchId}`)
  return {
    scope: 'odds',
    matchId: String(matchId),
    passed: diffs.length === 0,
    diffs,
    report: formatDiffReport(diffs, { title: `Odds Consistency matchId=${matchId}` }),
  }
}

export function assertOddsEqual(left, right, label = 'odds') {
  const result = compareOddsSnapshots(
    { oddsByMatch: typeof left === 'object' && !Array.isArray(left) ? left : { _: left } },
    { oddsByMatch: typeof right === 'object' && !Array.isArray(right) ? right : { _: right } },
  )
  if (!result.passed) {
    log.error(`${label} mismatch`, { diffs: result.diffs })
    throw new Error(result.report)
  }
  log.info(`${label} matched`)
  return true
}

/**
 * Reconcile Pinia odds store from server snapshot (anti-drift).
 */
export function reconcileOddsStoreFromSnapshot(oddsStore, snapshot) {
  const oddsByMatch = snapshot?.oddsByMatch ?? {}
  const matchIds = Object.keys(oddsByMatch).map((id) => Number(id))
  if (matchIds.length) {
    oddsStore.retainMatches(matchIds)
  }
  for (const [matchId, list] of Object.entries(oddsByMatch)) {
    const mid = Number(matchId)
    const order = oddsStore.matchOddsOrder[mid] || []
    for (const oddsId of order) {
      delete oddsStore.oddsMap[oddsId]
    }
    oddsStore.matchOddsOrder[mid] = []
    oddsStore.seedOdds(mid, list)
  }
  log.info('odds store reconciled from snapshot', {
    matchCount: Object.keys(oddsByMatch).length,
  })
}

export { log as oddsConsistencyLog }
