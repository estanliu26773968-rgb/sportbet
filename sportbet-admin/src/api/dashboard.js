import request from '@/utils/request'

/** GET /api/admin/dashboard */
export function getDashboard() {
  return request.get('/admin/dashboard')
}
