import request from '@/utils/request'

/** GET /api/admin/withdraw/fiat */
export function listFiatWithdraw(params) {
  return request.get('/admin/withdraw/fiat', { params })
}

/** GET /api/admin/withdraw/fiat/detail/{orderNo} */
export function getFiatWithdrawDetail(orderNo) {
  return request.get(`/admin/withdraw/fiat/detail/${orderNo}`)
}

/** GET /api/admin/withdraw/pending */
export function listPendingWithdrawAudits(params) {
  return request.get('/admin/withdraw/pending', { params })
}

/** POST /api/admin/withdraw/audit */
export function auditWithdraw(data) {
  return request.post('/admin/withdraw/audit', data)
}
