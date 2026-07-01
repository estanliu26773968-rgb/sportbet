export const RISK_RULE_DIMENSIONS = [
  { value: 'IP', label: 'IP维度' },
  { value: 'DEVICE', label: '设备维度' },
  { value: 'ARBITRAGE', label: '套利' },
  { value: 'BET_FREQ', label: '投注频率' },
  { value: 'WITHDRAW', label: '提现' },
  { value: 'FUND_CYCLE', label: '资金循环' },
  { value: 'MULTI_ACCOUNT', label: '多账号' },
  { value: 'BONUS_ABUSE', label: '红利滥用' },
]

export const RISK_RULE_ACTIONS = [
  { value: 'SCORE', label: '加分' },
  { value: 'REVIEW', label: '人工审核' },
  { value: 'LIMIT', label: '限额拦截' },
  { value: 'REJECT', label: '直接拒绝' },
]

export const RISK_RULE_STATUSES = [
  { value: 1, label: '启用' },
  { value: 0, label: '禁用' },
]

export const RISK_CASE_STATUSES = [
  { value: 'PENDING', label: '待审核' },
  { value: 'APPROVED', label: '已通过' },
  { value: 'REJECTED', label: '已拒绝' },
]

export const RISK_CASE_DECISIONS = [
  { value: 'ALLOW', label: '放行' },
  { value: 'REVIEW', label: '审核' },
  { value: 'LIMIT', label: '限额' },
  { value: 'REJECT', label: '拒绝' },
]

export const RISK_BIZ_TYPES = [
  { value: 'SPORT_BET', label: '体育投注' },
  { value: 'PARLAY_BET', label: '串关投注' },
  { value: 'WITHDRAW', label: '提现' },
  { value: 'RECHARGE', label: '充值' },
  { value: 'BONUS', label: '红利' },
]

export const RISK_REPORT_PERIODS = [
  { value: 'TODAY', label: '今日' },
  { value: 'W7', label: '7天' },
  { value: 'M30', label: '30天' },
]

export const RISK_REPORT_DIMENSIONS = [
  { value: 'LEAGUE', label: '联赛' },
  { value: 'MATCH', label: '赛事' },
  { value: 'MARKET', label: '市场' },
  { value: 'USER', label: '用户' },
]

export const EXPOSURE_RESERVATION_STATES = [
  { value: 'AVAILABLE', label: '可用' },
  { value: 'RESERVED', label: '预占中' },
  { value: 'COMMITTED', label: '已确认' },
  { value: 'RELEASED', label: '已释放' },
]

export const VIP_TIER_OPTIONS = [
  { value: 'VIP0', label: 'VIP0' },
  { value: 'VIP1', label: 'VIP1' },
  { value: 'VIP2', label: 'VIP2' },
  { value: 'VIP3', label: 'VIP3' },
  { value: 'VIP4', label: 'VIP4' },
  { value: 'VIP5', label: 'VIP5' },
]

export const LIMIT_STATUS_OPTIONS = [
  { value: 1, label: '启用' },
  { value: 0, label: '禁用' },
]

export function labelOf(options, value) {
  return options.find((o) => o.value === value)?.label ?? value ?? '-'
}
