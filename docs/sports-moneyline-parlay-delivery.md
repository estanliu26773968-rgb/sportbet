# SportBet 独赢盘（Moneyline）& 串关（Parlay）模块 — 完整交付文档

> 版本 v1.0 · 兼容现有 MQ / Outbox / Wallet / Risk / RBAC / Tenant / Dashboard

---

## 目录

1. [产品方案](#1-产品方案)
2. [业务流程图](#2-业务流程图)
3. [数据库 DDL](#3-数据库-ddl)
4. [API 设计](#4-api-设计)
5. [Java 代码结构](#5-java-代码结构)
6. [Vue 页面结构](#6-vue-页面结构)
7. [MQ 事件设计](#7-mq-事件设计)
8. [结算引擎设计](#8-结算引擎设计)
9. [风控方案](#9-风控方案)
10. [测试方案](#10-测试方案)

---

## 1. 产品方案

### 1.1 独赢盘 vs 胜平负（1X2）

| 维度 | 胜平负 1X2 | 独赢 Moneyline |
|------|-----------|----------------|
| 市场编码 | `1X2` | `MONEYLINE` |
| 投注项 | HOME / DRAW / AWAY | HOME / AWAY（可选 DRAW） |
| 平局处理 | 和局为独立投注项 | **二项盘**：和局走盘退本；**三项盘**：含 DRAW |
| 适用运动 | 足球、冰球等 | 篮球、网球、棒球、美式足球 |
| 盘口文化 | 欧洲盘主流 | 美式盘主流 |
| 结算逻辑 | 三向比较 | 二项：主胜/客胜；和局 VOID 或 DRAW 命中 |

**核心区别**：1X2 将「和」作为第三结果；独赢在多数无平局运动仅提供 HOME/AWAY，在有平局运动中可通过「和局退本」或可选 DRAW 项区分。

### 1.2 足球独赢适用场景

| 赛事类型 | 1X2 | 独赢 MONEYLINE | 说明 |
|---------|-----|----------------|------|
| 足球联赛（英超/西甲等） | ✅ | ✅（二项，和局退本） | 同时支持；1X2 为欧赔主盘，独赢为美式二项 |
| 篮球 NBA/CBA | ❌ | ✅ | 无平局，仅独赢 |
| 网球 ATP/WTA | ❌ | ✅ | 无平局 |
| 棒球 MLB | ❌ | ✅ | 极少平局 |
| 美式足球 NFL | ❌ | ✅ | 加时决胜，常规赛极少平 |
| 冰球 NHL | ✅ | ✅ | 常规时间可平；独赢可配置含/不含加时 |
| 电竞 BO3/BO5 | 视规则 | ✅ | 按赛果是否有平局决定 |

**同时支持**：足球、冰球 — 用户可选 1X2 或独赢（二项）。

**仅独赢**：篮球、网球、棒球、美式足球。

**仅 1X2**：部分低级别足球杯赛（运营可配置）。

### 1.3 串关产品定义

| 类型 | 编码 | 说明 |
|------|------|------|
| 单关 | `SINGLE` | 沿用 `bet_order`（bet_count=1） |
| 2串1 | `PARLAY_2` | 2 场全中才派彩 |
| N串1 | `PARLAY_N` | N 场全中；N ∈ [2, maxParlayCount] |
| 最大串关 | 后台配置 | 默认 8，上限 10 |

**派彩公式**：

```
总赔率 = odds₁ × odds₂ × … × oddsₙ
派彩金额 = 投注金额 × 总赔率
盈利金额 = 派彩金额 − 投注金额
```

### 1.4 与现有架构兼容策略

| 能力 | 单关 | 串关 |
|------|------|------|
| 订单主表 | `bet_order` | `sport_parlay_order`（新） |
| 明细表 | `bet_detail` | `sport_parlay_item`（新） |
| 钱包单号 | `BO*` | `PL*` |
| 冻结 | Outbox WALLET_FREEZE | 同左 |
| 结算 | ledgerService.settle | 同左 |
| 报表 | bet_order 汇总 | UNION parlay_order |

> 现有 `bet_order.bet_count > 1` 的串关逻辑将迁移至专用表，避免与单关混查歧义。

---

## 2. 业务流程图

### 2.1 独赢下注流程

```mermaid
sequenceDiagram
    participant U as 用户
    participant API as SportsbookController
    participant SVC as SportsbookService
    participant RISK as RiskEngine
    participant OB as Outbox
    participant WAL as Wallet

    U->>API: POST /bet (MONEYLINE, HOME/AWAY)
    API->>SVC: placeBet
    SVC->>SVC: 校验赔率版本 + 封盘状态
    SVC->>RISK: evaluate(BET)
    SVC->>SVC: bet_order PENDING
    SVC->>OB: WALLET_FREEZE
    OB->>WAL: freeze(BO*)
    WAL-->>SVC: wallet.confirmed
    SVC->>SVC: FROZEN + MQ BET_PLACED
```

### 2.2 串关下注流程

```mermaid
sequenceDiagram
    participant U as 用户
    participant API as ParlayController
    participant SVC as ParlayService
    participant VAL as ParlayValidator
    participant OB as Outbox

    U->>API: POST /parlay/bet (2~8 legs)
    API->>SVC: placeParlayBet
    SVC->>VAL: 同赛事限制 / 赔率变化策略
    SVC->>SVC: sport_parlay_order PENDING
    SVC->>SVC: sport_parlay_item × N
    SVC->>OB: WALLET_FREEZE (PL*)
    Note over SVC: total_odds = ∏ odds_i
```

### 2.3 串关结算流程

```mermaid
flowchart TD
    A[赛事赛果回调] --> B{该场所有串关 leg 更新}
    B --> C{全部 leg 已有 result?}
    C -->|否| D[等待其他场次]
    C -->|是| E[ParlaySettlementEngine]
    E --> F{任一 leg LOSE?}
    F -->|是| G[串关 LOSE 结算]
    F -->|否| H{任一 leg VOID?}
    H -->|是| I[按规则 VOID 或降级]
    H -->|否| J[全部 WIN → 派彩]
    G --> K[ledgerService.settle]
    J --> K
    K --> L[MQ ParlaySettled]
```

---

## 3. 数据库 DDL

**文件**：`deploy/mysql/init/26-init-sports-moneyline-parlay.sql`

### 3.1 独赢盘口扩展

在 `odds_info` 新增 `MONEYLINE` 市场行（HOME/AWAY，足球可选 DRAW）。

扩展 `sport_market_config`（新表）控制每运动可用市场。

### 3.2 串关主表 `sport_parlay_order`

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 雪花 ID |
| order_no | VARCHAR(32) UK | PL 前缀 |
| user_id | BIGINT | 用户 |
| tenant_id | BIGINT | 租户 |
| bet_type | VARCHAR(16) | PRE_MATCH / LIVE |
| bet_count | INT | 串关场次 2~8 |
| stake_amount | DECIMAL(18,4) | 投注金额 |
| total_odds | DECIMAL(12,4) | 累计赔率 |
| potential_win | DECIMAL(18,4) | 可赢金额 |
| actual_win | DECIMAL(18,4) | 实际派彩 |
| status | VARCHAR(16) | PENDING/ACCEPTED/SETTLED/CANCELLED |
| settle_status | VARCHAR(16) | WIN/LOSE/VOID/HALF_WIN/HALF_LOSE |
| freeze_ledger_id | BIGINT | 冻结流水 |
| settle_ledger_id | BIGINT | 结算流水 |
| idempotent_key | VARCHAR(64) UK | 幂等键 |
| client_ip | VARCHAR(64) | 客户端 IP |
| created_at / updated_at | DATETIME | 审计 |
| settled_at | DATETIME | 结算时间 |

### 3.3 串关明细 `sport_parlay_item`

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | |
| parlay_order_id | BIGINT | FK |
| order_no | VARCHAR(32) | 冗余 |
| match_id | BIGINT | 赛事 |
| odds_id | BIGINT | 赔率行 |
| market_type | VARCHAR(32) | 1X2/MONEYLINE/HANDICAP/O/U |
| selection | VARCHAR(32) | HOME/AWAY/DRAW/OVER/UNDER |
| handicap | DECIMAL(8,2) | 盘口线 |
| odds_value | DECIMAL(8,4) | 下单赔率 |
| odds_version | INT | 版本 |
| result | VARCHAR(16) | WIN/LOSE/VOID/HALF_WIN/HALF_LOSE |
| leg_index | INT | 串关序号 |
| created_at | DATETIME | |

### 3.4 串关配置 `sport_parlay_config`

| 字段 | 说明 |
|------|------|
| tenant_id | 租户 |
| max_parlay_count | 最大串关数（默认 8） |
| min_stake / max_stake | 限额 |
| allow_same_match | 同赛事多选（默认 false） |
| odds_change_policy | ACCEPT_HIGHER / ACCEPT_LOWER / REQUIRE_RECONFIRM |
| enabled | 开关 |

### 3.5 独赢配置 `sport_moneyline_config`

| 字段 | 说明 |
|------|------|
| sport_type | FOOTBALL/BASKETBALL/... |
| draw_mode | NONE / VOID_ON_DRAW / INCLUDE_DRAW |
| enabled_pre_match / enabled_live | 赛前/滚球开关 |

---

## 4. API 设计

### 4.1 用户端 — 独赢

| 方法 | 路径 | 说明 |
|-----|------|------|
| GET | `/api/sportsbook/odds/{matchId}` | 已有；返回含 MONEYLINE |
| POST | `/api/sportsbook/bet` | 单关；market=MONEYLINE |

### 4.2 用户端 — 串关

| 方法 | 路径 | 说明 |
|-----|------|------|
| POST | `/api/sportsbook/parlay/bet` | 串关下注 |
| GET | `/api/sportsbook/parlay/orders` | 我的串关 |
| GET | `/api/sportsbook/parlay/orders/{orderNo}` | 串关详情 |
| GET | `/api/sportsbook/parlay/config` | 前台可读配置 |

**串关下注请求**：

```json
{
  "betType": "PRE_MATCH",
  "stakeAmount": 100,
  "idempotentKey": "PL_20260611_xxx",
  "oddsChangePolicy": "REQUIRE_RECONFIRM",
  "legs": [
    { "oddsId": 50001, "oddsValue": 2.15, "oddsVersion": 3 },
    { "oddsId": 50012, "oddsValue": 1.85, "oddsVersion": 1 }
  ]
}
```

### 4.3 管理端

| 方法 | 路径 | 权限 |
|-----|------|------|
| GET | `/api/admin/sportsbook/moneyline/config` | sports:moneyline:view |
| PUT | `/api/admin/sportsbook/moneyline/config` | sports:moneyline:edit |
| GET | `/api/admin/sportsbook/parlay/config` | sports:parlay:config |
| PUT | `/api/admin/sportsbook/parlay/config` | sports:parlay:config:edit |
| GET | `/api/admin/sportsbook/parlay/orders` | sports:parlay:order:view |
| GET | `/api/admin/sportsbook/parlay/report` | sports:parlay:report |
| POST | `/api/admin/sportsbook/parlay/resettle` | sports:parlay:resettle |

---

## 5. Java 代码结构

```
sportbet-sportsbook/src/main/java/com/sportbet/sportsbook/
├── domain/enums/
│   ├── MarketType.java              # + MONEYLINE
│   ├── ParlayOrderStatus.java       # PENDING/ACCEPTED/SETTLED/CANCELLED
│   ├── ParlaySettleStatus.java      # WIN/LOSE/VOID/HALF_WIN/HALF_LOSE
│   ├── OddsChangePolicy.java        # ACCEPT_HIGHER/ACCEPT_LOWER/REQUIRE_RECONFIRM
│   └── BetMode.java                 # SINGLE/PARLAY
├── domain/entity/
│   ├── SportParlayOrder.java
│   ├── SportParlayItem.java
│   ├── SportParlayConfig.java
│   └── SportMoneylineConfig.java
├── domain/dto/
│   ├── ParlayBetCreateDTO.java
│   ├── ParlayLegDTO.java
│   ├── ParlayOrderQueryDTO.java
│   └── ParlayConfigSaveDTO.java
├── domain/vo/
│   ├── ParlayBetCreateVO.java
│   ├── ParlayOrderVO.java
│   ├── ParlayItemVO.java
│   └── ParlayConfigVO.java
├── mapper/
│   ├── SportParlayOrderMapper.java + .xml
│   ├── SportParlayItemMapper.java + .xml
│   ├── SportParlayConfigMapper.java
│   └── SportMoneylineConfigMapper.java
├── engine/
│   ├── MoneylineSettlementEngine.java   # 独赢结算
│   ├── ParlayOddsEngine.java            # 累计赔率计算
│   ├── ParlaySettlementEngine.java      # 串关结算矩阵
│   └── ParlayValidator.java             # 同赛事/封盘/赔率校验
├── service/
│   ├── ParlayService.java
│   ├── ParlayConfigService.java
│   └── impl/
│       ├── ParlayServiceImpl.java
│       ├── ParlaySettlementServiceImpl.java
│       └── ParlayConfigServiceImpl.java
├── mq/
│   ├── ParlayMqConstants.java
│   ├── ParlayMqProducer.java
│   ├── ParlayWalletConfirmConsumer.java
│   ├── ParlayBetPlacedConsumer.java
│   └── ParlaySettledConsumer.java
├── controller/
│   ├── ParlayController.java
│   └── ParlayAdminController.java
└── util/
    └── SettlementUtil.java          # + MONEYLINE case
```

### 5.1 独赢结算规则（MoneylineSettlementEngine）

```
draw_mode = NONE:
  home > away → HOME win
  home < away → AWAY win
  home = away → VOID (both legs push)

draw_mode = INCLUDE_DRAW:
  等同 1X2 三向结算

draw_mode = VOID_ON_DRAW:
  等同 NONE（和局退本）
```

### 5.2 串关订单状态机

```
PENDING → (wallet freeze ok) → ACCEPTED
PENDING → (freeze fail) → CANCELLED
ACCEPTED → (全部 leg 结算完) → SETTLED
ACCEPTED → (赛事取消全 VOID) → SETTLED(settle_status=VOID)
```

---

## 6. Vue 页面结构

### 6.1 用户端 `sportbet-web`

| 文件 | 说明 |
|------|------|
| `src/constants/sportsMarkets.js` | + MONEYLINE 标签 |
| `src/components/sports/OddsBoard.vue` | 独赢列展示 |
| `src/components/sports/MoneylinePanel.vue` | 二项盘 UI |
| `src/components/BetSlip.vue` | 改造：多选 + 单关/串关切换 |
| `src/components/sports/ParlaySlip.vue` | 串关购物车 |
| `src/api/parlay.js` | 串关 API |
| `src/views/Sports.vue` | 集成串关模式 |

### 6.2 管理端 `sportbet-admin`

```
体育管理
├── 独赢盘口管理    /sports/moneyline-config    MoneylineConfig.vue
├── 串关配置        /sports/parlay-config       ParlayConfig.vue
├── 串关注单        /sports/parlay-orders       ParlayOrderManage.vue
└── 串关报表        /sports/parlay-report       ParlayReport.vue
```

| 文件 | 说明 |
|------|------|
| `src/api/parlay.js` | Admin 串关 API |
| `src/views/sports/MoneylineConfig.vue` | 按运动配置 draw_mode |
| `src/views/sports/ParlayConfig.vue` | max_parlay_count / allow_same_match |
| `src/views/sports/ParlayOrderManage.vue` | 注单查询 + 重结算 |
| `src/views/sports/ParlayReport.vue` | GGR / 命中率 |

### 6.3 RBAC 权限码

```
sports:moneyline:view / sports:moneyline:edit
sports:parlay:config / sports:parlay:config:edit
sports:parlay:order:view / sports:parlay:resettle
sports:parlay:report:view
```

---

## 7. MQ 事件设计

**Exchange**：`sportbet.sportsbook`（沿用）

| 事件 | Routing Key | 生产者 | 消费者 | 说明 |
|------|-------------|--------|--------|------|
| ParlayBetPlaced | `sportsbook.parlay.bet` | WalletConfirm | Activity/Turnover | 串关受理 |
| ParlaySettled | `sportsbook.parlay.settlement` | 结算完成 | Agent佣金/Dashboard | 派彩完成 |
| ParlayLegResult | `sportsbook.parlay.leg` | 单场赛果 | ParlaySettlementService | 触发串关检查 |

### Outbox 事件

| 类型 | 场景 | 单号前缀 |
|------|------|---------|
| WALLET_FREEZE | 串关下注 | `PL*` |
| WALLET_UNFREEZE | 串关取消 | `PL*` |
| WALLET_CREDIT | 串关派彩（可选异步） | `PLS*` |

### 幂等

- `uk_parlay_idem (user_id, idempotent_key)`
- `uk_parlay_order_no (order_no)`
- 钱包：`SPORT:FREEZE:PL{orderNo}` / `SPORT:SETTLE:PL{orderNo}`
- DLQ：沿用 `wallet.*.dlq` + `sportsbook.compensate`

---

## 8. 结算引擎设计

### 8.1 串关结算矩阵

| Leg 组合 | 串关结果 | 派彩 |
|---------|---------|------|
| 全部 WIN | WIN | stake × ∏odds |
| 任一 LOSE | LOSE | 0（扣本金） |
| 全部 VOID | VOID | 退本 |
| 1 VOID + 其余 WIN | VOID 或降级* | 按运营规则 |
| HALF_WIN 参与 | 按亚洲盘规则折算赔率 | 见下 |

\* 默认：任一 VOID 整单 VOID（与现有 bet_order 串关一致）。

### 8.2 特殊场景

| 场景 | 处理 |
|------|------|
| 赛事取消 | leg → VOID；触发串关重算 |
| 赛事延期 | leg 挂起；不结算直至赛果 |
| 盘口无效 | leg → VOID |
| 走盘（和局） | MONEYLINE → VOID；1X2 DRAW 命中 |
| 赢半 | leg 赔率 → (odds+1)/2；串关总赔率重算 |
| 输半 | leg → LOSE |

### 8.3 赢半/输半公式（串关 leg 降级）

```
赢半有效赔率 = 1 + (odds - 1) / 2
输半 → 该 leg 视为 LOSE
```

### 8.4 赔率变化策略

| 策略 | 行为 |
|------|------|
| ACCEPT_HIGHER_ODDS | 新赔率 ≥ 提交赔率 → 接受；否则拒绝 |
| ACCEPT_LOWER_ODDS | 新赔率 ≤ 提交赔率 → 接受 |
| REQUIRE_RECONFIRM | 任何变化返回 4001 ODDS_CHANGED，前端重确认 |

实现：`ParlayValidator.validateOddsChange(policy, clientOdds, dbOdds)`

---

## 9. 风控方案

### 9.1 下注风控

| 检查项 | 单关 | 串关 |
|--------|------|------|
| 单笔限额 | min/max stake | parlay_config |
| 单日限额 | RiskEngine | 同左 |
| 赔率异常 | 赔率范围校验 | 各 leg 校验 |
| 同赛事 | N/A | allow_same_match=false 时拒绝 |
| 重复下单 | idempotent_key | 同左 |
| 账户状态 | FREEZE/BLOCK | 同左 |

### 9.2 串关特有风险

- **相关性风险**：同联赛多场串关 → 可配置联赛级限额
- **延迟结算**：最后一场结束才派彩 → 冻结资金占用时间更长
- **滚球中断**：进球/红牌 → 封盘 → 未确认 leg 拒绝

### 9.3 RiskEngine 扩展

```java
riskDto.setBizType("PARLAY_BET");
riskDto.setBizOrderNo(orderNo);
riskDto.setAmount(stakeAmount);
riskDto.setExtra("betCount", betCount);
riskDto.setExtra("totalOdds", totalOdds);
```

---

## 10. 测试方案

### 10.1 测试点

| 编号 | 模块 | 测试点 |
|------|------|--------|
| ML-01 | 独赢 | 篮球 HOME 命中派彩 |
| ML-02 | 独赢 | 足球和局 VOID 退本 |
| ML-03 | 独赢 | 滚球独赢封盘拒绝 |
| PL-01 | 串关 | 2串1 全中派彩 |
| PL-02 | 串关 | 1 场失败全单 LOSE |
| PL-03 | 串关 | 同赛事双选拒绝 |
| PL-04 | 串关 | 赔率变化 REQUIRE_RECONFIRM |
| PL-05 | 串关 | 赛事取消 VOID 退本 |
| PL-06 | 钱包 | 冻结→结算账变一致 |
| PL-07 | MQ | ParlaySettled 幂等 |
| PL-08 | 滚球 | 进球封盘期间拒绝 |

### 10.2 自动化

```
scripts/smoke-test-parlay.mjs        # API 冒烟
scripts/parlay-settlement-test.mjs   # 结算矩阵
scripts/mq-idempotency-test.mjs      # 已有，扩展 PL 前缀
```

### 10.3 资金一致性

```sql
-- 串关订单 stake = ledger freeze amount
SELECT o.order_no, o.stake_amount, l.amount
FROM sport_parlay_order o
JOIN wallet_ledger l ON l.biz_order_no = o.order_no
WHERE l.biz_type = 'SPORT_BET';
```

---

## 附录 A：实施顺序

1. DDL `26-init-sports-moneyline-parlay.sql`
2. `MarketType.MONEYLINE` + `SettlementUtil` 扩展
3. 独赢盘口种子数据 + 前端 OddsBoard
4. `sport_parlay_*` 表 + `ParlayService`
5. `ParlaySettlementEngine` + 赛果联动
6. Outbox/MQ 串关冻结确认
7. Admin 配置页 + RBAC
8. Dashboard 指标接入
9. 自动化测试 + 灰度上线

## 附录 B：与现有模块冲突处理

| 冲突 | 决策 |
|------|------|
| bet_order 已有 bet_count>1 | 新串关走 sport_parlay_order；旧数据保留 |
| 结算同步 vs 冻结异步 | 维持：冻结 Outbox，结算 sync ledger |
| Dashboard 仅查 bet_order | 新增 UNION parlay 查询 |
| HALF_WIN 未实现 | 本版预留枚举，亚洲盘串关二期 |

---

*文档路径：`docs/sports-moneyline-parlay-delivery.md`*
