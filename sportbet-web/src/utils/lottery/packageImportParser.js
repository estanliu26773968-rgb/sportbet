/**
 * 包号粘贴导入解析器
 *
 * 提供两套实现：
 * - parsePackageImportCorrect  正确版（保留顺序、标记重复、不丢数据）
 * - parsePackageImportBuggy    错误版（for+splice 经典 bug，用于培训复现）
 */

/** 从文本中提取双色球单注：6红|1蓝 */
const BET_TOKEN_RE = /\d{1,2}(?:,\d{1,2}){5}\|\d{1,2}/g

/**
 * 统一分词：从整段粘贴文本中提取候选号码串（支持换行、空格混排）
 * 注意：不会按红球逗号拆分，避免半注被截断
 */
export function tokenizePasteText(text) {
  if (!text || !String(text).trim()) {
    return []
  }
  const normalized = String(text)
    .replace(/\r\n/g, '\n')
    .replace(/\r/g, '\n')
    .trim()
  const matches = normalized.match(BET_TOKEN_RE) || []
  return matches.map((m) => m.trim()).filter(Boolean)
}

/**
 * 校验并规范化为：01,05,12,18,25,33|08
 */
export function normalizeSsqBetLine(raw) {
  if (!raw || !raw.includes('|')) {
    return { ok: false, error: '格式错误：需为 6个红球|1个蓝球' }
  }
  const parts = raw.split('|')
  if (parts.length !== 2) {
    return { ok: false, error: '格式错误：只能有一个 | 分隔符' }
  }
  const redTokens = parts[0].split(',').map((s) => s.trim()).filter(Boolean)
  if (redTokens.length !== 6) {
    return { ok: false, error: `红球数量应为 6，当前 ${redTokens.length}` }
  }
  const reds = []
  const redSet = new Set()
  for (const token of redTokens) {
    const num = Number.parseInt(token, 10)
    if (Number.isNaN(num) || num < 1 || num > 33) {
      return { ok: false, error: `红球 ${token} 超出 1-33` }
    }
    if (redSet.has(num)) {
      return { ok: false, error: '同一注内红球不能重复' }
    }
    redSet.add(num)
    reds.push(num)
  }
  reds.sort((a, b) => a - b)
  const blue = Number.parseInt(parts[1].trim(), 10)
  if (Number.isNaN(blue) || blue < 1 || blue > 16) {
    return { ok: false, error: '蓝球超出 1-16' }
  }
  const value = `${reds.map((n) => String(n).padStart(2, '0')).join(',')}|${String(blue).padStart(2, '0')}`
  return { ok: true, value, raw: raw.trim() }
}

/**
 * 正确版：遍历原数组，标记重复，不修改遍历集合
 */
export function parsePackageImportCorrect(text) {
  const tokens = tokenizePasteText(text)
  const seen = new Set()
  const items = []
  let duplicateCount = 0

  for (let i = 0; i < tokens.length; i++) {
    const raw = tokens[i]
    const parsed = normalizeSsqBetLine(raw)
    if (!parsed.ok) {
      items.push({
        index: i + 1,
        raw,
        normalized: null,
        valid: false,
        duplicate: false,
        error: parsed.error,
      })
      continue
    }
    const duplicate = seen.has(parsed.value)
    if (duplicate) {
      duplicateCount += 1
    } else {
      seen.add(parsed.value)
    }
    items.push({
      index: i + 1,
      raw,
      normalized: parsed.value,
      valid: true,
      duplicate,
      error: duplicate ? '与前面注重复' : null,
    })
  }

  const uniqueLines = items.filter((item) => item.valid && !item.duplicate).map((item) => item.normalized)
  const validCount = items.filter((item) => item.valid).length

  return {
    mode: 'correct',
    items,
    total: tokens.length,
    validCount,
    uniqueCount: uniqueLines.length,
    duplicateCount,
    invalidCount: items.filter((item) => !item.valid).length,
    uniqueLines,
  }
}

/**
 * 错误版：边遍历边 splice + 边写入结果 —— 复现「重复时丢失后续唯一号码」
 * 仅用于培训/对比，生产环境勿用
 */
export function parsePackageImportBuggy(text) {
  const tokens = tokenizePasteText(text)
  const working = []
  for (const raw of tokens) {
    const parsed = normalizeSsqBetLine(raw)
    if (parsed.ok) {
      working.push(parsed.value)
    }
  }

  const seen = new Set()
  const kept = []
  // 经典 bug：for + splice 删除重复项，且在 else 分支才 push —— 跳过的项永不进入结果
  for (let i = 0; i < working.length; i++) {
    const key = working[i]
    if (seen.has(key)) {
      working.splice(i, 1)
      // 故意不写 i--，下一项被跳过
    } else {
      seen.add(key)
      kept.push(key)
    }
  }

  const correct = parsePackageImportCorrect(text)

  return {
    mode: 'buggy',
    items: correct.items,
    total: correct.total,
    validCount: correct.validCount,
    uniqueCount: kept.length,
    duplicateCount: correct.duplicateCount,
    invalidCount: correct.invalidCount,
    uniqueLines: kept,
    _buggyDropped: correct.uniqueCount - kept.length,
  }
}

/** @param {'correct'|'buggy'} mode */
export function parsePackageImport(text, mode = 'correct') {
  return mode === 'buggy' ? parsePackageImportBuggy(text) : parsePackageImportCorrect(text)
}
