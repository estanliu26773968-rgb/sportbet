export const COMMISSION_CALC_MODES = [
  { value: 'VALID_BET', label: '有效投注比例返佣' },
  { value: 'NET_LOSS', label: '净亏损返佣' },
  { value: 'MIXED', label: '混合模式' },
]

export const COMMISSION_SETTLE_CYCLES = [
  { value: 'DAILY', label: '每日结算' },
  { value: 'WEEKLY', label: '每周结算' },
  { value: 'MONTHLY', label: '每月结算' },
]

export const COMMISSION_AUDIT_STATUS = [
  { value: 'PENDING_AUDIT', label: '待审核' },
  { value: 'PENDING_ISSUE', label: '待发放' },
  { value: 'ISSUED', label: '已发放' },
  { value: 'REJECTED', label: '已拒绝' },
]
