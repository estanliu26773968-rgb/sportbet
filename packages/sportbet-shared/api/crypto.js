import request from '../utils/request.js'

/**
 * GET /api/crypto/address — 获取 USDT 充值地址
 * @param {{ chainType: string }} params
 */
export function getDepositAddress(params) {
  return request.get('/crypto/address', { params })
}

/**
 * GET /api/crypto/recharge/history — USDT 充值记录
 * @param {{ chainType?: string, pageNum?: number, pageSize?: number }} params
 */
export function getRechargeHistory(params) {
  return request.get('/crypto/recharge/history', { params })
}

/**
 * POST /api/crypto/mock/recharge — 开发环境模拟 USDT 到账（生产禁用）
 * @param {{ chainType: string, amount: number, txHash: string }} data
 */
export function mockRecharge(data) {
  if (!import.meta.env.DEV) {
    return Promise.reject(new Error('模拟充值仅开发环境可用'))
  }
  return request.post('/crypto/mock/recharge', data)
}
