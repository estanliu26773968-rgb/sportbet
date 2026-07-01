export const RL_BET_ZONES = [
  { type: 'RED', label: '红', group: 'color', odds: '1:1' },
  { type: 'BLACK', label: '黑', group: 'color', odds: '1:1' },
  { type: 'ODD', label: '单', group: 'parity', odds: '1:1' },
  { type: 'EVEN', label: '双', group: 'parity', odds: '1:1' },
  { type: 'DOZEN_1', label: '第一打 1-12', group: 'dozen', odds: '1:2' },
  { type: 'DOZEN_2', label: '第二打 13-24', group: 'dozen', odds: '1:2' },
  { type: 'DOZEN_3', label: '第三打 25-36', group: 'dozen', odds: '1:2' },
  { type: 'STRAIGHT', label: '单号', group: 'straight', odds: '1:35', needsNumber: true },
]

export const RL_COLOR_LABEL = {
  RED: '红',
  BLACK: '黑',
  GREEN: '绿',
}

export const RL_PARITY_LABEL = {
  ODD: '单',
  EVEN: '双',
  NONE: '—',
}

export const RL_DOZEN_LABEL = {
  DOZEN_1: '第一打',
  DOZEN_2: '第二打',
  DOZEN_3: '第三打',
  NONE: '—',
}

export const EUROPEAN_WHEEL_ORDER = [
  0, 32, 15, 19, 4, 21, 2, 25, 17, 34, 6, 27, 13, 36, 11, 30, 8, 23, 10, 5, 24, 16, 33, 1,
  20, 14, 31, 9, 22, 18, 29, 7, 28, 12, 35, 3, 26,
]

export const RED_NUMBERS = new Set([
  1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36,
])

export function betZoneLabel(type) {
  return RL_BET_ZONES.find((z) => z.type === type)?.label || type
}

export function newIdem(prefix) {
  return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`
}
