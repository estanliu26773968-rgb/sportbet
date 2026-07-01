# 个人报表模块交付说明

## 入口

| 端 | 路径 |
|----|------|
| Web | 个人中心 → **个人报表** → `/profile/report` |
| App | 我的 → **个人报表** → `pages/profile/report/index` |

## 目录结构

```
deploy/mysql/init/
└── 08-init-personal-report.sql          # 建表 + 演示种子

sportbet-server/sportbet-report/
├── pom.xml
└── src/main/java/com/sportbet/report/
    ├── controller/PersonalReportController.java
    ├── service/PersonalReportService.java
    ├── service/impl/PersonalReportServiceImpl.java
    ├── mapper/{Rebate,ActiveMember,ThirdPartyGame}ReportMapper.java
    ├── domain/entity/*.java
    ├── domain/dto/PersonalReportQueryDTO.java
    ├── domain/vo/*.java
    └── support/ReportLabels.java
└── src/main/resources/mapper/*.xml

packages/sportbet-shared/
├── api/report.js
├── stores/report.js
└── types/report.js

sportbet-web/src/
├── api/report.js
├── stores/report.js
└── views/profile/report/index.vue

sportbet-app/src/pages/profile/report/index.vue
```

## API

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/report/rebate` | 返水报表 |
| GET | `/api/report/active-members` | 活跃会员（直属一级） |
| GET | `/api/report/third-party-games` | 第三方游戏 |

公共参数：`page`, `size`, `startTime`, `endTime`  
返水额外：`productType`  
第三方额外：`gamePlatform`, `gameCategory`

响应：

```json
{
  "code": 0,
  "data": {
    "total": 6,
    "records": [],
    "summary": {}
  }
}
```

## 权限

- Controller 类级 `@PreAuthorize` + `currentUserId()` 从 JWT 取 userId
- 所有 SQL `WHERE user_id = #{userId}`，禁止跨用户查询

## 本地验证

```powershell
# 1. 执行 SQL（新库自动 init；已有库手动执行 08-init-personal-report.sql）
# 2. 重启后端
npm run dev:server

# 3. Web
npm run dev:web
# 登录 user_id=90001 可见种子数据

# 4. App
npm run dev:app
```

## 查询优化

- `rebate_report`: `idx_rebate_user_date (user_id, stat_date)`
- `active_member_report`: `uk_active_user_date (user_id, stat_date)`
- `third_party_game_report`: `idx_tp_user_time (user_id, game_time)` + 平台/分类索引

汇总与分页分离：分页查 `records`，同条件 `SUM()` 查 `summary`，避免全表扫后内存聚合。
