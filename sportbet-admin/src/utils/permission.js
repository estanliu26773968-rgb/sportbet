/** 与后端 AdminRole / user_profile.role 一致（当前已实现） */
export const ADMIN_ROLES = ['SUPER_ADMIN', 'ADMIN', 'OPERATOR', 'AUDITOR', 'FINANCE', 'RISK', 'CUSTOMER_SERVICE']

/** PRD 规划角色（后端尚未全部实现，预留） */
export const PLANNED_ROLES = ['FINANCE', 'RISK_CONTROL', 'AGENT_MANAGER']

export const ROLE_LABELS = {
  ADMIN: '系统管理员',
  OPERATOR: '运营人员',
  AUDITOR: '审计人员',
  FINANCE: '财务人员',
  RISK_CONTROL: '风控人员',
  AGENT_MANAGER: '代理经理',
}

export function isAdminRole(role) {
  if (!role) {
    return false
  }
  return ADMIN_ROLES.includes(role.toUpperCase())
}

export function canRead(role) {
  return isAdminRole(role)
}

export function canWrite(role) {
  const r = role?.toUpperCase()
  return r === 'ADMIN' || r === 'OPERATOR'
}

export function canIssueReward(role) {
  const r = role?.toUpperCase()
  return r === 'ADMIN' || r === 'OPERATOR' || r === 'FINANCE'
}

export function canFinanceAudit(role) {
  const r = role?.toUpperCase()
  return r === 'ADMIN' || r === 'SUPER_ADMIN' || r === 'OPERATOR' || r === 'FINANCE'
}

export function canFinancePayout(role) {
  const r = role?.toUpperCase()
  return r === 'ADMIN' || r === 'FINANCE'
}

export function canFinanceApprove(role) {
  const r = role?.toUpperCase()
  return r === 'ADMIN' || r === 'FINANCE'
}

export function canRisk(role) {
  return canWrite(role)
}

export function canAdminOnly(role) {
  const r = role?.toUpperCase()
  return r === 'ADMIN' || r === 'SUPER_ADMIN'
}

export function hasPermission(permissions, code) {
  if (!code) return true
  if (!permissions?.length) return true
  return permissions.includes(code)
}

export function hasAnyPermission(permissions, codes = []) {
  if (!permissions?.length) return true
  return codes.some((c) => permissions.includes(c))
}

export function getRoleLabel(role) {
  if (!role) {
    return '—'
  }
  return ROLE_LABELS[role.toUpperCase()] ?? role
}
