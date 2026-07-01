export const ACTIVITY_TYPE_LABELS = {
  FIRST_DEPOSIT: '首充活动',
  DAILY_CHECKIN: '每日签到',
  DEPOSIT_CASHBACK: '充值返利',
  TURNOVER_BONUS: '投注返水',
  INVITE_REWARD: '邀请奖励',
}

export const PROMOTION_SECTIONS = [
  { type: 'FIRST_DEPOSIT', title: '首充活动', desc: '首次充值达标赠彩金' },
  { type: 'INVITE_REWARD', title: '邀请奖励', desc: '邀请好友注册充值双方获奖' },
  { type: 'DAILY_CHECKIN', title: '每日签到', desc: '连续签到递增奖励' },
  { type: 'TURNOVER_BONUS', title: '投注返水', desc: '有效投注额按日返利' },
]

export function getActivityTypeLabel(type) {
  return ACTIVITY_TYPE_LABELS[type] || type || '活动'
}
