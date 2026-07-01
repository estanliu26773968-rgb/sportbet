import request from '@/utils/request'

/**
 * POST /api/parlay/place
 * @param {{ betType: string, stakeAmount: number, legs: Array<{ oddsId: number, oddsValue: number, oddsVersion: number }>, idempotentKey: string, oddsChangePolicy?: string }} data
 */
export function placeParlay(data) {
  return request.post('/parlay/place', data)
}

/**
 * GET /api/parlay/order/{orderNo}
 * @param {string} orderNo
 */
export function getParlayOrder(orderNo) {
  return request.get(`/parlay/order/${orderNo}`)
}

/**
 * GET /api/parlay/list
 * @param {{ pageNum?: number, pageSize?: number, status?: string, orderNo?: string }} params
 */
export function listParlayOrders(params) {
  return request.get('/parlay/list', { params })
}

/**
 * POST /api/parlay/cancel
 * @param {{ orderNo: string, reason?: string }} data
 */
export function cancelParlay(data) {
  return request.post('/parlay/cancel', data)
}
