export const PROMOTION_REWARD_DISPLAY_STATUS = [
  { value: 'NOT_QUALIFIED', label: '未达标' },
  { value: 'CLAIMABLE', label: '待领取' },
  { value: 'PENDING_REVIEW', label: '审核中' },
  { value: 'ISSUED', label: '已领取' },
  { value: 'EXPIRED', label: '已过期' },
  { value: 'REJECTED', label: '已拒绝' },
]

export const PROMOTION_REWARD_RECORD_STATUS = [
  { value: 'PENDING_REVIEW', label: '审核中' },
  { value: 'APPROVED', label: '待发放' },
  { value: 'REJECTED', label: '已拒绝' },
  { value: 'ISSUED', label: '已发放' },
  { value: 'EXPIRED', label: '已过期' },
]

export const PROMOTION_REWARD_CONFIG_STATUS = [
  { value: 'ENABLED', label: '启用' },
  { value: 'DISABLED', label: '停用' },
]

export const PROMOTION_REWARD_ACTIVITY_STATUS = [
  { value: 'DRAFT', label: '草稿' },
  { value: 'ENABLED', label: '启用' },
  { value: 'DISABLED', label: '停用' },
  { value: 'ENDED', label: '已结束' },
]

export const PROMOTION_REWARD_RISK_STATUS = [
  { value: 'PENDING', label: '待审核' },
  { value: 'APPROVED', label: '已通过' },
  { value: 'REJECTED', label: '已拒绝' },
  { value: 'BLACKLISTED', label: '已拉黑' },
]
