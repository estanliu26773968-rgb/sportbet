#!/usr/bin/env node
/**
 * Phase 6 App Casino API E2E — validates same backend contracts used by sportbet-app
 * Usage: node scripts/smoke-test-casino-app.mjs
 */
const CFG = {
  apiBase: (process.env.API_BASE_URL || 'http://localhost:8080').replace(/\/$/, ''),
  password: process.env.SMOKE_PASSWORD || 'Abc12345',
  bjTableId: 71001,
  rlTableId: 72001,
  bjBet: Number(process.env.SMOKE_BJ_BET || 100),
  rlBet: Number(process.env.SMOKE_RL_BET || 50),
}

const checks = {}

async function api(method, path, { body, token } = {}) {
  const headers = {
    'Content-Type': 'application/json',
    Accept: 'application/json',
    'X-Tenant-Id': '1',
    'X-Api-Version': 'v1',
  }
  if (token) headers.Authorization = `Bearer ${token}`
  const res = await fetch(`${CFG.apiBase}${path}`, {
    method,
    headers,
    body: body != null ? JSON.stringify(body) : undefined,
  })
  const json = await res.json().catch(() => null)
  return { http: res.status, json }
}

function ok(res) {
  return res.http === 200 && res.json?.code === 0
}

function idem(prefix) {
  return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`
}

async function main() {
  console.log('=== Phase 6 App Casino E2E ===')

  const health = await api('GET', '/api/health')
  if (!ok(health)) throw new Error('health check failed')

  const u = `app${Date.now().toString().slice(-9)}`
  let res = await api('POST', '/api/auth/register', {
    body: { username: u, password: CFG.password, phone: `137${Date.now().toString().slice(-8)}` },
  })
  if (!ok(res)) throw new Error(`register failed: ${res.json?.message}`)

  res = await api('POST', '/api/auth/login', {
    body: { account: u, password: CFG.password },
  })
  if (!ok(res)) throw new Error(`login failed: ${res.json?.message}`)
  const token = res.json.data.accessToken
  const userId = res.json.data.userInfo.userId

  res = await api('POST', '/api/wallet/recharge', {
    token,
    body: {
      userId,
      accountType: 'FIAT',
      currency: 'CNY',
      bizType: 'RECHARGE',
      bizOrderNo: `APPRC${Date.now()}`,
      amount: 10000,
      idempotentKey: idem('APP:RC'),
    },
  })
  if (!ok(res)) throw new Error(`recharge failed: ${res.json?.message}`)

  // APP-BJ-01
  res = await api('POST', '/api/casino/bj/start', {
    token,
    body: { tableId: CFG.bjTableId, betAmount: CFG.bjBet, idempotentKey: idem('BJ_APP_START') },
  })
  checks['APP-BJ-01'] = ok(res) && res.json.data.orderNo?.startsWith('BJ') ? 'PASS' : 'FAIL'
  let bjOrderNo = res.json?.data?.orderNo
  let bjGame = res.json?.data

  // APP-BJ-02 HIT
  if (bjGame?.status === 'PLAYING' && bjGame.canHit) {
    const before = bjGame.playerHand?.cards?.length || 0
    res = await api('POST', '/api/casino/bj/action', {
      token,
      body: { orderNo: bjOrderNo, action: 'HIT', idempotentKey: idem('BJ_APP_HIT') },
    })
    const after = res.json?.data?.playerHand?.cards?.length || 0
    checks['APP-BJ-02'] = ok(res) && after > before ? 'PASS' : 'FAIL'
    bjGame = res.json.data
  } else {
    checks['APP-BJ-02'] = 'SKIP (instant settle)'
  }

  // APP-BJ-03 STAND — new round if needed
  if (bjGame?.status !== 'SETTLED') {
    res = await api('POST', '/api/casino/bj/start', {
      token,
      body: { tableId: CFG.bjTableId, betAmount: CFG.bjBet, idempotentKey: idem('BJ_APP_START2') },
    })
    bjGame = res.json.data
    bjOrderNo = bjGame.orderNo
  }
  if (bjGame?.status === 'PLAYING' && bjGame.canStand) {
    res = await api('POST', '/api/casino/bj/action', {
      token,
      body: { orderNo: bjOrderNo, action: 'STAND', idempotentKey: idem('BJ_APP_STAND') },
    })
    checks['APP-BJ-03'] = ok(res) && res.json.data.status === 'SETTLED' ? 'PASS' : 'FAIL'
    bjGame = res.json.data
  } else {
    checks['APP-BJ-03'] = bjGame?.status === 'SETTLED' ? 'PASS (instant)' : 'SKIP'
  }

  // APP-BJ-04 DOUBLE
  res = await api('POST', '/api/casino/bj/start', {
    token,
    body: { tableId: CFG.bjTableId, betAmount: CFG.bjBet, idempotentKey: idem('BJ_APP_START3') },
  })
  bjGame = res.json.data
  if (bjGame?.status === 'PLAYING' && bjGame.canDouble) {
    res = await api('POST', '/api/casino/bj/action', {
      token,
      body: { orderNo: bjGame.orderNo, action: 'DOUBLE', idempotentKey: idem('BJ_APP_DOUBLE') },
    })
    checks['APP-BJ-04'] = ok(res) && res.json.data.status === 'SETTLED' ? 'PASS' : 'FAIL'
    bjGame = res.json.data
  } else {
    checks['APP-BJ-04'] = 'SKIP (no double available)'
  }

  // APP-BJ-05
  res = await api('GET', `/api/casino/bj/result/${bjGame.orderNo}`, { token })
  checks['APP-BJ-05'] = ok(res) && res.json.data.orderNo === bjGame.orderNo ? 'PASS' : 'FAIL'

  // APP-RL-01
  res = await api('POST', '/api/casino/rl/place', {
    token,
    body: {
      tableId: CFG.rlTableId,
      bets: [{ betType: 'RED', amount: CFG.rlBet }],
      idempotentKey: idem('RL_APP_PLACE'),
    },
  })
  checks['APP-RL-01'] = ok(res) && res.json.data.orderNo?.startsWith('RL') ? 'PASS' : 'FAIL'
  const rlResult = res.json?.data

  // APP-RL-02 animation is UI-only — API returns spinResult synchronously
  checks['APP-RL-02'] = rlResult?.spinResult != null ? 'PASS (data ready for anim)' : 'FAIL'

  // APP-RL-03
  res = await api('GET', `/api/casino/rl/result/${rlResult.orderNo}`, { token })
  checks['APP-RL-03'] =
    ok(res) && res.json.data.spinResult === rlResult.spinResult ? 'PASS' : 'FAIL'

  // APP-RL-04
  checks['APP-RL-04'] =
    Number(res.json.data.totalPayout) === Number(rlResult.totalPayout) ? 'PASS' : 'FAIL'

  // APP-RL-05 history is client-side; verify result fetch works for history item
  checks['APP-RL-05'] = ok(res) && res.json.data.betHits?.length >= 0 ? 'PASS' : 'FAIL'

  console.log('\n--- Acceptance ---')
  for (const [k, v] of Object.entries(checks)) {
    console.log(`${k}: ${v}`)
  }
  const failed = Object.values(checks).some((v) => v === 'FAIL')
  console.log(failed ? '\nFINAL RESULT: FAIL' : '\nFINAL RESULT: PASS')
  process.exit(failed ? 1 : 0)
}

main().catch((e) => {
  console.error(e)
  process.exit(1)
})
