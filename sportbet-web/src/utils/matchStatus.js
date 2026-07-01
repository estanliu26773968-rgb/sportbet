export function isLiveMatch(match) {
  const status = match?.matchStatus
  if (status === 1) return true
  if (typeof status === 'string' && status.toUpperCase() === 'LIVE') return true
  const desc = match?.matchStatusDesc
  return desc === 'LIVE' || desc === '进行中' || desc === '滚球·进行中'
}

export function formatMatchStatusDesc(match) {
  if (!match) return '赛事'
  if (isLiveMatch(match)) return '滚球·进行中'
  const status = match.matchStatus
  if (status === 0) return '未开始'
  if (status === 2) return '已结束'
  const raw = match.matchStatusDesc
  const map = {
    NOT_STARTED: '未开始',
    LIVE: '滚球·进行中',
    FINISHED: '已结束',
    CANCELLED: '已取消',
    POSTPONED: '已推迟',
    进行中: '滚球·进行中',
  }
  return map[raw] || raw || '赛事'
}

export function formatBetTypeLabel(betType) {
  if (betType === 'LIVE') return '滚球'
  if (betType === 'PRE_MATCH') return '赛前'
  return betType || '赛前'
}
