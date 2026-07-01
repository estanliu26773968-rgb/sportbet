"""MySQL client for SportBet automation."""

from __future__ import annotations

from dataclasses import dataclass
from decimal import Decimal
from typing import Any
from uuid import uuid4

import pymysql
from pymysql.cursors import DictCursor

from client.auth_client import AuthClient
from config import settings
from db import queries
from utils.logger import logger


@dataclass
class TestUser:
    user_id: int
    username: str
    password: str
    token: str


class MySQLClient:
    def __init__(self) -> None:
        self._conn = pymysql.connect(**settings.jdbc_config(), cursorclass=DictCursor)

    def close(self) -> None:
        self._conn.close()

    def __enter__(self) -> MySQLClient:
        return self

    def __exit__(self, exc_type, exc, tb) -> None:
        self.close()

    def _fetchone(self, sql: str, params: tuple[Any, ...]) -> dict[str, Any] | None:
        with self._conn.cursor() as cur:
            cur.execute(sql, params)
            return cur.fetchone()

    def _fetchvalue(self, sql: str, params: tuple[Any, ...], key: str) -> Any:
        row = self._fetchone(sql, params)
        if not row:
            return None
        return row.get(key)

    def _execute(self, sql: str, params: tuple[Any, ...]) -> None:
        with self._conn.cursor() as cur:
            cur.execute(sql, params)

    def prepare_user(self, balance: Decimal | None = None) -> TestUser:
        balance = balance or settings.DEFAULT_WALLET_BALANCE
        suffix = uuid4().hex[:8]
        username = f"auto_{suffix}"
        password = "Test123456"
        phone = "139" + "".join(ch if ch.isdigit() else "0" for ch in suffix)[:8].ljust(8, "0")
        auth = AuthClient()
        auth.register(username, password, phone)
        login = auth.login(username, password)
        user_id = int(login["userId"])
        self.credit_wallet(user_id, balance)
        logger.info("Prepared user %s id=%s balance=%s", username, user_id, balance)
        return TestUser(user_id=user_id, username=username, password=password, token=login["accessToken"])

    def credit_wallet(self, user_id: int, balance: Decimal) -> None:
        self._execute(queries.CREDIT_WALLET, (balance, user_id))

    def available_balance(self, user_id: int) -> Decimal:
        value = self._fetchvalue(queries.WALLET_BALANCE, (user_id,), "available_balance")
        return Decimal(str(value or 0))

    def find_order(self, order_no: str) -> dict[str, Any] | None:
        return self._fetchone(queries.ORDER_BY_NO, (order_no,))

    def find_round(self, round_id: int) -> dict[str, Any] | None:
        return self._fetchone(queries.ROUND_BY_ID, (round_id,))

    def find_freeze(self, order_no: str) -> dict[str, Any] | None:
        return self._fetchone(queries.FREEZE_BY_ORDER, (order_no,))

    def find_settle_ledger(self, order_no: str) -> dict[str, Any] | None:
        return self._fetchone(queries.SETTLE_LEDGER_BY_ORDER, (order_no,))

    def count_outbox_freeze(self, order_no: str) -> int:
        return int(self._fetchvalue(queries.OUTBOX_FREEZE_COUNT, (order_no,), "cnt") or 0)

    def count_outbox_settle(self, order_no: str) -> int:
        return int(self._fetchvalue(queries.OUTBOX_SETTLE_COUNT, (order_no,), "cnt") or 0)

    def count_orders_by_user_round(self, user_id: int, round_id: int) -> int:
        return int(self._fetchvalue(queries.ORDERS_BY_USER_ROUND, (user_id, round_id), "cnt") or 0)
