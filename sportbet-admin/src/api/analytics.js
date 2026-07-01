import request from '@/utils/request'

/** GET /api/admin/analytics/cockpit */
export function getAnalyticsCockpit(params) {
  return request.get('/admin/analytics/cockpit', { params })
}
