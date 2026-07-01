import request from '../utils/request.js'

const NOT_AVAILABLE = 'OpenAPI 暂未提供该接口'

function rejectNotAvailable(feature) {
  return Promise.reject(new Error(`${feature}：${NOT_AVAILABLE}`))
}

/**
 * OpenAPI 接口可用性（供 UI 判断，禁止伪造业务）
 */
export const WITHDRAW_API = {
  /** POST /api/withdraw/apply — 不存在 */
  fiatApply: false,
  /** GET /api/withdraw/list — 不存在；法币无用户提款单列表 */
  fiatList: false,
  /** GET /api/withdraw/detail/{orderNo} — 不存在 */
  detail: false,
  /** POST /api/withdraw/cancel — 不存在 */
  cancel: false,
  /** POST /api/crypto/withdraw — USDT 提款申请（含审核冻结流程） */
  cryptoApply: true,
  /** GET /api/crypto/withdraw/history — USDT 提款记录 */
  cryptoHistory: true,
  /**
   * POST /api/wallet/withdraw 存在于 OpenAPI，但为账变扣款内部接口，
   * 非用户提款申请（无 withdraw_order / 审核流程），前端不得用于用户提款。
   */
  walletLedgerWithdraw: false,
}

/**
 * 法币提款申请 — OpenAPI 无 POST /api/withdraw/apply
 */
export function applyFiatWithdraw() {
  return rejectNotAvailable('法币提款申请')
}

/**
 * 法币提款记录 — OpenAPI 无 GET /api/withdraw/list
 */
export function getFiatWithdrawList() {
  return rejectNotAvailable('法币提款记录')
}

/**
 * 提款详情 — OpenAPI 无 GET /api/withdraw/detail/{orderNo}
 * @param {string} _orderNo
 */
export function getWithdrawDetail(_orderNo) {
  return rejectNotAvailable('提款详情')
}

/**
 * 撤销提款 — OpenAPI 无 POST /api/withdraw/cancel
 * @param {string} _orderNo
 */
export function cancelWithdraw(_orderNo) {
  return rejectNotAvailable('撤销提款')
}

/**
 * POST /api/crypto/withdraw — USDT 提现申请
 * @param {{ chainType: string, toAddress: string, amount: number, idempotentKey?: string }} data
 */
export function applyCryptoWithdraw(data) {
  if (!WITHDRAW_API.cryptoApply) {
    return rejectNotAvailable('USDT 提款申请')
  }
  return request.post('/crypto/withdraw', data)
}

/**
 * GET /api/crypto/withdraw/history — USDT 提现记录
 * @param {{ chainType?: string, pageNum?: number, pageSize?: number }} params
 */
export function getCryptoWithdrawHistory(params) {
  if (!WITHDRAW_API.cryptoHistory) {
    return rejectNotAvailable('USDT 提款记录')
  }
  return request.get('/crypto/withdraw/history', { params })
}
