/** 与后端 KycStatus 枚举一致 */
const KYC_LABELS = {
  0: '未认证',
  1: '审核中',
  2: '已通过',
  3: '已拒绝',
}

/** 与后端 UserRole 枚举一致 */
const ROLE_LABELS = {
  USER: '普通用户',
  AGENT_LEVEL_1: '一级代理',
  AGENT_LEVEL_2: '二级代理',
  OPERATOR: '运营人员',
  ADMIN: '系统管理员',
}

export function getKycLabel(status) {
  if (status === null || status === undefined) {
    return '—'
  }
  return KYC_LABELS[status] ?? String(status)
}

export function getKycTagType(status) {
  if (status === 2) return 'success'
  if (status === 1) return 'warning'
  if (status === 3) return 'danger'
  return 'info'
}

export function getRoleLabel(role) {
  if (!role) return '—'
  return ROLE_LABELS[role] ?? role
}

export function getBindLabel(value) {
  return value ? '已绑定' : '未绑定'
}
