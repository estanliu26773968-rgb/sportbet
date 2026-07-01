# 自研转轴老虎机（Native Reel Slot）交付说明

## 与现有模块关系

| 维度 | 现有 `sportbet-slot`（第三方） | 新增 `reel` 子模块 |
|------|-------------------------------|-------------------|
| 单号前缀 | `SP*` / `SSN*` | `SL*` |
| 表 | `slot_spin_record` | `slot_order` / `slot_result` / 配置表 |
| RNG | 第三方回调 | 服务端 `SecureRandom` + 权重 |
| 资金 | 同步 `LedgerService` | Outbox `WALLET_FREEZE` + `WALLET_SETTLE` |
| API | `POST /api/slot/spin` | `POST /api/slot/reel/spin`、`GET /api/slot/result/{orderNo}` |

**不破坏**现有第三方 Spin 与会话流程；两套玩法并行。

## Phase 1（本次）

- DDL：`deploy/mysql/init/28-init-slot-native-reel.sql`
- 引擎：`SymbolWeightEngine`、`SlotRandomEngine`、`PaylineEngine`、`SlotPayoutEngine`
- 服务：`ReelSlotServiceImpl` — Risk `SLOT_BET` → RNG → payout → Outbox → MQ `slot.spin.created`
- API：`POST /api/slot/reel/spin`、`GET /api/slot/result/{orderNo}`
- 默认游戏：`CLASSIC_3X3`（3 轴 × 3 行，5 paylines）

## 核心流程

```
POST /api/slot/reel/spin
  → RiskEngine.evaluate(SLOT_BET)
  → slot_order (SETTLED + WIN/LOSE)
  → slot_result + slot_payout_log
  → Outbox WALLET_FREEZE (SPORT:FREEZE:SL*)
  → Outbox WALLET_SETTLE (SPORT:SETTLE:SL*)
  → MQ slot.spin.created
  → 返回 SL* + 转轴矩阵 + 派彩
```

## Debug 复现

配置 `sportbet.slot.reel-debug-mode=true` 后，请求体可传 `debugSeed`，相同种子产生相同转轴。

## 验收清单

- [x] spin API 返回 `SL*`
- [x] debug 模式可复现 RNG
- [x] payout = bet × totalMultiplier
- [x] Outbox FREEZE / SETTLE 写入
- [x] MQ `slot.spin.created` 发布
- [x] 订单 `SETTLED` 状态闭环（业务结果即时确定，账变异步）

## Phase 2（前端 UI + E2E）

### 前端

- 页面：`/casino/slots/classic` → `ReelSlot.vue`
- 组件：`SlotReelMachine.vue`（SPINNING → STOPPING 逐列停轴 → SETTLED）
- 结果**仅**来自 `POST /api/slot/reel/spin`，无本地 RNG / payout 计算
- Payline 高亮、中奖线动画、SCATTER/WILD 标识

### E2E

```bash
node scripts/smoke-test-slot.mjs
```

报告：`docs/smoke-test-slot-report.json`

### Phase 2 验收

- [x] SL* 订单生成
- [x] matrix 与后端一致
- [x] payout = bet × multiplier
- [x] wallet balance 变化正确
- [x] ledger 有 SLOT_SPIN 记录
- [x] outbox WALLET_FREEZE / WALLET_SETTLE → PUBLISHED
- [x] MQ `slot.spin.created` 消费成功
- [x] E2E PASS

## 待办（后续 Phase）

- [ ] Dashboard SLOT GGR 聚合
- [ ] 5×3 转轴布局
- [ ] free spins / jackpot / RTP 配置化
