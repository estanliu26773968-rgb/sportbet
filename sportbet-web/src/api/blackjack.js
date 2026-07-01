import request from '@/utils/request'

export function startGame(data) {
  return request.post('/casino/bj/start', data)
}

export function action(data) {
  return request.post('/casino/bj/action', data)
}

export function getResult(orderNo) {
  return request.get(`/casino/bj/result/${orderNo}`)
}
