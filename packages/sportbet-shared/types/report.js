/** @typedef {'SPORTS'|'LOTTERY'|'LIVE'|'SLOT'|'CHESS'|'FISHING'} ProductType */
/** @typedef {'LIVE'|'SLOT'|'CHESS'|'FISHING'|'LOTTERY'} GameCategory */
/** @typedef {'EVOLUTION'|'PRAGMATIC'|'PG'|'JDB'|'CQ9'|'AG'|'BBIN'} GamePlatform */

/** @typedef {'today'|'yesterday'|'week'|'month'|'lastMonth'|'custom'} ReportDatePreset */

export const REPORT_TABS = [
  { key: 'rebate', label: '返水报表' },
  { key: 'activeMembers', label: '活跃会员报表' },
  { key: 'thirdParty', label: '第三方游戏报表' },
]

export const DATE_PRESETS = [
  { key: 'today', label: '今日' },
  { key: 'yesterday', label: '昨日' },
  { key: 'week', label: '本周' },
  { key: 'month', label: '本月' },
  { key: 'lastMonth', label: '上月' },
  { key: 'custom', label: '自定义' },
]

export const PRODUCT_TYPE_OPTIONS = [
  { value: '', label: '全部产品' },
  { value: 'SPORTS', label: '体育' },
  { value: 'LOTTERY', label: '彩票' },
  { value: 'LIVE', label: '真人' },
  { value: 'SLOT', label: '电子' },
  { value: 'CHESS', label: '棋牌' },
  { value: 'FISHING', label: '捕鱼' },
]

export const GAME_CATEGORY_OPTIONS = [
  { value: '', label: '全部分类' },
  { value: 'LIVE', label: '真人' },
  { value: 'SLOT', label: '电子' },
  { value: 'CHESS', label: '棋牌' },
  { value: 'FISHING', label: '捕鱼' },
  { value: 'LOTTERY', label: '彩票' },
]

export const GAME_PLATFORM_OPTIONS = [
  { value: '', label: '全部平台' },
  { value: 'EVOLUTION', label: 'Evolution' },
  { value: 'PRAGMATIC', label: 'Pragmatic Play' },
  { value: 'PG', label: 'PG' },
  { value: 'JDB', label: 'JDB' },
  { value: 'CQ9', label: 'CQ9' },
  { value: 'AG', label: 'AG' },
  { value: 'BBIN', label: 'BBIN' },
]

/**
 * @param {ReportDatePreset} preset
 * @param {{ start?: string, end?: string }} custom
 * @returns {{ startTime?: string, endTime?: string }}
 */
export function resolveDateRange(preset, custom = {}) {
  const now = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  const fmt = (d, endOfDay = false) => {
    const y = d.getFullYear()
    const m = pad(d.getMonth() + 1)
    const day = pad(d.getDate())
    return endOfDay ? `${y}-${m}-${day} 23:59:59` : `${y}-${m}-${day} 00:00:00`
  }
  const startOfWeek = () => {
    const d = new Date(now)
    const day = d.getDay() || 7
    d.setDate(d.getDate() - day + 1)
    return d
  }
  const startOfMonth = () => new Date(now.getFullYear(), now.getMonth(), 1)
  const startOfLastMonth = () => new Date(now.getFullYear(), now.getMonth() - 1, 1)
  const endOfLastMonth = () => new Date(now.getFullYear(), now.getMonth(), 0)

  switch (preset) {
    case 'today':
      return { startTime: fmt(now), endTime: fmt(now, true) }
    case 'yesterday': {
      const y = new Date(now)
      y.setDate(y.getDate() - 1)
      return { startTime: fmt(y), endTime: fmt(y, true) }
    }
    case 'week':
      return { startTime: fmt(startOfWeek()), endTime: fmt(now, true) }
    case 'month':
      return { startTime: fmt(startOfMonth()), endTime: fmt(now, true) }
    case 'lastMonth':
      return { startTime: fmt(startOfLastMonth()), endTime: fmt(endOfLastMonth(), true) }
    case 'custom':
      return {
        startTime: custom.start ? `${custom.start} 00:00:00` : undefined,
        endTime: custom.end ? `${custom.end} 23:59:59` : undefined,
      }
    default:
      return {}
  }
}

/**
 * @template T,S
 * @typedef {object} ReportPageData
 * @property {number} total
 * @property {T[]} records
 * @property {S} summary
 */
