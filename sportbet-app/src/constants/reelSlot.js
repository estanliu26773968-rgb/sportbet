export const CLASSIC_3X3_PAYLINES = [
  { index: 1, rows: [1, 1, 1] },
  { index: 2, rows: [0, 0, 0] },
  { index: 3, rows: [2, 2, 2] },
  { index: 4, rows: [0, 1, 2] },
  { index: 5, rows: [2, 1, 0] },
]

export const SYMBOL_META = {
  CHERRY: { label: '樱桃', emoji: '🍒' },
  LEMON: { label: '柠檬', emoji: '🍋' },
  ORANGE: { label: '橙子', emoji: '🍊' },
  PLUM: { label: '李子', emoji: '🍇' },
  BELL: { label: '铃铛', emoji: '🔔' },
  BAR: { label: 'BAR', emoji: '🎰' },
  SEVEN: { label: '七', emoji: '7️⃣' },
  WILD: { label: '百搭', emoji: '⭐' },
  SCATTER: { label: '分散', emoji: '💎' },
}

export const DECOR_SYMBOLS = Object.keys(SYMBOL_META)

export function symbolDisplay(code) {
  return SYMBOL_META[code] || { label: code, emoji: '❓' }
}

export function buildHighlightCells(paylineHits = []) {
  const cells = new Set()
  for (const hit of paylineHits) {
    if (!hit || hit.paylineIndex == null || hit.paylineIndex < 0) continue
    const line = CLASSIC_3X3_PAYLINES.find((p) => p.index === hit.paylineIndex)
    if (!line) continue
    line.rows.forEach((row, col) => cells.add(`${row}-${col}`))
  }
  return cells
}
