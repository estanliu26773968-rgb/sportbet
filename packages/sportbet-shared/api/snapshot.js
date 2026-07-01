import request from '../utils/request.js'

/**
 * GET /api/snapshot/health — public CI gate (no JWT).
 */
export function getSnapshotHealth() {
  return request.get('/snapshot/health', { silent: true })
}

/**
 * GET /api/snapshot/user-state — SSOT (JWT required).
 * @param {{ betPageSize?: number, matchPageSize?: number, ledgerSize?: number, oddsMatchIds?: string }} params
 */
export function getUserStateSnapshot(params = {}) {
  return request.get('/snapshot/user-state', { params })
}

/**
 * GET /api/snapshot/bet-trace/{orderNo} — bet lifecycle events (JWT required).
 */
export function getBetTrace(orderNo, params = {}) {
  return request.get(`/snapshot/bet-trace/${encodeURIComponent(orderNo)}`, { params })
}
