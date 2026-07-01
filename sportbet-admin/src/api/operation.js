import request from '@/utils/request'

export function listAccountChanges(params) {
  return request.get('/admin/operation/account-change/list', { params })
}

export function exportAccountChanges(params) {
  return request.get('/admin/operation/account-change/export', { params, responseType: 'blob' })
}

export function listUserActions(params) {
  return request.get('/admin/operation/user-action/list', { params })
}

export function listThirdGameBets(params) {
  return request.get('/admin/operation/third-game/list', { params })
}

export function exportThirdGameBets(params) {
  return request.get('/admin/operation/third-game/export', { params, responseType: 'blob' })
}

export function listReferralRewards(params) {
  return request.get('/admin/operation/referral-reward/list', { params })
}

export function generateReferralList(data) {
  return request.post('/admin/operation/referral-reward/generate', data)
}

export function approveReferral(data) {
  return request.post('/admin/operation/referral-reward/approve', data)
}

export function rejectReferral(data) {
  return request.post('/admin/operation/referral-reward/reject', data)
}

export function batchIssueReferral(data) {
  return request.post('/admin/operation/referral-reward/batch-issue', data)
}

export function exportReferralRewards(params) {
  return request.get('/admin/operation/referral-reward/export', { params, responseType: 'blob' })
}

export function listRewardIssues(params) {
  return request.get('/admin/operation/reward-issue/list', { params })
}
