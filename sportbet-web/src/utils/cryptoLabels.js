export const CRYPTO_RECHARGE_STATUS = {
  0: { label: '待确认', tagType: 'info' },
  1: { label: '确认中', tagType: 'warning' },
  2: { label: '已入账', tagType: 'success' },
  3: { label: '异常', tagType: 'danger' },
}

export function getCryptoRechargeStatusMeta(status, statusDesc) {
  const mapped = CRYPTO_RECHARGE_STATUS[Number(status)]
  if (mapped) {
    return mapped
  }
  if (statusDesc) {
    return { label: statusDesc, tagType: 'info' }
  }
  return { label: String(status ?? '—'), tagType: 'info' }
}
