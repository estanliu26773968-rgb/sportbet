import request from '@/utils/request'

export function getRebateReport(params = {}) {
  return request.get('/report/rebate', { params })
}

export function getActiveMemberReport(params = {}) {
  return request.get('/report/active-members', { params })
}

export function getThirdPartyGameReport(params = {}) {
  return request.get('/report/third-party-games', { params })
}
