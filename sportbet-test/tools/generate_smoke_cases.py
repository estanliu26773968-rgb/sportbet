#!/usr/bin/env python3
"""Generate SportBet smoke test cases JSON + CSV from implemented OpenAPI scope."""

from __future__ import annotations

import csv
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
JSON_PATH = ROOT / "docs" / "smoke_test_cases.json"
CSV_PATH = ROOT / "docs" / "smoke_test_cases.csv"

CSV_HEADERS = [
    "用例ID",
    "执行顺序",
    "模块",
    "功能点",
    "测试标题",
    "优先级",
    "前置条件",
    "请求URL",
    "页面URL",
    "测试步骤",
    "测试数据",
    "预期结果",
    "数据库校验",
]

META = {
    "title": "SportBet 冒烟测试用例（Smoke Test）",
    "version": "1.0.0",
    "type": "smoke",
    "basedOn": ["docs/01-PRD.md", "docs/openapi.json"],
    "generatedAt": "2026-06-11",
    "backendUrl": "http://localhost:8080",
    "frontendUrl": "http://localhost:5173",
    "adminUrl": "http://localhost:5174",
    "swaggerUrl": "http://localhost:8080/swagger-ui.html",
    "websocketUrl": "ws://localhost:8080/ws/odds",
    "note": "仅覆盖 openapi.json 已发布且前后端已落地的功能；不含 VIP 等级/登录历史/KYC 提交等未开发项",
}

ENV = {
    "prerequisites": [
        "MySQL(3308)、Redis、RabbitMQ 已启动；后端 sportbet-api 运行于 8080",
        "用户站 sportbet-web 运行于 5173；管理后台 sportbet-admin 运行于 5174",
        "后端 dev-data-seed 已写入 8 场赛事(matchId=50001 等)及赔率(oddsId=50001 等)",
        "可选：执行 sportbet-test/db/seeds/seed-smoke-data.sql 初始化彩票/娱乐场/老虎机种子",
        "测试账号变量：{username}=smoke_{MMDD}；{password}=Abc12345；{adminUser} 需 SQL 赋权 ADMIN",
    ],
    "adminRoleSql": "UPDATE user_profile SET role='ADMIN' WHERE username='{adminUser}';",
}

SCOPE = {
    "includedModules": [
        "认证中心", "用户中心", "钱包中心", "法币充值", "USDT充提",
        "体育赛事", "WebSocket赔率", "体育投注", "彩票中心", "娱乐场",
        "老虎机", "活动中心", "VIP流水", "代理中心", "注单中心", "后台管理", "资金链路",
    ],
    "excludedNotImplemented": [
        "VIP 等级/升级/返水/专属奖励接口（页面为 DevPanel 占位）",
        "登录历史查询接口（个人中心展示空态）",
        "KYC 提交/审核接口",
        "Refresh Token 刷新专用接口",
        "21点/轮盘桌台下注（种子数据仅百家乐 tableId=60001）",
        "图形验证码/短信验证码注册流程",
    ],
}

# (module, feature, title, priority, pre, url, page, steps, data, expected, db)
CASES: list[tuple] = [
    ("认证中心", "健康检查", "服务健康检查", "P2",
     "后端已启动", "GET /api/health", "-",
     "1. 浏览器或 curl 访问健康检查接口",
     "无", "HTTP 200；code=0；data 含 status=UP 或等价健康字段", "-"),

    ("认证中心", "用户注册", "新用户注册成功", "P0",
     "用户名 {username} 未占用", "POST /api/auth/register", "http://localhost:5173/register",
     "1. 打开注册页\n2. 填写用户名/密码/手机号\n3. 提交注册\n4. Swagger 同参数复核",
     '{"username":"{username}","password":"{password}","phone":"138{ts8}"}',
     "code=0；data.userId 非空；自动创建法币/USDT 钱包(wallet_account 新增记录)", "SELECT COUNT(*) FROM wallet_account WHERE user_id={userId}>=2"),

    ("认证中心", "用户登录", "用户登录成功", "P0",
     "SMK-002 已注册", "POST /api/auth/login", "http://localhost:5173/login",
     "1. 登录页输入账号密码\n2. 点击登录\n3. 记录 accessToken",
     '{"account":"{username}","password":"{password}"}',
     "code=0；accessToken/refreshToken 非空；进入首页；userInfo.username 一致", "-"),

    ("认证中心", "用户登录", "登录失败-密码错误", "P1",
     "账号已存在", "POST /api/auth/login", "http://localhost:5173/login",
     "1. 输入正确账号、错误密码\n2. 点击登录",
     '{"account":"{username}","password":"WrongPass9"}',
     "code=2006(PASSWORD_ERROR)；无 Token；停留登录页", "-"),

    ("认证中心", "权限控制", "未登录访问受保护页面", "P1",
     "清除 localStorage Token", "-", "http://localhost:5173/wallet",
     "1. 未登录直接访问 /wallet、/sports、/orders",
     "无", "路由守卫重定向至 /login?redirect=原路径", "-"),

    ("认证中心", "权限控制", "未登录访问受保护 API", "P1",
     "Swagger 取消 Authorize", "GET /api/user/info", "-",
     "1. 不带 Authorization 调用用户信息接口",
     "无", "code=2001(UNAUTHORIZED) 或 HTTP 401", "-"),

    ("认证中心", "权限控制", "Token 失效访问 API", "P1",
     "已清除或伪造 Token", "GET /api/user/info", "-",
     "1. Header 使用 Bearer invalid.token.value\n2. 调用受保护接口",
     "Authorization: Bearer eyJ.invalid.token",
     "code=2001 或 401；不返回用户数据", "-"),

    ("认证中心", "退出登录", "退出登录成功", "P1",
     "SMK-003 已登录", "POST /api/auth/logout", "http://localhost:5173/",
     "1. 点击退出登录\n2. 再次访问 /wallet",
     "Header: Bearer {token}",
     "logout code=0；Token 清除；受保护页跳转登录", "-"),

    ("钱包中心", "余额查询", "查询法币钱包余额", "P0",
     "已登录", "POST /api/wallet/balance", "http://localhost:5173/wallet",
     "1. 进入钱包页\n2. 查看可用/冻结/总余额\n3. API 复核",
     '{"userId":{userId},"accountType":"FIAT","currency":"CNY"}',
     "页面与 API 三项余额一致；新用户可用余额一般为 0", "wallet_account.available_balance 与 API 一致"),

    ("钱包中心", "余额查询", "查询 USDT 钱包余额", "P1",
     "已登录", "POST /api/wallet/balance", "http://localhost:5173/wallet",
     "1. 钱包页切换 USDT 账户\n2. API 查询 USDT",
     '{"userId":{userId},"accountType":"USDT","currency":"USDT","chainType":"TRC20"}',
     "返回 USDT 账户余额字段；页面展示与 API 一致", "-"),

    ("法币充值", "支付渠道", "查询可用支付渠道", "P1",
     "已登录", "GET /api/payment/channel/list", "http://localhost:5173/wallet",
     "1. 钱包页打开充值弹窗\n2. 查看渠道列表",
     "无", "code=0；data 至少 1 条渠道(如 ALIPAY)；含 minAmount/maxAmount", "-"),

    ("法币充值", "创建订单", "创建法币充值订单", "P0",
     "已登录；已知渠道编码", "POST /api/payment/recharge", "http://localhost:5173/wallet",
     "1. 选择渠道 ALIPAY\n2. 输入金额 100\n3. 提交充值",
     '{"channelCode":"ALIPAY","amount":100,"idempotentKey":"RCH_{ts}"}',
     "code=0；orderNo 非空；payUrl 指向 /pay/mock；recharge_order 新增 PENDING 记录",
     "recharge_order.status=0；amount=100"),

    ("法币充值", "MockPay", "MockPay 模拟支付成功", "P0",
     "SMK-012 已创建充值单", "POST /third/payment/callback", "http://localhost:5173/pay/mock?orderNo={orderNo}",
     "1. 打开 payUrl 模拟收银台\n2. 点击【支付成功】\n3. 查询订单与余额",
     "回调由前端 MockPay 触发(真实验签)；订单号 {orderNo}",
     "recharge_order.status=SUCCESS；wallet_account 可用余额 +100；wallet_ledger 新增 RECHARGE",
     "recharge_order.ledger_id 非空；ledger.biz_type=RECHARGE"),

    ("法币充值", "MockPay", "MockPay 模拟支付失败", "P1",
     "新建一笔充值单", "POST /third/payment/callback", "http://localhost:5173/pay/mock",
     "1. 创建充值单\n2. 模拟收银台点击【支付失败】",
     "status=FAIL 回调", "订单保持失败/未入账；余额不变；无 RECHARGE 账变", "-"),

    ("法币充值", "订单查询", "查询充值订单详情", "P1",
     "已有充值单", "GET /api/payment/order/{orderNo}", "http://localhost:5173/wallet",
     "1. 钱包充值记录或 Swagger 查询",
     "orderNo={orderNo}", "返回金额、状态、paidAt；与 DB recharge_order 一致", "-"),

    ("钱包中心", "余额刷新", "充值后余额刷新", "P0",
     "SMK-013 支付成功", "POST /api/wallet/balance", "http://localhost:5173/wallet",
     "1. 记录充值前余额 B0\n2. 支付成功后点击刷新\n3. 对比账变",
     "accountType=FIAT", "可用余额=B0+100；总余额同步增加", "SUM(ledger.amount WHERE biz_type=RECHARGE)=100"),

    ("钱包中心", "账变流水", "查询账变流水-充值", "P0",
     "已完成法币充值", "GET /api/wallet/ledger", "http://localhost:5173/wallet",
     "1. 钱包页查看流水\n2. 筛选 RECHARGE",
     "query.userId={userId}&query.bizType=RECHARGE&query.page=1&query.size=10",
     "records 含 RECHARGE；amount=100；bizOrderNo=充值单号", "wallet_ledger 与页面条数一致"),

    ("USDT充值", "充值地址", "获取 USDT 充值地址", "P1",
     "已登录", "GET /api/crypto/address?chainType=TRC20", "http://localhost:5173/wallet",
     "1. 钱包 USDT 页获取地址\n2. API 复核",
     "chainType=TRC20", "code=0；address 非空；requiredConfirmations>0", "-"),

    ("USDT充值", "模拟充值", "USDT 模拟链上充值到账(dev)", "P0",
     "已登录；非 prod 环境", "POST /api/crypto/mock/recharge", "http://localhost:5173/wallet",
     "1. 调用 dev 模拟充值接口\n2. 查充值记录与 USDT 余额",
     '{"chainType":"TRC20","amount":50,"txHash":"TX_{ts}"}',
     "usdt_recharge 新增 SUCCESS；USDT 可用余额 +50；ledger.biz_type=USDT_RECHARGE",
     "crypto_recharge/usdt_recharge + wallet_ledger 一致"),

    ("USDT充值", "充值记录", "查询 USDT 充值历史", "P1",
     "SMK-019 已模拟充值", "GET /api/crypto/recharge/history", "http://localhost:5173/wallet",
     "1. 钱包 USDT 充值记录 Tab\n2. API 分页查询",
     "query.pageNum=1&query.pageSize=10", "records 含刚模拟的充值；statusDesc=成功/已确认", "-"),

    ("USDT提款", "提现申请", "USDT 提现申请与余额冻结", "P0",
     "USDT 可用余额≥20", "POST /api/crypto/withdraw", "http://localhost:5173/wallet",
     "1. 提交 USDT 提现 20 到测试地址\n2. 查余额与流水",
     '{"chainType":"TRC20","toAddress":"TXyzMockAddress123456789","amount":20,"idempotentKey":"WD_{ts}"}',
     "withdrawNo 非空；USDT 可用余额减少、冻结余额增加；crypto_withdraw 待审核",
     "wallet_account.frozen_balance 增加；ledger 有 USDT_WITHDRAW/FREEZE 类记录"),

    ("USDT提款", "提现记录", "查询 USDT 提现历史", "P1",
     "SMK-021 已申请", "GET /api/crypto/withdraw/history", "http://localhost:5173/wallet",
     "1. 钱包提现记录查看",
     "query.pageNum=1&query.pageSize=10", "records 含 withdrawNo；amount/fee 与申请一致", "-"),

    ("体育赛事", "赛事列表", "查询赛事列表", "P0",
     "已登录；dev seed 已写入", "GET /api/sportsbook/match/list", "http://localhost:5173/sports",
     "1. 打开体育页\n2. 查看左侧赛事列表\n3. API 复核",
     "query.pageNum=1&query.pageSize=20", "total>=8；records 含 matchId=50001 曼联vs利物浦", "match_info COUNT>=8"),

    ("体育赛事", "赛事详情", "查询赛事详情", "P1",
     "赛事 50001 存在", "GET /api/sportsbook/match/detail/50001", "http://localhost:5173/sports",
     "1. 点击赛事卡片\n2. API 查询详情",
     "matchId=50001", "返回主客队、联赛、matchStatus=NOT_STARTED、betStatus=OPEN", "-"),

    ("体育赛事", "赔率展示", "查询赛事赔率列表", "P0",
     "matchId=50001", "GET /api/sportsbook/odds/50001", "http://localhost:5173/sports",
     "1. 选中赛事查看盘口\n2. 至少 3 个 1X2 选项",
     "matchId=50001", "data 含 oddsId=50001(HOME)/50002(DRAW)/50003(AWAY)；odds>1；version=1",
     "odds_info WHERE match_id=50001 COUNT>=3"),

    ("WebSocket赔率", "连接建立", "WebSocket 赔率连接成功", "P0",
     "已登录；后端运行", "WS /ws/odds", "http://localhost:5173/sports",
     "1. 打开体育页(自动连 WS)\n2. DevTools→Network→WS 观察",
     "ws://localhost:8080/ws/odds?token={token}", "连接状态 Open；收到全量 ODDS_UPDATE/MATCH 快照", "-"),

    ("WebSocket赔率", "实时刷新", "WebSocket 赔率实时推送", "P1",
     "WS 已连接", "WS /ws/odds", "http://localhost:5173/sports",
     "1. 保持体育页 5~10 秒\n2. 观察盘口闪烁/变化",
     "无", "收到 type=ODDS_UPDATE 消息；oddsId/version 变化；前端展示趋势箭头", "-"),

    ("体育投注", "赛前下注", "体育单关赛前下注", "P0",
     "法币可用余额≥10；赛事未开始", "POST /api/sportsbook/bet", "http://localhost:5173/sports",
     "1. 选中 oddsId=50001\n2. 投注 10 元\n3. 确认下注",
     '{"betType":"PRE_MATCH","totalStake":10,"selections":[{"oddsId":50001,"oddsValue":2.15,"oddsVersion":1}],"idempotentKey":"SB_{ts}"}',
     "orderNo 以 BO 开头；status=FROZEN；potentialWin=10*2.15",
     "bet_order 新增；bet_detail.odds_id=50001；wallet 冻结/扣款账变"),

    ("体育投注", "余额扣减", "体育下注后余额冻结/扣减", "P0",
     "SMK-028 下注成功", "POST /api/wallet/balance", "http://localhost:5173/wallet",
     "1. 对比下注前后可用余额\n2. 查账变 SPORT_BET",
     "accountType=FIAT", "可用余额减少 10 或冻结增加；ledger 有 SPORT_BET 记录",
     "wallet_ledger.biz_order_no=bet_order.order_no"),

    ("体育投注", "注单查询", "体育注单列表", "P0",
     "已有体育注单", "GET /api/sportsbook/order/list", "http://localhost:5173/orders",
     "1. 注单中心→体育 Tab\n2. API 查询",
     "query.pageNum=1&query.pageSize=10", "records 含刚下注 orderNo；totalStake=10", "-"),

    ("体育投注", "注单详情", "体育注单详情", "P1",
     "已知 orderNo", "GET /api/sportsbook/order/detail/{orderNo}", "http://localhost:5173/orders",
     "1. 点击注单详情",
     "orderNo={sportOrderNo}", "details 含 matchId/oddsId/selection；与 bet_detail 一致", "-"),

    ("彩票中心", "当前期号", "查询双色球当前销售期", "P0",
     "seed-lottery 已执行或 init 彩票期号", "GET /api/lottery/issue/current?lotteryType=SSQ", "http://localhost:5173/lottery",
     "1. 打开彩票中心\n2. 查看当前期号",
     "lotteryType=SSQ", "issueNo 非空(如 2026001)；status=销售中；saleEnd 在未来", "lottery_issue.status=0"),

    ("彩票中心", "双色球选号", "页面选号区展示与校验", "P1",
     "彩票页可访问", "-", "http://localhost:5173/lottery",
     "1. 选择 6 红 + 1 蓝\n2. 确认注数/金额计算",
     "betNumbers=01,05,12,18,25,33|08", "页面显示 1 注；金额=单价*倍数", "-"),

    ("彩票中心", "普通投注", "双色球普通投注", "P0",
     "余额≥2；当前期可售", "POST /api/lottery/bet", "http://localhost:5173/lottery",
     "1. 选号后提交投注\n2. 查余额与注单",
     '{"lotteryType":"SSQ","issueNo":"{issueNo}","betNumbers":"01,05,12,18,25,33|08","betCount":1,"multiple":1,"idempotentKey":"LT_{ts}"}',
     "orderNo 非空；lottery_order 新增；余额减少；ledger LOTTERY_BET",
     "lottery_order.amount=2；wallet_ledger.biz_type=LOTTERY_BET"),

    ("彩票中心", "追号投注", "双色球追号投注", "P1",
     "余额≥追号总额", "POST /api/lottery/chase", "http://localhost:5173/lottery",
     "1. 开启追号 3 期\n2. 提交",
     '{"lotteryType":"SSQ","issueNo":"{issueNo}","betNumbers":"01,05,12,18,25,33|08","betCount":1,"multiple":1,"chasePeriods":3,"stopOnWin":true,"idempotentKey":"CH_{ts}"}',
     "chaseNo 非空；remainingPeriods=2；首期 lottery_order 已生成", "lottery_chase 表新增记录"),

    ("彩票中心", "取消追号", "取消追号计划", "P1",
     "SMK-035 追号成功且未全部执行", "POST /api/lottery/chase/cancel", "http://localhost:5173/orders",
     "1. 注单中心彩票 Tab 取消追号\n2. API 取消",
     '{"chaseNo":"{chaseNo}"}', "code=0；追号状态变为已取消；剩余期不再下单", "-"),

    ("彩票中心", "彩票注单", "彩票注单列表与详情", "P1",
     "已有彩票注单", "GET /api/lottery/order/list", "http://localhost:5173/orders",
     "1. 注单中心→彩票 Tab\n2. 查看详情",
     "query.pageNum=1&query.pageSize=10", "records 含 SSQ 订单；详情 betNumbers 与下单一致", "-"),

    ("娱乐场", "桌台列表", "真人桌台列表", "P0",
     "seed-casino 已初始化", "GET /api/casino/table/list", "http://localhost:5173/casino/live",
     "1. 打开真人娱乐场\n2. 查看桌台卡片",
     "无", "含 tableId=60001 百家乐A桌；gameType=BACCARAT；status=开放", "-"),

    ("娱乐场", "创建Session", "进入桌台创建会话", "P0",
     "tableId=60001 可用", "GET /api/casino/session/60001", "http://localhost:5173/casino/baccarat",
     "1. 进入百家乐专区\n2. 点击进桌",
     "tableId=60001", "sessionId/sessionNo 非空；currentRoundNo 非空", "-"),

    ("娱乐场", "百家乐专区", "百家乐专区桌台展示", "P1",
     "已登录", "GET /api/casino/table/list", "http://localhost:5173/casino/baccarat",
     "1. 打开 /casino/baccarat\n2. 仅展示 BACCARAT 类型",
     "前端 filter gameType=BACCARAT", "页面至少 1 张百家乐桌；无路单报错", "-"),

    ("娱乐场", "21点专区", "21点专区页面空态/列表", "P2",
     "已登录", "GET /api/casino/table/list", "http://localhost:5173/casino/blackjack",
     "1. 打开 /casino/blackjack",
     "filter BLACKJACK", "页面正常渲染；无桌台时展示空态(当前种子无21点桌)", "-"),

    ("娱乐场", "轮盘专区", "轮盘专区页面空态/列表", "P2",
     "已登录", "GET /api/casino/table/list", "http://localhost:5173/casino/roulette",
     "1. 打开 /casino/roulette",
     "filter ROULETTE", "页面正常渲染；无桌台时展示空态(当前种子无轮盘桌)", "-"),

    ("娱乐场", "真人下注", "百家乐多区域下注", "P0",
     "有余额；session 有效", "POST /api/casino/bet", "http://localhost:5173/casino/baccarat",
     "1. 进桌后庄/闲各下 10\n2. 提交",
     '{"tableId":60001,"sessionId":{casinoSessionId},"betAreas":[{"area":"BANKER","amount":10},{"area":"PLAYER","amount":10}],"idempotentKey":"CB_{ts}"}',
     "orderNo 非空；totalStake=20；余额减少/冻结；casino_order 新增",
     "casino_order + wallet_ledger(CASINO_BET) 一致"),

    ("娱乐场", "娱乐场注单", "娱乐场注单列表", "P1",
     "已有真人注单", "GET /api/casino/order/list", "http://localhost:5173/orders",
     "1. 注单中心→娱乐场 Tab",
     "query.pageNum=1&query.pageSize=10", "records 含刚下注 orderNo；betAreas 展示正确", "-"),

    ("老虎机", "游戏列表", "老虎机游戏列表", "P0",
     "seed-slot 已初始化", "GET /api/slot/game/list", "http://localhost:5173/casino/slots",
     "1. 打开老虎机页\n2. 查看游戏卡片",
     "无", "data 含 gameId=70001；minBet/maxBet 合理", "-"),

    ("老虎机", "进入游戏", "创建老虎机 Session", "P0",
     "gameId=70001", "POST /api/slot/session/create", "http://localhost:5173/casino/slots",
     "1. 点击游戏进入\n2. 记录 sessionId",
     '{"gameId":70001}', "sessionId 非空；expiredAt 在未来", "-"),

    ("老虎机", "Spin", "老虎机 Spin 扣款与派彩", "P0",
     "session 有效；余额≥minBet", "POST /api/slot/spin", "http://localhost:5173/casino/slots",
     "1. 设置投注额 spin\n2. 执行 Spin",
     '{"sessionId":{slotSessionId},"betAmount":10,"idempotentKey":"SP_{ts}"}',
     "spinNo 非空；余额变化=派彩-投注；slot_spin 记录新增；ledger SLOT_SPIN/SLOT_REWARD",
     "slot_spin.bet_amount=10；wallet_ledger 与余额变化一致"),

    ("老虎机", "Spin历史", "查询 Spin 历史", "P1",
     "SMK-046 已 Spin", "GET /api/slot/history", "http://localhost:5173/casino/slots",
     "1. 游戏内/历史记录查看",
     "query.pageNum=1&query.pageSize=10", "records 含 spinNo；betAmount/winAmount 正确", "-"),

    ("活动中心", "活动列表", "查询活动列表", "P1",
     "已登录；活动 seed/init 存在", "GET /api/activity/list", "http://localhost:5173/promotions",
     "1. 打开促销活动页",
     "无", "code=0；data 为数组；含 activityCode/activityName/status", "-"),

    ("活动中心", "活动报名", "活动报名", "P1",
     "存在可报名活动", "POST /api/activity/signup", "http://localhost:5173/promotions",
     "1. 选择活动点击报名",
     '{"activityCode":"{activityCode}"}', "recordNo 非空；joined=true 或提示已报名", "-"),

    ("活动中心", "每日签到", "每日签到", "P1",
     "已登录；当日未签到", "POST /api/activity/checkin", "http://localhost:5173/promotions",
     "1. 点击签到",
     "无", "streakDay>=1；可能产生 rewardNo/奖励金额", "-"),

    ("活动中心", "奖励领取", "领取活动奖励", "P2",
     "存在可领取奖励", "POST /api/activity/reward/claim", "http://localhost:5173/promotions",
     "1. 对达标活动点击领取",
     '{"activityCode":"{activityCode}"}', "rewardAmount>0；wallet 入账；activity_reward 状态更新", "-"),

    ("活动中心", "领取记录", "奖励历史查询", "P1",
     "已有签到/活动记录", "GET /api/activity/reward/history", "http://localhost:5173/promotions",
     "1. 查看奖励记录 Tab",
     "query.pageNum=1&query.pageSize=10", "records 含 activityName/rewardAmount/status", "-"),

    ("VIP中心", "流水统计", "VIP 页投注流水展示(已实现部分)", "P2",
     "已登录；有投注行为更佳", "GET /api/activity/turnover", "http://localhost:5173/vip",
     "1. 打开 VIP 俱乐部\n2. 查看累计/今日流水",
     "query 可为空", "totalTurnover/todayTurnover 数值与 API 一致；VIP 等级区为占位不报错", "-"),

    ("代理中心", "代理信息", "查询代理信息(代理账号)", "P1",
     "测试账号已绑定代理或本身为代理", "GET /api/agent/info", "http://localhost:5173/agent",
     "1. 打开代理收益页",
     "无", "agentCode/inviteCode 非空(代理用户)；普通用户返回合理提示或空", "-"),

    ("代理中心", "团队列表", "查询下级团队", "P1",
     "代理账号；有下级更佳", "GET /api/agent/team", "http://localhost:5173/agent",
     "1. 查看团队列表",
     "无", "返回 TeamMember 数组；含 userId/username/level", "-"),

    ("代理中心", "佣金列表", "查询佣金记录", "P1",
     "代理账号", "GET /api/agent/commission", "http://localhost:5173/agent",
     "1. 查看佣金明细",
     "query.pageNum=1&query.pageSize=10", "分页 records；commissionAmount/rate 字段完整", "-"),

    ("代理中心", "统计数据", "代理报表统计", "P1",
     "代理账号", "GET /api/agent/report", "http://localhost:5173/agent",
     "1. 查看报表卡片",
     "无", "todayBetAmount/totalBetAmount/totalCommissionAmount 字段存在", "-"),

    ("个人中心", "用户信息", "获取用户基本信息", "P1",
     "已登录", "GET /api/user/info", "http://localhost:5173/profile",
     "1. 打开个人中心",
     "无", "userId/username/role 与登录一致", "-"),

    ("个人中心", "修改资料", "修改个人资料", "P1",
     "已登录", "PUT /api/user/profile", "http://localhost:5173/profile",
     "1. 修改昵称\n2. 保存",
     '{"nickname":"SmokeTester","gender":1}', "code=0；GET profile 昵称已更新", "-"),

    ("个人中心", "修改密码", "修改登录密码", "P1",
     "已登录", "PUT /api/user/password", "http://localhost:5173/profile",
     "1. 安全中心修改密码\n2. 用新密码重新登录",
     '{"oldPassword":"{password}","newPassword":"Abc12346"}', "code=0；旧密码失效；新密码可登录", "-"),

    ("个人中心", "安全设置", "安全中心信息展示", "P2",
     "已登录", "GET /api/user/profile", "http://localhost:5173/profile",
     "1. 查看安全中心手机/邮箱/KYC 标签",
     "无", "展示绑定状态与 kycStatus；登录历史区显示未开放空态", "-"),

    ("注单中心", "聚合注单", "注单中心三 Tab 展示", "P1",
     "已完成体育/彩票/娱乐场下注", "-", "http://localhost:5173/orders",
     "1. 切换体育/娱乐场/彩票 Tab\n2. 各打开一条详情",
     "无", "三 Tab 均能从真实 API 拉取数据；详情弹窗字段完整", "-"),

    ("后台管理", "管理员登录", "后台管理员登录", "P0",
     "{adminUser} 已 UPDATE role=ADMIN", "POST /api/auth/login", "http://localhost:5174/login",
     "1. 打开管理后台登录\n2. 使用管理员账号登录",
     '{"account":"{adminUser}","password":"{password}"}', "进入 /dashboard；非 ADMIN 账号提示无权限", "-"),

    ("后台管理", "会员管理", "后台会员列表查询", "P0",
     "管理员已登录", "GET /api/admin/user/list", "http://localhost:5174/member",
     "1. 进入会员管理\n2. 搜索 smoke 用户",
     "query.pageNum=1&query.pageSize=20&query.username=smoke", "records 含测试用户；userId/username/status 正确", "-"),

    ("后台管理", "充值管理", "后台充值订单列表", "P0",
     "已有充值订单", "GET /api/admin/payment/recharge", "http://localhost:5174/recharge",
     "1. 进入充值管理",
     "query.pageNum=1&query.pageSize=20", "列表含 SMK-013 充值单；金额/状态与 recharge_order 一致", "-"),

    ("后台管理", "提款管理", "后台 USDT 提现列表", "P0",
     "已有 USDT 提现申请", "GET /api/admin/crypto/withdraw", "http://localhost:5174/withdraw",
     "1. 进入提款管理",
     "query.pageNum=1&query.pageSize=20", "列表含 withdrawNo；status 与 crypto_withdraw 一致", "-"),

    ("后台管理", "注单管理", "后台体育注单查询", "P0",
     "已有体育注单", "GET /api/admin/sportsbook/order", "http://localhost:5174/sports/bet",
     "1. 进入体育投注管理",
     "query.pageNum=1&query.pageSize=20", "records 含 sportOrderNo；userId/amount 正确", "-"),

    ("后台管理", "代理管理", "后台代理列表", "P1",
     "管理员已登录；agent seed 存在", "GET /api/admin/agent/list", "http://localhost:5174/agent",
     "1. 进入代理管理",
     "query.pageNum=1&query.pageSize=20", "返回 agentCode/agentLevel/teamCount", "-"),

    ("后台管理", "系统配置", "系统配置读取与保存", "P1",
     "管理员已登录", "GET/POST /api/admin/system/config", "http://localhost:5174/system/config",
     "1. 打开系统配置\n2. 读取 ODDS 配置\n3. 保存合法修改",
     "configKey=ODDS；configJson 合法", "get 返回 configValue；save success=true；operation_log 可审计", "-"),

    ("资金链路", "全链路一致性", "充值→余额→账变三方一致", "P0",
     "SMK-013 充值成功", "多接口 + DB", "http://localhost:5173/wallet",
     "1. 查 wallet_account\n2. 查 wallet_ledger RECHARGE\n3. 查 recharge_order",
     "userId={userId}; orderNo={orderNo}",
     "recharge_order.actual_amount = ledger.amount = 余额增量；ledger_id 关联正确",
     "三表:userId+orderNo 交叉校验 PASS"),

    ("资金链路", "体育下注一致性", "体育注单与账变一致", "P0",
     "SMK-028 下注成功", "DB 校验", "-",
     "1. bet_order.total_stake=10\n2. wallet_ledger.biz_order_no=orderNo\n3. 余额变化匹配",
     "orderNo={sportOrderNo}",
     "bet_order、bet_detail、wallet_ledger、wallet_account 四方一致",
     "SUM ledger OUT/FREEZE = total_stake"),

    ("资金链路", "彩票下注一致性", "彩票注单与账变一致", "P0",
     "SMK-034 下注成功", "DB 校验", "-",
     "1. lottery_order.amount 与 ledger LOTTERY_BET 一致",
     "orderNo={lotteryOrderNo}", "lottery_order.user_id={userId}；ledger.biz_order_no 对应", "-"),

    ("资金链路", "老虎机Spin一致性", "Spin 记录与账变一致", "P0",
     "SMK-046 Spin 成功", "DB 校验", "-",
     "1. slot_spin.bet_amount/win_amount\n2. ledger SLOT_SPIN/SLOT_REWARD",
     "spinNo={spinNo}", "净余额变化 = win_amount - bet_amount；spin 与 ledger 同 biz_order_no", "-"),
]


def build_cases() -> list[dict]:
    items = []
    for i, row in enumerate(CASES, start=1):
        module, feature, title, priority, pre, url, page, steps, data, expected, db = row
        items.append({
            "id": f"SMK-{i:03d}",
            "executionOrder": i,
            "module": module,
            "feature": feature,
            "title": title,
            "priority": priority,
            "preconditions": pre,
            "requestUrl": url,
            "pageUrl": page if page != "-" else "",
            "steps": steps,
            "testData": data,
            "expectedResults": expected,
            "dbVerify": db if db != "-" else "",
        })
    return items


def main() -> None:
    cases = build_cases()
    p0 = sum(1 for c in cases if c["priority"] == "P0")
    p1 = sum(1 for c in cases if c["priority"] == "P1")
    p2 = sum(1 for c in cases if c["priority"] == "P2")
    payload = {
        "meta": META,
        "environment": ENV,
        "scope": SCOPE,
        "prioritySummary": {"P0": p0, "P1": p1, "P2": p2, "total": len(cases)},
        "columns": {
            "id": "用例ID",
            "executionOrder": "执行顺序",
            "module": "模块",
            "feature": "功能点",
            "title": "测试标题",
            "priority": "优先级",
            "preconditions": "前置条件",
            "requestUrl": "请求URL",
            "pageUrl": "页面URL",
            "steps": "测试步骤",
            "testData": "测试数据",
            "expectedResults": "预期结果",
            "dbVerify": "数据库校验",
        },
        "testCases": cases,
    }
    JSON_PATH.write_text(json.dumps(payload, ensure_ascii=False, indent=2), encoding="utf-8")

    with CSV_PATH.open("w", encoding="utf-8-sig", newline="") as f:
        writer = csv.writer(f)
        writer.writerow(CSV_HEADERS)
        for c in cases:
            writer.writerow([
                c["id"], c["executionOrder"], c["module"], c["feature"], c["title"],
                c["priority"], c["preconditions"], c["requestUrl"], c["pageUrl"],
                c["steps"], c["testData"], c["expectedResults"], c["dbVerify"],
            ])

    print(f"Generated {len(cases)} cases -> {JSON_PATH.name}, {CSV_PATH.name}")
    print(f"P0={p0} P1={p1} P2={p2}")


if __name__ == "__main__":
    main()
