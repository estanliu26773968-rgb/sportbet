import { getUserStateSnapshot, getBetTrace } from '../api/snapshot.js'
import { createConsistencyLogger } from './consistencyLog.js'
import {
  SNAPSHOT_API_VERSION,
  SNAPSHOT_SCHEMA_VERSION,
  SNAPSHOT_SOURCE_SSOT,
} from './snapshotConstants.js'

const log = createConsistencyLogger('snapshotSsot')

export class SnapshotSsotError extends Error {
  constructor(message, { code, details } = {}) {
    super(message)
    this.name = 'SnapshotSsotError'
    this.code = code ?? 'SNAPSHOT_SSOT_ERROR'
    this.details = details ?? {}
  }
}

/**
 * Fetch user-state snapshot — SSOT only, no fallback.
 * @throws {SnapshotSsotError}
 */
export async function fetchUserStateSnapshotStrict(options = {}) {
  let res
  try {
    res = await getUserStateSnapshot(options)
  } catch (err) {
    throw new SnapshotSsotError(
      `GET /snapshot/user-state failed: ${err?.message ?? err}`,
      { code: 'SNAPSHOT_HTTP_ERROR', details: { cause: err } },
    )
  }

  const payload = res?.data
  if (!payload || payload.code !== 0) {
    throw new SnapshotSsotError(
      `Snapshot API error: code=${payload?.code} message=${payload?.message}`,
      { code: 'SNAPSHOT_API_ERROR', details: payload },
    )
  }

  const snapshot = payload.data
  assertSnapshotContract(snapshot)
  return {
    ...snapshot,
    source: SNAPSHOT_SOURCE_SSOT,
  }
}

/**
 * Validate snapshot payload is authoritative SSOT.
 * @throws {SnapshotSsotError}
 */
export function assertSnapshotContract(snapshot) {
  const failures = []

  if (!snapshot?.snapshotId) failures.push('missing snapshotId')
  if (!snapshot?.generatedAt) failures.push('missing generatedAt')
  if (snapshot?.source !== SNAPSHOT_SOURCE_SSOT) {
    failures.push(`source must be ${SNAPSHOT_SOURCE_SSOT}, got ${snapshot?.source}`)
  }
  if (snapshot?.schemaVersion !== SNAPSHOT_SCHEMA_VERSION) {
    failures.push(`schemaVersion must be ${SNAPSHOT_SCHEMA_VERSION}, got ${snapshot?.schemaVersion}`)
  }
  if (snapshot?.apiVersion !== SNAPSHOT_API_VERSION) {
    failures.push(`apiVersion must be ${SNAPSHOT_API_VERSION}, got ${snapshot?.apiVersion}`)
  }
  if (!snapshot?.wallet?.fiat) failures.push('missing wallet.fiat')
  if (!Array.isArray(snapshot?.eventTrace)) failures.push('missing eventTrace[]')

  if (failures.length) {
    throw new SnapshotSsotError(
      `Snapshot contract violation:\n- ${failures.join('\n- ')}`,
      { code: 'SNAPSHOT_CONTRACT_VIOLATION', details: { failures, snapshot } },
    )
  }

  log.info('snapshot contract OK', {
    snapshotId: snapshot.snapshotId,
    buildVersion: snapshot.buildVersion,
  })
  return true
}

/**
 * Fetch bet lifecycle trace for orderNo — SSOT only.
 */
export async function fetchBetTraceStrict(orderNo, options = {}) {
  let res
  try {
    res = await getBetTrace(orderNo, options)
  } catch (err) {
    throw new SnapshotSsotError(
      `GET /snapshot/bet-trace/${orderNo} failed: ${err?.message ?? err}`,
      { code: 'BET_TRACE_HTTP_ERROR', details: { orderNo, cause: err } },
    )
  }

  const payload = res?.data
  if (!payload || payload.code !== 0) {
    throw new SnapshotSsotError(
      `Bet trace API error: ${payload?.message}`,
      { code: 'BET_TRACE_API_ERROR', details: payload },
    )
  }

  return payload.data ?? []
}

export { log as snapshotSsotLog }
