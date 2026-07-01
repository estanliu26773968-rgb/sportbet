# SportBet A级风控体系 P2/P3/P4 交付文档

## 1. 修改文件清单

| 模块 | 文件 |
|------|------|
| sportbet-risk | `RiskEngineServiceImpl.java`, `ExposureReservationMapper.java`, `ExposureRedisExecutor.java`, `pom.xml` |
| sportbet-sportsbook | `SportsbookServiceImpl.java`, `ParlayServiceImpl.java`, `ParlaySettlementServiceImpl.java`, `BetCreateDTO.java`, `ParlayPlaceDTO.java` |
| sportbet-sportsbook (test) | `SportsbookServiceTest.java`, `ParlaySettlementServiceTest.java`, `ParlayServiceQueryTest.java` |
| sportbet-admin (frontend) | `src/constants/menu.js`, `src/router/index.js`, `src/api/riskControl.js` |

## 2. 新增文件清单

### 后端 (sportbet-risk)

**P2 Exposure**
- `exposure/scheduler/ExposureScheduler.java` — RESERVED 超时释放
- `exposure/scheduler/ExposureReconcileJob.java` — 每日对账
- `exposure/service/ExposureReconcileService.java` + `impl/ExposureReconcileServiceImpl.java`
- `exposure/domain/entity/RiskReconcileLogEntity.java`
- `exposure/mapper/RiskReconcileLogMapper.java`
- `exposure/support/RiskRedisLockUtil.java`
- `exposure/controller/AdminRiskExposureController.java`

**P3 Limit Engine**
- `limit/domain/entity/*LimitConfigEntity.java` (5)
- `limit/mapper/*Mapper.java` (5)
- `limit/domain/dto/LimitCheckRequest.java`, `LimitCheckResult.java`
- `limit/service/LimitEngineService.java` + `impl/LimitEngineServiceImpl.java`
- `limit/service/LimitConfigAdminService.java` + `impl/LimitConfigAdminServiceImpl.java`
- `limit/controller/AdminRiskLimitController.java`

**P3 Risk Case & Device**
- `riskcase/**` — 案件实体/服务/AdminRiskCaseController
- `device/**` — 设备指纹 user_device_log

**P4 Report & Metrics**
- `report/**` — risk_exposure_report + AdminRiskReportController
- `controller/AdminRiskRulesController.java`
- `metrics/RiskExposureMetrics.java`, `RiskMetricsScheduler.java`

### DDL
- `deploy/mysql/init/36-init-risk-p2-p4.sql`

### 前端 (sportbet-admin)
- `src/views/risk/*.vue` (10 页面)
- `src/constants/risk.js`

### 测试 & 监控
- `sportbet-test/data/cases/risk_*.json` (4)
- `sportbet-test/stress/risk_p2_p4_acceptance.py`
- `deploy/grafana/exposure-dashboard.json`

## 3. DDL

执行：`mysql ... < deploy/mysql/init/36-init-risk-p2-p4.sql`

| 表 | 用途 |
|----|------|
| `risk_reconcile_log` | Redis/MySQL 对账日志 |
| `user_limit_config` | 用户限额 |
| `match_limit_config` | 赛事限额 |
| `market_limit_config` | 盘口限额 |
| `league_limit_config` | 联赛限额 |
| `vip_tier_limit_config` | VIP0-VIP5 默认限额 |
| `risk_case` | 风险审核案件 |
| `risk_exposure_report` | 报表快照 |
| `user_device_log` | 设备指纹 |

## 4. 接口文档

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/admin/risk/limit/check` | 限额校验 |
| GET/POST | `/api/admin/risk/limit/{user\|match\|market\|league\|vip-tier}/list\|save` | 限额 CRUD |
| GET | `/api/admin/risk/case/list` | 风险案件列表 |
| POST | `/api/admin/risk/case/review` | 审核 APPROVED/REJECTED |
| GET | `/api/admin/risk/exposure/markets` | Exposure 监控 |
| GET | `/api/admin/risk/exposure/reservations` | 预占记录 |
| GET | `/api/admin/risk/report/exposure?period=TODAY\|W7\|M30` | 风险报表 |
| GET | `/api/admin/risk/rules` | 风险规则列表 |
| POST | `/api/admin/risk/engine/evaluate` | 风控评分（已有） |

下注链路（无新 HTTP）：`RiskEngine → LimitEngine → Exposure check/reserve → 下单`

## 5. 后台菜单结构

```
风控中心
├── 风险规则        /risk/rules
├── 市场限额        /risk/market-limit
├── 用户限额        /risk/user-limit
├── 联赛限额        /risk/league-limit
├── 赛事限额        /risk/match-limit
├── 盘口限额        /risk/odds-limit
├── 风险审核        /risk/review
├── 风险报表        /risk/report
└── Exposure监控    /risk/exposure
```

## 6. 测试用例

| 文件 | 覆盖 |
|------|------|
| `risk_limit_cases.json` | 单注/串关超限 |
| `risk_exposure_cases.json` | reserve/commit/settle/TTL |
| `risk_engine_cases.json` | DEVICE/ARBITRAGE/BET_FREQ |
| `risk_report_cases.json` | 今日/7天/30天报表 |

运行：
```bash
python sportbet-test/stress/risk_p2_p4_acceptance.py --base http://localhost:8080
python sportbet-test/stress/exposure_acceptance.py
```

## 7. 压测方案

1. **Exposure 并发**：`exposure_acceptance.py` 10/50 并发，验证 `BET_LIMIT_EXCEEDED`
2. **Limit 压测**：VIP0 用户连续下单至 daily_bet_limit
3. **Scheduler**：模拟 RESERVED>5min，验证 TTL_EXPIRED 释放
4. **Reconcile**：手动改 Redis hash，跑 02:00 job 或调用 reconcile service

## 8. 验收步骤

1. `mvn clean install -pl sportbet-risk,sportbet-sportsbook,sportbet-api -am -Dmaven.test.skip=true`
2. 执行 DDL `36-init-risk-p2-p4.sql`
3. 重启 API（docker profile, Redis 6530）
4. 日志确认 `[EXPOSURE] RiskExposureServiceImpl loaded`
5. 下单 → 查 `exposure_reservation` / Redis `market:exposure:*`
6. 结算赛事 → 确认 `releaseExposureOnSettle` 日志
7. 后台打开 `/risk/exposure`、`/risk/review`
8. Prometheus：`/actuator/prometheus` 含 `market_exposure_*`
9. 跑 `risk_p2_p4_acceptance.py` + `exposure_acceptance.py`

## 9. 已知风险

| 风险 | 说明 |
|------|------|
| SNAPSHOT JAR 未刷新 | 必须 `mvn clean install` 后重启，否则 P1/P2 不生效 |
| REVIEW 阻断下注 | 命中 REVIEW 时当前实现拒绝下单并建 risk_case，需运营审核后放行策略可后续细化 |
| league_id 缺失 | match_info 无 league_id，联赛限额需运营配置 league_id 或后续加字段 |
| commit 双路径 | WalletFreeze + Confirm 双 commit，靠状态机幂等 |
| Eclipse 污染 class | 若 target 含 IDE 错误桩，必须 `mvn clean` |

## 10. 上线检查清单

- [ ] DDL 36 已在生产执行
- [ ] m2 JAR 时间戳为部署日
- [ ] Redis 6530 无密码，profile=docker
- [ ] RabbitMQ 正常（freeze/commit 链路）
- [ ] ExposureScheduler / ReconcileJob 日志可见
- [ ] Grafana 导入 `deploy/grafana/exposure-dashboard.json`
- [ ] 后台 RBAC 菜单已分配给运营/风控角色
- [ ] VIP 默认限额已按业务调优
- [ ] `exposure_acceptance.py` 0 violations

---

**编译状态**：`mvn compile -pl sportbet-api -am` ✅ (JDK 17)

**架构升级**：B级（钱包锁+幂等+Exposure）→ **A级**（Market Risk + Exposure + Limit + Liability + VIP Risk + 审核中心 + 监控报表）
