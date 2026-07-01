import request from '@/utils/request'

/** GET /api/admin/sportsbook/order */
export function listSportsbookOrders(params) {
  return request.get('/admin/sportsbook/order', { params })
}

/** GET /api/admin/sportsbook/detail/{orderNo} */
export function getSportsbookDetail(orderNo) {
  return request.get(`/admin/sportsbook/detail/${orderNo}`)
}

/** POST /api/admin/sportsbook/resettle */
export function resettleSportsbook(data) {
  return request.post('/admin/sportsbook/resettle', data)
}

/** GET /api/admin/sportsbook/match */
export function listAdminMatches(params) {
  return request.get('/admin/sportsbook/match', { params })
}

/** GET /api/admin/sportsbook/match/{matchId} */
export function getAdminMatchDetail(matchId) {
  return request.get(`/admin/sportsbook/match/${matchId}`)
}

/** GET /api/admin/sportsbook/odds */
export function listAdminOdds(params) {
  return request.get('/admin/sportsbook/odds', { params })
}

/** GET /api/admin/sportsbook/market */
export function listAdminMarkets(params) {
  return request.get('/admin/sportsbook/market', { params })
}

/** POST /api/admin/sportsbook/match/status */
export function updateAdminMatchStatus(data) {
  return request.post('/admin/sportsbook/match/status', data)
}

/** POST /api/admin/sportsbook/odds/update */
export function updateAdminOdds(data) {
  return request.post('/admin/sportsbook/odds/update', data)
}

/** GET /api/admin/sportsbook/push/status */
export function getOddsPushStatus() {
  return request.get('/admin/sportsbook/push/status')
}
