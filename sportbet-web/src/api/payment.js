import request from '@/utils/request'

/**
 * GET /api/payment/channel/list
 */
export function listChannels() {
  return request.get('/payment/channel/list')
}

/**
 * POST /api/payment/recharge
 * @param {{ channelCode: string, amount: number, idempotentKey?: string }} data
 */
export function createRecharge(data) {
  return request.post('/payment/recharge', data)
}

/**
 * GET /api/payment/order/{orderNo}
 * @param {string} orderNo
 */
export function getRechargeOrder(orderNo) {
  return request.get(`/payment/order/${orderNo}`)
}

/**
 * POST /third/payment/callback — OpenAPI 第三方支付异步回调（无 JWT）
 * Fake Payment Gateway 模拟渠道侧回调，资金入账仍由后端 PaymentService 处理。
 * @param {object} data PaymentCallbackDTO
 */
export function submitPaymentCallback(data) {
  return request.post('/third/payment/callback', data, {
    baseURL: import.meta.env.VITE_THIRD_PARTY_BASE_URL ?? '',
    silent: true,
  })
}
