import request from '@/utils/request'



/** GET /api/admin/agent/list */

export function listAgents(params) {

  return request.get('/admin/agent/list', { params })

}



/** GET /api/admin/agent/report */

export function listAgentReports(params) {

  return request.get('/admin/agent/report', { params })

}



/** GET /api/admin/agent/commission */

export function listAgentCommissions(params) {

  return request.get('/admin/agent/commission', { params })

}



/** GET /api/admin/agent/team */

export function getAgentTeamTree(params) {

  return request.get('/admin/agent/team', { params })

}



/** GET /api/admin/agent/withdraw/pending */

export function listAgentWithdrawAudits(params) {

  return request.get('/admin/agent/withdraw/pending', { params })

}

