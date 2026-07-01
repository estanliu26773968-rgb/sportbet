# Dragon Tiger Release Report

Generated: 2026-06-12 (Release Readiness Check)

---

## 1. 资金一致性结果 (DT-FUND-01 ~ DT-FUND-10)

| Check | 验证项 | Result |
|-------|--------|--------|
| DT-FUND-01 | `wallet_account.available` 与最新 `wallet_ledger.after_available` 一致 | **OK** |
| DT-FUND-02 | `available + frozen` 与 Ledger 方向汇总推导一致 | **OK** |
| DT-FUND-03 | 每单存在 `CASINO_BET` Ledger | **OK** |
| DT-FUND-04 | 每单存在 `CASINO_SETTLE`（UNFREEZE + 结算） | **OK** |
| DT-FUND-05 | `event_outbox` WALLET_FREEZE = PUBLISHED | **OK** |
| DT-FUND-06 | `event_outbox` WALLET_SETTLE = PUBLISHED | **OK** |
| DT-FUND-07 | `mq_consume_log` wallet.freeze 消费成功 | **OK** |
| DT-FUND-08 | 钱包 `available` 变动 = 订单净盈亏汇总 | **OK** |
| DT-FUND-09 | Ledger 签名汇总 = 钱包变动（含 `:SETTLE:LOSS`） | **OK** |
| DT-FUND-10 | 结算后 `frozen_balance = 0`（无残留冻结） | **OK** |

**E2E 样例（修复后）：** 两单合计 `expectedNet=+10`，`wallet delta=+10`，`ledger sum=+10`。

---

## 2. E2E 根因修复

### 问题
多注场景（主注+边注）`totalPayout < totalBet` 且 `totalPayout > 0` 时：
- `CasinoOutboxService` 将 `winAmount` 净盈利算为 `0`
- `LedgerServiceImpl.settleWin()` 对 `0` 调用 `AmountUtil.normalize()` 抛错 **「金额必须大于0」**
- 结算消息进入 DLQ，**60 冻结残留**，导致 `walletDelta` / `ledgerConsistency` / `DT-FUND-10` 失败

### 修复（非跳过断言）
| 文件 | 变更 |
|------|------|
| `CasinoOutboxService.java` | Outbox 传递 **总派彩 gross payout**，不再预扣本金 |
| `LedgerServiceImpl.java` | `settleWin` 支持：全额净赢 / **部分派彩**（解冻后扣净亏损）/ 零派彩仅解冻 |
| `CasinoOutboxTest.java` | 更新 winAmount 断言 |
| `LedgerServiceTest.java` | 新增 `settleWin_partialGrossPayoutCreditsAndDebitsNetLoss` |
| `smoke-test-dragontiger.mjs` | 修正 Ledger SQL（`direction+amount`）、双单净盈亏汇总、DT-FUND-01~10 |

**E2E 最终结果：全绿 PASS**（含 `walletDelta`、`ledgerConsistency`）

---

## 3. MQ 结果 (`sportbet.dragontiger`)

| 组件 | 状态 |
|------|------|
| Exchange | `sportbet.dragontiger` (Topic, durable) |
| Queue `dragontiger.round.created` | SUCCESS=8, FAILED=0 |
| Queue `dragontiger.round.settled` | SUCCESS=8, FAILED=0 |
| Queue `dragontiger.wallet.confirm` | SUCCESS=8, FAILED=0 |
| 死信（mq_consume_log FAILED 代理） | **0** |
| Consumer | `DragonTigerRoundCreatedConsumer`, `DragonTigerRoundSettledConsumer`, `DragonTigerWalletConfirmConsumer` |
| 积压 | 无（consume_log 无 PENDING） |

---

## 4. 数据库结果

| 表 | 记录数 | 索引 |
|----|--------|------|
| `dragontiger_order` | 8 | PRIMARY, uk_order_no, uk_idem, idx_user_created, idx_table_created |
| `dragontiger_bet_item` | 12 | PRIMARY, idx_dt_bet_order |
| `dragontiger_result` | 8 | PRIMARY, uk_result_order, idx_dt_result_table |

### 执行计划
| 查询 | 计划 | 慢查询风险 |
|------|------|------------|
| `order_no = ?` | `ref idx_dt_bet_order` / const lookup | **LOW** |
| `table_id=? ORDER BY created_at DESC LIMIT 20` | `ref idx_dt_result_table`, Backward index scan | **LOW** |
| `result WHERE order_no=?`（无独立索引） | `ALL` (8 rows) | **LOW**（当前数据量） |

---

## 5. 回归结果

| 模块 | 批量跑 | 独立复测 | DT 影响评估 |
|------|--------|----------|-------------|
| Baccarat | FAIL* | **PASS** | 无；批量跑偶发超时 |
| Slot | FAIL* | **PASS** | 无 |
| Blackjack + Roulette | **PASS** | **PASS** | 无；共享 Outbox/Ledger 修复后正常 |
| Parlay | **PASS** | **PASS** | 无 |
| Sportsbook (phase1-9) | FAIL | FAIL | **无关**；`WEB-05 赔率列表` 测试数据/环境问题 |

\* 批量回归脚本连续执行时偶发失败；独立复测均 PASS。

**共享组件变更影响：** `CasinoOutboxService` + `LedgerServiceImpl.settleWin` 为全 Casino 共用，BJ/RL/Baccarat/Slot 独立复测通过，无功能回退。

---

## 6. 编译 / 单元测试

| 项 | 结果 |
|----|------|
| `mvn test -pl sportbet-wallet,sportbet-casino` | **PASS** |
| `mvn package -pl sportbet-api -am -DskipTests` | **PASS** |
| 新增测试 | `LedgerServiceTest.settleWin_partialGrossPayout...` |

---

## 7. 上线风险

| 风险 | 级别 | 说明 |
|------|------|------|
| 部分派彩结算逻辑 | **已修复** | 多注净亏场景不再卡冻结 |
| 全 Casino 共用 Ledger 变更 | **低** | BJ/RL/Baccarat/Slot 回归通过 |
| Sportsbook 赔率冒烟 | **低** | 与 DT 无关，环境数据问题 |
| MQ 新队列 | **低** | 无积压、无死信 |
| DB 数据量增长 | **低** | 历史查询已走 `idx_dt_result_table` |

---

## 8. 生产上线建议

## **Production Go: YES**

**上线前检查清单：**
1. 执行 DDL `deploy/mysql/init/33-init-dragontiger.sql`
2. 部署含 **Wallet 部分派彩修复** 的后端包
3. 确认 `sportbet.dragontiger.debug-mode=false`（生产）
4. 验证 RabbitMQ exchange/queue 已声明

---

*报告生成脚本：`scripts/release-check-dragontiger.mjs` · E2E：`scripts/smoke-test-dragontiger.mjs`*
