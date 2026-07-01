"""Wallet domain API wrappers."""

from __future__ import annotations

from typing import Any

from core.api_client import ApiClient
from core.context import ContextMemory


class WalletApi:
    def __init__(self, client: ApiClient, ctx: ContextMemory) -> None:
        self.client = client
        self.ctx = ctx

    def balance(self, account_type: str = "FIAT", currency: str = "CNY") -> dict[str, Any]:
        body = {
            "userId": self.ctx.user_id,
            "accountType": account_type,
            "currency": currency,
        }
        resp = self.client.post("/api/wallet/balance", body=body)
        data = self.client.get_json(resp)
        if resp.status_code == 200 and data.get("code") == 0:
            acct = data.get("data") or {}
            self.ctx.set("wallet_id", acct.get("accountId"))
            self.ctx.set("available_balance", acct.get("availableBalance"))
        return data

    def ledger_history(self, page: int = 1, size: int = 20) -> dict[str, Any]:
        resp = self.client.get("/api/wallet/ledger/history", params={"page": page, "size": size})
        return self.client.get_json(resp)
