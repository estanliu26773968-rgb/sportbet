# SportBet APP 正式运营版升级交付

## 一、页面架构

```
sportbet-app/src/
├── pages/
│   ├── splash/index.vue          # 启动页
│   ├── auth/login.vue            # 登录
│   ├── auth/register.vue         # 注册
│   ├── home/index.vue            # 首页（轮播/公告/余额/快捷入口/热门推荐）
│   ├── lobby/index.vue           # 娱乐城大厅（左分类 + 右平台列表）★ 新增
│   ├── sports/index.vue          # 体育赛事（子页面，从大厅进入）
│   ├── wallet/index.vue          # 钱包中心（多钱包 + 流水）★ 升级
│   ├── promotion/index.vue       # 推广中心 ★ 新增
│   ├── profile/index.vue         # 个人中心 ★ 升级
│   ├── profile/report/index.vue  # 个人报表
│   └── orders/index.vue          # 注单中心
├── components/
│   ├── lobby/ProviderCard.vue    # 平台卡片
│   ├── home/QuickEntry.vue       # 快捷入口 6 项
│   ├── sports/...                # 体育组件
│   └── wallet/BalanceCard.vue    # 余额卡
└── pages.json                    # 5 Tab：首页/娱乐城/钱包/推广/我的
```

## 二、底部 Tab 导航

| Tab | 路径 | 说明 |
|-----|------|------|
| 首页 | `pages/home/index` | 轮播、公告、余额、快捷入口、热门推荐 |
| 娱乐城 | `pages/lobby/index` | 左 8 分类 + 右平台列表 |
| 钱包 | `pages/wallet/index` | 总余额、5 子钱包、充值/提现/转账、流水 |
| 推广 | `pages/promotion/index` | 邀请码/链接/二维码、团队统计、报表入口 |
| 我的 | `pages/profile/index` | 用户资料、设置菜单、退出 |

## 三、后端模块

### sportbet-lobby（新增）

```
sportbet-server/sportbet-lobby/
├── controller/LobbyController.java
├── service/LobbyService.java
├── service/impl/LobbyServiceImpl.java
├── mapper/{LobbyCategory,Provider,Recommend}Mapper.java
├── domain/entity|vo/
└── resources/mapper/*.xml
```

### 扩展接口

| 模块 | 接口 | 说明 |
|------|------|------|
| sportbet-lobby | `GET /api/lobby/categories` | 大厅分类 |
| sportbet-lobby | `GET /api/lobby/providers?categoryCode=` | 平台/彩种列表 |
| sportbet-lobby | `GET /api/lobby/recommend` | 首页推荐聚合 |
| sportbet-agent | `GET /api/promotion/team` | 推广团队概览 |
| sportbet-report | `GET /api/report/commission` | 佣金报表 |
| sportbet-wallet | `GET /api/wallet/portfolio?userId=` | 多钱包概览 |

已有报表接口：`/api/report/rebate`、`/api/report/active-members`、`/api/report/third-party-games`

## 四、MySQL

执行初始化脚本：

```bash
mysql -h 127.0.0.1 -P 3308 -u sportbet -p sportbet < deploy/mysql/init/09-init-lobby.sql
```

表：`lobby_category`、`lobby_provider`、`lobby_recommend`（含全部彩种/体育/真人/电子/捕鱼/棋牌/电竞种子数据）

## 五、sportbet-shared

```
packages/sportbet-shared/
├── api/lobby.js          # 大厅 API
├── api/promotion.js      # 推广 API
├── api/report.js         # + getCommissionReport
├── api/wallet.js         # + getPortfolio
├── stores/lobby.js       # useLobbyStore
├── stores/promotion.js   # usePromotionStore
├── stores/wallet.js      # + fetchPortfolio
├── types/lobby.js        # 常量/快捷入口/菜单
├── mock/lobby.js         # 离线 Mock 数据
└── index.js              # 统一导出
```

Web 与 App 共用 `@sportbet/shared`。

## 六、UI 风格

- 主色：`#D4AF37`（金色）
- 背景：`#0F1115`
- 卡片：圆角 + 阴影 `--shadow-card`
- CSS 变量定义于 `sportbet-app/src/App.vue`

## 七、本地启动

```bash
# 1. 数据库
mysql ... < deploy/mysql/init/09-init-lobby.sql

# 2. 后端
cd sportbet-server && mvn -pl sportbet-api -am package -DskipTests
npm run dev:server

# 3. App
cd sportbet-app && npm run dev:app
```

## 八、API 文档摘要

### GET /api/lobby/categories

```json
{ "code": 0, "data": [{ "code": "LOTTERY", "name": "彩票中心", "icon": "lottery", "sortOrder": 1 }] }
```

### GET /api/lobby/providers?categoryCode=LOTTERY

```json
{
  "code": 0,
  "data": [{
    "code": "CQSSC", "name": "重庆时时彩", "status": "OPEN", "statusLabel": "开放中",
    "onlineCount": 1280, "todayIssueCount": 288, "hotLabel": "热门", "routePath": "..."
  }]
}
```

### GET /api/lobby/recommend

```json
{
  "code": 0,
  "data": {
    "BANNER": [{ "title": "...", "subtitle": "...", "routePath": "..." }],
    "NOTICE": [...], "LOTTERY": [...], "SPORTS": [...], "GAME": [...]
  }
}
```

### GET /api/promotion/team

```json
{
  "code": 0,
  "data": {
    "inviteCode": "ABC123", "inviteLink": "https://sportbet.app/register?code=ABC123",
    "directMemberCount": 5, "teamCount": 12, "todayNewMembers": 1,
    "activeMemberCount": 8, "totalCommission": 1200.00, "todayCommission": 88.00
  }
}
```

### GET /api/wallet/portfolio?userId=10001

```json
{
  "code": 0,
  "data": {
    "totalBalance": 4289.31, "currency": "CNY",
    "accounts": [
      { "code": "CENTER", "name": "中心钱包", "balance": 4289.31 },
      { "code": "SPORTS", "name": "体育钱包", "balance": 0 }
    ]
  }
}
```

## 九、后续迭代建议

1. 彩票/真人/电子各子大厅页面（`pages/lottery/hall`、`pages/casino/hall` 等）
2. 充值/提现/转账对接 `payment` / `withdraw` / `crypto` API
3. Tab 图标替换为金色主题 SVG（`static/tab/lobby.png`、`promotion.png`）
4. 推广二维码生成（后端返回 base64 或前端 qrcode 组件）
