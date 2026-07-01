import request from '@/utils/request'

/** GET /api/admin/casino/order */
export function listCasinoOrders(params) {
  return request.get('/admin/casino/order', { params })
}

/** POST /api/admin/casino/resettle */
export function resettleCasino(data) {
  return request.post('/admin/casino/resettle', data)
}
