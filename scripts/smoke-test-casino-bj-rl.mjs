#!/usr/bin/env node
/**
 * Casino Blackjack + Roulette E2E Fund Closed-Loop Verification (Phase 4)
 * Usage: node scripts/smoke-test-casino-bj-rl.mjs
 */
import { mkdirSync, writeFileSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'
import { spawnSync } from 'node:child_process'

const __dirname = dirname(fileURLToPath(import.meta.url))
const ROOT = resolve(__dirname, '..')

const CFG = {
  apiBase: (process.env.API_BASE_URL || 'http://localhost:8080').replace(/\/$/, ''),
  password: process.env.SMOKE_PASSWORD || 'Abc12345',
  bjBet: Number(process.env.SMOKE_BJ_BET || 100),
  rlBet: Number(process.env.SMOKE_RL_BET || 50),
  debugSeed: Number(process.env.SMOKE_CASINO_DEBUG_SEED || 42),
  pollMax: Number(process.env.SMOKE_CASINO_POLL_MAX || 30),
  pollIntervalMs: Number(process.env.SMOKE_CASINO_POLL_INTERVAL_MS || 2000),
  mysql: {
    host: process.env.MYSQL_HOST || '127.0.0.1',
    port: Number(process.env.MYSQL_PORT || 3308),
    user: process.env.MYSQL_USER || 'sportbet',
    password: process.env.MYSQL_PASSWORD || 'sportbet123',
    database: process.env.MYSQL_DATABASE || 'sportbet',
  },
}

const summary = {
  health: 'FAIL',
  login: 'FAIL',
  bjStart: 'FAIL',
  bjAction: 'SKIP',
  bjResult: 'FAIL',
  bjOrderDb: 'FAIL',
  rlPlace: 'FAIL',
  rlResult: 'FAIL',
  rlOrderDb: 'FAIL',
  rlSeedRepro: 'FAIL',
  outboxBj: 'FAIL',
  outboxRl: 'FAIL',
  mqWalletFreeze: 'FAIL',
  mqWalletConfirm: 'FAIL',
  mqGameEvents: 'FAIL',
  ledgerCasino: 'FAIL',
  walletDelta: 'FAIL',
  ledgerConsistency: 'FAIL',
}

const state = {
  token: '',
  userId: 0,
  clientIp: (() => {
    const t = Date.now()
    const o = (n) => (Math.floor(n) % 200) + 1
    return `10.${o(t)}.${o(t / 16)}.${o(t / 256)}`
  })(),
  bjOrderNo: '',
  rlOrderNo: '',
  rlOrderNo2: '',
  bjData: null,
  bjResult: null,
  rlData: null,
  rlData2: null,
  balanceBefore: null,
  balanceAfter: null,
}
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

async function api(method, path, { body, token, clientIp } = {}) {
  const headers = {
    'Content-Type': 'application/json',
    Accept: 'application/json',
    'X-Tenant-Id': '1',
    'X-Api-Version': 'v1',
  }
  if (clientIp) headers['X-Forwarded-For'] = clientIp
  if (token) headers.Authorization = `Bearer ${token}`
  const res = await fetch(`${CFG.apiBase}${path}`, {
    method,
    headers,
    body: body != null ? JSON.stringify(body) : undefined,
    signal: AbortSignal.timeout(30000),
  })
  const text = await res.text()
  let json = null
  try { json = text ? JSON.parse(text) : null } catch { json = { raw: text } }
  return { http: res.status, json }
}

function ok(res) {
  return res.http === 200 && res.json && res.json.code === 0
}

function round4(n) {
  return Math.round(Number(n) * 10000) / 10000
}

async function fetchBalance() {
  const res = await api('POST', '/api/wallet/balance', {
    token: state.token,
    body: { userId: state.userId, accountType: 'FIAT', currency: 'CNY' },
  })
  if (!ok(res)) return null
  return {
    available: Number(res.json.data.availableBalance) || 0,
    frozen: Number(res.json.data.frozenBalance) || 0,
    total: Number(res.json.data.totalBalance) || 0,
  }
}

async function stepHealth() {
  const res = await api('GET', '/api/health')
  if (!ok(res)) {
    log(`health FAIL http=${res.http}`)
    return false
  }
  summary.health = 'OK'
  log('health OK')
  return true
}

async function stepLogin() {
  const username = `cb${Date.now().toString().slice(-9)}`
  const phone = `139${Date.now().toString().slice(-8)}`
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

  state.token = res.json.data.accessToken
  state.userId = res.json.data.userInfo.userId
  log(`login OK userId=${state.userId} clientIp=${state.clientIp}`)

  const rcNo = `CBRC${Date.now()}`
  res = await api('POST', '/api/wallet/recharge', {
    token: state.token,
    body: {
      userId: state.userId,
      accountType: 'FIAT',
      currency: 'CNY',
      bizType: 'RECHARGE',
      bizOrderNo: rcNo,
      amount: 10000,
      idempotentKey: `SMOKE:CBRC:${rcNo}`,
    },
  })
  if (!ok(res)) {
    log(`recharge FAIL: ${res.json?.message || res.http}`)
    return false
  }

  state.balanceBefore = await fetchBalance()
  log(`recharge OK balance=${JSON.stringify(state.balanceBefore)}`)
  summary.login = 'OK'
  return true
}

async function stepBlackjack() {
  const idem = `bj-e2e-${Date.now()}`
  const balBeforeBj = await fetchBalance()

  let res = await api('POST', '/api/casino/bj/start', {
    token: state.token,
    clientIp: state.clientIp,
    body: {
      tableId: 71001,
      betAmount: CFG.bjBet,
      idempotentKey: idem,
      debugSeed: CFG.debugSeed,
    },
  })
  if (!ok(res)) {
    log(`bj start FAIL: ${res.json?.message || res.http} body=${JSON.stringify(res.json)}`)
    return false
  }

  state.bjData = res.json.data
  state.bjOrderNo = state.bjData.orderNo
  if (!state.bjOrderNo?.startsWith('BJ')) {
    log(`bj start FAIL: invalid orderNo ${state.bjOrderNo}`)
    return false
  }
  log(`bj start OK orderNo=${state.bjOrderNo} status=${state.bjData.status}`)
  summary.bjStart = 'OK'

  if (state.bjData.status === 'PLAYING' && state.bjData.canStand) {
    res = await api('POST', '/api/casino/bj/action', {
      token: state.token,
      clientIp: state.clientIp,
      body: {
        orderNo: state.bjOrderNo,
        action: 'STAND',
        idempotentKey: `${idem}-stand`,
      },
    })
    if (ok(res)) {
      state.bjData = res.json.data
      log(`bj action STAND OK status=${state.bjData.status}`)
      summary.bjAction = 'OK'
    } else {
      log(`bj action FAIL: ${res.json?.message || res.http}`)
      summary.bjAction = 'FAIL'
    }
  } else {
    log(`bj auto-finished status=${state.bjData.status}`)
    summary.bjAction = 'SKIP'
  }

  res = await api('GET', `/api/casino/bj/result/${state.bjOrderNo}`, { token: state.token })
  if (!ok(res)) {
    log(`bj result FAIL: ${res.json?.message || res.http}`)
    return false
  }
  state.bjResult = res.json.data
  log(`bj result OK outcome=${state.bjResult.handOutcome} payout=${state.bjResult.payoutAmount}`)
  summary.bjResult = 'OK'

  const row = mysqlQuery(
    `SELECT status,settle_status,debug_seed,bet_amount,win_amount FROM blackjack_order WHERE order_no='${state.bjOrderNo}' LIMIT 1`,
  )
  if (row) {
    log(`bj order DB: ${row}`)
    summary.bjOrderDb = 'OK'
  } else {
    log('bj order DB FAIL: not found')
  }

  return { balBeforeBj }
}

async function stepRoulette() {
  const idem = `rl-e2e-${Date.now()}`
  let res = await api('POST', '/api/casino/rl/place', {
    token: state.token,
    clientIp: state.clientIp,
    body: {
      tableId: 72001,
      idempotentKey: idem,
      debugSeed: CFG.debugSeed,
      bets: [{ betType: 'RED', amount: CFG.rlBet }],
    },
  })
  if (!ok(res)) {
    log(`rl place FAIL: ${res.json?.message || res.http} body=${JSON.stringify(res.json)}`)
    return false
  }

  state.rlData = res.json.data
  state.rlOrderNo = state.rlData.orderNo
  if (!state.rlOrderNo?.startsWith('RL') || state.rlData.status !== 'SETTLED') {
    log(`rl place FAIL: orderNo=${state.rlOrderNo} status=${state.rlData.status}`)
    return false
  }
  log(`rl place OK orderNo=${state.rlOrderNo} spin=${state.rlData.spinResult} payout=${state.rlData.totalPayout}`)
  summary.rlPlace = 'OK'

  res = await api('GET', `/api/casino/rl/result/${state.rlOrderNo}`, { token: state.token })
  if (!ok(res)) {
    log(`rl result FAIL: ${res.json?.message || res.http}`)
    return false
  }
  log(`rl result OK spin=${res.json.data.spinResult}`)
  summary.rlResult = 'OK'

  const row = mysqlQuery(
    `SELECT status,settle_status,debug_seed,total_bet,total_payout,spin_result FROM roulette_order WHERE order_no='${state.rlOrderNo}' LIMIT 1`,
  )
  if (row) {
    log(`rl order DB: ${row}`)
    summary.rlOrderDb = 'OK'
  } else {
    log('rl order DB FAIL: not found')
  }

  const idem2 = `rl-e2e-seed2-${Date.now()}`
  res = await api('POST', '/api/casino/rl/place', {
    token: state.token,
    clientIp: state.clientIp,
    body: {
      tableId: 72001,
      idempotentKey: idem2,
      debugSeed: CFG.debugSeed,
      bets: [{ betType: 'RED', amount: CFG.rlBet }],
    },
  })
  if (ok(res)) {
    state.rlData2 = res.json.data
    state.rlOrderNo2 = state.rlData2.orderNo
    if (state.rlData2.spinResult === state.rlData.spinResult) {
      log(`rl seed repro OK spin=${state.rlData2.spinResult}`)
      summary.rlSeedRepro = 'OK'
    } else {
      log(`rl seed repro FAIL: ${state.rlData.spinResult} vs ${state.rlData2.spinResult}`)
    }
  }
  return true
}

async function pollOutbox(orderNo, label) {
  let freezeOk = false
  let settleOk = false
  for (let i = 1; i <= CFG.pollMax; i += 1) {
    const freeze = mysqlQuery(
      `SELECT status FROM event_outbox WHERE aggregate_id='${orderNo}' AND event_type='WALLET_FREEZE' ORDER BY create_time DESC LIMIT 1`,
    )
    const settle = mysqlQuery(
      `SELECT status FROM event_outbox WHERE aggregate_id='${orderNo}' AND event_type='WALLET_SETTLE' ORDER BY create_time DESC LIMIT 1`,
    )
    log(`${label} outbox poll ${i}: FREEZE=${freeze || 'N/A'} SETTLE=${settle || 'N/A'}`)
    freezeOk = freeze === 'PUBLISHED'
    settleOk = settle === 'PUBLISHED'
    if (freezeOk && settleOk) break
    await sleep(CFG.pollIntervalMs)
  }
  return freezeOk && settleOk
}

async function pollMqWallet(orderNo) {
  let freezeMq = false
  let confirmMq = false
  const isBj = orderNo.startsWith('BJ')
  for (let i = 1; i <= CFG.pollMax; i += 1) {
    const outboxId = mysqlQuery(
      `SELECT id FROM event_outbox WHERE aggregate_id='${orderNo}' AND event_type='WALLET_FREEZE' AND status='PUBLISHED' ORDER BY create_time DESC LIMIT 1`,
    )
    const freezeCnt = outboxId
      ? mysqlQuery(
          `SELECT COUNT(1) FROM mq_consume_log WHERE queue_name='wallet.freeze' AND consumer_group='wallet-freeze' AND status='SUCCESS' AND message_id='${outboxId}'`,
        )
      : '0'
    const betLedger = mysqlQuery(
      `SELECT COUNT(1) FROM wallet_ledger WHERE biz_order_no='${orderNo}' AND biz_type='CASINO_BET'`,
    )
    const freezeLedgerId = isBj
      ? mysqlQuery(`SELECT freeze_ledger_id FROM blackjack_order WHERE order_no='${orderNo}' LIMIT 1`)
      : mysqlQuery(`SELECT freeze_ledger_id FROM roulette_order WHERE order_no='${orderNo}' LIMIT 1`)
    log(`wallet mq poll ${i} order=${orderNo}: freezeMq=${freezeCnt ?? '0'} betLedger=${betLedger ?? '0'} freezeLedgerId=${freezeLedgerId ?? 'null'}`)
    freezeMq = Number(freezeCnt) >= 1 || Number(betLedger) >= 1
    confirmMq = freezeLedgerId != null && freezeLedgerId !== '' && freezeLedgerId !== 'NULL'
    if (freezeMq && confirmMq) break
    await sleep(CFG.pollIntervalMs)
  }
  return { freezeMq, confirmMq }
}

async function pollMqGameEvents() {
  const orders = [
    { orderNo: state.bjOrderNo, created: 'blackjack.game.created', settled: 'blackjack.game.settled', createdGroup: 'blackjack-game-created', settledGroup: 'blackjack-game-settled', settledId: `${state.bjOrderNo}:settled` },
    { orderNo: state.rlOrderNo, created: 'roulette.spin.created', settled: 'roulette.spin.settled', createdGroup: 'roulette-spin-created', settledGroup: 'roulette-spin-settled', settledId: `${state.rlOrderNo}:settled` },
  ].filter((o) => o.orderNo)

  let allOk = true
  for (const o of orders) {
    let createdOk = false
    let settledOk = false
    for (let i = 1; i <= CFG.pollMax; i += 1) {
      const c = mysqlQuery(
        `SELECT COUNT(1) FROM mq_consume_log WHERE queue_name='${o.created}' AND consumer_group='${o.createdGroup}' AND status='SUCCESS' AND message_id='${o.orderNo}'`,
      )
      const s = mysqlQuery(
        `SELECT COUNT(1) FROM mq_consume_log WHERE queue_name='${o.settled}' AND consumer_group='${o.settledGroup}' AND status='SUCCESS' AND message_id='${o.settledId}'`,
      )
      createdOk = Number(c) >= 1
      settledOk = Number(s) >= 1
      if (createdOk && settledOk) break
      await sleep(CFG.pollIntervalMs)
    }
    log(`game mq ${o.orderNo}: created=${createdOk} settled=${settledOk}`)
    if (!createdOk || !settledOk) allOk = false
  }
  return allOk
}

async function pollLedgerAndWallet() {
  const bjPayout = Number(state.bjResult?.payoutAmount || 0)
  const bjBet = Number(state.bjResult?.effectiveBet || state.bjResult?.betAmount || CFG.bjBet)
  const rlPayout = Number(state.rlData?.totalPayout || 0)
  const rlBet = Number(state.rlData?.totalBet || CFG.rlBet)
  const rlPayout2 = Number(state.rlData2?.totalPayout || 0)
  const rlBet2 = Number(state.rlData2?.totalBet || CFG.rlBet)

  const expectedNet = round4(
    (bjPayout - bjBet) + (rlPayout - rlBet) + (rlPayout2 - rlBet2),
  )

  for (let i = 1; i <= CFG.pollMax; i += 1) {
    state.balanceAfter = await fetchBalance()
    if (state.balanceAfter && state.balanceBefore) {
      const delta = round4(state.balanceAfter.available - state.balanceBefore.available)
      log(`wallet poll ${i}: available=${state.balanceAfter.available} delta=${delta} expectedNet=${expectedNet}`)
      if (Math.abs(delta - expectedNet) <= 0.05) break
    }
    await sleep(CFG.pollIntervalMs)
  }

  const orders = [state.bjOrderNo, state.rlOrderNo, state.rlOrderNo2].filter(Boolean)
  let ledgerOk = true
  for (const orderNo of orders) {
    const betLedger = mysqlQuery(
      `SELECT COUNT(1) FROM wallet_ledger WHERE biz_order_no='${orderNo}' AND biz_type='CASINO_BET'`,
    )
    const settleLedger = mysqlQuery(
      `SELECT COUNT(1) FROM wallet_ledger WHERE (biz_order_no='${orderNo}' OR biz_order_no LIKE '${orderNo}:SETTLE%') AND biz_type='CASINO_SETTLE'`,
    )
    log(`ledger ${orderNo}: CASINO_BET=${betLedger ?? 0} CASINO_SETTLE=${settleLedger ?? 0}`)
    if (Number(betLedger) < 1 || Number(settleLedger) < 1) ledgerOk = false
  }
  summary.ledgerCasino = ledgerOk ? 'OK' : 'FAIL'

  if (!state.balanceAfter || !state.balanceBefore) {
    summary.walletDelta = 'FAIL'
    summary.ledgerConsistency = 'FAIL'
    return false
  }

  const delta = round4(state.balanceAfter.available - state.balanceBefore.available)
  const walletOk = Math.abs(delta - expectedNet) <= 0.05
  summary.walletDelta = walletOk ? 'OK' : 'FAIL'
  if (!walletOk) log(`wallet delta FAIL: ${delta} vs expected ${expectedNet}`)

  const orderFilter = orders.map((o) => `(biz_order_no='${o}' OR biz_order_no LIKE '${o}:SETTLE%')`).join(' OR ')
  const ledgerSum = mysqlQuery(
    `SELECT COALESCE(SUM(CASE direction WHEN 'IN' THEN amount WHEN 'UNFREEZE' THEN amount WHEN 'FREEZE' THEN -amount ELSE 0 END),0) FROM wallet_ledger WHERE user_id=${state.userId} AND (${orderFilter})`,
  )
  const ledgerTotal = round4(Number(ledgerSum || 0))
  const consistencyOk = Math.abs(ledgerTotal - delta) <= 0.05
  summary.ledgerConsistency = consistencyOk ? 'OK' : 'FAIL'
  log(`ledger sum=${ledgerTotal} wallet delta=${delta} diff=${round4(ledgerTotal - delta)}`)
  if (!consistencyOk) log('ledger consistency FAIL: wallet delta != ledger sum')

  return walletOk && ledgerOk && consistencyOk
}

function printFinal() {
  console.log('\nCASINO BJ/RL E2E RESULT\n')
  for (const [k, v] of Object.entries(summary)) console.log(`${k}: ${v}`)
  const pass = Object.values(summary).every((v) => v === 'OK' || v === 'SKIP')
  console.log(`\nFINAL RESULT: ${pass ? 'PASS' : 'FAIL'}`)
  if (state.bjOrderNo) console.log(`bjOrderNo: ${state.bjOrderNo}`)
  if (state.rlOrderNo) console.log(`rlOrderNo: ${state.rlOrderNo}`)
}

async function main() {
  console.log('=== Casino BJ/RL E2E Fund Closed-Loop (Phase 4) ===')
  console.log(`API: ${CFG.apiBase}`)

  if (!(await stepHealth())) { printFinal(); process.exit(1) }
  if (!(await stepLogin())) { printFinal(); process.exit(1) }
  await stepBlackjack()
  await stepRoulette()

  if (state.bjOrderNo) summary.outboxBj = (await pollOutbox(state.bjOrderNo, 'BJ')) ? 'OK' : 'FAIL'
  if (state.rlOrderNo) summary.outboxRl = (await pollOutbox(state.rlOrderNo, 'RL')) ? 'OK' : 'FAIL'

  const mqOrders = [state.bjOrderNo, state.rlOrderNo].filter(Boolean)
  if (mqOrders.length > 0) {
    let freezeAll = true
    let confirmAll = true
    for (const orderNo of mqOrders) {
      const { freezeMq, confirmMq } = await pollMqWallet(orderNo)
      if (!freezeMq) freezeAll = false
      if (!confirmMq) confirmAll = false
    }
    summary.mqWalletFreeze = freezeAll ? 'OK' : 'FAIL'
    summary.mqWalletConfirm = confirmAll ? 'OK' : 'FAIL'
    summary.mqGameEvents = (await pollMqGameEvents()) ? 'OK' : 'FAIL'
    await pollLedgerAndWallet()
  } else {
    summary.mqWalletFreeze = 'FAIL'
    summary.mqWalletConfirm = 'FAIL'
    summary.mqGameEvents = 'FAIL'
    summary.ledgerCasino = 'FAIL'
    summary.walletDelta = 'FAIL'
    summary.ledgerConsistency = 'FAIL'
  }

  const report = {
    generatedAt: new Date().toISOString(),
    apiBase: CFG.apiBase,
    userId: state.userId,
    summary,
    orders: { bj: state.bjOrderNo, rl: state.rlOrderNo, rl2: state.rlOrderNo2 },
    bjResult: state.bjResult,
    rlData: state.rlData,
    balanceBefore: state.balanceBefore,
    balanceAfter: state.balanceAfter,
    details,
  }
  mkdirSync(resolve(ROOT, 'docs'), { recursive: true })
  writeFileSync(resolve(ROOT, 'docs', 'smoke-test-casino-bj-rl-report.json'), JSON.stringify(report, null, 2), 'utf8')

  printFinal()
  const pass = Object.values(summary).every((v) => v === 'OK' || v === 'SKIP')
  process.exit(pass ? 0 : 1)
}

main().catch((err) => {
  console.error(err)
  printFinal()
  process.exit(1)
})
