# 推荐鼓励金多档位配置系统

## 概述

将原先写死在 `OperationAdminServiceImpl` 中的规则（3人 / 300流水 / 50元）升级为运营可配置的多档位系统。后台修改配置后，App 推广中心自动读取并展示，无需改代码。

## 数据库

| 表 | 说明 |
|---|---|
| `promotion_reward_config` | 档位配置（人数、流水、金额、时间、启用状态） |
| `promotion_reward_record` | 用户领取记录（每用户每档位唯一） |

初始化脚本：`deploy/mysql/init/11-init-promotion-reward-config.sql`

默认种子：档位1(3/300/50)、档位2(5/500/100)、档位3(10/1000/300)

## 状态机

### 档位展示态（前台计算）

```
未达标 NOT_QUALIFIED
  ↓ 达标且未领取
待领取 CLAIMABLE
  ↓ POST /claim
审核中 PENDING_REVIEW
  ↓ 后台通过
待发放 APPROVED（内部态，前台仍显示审核中）
  ↓ 批量发放
已领取 ISSUED
```

分支：`审核拒绝 REJECTED`；`活动结束未领 EXPIRED`

### 领取记录态（库表 `promotion_reward_record.status`）

`PENDING_REVIEW` → `APPROVED` → `ISSUED`  
`PENDING_REVIEW` → `REJECTED`

约束：`UNIQUE(user_id, config_id)`，每档位仅可领取一次。

## API

### 用户端 `/api/promotion/reward`

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/configs` | 启用且在有效期内的档位列表 |
| GET | `/progress` | 直属人数、达标人数、各档位进度与状态 |
| POST | `/claim` | 领取指定档位 `{ configId }` |

### 管理端 `/api/admin/promotion/reward`

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/config/list` | 全部档位配置 |
| POST | `/config/save` | 新增/编辑档位 |
| DELETE | `/config/{id}` | 删除档位（无领取记录时） |
| GET | `/list` | 审核列表 |
| POST | `/approve` | 审核通过 |
| POST | `/reject` | 审核拒绝 |
| POST | `/batch-issue` | 批量发放至钱包 |

## 目录结构

```
deploy/mysql/init/11-init-promotion-reward-config.sql

sportbet-server/sportbet-operation/
  controller/
    PromotionRewardController.java          # 用户 API
    AdminPromotionRewardController.java       # 管理 API
  domain/
    entity/PromotionRewardConfig.java
    entity/PromotionRewardRecord.java
    enums/PromotionRewardConfigStatus.java
    enums/PromotionRewardRecordStatus.java
    enums/PromotionRewardDisplayStatus.java
    dto/PromotionRewardConfigSaveDTO.java
    dto/PromotionRewardClaimDTO.java
    dto/PromotionRewardRecordQueryDTO.java
    vo/PromotionRewardConfigVO.java
    vo/PromotionRewardTierVO.java
    vo/PromotionRewardProgressVO.java
    vo/PromotionRewardRecordVO.java
  mapper/PromotionRewardConfigMapper.java
  mapper/PromotionRewardRecordMapper.java
  service/PromotionRewardService.java
  service/impl/PromotionRewardServiceImpl.java

packages/sportbet-shared/
  api/promotion.js
  stores/promotion.js
  types/promotion-reward.js

sportbet-app/src/pages/promotion/reward/index.vue

sportbet-admin/
  api/promotionReward.js
  constants/promotionReward.js
  views/operation/PromotionRewardConfig.vue
  views/operation/PromotionRewardAudit.vue
```

## 后台菜单

- **活动配置** → 推荐鼓励金配置
- **运营管理** → 推荐鼓励金审核

## 前台入口

推广中心 → 报表中心 → **推荐鼓励金**（`/pages/promotion/reward/index`）

## 达标计算

- 直属会员：`users.inviter_id = 当前用户`
- 单人流水：活动期内 `third_game_bet_order.valid_bet_amount` 汇总（已结算）
- 达标人数：流水 ≥ 档位要求的直属会员数

## 与旧系统关系

- 旧表 `referral_reward_record` 及月度定时任务保留，菜单隐藏为「推荐鼓励金(旧)」
- 新发放记录写入 `reward_issue_record`，类型 `PROMOTION_REWARD`

## 部署

```bash
# 1. 执行 SQL
mysql -h127.0.0.1 -P3308 -uroot -p sportbet < deploy/mysql/init/11-init-promotion-reward-config.sql

# 2. 重启后端
npm run dev:server

# 3. 启动管理端 / App
npm run dev:admin
npm run dev:app
```
