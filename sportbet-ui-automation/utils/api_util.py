"""
API 工具模块

作用：
    封装 SportBet 后端 REST API，用于登录、查余额、查注单、比赛模拟器等。

设计思路：
    UI 用例中部分校验走 API 更快更稳（如余额、订单列表）；
    与页面操作结果对比，形成「双通道验证」。

维护人：
    SportBet Automation
"""

import json
from typing import Any
from urllib.parse import urlencode

import requests

from utils.config import config
from utils.logger import logger


class ApiUtil:
    """
    HTTP API 客户端

    功能：
        - 登录获取 JWT
        - 钱包、体育、彩票、流水查询
        - DEV 比赛模拟器（开球/重置）
    """

    def __init__(self) -> None:
        self.base_url = config.api_base_url.rstrip("/")
        self._token: str = ""
        self._session = requests.Session()
        self._session.headers.update({"Content-Type": "application/json"})

    def set_token(self, token: str) -> None:
        """设置 JWT，后续请求自动带 Authorization 头。"""
        self._token = token
        if token:
            self._session.headers["Authorization"] = f"Bearer {token}"
        else:
            self._session.headers.pop("Authorization", None)

    def _parse(self, response: requests.Response) -> dict[str, Any]:
        """解析 JSON 响应；非 JSON 时抛出明确异常便于排查。"""
        try:
            return response.json()
        except json.JSONDecodeError as exc:
            raise ValueError(
                f"API 返回非 JSON（status={response.status_code}）: {response.text[:200]}"
            ) from exc

    def login(self, account: str, password: str) -> dict[str, Any]:
        """
        用户登录

        返回：
            完整响应体 { code, message, data: { accessToken, userId, ... } }
        """
        url = f"{self.base_url}/auth/login"
        body = self._parse(self._session.post(url, json={"account": account, "password": password}))
        if body.get("code") == 0 and body.get("data", {}).get("accessToken"):
            self.set_token(body["data"]["accessToken"])
            logger.info("API 登录成功 account=%s", account)
        return body

    def get_balance(self, user_id: int, account_type: str = "FIAT", currency: str = "CNY") -> dict[str, Any]:
        """
        查询钱包余额

        说明：
            后端 BalanceQueryDTO 要求必传 userId，不能为空
        """
        url = f"{self.base_url}/wallet/balance"
        payload = {"userId": user_id, "accountType": account_type, "currency": currency}
        return self._parse(self._session.post(url, json=payload))

    def list_matches(self, **params: Any) -> dict[str, Any]:
        """查询赛事列表，默认 pageNum=1, pageSize=20。"""
        query = {"pageNum": 1, "pageSize": 20, **params}
        url = f"{self.base_url}/sportsbook/match/list?{urlencode(query)}"
        return self._parse(self._session.get(url))

    def get_odds(self, match_id: int | str) -> dict[str, Any]:
        """查询某场比赛盘口赔率。"""
        url = f"{self.base_url}/sportsbook/odds/{match_id}"
        return self._parse(self._session.get(url))

    def kickoff_match(self, match_id: int | str, home_score: int = 0, away_score: int = 0) -> dict[str, Any]:
        """
        DEV 比赛开球（滚球测试前置）

        说明：
            不走 /api 前缀，走 /third/sportsbook/simulator
        """
        root = self.base_url.replace("/api", "")
        url = f"{root}/third/sportsbook/simulator/match/{match_id}/kickoff"
        return self._parse(self._session.post(url, json={"homeScore": home_score, "awayScore": away_score}))

    def reset_match(self, match_id: int | str) -> dict[str, Any]:
        """DEV 重置比赛状态。"""
        root = self.base_url.replace("/api", "")
        url = f"{root}/third/sportsbook/simulator/match/{match_id}/reset"
        return self._parse(self._session.post(url, json={}))

    def get_sports_orders(self) -> dict[str, Any]:
        """查询体育注单列表。"""
        url = f"{self.base_url}/sportsbook/order/list?pageNum=1&pageSize=20"
        return self._parse(self._session.get(url))

    def get_lottery_orders(self) -> dict[str, Any]:
        """查询彩票注单列表。"""
        url = f"{self.base_url}/lottery/order/list?pageNum=1&pageSize=50"
        return self._parse(self._session.get(url))

    def get_ledger(self) -> dict[str, Any]:
        """查询资金流水。"""
        url = f"{self.base_url}/wallet/ledger?pageNum=1&pageSize=20"
        return self._parse(self._session.get(url))

    def sync_token_from_page(self, page) -> None:
        """
        从浏览器 localStorage 同步 token 到 API 客户端

        使用场景：
            UI 登录成功后，用页面 token 调 API 校验，避免重复登录触发限流
        """
        token = page.evaluate("() => localStorage.getItem('sportbet:access_token') || ''")
        if token:
            self.set_token(token)
