import request from '@/utils/request'

/** GET /api/admin/wallet/detail/{userId} */
export function getWalletDetail(userId) {
  return request.get(`/admin/wallet/detail/${userId}`)
}

/** GET /api/admin/wallet/ledger */
export function listLedgers(params) {
  return request.get('/admin/wallet/ledger', { params })
}

/** GET /api/admin/wallet/list */
export function listWallets(params) {
  return request.get('/admin/wallet/list', { params })
}

/** POST /api/admin/wallet/adjust */
export function manualAdjust(data) {
  return request.post('/admin/wallet/adjust', data)
}

/** GET /api/admin/wallet/freeze */
export function listFreezeRecords(params) {
  return request.get('/admin/wallet/freeze', { params })
}

/** GET /api/admin/wallet/unfreeze */
export function listUnfreezeRecords(params) {
  return request.get('/admin/wallet/unfreeze', { params })
}

/** GET /api/admin/wallet/audit */
export function listWalletAudit(params) {
  return request.get('/admin/wallet/audit', { params })
}
