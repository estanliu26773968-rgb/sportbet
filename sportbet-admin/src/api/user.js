import request from '@/utils/request'

/** GET /api/admin/user/list */
export function listUsers(params) {
  return request.get('/admin/user/list', { params })
}

/** GET /api/admin/user/detail/{userId} */
export function getUserDetail(userId) {
  return request.get(`/admin/user/detail/${userId}`)
}

/** POST /api/admin/user/freeze */
export function freezeUser(data) {
  return request.post('/admin/user/freeze', data)
}

/** POST /api/admin/user/unfreeze */
export function unfreezeUser(data) {
  return request.post('/admin/user/unfreeze', data)
}
