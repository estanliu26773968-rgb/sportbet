# SportBet — Swagger/OpenAPI 接口目录

> Base URL: `https://api.sportbet.com`  
> API Version: `v1`  
> 认证方式: `Authorization: Bearer {access_token}`  
> 统一响应: `{ "code": 0, "message": "success", "data": {} }`

---

## 接口总览

| 模块 | 前缀 | 接口数 | 说明 |
|------|------|--------|------|
| 认证 | `/api/v1/auth` | 6 | 注册、登录、Token |
| 用户 | `/api/v1/user` | 8 | 个人信息、KYC |
| 钱包 | `/api/v1/wallet` | 5 | 余额、流水（统一资金账户） |
| 支付 | `/api/v1/payment` | 6 | 法币充提 |
| 支付回调 | `/api/v1/callback/payment` | 2 | 第三方回调（无JWT） |
| USDT | `/api/v1/usdt` | 6 | 数字货币充提 |
| USDT回调 | `/api/v1/callback/usdt` | 3 | 区块回调（无JWT） |
| 体育 | `/api/v1/betting` | 10 | 赛事、投注 |
| 真人娱乐场 | `/api/casino` | 6 | 桌台、Session、下注 |
| 真人回调 | `/third/casino` | 1 | 厂商局结果回调（无JWT） |
| 老虎机 | `/api/slot` | 5 | 游戏、Session、Spin |
| 老虎机回调 | `/third/slot` | 1 | 厂商 Spin 回调（无JWT） |
| 彩票 | `/api/v1/lottery` | 7 | 彩票购买、追号 |
| 代理 | `/api/v1/agent` | 6 | 代理后台 |
| 活动 | `/api/v1/activity` | 5 | 运营活动 |
| 管理后台 | `/api/v1/admin` | 30+ | 运营管理 |

---

## 1. 认证模块 — auth

| # | 方法 | 路径 | 说明 | 权限 |
|---|------|------|------|------|
| 1.1 | POST | `/api/v1/auth/register` | 用户注册 | 公开 |
| 1.2 | POST | `/api/v1/auth/login` | 用户登录 | 公开 |
| 1.3 | POST | `/api/v1/auth/refresh` | 刷新 Token | 公开 |
| 1.4 | POST | `/api/v1/auth/logout` | 退出登录 | USER |
| 1.5 | GET | `/api/v1/auth/captcha` | 获取图形验证码 | 公开 |
| 1.6 | POST | `/api/v1/auth/send-code` | 发送短信/邮箱验证码 | 公开 |

### 1.1 注册

```yaml
POST /api/v1/auth/register
Request:
  username: string       # 用户名 4-20位
  password: string       # 密码
  phone: string          # 手机号
  smsCode: string        # 短信验证码
  captchaKey: string     # 验证码key
  captchaCode: string    # 图形验证码
  inviteCode: string     # 邀请码（可选）
Response:
  userId: long
  username: string
```

### 1.2 登录

```yaml
POST /api/v1/auth/login
Request:
  account: string        # 用户名/手机/邮箱
  password: string
  captchaKey: string
  captchaCode: string
Response:
  accessToken: string
  refreshToken: string
  expiresIn: int         # 秒
  userInfo: UserVO
```

---

## 2. 用户模块 — user

| # | 方法 | 路径 | 说明 | 权限 |
|---|------|------|------|------|
| 2.1 | GET | `/api/v1/user/profile` | 获取个人信息 | USER |
| 2.2 | PUT | `/api/v1/user/profile` | 修改个人信息 | USER |
| 2.3 | PUT | `/api/v1/user/password` | 修改密码 | USER |
| 2.4 | POST | `/api/v1/user/kyc` | 提交实名认证 | USER |
| 2.5 | GET | `/api/v1/user/kyc` | 查询KYC状态 | USER |
| 2.6 | POST | `/api/v1/user/bind-phone` | 绑定手机 | USER |
| 2.7 | POST | `/api/v1/user/bind-email` | 绑定邮箱 | USER |
| 2.8 | GET | `/api/v1/user/login-history` | 登录历史 | USER |

---

## 3. 钱包模块 — wallet

| # | 方法 | 路径 | 说明 | 权限 |
|---|------|------|------|------|
| 3.1 | GET | `/api/v1/wallet/accounts` | 查询所有钱包账户 | USER |
| 3.2 | GET | `/api/v1/wallet/balance` | 查询指定钱包余额 | USER |
| 3.3 | GET | `/api/v1/wallet/ledger` | 账变流水分页查询 | USER |
| 3.4 | GET | `/api/v1/wallet/ledger/{ledgerNo}` | 流水详情 | USER |
| 3.5 | GET | `/api/v1/wallet/summary` | 资产汇总 | USER |

### 3.1 查询钱包账户

```yaml
GET /api/v1/wallet/accounts
Response:
  accounts:
    - accountId: long
      accountType: string    # FIAT / USDT
      currency: string       # CNY / USDT
      chainType: string      # TRC20/ERC20/BEP20
      availableBalance: decimal
      frozenBalance: decimal
```

### 3.3 账变流水

```yaml
GET /api/v1/wallet/ledger?page=1&size=20&bizType=RECHARGE&startDate=&endDate=
Response:
  total: long
  records:
    - ledgerNo: string
      bizType: string
      bizOrderNo: string
      direction: string
      amount: decimal
      beforeAvailable: decimal
      afterAvailable: decimal
      beforeFrozen: decimal
      afterFrozen: decimal
      remark: string
      createdAt: datetime
```

---

## 4. 支付模块 — payment

| # | 方法 | 路径 | 说明 | 权限 |
|---|------|------|------|------|
| 4.1 | GET | `/api/v1/payment/channels` | 可用支付渠道列表 | USER |
| 4.2 | POST | `/api/v1/payment/recharge` | 创建充值订单 | USER |
| 4.3 | GET | `/api/v1/payment/recharge/{orderNo}` | 充值订单详情 | USER |
| 4.4 | GET | `/api/v1/payment/recharge` | 充值记录列表 | USER |
| 4.5 | POST | `/api/v1/payment/withdraw` | 申请提现 | USER |
| 4.6 | GET | `/api/v1/payment/withdraw` | 提现记录列表 | USER |

### 4.2 创建充值

```yaml
POST /api/v1/payment/recharge
Request:
  channelCode: string    # ALIPAY/WECHAT/BANK
  amount: decimal        # 充值金额
Response:
  orderNo: string
  payUrl: string         # 跳转支付URL
  expireAt: datetime
```

### 4.5 申请提现

```yaml
POST /api/v1/payment/withdraw
Request:
  amount: decimal
  bankCardNo: string
  bankName: string
  accountName: string
  fundPassword: string   # 资金密码
Response:
  orderNo: string
  status: string
```

---

## 5. 支付回调 — callback/payment（第三方调用，无JWT）

| # | 方法 | 路径 | 说明 | 安全 |
|---|------|------|------|------|
| 5.1 | POST | `/api/v1/callback/payment/recharge` | 充值回调 | IP白名单+验签 |
| 5.2 | POST | `/api/v1/callback/payment/withdraw` | 提现回调 | IP白名单+验签 |

```yaml
POST /api/v1/callback/payment/recharge
Headers:
  X-Signature: string
  X-Timestamp: string
Request:
  orderNo: string
  channelOrderNo: string
  amount: decimal
  status: string         # SUCCESS/FAIL
  callbackId: string   # 幂等ID
Response:
  code: "SUCCESS"       # 固定返回
```

---

## 6. USDT 模块 — usdt

| # | 方法 | 路径 | 说明 | 权限 |
|---|------|------|------|------|
| 6.1 | GET | `/api/v1/usdt/address` | 获取充值地址 | USER |
| 6.2 | GET | `/api/v1/usdt/recharge` | 充值记录 | USER |
| 6.3 | POST | `/api/v1/usdt/withdraw` | USDT提现申请 | USER |
| 6.4 | GET | `/api/v1/usdt/withdraw` | 提现记录 | USER |
| 6.5 | GET | `/api/v1/usdt/tx/{txHash}` | 链上交易查询 | USER |
| 6.6 | GET | `/api/v1/usdt/chains` | 支持的链类型 | USER |

### 6.1 获取充值地址

```yaml
GET /api/v1/usdt/address?chainType=TRC20
Response:
  chainType: string
  address: string
  minDeposit: decimal
  requiredConfirmations: int
```

### 6.3 USDT提现

```yaml
POST /api/v1/usdt/withdraw
Request:
  chainType: string      # TRC20/ERC20/BEP20
  toAddress: string
  amount: decimal
  fundPassword: string
Response:
  withdrawNo: string
  status: string
```

---

## 7. USDT 回调 — callback/usdt（钱包服务调用，无JWT）

| # | 方法 | 路径 | 说明 |
|---|------|------|------|
| 7.1 | POST | `/api/v1/callback/usdt/deposit` | 充值检测回调 |
| 7.2 | POST | `/api/v1/callback/usdt/confirm` | 区块确认回调 |
| 7.3 | POST | `/api/v1/callback/usdt/withdraw` | 提现广播回调 |

---

## 8. 体育竞猜 — betting

| # | 方法 | 路径 | 说明 | 权限 |
|---|------|------|------|------|
| 8.1 | GET | `/api/v1/betting/matches` | 赛事列表 | USER |
| 8.2 | GET | `/api/v1/betting/matches/{matchId}` | 赛事详情 | USER |
| 8.3 | GET | `/api/v1/betting/matches/{matchId}/odds` | 赛事赔率 | USER |
| 8.4 | GET | `/api/v1/betting/live/matches` | 滚球赛事列表 | USER |
| 8.5 | GET | `/api/v1/betting/live/odds/{matchId}` | 滚球实时赔率 | USER |
| 8.6 | POST | `/api/v1/betting/orders` | 创建投注 | USER |
| 8.7 | GET | `/api/v1/betting/orders` | 投注记录 | USER |
| 8.8 | GET | `/api/v1/betting/orders/{orderNo}` | 投注详情 | USER |
| 8.9 | POST | `/api/v1/betting/orders/{orderNo}/cancel` | 取消投注（赛前） | USER |
| 8.10 | WS | `/ws/v1/betting/live` | 滚球赔率 WebSocket | USER |

### 8.1 赛事列表

```yaml
GET /api/v1/betting/matches?sportType=FOOTBALL&league=&date=&page=1&size=20
Response:
  total: long
  records:
    - matchId: long
      leagueName: string
      homeTeam: string
      awayTeam: string
      startTime: datetime
      matchStatus: int
      betStatus: int
```

### 8.6 创建投注

```yaml
POST /api/v1/betting/orders
Request:
  betType: string          # PRE_MATCH / LIVE
  stake: decimal           # 投注金额
  acceptOddsChange: bool   # 是否接受赔率变化
  selections:
    - matchId: long
      oddsId: long
      marketType: string
      selection: string
      odds: decimal        # 客户端看到的赔率
      oddsVersion: int
Response:
  orderNo: string
  totalStake: decimal
  totalOdds: decimal
  potentialWin: decimal
  status: string
```

---

## 9. 真人娱乐场 — casino

| # | 方法 | 路径 | 说明 | 权限 |
|---|------|------|------|------|
| 9.1 | GET | `/api/casino/provider/list` | 厂商列表 | USER |
| 9.2 | GET | `/api/casino/table/list` | 桌台列表 | USER |
| 9.3 | POST | `/api/casino/session/create` | 创建游戏 Session | USER |
| 9.4 | POST | `/api/casino/bet` | 真人下注（多区域） | USER |
| 9.5 | GET | `/api/casino/order/detail` | 下注订单详情 | USER |
| 9.6 | GET | `/api/casino/bet/history` | 下注历史记录 | USER |

### 9.2 桌台列表

```yaml
GET /api/casino/table/list?gameType=BACCARAT&providerId=&page=1&size=20
Response:
  total: long
  records:
    - tableId: long
      tableCode: string
      tableName: string
      gameType: string       # BACCARAT/DRAGON_TIGER/SIC_BO/ROULETTE/BLACKJACK
      providerName: string
      minBet: decimal
      maxBet: decimal
      betLimits: object      # {"BANKER":{"min":10,"max":5000},"PLAYER":{...}}
      currentRoundNo: string
      dealerName: string
      onlinePlayers: int
      status: int
```

### 9.3 创建游戏 Session

```yaml
POST /api/casino/session/create
Request:
  tableId: long
Response:
  sessionNo: string
  enterToken: string       # 厂商进入令牌
  tableInfo: TableVO
  betAreas: array          # 可用下注区域
  currentRoundNo: string
  expiredAt: datetime
```

### 9.4 真人下注

```yaml
POST /api/casino/bet
Headers:
  X-Idempotent-Key: string  # 幂等键
Request:
  sessionNo: string
  roundNo: string          # 当前局号
  betAreas:
    - area: string         # BANKER/PLAYER/TIE/DRAGON/TIGER...
      amount: decimal
Response:
  orderNo: string
  totalStake: decimal
  roundNo: string
  status: string
```

### 9.5 下注订单详情

```yaml
GET /api/casino/order/detail?orderNo=CB20260607001
Response:
  orderNo: string
  gameType: string
  roundNo: string
  betAreas: array
  totalStake: decimal
  winAmount: decimal
  settleResult: string     # WIN/LOSE/PUSH/TIE
  status: int
  settledAt: datetime
```

---

## 10. 真人娱乐场回调 — third/casino（厂商调用，无JWT）

| # | 方法 | 路径 | 说明 | 安全 |
|---|------|------|------|------|
| 10.1 | POST | `/third/casino/callback` | 局结果回调 | IP白名单+验签 |

```yaml
POST /third/casino/callback
Headers:
  X-Signature: string
  X-Timestamp: string
Request:
  callbackId: string       # 幂等ID
  providerCode: string
  roundNo: string
  providerRoundId: string
  tableCode: string
  gameType: string
  gameResult: object       # {"winner":"BANKER","playerCards":[...],"bankerCards":[...]}
  bets:
    - orderNo: string
      userId: long
      betAreas: array
      totalStake: decimal
  settledAt: datetime
Response:
  code: "SUCCESS"
```

---

## 11. 老虎机 — slot

| # | 方法 | 路径 | 说明 | 权限 |
|---|------|------|------|------|
| 11.1 | GET | `/api/slot/game/list` | 游戏列表 | USER |
| 11.2 | POST | `/api/slot/session/create` | 创建游戏 Session | USER |
| 11.3 | POST | `/api/slot/spin` | 执行 Spin | USER |
| 11.4 | GET | `/api/slot/history` | Spin 历史记录 | USER |
| 11.5 | GET | `/api/slot/jackpot` | 奖池信息 | USER |

### 11.1 游戏列表

```yaml
GET /api/slot/game/list?providerCode=PG_SOFT&gameType=SLOTS&page=1&size=20
Response:
  total: long
  records:
    - gameId: long
      gameCode: string
      gameName: string
      providerCode: string   # PG_SOFT/PRAGMATIC/JDB/CQ9
      providerName: string
      gameType: string       # SLOTS/FRUIT
      rtp: decimal
      minBet: decimal
      maxBet: decimal
      hasJackpot: bool
      hasFreeSpin: bool
      jackpotPool: decimal
      thumbnailUrl: string
```

### 11.2 创建游戏 Session

```yaml
POST /api/slot/session/create
Request:
  gameId: long
Response:
  sessionNo: string
  gameUrl: string          # 游戏加载地址
  providerSessionToken: string
  freeSpinRemaining: int
  expiredAt: datetime
```

### 11.3 执行 Spin

```yaml
POST /api/slot/spin
Headers:
  X-Idempotent-Key: string
Request:
  sessionNo: string
  betAmount: decimal       # 免费旋转时忽略
Response:
  spinNo: string
  betAmount: decimal
  winAmount: decimal
  isFreeSpin: bool
  freeSpinRemaining: int
  resultSymbols: array     # 转轴结果
  jackpotWin: object       # null 或 {"type":"GRAND","amount":50000}
  balance: decimal         # 当前余额
```

### 11.4 Spin 历史

```yaml
GET /api/slot/history?gameId=&page=1&size=20
Response:
  total: long
  records:
    - spinNo: string
      gameName: string
      betAmount: decimal
      winAmount: decimal
      isFreeSpin: bool
      createdAt: datetime
```

---

## 12. 老虎机回调 — third/slot（厂商调用，无JWT）

| # | 方法 | 路径 | 说明 | 安全 |
|---|------|------|------|------|
| 12.1 | POST | `/third/slot/callback` | Spin 结果确认回调 | IP白名单+验签 |

```yaml
POST /third/slot/callback
Headers:
  X-Signature: string
Request:
  transactionId: string    # 幂等键
  providerCode: string
  sessionNo: string
  spinNo: string
  betAmount: decimal
  winAmount: decimal
  isFreeSpin: bool
  resultSymbols: array
  jackpotAmount: decimal   # 0 表示无奖池
  status: string           # COMPLETED/FAILED
Response:
  code: "SUCCESS"
```

---

## 13. 彩票模块 — lottery

| # | 方法 | 路径 | 说明 | 权限 |
|---|------|------|------|------|
| 13.1 | GET | `/api/v1/lottery/types` | 彩种列表 | USER |
| 13.2 | GET | `/api/v1/lottery/periods` | 当前期号 | USER |
| 13.3 | POST | `/api/v1/lottery/orders` | 彩票下单 | USER |
| 13.4 | POST | `/api/v1/lottery/chase` | 追号下单 | USER |
| 13.5 | GET | `/api/v1/lottery/orders` | 购彩记录 | USER |
| 13.6 | GET | `/api/v1/lottery/results` | 开奖结果 | USER |
| 13.7 | GET | `/api/v1/lottery/orders/{orderNo}` | 订单详情 | USER |

### 13.3 彩票下单

```yaml
POST /api/v1/lottery/orders
Request:
  lotteryType: string    # SSQ/DLT/SSC
  period: string
  betNumbers: string
  betCount: int
  multiple: int
Response:
  orderNo: string
  amount: decimal
```

---

## 14. 代理模块 — agent

| # | 方法 | 路径 | 说明 | 权限 |
|---|------|------|------|------|
| 14.1 | GET | `/api/v1/agent/dashboard` | 代理面板数据 | AGENT |
| 14.2 | GET | `/api/v1/agent/team` | 团队成员列表 | AGENT |
| 14.3 | GET | `/api/v1/agent/team/stats` | 团队统计 | AGENT |
| 14.4 | GET | `/api/v1/agent/commission` | 佣金明细 | AGENT |
| 14.5 | GET | `/api/v1/agent/commission/summary` | 佣金汇总 | AGENT |
| 14.6 | POST | `/api/v1/agent/withdraw` | 佣金提现 | AGENT |

---

## 15. 活动模块 — activity

| # | 方法 | 路径 | 说明 | 权限 |
|---|------|------|------|------|
| 15.1 | GET | `/api/v1/activity/list` | 活动列表 | USER |
| 15.2 | GET | `/api/v1/activity/{code}` | 活动详情 | USER |
| 15.3 | POST | `/api/v1/activity/{code}/join` | 报名活动 | USER |
| 15.4 | GET | `/api/v1/activity/{code}/progress` | 活动进度 | USER |
| 15.5 | POST | `/api/v1/activity/sign-in` | 每日签到 | USER |

---

## 16. 管理后台 — admin

### 16.1 用户管理

| # | 方法 | 路径 | 说明 | 权限 |
|---|------|------|------|------|
| 12.1.1 | GET | `/api/v1/admin/users` | 用户列表 | ADMIN |
| 12.1.2 | GET | `/api/v1/admin/users/{id}` | 用户详情 | ADMIN |
| 12.1.3 | PUT | `/api/v1/admin/users/{id}/status` | 冻结/解冻用户 | ADMIN |
| 12.1.4 | POST | `/api/v1/admin/users/{id}/adjust` | 人工调账 | ADMIN |

### 16.2 提款审核

| # | 方法 | 路径 | 说明 | 权限 |
|---|------|------|------|------|
| 12.2.1 | GET | `/api/v1/admin/withdraw/pending` | 待审核提现 | OPERATOR |
| 12.2.2 | POST | `/api/v1/admin/withdraw/{id}/audit` | 审核提现 | OPERATOR |
| 12.2.3 | GET | `/api/v1/admin/withdraw` | 提现记录 | ADMIN |

### 16.3 USDT 审核

| # | 方法 | 路径 | 说明 | 权限 |
|---|------|------|------|------|
| 12.3.1 | GET | `/api/v1/admin/usdt/withdraw/pending` | 待审核USDT提现 | OPERATOR |
| 12.3.2 | POST | `/api/v1/admin/usdt/withdraw/{id}/audit` | 审核USDT提现 | OPERATOR |

### 16.4 支付管理

| # | 方法 | 路径 | 说明 | 权限 |
|---|------|------|------|------|
| 12.4.1 | GET | `/api/v1/admin/payment/channels` | 渠道列表 | ADMIN |
| 12.4.2 | POST | `/api/v1/admin/payment/channels` | 新增渠道 | ADMIN |
| 12.4.3 | PUT | `/api/v1/admin/payment/channels/{id}` | 修改渠道 | ADMIN |
| 12.4.4 | GET | `/api/v1/admin/payment/reconciliation` | 对账记录 | ADMIN |
| 12.4.5 | POST | `/api/v1/admin/payment/reconciliation/trigger` | 手动触发对账 | ADMIN |

### 16.5 赛事管理

| # | 方法 | 路径 | 说明 | 权限 |
|---|------|------|------|------|
| 12.5.1 | GET | `/api/v1/admin/matches` | 赛事管理列表 | ADMIN |
| 12.5.2 | PUT | `/api/v1/admin/matches/{id}/bet-status` | 封盘/开盘 | ADMIN |

### 16.6 真人娱乐场管理

| # | 方法 | 路径 | 说明 | 权限 |
|---|------|------|------|------|
| 16.6.1 | GET | `/api/v1/admin/casino/providers` | 厂商列表 | ADMIN |
| 16.6.2 | GET | `/api/v1/admin/casino/tables` | 桌台管理 | ADMIN |
| 16.6.3 | PUT | `/api/v1/admin/casino/tables/{id}/status` | 桌台启停 | ADMIN |
| 16.6.4 | GET | `/api/v1/admin/casino/orders` | 下注订单查询 | ADMIN |

### 16.7 老虎机管理

| # | 方法 | 路径 | 说明 | 权限 |
|---|------|------|------|------|
| 16.7.1 | GET | `/api/v1/admin/slot/providers` | 厂商列表 | ADMIN |
| 16.7.2 | GET | `/api/v1/admin/slot/games` | 游戏管理 | ADMIN |
| 16.7.3 | PUT | `/api/v1/admin/slot/games/{id}/status` | 游戏上下架 | ADMIN |
| 16.7.4 | GET | `/api/v1/admin/slot/jackpot` | 奖池监控 | ADMIN |

### 16.8 活动管理

| # | 方法 | 路径 | 说明 | 权限 |
|---|------|------|------|------|
| 12.6.1 | GET | `/api/v1/admin/activities` | 活动列表 | OPERATOR |
| 12.6.2 | POST | `/api/v1/admin/activities` | 创建活动 | OPERATOR |
| 12.6.3 | PUT | `/api/v1/admin/activities/{id}` | 修改活动 | OPERATOR |

### 16.9 代理管理

| # | 方法 | 路径 | 说明 | 权限 |
|---|------|------|------|------|
| 12.7.1 | GET | `/api/v1/admin/agents` | 代理列表 | ADMIN |
| 12.7.2 | POST | `/api/v1/admin/agents` | 创建代理 | ADMIN |
| 12.7.3 | PUT | `/api/v1/admin/agents/{id}/rate` | 调整佣金比例 | ADMIN |

### 16.10 系统

| # | 方法 | 路径 | 说明 | 权限 |
|---|------|------|------|------|
| 12.8.1 | GET | `/api/v1/admin/operation-logs` | 操作日志 | ADMIN |
| 12.8.2 | GET | `/api/v1/admin/dashboard` | 运营面板 | ADMIN |
| 12.8.3 | POST | `/api/v1/admin/kyc/{id}/audit` | KYC审核 | OPERATOR |

---

## 17. 统一错误码

| code | 说明 |
|------|------|
| 0 | 成功 |
| 1001 | 参数校验失败 |
| 1002 | 验证码错误 |
| 2001 | 未登录/Token过期 |
| 2002 | 无权限 |
| 2003 | 账号已冻结 |
| 3001 | 余额不足 |
| 3002 | 订单不存在 |
| 3003 | 订单状态异常 |
| 3004 | 重复操作（幂等） |
| 4001 | 赔率已变化 |
| 4002 | 赛事已封盘 |
| 4003 | 超过投注限额 |
| 4004 | 桌台已封盘/维护 |
| 4005 | 局号异常（跳跃/过期） |
| 4006 | 超过区域限红 |
| 4007 | Session 已过期 |
| 4008 | 游戏已下架 |
| 4009 | 免费旋转次数不足 |
| 4010 | 奖池不可用 |
| 5001 | 支付渠道异常 |
| 5004 | 游戏厂商不可用 |
| 5005 | 游戏厂商超时 |
| 5002 | 验签失败 |
| 5003 | KYC未通过 |
| 9001 | 系统繁忙 |
| 9999 | 系统内部错误 |

---

## 18. 接口安全规范

| 类型 | 规范 |
|------|------|
| 用户接口 | JWT Bearer Token |
| 回调接口 | IP白名单 + HMAC/RSA签名 + 幂等ID |
| 管理接口 | JWT + RBAC角色校验 |
| 敏感操作 | 资金密码二次验证 |
| 限流 | 100 req/min/user（投注/真人下注 30 req/min，Spin 60 req/min） |
| 幂等 | POST 创建类接口支持 `X-Idempotent-Key` 请求头 |
