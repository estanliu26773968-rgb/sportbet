import request from '../utils/request.js'

/**
 * GET /api/promotion/team
 */
export function getPromotionTeam() {
  return request.get('/promotion/team')
}

/**
 * GET /api/promotion/reward/activities
 */
export function getRewardActivities() {
  return request.get('/promotion/reward/activities')
}

/**
 * GET /api/promotion/reward/configs
 */
export function getRewardConfigs(activityId) {
  return request.get('/promotion/reward/configs', { params: { activityId } })
}

/**
 * GET /api/promotion/reward/progress
 */
export function getRewardProgress(activityId) {
  return request.get('/promotion/reward/progress', { params: { activityId } })
}

/**
 * GET /api/promotion/reward/my-records
 */
export function getMyRewardRecords(activityId) {
  return request.get('/promotion/reward/my-records', { params: { activityId } })
}

/**
 * POST /api/promotion/reward/claim
 */
export function claimReward(configId, activityId) {
  return request.post('/promotion/reward/claim', { configId, activityId })
}
