import request from '../utils/request.js'

/**
 * GET /api/user/profile
 */
export function getProfile() {
  return request.get('/user/profile')
}

/**
 * GET /api/user/info
 */
export function getUserInfo() {
  return request.get('/user/info')
}

/**
 * PUT /api/user/profile
 * @param {{ nickname?: string, avatarUrl?: string, gender?: number, birthday?: string, bio?: string }} data
 */
export function updateProfile(data) {
  return request.put('/user/profile', data)
}

/**
 * PUT /api/user/password
 * @param {{ oldPassword: string, newPassword: string }} data
 */
export function changePassword(data) {
  return request.put('/user/password', data)
}
