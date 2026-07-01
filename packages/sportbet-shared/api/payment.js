import request from '../utils/request.js'

/**
 * POST /api/payment/deposit
 * @param {{ amount: number, currency?: string, channel?: string }} data
 */
export function createDeposit(data) {
  return request.post('/payment/deposit', data)
}

/**
 * POST /api/payment/withdraw
 * @param {{ amount: number }} data
 */
export function createWithdraw(data) {
  return request.post('/payment/withdraw', data)
}

/**
 * GET /api/payment/deposit/history
 * @param {{ pageNum?: number, pageSize?: number }} params
 */
export function listDepositHistory(params) {
  return request.get('/payment/deposit/history', { params })
}

/**
 * GET /api/payment/withdraw/history
 * @param {{ pageNum?: number, pageSize?: number }} params
 */
export function listWithdrawHistory(params) {
  return request.get('/payment/withdraw/history', { params })
}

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
