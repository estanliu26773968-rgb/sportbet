import request from '../utils/request.js'

/** OpenAPI 暂未提供代理提现相关接口 */
export const AGENT_WITHDRAW_AVAILABLE = false

const agentRequest = { silent: true }

/**
 * GET /api/agent/team — 我的下级（OpenAPI: team）
 */
export function getDownline() {
  return request.get('/agent/team', agentRequest)
}

/**
 * GET /api/agent/commission — 佣金记录分页
 * @param {{ settlePeriod?: string, status?: number, pageNum?: number, pageSize?: number }} params
 */
export function getCommissionList(params) {
  return request.get('/agent/commission', { params, ...agentRequest })
}

/**
 * GET /api/agent/info — 代理信息
 */
export function getAgentInfo() {
  return request.get('/agent/info', agentRequest)
}

/**
 * GET /api/agent/report — 代理报表
 */
export function getAgentReport() {
  return request.get('/agent/report', agentRequest)
}

/**
 * POST /api/agent/withdraw — OpenAPI 未定义，接口尚未开放
 * @param {{ amount: number }} _data
 */
export function withdraw(_data) {
  return Promise.reject(new Error('代理提现接口尚未开放'))
}

/**
 * GET /api/agent/withdraw/list — OpenAPI 未定义，接口尚未开放
 * @param {{ pageNum?: number, pageSize?: number }} _params
 */
export function getWithdrawList(_params) {
  return Promise.reject(new Error('代理提现记录接口尚未开放'))
}
