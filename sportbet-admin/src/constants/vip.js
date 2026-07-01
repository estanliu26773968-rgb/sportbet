export const VIP_REWARD_TYPES = [
  { value: 'UPGRADE', label: '升级礼金' },
  { value: 'WEEKLY', label: '周礼金' },
  { value: 'MONTHLY', label: '月礼金' },
  { value: 'BIRTHDAY', label: '生日礼金' },
  { value: 'RESCUE', label: '救援金' },
]

export const VIP_REWARD_STATUSES = [
  { value: 'PENDING_CLAIM', label: '待领取' },
  { value: 'CLAIMED', label: '已领取' },
  { value: 'ISSUED', label: '已发放' },
  { value: 'REJECTED', label: '已拒绝' },
]

export const VIP_GROWTH_SOURCES = [
  { value: 'RECHARGE', label: '充值' },
  { value: 'BET', label: '投注' },
  { value: 'VALID_BET', label: '有效投注' },
  { value: 'ACTIVITY', label: '活动奖励' },
]

export const VIP_RISK_TYPES = [
  { value: 'SAME_IP', label: '同IP关联' },
  { value: 'SAME_DEVICE', label: '同设备关联' },
  { value: 'ARBITRAGE', label: '套利账号' },
  { value: 'ABNORMAL_BET', label: '异常投注' },
]
