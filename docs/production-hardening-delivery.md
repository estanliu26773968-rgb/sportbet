# 生产级系统工程化收尾（Production Hardening）— 交付文档

## 概述

将 SportBet 从「可运行」升级为可上线、可抗压、可扩展、可监控、可灰度发布。完全兼容 finance/vip/agent/message/dashboard/rbac 全模块。

---

## 一、架构设计

```
                    ┌─────────────┐
                    │   Nginx     │  SSL / 限流 / 灰度 / WS代理
                    │  Gateway    │
                    └──────┬──────┘
                           │
              ┌────────────┴────────────┐
              │   sportbet-api        │
              │   (Monolith)          │
              ├───────────────────────┤
              │ sportbet-gateway      │ ← Filter链：Trace/IP/RateLimit/AccessLog
              │ sportbet-auth+rbac    │
              │ sportbet-config       │ ← 配置中心 + 灰度
              │ sportbet-risk         │ ← 统一风控引擎
              │ finance/vip/agent/... │
              └───────┬───────────────┘
                      │
        ┌─────────────┼─────────────┐
        ▼             ▼             ▼
     MySQL          Redis        RabbitMQ
                      │             │
                      │          DLQ + 幂等
                      ▼
               Prometheus → Grafana
```

---

## 二、统一网关设计

### Nginx 边缘网关
- **路径：** `deploy/nginx/nginx.conf`
- 功能：反向代理、限流（200r/s）、WebSocket、灰度分流（`X-Canary: 1`）、安全头

### 应用层网关（sportbet-gateway）
| Filter | 顺序 | 功能 |
|--------|------|------|
| GatewayTraceFilter | 0 | traceId 生成/透传，MDC 注入 |
| GatewayIpBlacklistFilter | 1 | IP 黑名单（DB + Redis 缓存） |
| GatewayRateLimitFilter | 2 | Redis 令牌桶限流 |
| GatewayAccessLogFilter | 100 | API 访问日志落库 |

**配置：** `sportbet.gateway.*` in `application.yml`

---

## 三、统一配置中心

**模块：** `sportbet-config`

| 表 | 说明 |
|----|------|
| `config_center` | 集中配置（活动/风控/财务/VIP/代理） |
| `gray_release_rule` | 灰度发布规则 |

- 热更新：本地缓存 + 每 60 秒刷新 + 手动 `/api/admin/config/refresh`
- 环境隔离：`env` 字段（dev/test/prod）
- 灰度配置：`gray_enabled` + `gray_value`

### API
| 方法 | 路径 |
|------|------|
| GET | `/api/admin/config/list` |
| POST | `/api/admin/config/save` |
| GET | `/api/admin/config/gray/list` |
| POST | `/api/admin/config/gray/save` |

---

## 四、Redis 缓存体系

**规范：** `sportbet-common/cache/`

| Key 模式 | TTL | 用途 |
|----------|-----|------|
| `user:info:{id}` | 30min | 用户信息 |
| `wallet:balance:{id}` | 5min | 钱包余额 |
| `odds:match:{id}` | 10s | 赛事赔率 |
| `risk:score:{id}` | 1h | 风控评分 |

**策略：** Cache Aside + TTL 抖动 + Mutex Lock（`UnifiedCacheService`）

防击穿：互斥锁重建；防穿透：空值缓存（业务层）；防雪崩：TTL 随机抖动。

---

## 五、MQ 设计

**扩展：** `sportbet-common/mq/`

### 新增 Exchange
| Exchange | 用途 |
|----------|------|
| `sportbet.wallet` | 钱包扣减/账变 |
| `sportbet.risk` | 风控评估 |
| `sportbet.vip` | VIP 升级 |
| `sportbet.agent` | 佣金结算 |

### 高并发下注流程（目标架构）
```
bet_order → MQ(wallet.debit) → wallet扣减 → MQ(wallet.ledger) → ledger写入
                ↓ 失败
            DLQ(.dlq) → 人工/自动补偿
```

### 死信队列
- DLX：`sportbet.dlx`
- 队列：`wallet.debit.dlq`、`betting.settle.dlq`

### 幂等消费
- 表：`mq_consume_log`
- 服务：`MqIdempotentService.tryConsume(messageId, queueName)`

---

## 六、日志与审计体系

| 日志类型 | 存储 | 说明 |
|----------|------|------|
| API 访问 | `api_access_log` | 网关 Filter 自动记录 |
| 操作日志 | `operation_log` | 已有 |
| 财务日志 | `account_change_log` | 已有 |
| 风控日志 | `risk_score_record` | 风控引擎 |
| 登录日志 | `login_log` | 已有 |

**全链路追踪：**
- Header：`X-Trace-Id`
- MDC：`traceId`
- Logback 格式：`[%X{traceId}]`

---

## 七、监控体系

**部署：** `deploy/observability/`

```bash
docker compose -f deploy/observability/docker-compose.observability.yml up -d
```

| 组件 | 端口 | 说明 |
|------|------|------|
| Prometheus | 9090 | 抓取 `/actuator/prometheus` |
| Grafana | 3000 | 可视化大盘 |

### 核心指标
- QPS / 接口耗时（`api_access_log`）
- HTTP 失败率（Prometheus `http_server_requests`）
- 资金流异常（finance 模块）
- 下注成功率（bet_order status）
- 钱包一致性（ledger 对账）

---

## 八、风控引擎升级

**模块：** `sportbet-risk`

### 评分维度
| 维度 | 规则编码 | 权重 |
|------|----------|------|
| IP 异常 | IP_MULTI_ACCOUNT | 25 |
| 设备异常 | DEVICE_SWITCH | 20 |
| 套利行为 | ARBITRAGE_HEDGE | 40 |
| 频繁下注 | BET_FREQ_HIGH | 15 |
| 异常提现 | WITHDRAW_LARGE | 30 |
| 资金循环 | FUND_CYCLE | 35 |

### 决策输出
| 分数 | 决策 |
|------|------|
| 0-59 | ALLOW（允许） |
| 60-79 | REVIEW（人工审核） |
| 80-100 | FREEZE（冻结） |

### 集成方式
```java
@Autowired RiskEngineService riskEngine;
RiskEvaluateVO result = riskEngine.evaluate(dto);
if ("FREEZE".equals(result.getDecision())) { ... }
```

兼容现有 finance/vip/operation/agent 风控模块，逐步迁移。

---

## 九、灰度发布方案

| 策略 | 说明 |
|------|------|
| USER_ID | 指定用户 ID 列表 |
| VIP_LEVEL | 指定 VIP 等级 |
| AGENT_LINE | 指定代理线 |
| PERCENT | 百分比灰度（userId % 100） |

**Nginx 层：** `X-Canary: 1` → canary upstream  
**应用层：** `GrayReleaseService.isFeatureEnabled(featureKey, userId, vipLevel, agentId)`

---

## 十、数据库优化方案

### 索引（见 SQL 注释区）
- `bet_order(user_id, created_at)`
- `wallet_ledger(user_id, create_time)`
- `account_change_log(user_id, create_time)`

### 分库分表（规划）
| 表 | 策略 |
|----|------|
| `wallet_ledger` | 按 user_id 哈希 16 分表 |
| `bet_order` | 按 created_at 月分表 |

### 冷热分离
- 热数据：近 90 天
- 归档：`bet_order_archive`、`wallet_ledger_archive`（定时任务迁移）

---

## 十一、接口治理

- REST 标准化：已有 `Result<T>` / `PageResult<T>`
- 错误码：`ResultCodeEnum` 统一
- 版本控制：Header `X-Api-Version`（默认 v1）
- 签名防篡改：网关 `signatureEnabled`（可选开启）

---

## 十二、前端工程化

### Admin
- 权限动态加载：RBAC `menus` + `v-permission`
- 页面懒加载：路由 `() => import(...)` 已实现

### App
- API 降级：shared request 层可扩展 fallback
- WS 断线重连：建议 `wsManager` 增加指数退避（已有 ref-count 管理）
- 离线缓存：localStorage 缓存用户信息/余额快照

---

## 十三、完整目录结构

```
sportbet-server/
├── sportbet-gateway/          # 网关 Filter 链
├── sportbet-config/           # 配置中心 + 灰度
├── sportbet-risk/             # 统一风控引擎
├── sportbet-common/
│   ├── cache/                 # 统一缓存
│   └── mq/                    # DLQ + 幂等
├── sportbet-api/              # 启动 + Prometheus
└── (existing modules...)

deploy/
├── nginx/nginx.conf           # 边缘网关
├── observability/             # Prometheus + Grafana
└── mysql/init/19-init-production-hardening.sql

docs/production-hardening-delivery.md
```

---

## 十四、部署步骤

```bash
# 1. 执行 SQL
mysql -u root -p sportbet < deploy/mysql/init/19-init-production-hardening.sql

# 2. 编译
cd sportbet-server && mvn -pl sportbet-api -am compile

# 3. 启动监控栈
docker compose -f deploy/observability/docker-compose.observability.yml up -d

# 4. Nginx 前置（生产）
# 将 deploy/nginx/nginx.conf 挂载到 Nginx 容器

# 5. 验证
curl http://localhost:8080/actuator/prometheus
curl -H "X-Trace-Id: test123" http://localhost:8080/api/health
```

---

## 十五、后续演进路线

1. **Phase 7.1** — 下注/钱包 MQ 异步化落地（改造 sportsbook + wallet consumer）
2. **Phase 7.2** — Nacos 配置中心（替换 DB 配置为动态推送）
3. **Phase 7.3** — ELK/Loki 日志采集
4. **Phase 7.4** — wallet/bet_order 分表实施
5. **Phase 7.5** — 各模块风控规则迁移至 `RiskEngineService`
