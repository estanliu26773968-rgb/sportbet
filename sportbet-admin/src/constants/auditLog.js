export const AUDIT_LOG_TYPE = {
  ADMIN_LOGIN: 'ADMIN_LOGIN',
  OPERATION: 'OPERATION',
  FUND: 'FUND',
  AUDIT: 'AUDIT',
}

export const AUDIT_LOG_TYPE_OPTIONS = [
  { label: '管理员登录日志', value: AUDIT_LOG_TYPE.ADMIN_LOGIN },
  { label: '操作日志', value: AUDIT_LOG_TYPE.OPERATION },
  { label: '资金日志', value: AUDIT_LOG_TYPE.FUND },
  { label: '审核日志', value: AUDIT_LOG_TYPE.AUDIT },
]

export const LOGIN_STATUS_OPTIONS = [
  { label: '成功', value: 1 },
  { label: '失败', value: 0 },
]

export const OPERATION_MODULE_OPTIONS = [
  { label: '认证', value: 'AUTH' },
  { label: '会员', value: 'USER' },
  { label: '钱包', value: 'WALLET' },
  { label: '提款', value: 'WITHDRAW' },
  { label: '支付', value: 'PAYMENT' },
  { label: '活动', value: 'ACTIVITY' },
  { label: '系统', value: 'SYSTEM' },
  { label: '代理', value: 'AGENT' },
]

export const AUDIT_RESULT_OPTIONS = [
  { label: '审核通过', value: 'AUDIT_APPROVE' },
  { label: '审核拒绝', value: 'AUDIT_REJECT' },
  { label: '人工调账', value: 'ADJUST' },
  { label: '冻结', value: 'FREEZE' },
  { label: '解冻', value: 'UNFREEZE' },
]

export function createAuditLogQuery() {
  return {
    pageNum: 1,
    pageSize: 20,
    operatorId: '',
    operatorName: '',
    username: '',
    userId: '',
    module: '',
    action: '',
    bizType: '',
    bizOrderNo: '',
    ip: '',
    loginStatus: undefined,
    auditResult: '',
  }
}

export function buildAuditLogParams(query, timeRange) {
  const params = {
    pageNum: query.pageNum,
    pageSize: query.pageSize,
  }
  if (query.operatorId) params.operatorId = Number(query.operatorId)
  if (query.operatorName) params.operatorName = query.operatorName.trim()
  if (query.username) params.username = query.username.trim()
  if (query.userId) params.userId = Number(query.userId)
  if (query.module) params.module = query.module
  if (query.action) params.action = query.action.trim()
  if (query.bizType) params.bizType = query.bizType
  if (query.bizOrderNo) params.bizOrderNo = query.bizOrderNo.trim()
  if (query.ip) params.ip = query.ip.trim()
  if (query.loginStatus !== undefined && query.loginStatus !== null && query.loginStatus !== '') {
    params.loginStatus = query.loginStatus
  }
  if (query.auditResult) params.auditResult = query.auditResult
  if (timeRange?.[0]) params.startTime = timeRange[0]
  if (timeRange?.[1]) params.endTime = timeRange[1]
  return params
}

export function downloadBlob(blob, filename) {
  const url = window.URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  window.URL.revokeObjectURL(url)
}
