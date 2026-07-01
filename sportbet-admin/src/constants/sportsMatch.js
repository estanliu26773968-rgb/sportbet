export const MATCH_STATUS_OPTIONS = [
  { label: '未开始', value: 'NOT_STARTED' },
  { label: '进行中', value: 'LIVE' },
  { label: '已结束', value: 'FINISHED' },
  { label: '已取消', value: 'CANCELLED' },
  { label: '已推迟', value: 'POSTPONED' },
]

export const MATCH_STATUS_LABELS = {
  NOT_STARTED: '未开始',
  LIVE: '进行中',
  FINISHED: '已结束',
  CANCELLED: '已取消',
  POSTPONED: '已推迟',
}

export const BET_STATUS_OPTIONS = [
  { label: '可投注', value: 0 },
  { label: '封盘', value: 1 },
]

export const MARKET_TYPE_OPTIONS = [
  { label: '胜平负', value: '1X2' },
  { label: '让球', value: 'HANDICAP' },
  { label: '大小球', value: 'OVER_UNDER' },
]

export const ODDS_STATUS_OPTIONS = [
  { label: '开放', value: 0 },
  { label: '暂停', value: 1 },
  { label: '关闭', value: 2 },
]

export function getMatchStatusLabel(status) {
  return MATCH_STATUS_LABELS[status] || status || '—'
}

export function getMatchStatusTagType(status) {
  const map = {
    NOT_STARTED: 'info',
    LIVE: 'success',
    FINISHED: '',
    CANCELLED: 'danger',
    POSTPONED: 'warning',
  }
  return map[status] || 'info'
}

export function getOddsStatusTagType(status) {
  const map = { 0: 'success', 1: 'warning', 2: 'danger' }
  return map[status] ?? 'info'
}

export function createMatchQuery() {
  return {
    pageNum: 1,
    pageSize: 20,
    sportType: '',
    matchStatus: '',
    leagueName: '',
    homeTeam: '',
  }
}

export function createOddsQuery() {
  return {
    pageNum: 1,
    pageSize: 20,
    matchId: '',
    marketType: '',
    status: '',
  }
}

export function buildMatchQueryParams(query) {
  const params = {
    pageNum: query.pageNum,
    pageSize: query.pageSize,
  }
  if (query.sportType) params.sportType = query.sportType
  if (query.matchStatus) params.matchStatus = query.matchStatus
  if (query.leagueName) params.leagueName = query.leagueName
  if (query.homeTeam) params.homeTeam = query.homeTeam
  return params
}

export function buildOddsQueryParams(query) {
  const params = {
    pageNum: query.pageNum,
    pageSize: query.pageSize,
  }
  if (query.matchId) params.matchId = query.matchId
  if (query.marketType) params.marketType = query.marketType
  if (query.status !== '' && query.status != null) params.status = query.status
  return params
}
