 """Payment domain API wrappers."""

from __future__ import annotations

import time
import uuid
from typing import Any

from core.api_client import ApiClient
from core.context import ContextMemory
from utils.sign_util import payment_callback_sign


class PaymentApi:
    def __init__(self, client: ApiClient, ctx: ContextMemory, secrets: dict[str, str]) -> None:
        self.client = client
        self.ctx = ctx
        self.secrets = secrets

    def recharge(self, amount: float, channel_code: str = "ALIPAY") -> dict[str, Any]:
        body = {
            "channelCode": channel_code,
            "amount": amount,
            "idempotentKey": f"PY_{uuid.uuid4().hex[:16]}",
        }
        resp = self.client.post("/api/payment/recharge", body=body)
        data = self.client.get_json(resp)
        if resp.status_code == 200 and data.get("code") == 0:
            order_no = data["data"]["orderNo"]
            self.ctx.update({
                "order_no": order_no,
                "recharge_order_no": order_no,
                "recharge_amount": amount,
            })
        return data

    def deposit(self, amount: float, currency: str = "CNY", channel: str = "BANK") -> dict[str, Any]:
        body = {"amount": amount, "currency": currency, "channel": channel}
        resp = self.client.post("/api/payment/deposit", body=body)
        data = self.client.get_json(resp)
        if resp.status_code == 200 and data.get("code") == 0:
            order_no = data["data"]["orderNo"]
            self.ctx.update({
                "order_no": order_no,
                "deposit_order_no": order_no,
                "deposit_amount": amount,
            })
        return data

    def withdraw(self, amount: float) -> dict[str, Any]:
        resp = self.client.post("/api/payment/withdraw", body={"amount": amount})
        return self.client.get_json(resp)

    def deposit_history(self, page_num: int = 1, page_size: int = 20) -> dict[str, Any]:
        resp = self.client.get(
            "/api/payment/deposit/history",
            params={"pageNum": page_num, "pageSize": page_size},
        )
        return self.client.get_json(resp)

    def withdraw_history(self, page_num: int = 1, page_size: int = 20) -> dict[str, Any]:
        resp = self.client.get(
            "/api/payment/withdraw/history",
            params={"pageNum": page_num, "pageSize": page_size},
        )
        return self.client.get_json(resp)

    def callback_success(self, order_no: str | None = None, amount: float | None = None) -> dict[str, Any]:
        order = order_no or self.ctx.order_no
        amt = amount or self.ctx.get("recharge_amount", 100)
        third = f"PYTEST_{int(time.time() * 1000)}"
        body, _ = payment_callback_sign(
            self.secrets["payment_api_key"],
            merchant_no=self.secrets["merchant_no"],
            order_no=order,
            third_order_no=third,
            amount=amt,
        )
        self.ctx.set("third_order_no", third)
        resp = self.client.post("/third/payment/callback", body=body, auth=False)
        return self.client.get_json(resp)
