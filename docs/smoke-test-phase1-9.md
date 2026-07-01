# SportBet Phase 1–9 三端冒烟测试设计

## 目标

验证 **Web 前台 / UniApp 移动端 / Admin 后台** 在 **MQ + Outbox + Ledger 强一致架构** 下，Phase 1–9 核心链路可运行。

**前置条件：**

| 依赖 | 地址 | 说明 |
|------|------|------|
| API | `http://localhost:8080` | `sportbet-api` |
| MySQL | `localhost:3308` | 已执行 `01–21-init-*.sql` |
| Redis | `localhost:6380` | 锁/限流/缓存 |
| RabbitMQ | `localhost:5672` | Outbox relay + wallet consumer |
| Web 前台 | `http://localhost:5173` | 可选 UI 验证 |
| Admin | `http://localhost:5174` | 可选 UI 验证 |
| UniApp H5 | `http://localhost:5175` | 可选 UI 验证 |

**通用 Header：**

```
Authorization: Bearer {accessToken}
X-Tenant-Id: 1
X-Api-Version: v1
Content-Type: application/json
```

---

## 一、三端测试用例表

### A. Web 前台（sportbet-web）

| ID | 模块 | 用例 | 对应接口/页面 | Phase |
|----|------|------|---------------|-------|
| WEB-01 | 认证 | 用户注册 | `POST /api/auth/register` | P1 |
| WEB-02 | 认证 | 用户登录获取 JWT | `POST /api/auth/login` | P1/P6 |
| WEB-03 | 钱包 | 查询余额 | `POST /api/wallet/balance` | P2 |
| WEB-04 | 体育 | 赛事列表 | `GET /api/sportsbook/match/list` | P3 |
| WEB-05 | 体育 | 赔率列表 | `GET /api/sportsbook/odds/{matchId}` | P3 |
| WEB-06 | 体育 | WS 赔率推送 | `ws://localhost:8080/ws/odds` | P3 |
| WEB-07 | 下注 | 提交下注（返回 PENDING） | `POST /api/sportsbook/bet` | P8 |
| WEB-08 | 下注 | 轮询订单至 FROZEN | `GET /api/sportsbook/order/detail/{orderNo}` | P8 |
| WEB-09 | 钱包 | 账变流水含 FREEZE | `GET /api/wallet/ledger?userId=` | P2/P8 |
| WEB-10 | 消息 | 收件箱未读数 | `GET /api/message/unread-count` | P5 |
| WEB-11 | 活动 | 活动列表可访问 | `GET /api/activity/list` | P4/P9 |
| WEB-12 | VIP | VIP 中心 | `GET /api/vip/center` | P4 |

### B. UniApp 移动端（sportbet-app / @sportbet/shared）

| ID | 模块 | 用例 | 对应接口/共享层 | Phase |
|----|------|------|-----------------|-------|
| APP-01 | 认证 | shared `userStore.login()` | `POST /api/auth/login` | P1 |
| APP-02 | 钱包 | shared `walletStore.fetchBalance()` | `POST /api/wallet/balance` | P2 |
| APP-03 | 体育 | shared `sportsbookApi.listMatches()` | `GET /api/sportsbook/match/list` | P3 |
| APP-04 | 体育 | shared `wsManager` 连接赔率 WS | `ws://localhost:8080/ws/odds` | P3 |
| APP-05 | 下注 | shared `placeBet()` 异步链路 | `POST /api/sportsbook/bet` | P8 |
| APP-06 | 下注 | 订单状态 PENDING→FROZEN | `GET /api/sportsbook/order/detail/{orderNo}` | P8 |
| APP-07 | 消息 | 消息页未读角标 | `GET /api/message/unread-count` | P5 |
| APP-08 | 个人 | 下注记录列表 | `GET /api/sportsbook/order/list` | P3/P8 |
| APP-09 | 租户 | 带 `X-Tenant-Id` 请求 | 全部 API + Header | P9 |
| APP-10 | i18n | `Accept-Language: en_US` | 错误文案走 i18n | P9 |

> **一键脚本：** `npm run test:app:smoke`（`scripts/app-smoke-test.mjs`）覆盖 APP-01–06。

### C. Admin 后台（sportbet-admin-web）

| ID | 模块 | 用例 | 对应接口 | Phase |
|----|------|------|----------|-------|
| ADM-01 | 认证 | Admin 登录 + RBAC | `POST /api/auth/login` + `userInfo.permissions` | P1/P6 |
| ADM-02 | 风控 | 风控评分引擎 | `POST /api/admin/risk/engine/evaluate` | P7/P8 |
| ADM-03 | 审计 | 资金审计链路 | `GET /api/admin/audit/trace?userId=&orderNo=` | P8 |
| ADM-04 | 驾驶舱 | 下注前后指标变化 | `GET /api/admin/analytics/cockpit` | P6 |
| ADM-05 | 消息 | 发送站内信 | `POST /api/admin/message/send` | P5 |
| ADM-06 | 消息 | 发送日志可查 | `GET /api/admin/message/log/list` | P5 |
| ADM-07 | 平台 | 功能开关检查 | `GET /api/admin/platform/feature-toggles/check` | P9 |
| ADM-08 | 平台 | Campaign 触发 | `POST /api/admin/platform/campaigns/trigger` | P9 |
| ADM-09 | VIP | VIP 礼金列表 | `GET /api/admin/vip/reward/list` | P4 |
| ADM-10 | 代理 | 佣金记录 | Admin 代理模块 API | P4 |
| ADM-11 | 财务 | 账变日志 | `GET /api/admin/audit/fund` | P3 |
| ADM-12 | 网关 | 访问日志有 traceId | `api_access_log` 表 / 响应 Header | P7 |

---

## 二、核心链路接口路径（10 项必覆盖）

| # | 必覆盖项 | 主接口 | 辅助验证 |
|---|----------|--------|----------|
| 1 | 注册/登录 JWT+RBAC | `POST /api/auth/register` → `POST /api/auth/login` | `userInfo.role` / `permissions` |
| 2 | 钱包余额 | `POST /api/wallet/balance` | 下注前 `POST /api/wallet/recharge`（测试充值） |
| 3 | 赛事+WS赔率 | `GET /api/sportsbook/match/list` + `ws://.../ws/odds` | 收到 `ODDS_UPDATE` 帧 |
| 4 | 下注 PENDING→FROZEN | `POST /api/sportsbook/bet` → 轮询 `GET .../order/detail/{orderNo}` | `status: 0→1` |
| 5 | MQ+Outbox 消费 | 无直接 API | DB: `event_outbox` PUBLISHED + `mq_consume_log` |
| 6 | Ledger 账变 | `GET /api/wallet/ledger` | `direction=FREEZE`, `bizType=SPORT_BET` |
| 7 | 风控评分 | `POST /api/admin/risk/engine/evaluate` | `risk_decision_log` 有记录 |
| 8 | VIP/代理/活动 | `GET /api/vip/center` + `GET /api/activity/list` + `POST .../campaigns/trigger` | `code=0` |
| 9 | Dashboard 变化 | `GET /api/admin/analytics/cockpit` | 下注后 `betCount`/`betAmount` 增加 |
| 10 | 消息通知 | `POST /api/admin/message/send` → `GET /api/message/unread-count` | `unreadCount >= 1` |

### Outbox → Wallet Freeze → Confirm 链路（P8 强一致）

```
POST /api/sportsbook/bet
  → bet_order.status = PENDING (0)
  → event_outbox (WALLET_FREEZE, PENDING)
  → [OutboxRelay 2s] → MQ wallet.freeze
  → WalletFreezeConsumer → LedgerService.freeze()
  → MQ wallet.confirmed
  → SportsbookWalletConfirmConsumer → bet_order.status = FROZEN (1)
```

---

## 三、成功/失败判定标准

### 通用 HTTP 判定

| 条件 | 成功 | 失败 |
|------|------|------|
| HTTP 状态码 | `200` | `4xx/5xx` 或超时 |
| 业务码 | `code === 0` | `code !== 0` |
| JWT | `accessToken` 非空 | 401 / token 为空 |

### 链路专项判定

| 链路 | 成功标准 | 失败标准 |
|------|----------|----------|
| 下注异步 | 首次响应 `status=0 (PENDING)`；≤15s 内 `status=1 (FROZEN)` | 超时仍 PENDING；或变 CANCELLED(3) |
| Outbox | `event_outbox.status=PUBLISHED` 且 `aggregate_id=orderNo` | PENDING 堆积 >30s 或 FAILED |
| MQ 消费 | `mq_consume_log` 含 `wallet.freeze` + `wallet.confirmed` 且 `status=SUCCESS` | FAILED 或缺失记录 |
| Ledger | `wallet_ledger` 存在 `direction=FREEZE` 且 `amount=totalStake` | 无 ledger 或金额不一致 |
| 账变审计 | `fund_audit_trace` 含 `BET_PLACED` + `WALLET_FREEZE` + `BET_CONFIRMED` | 缺任一 phase |
| 风控 | `riskScore` 0–100，`decision` 在 ALLOW/REVIEW/FREEZE/BLOCK | 接口失败或无 `risk_decision_log` |
| Dashboard | 下注后 `todayBetAmount` 或 `todayBetCount` 较前值增加 | 指标无变化（>60s） |
| 消息 | Admin 发送后用户 `unreadCount >= 1` | 未读数不变 |
| WS 赔率 | 5s 内收到含 `ODDS_UPDATE` 或 `MATCH_UPDATE` 的 JSON 帧 | 连接失败或 5s 无消息 |

### 丢单率（冒烟级）

```
丢单率 = (PENDING 超时未 FROZEN 的订单数) / (总下注数) = 0
```

---

## 四、一键执行脚本

### Node（推荐，覆盖三端 API 链路）

```bash
# 确保 API + MySQL + Redis + RabbitMQ 已启动
node scripts/smoke-test-phase1-9.mjs

# 或
npm run test:smoke:phase9
```

**环境变量：**

| 变量 | 默认 | 说明 |
|------|------|------|
| `API_BASE_URL` | `http://localhost:8080` | API 根地址 |
| `WS_ODDS_URL` | `ws://localhost:8080/ws/odds` | 赔率 WS |
| `MYSQL_HOST` | `localhost:3308` | DB 验证（可选） |
| `SMOKE_PASSWORD` | `Abc12345` | 测试密码 |
| `SMOKE_STAKE` | `10` | 下注金额 |
| `SMOKE_MATCH_ID` | `50001` | 种子赛事 |
| `SMOKE_ODDS_ID` | `50001` | 种子赔率 |

### Python（存量全量冒烟）

```bash
cd sportbet-test
python tools/run_smoke_test.py
```

### UniApp 共享层

```bash
npm run test:app:smoke
```

---

## 五、CI 执行建议（GitHub Actions）

见 `.github/workflows/smoke-test.yml`：

1. 启动 MySQL / Redis / RabbitMQ（docker compose）
2. `mvn package` 构建 API
3. 启动 API 容器，等待 `/api/health`
4. 导入 `seed-smoke-data.sql`
5. 执行 `node scripts/smoke-test-phase1-9.mjs`
6. 上传 JSON 报告为 Artifact

**触发策略：**

| 事件 | 建议 |
|------|------|
| PR → main | 必跑 smoke（阻断合并） |
| nightly cron | 全量 + 可选压测 |
| release tag | smoke + docker-ci 串联 |

**失败处理：**

- 输出 `smoke-report.json` 含失败步骤、root_cause
- 附加 `docker logs sportbet-api` + `event_outbox` 积压查询

---

## 六、测试数据准备

```bash
# 体育种子（赛事 50001 / 赔率 50001）
mysql -h127.0.0.1 -P3308 -usportbet -psportbet123 sportbet \
  < sportbet-test/db/seeds/seed-smoke-data.sql
```

**测试用户：** 无预置密码，脚本自动 `register` 临时账号并充值 1000 CNY。

**Admin 用户：** 脚本将测试用户 `user_profile.role` 提升为 `ADMIN`（仅测试环境）。

---

## 七、报告输出

脚本输出：

- 控制台 PASS/FAIL 汇总
- `docs/smoke-test-report.json`（步骤明细）
- 退出码：`0`=全通过，`1`=有失败

---

## 八、与 Phase 对照

| Phase | 冒烟覆盖点 |
|-------|------------|
| P1 用户认证 | WEB-01/02, APP-01, ADM-01 |
| P2 钱包 Ledger | WEB-03/09, APP-02, 充值+账变 |
| P3 体育 | WEB-04/05/06, APP-03/04 |
| P4 VIP/代理/活动 | WEB-11/12, ADM-08/09/10 |
| P5 消息 | WEB-10, ADM-05/06 |
| P6 RBAC/驾驶舱 | ADM-01/04, permissions |
| P7 网关/风控 | ADM-02, traceId, 限流 Header |
| P8 Outbox/审计 | WEB-07/08, ADM-03, Outbox/MQ/Ledger 验证 |
| P9 多租户/平台 | APP-09/10, ADM-07/08, X-Tenant-Id |
