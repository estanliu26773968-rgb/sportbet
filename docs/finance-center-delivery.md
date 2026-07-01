# 财务中心（Finance Center）— 交付文档

## 概述

建立平台级资金审核与财务监管系统。所有资金流可追踪、可审核、可对账，兼容账变系统、钱包系统、风控系统。

## 数据库设计

| 表名 | 说明 |
|------|------|
| `finance_recharge_audit` | 充值审核记录 |
| `finance_withdraw_audit` | 提现审核记录 |
| `finance_manual_adjust` | 人工加减款（申请→审批→执行） |
| `finance_transfer_record` | 三方游戏转账记录 |
| `finance_daily_report` | 财务日报 |
| `finance_monthly_report` | 财务月报 |
| `finance_risk_monitor` | 风险资金监控 |

**SQL：** `deploy/mysql/init/15-init-finance-center.sql`

## 后端模块

**模块：** `sportbet-server/sportbet-finance`

```
sportbet-finance/
├── controller/AdminFinanceController.java   → /api/admin/finance/*
├── service/impl/FinanceServiceImpl.java
├── scheduler/FinanceScheduler.java
├── security/FinanceSecurityExpressions.java
├── support/
│   ├── FinanceChangeSupport.java      → account_change_log + operation_log
│   └── FinanceWithdrawSupport.java    → 提现审核/打款（LedgerService）
├── domain/entity|dto|vo|enums/
└── mapper/
```

## 账变强一致性

| 层级 | 写入方式 |
|------|----------|
| `wallet_ledger` | `LedgerService`（唯一资金入口，幂等键防重复） |
| `account_change_log` | `FinanceChangeSupport`（充值/提现/人工调账） |
| `operation_log` | `FinanceChangeSupport.writeAuditLog`（审计日志） |

注：项目中无 `wallet_balance_log` 表，财务流水总账直接查询 `wallet_ledger`。

## 权限控制

| 角色 | 权限 |
|------|------|
| ADMIN | 全部 |
| FINANCE | 审核、打款、调账审批、风控处理 |
| OPERATOR | 充值/提现审核、调账申请 |
| AUDITOR | 只读 |

| 表达式 | 用途 |
|--------|------|
| `FinanceSecurityExpressions.READ` | 查询 |
| `FinanceSecurityExpressions.AUDIT` | 充值/提现审核 |
| `FinanceSecurityExpressions.PAYOUT` | 确认打款 |
| `FinanceSecurityExpressions.ADJUST_APPLY` | 申请调账 |
| `FinanceSecurityExpressions.ADJUST_APPROVE` | 审批调账 |

## 管理 API

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/admin/finance/dashboard` | 财务仪表盘 |
| GET | `/api/admin/finance/recharge/list` | 充值审核列表 |
| POST | `/api/admin/finance/recharge/{id}/audit` | 充值审核 |
| GET | `/api/admin/finance/withdraw/list` | 提现审核列表 |
| POST | `/api/admin/finance/withdraw/{id}/audit` | 提现审核/打款 |
| GET | `/api/admin/finance/adjust/list` | 人工调账列表 |
| POST | `/api/admin/finance/adjust/apply` | 申请调账 |
| POST | `/api/admin/finance/adjust/{id}/approve` | 审批调账 |
| GET | `/api/admin/finance/transfer/list` | 三方转账 |
| GET | `/api/admin/finance/ledger/list` | 流水总账 |
| GET | `/api/admin/finance/report/daily` | 财务日报 |
| GET | `/api/admin/finance/report/monthly` | 财务月报 |
| GET | `/api/admin/finance/risk/list` | 风险监控 |
| POST | `/api/admin/finance/risk/{id}/handle` | 风险处理 |

## 定时任务

| 时间 | 任务 |
|------|------|
| 每日 00:30 | 生成昨日财务日报 |
| 每月1日 01:00 | 生成上月财务月报 |
| 每10分钟 | 扫描大额交易 |
| 每5分钟 | 同步充提审核 + 风控扫描 + 三方转账 |

## 风控规则

| 类型 | 触发条件 | 默认评分 |
|------|----------|----------|
| LARGE_RECHARGE | 单笔充值 ≥ 10,000 | 70 |
| LARGE_WITHDRAW | 单笔提现 ≥ 5,000 | 75 |
| FREQUENT_WITHDRAW | 24h内提现 ≥ 5次 | 60 |
| CYCLE_RW | 48h内循环充提 ≥ 3次 | 80 |
| ARBITRAGE | 预留扩展 | 85 |
| HEDGE_BET | 预留扩展 | 90 |
| ABNORMAL_TURNOVER | 预留扩展 | 65 |

大额提现自动进入 `RISK_REVIEW` 状态。

## 财务日报计算逻辑

数据来源：
- 充值：`recharge_order`(status=2) + `usdt_recharge`(status=2)
- 提现：`withdraw_order`(status=3) + `usdt_withdraw`(status=3)
- 体育投注/GGR：`bet_order`
- 三方投注/GGR：`third_game_bet_order`
- 彩票：`lottery_order`
- 净利润：GGR - 当日奖励支出

## 财务月报计算逻辑

- 汇总 `finance_daily_report` 日报数据
- 代理佣金：`agent_commission_record`(ISSUED)
- VIP礼金：`vip_reward_record`(ISSUED)
- 活动奖励：`reward_issue_record`
- 月利润 = 月GGR - 佣金 - VIP - 活动

## 后台页面

| 菜单 | 页面 |
|------|------|
| 财务管理 → 财务中心 | `FinanceDashboard.vue` |
| 财务管理 → 充值审核 | `RechargeAudit.vue` |
| 财务管理 → 提现审核 | `WithdrawAudit.vue` |
| 财务管理 → 人工加减款 | `ManualAdjust.vue` |
| 财务管理 → 三方转账记录 | `TransferRecord.vue` |
| 财务管理 → 财务流水总账 | `LedgerList.vue` |
| 财务管理 → 财务日报 | `DailyReport.vue` |
| 财务管理 → 财务月报 | `MonthlyReport.vue` |
| 财务管理 → 风险资金监控 | `RiskMonitor.vue` |

## 部署

1. 执行 SQL：`deploy/mysql/init/15-init-finance-center.sql`
2. 编译：`mvn -pl sportbet-finance -am compile`
3. 重启 API 服务
