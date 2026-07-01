# 跨端一致性工程体系 — SSOT 强化版

## 架构总览

```mermaid
flowchart TB
  subgraph CI["CI Pipeline (strict)"]
    H["GET /snapshot/health\nschema + build lock"]
    S["GET /snapshot/user-state\nSSOT only"]
    T["GET /snapshot/bet-trace/{orderNo}"]
    D["diffVisualizer → HTML report"]
    H -->|gate pass| S
    S --> Bet["Web 下注"]
    Bet --> T
    S --> Diff["crossPlatformValidator"]
    Diff --> D
  end

  subgraph Runtime["App/Web Runtime (dev)"]
    Safe["fetchUserStateSnapshotSafe\nfallback 仅本地调试"]
    Strict["fetchUserStateSnapshotStrict\n生产对账"]
  end

  subgraph Backend["sportbet-api (version-locked)"]
    SSOT["SnapshotService\nsource=server-ssot"]
    Trace["BetEventTraceService\nBET_PLACED → WALLET_DEBIT → SETTLED"]
    Build["SnapshotBuildInfo\ngitCommit + buildVersion"]
  end

  S --> SSOT
  T --> Trace
  H --> Build
  Strict --> SSOT
  Safe -.->|CI 禁止| SSOT
```

---

## 1. SSOT 设计原则

| 规则 | 说明 |
|------|------|
| **唯一断言源** | CI 只认 `GET /api/snapshot/user-state`，`source` 必须为 `server-ssot` |
| **禁止 fallback** | `fetchUserStateSnapshotSafe` 仅 App 本地调试；CI 设 `CI=true` 或 `CONSISTENCY_SSOT_MODE=strict` |
| **契约校验** | `assertSnapshotContract()` 校验 schemaVersion=1.1、eventTrace[]、wallet.fiat |
| **版本锁定** | health 返回 buildVersion + gitCommit，CI 与 `GIT_COMMIT` 对齐 |

---

## 2. 目录结构（新增）

```
packages/sportbet-shared/consistency/
├── snapshotConstants.js    # SCHEMA 1.1 / API 1.0 / SOURCE_SSOT
├── snapshotHealth.js       # checkSnapshotHealth / assertSnapshotHealth
├── snapshotSsot.js         # fetchUserStateSnapshotStrict (no fallback)
├── betEventTrace.js        # lifecycle diff + assertBetLifecycleComplete
├── diffVisualizer.js       # HTML diff report for CI artifacts
└── ...

sportbet-server/.../snapshot/
├── SnapshotConstants.java
├── SnapshotBuildInfo.java
├── SnapshotHealthVO.java
├── BetLifecycleEventVO.java
├── BetEventTraceService.java
└── SnapshotController.java   # /health, /user-state, /bet-trace/{orderNo}

deploy/docker/
├── Dockerfile                # pinned maven:3.9.6 + temurin:17.0.10
└── docker-compose.ci.yml     # mysql:8.0.36, redis:7.2.4, API image
```

---

## 3. Snapshot API

### GET /api/snapshot/health（公开，CI 门禁）

```json
{
  "code": 0,
  "data": {
    "status": "UP",
    "schemaVersion": "1.1",
    "apiVersion": "1.0",
    "buildVersion": "1.0.0-SNAPSHOT+42",
    "gitCommit": "abc123...",
    "ssotReady": true
  }
}
```

### GET /api/snapshot/user-state（JWT，SSOT）

新增字段：

| 字段 | 含义 |
|------|------|
| `source` | 固定 `server-ssot` |
| `buildVersion` / `gitCommit` | 后端构建版本 |
| `eventTrace[]` | 注单生命周期事件链 |

### GET /api/snapshot/bet-trace/{orderNo}

返回该注单的 `BET_PLACED → WALLET_DEBIT → SETTLED` 事件序列。

---

## 4. CI 流程（14 step）

```
1.  Snapshot health gate（schema + ssotReady + gitCommit）
2.  登录 + 充值
3.  SSOT 双读 parity（模拟 Web/App 同 JWT 读 SSOT）
4.  Web 下注
5.  SSOT 注单写入断言
6.  钱包扣款
7.  Store 钱包 vs SSOT
8.  Bet lifecycle trace（独立 API + snapshot.eventTrace）
9.  WS 连接 + 赔率 drift
10. WS reconcile vs SSOT
11. WS 断线重连
12. 重连后 SSOT 稳定
13. 登出
14. 输出 JSON + HTML diff report
```

---

## 5. 运行命令

```powershell
# 本地 strict（与 CI 一致）
$env:CONSISTENCY_SSOT_MODE='strict'
npm run test:consistency

# GitHub Actions（自动 CI=true）
npm run test:consistency:ci

# Docker 版本锁定栈
cd d:\sport
$env:GIT_COMMIT=(git rev-parse HEAD)
docker compose -f deploy/docker/docker-compose.ci.yml up -d --build
```

报告：`docs/consistency-reports/consistency-*.json` + `consistency-*.html`

---

## 6. CI 失败定位

1. **Console**：`buildFailureSummary()` 输出失败 step + diff scope
2. **GitHub Step Summary**：workflow 自动写入 failureSummary
3. **HTML Artifact**：红绿 diff 表格，path / left / right 三列
4. **JSON Artifact**：完整 `reports.*.results[].diffs[]` 供脚本解析

---

## 7. App 运行时 vs CI

| 场景 | 用法 |
|------|------|
| App 断线 reconcile | `fetchUserStateSnapshotSafe`（允许 fallback） |
| CI / 对账脚本 | `fetchUserStateSnapshotStrict` |
| 注单追踪 | `fetchBetTraceStrict(orderNo)` |
