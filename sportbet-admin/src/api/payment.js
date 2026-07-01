import request from '@/utils/request'

/** GET /api/admin/payment/recharge */
export function listRechargeOrders(params) {
  return request.get('/admin/payment/recharge', { params })
}

/** GET /api/admin/payment/detail/{orderNo} */
export function getPaymentDetail(orderNo) {
  return request.get(`/admin/payment/detail/${orderNo}`)
}

/** POST /api/admin/payment/resend-callback */
export function resendPaymentCallback(orderNo) {
  return request.post('/admin/payment/resend-callback', null, { params: { orderNo } })
}

/** GET /api/admin/payment/channel-stats */
export function listChannelStats(params) {
  return request.get('/admin/payment/channel-stats', { params })
}

/** GET /api/admin/payment/recharge-report */
export function listRechargeReport(params) {
  return request.get('/admin/payment/recharge-report', { params })
}
