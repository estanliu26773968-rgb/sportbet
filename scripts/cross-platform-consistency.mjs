#!/usr/bin/env node
/**
 * Cross-platform consistency CI — SSOT strict mode.
 *
 * Flow:
 *   health gate → login → snapshot(SSOT) → bet → snapshot → eventTrace → WS reconcile → report
 *
 * Env:
 *   CONSISTENCY_SSOT_MODE=strict  — no client-aggregate fallback (default when CI=true)
 *   GIT_COMMIT                    — optional build lock check
 *   API_BASE_URL / WS_ODDS_URL
 */
import crypto from 'node:crypto'
import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath, pathToFileURL } from 'node:url'
import { createPinia, setActivePinia } from 'pinia'

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const root = path.resolve(__dirname, '..')
const sharedRoot = path.join(root, 'packages', 'sportbet-shared')
const reportDir = path.join(root, 'docs', 'consistency-reports')

const SSOT_STRICT = process.env.CONSISTENCY_SSOT_MODE === 'strict'
  || process.env.CI === 'true'
  || process.env.CI === '1'

const memory = new Map()
const testPlatform = {
  getStorage: (k) => memory.get(k) ?? '',
  setStorage: (k, v) => (v == null || v === '' ? memory.delete(k) : memory.set(k, String(v))),
  removeStorage: (k) => memory.delete(k),
  toast: () => {},
  navigateToLogin: () => {},
  getCurrentPath: () => '',
  onAppShow: () => () => {},
  scheduleFrame: (cb) => setTimeout(cb, 16),
  cancelFrame: (id) => clearTimeout(id),
  delay: (ms) => new Promise((r) => setTimeout(r, ms)),
  isDev: () => true,
  getApiBaseUrl: () => process.env.API_BASE_URL || 'http://localhost:8080/api',
  resolveWsOddsUrl: () => process.env.WS_ODDS_URL || 'ws://localhost:8080/ws/odds',
}

const { initPlatform } = await import(pathToFileURL(path.join(sharedRoot, 'platform/index.js')).href)
const { useUserStore } = await import(pathToFileURL(path.join(sharedRoot, 'stores/user.js')).href)
const { useWalletStore } = await import(pathToFileURL(path.join(sharedRoot, 'stores/wallet.js')).href)
const { useOddsStore } = await import(pathToFileURL(path.join(sharedRoot, 'stores/odds.js')).href)
const sportsbookApi = await import(pathToFileURL(path.join(sharedRoot, 'api/sportsbook.js')).href)
const paymentApi = await import(pathToFileURL(path.join(sharedRoot, 'api/payment.js')).href)
const request = (await import(pathToFileURL(path.join(sharedRoot, 'utils/request.js')).href)).default
const {
  createCrossPlatformValidator,
  assertSnapshotHealth,
  fetchUserStateSnapshotStrict,
  fetchBetTraceStrict,
  assertBetLifecycleComplete,
  buildStoreProjection,
  reconcileOddsStoreFromSnapshot,
  clearConsistencyLogBuffer,
  renderConsistencyHtmlReport,
  buildFailureSummary,
  SNAPSHOT_SOURCE_SSOT,
} = await import(pathToFileURL(path.join(sharedRoot, 'consistency/index.js')).href)
const { getWsManager } = await import(pathToFileURL(path.join(sharedRoot, 'websocket/wsManager.js')).href)

initPlatform(testPlatform)
setActivePinia(createPinia())

const ACCOUNT = process.env.CONSISTENCY_ACCOUNT || `cp${String(Date.now()).slice(-9)}`
const PASSWORD = process.env.CONSISTENCY_PASSWORD || 'Abc12345'
const MATCH_ID = Number(process.env.CONSISTENCY_MATCH_ID || 50001)
const STAKE = Number(process.env.CONSISTENCY_STAKE || 10)
const SNAPSHOT_OPTS = { betPageSize: 20, matchPageSize: 10, ledgerSize: 20, oddsMatchIds: String(MATCH_ID) }

const validator = createCrossPlatformValidator()
const suiteResults = []
const reports = {}

function record(name, passed, detail = '') {
  suiteResults.push({ name, passed, detail })
  console.log(`[${passed ? 'PASS' : 'FAIL'}] ${name}${detail ? ` — ${detail}` : ''}`)
}

function hmacSign(key, content) {
  return crypto.createHmac('sha256', key).update(content).digest('hex')
}

async function ensureLogin(userStore) {
  try {
    await userStore.register({ username: ACCOUNT, password: PASSWORD })
  } catch { /* exists */ }
  await userStore.login({ account: ACCOUNT, password: PASSWORD })
}

async function ensureBalance(walletStore) {
  await walletStore.fetchFiatBalance()
  if ((Number(walletStore.availableBalance) || 0) >= STAKE + 1) return
  const ts = Date.now()
  const rechargeRes = await paymentApi.createRecharge({
    channelCode: 'ALIPAY',
    amount: '100.0000',
    idempotentKey: `CP_${ts}`,
  })
  const orderNo = rechargeRes.data.data.orderNo
  const callbackTs = String(Date.now())
  const sign = hmacSign(
    'sportbet-alipay-secret-key',
    `amount=100&merchantNo=MCH_ALIPAY&orderNo=${orderNo}&status=SUCCESS&thirdOrderNo=CP_THIRD_${callbackTs}&timestamp=${callbackTs}`,
  )
  await request.post('/third/payment/callback', {
    merchantNo: 'MCH_ALIPAY',
    orderNo,
    thirdOrderNo: `CP_THIRD_${callbackTs}`,
    amount: '100',
    status: 'SUCCESS',
    timestamp: callbackTs,
    sign,
  }, { baseURL: 'http://localhost:8080', silent: true })
  await testPlatform.delay(1200)
  await walletStore.fetchFiatBalance()
}

/** SSOT fetch — strict in CI, throws on fallback need */
async function fetchSsot() {
  return fetchUserStateSnapshotStrict(SNAPSHOT_OPTS)
}

async function waitWsConnected(wsManager, ms = 8000) {
  if (wsManager.isConnected()) return true
  return new Promise((resolve) => {
    const timer = setTimeout(() => resolve(wsManager.isConnected()), ms)
    const off = wsManager.onStatusChange((s) => {
      if (s === 'connected') {
        clearTimeout(timer)
        off()
        resolve(true)
      }
    })
  })
}

async function waitOddsDrift(oddsStore, matchId, ms = 10000) {
  const before = JSON.stringify(oddsStore.getOddsForMatch(matchId))
  const start = Date.now()
  while (Date.now() - start < ms) {
    await testPlatform.delay(300)
    if (JSON.stringify(oddsStore.getOddsForMatch(matchId)) !== before) return true
  }
  return false
}

function writeReports(payload) {
  fs.mkdirSync(reportDir, { recursive: true })
  const ts = Date.now()
  const jsonPath = path.join(reportDir, `consistency-${ts}.json`)
  const htmlPath = path.join(reportDir, `consistency-${ts}.html`)
  fs.writeFileSync(jsonPath, JSON.stringify(payload, null, 2), 'utf8')
  fs.writeFileSync(htmlPath, renderConsistencyHtmlReport(payload), 'utf8')
  console.log(`\nJSON Report: ${jsonPath}`)
  console.log(`HTML Report: ${htmlPath}`)
  return { jsonPath, htmlPath }
}

async function main() {
  clearConsistencyLogBuffer()
  console.log('=== Cross-Platform Consistency CI (SSOT) ===')
  console.log(`Mode: ${SSOT_STRICT ? 'STRICT (no fallback)' : 'lenient'}`)
  console.log(`Account: ${ACCOUNT}\n`)

  if (!SSOT_STRICT) {
    console.warn('[WARN] CONSISTENCY_SSOT_MODE!=strict — CI should set strict mode')
  }

  // Step 0: Snapshot health gate
  let healthGate
  try {
    healthGate = await assertSnapshotHealth({
      expectedGitCommit: process.env.GIT_COMMIT || undefined,
    })
    record('Snapshot health gate', true, `${healthGate.health.buildVersion} @ ${healthGate.health.gitCommit}`)
  } catch (err) {
    record('Snapshot health gate', false, err.message)
    const payload = {
      runAt: new Date().toISOString(),
      account: ACCOUNT,
      suiteResults,
      reports,
      healthGate: { ready: false, error: err.message },
      failureSummary: err.message,
    }
    writeReports(payload)
    process.exit(1)
  }

  const userStore = useUserStore()
  const walletStore = useWalletStore()
  const oddsStore = useOddsStore()
  const wsManager = getWsManager()

  await ensureLogin(userStore)
  record('登录', Boolean(userStore.token))
  await ensureBalance(walletStore)

  // Step 1: Dual SSOT fetch — simulates Web + App reading same authoritative source
  const ssotWeb = await fetchSsot()
  const ssotApp = await fetchSsot()
  record('SSOT source=server-ssot', ssotWeb.source === SNAPSHOT_SOURCE_SSOT && ssotApp.source === SNAPSHOT_SOURCE_SSOT)

  reports.preBetSsot = validator.validate({
    label: 'pre-bet-ssot-web-vs-app',
    web: ssotWeb,
    app: ssotApp,
    checks: ['wallet', 'ledger', 'bets', 'odds', 'meta'],
  })
  record('Pre-bet SSOT Web/App parity', reports.preBetSsot.passed)

  // Step 2: Web bet
  const oddsRes = await sportsbookApi.getOdds(MATCH_ID)
  const oddsList = oddsRes.data.data ?? []
  oddsStore.seedOdds(MATCH_ID, oddsList)
  const betOdd = oddsList.find((o) => o.status === 0 && o.betType === 'PRE_MATCH')
    || oddsList.find((o) => o.status === 0)
  if (!betOdd) throw new Error('No open odds for bet')

  const balanceBefore = Number(walletStore.availableBalance) || 0
  const betType = betOdd.betType === 'LIVE' ? 'LIVE' : 'PRE_MATCH'
  const betRes = await sportsbookApi.placeBet({
    betType,
    totalStake: STAKE,
    selections: [{ oddsId: betOdd.oddsId, oddsValue: betOdd.odds, oddsVersion: betOdd.version }],
    idempotentKey: `CP_BET_${Date.now()}`,
  })
  const orderNo = betRes.data.data.orderNo
  record('Web 下注', Boolean(orderNo), orderNo)
  await walletStore.fetchFiatBalance()

  // Step 3: Post-bet SSOT
  const ssotPostBet = await fetchSsot()
  reports.postBetSsot = validator.validate({
    label: 'post-bet-ssot-vs-pre-wallet',
    web: ssotWeb,
    app: ssotPostBet,
    checks: ['bets'],
    orderNo,
  })
  record('Post-bet 注单写入 SSOT', (ssotPostBet.bets?.records ?? []).some((b) => String(b.orderNo) === String(orderNo)))

  const balanceAfter = Number(walletStore.availableBalance) || 0
  record('钱包扣款', balanceAfter <= balanceBefore - STAKE + 0.01, `${balanceBefore} → ${balanceAfter}`)

  reports.walletVsSsot = validator.validate({
    label: 'store-wallet-vs-ssot',
    web: buildStoreProjection({ userStore, walletStore, oddsStore, matchIds: [MATCH_ID] }),
    app: ssotPostBet,
    checks: ['wallet'],
  })
  record('Store 钱包 vs SSOT', reports.walletVsSsot.passed)

  // Step 4: Bet lifecycle event trace
  const eventTrace = await fetchBetTraceStrict(orderNo, SNAPSHOT_OPTS)
  try {
    assertBetLifecycleComplete(eventTrace, orderNo)
    record('Bet lifecycle trace', true, eventTrace.map((e) => e.phase).join(' → '))
  } catch (err) {
    record('Bet lifecycle trace', false, err.message)
  }

  reports.eventTraceVsSnapshot = validator.validate({
    label: 'eventTrace-in-snapshot',
    web: { eventTrace: ssotPostBet.eventTrace ?? [] },
    app: { eventTrace },
    checks: ['eventTrace'],
    orderNo,
  })
  record('Event trace vs snapshot.eventTrace', reports.eventTraceVsSnapshot.passed)

  // Step 5: WS + reconcile vs SSOT
  wsManager.connect()
  record('WebSocket 已连接', await waitWsConnected(wsManager), wsManager.getStatus())

  oddsStore.seedOdds(MATCH_ID, (await sportsbookApi.getOdds(MATCH_ID)).data.data ?? [])
  const wsMoved = await waitOddsDrift(oddsStore, MATCH_ID, 12000)
  record('WS 赔率变化', wsMoved, wsMoved ? 'store updated' : '12s idle')

  const ssotWs = await fetchSsot()
  reconcileOddsStoreFromSnapshot(oddsStore, ssotWs)
  reports.wsReconcile = validator.validateClientAgainstServer({
    label: 'ws-reconcile-store-vs-ssot',
    clientSnapshot: buildStoreProjection({ userStore, walletStore, oddsStore, matchIds: [MATCH_ID] }),
    serverSnapshot: ssotWs,
    matchId: MATCH_ID,
    checks: ['odds'],
  })
  record('WS reconcile vs SSOT', reports.wsReconcile.passed)

  wsManager.forceDisconnect()
  await testPlatform.delay(500)
  wsManager.connect()
  record('WS 断线重连', await waitWsConnected(wsManager))

  const ssotReconnect = await fetchSsot()
  reconcileOddsStoreFromSnapshot(oddsStore, ssotReconnect)
  reports.postReconnect = validator.validate({
    label: 'post-reconnect-ssot-stability',
    web: ssotPostBet,
    app: ssotReconnect,
    checks: ['wallet', 'bets', 'odds'],
  })
  record('重连后 SSOT 稳定', reports.postReconnect.passed)

  wsManager.forceDisconnect()
  await userStore.logout()
  record('退出登录 Token 清除', !memory.get('sportbet:access_token'))

  const failureSummary = buildFailureSummary(suiteResults, reports)
  const payload = {
    runAt: new Date().toISOString(),
    mode: SSOT_STRICT ? 'strict' : 'lenient',
    account: ACCOUNT,
    orderNo,
    suiteResults,
    reports,
    healthGate,
    buildInfo: {
      buildVersion: healthGate.health.buildVersion,
      gitCommit: healthGate.health.gitCommit,
      schemaVersion: healthGate.health.schemaVersion,
    },
    failureSummary,
  }
  writeReports(payload)

  const failed = suiteResults.filter((r) => !r.passed).length
  console.log(`\n=== ${suiteResults.length - failed}/${suiteResults.length} passed ===`)
  if (failureSummary) {
    console.error('\n--- Failure Summary ---\n' + failureSummary)
  }
  process.exit(failed > 0 ? 1 : 0)
}

main().catch((err) => {
  console.error('Consistency CI failed:', err)
  process.exit(2)
})
