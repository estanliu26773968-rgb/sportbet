import request from '@sportbet/shared/utils/request.js'

/** POST /api/parlay/place */
export function placeParlay(data) {
  return request.post('/parlay/place', data)
}

/** GET /api/parlay/order/{orderNo} */
export function getParlayOrder(orderNo) {
  return request.get(`/parlay/order/${orderNo}`)
}

/** GET /api/parlay/list */
export function listParlayOrders(params) {
  return request.get('/parlay/list', { params })
}

/** POST /api/parlay/cancel */
export function cancelParlay(data) {
  return request.post('/parlay/cancel', data)
}
