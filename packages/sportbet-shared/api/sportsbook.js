import request from '../utils/request.js'

/**
 * GET /api/sportsbook/match/list
 * @param {{ sportType?: string, matchStatus?: string, leagueName?: string, pageNum?: number, pageSize?: number }} params
 */
export function listMatches(params) {
  return request.get('/sportsbook/match/list', { params })
}

/**
 * GET /api/sportsbook/match/detail/{matchId}
 * @param {number|string} matchId
 */
export function getMatchDetail(matchId) {
  return request.get(`/sportsbook/match/detail/${matchId}`)
}

/**
 * GET /api/sportsbook/odds/{matchId}
 * @param {number|string} matchId
 */
export function getOdds(matchId) {
  return request.get(`/sportsbook/odds/${matchId}`)
}

/**
 * POST /api/sportsbook/bet
 * @param {{ betType: string, totalStake: number, selections: Array<{ oddsId: number, oddsValue: number, oddsVersion: number }>, idempotentKey?: string }} data
 */
export function placeBet(data) {
  return request.post('/sportsbook/bet', data)
}

/**
 * GET /api/sportsbook/order/list
 * @param {{ pageNum?: number, pageSize?: number, status?: number, betType?: string }} params
 */
export function listOrders(params) {
  return request.get('/sportsbook/order/list', { params })
}

/**
 * GET /api/sportsbook/order/detail/{orderNo}
 * @param {string} orderNo
 */
export function getOrderDetail(orderNo) {
  return request.get(`/sportsbook/order/detail/${orderNo}`)
}
