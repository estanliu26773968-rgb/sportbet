# SportBet APP MVP 交付说明

> Phase 0 + Phase 1 已完成。技术栈：UniApp + Vue3 + uni-ui + Pinia + `@sportbet/shared`。

---

## 1. 目录结构

```
d:\sport\
├── package.json                    # monorepo 根（npm workspaces）
├── pnpm-workspace.yaml
├── packages/
│   └── sportbet-shared/            # Web/APP 共享业务层
│       ├── api/                    # 13 个 API 模块
│       ├── stores/                 # user / wallet / odds
│       ├── utils/                  # request / storage / format / userId
│       ├── websocket/              # wsClient / wsManager
│       └── platform/               # web.js / uni.js 平台适配
├── sportbet-app/                   # UniApp 用户端
│   ├── src/
│   │   ├── pages/
│   │   │   ├── splash/index.vue
│   │   │   ├── auth/login.vue, register.vue
│   │   │   ├── home/index.vue
│   │   │   ├── sports/index.vue
│   │   │   ├── wallet/index.vue
│   │   │   ├── profile/index.vue
│   │   │   └── orders/index.vue
│   │   ├── components/
│   │   │   ├── home/QuickEntry.vue
│   │   │   ├── sports/MatchCard.vue, OddsGrid.vue, BetSlipSheet.vue
│   │   │   └── wallet/BalanceCard.vue
│   │   ├── pages.json              # 4 Tab + 子页面
│   │   ├── manifest.json
│   │   ├── App.vue
│   │   └── main.js
│   ├── .env.development
│   └── vite.config.js              # 代理 /api、/ws → :8080
├── scripts/
│   ├── create-tab-icons.js
│   └── sync-shared-from-web.mjs    # 从 web 同步 shared（UTF-8）
├── sportbet-web/                   # 未改动，继续独立运行
├── sportbet-admin/                 # 未改动
└── sportbet-server/                # 未改动
```

---

## 2. 新增文件（主要）

### 工程与共享层

| 路径 | 说明 |
|------|------|
| `package.json`（根） | npm workspaces |
| `pnpm-workspace.yaml` | pnpm 兼容 |
| `packages/sportbet-shared/**` | 共享 API / Store / WS / Platform |
| `scripts/create-tab-icons.js` | Tab 图标生成 |
| `scripts/sync-shared-from-web.mjs` | 从 web 同步 shared |

### sportbet-app

| 路径 | 说明 |
|------|------|
| `src/main.js` | Pinia + platform 初始化 + JWT 守卫 |
| `src/App.vue` | 主题、登录态恢复 |
| `src/pages.json` | 4 Tab：首页/体育/钱包/我的 |
| `src/pages/splash/index.vue` | 启动页 |
| `src/pages/auth/login.vue` | 登录 |
| `src/pages/auth/register.vue` | 注册 |
| `src/pages/home/index.vue` | 首页 + 快捷入口 |
| `src/pages/sports/index.vue` | 赛事 + WS + 投注单 |
| `src/pages/wallet/index.vue` | 余额 + 流水 |
| `src/pages/profile/index.vue` | 个人中心 |
| `src/pages/orders/index.vue` | 体育注单查询 |
| `src/components/**` | MatchCard / OddsGrid / BetSlipSheet 等 |
| `src/static/tab/*.png` | TabBar 图标 |
| `.env.development` | API/WS 环境变量 |

---

## 3. 修改文件

| 文件 | 改动 |
|------|------|
| `docs/mobile-app-architecture.md` | 架构方案（已有） |
| `docs/mobile-app-mvp-delivery.md` | 本文档 |

**未修改**：`sportbet-web`、`sportbet-admin`、`sportbet-server`

---

## 4. 启动方式

### 前置：后端 API

```powershell
# 确保 Spring Boot 在 8080 运行
# 参考项目 README / deploy/scripts/start-dev.ps1
```

### APP（H5 调试，推荐先验 MVP）

```powershell
cd d:\sport
npm install --workspace=sportbet-app --workspace=@sportbet/shared
cd sportbet-app
npm run dev:h5
# 默认 http://localhost:5175（端口占用时自动 +1）
```

### Web 端（不受影响）

```powershell
cd d:\sport\sportbet-web
npm run dev
# http://localhost:5173
```

### 真机 / App 打包（后续）

```powershell
cd d:\sport\sportbet-app
# 修改 .env.development 中 API 为局域网 IP
npm run dev:app    # 需 HBuilderX 或 Android/iOS 模拟器
npm run build:app
```

---

## 5. MVP 核心链路

```
启动页 → 登录(JWT) → 首页
                    ↓
              体育 Tab → 赛事列表 → WS 实时赔率
                    ↓
              选择盘口 → BetSlip 下注 → 余额更新
                    ↓
              钱包 Tab / 注单中心 → 查询流水与注单
```

### JWT 登录态

- Token 存储：`uni.setStorageSync('sportbet:access_token')`
- 请求头：`Authorization: Bearer {token}`
- 401 自动清 session 并跳转登录页
- 退出登录：清 token + 断开 WebSocket

### WebSocket

- 地址：`ws://localhost:8080/ws/odds`（H5 开发走 vite proxy）
- 消息：`ODDS_UPDATE` / `MATCH_UPDATE` → `odds` store
- 自动重连 + App 前台恢复重连（`uni.onAppShow`）

---

## 6. 验收步骤

| # | 步骤 | 预期 |
|---|------|------|
| 1 | 启动后端 + `npm run dev:h5` | APP 可打开，显示启动页 |
| 2 | 未登录访问 Tab 页 | 跳转登录页 |
| 3 | 使用测试账号登录 | 进入首页，显示用户名 |
| 4 | 首页「热门赛事」 | 显示赛事列表（需 DB 有 seed 数据） |
| 5 | 切换「体育」Tab | 顶部 WS 状态变为「实时已连接」 |
| 6 | 选择赛事 + 赔率 | 底部弹出投注单 |
| 7 | 输入金额确认下注 | Toast 成功，订单号返回 |
| 8 | 切换「钱包」Tab | 余额减少，流水有记录 |
| 9 | 钱包 → 注单查询 | 列表显示刚下的注单 |
| 10 | 「我的」→ 退出登录 | 回到登录页，Token 清除 |
| 11 | `sportbet-web` 仍 `npm run dev` | Web 端正常，互不影响 |

### 测试账号

使用现有 smoke test / 注册流程创建的账号，或：

```
POST /api/auth/register
POST /api/auth/login
```

---

## 7. 后续 Phase 2

- 彩票 / 娱乐场 / 活动 / VIP / 代理（首页入口已预留「即将上线」）
- USDT 充值提款、扫码、推送
- Android/iOS 原生打包与生物识别

---

*交付版本：MVP v1.0 · 2026-06-10*
