import { canRead, canWrite, hasAnyPermission } from '@/utils/permission'

/**
 * 后台菜单配置
 * ready: 页面已实现（含「接口开发中」占位 Tab）
 */
export const MENU_GROUPS = [
  {
    title: '概览',
    items: [
      { path: '/dashboard', title: '仪表盘', icon: 'Odometer', ready: true },
    ],
  },
  {
    title: '财务管理',
    items: [
      { path: '/finance/dashboard', title: '财务中心', icon: 'DataAnalysis', ready: true, permission: 'read' },
      { path: '/finance/recharge-audit', title: '充值审核', icon: 'Money', ready: true, permission: 'read' },
      { path: '/finance/withdraw-audit', title: '提现审核', icon: 'CreditCard', ready: true, permission: 'read' },
      { path: '/finance/manual-adjust', title: '人工加减款', icon: 'Edit', ready: true, permission: 'write' },
      { path: '/finance/transfer', title: '三方转账记录', icon: 'Sort', ready: true, permission: 'read' },
      { path: '/finance/ledger', title: '财务流水总账', icon: 'List', ready: true, permission: 'read' },
      { path: '/finance/daily-report', title: '财务日报', icon: 'Calendar', ready: true, permission: 'read' },
      { path: '/finance/monthly-report', title: '财务月报', icon: 'TrendCharts', ready: true, permission: 'read' },
      { path: '/finance/risk-monitor', title: '风险资金监控', icon: 'Warning', ready: true, permission: 'read' },
    ],
  },
  {
    title: '用户与资金',
    items: [
      { path: '/member', title: '会员管理', icon: 'User', ready: true, permission: 'read' },
      { path: '/wallet', title: '钱包管理', icon: 'Wallet', ready: true, permission: 'read' },
      { path: '/recharge', title: '充值管理', icon: 'Money', ready: true, permission: 'read' },
      { path: '/withdraw', title: '提款管理', icon: 'CreditCard', ready: true, permission: 'read' },
      { path: '/fund-audit', title: '资金审计', icon: 'DataAnalysis', ready: true, permission: 'read' },
    ],
  },
  {
    title: '体育',
    items: [
      { path: '/sports/match', title: '体育赛事管理', icon: 'Trophy', ready: true },
      { path: '/sports/bet', title: '体育投注管理', icon: 'Tickets', ready: true },
    ],
  },
  {
    title: '游戏',
    items: [
      { path: '/casino', title: '真人娱乐场管理', icon: 'VideoCamera', ready: true },
      { path: '/slot', title: '老虎机管理', icon: 'Cherry', ready: true },
      { path: '/lottery', title: '彩票管理', icon: 'Present', ready: true },
    ],
  },
  {
    title: '运营中心',
    items: [
      { path: '/operation/analytics-dashboard', title: '数据驾驶舱', icon: 'Monitor', ready: true, permission: 'read' },
      { path: '/operation/message-center', title: '消息中心', icon: 'Message', ready: true, permission: 'read' },
      { path: '/operation/message-template', title: '消息模板', icon: 'Document', ready: true, permission: 'write' },
      { path: '/operation/message-send', title: '发送消息', icon: 'Promotion', ready: true, permission: 'write' },
      { path: '/operation/message-log', title: '推送日志', icon: 'List', ready: true, permission: 'read' },
    ],
  },
  {
    title: '运营管理',
    items: [
      { path: '/operation/account-change', title: '账变列表', icon: 'List', ready: true, permission: 'read' },
      { path: '/operation/user-action', title: '用户行为日志', icon: 'View', ready: true, permission: 'read' },
      { path: '/operation/third-game', title: '三方游戏报表', icon: 'Grid', ready: true, permission: 'read' },
      { path: '/operation/promotion-reward-stats', title: '推荐奖励统计', icon: 'DataAnalysis', ready: true, permission: 'read' },
      { path: '/operation/promotion-reward-audit', title: '推荐鼓励金审核', icon: 'Present', ready: true, permission: 'read' },
      { path: '/operation/promotion-reward-risk', title: '推荐奖励风控审核', icon: 'Warning', ready: true, permission: 'read' },
      { path: '/operation/agent-commission-config', title: '代理佣金配置', icon: 'Setting', ready: true, permission: 'write' },
      { path: '/operation/agent-commission-audit', title: '佣金审核', icon: 'Coin', ready: true, permission: 'read' },
      { path: '/operation/vip-config', title: 'VIP配置', icon: 'Medal', ready: true, permission: 'write' },
      { path: '/operation/vip-reward-audit', title: 'VIP礼金审核', icon: 'Present', ready: true, permission: 'read' },
      { path: '/operation/vip-risk-audit', title: 'VIP风控审核', icon: 'Warning', ready: true, permission: 'read' },
      { path: '/operation/reward-issue', title: '奖励发放记录', icon: 'Coin', ready: true, permission: 'read' },
      { path: '/agent', title: '代理管理', icon: 'Share', ready: true },
      { path: '/activity', title: '活动管理', icon: 'Star', ready: true },
    ],
  },
  {
    title: '活动配置',
    items: [
      { path: '/operation/promotion-reward-template', title: '推荐鼓励金模板', icon: 'Setting', ready: true, permission: 'write' },
    ],
  },
  {
    title: '风控中心',
    items: [
      { path: '/risk/rules', title: '风险规则', icon: 'Setting', ready: true, permission: 'read' },
      { path: '/risk/market-limit', title: '市场限额', icon: 'Coin', ready: true, permission: 'read' },
      { path: '/risk/user-limit', title: '用户限额', icon: 'User', ready: true, permission: 'read' },
      { path: '/risk/league-limit', title: '联赛限额', icon: 'Trophy', ready: true, permission: 'read' },
      { path: '/risk/match-limit', title: '赛事限额', icon: 'Football', ready: true, permission: 'read' },
      { path: '/risk/odds-limit', title: '盘口限额', icon: 'Grid', ready: true, permission: 'read' },
      { path: '/risk/review', title: '风险审核', icon: 'View', ready: true, permission: 'read' },
      { path: '/risk/report', title: '风险报表', icon: 'DataAnalysis', ready: true, permission: 'read' },
      { path: '/risk/exposure', title: 'Exposure监控', icon: 'Monitor', ready: true, permission: 'read' },
    ],
  },
  {
    title: '系统管理',
    items: [
      { path: '/system/user-role', title: '用户管理', icon: 'User', ready: true, permission: 'system:user:view' },
      { path: '/system/role', title: '角色管理', icon: 'UserFilled', ready: true, permission: 'system:role:view' },
      { path: '/system/permission', title: '权限管理', icon: 'Lock', ready: true, permission: 'system:permission:view' },
      { path: '/system/data-scope', title: '数据权限', icon: 'Filter', ready: true, permission: 'system:datascope:view' },
      { path: '/system/config', title: '系统配置', icon: 'Setting', ready: true },
      { path: '/system/audit-log', title: '日志审计', icon: 'Document', ready: true },
    ],
  },
]

export function buildMenuFromRbac(menus = []) {
  if (!menus?.length) return []
  const groups = []
  for (const m of menus) {
    if (m.children?.length) {
      groups.push({
        title: m.title,
        items: m.children.filter(c => c.path).map(c => ({
          path: c.path,
          title: c.title,
          icon: c.icon || 'Menu',
          ready: true,
          permission: c.permissionCode,
        })),
      })
    } else if (m.path) {
      groups.push({
        title: m.title,
        items: [{ path: m.path, title: m.title, icon: m.icon || 'Menu', ready: true, permission: m.permissionCode }],
      })
    }
  }
  return groups.filter(g => g.items.length > 0)
}

export function filterMenuByRole(role, permissions = []) {
  return MENU_GROUPS.map((group) => ({
    ...group,
    items: group.items.filter((item) => filterMenuItem(item, role, permissions)),
  })).filter((group) => group.items.length > 0)
}

function filterMenuItem(item, role, permissions) {
  if (item.permission === 'read') return canRead(role)
  if (item.permission === 'write') return canWrite(role)
  if (item.permission && permissions?.length) {
    return hasAnyPermission(permissions, [item.permission])
  }
  if (typeof item.permission === 'string' && item.permission.includes(':')) {
    return canRead(role)
  }
  return canRead(role)
}

export function mergeMenus(staticGroups, rbacMenus, role, permissions = []) {
  const dynamic = buildMenuFromRbac(rbacMenus)
  if (dynamic.length) return dynamic
  return filterMenuByRole(role, permissions)
}
