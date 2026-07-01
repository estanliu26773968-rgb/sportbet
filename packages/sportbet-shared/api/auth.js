import request from '../utils/request.js'

/**
 * POST /api/auth/login
 * @param {{ account: string, password: string }} data
 */
export function login(data) {
  return request.post('/auth/login', data)
}

/**
 * POST /api/auth/register
 * @param {{ username: string, password: string, phone?: string, inviteCode?: string }} data
 */
export function register(data) {
  return request.post('/auth/register', data)
}

/**
 * POST /api/auth/logout
 */
export function logout() {
  return request.post('/auth/logout')
}
