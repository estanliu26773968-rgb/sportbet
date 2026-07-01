import request from '../utils/request.js'

/** GET /api/slot/game/list */
export function listGames() {
  return request.get('/slot/game/list')
}

/** POST /api/slot/session/create */
export function createSession(data) {
  return request.post('/slot/session/create', data)
}

/** POST /api/slot/spin */
export function spin(data) {
  return request.post('/slot/spin', data)
}

/** GET /api/slot/history */
export function listSpinHistory(params) {
  return request.get('/slot/history', { params })
}

/** GET /api/slot/detail/{spinId} */
export function getSpinDetail(spinId) {
  return request.get(`/slot/detail/${spinId}`)
}
