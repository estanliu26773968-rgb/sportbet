import axios from 'axios'
import request from '@/utils/request'
import { getToken } from '@/utils/storage'

const baseURL = import.meta.env.VITE_API_BASE_URL

/** GET /api/admin/fund-audit/overview */
export function listFundOverview(params) {
  return request.get('/admin/fund-audit/overview', { params })
}

/** GET /api/admin/fund-audit/ledger */
export function listFundAuditLedgers(params) {
  return request.get('/admin/fund-audit/ledger', { params })
}

/** GET /api/admin/fund-audit/trace/{orderNo} */
export function traceFundChain(orderNo) {
  return request.get(`/admin/fund-audit/trace/${encodeURIComponent(orderNo)}`)
}

/** GET /api/admin/fund-audit/reconcile */
export function listFundReconcile(params) {
  return request.get('/admin/fund-audit/reconcile', { params })
}

/** GET /api/admin/fund-audit/export */
export function exportFundAudit(params) {
  return axios.get(`${baseURL}/admin/fund-audit/export`, {
    params,
    responseType: 'blob',
    headers: {
      Authorization: `Bearer ${getToken()}`,
    },
  })
}
