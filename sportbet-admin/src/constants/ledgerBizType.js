/** 与后端 LedgerBizType 枚举一致 */
export const LEDGER_BIZ_TYPE_OPTIONS = [
  { value: 'RECHARGE', label: '法币充值' },
  { value: 'WITHDRAW', label: '法币提现' },
  { value: 'SPORT_BET', label: '体育下注冻结' },
  { value: 'SPORT_SETTLE', label: '体育结算派彩' },
  { value: 'CASINO_BET', label: '真人下注冻结' },
  { value: 'CASINO_SETTLE', label: '真人结算派彩' },
  { value: 'SLOT_SPIN', label: '老虎机Spin扣款' },
  { value: 'SLOT_REWARD', label: '老虎机中奖派彩' },
  { value: 'LOTTERY_BET', label: '彩票下注扣款' },
  { value: 'LOTTERY_REWARD', label: '彩票派奖' },
  { value: 'ACTIVITY_REWARD', label: '活动奖励' },
  { value: 'AGENT_COMMISSION', label: '代理佣金' },
  { value: 'USDT_RECHARGE', label: 'USDT充值' },
  { value: 'USDT_WITHDRAW', label: 'USDT提现' },
  { value: 'MANUAL_ADJUST', label: '人工调账' },
]

export const LEDGER_BIZ_TYPE_MAP = Object.fromEntries(
  LEDGER_BIZ_TYPE_OPTIONS.map((item) => [item.value, item.label]),
)

export function getLedgerBizTypeLabel(value) {
  if (!value) {
    return '—'
  }
  return LEDGER_BIZ_TYPE_MAP[value] ?? value
}

export const ACCOUNT_TYPE_OPTIONS = [
  { value: 'FIAT', label: '法币账户' },
  { value: 'USDT', label: 'USDT账户' },
]

export function getAccountTypeLabel(value) {
  if (!value) {
    return '—'
  }
  const item = ACCOUNT_TYPE_OPTIONS.find((opt) => opt.value === value)
  return item?.label ?? value
}

export function getLedgerDirectionLabel(direction) {
  if (direction === 'IN' || direction === 'CREDIT') {
    return '收入'
  }
  if (direction === 'OUT' || direction === 'DEBIT') {
    return '支出'
  }
  if (direction === 'FREEZE') {
    return '冻结'
  }
  if (direction === 'UNFREEZE') {
    return '解冻'
  }
  return direction || '—'
}

export function getLedgerDirectionClass(direction) {
  if (direction === 'IN' || direction === 'CREDIT' || direction === 'UNFREEZE') {
    return 'amount--in'
  }
  if (direction === 'OUT' || direction === 'DEBIT' || direction === 'FREEZE') {
    return 'amount--out'
  }
  return ''
}

export function resolveLedgerCurrency(bizType) {
  return bizType?.includes('USDT') ? 'USDT' : 'CNY'
}
