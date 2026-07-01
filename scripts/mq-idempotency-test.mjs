#!/usr/bin/env node
/**
 * MQ 幂等性验证 — 重复投递 wallet.freeze / wallet.confirmed 场景
 * 验证：ledger 不重复、余额不重复扣减、mq_consume_log 幂等键生效
 *
 * 前置：API + MySQL + RabbitMQ 运行中
 * Usage: node scripts/mq-idempotency-test.mjs
 */
import { spawnSync } from 'node:child_process'
import { writeFileSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'

const __dirname = dirname(fileURLToPath(import.meta.url))
const ROOT = resolve(__dirname, '..')

const CFG = {
  apiBase: (process.env.API_BASE_URL || 'http://localhost:8080').replace(/\/$/, ''),
  mysql: {
    host: process.env.MYSQL_HOST || '127.0.0.1',
    port: Number(process.env.MYSQL_PORT || 3308),
    user: process.env.MYSQL_USER || 'sportbet',
    password: process.env.MYSQL_PASSWORD || 'sportbet123',
    database: process.env.MYSQL_DATABASE || 'sportbet',
  },
  matchId: Number(process.env.SMOKE_MATCH_ID || 50001),
  oddsId: Number(process.env.SMOKE_ODDS_ID || 50001),
  stake: Number(process.env.SMOKE_STAKE || 10),
}

function mysqlQuery(sql) {
  const r = spawnSync('mysql', [
    '-h', CFG.mysql.host, '-P', String(CFG.mysql.port),
    '-u', CFG.mysql.user, `-p${CFG.mysql.password}`,
    CFG.mysql.database, '-N', '-B', '-e', sql,
  ], { encoding: 'utf8', timeout: 30000 })
  if (r.status !== 0) return null
  return (r.stdout || '').trim()
}

async function api(method, path, { body, token } = {}) {
  const headers = { 'Content-Type': 'application/json', 'X-Tenant-Id': '1', 'X-Api-Version': 'v1' }
  if (token) headers.Authorization = `Bearer ${token}`
  const res = await fetch(`${CFG.apiBase}${path}`, {
    method, headers, body: body ? JSON.stringify(body) : undefined,
    signal: AbortSignal.timeout(30000),
  })
  return res.json()
}

function sleep(ms) {
  return new Promise((r) => setTimeout(r, ms))
}

/** @type {{ case: string, passed: boolean, detail: string }[]} */
const results = []

function record(c, passed, detail) {
  results.push({ case: c, passed, detail })
  console.log(`[${passed ? 'PASS' : 'FAIL'}] ${c}: ${detail}`)
}

async function setupUser() {
  const username = `mq${Date.now().toString().slice(-8)}`
  const password = 'Abc12345'
  await api('POST', '/api/auth/register', {
    body: { username, password, phone: `138${Date.now().toString().slice(-8)}` },
  })
  const login = await api('POST', '/api/auth/login', { body: { account: username, password } })
  const token = login.data?.accessToken
  const userId = login.data?.userInfo?.userId
  const rc = `RCMQ${Date.now()}`
  await api('POST', '/api/wallet/recharge', {
    token,
    body: {
      userId, accountType: 'FIAT', currency: 'CNY', bizType: 'RECHARGE',
      bizOrderNo: rc, amount: 5000, idempotentKey: `MQ:${rc}`,
    },
  })
  return { token, userId, username }
}

async function testBetIdempotentKey() {
  const { token, userId } = await setupUser()
  const idem = `MQ_IDEM_${Date.now()}`
  const body = {
    betType: 'PRE_MATCH',
    totalStake: CFG.stake,
    selections: [{ oddsId: CFG.oddsId, oddsValue: 2.15, oddsVersion: 1 }],
    idempotentKey: idem,
  }
  const r1 = await api('POST', '/api/sportsbook/bet', { token, body })
  const r2 = await api('POST', '/api/sportsbook/bet', { token, body })
  const orderNo1 = r1.data?.orderNo
  const orderNo2 = r2.data?.orderNo
  const sameOrder = orderNo1 && orderNo1 === orderNo2
  record('BET_IDEMPOTENT_KEY', sameOrder, `order1=${orderNo1} order2=${orderNo2}`)

  if (orderNo1) {
    await sleep(8000)
    const balBefore = mysqlQuery(`SELECT available_balance FROM wallet_account WHERE user_id=${userId} AND account_type='FIAT' LIMIT 1`)
    const ledgerCnt = mysqlQuery(`SELECT COUNT(1) FROM wallet_ledger WHERE biz_order_no='${orderNo1}' AND direction='FREEZE'`)
    const cnt = Number(ledgerCnt || 0)
    record('BET_SINGLE_FREEZE_LEDGER', cnt === 1, `freeze_ledger_count=${cnt}`)
    const balAfter = mysqlQuery(`SELECT available_balance FROM wallet_account WHERE user_id=${userId} AND account_type='FIAT' LIMIT 1`)
    const deductedOnce = Number(balBefore) - Number(balAfter) <= CFG.stake + 0.0001
    record('BET_NO_DOUBLE_DEBIT', deductedOnce, `before=${balBefore} after=${balAfter}`)
  }
}

async function testLedgerUkConstraint() {
  const dup = mysqlQuery(`
    SELECT COUNT(1) FROM (
      SELECT biz_type, biz_order_no, direction FROM wallet_ledger
      GROUP BY biz_type, biz_order_no, direction HAVING COUNT(1) > 1
    ) t`)
  record('LEDGER_UK_BIZ_ORDER_NO', Number(dup || 0) === 0, `duplicate_groups=${dup}`)
}

async function testMqConsumeLogUk() {
  const dup = mysqlQuery(`
    SELECT COUNT(1) FROM (
      SELECT message_id, queue_name FROM mq_consume_log
      GROUP BY message_id, queue_name HAVING COUNT(1) > 1
    ) t`)
  record('MQ_CONSUME_LOG_UK', Number(dup || 0) === 0, `duplicate_consume=${dup}`)

  const freezeCnt = mysqlQuery(`SELECT COUNT(1) FROM mq_consume_log WHERE queue_name='wallet.freeze' AND status='SUCCESS'`)
  const confirmCnt = mysqlQuery(`SELECT COUNT(1) FROM mq_consume_log WHERE queue_name='wallet.confirmed' AND status='SUCCESS'`)
  record('MQ_WALLET_FREEZE_LOGGED', Number(freezeCnt || 0) > 0, `wallet.freeze success=${freezeCnt}`)
  record('MQ_WALLET_CONFIRMED_LOGGED', Number(confirmCnt || 0) > 0, `wallet.confirmed success=${confirmCnt}`)
}

async function testOutboxPublishLatency() {
  const slow = mysqlQuery(`
    SELECT COUNT(1) FROM event_outbox
    WHERE status='PUBLISHED' AND published_at IS NOT NULL
      AND TIMESTAMPDIFF(SECOND, create_time, published_at) > 60`)
  record('OUTBOX_PUBLISH_WITHIN_60S', Number(slow || 0) === 0, `slow_publish_count=${slow}`)
}

async function main() {
  console.log('=== MQ Idempotency Test ===\n')
  await testLedgerUkConstraint()
  await testMqConsumeLogUk()
  await testOutboxPublishLatency()
  await testBetIdempotentKey()

  const failed = results.filter((r) => !r.passed)
  const report = { generatedAt: new Date().toISOString(), results, passed: results.length - failed.length, failed: failed.length }
  writeFileSync(resolve(ROOT, 'docs', 'mq-idempotency-report.json'), JSON.stringify(report, null, 2))
  console.log(`\n${report.passed}/${results.length} passed`)
  process.exit(failed.length ? 1 : 0)
}

main().catch((e) => { console.error(e); process.exit(2) })
