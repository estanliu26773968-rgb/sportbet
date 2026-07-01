"""Unified assertions driven only by JSON expectedResult."""

from __future__ import annotations

from decimal import Decimal
from typing import Any

import allure

from config import settings
from core.context import CaseContext
from core.parsers import ParsedExpected, count_banker_cards


def _close(actual: Decimal | None, expected: Decimal | None, field: str) -> None:
    assert actual is not None, f"{field} actual is None"
    assert expected is not None, f"{field} expected is None"
    diff = abs(actual - expected)
    assert diff <= settings.DECIMAL_TOLERANCE, f"{field}: actual={actual}, expected={expected}, diff={diff}"


@allure.step("Assert API order fields")
def assert_order_api(order_api: dict[str, Any], expected: ParsedExpected) -> None:
    if expected.settle_result:
        assert str(order_api.get("settleResult", "")).upper() == expected.settle_result.upper()
    if expected.net_amount is not None:
        _close(Decimal(str(order_api.get("netAmount", 0))), expected.net_amount, "netAmount")
    if expected.total_payout is not None or expected.win_amount is not None:
        target = expected.total_payout or expected.win_amount
        _close(Decimal(str(order_api.get("winAmount", 0))), target, "winAmount")
    if expected.total_stake is not None:
        _close(Decimal(str(order_api.get("totalStake", 0))), expected.total_stake, "totalStake")
    if expected.expect_settled_status:
        assert int(order_api.get("status", -1)) == 2


@allure.step("Assert DB order + finance chain")
def assert_db_finance(ctx: CaseContext, expected: ParsedExpected) -> None:
    order = ctx.order_row
    assert order is not None, "baccarat_bet_order row missing"

    round_row = ctx.round_row
    if expected.round_result and round_row:
        assert str(round_row.get("result", "")).upper() == expected.round_result.upper()

    if expected.settle_result:
        assert str(order.get("settle_result", "")).upper() == expected.settle_result.upper()

    if expected.net_amount is not None:
        _close(Decimal(str(order.get("net_amount", 0))), expected.net_amount, "net_amount")

    payout_target = expected.total_payout or expected.win_amount or expected.payout
    if payout_target is not None:
        _close(Decimal(str(order.get("win_amount", 0))), payout_target, "win_amount")

    if expected.total_stake is not None:
        _close(Decimal(str(order.get("total_stake", 0))), expected.total_stake, "total_stake")

    if expected.expect_outbox_freeze:
        assert ctx.outbox_freeze_count > 0, "event_outbox WALLET_FREEZE missing"
    if expected.expect_no_outbox_freeze:
        assert ctx.outbox_freeze_count == 0

    if expected.expect_frozen_status:
        assert int(order.get("status", -1)) == 1
        assert order.get("freeze_ledger_id") is not None

    if expected.expect_settled_status:
        assert int(order.get("status", -1)) == 2

    if expected.expect_cancelled_status:
        assert int(order.get("status", -1)) == 3

    if ctx.freeze_row and order.get("total_stake") is not None:
        _close(
            Decimal(str(ctx.freeze_row.get("amount", 0))),
            Decimal(str(order.get("total_stake", 0))),
            "freeze.amount=totalStake",
        )

    if ctx.settle_ledger and order.get("win_amount") is not None and expected.expect_casino_settle:
        _close(
            Decimal(str(ctx.settle_ledger.get("amount", 0))),
            Decimal(str(order.get("win_amount", 0))),
            "ledger.settle=win_amount",
        )

    if expected.expect_casino_settle:
        assert ctx.outbox_settle_count > 0, "event_outbox CASINO_SETTLE missing"

    if expected.lucky_six is not None and round_row is not None:
        assert int(round_row.get("lucky_six", 0)) == (1 if expected.lucky_six else 0)

    if expected.banker_cards is not None:
        actual_cards = count_banker_cards(round_row)
        assert actual_cards == expected.banker_cards, f"bankerCards expected={expected.banker_cards}, actual={actual_cards}"

    if ctx.wallet_delta is not None and expected.net_amount is not None:
        _close(ctx.wallet_delta, expected.net_amount, "wallet_delta=netAmount")

    if expected.expect_balance_unchanged and ctx.balance_before is not None and ctx.balance_after is not None:
        _close(ctx.balance_after, ctx.balance_before, "balance unchanged")


@allure.step("Assert Lucky6 payout rules")
def assert_lucky6_rules(ctx: CaseContext, expected: ParsedExpected, stake: Decimal) -> None:
    round_row = ctx.round_row
    if round_row is None:
        return
    if int(round_row.get("lucky_six", 0)) != 1:
        return
    cards = count_banker_cards(round_row)
    if cards == 2:
        _close(Decimal(str(ctx.order_row.get("win_amount", 0))), stake * Decimal("13"), "Lucky6 2-card payout")
    elif cards == 3:
        _close(Decimal(str(ctx.order_row.get("win_amount", 0))), stake * Decimal("21"), "Lucky6 3-card payout")
