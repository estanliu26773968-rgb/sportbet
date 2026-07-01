# Go-Live 财务验收（Financial Audit）— 交付文档

## 概述

对 SportBet Phase 1–9 系统进行**资金一致性 + MQ一致性 + Outbox一致性 + 钱包对账**四位一体校验，适用于生产金融级上线验收。

**工具链：**

| 工具 | 路径 | 输出 |
|------|------|------|
| 对账 SQL | `deploy/mysql/audit/22-financial-reconciliation.sql` | 控制台结果集 |
| 财务验收器 | `scripts/financial-audit.mjs` | `docs/reconciliation_report.json` |
| MQ 幂等测试 | `scripts/mq-idempotency-test.mjs` | `docs/mq-idempotency-report.json` |

```bash
npm run audit:financial          # 完整财务验收
npm run audit:mq-idempotency     # MQ 幂等专项
mysql ... < deploy/mysql/audit/22-financial-reconciliation.sql
```

---

## 一、资金一致性模型

### 核心公式

```
wallet.available_balance = ledger_derived_available
wallet.frozen_balance      = active_bet_frozen_stake (+ other frozen)
wallet.total               = available + frozen

ledger_derived_available = Σ(IN) - Σ(OUT→available) - Σ(FREEZE) + Σ(UNFREEZE)
```

### 校验范围

| 数据源 | 表 | 角色 |
|--------|-----|------|
| 钱包余额 | `wallet_account` | 权威展示余额 |
| 账变流水 | `wallet_ledger` | 唯一资金变更记录 |
| 下注冻结 | `bet_order` (status=1) | 活跃冻结投注 |
| 人工调账 | `wallet_ledger` (`MANUAL_ADJUST`) + `account_change_log` | 财务调整 |

### Ledger 方向语义

| direction | 影响 |
|-----------|------|
| `IN` | available +amount |
| `OUT` | available -amount（若 before_available≠after_available）或 frozen -amount |
| `FREEZE` | available -amount, frozen +amount |
| `UNFREEZE` | available +amount, frozen -amount |

### 幂等键

```
uk_biz_idempotent (biz_type, biz_order_no, direction)
≡ orderNo + bizType + direction
```

---

## 二、Ledger 对账规则

### 规则 SQL（用户维度）

```sql
-- ledger 推导可用余额
SELECT user_id,
       SUM(CASE direction
           WHEN 'IN' THEN amount
           WHEN 'FREEZE' THEN -amount
           WHEN 'UNFREEZE' THEN amount
           WHEN 'OUT' THEN CASE WHEN before_available <> after_available THEN -amount ELSE 0 END
           ELSE 0 END) AS ledger_available
FROM wallet_ledger GROUP BY user_id;

-- 必须等于 wallet_account.available_balance（容差 0.0001）
```

### 快照校验（账户维度）

```sql
-- 最新 ledger.after_available = wallet_account.available_balance
-- 最新 ledger.after_frozen    = wallet_account.frozen_balance
```

完整脚本见 `deploy/mysql/audit/22-financial-reconciliation.sql`。

---

## 三、Outbox 一致性验证

### 检查项

| 检查 | 条件 | 级别 |
|------|------|------|
| PENDING = 0 | 无积压（稳态） | HIGH |
| FAILED = 0 | 无失败事件 | **CRITICAL** |
| 60s 内 PUBLISHED | `published_at - create_time ≤ 60` | HIGH |
| PENDING > 60s | 严重风险 | **CRITICAL** |
| 积压 > 1000 | 不可上线 | HIGH |

### 工具

`scripts/financial-audit.mjs` → `OUTBOX_*` 检查项

```sql
SELECT status, COUNT(1) FROM event_outbox GROUP BY status;
SELECT * FROM event_outbox WHERE status='PENDING' AND create_time < DATE_SUB(NOW(), INTERVAL 60 SECOND);
```

---

## 四、MQ 幂等验证

### 测试场景

| 场景 | 方法 | 期望 |
|------|------|------|
| 重复下注 idempotentKey | `POST /api/sportsbook/bet` ×2 | 同一 orderNo |
| 重复充值 idempotentKey | `POST /api/wallet/recharge` ×2 | 同一 ledgerId |
| Ledger UK 违反 | SQL 聚合 | duplicate_groups = 0 |
| MQ 消费 UK 违反 | `mq_consume_log` 聚合 | duplicate = 0 |

### 幂等键

| 层 | 键 |
|----|-----|
| Ledger | `biz_type + biz_order_no + direction` |
| MQ | `message_id + queue_name` |
| 业务 | `orderNo + bizType`（SPORT:FREEZE:{orderNo}） |

### 测试用例

| ID | 用例 | 判定 |
|----|------|------|
| MQ-01 | 同 idempotentKey 下注 2 次 | orderNo 相同 |
| MQ-02 | 下注后 FREEZE ledger 仅 1 条 | count=1 |
| MQ-03 | 余额扣减不超过 1 次 stake | diff ≤ stake |
| MQ-04 | wallet.freeze 消费日志存在 | mq_consume_log 有记录 |
| MQ-05 | wallet.confirmed 消费日志存在 | mq_consume_log 有记录 |
| MQ-06 | Ledger UK 无重复 | duplicate_groups=0 |

执行：`node scripts/mq-idempotency-test.mjs`

---

## 五、下注资金链路验证

### 标准流程

```
bet_order(PENDING=0)
  → event_outbox(WALLET_FREEZE)
  → MQ wallet.freeze
  → wallet_ledger(FREEZE) + wallet_freeze
  → wallet_account: available↓ frozen↑
  → MQ wallet.confirmed
  → bet_order(FROZEN=1)
```

### 验收标准

| 项 | 标准 |
|----|------|
| 状态流转 | ≤15s：PENDING → FROZEN |
| 禁止卡单 | PENDING >15s 数量 = 0 |
| 禁止跳步 | SETTLED 必有 freeze_ledger_id |
| 金额一致 | bet.total_stake = ledger.FREEZE.amount |
| 审计链路 | fund_audit_trace 含 BET_PLACED/WALLET_FREEZE/BET_CONFIRMED |

---

## 六、资金对账任务（每日）

### 任务清单

| # | 对账项 | SQL 段 |
|---|--------|--------|
| 1 | wallet_account vs wallet_ledger | `RECON_DAILY_USER` |
| 2 | wallet_account vs bet_order 冻结 | `active_frozen_stake` |
| 3 | ledger vs account_change_log | `CHECK_1_3_MANUAL_ADJUST` |
| 4 | frozen vs active bets | `CHECK_5_BET_FREEZE_AMOUNT` |

### 报告格式 `reconciliation_report.json`

```json
{
  "goNoGo": { "decision": "GO|NO-GO", "criticalCount": 0, "highCount": 0 },
  "userReconciliation": [
    {
      "user_id": 123,
      "balance_diff": 0,
      "ledger_diff": 0,
      "bet_diff": 0,
      "status": "OK"
    }
  ],
  "findings": [
    { "checkId": "OUTBOX_FAILED_ZERO", "severity": "CRITICAL", "status": "OK" }
  ]
}
```

### 定时执行建议

```cron
# 每日 04:00 对账
0 4 * * * node /opt/sportbet/scripts/financial-audit.mjs >> /var/log/sportbet-recon.log 2>&1
```

---

## 七、异常检测规则引擎

### 规则表

| 类型 | 条件 | 级别 | checkId |
|------|------|------|---------|
| 余额不一致 | balance_diff ≠ 0 | HIGH | WALLET_LEDGER_RECON |
| Ledger 缺失 | FROZEN 订单无 FREEZE ledger | CRITICAL | BET_FROZEN_HAS_LEDGER |
| MQ 积压 | Outbox PENDING > 1000 | HIGH | OUTBOX_BACKLOG |
| Outbox 失败 | FAILED > 0 | CRITICAL | OUTBOX_FAILED_ZERO |
| Outbox 超时 | PENDING > 60s | CRITICAL | OUTBOX_STALE_60S |
| 重复消费 | mq_consume_log 重复 | CRITICAL | MQ_CONSUME_IDEMPOTENT |
| 重复 Ledger | uk 违反 | CRITICAL | LEDGER_IDEMPOTENT_UK |
| 卡单 | PENDING > 15s | CRITICAL | BET_PENDING_STUCK |

### 架构

```
financial-audit.mjs
    ├─ SQL 检测层（MySQL 直查）
    ├─ API 检测层（幂等重复调用）
    ├─ findings[] 规则引擎
    └─ goNoGo 决策器
         ├─ CRITICAL > 0 → NO-GO
         └─ HIGH > 0     → NO-GO
```

### 告警接入（生产）

```
findings → Prometheus Pushgateway / Webhook
severity=CRITICAL → PagerDuty 立即告警
severity=HIGH     → Slack + 邮件
```

---

## 八、自动修复方案（安全级）

### 允许（REPAIR_MODE）

| 操作 | 条件 | 方式 |
|------|------|------|
| Outbox replay | status=FAILED, retry<5 | 更新 status=PENDING，Scheduler 重投 |
| MQ 重新投递 | DLQ 消息 | 人工审核后 replay 到原队列 |
| Ledger 补单 | 有 outbox 无 ledger | 基于 payload_json 重放 freeze |
| 余额 sync | ledger 正确、account 偏差 | `UPDATE wallet_account SET available_balance = (SELECT after_available FROM wallet_ledger ...)` |

### 禁止

| 操作 | 原因 |
|------|------|
| 删除 wallet_ledger | 破坏审计链 |
| 直接改 bet_order 状态 | 掩盖资金异常 |
| 跳过 Outbox 直接改余额 | 破坏一致性 |

### Repair SQL 模板（仅运维人工执行）

```sql
-- Outbox replay（单条）
UPDATE event_outbox SET status='PENDING', retry_count=0, update_time=NOW()
WHERE id = ? AND status='FAILED';

-- 余额强制同步（需双人复核）
UPDATE wallet_account wa
JOIN (
  SELECT account_id, after_available, after_frozen
  FROM wallet_ledger wl
  WHERE (account_id, created_at, id) IN (
    SELECT account_id, MAX(created_at), MAX(id) FROM wallet_ledger GROUP BY account_id
  )
) snap ON wa.id = snap.account_id
SET wa.available_balance = snap.after_available,
    wa.frozen_balance = snap.after_frozen
WHERE wa.id = ?;
```

---

## 九、压测校验（上线前）

### 场景

| 场景 | 规模 | 指标 |
|------|------|------|
| 下注压测 | 10 万请求 | QPS ≥ 2000 |
| MQ 堆积 | 压测后 | Outbox PENDING = 0 |
| 丢单率 | 压测后 | **= 0** |
| 重复扣款 | 压测后 | **= 0** |
| 资金偏差 | 对账后 | **= 0** |
| Ledger 写入 | 压测后 | 100%（FROZEN 订单均有 ledger） |

### 压测后验收流程

```bash
# 1. 压测结束立即执行
node scripts/financial-audit.mjs
node scripts/mq-idempotency-test.mjs

# 2. 确认
# - reconciliation_report.json → goNoGo.decision = GO
# - mq-idempotency-report.json → failed = 0
# - CHECK_5_PENDING_STUCK → 0 rows
```

---

## 十、系统最终资金一致性架构图

```
┌─────────────────────────────────────────────────────────────────────────┐
│                     Go-Live Financial Consistency                        │
├─────────────────────────────────────────────────────────────────────────┤
│  业务层                                                                  │
│  bet_order ──[同事务]──► event_outbox ──[Relay]──► RabbitMQ             │
│       │                        │                      │                  │
│       │                        │                      ├─ wallet.freeze   │
│       │                        │                      └─ wallet.confirmed│
│       │                        ▼                      ▼                  │
│       │                   PENDING→PUBLISHED      mq_consume_log(幂等)    │
│       │                                              │                  │
│       └──────────────────────────────────────────────┼──────────────────┤
│                                                      ▼                  │
│  资金层                                          LedgerService           │
│  wallet_account ◄── after_available/frozen ── wallet_ledger(UK幂等)    │
│       ▲                                      account_change_log          │
│       │                                      fund_audit_trace            │
│  对账层                                                                  │
│  financial-audit.mjs ──► reconciliation_report.json ──► GO / NO-GO   │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## 十一、风险清单（Top 10）

| # | 风险 | 影响 | 缓解 |
|---|------|------|------|
| 1 | Outbox FAILED 未清零 | 资金冻结丢失 | 阻断上线 + replay |
| 2 | PENDING 卡单 >15s | 用户资金悬空 | MQ/Consumer 扩容 |
| 3 | Ledger UK 重复 | 重复扣款 | CRITICAL 告警 + 停服 |
| 4 | wallet vs ledger 偏差 | 账目不平 | 强制对账 + repair |
| 5 | MQ 消费失败堆积 | 异步链路断裂 | DLQ 监控 + 重投 |
| 6 | Redis 锁失效 | 并发双扣 | Redis 高可用 + 幂等 UK |
| 7 | 主从延迟 | 读到的余额过期 | 资金读走主库 |
| 8 | 人工调账无 ledger | 审计缺失 | MANUAL_ADJUST 必须走 LedgerService |
| 9 | 多租户 tenant_id 遗漏 | 跨租户资金污染 | TenantLine 拦截器 |
| 10 | 压测后 Outbox 积压 | 延迟冻结 | 压测后强制 audit |

---

## 十二、Go-Live 财务验收 Checklist

### 阻断项（任一失败 = NO-GO）

- [ ] `event_outbox.FAILED` = 0
- [ ] `event_outbox.PENDING` 超过 60s 数 = 0
- [ ] `bet_order` PENDING 超过 15s 数 = 0
- [ ] Ledger 幂等 UK 无重复
- [ ] MQ 消费 UK 无重复
- [ ] FROZEN 订单 100% 有 FREEZE ledger
- [ ] `reconciliation_report.json` → decision = GO
- [ ] 丢单率 = 0（压测后）
- [ ] 重复扣款 = 0（压测后）
- [ ] 资金偏差 = 0（全用户对账）

### 建议项

- [ ] Outbox PUBLISHED 延迟 P99 < 5s
- [ ] fund_audit_trace 链路完整率 100%
- [ ] mq_consume_log FAILED（1h）= 0
- [ ] 人工调账均有 account_change_log

---

## 十三、上线最终判断标准（Go / No-Go）

### GO（允许上线）

```
ALL of:
  ✓ financial-audit.mjs exit code = 0
  ✓ mq-idempotency-test.mjs exit code = 0
  ✓ goNoGo.criticalCount = 0
  ✓ goNoGo.highCount = 0
  ✓ 压测后三零：丢单率=0, 重复扣款=0, 资金偏差=0
  ✓ 运维 on-call + repair 流程文档就绪
```

### NO-GO（禁止上线）

```
ANY of:
  ✗ Outbox FAILED > 0
  ✗ Ledger 重复记录 > 0
  ✗ PENDING 卡单 > 0（>15s）
  ✗ 任一用户 balance_diff ≠ 0
  ✗ MQ 幂等测试失败
  ✗ 压测丢单率 > 0
```

### 决策输出

```json
{
  "goNoGo": {
    "decision": "GO",
    "criticalCount": 0,
    "highCount": 0,
    "signedBy": "Financial Audit Tool",
    "timestamp": "2026-06-09T12:00:00Z"
  }
}
```

---

## 快速执行

```bash
# 1. 确保服务运行
curl http://localhost:8080/api/health

# 2. 完整财务验收
npm run audit:financial

# 3. MQ 幂等专项
npm run audit:mq-idempotency

# 4. SQL 人工复核
mysql -h127.0.0.1 -P3308 -usportbet -psportbet123 sportbet \
  < deploy/mysql/audit/22-financial-reconciliation.sql

# 5. 查看报告
cat docs/reconciliation_report.json | jq .goNoGo
```
