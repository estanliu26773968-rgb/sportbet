#!/usr/bin/env node
/**
 * SportBet APP MVP smoke test — mirrors @sportbet/shared code paths used by sportbet-app.
 * Run: node scripts/app-smoke-test.mjs
 */
import { pathToFileURL } from 'node:url'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const root = path.resolve(__dirname, '..')
const sharedRoot = path.join(root, 'packages', 'sportbet-shared')

const memory = new Map()

const testPlatform = {
  getStorage(key) {
    return memory.get(key) ?? ''
  },
  setStorage(key, value) {
    if (value == null || value === '') {
      memory.delete(key)
      return
    }
    memory.set(key, String(value))
  },
  removeStorage(key) {
    memory.delete(key)
  },
  toast(_msg, _type) {},
  navigateToLogin() {},
  getCurrentPath() {
    return ''
  },
  onAppShow(_handler) {
    return () => {}
  },
  scheduleFrame(cb) {
    return setTimeout(cb, 16)
  },
  cancelFrame(id) {
    clearTimeout(id)
  },
  delay(ms) {
    return new Promise((resolve) => setTimeout(resolve, ms))
  },
  isDev() {
    return true
  },
  getApiBaseUrl() {
    return process.env.API_BASE_URL || 'http://localhost:8080/api'
  },
  resolveWsOddsUrl() {
    return process.env.WS_ODDS_URL || 'ws://localhost:8080/ws/odds'
  },
}

const { initPlatform } = await import(pathToFileURL(path.join(sharedRoot, 'platform/index.js')).href)
const { useUserStore } = await import(pathToFileURL(path.join(sharedRoot, 'stores/user.js')).href)
const { useWalletStore } = await import(pathToFileURL(path.join(sharedRoot, 'stores/wallet.js')).href)
const { useOddsStore } = await import(pathToFileURL(path.join(sharedRoot, 'stores/odds.js')).href)
const sportsbookApi = await import(pathToFileURL(path.join(sharedRoot, 'api/sportsbook.js')).href)
const { getWsManager } = await import(pathToFileURL(path.join(sharedRoot, 'websocket/wsManager.js')).href)
const { getToken, clearAuth } = await import(pathToFileURL(path.join(sharedRoot, 'utils/storage.js')).href)
const { createPinia, setActivePinia } = await import('pinia')

initPlatform(testPlatform)
setActivePinia(createPinia())

const crypto = await import('node:crypto')

const ACCOUNT = process.env.SMOKE_ACCOUNT || `ap${String(Date.now()).slice(-9)}`
const PASSWORD = process.env.SMOKE_PASSWORD || 'Abc12345'
const MATCH_ID = Number(process.env.SMOKE_MATCH_ID || 50001)
const STAKE = Number(process.env.SMOKE_STAKE || 10)

/** @type {{ module: string, check: string, passed: boolean, detail: string }[]} */
const results = []

function record(module, check, passed, detail = '') {
  results.push({ module, check, passed, detail })
  const icon = passed ? 'PASS' : 'FAIL'
  console.log(`[${icon}] ${module} | ${check}${detail ? ` — ${detail}` : ''}`)
}

async function ensureLogin(userStore) {
  try {
    await userStore.register({ username: ACCOUNT, password: PASSWORD })
  } catch {
    // user may already exist
  }
  try {
    await userStore.login({ account: ACCOUNT, password: PASSWORD })
    return true
  } catch (err) {
    record('登录', '能否正常登录', false, err?.message || String(err))
    return false
  }
}

function hmacSign(apiKey, content) {
  return crypto.createHmac('sha256', apiKey).update(content).digest('hex')
}

async function ensureBalance(walletStore, userStore, minAmount = 100) {
  const current = Number(walletStore.availableBalance) || 0
  if (current >= minAmount) {
    return true
  }
  const paymentApi = await import(pathToFileURL(path.join(sharedRoot, 'api/payment.js')).href)
  const request = (await import(pathToFileURL(path.join(sharedRoot, 'utils/request.js')).href)).default
  const ts = Date.now()
  const amount = '100.0000'
  try {
    const rechargeRes = await paymentApi.createRecharge({
      channelCode: 'ALIPAY',
      amount,
      idempotentKey: `APP_SMOKE_${ts}`,
    })
    const orderNo = rechargeRes.data.data?.orderNo
    if (!orderNo) {
      return false
    }
    const callbackTs = String(Date.now())
    const merchantNo = 'MCH_ALIPAY'
    const thirdOrderNo = `SMOKE_THIRD_${callbackTs}`
    const plainAmount = '100'
    const status = 'SUCCESS'
    const content = `amount=${plainAmount}&merchantNo=${merchantNo}&orderNo=${orderNo}&status=${status}&thirdOrderNo=${thirdOrderNo}&timestamp=${callbackTs}`
    const sign = hmacSign('sportbet-alipay-secret-key', content)
    await request.post('/third/payment/callback', {
      merchantNo,
      orderNo,
      thirdOrderNo,
      amount: plainAmount,
      status,
      timestamp: callbackTs,
      sign,
    }, {
      baseURL: testPlatform.getApiBaseUrl().replace(/\/api$/, ''),
      silent: true,
    })
    await testPlatform.delay(1500)
    await walletStore.fetchFiatBalance()
    return Number(walletStore.availableBalance) >= minAmount
  } catch (err) {
    console.warn('[recharge] failed:', err?.message || err)
    return false
  }
}

function waitWsConnected(wsManager, timeoutMs = 8000) {
  return new Promise((resolve) => {
    if (wsManager.isConnected()) {
      resolve(true)
      return
    }
    const timer = setTimeout(() => {
      off?.()
      resolve(wsManager.isConnected())
    }, timeoutMs)
    const off = wsManager.onStatusChange((status) => {
      if (status === 'connected') {
        clearTimeout(timer)
        off?.()
        resolve(true)
      }
    })
  })
}

function waitAnyOddsUpdate(oddsStore, matchId, timeoutMs = 12000) {
  const snapshot = () => oddsStore.getOddsForMatch(matchId).map((o) => `${o.oddsId}:${o.odds}:${o.version}`).join('|')
  const initial = snapshot()
  return new Promise((resolve) => {
    const start = Date.now()
    const timer = setInterval(() => {
      const current = snapshot()
      if (current !== initial && current.length > 0) {
        clearInterval(timer)
        resolve({ changed: true, detail: 'match odds updated via WS' })
        return
      }
      if (Date.now() - start >= timeoutMs) {
        clearInterval(timer)
        resolve({ changed: false, detail: '12s内无 WS 赔率变化' })
      }
    }, 200)
  })
}

async function main() {
  console.log('=== SportBet APP Smoke Test ===')
  console.log(`API: ${testPlatform.getApiBaseUrl()}`)
  console.log(`WS:  ${testPlatform.resolveWsOddsUrl()}`)
  console.log(`Account: ${ACCOUNT}\n`)

  const userStore = useUserStore()
  const walletStore = useWalletStore()
  const oddsStore = useOddsStore()
  const wsManager = getWsManager()

  // 1. Login
  const loggedIn = await ensureLogin(userStore)
  record(
    '登录',
    '能否正常登录',
    loggedIn && Boolean(userStore.token),
    loggedIn ? `token=${userStore.token.slice(0, 16)}...` : '',
  )
  if (!loggedIn) {
    printSummary()
    process.exit(1)
  }
  await walletStore.fetchFiatBalance()
  await ensureBalance(walletStore, userStore, STAKE + 1)
  await walletStore.fetchFiatBalance()
  const hasBalance = walletStore.availableBalance !== null
  record(
    '首页',
    '是否显示余额',
    hasBalance,
    hasBalance ? `可用余额=${walletStore.availableBalance} CNY` : '余额为空',
  )
  const balanceBefore = Number(walletStore.availableBalance) || 0

  // 3. Sports matches
  let matchCount = 0
  try {
    const res = await sportsbookApi.listMatches({ pageNum: 1, pageSize: 10 })
    matchCount = res.data.data?.total ?? res.data.data?.records?.length ?? 0
    const records = res.data.data?.records ?? []
    if (records.length) {
      oddsStore.retainMatches(records.map((m) => m.matchId))
    }
  } catch (err) {
    record('体育', '是否拉到赛事', false, err?.message || String(err))
  }
  record('体育', '是否拉到赛事', matchCount > 0, `total=${matchCount}`)

  // 4. WebSocket connected
  wsManager.connect()
  const wsOk = await waitWsConnected(wsManager)
  record(
    'WebSocket',
    '是否显示已连接',
    wsOk,
    `status=${wsManager.getStatus()}`,
  )

  // Load odds for target match
  let betOdd = null
  try {
    const oddsRes = await sportsbookApi.getOdds(MATCH_ID)
    const list = oddsRes.data.data ?? []
    oddsStore.seedOdds(MATCH_ID, list)
    betOdd = list.find((o) => o.status === 0 && o.betType === 'PRE_MATCH')
      || list.find((o) => o.status === 0)
  } catch (err) {
    record('BetSlip', '是否能下注', false, `拉取赔率失败: ${err?.message}`)
  }

  // 5. Odds real-time change
  if (betOdd?.oddsId) {
    const oddsResult = await waitAnyOddsUpdate(oddsStore, MATCH_ID, 12000)
    record(
      '赔率',
      '是否实时变化',
      oddsResult.changed,
      oddsResult.detail,
    )
  } else {
    record('赔率', '是否实时变化', false, '无可用 oddsId')
  }

  // 6. BetSlip place bet
  let orderNo = ''
  if (betOdd) {
    try {
      // Re-fetch authoritative odds (same as BetSlip.vue)
      const fresh = await sportsbookApi.getOdds(MATCH_ID)
      const list = fresh.data.data ?? []
      const apiOdd = list.find((o) => o.oddsId === betOdd.oddsId) || list[0]
      if (!apiOdd || (apiOdd.status !== 0 && apiOdd.status !== undefined)) {
        record('BetSlip', '是否能下注', false, `盘口不可投 status=${apiOdd?.status}`)
      } else if (balanceBefore < STAKE) {
        record('BetSlip', '是否能下注', false, `余额不足 ${balanceBefore} < ${STAKE}`)
      } else {
        const idempotentKey = `SMOKE_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`
        const betType = apiOdd.betType === 'LIVE' ? 'LIVE' : 'PRE_MATCH'
        const betRes = await sportsbookApi.placeBet({
          betType,
          totalStake: STAKE,
          selections: [{
            oddsId: apiOdd.oddsId,
            oddsValue: apiOdd.odds,
            oddsVersion: apiOdd.version,
          }],
          idempotentKey,
        })
        orderNo = betRes.data.data?.orderNo || ''
        record('BetSlip', '是否能下注', Boolean(orderNo), orderNo ? `orderNo=${orderNo}` : '')
      }
    } catch (err) {
      const detail = err?.message || err?.response?.data?.message || String(err)
      record('BetSlip', '是否能下注', false, detail)
    }
  }

  // 7. Wallet refresh
  await walletStore.fetchFiatBalance()
  const balanceAfter = Number(walletStore.availableBalance) || 0
  const balanceChanged = orderNo ? balanceAfter <= balanceBefore - STAKE + 0.01 : false
  record(
    '钱包',
    '是否刷新余额',
    walletStore.availableBalance !== null && (orderNo ? balanceChanged : true),
    orderNo
      ? `${balanceBefore} → ${balanceAfter}`
      : `当前=${walletStore.availableBalance}`,
  )

  // 8. Orders
  let foundOrder = false
  try {
    const orderRes = await sportsbookApi.listOrders({ pageNum: 1, pageSize: 20 })
    const records = orderRes.data.data?.records ?? []
    foundOrder = orderNo ? records.some((o) => o.orderNo === orderNo) : records.length >= 0
    record(
      '注单',
      '是否生成记录',
      orderNo ? foundOrder : !orderNo,
      orderNo
        ? (foundOrder ? `找到 ${orderNo}` : `未找到 ${orderNo}`)
        : '下注未成功，跳过',
    )
  } catch (err) {
    record('注单', '是否生成记录', false, err?.message || String(err))
  }

  // 9. Logout clears token
  wsManager.forceDisconnect()
  await userStore.logout()
  const tokenAfterLogout = getToken()
  record(
    '退出登录',
    '是否清除 Token',
    !tokenAfterLogout,
    tokenAfterLogout ? `残留 token=${tokenAfterLogout.slice(0, 12)}...` : 'Token 已清除',
  )

  // Verify 401 after logout
  try {
    await sportsbookApi.listOrders({ pageNum: 1, pageSize: 1, silent: true })
    record('退出登录', '登出后 API 拒绝访问', false, '仍返回 200')
  } catch {
    record('退出登录', '登出后 API 拒绝访问', true, '401/403')
  }

  printSummary()
  const failed = results.filter((r) => !r.passed).length
  process.exit(failed > 0 ? 1 : 0)
}

function printSummary() {
  console.log('\n=== Summary ===')
  const passed = results.filter((r) => r.passed).length
  console.log(`${passed}/${results.length} passed`)
  const failed = results.filter((r) => !r.passed)
  if (failed.length) {
    console.log('\nFailed:')
    failed.forEach((r) => console.log(`  - [${r.module}] ${r.check}: ${r.detail}`))
  }
}

main().catch((err) => {
  console.error('Smoke test crashed:', err)
  process.exit(2)
})
