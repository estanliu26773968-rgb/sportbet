/** CLASSIC_3X3 payline 行索引（与后端 slot_payline_config 一致） */
export const CLASSIC_3X3_PAYLINES = [
  { index: 1, rows: [1, 1, 1] },
  { index: 2, rows: [0, 0, 0] },
  { index: 3, rows: [2, 2, 2] },
  { index: 4, rows: [0, 1, 2] },
  { index: 5, rows: [2, 1, 0] },
]

export const REEL_SLOT_STATES = {
  IDLE: 'IDLE',
  SPINNING: 'SPINNING',
  STOPPING: 'STOPPING',
  SETTLED: 'SETTLED',
}

export const SYMBOL_META = {
  CHERRY: { label: '樱桃', emoji: '🍒', class: 'sym-cherry' },
  LEMON: { label: '柠檬', emoji: '🍋', class: 'sym-lemon' },
  ORANGE: { label: '橙子', emoji: '🍊', class: 'sym-orange' },
  PLUM: { label: '李子', emoji: '🍇', class: 'sym-plum' },
  BELL: { label: '铃铛', emoji: '🔔', class: 'sym-bell' },
  BAR: { label: 'BAR', emoji: '🎰', class: 'sym-bar' },
  SEVEN: { label: '七', emoji: '7️⃣', class: 'sym-seven' },
  WILD: { label: '百搭', emoji: '⭐', class: 'sym-wild' },
  SCATTER: { label: '分散', emoji: '💎', class: 'sym-scatter' },
}

export const DECOR_SYMBOLS = Object.keys(SYMBOL_META)

export function symbolDisplay(code) {
  return SYMBOL_META[code] || { label: code, emoji: '❓', class: 'sym-unknown' }
}

/** 根据命中 payline 计算高亮单元格 key: `${row}-${col}` */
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
