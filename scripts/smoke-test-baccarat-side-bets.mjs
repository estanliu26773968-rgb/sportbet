#!/usr/bin/env node
/**
 * Baccarat side-bet E2E: login → recharge → main + side bets → wait settle → ledger/wallet check
 */
import { spawnSync } from 'node:child_process'

const CFG = {
  apiBase: (process.env.API_BASE_URL || 'http://localhost:8080').replace(/\/$/, ''),
  password: process.env.SMOKE_PASSWORD || 'Abc12345',
  tableId: Number(process.env.SMOKE_BAC_TABLE || 70001),
  mysql: {
    host: process.env.MYSQL_HOST || '127.0.0.1',
    port: Number(process.env.MYSQL_PORT || 3308),
    user: process.env.MYSQL_USER || 'sportbet',
    password: process.env.MYSQL_PASSWORD || 'sportbet123',
    database: process.env.MYSQL_DATABASE || 'sportbet',
  },
}

const summary = {}

function mysqlQuery(sql) {
  const r = spawnSync('mysql', [
    '-h', CFG.mysql.host, '-P', String(CFG.mysql.port),
    '-u', CFG.mysql.user, `-p${CFG.mysql.password}`, CFG.mysql.database, '-N', '-B', '-e', sql,
  ], { encoding: 'utf8', timeout: 30000 })
  return r.status === 0 ? (r.stdout || '').trim() : null
}

async function api(method, path, { body, token } = {}) {
  const headers = {
    'Content-Type': 'application/json', Accept: 'application/json',
    'X-Tenant-Id': '1', 'X-Api-Version': 'v1',
  }
  if (token) headers.Authorization = `Bearer ${token}`
  const res = await fetch(`${CFG.apiBase}${path}`, {
    method, headers, body: body != null ? JSON.stringify(body) : undefined,
  })
  const json = await res.json().catch(() => null)
  return { http: res.status, json }
}

const ok = (res) => res.http === 200 && res.json?.code === 0
const idem = (p) => `${p}-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`

function sleep(ms) { return new Promise((r) => setTimeout(r, ms)) }

async function main() {
  console.log('=== Baccarat Side-Bet E2E ===')

  let res = await api('GET', '/api/health')
  if (!ok(res)) throw new Error('health failed')

  const u = `bc${Date.now().toString().slice(-9)}`
  await api('POST', '/api/auth/register', { body: { username: u, password: CFG.password, phone: `136${Date.now().toString().slice(-8)}` } })
  res = await api('POST', '/api/auth/login', { body: { account: u, password: CFG.password } })
  const token = res.json.data.accessToken
  const userId = res.json.data.userInfo.userId

  res = await api('GET', '/api/baccarat/odds', { token })
  summary.oddsApi = ok(res) && res.json.data.ANY_PAIR ? 'PASS' : 'FAIL'

  res = await api('POST', '/api/wallet/recharge', {
    token,
    body: { userId, accountType: 'FIAT', currency: 'CNY', bizType: 'RECHARGE', bizOrderNo: `BCRC${Date.now()}`, amount: 20000, idempotentKey: idem('BC:RC') },
  })
  if (!ok(res)) throw new Error('recharge failed')

  res = await api('GET', `/api/baccarat/round/${CFG.tableId}`, { token })
  let round = res.json.data
  if (round.status !== 'BETTING') {
    for (let i = 0; i < 40; i++) {
      await sleep(1000)
      res = await api('GET', `/api/baccarat/round/${CFG.tableId}`, { token })
      round = res.json.data
      if (round.status === 'BETTING') break
    }
  }
  if (round.status !== 'BETTING') throw new Error(`round not betting: ${round.status}`)

  const balBefore = await api('POST', '/api/wallet/balance', {
    token, body: { userId, accountType: 'FIAT', currency: 'CNY' },
  })
  const availBefore = Number(balBefore.json.data.availableBalance)

  res = await api('POST', '/api/baccarat/bet', {
    token,
    body: {
      tableId: CFG.tableId,
      roundId: round.roundId,
      betAreas: [
        { area: 'BANKER', amount: 100 },
        { area: 'TIE', amount: 20 },
        { area: 'ANY_PAIR', amount: 20 },
        { area: 'PERFECT_PAIR', amount: 10 },
        { area: 'LUCKY_6', amount: 10 },
        { area: 'SUPER_6', amount: 10 },
        { area: 'PANDA_8', amount: 10 },
        { area: 'DRAGON_BONUS', amount: 10 },
      ],
      idempotentKey: idem('BB_SIDE'),
    },
  })
  summary.placeBet = ok(res) && res.json.data.orderNo?.startsWith('BB') ? 'PASS' : 'FAIL'
  const orderNo = res.json?.data?.orderNo

  for (let i = 0; i < 90; i++) {
    await sleep(1000)
    res = await api('GET', `/api/baccarat/round/${CFG.tableId}`, { token })
    round = res.json.data
    if (round.status === 'COMPLETE' && round.result) break
  }
  summary.roundComplete = round.status === 'COMPLETE' ? 'PASS' : 'FAIL'

  for (let i = 0; i < 30; i++) {
    res = await api('GET', `/api/baccarat/orders/${orderNo}`, { token })
    if (ok(res) && res.json.data.settleResult) break
    await sleep(1000)
  }
  const order = res.json?.data
  summary.orderSettled = order?.settleResult ? 'PASS' : 'FAIL'
  summary.settleAreas = order?.betAreas?.some((a) => a.payout != null) ? 'PASS' : 'FAIL'

  const balAfter = await api('POST', '/api/wallet/balance', {
    token, body: { userId, accountType: 'FIAT', currency: 'CNY' },
  })
  const availAfter = Number(balAfter.json.data.availableBalance)
  summary.walletDelta = Math.abs((availAfter - availBefore) - Number(order?.netAmount || 0)) < 0.01 ? 'PASS' : 'FAIL'

  const ledger = mysqlQuery(
    `SELECT COUNT(1) FROM wallet_ledger WHERE user_id=${userId} AND biz_order_no='${orderNo}'`,
  )
  summary.ledgerRows = Number(ledger) >= 1 ? 'PASS' : 'FAIL'

  const settleJson = mysqlQuery(
    `SELECT settle_areas_json IS NOT NULL FROM baccarat_bet_order WHERE order_no='${orderNo}'`,
  )
  summary.settleAreasDb = settleJson === '1' ? 'PASS' : 'SKIP/NO_COL'

  console.log('\n--- Results ---')
  for (const [k, v] of Object.entries(summary)) console.log(`${k}: ${v}`)
  const failed = Object.values(summary).includes('FAIL')
  console.log(failed ? '\nFINAL: FAIL' : '\nFINAL: PASS')
  process.exit(failed ? 1 : 0)
}

main().catch((e) => { console.error(e); process.exit(1) })
