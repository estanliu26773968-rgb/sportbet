# 代理佣金结算系统

## 概述

在现有 `sportbet-agent` 模块（`agent_info`、`commission_record`、推广中心）基础上，新增可配置的多级代理佣金结算体系，兼容推荐鼓励金系统。

## 1. 数据库设计

| 表 | 说明 |
|---|---|
| `agent_level` | 代理等级及五类佣金比例 |
| `agent_commission_config` | 全局规则（计算模式、结算周期、自动发放） |
| `agent_commission_record` | 周期佣金结算记录 |
| `agent_team_statistics` | 团队统计快照 |
| `agent_commission_audit` | 佣金审核流转 |
| `agent_commission_risk` | 佣金风控 |

保留兼容：`commission_record`（逐笔体育佣金）、`agent_info`、`agent_relation`

## 2. SQL

`deploy/mysql/init/13-init-agent-commission-system.sql`

## 3–8. 后端（sportbet-agent/commission）

```
commission/
  domain/entity|enums|dto|vo/
  mapper/
  service/AgentCommissionService + impl
  controller/AgentTeamReportController
  controller/AdminAgentCommissionController
  scheduler/AgentCommissionSettleScheduler
  support/CommissionIssueSupport
  security/AgentCommissionSecurityExpressions
```

### 用户 API

- `GET /api/agent/team/report` — 团队报表

### 管理 API `/api/admin/agent/commission`

- `level/list|save|delete` — 等级配置
- `config|config/save` — 全局规则
- `audit/list|approve|reject|batch-issue` — 佣金审核
- `risk/list|approve|reject|blacklist` — 风控

## 9. 定时任务

| 任务 | Cron | 说明 |
|---|---|---|
| dailySettlement | `0 0 2 * * ?` | 日结算 |
| weeklySettlement | `0 30 2 ? * MON` | 周结算（配置为 WEEKLY 时） |
| monthlySettlement | `0 0 3 1 * ?` | 月结算（配置为 MONTHLY 时） |
| autoIssue | `0 */10 * * * ?` | 自动发放 |

## 10. Admin 页面

- 运营管理 → **代理佣金配置** `AgentCommissionConfig.vue`
- 运营管理 → **佣金审核** `AgentCommissionAudit.vue`

## 11. App 页面

- 推广中心 → **团队报表** `pages/promotion/team/index.vue`

## 12. 佣金结算流程

```
定时结算 / 手动触发
  → 汇总团队有效投注 + 净亏损（兼容 commission_record）
  → 按 agent_level 比例 + calc_mode 计算佣金
  → agent_commission_record (PENDING_AUDIT)
  → agent_commission_audit (PENDING_AUDIT)
  → 运营审核通过 → PENDING_ISSUE
  → 批量发放 / 自动发放
  → 钱包入账 + 账变 + 奖励记录
  → ISSUED
```

## 13. 风控设计

- 异常类型：刷返水、对刷、关联账号、异常流水
- 风控中/拉黑代理跳过结算
- 后台风控审核：通过 / 拒绝 / 拉黑

## 14. 计算模式

| 模式 | 公式 |
|---|---|
| VALID_BET | 有效投注 × 佣金比例 |
| NET_LOSS | 净亏损 × 佣金比例 |
| MIXED | 投注部分×权重 + 亏损部分×权重 |

## 15. 目录结构

见 `sportbet-server/sportbet-agent/src/main/java/com/sportbet/agent/commission/`

## 部署

```bash
mysql ... < deploy/mysql/init/13-init-agent-commission-system.sql
npm run dev:server
```
