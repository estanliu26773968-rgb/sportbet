const entries = []

export function createConsistencyLogger(scope = 'consistency') {
  return {
    info(message, meta) {
      const row = { level: 'info', scope, message, meta, at: new Date().toISOString() }
      entries.push(row)
      console.info(`[${scope}] ${message}`, meta ?? '')
    },
    warn(message, meta) {
      const row = { level: 'warn', scope, message, meta, at: new Date().toISOString() }
      entries.push(row)
      console.warn(`[${scope}] ${message}`, meta ?? '')
    },
    error(message, meta) {
      const row = { level: 'error', scope, message, meta, at: new Date().toISOString() }
      entries.push(row)
      console.error(`[${scope}] ${message}`, meta ?? '')
    },
    section(title) {
      this.info(`--- ${title} ---`)
    },
    dump() {
      return [...entries]
    },
    clear() {
      entries.length = 0
    },
  }
}

export function getConsistencyLogBuffer() {
  return [...entries]
}

export function clearConsistencyLogBuffer() {
  entries.length = 0
}
