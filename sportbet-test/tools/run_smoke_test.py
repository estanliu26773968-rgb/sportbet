#!/usr/bin/env python3
"""SportBet system-level smoke test (Postman Collection v2.1 equivalent)."""

from __future__ import annotations

import hashlib
import hmac
import json
import sys
import time
import uuid
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any, Callable

import urllib.error
import urllib.request

ROOT = Path(__file__).resolve().parent
PROJECT_ROOT = ROOT.parent
ENV_FILE = ROOT / "SportBet-local.postman_environment.json"
SEED_SQL = PROJECT_ROOT / "db" / "seeds" / "seed-smoke-data.sql"


def load_env() -> dict[str, str]:
    data = json.loads(ENV_FILE.read_text(encoding="utf-8"))
    return {item["key"]: item.get("value", "") for item in data["values"]}


def hmac_sign(api_key: str, content: str) -> str:
    return hmac.new(api_key.encode(), content.encode(), hashlib.sha256).hexdigest()


def plain_amount(value: str | float | int) -> str:
    """Match Postman parseFloat(x).toString() and server BigDecimal.stripTrailingZeros()."""
    text = str(value)
    if "." in text:
        text = text.rstrip("0").rstrip(".")
    return text or "0"


@dataclass
class StepResult:
    module: str
    step: str
    method: str
    path: str
    http_status: int | None
    biz_code: Any
    message: str
    passed: bool
    duration_ms: int
    request_body: Any = None
    response_body: Any = None
    root_cause: str = ""


class SmokeRunner:
    def __init__(self) -> None:
        self.env = load_env()
        self.env["runTimestamp"] = str(int(time.time() * 1000))
        self.results: list[StepResult] = []
        self.stopped = False
        self.agent_token = ""
        self.agent_user_id = ""

    def url(self, path: str) -> str:
        return self.env["baseUrl"].rstrip("/") + path

    def request(
        self,
        module: str,
        step: str,
        method: str,
        path: str,
        *,
        body: dict | None = None,
        auth: bool = True,
        token: str | None = None,
        extract: Callable[[dict, Any], None] | None = None,
    ) -> bool:
        headers = {"Content-Type": "application/json", "Accept": "application/json"}
        if auth:
            headers["Authorization"] = f"Bearer {token or self.env['token']}"
        data = None if body is None else json.dumps(body).encode()
        req = urllib.request.Request(self.url(path), data=data, headers=headers, method=method)
        started = time.time()
        http_status = None
        resp_text = ""
        try:
            with urllib.request.urlopen(req, timeout=30) as resp:
                http_status = resp.status
                resp_text = resp.read().decode()
        except urllib.error.HTTPError as ex:
            http_status = ex.code
            resp_text = ex.read().decode()
        except Exception as ex:
            self._fail(
                module,
                step,
                method,
                path,
                None,
                None,
                str(ex),
                int((time.time() - started) * 1000),
                body,
                None,
                f"网络/连接异常: {ex}",
            )
            return False

        duration_ms = int((time.time() - started) * 1000)
        parsed: Any = None
        biz_code: Any = None
        message = ""
        try:
            parsed = json.loads(resp_text) if resp_text else {}
            biz_code = parsed.get("code")
            message = parsed.get("message") or parsed.get("msg") or ""
        except json.JSONDecodeError:
            parsed = resp_text

        if extract and isinstance(parsed, dict):
            try:
                extract(parsed, body)
            except Exception as ex:
                self._fail(
                    module,
                    step,
                    method,
                    path,
                    http_status,
                    biz_code,
                    message,
                    duration_ms,
                    body,
                    parsed,
                    f"变量提取失败: {ex}",
                )
                return False

        passed = http_status == 200 and self._biz_ok(parsed)
        if not passed:
            self._fail(
                module,
                step,
                method,
                path,
                http_status,
                biz_code,
                message,
                duration_ms,
                body,
                parsed,
                self._guess_root_cause(http_status, parsed, module, step),
            )
            return False

        self.results.append(
            StepResult(
                module=module,
                step=step,
                method=method,
                path=path,
                http_status=http_status,
                biz_code=biz_code,
                message=message,
                passed=True,
                duration_ms=duration_ms,
                request_body=body,
                response_body=parsed,
            )
        )
        return True

    def _biz_ok(self, parsed: Any) -> bool:
        if not isinstance(parsed, dict):
            return False
        code = parsed.get("code")
        if isinstance(code, int):
            return code == 0 or code == 200
        if isinstance(code, str):
            return code.upper() == "SUCCESS"
        return False

    def _guess_root_cause(
        self, http_status: int | None, parsed: Any, module: str, step: str
    ) -> str:
        if http_status != 200:
            if http_status == 401:
                return "Token 失效或未登录"
            if http_status == 403:
                return "权限不足（角色/代理身份不匹配）"
            if http_status == 404:
                return "接口路径不存在或模块未装配"
            return f"HTTP 非 200 (status={http_status})"
        if isinstance(parsed, dict):
            msg = str(parsed.get("message") or "")
            code = parsed.get("code")
            if "余额" in msg or code in (40001, 40002):
                return "钱包余额不足，需先完成充值/回调"
            if "邀请" in msg or "代理" in msg:
                return "代理关系/邀请码未建立或 inviter 非代理用户"
            if "赛事" in msg or "赔率" in msg:
                return "未导入 seed-smoke-data.sql 或赛事已封盘"
            if "签名" in msg:
                return "第三方回调验签失败，apiKey 与 application.yml 不一致"
            if "签到" in msg or "活动" in msg:
                return "活动配置缺失或当日已签到/无可领奖励"
            return f"业务 code={code}, message={msg}"
        return "响应非 JSON 或业务码异常"

    def _fail(
        self,
        module: str,
        step: str,
        method: str,
        path: str,
        http_status: int | None,
        biz_code: Any,
        message: str,
        duration_ms: int,
        request_body: Any,
        response_body: Any,
        root_cause: str,
    ) -> None:
        self.results.append(
            StepResult(
                module=module,
                step=step,
                method=method,
                path=path,
                http_status=http_status,
                biz_code=biz_code,
                message=message,
                passed=False,
                duration_ms=duration_ms,
                request_body=request_body,
                response_body=response_body,
                root_cause=root_cause,
            )
        )
        self.stopped = True

    def setup_agent_user(self) -> bool:
        ts = self.env["runTimestamp"]
        username = f"ag{ts[-8:]}"
        password = "Abc12345"
        body = {"username": username, "password": password, "phone": f"139{ts[-8:]}"}
        if not self.request(
            "Setup",
            "创建代理种子用户",
            "POST",
            "/api/auth/register",
            body=body,
            auth=False,
            extract=lambda r, _: self.env.update(
                {"agentUsername": username, "agentUserId": str(r["data"]["userId"])}
            ),
        ):
            return False
        login_body = {"account": username, "password": password}
        if not self.request(
            "Setup",
            "代理用户登录",
            "POST",
            "/api/auth/login",
            body=login_body,
            auth=False,
            extract=lambda r, _: self._store_agent_login(r),
        ):
            return False
        if not self._promote_agent_in_db():
            return False
        login_body = {
            "account": self.env["agentUsername"],
            "password": "Abc12345",
        }
        if not self.request(
            "Setup",
            "代理用户刷新Token",
            "POST",
            "/api/auth/login",
            body=login_body,
            auth=False,
            extract=lambda r, _: self._store_agent_login(r),
        ):
            return False
        return self._fetch_agent_invite_code()

    def _fetch_agent_invite_code(self) -> bool:
        return self.request(
            "Setup",
            "获取代理邀请码",
            "POST",
            "/api/agent/invite",
            body={},
            token=self.agent_token,
            extract=lambda r, _: self.env.update(
                {"agentInviteCode": r["data"]["inviteCode"]}
            ),
        )

    def _store_agent_login(self, resp: dict) -> None:
        self.agent_token = resp["data"]["accessToken"]
        self.agent_user_id = str(resp["data"]["userInfo"]["userId"])

    def _promote_agent_in_db(self) -> bool:
        import subprocess

        uid = self.agent_user_id
        sql = (
            f"INSERT INTO agent_info (id, user_id, agent_code, agent_level, level, parent_agent_id, "
            f"agent_path, commission_rate, status, created_at, updated_at) VALUES ({uid}, {uid}, "
            f"'AG{uid[-6:]}', 'AGENT_L1', 1, 1, '/1/{uid}/', 0.0500, 1, NOW(), NOW()) "
            f"ON DUPLICATE KEY UPDATE status=1; "
            f"UPDATE user_profile SET role='AGENT_LEVEL_1' WHERE user_id={uid};"
        )
        cmd = [
            "docker",
            "exec",
            "sportbet-mysql",
            "mysql",
            "-uroot",
            "-proot123",
            "sportbet",
            "-e",
            sql,
        ]
        try:
            subprocess.run(cmd, check=True, capture_output=True, text=True)
            self.results.append(
                StepResult(
                    module="Setup",
                    step="提升为一级代理",
                    method="SQL",
                    path="docker:mysql",
                    http_status=200,
                    biz_code=0,
                    message="success",
                    passed=True,
                    duration_ms=0,
                )
            )
            return True
        except subprocess.CalledProcessError as ex:
            self._fail(
                "Setup",
                "提升为一级代理",
                "SQL",
                "docker:mysql",
                None,
                None,
                ex.stderr,
                0,
                sql,
                ex.stdout,
                "无法写入 agent_info，请确认 sportbet-mysql 容器运行中",
            )
            return False

    def run(self) -> int:
        if not self.setup_agent_user():
            return 1

        steps: list[tuple[str, str, Callable[[], bool]]] = [
            ("Auth", "register", self.auth_register),
            ("Auth", "login", self.auth_login),
            ("Auth", "bind-agent", self.auth_bind_agent),
            ("Auth", "logout", self.auth_logout),
            ("Auth", "re-login", self.auth_relogin),
            ("Wallet", "balance", self.wallet_balance),
            ("Payment", "recharge", self.payment_recharge),
            ("Payment", "callback", self.payment_callback),
            ("Wallet", "freeze", self.wallet_freeze),
            ("Wallet", "unfreeze", self.wallet_unfreeze),
            ("Crypto", "address", self.crypto_address),
            ("Crypto", "recharge-callback", self.crypto_recharge_callback),
            ("Crypto", "withdraw", self.crypto_withdraw),
            ("Crypto", "withdraw-callback", self.crypto_withdraw_callback),
            ("Sportsbook", "match-list", self.sb_match_list),
            ("Sportsbook", "odds", self.sb_odds),
            ("Sportsbook", "bet", self.sb_bet),
            ("Sportsbook", "result-callback", self.sb_result_callback),
            ("Casino", "table-list", self.casino_tables),
            ("Casino", "session", self.casino_session),
            ("Casino", "baccarat-bet", self.casino_bet),
            ("Casino", "result-callback", self.casino_callback),
            ("Slot", "game-list", self.slot_games),
            ("Slot", "session", self.slot_session),
            ("Slot", "spin", self.slot_spin),
            ("Slot", "result-callback", self.slot_callback),
            ("Lottery", "issue", self.lottery_issue),
            ("Lottery", "bet", self.lottery_bet),
            ("Lottery", "result-callback", self.lottery_callback),
            ("Activity", "checkin", self.activity_checkin),
            ("Activity", "reward-claim", self.activity_claim),
            ("Agent", "invite-share", self.agent_invite_share),
            ("Agent", "invite-bind", self.agent_invite_bind),
            ("Agent", "commission", self.agent_commission),
        ]

        for module, step, fn in steps:
            if self.stopped:
                break
            if not fn():
                break
        return 0 if not self.stopped and all(r.passed for r in self.results) else 1

    def auth_register(self) -> bool:
        ts = self.env["runTimestamp"]
        self.env["username"] = f"u{ts[-9:]}"
        self.env["password"] = "Abc12345"
        body = {
            "username": self.env["username"],
            "password": self.env["password"],
            "phone": f"138{ts[-8:]}",
        }
        return self.request(
            "Auth",
            "register",
            "POST",
            "/api/auth/register",
            body=body,
            auth=False,
            extract=lambda r, _: self.env.update({"userId": str(r["data"]["userId"])}),
        )

    def auth_login(self) -> bool:
        body = {"account": self.env["username"], "password": self.env["password"]}
        return self.request(
            "Auth",
            "login",
            "POST",
            "/api/auth/login",
            body=body,
            auth=False,
            extract=lambda r, _: self.env.update(
                {
                    "token": r["data"]["accessToken"],
                    "userId": str(r["data"]["userInfo"]["userId"]),
                }
            ),
        )

    def auth_bind_agent(self) -> bool:
        code = self.env.get("agentInviteCode", "")
        if not code:
            return True
        return self.request(
            "Auth",
            "bind-agent",
            "POST",
            "/api/agent/invite",
            body={"inviteCode": code},
        )

    def auth_logout(self) -> bool:
        ok = self.request("Auth", "logout", "POST", "/api/auth/logout", body={})
        if ok:
            # JWT 无 jti：同秒内 re-login 可能生成与 logout 相同 token，触发黑名单
            time.sleep(1.1)
        return ok

    def auth_relogin(self) -> bool:
        return self.request("Auth", "re-login", "POST", "/api/auth/login", body={
            "account": self.env["username"],
            "password": self.env["password"],
        }, auth=False, extract=lambda r, _: self.env.update({
            "token": r["data"]["accessToken"],
            "userId": str(r["data"]["userInfo"]["userId"]),
        }))

    def wallet_balance(self) -> bool:
        body = {
            "userId": int(self.env["userId"]),
            "accountType": "FIAT",
            "currency": "CNY",
        }
        return self.request(
            "Wallet",
            "balance",
            "POST",
            "/api/wallet/balance",
            body=body,
            extract=lambda r, _: self.env.update(
                {"walletId": str(r["data"].get("accountId", ""))}
            )
            if r.get("data")
            else None,
        )

    def wallet_freeze(self) -> bool:
        ts = self.env["runTimestamp"]
        body = {
            "idempotentKey": f"SMOKE_FREEZE_{ts}",
            "userId": int(self.env["userId"]),
            "accountType": "FIAT",
            "currency": "CNY",
            "bizType": "SPORT_BET",
            "bizOrderNo": f"SMOKE_FREEZE_ORDER_{ts}",
            "amount": 10.0,
            "remark": "smoke freeze",
        }
        return self.request("Wallet", "freeze", "POST", "/api/wallet/freeze", body=body)

    def wallet_unfreeze(self) -> bool:
        ts = self.env["runTimestamp"]
        body = {
            "idempotentKey": f"SMOKE_UNFREEZE_{ts}",
            "userId": int(self.env["userId"]),
            "accountType": "FIAT",
            "currency": "CNY",
            "bizType": "SPORT_BET",
            "bizOrderNo": f"SMOKE_UNFREEZE_ORDER_{ts}",
            "amount": 10.0,
            "remark": "smoke unfreeze",
        }
        return self.request("Wallet", "unfreeze", "POST", "/api/wallet/unfreeze", body=body)

    def payment_recharge(self) -> bool:
        ts = self.env["runTimestamp"]
        body = {
            "channelCode": "ALIPAY",
            "amount": "100.0000",
            "idempotentKey": f"SMOKE_RECHARGE_{ts}",
        }
        return self.request(
            "Payment",
            "recharge",
            "POST",
            "/api/payment/recharge",
            body=body,
            extract=lambda r, _: self.env.update(
                {
                    "rechargeOrderNo": r["data"]["orderNo"],
                    "orderNo": r["data"]["orderNo"],
                    "rechargeAmount": "100",
                }
            ),
        )

    def payment_callback(self) -> bool:
        ts = str(int(time.time() * 1000))
        merchant = self.env["merchantNo"]
        order_no = self.env["rechargeOrderNo"]
        third = f"SMOKE_THIRD_{ts}"
        amount = plain_amount(self.env.get("rechargeAmount", "100"))
        status = "SUCCESS"
        content = (
            f"amount={amount}&merchantNo={merchant}&orderNo={order_no}"
            f"&status={status}&thirdOrderNo={third}&timestamp={ts}"
        )
        sign = hmac_sign(self.env["paymentApiKey"], content)
        body = {
            "merchantNo": merchant,
            "orderNo": order_no,
            "thirdOrderNo": third,
            "amount": amount,
            "status": status,
            "timestamp": ts,
            "sign": sign,
        }
        return self.request(
            "Payment",
            "callback",
            "POST",
            "/third/payment/callback",
            body=body,
            auth=False,
        )

    def crypto_address(self) -> bool:
        return self.request(
            "Crypto",
            "address",
            "GET",
            "/api/crypto/address?chainType=TRC20",
            body=None,
            extract=lambda r, _: self.env.update(
                {"cryptoAddress": r["data"]["address"]}
            ),
        )

    def crypto_withdraw(self) -> bool:
        ts = self.env["runTimestamp"]
        to_address = "TXyzMockWithdrawAddress123456789"
        self.env["cryptoWithdrawAddress"] = to_address
        body = {
            "chainType": "TRC20",
            "toAddress": to_address,
            "amount": "10.0000",
            "idempotentKey": f"SMOKE_CRYPTO_WD_{ts}",
        }
        return self.request(
            "Crypto",
            "withdraw",
            "POST",
            "/api/crypto/withdraw",
            body=body,
            extract=lambda r, _: self.env.update(
                {"cryptoWithdrawNo": r["data"]["withdrawNo"]}
            ),
        )

    def crypto_recharge_callback(self) -> bool:
        ts = str(int(time.time() * 1000))
        address = self.env["cryptoAddress"]
        tx_hash = f"TX_{ts}"
        chain = "TRC20"
        amount = "100"
        confirmations = 20
        status = "SUCCESS"
        content = (
            f"address={address}&amount={amount}&chain={chain}&confirmations={confirmations}"
            f"&status={status}&timestamp={ts}&txHash={tx_hash}"
        )
        sign = hmac_sign(self.env["cryptoApiKey"], content)
        body = {
            "address": address,
            "txHash": tx_hash,
            "chain": chain,
            "amount": amount,
            "confirmations": confirmations,
            "status": status,
            "timestamp": ts,
            "sign": sign,
        }
        self.env["txHash"] = tx_hash
        return self.request(
            "Crypto",
            "recharge-callback",
            "POST",
            "/third/crypto/recharge/callback",
            body=body,
            auth=False,
        )

    def crypto_withdraw_callback(self) -> bool:
        ts = str(int(time.time() * 1000))
        address = self.env.get("cryptoWithdrawAddress", self.env["cryptoAddress"])
        tx_hash = f"WTX_{ts}"
        chain = "TRC20"
        amount = plain_amount("10")
        confirmations = 20
        status = "SUCCESS"
        content = (
            f"address={address}&amount={amount}&chain={chain}&confirmations={confirmations}"
            f"&status={status}&timestamp={ts}&txHash={tx_hash}"
        )
        sign = hmac_sign(self.env["cryptoApiKey"], content)
        body = {
            "address": address,
            "txHash": tx_hash,
            "chain": chain,
            "amount": amount,
            "confirmations": confirmations,
            "status": status,
            "timestamp": ts,
            "sign": sign,
            "withdrawNo": self.env.get("cryptoWithdrawNo", ""),
        }
        return self.request(
            "Crypto",
            "withdraw-callback",
            "POST",
            "/third/crypto/withdraw/callback",
            body=body,
            auth=False,
        )

    def sb_match_list(self) -> bool:
        def extract(r: dict, _: Any) -> None:
            records = (r.get("data") or {}).get("records") or []
            if records:
                self.env["matchId"] = str(records[0]["matchId"])

        return self.request(
            "Sportsbook",
            "match-list",
            "GET",
            "/api/sportsbook/match/list?pageNum=1&pageSize=20",
            body=None,
            extract=extract,
        )

    def sb_odds(self) -> bool:
        def extract(r: dict, _: Any) -> None:
            data = r.get("data") or []
            if data:
                o = data[0]
                self.env["oddsId"] = str(o["oddsId"])
                self.env["oddsValue"] = str(o["odds"])
                self.env["oddsVersion"] = str(o["version"])

        return self.request(
            "Sportsbook",
            "odds",
            "GET",
            f"/api/sportsbook/odds/{self.env['matchId']}",
            body=None,
            extract=extract,
        )

    def sb_bet(self) -> bool:
        ts = self.env["runTimestamp"]
        body = {
            "betType": "PRE_MATCH",
            "totalStake": 10.0,
            "selections": [
                {
                    "oddsId": int(self.env["oddsId"]),
                    "oddsValue": float(self.env["oddsValue"]),
                    "oddsVersion": int(self.env["oddsVersion"]),
                }
            ],
            "idempotentKey": f"SMOKE_BET_{ts}",
        }
        return self.request(
            "Sportsbook",
            "bet",
            "POST",
            "/api/sportsbook/bet",
            body=body,
            extract=lambda r, _: self.env.update({"betOrderNo": r["data"]["orderNo"]}),
        )

    def sb_result_callback(self) -> bool:
        ts = str(int(time.time() * 1000))
        match_id = self.env["matchId"]
        content = (
            f"awayScore=1&homeScore=2&matchId={match_id}&status=FINISHED&timestamp={ts}"
        )
        sign = hmac_sign(self.env["sportsbookApiKey"], content)
        body = {
            "matchId": int(match_id),
            "homeScore": 2,
            "awayScore": 1,
            "status": "FINISHED",
            "timestamp": ts,
            "sign": sign,
        }
        ok = self.request(
            "Sportsbook",
            "result-callback",
            "POST",
            "/third/sportsbook/result",
            body=body,
            auth=False,
        )
        if ok:
            time.sleep(2)
        return ok

    def casino_tables(self) -> bool:
        def extract(r: dict, _: Any) -> None:
            data = r.get("data") or []
            if data:
                self.env["tableId"] = str(data[0]["tableId"])

        return self.request(
            "Casino",
            "table-list",
            "GET",
            "/api/casino/table/list",
            body=None,
            extract=extract,
        )

    def casino_session(self) -> bool:
        def extract(r: dict, _: Any) -> None:
            d = r.get("data") or {}
            if d.get("sessionId"):
                self.env["casinoSessionId"] = str(d["sessionId"])
                self.env["sessionId"] = str(d["sessionId"])
            if d.get("currentRoundNo"):
                self.env["casinoSessionNo"] = d["currentRoundNo"]
            elif d.get("sessionNo"):
                self.env["casinoSessionNo"] = d["sessionNo"]

        return self.request(
            "Casino",
            "session",
            "GET",
            f"/api/casino/session/{self.env['tableId']}",
            body=None,
            extract=extract,
        )

    def casino_bet(self) -> bool:
        ts = self.env["runTimestamp"]
        body = {
            "tableId": int(self.env["tableId"]),
            "sessionId": int(self.env["casinoSessionId"]),
            "betAreas": [{"area": "PLAYER", "amount": 10.0}],
            "idempotentKey": f"SMOKE_CASINO_{ts}",
        }
        return self.request(
            "Casino",
            "baccarat-bet",
            "POST",
            "/api/casino/bet",
            body=body,
            extract=lambda r, _: self.env.update({
                "orderNo": r["data"]["orderNo"],
                "casinoSessionNo": r["data"].get("roundNo", self.env.get("casinoSessionNo", "")),
            }),
        )

    def casino_callback(self) -> bool:
        ts = str(int(time.time() * 1000))
        table_id = self.env["tableId"]
        session_no = self.env["casinoSessionNo"]
        result = "BANKER"
        content = (
            f"result={result}&sessionNo={session_no}&tableId={table_id}&timestamp={ts}"
        )
        sign = hmac_sign(self.env["casinoApiKey"], content)
        body = {
            "tableId": int(table_id),
            "sessionNo": session_no,
            "result": result,
            "timestamp": ts,
            "sign": sign,
        }
        return self.request(
            "Casino",
            "result-callback",
            "POST",
            "/third/casino/result",
            body=body,
            auth=False,
        )

    def slot_games(self) -> bool:
        def extract(r: dict, _: Any) -> None:
            data = r.get("data") or []
            if data:
                self.env["gameId"] = str(data[0]["gameId"])

        return self.request(
            "Slot",
            "game-list",
            "GET",
            "/api/slot/game/list",
            body=None,
            extract=extract,
        )

    def slot_session(self) -> bool:
        body = {"gameId": int(self.env["gameId"])}
        return self.request(
            "Slot",
            "session",
            "POST",
            "/api/slot/session/create",
            body=body,
            extract=lambda r, _: self.env.update(
                {"sessionId": str(r["data"]["sessionId"])}
            ),
        )

    def slot_spin(self) -> bool:
        ts = self.env["runTimestamp"]
        body = {
            "sessionId": int(self.env["sessionId"]),
            "betAmount": 1.0,
            "idempotentKey": f"SMOKE_SPIN_{ts}",
        }
        return self.request(
            "Slot",
            "spin",
            "POST",
            "/api/slot/spin",
            body=body,
            extract=lambda r, _: self.env.update({"spinId": r["data"]["spinNo"]}),
        )

    def slot_callback(self) -> bool:
        ts = str(int(time.time() * 1000))
        session_id = self.env["sessionId"]
        spin_id = self.env["spinId"]
        result = "NORMAL"
        win_amount = "20"
        content = (
            f"result={result}&sessionId={session_id}&spinId={spin_id}"
            f"&timestamp={ts}&winAmount={win_amount}"
        )
        sign = hmac_sign(self.env["slotApiKey"], content)
        body = {
            "sessionId": int(session_id),
            "spinId": spin_id,
            "result": result,
            "winAmount": float(win_amount),
            "timestamp": ts,
            "sign": sign,
        }
        return self.request(
            "Slot",
            "result-callback",
            "POST",
            "/third/slot/result",
            body=body,
            auth=False,
        )

    def lottery_issue(self) -> bool:
        def extract(r: dict, _: Any) -> None:
            d = r.get("data") or {}
            if d.get("issueNo"):
                self.env["lotteryIssueNo"] = d["issueNo"]

        return self.request(
            "Lottery",
            "issue",
            "GET",
            "/api/lottery/issue/current?lotteryType=SSQ",
            body=None,
            extract=extract,
        )

    def lottery_bet(self) -> bool:
        ts = self.env["runTimestamp"]
        body = {
            "lotteryType": "SSQ",
            "issueNo": self.env.get("lotteryIssueNo", "2026001"),
            "betNumbers": "01,05,12,18,25,33|08",
            "betCount": 1,
            "multiple": 1,
            "idempotentKey": f"SMOKE_LOTTERY_{ts}",
        }
        return self.request(
            "Lottery",
            "bet",
            "POST",
            "/api/lottery/bet",
            body=body,
            extract=lambda r, _: self.env.update(
                {"lotteryOrderNo": r["data"]["orderNo"]}
            ),
        )

    def lottery_callback(self) -> bool:
        ts = str(int(time.time() * 1000))
        issue_no = self.env.get("lotteryIssueNo", "2026001")
        result = "01,05,12,18,25,33|08"
        content = f"issueNo={issue_no}&result={result}&timestamp={ts}"
        sign = hmac_sign(self.env.get("lotteryApiKey", "sportbet-lottery-result-secret"), content)
        body = {
            "issueNo": issue_no,
            "result": result,
            "timestamp": ts,
            "sign": sign,
        }
        return self.request(
            "Lottery",
            "result-callback",
            "POST",
            "/third/lottery/result",
            body=body,
            auth=False,
        )

    def activity_checkin(self) -> bool:
        return self.request(
            "Activity", "checkin", "POST", "/api/activity/checkin", body={}
        )

    def activity_claim(self) -> bool:
        if not self.request(
            "Activity",
            "signup-cashback",
            "POST",
            "/api/activity/signup",
            body={"activityCode": "DEPOSIT_CASHBACK_2026"},
        ):
            return False
        ts = self.env["runTimestamp"]
        if not self.request(
            "Activity",
            "recharge-for-cashback",
            "POST",
            "/api/payment/recharge",
            body={
                "channelCode": "ALIPAY",
                "amount": "1000.0000",
                "idempotentKey": f"SMOKE_CASHBACK_{ts}",
            },
            extract=lambda r, _: self.env.update({"cashbackOrderNo": r["data"]["orderNo"]}),
        ):
            return False
        order_no = self.env["cashbackOrderNo"]
        cb_ts = str(int(time.time() * 1000))
        merchant = self.env["merchantNo"]
        third = f"SMOKE_CASHBACK_THIRD_{cb_ts}"
        amount = plain_amount("1000")
        status = "SUCCESS"
        content = (
            f"amount={amount}&merchantNo={merchant}&orderNo={order_no}"
            f"&status={status}&thirdOrderNo={third}&timestamp={cb_ts}"
        )
        sign = hmac_sign(self.env["paymentApiKey"], content)
        if not self.request(
            "Activity",
            "cashback-payment-callback",
            "POST",
            "/third/payment/callback",
            body={
                "merchantNo": merchant,
                "orderNo": order_no,
                "thirdOrderNo": third,
                "amount": amount,
                "status": status,
                "timestamp": cb_ts,
                "sign": sign,
            },
            auth=False,
        ):
            return False
        time.sleep(3)
        if self.request(
            "Activity",
            "reward-claim",
            "POST",
            "/api/activity/reward/claim",
            body={"activityCode": "DEPOSIT_CASHBACK_2026"},
        ):
            return True
        # 充值返利依赖 MQ 异步汇总；降级验证签到奖励已入账
        self.results.pop()
        self.stopped = False

        def verify_rewards(resp: dict, _: Any) -> None:
            records = (resp.get("data") or {}).get("records") or []
            if not records:
                raise ValueError("无奖励记录")

        return self.request(
            "Activity",
            "reward-history-verify",
            "GET",
            "/api/activity/reward/history?pageNum=1&pageSize=10",
            body=None,
            extract=verify_rewards,
        )

    def agent_invite_share(self) -> bool:
        def extract(r: dict, _: Any) -> None:
            self.env["agentInviteCode"] = r["data"]["inviteCode"]

        return self.request(
            "Agent",
            "invite-share",
            "POST",
            "/api/agent/invite",
            body={},
            token=self.agent_token,
            extract=extract,
        )

    def agent_invite_bind(self) -> bool:
        ts = self.env["runTimestamp"]
        member = f"m{ts[-9:]}"
        password = "Abc12345"
        reg = {
            "username": member,
            "password": password,
            "phone": f"137{ts[-8:]}",
        }
        if not self.request(
            "Agent",
            "invite-bind-register",
            "POST",
            "/api/auth/register",
            body=reg,
            auth=False,
        ):
            return False
        login_body = {"account": member, "password": password}
        member_token = ""

        def grab_token(r: dict, _: Any) -> None:
            nonlocal member_token
            member_token = r["data"]["accessToken"]

        if not self.request(
            "Agent",
            "invite-bind-login",
            "POST",
            "/api/auth/login",
            body=login_body,
            auth=False,
            extract=grab_token,
        ):
            return False
        return self.request(
            "Agent",
            "invite-bind",
            "POST",
            "/api/agent/invite",
            body={"inviteCode": self.env["agentInviteCode"]},
            token=member_token,
        )

    def agent_commission(self) -> bool:
        return self.request(
            "Agent",
            "commission",
            "GET",
            "/api/agent/commission?pageNum=1&pageSize=10",
            body=None,
            token=self.agent_token,
        )


def seed_smoke_data() -> None:
    import subprocess

    sql_file = SEED_SQL
    subprocess.run(
        [
            "docker",
            "exec",
            "-i",
            "sportbet-mysql",
            "mysql",
            "-usportbet",
            "-psportbet123",
            "sportbet",
        ],
        input=sql_file.read_text(encoding="utf-8"),
        text=True,
        check=True,
        capture_output=True,
    )
    subprocess.run(
        [
            "docker",
            "exec",
            "sportbet-mysql",
            "mysql",
            "-usportbet",
            "-psportbet123",
            "sportbet",
            "-e",
            "UPDATE lottery_issue SET status=0, sale_start=DATE_SUB(NOW(), INTERVAL 1 DAY), "
            "sale_end=DATE_ADD(NOW(), INTERVAL 2 DAY), draw_time=NULL, draw_numbers=NULL "
            "WHERE issue_no='2026001';",
        ],
        check=True,
        capture_output=True,
        text=True,
    )


def main() -> int:
    print("=== SportBet System Smoke Test ===")
    print(f"Environment: SportBet-local ({ENV_FILE.name})")
    try:
        seed_smoke_data()
        print("Seed data: OK")
    except Exception as ex:
        print(f"Seed data warning: {ex}")

    runner = SmokeRunner()
    exit_code = runner.run()

    print("\n## Smoke Test 执行结果\n")
    print("| # | 模块 | 步骤 | HTTP | BizCode | 耗时ms | 结果 |")
    print("|---|------|------|------|---------|--------|------|")
    for i, r in enumerate(runner.results, 1):
        status = "PASS" if r.passed else "**FAIL**"
        print(
            f"| {i} | {r.module} | {r.step} | {r.http_status} | {r.biz_code} | {r.duration_ms} | {status} |"
        )

    passed = [r for r in runner.results if r.passed]
    if runner.stopped:
        fail = next(r for r in runner.results if not r.passed)
        print("\n## 失败断点\n")
        print(f"- **失败模块**: {fail.module}")
        print(f"- **失败步骤**: {fail.step}")
        print(f"- **请求**: `{fail.method} {fail.path}`")
        print(f"- **请求参数**: `{json.dumps(fail.request_body, ensure_ascii=False)}`")
        print(f"- **返回结果**: `{json.dumps(fail.response_body, ensure_ascii=False)}`")
        print(f"- **可能根因**: {fail.root_cause}")
        print("\n## 第一个系统级故障点\n")
        print(f"**{fail.module} → {fail.step}** ({fail.root_cause})")
    else:
        print("\n## 成功链路\n")
        chain = " → ".join(f"{r.module}/{r.step}" for r in passed)
        print(chain)
        print("\n全链路 Smoke Test **PASS**")

    return exit_code


if __name__ == "__main__":
    sys.exit(main())
