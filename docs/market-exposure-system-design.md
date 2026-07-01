# SportBet 市场级风险限额系统（Market Risk / Exposure System）

> 版本：v1.0 · 基于当前架构审计结论补全  
> 现状：已有 Wallet 余额控制 + Redis 幂等/锁 + RiskEngine 评分，**缺失 exposure/liability/market-level 限额**  
> 目标：在下注同步链路增加 **Pre-Bet Exposure Check + Atomic Reserve**，与异步 Wallet Freeze 形成双保险

---

## 0. 当前系统缺失点（审计结论）

| 缺失 | 影响 | 本方案补全 |
|------|------|-----------|
| 无 `market_exposure` / liability 累计 | 单盘口可被超额投注，庄家赔付无上限 | `market_exposure` + 按 outcome 累计 |
| 无 `user_exposure` | 单用户可堆叠大量未结算敞口 | `user_exposure` + 用户级 cap |
| 无串关 exposure 叠加 | 串关 potential_win 不纳入盘口/用户限额 | `parlay_exposure` + 逐腿全额分摊 |
| 下单同步不校验余额/敞口 | PENDING 订单可穿透，依赖 MQ 才拒绝 | **同步 reserve**，失败即拒绝 |
| 无 Redis 预占用 | 并发下多笔同时通过只读校验 | **Lua 原子 reserve** |
| RiskEngine 仅评分 | REVIEW/LIMIT 不阻断；无 exposure 维度 | 保留评分，**新增 Exposure 硬拦截** |

---

## 1. 架构设计说明

### 1.1 设计原则（博彩行业标准）

1. **Liability（赔付责任）** = 若该结果命中，平台需支付的最大净损失  
   - 单注：`liability = stake × (odds - 1)`  
   - 串关：`liability = stake × (total_odds - 1)`  
2. **Market Cap**：按 **盘口选项（odds_id / selection）** 累计 liability，防止单边过度暴露  
3. **User Cap**：用户 **未结算 open exposure** 上限（含单注 + 串关）  
4. **Reserve → Commit → Release**：与 Wallet 的 **Freeze 确认** 对齐，避免「订单成功但钱没冻上」的敞口泄漏  
5. **Redis 前置、MySQL 权威**：Redis 做毫秒级原子预占；MySQL 做持久化与对账兜底  

### 1.2 模块划分

在现有 `sportbet-risk` 模块内扩展（不新建微服务，减少集成成本）：

```
sportbet-risk/
  exposure/
    domain/entity/     MarketExposureEntity, UserExposureEntity, ParlayExposureEntity, ExposureReservationEntity
    domain/enums/      ExposureStateEnum
    domain/dto/        ExposureCheckRequest, ExposureReserveRequest, ...
    mapper/            MyBatis Mapper
    service/           RiskExposureService (核心)
    support/           ExposureRedisScript (Lua)
    controller/        RiskExposureController (内部/运维 API)
```

**依赖关系：**

```
ParlayServiceImpl / SportsbookServiceImpl
        │
        ├─(sync)─► RiskExposureService.check + reserve
        ├─(sync)─► RiskEngineService.evaluate          [评分，软/硬结合]
        │
        ├─(sync)─► INSERT order PENDING
        ├─(sync)─► Outbox WALLET_FREEZE
        │
        └─(async)─► WalletFreezeConsumer
                      ├─ success → commitExposure
                      └─ fail    → releaseExposure

ParlayWalletConfirmConsumer / SportsbookWalletConfirmConsumer
        └─ CANCELLED → releaseExposure (兜底)
```

### 1.3 分层职责

| 层级 | 职责 | 同步/异步 |
|------|------|-----------|
| **Exposure（新）** | 赔付敞口预占/提交/释放 | 下单 **同步** reserve；冻结确认 **异步** commit |
| **RiskEngine（现有）** | 黑名单、频率、评分 | 下单 **同步** |
| **Wallet（现有）** | 真实资金冻结 | **异步** MQ |
| **Scheduler（新增任务）** | 过期 reserve 释放、Redis↔DB 对账 | **定时** 兜底 |

---

## 2. 数据库设计

> DDL 文件：`deploy/mysql/init/33-init-market-exposure.sql`

### 2.1 `market_exposure` — 盘口/选项维度

按 **`(tenant_id, odds_id)`** 唯一；一个 odds 行代表一个可投注选项（HOME/AWAY/OVER 等）。

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | |
| tenant_id | BIGINT | 租户 |
| match_id | BIGINT | 赛事 |
| odds_id | BIGINT | 盘口选项 ID |
| market_type | VARCHAR(32) | 玩法 |
| selection | VARCHAR(32) | 选项 |
| max_exposure | DECIMAL(18,4) | 配置上限（庄家最大赔付责任） |
| current_exposure | DECIMAL(18,4) | 已确认敞口（COMMITTED） |
| reserved_exposure | DECIMAL(18,4) | 预占用（RESERVED 未 commit） |
| settled_exposure | DECIMAL(18,4) | 已结算释放累计（审计） |
| version | INT | 乐观锁 |
| updated_at | DATETIME | |

**可用容量：** `available = max_exposure - current_exposure - reserved_exposure`

### 2.2 `user_exposure` — 用户维度

按 **`(tenant_id, user_id, currency)`** 唯一。

| 字段 | 说明 |
|------|------|
| max_exposure | 用户 open exposure 上限（可来自 VIP 等级配置） |
| current_exposure | 已确认 |
| reserved_exposure | 预占用 |
| settled_exposure | 历史结算累计 |
| version | 乐观锁 |

### 2.3 `parlay_exposure` — 串关组合维度

按 **`order_no`** 唯一；存储串关整体 + 各腿分摊明细（JSON）。

| 字段 | 说明 |
|------|------|
| order_no | PL*/BO* |
| user_id | |
| total_liability | 串关总赔付责任 |
| leg_allocations_json | `[{oddsId, matchId, allocatedLiability}]` |
| state | RESERVED/COMMITTED/RELEASED |
| idempotent_key | 幂等 |
| version | 乐观锁 |

### 2.4 `exposure_reservation` — 预占流水（幂等与状态机）

每笔下注 attempt 一条，驱动状态机与幂等。

| 字段 | 说明 |
|------|------|
| reservation_no | 全局唯一 |
| biz_type | SPORT_BET / PARLAY_BET |
| biz_order_no | 订单号（reserve 时可能预生成） |
| idempotent_key | 与下单幂等键一致 |
| user_id | |
| total_liability | |
| state | AVAILABLE→RESERVED→COMMITTED→RELEASED |
| expire_at | reserve TTL（默认 5min） |
| version | |

**幂等：** `UNIQUE (user_id, idempotent_key)` + `UNIQUE (biz_order_no)`

### 2.5 配置表 `exposure_limit_config`（运营可配）

| 维度 | 示例 |
|------|------|
| GLOBAL | 平台默认 user max |
| MATCH | 单场总 cap |
| MARKET | 某 odds_id cap |
| USER_TIER | VIP 等级 cap |

---

## 3. Redis 设计

### 3.1 Key 规范

| Key | 结构 | 用途 |
|-----|------|------|
| `market:exposure:{tenantId}:{oddsId}` | Hash: `current`, `reserved`, `max`, `version` | **快速校验 + Lua 原子预占** |
| `user:exposure:{tenantId}:{userId}:{currency}` | Hash 同上 | 用户级快速校验/预占 |
| `parlay:exposure:{orderNo}` | Hash: `total`, `state`, `userId`, `reservationNo` | 串关联单索引 |
| `exposure:reserve:{reservationNo}` | String JSON | 预占详情缓存（TTL=300s） |
| `exposure:idempotent:{userId}:{idempotentKey}` | String reservationNo | **幂等映射** |

### 3.2 三类用途说明

| 类型 | Key | 说明 |
|------|-----|------|
| **快速校验** | market/user exposure hash | 读 `max - current - reserved` 估算是否可下注 |
| **预占用（Reservation）** | 同上 + Lua | 原子 `INCRBY reserved`，失败则拒绝 |
| **最终一致性修正** | Scheduler + DB | Redis 为热路径；定时任务以 MySQL `version` 为准修正 Redis |

### 3.3 Lua 原子预占脚本（核心）

```lua
-- KEYS[1] = market:exposure:{tenant}:{oddsId}
-- ARGV[1] = delta_liability, ARGV[2] = max_exposure
local current = tonumber(redis.call('HGET', KEYS[1], 'current') or '0')
local reserved = tonumber(redis.call('HGET', KEYS[1], 'reserved') or '0')
local delta = tonumber(ARGV[1])
local maxExp = tonumber(ARGV[2])
if current + reserved + delta > maxExp then
  return 0  -- reject
end
redis.call('HINCRBYFLOAT', KEYS[1], 'reserved', delta)
return 1  -- ok
```

串关需 **对每个 leg 执行一次** market Lua（全额分摊 liability，保守策略）。

---

## 4. 风控计算流程（Pre-Bet）

### 4.1 新增步骤（插入现有 placeBet / placeParlayBet）

```
现有: 幂等 → validateStake → validateLegs → RiskEngine.evaluate
新增: ─────────────────────────────────────────────────────────────
      ① RiskExposureService.checkExposure(req)     [只读，快速失败]
      ② RiskExposureService.reserveExposure(req)   [Lua+DB，同事务]
      ③ INSERT order (PENDING)
      ④ Outbox WALLET_FREEZE
      ⑤ cache 下单幂等
异常: catch → releaseExposure(reservationNo)       [回滚预占]
```

### 4.2 Liability 计算

**单注：**

```
liability = stake × (odds - 1)
```

**串关（N 腿）：**

```
total_liability = stake × (total_odds - 1)
foreach leg: leg_liability = total_liability  -- 保守全额分摊到每腿 market
```

> 说明：全额分摊是行业保守做法，防止「串关只算一次」导致盘口超限。

### 4.3 API 语义

| 方法 | 作用 | 幂等 |
|------|------|------|
| `checkExposure()` | 只读校验，不写 | 天然幂等 |
| `reserveExposure()` | 原子预占 | `idempotent_key` → 返回已有 reservation |
| `commitExposure()` | RESERVED→COMMITTED，reserved→current | `biz_order_no` 唯一 |
| `releaseExposure()` | 释放预占或 committed | `biz_order_no` + state 检查 |

---

## 5. 并发安全设计

### 5.1 防超卖（Oversell Exposure）

**双轨原子：**

1. **Redis Lua**：`current + reserved + delta ≤ max` 才允许，毫秒级互斥  
2. **MySQL 乐观锁**：`UPDATE ... SET reserved_exposure = reserved_exposure + ?, version = version + 1 WHERE version = ? AND ...`

任一层失败 → 整笔 reserve 回滚（Redis DECR + DB rollback）。

### 5.2 防并发重复占用

- `exposure_reservation.uk_user_idempotent (user_id, idempotent_key)`  
- Redis `exposure:idempotent:{userId}:{key}` → reservationNo  
- 重复请求返回同一 reservation，**不二次占用**

### 5.3 防 MQ 延迟穿透

| 阶段 | 防护 |
|------|------|
| 下单同步 | **必须先 reserve 成功** 才允许 INSERT order |
| reserve TTL | 5 分钟未 commit 自动 release（Scheduler） |
| freeze 失败 | Consumer 调 `releaseExposure` |
| freeze 成功 | Consumer 调 `commitExposure` |
| DB 兜底 | `wallet_ledger` 对账任务：无 FREEZE 则 release |

**关键：不再允许「仅 PENDING 无 reserve」的订单存在。**

### 5.4 双写一致性策略

```
写入顺序:
  1) Redis Lua reserve (all legs + user)
  2) DB transaction: exposure_reservation + market/user/parlay exposure update
  3) 若 DB 失败 → Redis compensate (rollback reserved)

commit 顺序:
  1) DB: reserved -= x, current += x, state=COMMITTED
  2) Redis: 同步 HINCRBY
```

---

## 6. 风控状态机

```
                    reserveExposure()
                          │
                          ▼
              ┌─────────────────────┐
              │      RESERVED       │◄── TTL 超时 Scheduler
              └─────────┬───────────┘
                        │
           wallet freeze success (commitExposure)
                        │
                        ▼
              ┌─────────────────────┐
              │     COMMITTED       │
              └─────────┬───────────┘
                        │
              settle / cancel / release
                        │
                        ▼
              ┌─────────────────────┐
              │      RELEASED       │
              └─────────────────────┘

AVAILABLE: Implicit — capacity exists (not a row state; pre-reserve check)
```

| 事件 | 动作 |
|------|------|
| reserve 成功 | market/user `reserved += liability`；parlay_exposure.state=RESERVED |
| commit（冻结成功） | `reserved -= liability; current += liability` |
| release（取消/冻结失败/TTL） | `reserved -= liability`（若已 commit 则 `current -= liability`） |
| settle（赛果结算） | `current -= liability`（按 WIN/LOSE 规则精确计算） |

**MQ 失败回滚：** `WalletFreezeConsumer` catch → `releaseExposure(orderNo)`  
**CANCELLED：** `ParlayWalletConfirmConsumer` else 分支 → `releaseExposure`

---

## 7. 与现有系统集成点

### 7.1 ParlayServiceImpl.placeParlayBet

```java
// 在 validateLegs 之后、RiskEngine 之前或之后均可；建议 RiskEngine 后、INSERT 前
ExposureReserveResult reserve = riskExposureService.reserveExposure(buildParlayReq(...));
try {
    // RiskEngine.evaluate (existing)
    // INSERT sport_parlay_order
    // saveWalletFreezeOutbox
} catch (Exception e) {
    riskExposureService.releaseExposure(reserve.getReservationNo(), "ORDER_FAILED");
    throw e;
}
```

### 7.2 SportsbookServiceImpl.placeBet

同上；legs 来自 selections。

### 7.3 Wallet / LedgerService

- **同步**：不再改 Ledger；仍在 MQ 异步 freeze  
- **异步 commit**：`WalletFreezeConsumer` 成功分支追加 `commitExposure`  
- **异步 release**：失败分支追加 `releaseExposure`

### 7.4 RiskEngineService

- **保留**：黑名单、BET_FREQ 等评分  
- **分工**：RiskEngine = 行为/信用风险；Exposure = **量化赔付限额**（硬拦截）  
- 建议：`BLOCK/FREEZE` 仍在 RiskEngine；`LIMIT` 可映射为降低 `max_exposure`

| 步骤 | 同步 | 异步 | 兜底 |
|------|------|------|------|
| checkExposure | ✅ | | |
| reserveExposure | ✅ | | Scheduler 释放过期 reserve |
| RiskEngine.evaluate | ✅ | | |
| INSERT order | ✅ | | |
| Outbox freeze | ✅ | | Outbox 重试 |
| commitExposure | | ✅ MQ | 对账任务 |
| releaseExposure | ✅ 异常回滚 | ✅ MQ fail | TTL Scheduler |

---

## 8. 如何避免「串关超卖」

1. **同步 reserve**：在 INSERT 之前占用 user + 全部 leg 的 market exposure  
2. **逐腿全额 liability 分摊**：串关 100 元 potential_win 责任分摊到每个 odds_id  
3. **Lua 原子**：10 并发串关只有 `available` 允许的数量能 reserve 成功  
4. **commit 对齐 freeze**：只有钱冻住才将 reserved 转 current  
5. **失败自动 release**：冻结失败 / 订单 CANCELLED 释放占用  
6. **与 wallet 双保险**：exposure 管「赔付能力」，wallet 管「本金能力」  

---

## 9. 时序图（文字版）

### 9.1 串关成功路径

```
Client → ParlayController.place
  → ParlayServiceImpl.placeParlayBet
      → [幂等 Redis] hit? return
      → validateStake / validateLegs
      → RiskExposureService.checkExposure
      → RiskExposureService.reserveExposure
           → Redis Lua (each leg + user)
           → DB exposure_reservation RESERVED
      → RiskEngineService.evaluate → ALLOW
      → INSERT sport_parlay_order PENDING
      → Outbox WALLET_FREEZE
      → return PENDING to client

OutboxRelay → MQ WalletFreezeConsumer
  → LedgerService.freeze (wallet:lock + balance check)
  → publish WalletConfirmed success

ParlayWalletConfirmConsumer
  → order ACCEPTED
  → RiskExposureService.commitExposure(orderNo)

[End] exposure COMMITTED, wallet frozen
```

### 9.2 并发穿透（被拦截）

```
Thread1 ─ reserve 60 liability ─ OK (available 100)
Thread2 ─ reserve 60 liability ─ FAIL (Lua: 100-60-60<0)
Thread2 ─ return BET_LIMIT_EXCEEDED (no order inserted)
```

### 9.3 冻结失败回滚

```
reserve OK → INSERT PENDING → Outbox
MQ freeze FAIL (balance insufficient)
  → WalletConfirmed success=false
  → ParlayWalletConfirmConsumer CANCELLED
  → releaseExposure(orderNo)
  → market/user reserved -= liability
```

---

## 10. 风险点与缓解

| 风险 | 缓解 |
|------|------|
| Redis 与 DB 不一致 | commit/release 双写；定时 reconcile job |
| reserve 后服务崩溃 | TTL 5min + Scheduler release |
| commit 重复 | commit 幂等：`biz_order_no` + state=COMMITTED 直接返回 |
| 串关部分 leg 成功部分失败 | reserve 全 leg 原子 batch；任一 leg 失败整笔 rollback |
| 结算后 exposure 未减 | SettlementService 调 `releaseExposureOnSettle` |
| 运维误配 max=0 | 默认从 sport_parlay_config / config_center 读取，启动校验 |

---

## 11. 实施路线（建议）

| Phase | 内容 |
|-------|------|
| P1 | DDL + RiskExposureService + Lua + 接入 ParlayServiceImpl |
| P2 | 接入 SportsbookServiceImpl + Wallet Consumer commit/release |
| P3 | Scheduler 对账 + Admin 限额配置 UI |
| P4 | 结算联动 exposure 释放 + 报表 |

---

## 12. 新增 REST API（内部/运维）

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/risk/exposure/check` | 只读校验 |
| POST | `/api/risk/exposure/reserve` | 预占（一般由 Service 内部调用） |
| POST | `/api/risk/exposure/commit` | 提交（Consumer 调用） |
| POST | `/api/risk/exposure/release` | 释放 |
| GET | `/api/risk/exposure/market/{oddsId}` | 查询盘口敞口 |

---

## 13. 文件清单（本方案交付）

| 文件 | 说明 |
|------|------|
| `docs/market-exposure-system-design.md` | 本文档 |
| `deploy/mysql/init/33-init-market-exposure.sql` | DDL |
| `sportbet-risk/.../ExposureStateEnum.java` | 状态枚举 |
| `sportbet-risk/.../RiskExposureService.java` | 服务接口 |
| `sportbet-risk/.../ExposureRedisScript.java` | Lua 脚本 holder |

集成改造（P1 实施时修改）：

- `ParlayServiceImpl.java`
- `SportsbookServiceImpl.java`
- `WalletFreezeConsumer.java`
- `ParlayWalletConfirmConsumer.java`
