/** USDT 提款状态 — 与 CryptoWithdrawStatus 一致 */
export const CRYPTO_WITHDRAW_STATUS_OPTIONS = [
  { value: 0, label: '待审核' },
  { value: 1, label: '审核通过' },
  { value: 2, label: '广播中' },
  { value: 3, label: '成功' },
  { value: 4, label: '失败' },
  { value: 5, label: '拒绝' },
]

export const CRYPTO_WITHDRAW_STATUS_MAP = Object.fromEntries(
  CRYPTO_WITHDRAW_STATUS_OPTIONS.map((item) => [item.value, item.label]),
)

export function getCryptoWithdrawStatusLabel(status) {
  if (status === null || status === undefined) {
    return '—'
  }
  return CRYPTO_WITHDRAW_STATUS_MAP[status] ?? String(status)
}

export function getCryptoWithdrawStatusTagType(status) {
  if (status === 3) return 'success'
  if (status === 0 || status === 2) return 'warning'
  if (status === 4 || status === 5) return 'danger'
  if (status === 1) return 'info'
  return 'info'
}

/** 法币提款状态 — 与 WithdrawOrderStatus 一致 */
export const FIAT_WITHDRAW_STATUS_OPTIONS = [
  { value: 0, label: '待审核' },
  { value: 1, label: '审核通过' },
  { value: 2, label: '打款中' },
  { value: 3, label: '成功' },
  { value: 4, label: '拒绝' },
  { value: 5, label: '失败' },
]

export const FIAT_WITHDRAW_STATUS_MAP = Object.fromEntries(
  FIAT_WITHDRAW_STATUS_OPTIONS.map((item) => [item.value, item.label]),
)

export function getFiatWithdrawStatusLabel(status) {
  if (status === null || status === undefined) {
    return '—'
  }
  return FIAT_WITHDRAW_STATUS_MAP[status] ?? String(status)
}

export function getFiatWithdrawStatusTagType(status) {
  if (status === 3) return 'success'
  if (status === 0 || status === 2) return 'warning'
  if (status === 4 || status === 5) return 'danger'
  if (status === 1) return 'info'
  return 'info'
}

/** 法币充值订单状态 — 与 RechargeOrderStatus 一致 */
export const RECHARGE_STATUS_OPTIONS = [
  { value: 0, label: '待支付' },
  { value: 1, label: '支付中' },
  { value: 2, label: '成功' },
  { value: 3, label: '失败' },
  { value: 4, label: '超时' },
]

export const RECHARGE_STATUS_MAP = Object.fromEntries(
  RECHARGE_STATUS_OPTIONS.map((item) => [item.value, item.label]),
)

export function getRechargeStatusLabel(status) {
  if (status === null || status === undefined) {
    return '—'
  }
  return RECHARGE_STATUS_MAP[status] ?? String(status)
}

export function getRechargeStatusTagType(status) {
  if (status === 2) return 'success'
  if (status === 0 || status === 1) return 'warning'
  if (status === 3) return 'danger'
  if (status === 4) return 'info'
  return 'info'
}

/** 通用订单查询初始值 */
export function createOrderQuery(pageSize = 20) {
  return {
    pageNum: 1,
    pageSize,
    orderNo: '',
    userId: '',
    status: undefined,
  }
}

export function buildOrderQueryParams(query, timeRange) {
  const params = {
    pageNum: query.pageNum,
    pageSize: query.pageSize,
  }
  if (query.orderNo) {
    params.orderNo = query.orderNo.trim()
  }
  if (query.userId) {
    params.userId = Number(query.userId)
  }
  if (query.status !== undefined && query.status !== null && query.status !== '') {
    params.status = query.status
  }
  if (timeRange?.[0]) {
    params.startTime = timeRange[0]
  }
  if (timeRange?.[1]) {
    params.endTime = timeRange[1]
  }
  return params
}
