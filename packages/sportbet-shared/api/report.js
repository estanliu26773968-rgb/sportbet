import request from '../utils/request.js'

/**
 * GET /api/report/rebate
 * @param {object} params
 */
export function getRebateReport(params = {}) {
  return request.get('/report/rebate', { params })
}

/**
 * GET /api/report/active-members
 * @param {object} params
 */
export function getActiveMemberReport(params = {}) {
  return request.get('/report/active-members', { params })
}

/**
 * GET /api/report/third-party-games
 * @param {object} params
 */
export function getThirdPartyGameReport(params = {}) {
  return request.get('/report/third-party-games', { params })
}

/**
 * GET /api/report/commission
 * @param {object} params
 */
export function getCommissionReport(params = {}) {
  return request.get('/report/commission', { params })
}
