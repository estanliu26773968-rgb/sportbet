# 数据驾驶舱（Analytics Dashboard）— 交付文档

## 概述

构建平台实时经营大屏，用于老板决策、运营分析、风控监控、收益监控。兼容财务中心、账变系统、风控系统。

## 数据库设计

| 表名 | 说明 |
|------|------|
| `dashboard_realtime_metrics` | 实时指标（Redis 为主，定期落库） |
| `dashboard_daily_snapshot` | 每日 KPI 快照 |
| `dashboard_product_metrics` | 产品线指标（体育/彩票/PG/PP/AG…） |
| `dashboard_risk_snapshot` | 风控快照 |
| `dashboard_financial_snapshot` | 资金流快照 |

**SQL：** `deploy/mysql/init/16-init-analytics-dashboard.sql`

## 后端模块

**模块：** `sportbet-server/sportbet-dashboard`

```
sportbet-dashboard/
├── controller/AdminAnalyticsController.java  → /api/admin/analytics/*
├── service/impl/DashboardServiceImpl.java
├── scheduler/DashboardScheduler.java
├── websocket/
│   ├── DashboardWebSocketConfig.java
│   └── DashboardWebSocketHandler.java
├── support/DashboardRedisCache.java
├── domain/entity|dto|vo/
└── mapper/
```

## API

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/admin/analytics/cockpit` | 驾驶舱全量数据 |

## WebSocket 设计

| 项目 | 说明 |
|------|------|
| 端点 | `ws://host/ws/dashboard` |
| 推送频率 | 每 5 秒 |
| 消息类型 | `DASHBOARD_UPDATE`（全量数据）、`ALERT`（大额交易弹窗） |
| 缓存 | Redis `dashboard:realtime`、`dashboard:feed`、`dashboard:online` |

### 消息格式

```json
{
  "type": "DASHBOARD_UPDATE",
  "data": { /* DashboardCockpitVO */ },
  "timestamp": 1710000000000
}
```

## 定时任务

| 频率 | 任务 |
|------|------|
| 每 5 秒 | 刷新实时指标 → Redis → WebSocket 广播 |
| 每 5 分钟 | 聚合产品线/风控/资金流快照 |
| 每日 00:05 | 生成昨日 `dashboard_daily_snapshot` |

## 实时数据计算逻辑

### 今日 KPI

| 指标 | 数据来源 |
|------|----------|
| 新增用户 | `users.created_at` |
| 登录用户 | `login_log` DISTINCT |
| 活跃用户 | 投注+充值 UNION |
| 首充人数 | `recharge_order` MIN(paid_at) |
| 充值/提现 | `recharge_order` + `usdt_*` / `withdraw_order` + `usdt_withdraw` |
| 投注/有效投注 | `bet_order` + `third_game_bet_order` + `lottery_order` |
| GGR | 体育 `stake-win` + 三方 `-win_loss` |
| 净利润 | GGR − `reward_issue_record` |

### 产品线

- 体育：`bet_order`
- 彩票：`lottery_order`
- 三方：按 `game_platform` 分组 `third_game_bet_order`

### 资金流

整合 `finance_transfer_record`、`agent_commission_record`、`vip_reward_record`、`reward_issue_record`

### 代理/VIP/风控

- 代理：`agent_info`、`agent_relation`、`agent_commission_record`
- VIP：`vip_user`、`vip_growth_record`、`vip_reward_record`
- 风控：`finance_risk_monitor`、`users.status=0`

## 前端

| 路径 | 页面 |
|------|------|
| 运营中心 → 数据驾驶舱 | `views/operation/AnalyticsDashboard.vue` |

### 组件

- KPI Cards（12 项核心指标）
- Line Chart（7 日充值/提现/GGR/投注趋势）
- Bar Chart（产品线 GGR 对比）
- Pie Chart（三方平台投注占比）
- VIP 分布柱状图
- 资金流面板
- 风控面板（含评分分布）
- 代理体系统计
- 实时动态 Feed
- WebSocket + 10 秒 HTTP 轮询兜底

### ECharts 配置

依赖：`echarts@^5.5.1`（已加入 `sportbet-admin/package.json`）

## 权限

`DashboardSecurityExpressions.READ` = ADMIN | OPERATOR | AUDITOR | FINANCE

## 部署

1. 执行 SQL：`deploy/mysql/init/16-init-analytics-dashboard.sql`
2. 安装前端依赖：`cd sportbet-admin && npm install`
3. 编译：`mvn -pl sportbet-dashboard -am compile`
4. 重启 API，访问后台「运营中心 → 数据驾驶舱」
