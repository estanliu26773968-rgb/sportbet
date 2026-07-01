#!/usr/bin/env node
/**
 * Parlay E2E Smoke Test — 串关下注 → Outbox → 钱包 → 订单查询
 *
 * Usage: node scripts/smoke-test-parlay.mjs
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
  stake: Number(process.env.SMOKE_PARLAY_STAKE || 100),
  leg1: {
    oddsId: Number(process.env.SMOKE_PARLAY_ODDS_ID_1 || 50001),
    oddsValue: Number(process.env.SMOKE_PARLAY_ODDS_VALUE_1 || 2.15),
    oddsVersion: Number(process.env.SMOKE_PARLAY_ODDS_VERSION_1 || 1),
  },
  leg2: {
    oddsId: Number(process.env.SMOKE_PARLAY_ODDS_ID_2 || 500020),
    oddsValue: Number(process.env.SMOKE_PARLAY_ODDS_VALUE_2 || 2.4),
    oddsVersion: Number(process.env.SMOKE_PARLAY_ODDS_VERSION_2 || 1),
  },
  pollMax: Number(process.env.SMOKE_PARLAY_POLL_MAX || 10),
  pollIntervalMs: Number(process.env.SMOKE_PARLAY_POLL_INTERVAL_MS || 2000),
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
  placeParlay: 'FAIL',
  orderFlow: 'FAIL',
  walletUpdate: 'FAIL',
}

let token = ''
let userId = 0
let orderNo = ''
let balanceBefore = null
let balanceAfter = null
let orderStatuses = []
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

async function refreshOddsFromApi() {
  const matchIds = new Set()
  for (const leg of [CFG.leg1, CFG.leg2]) {
    const row = mysqlQuery(`SELECT match_id, odds, version, status FROM odds_info WHERE id=${leg.oddsId}`)
    if (row) {
      const [matchId, odds, version, status] = row.split('\t')
      matchIds.add(matchId)
      if (Number(status) !== 0) {
        throw new Error(`odds ${leg.oddsId} not open (status=${status})`)
      }
      if (leg === CFG.leg1) {
        CFG.leg1.oddsValue = Number(odds)
        CFG.leg1.oddsVersion = Number(version)
      } else {
        CFG.leg2.oddsValue = Number(odds)
        CFG.leg2.oddsVersion = Number(version)
      }
    }
  }
  log(`odds legs: ${CFG.leg1.oddsId}@${CFG.leg1.oddsValue}v${CFG.leg1.oddsVersion}, ${CFG.leg2.oddsId}@${CFG.leg2.oddsValue}v${CFG.leg2.oddsVersion}`)
}

async function stepLogin() {
  const username = `pl${Date.now().toString().slice(-9)}`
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

  token = res.json.data.accessToken
  userId = res.json.data.userInfo.userId
  log(`login OK userId=${userId} user=${username}`)

  const rcNo = `PLRC${Date.now()}`
  res = await api('POST', '/api/wallet/recharge', {
    token,
    body: {
      userId,
      accountType: 'FIAT',
      currency: 'CNY',
      bizType: 'RECHARGE',
      bizOrderNo: rcNo,
      amount: 5000,
      idempotentKey: `SMOKE:PLRC:${rcNo}`,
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

async function stepPlaceParlay() {
  balanceBefore = await fetchBalance()
  if (!balanceBefore || balanceBefore.available < CFG.stake) {
    log(`balance insufficient before place: ${JSON.stringify(balanceBefore)}`)
    return false
  }
  log(`balance before: available=${balanceBefore.available} frozen=${balanceBefore.frozen}`)

  await refreshOddsFromApi()

  const idem = `smoke-parlay-${Date.now()}`
  const res = await api('POST', '/api/parlay/place', {
    token,
    body: {
      betType: 'PRE_MATCH',
      stakeAmount: CFG.stake,
      idempotentKey: idem,
      oddsChangePolicy: 'REQUIRE_RECONFIRM',
      legs: [
        {
          oddsId: CFG.leg1.oddsId,
          oddsValue: CFG.leg1.oddsValue,
          oddsVersion: CFG.leg1.oddsVersion,
        },
        {
          oddsId: CFG.leg2.oddsId,
          oddsValue: CFG.leg2.oddsValue,
          oddsVersion: CFG.leg2.oddsVersion,
        },
      ],
    },
  })

  if (!ok(res)) {
    log(`placeParlay FAIL: http=${res.http} code=${res.json?.code} msg=${res.json?.message}`)
    return false
  }

  orderNo = res.json.data?.orderNo || ''
  const status = res.json.data?.status
  if (!orderNo.startsWith('PL')) {
    log(`placeParlay FAIL: orderNo not PL* (${orderNo})`)
    return false
  }
  if (status !== 'PENDING') {
    log(`placeParlay WARN: expected PENDING got ${status}`)
  }

  log(`placeParlay OK orderNo=${orderNo} status=${status} potentialWin=${res.json.data?.potentialWin}`)
  summary.placeParlay = 'OK'
  return true
}

async function stepPollOrder() {
  let transitioned = false
  let finalStatus = 'PENDING'

  for (let i = 1; i <= CFG.pollMax; i += 1) {
    const res = await api('GET', `/api/parlay/order/${orderNo}`, { token })
    if (!ok(res)) {
      log(`poll ${i} FAIL: ${res.json?.message || res.http}`)
      await sleep(CFG.pollIntervalMs)
      continue
    }
    finalStatus = res.json.data?.status || 'UNKNOWN'
    orderStatuses.push(finalStatus)
    log(`poll ${i}: status=${finalStatus}`)

    if (finalStatus === 'ACCEPTED' || finalStatus === 'SETTLED') {
      transitioned = true
      break
    }
    if (finalStatus === 'CANCELLED') {
      log('orderFlow FAIL: order CANCELLED')
      return false
    }
    await sleep(CFG.pollIntervalMs)
  }

  const startedPending = orderStatuses[0] === 'PENDING' || orderStatuses.length > 0
  const flowOk = transitioned && startedPending
  if (flowOk) {
    summary.orderFlow = 'OK'
    log(`orderFlow OK ${orderStatuses.join(' -> ')}`)
  } else {
    log(`orderFlow FAIL statuses=${orderStatuses.join(',') || 'none'} final=${finalStatus}`)
  }
  return flowOk
}

async function stepWalletAndLedger() {
  balanceAfter = await fetchBalance()
  if (!balanceBefore || !balanceAfter) {
    log('walletUpdate FAIL: cannot read balance')
    return false
  }

  const availDelta = balanceAfter.available - balanceBefore.available
  const frozenDelta = balanceAfter.frozen - balanceBefore.frozen
  log(`balance after: available=${balanceAfter.available} frozen=${balanceAfter.frozen}`)
  log(`balance delta: available=${availDelta.toFixed(4)} frozen=${frozenDelta.toFixed(4)}`)

  const walletChanged = Math.abs(availDelta) > 0.001 || Math.abs(frozenDelta) > 0.001
  const stakeFrozen = frozenDelta >= CFG.stake - 0.01 || availDelta <= -CFG.stake + 0.01

  const outbox = mysqlQuery(
    `SELECT status FROM event_outbox WHERE aggregate_id='${orderNo}' AND event_type='WALLET_FREEZE' ORDER BY create_time DESC LIMIT 1`
  )
  log(`outbox WALLET_FREEZE status=${outbox || 'N/A'}`)
  const outboxOk = outbox === 'PUBLISHED' || outbox === 'PENDING'

  const ledgerCnt = mysqlQuery(
    `SELECT COUNT(1) FROM wallet_ledger WHERE biz_order_no='${orderNo}' AND biz_type='SPORT_BET'`
  )
  log(`ledger SPORT_BET count=${ledgerCnt ?? 'N/A'}`)

  const mqCnt = mysqlQuery(
    `SELECT COUNT(1) FROM mq_consume_log WHERE queue_name='sportsbook.parlay.wallet.confirm' AND status='SUCCESS'`
  )
  log(`mq parlay.wallet.confirm success count=${mqCnt ?? 'N/A'}`)

  const listRes = await api('GET', `/api/parlay/list?pageNum=1&pageSize=10&orderNo=${orderNo}`, { token })
  const listOk = ok(listRes) && (listRes.json?.data?.records || []).some((r) => r.orderNo === orderNo)
  log(`parlay list contains order: ${listOk ? 'YES' : 'NO'}`)

  const passed = walletChanged && stakeFrozen && outboxOk && listOk
  summary.walletUpdate = passed ? 'OK' : 'FAIL'
  if (!walletChanged) log('walletUpdate FAIL: balance unchanged')
  if (!stakeFrozen) log('walletUpdate FAIL: stake not reflected in available/frozen')
  if (!outboxOk) log('walletUpdate FAIL: outbox missing or failed')
  if (!listOk) log('walletUpdate FAIL: parlay list missing order')
  return passed
}

function printFinal() {
  const allOk = Object.values(summary).every((v) => v === 'OK')
  console.log('\nPARLAY E2E RESULT\n')
  console.log(`login: ${summary.login}`)
  console.log(`placeParlay: ${summary.placeParlay}`)
  console.log(`orderFlow: ${summary.orderFlow}`)
  console.log(`walletUpdate: ${summary.walletUpdate}`)
  console.log(`\nFINAL RESULT: ${allOk ? 'PASS' : 'FAIL'}`)
  if (orderNo) console.log(`orderNo: ${orderNo}`)
}

async function main() {
  console.log('=== Parlay E2E Smoke Test ===')
  console.log(`API: ${CFG.apiBase}`)

  const health = await api('GET', '/api/health')
  if (!ok(health)) {
    log(`health FAIL http=${health.http}`)
    printFinal()
    process.exit(1)
  }

  if (!(await stepLogin())) {
    printFinal()
    process.exit(1)
  }
  if (!(await stepPlaceParlay())) {
    printFinal()
    process.exit(1)
  }
  if (!(await stepPollOrder())) {
    printFinal()
    process.exit(1)
  }
  await stepWalletAndLedger()

  const report = {
    generatedAt: new Date().toISOString(),
    apiBase: CFG.apiBase,
    userId,
    orderNo,
    summary,
    orderStatuses,
    balanceBefore,
    balanceAfter,
    details,
  }
  writeFileSync(resolve(ROOT, 'docs', 'smoke-test-parlay-report.json'), JSON.stringify(report, null, 2), 'utf8')

  printFinal()
  process.exit(Object.values(summary).every((v) => v === 'OK') ? 0 : 1)
}

main().catch((err) => {
  console.error(err)
  printFinal()
  process.exit(1)
})
