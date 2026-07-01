import { compareBetEventTraces } from './betEventTrace.js'
import { compareBetSnapshots } from './betConsistency.js'
import { createConsistencyLogger, getConsistencyLogBuffer } from './consistencyLog.js'
import { compareOddsSnapshots, compareOddsForMatch } from './oddsConsistency.js'
import { compareLedgerSnapshots, compareWalletSnapshots } from './walletConsistency.js'
import { formatDiffReport } from './diffUtils.js'

/**
 * Cross-platform (Web vs App) snapshot validator.
 */
export class CrossPlatformValidator {
  constructor(options = {}) {
    this.logger = options.logger ?? createConsistencyLogger('crossPlatform')
    this.topN = options.topN ?? 20
    this.toleranceMs = options.toleranceMs ?? 5000
  }

  /**
   * Full snapshot comparison between web and app projections.
   * @param {{ label?: string, web: object, app: object, checks?: string[] }} payload
   */
  validate({ label = 'web-vs-app', web, app, checks = ['wallet', 'ledger', 'bets', 'odds'], orderNo = null }) {
    const results = []
    const startedAt = Date.now()

    if (checks.includes('wallet')) {
      results.push({ ...compareWalletSnapshots(web, app), label: `${label}/wallet` })
    }
    if (checks.includes('ledger')) {
      results.push({ ...compareLedgerSnapshots(web, app, { topN: this.topN }), label: `${label}/ledger` })
    }
    if (checks.includes('bets')) {
      results.push({ ...compareBetSnapshots(web, app, { topN: this.topN }), label: `${label}/bets` })
    }
    if (checks.includes('odds')) {
      results.push({ ...compareOddsSnapshots(web, app), label: `${label}/odds` })
    }
    if (checks.includes('eventTrace')) {
      results.push({
        ...compareBetEventTraces(web?.eventTrace ?? [], app?.eventTrace ?? [], { orderNo }),
        label: `${label}/eventTrace`,
      })
    }

    if (checks.includes('meta')) {
      const webAt = Date.parse(web?.generatedAt ?? '')
      const appAt = Date.parse(app?.generatedAt ?? '')
      if (!Number.isNaN(webAt) && !Number.isNaN(appAt)) {
        const delta = Math.abs(webAt - appAt)
        results.push({
          scope: 'meta',
          label: `${label}/meta`,
          passed: delta <= this.toleranceMs,
          diffs: delta <= this.toleranceMs ? [] : [{
            path: '$.generatedAt',
            left: web.generatedAt,
            right: app.generatedAt,
          }],
          report: delta <= this.toleranceMs
            ? 'Snapshot timestamps within tolerance'
            : formatDiffReport([{ path: '$.generatedAt', left: web.generatedAt, right: app.generatedAt }]),
        })
      }
    }

    const passed = results.every((item) => item.passed)
    const report = {
      label,
      passed,
      durationMs: Date.now() - startedAt,
      checkedAt: new Date().toISOString(),
      results,
      logs: getConsistencyLogBuffer(),
    }

    if (passed) {
      this.logger.info(`${label} PASSED`, { durationMs: report.durationMs })
    } else {
      this.logger.error(`${label} FAILED`, {
        failedScopes: results.filter((r) => !r.passed).map((r) => r.scope),
      })
    }

    return report
  }

  /**
   * Validate store projection vs server snapshot (client drift detection).
   */
  validateClientAgainstServer({ label, clientSnapshot, serverSnapshot, matchId, checks = ['wallet', 'bets', 'odds'] }) {
    const results = []
    if (checks.includes('wallet')) {
      results.push({ ...compareWalletSnapshots(clientSnapshot, serverSnapshot), label: `${label}/wallet` })
    }
    if (checks.includes('bets')) {
      results.push({ ...compareBetSnapshots(clientSnapshot, serverSnapshot, { topN: this.topN }), label: `${label}/bets` })
    }
    if (checks.includes('odds')) {
      if (matchId != null) {
        const key = String(matchId)
        const storeOdds = clientSnapshot?.oddsByMatch?.[key] ?? []
        const serverOdds = serverSnapshot?.oddsByMatch?.[key] ?? []
        results.push({
          ...compareOddsForMatch(storeOdds, serverOdds, key),
          label: `${label}/odds/${key}`,
        })
      } else {
        results.push({
          ...compareOddsSnapshots(clientSnapshot, serverSnapshot),
          label: `${label}/odds`,
        })
      }
    }

    const passed = results.every((item) => item.passed)
    return {
      label,
      passed,
      results,
      checkedAt: new Date().toISOString(),
    }
  }

  assertEqual(web, app, options) {
    const report = this.validate({ web, app, ...options })
    if (!report.passed) {
      const messages = report.results.filter((r) => !r.passed).map((r) => r.report).join('\n\n')
      throw new Error(`Cross-platform validation failed:\n${messages}`)
    }
    return report
  }
}

export function createCrossPlatformValidator(options) {
  return new CrossPlatformValidator(options)
}
