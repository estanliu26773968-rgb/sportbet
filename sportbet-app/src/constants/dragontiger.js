export const DT_MAIN_BETS = [
  { type: 'DRAGON', label: '龙', odds: '1:1', color: 'dragon' },
  { type: 'TIGER', label: '虎', odds: '1:1', color: 'tiger' },
  { type: 'TIE', label: '和', odds: '8:1', color: 'tie' },
]

export const DT_SIDE_BETS = [
  { type: 'DRAGON_ODD', label: '龙单', odds: '1:1' },
  { type: 'DRAGON_EVEN', label: '龙双', odds: '1:1' },
  { type: 'TIGER_ODD', label: '虎单', odds: '1:1' },
  { type: 'TIGER_EVEN', label: '虎双', odds: '1:1' },
  { type: 'RED', label: '龙红', odds: '1:1' },
  { type: 'BLACK', label: '龙黑', odds: '1:1' },
]

export const DT_WINNER_LABEL = {
  DRAGON: '龙赢',
  TIGER: '虎赢',
  TIE: '和局',
}

const SUIT_SYMBOL = { S: '♠', H: '♥', D: '♦', C: '♣' }

export function formatCardCode(code) {
  if (!code || code.length !== 2) return code || '—'
  const rank = code.charAt(0) === 'T' ? '10' : code.charAt(0)
  const suit = code.charAt(1)
  return `${rank}${SUIT_SYMBOL[suit] || suit}`
}

export function isRedCard(code) {
  if (!code || code.length !== 2) return false
  const suit = code.charAt(1)
  return suit === 'H' || suit === 'D'
}

export function betLabel(type) {
  const all = [...DT_MAIN_BETS, ...DT_SIDE_BETS]
  return all.find((z) => z.type === type)?.label || type
}

export function newIdem(prefix) {
  return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`
}
