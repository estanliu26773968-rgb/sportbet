import request from '@/utils/request'

/** GET /admin/risk/limit/user/list */
export function listUserLimits(params) {
  return request.get('/admin/risk/limit/user/list', { params })
}

/** POST /admin/risk/limit/user/save */
export function saveUserLimit(data) {
  return request.post('/admin/risk/limit/user/save', data)
}

/** GET /admin/risk/limit/match/list */
export function listMatchLimits(params) {
  return request.get('/admin/risk/limit/match/list', { params })
}

/** POST /admin/risk/limit/match/save */
export function saveMatchLimit(data) {
  return request.post('/admin/risk/limit/match/save', data)
}

/** GET /admin/risk/limit/market/list */
export function listMarketLimits(params) {
  return request.get('/admin/risk/limit/market/list', { params })
}

/** POST /admin/risk/limit/market/save */
export function saveMarketLimit(data) {
  return request.post('/admin/risk/limit/market/save', data)
}

/** GET /admin/risk/limit/league/list */
export function listLeagueLimits(params) {
  return request.get('/admin/risk/limit/league/list', { params })
}

/** POST /admin/risk/limit/league/save */
export function saveLeagueLimit(data) {
  return request.post('/admin/risk/limit/league/save', data)
}

/** GET /admin/risk/limit/vip-tier/list */
export function listVipTierLimits(params) {
  return request.get('/admin/risk/limit/vip-tier/list', { params })
}

/** POST /admin/risk/limit/vip-tier/save */
export function saveVipTierLimit(data) {
  return request.post('/admin/risk/limit/vip-tier/save', data)
}

/** GET /admin/risk/case/list */
export function listRiskCases(params) {
  return request.get('/admin/risk/case/list', { params })
}

/** POST /admin/risk/case/review */
export function reviewRiskCase(data) {
  return request.post('/admin/risk/case/review', data)
}

/** GET /admin/risk/exposure/markets */
export function listMarketExposure(params) {
  return request.get('/admin/risk/exposure/markets', { params })
}

/** GET /admin/risk/exposure/reservations */
export function listExposureReservations(params) {
  return request.get('/admin/risk/exposure/reservations', { params })
}

/** GET /admin/risk/report/exposure */
export function getExposureReport(params) {
  return request.get('/admin/risk/report/exposure', { params })
}

/** GET /admin/risk/rules */
export function listRiskRules(params) {
  return request.get('/admin/risk/rules', { params })
}
