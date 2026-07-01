import request from '@/utils/request'

export function listAgentLevels() {
  return request.get('/admin/agent/commission/level/list')
}

export function saveAgentLevel(data) {
  return request.post('/admin/agent/commission/level/save', data)
}

export function deleteAgentLevel(id) {
  return request.delete(`/admin/agent/commission/level/${id}`)
}

export function getAgentCommissionConfig() {
  return request.get('/admin/agent/commission/config')
}

export function saveAgentCommissionConfig(data) {
  return request.post('/admin/agent/commission/config/save', data)
}

export function listCommissionAudits(params) {
  return request.get('/admin/agent/commission/audit/list', { params })
}

export function approveCommissionAudit(data) {
  return request.post('/admin/agent/commission/audit/approve', data)
}

export function rejectCommissionAudit(data) {
  return request.post('/admin/agent/commission/audit/reject', data)
}

export function batchIssueCommission(data) {
  return request.post('/admin/agent/commission/audit/batch-issue', data)
}

export function listCommissionRisks(params) {
  return request.get('/admin/agent/commission/risk/list', { params })
}
