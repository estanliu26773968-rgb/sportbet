#!/usr/bin/env node
/**
 * Generate SportBet Test Plan as XMind (.xmind) mind map.
 * Usage: node scripts/generate-test-plan-xmind.mjs
 */
import { writeFileSync, mkdirSync, readFileSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'
import { deflateRawSync } from 'node:zlib'

const __dirname = dirname(fileURLToPath(import.meta.url))
const OUT_DIR = resolve(__dirname, '../docs/test-cases')
const OUT_FILE = resolve(OUT_DIR, 'sportbet-test-plan.xmind')

let _id = 0
function tid() {
  return `topic-${++_id}`
}

/** @param {string} title @param {Array} children */
function topic(title, children = []) {
  const node = { id: tid(), title }
  if (children.length) {
    node.children = { attached: children }
  }
  return node
}

const root = topic('SportBet 测试计划', [
  topic('1. 测试范围 Test Scope', [
    topic('体育盘业务', [
      topic('胜平负 1X2'),
      topic('让分盘 Handicap'),
      topic('总分盘 Over/Under'),
      topic('滚球 Live Betting'),
      topic('赔率展示与校验'),
      topic('赛事生命周期'),
    ]),
    topic('用户与账户', [topic('注册登录 JWT'), topic('多租户隔离'), topic('RBAC权限')]),
    topic('钱包与资金', [topic('充值提现'), topic('冻结解冻'), topic('账变 ledger')]),
    topic('下注与订单', [topic('单关下注'), topic('幂等'), topic('订单状态机')]),
    topic('结算引擎', [topic('三玩法判定'), topic('走水VOID'), topic('批量结算')]),
    topic('运营活动', [topic('首充签到'), topic('邀请奖励'), topic('流水返水')]),
    topic('代理与VIP', [topic('佣金计算'), topic('等级权益')]),
    topic('管理后台', [topic('驾驶舱'), topic('资金审计'), topic('赛事管理')]),
    topic('基础设施', [topic('MQ + Outbox'), topic('风控系统'), topic('消息中心')]),
  ]),

  topic('2. 功能测试点', [
    topic('用户认证 AUTH', [
      topic('AUTH-01 注册'), topic('AUTH-02 登录'), topic('AUTH-04 多租户'), topic('AUTH-05 RBAC'),
    ]),
    topic('钱包 WAL', [
      topic('WAL-01 余额查询'), topic('WAL-02 充值'), topic('WAL-04 冻结解冻'),
      topic('WAL-05 ledger'), topic('WAL-06 并发扣款'),
    ]),
    topic('下注 BET', [
      topic('BET-01 单关成功'), topic('BET-03 赔率版本'), topic('BET-04 betType校验'),
      topic('BET-05 幂等'), topic('BET-07 封盘拒绝'),
    ]),
    topic('结算 SET', [
      topic('SET-01 1X2'), topic('SET-02 让分'), topic('SET-03 总分'),
      topic('SET-05 赢单派彩'), topic('SET-07 批量结算'),
    ]),
    topic('MQ Outbox', [
      topic('MQ-01 Outbox写入'), topic('MQ-03 消费幂等'), topic('MQ-04 失败重试'),
    ]),
  ]),

  topic('3. 业务流程', [
    topic('下注资金链路', [
      topic('选盘 → 权威赔率'),
      topic('风控评分'),
      topic('创建 bet_order PENDING'),
      topic('Outbox WALLET_FREEZE'),
      topic('MQ冻结 → FROZEN'),
      topic('ledger + audit trace'),
      topic('CONFIRMED'),
    ]),
    topic('结算链路', [
      topic('赛事结束录入比分'),
      topic('遍历未结算订单'),
      topic('1X2 / 让分 / 总分判定'),
      topic('WIN → SETTLE派彩'),
      topic('LOSE → 释放冻结'),
      topic('VOID → 退回'),
      topic('bet_order SETTLED'),
    ]),
    topic('滚球生命周期', [
      topic('NOT_STARTED 赛前盘'),
      topic('LIVE 滚球盘'),
      topic('赔率变动/封盘/解盘'),
      topic('FINISHED 结束'),
      topic('SETTLED 结算完成'),
    ]),
  ]),

  topic('4. 风险分析', [
    topic('R-01 赔率变动窗口 [高]'),
    topic('R-02 滚球封盘竞态 [高]'),
    topic('R-03 MQ半成功 [极高]'),
    topic('R-04 重复消费 [极高]'),
    topic('R-05 让分走水错误 [高]'),
    topic('R-06 跨租户泄露 [极高]'),
    topic('R-07 风控绕过 [高]'),
    topic('R-13 并发超扣 [极高]'),
  ]),

  topic('5. 测试策略', [
    topic('分层测试', [topic('单元→接口→E2E→非功能')]),
    topic('左移', [topic('结算公式CI'), topic('幂等逻辑CI')]),
    topic('右移', [topic('对账告警'), topic('MQ积压监控')]),
    topic('数据驱动', [topic('比分×玩法矩阵')]),
    topic('环境策略', [topic('DEV→STAGING→PRE-PROD')]),
    topic('三端一致', [topic('Web / App / Admin API契约')]),
  ]),

  topic('6. 模块优先级', [
    topic('P0 发布阻断', [
      topic('登录鉴权'), topic('钱包冻结扣款'), topic('下注全玩法'),
      topic('结算三玩法'), topic('MQ Outbox'), topic('五表对账'),
      topic('风控拦截'), topic('多租户'), topic('滚球betType一致'),
    ]),
    topic('P1 重要业务', [
      topic('滚球赔率封盘'), topic('赛事生命周期'), topic('充值提现'),
      topic('运营活动'), topic('Admin审计'), topic('WebSocket推送'),
    ]),
    topic('P2 增强辅助', [
      topic('代理佣金'), topic('驾驶舱'), topic('报表导出'), topic('性能压测'),
    ]),
  ]),

  topic('7. 覆盖矩阵', [
    topic('维度', [
      topic('功能'), topic('异常'), topic('边界值'), topic('数据一致性'),
      topic('权限'), topic('风控'), topic('性能'), topic('并发'), topic('安全性'),
    ]),
    topic('P0必测模块', [
      topic('钱包'), topic('下注'), topic('结算'), topic('滚球'), topic('MQ'),
    ]),
  ]),

  topic('8. 体育盘专项', [
    topic('胜平负 1X2', [
      topic('赛前主/平/客下注'), topic('结算判定'), topic('赛事取消VOID'),
      topic('赔率版本拒绝'), topic('封盘拒绝'),
    ]),
    topic('让分盘 Handicap', [
      topic('足球 -0.5'), topic('篮球 -5.5'), topic('走水VOID'),
      topic('handicap持久化'), topic('滚球让分'),
    ]),
    topic('总分盘 Over/Under', [
      topic('足球 2.5球'), topic('篮球 220.5分'), topic('整数盘走水'),
      topic('大/小下注'), topic('滚球总分'),
    ]),
    topic('滚球 Live [重点]', [
      topic('开球状态切换'),
      topic('赔率变动 + version拒绝'),
      topic('封盘 SUSPENDED/CLOSED'),
      topic('解盘恢复 OPEN'),
      topic('WS断连/重连'),
      topic('延迟封盘竞态'),
      topic('数据源异常'),
      topic('实时结算 3-5s'),
      topic('三玩法LIVE盘'),
    ]),
  ]),

  topic('9. 资金链路', [
    topic('五表一致性', [
      topic('bet_order'),
      topic('wallet_account'),
      topic('wallet_ledger'),
      topic('account_change_log'),
      topic('fund_audit_trace'),
    ]),
    topic('关键验证', [
      topic('FIN-01 下注冻结快照'),
      topic('FIN-03 赢单派彩'),
      topic('FIN-04 输单处理'),
      topic('FIN-05 走水退回'),
      topic('FIN-06 余额恒等式'),
      topic('FIN-10 MQ重复不重复扣'),
      topic('FIN-14 对账脚本GO'),
    ]),
    topic('状态转换', [
      topic('PENDING→FROZEN→CONFIRMED'),
      topic('SETTLED WIN/LOSE'),
      topic('VOID UNFREEZE'),
    ]),
  ]),

  topic('10. 自动化规划', [
    topic('冒烟 Smoke', [
      topic('smoke-test-phase1-9.mjs'),
      topic('29/29 核心链路'),
      topic('待扩展: 让分/总分/滚球/结算'),
    ]),
    topic('回归 Regression', [
      topic('REG-SPORT ~80点'), topic('REG-WALLET ~40点'),
      topic('REG-SETTLE ~60组合'), topic('REG-FINANCE ~35点'),
    ]),
    topic('接口自动化', [
      topic('Auth P0'), topic('Sportsbook P0'), topic('Wallet P0'),
      topic('Simulator P0'), topic('Activity P1'),
    ]),
    topic('UI自动化', [
      topic('Playwright Web'), topic('App H5'), topic('Admin后台'),
    ]),
    topic('压力测试', [
      topic('并发下注 100VU'), topic('WS推送 1000连接'),
      topic('MQ吞吐'), topic('批量结算10000注'),
    ]),
    topic('财务审计', [
      topic('financial-audit.mjs 14/14'),
      topic('mq-idempotency 8/8'),
    ]),
  ]),

  topic('11. 测试用例库', [
    topic('总计 339 条', [
      topic('体育盘 109'), topic('结算 80'), topic('钱包 66'),
      topic('下注 66'), topic('其他 18'),
    ]),
    topic('优先级', [topic('P0: 152'), topic('P1: 176'), topic('P2: 11')]),
    topic('自动化', [topic('Y: 316'), topic('N: 23')]),
    topic('输出文件', [
      topic('sportbet-test-cases.json'),
      topic('sportbet-test-cases.csv'),
    ]),
  ]),
])

const sheetId = 'sheet-root'
const content = [
  {
    id: sheetId,
    class: 'sheet',
    title: 'SportBet测试计划',
    rootTopic: root,
  },
]

const metadata = {
  creator: { name: 'SportBet Test Architect', version: '1.0.0' },
  activeSheetId: sheetId,
}

const manifest = {
  'file-entries': {
    'content.json': {},
    'metadata.json': {},
  },
}

function crc32(buf) {
  let c = 0xffffffff
  const table = crc32.table || (crc32.table = (() => {
    const t = new Uint32Array(256)
    for (let i = 0; i < 256; i++) {
      let c = i
      for (let k = 0; k < 8; k++) c = (c & 1) ? (0xedb88320 ^ (c >>> 1)) : (c >>> 1)
      t[i] = c >>> 0
    }
    return t
  })())
  for (let i = 0; i < buf.length; i++) c = table[(c ^ buf[i]) & 0xff] ^ (c >>> 8)
  return (c ^ 0xffffffff) >>> 0
}

function zipEntry(name, data) {
  const nameBuf = Buffer.from(name, 'utf8')
  const dataBuf = Buffer.isBuffer(data) ? data : Buffer.from(data, 'utf8')
  const compressed = deflateRawSync(dataBuf)
  const local = Buffer.alloc(30 + nameBuf.length)
  local.writeUInt32LE(0x04034b50, 0)
  local.writeUInt16LE(20, 4)
  local.writeUInt16LE(0, 6)
  local.writeUInt16LE(8, 8)
  local.writeUInt16LE(0, 10)
  local.writeUInt16LE(0, 12)
  const crc = crc32(dataBuf)
  local.writeUInt32LE(crc, 14)
  local.writeUInt32LE(compressed.length, 18)
  local.writeUInt32LE(dataBuf.length, 22)
  local.writeUInt16LE(nameBuf.length, 26)
  local.writeUInt16LE(0, 28)
  nameBuf.copy(local, 30)

  const central = Buffer.alloc(46 + nameBuf.length)
  central.writeUInt32LE(0x02014b50, 0)
  central.writeUInt16LE(20, 4)
  central.writeUInt16LE(20, 6)
  central.writeUInt16LE(0, 8)
  central.writeUInt16LE(8, 10)
  central.writeUInt16LE(0, 12)
  central.writeUInt16LE(0, 14)
  central.writeUInt32LE(crc, 16)
  central.writeUInt32LE(compressed.length, 20)
  central.writeUInt32LE(dataBuf.length, 24)
  central.writeUInt16LE(nameBuf.length, 28)
  central.writeUInt16LE(0, 30)
  central.writeUInt16LE(0, 32)
  central.writeUInt16LE(0, 34)
  central.writeUInt16LE(0, 36)
  central.writeUInt32LE(0, 38)
  central.writeUInt32LE(0, 42)
  nameBuf.copy(central, 46)

  return { local, central, compressed, offset: 0 }
}

function buildZip(entries) {
  const parts = []
  const centrals = []
  let offset = 0
  for (const [name, data] of entries) {
    const e = zipEntry(name, data)
    e.local.copy(e.local, 0)
    const localWithOffset = Buffer.concat([e.local, e.compressed])
    parts.push(localWithOffset)
    e.central.writeUInt32LE(offset, 42)
    centrals.push(e.central)
    offset += localWithOffset.length
  }
  const centralDir = Buffer.concat(centrals)
  const end = Buffer.alloc(22)
  end.writeUInt32LE(0x06054b50, 0)
  end.writeUInt16LE(0, 4)
  end.writeUInt16LE(0, 6)
  end.writeUInt16LE(entries.length, 8)
  end.writeUInt16LE(entries.length, 10)
  end.writeUInt32LE(centralDir.length, 12)
  end.writeUInt32LE(offset, 16)
  end.writeUInt16LE(0, 20)
  return Buffer.concat([...parts, centralDir, end])
}

mkdirSync(OUT_DIR, { recursive: true })

const zip = buildZip([
  ['content.json', JSON.stringify(content)],
  ['metadata.json', JSON.stringify(metadata)],
  ['manifest.json', JSON.stringify(manifest)],
])

writeFileSync(OUT_FILE, zip)

// Also export indented text outline for quick preview
function walk(node, depth = 0) {
  const lines = [`${'  '.repeat(depth)}- ${node.title}`]
  for (const child of node.children?.attached || []) {
    lines.push(...walk(child, depth + 1))
  }
  return lines
}

const outline = ['# SportBet 测试计划 思维导图大纲', '', ...walk(root)]
writeFileSync(resolve(OUT_DIR, 'sportbet-test-plan-outline.md'), outline.join('\n'), 'utf8')

console.log(`XMind: ${OUT_FILE}`)
console.log(`Outline: ${resolve(OUT_DIR, 'sportbet-test-plan-outline.md')}`)
console.log(`Topics: ${_id}`)
