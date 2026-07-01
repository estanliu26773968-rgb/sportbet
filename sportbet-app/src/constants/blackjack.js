export const BJ_ACTIONS = {
  HIT: 'HIT',
  STAND: 'STAND',
  DOUBLE: 'DOUBLE',
}

export const BJ_STATUS = {
  PENDING: 'PENDING',
  PLAYING: 'PLAYING',
  SETTLING: 'SETTLING',
  SETTLED: 'SETTLED',
  CANCELLED: 'CANCELLED',
}

export const BJ_OUTCOME_LABEL = {
  WIN: '赢',
  LOSE: '输',
  PUSH: '平局',
  BLACKJACK: 'Blackjack!',
}

export const SUIT_SYMBOL = {
  H: '♥',
  D: '♦',
  C: '♣',
  S: '♠',
}

export function formatCardCode(code) {
  if (!code) return { rank: '?', suit: '', red: false }
  const suit = code.slice(-1)
  const rank = code.slice(0, -1)
  const displayRank = rank === 'T' ? '10' : rank
  return {
    rank: displayRank,
    suit: SUIT_SYMBOL[suit] || suit,
    red: suit === 'H' || suit === 'D',
  }
}

export function newIdem(prefix) {
  return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`
}
