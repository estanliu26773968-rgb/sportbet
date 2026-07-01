import request from '@sportbet/shared/utils/request.js'

/** POST /api/casino/rl/place */
export function placeBets(data) {
  return request.post('/casino/rl/place', data)
}

/** GET /api/casino/rl/result/{orderNo} */
export function getResult(orderNo) {
  return request.get(`/casino/rl/result/${orderNo}`)
}
