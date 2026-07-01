import request from '@/utils/request'

export function placeBets(data) {
  return request.post('/casino/rl/place', data)
}

export function getResult(orderNo) {
  return request.get(`/casino/rl/result/${orderNo}`)
}
