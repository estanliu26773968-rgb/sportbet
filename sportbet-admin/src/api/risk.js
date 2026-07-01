import request from '@/utils/request'

/** GET /api/admin/risk/user */
export function listRiskUsers(params) {
  return request.get('/admin/risk/user', { params })
}

/** POST /api/admin/risk/freeze */
export function riskFreeze(data) {
  return request.post('/admin/risk/freeze', data)
}

/** POST /api/admin/risk/unfreeze */
export function riskUnfreeze(data) {
  return request.post('/admin/risk/unfreeze', data)
}
