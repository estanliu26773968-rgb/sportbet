/** @typedef {'LOTTERY'|'SPORTS'|'LIVE'|'SLOT'|'FISHING'|'CHESS'|'ESPORTS'|'PROMO'} LobbyCategoryCode */

export const LOBBY_CATEGORY_ICONS = {
  LOTTERY: '🎱',
  SPORTS: '⚽',
  LIVE: '🎴',
  SLOT: '🎰',
  FISHING: '🐟',
  CHESS: '♟️',
  ESPORTS: '🎮',
  PROMO: '🎁',
}

export const QUICK_ENTRY_ITEMS = [
  { key: 'wallet', label: '钱包', icon: '👛', route: '/pages/wallet/index' },
  { key: 'recharge', label: '充值', icon: '💰', route: '/pages/wallet/deposit' },
  { key: 'withdraw', label: '提现', icon: '🏧', route: '/pages/wallet/withdraw' },
  { key: 'orders', label: '注单', icon: '📋', route: '/pages/orders/index' },
  { key: 'promo', label: '优惠', icon: '🎁', route: '/pages/promotion/index' },
  { key: 'vip', label: 'VIP', icon: '👑', route: '/pages/profile/vip/index' },
]

export const PROFILE_MENU_ITEMS = [
  { key: 'vip', label: 'VIP中心', route: '/pages/profile/vip/index' },
  { key: 'profile', label: '用户资料', route: '/pages/profile/index' },
  { key: 'kyc', label: '实名认证', soon: true },
  { key: 'bank', label: '银行卡管理', soon: true },
  { key: 'password', label: '修改密码', soon: true },
  { key: 'devices', label: '登录设备', soon: true },
  { key: 'messages', label: '消息中心', route: '/pages/profile/messages/index' },
  { key: 'service', label: '在线客服', soon: true },
  { key: 'about', label: '关于我们', soon: true },
]

export const PROMOTION_REPORT_MENUS = [
  { key: 'team', label: '团队报表', route: '/pages/promotion/team/index' },
  { key: 'reward', label: '推荐鼓励金', route: '/pages/promotion/reward/index' },
  { key: 'personal', label: '个人报表', route: '/pages/profile/report/index' },
  { key: 'commission', label: '佣金报表', route: '/pages/profile/report/index?tab=commission' },
  { key: 'active', label: '活跃会员报表', route: '/pages/profile/report/index?tab=activeMembers' },
  { key: 'rebate', label: '返水报表', route: '/pages/profile/report/index?tab=rebate' },
]
