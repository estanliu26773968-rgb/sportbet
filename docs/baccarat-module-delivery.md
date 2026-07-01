# SportBet 百家乐（Baccarat）模块 — 完整交付文档

> 版本：v1.0 · 兼容钱包 Outbox / RBAC / 风控 / MQ / 多租户

---

## 目录

1. [PRD 产品方案](#1-prd-产品方案)
2. [系统架构](#2-系统架构)
3. [DDL 数据库设计](#3-ddl-数据库设计)
4. [API 文档](#4-api-文档)
5. [Java 代码结构](#5-java-代码结构)
6. [Vue 页面结构](#6-vue-页面结构)
7. [MQ 设计](#7-mq-设计)
8. [WebSocket 设计](#8-websocket-设计)
9. [测试方案](#9-测试方案)
10. [上线方案](#10-上线方案)

---

## 1. PRD 产品方案

### 1.1 产品矩阵

| 产品类型 | 编码 | 下注时长 | 说明 |
|---------|------|---------|------|
| 经典百家乐 | `CLASSIC` | 25s | 标准 Punto Banco，主厅默认桌 |
| 极速百家乐 | `SPEED` | 15s | 短倒计时，适合高频玩家 |
| 旗舰厅百家乐 | `FLAGSHIP` | 25s | VIP 厅，高限红（预留，默认维护） |
| 多桌模式 | — | — | 用户可同时浏览/进入多张开放桌台 |

### 1.2 玩法设计

| 玩法 | 编码 | 状态 | 说明 |
|-----|------|------|------|
| 庄 | `BANKER` | ✅ 已实现 | 庄赢赔付，和局退本 |
| 闲 | `PLAYER` | ✅ 已实现 | 闲赢赔付，和局退本 |
| 和 | `TIE` | ✅ 已实现 | 仅和局赔付 |
| 庄对 | `BANKER_PAIR` | ✅ 已实现 | 庄前两张同点数 |
| 闲对 | `PLAYER_PAIR` | ✅ 已实现 | 闲前两张同点数 |
| Perfect Pair | `PERFECT_PAIR` | 🔒 预留 | 赔率表已占位，odds=0 拒绝下注 |
| Lucky 6 | `LUCKY_6` | 🔒 预留 | 庄6点赢，待运营开关 |
| Super 6 | `SUPER_6` | 🔒 预留 | 庄6点赢且不收佣金变体 |

**补牌规则**：标准 Punto Banco（`BaccaratRulesEngine`），8副牌洗牌，庄闲各最多3张。

### 1.3 赔率表

| 玩法 | 赔率（含本金） | 净盈利倍率 | 备注 |
|-----|--------------|-----------|------|
| 庄 BANKER | **1.95** | 0.95:1 | 庄赢抽 5% 佣金已计入 |
| 闲 PLAYER | **2.00** | 1:1 | |
| 和 TIE | **9.00** | 8:1 | 庄/闲下注和局退本 |
| 庄对 BANKER_PAIR | **12.00** | 11:1 | 独立结算 |
| 闲对 PLAYER_PAIR | **12.00** | 11:1 | 独立结算 |
| Perfect Pair | — | — | 预留 |
| Lucky 6 | — | — | 预留 |
| Super 6 | — | — | 预留 |

> 派彩公式：`payout = stake × odds`（odds 为含本金倍数）。净盈利 = payout − stake。

### 1.4 结算规则

```
1. 发牌完成 → BaccaratRulesEngine 计算庄闲点数、对子、结果
2. 遍历注单 bet_areas_json 各区域：
   - BANKER/PLAYER 赢 → stake × odds
   - BANKER/PLAYER 遇 TIE → 退本（PUSH）
   - TIE 赢 → stake × 9
   - TIE 输 → 0
   - PAIR 独立判定
3. 汇总 totalPayout，netAmount = totalPayout − totalStake
4. settleResult: WIN / LOSE / PUSH
5. 写 baccarat_settlement_record（uk order_id 防重复）
6. Outbox → MQ → wallet.credit（派奖）或仅解冻（全输）
7. 更新 baccarat_statistics 日报 GGR
```

**和局退本**：仅庄/闲主注在和局时退回本金，不影响对子注。

**幂等**：
- 注单：`uk_baccarat_idem (user_id, idempotent_key)` + `uk_baccarat_user_round`
- 结算：`uk_baccarat_settlement_order (order_id)`
- 钱包：orderNo 前缀 `BB`（下注）/ `BBS`（结算）

---

## 2. 系统架构

```mermaid
flowchart TB
    subgraph Client
        WEB[Vue3 Web]
        APP[UniApp]
        ADMIN[Admin Vue]
    end

    subgraph API["sportbet-api :8080"]
        BC[BaccaratController]
        BAC[BaccaratAdminController]
        WS["/ws/baccarat"]
    end

    subgraph Casino["sportbet-casino/baccarat"]
        SVC[BaccaratServiceImpl]
        RND[BaccaratRoundScheduler]
        ENG[BaccaratRulesEngine]
        SET[BaccaratSettlementEngine]
        PUSH[BaccaratPushService]
    end

    subgraph Infra
        MYSQL[(MySQL baccarat_*)]
        REDIS[(Redis)]
        RMQ[RabbitMQ]
        OBX[Outbox]
    end

    subgraph Wallet["sportbet-wallet"]
        FRZ[freeze]
        CRD[credit]
        UNF[unfreeze]
        LED[wallet_ledger]
        ACL[account_change_log]
    end

    subgraph Risk["sportbet-risk"]
        RISK[RiskEngineService]
    end

    WEB --> BC
    WEB --> WS
    ADMIN --> BAC
    BC --> SVC
    SVC --> RISK
    SVC --> OBX
    SVC --> MYSQL
    RND --> ENG --> SET
    RND --> PUSH --> WS
    OBX --> RMQ
    RMQ --> FRZ
    RMQ --> CRD
    FRZ --> LED --> ACL
    CRD --> LED --> ACL
```

### 游戏主流程

```mermaid
sequenceDiagram
    participant Sch as RoundScheduler
    participant DB as MySQL
    participant WS as WebSocket
    participant User as 玩家
    participant OB as Outbox
    participant MQ as RabbitMQ
    participant WAL as Wallet

    Sch->>DB: 创建局 BETTING
    Sch->>WS: COUNTDOWN
    User->>DB: 下注 → baccarat_bet_order PENDING
    User->>OB: WALLET_FREEZE (BB*)
    OB->>MQ: wallet.freeze
    MQ->>WAL: freeze
    WAL-->>MQ: wallet.confirmed
    MQ->>DB: 订单 FROZEN

    Sch->>DB: CLOSING → DEALING
    Sch->>WS: BETTING_CLOSED / CARD_DEALT
    Sch->>DB: 计算结果 COMPLETE
    Sch->>OB: WALLET_CREDIT (BBS*)
    OB->>MQ: wallet.credit
    MQ->>WAL: credit / unfreeze
    Sch->>WS: RESULT
    Sch->>DB: 新局 BETTING
```

---

## 3. DDL 数据库设计

**文件**：`deploy/mysql/init/24-init-baccarat.sql`

| 表名 | 说明 | 关键约束 |
|-----|------|---------|
| `baccarat_table` | 牌桌 | `uk_baccarat_table_code(tenant_id, table_code)` |
| `baccarat_round` | 局 | `uk_baccarat_round(tenant_id, table_id, round_no)` |
| `baccarat_bet_order` | 注单 | `uk_baccarat_order_no`, `uk_baccarat_idem`, `uk_baccarat_user_round` |
| `baccarat_card_record` | 发牌 | `idx_baccarat_card_round` |
| `baccarat_settlement_record` | 结算 | `uk_baccarat_settlement_order` |
| `baccarat_statistics` | 日报 | `uk_baccarat_stat(tenant_id, stat_date, table_id)` |

所有表含：`tenant_id`, `created_at`, `updated_at`（及业务审计字段）。

**种子数据**：70001–70004 四张桌，同步至 `casino_table` 兼容旧列表 API。

**RBAC**：`deploy/mysql/init/25-init-baccarat-rbac.sql`

---

## 4. API 文档

### 4.1 用户端 `/api/baccarat`

| 方法 | 路径 | 说明 |
|-----|------|------|
| GET | `/tables` | 开放桌台列表 |
| GET | `/round/{tableId}` | 当前局（含倒计时、点数、结果） |
| GET | `/roadmap/{tableId}` | 路单（大路/珠盘） |
| POST | `/bet` | 下注（需 idempotentKey） |
| GET | `/orders` | 我的注单分页 |
| GET | `/orders/{orderNo}` | 注单详情 |

**下注请求体**：
```json
{
  "tableId": 70001,
  "roundId": 800001,
  "betAreas": [{ "area": "PLAYER", "amount": 100 }],
  "idempotentKey": "BB_20260609_xxx"
}
```

### 4.2 管理端 `/api/admin/baccarat`

| 方法 | 路径 | 权限 | 说明 |
|-----|------|------|------|
| GET | `/tables` | `casino:baccarat:view` | 桌台分页 |
| POST | `/tables` | `casino:baccarat:table:edit` | 创建桌台 |
| PUT | `/tables/{id}` | `casino:baccarat:table:edit` | 更新桌台 |
| DELETE | `/tables/{id}` | `casino:baccarat:table:edit` | 关闭桌台 |
| GET | `/rounds` | `casino:baccarat:round:view` | 局记录 |
| GET | `/orders` | `casino:baccarat:order:view` | 全站注单 |
| GET | `/statistics` | `casino:baccarat:report:view` | 运营报表 |
| POST | `/risk/evaluate` | `casino:baccarat:risk:view` | 风控试算 |

### 4.3 后台菜单

```
娱乐城 (casino)
├── 百家乐牌桌    /casino/baccarat  casino:baccarat:view
├── 百家乐局记录  （同页 Tab）      casino:baccarat:round:view
├── 百家乐注单    （同页 Tab）      casino:baccarat:order:view
├── 百家乐报表    （同页 Tab）      casino:baccarat:report:view
└── 百家乐风控    （同页 Tab）      casino:baccarat:risk:view
```

---

## 5. Java 代码结构

```
sportbet-casino/src/main/java/com/sportbet/casino/baccarat/
├── config/BaccaratConfig.java
├── properties/BaccaratProperties.java
├── enums/
│   ├── BaccaratTableType.java
│   ├── BaccaratBetArea.java
│   ├── BaccaratRoundStatus.java
│   ├── BaccaratOrderStatus.java
│   └── BaccaratSettleResult.java
├── entity/          (6 张表实体)
├── dto/             (BetDTO, OrderQueryDTO, AdminTableSaveDTO)
├── vo/              (TableVO, RoundVO, OrderVO, RoadmapVO, BetCreateVO)
├── mapper/          (6 Mapper + XML)
├── engine/
│   ├── BaccaratOddsTable.java
│   ├── BaccaratRulesEngine.java
│   └── BaccaratSettlementEngine.java
├── service/
│   ├── BaccaratService.java
│   ├── BaccaratRoundService.java
│   ├── BaccaratIdempotentService.java
│   └── impl/
│       ├── BaccaratServiceImpl.java      # 下注/查询/管理
│       ├── BaccaratRoundServiceImpl.java # 局生命周期
│       ├── BaccaratRoundScheduler.java   # 定时推进
│       ├── BaccaratGameRunner.java       # 单局执行
│       └── BaccaratIdempotentServiceImpl.java
├── mq/
│   ├── BaccaratMqConstants.java
│   ├── BaccaratMqConfig.java
│   ├── BaccaratMqProducer.java
│   ├── BaccaratMessage.java
│   ├── BaccaratWalletConfirmConsumer.java
│   └── BaccaratSettlementConsumer.java
├── websocket/
│   ├── BaccaratWebSocketConfig.java
│   ├── BaccaratWebSocketHandler.java
│   ├── BaccaratPushService.java
│   └── WsMessage.java
└── controller/
    ├── BaccaratController.java
    └── BaccaratAdminController.java
```

### 钱包集成要点

| 场景 | 方式 | 单号前缀 | LedgerBizType |
|-----|------|---------|---------------|
| 下注冻结 | Outbox → MQ | `BB` | `CASINO_BET` |
| 结算派奖 | Outbox → MQ | `BBS` | `CASINO_WIN` |
| 和局/全输退本 | unfreeze via credit=0 | `BBS` | — |

**禁止**直接 UPDATE `wallet_account.balance`；所有变动经 `wallet_ledger` + `account_change_log`。

### 配置 `application.yml`

```yaml
sportbet:
  baccarat:
    enabled: true
    bet-seconds: 25
    speed-bet-seconds: 15
    closing-seconds: 2
    complete-seconds: 3
```

---

## 6. Vue 页面结构

### 6.1 用户端 `sportbet-web`

| 文件 | 路由 | 说明 |
|-----|------|------|
| `src/api/baccarat.js` | — | API 封装 |
| `src/views/casino/Baccarat.vue` | `/casino/baccarat` | 桌台列表（新 API + casino 降级） |
| `src/views/casino/BaccaratPlay.vue` | `/casino/baccarat/play/:tableId` | 游戏厅：下注 + WS |

### 6.2 管理端 `sportbet-admin`

| 文件 | 路由 | 说明 |
|-----|------|------|
| `src/api/baccarat.js` | — | Admin API |
| `src/views/casino/BaccaratManage.vue` | `/casino/baccarat` | 五 Tab：牌桌/局/注单/报表/风控 |

### 6.3 UniApp（预留）

```
pages/casino/baccarat/index.vue    # 桌台列表
pages/casino/baccarat/play.vue     # 游戏厅
```

---

## 7. MQ 设计

**Exchange**：`sportbet.baccarat` (Topic)

| Queue | Routing Key | 消费者 | 说明 |
|-------|-------------|--------|------|
| `baccarat.bet` | `baccarat.bet` | — | 下注事件（可扩展审计） |
| `baccarat.settlement` | `baccarat.settlement` | `BaccaratSettlementConsumer` | 异步结算 |
| `baccarat.wallet.confirm` | `wallet.confirmed` | `BaccaratWalletConfirmConsumer` | 冻结确认（过滤 BB*） |

**Outbox 事件**：
- `WALLET_FREEZE` — 下注后写入，Relayer 投递至 wallet MQ
- `WALLET_CREDIT` — 结算后写入

**DLQ**：沿用平台 `wallet.*.dlq`；消费失败 N 次进死信，人工核对 `baccarat_bet_order.status`。

**防重复派奖**：
1. `baccarat_settlement_record.uk_baccarat_settlement_order`
2. 结算 MQ 消息携带 `settlementNo`，消费者先查再写
3. wallet credit 以 `BBS{orderNo}` 幂等

---

## 8. WebSocket 设计

**端点**：`/ws/baccarat?tableId={id}`

**消息类型**：

| type | 时机 | payload 字段 |
|------|------|-------------|
| `ROUND_UPDATE` | 局状态变更 | roundNo, status, countdownSeconds |
| `COUNTDOWN` | 每秒 | countdownSeconds |
| `BETTING_CLOSED` | 封盘 | roundNo |
| `CARD_DEALT` | 发牌 | bankerPoint, playerPoint, cards |
| `RESULT` | 开奖 | result, bankerPair, playerPair |

实现：`BaccaratPushService` ← `BaccaratGameRunner` / `BaccaratRoundScheduler`

---

## 9. 测试方案

### 9.1 单元测试

| 类 | 用例 |
|----|------|
| `BaccaratRulesEngine` | 补牌表全覆盖、对子判定 |
| `BaccaratSettlementEngine` | 各玩法输赢/和局退本/多区域组合 |
| `BaccaratOddsTable` | 赔率常量 |

### 9.2 集成测试

1. 下注 → Outbox → 冻结 → 订单 FROZEN
2. 局结束 → 结算 → 余额增加
3. 重复 idempotentKey → 返回原订单
4. 同局重复下注 → 拒绝
5. 风控 REJECT → 不下单

### 9.3 E2E

1. 登录 test001 → 百家乐列表 ≥3 桌
2. 进入桌台 → WS 连接 → 倒计时可见
3. 下注 100 闲 → 余额减少
4. 等待开奖 → 结果推送 → 注单 SETTLED

### 9.4 压测

- 单桌 200 并发下注，p99 < 500ms
- _scheduler 不阻塞下注 API

---

## 10. 上线方案

### 10.1 发布顺序

```
1. DDL  24-init-baccarat.sql + 25-init-baccarat-rbac.sql
2. 种子 node scripts/seed-baccarat.mjs
3. 后端 sportbet-casino 编译部署
4. 配置 sportbet.baccarat.enabled=true
5. 前端 web + admin 静态资源
6. 验证 RabbitMQ 队列绑定
7. 冒烟 E2E
8. 灰度：先开 CLASSIC 桌，FLAGSHIP 保持维护
```

### 10.2 回滚

- `sportbet.baccarat.enabled=false` 停止 Scheduler
- 已冻结订单继续走 wallet 结算，不丢单
- DDL 不回滚（仅停服）

### 10.3 Dashboard 接入

`baccarat_statistics` 字段对接 Dashboard：
- `bet_amount` → 投注额
- `payout_amount` → 派奖额
- `ggr` → GGR
- `bettor_count` → 玩家数
- `online_peak` → 在线峰值

### 10.4 运维检查清单

- [ ] `baccarat_table` 有开放桌台
- [ ] `BaccaratRoundScheduler` 日志有 tick
- [ ] Outbox relayer 无积压
- [ ] `baccarat.wallet.confirm` 队列有消费者
- [ ] WS `/ws/baccarat` 可连接

---

## 附录：文件清单

| 类型 | 路径 |
|-----|------|
| DDL | `deploy/mysql/init/24-init-baccarat.sql` |
| RBAC | `deploy/mysql/init/25-init-baccarat-rbac.sql` |
| 种子脚本 | `scripts/seed-baccarat.mjs` |
| Java 包 | `sportbet-casino/.../baccarat/` (52 files) |
| Web API | `sportbet-web/src/api/baccarat.js` |
| Web 页面 | `Baccarat.vue`, `BaccaratPlay.vue` |
| Admin | `sportbet-admin/src/api/baccarat.js`, `BaccaratManage.vue` |
| 配置 | `application.yml` → `sportbet.baccarat.*` |

---

*文档与代码同步更新。如有冲突，以钱包 Outbox 体系为准。*
