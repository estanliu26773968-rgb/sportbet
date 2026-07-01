/** 与后端 CryptoWithdrawStatus 一致 */
export const CRYPTO_WITHDRAW_STATUS = {
  0: { label: '待审核', tagType: 'warning' },
  1: { label: '审核通过', tagType: 'info' },
  2: { label: '审核中', tagType: 'info' },
  3: { label: '已打款', tagType: 'success' },
  4: { label: '失败', tagType: 'danger' },
  5: { label: '已拒绝', tagType: 'danger' },
}

export const CHAIN_TYPE_OPTIONS = [
  { value: 'TRC20', label: 'TRC20' },
  { value: 'ERC20', label: 'ERC20' },
  { value: 'BEP20', label: 'BEP20' },
]

/** 与后端 CryptoProperties 默认手续费一致 */
export const WITHDRAW_FEE_AMOUNT = {
  TRC20: 1,
  ERC20: 5,
  BEP20: 0.5,
}

export function getWithdrawFee(chainType) {
  return WITHDRAW_FEE_AMOUNT[chainType] ?? 0
}

/**
 * @param {number|string|null|undefined} status
 * @param {string} [statusDesc]
 */
export function getWithdrawStatusMeta(status, statusDesc) {
  const key = Number(status)
  const mapped = CRYPTO_WITHDRAW_STATUS[key]
  if (mapped) {
    return mapped
  }
  if (statusDesc) {
    return { label: statusDesc, tagType: 'info' }
  }
  return { label: String(status ?? '—'), tagType: 'info' }
}
