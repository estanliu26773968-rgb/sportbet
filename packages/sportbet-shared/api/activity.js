import request from '../utils/request.js'

/** GET /api/activity/list */
export function listActivities() {
  return request.get('/activity/list')
}

/** POST /api/activity/signup */
export function signup(data) {
  return request.post('/activity/signup', data)
}

/** POST /api/activity/checkin */
export function checkIn() {
  return request.post('/activity/checkin')
}

/** GET /api/activity/checkin/history */
export function checkInHistory() {
  return request.get('/activity/checkin/history')
}

/** GET /api/activity/turnover */
export function getTurnover(params) {
  return request.get('/activity/turnover', { params })
}

/** POST /api/activity/reward/claim */
export function claimReward(data) {
  return request.post('/activity/reward/claim', data)
}

/** GET /api/activity/reward/history */
export function rewardHistory(params) {
  return request.get('/activity/reward/history', { params })
}

/** GET /api/activity/withdraw/check */
export function withdrawCheck() {
  return request.get('/activity/withdraw/check')
}
