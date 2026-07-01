import request from '../utils/request.js'

/** GET /api/vip/center */
export function getVipCenter() {
  return request.get('/vip/center')
}

/** POST /api/vip/reward/:recordId/claim */
export function claimVipReward(recordId) {
  return request.post(`/vip/reward/${recordId}/claim`)
}
