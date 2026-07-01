import { getSnapshotHealth } from '../api/snapshot.js'
import { createConsistencyLogger } from './consistencyLog.js'
import {
  SNAPSHOT_API_VERSION,
  SNAPSHOT_SCHEMA_VERSION,
} from './snapshotConstants.js'

const log = createConsistencyLogger('snapshotHealth')

/**
 * @typedef {object} SnapshotHealthGate
 * @property {boolean} ready
 * @property {object} health
 * @property {string[]} failures
 */

/**
 * CI gate: snapshot subsystem must be UP with matching schema/api version.
 * @param {{ expectedSchema?: string, expectedApi?: string, expectedGitCommit?: string }} [options]
 * @returns {Promise<SnapshotHealthGate>}
 */
export async function checkSnapshotHealth(options = {}) {
  const expectedSchema = options.expectedSchema ?? SNAPSHOT_SCHEMA_VERSION
  const expectedApi = options.expectedApi ?? SNAPSHOT_API_VERSION
  const failures = []

  let health
  try {
    const res = await getSnapshotHealth()
    health = res.data.data
  } catch (err) {
    failures.push(`snapshot health unreachable: ${err?.message ?? err}`)
    log.error('health check failed', { failures })
    return { ready: false, health: null, failures }
  }

  if (health?.status !== 'UP') {
    failures.push(`status=${health?.status ?? 'unknown'}`)
  }
  if (!health?.ssotReady) {
    failures.push('ssotReady=false')
  }
  if (health?.schemaVersion !== expectedSchema) {
    failures.push(`schemaVersion mismatch: expected ${expectedSchema}, got ${health?.schemaVersion}`)
  }
  if (health?.apiVersion !== expectedApi) {
    failures.push(`apiVersion mismatch: expected ${expectedApi}, got ${health?.apiVersion}`)
  }
  if (options.expectedGitCommit && health?.gitCommit !== options.expectedGitCommit) {
    failures.push(`gitCommit mismatch: expected ${options.expectedGitCommit}, got ${health?.gitCommit}`)
  }

  const ready = failures.length === 0
  if (ready) {
    log.info('snapshot health gate PASSED', {
      buildVersion: health.buildVersion,
      gitCommit: health.gitCommit,
    })
  } else {
    log.error('snapshot health gate FAILED', { failures, health })
  }

  return { ready, health, failures }
}

/**
 * Assert health gate — throws on failure (CI preflight).
 */
export async function assertSnapshotHealth(options) {
  const gate = await checkSnapshotHealth(options)
  if (!gate.ready) {
    throw new Error(`Snapshot health gate failed:\n- ${gate.failures.join('\n- ')}`)
  }
  return gate
}

export { log as snapshotHealthLog }
