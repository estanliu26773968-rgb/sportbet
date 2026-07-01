import request from '@/utils/request'

/** GET /api/admin/crypto/recharge */
export function listCryptoRecharge(params) {
  return request.get('/admin/crypto/recharge', { params })
}

/** GET /api/admin/crypto/withdraw */
export function listCryptoWithdraw(params) {
  return request.get('/admin/crypto/withdraw', { params })
}

/** POST /api/admin/crypto/resend-callback */
export function resendCryptoCallback(rechargeNo) {
  return request.post('/admin/crypto/resend-callback', null, { params: { rechargeNo } })
}
