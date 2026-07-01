# SportBet — 综合娱乐竞猜与数字资产平台

企业级海外互联网博彩平台设计项目，对标 Bet365、Stake、BC.Game 等业务架构，覆盖 **Sportsbook + Live Casino + Slot Games + Lottery + Wallet + Crypto** 全产品线，用于开发、接口测试、自动化测试及软件测试工程师面试。

## 项目状态

**当前阶段：Phase 2 Step 1 — 项目骨架与基础设施（已完成）**

| 阶段 | 状态 | 说明 |
|------|------|------|
| Phase 1 | ✅ 已完成 | PRD、架构、数据库、Swagger、测试场景 |
| Phase 1.5 | ✅ 已完成 | 新增 Live Casino + Slot Games 企业级设计 |
| Phase 2 Step 1 | ✅ 已完成 | Maven 多模块骨架、配置、Docker、MySQL 初始化 |
| Phase 2 Step 2+ | ⬜ 待开始 | 各业务模块代码实现 |
| Phase 3 | ⬜ 待开始 | 前端页面 |
| Phase 4 | ⬜ 待开始 | Swagger + Postman |
| Phase 5 | ⬜ 待开始 | pytest 自动化 |
| Phase 6 | ⬜ 待开始 | Jenkins CI/CD |

## 系统模块

```mermaid
flowchart TB
    subgraph SportBet["SportBet 平台"]
        SB["Sportsbook<br/>体育竞猜"]
        LC["Live Casino<br/>真人娱乐场"]
        SG["Slot Games<br/>电子游戏"]
        LT["Lottery<br/>彩票中心"]
        WL["Wallet<br/>统一钱包/账本"]
        PM["Payment<br/>法币支付"]
        CW["Crypto Wallet<br/>USDT 数字钱包"]
        AG["Agent<br/>多级代理"]
        AC["Activity<br/>运营活动"]
    end

    WL --> SB & LC & SG & LT & PM & CW & AG & AC

    subgraph LC_Games["真人游戏"]
        B1["百家乐 Baccarat"]
        B2["龙虎斗 Dragon Tiger"]
        B3["骰宝 Sic Bo"]
        B4["轮盘 Roulette"]
        B5["二十一点 Blackjack"]
    end

    subgraph SG_Games["电子游戏"]
        S1["老虎机 Slots"]
        S2["水果机"]
        S3["免费旋转 Free Spin"]
        S4["奖池 Jackpot"]
    end

    LC --> LC_Games
    SG --> SG_Games
```

## 文档目录

| 文档 | 说明 |
|------|------|
| [01-PRD.md](docs/01-PRD.md) | 产品需求文档（含 Casino / Slot） |
| [02-系统架构与模块划分.md](docs/02-系统架构与模块划分.md) | 系统架构图、模块划分、MQ 拓扑 |
| [03-数据库设计.md](docs/03-数据库设计.md) | 全量表结构（含 10 张 Casino/Slot 新表）、ER 图 |
| [04-核心业务流程图.md](docs/04-核心业务流程图.md) | 17 个核心业务流程 |
| [05-Swagger接口目录.md](docs/05-Swagger接口目录.md) | 100+ RESTful API 定义 |
| [06-项目目录结构.md](docs/06-项目目录结构.md) | 后端/前端/测试/部署目录 |
| [07-高风险测试场景.md](docs/07-高风险测试场景.md) | 73 个高风险测试场景 |

## 核心设计原则

- **统一资金账户**：体育、彩票、百家乐、老虎机共用 `wallet_account`，禁止模块直接修改余额
- **Account Ledger**：所有资金变动通过 `wallet_ledger` 驱动（充值、投注、Spin、派奖、佣金、活动）
- **幂等控制**：回调、账变、下单、Spin、结算全链路幂等
- **事务一致性**：账变流水与余额缓存在同一事务内更新
- **异步解耦**：支付回调、真人结算、老虎机回调、派奖通过 RabbitMQ 异步处理
- **第三方聚合**：真人/老虎机对接多游戏厂商（Evolution、PG Soft、Pragmatic Play 等），统一 Session + 回调适配

## 技术架构

```mermaid
flowchart LR
    subgraph Client["客户端"]
        WEB["Vue3 Web"]
        H5["H5 移动端"]
        ADMIN["管理后台"]
    end

    subgraph Gateway["接入层"]
        NGINX["Nginx"]
        WS["WebSocket<br/>滚球/桌台状态"]
    end

    subgraph App["应用层 Spring Boot 3.x"]
        API["sportbet-server"]
        MOD["auth · user · wallet · payment · usdt<br/>betting · casino · slot · lottery<br/>agent · activity · thirdparty"]
    end

    subgraph MW["中间件"]
        MYSQL[("MySQL 8")]
        REDIS[("Redis")]
        RMQ[("RabbitMQ")]
    end

    subgraph Ext["外部系统"]
        PAY["支付渠道"]
        SPORT["体育数据商"]
        CASINO["真人游戏厂商"]
        SLOT["电子游戏厂商"]
        CHAIN["区块链 USDT"]
    end

    Client --> Gateway --> API --> MOD
    MOD --> MW
    MOD --> Ext
```

| 层级 | 技术选型 |
|------|----------|
| 语言 | Java 17 |
| 框架 | Spring Boot 3.x · Spring Security · JWT |
| ORM | MyBatis Plus |
| 数据库 | MySQL 8 |
| 缓存/锁 | Redis · Redisson |
| 消息队列 | RabbitMQ |
| API 文档 | SpringDoc OpenAPI 3 |
| 文件存储 | MinIO |
| 部署 | Docker · Docker Compose |

## 快速启动（Phase 2）

```powershell
# 一条命令：Docker 中间件 + Spring Boot（docker profile）
cd deploy\scripts
.\start-dev.ps1
# 访问 http://localhost:8080/swagger-ui.html
```

Linux/macOS：`./start-dev.sh`

详见 [sportbet-server/README.md](sportbet-server/README.md)

## 后续 Phase 规划

| Phase | 范围 | 交付物 |
|-------|------|--------|
| **Phase 2** | 后端代码 | `sportbet-server` 全模块实现（当前：骨架已完成） |
| **Phase 3** | 前端 | 用户站（体育+娱乐城+老虎机）+ 管理后台 |
| **Phase 4** | 接口联调 | Swagger UI + Postman Collection（含第三方回调模拟器） |
| **Phase 5** | 自动化测试 | pytest 全链路 + 73 个高风险场景（P0 回归 46 个） |
| **Phase 6** | CI/CD | Jenkins Pipeline，每次提交跑资金安全 P0 用例 |
