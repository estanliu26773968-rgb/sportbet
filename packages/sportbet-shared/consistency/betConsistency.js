import {
  diffById,
  formatDiffReport,
  normalizeMoney,
} from './diffUtils.js'
import { createConsistencyLogger } from './consistencyLog.js'

const log = createConsistencyLogger('betConsistency')

function normalizeBet(order = {}) {
  return {
    orderNo: String(order.orderNo),
    betType: order.betType,
    totalStake: normalizeMoney(order.totalStake),
    totalOdds: normalizeMoney(order.totalOdds),
    potentialWin: normalizeMoney(order.potentialWin),
    actualWin: normalizeMoney(order.actualWin),
    status: Number(order.status ?? 0),
    statusDesc: order.statusDesc ?? order.displayStatus ?? null,
    settleResult: order.settleResult ?? null,
    createdAt: order.createdAt,
    settledAt: order.settledAt ?? null,
  }
}

function normalizeBetList(records = []) {
  return records.map(normalizeBet)
}

export function compareBetSnapshots(left, right, { topN = 20 } = {}) {
  const leftRecords = normalizeBetList((left?.bets?.records ?? left?.records ?? []).slice(0, topN))
  const rightRecords = normalizeBetList((right?.bets?.records ?? right?.records ?? []).slice(0, topN))
  const diffs = diffById(leftRecords, rightRecords, 'orderNo', '$.bets.records')
  return {
    scope: 'bets',
    passed: diffs.length === 0,
    diffs,
    report: formatDiffReport(diffs, { title: 'Bet Order Consistency' }),
  }
}

export function findBetByOrderNo(snapshot, orderNo) {
  const records = snapshot?.bets?.records ?? []
  return records.find((item) => String(item.orderNo) === String(orderNo)) ?? null
}

export function assertBetEqual(left, right, label = 'bets') {
  const result = compareBetSnapshots(left, right)
  if (!result.passed) {
    log.error(`${label} mismatch`, { diffs: result.diffs })
    throw new Error(result.report)
  }
  log.info(`${label} matched`)
  return true
}

export function assertBetExists(snapshot, orderNo) {
  const bet = findBetByOrderNo(snapshot, orderNo)
  if (!bet) {
    const msg = `Bet order not found in snapshot: ${orderNo}`
    log.error(msg)
    throw new Error(msg)
  }
  log.info('bet exists in snapshot', { orderNo })
  return bet
}

export { log as betConsistencyLog }
