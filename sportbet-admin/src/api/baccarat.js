import request from '@/utils/request'

export function listTables(params) {
  return request.get('/admin/baccarat/tables', { params })
}

export function createTable(data) {
  return request.post('/admin/baccarat/tables', data)
}

export function updateTable(id, data) {
  return request.put(`/admin/baccarat/tables/${id}`, data)
}

export function closeTable(id) {
  return request.delete(`/admin/baccarat/tables/${id}`)
}

export function listRounds(params) {
  return request.get('/admin/baccarat/rounds', { params })
}

export function listOrders(params) {
  return request.get('/admin/baccarat/orders', { params })
}

export function listStatistics(params) {
  return request.get('/admin/baccarat/statistics', { params })
}

export function evaluateRisk(data) {
  return request.post('/admin/baccarat/risk/evaluate', data)
}
