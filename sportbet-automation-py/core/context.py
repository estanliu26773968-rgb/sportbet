"""Execution context for a single test case run."""

from __future__ import annotations

from dataclasses import dataclass, field
from decimal import Decimal
from typing import Any

from db.mysql_client import TestUser


@dataclass
class CaseContext:
    case_id: str
    user: TestUser | None = None
    table_id: int = 70001
    round_id: int | None = None
    order_no: str | None = None
    order_api: dict[str, Any] = field(default_factory=dict)
    order_row: dict[str, Any] | None = None
    round_row: dict[str, Any] | None = None
    freeze_row: dict[str, Any] | None = None
    settle_ledger: dict[str, Any] | None = None
    outbox_freeze_count: int = 0
    outbox_settle_count: int = 0
    balance_before: Decimal | None = None
    balance_after: Decimal | None = None
    bet_response: dict[str, Any] = field(default_factory=dict)

    @property
    def wallet_delta(self) -> Decimal | None:
        if self.balance_before is None or self.balance_after is None:
            return None
        return self.balance_after - self.balance_before
