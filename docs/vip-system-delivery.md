# VIP会员成长体系 — 交付文档

## 概述

建立完整 VIP 等级系统，支持成长值累计、升级奖励、周/月/生日礼金、专属客服、权益展示、后台配置、礼金领取与风控审核。兼容推广中心、代理佣金、账变系统。

## 数据库设计

| 表名 | 说明 |
|------|------|
| `vip_level` | VIP0–VIP10 等级配置（成长值门槛、各类礼金） |
| `vip_privilege` | 每等级权益（提现次数/额度、专属客服、返水加成） |
| `vip_growth_config` | 成长值来源比例（充值/投注/有效投注/活动） |
| `vip_user` | 用户 VIP 状态（等级、累计成长值） |
| `vip_growth_record` | 成长值变更记录 |
| `vip_reward_record` | 礼金记录（升级/周/月/生日/救援） |
| `vip_risk_record` | 风控记录 |

**SQL 脚本：** `deploy/mysql/init/14-init-vip-system.sql`

## 后端模块

**模块：** `sportbet-server/sportbet-vip`

```
sportbet-vip/
├── controller/
│   ├── VipController.java           → /api/vip/*
│   └── AdminVipController.java      → /api/admin/vip/*
├── domain/entity|dto|vo|enums/
├── mapper/
├── service/impl/VipServiceImpl.java
├── scheduler/VipScheduler.java
├── security/VipSecurityExpressions.java
└── support/VipIssueSupport.java
```

### 用户 API

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/vip/center` | VIP 中心概览 |
| POST | `/api/vip/reward/{id}/claim` | 领取礼金 |

### 管理 API

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/admin/vip/level/list` | 等级列表 |
| POST | `/api/admin/vip/level/save` | 保存等级 |
| DELETE | `/api/admin/vip/level/{id}` | 停用等级 |
| GET | `/api/admin/vip/growth/config/list` | 成长值规则 |
| POST | `/api/admin/vip/growth/config/save` | 保存规则 |
| GET | `/api/admin/vip/reward/list` | 礼金记录 |
| POST | `/api/admin/vip/reward/{id}/issue` | 发放礼金 |
| POST | `/api/admin/vip/reward/{id}/reject` | 拒绝礼金 |
| GET | `/api/admin/vip/risk/list` | 风控列表 |
| POST | `/api/admin/vip/risk/{id}/review` | 风控审核 |

## 成长值规则

| 来源 | 默认规则 |
|------|----------|
| 充值 | 100元 = 10成长值 |
| 投注 | 100元 = 0.5成长值 |
| 有效投注 | 100元 = 1成长值 |
| 活动奖励 | 100元 = 5成长值 |

数据来源：
- 充值：`recharge_order` + `usdt_recharge`（status=2）
- 投注：`bet_order` + `third_game_bet_order`
- 有效投注：`third_game_bet_order.valid_bet_amount` + `turnover_statistics`

## 定时任务

| 时间 | 任务 |
|------|------|
| 每日 01:00 | 统计昨日成长值、自动升级 |
| 每周一 06:00 | 生成周礼金 |
| 每月1日 06:30 | 生成月礼金 |
| 每日 07:00 | 生日礼金（`user_profile.birthday`） |
| 每30分钟 | 风控扫描 |
| 每10分钟 | 自动发放已领取礼金 |

## 账变兼容

- 钱包：`LedgerBizType.VIP_REWARD`
- 账变：`account_change_log.change_type = VIP_REWARD`
- 发放记录：`reward_issue_record.reward_type = VIP_REWARD`
- 写入方式：`VipIssueSupport`（JDBC，避免模块循环依赖）

## 风控方案

| 类型 | 检测逻辑 | 处理 |
|------|----------|------|
| 同IP | 7天内同 IP ≥3 账号 | 限制领取 |
| 同设备 | 7天内同 UA ≥3 账号 | 限制领取 |
| 异常投注 | 单日三方投注 ≥500 笔 | 限制领取 |
| 套利账号 | 预留扩展 | 人工审核 |

风控确认后 `vip_user.claim_blocked=1`，解除后恢复。

## 前台

| 入口 | 路径 |
|------|------|
| 我的 → VIP中心 | `pages/profile/vip/index` |
| 首页快捷入口 VIP | 同上 |

展示：当前等级、成长值、进度条、可领礼金、权益列表、领取记录。

## 后台

| 菜单 | 页面 |
|------|------|
| 运营管理 → VIP配置 | `VipConfig.vue` |
| 运营管理 → VIP礼金审核 | `VipRewardAudit.vue` |
| 运营管理 → VIP风控审核 | `VipRiskAudit.vue` |

## 部署步骤

1. 执行 SQL：`deploy/mysql/init/14-init-vip-system.sql`
2. 编译：`mvn -pl sportbet-vip -am compile`
3. 重启 API 服务
4. 后台菜单刷新后即可配置

## 权益体系

| 等级 | 成长值 | 周礼金 | 月礼金 | 返水加成 | 专属客服 |
|------|--------|--------|--------|----------|----------|
| VIP0 | 0 | — | — | 0% | 否 |
| VIP1 | 100 | 8 | 28 | +0.1% | 否 |
| VIP2 | 500 | 18 | 58 | +0.2% | 否 |
| ... | ... | ... | ... | ... | ... |
| VIP10 | 200000 | 588 | 3888 | +1.0% | 是 |

（种子数据见 SQL，后台可调整）
