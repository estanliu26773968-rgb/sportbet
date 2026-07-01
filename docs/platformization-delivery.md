# Phase 9：平台商业化升级（Platformization）— 交付文档

## 概述

将 SportBet 从「单体运营系统」升级为**可多租户 SaaS 平台、可复制部署、可扩展商业产品**。完全兼容 finance / vip / agent / message / dashboard / rbac / risk / outbox / gateway 全模块体系。

**SQL：** `deploy/mysql/init/21-init-platformization.sql`  
**新增模块：** `sportbet-platform`（租户 / Feature Toggle / Campaign / Settlement / i18n）  
**增强模块：** `sportbet-gateway`（企业级 Filter 链）、`sportbet-common`（TenantContext + MyBatis 租户拦截）

---

## 一、多租户架构设计

### 架构图

```
                    X-Tenant-Id / tenant_code
                              │
                    GatewayTenantFilter
                              │
                    TenantContext (ThreadLocal)
                              │
         ┌────────────────────┼────────────────────┐
         ▼                    ▼                    ▼
  SportBetTenantLineHandler  tenant_config    FeatureToggle(tenant_id)
  (MyBatis 自动追加)        (独立配置)        Campaign(tenant_id)
         │
    users / wallet_account / bet_order (tenant_id 列)
```

### 租户模型

| 表 | 说明 |
|----|------|
| `sys_tenant` | 租户主表（编码/时区/默认语言/币种） |
| `tenant_brand` | 白标品牌（域名/主题/Logo） |
| `tenant_config` | 租户独立配置（RISK/ACTIVITY/VIP/FINANCE/GATEWAY） |

### 隔离层级

| 层级 | 机制 |
|------|------|
| 请求层 | `X-Tenant-Id` Header → `GatewayTenantFilter` |
| 应用层 | `TenantContext` ThreadLocal |
| 数据层 | MyBatis `TenantLineInnerInterceptor` 自动追加 `tenant_id` |
| 配置层 | `tenant_config` + `feature_toggle(tenant_id)` |
| 缓存层 | Redis Key 前缀 `tenant:{id}:*` |

### 默认兼容

存量数据 `tenant_id = 1`（默认租户），无 Header 时自动使用租户 1，**零中断升级**。

---

## 二、Campaign 活动引擎设计

### 规则模型（IF → THEN）

```json
// condition_json
{ "event": "RECHARGE_SUCCESS", "minAmount": 100, "bizType": "RECHARGE" }

// action_json
{ "type": "FIXED", "amount": 50 }
// 或
{ "type": "PERCENT", "percent": 5 }
```

### 活动类型

| campaign_type | 场景 |
|---------------|------|
| RECHARGE | 充值活动 |
| REBATE | 返水活动 |
| VIP | VIP 专属活动 |
| REFERRAL | 推荐奖励 |
| CUSTOM | 自定义规则 |

### 执行链路

```
业务事件 (充值/下注/MQ)
    │
    ▼
CampaignEngineService.evaluateAndExecute()
    ├─ FeatureToggle: activity.global.enabled
    ├─ 匹配 campaign_definition (时间/条件)
    ├─ 计算奖励金额
    ├─ LedgerService.recharge() (ACTIVITY_REWARD)
    └─ campaign_execution_log 落库
```

### 触发方式

| 方式 | 入口 |
|------|------|
| 事件驱动 | MQ `platform.campaign.event` → `CampaignEventConsumer` |
| API 触发 | `POST /api/admin/platform/campaigns/trigger` |
| 定时扩展 | 可接入 scheduler 批量补发 |

---

## 三、Feature Toggle 系统设计

### 与灰度系统关系

```
feature_toggle (租户级开关，DB)
       +
gray_release_rule (Phase 7 灰度规则)
       ↓
FeatureToggleService.isEnabled()
```

### 作用域类型

| scope_type | 说明 | scope_value 示例 |
|------------|------|------------------|
| GLOBAL | 全租户开关 | `default_value: 1` |
| USER | 指定用户 | `{"userIds":[1001,1002]}` |
| VIP | VIP 等级 | `{"levels":["GOLD","PLATINUM"]}` |
| AGENT | 代理线 | `{"agentIds":[2001]}` |
| REGION | 地域 | `{"regions":["TH","VN"]}` |
| PERCENT | 比例灰度 | `{"percent":10}` |

### 预设开关

| feature_key | 说明 |
|-------------|------|
| `enable_new_odds_engine` | 新赔率引擎 |
| `activity.global.enabled` | 全局活动 |
| `vip.growth.enabled` | VIP 成长体系 |

### API

| 方法 | 路径 |
|------|------|
| GET | `/api/admin/platform/feature-toggles` |
| POST | `/api/admin/platform/feature-toggles/save` |
| GET | `/api/admin/platform/feature-toggles/check?featureKey=xxx` |

---

## 四、API Gateway 企业级升级方案

### Filter 链（执行顺序）

| Order | Filter | 能力 |
|-------|--------|------|
| MIN | GatewayTraceFilter | TraceId 透传 |
| 0 | GatewayTenantFilter | 租户解析 + 语言/时区 |
| 1 | GatewayApiVersionFilter | API 版本校验 (v1/v2) |
| 1 | GatewayIpBlacklistFilter | IP 黑名单 |
| 1 | GatewayWafFilter | SQL注入/XSS 基础防护 |
| 2 | GatewayIpWhitelistFilter | 开放平台 IP 白名单 |
| 3 | GatewayRateLimitFilter | 动态限流（DB 规则） |
| 100 | GatewayAccessLogFilter | 访问日志 |

### 新增企业能力

| 能力 | 实现 |
|------|------|
| API 版本管理 | `X-Api-Version: v1/v2` |
| 动态限流 | `gateway_rate_limit_rule` 按路径配置 QPS |
| IP 白名单 | `/api/open/**` 路径强制白名单 |
| WAF | Query 参数 SQL/XSS 模式拦截 |
| 租户限流 | Redis bucket `tenant:{id}:{uri}` |
| API 开放平台 | `gateway_api_key` 表（未来计费扩展） |

### 配置 (`application.yml`)

```yaml
sportbet:
  gateway:
    tenant-header: X-Tenant-Id
    tenant-validation-enabled: true
    api-version-check-enabled: true
    ip-whitelist-enabled: true
    waf-enabled: true
    dynamic-rate-limit-enabled: true
```

---

## 五、数据隔离策略

### 已隔离核心表

| 表 | tenant_id | 拦截方式 |
|----|-----------|----------|
| users | ✅ ALTER | MyBatis 租户插件 |
| wallet_account | ✅ ALTER | MyBatis 租户插件 |
| bet_order | ✅ ALTER | MyBatis 租户插件 |

### 平台表（自带 tenant_id）

`feature_toggle`, `campaign_definition`, `campaign_execution_log`, `settlement_batch`, `settlement_item`, `tenant_config`, `gateway_ip_whitelist`, `gateway_api_key`, `gateway_rate_limit_rule`

### 忽略租户拦截的系统表

`sys_tenant`, `config_center`, `gray_release_rule`, `sys_role`, `event_outbox`, `risk_rule` 等（见 `SportBetTenantLineHandler.IGNORE_TABLES`）

### 扩展隔离路线图

```
Phase 9.1: agent_info, vip_member, finance_report (+ tenant_id ALTER)
Phase 9.2: 消息模板/活动配置租户化
Phase 9.3: 风控规则 tenant_config 覆盖
```

### 数据权限叠加

```
最终可见数据 = tenant_id 匹配 AND RBAC DataScope 匹配
```

---

## 六、分库分表方案

### 目标规模

- 10 万+ 并发下注
- 亿级 bet_order / wallet_ledger

### 分片策略

| 表 | 分片键 | 分片数 | 说明 |
|----|--------|--------|------|
| `wallet_account` | `user_id` | 16 | 资金热点分散 |
| `wallet_ledger` | `user_id` | 16 | 与 account 同库 |
| `bet_order` | `user_id` | 32 | 下注量最大 |

### 分片路由

```
shard = user_id % shard_count
ds = sportbet_wallet_{shard}  /  sportbet_bet_{shard}
```

### 中间件选型

| 方案 | 适用阶段 |
|------|----------|
| ShardingSphere-JDBC | 推荐，与 MyBatis Plus 兼容 |
| 应用层路由 | 过渡期，按 user_id 选数据源 |

### 读写分离

```
写 → MySQL Master
读 → MySQL Slave (报表/驾驶舱/账变查询)
```

### 与多租户叠加

```
最终路由 = tenant_id → 租户数据源映射 → user_id 分片
```

---

## 七、国际化架构设计

### 多语言

| 组件 | 实现 |
|------|------|
| 存储 | `i18n_message` 表 (key + locale + tenant_id) |
| 服务 | `I18nService.getMessage(key, locale)` |
| 请求 | `Accept-Language: en-US` → `TenantContext.locale` |
| 缓存 | Redis `i18n:{locale}:{key}` 10min |

### 支持语言

| locale | 语言 |
|--------|------|
| zh_CN | 简体中文 |
| en_US | English |
| th_TH | ไทย |
| vi_VN | Tiếng Việt |

### 多币种

| 表 | 说明 |
|----|------|
| `tenant_currency` | 租户可用币种 + 汇率 |
| `sys_tenant.default_currency` | 默认币种 |

### 时区

- 租户级：`sys_tenant.timezone`
- 请求级：`X-Timezone: Asia/Bangkok`
- Jackson 全局时区可 per-tenant 覆盖

---

## 八、SaaS 商业化架构图

```
┌─────────────────────────────────────────────────────────────────────────┐
│                        SportBet SaaS Platform                           │
├─────────────────────────────────────────────────────────────────────────┤
│  租户A (品牌X)  │  租户B (品牌Y)  │  租户C (白标Z)                       │
│  tenant_id=1   │  tenant_id=2   │  tenant_id=3                          │
├─────────────────────────────────────────────────────────────────────────┤
│  Feature Toggle │ Campaign Engine │ Settlement Engine │ Risk Engine      │
│  (独立开关)      │ (独立活动)       │ (统一结算)         │ (独立阈值)        │
├─────────────────────────────────────────────────────────────────────────┤
│  体育/彩票/三方 │ 钱包/Ledger │ VIP/代理/财务 │ 消息/驾驶舱/RBAC          │
├─────────────────────────────────────────────────────────────────────────┤
│  Gateway (租户/版本/限流/WAF) │ MQ+Outbox │ Redis │ MySQL(主从/分片)       │
├─────────────────────────────────────────────────────────────────────────┤
│  商业化层                                                                 │
│  ├─ 白标 (tenant_brand.theme_json)                                      │
│  ├─ 多品牌 (domain 路由 → tenant)                                        │
│  ├─ API 开放平台 (/api/open/** + api_key + IP白名单)                     │
│  └─ 第三方接入 (thirdparty + webhook)                                    │
└─────────────────────────────────────────────────────────────────────────┘
```

### 统一结算引擎

| settle_type | 数据源 | 定时 |
|-------------|--------|------|
| AGENT | `agent_commission_record` | 每日 02:30 |
| VIP | `vip_reward_record` | 每日 03:00 |
| CAMPAIGN | `campaign_execution_log` | 事件驱动 |
| THIRDPARTY_REBATE | 三方返水表 | 扩展 |

---

## 九、完整目录结构（Phase 9 增量）

```
sportbet-server/
├── sportbet-common/
│   └── tenant/
│       ├── TenantContext.java              # 租户/语言/时区上下文
│       └── SportBetTenantLineHandler.java  # MyBatis 租户拦截
│
├── sportbet-platform/                      # ★ 新增
│   ├── tenant/
│   │   ├── domain/entity/SysTenantEntity.java
│   │   ├── mapper/SysTenantMapper.java
│   │   └── service/TenantService.java
│   ├── feature/
│   │   ├── domain/entity/FeatureToggleEntity.java
│   │   ├── service/FeatureToggleService.java
│   │   └── service/impl/FeatureToggleServiceImpl.java
│   ├── campaign/
│   │   ├── domain/entity/CampaignDefinitionEntity.java
│   │   ├── service/CampaignEngineService.java
│   │   └── mq/CampaignEventConsumer.java
│   ├── settlement/
│   │   ├── service/SettlementEngineService.java
│   │   └── scheduler/PlatformSettlementScheduler.java
│   ├── i18n/
│   │   └── service/I18nService.java
│   └── controller/AdminPlatformController.java
│
├── sportbet-gateway/                       # ★ 增强
│   └── filter/
│       ├── GatewayTenantFilter.java        # 新增
│       ├── GatewayApiVersionFilter.java    # 新增
│       ├── GatewayIpWhitelistFilter.java   # 新增
│       ├── GatewayWafFilter.java           # 新增
│       └── GatewayRateLimitFilter.java     # 动态限流增强
│
deploy/mysql/init/
└── 21-init-platformization.sql

docs/
└── platformization-delivery.md
```

---

## 十、上线级部署方案

### 单机部署（开发/演示）

```bash
docker-compose up -d   # MySQL + Redis + RabbitMQ
mysql < deploy/mysql/init/21-init-platformization.sql
mvn -pl sportbet-api spring-boot:run
```

### 生产部署（多租户 SaaS）

```
                    ┌──────────────┐
                    │  CDN + WAF   │
                    └──────┬───────┘
                           │
                    ┌──────▼───────┐
                    │ Nginx (多域名)│  brand-a.com → tenant 1
                    │              │  brand-b.com → tenant 2
                    └──────┬───────┘
                           │
              ┌────────────┼────────────┐
              ▼            ▼            ▼
         API Node 1   API Node 2   API Node N  (水平扩展)
              │            │            │
              └────────────┼────────────┘
                           │
         ┌─────────────────┼─────────────────┐
         ▼                 ▼                 ▼
    MySQL Master      Redis Cluster     RabbitMQ Cluster
         │
    MySQL Slave(s)
```

### 部署清单

| 步骤 | 操作 | 验证 |
|------|------|------|
| 1 | 执行 `21-init-platformization.sql` | `SELECT * FROM sys_tenant` |
| 2 | 配置 Nginx 多域名 → `X-Tenant-Id` | 不同域名看到不同品牌 |
| 3 | 启动 2+ API 节点 | 负载均衡健康检查 |
| 4 | 配置 `gateway_rate_limit_rule` | 下注接口 500 QPS |
| 5 | 创建租户 + 品牌 | Admin 租户管理 |
| 6 | 配置 Feature Toggle | `check?featureKey=xxx` |
| 7 | 创建 Campaign 规则 | trigger 测试发奖 |
| 8 | Prometheus 告警 | `observability_alert_rule` |
| 9 | 结算定时任务 | 02:30/03:00 日志 |
| 10 | 全链路回归 | 下注/充值/结算/审计 |

### 可复制部署（White Label 交付）

```bash
# 1. 克隆部署包
git clone sportbet && cd sportbet

# 2. 初始化新租户
INSERT INTO sys_tenant (id, tenant_code, tenant_name, brand_code) VALUES (...);
INSERT INTO tenant_brand (id, tenant_id, brand_code, domain) VALUES (...);

# 3. 导入租户配置
INSERT INTO tenant_config (tenant_id, config_group, config_key, config_value) VALUES (...);

# 4. 配置 Nginx server_name → proxy_set_header X-Tenant-Id

# 5. 启动 — 同一套代码，多租户隔离运营
```

### OpenTelemetry 扩展（路线图）

```yaml
# 未来 application.yml
management:
  tracing:
    sampling:
      probability: 1.0
  otlp:
    tracing:
      endpoint: http://jaeger:4318
```

当前 Phase 9 基于 `X-Trace-Id` + Prometheus + `observability_alert_rule` 实现链路追踪与告警基础。

---

## API 速查

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/admin/platform/tenants` | 租户列表 |
| GET | `/api/admin/platform/feature-toggles` | 功能开关 |
| POST | `/api/admin/platform/feature-toggles/save` | 保存开关 |
| GET | `/api/admin/platform/campaigns` | 活动列表 |
| POST | `/api/admin/platform/campaigns/save` | 保存活动规则 |
| POST | `/api/admin/platform/campaigns/trigger` | 触发活动 |
| POST | `/api/admin/platform/settlement/run` | 执行结算 |
| GET | `/api/admin/platform/i18n/messages` | 多语言包 |

---

## 性能终局路线图

| 阶段 | 能力 | 状态 |
|------|------|------|
| Phase 9 | 多租户 + 动态限流 + MQ 削峰 | ✅ 已实现 |
| Phase 9.1 | Redis 热点缓存（赔率/余额） | 路线图 |
| Phase 9.2 | 读写分离 | 路线图 |
| Phase 9.3 | ShardingSphere 分库分表 | 方案已设计 |
| Phase 9.4 | OpenTelemetry 全链路 | 路线图 |

---

## 本地验证

```bash
# 编译
cd sportbet-server && mvn -pl sportbet-api -am compile

# 带租户 Header 请求
curl -H "X-Tenant-Id: 1" -H "X-Api-Version: v1" \
     -H "Accept-Language: en-US" http://localhost:8080/api/admin/platform/tenants

# 功能开关检查
curl -H "X-Tenant-Id: 1" \
  "http://localhost:8080/api/admin/platform/feature-toggles/check?featureKey=activity.global.enabled"
```
