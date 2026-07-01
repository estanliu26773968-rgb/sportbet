import request from '@sportbet/shared/utils/request.js'

/** POST /api/casino/dt/place */
export function placeBets(data) {
  return request.post('/casino/dt/place', data)
}

/** GET /api/casino/dt/result/{orderNo} */
export function getResult(orderNo) {
  return request.get(`/casino/dt/result/${orderNo}`)
}

/** GET /api/casino/dt/history */
export function getHistory(params) {
  return request.get('/casino/dt/history', { params })
}
