# Market Exposure System 验收报告

> 验收日期：2026-06-19  
> 范围：P1 Exposure 系统（代码审计 + 压测 + SQL 对账 + MQ/Redis 静态验证）  
> 原则：**不新增功能**，仅验证、修复、报告

---

## 执行摘要

| 维度 | 结论 |
|------|------|
| **DDL** | ✅ 已部署（5 张表 + 种子配置） |
| **源码集成** | ✅ 已接入下注/MQ 链路（源码级） |
| **运行中服务 (:8080)** | ❌ **未部署 P1 代码**（`exposure_reservation` 始终为 0） |
| **并发超卖（实机）** | ❌ 旧链路：10/50 并发全成功，钱包穿透 |
| **代码审计** | ⚠️ 发现 2 个 P0 缺陷，**已修复**；4 个 P1 待办 |
| **MVP 标准** | ⚠️ **条件通过** — 需重新编译部署后再做一轮实机验收 |

**结论：源码达到 Exposure MVP 设计目标，但当前运行实例仍为 wallet-only；必须重启/ redeploy 后复验。**

---

## 0. 验收环境

| 项 | 值 |
|----|-----|
| API | `http://localhost:8080` (UP) |
| MySQL | `127.0.0.1:3308/sportbet` |
| Redis | `127.0.0.1:6530` (DB0) |
| 测试账号 | `jmuser11` |
| 验收脚本 | `sportbet-test/stress/exposure_acceptance.py` |
| 对账 SQL | `sportbet-test/stress/exposure_reconcile.sql` |
| k6 脚本 | `sportbet-test/stress/exposure-k6.js` |

### 0.1 关键发现：运行实例未加载 Exposure

压测后查询：

```sql
SELECT COUNT(*) FROM exposure_reservation;  -- 结果: 0
```

同时串关/单注 API 均返回 `code=0`，说明 **下注成功但未写 exposure 表** → 当前 JAR 为 P1 改造前版本。

**复验前置：**

```powershell
cd d:\sport\sportbet-server
# 需 JDK 17
mvn -pl sportbet-api -am package -DskipTests
# 重启 sportbet-api（docker profile）
```

---

## 1. 并发超卖验证（P0）

### 1.1 场景设计

| 参数 | 值 |
|------|-----|
| 用户余额 | 100 CNY（测试前 SQL 重置） |
| 单注 stake | 20 |
| 并发 | 10 / 50 |
| 盘口 | odds_id=50001, odds=2.15 |
| 预期 liability/笔 | 20×(2.15−1)=**23** |

### 1.2 实机结果（当前未部署 Exposure）

来源：`sportbet-test/stress/exposure_acceptance_result.json`

| 并发数 | API 成功 | API 限额拒绝 | exposure 记录 | 钱包余额 |
|--------|----------|--------------|---------------|----------|
| 10 | **10** | 0 | 0 | 0 |
| 50 | **50** | 0 | 0 | 0 |

**风险：旧架构下 10 笔×20=200 > 余额 100，全部 API 成功（异步 freeze 阶段才拒绝部分）→ 典型 wallet 穿透。**

### 1.3 源码预期行为（部署 P1 后）

```
reserveExposure (Redis Lua + DB) → 失败即 BET_LIMIT_EXCEEDED
→ 只有 reserve 成功才 INSERT 订单
```

| 防护层 | 机制 |
|--------|------|
| Redis | `current+reserved+delta ≤ max` Lua 原子 |
| DB | `addReserved` 乐观锁 + 条件 `≤ max_exposure` |
| 用户 cap | `user_exposure.max_exposure`（默认 200000，测试可压到 50） |

### 1.4 压测脚本

**Python（推荐，含 DB 对账）：**

```powershell
cd d:\sport\sportbet-test
python stress/exposure_acceptance.py --base http://localhost:8080 --account jmuser11 --password Abc12345
```

**k6：**

```powershell
# 先登录获取 TOKEN
k6 run -e BASE_URL=http://localhost:8080 -e TOKEN=<jwt> -e VUS=100 -e ITER=100 stress/exposure-k6.js
```

### 1.5 部署后验收 SQL

```sql
-- 不超 max
SELECT COUNT(*) FROM market_exposure
WHERE current_exposure + reserved_exposure > max_exposure + 0.0001;

SELECT COUNT(*) FROM user_exposure
WHERE current_exposure + reserved_exposure > max_exposure + 0.0001;

-- ACCEPTED 订单敞口
SELECT SUM(er.total_liability) FROM bet_order bo
JOIN exposure_reservation er ON er.biz_order_no = bo.order_no
WHERE bo.user_id = ? AND bo.status IN (1,2) AND er.state = 'COMMITTED';
```

---

## 2. 幂等验证（P0）

### 2.1 场景

- 同一 `idempotentKey` 顺序 10 次
- 同一 `idempotentKey` 并发 10 线程

### 2.2 实机结果

| 场景 | reservation 行数 | 判定 |
|------|------------------|------|
| 顺序 10 次 | **0** | ❌ Exposure 未运行 |
| 并发 10 次 | **0** | ❌ Exposure 未运行 |

API 层：`10/10` 均 `code=0`（Sportsbook 自有 Redis 幂等未阻止重复下单 — **不同 idempotentKey 时**；相同 key 时 sportsbook idempotent 会缓存返回，与 exposure 无关）。

### 2.3 源码幂等设计（审计通过）

| 层 | 机制 |
|----|------|
| DB | `UNIQUE(user_id, idempotent_key)` |
| DB | `UNIQUE(biz_order_no)` |
| Redis | `exposure:idempotent:{userId}:{key}` → reservationNo |
| 代码 | `reserveExposure` 先查 DB/Redis，命中则 `duplicate=true` 返回 |

### 2.4 验证步骤（部署后）

**SQL：**

```sql
-- 替换 YOUR_KEY
SELECT reservation_no, state, COUNT(*) OVER (PARTITION BY user_id, idempotent_key) cnt
FROM exposure_reservation
WHERE idempotent_key = 'YOUR_KEY';

-- 期望：1 行
SELECT user_id, idempotent_key, COUNT(*) c
FROM exposure_reservation GROUP BY user_id, idempotent_key HAVING c > 1;
-- 期望：0 行
```

**Redis：**

```
GET exposure:idempotent:{userId}:{idempotentKey}
-- 期望：EXP*  reservationNo

HGETALL parlay:exposure:{orderNo}
-- state: RESERVED → COMMITTED → RELEASED
```

---

## 3. MQ 延迟与失败验证（P0）

### 3.1 设计链路（源码审计）

```
reserve(同步) → INSERT PENDING → Outbox → WalletFreezeConsumer
  ├─ freeze OK  → commitExposure (WalletFreeze + Confirm 双路径幂等)
  └─ freeze FAIL → releaseExposure (WalletFreeze + Confirm CANCELLED 双路径幂等)
```

### 3.2 静态验证结论

| 场景 | 源码行为 | 判定 |
|------|----------|------|
| freeze 失败 | `WalletFreezeConsumer`: `!walletFrozen` → `releaseExposureByOrderNo` | ✅ |
| 订单 CANCELLED | `SportsbookWalletConfirmConsumer` / `ParlayWalletConfirmConsumer` → release | ✅ |
| commit 失败 | freeze 已成功时不 release（避免资金/敞口反向不一致） | ✅ |
| confirm 兜底 commit | 成功分支再次 `commitExposure`（COMMITTED 幂等返回） | ✅ |
| MQ 消费异常 nack | 订单保持 PENDING + exposure RESERVED | ⚠️ 依赖 TTL Scheduler（**未实现**） |

### 3.3 手工测试步骤（部署后）

1. 下单成功 → 查 `exposure_reservation.state=RESERVED`
2. 停止 RabbitMQ 或暂停 `WalletFreezeConsumer` 5 分钟
3. 确认 **无新 INSERT 绕过 reserve**（并发下注应被 Lua 拦截）
4. 恢复 MQ → 冻结成功 → `state=COMMITTED`
5. **模拟 freeze 失败**：余额设为 0 再下单 → 期望 `CANCELLED` + `RELEASED`

### 3.4 修复建议

| 问题 | 严重度 | 建议 |
|------|--------|------|
| 无 Scheduler 释放过期 RESERVED | **P1** | P2 实现 `expire_at < NOW()` 扫描释放 |
| PENDING 长期存在 | P1 | 订单超时取消任务 + exposure release |

---

## 4. Redis 与 DB 一致性验证（P0）

### 4.1 对账 SQL

```sql
-- 全量违规检查（见 exposure_reconcile.sql）
-- 当前执行结果：全部 0 违规（因无 reservation 数据）

-- 单用户 Redis vs DB 对账（部署后）
SELECT user_id, current_exposure, reserved_exposure, max_exposure
FROM user_exposure WHERE user_id = ?;
```

**Redis：**

```
HGETALL user:exposure:1:{userId}:CNY
-- 对比 current / reserved / max 与 DB 行
```

### 4.2 代码审计发现（已修复）

#### BUG-1 [P0 已修复] persistReservation 后 syncFromDb 覆盖 Redis

**问题：** `persistReservation` 在 Redis Lua 预占后调用 `syncMarketRedis/syncUserRedis`，用 DB 快照覆盖 Redis，并发场景下可能 **抹掉其他请求的 Redis reserved**。

**修复：** 移除 `persistReservation` 中的 `syncFromDb` 调用；Redis Lua 为热路径权威，commit/release 时用脚本更新。

#### BUG-2 [P0 已修复] release 先改 exposure 再 transition 状态

**问题：** 原逻辑先 release DB/Redis，再 `transitionState`。若 transition 失败，重试会导致 **双重 release**。

**修复：** 先 `transitionState` 抢占 RELEASED（`claimed=0` 则跳过），再执行 release。

### 4.3 剩余一致性风险

| ID | 问题 | 严重度 |
|----|------|--------|
| R-1 | `applyDbRelease*` / `commitReserved` 不检查 affected rows | P1 |
| R-2 | DB 写失败时 Redis compensate 仅 `batchReleaseReserved`，无事务性保证 | P1 |
| R-3 | `commitExposure` 先 DB 后 transitionState，transition 失败时 state 仍为 RESERVED 但 DB 已 commit | P1 |
| R-4 | 无定时 Redis↔DB reconcile job | P2 |

---

## 5. 串关风险验证（P0）

### 5.1 Liability 公式（源码）

```
total_liability = stake × (total_odds − 1)
foreach leg: allocated_liability = total_liability  // 保守全额分摊
```

### 5.2 计算样例（本次压测）

| 项 | 值 |
|----|-----|
| stake | 20 |
| leg1 odds | 2.15 (match 50001) |
| leg2 odds | 2.40 (match 50002) |
| total_odds | 2.15 × 2.40 = **5.16** |
| total_liability | 20 × (5.16−1) = **83.2** |
| 每腿分摊 | **83.2**（leg1 + leg2 各计 83.2） |
| market 累计（若两笔都成功） | 每 odds_id +83.2 reserved |

### 5.3 实机结果

- API：`code=0` 串关下单成功
- DB：`exposure_reservation` **无记录**（未部署）
- 源码：`ExposureLiabilityUtil.buildLegsWithFullAllocation` 审计 **正确**

### 5.4 部署后验证 SQL

```sql
SELECT order_no, total_liability, leg_allocations_json, state
FROM parlay_exposure WHERE order_no LIKE 'PL%' ORDER BY created_at DESC LIMIT 5;

SELECT odds_id, current_exposure, reserved_exposure, max_exposure
FROM market_exposure WHERE odds_id IN (50001, 500020);
```

---

## 6. 代码审计（P0）

### 6.1 组件审计矩阵

| 组件 | 并发安全 | 幂等 | 一致性 | 判定 |
|------|----------|------|--------|------|
| `RiskExposureServiceImpl` | Lua+version | DB+Redis idempotent | ⚠️ 见 R-1~R-3 | 修复后 **条件通过** |
| `ExposureRedisScript` | Lua 原子 | N/A | 脚本正确 | ✅ |
| `ParlayServiceImpl` | reserve 在 INSERT 前 | 有 | catch release | ✅ |
| `SportsbookServiceImpl` | 同上 | 有 | catch release | ✅ |
| `WalletFreezeConsumer` | N/A | MQ idempotent | commit/release 分离 | ✅ |
| `ParlayWalletConfirmConsumer` | N/A | MQ idempotent | 双路径 release/commit | ✅ |
| `SportsbookWalletConfirmConsumer` | N/A | MQ idempotent | 同上 | ✅ |

### 6.2 潜在 BUG 清单

| ID | 严重度 | 描述 | 状态 |
|----|--------|------|------|
| BUG-1 | P0 | Redis syncFromDb 覆盖并发 reserved | **已修复** |
| BUG-2 | P0 | release 双重释放 | **已修复** |
| BUG-3 | P1 | 无 RESERVED TTL Scheduler | 待 P2 |
| BUG-4 | P1 | `releaseExposureOnSettle` 直接 release 全量 current（非结算语义） | 待 P2 |
| BUG-5 | P1 | DB mapper 更新 0 行无告警 | 待加强 |
| BUG-6 | P2 | `loadOrCreateMarketExposure` 在 Redis 前写 DB | 低危 |

### 6.3 并发漏洞清单

| 漏洞 | 缓解 | 残余风险 |
|------|------|----------|
| 超卖 exposure | Redis Lua + DB 条件更新 | 低（部署后） |
| 重复 reserve | UK + idempotent 查重 | 低 |
| MQ 延迟穿透 | 同步 reserve 门禁 | 中（缺 Scheduler） |
| 双 commit/release | state 幂等检查 | 低 |

---

## 7. 压测结果汇总

| 测试项 | 结果 | 说明 |
|--------|------|------|
| 并发 10 单注 | ❌ 实机未验 Exposure | 旧服务 10/10 成功 |
| 并发 50 单注 | ❌ 同上 | 50/50 成功 |
| 幂等顺序 | ❌ reservation=0 | 未部署 |
| 幂等并发 | ❌ reservation=0 | 未部署 |
| 用户 cap 50 | ❌ 未拦截 | liability=50 仍 code=0 |
| 串关 liability | ⚠️ 仅公式审计 | DB 无记录 |
| SQL 对账 | ✅ 0 违规 | 无数据 trivial pass |

完整 JSON：`sportbet-test/stress/exposure_acceptance_result.json`

---

## 8. 风险问题清单

| # | 风险 | 影响 | 优先级 | 动作 |
|---|------|------|--------|------|
| 1 | **运行实例未部署 P1** | 所有 Exposure 验收无效 | **P0** | 重新编译部署 |
| 2 | Wallet 异步 freeze 穿透 | 余额外下单 | P0 | Exposure reserve 同步门禁（已实现，待部署） |
| 3 | 无过期 RESERVED 清理 | 幽灵 reserved | P1 | Scheduler P2 |
| 4 | Redis/DB 长期漂移 | 限额不准 | P1 | Reconcile job P2 |
| 5 | 结算未联动 exposure | current 不释放 | P2 | Settlement 集成 |

---

## 9. 修复方案（本次已落地）

### 9.1 代码修复

**文件：** `RiskExposureServiceImpl.java`

1. 删除 `persistReservation` 内 `syncMarketRedis/syncUserRedis` 调用  
2. `releaseReservationInternal` 改为先 `transitionState` 抢占 RELEASED，再执行 DB/Redis release

### 9.2 部署修复

```powershell
# JDK 17 环境
cd d:\sport\sportbet-server
mvn -pl sportbet-api -am clean package -DskipTests
# 重启 API 服务
```

### 9.3 部署后复验清单

- [ ] `python stress/exposure_acceptance.py` violations=0
- [ ] `exposure_reservation` 有数据且幂等=1 行
- [ ] 并发 10/余额 100/ stake 20 → 成功 ≤5
- [ ] `exposure_reconcile.sql` 全部 0 违规
- [ ] Redis `HGETALL user:exposure:1:{userId}:CNY` 与 DB 一致

---

## 10. MVP 标准评估

| 博彩行业 Market Exposure MVP 要求 | 源码 | 实机 |
|-----------------------------------|------|------|
| 同步 pre-bet reserve | ✅ | ❌ 未部署 |
| Market liability cap | ✅ | ❌ |
| User open exposure cap | ✅ | ❌ |
| 串关逐腿分摊 | ✅ | ❌ |
| Redis Lua 原子 | ✅ | ❌ |
| MQ commit/release 对齐 | ✅ | ❌ |
| 幂等 | ✅ | ❌ |
| TTL / Scheduler 兜底 | ❌ | ❌ |
| 结算联动 | ❌ | ❌ |

**判定：源码 = 条件 MVP；实机 = 未达标（wallet-only）。**

---

## 11. 是否可进入下一阶段

| 阶段 | 建议 |
|------|------|
| **立即** | 重新部署 P1 + 复跑 `exposure_acceptance.py` |
| **Scheduler（P2）** | 部署验证通过后可启动 |
| **Settlement 联动（P2）** | 需先修复 `releaseExposureOnSettle` 语义 |
| **运营限额后台（P3）** | 可在 Scheduler 之后 |

**结论：暂不建议进入 P2/P3，直至 P1 实机验收 6/6 通过。**

---

## 附录 A：Redis 检查命令

```
# 用户敞口
HGETALL user:exposure:1:2066785885692751874:CNY

# 盘口敞口
HGETALL market:exposure:1:50001

# 幂等映射
GET exposure:idempotent:2066785885692751874:YOUR_KEY

# 串关索引
HGETALL parlay:exposure:PLxxxx
```

## 附录 B：文件清单

| 文件 | 用途 |
|------|------|
| `sportbet-test/stress/exposure_acceptance.py` | 自动化验收 |
| `sportbet-test/stress/exposure-k6.js` | k6 并发压测 |
| `sportbet-test/stress/exposure_reconcile.sql` | SQL 对账 |
| `sportbet-test/stress/exposure_acceptance_result.json` | 本次结果 |
| `docs/exposure-acceptance-report.md` | 本报告 |
