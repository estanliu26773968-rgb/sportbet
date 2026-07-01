import request from '@/utils/request'

/** GET /api/admin/activity/list */
export function listActivities() {
  return request.get('/admin/activity/list')
}

/** GET /api/admin/activity/reward */
export function listActivityRewards(params) {
  return request.get('/admin/activity/reward', { params })
}

/** POST /api/admin/activity/reward/reissue */
export function reissueReward(data) {
  return request.post('/admin/activity/reward/reissue', data)
}

/** GET /api/admin/activity/type/{activityType} */
export function getActivityByType(activityType) {
  return request.get(`/admin/activity/type/${activityType}`)
}

/** POST /api/admin/activity/update */
export function updateActivity(data) {
  return request.post('/admin/activity/update', data)
}

/** GET /api/admin/activity/record */
export function listActivityRecords(params) {
  return request.get('/admin/activity/record', { params })
}

/** GET /api/admin/activity/checkin */
export function listCheckInRecords(params) {
  return request.get('/admin/activity/checkin', { params })
}
