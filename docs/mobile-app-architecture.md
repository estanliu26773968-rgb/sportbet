# SportBet 移动端 APP 架构与迁移方案

> **范围**：仅用户端 APP（Android / iOS），后台管理系统 `sportbet-admin` 保持 Web 端，不参与 APP 开发。  
> **技术栈**：UniApp + Vue3 + Pinia + Axios  
> **约束**：复用现有 Spring Boot API，**禁止修改后端接口**。

---

## 1. 整体架构

```mermaid
flowchart TB
  subgraph clients [客户端]
    WEB[sportbet-web<br/>Vue3 + Vite + Element Plus]
    APP[sportbet-app<br/>UniApp + Vue3 + uni-ui]
    ADMIN[sportbet-admin<br/>Web 后台 · 不在 APP 范围]
  end

  subgraph shared [共享层 packages/sportbet-shared]
    API[api/*]
    STORES[stores/*]
    UTILS[utils/*]
    WS[websocket/*]
    CONST[constants/*]
  end

  subgraph backend [后端 · 不改动]
    API8080[Spring Boot :8080]
    WSODDS[WebSocket /ws/odds]
  end

  WEB --> shared
  APP --> shared
  ADMIN --> API8080

  shared -->|HTTP Bearer JWT| API8080
  shared -->|实时赔率/赛况| WSODDS
```

### 1.1 分层说明

| 层级 | 职责 | 复用策略 |
|------|------|----------|
| **共享业务层** `@sportbet/shared` | API、Pinia Store、工具函数、WebSocket 管理 | 从 `sportbet-web/src` 抽取，Web/APP 同源 |
| **APP 表现层** `sportbet-app` | 页面、移动端组件、导航、主题、原生能力 | 新建，参考 Web 业务逻辑重写 UI |
| **平台适配层** | 存储、网络、WS、Toast、路由 | 抽象 `platform` 接口，APP 用 uni API |
| **后端** `sportbet-server` | REST + WebSocket | **零改动**，APP 与 Web 共用 |

### 1.2 与 Web 的差异

| 能力 | Web (`sportbet-web`) | APP (`sportbet-app`) |
|------|----------------------|----------------------|
| UI 库 | Element Plus | uni-ui / uView Plus |
| 路由 | vue-router | pages.json + uni.navigateTo |
| 存储 | localStorage | uni.setStorageSync |
| 布局 | HeaderBar + SideMenu | 底部 TabBar + 安全区 |
| 消息提示 | ElMessage | uni.showToast |
| WS 生命周期 | document.visibilitychange | App onShow/onHide + uni.connectSocket |
| 构建 | Vite | HBuilderX / uni-app CLI |

---

## 2. Monorepo 目录结构

```
d:\sport\
├── sportbet-server/          # 后端（不改动）
├── sportbet-web/             # 用户 Web（继续维护）
├── sportbet-admin/           # 后台 Web（不开发 APP）
├── sportbet-app/             # ★ 新增：UniApp 用户端
├── packages/
│   └── sportbet-shared/      # ★ 新增：Web/APP 共享代码
├── docs/
│   └── mobile-app-architecture.md
├── pnpm-workspace.yaml       # ★ 新增
└── package.json              # ★ 根 workspace 配置
```

### 2.1 `packages/sportbet-shared/`（从 Web 抽取）

```
packages/sportbet-shared/
├── package.json
├── index.js
├── api/                      # 原 sportbet-web/src/api/* （13 个模块）
│   ├── auth.js
│   ├── sportsbook.js
│   ├── wallet.js
│   └── ...
├── stores/
│   ├── user.js
│   ├── wallet.js
│   └── odds.js
├── utils/
│   ├── format.js
│   ├── userId.js
│   ├── withdrawLabels.js
│   └── ...
├── websocket/
│   ├── wsClient.js           # 平台无关 WS 客户端
│   └── wsManager.js
├── constants/
│   └── ...
└── platform/                 # ★ 平台适配注入点
    ├── index.js              # getStorage / setStorage / toast / navigate
    ├── web.js
    └── uni.js
```

### 2.2 `sportbet-app/`（UniApp 工程）

```
sportbet-app/
├── package.json
├── manifest.json             # APP 配置：权限、图标、启动页、推送
├── pages.json                # 路由 + tabBar + 全局样式
├── uni.scss                  # 全局 SCSS 变量（深色主题）
├── index.html
├── App.vue                   # 全局生命周期、主题、Pinia 初始化
├── main.js
├── env/
│   ├── .env.development      # VITE_API_BASE_URL / VITE_WS_ODDS_URL
│   └── .env.production
├── pages/                    # 主包页面
│   ├── splash/index.vue      # 启动页
│   ├── auth/
│   │   ├── login.vue
│   │   └── register.vue
│   ├── home/index.vue
│   ├── sports/
│   │   ├── index.vue         # 赛事列表
│   │   └── detail.vue        # 赛事详情 + 赔率
│   ├── wallet/
│   │   ├── index.vue         # 余额概览
│   │   ├── recharge.vue      # 法币/USDT 充值
│   │   └── withdraw.vue      # 提款
│   ├── profile/
│   │   └── index.vue
│   └── orders/index.vue      # 注单（二级页，非 Tab）
├── subpackages/              # 分包（Phase 2+）
│   ├── lottery/
│   ├── casino/
│   ├── agent/
│   ├── vip/
│   └── promotions/
├── components/
│   ├── layout/
│   │   ├── AppTabBar.vue     # 自定义 Tab（可选）
│   │   ├── SafeAreaTop.vue
│   │   └── SafeAreaBottom.vue
│   ├── sports/
│   │   ├── MatchCard.vue
│   │   ├── OddsGrid.vue
│   │   └── BetSlipSheet.vue  # 底部投注单抽屉
│   ├── wallet/
│   │   ├── BalanceCard.vue
│   │   └── LedgerList.vue
│   └── common/
│       ├── EmptyState.vue
│       └── LoadingOverlay.vue
├── composables/
│   ├── useAuthGuard.js
│   ├── useTheme.js
│   └── useOrientation.js
├── static/
│   ├── logo.png
│   ├── tab/                  # TabBar 图标（普通/选中）
│   └── splash/               # 启动页图
├── uni_modules/                # uni-ui 等插件
└── nativeplugins/              # 生物识别等原生插件（预留）
```

---

## 3. 页面迁移方案

### 3.1 Web → APP 映射总表

| Web 路由 | Web 文件 | APP 页面 | MVP | 迁移策略 |
|----------|----------|----------|-----|----------|
| `/login` | `views/auth/Login.vue` | `pages/auth/login.vue` | ✅ P0 | 逻辑复用 store，UI 用 uni-forms |
| `/register` | `views/auth/Register.vue` | `pages/auth/register.vue` | ✅ P0 | 同上 |
| `/` | `views/Home.vue` | `pages/home/index.vue` | ✅ P0 | 重写 Banner + QuickEntry 为 swiper + grid |
| `/sports` | `views/Sports.vue` | `pages/sports/index.vue` | ✅ P0 | **核心**：复用 odds store + wsManager |
| — | `components/BetSlip.vue` | `components/sports/BetSlipSheet.vue` | ✅ P0 | 底部 sheet，调用 `placeBet` API |
| `/wallet` | `views/Wallet.vue` | `pages/wallet/index.vue` | ✅ P0 | 余额 + 入口，子页拆分 |
| — | `components/wallet/RechargePanel.vue` | `pages/wallet/recharge.vue` | ✅ P0 | 法币通道列表 + 下单 |
| — | `components/wallet/CryptoRechargePanel.vue` | 合并进 recharge.vue | P1 | USDT 地址展示 + 扫码 |
| — | `components/wallet/WithdrawPanel.vue` | `pages/wallet/withdraw.vue` | P1 | Phase 1 可简化为入口 |
| `/profile` | `views/profile/Profile.vue` | `pages/profile/index.vue` | ✅ P0 | UserCard + 设置列表 |
| `/orders` | `views/Orders.vue` | `pages/orders/index.vue` | P1 | 体育注单 Tab 优先 |
| `/lottery` | `views/lottery/LotteryCenter.vue` | `subpackages/lottery/index.vue` | P2 | Phase 2 |
| `/casino/*` | `views/casino/*` | `subpackages/casino/*` | P2 | Phase 2 |
| `/promotions` | `views/promotions/Promotions.vue` | `subpackages/promotions/index.vue` | P2 | Phase 2 |
| `/vip` | `views/vip/VipClub.vue` | `subpackages/vip/index.vue` | P2 | Phase 2 |
| `/agent` | `views/agent/Agent.vue` | `subpackages/agent/index.vue` | P2 | Phase 2 |
| `/pay/mock` | `views/payment/MockPay.vue` | `pages/wallet/mock-pay.vue` | P1 | 内嵌 web-view 或原生模拟页 |

### 3.2 底部 TabBar 配置（`pages.json`）

**MVP 阶段（4 Tab + 我的内嵌入口）**：

| Tab | 页面 | 图标 | MVP |
|-----|------|------|-----|
| 首页 | `pages/home/index` | home | ✅ |
| 体育 | `pages/sports/index` | sports | ✅ |
| 钱包 | `pages/wallet/index` | wallet | ✅ |
| 我的 | `pages/profile/index` | profile | ✅ |

**完整版（6 Tab，Phase 2 启用）**：

| Tab | 页面 | Phase |
|-----|------|-------|
| 彩票 | `subpackages/lottery/index` | 2 |
| 娱乐场 | `subpackages/casino/index` | 2 |

> MVP 首页 QuickEntry 保留「彩票」「娱乐场」入口，点击提示「即将上线」或跳转 ComingSoon 页。

### 3.3 可直接复用的模块（零 UI 改动）

以下文件从 `sportbet-web/src` 迁移到 `@sportbet/shared`，**业务逻辑基本原样复制**，仅替换平台依赖：

| 模块 | 文件 | 改动点 |
|------|------|--------|
| API | `api/*.js`（13 个） | 无，依赖 `utils/request.js` |
| Store | `stores/user.js` | `storage` → platform adapter |
| Store | `stores/wallet.js` | 无业务改动 |
| Store | `stores/odds.js` | 无业务改动 |
| WS | `websocket/wsClient.js` | H5 用原生 WS；APP 可选 `uni.connectSocket` |
| WS | `websocket/wsManager.js` | visibility → uni.onAppShow/Hide |
| Utils | `format.js`, `userId.js`, `*Labels.js` | 无 |
| Constants | `constants/*`, `data/homeBanners.js` | 无 |

### 3.4 需重写 UI 的模块

| Web 组件 | APP 替代 | 原因 |
|----------|----------|------|
| `el-table` | `scroll-view` + 自定义列表 | 移动端无 table |
| `el-dialog` | `uni-popup` | 触摸友好 |
| `el-drawer` | 底部 `uni-popup` / 页面跳转 | BetSlip 用 bottom sheet |
| `el-form` | `uni-forms` | 移动端表单 |
| `el-pagination` | 下拉加载 `onReachBottom` | 无限滚动 |
| `HeaderBar` + `SideMenu` | TabBar + 导航栏 | 移动端导航模式 |
| `DefaultLayout.vue` | `App.vue` + pages.json | UniApp 路由模型 |

---

## 4. 新增文件清单

### 4.1 工程级（约 15 个）

| 文件 | 说明 |
|------|------|
| `pnpm-workspace.yaml` | Monorepo workspace |
| `package.json`（根） | workspace scripts |
| `packages/sportbet-shared/package.json` | 共享包 |
| `packages/sportbet-shared/platform/web.js` | Web 平台适配 |
| `packages/sportbet-shared/platform/uni.js` | UniApp 平台适配 |
| `sportbet-app/package.json` | UniApp 依赖 |
| `sportbet-app/manifest.json` | APP 清单 |
| `sportbet-app/pages.json` | 路由 + TabBar |
| `sportbet-app/App.vue` | 根组件 |
| `sportbet-app/main.js` | 入口 |
| `sportbet-app/uni.scss` | 主题变量 |
| `sportbet-app/env/.env.development` | 开发环境 |
| `sportbet-app/env/.env.production` | 生产环境 |
| `docs/mobile-app-architecture.md` | 本文档 |
| `deploy/scripts/build-app.ps1` | APP 打包脚本（可选） |

### 4.2 APP 页面与组件（MVP 约 25 个）

| 文件 | 说明 |
|------|------|
| `pages/splash/index.vue` | 启动页（2s 后跳首页/登录） |
| `pages/auth/login.vue` | 登录 |
| `pages/auth/register.vue` | 注册 |
| `pages/home/index.vue` | 首页 |
| `pages/sports/index.vue` | 赛事列表 |
| `pages/sports/detail.vue` | 赛事详情 |
| `pages/wallet/index.vue` | 钱包首页 |
| `pages/wallet/recharge.vue` | 充值 |
| `pages/profile/index.vue` | 个人中心 |
| `components/sports/MatchCard.vue` | 赛事卡片 |
| `components/sports/OddsGrid.vue` | 赔率网格 |
| `components/sports/BetSlipSheet.vue` | 投注单 |
| `components/wallet/BalanceCard.vue` | 余额卡片 |
| `components/layout/SafeAreaTop.vue` | 刘海屏适配 |
| `composables/useAuthGuard.js` | 登录守卫 |
| `composables/useTheme.js` | 深色主题 |
| `composables/useOrientation.js` | 横竖屏 |
| `static/tab/*.png` | Tab 图标 × 8 |
| `static/logo.png` | APP 图标源图 |

### 4.3 共享包迁移（约 35 个，从 Web 复制）

从 `sportbet-web/src` 复制到 `packages/sportbet-shared/`：

- `api/*`（13 文件）
- `stores/*`（3 文件）
- `utils/request.js`（改造：去除 ElMessage，改用 platform.toast）
- `utils/storage.js`（改造：委托 platform storage）
- `utils/*`（其余 10 文件）
- `websocket/*`（2 文件）
- `constants/*`（4 文件）

---

## 5. 修改文件清单

| 文件 | 改动 |
|------|------|
| `sportbet-web/package.json` | 添加 `@sportbet/shared` 依赖 |
| `sportbet-web/vite.config.js` | alias `@sportbet/shared` |
| `sportbet-web/src/main.js` | 注入 `platform/web` adapter |
| `sportbet-web/src/utils/request.js` | 迁移至 shared，Web 侧 re-export |
| `sportbet-web/src/utils/storage.js` | 迁移至 shared |
| `README.md` | 增加 APP 开发与打包说明 |

> **sportbet-server / sportbet-admin：零改动**

---

## 6. 关键技术方案

### 6.1 平台适配层（Platform Adapter）

```javascript
// packages/sportbet-shared/platform/uni.js
export const platform = {
  getStorage: (key) => uni.getStorageSync(key),
  setStorage: (key, val) => uni.setStorageSync(key, val),
  removeStorage: (key) => uni.removeStorageSync(key),
  toast: (msg, type = 'none') => uni.showToast({ title: msg, icon: type }),
  navigateTo: (url) => uni.navigateTo({ url }),
  reLaunch: (url) => uni.reLaunch({ url }),
}
```

`request.js` 中 401 处理改为 `platform.reLaunch('/pages/auth/login')`，不再依赖 vue-router。

### 6.2 WebSocket 适配

| 场景 | 策略 |
|------|------|
| 连接 | APP 使用 `ws://host:8080/ws/odds`（生产 wss） |
| 自动重连 | 保留 `wsClient.js` 指数退避逻辑 |
| 前台恢复 | `uni.onAppShow` → `wsManager.connect()` |
| 后台 | `uni.onAppHide` → 保持连接或降频（可配置） |
| 消息类型 | `ODDS_UPDATE` / `MATCH_UPDATE` → odds store（与 Web 一致） |
| 断线恢复 | reconnect 后 `Sports.vue` 重新 `listMatches` + `getOdds` 全量刷新 |

### 6.3 移动端适配

| 能力 | 实现 |
|------|------|
| 刘海屏 | `env(safe-area-inset-*)` + `SafeAreaTop/Bottom` 组件 |
| 深色主题 | CSS 变量 + `@media (prefers-color-scheme)` + 手动切换存 localStorage |
| 横竖屏 | `uni.onWindowResize` + `useOrientation` composable |
| 下拉刷新 | pages.json 开启 `enablePullDownRefresh` |
| 触底加载 | `onReachBottom` 分页加载赛事/流水 |

### 6.4 APP 专属能力

| 能力 | MVP | 实现 |
|------|-----|------|
| 启动页 | ✅ | `pages/splash` + manifest splashscreen |
| APP 图标 | ✅ | manifest icons 1024→各尺寸 |
| 扫码 | P1 | `uni.scanCode`（USDT 地址/邀请码） |
| 消息推送 | P2 | uni-push / 厂商通道 |
| 生物识别 | 预留 | `nativeplugins/` + 登录页开关占位 |
| 分享邀请码 | P1 | `uni.share` + 代理 inviteCode |

### 6.5 环境配置

```bash
# sportbet-app/env/.env.development
VITE_API_BASE_URL=http://192.168.x.x:8080   # 真机调试填局域网 IP
VITE_WS_ODDS_URL=ws://192.168.x.x:8080/ws/odds
```

> 真机调试时必须使用电脑局域网 IP，不能用 `localhost`。

---

## 7. 开发计划

### Phase 0 — 工程脚手架（3 天）

- [ ] 初始化 `pnpm-workspace` + `sportbet-shared` + `sportbet-app`
- [ ] 抽取 API / stores / utils / websocket 到 shared
- [ ] 实现 platform adapter（web + uni）
- [ ] 配置 manifest / pages.json / 4 Tab MVP
- [ ] 打通登录 → 调通 `/api/auth/login`

### Phase 1 — MVP 核心链路（12 天）

| 模块 | 任务 | 天数 |
|------|------|------|
| 认证 | 登录、注册、Token 持久化、路由守卫 | 2 |
| 首页 | Banner、快捷入口、余额摘要 | 1.5 |
| 体育 | 赛事列表、赔率展示、WS 实时更新 | 3 |
| 投注 | BetSlip、下单、余额扣减、成功反馈 | 2 |
| 钱包 | 余额查询、法币充值下单、流水列表 | 2 |
| 个人中心 | 用户信息、修改密码、退出登录 | 1 |
| 联调 | 真机调试、WS 断线重连、401 流程 | 1.5 |

**MVP 验收标准**：

1. Android / iOS 模拟器可安装运行
2. 登录后可见首页、体育、钱包、我的四个 Tab
3. 体育页赛事列表有数据，赔率 WS 实时跳动
4. 完成一笔体育投注，钱包余额正确变化
5. 法币充值可创建订单
6. 深色模式可切换

### Phase 2 — 功能补全（15 天）

- USDT 充值/提款、注单中心、扫码
- 彩票中心、娱乐场（分包加载）
- 活动中心、VIP、代理中心
- 分享邀请码、推送通知
- 横竖屏优化、性能优化

### Phase 3 — 上架准备（5 天）

- 应用图标、启动页、隐私政策页
- 生产环境 wss / https 配置
- Android APK / AAB 打包
- iOS TestFlight 测试
- 生物识别登录插件接入

---

## 8. 工作量评估

### 8.1 人天汇总

| 阶段 | 范围 | 前端 | 测试 | 合计 |
|------|------|------|------|------|
| Phase 0 | 脚手架 + shared 抽取 | 3 | — | **3 人天** |
| Phase 1 | MVP（登录/首页/体育/投注/钱包/我的） | 12 | 3 | **15 人天** |
| Phase 2 | 彩票/娱乐场/活动/VIP/代理/推送 | 15 | 5 | **20 人天** |
| Phase 3 | 打包上架 + 原生能力 | 5 | 2 | **7 人天** |
| **总计** | 完整 APP | **35** | **10** | **45 人天** |

> 按 1 名高级前端全职：MVP 约 **3 周**，完整版约 **9 周**（含测试）。

### 8.2 风险与缓冲

| 风险 | 影响 | 缓冲 |
|------|------|------|
| Element Plus 组件重写工作量大 | +5~8 人天 | MVP 仅覆盖 5 个主模块 |
| 真机 WS 断连 | +2 人天 | 复用 wsClient 重连逻辑 |
| iOS 审核 / 证书 | +3 人天 | Phase 3 预留 |
| uni-app 分包大小限制 | +2 人天 | 娱乐场/彩票放分包 |

### 8.3 团队建议

| 角色 | 人数 | 职责 |
|------|------|------|
| 前端（UniApp） | 1~2 | APP 页面 + shared 抽取 |
| 后端 | 0 | 不改接口 |
| 测试 | 0.5 | MVP 冒烟 + 真机 |
| UI | 0.5 | Tab 图标、启动页、深色主题 |

---

## 9. MVP 核心投注链路时序

```mermaid
sequenceDiagram
  participant U as 用户
  participant APP as sportbet-app
  participant Store as Pinia (odds/wallet/user)
  participant API as Spring Boot :8080
  participant WS as /ws/odds

  U->>APP: 打开体育 Tab
  APP->>API: GET /api/sportsbook/match/list
  APP->>WS: connect()
  WS-->>Store: ODDS_UPDATE / MATCH_UPDATE
  U->>APP: 选择赔率 → 填写金额
  APP->>API: POST /api/sportsbook/bet
  API-->>APP: 注单成功
  APP->>Store: wallet.fetchBalance()
  APP->>U: Toast 投注成功
```

---

## 10. 下一步行动

1. **确认 MVP Tab 方案**：4 Tab（首页/体育/钱包/我的）或预留 6 Tab 占位
2. **初始化工程**：执行 Phase 0 脚手架（`sportbet-app` + `sportbet-shared`）
3. **真机联调 IP**：确定开发机局域网地址写入 `.env.development`
4. **UI 选型**：uni-ui（官方）或 uView Plus（组件更丰富）二选一

---

*文档版本：v1.0 · 2026-06-09*
