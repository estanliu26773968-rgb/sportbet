import request from '@/utils/request'

/** POST /api/auth/login */
export function login(data) {
  return request.post('/auth/login', data)
}

/** POST /api/auth/logout */
export function logout() {
  return request.post('/auth/logout')
}
