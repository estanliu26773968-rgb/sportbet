import request from '@/utils/request'

export function getFinanceDashboard() {
  return request.get('/admin/finance/dashboard')
}

export function listFinanceRechargeAudits(params) {
  return request.get('/admin/finance/recharge/list', { params })
}

export function auditFinanceRecharge(id, data) {
  return request.post(`/admin/finance/recharge/${id}/audit`, data)
}

export function listFinanceWithdrawAudits(params) {
  return request.get('/admin/finance/withdraw/list', { params })
}

export function auditFinanceWithdraw(id, data) {
  return request.post(`/admin/finance/withdraw/${id}/audit`, data)
}

export function listFinanceAdjusts(params) {
  return request.get('/admin/finance/adjust/list', { params })
}

export function applyFinanceAdjust(data) {
  return request.post('/admin/finance/adjust/apply', data)
}

export function approveFinanceAdjust(id, approved, remark) {
  return request.post(`/admin/finance/adjust/${id}/approve`, { approved, remark })
}

export function listFinanceTransfers(params) {
  return request.get('/admin/finance/transfer/list', { params })
}

export function listFinanceLedger(params) {
  return request.get('/admin/finance/ledger/list', { params })
}

export function listFinanceDailyReports(params) {
  return request.get('/admin/finance/report/daily', { params })
}

export function listFinanceMonthlyReports(params) {
  return request.get('/admin/finance/report/monthly', { params })
}

export function listFinanceRisks(params) {
  return request.get('/admin/finance/risk/list', { params })
}

export function handleFinanceRisk(id, data) {
  return request.post(`/admin/finance/risk/${id}/handle`, data)
}
