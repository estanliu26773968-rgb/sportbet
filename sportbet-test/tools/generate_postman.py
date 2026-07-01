#!/usr/bin/env python3
"""Generate SportBet Postman Collection v2.1 and environments."""
import json
import os

OUT_DIR = os.path.dirname(os.path.abspath(__file__))

COLLECTION_TESTS = [
    "pm.test('HTTP status is 200', function () {",
    "    pm.response.to.have.status(200);",
    "});",
    "",
    "pm.test('Response time < 3000ms', function () {",
    "    pm.expect(pm.response.responseTime).to.be.below(3000);",
    "});",
    "",
    "pm.test('Business code is success', function () {",
    "    const ct = pm.response.headers.get('Content-Type') || '';",
    "    if (!ct.includes('json')) { return; }",
    "    const json = pm.response.json();",
    "    const code = json.code;",
    "    const msg = (json.message || json.msg || '').toLowerCase();",
    "    if (typeof code === 'number') {",
    "        pm.expect(code === 0 || code === 200).to.be.true;",
    "    } else if (typeof code === 'string') {",
    "        pm.expect(code.toUpperCase()).to.eql('SUCCESS');",
    "    }",
    "    if (msg) { pm.expect(msg).to.eql('success'); }",
    "});",
]

COLLECTION_PREREQUEST = [
    "pm.collectionVariables.set('runTimestamp', String(Date.now()));",
]

def script(lines):
    return {"type": "text/javascript", "exec": lines}

def bearer_auth():
    return {
        "type": "bearer",
        "bearer": [{"key": "token", "value": "{{token}}", "type": "string"}],
    }

def no_auth():
    return {"type": "noauth"}

def req(name, method, path, body=None, raw_body=None, tests=None, prerequest=None, auth="inherit", desc=""):
    item = {
        "name": name,
        "request": {
            "method": method,
            "header": [],
            "url": "{{baseUrl}}" + path,
            "description": desc,
        },
    }
    if body is not None or raw_body is not None:
        item["request"]["header"].append({"key": "Content-Type", "value": "application/json"})
    if raw_body is not None:
        item["request"]["body"] = {"mode": "raw", "raw": raw_body}
    elif body is not None:
        item["request"]["body"] = {"mode": "raw", "raw": json.dumps(body, ensure_ascii=False, indent=2)}
    if auth == "none":
        item["request"]["auth"] = no_auth()
    if tests:
        item["event"] = [{"listen": "test", "script": script(tests)}]
    if prerequest:
        ev = item.get("event", [])
        ev.insert(0, {"listen": "prerequest", "script": script(prerequest)})
        item["event"] = ev
    return item

def folder(name, items, desc=""):
    return {"name": name, "description": desc, "item": items}

# --- Request definitions ---

def auth_folder():
    return folder("Auth", [
        req("注册", "POST", "/api/auth/register", {
            "username": "{{username}}",
            "password": "{{password}}",
            "phone": "13800138000"
        }, tests=[
            "const json = pm.response.json();",
            "if (json.data && json.data.userId) {",
            "    pm.environment.set('userId', String(json.data.userId));",
            "}",
            "if (json.data && json.data.username) {",
            "    pm.environment.set('username', json.data.username);",
            "}",
        ], prerequest=[
            "const ts = pm.collectionVariables.get('runTimestamp') || String(Date.now());",
            "pm.environment.set('username', 'pm_' + ts);",
            "pm.environment.set('password', 'Abc12345');",
        ], auth="none", desc="用户注册"),
        req("登录", "POST", "/api/auth/login", {
            "account": "{{username}}",
            "password": "{{password}}"
        }, tests=[
            "const json = pm.response.json();",
            "if (json.data) {",
            "    if (json.data.accessToken) pm.environment.set('token', json.data.accessToken);",
            "    if (json.data.userInfo && json.data.userInfo.userId) {",
            "        pm.environment.set('userId', String(json.data.userInfo.userId));",
            "    }",
            "}",
        ], auth="none", desc="用户登录，自动提取 token / userId"),
        req("登出", "POST", "/api/auth/logout", None, desc="退出登录"),
        req("查询用户信息", "GET", "/api/user/info", desc="GET /api/user/info"),
    ])

def wallet_folder():
    freeze_raw = """{
  "idempotentKey": "PM_FREEZE_{{runTimestamp}}",
  "userId": {{userId}},
  "accountType": "FIAT",
  "currency": "CNY",
  "bizType": "SPORT_BET",
  "bizOrderNo": "PM_FREEZE_ORDER_{{runTimestamp}}",
  "amount": 50.0000,
  "remark": "Postman冻结测试"
}"""
    unfreeze_raw = freeze_raw.replace("PM_FREEZE_", "PM_UNFREEZE_")
    return folder("Wallet", [
        req("查询余额", "POST", "/api/wallet/balance", raw_body="""{
  "userId": {{userId}},
  "accountType": "FIAT",
  "currency": "CNY"
}""", tests=[
            "const json = pm.response.json();",
            "if (json.data && json.data.accountId) {",
            "    pm.environment.set('walletId', String(json.data.accountId));",
            "}",
        ], desc="查询法币钱包余额"),
        req("查询账变", "GET", "/api/wallet/ledger?userId={{userId}}&page=1&size=20", desc="账变流水分页"),
        req("冻结", "POST", "/api/wallet/freeze", raw_body=freeze_raw, desc="冻结余额（测试接口）"),
        req("解冻", "POST", "/api/wallet/unfreeze", raw_body=unfreeze_raw, desc="解冻余额（测试接口）"),
    ])

def payment_folder():
    callback_prerequest = [
        "const apiKey = pm.environment.get('paymentApiKey');",
        "const merchantNo = pm.environment.get('merchantNo');",
        "const orderNo = pm.environment.get('rechargeOrderNo');",
        "const thirdOrderNo = 'THIRD_' + Date.now();",
        "pm.environment.set('thirdOrderNo', thirdOrderNo);",
        "const amount = parseFloat(pm.environment.get('rechargeAmount') || '100').toString();",
        "const status = 'SUCCESS';",
        "const timestamp = String(Date.now());",
        "const content = 'amount=' + amount + '&merchantNo=' + merchantNo + '&orderNo=' + orderNo + '&status=' + status + '&thirdOrderNo=' + thirdOrderNo + '&timestamp=' + timestamp;",
        "const sign = CryptoJS.HmacSHA256(content, apiKey).toString(CryptoJS.enc.Hex);",
        "pm.variables.set('callbackTimestamp', timestamp);",
        "pm.variables.set('callbackThirdOrderNo', thirdOrderNo);",
        "pm.variables.set('callbackSign', sign);",
        "pm.variables.set('callbackAmount', amount);",
    ]
    callback_body = {
        "merchantNo": "{{merchantNo}}",
        "orderNo": "{{rechargeOrderNo}}",
        "thirdOrderNo": "{{callbackThirdOrderNo}}",
        "amount": "{{callbackAmount}}",
        "status": "SUCCESS",
        "timestamp": "{{callbackTimestamp}}",
        "sign": "{{callbackSign}}"
    }
    return folder("Payment", [
        req("发起充值", "POST", "/api/payment/recharge", {
            "channelCode": "ALIPAY",
            "amount": "100.0000",
            "idempotentKey": "PM_RECHARGE_{{runTimestamp}}"
        }, tests=[
            "const json = pm.response.json();",
            "if (json.data && json.data.orderNo) {",
            "    pm.environment.set('orderNo', json.data.orderNo);",
            "    pm.environment.set('rechargeOrderNo', json.data.orderNo);",
            "}",
            "pm.environment.set('rechargeAmount', '100');",
        ], desc="创建法币充值订单"),
        req("查询订单", "GET", "/api/payment/order/{{rechargeOrderNo}}", desc="查询充值订单详情"),
        req("第三方支付回调", "POST", "/third/payment/callback", callback_body,
            prerequest=callback_prerequest, auth="none",
            desc="模拟第三方支付成功回调（自动验签）"),
    ])

def crypto_folder():
    recharge_cb_prerequest = [
        "const apiKey = pm.environment.get('cryptoApiKey');",
        "const address = pm.environment.get('cryptoAddress');",
        "const txHash = 'TX_' + Date.now();",
        "pm.environment.set('txHash', txHash);",
        "const chain = 'TRC20';",
        "const amount = '100';",
        "const confirmations = 20;",
        "const status = 'SUCCESS';",
        "const timestamp = String(Date.now());",
        "const content = 'address=' + address + '&amount=' + amount + '&chain=' + chain + '&confirmations=' + confirmations + '&status=' + status + '&timestamp=' + timestamp + '&txHash=' + txHash;",
        "const sign = CryptoJS.HmacSHA256(content, apiKey).toString(CryptoJS.enc.Hex);",
        "pm.variables.set('cryptoCbTimestamp', timestamp);",
        "pm.variables.set('cryptoCbTxHash', txHash);",
        "pm.variables.set('cryptoCbSign', sign);",
    ]
    withdraw_cb_prerequest = [
        "const apiKey = pm.environment.get('cryptoApiKey');",
        "const address = pm.environment.get('cryptoAddress');",
        "const txHash = 'WTX_' + Date.now();",
        "pm.environment.set('txHash', txHash);",
        "const chain = 'TRC20';",
        "const amount = '50';",
        "const confirmations = 20;",
        "const status = 'SUCCESS';",
        "const timestamp = String(Date.now());",
        "const content = 'address=' + address + '&amount=' + amount + '&chain=' + chain + '&confirmations=' + confirmations + '&status=' + status + '&timestamp=' + timestamp + '&txHash=' + txHash;",
        "const sign = CryptoJS.HmacSHA256(content, apiKey).toString(CryptoJS.enc.Hex);",
        "pm.variables.set('cryptoWcbTimestamp', timestamp);",
        "pm.variables.set('cryptoWcbTxHash', txHash);",
        "pm.variables.set('cryptoWcbSign', sign);",
    ]
    return folder("Crypto", [
        req("获取充值地址", "GET", "/api/crypto/address?chainType=TRC20", tests=[
            "const json = pm.response.json();",
            "if (json.data && json.data.address) {",
            "    pm.environment.set('cryptoAddress', json.data.address);",
            "}",
        ], desc="获取 USDT TRC20 充值地址"),
        req("USDT提现", "POST", "/api/crypto/withdraw", {
            "chainType": "TRC20",
            "toAddress": "TXyzMockWithdrawAddress123456789",
            "amount": "50.0000",
            "idempotentKey": "PM_CRYPTO_WD_{{runTimestamp}}"
        }, desc="申请 USDT 提现"),
        req("充值回调", "POST", "/third/crypto/recharge/callback", {
            "address": "{{cryptoAddress}}",
            "txHash": "{{cryptoCbTxHash}}",
            "chain": "TRC20",
            "amount": "100.0000",
            "confirmations": 20,
            "status": "SUCCESS",
            "timestamp": "{{cryptoCbTimestamp}}",
            "sign": "{{cryptoCbSign}}"
        }, prerequest=recharge_cb_prerequest, auth="none", desc="模拟链上充值回调"),
        req("提现回调", "POST", "/third/crypto/withdraw/callback", {
            "address": "{{cryptoAddress}}",
            "txHash": "{{cryptoWcbTxHash}}",
            "chain": "TRC20",
            "amount": "50.0000",
            "confirmations": 20,
            "status": "SUCCESS",
            "timestamp": "{{cryptoWcbTimestamp}}",
            "sign": "{{cryptoWcbSign}}"
        }, prerequest=withdraw_cb_prerequest, auth="none", desc="模拟链上提现回调"),
    ])

def sportsbook_folder():
    sb_result_prerequest = [
        "const apiKey = pm.environment.get('sportsbookApiKey');",
        "const matchId = pm.environment.get('matchId');",
        "const homeScore = 2;",
        "const awayScore = 1;",
        "const status = 'FINISHED';",
        "const timestamp = String(Date.now());",
        "const content = 'awayScore=' + awayScore + '&homeScore=' + homeScore + '&matchId=' + matchId + '&status=' + status + '&timestamp=' + timestamp;",
        "const sign = CryptoJS.HmacSHA256(content, apiKey).toString(CryptoJS.enc.Hex);",
        "pm.variables.set('sbCbTimestamp', timestamp);",
        "pm.variables.set('sbCbSign', sign);",
    ]
    return folder("Sportsbook", [
        req("查询赛事", "GET", "/api/sportsbook/match/list?pageNum=1&pageSize=20", tests=[
            "const json = pm.response.json();",
            "if (json.data && json.data.records && json.data.records.length > 0) {",
            "    const m = json.data.records[0];",
            "    pm.environment.set('matchId', String(m.matchId));",
            "}",
        ], desc="赛事列表，自动提取 matchId"),
        req("查询赔率", "GET", "/api/sportsbook/odds/{{matchId}}", tests=[
            "const json = pm.response.json();",
            "if (json.data && json.data.length > 0) {",
            "    const o = json.data[0];",
            "    pm.environment.set('oddsId', String(o.oddsId));",
            "    pm.environment.set('oddsValue', String(o.odds));",
            "    pm.environment.set('oddsVersion', String(o.version));",
            "}",
        ], desc="查询赛事赔率"),
        req("体育下注", "POST", "/api/sportsbook/bet", raw_body="""{
  "betType": "PRE_MATCH",
  "totalStake": 10.0000,
  "selections": [{
    "oddsId": {{oddsId}},
    "oddsValue": {{oddsValue}},
    "oddsVersion": {{oddsVersion}}
  }],
  "idempotentKey": "PM_BET_{{runTimestamp}}"
}""", tests=[
            "const json = pm.response.json();",
            "if (json.data && json.data.orderNo) {",
            "    pm.environment.set('betOrderNo', json.data.orderNo);",
            "    pm.environment.set('orderNo', json.data.orderNo);",
            "}",
        ], desc="体育单关下注"),
        req("查询订单", "GET", "/api/sportsbook/order/detail/{{betOrderNo}}", desc="查询体育订单详情"),
        req("赛果回调", "POST", "/third/sportsbook/result", raw_body="""{
  "matchId": {{matchId}},
  "homeScore": 2,
  "awayScore": 1,
  "status": "FINISHED",
  "timestamp": "{{sbCbTimestamp}}",
  "sign": "{{sbCbSign}}"
}""", prerequest=sb_result_prerequest, auth="none", desc="模拟赛果回调"),
    ])

def casino_folder():
    casino_result_prerequest = [
        "const apiKey = pm.environment.get('casinoApiKey');",
        "const tableId = pm.environment.get('tableId');",
        "const sessionNo = pm.environment.get('casinoSessionNo');",
        "const result = 'BANKER';",
        "const timestamp = String(Date.now());",
        "const content = 'result=' + result + '&sessionNo=' + sessionNo + '&tableId=' + tableId + '&timestamp=' + timestamp;",
        "const sign = CryptoJS.HmacSHA256(content, apiKey).toString(CryptoJS.enc.Hex);",
        "pm.variables.set('casinoCbTimestamp', timestamp);",
        "pm.variables.set('casinoCbSign', sign);",
    ]
    return folder("Casino", [
        req("查询桌台", "GET", "/api/casino/table/list", tests=[
            "const json = pm.response.json();",
            "if (json.data && json.data.length > 0) {",
            "    pm.environment.set('tableId', String(json.data[0].tableId));",
            "}",
        ], desc="百家乐桌台列表"),
        req("查询局号", "GET", "/api/casino/session/{{tableId}}", tests=[
            "const json = pm.response.json();",
            "if (json.data) {",
            "    if (json.data.sessionId) pm.environment.set('casinoSessionId', String(json.data.sessionId));",
            "    if (json.data.sessionNo) pm.environment.set('casinoSessionNo', json.data.sessionNo);",
            "    if (json.data.sessionId) pm.environment.set('sessionId', String(json.data.sessionId));",
            "}",
        ], desc="获取桌台当前局号/会话"),
        req("百家乐下注", "POST", "/api/casino/bet", raw_body="""{
  "tableId": {{tableId}},
  "sessionId": {{casinoSessionId}},
  "betAreas": [{"area": "PLAYER", "amount": 10.0000}],
  "idempotentKey": "PM_CASINO_{{runTimestamp}}"
}""", tests=[
            "const json = pm.response.json();",
            "if (json.data && json.data.orderNo) {",
            "    pm.environment.set('orderNo', json.data.orderNo);",
            "}",
        ], desc="百家乐下注"),
        req("查询订单", "GET", "/api/casino/order/detail/{{orderNo}}", desc="查询真人订单"),
        req("开奖回调", "POST", "/third/casino/result", raw_body="""{
  "tableId": {{tableId}},
  "sessionNo": "{{casinoSessionNo}}",
  "result": "BANKER",
  "timestamp": "{{casinoCbTimestamp}}",
  "sign": "{{casinoCbSign}}"
}""", prerequest=casino_result_prerequest, auth="none", desc="模拟百家乐开奖回调"),
    ])

def slot_folder():
    slot_result_prerequest = [
        "const apiKey = pm.environment.get('slotApiKey');",
        "const sessionId = pm.environment.get('sessionId');",
        "const spinId = pm.environment.get('spinId');",
        "const result = 'NORMAL';",
        "const winAmount = '20';",
        "const timestamp = String(Date.now());",
        "const content = 'result=' + result + '&sessionId=' + sessionId + '&spinId=' + spinId + '&timestamp=' + timestamp + '&winAmount=' + winAmount;",
        "const sign = CryptoJS.HmacSHA256(content, apiKey).toString(CryptoJS.enc.Hex);",
        "pm.variables.set('slotCbTimestamp', timestamp);",
        "pm.variables.set('slotCbSign', sign);",
        "pm.variables.set('slotCbWinAmount', winAmount);",
    ]
    return folder("Slot", [
        req("游戏列表", "GET", "/api/slot/game/list", tests=[
            "const json = pm.response.json();",
            "if (json.data && json.data.length > 0) {",
            "    pm.environment.set('gameId', String(json.data[0].gameId));",
            "}",
        ], desc="老虎机游戏列表"),
        req("创建Session", "POST", "/api/slot/session/create", raw_body="""{
  "gameId": {{gameId}}
}""", tests=[
            "const json = pm.response.json();",
            "if (json.data && json.data.sessionId) {",
            "    pm.environment.set('sessionId', String(json.data.sessionId));",
            "}",
        ], desc="创建老虎机会话"),
        req("Spin", "POST", "/api/slot/spin", raw_body="""{
  "sessionId": {{sessionId}},
  "betAmount": 1.0000,
  "idempotentKey": "PM_SPIN_{{runTimestamp}}"
}""", tests=[
            "const json = pm.response.json();",
            "if (json.data && json.data.spinNo) {",
            "    pm.environment.set('spinId', json.data.spinNo);",
            "}",
        ], desc="普通 Spin"),
        req("查询记录", "GET", "/api/slot/history?pageNum=1&pageSize=20", desc="Spin 历史记录"),
        req("查询详情", "GET", "/api/slot/detail/{{spinId}}", desc="Spin 详情"),
        req("开奖回调", "POST", "/third/slot/result", raw_body="""{
  "sessionId": {{sessionId}},
  "spinId": "{{spinId}}",
  "result": "NORMAL",
  "winAmount": {{slotCbWinAmount}},
  "timestamp": "{{slotCbTimestamp}}",
  "sign": "{{slotCbSign}}"
}""", prerequest=slot_result_prerequest, auth="none", desc="模拟 PG Soft 开奖回调"),
    ])

def smoke_flow():
    """End-to-end smoke: register -> login -> recharge -> callback -> balance -> sports -> ledger"""
    items = []
    # 1 Register
    items.append(req("01-注册", "POST", "/api/auth/register", {
        "username": "{{username}}", "password": "{{password}}", "phone": "13800138000"
    }, tests=[
        "const json = pm.response.json();",
        "if (json.data && json.data.userId) pm.environment.set('userId', String(json.data.userId));",
        "if (json.data && json.data.username) pm.environment.set('username', json.data.username);",
    ], prerequest=[
        "const ts = pm.collectionVariables.get('runTimestamp') || String(Date.now());",
        "pm.environment.set('username', 'smoke_' + ts);",
        "pm.environment.set('password', 'Abc12345');",
    ], auth="none"))
    # 2 Login
    items.append(req("02-登录", "POST", "/api/auth/login", {
        "account": "{{username}}", "password": "{{password}}"
    }, tests=[
        "const json = pm.response.json();",
        "if (json.data && json.data.accessToken) pm.environment.set('token', json.data.accessToken);",
        "if (json.data && json.data.userInfo) pm.environment.set('userId', String(json.data.userInfo.userId));",
    ], auth="none"))
    # 3 Recharge
    items.append(req("03-发起充值", "POST", "/api/payment/recharge", {
        "channelCode": "ALIPAY", "amount": "100.0000",
        "idempotentKey": "SMOKE_RECHARGE_{{runTimestamp}}"
    }, tests=[
        "const json = pm.response.json();",
        "if (json.data && json.data.orderNo) {",
        "    pm.environment.set('rechargeOrderNo', json.data.orderNo);",
        "    pm.environment.set('orderNo', json.data.orderNo);",
        "}",
        "pm.environment.set('rechargeAmount', '100');",
    ]))
    # 4 Payment callback
    items.append(req("04-模拟支付回调", "POST", "/third/payment/callback", {
        "merchantNo": "{{merchantNo}}",
        "orderNo": "{{rechargeOrderNo}}",
        "thirdOrderNo": "{{callbackThirdOrderNo}}",
        "amount": "{{callbackAmount}}",
        "status": "SUCCESS",
        "timestamp": "{{callbackTimestamp}}",
        "sign": "{{callbackSign}}"
    }, prerequest=[
        "const apiKey = pm.environment.get('paymentApiKey');",
        "const merchantNo = pm.environment.get('merchantNo');",
        "const orderNo = pm.environment.get('rechargeOrderNo');",
        "const thirdOrderNo = 'SMOKE_THIRD_' + Date.now();",
        "const amount = parseFloat(pm.environment.get('rechargeAmount') || '100').toString();",
        "const status = 'SUCCESS';",
        "const timestamp = String(Date.now());",
        "const content = 'amount=' + amount + '&merchantNo=' + merchantNo + '&orderNo=' + orderNo + '&status=' + status + '&thirdOrderNo=' + thirdOrderNo + '&timestamp=' + timestamp;",
        "const sign = CryptoJS.HmacSHA256(content, apiKey).toString(CryptoJS.enc.Hex);",
        "pm.variables.set('callbackTimestamp', timestamp);",
        "pm.variables.set('callbackThirdOrderNo', thirdOrderNo);",
        "pm.variables.set('callbackSign', sign);",
        "pm.variables.set('callbackAmount', amount);",
    ], auth="none"))
    # 5 Balance
    items.append(req("05-查询余额", "POST", "/api/wallet/balance", raw_body="""{
  "userId": {{userId}},
  "accountType": "FIAT",
  "currency": "CNY"
}""", tests=[
        "const json = pm.response.json();",
        "if (json.data && json.data.accountId) pm.environment.set('walletId', String(json.data.accountId));",
    ]))
    # 6 Match list
    items.append(req("06-查询赛事", "GET", "/api/sportsbook/match/list?pageNum=1&pageSize=20", tests=[
        "const json = pm.response.json();",
        "if (json.data && json.data.records && json.data.records.length > 0) {",
        "    pm.environment.set('matchId', String(json.data.records[0].matchId));",
        "} else {",
        "    pm.environment.set('matchId', pm.environment.get('matchId') || '50001');",
        "}",
    ]))
    # 7 Odds (needed for bet)
    items.append(req("07-查询赔率", "GET", "/api/sportsbook/odds/{{matchId}}", tests=[
        "const json = pm.response.json();",
        "if (json.data && json.data.length > 0) {",
        "    const o = json.data[0];",
        "    pm.environment.set('oddsId', String(o.oddsId));",
        "    pm.environment.set('oddsValue', String(o.odds));",
        "    pm.environment.set('oddsVersion', String(o.version));",
        "} else {",
        "    pm.environment.set('oddsId', pm.environment.get('oddsId') || '50001');",
        "    pm.environment.set('oddsValue', pm.environment.get('oddsValue') || '2.15');",
        "    pm.environment.set('oddsVersion', pm.environment.get('oddsVersion') || '1');",
        "}",
    ]))
    # 8 Sports bet
    items.append(req("08-体育下注", "POST", "/api/sportsbook/bet", raw_body="""{
  "betType": "PRE_MATCH",
  "totalStake": 10.0000,
  "selections": [{"oddsId": {{oddsId}}, "oddsValue": {{oddsValue}}, "oddsVersion": {{oddsVersion}}}],
  "idempotentKey": "SMOKE_BET_{{runTimestamp}}"
}""", tests=[
        "const json = pm.response.json();",
        "if (json.data && json.data.orderNo) pm.environment.set('betOrderNo', json.data.orderNo);",
    ]))
    # 9 Result callback
    items.append(req("09-赛果回调", "POST", "/third/sportsbook/result", raw_body="""{
  "matchId": {{matchId}},
  "homeScore": 2,
  "awayScore": 1,
  "status": "FINISHED",
  "timestamp": "{{sbCbTimestamp}}",
  "sign": "{{sbCbSign}}"
}""", prerequest=[
        "const apiKey = pm.environment.get('sportsbookApiKey');",
        "const matchId = pm.environment.get('matchId');",
        "const timestamp = String(Date.now());",
        "const content = 'awayScore=1&homeScore=2&matchId=' + matchId + '&status=FINISHED&timestamp=' + timestamp;",
        "const sign = CryptoJS.HmacSHA256(content, apiKey).toString(CryptoJS.enc.Hex);",
        "pm.variables.set('sbCbTimestamp', timestamp);",
        "pm.variables.set('sbCbSign', sign);",
    ], auth="none"))
    # 10 Ledger
    items.append(req("10-查询账变", "GET", "/api/wallet/ledger?userId={{userId}}&page=1&size=20"))
    return folder("Smoke Flow", items, desc="一键 Runner 端到端冒烟：注册→登录→充值→回调→余额→体育下注→赛果→账变。运行前请先执行 seed-smoke-data.sql。")

def build_collection():
    return {
        "info": {
            "_postman_id": "sportbet-api-collection-v2",
            "name": "SportBet API",
            "description": "SportBet 核心业务 API Postman Collection v2.1\n\n模块：Auth / Wallet / Payment / Crypto / Sportsbook / Casino / Slot\n\n统一响应：{ code: 0, message: 'success', data: {} }\n认证：Authorization: Bearer {{token}}\n\nSmoke Flow 需先导入环境并执行 seed-smoke-data.sql。",
            "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json"
        },
        "auth": bearer_auth(),
        "event": [
            {"listen": "prerequest", "script": script(COLLECTION_PREREQUEST)},
            {"listen": "test", "script": script(COLLECTION_TESTS)},
        ],
        "variable": [
            {"key": "runTimestamp", "value": ""},
        ],
        "item": [
            smoke_flow(),
            auth_folder(),
            wallet_folder(),
            payment_folder(),
            crypto_folder(),
            sportsbook_folder(),
            casino_folder(),
            slot_folder(),
        ],
    }

def build_environment(name, base_url):
    return {
        "id": f"sportbet-{name}-env",
        "name": f"SportBet-{name.capitalize()}",
        "values": [
            {"key": "baseUrl", "value": base_url, "type": "default", "enabled": True},
            {"key": "token", "value": "", "type": "secret", "enabled": True},
            {"key": "userId", "value": "", "type": "default", "enabled": True},
            {"key": "walletId", "value": "", "type": "default", "enabled": True},
            {"key": "orderNo", "value": "", "type": "default", "enabled": True},
            {"key": "betOrderNo", "value": "", "type": "default", "enabled": True},
            {"key": "sessionId", "value": "", "type": "default", "enabled": True},
            {"key": "spinId", "value": "", "type": "default", "enabled": True},
            {"key": "rechargeOrderNo", "value": "", "type": "default", "enabled": True},
            {"key": "txHash", "value": "", "type": "default", "enabled": True},
            {"key": "username", "value": "player001", "type": "default", "enabled": True},
            {"key": "password", "value": "Abc12345", "type": "secret", "enabled": True},
            {"key": "rechargeAmount", "value": "100", "type": "default", "enabled": True},
            {"key": "merchantNo", "value": "MCH_ALIPAY", "type": "default", "enabled": True},
            {"key": "paymentApiKey", "value": "sportbet-alipay-secret-key", "type": "secret", "enabled": True},
            {"key": "cryptoApiKey", "value": "sportbet-crypto-callback-secret", "type": "secret", "enabled": True},
            {"key": "sportsbookApiKey", "value": "sportbet-sportsbook-result-secret", "type": "secret", "enabled": True},
            {"key": "casinoApiKey", "value": "sportbet-casino-result-secret", "type": "secret", "enabled": True},
            {"key": "slotApiKey", "value": "sportbet-slot-result-secret", "type": "secret", "enabled": True},
            {"key": "matchId", "value": "50001", "type": "default", "enabled": True},
            {"key": "oddsId", "value": "50001", "type": "default", "enabled": True},
            {"key": "oddsValue", "value": "2.15", "type": "default", "enabled": True},
            {"key": "oddsVersion", "value": "1", "type": "default", "enabled": True},
            {"key": "tableId", "value": "60001", "type": "default", "enabled": True},
            {"key": "gameId", "value": "70001", "type": "default", "enabled": True},
            {"key": "casinoSessionId", "value": "", "type": "default", "enabled": True},
            {"key": "casinoSessionNo", "value": "", "type": "default", "enabled": True},
            {"key": "cryptoAddress", "value": "", "type": "default", "enabled": True},
        ],
        "_postman_variable_scope": "environment",
        "_postman_exported_at": "2026-06-07T00:00:00.000Z",
        "_postman_exported_using": "SportBet Phase3 Generator",
    }

def main():
    collection = build_collection()
    with open(os.path.join(OUT_DIR, "postman_collection.json"), "w", encoding="utf-8") as f:
        json.dump(collection, f, ensure_ascii=False, indent=2)

    envs = {
        "SportBet-local.postman_environment.json": "http://localhost:8080",
        "SportBet-dev.postman_environment.json": "http://dev-api.sportbet.local:8080",
        "SportBet-test.postman_environment.json": "http://test-api.sportbet.local:8080",
    }
    for filename, base_url in envs.items():
        with open(os.path.join(OUT_DIR, filename), "w", encoding="utf-8") as f:
            json.dump(build_environment(filename.split("-")[1].split(".")[0], base_url), f, ensure_ascii=False, indent=2)

    print("Generated:", list(envs.keys()) + ["postman_collection.json"])

if __name__ == "__main__":
    main()
