import request from '@sportbet/shared/utils/request.js'

/** GET /api/casino/table/list */
export function listTables() {
  return request.get('/casino/table/list')
}
