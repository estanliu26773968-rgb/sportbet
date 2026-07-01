export const ACCOUNT_CHANGE_TYPES = [
  { value: 'RECHARGE', label: '充值' },
  { value: 'WITHDRAW', label: '提现' },
  { value: 'MANUAL_IN', label: '人工加款' },
  { value: 'MANUAL_OUT', label: '人工扣款' },
  { value: 'SPORT_BET', label: '体育投注' },
  { value: 'SPORT_PAYOUT', label: '体育派奖' },
  { value: 'LOTTERY_BET', label: '彩票投注' },
  { value: 'LOTTERY_PAYOUT', label: '彩票派奖' },
  { value: 'ACTIVITY_REWARD', label: '活动奖励' },
  { value: 'REBATE', label: '返水发放' },
  { value: 'COMMISSION', label: '佣金发放' },
  { value: 'REFERRAL_REWARD', label: '推荐奖励' },
  { value: 'CHECKIN_REWARD', label: '签到奖励' },
  { value: 'TASK_REWARD', label: '任务奖励' },
  { value: 'THIRD_IN', label: '三方转入' },
  { value: 'THIRD_OUT', label: '三方转出' },
  { value: 'THIRD_PAYOUT', label: '三方派奖' },
  { value: 'SYSTEM_ADJUST', label: '系统调整' },
]

export const ACCOUNT_CHANGE_STATUS = [
  { value: 'SUCCESS', label: '成功' },
  { value: 'PENDING', label: '处理中' },
  { value: 'FAILED', label: '失败' },
  { value: 'CANCELLED', label: '已取消' },
]

export const USER_ACTION_TYPES = [
  { value: 'LOGIN', label: '登录' },
  { value: 'LOGOUT', label: '退出' },
  { value: 'RECHARGE_APPLY', label: '充值申请' },
  { value: 'WITHDRAW_APPLY', label: '提现申请' },
  { value: 'BET', label: '投注' },
  { value: 'CLAIM_REWARD', label: '领取奖励' },
  { value: 'TRANSFER', label: '转账' },
  { value: 'CHANGE_PASSWORD', label: '修改密码' },
  { value: 'BIND_BANK', label: '绑定银行卡' },
  { value: 'KYC', label: '实名认证' },
]

export const THIRD_GAME_PLATFORMS = [
  { value: 'PP', label: 'PP电子' },
  { value: 'PG', label: 'PG电子' },
  { value: 'CQ9', label: 'CQ9电子' },
  { value: 'JDB', label: 'JDB电子' },
  { value: 'AG', label: 'AG真人' },
  { value: 'BBIN', label: 'BBIN真人' },
  { value: 'EVO', label: 'Evolution真人' },
  { value: 'DG', label: 'DG真人' },
  { value: 'WM', label: 'WM真人' },
  { value: 'FISHING', label: '捕鱼游戏' },
  { value: 'CHESS', label: '棋牌游戏' },
]

export const REFERRAL_REWARD_STATUS = [
  { value: 'PENDING_STAT', label: '待统计' },
  { value: 'PENDING_AUDIT', label: '待审核' },
  { value: 'PENDING_ISSUE', label: '待发放' },
  { value: 'ISSUED', label: '已发放' },
  { value: 'CANCELLED', label: '已取消' },
]

export const REWARD_ISSUE_TYPES = [
  { value: 'REFERRAL', label: '推荐奖励' },
  { value: 'PROMOTION_REWARD', label: '推荐鼓励金' },
  { value: 'ACTIVITY', label: '活动奖励' },
  { value: 'REBATE', label: '返水奖励' },
  { value: 'CHECKIN', label: '签到奖励' },
  { value: 'COMMISSION', label: '佣金奖励' },
]
