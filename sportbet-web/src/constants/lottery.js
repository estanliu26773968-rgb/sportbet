export const LOTTERY_TYPES = {
  SSQ: '双色球',
}

export const LOTTERY_ORDER_STATUS = [
  { value: 0, label: '待开奖' },
  { value: 1, label: '未中奖' },
  { value: 2, label: '已中奖' },
  { value: 3, label: '已派奖' },
  { value: 4, label: '已取消' },
]

export const LOTTERY_ORDER_STATUS_MAP = Object.fromEntries(
  LOTTERY_ORDER_STATUS.map((item) => [item.value, item.label]),
)

export const PRICE_PER_BET = 2

export function getLotteryTypeLabel(type) {
  return LOTTERY_TYPES[type] || type || '—'
}

export function getLotteryOrderStatusLabel(status) {
  if (status === null || status === undefined) return '—'
  return LOTTERY_ORDER_STATUS_MAP[status] ?? String(status)
}

export function formatBetNumbers(betNumbers) {
  if (!betNumbers) return '—'
  const [reds, blue] = betNumbers.split('|')
  if (!blue) return betNumbers
  return `红球 ${reds} · 蓝球 ${blue}`
}

export function buildSsqBetNumbers(redBalls, blueBall) {
  const reds = [...redBalls].sort((a, b) => a - b).map((n) => String(n).padStart(2, '0'))
  const blue = String(blueBall).padStart(2, '0')
  return `${reds.join(',')}|${blue}`
}

export function calcBetAmount(betCount, multiple) {
  return Number((PRICE_PER_BET * betCount * multiple).toFixed(2))
}
