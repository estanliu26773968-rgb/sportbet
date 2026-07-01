import request from '@/utils/request'

/** GET /api/admin/system/payment-channel */
export function listPaymentChannels() {
  return request.get('/admin/system/payment-channel')
}

/** POST /api/admin/system/payment-channel/save */
export function savePaymentChannel(data) {
  return request.post('/admin/system/payment-channel/save', data)
}

/** GET /api/admin/system/config/{configKey} */
export function getSystemConfig(configKey) {
  return request.get(`/admin/system/config/${configKey}`)
}

/** POST /api/admin/system/config */
export function saveSystemConfig(data) {
  return request.post('/admin/system/config', data)
}
