import { diffById, formatDiffReport, normalizeMoney } from './diffUtils.js'
import { createConsistencyLogger } from './consistencyLog.js'

const log = createConsistencyLogger('betEventTrace')

const REQUIRED_PHASES = ['BET_PLACED', 'WALLET_DEBIT']

function normalizeEvent(event = {}) {
  return {
    phase: event.phase,
    orderNo: String(event.orderNo ?? ''),
    traceId: String(event.traceId ?? ''),
    amount: normalizeMoney(event.amount),
    direction: event.direction ?? null,
    bizType: event.bizType ?? null,
    betStatus: event.betStatus ?? null,
    source: event.source ?? null,
    occurredAt: event.occurredAt ?? null,
  }
}

/**
 * Compare bet lifecycle event traces (order-insensitive by phase+orderNo key).
 */
export function compareBetEventTraces(left = [], right = [], { orderNo } = {}) {
  const leftNorm = left.map(normalizeEvent)
  const rightNorm = right.map(normalizeEvent)

  const keyFn = (e) => `${e.phase}:${e.orderNo}`
  const leftMap = new Map(leftNorm.map((e) => [keyFn(e), e]))
  const rightMap = new Map(rightNorm.map((e) => [keyFn(e), e]))
  const diffs = []

  for (const key of new Set([...leftMap.keys(), ...rightMap.keys()])) {
    if (!leftMap.has(key)) {
      diffs.push({ path: `$.eventTrace[${key}]`, left: undefined, right: rightMap.get(key) })
      continue
    }
    if (!rightMap.has(key)) {
      diffs.push({ path: `$.eventTrace[${key}]`, left: leftMap.get(key), right: undefined })
      continue
    }
    const l = leftMap.get(key)
    const r = rightMap.get(key)
    for (const field of ['amount', 'direction', 'betStatus', 'source']) {
      if (l[field] !== r[field]) {
        diffs.push({
          path: `$.eventTrace[${key}].${field}`,
          left: l[field],
          right: r[field],
        })
      }
    }
  }

  return {
    scope: 'eventTrace',
    orderNo,
    passed: diffs.length === 0,
    diffs,
    report: formatDiffReport(diffs, { title: `Bet Event Trace${orderNo ? ` (${orderNo})` : ''}` }),
  }
}

/**
 * Assert post-bet lifecycle contains required phases for orderNo.
 */
export function assertBetLifecycleComplete(trace = [], orderNo) {
  const forOrder = trace.filter(
    (e) => String(e.orderNo) === String(orderNo) || String(e.traceId) === String(orderNo),
  )
  const phases = new Set(forOrder.map((e) => e.phase))
  const missing = REQUIRED_PHASES.filter((p) => !phases.has(p))

  if (missing.length) {
    const msg = `Bet lifecycle incomplete for ${orderNo}: missing phases [${missing.join(', ')}]`
    log.error(msg, { phases: [...phases], forOrder })
    throw new Error(msg)
  }

  log.info('bet lifecycle complete', { orderNo, phases: [...phases] })
  return forOrder
}

/**
 * Extract event trace from snapshot or standalone API response.
 */
export function extractEventTrace(snapshotOrList) {
  if (Array.isArray(snapshotOrList)) return snapshotOrList
  return snapshotOrList?.eventTrace ?? []
}

export { log as betEventTraceLog }
