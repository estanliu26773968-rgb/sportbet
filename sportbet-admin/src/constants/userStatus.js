/** 与后端 UserStatus 枚举一致 */
export const USER_STATUS_OPTIONS = [
  { value: 0, label: '禁用' },
  { value: 1, label: '正常' },
  { value: 2, label: '冻结' },
]

export const USER_STATUS_MAP = Object.fromEntries(
  USER_STATUS_OPTIONS.map((item) => [item.value, item.label]),
)

export function getUserStatusLabel(status) {
  if (status === null || status === undefined) {
    return '—'
  }
  return USER_STATUS_MAP[status] ?? String(status)
}

export function getUserStatusTagType(status) {
  if (status === 1) return 'success'
  if (status === 2) return 'warning'
  if (status === 0) return 'danger'
  return 'info'
}

/** 与后端 KycStatus 枚举一致 */
export const KYC_STATUS_MAP = {
  0: '未认证',
  1: '审核中',
  2: '已通过',
  3: '已拒绝',
}

export function getKycLabel(status) {
  if (status === null || status === undefined) {
    return '—'
  }
  return KYC_STATUS_MAP[status] ?? String(status)
}

export function getKycTagType(status) {
  if (status === 2) return 'success'
  if (status === 1) return 'warning'
  if (status === 3) return 'danger'
  return 'info'
}
