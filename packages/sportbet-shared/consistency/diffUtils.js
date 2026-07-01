/**
 * Deep diff + normalization for cross-platform snapshot comparison.
 */

export function normalizeMoney(value) {
  if (value == null || value === '') return null
  const num = Number(value)
  if (Number.isNaN(num)) return String(value)
  return num.toFixed(2)
}

export function normalizeOdds(value) {
  if (value == null || value === '') return null
  const num = Number(value)
  if (Number.isNaN(num)) return String(value)
  return num.toFixed(4)
}

export function stableStringify(value) {
  return JSON.stringify(sortKeys(value))
}

function sortKeys(input) {
  if (Array.isArray(input)) {
    return input.map(sortKeys)
  }
  if (input && typeof input === 'object') {
    return Object.keys(input).sort().reduce((acc, key) => {
      acc[key] = sortKeys(input[key])
      return acc
    }, {})
  }
  return input
}

/**
 * @param {unknown} left
 * @param {unknown} right
 * @param {string} [path]
 * @returns {{ path: string, left: unknown, right: unknown }[]}
 */
export function diffValues(left, right, path = '$') {
  const diffs = []

  if (left === right) {
    return diffs
  }

  if (left == null || right == null) {
    if (left !== right) {
      diffs.push({ path, left, right })
    }
    return diffs
  }

  const leftType = typeof left
  const rightType = typeof right

  if (leftType !== rightType) {
    diffs.push({ path, left, right })
    return diffs
  }

  if (Array.isArray(left) && Array.isArray(right)) {
    if (left.length !== right.length) {
      diffs.push({ path: `${path}.length`, left: left.length, right: right.length })
    }
    const max = Math.max(left.length, right.length)
    for (let i = 0; i < max; i += 1) {
      diffs.push(...diffValues(left[i], right[i], `${path}[${i}]`))
    }
    return diffs
  }

  if (leftType === 'object') {
    const keys = new Set([...Object.keys(left), ...Object.keys(right)])
    for (const key of [...keys].sort()) {
      diffs.push(...diffValues(left[key], right[key], `${path}.${key}`))
    }
    return diffs
  }

  if (left !== right) {
    diffs.push({ path, left, right })
  }
  return diffs
}

/**
 * Compare arrays of entities by id field; order-insensitive.
 */
export function diffById(leftList = [], rightList = [], idKey = 'id', path = '$') {
  const leftMap = new Map(leftList.map((item) => [String(item?.[idKey]), item]))
  const rightMap = new Map(rightList.map((item) => [String(item?.[idKey]), item]))
  const diffs = []

  for (const id of new Set([...leftMap.keys(), ...rightMap.keys()])) {
    if (!leftMap.has(id)) {
      diffs.push({ path: `${path}[${idKey}=${id}]`, left: undefined, right: rightMap.get(id) })
      continue
    }
    if (!rightMap.has(id)) {
      diffs.push({ path: `${path}[${idKey}=${id}]`, left: leftMap.get(id), right: undefined })
      continue
    }
    diffs.push(...diffValues(leftMap.get(id), rightMap.get(id), `${path}[${idKey}=${id}]`))
  }
  return diffs
}

export function formatDiffReport(diffs, { title = 'Diff Report' } = {}) {
  if (!diffs.length) {
    return `${title}: no differences`
  }
  const lines = diffs.map((d) => `- ${d.path}\n    left:  ${JSON.stringify(d.left)}\n    right: ${JSON.stringify(d.right)}`)
  return `${title} (${diffs.length} differences)\n${lines.join('\n')}`
}
