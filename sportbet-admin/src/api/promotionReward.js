import request from '@/utils/request'

export function listRewardActivities() {
  return request.get('/admin/promotion/reward/activity/list')
}

export function getRewardActivity(id) {
  return request.get(`/admin/promotion/reward/activity/${id}`)
}

export function saveRewardActivity(data) {
  return request.post('/admin/promotion/reward/activity/save', data)
}

export function deleteRewardActivity(id) {
  return request.delete(`/admin/promotion/reward/activity/${id}`)
}

export function listRewardStats() {
  return request.get('/admin/promotion/reward/stats')
}

export function listRewardConfigs(activityId) {
  return request.get('/admin/promotion/reward/config/list', { params: { activityId } })
}

export function saveRewardConfig(data) {
  return request.post('/admin/promotion/reward/config/save', data)
}

export function deleteRewardConfig(id) {
  return request.delete(`/admin/promotion/reward/config/${id}`)
}

export function listPromotionRewardRecords(params) {
  return request.get('/admin/promotion/reward/list', { params })
}

export function approvePromotionReward(data) {
  return request.post('/admin/promotion/reward/approve', data)
}

export function rejectPromotionReward(data) {
  return request.post('/admin/promotion/reward/reject', data)
}

export function batchIssuePromotionReward(data) {
  return request.post('/admin/promotion/reward/batch-issue', data)
}

export function getRiskRule(activityId) {
  return request.get('/admin/promotion/reward/risk/rule', { params: { activityId } })
}

export function saveRiskRule(data) {
  return request.post('/admin/promotion/reward/risk/rule/save', data)
}

export function listRiskRecords(params) {
  return request.get('/admin/promotion/reward/risk/list', { params })
}

export function approveRisk(data) {
  return request.post('/admin/promotion/reward/risk/approve', data)
}

export function rejectRisk(data) {
  return request.post('/admin/promotion/reward/risk/reject', data)
}

export function blacklistRisk(data) {
  return request.post('/admin/promotion/reward/risk/blacklist', data)
}
