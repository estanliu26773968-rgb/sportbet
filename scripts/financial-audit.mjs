#!/usr/bin/env node
/**
 * SportBet Go-Live 财务验收工具
 * 四位一体：资金一致性 + MQ一致性 + Outbox一致性 + 钱包对账
 *
 * Usage: node scripts/financial-audit.mjs
 * Output: docs/reconciliation_report.json
 */
import { writeFileSync, mkdirSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'
import { spawnSync } from 'node:child_process'

const __dirname = dirname(fileURLToPath(import.meta.url))
const ROOT = resolve(__dirname, '..')

const CFG = {
  mysql: {
    host: process.env.MYSQL_HOST || '127.0.0.1',
    port: Number(process.env.MYSQL_PORT || 3308),
    user: process.env.MYSQL_USER || 'sportbet',
    password: process.env.MYSQL_PASSWORD || 'sportbet123',
    database: process.env.MYSQL_DATABASE || 'sportbet',
  },
  apiBase: (process.env.API_BASE_URL || 'http://localhost:8080').replace(/\/$/, ''),
  outboxMaxAgeSec: Number(process.env.OUTBOX_MAX_AGE_SEC || 60),
  betPendingMaxSec: Number(process.env.BET_PENDING_MAX_SEC || 15),
  outboxBacklogThreshold: Number(process.env.OUTBOX_BACKLOG_THRESHOLD || 1000),
}

/** @type {object[]} */
const findings = []
/** @type {object[]} */
const userRecon = []

function mysqlQuery(sql) {
  const args = [
    '-h', CFG.mysql.host,
    '-P', String(CFG.mysql.port),
    '-u', CFG.mysql.user,
    `-p${CFG.mysql.password}`,
    CFG.mysql.database,
    '-N', '-B', '-e', sql,
  ]
  const r = spawnSync('mysql', args, { encoding: 'utf8', timeout: 60000 })
  if (r.error || r.status !== 0) {
    return { error: r.stderr || r.error?.message || 'mysql failed', rows: [] }
  }
  const lines = (r.stdout || '').trim().split('\n').filter(Boolean)
  if (lines.length === 0) return { rows: [] }
  return { rows: lines.map((line) => line.split('\t')) }
}

function addFinding(checkId, severity, status, detail, data = {}) {
  findings.push({ checkId, severity, status, detail, ...data, at: new Date().toISOString() })
}

function runCheck(id, severity, ok, detail, extra = {}) {
  addFinding(id, severity, ok ? 'OK' : 'MISMATCH', detail, extra)
  return ok
}

async function checkOutbox() {
  const pending = mysqlQuery("SELECT COUNT(1) FROM event_outbox WHERE status='PENDING'")
  const failed = mysqlQuery("SELECT COUNT(1) FROM event_outbox WHERE status='FAILED'")
  const stale = mysqlQuery(`SELECT COUNT(1) FROM event_outbox WHERE status='PENDING' AND create_time < DATE_SUB(NOW(), INTERVAL ${CFG.outboxMaxAgeSec} SECOND)`)
  const backlog = mysqlQuery("SELECT COUNT(1) FROM event_outbox WHERE status='PENDING'")

  const p = Number(pending.rows[0]?.[0] || 0)
  const f = Number(failed.rows[0]?.[0] || 0)
  const s = Number(stale.rows[0]?.[0] || 0)
  const b = Number(backlog.rows[0]?.[0] || 0)

  runCheck('OUTBOX_PENDING_ZERO', 'HIGH', p === 0, `pending=${p}`)
  runCheck('OUTBOX_FAILED_ZERO', 'CRITICAL', f === 0, `failed=${f}`)
  runCheck('OUTBOX_STALE_60S', 'CRITICAL', s === 0, `stale>${CFG.outboxMaxAgeSec}s count=${s}`)
  runCheck('OUTBOX_BACKLOG', 'HIGH', b < CFG.outboxBacklogThreshold, `backlog=${b} threshold=${CFG.outboxBacklogThreshold}`)
  return f === 0 && s === 0
}

async function checkMqIdempotency() {
  const dupLedger = mysqlQuery(`
    SELECT biz_type, biz_order_no, direction, COUNT(1) cnt
    FROM wallet_ledger GROUP BY biz_type, biz_order_no, direction HAVING COUNT(1) > 1 LIMIT 20`)
  const dupMq = mysqlQuery(`
    SELECT message_id, queue_name, COUNT(1) cnt
    FROM mq_consume_log GROUP BY message_id, queue_name HAVING COUNT(1) > 1 LIMIT 20`)
  const mqFailed = mysqlQuery(`
    SELECT COUNT(1) FROM mq_consume_log WHERE status='FAILED' AND create_time > DATE_SUB(NOW(), INTERVAL 1 HOUR)`)

  const ledgerDup = dupLedger.rows.length
  const mqDup = dupMq.rows.length
  const failed = Number(mqFailed.rows[0]?.[0] || 0)

  runCheck('LEDGER_IDEMPOTENT_UK', 'CRITICAL', ledgerDup === 0, `duplicate_groups=${ledgerDup}`, { samples: dupLedger.rows })
  runCheck('MQ_CONSUME_IDEMPOTENT', 'CRITICAL', mqDup === 0, `duplicate_consume=${mqDup}`, { samples: dupMq.rows })
  runCheck('MQ_FAILED_1H', 'HIGH', failed === 0, `failed_1h=${failed}`)
  return ledgerDup === 0 && mqDup === 0
}

async function checkBetPipeline() {
  const stuck = mysqlQuery(`
    SELECT order_no, user_id, total_stake, TIMESTAMPDIFF(SECOND, created_at, NOW()) age
    FROM bet_order WHERE status=0 AND created_at < DATE_SUB(NOW(), INTERVAL ${CFG.betPendingMaxSec} SECOND) LIMIT 50`)
  const noLedger = mysqlQuery(`
    SELECT bo.order_no FROM bet_order bo
    LEFT JOIN wallet_ledger wl ON wl.biz_order_no=bo.order_no AND wl.biz_type='SPORT_BET' AND wl.direction='FREEZE'
    WHERE bo.status=1 AND wl.id IS NULL LIMIT 50`)
  const skipFrozen = mysqlQuery(`
    SELECT order_no FROM bet_order WHERE status=2 AND freeze_ledger_id IS NULL LIMIT 50`)

  runCheck('BET_PENDING_STUCK', 'CRITICAL', stuck.rows.length === 0,
    `stuck_pending>${CFG.betPendingMaxSec}s count=${stuck.rows.length}`, { samples: stuck.rows })
  runCheck('BET_FROZEN_HAS_LEDGER', 'CRITICAL', noLedger.rows.length === 0,
    `frozen_without_ledger=${noLedger.rows.length}`, { samples: noLedger.rows })
  runCheck('BET_NO_SKIP_FROZEN', 'CRITICAL', skipFrozen.rows.length === 0,
    `settled_without_freeze=${skipFrozen.rows.length}`, { samples: skipFrozen.rows })
  return stuck.rows.length === 0 && noLedger.rows.length === 0
}

async function runUserReconciliation() {
  const sql = `
    SELECT wa.user_id,
           wa.available_balance,
           wa.frozen_balance,
           COALESCE(ld.ledger_available_derived, 0),
           COALESCE(bet.active_frozen_stake, 0),
           (wa.available_balance - COALESCE(ld.ledger_available_derived, 0)),
           (wa.frozen_balance - COALESCE(bet.active_frozen_stake, 0))
    FROM wallet_account wa
    LEFT JOIN (
        SELECT wl.account_id,
               SUM(CASE wl.direction
                   WHEN 'IN' THEN wl.amount WHEN 'FREEZE' THEN -wl.amount
                   WHEN 'UNFREEZE' THEN wl.amount
                   WHEN 'OUT' THEN CASE WHEN wl.before_available <> wl.after_available THEN -wl.amount ELSE 0 END
                   ELSE 0 END) AS ledger_available_derived
        FROM wallet_ledger wl GROUP BY wl.account_id
    ) ld ON ld.account_id = wa.id
    LEFT JOIN (
        SELECT user_id, SUM(CASE WHEN status=1 THEN total_stake ELSE 0 END) AS active_frozen_stake
        FROM bet_order GROUP BY user_id
    ) bet ON bet.user_id = wa.user_id
    WHERE wa.account_type='FIAT' AND wa.currency='CNY'`
  const res = mysqlQuery(sql)
  if (res.error) {
    addFinding('USER_RECON', 'CRITICAL', 'ERROR', res.error)
    return false
  }
  let allOk = true
  for (const row of res.rows) {
    const [userId, avail, frozen, ledgerAvail, betFrozen, balanceDiff, frozenDiff] = row
    const bd = Number(balanceDiff)
    const fd = Number(frozenDiff)
    const ok = Math.abs(bd) < 0.0001 && Math.abs(fd) < 0.0001
    if (!ok) allOk = false
    userRecon.push({
      user_id: Number(userId),
      available_balance: Number(avail),
      frozen_balance: Number(frozen),
      ledger_derived_available: Number(ledgerAvail),
      active_bet_frozen: Number(betFrozen),
      balance_diff: bd,
      frozen_diff: fd,
      ledger_diff: bd,
      bet_diff: fd,
      status: ok ? 'OK' : 'MISMATCH',
    })
  }
  const mismatchCount = userRecon.filter((r) => r.status === 'MISMATCH').length
  runCheck('WALLET_LEDGER_RECON', 'HIGH', mismatchCount === 0,
    `users=${userRecon.length} mismatch=${mismatchCount}`)
  return allOk
}

async function checkWalletVsLastLedger() {
  const res = mysqlQuery(`
    SELECT wa.user_id, wa.available_balance, wl.after_available,
           (wa.available_balance - wl.after_available) diff
    FROM wallet_account wa
    JOIN (
        SELECT account_id, after_available,
               ROW_NUMBER() OVER (PARTITION BY account_id ORDER BY created_at DESC, id DESC) rn
        FROM wallet_ledger
    ) wl ON wa.id = wl.account_id AND wl.rn = 1
    WHERE ABS(wa.available_balance - wl.after_available) >= 0.0001
    LIMIT 50`)
  runCheck('WALLET_VS_LAST_LEDGER', 'HIGH', res.rows.length === 0,
    `mismatch_accounts=${res.rows.length}`, { samples: res.rows })
  return res.rows.length === 0
}

async function checkApiHealth() {
  try {
    const res = await fetch(`${CFG.apiBase}/api/health`, { signal: AbortSignal.timeout(5000) })
    const ok = res.ok
    runCheck('API_HEALTH', 'HIGH', ok, `http=${res.status}`)
    return ok
  } catch (e) {
    runCheck('API_HEALTH', 'HIGH', false, String(e.message))
    return false
  }
}

async function apiIdempotencyTest() {
  const username = `au${Date.now().toString().slice(-8)}`
  const password = 'Abc12345'
  try {
    let res = await fetch(`${CFG.apiBase}/api/auth/register`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username, password, phone: `139${Date.now().toString().slice(-8)}` }),
    })
    let json = await res.json()
    if (json.code !== 0) {
      runCheck('API_IDEMPOTENCY_TEST', 'HIGH', false, `register failed: ${json.message}`)
      return false
    }
    res = await fetch(`${CFG.apiBase}/api/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ account: username, password }),
    })
    json = await res.json()
    const token = json.data?.accessToken
    const userId = json.data?.userInfo?.userId
    if (!token) {
      runCheck('API_IDEMPOTENCY_TEST', 'HIGH', false, 'login failed')
      return false
    }
    const orderNo = `RC_IDEM_${Date.now()}`
    const body = {
      userId, accountType: 'FIAT', currency: 'CNY', bizType: 'RECHARGE',
      bizOrderNo: orderNo, amount: 100,
      idempotentKey: `IDEM:${orderNo}`,
    }
    const headers = { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` }
    const r1 = await (await fetch(`${CFG.apiBase}/api/wallet/recharge`, { method: 'POST', headers, body: JSON.stringify(body) })).json()
    const r2 = await (await fetch(`${CFG.apiBase}/api/wallet/recharge`, { method: 'POST', headers, body: JSON.stringify(body) })).json()
    const ok = r1.code === 0 && r2.code === 0 && r1.data?.ledgerId === r2.data?.ledgerId
    const ledgerCount = mysqlQuery(`
      SELECT COUNT(1) FROM wallet_ledger WHERE biz_order_no='${orderNo}' AND biz_type='RECHARGE'`)
    const cnt = Number(ledgerCount.rows[0]?.[0] || 0)
    runCheck('API_IDEMPOTENCY_RECHARGE', 'CRITICAL', ok && cnt === 1,
      `ledger_count=${cnt} duplicate_ledger=${cnt > 1}`, { r1: r1.data?.ledgerId, r2: r2.data?.ledgerId })
    return ok && cnt === 1
  } catch (e) {
    runCheck('API_IDEMPOTENCY_TEST', 'HIGH', false, e.message)
    return false
  }
}

function decideGoNoGo() {
  const critical = findings.filter((f) => f.severity === 'CRITICAL' && f.status !== 'OK')
  const high = findings.filter((f) => f.severity === 'HIGH' && f.status !== 'OK')
  const go = critical.length === 0 && high.length === 0
  return {
    decision: go ? 'GO' : 'NO-GO',
    criticalCount: critical.length,
    highCount: high.length,
    criticalItems: critical.map((f) => f.checkId),
    highItems: high.map((f) => f.checkId),
  }
}

async function main() {
  console.log('=== SportBet Go-Live Financial Audit ===\n')

  const mysqlPing = mysqlQuery('SELECT 1')
  if (mysqlPing.error) {
    console.error('MySQL unavailable:', mysqlPing.error)
    process.exit(2)
  }

  await checkApiHealth()
  await checkOutbox()
  await checkMqIdempotency()
  await checkBetPipeline()
  await checkWalletVsLastLedger()
  await runUserReconciliation()
  await apiIdempotencyTest()

  const verdict = decideGoNoGo()
  const report = {
    generatedAt: new Date().toISOString(),
    model: 'MQ + Outbox + Ledger strong consistency',
    config: CFG,
    summary: {
      totalChecks: findings.length,
      passed: findings.filter((f) => f.status === 'OK').length,
      failed: findings.filter((f) => f.status !== 'OK').length,
      usersChecked: userRecon.length,
      usersMismatch: userRecon.filter((r) => r.status === 'MISMATCH').length,
    },
    goNoGo: verdict,
    findings,
    userReconciliation: userRecon,
  }

  const outDir = resolve(ROOT, 'docs')
  mkdirSync(outDir, { recursive: true })
  const outPath = resolve(outDir, 'reconciliation_report.json')
  writeFileSync(outPath, JSON.stringify(report, null, 2), 'utf8')

  console.log(`\nReport: ${outPath}`)
  console.log(`Decision: ${verdict.decision}`)
  console.log(`Passed: ${report.summary.passed}/${report.summary.totalChecks}`)
  if (verdict.criticalCount) console.log(`CRITICAL: ${verdict.criticalItems.join(', ')}`)
  if (verdict.highCount) console.log(`HIGH: ${verdict.highItems.join(', ')}`)

  findings.filter((f) => f.status !== 'OK').forEach((f) => {
    console.log(`  [${f.severity}] ${f.checkId}: ${f.detail}`)
  })

  process.exit(verdict.decision === 'GO' ? 0 : 1)
}

main().catch((e) => {
  console.error(e)
  process.exit(2)
})
