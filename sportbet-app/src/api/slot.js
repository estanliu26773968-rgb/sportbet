import request from '@sportbet/shared/utils/request.js'

/** POST /api/slot/reel/spin — 自研转轴 SL* */
export function reelSpin(data) {
  return request.post('/slot/reel/spin', data)
}

/** GET /api/slot/result/{orderNo} */
export function getReelResult(orderNo) {
  return request.get(`/slot/result/${orderNo}`)
}
