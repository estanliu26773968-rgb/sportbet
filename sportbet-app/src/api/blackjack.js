import request from '@sportbet/shared/utils/request.js'

/** POST /api/casino/bj/start */
export function startGame(data) {
  return request.post('/casino/bj/start', data)
}

/** POST /api/casino/bj/action */
export function action(data) {
  return request.post('/casino/bj/action', data)
}

/** GET /api/casino/bj/result/{orderNo} */
export function getResult(orderNo) {
  return request.get(`/casino/bj/result/${orderNo}`)
}
