import request from '@/utils/request'

export function getOdds() {
  return request.get('/baccarat/odds')
}

export function listTables(params) {
  return request.get('/baccarat/tables', { params })
}

export function getRound(tableId) {
  return request.get(`/baccarat/round/${tableId}`)
}

export function getRoadmap(tableId) {
  return request.get(`/baccarat/roadmap/${tableId}`)
}

export function placeBet(data) {
  return request.post('/baccarat/bet', data)
}

export function listOrders(params) {
  return request.get('/baccarat/orders', { params })
}

export function getOrderDetail(orderNo) {
  return request.get(`/baccarat/orders/${orderNo}`)
}
