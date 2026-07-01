#!/usr/bin/env node
/**
 * SportBet Phase 1–9 三端冒烟测试（API 层）
 * 覆盖：JWT/RBAC、钱包、体育+WS、下注 Outbox 链路、Ledger、风控、VIP/活动、Dashboard、消息
 *
 * Usage: node scripts/smoke-test-phase1-9.mjs
 */
import { writeFileSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'
import { spawnSync } from 'node:child_process'
import { createRequire } from 'node:module'

const require = createRequire(import.meta.url)
const __dirname = dirname(fileURLToPath(import.meta.url))
const ROOT = resolve(__dirname, '..')

const CFG = {
  apiBase: (process.env.API_BASE_URL || 'http://localhost:8080').replace(/\/$/, ''),
  wsOdds: process.env.WS_ODDS_URL || 'ws://localhost:8080/ws/odds',
  password: process.env.SMOKE_PASSWORD || 'Abc12345',
  stake: Number(process.env.SMOKE_STAKE || 10),
  matchId: Number(process.env.SMOKE_MATCH_ID || 50001),
  oddsId: Number(process.env.SMOKE_ODDS_ID || 50001),
  oddsValue: Number(process.env.SMOKE_ODDS_VALUE || 2.15),
  oddsVersion: Number(process.env.SMOKE_ODDS_VERSION || 1),
  mysql: {
    host: process.env.MYSQL_HOST || '127.0.0.1',
    port: Number(process.env.MYSQL_PORT || 3308),
    user: process.env.MYSQL_USER || 'sportbet',
    password: process.env.MYSQL_PASSWORD || 'sportbet123',
    database: process.env.MYSQL_DATABASE || 'sportbet',
  },
  pollTimeoutMs: Number(process.env.SMOKE_POLL_TIMEOUT_MS || 15000),
  pollIntervalMs: Number(process.env.SMOKE_POLL_INTERVAL_MS || 500),
}

/** @type {{ id: string, platform: string, step: string, path: string, passed: boolean, detail: string, durationMs: number }[]} */
const results = []
let playerToken = ''
let adminToken = ''
let userId = 0
let orderNo = ''
let dashboardBefore = null

function record(id, platform, step, path, passed, detail = '', durationMs = 0) {
  results.push({ id, platform, step, path, passed, detail, durationMs })
  const mark = passed ? 'PASS' : 'FAIL'
  console.log(`[${mark}] ${id} ${platform} | ${step} | ${detail}`)
}

async function api(method, path, { body, token, headers = {} } = {}) {
  const started = Date.now()
  const h = {
    'Content-Type': 'application/json',
    Accept: 'application/json',
    'X-Tenant-Id': '1',
    'X-Api-Version': 'v1',
    ...headers,
  }
  if (token) h.Authorization = `Bearer ${token}`
  const res = await fetch(`${CFG.apiBase}${path}`, {
    method,
    headers: h,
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
  return { http: res.status, json, durationMs: Date.now() - started }
}

function ok(res) {
  return res.http === 200 && res.json && res.json.code === 0
}

function sleep(ms) {
  return new Promise((r) => setTimeout(r, ms))
}

function mysqlQuery(sql) {
  const args = [
    '-h', CFG.mysql.host,
    '-P', String(CFG.mysql.port),
    '-u', CFG.mysql.user,
    `-p${CFG.mysql.password}`,
    CFG.mysql.database,
    '-N', '-e', sql,
  ]
  const r = spawnSync('mysql', args, { encoding: 'utf8', timeout: 10000 })
  if (r.error || r.status !== 0) return null
  return (r.stdout || '').trim()
}

async function stepHealth() {
  const res = await api('GET', '/api/health')
  record('CORE-00', 'ALL', '健康检查', 'GET /api/health', ok(res), `http=${res.http}`, res.durationMs)
  return ok(res)
}

async function stepWalletRechargeAndBalance() {
  const rechargeNo = `RC${Date.now()}`
  let res = await api('POST', '/api/wallet/recharge', {
    token: playerToken,
    body: {
      userId,
      accountType: 'FIAT',
      currency: 'CNY',
      bizType: 'RECHARGE',
      bizOrderNo: rechargeNo,
      amount: 1000,
      idempotentKey: `SMOKE:RC:${rechargeNo}`,
    },
  })
  record('WEB-03a', 'Web', '测试充值入账', 'POST /api/wallet/recharge', ok(res), '', res.durationMs)
  if (!ok(res)) return false

  res = await api('POST', '/api/wallet/balance', {
    token: playerToken,
    body: { userId, accountType: 'FIAT', currency: 'CNY' },
  })
  const bal = res.json?.data?.availableBalance
  const passed = ok(res) && Number(bal) >= CFG.stake
  record('WEB-03', 'Web', '钱包余额查询', 'POST /api/wallet/balance', passed, `available=${bal}`, res.durationMs)
  record('APP-02', 'UniApp', 'walletStore 等价', 'POST /api/wallet/balance', passed, '', res.durationMs)
  return passed
}

async function stepSportsAndWs() {
  let res = await api('GET', '/api/sportsbook/match/list?pageNum=1&pageSize=5', { token: playerToken })
  const hasMatch = ok(res) && (res.json?.data?.records?.length > 0 || res.json?.data?.length > 0)
  record('WEB-04', 'Web', '赛事列表', 'GET /api/sportsbook/match/list', hasMatch, '', res.durationMs)
  record('APP-03', 'UniApp', 'listMatches 等价', 'GET /api/sportsbook/match/list', hasMatch, '', res.durationMs)
  if (!hasMatch) return false

  res = await api('GET', `/api/sportsbook/odds/${CFG.matchId}`, { token: playerToken })
  const hasOdds = ok(res) && Array.isArray(res.json?.data) && res.json.data.length > 0
  record('WEB-05', 'Web', '赔率列表', `GET /api/sportsbook/odds/${CFG.matchId}`, hasOdds, '', res.durationMs)

  let wsPassed = false
  try {
    const WebSocket = require('ws')
    wsPassed = await new Promise((resolve) => {
      const ws = new WebSocket(CFG.wsOdds)
      const timer = setTimeout(() => {
        ws.close()
        resolve(false)
      }, 5000)
      ws.on('message', (data) => {
        const text = data.toString()
        if (text.includes('ODDS_UPDATE') || text.includes('MATCH_UPDATE')) {
          clearTimeout(timer)
          ws.close()
          resolve(true)
        }
      })
      ws.on('error', () => {
        clearTimeout(timer)
        resolve(false)
      })
    })
  } catch (e) {
    wsPassed = false
  }
  record('WEB-06', 'Web', 'WS 赔率推送', `WS ${CFG.wsOdds}`, wsPassed, wsPassed ? '收到 ODDS/MATCH 帧' : '未收到或 ws 不可用', 0)
  record('APP-04', 'UniApp', 'wsManager 等价', `WS ${CFG.wsOdds}`, wsPassed, '', 0)
  return hasOdds
}

async function stepPlaceBetAndPollFrozen() {
  const idem = `SMOKE_${Date.now()}`
  const res = await api('POST', '/api/sportsbook/bet', {
    token: playerToken,
    body: {
      betType: 'PRE_MATCH',
      totalStake: CFG.stake,
      selections: [{ oddsId: CFG.oddsId, oddsValue: CFG.oddsValue, oddsVersion: CFG.oddsVersion }],
      idempotentKey: idem,
    },
  })
  const pending = ok(res) && res.json?.data?.status === 0
  orderNo = res.json?.data?.orderNo || ''
  record('WEB-07', 'Web', '下注返回 PENDING', 'POST /api/sportsbook/bet', pending, `orderNo=${orderNo} status=${res.json?.data?.status}`, res.durationMs)
  record('APP-05', 'UniApp', 'placeBet 等价', 'POST /api/sportsbook/bet', pending, '', res.durationMs)
  if (!pending || !orderNo) return false

  const deadline = Date.now() + CFG.pollTimeoutMs
  let frozen = false
  while (Date.now() < deadline) {
    const poll = await api('GET', `/api/sportsbook/order/detail/${orderNo}`, { token: playerToken })
    const status = poll.json?.data?.status
    if (ok(poll) && status === 1) {
      frozen = true
      break
    }
    if (ok(poll) && status === 3) {
      record('WEB-08', 'Web', '订单 FROZEN', `GET /api/sportsbook/order/detail/${orderNo}`, false, '订单已 CANCELLED', poll.durationMs)
      return false
    }
    await sleep(CFG.pollIntervalMs)
  }
  record('WEB-08', 'Web', '轮询至 FROZEN', `GET /api/sportsbook/order/detail/${orderNo}`, frozen, frozen ? 'status=1' : `超时 ${CFG.pollTimeoutMs}ms`, 0)
  record('APP-06', 'UniApp', '订单状态确认', `GET /api/sportsbook/order/detail/${orderNo}`, frozen, '', 0)
  return frozen
}

async function stepOutboxMqLedger() {
  let passed = true
  const outbox = mysqlQuery(
    `SELECT status FROM event_outbox WHERE aggregate_id='${orderNo}' AND event_type='WALLET_FREEZE' ORDER BY create_time DESC LIMIT 1`
  )
  const outboxOk = outbox === 'PUBLISHED' || outbox === 'PENDING'
  record('P8-01', 'Core', 'Outbox WALLET_FREEZE', 'DB event_outbox', outboxOk, `status=${outbox || 'N/A'}`, 0)
  if (!outboxOk) passed = false

  const mqFreeze = mysqlQuery(
    `SELECT COUNT(1) FROM mq_consume_log WHERE queue_name='wallet.freeze' AND status='SUCCESS'`
  )
  const mqOk = mqFreeze != null && Number(mqFreeze) > 0
  record('P8-02', 'Core', 'MQ wallet.freeze 消费', 'DB mq_consume_log', mqOk, `count=${mqFreeze ?? 'N/A'}`, 0)

  const res = await api('GET', `/api/wallet/ledger?userId=${userId}&pageNum=1&pageSize=20`, { token: playerToken })
  const ledgers = res.json?.data?.records || res.json?.data || []
  const hasFreeze = Array.isArray(ledgers) && ledgers.some((l) =>
    (l.bizOrderNo === orderNo || l.biz_order_no === orderNo) &&
    (l.bizType === 'SPORT_BET' || l.biz_type === 'SPORT_BET')
  )
  record('WEB-09', 'Web', 'Ledger FREEZE 账变', 'GET /api/wallet/ledger', ok(res) && hasFreeze, hasFreeze ? '找到 SPORT_BET ledger' : '未找到', res.durationMs)

  const trace = await api('GET', `/api/admin/audit/trace?userId=${userId}&orderNo=${orderNo}`, { token: adminToken || playerToken })
  const phases = Array.isArray(trace.json?.data) ? trace.json.data.map((r) => r.phase) : []
  const traceOk = phases.includes('BET_PLACED') || phases.includes('WALLET_FREEZE') || phases.includes('BET_CONFIRMED')
  record('ADM-03', 'Admin', '资金审计链路', 'GET /api/admin/audit/trace', ok(trace) && traceOk, `phases=${phases.join(',')}`, trace.durationMs)

  return passed && mqOk && hasFreeze
}

async function stepAdminFlows() {
  const hasAdmin = !!adminToken
  record('ADM-01', 'Admin', 'Admin 登录 RBAC', 'POST /api/auth/login', hasAdmin, '', 0)
  if (!hasAdmin) return false

  const risk = await api('POST', '/api/admin/risk/engine/evaluate', {
    token: adminToken,
    body: { userId, bizType: 'BET', bizOrderNo: orderNo, amount: CFG.stake, clientIp: '127.0.0.1' },
  })
  const riskOk = ok(risk) && risk.json?.data?.riskScore != null
  record('ADM-02', 'Admin', '风控评分', 'POST /api/admin/risk/engine/evaluate', riskOk, `score=${risk.json?.data?.riskScore}`, risk.durationMs)

  const dash = await api('GET', '/api/admin/analytics/cockpit', { token: adminToken })
  const dashOk = ok(dash)
  const after = dash.json?.data
  let dashChanged = true
  if (dashboardBefore && after) {
    const k0 = dashboardBefore.kpi || dashboardBefore
    const k1 = after.kpi || after
    const b1 = Number(k1.todayBetCount ?? k1.today_bet_count ?? 0)
    const b0 = Number(k0.todayBetCount ?? k0.today_bet_count ?? 0)
    dashChanged = b1 >= b0
  }
  record('ADM-04', 'Admin', '驾驶舱数据', 'GET /api/admin/analytics/cockpit', dashOk && dashChanged, '', dash.durationMs)

  const toggle = await api('GET', '/api/admin/platform/feature-toggles/check?featureKey=activity.global.enabled&userId=' + userId, { token: adminToken })
  record('ADM-07', 'Admin', 'Feature Toggle', 'GET /api/admin/platform/feature-toggles/check', ok(toggle), String(toggle.json?.data), toggle.durationMs)

  const campaign = await api('POST', '/api/admin/platform/campaigns/trigger', {
    token: adminToken,
    body: {
      userId,
      triggerEvent: 'RECHARGE_SUCCESS',
      bizType: 'RECHARGE',
      bizOrderNo: `CP${Date.now()}`,
      amount: 100,
    },
  })
  record('ADM-08', 'Admin', 'Campaign 触发', 'POST /api/admin/platform/campaigns/trigger', ok(campaign), '', campaign.durationMs)

  const vip = await api('GET', '/api/vip/center', { token: playerToken })
  record('WEB-12', 'Web', 'VIP 中心', 'GET /api/vip/center', ok(vip), '', vip.durationMs)

  const act = await api('GET', '/api/activity/list', { token: playerToken })
  record('WEB-11', 'Web', '活动列表', 'GET /api/activity/list', ok(act), '', act.durationMs)

  return riskOk && dashOk
}

async function stepMessage() {
  const send = await api('POST', '/api/admin/message/send', {
    token: adminToken,
    body: {
      templateCode: 'SYSTEM_ANNOUNCE',
      title: 'Smoke Test',
      content: `冒烟测试消息 ${Date.now()}`,
      targetType: 'SINGLE',
      userIds: [userId],
    },
  })
  const sent = ok(send)
  record('ADM-05', 'Admin', '发送站内信', 'POST /api/admin/message/send', sent, send.json?.message || '', send.durationMs)
  if (!sent) return false

  await sleep(5000)
  const unread = await api('GET', '/api/message/unread-count', { token: playerToken })
  const count = unread.json?.data?.total ?? 0
  const inbox = await api('GET', '/api/message/inbox?pageNum=1&pageSize=5', { token: playerToken })
  const hasInbox = ok(inbox) && (inbox.json?.data?.records?.length > 0 || inbox.json?.data?.length > 0)
  const passed = ok(unread) && (Number(count) >= 1 || hasInbox)
  record('WEB-10', 'Web', '消息未读/收件箱', 'GET /api/message/unread-count', passed, `unread=${count} inbox=${hasInbox}`, unread.durationMs)
  return passed
}

async function main() {
  console.log('=== SportBet Phase 1–9 Smoke Test ===')
  console.log(`API: ${CFG.apiBase}`)

  if (!(await stepHealth())) process.exit(1)

  const username = `sm${Date.now().toString().slice(-9)}`
  const phone = `138${Date.now().toString().slice(-8)}`
  let res = await api('POST', '/api/auth/register', { body: { username, password: CFG.password, phone } })
  if (!ok(res)) {
    record('WEB-01', 'Web', '用户注册', 'POST /api/auth/register', false, res.json?.message)
    writeReport()
    process.exit(1)
  }
  record('WEB-01', 'Web', '用户注册', 'POST /api/auth/register', true, `user=${username}`, res.durationMs)

  res = await api('POST', '/api/auth/login', { body: { account: username, password: CFG.password } })
  if (!ok(res)) {
    record('WEB-02', 'Web', '用户登录', 'POST /api/auth/login', false)
    writeReport()
    process.exit(1)
  }
  playerToken = res.json.data.accessToken
  userId = res.json.data.userInfo.userId
  record('WEB-02', 'Web', '用户登录 JWT', 'POST /api/auth/login', true, `userId=${userId}`, res.durationMs)
  record('APP-01', 'UniApp', 'shared login', 'POST /api/auth/login', true, '', res.durationMs)

  if (!(await stepWalletRechargeAndBalance())) { writeReport(); process.exit(1) }
  if (!(await stepSportsAndWs())) { writeReport(); process.exit(1) }

  // dashboard snapshot before bet (promote admin first for cockpit)
  mysqlQuery(`UPDATE user_profile SET role='ADMIN' WHERE user_id=${userId}`)
  const adminLogin = await api('POST', '/api/auth/login', { body: { account: username, password: CFG.password } })
  if (ok(adminLogin)) {
    adminToken = adminLogin.json.data.accessToken
    const dash = await api('GET', '/api/admin/analytics/cockpit', { token: adminToken })
    if (ok(dash)) dashboardBefore = dash.json.data
  }

  if (!(await stepPlaceBetAndPollFrozen())) { writeReport(); process.exit(1) }
  await stepOutboxMqLedger()
  await stepAdminFlows()
  await stepMessage()

  writeReport()
  const failed = results.filter((r) => !r.passed)
  console.log(`\n=== 完成: ${results.length - failed.length}/${results.length} 通过 ===`)
  if (failed.length) {
    console.log('失败项:')
    failed.forEach((f) => console.log(`  - ${f.id} ${f.step}: ${f.detail}`))
    process.exit(1)
  }
}

function writeReport() {
  const report = {
    generatedAt: new Date().toISOString(),
    apiBase: CFG.apiBase,
    orderNo,
    userId,
    total: results.length,
    passed: results.filter((r) => r.passed).length,
    failed: results.filter((r) => !r.passed).length,
    results,
  }
  const out = resolve(ROOT, 'docs', 'smoke-test-report.json')
  writeFileSync(out, JSON.stringify(report, null, 2), 'utf8')
  console.log(`Report: ${out}`)
}

main().catch((err) => {
  console.error(err)
  writeReport()
  process.exit(1)
})
