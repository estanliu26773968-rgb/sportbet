import request from '@/utils/request'

export function getMessageStats() {
  return request.get('/admin/message/stats')
}

export function listMessageTemplates() {
  return request.get('/admin/message/template/list')
}

export function saveMessageTemplate(data) {
  return request.post('/admin/message/template/save', data)
}

export function deleteMessageTemplate(id) {
  return request.delete(`/admin/message/template/${id}`)
}

export function sendMessage(data) {
  return request.post('/admin/message/send', data)
}

export function listMessages(params) {
  return request.get('/admin/message/list', { params })
}

export function listMessageLogs(params) {
  return request.get('/admin/message/log/list', { params })
}

export function listBroadcastTasks(params) {
  return request.get('/admin/message/broadcast/list', { params })
}
