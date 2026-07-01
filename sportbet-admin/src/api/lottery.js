import request from '@/utils/request'

/** GET /api/admin/lottery/order */
export function listLotteryOrders(params) {
  return request.get('/admin/lottery/order', { params })
}

/** GET /api/admin/lottery/chase */
export function listLotteryChase(params) {
  return request.get('/admin/lottery/chase', { params })
}

/** POST /api/admin/lottery/resettle */
export function resettleLottery(data) {
  return request.post('/admin/lottery/resettle', data)
}
