/** Snapshot SSOT contract — must match SnapshotConstants.java */
export const SNAPSHOT_SCHEMA_VERSION = '1.1'
export const SNAPSHOT_API_VERSION = '1.0'
export const SNAPSHOT_SOURCE_SSOT = 'server-ssot'

/** Allowed client sources in dev-only fallback (never in CI). */
export const CLIENT_AGGREGATE_SOURCE = 'client-aggregate'
export const CLIENT_FALLBACK_SOURCE = 'client-aggregate-fallback'
