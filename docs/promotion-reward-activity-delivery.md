# 推荐鼓励金运营级活动系统

## 升级概述

在已上线的 `promotion_reward_config` / `promotion_reward_record` 基础上扩展，**不破坏原有数据**：

- 新增活动模板层（多活动并行）
- 档位归属活动（`activity_id`）
- 统计看板、自动发放、风控规则、异常审核

## 1. 数据库升级方案

| 变更 | 说明 |
|---|---|
| 新增 `promotion_reward_activity` | 活动模板 |
| 新增 `promotion_reward_risk_rule` | 风控规则（每活动 + 全局默认） |
| 新增 `promotion_reward_risk_record` | 风控异常审核 |
| 新增 `promotion_reward_blacklist` | 领取黑名单 |
| `promotion_reward_config` + `activity_id` | 档位归属活动 |
| `promotion_reward_record` + `activity_id` | 领取记录归属活动 |

迁移脚本：`deploy/mysql/init/12-init-promotion-reward-activity.sql`

- 自动创建「默认推荐活动」`DEFAULT_REFERRAL_2026`（id=120000001）
- 将原三档配置绑定到默认活动

## 2. 新增表结构 SQL

见 `12-init-promotion-reward-activity.sql`

## 3–8. 后端代码

```
sportbet-operation/
  domain/entity/
    PromotionRewardActivity.java
    PromotionRewardRiskRule.java
    PromotionRewardRiskRecord.java
    PromotionRewardBlacklist.java
    PromotionRewardConfig.java      (+activityId)
    PromotionRewardRecord.java      (+activityId)
  domain/enums/
    PromotionRewardActivityStatus.java
    PromotionRewardRiskStatus.java
    PromotionRewardRiskType.java
  domain/dto|vo/...
  mapper/...
  service/
    PromotionRewardActivityService.java
    PromotionRewardRiskService.java
    PromotionRewardService.java     (扩展)
  service/impl/...
  controller/
    PromotionRewardController.java
    AdminPromotionRewardController.java
  scheduler/
    PromotionRewardAutoIssueScheduler.java
    PromotionRewardRiskScanScheduler.java
```

### 用户 API

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/promotion/reward/activities` | 进行中活动 |
| GET | `/api/promotion/reward/configs?activityId=` | 活动档位 |
| GET | `/api/promotion/reward/progress?activityId=` | 进度（无参返回全部活动） |
| GET | `/api/promotion/reward/my-records` | 已领取记录 |
| POST | `/api/promotion/reward/claim` | 领取（含风控校验） |

### 管理 API

| 方法 | 路径 | 说明 |
|---|---|---|
| GET/POST/DELETE | `/api/admin/promotion/reward/activity/*` | 活动模板 CRUD |
| GET | `/api/admin/promotion/reward/stats` | 统计看板 |
| GET/POST | `/api/admin/promotion/reward/risk/rule` | 风控规则 |
| GET | `/api/admin/promotion/reward/risk/list` | 风控审核列表 |
| POST | `/api/admin/promotion/reward/risk/approve|reject|blacklist` | 风控操作 |

## 9. Admin 页面

| 菜单 | 页面 |
|---|---|
| 活动配置 → 推荐鼓励金模板 | `PromotionRewardActivityTemplate.vue` |
| 运营管理 → 推荐奖励统计 | `PromotionRewardStats.vue` |
| 运营管理 → 推荐鼓励金审核 | `PromotionRewardAudit.vue` |
| 运营管理 → 推荐奖励风控审核 | `PromotionRewardRiskAudit.vue` |

## 10. App 页面

`sportbet-app/src/pages/promotion/reward/index.vue`

- 多活动块展示
- 活动倒计时
- 奖励档位 + 进度
- 预计可获得奖励
- 已领取记录

## 11. 风控规则设计

```
领取前 checkBeforeClaim:
  1. 黑名单校验（全局 activity_id=0 + 活动级）
  2. 加载活动风控规则（无则继承全局 activity_id=0）
  3. 扫描：推广人 + 直属会员
     - 同IP（user_action_log.ip）
     - 同设备（user_action_log.device）
     - 同银行卡（withdraw_order.bank_info）
     - 同实名（users.kyc_id_number）
  4. 超阈值 → 写 promotion_reward_risk_record
     - auto_block=1 → 拉黑 + 禁止领取
     - auto_block=0 → 待人工审核
```

## 12. 定时任务设计

| 任务 | Cron | 说明 |
|---|---|---|
| `PromotionRewardAutoIssueScheduler` | `0 */5 * * * ?` | 扫描 `APPROVED` 且活动开启自动发放的记录并入账 |
| `PromotionRewardRiskScanScheduler` | `0 0 3 * * ?` | 每日扫描进行中活动的推广人风险 |

审核通过时若活动 `auto_issue_enabled=1`，也会**同步触发**单笔自动发放。

## 13. 完整目录结构

```
deploy/mysql/init/
  11-init-promotion-reward-config.sql   # 已有
  12-init-promotion-reward-activity.sql

docs/
  promotion-reward-config-delivery.md
  promotion-reward-activity-delivery.md

sportbet-server/sportbet-operation/   # 见上文

packages/sportbet-shared/
  api/promotion.js
  stores/promotion.js
  types/promotion-reward.js

sportbet-app/src/pages/promotion/reward/index.vue

sportbet-admin/
  api/promotionReward.js
  views/operation/
    PromotionRewardActivityTemplate.vue
    PromotionRewardStats.vue
    PromotionRewardRiskAudit.vue
    PromotionRewardAudit.vue
```

## 部署

```bash
mysql ... < deploy/mysql/init/12-init-promotion-reward-activity.sql
npm run dev:server
```
