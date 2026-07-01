import request from '@/utils/request'

/** GET /api/admin/slot/order */
export function listSlotOrders(params) {
  return request.get('/admin/slot/order', { params })
}

/** POST /api/admin/slot/resettle */
export function resettleSlot(data) {
  return request.post('/admin/slot/resettle', data)
}
