import axios from 'axios'
import request from '@/utils/request'
import { getToken } from '@/utils/storage'

const baseURL = import.meta.env.VITE_API_BASE_URL

/** GET /api/admin/audit/admin-login */
export function listAdminLoginLogs(params) {
  return request.get('/admin/audit/admin-login', { params })
}

/** GET /api/admin/audit/operation */
export function listOperationLogs(params) {
  return request.get('/admin/audit/operation', { params })
}

/** GET /api/admin/audit/fund */
export function listFundLogs(params) {
  return request.get('/admin/audit/fund', { params })
}

/** GET /api/admin/audit/audit-record */
export function listAuditRecords(params) {
  return request.get('/admin/audit/audit-record', { params })
}

/** GET /api/admin/audit/export */
export function exportAuditLogs(params) {
  return axios.get(`${baseURL}/admin/audit/export`, {
    params,
    responseType: 'blob',
    headers: {
      Authorization: `Bearer ${getToken()}`,
    },
  })
}
