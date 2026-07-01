import request from '@/utils/request'

/** GET /api/vip/info */
export function getVipInfo() {
  return request.get('/vip/info')
}

/** GET /api/vip/levels */
export function getVipLevels() {
  return request.get('/vip/levels')
}

/** GET /api/vip/growth-record */
export function getGrowthRecords(params) {
  return request.get('/vip/growth-record', { params })
}

/** GET /api/vip/reward-record */
export function getRewardRecords(params) {
  return request.get('/vip/reward-record', { params })
}

/** GET /api/vip/rebate-record */
export function getRebateRecords(params) {
  return request.get('/vip/rebate-record', { params })
}

/** POST /api/vip/receive-reward */
export function receiveReward(recordId) {
  return request.post('/vip/receive-reward', { recordId })
}
