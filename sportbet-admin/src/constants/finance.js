export const FINANCE_RECHARGE_STATUSES = [
  { value: 'PENDING', label: '待审核' },
  { value: 'SUCCESS', label: '成功' },
  { value: 'FAILED', label: '失败' },
  { value: 'REJECTED', label: '已驳回' },
]

export const FINANCE_WITHDRAW_STATUSES = [
  { value: 'PENDING', label: '待审核' },
  { value: 'RISK_REVIEW', label: '风控中' },
  { value: 'APPROVED', label: '已通过' },
  { value: 'REJECTED', label: '已拒绝' },
  { value: 'PAID', label: '已打款' },
]

export const FINANCE_ADJUST_STATUSES = [
  { value: 'PENDING', label: '待审批' },
  { value: 'APPROVED', label: '已批准' },
  { value: 'REJECTED', label: '已拒绝' },
  { value: 'EXECUTED', label: '已执行' },
]

export const FINANCE_RISK_TYPES = [
  { value: 'LARGE_RECHARGE', label: '大额充值' },
  { value: 'LARGE_WITHDRAW', label: '大额提现' },
  { value: 'FREQUENT_WITHDRAW', label: '频繁提现' },
  { value: 'ARBITRAGE', label: '套利充值' },
  { value: 'CYCLE_RW', label: '循环充提' },
  { value: 'HEDGE_BET', label: '对刷行为' },
  { value: 'ABNORMAL_TURNOVER', label: '异常流水' },
]
