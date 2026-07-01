export {
  diffValues,
  diffById,
  formatDiffReport,
  normalizeMoney,
  normalizeOdds,
  stableStringify,
} from './diffUtils.js'

export {
  createConsistencyLogger,
  getConsistencyLogBuffer,
  clearConsistencyLogBuffer,
} from './consistencyLog.js'

export {
  SNAPSHOT_SCHEMA_VERSION,
  SNAPSHOT_API_VERSION,
  SNAPSHOT_SOURCE_SSOT,
  CLIENT_AGGREGATE_SOURCE,
  CLIENT_FALLBACK_SOURCE,
} from './snapshotConstants.js'

export {
  checkSnapshotHealth,
  assertSnapshotHealth,
  snapshotHealthLog,
} from './snapshotHealth.js'

export {
  fetchUserStateSnapshotStrict,
  assertSnapshotContract,
  fetchBetTraceStrict,
  SnapshotSsotError,
  snapshotSsotLog,
} from './snapshotSsot.js'

export {
  compareBetEventTraces,
  assertBetLifecycleComplete,
  extractEventTrace,
  betEventTraceLog,
} from './betEventTrace.js'

export {
  renderConsistencyHtmlReport,
  buildFailureSummary,
} from './diffVisualizer.js'

export {
  compareOddsSnapshots,
  compareOddsForMatch,
  assertOddsEqual,
  reconcileOddsStoreFromSnapshot,
  oddsConsistencyLog,
} from './oddsConsistency.js'

export {
  compareWalletSnapshots,
  compareLedgerSnapshots,
  assertWalletEqual,
  assertLedgerEqual,
  walletConsistencyLog,
} from './walletConsistency.js'

export {
  compareBetSnapshots,
  findBetByOrderNo,
  assertBetEqual,
  assertBetExists,
  betConsistencyLog,
} from './betConsistency.js'

export {
  CrossPlatformValidator,
  createCrossPlatformValidator,
} from './crossPlatformValidator.js'

export {
  aggregateUserStateSnapshot,
  fetchUserStateSnapshotSafe,
  buildStoreProjection,
} from './snapshotClient.js'
