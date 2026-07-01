"""Payment callback idempotency validation."""

from __future__ import annotations

import logging
import time
from typing import Any

from core.api_client import ApiClient
from db.db_client import DBClient
from utils.sign_util import payment_callback_sign

logger = logging.getLogger("sportbet-test.idempotency")


class IdempotencyValidator:
    def __init__(self, api: ApiClient, db: DBClient, secrets: dict[str, str]) -> None:
        self.api = api
        self.db = db
        self.secrets = secrets

    def count_recharge_ledger(self, order_no: str) -> int:
        return int(
            self.db.scalar(
                "SELECT COUNT(1) FROM wallet_ledger WHERE biz_order_no = %s AND biz_type = 'RECHARGE'",
                (order_no,),
            )
            or 0
        )

    def count_payment_callbacks(self, order_no: str) -> int:
        return int(
            self.db.scalar(
                "SELECT COUNT(1) FROM payment_callback WHERE order_no = %s",
                (order_no,),
            )
            or 0
        )

    def simulate_duplicate_callback(
        self,
        order_no: str,
        *,
        amount: float,
        third_order_no: str,
        callback_id: str | None = None,
    ) -> list[dict[str, Any]]:
        """Send the same payment callback twice; second must not double-credit."""
        merchant = self.secrets["merchant_no"]
        api_key = self.secrets["payment_api_key"]
        ts = str(int(time.time() * 1000))
        third = third_order_no or f"DUP_{ts}"
        body, _ = payment_callback_sign(
            api_key,
            merchant_no=merchant,
            order_no=order_no,
            third_order_no=third,
            amount=amount,
            timestamp=ts,
        )
        if callback_id:
            body["callbackId"] = callback_id

        responses: list[dict[str, Any]] = []
        ledger_before = self.count_recharge_ledger(order_no)

        for i in range(2):
            resp = self.api.post("/third/payment/callback", body=body, auth=False)
            responses.append(self.api.get_json(resp))
            logger.info("Duplicate callback attempt %s response=%s", i + 1, responses[-1])
            time.sleep(0.5)

        ledger_after = self.count_recharge_ledger(order_no)
        if ledger_after - ledger_before > 1:
            raise AssertionError(
                f"Idempotency violated: RECHARGE ledger grew by {ledger_after - ledger_before}"
            )
        return responses
