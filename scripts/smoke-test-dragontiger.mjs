#!/usr/bin/env node
/**
 * Dragon Tiger E2E Fund Closed-Loop Verification
 * Usage: node scripts/smoke-test-dragontiger.mjs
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
  dtBet: Number(process.env.SMOKE_DT_BET || 50),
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
  recharge: 'SKIP',
  dtPlace: 'FAIL',
  dtResult: 'FAIL',
  dtHistory: 'FAIL',
  dtOrderDb: 'FAIL',
  dtSeedRepro: 'FAIL',
  outboxDt: 'FAIL',
  mqWalletFreeze: 'FAIL',
  mqWalletConfirm: 'FAIL',
  mqGameEvents: 'FAIL',
  ledgerCasino: 'FAIL',
  walletDelta: 'FAIL',
  ledgerConsistency: 'FAIL',
  fundChecks: {},
}

const state = {
  token: '',
  userId: 0,
  clientIp: (() => {
    const t = Date.now()
    const o = (n) => (Math.floor(n) % 200) + 1
    return `10.${o(t)}.${o(t / 16)}.${o(t / 256)}`
  })(),
  dtOrderNo: '',
  dtOrderNo2: '',
  dtData: null,
  dtData2: null,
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
  const username = `dt${Date.now().toString().slice(-9)}`
  const phone = `138${Date.now().toString().slice(-8)}`
  let res = await api('POST', '/api/auth/register', {
    clientIp: state.clientIp,
    body: { username, password: CFG.password, phone },
  })
  if (!ok(res)) {
    log(`register FAIL: ${res.json?.message || res.http}`)
    return false
  }
  res = await api('POST', '/api/auth/login', {
    clientIp: state.clientIp,
    body: { account: username, password: CFG.password },
  })
  if (!ok(res)) {
    log(`login FAIL: ${res.json?.message || res.http}`)
    return false
  }
  state.token = res.json.data.accessToken
  state.userId = res.json.data.userInfo.userId
  summary.login = 'OK'
  log(`login OK userId=${state.userId}`)

  const rcNo = `DTRC${Date.now()}`
  res = await api('POST', '/api/wallet/recharge', {
    token: state.token,
    clientIp: state.clientIp,
    body: {
      userId: state.userId,
      accountType: 'FIAT',
      currency: 'CNY',
      bizType: 'RECHARGE',
      bizOrderNo: rcNo,
      amount: 10000,
      idempotentKey: `SMOKE:DTRC:${rcNo}`,
    },
  })
  if (!ok(res)) {
    log(`recharge FAIL: ${res.json?.message || res.http}`)
    return false
  }
  summary.recharge = 'OK'
  log('recharge OK amount=10000')
  await sleep(2000)
  return true
}

async function stepDragonTiger() {
  state.balanceBefore = await fetchBalance()
  log(`balance before: available=${state.balanceBefore?.available}`)

  const idem = `dt-e2e-${Date.now()}`
  let res = await api('POST', '/api/casino/dt/place', {
    token: state.token,
    clientIp: state.clientIp,
    body: {
      tableId: 73001,
      idempotentKey: idem,
      debugSeed: CFG.debugSeed,
      bets: [
        { betType: 'DRAGON', amount: CFG.dtBet },
        { betType: 'DRAGON_ODD', amount: 10 },
      ],
    },
  })
  if (!ok(res)) {
    log(`dt place FAIL: ${res.json?.message || res.http} body=${JSON.stringify(res.json)}`)
    return false
  }

  state.dtData = res.json.data
  state.dtOrderNo = state.dtData.orderNo
  if (!state.dtOrderNo?.startsWith('DT') || !state.dtData.winner) {
    log(`dt place FAIL: orderNo=${state.dtOrderNo} winner=${state.dtData.winner}`)
    return false
  }
  log(`dt place OK orderNo=${state.dtOrderNo} dragon=${state.dtData.dragonCard} tiger=${state.dtData.tigerCard} winner=${state.dtData.winner} payout=${state.dtData.totalPayout}`)
  summary.dtPlace = 'OK'

  res = await api('GET', `/api/casino/dt/result/${state.dtOrderNo}`, { token: state.token })
  if (!ok(res)) {
    log(`dt result FAIL: ${res.json?.message || res.http}`)
    return false
  }
  log(`dt result OK winner=${res.json.data.winner}`)
  summary.dtResult = 'OK'

  res = await api('GET', '/api/casino/dt/history?tableId=73001&limit=5', { token: state.token })
  if (!ok(res) || !Array.isArray(res.json.data) || !res.json.data.length) {
    log(`dt history FAIL: ${res.json?.message || res.http}`)
  } else {
    log(`dt history OK count=${res.json.data.length}`)
    summary.dtHistory = 'OK'
  }

  const row = mysqlQuery(
    `SELECT status,settle_status,debug_seed,total_bet,total_payout,winner,dragon_card,tiger_card FROM dragontiger_order WHERE order_no='${state.dtOrderNo}' LIMIT 1`,
  )
  if (row) {
    log(`dt order DB: ${row}`)
    summary.dtOrderDb = 'OK'
  } else {
    log('dt order DB FAIL: not found')
  }

  const betItems = mysqlQuery(
    `SELECT COUNT(1) FROM dragontiger_bet_item WHERE order_no='${state.dtOrderNo}'`,
  )
  const resultRow = mysqlQuery(
    `SELECT COUNT(1) FROM dragontiger_result WHERE order_no='${state.dtOrderNo}'`,
  )
  log(`dt child tables: bet_items=${betItems} result=${resultRow}`)

  const idem2 = `dt-e2e-seed2-${Date.now()}`
  res = await api('POST', '/api/casino/dt/place', {
    token: state.token,
    clientIp: state.clientIp,
    body: {
      tableId: 73001,
      idempotentKey: idem2,
      debugSeed: CFG.debugSeed,
      bets: [{ betType: 'TIGER', amount: CFG.dtBet }],
    },
  })
  if (ok(res)) {
    state.dtData2 = res.json.data
    state.dtOrderNo2 = state.dtData2.orderNo
    if (state.dtData2.dragonCard === state.dtData.dragonCard
        && state.dtData2.tigerCard === state.dtData.tigerCard) {
      log(`dt seed repro OK dragon=${state.dtData2.dragonCard} tiger=${state.dtData2.tigerCard}`)
      summary.dtSeedRepro = 'OK'
    } else {
      log(`dt seed repro FAIL: ${state.dtData.dragonCard}/${state.dtData.tigerCard} vs ${state.dtData2.dragonCard}/${state.dtData2.tigerCard}`)
    }
  }
  return true
}

async function pollOutbox(orderNo) {
  let freezeOk = false
  let settleOk = false
  for (let i = 1; i <= CFG.pollMax; i += 1) {
    const freeze = mysqlQuery(
      `SELECT status FROM event_outbox WHERE aggregate_id='${orderNo}' AND event_type='WALLET_FREEZE' ORDER BY create_time DESC LIMIT 1`,
    )
    const settle = mysqlQuery(
      `SELECT status FROM event_outbox WHERE aggregate_id='${orderNo}' AND event_type='WALLET_SETTLE' ORDER BY create_time DESC LIMIT 1`,
    )
    log(`dt outbox poll ${i}: FREEZE=${freeze || 'N/A'} SETTLE=${settle || 'N/A'}`)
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
    const freezeLedgerId = mysqlQuery(
      `SELECT freeze_ledger_id FROM dragontiger_order WHERE order_no='${orderNo}' LIMIT 1`,
    )
    log(`wallet mq poll ${i} order=${orderNo}: freezeMq=${freezeCnt ?? '0'} betLedger=${betLedger ?? '0'} freezeLedgerId=${freezeLedgerId ?? 'null'}`)
    freezeMq = Number(freezeCnt) >= 1 || Number(betLedger) >= 1
    confirmMq = freezeLedgerId != null && freezeLedgerId !== '' && freezeLedgerId !== 'NULL'
    if (freezeMq && confirmMq) break
    await sleep(CFG.pollIntervalMs)
  }
  return { freezeMq, confirmMq }
}

async function pollMqGameEvents() {
  const o = {
    orderNo: state.dtOrderNo,
    created: 'dragontiger.round.created',
    settled: 'dragontiger.round.settled',
    createdGroup: 'dt-round-created',
    settledGroup: 'dt-round-settled',
    settledId: `${state.dtOrderNo}:settled`,
  }
  let createdOk = false
  let settledOk = false
  for (let i = 1; i <= CFG.pollMax; i += 1) {
    const c = mysqlQuery(
      `SELECT COUNT(1) FROM mq_consume_log WHERE queue_name='${o.created}' AND consumer_group='${o.createdGroup}' AND status='SUCCESS' AND message_id='${o.orderNo}'`,
    )
    const s = mysqlQuery(
      `SELECT COUNT(1) FROM mq_consume_log WHERE queue_name='${o.settled}' AND consumer_group='${o.settledGroup}' AND status='SUCCESS' AND message_id='${o.settledId}'`,
    )
    log(`dt game mq poll ${i}: created=${c ?? '0'} settled=${s ?? '0'}`)
    createdOk = Number(c) >= 1
    settledOk = Number(s) >= 1
    if (createdOk && settledOk) break
    await sleep(CFG.pollIntervalMs)
  }
  return createdOk && settledOk
}

function ledgerSignedSumSql(userId, orderFilter) {
  return `SELECT COALESCE(SUM(CASE direction WHEN 'IN' THEN amount WHEN 'UNFREEZE' THEN amount WHEN 'FREEZE' THEN -amount WHEN 'OUT' THEN CASE WHEN before_available <> after_available THEN -amount ELSE 0 END ELSE 0 END),0) FROM wallet_ledger WHERE user_id=${userId} AND (${orderFilter})`
}

function orderFilterSql(orderNos) {
  return orderNos.map((o) => `(biz_order_no='${o}' OR biz_order_no LIKE '${o}:SETTLE%')`).join(' OR ')
}

function expectedNetFromOrders(orderDatas) {
  return round4(
    orderDatas.reduce((sum, d) => sum + (Number(d.totalPayout || 0) - Number(d.totalBet || 0)), 0),
  )
}

async function runFundChecks() {
  const orders = [state.dtOrderNo, state.dtOrderNo2].filter(Boolean)
  const orderDatas = [state.dtData, state.dtData2].filter((d) => d?.orderNo)
  const expectedNet = expectedNetFromOrders(orderDatas)
  const filter = orderFilterSql(orders)
  const fc = summary.fundChecks

  // DT-FUND-01 wallet available == last ledger after_available
  const waRow = mysqlQuery(
    `SELECT wa.available_balance, wl.after_available FROM wallet_account wa LEFT JOIN (SELECT account_id, after_available, ROW_NUMBER() OVER (PARTITION BY account_id ORDER BY created_at DESC, id DESC) rn FROM wallet_ledger) wl ON wa.id=wl.account_id AND wl.rn=1 WHERE wa.user_id=${state.userId} AND wa.account_type='FIAT' AND wa.currency='CNY' LIMIT 1`,
  )
  if (waRow) {
    const [avail, ledgerAvail] = waRow.split('\t').map(Number)
    fc['DT-FUND-01'] = Math.abs(avail - ledgerAvail) < 0.01 ? 'OK' : 'FAIL'
    log(`DT-FUND-01 wallet vs last ledger: avail=${avail} ledger=${ledgerAvail} => ${fc['DT-FUND-01']}`)
  } else {
    fc['DT-FUND-01'] = 'FAIL'
  }

  // DT-FUND-02 available + frozen == ledger derived total
  const balRow = mysqlQuery(
    `SELECT wa.available_balance, wa.frozen_balance, COALESCE(ld.ledger_available,0), COALESCE(ld.ledger_frozen,0) FROM wallet_account wa LEFT JOIN (SELECT account_id, SUM(CASE direction WHEN 'IN' THEN amount WHEN 'FREEZE' THEN -amount WHEN 'UNFREEZE' THEN amount WHEN 'OUT' THEN CASE WHEN before_available<>after_available THEN -amount ELSE 0 END ELSE 0 END) ledger_available, SUM(CASE direction WHEN 'FREEZE' THEN amount WHEN 'UNFREEZE' THEN -amount ELSE 0 END) ledger_frozen FROM wallet_ledger GROUP BY account_id) ld ON wa.id=ld.account_id WHERE wa.user_id=${state.userId} AND wa.account_type='FIAT' AND wa.currency='CNY' LIMIT 1`,
  )
  if (balRow) {
    const [a, f, la, lf] = balRow.split('\t').map(Number)
    const okAvail = Math.abs(a - la) < 0.01
    const okFrozen = Math.abs(f - lf) < 0.01
    fc['DT-FUND-02'] = okAvail && okFrozen ? 'OK' : 'FAIL'
    log(`DT-FUND-02 ledger derived: wallet=${a}+${f} ledger=${la}+${lf} => ${fc['DT-FUND-02']}`)
  } else {
    fc['DT-FUND-02'] = 'FAIL'
  }

  // DT-FUND-03 CASINO_BET per order
  let betAll = true
  for (const orderNo of orders) {
    const cnt = Number(mysqlQuery(`SELECT COUNT(1) FROM wallet_ledger WHERE biz_order_no='${orderNo}' AND biz_type='CASINO_BET'`) || 0)
    log(`DT-FUND-03 ${orderNo} CASINO_BET=${cnt}`)
    if (cnt < 1) betAll = false
  }
  fc['DT-FUND-03'] = betAll ? 'OK' : 'FAIL'

  // DT-FUND-04 CASINO_SETTLE per order
  let settleAll = true
  for (const orderNo of orders) {
    const cnt = Number(mysqlQuery(`SELECT COUNT(1) FROM wallet_ledger WHERE (biz_order_no='${orderNo}' OR biz_order_no LIKE '${orderNo}:SETTLE%') AND biz_type='CASINO_SETTLE'`) || 0)
    log(`DT-FUND-04 ${orderNo} CASINO_SETTLE=${cnt}`)
    if (cnt < 1) settleAll = false
  }
  fc['DT-FUND-04'] = settleAll ? 'OK' : 'FAIL'

  // DT-FUND-05 outbox FREEZE published (all orders)
  let freezeOutbox = true
  for (const orderNo of orders) {
    const st = mysqlQuery(`SELECT status FROM event_outbox WHERE aggregate_id='${orderNo}' AND event_type='WALLET_FREEZE' ORDER BY create_time DESC LIMIT 1`)
    if (st !== 'PUBLISHED') freezeOutbox = false
  }
  fc['DT-FUND-05'] = freezeOutbox ? 'OK' : 'FAIL'
  log(`DT-FUND-05 outbox FREEZE => ${fc['DT-FUND-05']}`)

  // DT-FUND-06 outbox SETTLE published (all orders)
  let settleOutbox = true
  for (const orderNo of orders) {
    const st = mysqlQuery(`SELECT status FROM event_outbox WHERE aggregate_id='${orderNo}' AND event_type='WALLET_SETTLE' ORDER BY create_time DESC LIMIT 1`)
    if (st !== 'PUBLISHED') settleOutbox = false
  }
  fc['DT-FUND-06'] = settleOutbox ? 'OK' : 'FAIL'
  log(`DT-FUND-06 outbox SETTLE => ${fc['DT-FUND-06']}`)

  // DT-FUND-07 mq wallet freeze consumed
  let mqFreeze = true
  for (const orderNo of orders) {
    const outboxId = mysqlQuery(`SELECT id FROM event_outbox WHERE aggregate_id='${orderNo}' AND event_type='WALLET_FREEZE' AND status='PUBLISHED' ORDER BY create_time DESC LIMIT 1`)
    const cnt = outboxId
      ? Number(mysqlQuery(`SELECT COUNT(1) FROM mq_consume_log WHERE queue_name='wallet.freeze' AND consumer_group='wallet-freeze' AND status='SUCCESS' AND message_id='${outboxId}'`) || 0)
      : 0
    const betLedger = Number(mysqlQuery(`SELECT COUNT(1) FROM wallet_ledger WHERE biz_order_no='${orderNo}' AND biz_type='CASINO_BET'`) || 0)
    if (cnt < 1 && betLedger < 1) mqFreeze = false
  }
  fc['DT-FUND-07'] = mqFreeze ? 'OK' : 'FAIL'
  log(`DT-FUND-07 mq wallet freeze => ${fc['DT-FUND-07']}`)

  // DT-FUND-08 wallet delta == expected net (poll until settle)
  let walletOk = false
  let actualDelta = null
  for (let i = 1; i <= CFG.pollMax; i += 1) {
    state.balanceAfter = await fetchBalance()
    if (state.balanceBefore && state.balanceAfter) {
      actualDelta = round4(state.balanceAfter.available - state.balanceBefore.available)
      log(`DT-FUND-08 poll ${i}: delta=${actualDelta} expected=${expectedNet}`)
      if (Math.abs(actualDelta - expectedNet) <= 0.05) {
        walletOk = true
        break
      }
    }
    await sleep(CFG.pollIntervalMs)
  }
  fc['DT-FUND-08'] = walletOk ? 'OK' : 'FAIL'
  summary.walletDelta = fc['DT-FUND-08']

  // DT-FUND-09 ledger signed sum == wallet delta
  const ledgerSum = round4(Number(mysqlQuery(ledgerSignedSumSql(state.userId, filter)) || 0))
  const consistencyOk = actualDelta != null && Math.abs(ledgerSum - actualDelta) <= 0.05
  fc['DT-FUND-09'] = consistencyOk ? 'OK' : 'FAIL'
  log(`DT-FUND-09 ledger sum=${ledgerSum} wallet delta=${actualDelta} => ${fc['DT-FUND-09']}`)
  summary.ledgerConsistency = fc['DT-FUND-09']

  // DT-FUND-10 no stuck frozen balance after settle
  const frozenRaw = state.balanceAfter?.frozen
  const frozen = Number(
    frozenRaw != null
      ? frozenRaw
      : (mysqlQuery(`SELECT frozen_balance FROM wallet_account WHERE user_id=${state.userId} AND account_type='FIAT' AND currency='CNY' LIMIT 1`) || 0),
  )
  fc['DT-FUND-10'] = frozen < 0.01 ? 'OK' : 'FAIL'
  log(`DT-FUND-10 frozen_balance=${frozen} => ${fc['DT-FUND-10']}`)

  summary.ledgerCasino = fc['DT-FUND-03'] === 'OK' && fc['DT-FUND-04'] === 'OK' ? 'OK' : 'FAIL'
  return Object.values(fc).every((v) => v === 'OK')
}

async function stepFundVerification() {
  const outboxOk = await pollOutbox(state.dtOrderNo)
  summary.outboxDt = outboxOk ? 'OK' : 'FAIL'
  log(`outboxDt: ${summary.outboxDt}`)

  const { freezeMq, confirmMq } = await pollMqWallet(state.dtOrderNo)
  summary.mqWalletFreeze = freezeMq ? 'OK' : 'FAIL'
  summary.mqWalletConfirm = confirmMq ? 'OK' : 'FAIL'
  log(`mqWalletFreeze=${summary.mqWalletFreeze} mqWalletConfirm=${summary.mqWalletConfirm}`)

  const gameMqOk = await pollMqGameEvents()
  summary.mqGameEvents = gameMqOk ? 'OK' : 'FAIL'
  log(`mqGameEvents: ${summary.mqGameEvents}`)

  if (state.dtOrderNo2) {
    await pollOutbox(state.dtOrderNo2)
    await pollMqWallet(state.dtOrderNo2)
  }

  await runFundChecks()
}

function overallPass() {
  const skip = new Set(['recharge'])
  const mainOk = Object.entries(summary)
    .filter(([k]) => k !== 'fundChecks')
    .every(([k, v]) => skip.has(k) || v === 'OK' || v === 'SKIP')
  const fundOk = Object.keys(summary.fundChecks).length >= 10
    && Object.values(summary.fundChecks).every((v) => v === 'OK')
  return mainOk && fundOk
}

async function main() {
  log('=== Dragon Tiger E2E ===')
  if (!(await stepHealth())) process.exit(1)
  if (!(await stepLogin())) process.exit(1)
  if (!(await stepDragonTiger())) process.exit(1)
  await stepFundVerification()

  const pass = overallPass()
  log(`\n=== SUMMARY ${pass ? 'PASS' : 'FAIL'} ===`)
  for (const [k, v] of Object.entries(summary)) {
    if (k === 'fundChecks') {
      for (const [fk, fv] of Object.entries(v)) log(`${fk}: ${fv}`)
    } else {
      log(`${k}: ${v}`)
    }
  }

  const reportDir = resolve(ROOT, 'reports')
  mkdirSync(reportDir, { recursive: true })
  const reportPath = resolve(reportDir, `dragontiger-e2e-${Date.now()}.txt`)
  writeFileSync(reportPath, details.join('\n'), 'utf8')
  log(`report: ${reportPath}`)
  process.exit(pass ? 0 : 1)
}

main().catch((err) => {
  console.error(err)
  process.exit(1)
})
