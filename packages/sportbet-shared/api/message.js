import request from '../utils/request.js'

/** GET /api/message/inbox */
export function getInbox(params) {
  return request.get('/message/inbox', { params })
}

/** GET /api/message/unread-count */
export function getUnreadCount() {
  return request.get('/message/unread-count')
}

/** GET /api/message/:statusId */
export function getMessageDetail(statusId) {
  return request.get(`/message/${statusId}`)
}

/** POST /api/message/:statusId/read */
export function markMessageRead(statusId) {
  return request.post(`/message/${statusId}/read`)
}

/** POST /api/message/read-all */
export function markAllRead(messageType) {
  return request.post('/message/read-all', null, { params: { messageType } })
}

/** POST /api/message/:statusId/delete */
export function deleteMessage(statusId) {
  return request.post(`/message/${statusId}/delete`)
}
