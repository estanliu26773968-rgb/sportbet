import request from '../utils/request.js'

/**
 * POST /api/wallet/balance
 * @param {{ userId: number, accountType?: string, currency?: string, chainType?: string }} data
 */
export function queryBalance(data) {
  return request.post('/wallet/balance', data)
}

/**
 * GET /api/wallet/ledger
 * @param {{ userId?: number, bizType?: string, bizOrderNo?: string, startTime?: string, endTime?: string, page?: number, size?: number }} params
 */
export function queryLedger(params) {
  return request.get('/wallet/ledger', { params })
}

/**
 * GET /api/wallet/ledger/history
 * @param {{ page?: number, size?: number }} params
 */
export function queryLedgerHistory(params) {
  return request.get('/wallet/ledger/history', { params })
}

/**
 * GET /api/wallet/detail
 * @param {{ ledgerNo: string }} params
 */
export function getLedgerDetail(params) {
  return request.get('/wallet/detail', { params })
}

/**
 * GET /api/wallet/portfolio
 * @param {{ userId: number }} params
 */
export function getPortfolio(params) {
  return request.get('/wallet/portfolio', { params })
}
