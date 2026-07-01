import request from '../utils/request.js'

/** GET /api/lottery/issue/current */
export function getCurrentIssue(lotteryType = 'SSQ') {
  return request.get('/lottery/issue/current', { params: { lotteryType } })
}

/** POST /api/lottery/bet */
export function placeBet(data) {
  return request.post('/lottery/bet', data)
}

/** POST /api/lottery/chase */
export function placeChase(data) {
  return request.post('/lottery/chase', data)
}

/** POST /api/lottery/chase/cancel */
export function cancelChase(data) {
  return request.post('/lottery/chase/cancel', data)
}

/** GET /api/lottery/order/list */
export function listOrders(params) {
  return request.get('/lottery/order/list', { params })
}

/** GET /api/lottery/order/detail/{orderNo} */
export function getOrderDetail(orderNo) {
  return request.get(`/lottery/order/detail/${orderNo}`)
}
