# SportBet 项目 Fiddler 实战练习手册

> 面向真实工作场景：接口联调、缺陷定位、安全验证、Mock 联调、问题复现与归档。  
> 假设 Fiddler 已能正常抓包（HTTPS 解密、系统代理已开启）。

---

## 一、练习环境

### 1.1 服务地址

| 组件 | 地址 | 说明 |
|------|------|------|
| 后端 API | `http://localhost:8080` | Spring Boot `sportbet-api` |
| Web 前台 | `http://localhost:5173` | Vite 代理 `/api` → 8080 |
| Admin 后台 | `http://localhost:5174` | 同上 |
| Swagger | `http://localhost:8080/swagger-ui.html` | 接口文档 |
| MySQL | `localhost:3308` | 用户 `sportbet` / 密码 `sportbet123` |

### 1.2 启动顺序

```powershell
# 1. Docker 依赖（MySQL / Redis / RabbitMQ）
cd d:\sport\deploy
docker compose up -d

# 2. 后端
cd d:\sport\sportbet-server
mvn spring-boot:run -pl sportbet-api

# 3. 前端（任选）
cd d:\sport\sportbet-web && npm run dev      # :5173
cd d:\sport\sportbet-admin && npm run dev    # :5174
```

### 1.3 Fiddler 推荐配置

1. **Tools → Options → HTTPS**：勾选 *Decrypt HTTPS traffic*（若走 HTTPS 环境）。
2. **Tools → Options → Connections**：端口默认 `8888`；勾选 *Allow remote computers*（真机调试时需要）。
3. **Filters 面板**（建议始终开启）：
   - *Use Filters* ✓
   - *Hosts* → *Show only the following* → 填：`localhost;127.0.0.1`
   - *Request Headers* → *Hide if URL contains* → 填：`favicon;sockjs;hot-update`（减少噪音）
4. **只抓业务流量**：在左下角 QuickExec 输入：

   ```
   >NOT /api/ & >NOT /ws/ & >NOT /third/
   ```

### 1.4 测试账号

| 用途 | 账号 | 密码 | 说明 |
|------|------|------|------|
| 冒烟脚本默认 | 动态注册 | `Abc12345` | `scripts/smoke-test-*.mjs` |
| 种子数据用户 | `test001` | 需自行重置或注册 | DB 中有运营/报表种子 |
| 新用户练习 | 自行注册 | 符合规则即可 | 密码 ≥8 位，含字母+数字 |

统一响应格式：

```json
{ "code": 0, "message": "success", "data": { ... } }
```

常见 Header（本项目实际使用）：

```
Authorization: Bearer {accessToken}
Content-Type: application/json
X-Tenant-Id: 1
X-Api-Version: v1
```

---

## 二、练习路线（建议按顺序完成）

| 编号 | 场景 | 对应岗位日常工作 |
|------|------|------------------|
| L1 | 登录链路抓包与字段核对 | 新功能联调、冒烟 |
| L2 | Filters + 搜索定位接口 | 日常排错 |
| L3 | AutoResponder Mock 余额不足 | 前端异常态联调 |
| L4 | 断点改请求复现「赔率变化」 | 体育博彩核心缺陷 |
| L5 | 断点改响应验证 Token 过期 | 鉴权/会话问题 |
| L6 | Composer 重放 + 幂等键 | 资金/下单类接口 |
| L7 | 模拟支付回调（验签失败） | 第三方回调测试 |
| L8 | Admin 403 权限排查 | RBAC 测试 |
| L9 | 慢响应 / 504 模拟 | 弱网与超时 UI |
| L10 | 导出 Session 写缺陷报告 | 测试交付物 |

---

## 练习 L1：登录链路抓包（联调基本功）

### 背景

产品经理反馈：「Web 登录后偶尔跳回登录页」。你需要先确认登录请求是否成功、Token 是否正确写入后续请求。

### 操作步骤

1. 清空 Fiddler 会话列表（`Ctrl+X`）。
2. 浏览器打开 `http://localhost:5173`，完成一次登录。
3. 在 Fiddler 中找到：
   - `POST http://localhost:5173/api/auth/login`
   - 紧随其后的 `GET/POST .../api/wallet/balance` 或首页接口
4. 选中 login 请求 → **Inspectors → JSON**，记录：
   - 请求体：`account`、`password`（勿截图含真实密码发外网）
   - 响应：`data.accessToken`、`data.userInfo.userId`
5. 选中后续业务请求 → **Headers**，确认存在：

   ```
   Authorization: Bearer eyJ...
   ```

### 验收标准

- [ ] 能说出 login 的完整 URL（经 Vite 代理的路径）
- [ ] 能区分 **HTTP 200 + code≠0** 与 **HTTP 401** 两种失败
- [ ] 后续请求 Header 中 Bearer Token 与 login 响应一致

### 交付物

用 3 句话写一段「联调记录」：

> 登录接口返回 code=0，accessToken 长度 xxx；下一请求 wallet/balance 携带 Authorization；若缺失则为前端 storage 问题，若 401 则为 Token 过期或后端校验问题。

---

## 练习 L2：Filters 快速定位「下注失败」接口

### 背景

用户在前台提交体育投注后提示「请求失败」，页面没有明细。你需要在几十条请求里 30 秒内找到下注接口。

### 操作步骤

1. 登录 Web 前台，进入体育投注页。
2. Fiddler QuickExec：

   ```
   >POST /api/sportsbook/bet
   ```

   若无该路径，尝试：

   ```
   >POST /api/
   ```

   并在列表中找含 `bet`、`order`、`sportsbook` 的 POST。
3. 查看响应 JSON 的 `code` 和 `message`。
4. 对照 [05-Swagger接口目录.md](./05-Swagger接口目录.md) 错误码表，例如：
   - `4001` 赔率已变化
   - `3001` 余额不足
   - `4003` 超过投注限额

### 验收标准

- [ ] 10 秒内用 QuickExec 过滤出目标 POST
- [ ] 能读出 `code`、`message`、`data.orderNo`（若有）
- [ ] 能判断是**前端未传参**还是**后端业务拒绝**

---

## 练习 L3：AutoResponder Mock「余额不足」（前后端并行）

### 背景

前端要开发「余额不足」弹窗，但 QA 环境很难把账户余额精确调到临界值。测试/前端常用 Fiddler Mock 响应。

### 操作步骤

1. **Rules → Automatic Breakpoints → Disabled**（先关闭断点）。
2. **AutoResponder** 面板：
   - ✓ Enable rules
   - ✓ Unmatched requests passthrough
3. 添加规则：

   | 匹配 | 动作 |
   |------|------|
   | `EXACT:http://localhost:5173/api/wallet/balance` | 或实际 balance 接口 URL |
   | *或* `regex:http://localhost:8080/api/wallet/balance` | |

4. 右键规则 → **Edit Response**，Body 改为：

   ```json
   {
     "code": 0,
     "message": "success",
     "data": {
       "userId": 1,
       "accountType": "FIAT",
       "currency": "CNY",
       "availableBalance": 0.01,
       "frozenBalance": 0
     }
   }
   ```

5. 再 Mock 一条下注失败（可选），匹配 `POST .../sportsbook/bet`：

   ```json
   {
     "code": 3001,
     "message": "余额不足",
     "data": null
   }
   ```

6. 刷新页面，尝试下注，观察 UI 是否展示正确提示。

### 验收标准

- [ ] 不修改数据库即可让页面显示余额 0.01
- [ ] 关闭 AutoResponder 后页面恢复正常
- [ ] 能说明 Mock 与「改库」在测试上的利弊

---

## 练习 L4：断点修改请求 — 复现「赔率变化 4001」

### 背景

生产常见缺陷：用户点击确认时赔率已变，后端返回 `4001`，前端却显示「系统错误」。你需要构造请求验证前端处理逻辑。

### 操作步骤

1. **Rules → Automatic Breakpoints → Before Requests**。
2. Web 前台发起一笔**赛前投注**（金额用小值如 10）。
3. Fiddler 在 `POST .../api/sportsbook/bet`（或 parlay 接口）处中断。
4. **Inspectors → TextView / JSON**，找到请求体中的 `odds` / `oddsValue` 字段，**故意改成错误值**（如真实为 `2.15`，改为 `9.99`）。
5. 点击 **Run to Completion**。
6. 查看响应是否为：

   ```json
   { "code": 4001, "message": "赔率已变化", ... }
   ```

7. 记录前端 Toast/弹窗文案是否符合产品预期。

### 验收标准

- [ ] 成功用断点篡改 odds 触发 4001
- [ ] 能解释：为何要传 `oddsVersion`（乐观锁）
- [ ] 若前端有「接受赔率变化」选项，再测 `acceptOddsChange: true` 路径

### 延伸（真实工作）

对照 `docs/07-高风险测试场景.md` 中体育博彩相关用例，把 Fiddler 抓包作为**缺陷复现附件**。

---

## 练习 L5：断点修改响应 — Token 过期 / 未登录

### 背景

测试要验证：Token 失效时，Web 是否清本地缓存并跳转登录页（见 `sportbet-web/src/utils/request.js` 的 401 处理）。

### 操作步骤

1. 正常登录后，访问「个人中心 / 钱包流水」任一需登录页面。
2. **Rules → Automatic Breakpoints → After Responses**。
3. 对 `GET/POST /api/wallet/ledger`（或任意受保护接口）中断。
4. 将响应改为：

   ```json
   { "code": 2001, "message": "未登录或Token已过期", "data": null }
   ```

   或将 HTTP Status 改为 **401**（两种都试，记录前端差异）。
5. 放行请求，观察是否：
   - 弹出「登录已过期」
   - 跳转 `/login?redirect=...`

### 验收标准

- [ ] 区分 `code=2001`（业务码）与 `HTTP 401` 的前端行为
- [ ] 能指出问题在前端拦截器还是后端网关

---

## 练习 L6：Composer 重放 — 幂等键与重复下单

### 背景

资金类 POST 接口要求 `X-Idempotent-Key`（真人下注、Spin、充值等）。QA 需要验证重复提交不会双扣款。

### 操作步骤

1. 在 Fiddler 中完成一次真人/体育下注，找到成功的 POST 请求。
2. 右键 → **Replay → Reissue Requests**（或拖到 Composer）。
3. **Composer** 中确认 Header 含：

   ```
   X-Idempotent-Key: 同一个 UUID
   Authorization: Bearer {有效 Token}
   ```

4. 连续 Execute 两次。
5. 第二次响应预期 `code=3004`（重复操作）或返回同一 `orderNo`。
6. 用 MySQL 查账变/订单表，确认只有一笔扣款。

   ```sql
   -- 示例：查最近账变（按你的 userId 改）
   SELECT ledger_no, biz_type, amount, biz_order_no, created_at
   FROM wallet_ledger
   WHERE user_id = {userId}
   ORDER BY created_at DESC LIMIT 5;
   ```

### 验收标准

- [ ] 会用 Composer 独立发 POST（不依赖浏览器）
- [ ] 同一幂等键第二次不会重复扣款
- [ ] 能写清「幂等键应放在 Header 还是 Body」在本项目中的实际约定

---

## 练习 L7：Composer 模拟第三方回调 — 验签失败 5002

### 背景

支付/游戏厂商回调不走 JWT，靠 **IP 白名单 + HMAC 签名**。测试需验证错误签名时系统拒绝且不会重复入账。

### 操作步骤

1. Composer 新建请求：

   ```
   POST http://localhost:8080/api/callback/payment/recharge
   Content-Type: application/json
   X-Signature: wrong_signature_on_purpose
   X-Timestamp: 1718361600
   ```

2. Body（字段参考 Swagger，orderNo 用测试单号）：

   ```json
   {
     "orderNo": "RC20260611001",
     "channelOrderNo": "CH_TEST_001",
     "amount": 100.00,
     "status": "SUCCESS",
     "callbackId": "CB_FIDDLER_TEST_001"
   }
   ```

3. Execute，预期 `code=5002` 验签失败。
4. 将 `callbackId` 保持不变再发一次，确认仍失败且**无重复入账**。
5. （进阶）从 `sportbet-test/data/config.yaml` 读取 `payment_api_key`，用脚本生成正确签名后再测成功路径。

### 验收标准

- [ ] 错误签名返回 5002
- [ ] 相同 callbackId 多次失败不会污染余额
- [ ] 理解回调接口与用户 JWT 接口在 Fiddler 中的不同抓包特征

---

## 练习 L8：Admin 后台 403 权限排查

### 背景

运营账号登录 Admin 后，某菜单接口返回 403。需要判断是**角色缺权限**还是**Token 角色不对**。

### 操作步骤

1. 打开 `http://localhost:5174`，Admin 登录。
2. 进入财务/运营等受限页面，触发 403 请求。
3. Fiddler 中对比：
   - 登录响应 `data.userInfo.permissions` 或 roles
   - 403 请求的 URL 与方法
4. QuickExec 过滤：

   ```
   >403
   ```

5. 把同一请求拖到 Composer，**换成普通用户 Token** 再 Execute，确认仍 403。

### 验收标准

- [ ] 能列出 403 接口路径与所需权限（对照 RBAC 文档）
- [ ] 能区分 403（无权限）与 401（未登录）

---

## 练习 L9：模拟慢接口 / 超时（弱网）

### 背景

用户投诉「下注一直转圈」。需验证前端 30s 超时与 loading 状态（`request.js` 中 `timeout: 30000`）。

### 操作步骤

1. **Rules → Performance → Simulate Modem Speeds** → *GPRS*（或 Custom delay 5000ms）。
2. 或对特定 URL 使用 AutoResponder → ***delay:5000** 规则。
3. 发起下注/查询余额，观察：
   - 是否在约 30s 后超时
   - UI 是否可取消、是否重复提交

### 验收标准

- [ ] 能复现超时错误文案
- [ ] 能建议产品/开发：是否需要按钮防抖、幂等保护

---

## 练习 L10：导出 Session — 写一份真实缺陷报告

### 背景

提交 Jira/禅道缺陷时，开发需要**完整请求链**，而不是一张模糊截图。

### 操作步骤

1. 按 L4 或 L5 复现一个缺陷。
2. 选中相关会话（login → 业务请求 → 失败响应），`Ctrl+点击` 多选。
3. **File → Export Sessions → Selected Sessions → SAZ**（或 curl script）。
4. 另存为 `bug-4001-odds-change.saz`。
5. 编写缺陷描述（模板）：

   ```markdown
   ## 标题
   [Web] 赔率变化 4001 时前端展示「系统错误」而非业务提示

   ## 环境
   - API: localhost:8080
   - Web: localhost:5173
   - 账号: sporttest_xxx
   - 时间: 2026-06-14 xx:xx

   ## 复现步骤
   1. 登录并进入赛事 xxx
   2. 抓包中断 POST /api/sportsbook/bet，将 odds 从 2.15 改为 9.99
   3. 提交投注

   ## 实际结果
   - 接口: code=4001, message=赔率已变化
   - 页面: 显示「服务器繁忙」

   ## 期望结果
   - 页面提示「赔率已变化，请重新确认」并提供刷新赔率按钮

   ## 附件
   - bug-4001-odds-change.saz
   - 关键响应 JSON（脱敏）
   ```

### 验收标准

- [ ] SAZ 可被同事导入 Fiddler 复现
- [ ] 缺陷描述含 URL、code、前后端表现
- [ ] 敏感字段（Token、密码）已脱敏

---

## 三、进阶挑战（可选）

### C1：对比 Web 与 App 同一接口

用 Fiddler 分别抓 H5（`:5175`）与 Web（`:5173`）调用 `POST /api/wallet/balance`，对比 Header（`X-Tenant-Id`、`Accept-Language`）与 Body 差异。参考 `docs/cross-platform-consistency.md`。

### C2：灰度 Header

Nginx 配置支持 `X-Canary: 1` 走 canary 实例。Composer 对同一接口分别带/不带该 Header，对比响应（需 Docker 全栈环境）。

### C3：WebSocket 赔率

Fiddler Classic 对 WebSocket 支持有限。练习目标：在会话列表中识别 `101 Switching Protocols` 到 `/ws/odds` 的升级请求，记录 Query/Header；帧内容建议用浏览器 DevTools → Network → WS 辅助分析。

### C4：与自动化脚本交叉验证

运行：

```powershell
node d:\sport\scripts\smoke-test-parlay.mjs
```

同时在 Fiddler 抓包，将脚本中的 login → recharge → bet 与浏览器手工操作对齐，建立「脚本 / 抓包 / DB」三角验证习惯。

---

## 四、常见问题

| 现象 | 原因 | 处理 |
|------|------|------|
| 抓不到 `localhost` 请求 | 部分浏览器绕过系统代理 | 改用 `127.0.0.1:5173`，或 Fiddler 前加 `config.hosts` 映射 |
| 全是 CONNECT 隧道 | HTTPS 未解密 | 安装 Fiddler 根证书并信任 |
| 请求路径是 `/api/...` 不是 8080 | Vite 代理 | 正常；Composer 直连后端时用 `http://localhost:8080/api/...` |
| 改响应后前端无变化 | 浏览器缓存 / Service Worker | 硬刷新 `Ctrl+Shift+R`，或 Disable cache |
| Composer 401 | Token 过期 | 重新登录，从最新请求复制 Bearer |

---

## 五、自测清单（练完打勾）

- [ ] 会用 Filters / QuickExec 在 30 秒内定位目标 API
- [ ] 会读 `code/message/data` 并对照错误码表
- [ ] 会用 **Before Request** 断点改请求体
- [ ] 会用 **After Response** 断点改响应 / AutoResponder Mock
- [ ] 会用 Composer 重放 POST 并测试幂等
- [ ] 会模拟回调接口并验证验签失败
- [ ] 会导出 SAZ 并写带附件的缺陷报告
- [ ] 知道哪些场景 Fiddler 不够（WebSocket 帧、二进制 Protobuf 等）

---

## 六、参考文档

- [05-Swagger接口目录.md](./05-Swagger接口目录.md) — 路径、错误码、Header 规范
- [07-高风险测试场景.md](./07-高风险测试场景.md) — 资金/幂等/回调场景
- [smoke-test-phase1-9.md](./smoke-test-phase1-9.md) — 三端冒烟与 Header 约定
- `sportbet-test/data/config.yaml` — 回调验签密钥（本地测试）

---

*建议用时：L1–L5 约 2 小时，L6–L10 约 3 小时，进阶另计。每完成一项在团队文档或笔记中留一条「联调记录」，即真实工作中的抓包习惯。*
