import request from '../utils/request.js'

/**
 * GET /api/agent/team/report
 */
export function getAgentTeamReport() {
  return request.get('/agent/team/report')
}
