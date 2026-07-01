export const ACTIVITY_TYPE = {
  FIRST_DEPOSIT: 'FIRST_DEPOSIT',
  INVITE_REWARD: 'INVITE_REWARD',
  DAILY_CHECKIN: 'DAILY_CHECKIN',
  TURNOVER_BONUS: 'TURNOVER_BONUS',
  DEPOSIT_CASHBACK: 'DEPOSIT_CASHBACK',
}

export const ACTIVITY_STATUS_OPTIONS = [
  { label: '草稿', value: 0 },
  { label: '进行中', value: 1 },
  { label: '已结束', value: 2 },
  { label: '已关闭', value: 3 },
]

export function createActivityRecordQuery(activityType) {
  return {
    pageNum: 1,
    pageSize: 20,
    activityType,
    userId: '',
  }
}

export function buildActivityRecordParams(query) {
  const params = {
    pageNum: query.pageNum,
    pageSize: query.pageSize,
    activityType: query.activityType,
  }
  if (query.userId) {
    params.userId = Number(query.userId)
  }
  return params
}

export function createCheckInQuery() {
  return {
    pageNum: 1,
    pageSize: 20,
    userId: '',
  }
}

export function buildCheckInParams(query) {
  const params = {
    pageNum: query.pageNum,
    pageSize: query.pageSize,
  }
  if (query.userId) {
    params.userId = Number(query.userId)
  }
  return params
}
