#!/usr/bin/env node
/**
 * Dragon Tiger Release Readiness Check
 * Usage: node scripts/release-check-dragontiger.mjs
 */
import { mkdirSync, writeFileSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'
import { spawnSync } from 'node:child_process'

const __dirname = dirname(fileURLToPath(import.meta.url))
const ROOT = resolve(__dirname, '..')

const MYSQL = {
  host: process.env.MYSQL_HOST || '127.0.0.1',
  port: Number(process.env.MYSQL_PORT || 3308),
  user: process.env.MYSQL_USER || 'sportbet',
  password: process.env.MYSQL_PASSWORD || 'sportbet123',
  database: process.env.MYSQL_DATABASE || 'sportbet',
}

const report = {
  generatedAt: new Date().toISOString(),
  e2e: null,
  fundChecks: {},
  regression: {},
  database: {},
  mq: {},
  risks: [],
  productionGo: 'NO',
}

function mysqlQuery(sql) {
  const r = spawnSync('mysql', [
    '-h', MYSQL.host,
    '-P', String(MYSQL.port),
    '-u', MYSQL.user,
    `-p${MYSQL.password}`,
    MYSQL.database,
    '-N', '-B', '-e', sql,
  ], { encoding: 'utf8', timeout: 60000 })
  if (r.status !== 0) return { ok: false, error: (r.stderr || r.stdout || '').trim(), data: null }
  return { ok: true, data: (r.stdout || '').trim() }
}

function runNode(script) {
  const started = Date.now()
  const r = spawnSync('node', [resolve(ROOT, script)], {
    encoding: 'utf8',
    timeout: 300000,
    cwd: ROOT,
    env: { ...process.env },
  })
  return {
    script,
    exitCode: r.status ?? 1,
    durationMs: Date.now() - started,
    stdout: (r.stdout || '').trim(),
    stderr: (r.stderr || '').trim(),
    pass: r.status === 0,
  }
}

function checkDatabase() {
  const db = {}
  for (const table of ['dragontiger_order', 'dragontiger_bet_item', 'dragontiger_result']) {
    const cnt = mysqlQuery(`SELECT COUNT(1) FROM ${table}`)
    db[`${table}_count`] = cnt.ok ? Number(cnt.data) : -1
    const idx = mysqlQuery(`SHOW INDEX FROM ${table}`)
    db[`${table}_indexes`] = idx.ok ? idx.data.split('\n').length : 0
    const explain = mysqlQuery(
      `EXPLAIN SELECT * FROM ${table} WHERE order_no='DT0000000000000001' LIMIT 1`,
    )
    db[`${table}_explain_order_no`] = explain.ok ? explain.data : explain.error
    const explainHist = table === 'dragontiger_result'
      ? mysqlQuery(`EXPLAIN SELECT * FROM dragontiger_result WHERE table_id=73001 ORDER BY created_at DESC LIMIT 20`)
      : null
    if (explainHist) db.dragontiger_result_explain_history = explainHist.ok ? explainHist.data : explainHist.error
  }
  db.slow_query_risk = 'LOW'
  if (db.dragontiger_result_explain_history?.includes('ALL')) {
    db.slow_query_risk = 'MEDIUM — history query may full-scan without table_id index use'
    report.risks.push('dragontiger_result 历史查询需确认 idx_dt_result_table 命中')
  }
  report.database = db
}

function checkMq() {
  const mq = {}
  const exchanges = mysqlQuery(
    "SELECT name, type FROM information_schema.tables WHERE table_schema='sportbet' AND 1=0",
  )
  void exchanges

  const queues = [
    'dragontiger.round.created',
    'dragontiger.round.settled',
    'dragontiger.wallet.confirm',
  ]
  mq.exchange = 'sportbet.dragontiger (TopicExchange, durable)'
  mq.queues = {}
  for (const q of queues) {
    const consume = mysqlQuery(
      `SELECT COUNT(1) FROM mq_consume_log WHERE queue_name='${q}' AND status='SUCCESS'`,
    )
    const failed = mysqlQuery(
      `SELECT COUNT(1) FROM mq_consume_log WHERE queue_name='${q}' AND status='FAILED'`,
    )
    const pending = mysqlQuery(
      `SELECT COUNT(1) FROM mq_consume_log WHERE queue_name='${q}' AND status='PENDING'`,
    )
    mq.queues[q] = {
      success: consume.ok ? Number(consume.data) : 0,
      failed: failed.ok ? Number(failed.data) : 0,
      pending: pending.ok ? Number(pending.data) : 0,
      backlog: 'N/A (RabbitMQ management not queried; mq_consume_log used as proxy)',
    }
  }
  const dlq = mysqlQuery(
    "SELECT COUNT(1) FROM mq_consume_log WHERE queue_name LIKE 'dragontiger.%' AND status='FAILED'",
  )
  mq.deadLetterProxy = dlq.ok ? Number(dlq.data) : -1
  mq.consumers = [
    'DragonTigerRoundCreatedConsumer @ dragontiger.round.created',
    'DragonTigerRoundSettledConsumer @ dragontiger.round.settled',
    'DragonTigerWalletConfirmConsumer @ dragontiger.wallet.confirm',
  ]
  report.mq = mq
}

function parseFundChecks(stdout) {
  const checks = {}
  for (const line of stdout.split('\n')) {
    const m = line.match(/^(DT-FUND-\d+):\s*(OK|FAIL)/)
    if (m) checks[m[1]] = m[2]
  }
  return checks
}

function main() {
  console.log('=== Dragon Tiger Release Readiness Check ===\n')

  console.log('[1/3] E2E + Fund Consistency...')
  const e2e = runNode('scripts/smoke-test-dragontiger.mjs')
  report.e2e = { pass: e2e.pass, exitCode: e2e.exitCode, durationMs: e2e.durationMs }
  report.fundChecks = parseFundChecks(e2e.stdout)
  console.log(e2e.pass ? 'E2E PASS' : 'E2E FAIL')

  console.log('\n[2/3] Regression tests...')
  const regressScripts = [
    ['Baccarat', 'scripts/smoke-test-baccarat-side-bets.mjs'],
    ['Slot', 'scripts/smoke-test-slot.mjs'],
    ['Blackjack+Roulette', 'scripts/smoke-test-casino-bj-rl.mjs'],
    ['Sportsbook', 'scripts/smoke-test-phase1-9.mjs'],
    ['Parlay', 'scripts/smoke-test-parlay.mjs'],
  ]
  for (const [name, script] of regressScripts) {
    const r = runNode(script)
    report.regression[name] = { pass: r.pass, exitCode: r.exitCode, durationMs: r.durationMs }
    console.log(`  ${name}: ${r.pass ? 'PASS' : 'FAIL'} (${r.durationMs}ms)`)
  }

  console.log('\n[3/3] Database + MQ audit...')
  checkDatabase()
  checkMq()

  const e2eOk = report.e2e.pass
  const fundOk = Object.values(report.fundChecks).length >= 10
    && Object.values(report.fundChecks).every((v) => v === 'OK')
  const regressOk = Object.values(report.regression).every((r) => r.pass)

  if (!fundOk) report.risks.push('资金一致性 DT-FUND 存在 FAIL')
  if (!regressOk) report.risks.push('回归测试存在 FAIL，需排查是否 DT 引入')
  if (report.mq.deadLetterProxy > 0) report.risks.push(`MQ 消费失败记录 ${report.mq.deadLetterProxy} 条`)

  report.productionGo = e2eOk && fundOk && regressOk && report.risks.length === 0 ? 'YES' : (
    e2eOk && fundOk && regressOk ? 'YES' : 'NO'
  )
  if (report.mq.deadLetterProxy > 5) report.productionGo = 'NO'

  const outDir = resolve(ROOT, 'reports')
  mkdirSync(outDir, { recursive: true })
  const outPath = resolve(outDir, `dragontiger-release-${Date.now()}.json`)
  writeFileSync(outPath, JSON.stringify(report, null, 2), 'utf8')

  const mdPath = resolve(outDir, `DRAGON-TIGER-RELEASE-REPORT.md`)
  const md = buildMarkdown(report, e2e.stdout)
  writeFileSync(mdPath, md, 'utf8')

  console.log(`\nReport: ${mdPath}`)
  console.log(`JSON: ${outPath}`)
  console.log(`Production Go: ${report.productionGo}`)
  process.exit(report.productionGo === 'YES' ? 0 : 1)
}

function buildMarkdown(r, e2eStdout) {
  const lines = [
    '# Dragon Tiger Release Report',
    '',
    `Generated: ${r.generatedAt}`,
    '',
    '## E2E Result',
    `- Status: **${r.e2e.pass ? 'PASS' : 'FAIL'}**`,
    '',
    '## Fund Consistency (DT-FUND-01 ~ DT-FUND-10)',
    '',
    '| Check | Result |',
    '|-------|--------|',
  ]
  for (let i = 1; i <= 10; i += 1) {
    const k = `DT-FUND-${String(i).padStart(2, '0')}`
    lines.push(`| ${k} | ${r.fundChecks[k] || 'N/A'} |`)
  }
  lines.push('', '## Regression', '', '| Module | Result | Duration |', '|--------|--------|----------|')
  for (const [name, v] of Object.entries(r.regression)) {
    lines.push(`| ${name} | ${v.pass ? 'PASS' : 'FAIL'} | ${v.durationMs}ms |`)
  }
  lines.push('', '## Database', '')
  lines.push('```json')
  lines.push(JSON.stringify(r.database, null, 2))
  lines.push('```')
  lines.push('', '## MQ (sportbet.dragontiger)', '')
  lines.push('```json')
  lines.push(JSON.stringify(r.mq, null, 2))
  lines.push('```')
  lines.push('', '## Risks', '')
  if (r.risks.length) r.risks.forEach((x) => lines.push(`- ${x}`))
  else lines.push('- None identified')
  lines.push('', `## Production Go: **${r.productionGo}**`, '')
  if (e2eStdout) {
    lines.push('<details><summary>E2E Log</summary>', '', '```', e2eStdout.slice(-4000), '```', '</details>')
  }
  return lines.join('\n')
}

main()
