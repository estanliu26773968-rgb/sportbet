# Phase 8：生产级上线收口（Go-Live Readiness）— 交付文档

## 概述

将 SportBet 从「工程完整」升级为**可真实上线运营、可承载真实资金流、可抗压、可审计**的生产级系统。完全兼容 finance / vip / agent / message / dashboard / rbac / gateway / config / risk 全模块体系。

**SQL：** `deploy/mysql/init/20-init-go-live.sql`  
**新增模块：** `sportbet-outbox`（事务性 Outbox）  
**核心改造：** 下注异步化、钱包 MQ 三阶段一致性、资金审计链路、风控决策引擎

---

## 一、最终系统架构图

```
                         ┌──────────────────────────────────────────┐
                         │  Nginx (SSL / 限流 / 灰度 / WS)          │
                         └────────────────────┬─────────────────────┘
                                              │
                         ┌────────────────────▼─────────────────────┐
                         │  sportbet-gateway (Trace/IP/RateLimit)   │
                         └────────────────────┬─────────────────────┘
                                              │
┌─────────────────────────────────────────────▼─────────────────────────────────────────────┐
│                              sportbet-api (Monolith 聚合启动)                                │
├─────────────────────────────────────────────────────────────────────────────────────────────┤
│  auth + rbac │ config(灰度) │ risk(决策引擎) │ outbox(事务消息) │ sportsbook │ wallet │ ...  │
└──────┬───────────────────────────────┬──────────────────────────────┬───────────────────────┘
       │                               │                              │
       ▼                               ▼                              ▼
   MySQL (主从)                    Redis (锁/缓存/限流)           RabbitMQ (Topic)
       │                               │                              │
       │  event_outbox ──relay──►        │                         wallet.freeze
       │  fund_audit_trace               │                         wallet.confirmed
       │  risk_decision_log              │                         sportsbook.bet
       │  wallet_ledger                  │                         DLQ (死信)
       │  account_change_log             │                              │
       └───────────────────────────────┴──────────────────────────────┘
                                              │
                         Prometheus ──► Grafana (QPS/P99/错误率/MQ积压)
```

### 资金主链路（三阶段一致性）

```
用户下注 ──► bet_order(PENDING)
              │
              ├─[同事务]─► event_outbox(WALLET_FREEZE)
              │
              └─[Outbox Relay 2s]─► MQ wallet.freeze
                                        │
                                        ▼
                                   LedgerService.freeze()
                                        │
                          ┌─────────────┼─────────────┐
                          ▼             ▼             ▼
                    wallet_ledger  account_change_log  fund_audit_trace
                          │
                          └─► MQ wallet.confirmed ──► bet_order(FROZEN)
```

---

## 二、钱包一致性设计

### 核心原则

| 原则 | 实现 |
|------|------|
| 不允许直接改余额 | 仅 `LedgerService` 通过 ledger 推导余额 |
| 幂等键 | `idempotentKey = bizType + ":" + bizOrderNo + ":" + direction` |
| 资金变更走 MQ | 下注冻结/结算经 Outbox → MQ → Consumer |
| 三阶段一致 | wallet → ledger → audit |

### 一致性模型

- **账本层：** 强一致（Redis 分布式锁 + DB 行锁 + 幂等表）
- **业务层：** 最终一致（Outbox + MQ 异步确认）
- **审计层：** 最终一致（fund_audit_trace + account_change_log 异步写入）

### 幂等保障

```
orderNo + bizType  →  wallet_ledger.uk_biz (biz_type, biz_order_no, direction)
                   →  mq_consume_log (message_id + queue_name)
                   →  event_outbox (aggregate_id + event_type)
```

### 余额推导公式

```
available_balance = SUM(ledger.direction=CREDIT) - SUM(DEBIT) - frozen_balance
frozen_balance    = SUM(ledger.direction=FREEZE) - SUM(UNFREEZE) - SUM(DEBITED)
```

禁止任何 `UPDATE wallet_account SET available_balance = ?` 绕过 ledger。

---

## 三、MQ 最终方案（含 Outbox）

### Exchange / Queue 拓扑

| Exchange | Queue | Routing Key | 生产者 | 消费者 |
|----------|-------|-------------|--------|--------|
| `wallet.topic` | `wallet.freeze` | `wallet.freeze` | OutboxRelay | WalletFreezeConsumer |
| `wallet.topic` | `wallet.confirmed` | `wallet.confirmed` | WalletFreezeConsumer | SportsbookWalletConfirmConsumer |
| `wallet.topic` | `wallet.settlement` | `wallet.settlement` | Settlement | WalletSettlementConsumer |
| `wallet.topic` | `wallet.ledger` | `wallet.ledger` | 各业务 | WalletLedgerConsumer |
| `sportsbook.topic` | `sportsbook.bet` | `sportsbook.bet` | ConfirmConsumer | 活动/VIP/代理 |

### Outbox Pattern 实现

**模块：** `sportbet-outbox`

| 组件 | 路径 | 职责 |
|------|------|------|
| `event_outbox` 表 | SQL 20 | 同事务写入待发布事件 |
| `OutboxServiceImpl` | outbox/service | save + relay |
| `OutboxRelayScheduler` | outbox/scheduler | 每 2 秒扫描 PENDING |
| `WalletMqProducer` | wallet/mq | 发布到 RabbitMQ |

**状态机：** `PENDING → PUBLISHED | FAILED`（max_retry=5）

### 本地事务一致性流程

```java
@Transactional
placeBet() {
    insert bet_order (PENDING)
    insert bet_detail
    insert fund_audit_trace (BET_PLACED)
    outboxService.save(WALLET_FREEZE, payload)  // 同事务
}
// 事务提交后，Scheduler relay → MQ
```

### DLQ + 幂等

- `MqDlqConfig`：消费失败 → `basicNack(requeue=false)` → 死信队列
- `MqIdempotentService`：`mq_consume_log` 去重，已接入 `WalletFreezeConsumer`、`SportsbookWalletConfirmConsumer`
- 人工补偿：查询 `event_outbox.status=FAILED` 或 DLQ 消息，手动 replay

---

## 四、风控决策引擎设计

### 架构

```
输入                          RiskEngineService              输出
─────────────────────────────────────────────────────────────────────
userId / bizType / amount  →  规则匹配 (risk_rule)      →  risk_score (0-100)
clientIp / deviceId        →  黑名单检查                →  decision
                           →  阈值判定 (config_center)  →  risk_decision_log
```

### 决策枚举

| 决策 | 含义 | 下注行为 |
|------|------|----------|
| ALLOW | 放行 | 正常下注 |
| LIMIT | 限制 | 降额（可扩展） |
| REVIEW | 人工审核 | 放行 + 标记 |
| FREEZE | 冻结 | **拒绝下注** |
| BLOCK | 阻断 | **拒绝下注** |

### 阈值配置（config_center）

| Key | 默认 | 说明 |
|-----|------|------|
| `risk.review.score.threshold` | 60 | 进入人工审核 |
| `risk.freeze.score.threshold` | 80 | 冻结决策 |
| `risk.block.score.threshold` | 95 | 阻断决策 |

### 接入点

- **下注前：** `SportsbookServiceImpl.placeBet()` 调用 `riskEngineService.evaluate()`
- **提现前：** payment 模块（已有 REST 接口，可按同样模式接入）
- **日志落库：** `risk_decision_log` + `risk_score_record`

### API

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/admin/risk/evaluate` | 实时评分 |
| GET | `/api/admin/risk/score/{userId}` | 用户当前评分 |

---

## 五、下注系统最终链路

### 异步下注流程（禁止同步扣款）

```
1. POST /api/sportsbook/bet
   ├─ 幂等检查 (idempotentKey)
   ├─ 赔率/赛事校验
   ├─ 风控评分 (FREEZE/BLOCK → 拒绝)
   ├─ INSERT bet_order (status=PENDING)
   ├─ INSERT bet_detail
   ├─ INSERT fund_audit_trace (phase=BET_PLACED)
   └─ INSERT event_outbox (WALLET_FREEZE)
   → 返回 { status: PENDING, orderNo }

2. OutboxRelay (2s) → MQ wallet.freeze

3. WalletFreezeConsumer
   ├─ MqIdempotentService 去重
   ├─ LedgerService.freeze()
   ├─ account_change_log 写入
   ├─ fund_audit_trace (phase=WALLET_FREEZE)
   └─ MQ wallet.confirmed

4. SportsbookWalletConfirmConsumer
   ├─ success → bet_order.status=FROZEN, freezeLedgerId=ledgerId
   │            fund_audit_trace (phase=BET_CONFIRMED)
   │            MQ sportsbook.bet (活动/VIP/代理)
   └─ fail    → bet_order.status=CANCELLED
                fund_audit_trace (phase=BET_CANCELLED)

5. 赛事结算 (不变，同步 ledger.settle)
   bet_order(SETTLED) + wallet_ledger(SPORT_SETTLE)
```

### 状态机

```
PENDING ──(wallet确认成功)──► FROZEN ──(结算)──► SETTLED
   │
   └──(wallet确认失败)──► CANCELLED
```

---

## 六、数据审计链路设计

### fund_audit_trace 阶段

| phase | 触发点 | ref_table |
|-------|--------|-----------|
| BET_PLACED | placeBet 落单 | bet_order |
| WALLET_FREEZE | WalletFreezeConsumer | wallet_ledger |
| BET_CONFIRMED | SportsbookWalletConfirmConsumer | bet_order |
| BET_CANCELLED | 冻结失败 | bet_order |
| SETTLED | 结算 | wallet_ledger |

### 查询 API

```
GET /api/admin/audit/trace?userId={uid}&orderNo={orderNo}
```

返回完整链路：用户 → 钱包 → ledger → 账变 → 订单确认

### 审计公式

```
audit_trace(user_id, order_no) =
  SELECT * FROM fund_audit_trace
  WHERE user_id = ? AND order_no = ?
  ORDER BY create_time ASC

交叉验证：
  wallet_ledger.amount SUM = fund_audit_trace.amount SUM (同 order_no)
  account_change_log.related_order_no = order_no
```

---

## 七、高并发优化方案

### 下注接口

| 层级 | 方案 | 实现 |
|------|------|------|
| 网关 | 限流 | GatewayRateLimitFilter (Redis 令牌桶) |
| 网关 | IP 黑名单 | GatewayIpBlacklistFilter |
| 应用 | 幂等 | SportsbookIdempotentService (Redis) |
| 应用 | 异步削峰 | Outbox + MQ 异步冻结 |
| DB | 行锁 | `odds_info SELECT FOR UPDATE` |
| 钱包 | 分布式锁 | Redis `account:{id}` 锁 |

### 提现接口

| 方案 | 说明 |
|------|------|
| 风控前置 | evaluate() 在创建提现单前 |
| Outbox 扩展 | 提现扣款同样走 event_outbox |
| 限流 | gateway 单独配置 withdraw 路径限流 |

### 钱包扣减

| 方案 | 说明 |
|------|------|
| Redis 预检 | 可选：Redis 缓存可用余额快速拒绝 |
| MQ 异步落库 | freeze/debit 全部 Consumer 处理 |
| 本地缓存削峰 | UnifiedCacheService 热点账户 |
| 熔断降级 | Gateway 限流 + SYSTEM_BUSY 快速失败 |

### 容灾

| 场景 | 策略 |
|------|------|
| MQ 重试 | Consumer Nack → DLQ，Outbox retry_count |
| Redis 宕机 | 降级直连 DB（锁超时加长） |
| DB 主从切换 | 读写分离 + 连接池 failover |
| 服务熔断 | Gateway 限流即熔断；可扩展 Resilience4j |

---

## 八、压测方案

### 压测环境

- 4C8G × 2（API + MySQL）
- Redis 单节点 + RabbitMQ 单节点
- 数据：10 万用户，人均余额 10000

### 场景与指标

| 场景 | 工具 | 并发 | 目标 QPS | P99 | 错误率 | 特殊指标 |
|------|------|------|----------|-----|--------|----------|
| 下注接口 | JMeter/k6 | 500 | ≥ 2000 | < 200ms | < 0.1% | **丢单率 = 0** |
| 钱包扣款 | 内部 MQ 压测 | 1000 msg/s | ≥ 5000 | < 100ms | < 0.01% | 余额一致性 100% |
| 登录 | k6 | 1000 | ≥ 3000 | < 150ms | < 0.5% | Token 有效 |

### 丢单率验证脚本

```sql
-- 下注后 5 分钟内，PENDING 订单不应残留（除余额不足取消）
SELECT COUNT(1) FROM bet_order
WHERE status = 0 AND created_at < DATE_SUB(NOW(), INTERVAL 5 MINUTE);

-- Outbox 无积压
SELECT COUNT(1) FROM event_outbox WHERE status = 'PENDING';

-- MQ 消费无失败
SELECT COUNT(1) FROM mq_consume_log WHERE status = 'FAILED' AND create_time > DATE_SUB(NOW(), INTERVAL 1 HOUR);

-- 资金对账：冻结金额 = 订单 stake
SELECT bo.order_no, bo.total_stake, wl.amount
FROM bet_order bo
LEFT JOIN wallet_ledger wl ON wl.biz_order_no = bo.order_no AND wl.direction = 'FREEZE'
WHERE bo.status = 1 AND wl.id IS NULL;
```

### 压测 Checklist

- [ ] Gateway 限流阈值已调优
- [ ] Outbox relay 间隔 ≤ 2s
- [ ] MQ prefetch 合理（建议 10-50）
- [ ] MySQL 连接池 max=50
- [ ] Redis 连接池 max=32
- [ ] Prometheus 告警规则已配置

---

## 九、上线 Checklist

### 资金一致性 ☑

- [ ] 下注不再同步调用 `ledgerService.freeze()`
- [ ] 所有资金变更经 `LedgerService`
- [ ] Outbox relay 正常运行（日志无 FAILED 堆积）
- [ ] `mq_consume_log` 无异常 FAILED

### 账变完整性 ☑

- [ ] `wallet_ledger` 每笔 freeze 有对应记录
- [ ] `account_change_log` 体育下注已写入
- [ ] `fund_audit_trace` 链路完整

### 风控 ☑

- [ ] 下注前风控评分生效
- [ ] FREEZE/BLOCK 拒绝下注
- [ ] `risk_decision_log` 有记录

### 基础设施 ☑

- [ ] MQ 无积压（`rabbitmqctl list_queues`）
- [ ] Redis 稳定（内存 < 80%，无频繁 OOM）
- [ ] DLQ 为空或已处理
- [ ] Nginx SSL 证书有效
- [ ] Prometheus + Grafana 可访问

### 业务验证 ☑

- [ ] 数据驾驶舱指标正确
- [ ] 财务报表对账一致（充值 - 提现 = 余额变动）
- [ ] 下注 → 冻结 → 结算 全链路手工走通
- [ ] `GET /api/admin/audit/trace` 返回完整链路

### 回滚预案 ☑

- [ ] DB 备份已完成
- [ ] 可切换同步扣款（feature flag，紧急回滚）
- [ ] Outbox FAILED 人工 replay 流程文档化

---

## 十、完整目录结构（Phase 8 增量）

```
sportbet-server/
├── sportbet-outbox/                          # ★ 新增：事务性 Outbox
│   └── src/main/java/com/sportbet/outbox/
│       ├── domain/entity/EventOutboxEntity.java
│       ├── domain/enums/OutboxEventType.java
│       ├── mapper/EventOutboxMapper.java
│       ├── service/OutboxService.java
│       ├── service/impl/OutboxServiceImpl.java
│       └── scheduler/OutboxRelayScheduler.java
│
├── sportbet-wallet/                          # ★ 增强
│   └── src/main/java/com/sportbet/wallet/
│       ├── mq/
│       │   ├── WalletMqProducer.java         # 新增
│       │   ├── WalletConfirmedMessage.java   # 新增
│       │   └── WalletFreezeConsumer.java     # 增强（幂等+审计）
│       ├── support/
│       │   ├── LedgerAuditSupport.java       # 新增
│       │   └── FundAuditTraceService.java    # 新增
│       └── controller/
│           └── FundAuditController.java      # 新增 audit_trace API
│
├── sportbet-sportsbook/                      # ★ 改造
│   └── src/main/java/com/sportbet/sportsbook/
│       ├── service/impl/SportsbookServiceImpl.java  # 异步下注
│       └── mq/SportsbookWalletConfirmConsumer.java  # 新增
│
├── sportbet-risk/                            # ★ 增强
│   └── domain/enums/RiskDecisionEnum.java    # +BLOCK
│       service/impl/RiskEngineServiceImpl.java # +decision_log
│
deploy/mysql/init/
└── 20-init-go-live.sql                       # event_outbox / fund_audit_trace / risk_decision_log

docs/
└── go-live-readiness-delivery.md             # 本文档
```

---

## 新增/变更文件清单

| 类型 | 路径 |
|------|------|
| SQL | `deploy/mysql/init/20-init-go-live.sql` |
| 模块 | `sportbet-server/sportbet-outbox/` |
| Producer | `wallet/mq/WalletMqProducer.java` |
| Consumer | `wallet/mq/WalletFreezeConsumer.java` (增强) |
| Consumer | `sportsbook/mq/SportsbookWalletConfirmConsumer.java` |
| 审计 | `wallet/support/FundAuditTraceService.java` |
| 审计 | `wallet/support/LedgerAuditSupport.java` |
| API | `wallet/controller/FundAuditController.java` |
| 改造 | `sportsbook/.../SportsbookServiceImpl.java` |
| 风控 | `risk/.../RiskEngineServiceImpl.java` |
| POM | parent + api + sportsbook 依赖 outbox/risk |

---

## 本地验证

```bash
# 1. 执行 SQL
mysql -h127.0.0.1 -P3308 -uroot -p < deploy/mysql/init/20-init-go-live.sql

# 2. 编译
cd sportbet-server && mvn -pl sportbet-api -am compile

# 3. 启动
mvn -pl sportbet-api spring-boot:run

# 4. 下注（返回 PENDING）
POST /api/sportsbook/bet

# 5. 等待 2-5 秒后查订单（应变 FROZEN）
GET /api/sportsbook/orders/{orderNo}

# 6. 审计链路
GET /api/admin/audit/trace?userId=1&orderNo=BOxxx
```

---

## 后续扩展建议

1. **提现/充值** 同样接入 Outbox + MQ 异步扣款
2. **Redis 预扣余额** 在下注接口前置快速校验
3. **Resilience4j** 对 wallet consumer 加熔断
4. **结算异步化** settlement 走 Outbox → wallet.settlement
5. **压测自动化** 集成 k6 到 CI nightly run
