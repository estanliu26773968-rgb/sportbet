import request from '../utils/request.js'

/**
 * GET /api/casino/table/list
 */
export function listTables() {
  return request.get('/casino/table/list')
}

/**
 * GET /api/casino/session/{tableId}
 * @param {number|string} tableId
 */
export function getSession(tableId) {
  return request.get(`/casino/session/${tableId}`)
}

/**
 * GET /api/casino/order/list
 * @param {{ pageNum?: number, pageSize?: number, status?: number, tableId?: number }} params
 */
export function listOrders(params) {
  return request.get('/casino/order/list', { params })
}

/**
 * GET /api/casino/order/detail/{orderNo}
 * @param {string} orderNo
 */
export function getOrderDetail(orderNo) {
  return request.get(`/casino/order/detail/${orderNo}`)
}
