import request from '@/utils/request'

export function placeBets(data) {
  return request.post('/casino/dt/place', data)
}

export function getResult(orderNo) {
  return request.get(`/casino/dt/result/${orderNo}`)
}

export function getHistory(params) {
  return request.get('/casino/dt/history', { params })
}
