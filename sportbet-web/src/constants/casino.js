export const CASINO_GAME_TYPES = {
  BACCARAT: '百家乐',
  DRAGON_TIGER: '龙虎斗',
  SIC_BO: '骰宝',
  ROULETTE: '轮盘',
  BLACKJACK: '二十一点',
}

export const LIVE_GAME_FILTERS = [
  { code: 'BACCARAT', label: '百家乐' },
  { code: 'DRAGON_TIGER', label: '龙虎斗' },
  { code: 'SIC_BO', label: '骰宝' },
  { code: 'ROULETTE', label: '轮盘' },
  { code: 'BLACKJACK', label: '二十一点' },
]

export const ROULETTE_VARIANTS = [
  { code: 'EUROPEAN', label: '欧洲轮盘', match: (table) => /euro|欧洲|eur/i.test(table.tableName || table.tableCode || '') },
  { code: 'AMERICAN', label: '美式轮盘', match: (table) => /amer|美国|usa|double/i.test(table.tableName || table.tableCode || '') },
]

export const SLOT_PROVIDERS = [
  { code: 'PG_SOFT', label: 'PG Soft' },
  { code: 'PRAGMATIC', label: 'Pragmatic' },
  { code: 'JDB', label: 'JDB' },
  { code: 'CQ9', label: 'CQ9' },
]

export const CASINO_SUB_NAV = [
  { label: '老虎机', path: '/casino/slots', icon: '🎰' },
  { label: '经典3×3', path: '/casino/slots/classic', icon: '🎲' },
  { label: '真人娱乐场', path: '/casino/live', icon: '🃏' },
  { label: '百家乐', path: '/casino/baccarat', icon: '♠' },
  { label: '21点', path: '/casino/blackjack', icon: '♦' },
  { label: '轮盘', path: '/casino/roulette', icon: '◎' },
  { label: '龙虎', path: '/casino/dragontiger', icon: '🐉' },
  { label: '新游戏', path: '/casino/new', icon: '✦' },
  { label: '促销活动', path: '/promotions', icon: '🎁' },
  { label: 'VIP俱乐部', path: '/vip', icon: '★' },
]

export function getGameTypeLabel(code) {
  return CASINO_GAME_TYPES[code] || code || '真人'
}

/** 已实现完整玩法的桌台 → Vue Router 对局页 */
export function getPlayRoute(table) {
  if (!table?.tableId) return null
  const routes = {
    BACCARAT: { name: 'BaccaratPlay', params: { tableId: table.tableId } },
    BLACKJACK: { name: 'BlackjackPlay', params: { tableId: table.tableId } },
    ROULETTE: { name: 'RoulettePlay', params: { tableId: table.tableId } },
    DRAGON_TIGER: { name: 'DragonTigerPlay', params: { tableId: table.tableId } },
  }
  return routes[table.gameType] || null
}

export function getLobbyPath(gameType) {
  const paths = {
    BACCARAT: '/casino/baccarat',
    BLACKJACK: '/casino/blackjack',
    ROULETTE: '/casino/roulette',
    DRAGON_TIGER: '/casino/dragontiger',
  }
  return paths[gameType] || '/casino/live'
}

export function getProviderLabel(code) {
  return SLOT_PROVIDERS.find((item) => item.code === code)?.label || code || '—'
}
