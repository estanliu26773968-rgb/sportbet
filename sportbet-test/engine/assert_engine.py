"""Unified assertion engine: API / DB / async."""

from __future__ import annotations

import logging
import re
from decimal import Decimal
from typing import Any, Callable

from common.async_wait_util import wait_for
from common.exceptions import AssertEngineError
from db.db_client import DBClient

logger = logging.getLogger("sportbet-test.assert")


class AssertEngine:
    def __init__(self, db: DBClient) -> None:
        self.db = db

    def assert_api_success(self, response_data: dict[str, Any], *, step: str = "") -> None:
        code = response_data.get("code")
        if code not in (0, 200, "SUCCESS"):
            raise AssertEngineError(
                f"{step} API biz code expected 0/SUCCESS, got {code}: {response_data.get('message')}"
            )

    def assert_http_status(self, status: int, expected: str | int, *, step: str = "") -> None:
        exp = int(expected)
        if status != exp:
            raise AssertEngineError(f"{step} HTTP status expected {exp}, got {status}")

    def assert_expected_data(self, data: dict[str, Any], expected: str, *, step: str = "") -> None:
        if not expected:
            return
        for clause in expected.split(";"):
            clause = clause.strip()
            if not clause:
                continue
            if clause.startswith("code=0"):
                self.assert_api_success(data, step=step)
            elif "非空" in clause:
                field = clause.replace("非空", "").strip()
                self._assert_field_not_empty(data, field, step)

    def _assert_field_not_empty(self, data: dict, dotted: str, step: str) -> None:
        parts = dotted.split(".")
        cur: Any = data
        for p in parts:
            if isinstance(cur, dict) and p in cur:
                cur = cur[p]
            else:
                raise AssertEngineError(f"{step} field {dotted} missing in response")
        if cur is None or cur == "":
            raise AssertEngineError(f"{step} field {dotted} is empty")

    def assert_wallet_balance(
        self,
        user_id: int,
        *,
        min_available: Decimal | float | None = None,
        account_type: str = "FIAT",
        currency: str = "CNY",
    ) -> Decimal:
        row = self.db.fetch_one(
            """
            SELECT available_balance, frozen_balance
            FROM wallet_account
            WHERE user_id = %s AND account_type = %s AND currency = %s
            LIMIT 1
            """,
            (user_id, account_type, currency),
        )
        if not row:
            raise AssertEngineError(f"wallet_account not found user_id={user_id}")
        available = Decimal(str(row["available_balance"]))
        if min_available is not None and available < Decimal(str(min_available)):
            raise AssertEngineError(
                f"available_balance {available} < expected min {min_available}"
            )
        return available

    def assert_ledger_exists(
        self,
        user_id: int,
        biz_type: str,
        *,
        biz_order_no: str | None = None,
        min_count: int = 1,
    ) -> int:
        if biz_order_no:
            cnt = self.db.scalar(
                """
                SELECT COUNT(1) FROM wallet_ledger
                WHERE user_id = %s AND biz_type = %s AND biz_order_no = %s
                """,
                (user_id, biz_type, biz_order_no),
            )
        else:
            cnt = self.db.scalar(
                "SELECT COUNT(1) FROM wallet_ledger WHERE user_id = %s AND biz_type = %s",
                (user_id, biz_type),
            )
        count = int(cnt or 0)
        if count < min_count:
            raise AssertEngineError(
                f"wallet_ledger {biz_type} count={count} < {min_count} user_id={user_id}"
            )
        return count

    def assert_bet_order_settled(self, order_no: str, *, expect_result: str | None = None) -> dict:
        row = self.db.fetch_one(
            "SELECT status, settle_result, actual_win, total_stake FROM bet_order WHERE order_no = %s",
            (order_no,),
        )
        if not row:
            raise AssertEngineError(f"bet_order not found: {order_no}")
        if row["status"] != 2:  # SETTLED
            raise AssertEngineError(f"bet_order {order_no} status={row['status']} expected SETTLED(2)")
        if expect_result and row.get("settle_result") != expect_result:
            raise AssertEngineError(
                f"bet_order settle_result={row.get('settle_result')} expected {expect_result}"
            )
        return row

    def assert_recharge_success(self, order_no: str) -> dict:
        row = self.db.fetch_one(
            "SELECT status, amount, ledger_id FROM recharge_order WHERE order_no = %s",
            (order_no,),
        )
        if not row:
            raise AssertEngineError(f"recharge_order not found: {order_no}")
        if row["status"] != 2:  # SUCCESS
            raise AssertEngineError(f"recharge_order status={row['status']} expected SUCCESS(2)")
        if not row.get("ledger_id"):
            raise AssertEngineError(f"recharge_order {order_no} ledger_id is null")
        return row

    def assert_ledger_balance_consistency(self, user_id: int, account_type: str = "FIAT") -> None:
        account = self.db.fetch_one(
            """
            SELECT id, available_balance, frozen_balance
            FROM wallet_account WHERE user_id = %s AND account_type = %s LIMIT 1
            """,
            (user_id, account_type),
        )
        if not account:
            raise AssertEngineError("wallet_account missing for consistency check")
        ledgers = self.db.fetch_all(
            """
            SELECT direction, amount FROM wallet_ledger
            WHERE user_id = %s ORDER BY created_at ASC, id ASC
            """,
            (user_id,),
        )
        available = Decimal("0")
        frozen = Decimal("0")
        for lg in ledgers:
            amt = Decimal(str(lg["amount"]))
            d = lg["direction"]
            if d == "IN":
                available += amt
            elif d == "OUT":
                available -= amt
            elif d == "FREEZE":
                available -= amt
                frozen += amt
            elif d == "UNFREEZE":
                available += amt
                frozen -= amt
        db_avail = Decimal(str(account["available_balance"]))
        db_frozen = Decimal(str(account["frozen_balance"]))
        if db_avail != available or db_frozen != frozen:
            raise AssertEngineError(
                f"ledger sum mismatch user={user_id}: "
                f"account=({db_avail},{db_frozen}) computed=({available},{frozen})"
            )

    def assert_db_string(self, user_id: int, db_assert: str) -> None:
        if not db_assert:
            return
        for clause in db_assert.split(";"):
            clause = clause.strip()
            if not clause or "=" not in clause:
                continue
            table_field, expected = clause.split("=", 1)
            expected = expected.strip()
            if "." not in table_field:
                continue
            table, field = table_field.split(".", 1)
            if table == "wallet_account" and "记录" in expected:
                cnt = self.db.scalar(
                    "SELECT COUNT(1) FROM wallet_account WHERE user_id = %s", (user_id,)
                )
                min_cnt = int(re.search(r">=(\d+)", expected).group(1)) if ">=" in expected else 1
                if int(cnt or 0) < min_cnt:
                    raise AssertEngineError(f"wallet_account count {cnt} < {min_cnt}")
            elif table in ("user_profile", "users"):
                key = "user_id" if table == "user_profile" else "id"
                val = self.db.scalar(
                    f"SELECT {field} FROM {table} WHERE {key} = %s LIMIT 1", (user_id,)
                )
                if str(val) != expected:
                    raise AssertEngineError(f"DB assert fail {clause}: got {val}")

    def wait_and_assert(
        self,
        condition_fn: Callable[[], bool],
        *,
        timeout: float = 15,
        interval: float = 0.5,
        description: str = "async settlement",
    ) -> None:
        wait_for(condition_fn, timeout=timeout, interval=interval, description=description)
