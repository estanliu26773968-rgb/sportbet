#!/usr/bin/env node
/**
 * Native Reel Slot E2E Smoke Test
 * Usage: node scripts/smoke-test-slot.mjs
 */
import { writeFileSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'
import { spawnSync } from 'node:child_process'

const __dirname = dirname(fileURLToPath(import.meta.url))
const ROOT = resolve(__dirname, '..')

const CFG = {
  apiBase: (process.env.API_BASE_URL || 'http://localhost:8080').replace(/\/$/, ''),
  password: process.env.SMOKE_PASSWORD || 'Abc12345',
  bet: Number(process.env.SMOKE_SLOT_BET || 100),
  idempotentKey: process.env.SMOKE_SLOT_IDEM || `slot-smoke-${Date.now()}`,
  debugSeed: Number(process.env.SMOKE_SLOT_DEBUG_SEED || 12345),
  pollMax: Number(process.env.SMOKE_SLOT_POLL_MAX || 15),
  pollIntervalMs: Number(process.env.SMOKE_SLOT_POLL_INTERVAL_MS || 2000),
  mysql: {
    host: process.env.MYSQL_HOST || '127.0.0.1',
    port: Number(process.env.MYSQL_PORT || 3308),
    user: process.env.MYSQL_USER || 'sportbet',
    password: process.env.MYSQL_PASSWORD || 'sportbet123',
    database: process.env.MYSQL_DATABASE || 'sportbet',
  },
}

const summary = {
  login: 'FAIL',
  spin: 'FAIL',
  resultVerify: 'FAIL',
  payoutVerify: 'FAIL',
  walletUpdate: 'FAIL',
  outbox: 'FAIL',
  mq: 'FAIL',
}

let token = ''
let userId = 0
let orderNo = ''
let spinData = null
let resultData = null
let balanceBefore = null
let balanceAfter = null
const details = []

function log(msg) {
  console.log(msg)
  details.push(msg)
}

function sleep(ms) {
  return new Promise((r) => setTimeout(r, ms))
}

function mysqlQuery(sql) {
  const r = spawnSync('mysql', [
    '-h', CFG.mysql.host,
    '-P', String(CFG.mysql.port),
    '-u', CFG.mysql.user,
    `-p${CFG.mysql.password}`,
    CFG.mysql.database,
    '-N', '-B', '-e', sql,
  ], { encoding: 'utf8', timeout: 30000 })
  if (r.status !== 0) return null
  return (r.stdout || '').trim()
}

async function api(method, path, { body, token: authToken } = {}) {
  const headers = {
    'Content-Type': 'application/json',
    Accept: 'application/json',
    'X-Tenant-Id': '1',
    'X-Api-Version': 'v1',
  }
  if (authToken) headers.Authorization = `Bearer ${authToken}`
  const res = await fetch(`${CFG.apiBase}${path}`, {
    method,
    headers,
    body: body != null ? JSON.stringify(body) : undefined,
    signal: AbortSignal.timeout(30000),
  })
  const text = await res.text()
  let json = null
  try {
    json = text ? JSON.parse(text) : null
  } catch {
    json = { raw: text }
  }
  return { http: res.status, json }
}

function ok(res) {
  return res.http === 200 && res.json && res.json.code === 0
}

function gridKey(grid) {
  return JSON.stringify(grid || [])
}

function isMatrix3x3(grid) {
  return Array.isArray(grid) && grid.length === 3
    && grid.every((row) => Array.isArray(row) && row.length === 3)
}

async function stepLogin() {
  const username = `sl${Date.now().toString().slice(-9)}`
  const phone = `138${Date.now().toString().slice(-8)}`
  let res = await api('POST', '/api/auth/register', {
    body: { username, password: CFG.password, phone },
  })
  if (!ok(res)) {
    log(`register FAIL: ${res.json?.message || res.http}`)
    return false
  }

  res = await api('POST', '/api/auth/login', {
    body: { account: username, password: CFG.password },
  })
  if (!ok(res)) {
    log(`login FAIL: ${res.json?.message || res.http}`)
    return false
  }

  token = res.json.data.accessToken
  userId = res.json.data.userInfo.userId
  log(`login OK userId=${userId} user=${username}`)

  const rcNo = `SLRC${Date.now()}`
  res = await api('POST', '/api/wallet/recharge', {
    token,
    body: {
      userId,
      accountType: 'FIAT',
      currency: 'CNY',
      bizType: 'RECHARGE',
      bizOrderNo: rcNo,
      amount: 5000,
      idempotentKey: `SMOKE:SLRC:${rcNo}`,
    },
  })
  if (!ok(res)) {
    log(`recharge FAIL: ${res.json?.message || res.http}`)
    return false
  }
  log('recharge OK amount=5000')
  summary.login = 'OK'
  return true
}

async function fetchBalance() {
  const res = await api('POST', '/api/wallet/balance', {
    token,
    body: { userId, accountType: 'FIAT', currency: 'CNY' },
  })
  if (!ok(res)) return null
  return {
    available: Number(res.json.data.availableBalance) || 0,
    frozen: Number(res.json.data.frozenBalance) || 0,
    total: Number(res.json.data.totalBalance) || 0,
  }
}

async function stepSpin() {
  balanceBefore = await fetchBalance()
  if (!balanceBefore || balanceBefore.available < CFG.bet) {
    log(`balance insufficient: ${JSON.stringify(balanceBefore)}`)
    return false
  }
  log(`balance before: available=${balanceBefore.available} frozen=${balanceBefore.frozen}`)

  const res = await api('POST', '/api/slot/reel/spin', {
    token,
    body: {
      betAmount: CFG.bet,
      gameType: 'CLASSIC_3X3',
      idempotentKey: CFG.idempotentKey,
      debugSeed: CFG.debugSeed,
    },
  })

  if (!ok(res)) {
    log(`spin FAIL: http=${res.http} code=${res.json?.code} msg=${res.json?.message}`)
    return false
  }

  spinData = res.json.data
  orderNo = spinData?.orderNo || ''

  if (!orderNo.startsWith('SL')) {
    log(`spin FAIL: orderNo not SL* (${orderNo})`)
    return false
  }
  if (!isMatrix3x3(spinData.reelGrid)) {
    log(`spin FAIL: invalid matrix ${JSON.stringify(spinData.reelGrid)}`)
    return false
  }
  if (Number(spinData.winAmount) < 0) {
    log(`spin FAIL: negative payout ${spinData.winAmount}`)
    return false
  }
  if (spinData.status !== 'SETTLED') {
    log(`spin FAIL: expected SETTLED got ${spinData.status}`)
    return false
  }

  log(`spin OK orderNo=${orderNo} status=${spinData.status} win=${spinData.winAmount} mult=${spinData.totalMultiplier}`)
  log(`matrix=${gridKey(spinData.reelGrid)}`)
  summary.spin = 'OK'
  return true
}

async function stepResultVerify() {
  const res = await api('GET', `/api/slot/result/${orderNo}`, { token })
  if (!ok(res)) {
    log(`result FAIL: ${res.json?.message || res.http}`)
    return false
  }

  resultData = res.json.data
  if (resultData.status !== 'SETTLED') {
    log(`result FAIL: status=${resultData.status}`)
    return false
  }
  if (!isMatrix3x3(resultData.reelGrid)) {
    log(`result FAIL: invalid matrix`)
    return false
  }
  if (gridKey(resultData.reelGrid) !== gridKey(spinData.reelGrid)) {
    log(`result FAIL: matrix mismatch spin vs result`)
    log(`spin:  ${gridKey(spinData.reelGrid)}`)
    log(`query: ${gridKey(resultData.reelGrid)}`)
    return false
  }

  log(`result OK status=SETTLED matrix matches spin`)
  summary.resultVerify = 'OK'
  return true
}

function stepPayoutVerify() {
  const bet = Number(spinData.betAmount)
  const mult = Number(spinData.totalMultiplier)
  const win = Number(spinData.winAmount)
  const expected = Math.round(bet * mult * 10000) / 10000
  const actual = Math.round(win * 10000) / 10000

  if (Math.abs(expected - actual) > 0.01) {
    log(`payout FAIL: expected ${expected} got ${actual} (bet=${bet} mult=${mult})`)
    return false
  }
  log(`payout OK win=${actual} = bet(${bet}) × mult(${mult})`)
  summary.payoutVerify = 'OK'
  return true
}

async function pollOutbox() {
  let freezeOk = false
  let settleOk = false
  for (let i = 1; i <= CFG.pollMax; i += 1) {
    const freeze = mysqlQuery(
      `SELECT status FROM event_outbox WHERE aggregate_id='${orderNo}' AND event_type='WALLET_FREEZE' ORDER BY create_time DESC LIMIT 1`,
    )
    const settle = mysqlQuery(
      `SELECT status FROM event_outbox WHERE aggregate_id='${orderNo}' AND event_type='WALLET_SETTLE' ORDER BY create_time DESC LIMIT 1`,
    )
    log(`outbox poll ${i}: FREEZE=${freeze || 'N/A'} SETTLE=${settle || 'N/A'}`)
    freezeOk = freeze === 'PUBLISHED'
    settleOk = settle === 'PUBLISHED'
    if (freezeOk && settleOk) break
    await sleep(CFG.pollIntervalMs)
  }
  summary.outbox = freezeOk && settleOk ? 'OK' : 'FAIL'
  if (!freezeOk) log('outbox FAIL: WALLET_FREEZE not PUBLISHED')
  if (!settleOk) log('outbox FAIL: WALLET_SETTLE not PUBLISHED')
  return freezeOk && settleOk
}

async function pollMq() {
  let mqOk = false
  for (let i = 1; i <= CFG.pollMax; i += 1) {
    const cnt = mysqlQuery(
      `SELECT COUNT(1) FROM mq_consume_log WHERE queue_name='slot.spin.created' AND consumer_group='slot-spin-created' AND status='SUCCESS' AND message_id='${orderNo}'`,
    )
    log(`mq poll ${i}: slot.spin.created success count=${cnt ?? 'N/A'}`)
    mqOk = Number(cnt) >= 1
    if (mqOk) break
    await sleep(CFG.pollIntervalMs)
  }
  summary.mq = mqOk ? 'OK' : 'FAIL'
  if (!mqOk) log('mq FAIL: slot.spin.created not consumed')
  return mqOk
}

async function stepWalletAndLedger() {
  const win = Number(spinData.winAmount)
  const expectedNet = win - CFG.bet

  for (let i = 1; i <= CFG.pollMax; i += 1) {
    balanceAfter = await fetchBalance()
    if (balanceAfter && balanceBefore) {
      const delta = Math.round((balanceAfter.available - balanceBefore.available) * 10000) / 10000
      log(`wallet poll ${i}: available=${balanceAfter.available} delta=${delta} expectedNet=${expectedNet}`)
      if (Math.abs(delta - expectedNet) <= 0.02) {
        break
      }
    }
    await sleep(CFG.pollIntervalMs)
  }

  if (!balanceAfter || !balanceBefore) {
    log('wallet FAIL: cannot read balance')
    summary.walletUpdate = 'FAIL'
    return false
  }

  const availDelta = balanceAfter.available - balanceBefore.available
  log(`balance after: available=${balanceAfter.available} frozen=${balanceAfter.frozen}`)
  log(`balance delta: available=${availDelta.toFixed(4)}`)

  const ledgerSpin = mysqlQuery(
    `SELECT COUNT(1) FROM wallet_ledger WHERE biz_order_no='${orderNo}' AND biz_type='SLOT_SPIN'`,
  )
  const ledgerReward = mysqlQuery(
    `SELECT COUNT(1) FROM wallet_ledger WHERE biz_order_no='${orderNo}' AND biz_type='SLOT_REWARD'`,
  )
  log(`ledger SLOT_SPIN count=${ledgerSpin ?? 'N/A'} SLOT_REWARD count=${ledgerReward ?? 'N/A'}`)

  const ledgerRes = await api('GET', `/api/wallet/ledger?userId=${userId}&bizOrderNo=${orderNo}&page=1&size=20`, { token })
  const ledgerApiOk = ok(ledgerRes) && (ledgerRes.json?.data?.records || []).length > 0
  log(`ledger API records: ${ledgerApiOk ? (ledgerRes.json.data.records.length) : 'FAIL'}`)

  const walletOk = Math.abs(availDelta - expectedNet) <= 0.02
    && Number(ledgerSpin) >= 1
    && ledgerApiOk

  summary.walletUpdate = walletOk ? 'OK' : 'FAIL'
  if (!walletOk) {
    if (Math.abs(availDelta - expectedNet) > 0.02) log(`wallet FAIL: delta ${availDelta} != expected ${expectedNet}`)
    if (Number(ledgerSpin) < 1) log('wallet FAIL: no SLOT_SPIN ledger')
    if (!ledgerApiOk) log('wallet FAIL: ledger API empty')
  }
  return walletOk
}

function printFinal() {
  const checks = Object.values(summary)
  const allOk = checks.every((v) => v === 'OK')
  console.log('\nSLOT E2E RESULT\n')
  for (const [k, v] of Object.entries(summary)) {
    console.log(`${k}: ${v}`)
  }
  console.log(`\nFINAL RESULT: ${allOk ? 'PASS' : 'FAIL'}`)
  if (orderNo) console.log(`orderNo: ${orderNo}`)
}

async function main() {
  console.log('=== Native Reel Slot E2E Smoke Test ===')
  console.log(`API: ${CFG.apiBase}`)

  const health = await api('GET', '/api/health')
  if (!ok(health)) {
    log(`health FAIL http=${health.http}`)
    printFinal()
    process.exit(1)
  }

  if (!(await stepLogin())) { printFinal(); process.exit(1) }
  if (!(await stepSpin())) { printFinal(); process.exit(1) }
  if (!(await stepResultVerify())) { printFinal(); process.exit(1) }
  if (!stepPayoutVerify()) { printFinal(); process.exit(1) }
  await pollOutbox()
  await pollMq()
  await stepWalletAndLedger()

  const report = {
    generatedAt: new Date().toISOString(),
    apiBase: CFG.apiBase,
    userId,
    orderNo,
    summary,
    spinData,
    resultData,
    balanceBefore,
    balanceAfter,
    details,
  }
  writeFileSync(resolve(ROOT, 'docs', 'smoke-test-slot-report.json'), JSON.stringify(report, null, 2), 'utf8')

  printFinal()
  process.exit(Object.values(summary).every((v) => v === 'OK') ? 0 : 1)
}

main().catch((err) => {
  console.error(err)
  printFinal()
  process.exit(1)
})
