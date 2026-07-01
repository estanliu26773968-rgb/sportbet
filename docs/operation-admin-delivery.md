# 运营后台（Operation Admin）交付文档

## 目录结构

```
sportbet-server/sportbet-operation/
├── controller/AdminOperationController.java
├── scheduler/ReferralRewardScheduler.java
├── service/OperationAdminService.java
├── service/impl/OperationAdminServiceImpl.java
├── mapper/*.java + resources/mapper/*.xml
├── domain/entity|dto|vo|enums/
├── security/OperationSecurityExpressions.java
└── support/OperationExportSupport.java

sportbet-admin/src/
├── api/operation.js
├── constants/operation.js
└── views/operation/
    ├── AccountChangeList.vue
    ├── UserActionLog.vue
    ├── ThirdGameReport.vue
    ├── ReferralRewardManage.vue
    └── RewardIssueList.vue

deploy/mysql/init/10-init-operation-admin.sql
```

## 数据库表

| 表名 | 说明 |
|------|------|
| `account_change_log` | 账变中心 |
| `user_action_log` | 用户行为审计 |
| `third_game_bet_order` | 三方游戏注单 |
| `referral_reward_record` | 推荐鼓励金 |
| `reward_issue_record` | 运营奖励发放 |

## API 列表

| 方法 | 路径 | 权限 | 说明 |
|------|------|------|------|
| GET | `/api/admin/operation/account-change/list` | READ | 账变分页 |
| GET | `/api/admin/operation/account-change/export` | READ | 账变导出 CSV |
| GET | `/api/admin/operation/user-action/list` | READ | 行为日志 |
| GET | `/api/admin/operation/third-game/list` | READ | 三方注单+统计 |
| GET | `/api/admin/operation/third-game/export` | READ | 三方注单导出 |
| GET | `/api/admin/operation/referral-reward/list` | READ | 推荐鼓励金列表 |
| POST | `/api/admin/operation/referral-reward/generate` | WRITE | 生成名单 |
| POST | `/api/admin/operation/referral-reward/approve` | WRITE | 审核通过 |
| POST | `/api/admin/operation/referral-reward/reject` | WRITE | 审核驳回 |
| POST | `/api/admin/operation/referral-reward/batch-issue` | REWARD_ISSUE | 批量发放 |
| GET | `/api/admin/operation/referral-reward/export` | READ | 导出名单 |
| GET | `/api/admin/operation/reward-issue/list` | READ | 奖励发放记录 |

## 权限设计

| 角色 | 代码 | 权限 |
|------|------|------|
| 超级管理员 | ADMIN | 全部 |
| 运营主管/专员 | OPERATOR | 查询 + 审核 + 生成名单 |
| 财务 | FINANCE | 查询 + 批量发放奖励 |
| 审计 | AUDITOR | 只读 |

设置方式：`UPDATE user_profile SET role='OPERATOR' WHERE user_id=?`

## 定时任务

`ReferralRewardScheduler` — cron `0 59 23 L * ?`（每月最后一天 23:59）自动统计推荐鼓励金名单。

## 推荐鼓励金规则

- 自然月统计
- 直属达标 ≥ 3 人
- 每人月流水 ≥ 300
- 奖励 50 元/月
- 流程：待统计 → 待审核 → 待发放 → 已发放

## 启动

```bash
mysql ... < deploy/mysql/init/10-init-operation-admin.sql
cd sportbet-server && mvn -pl sportbet-api -am package -DskipTests
npm run dev:server
cd sportbet-admin && npm run dev
```

后台地址：http://localhost:5174 → 运营管理菜单
