"""Parse input_data / expected_result text from JSON cases."""

from __future__ import annotations

import re
from dataclasses import dataclass, field
from decimal import Decimal
from typing import Any


AREA_PATTERN = re.compile(r"area\s*:\s*(\w+)\s*,\s*amount\s*:\s*([\d.]+)")
KV_PATTERN = re.compile(r"([\w.]+)\s*=\s*([^;]+)")
ASSIGN_PATTERN = re.compile(r"([\w.]+)\s*=\s*([^;，,]+)")
PAYOUT_AREA_PATTERN = re.compile(r"([\w_]+)区?payout\s*=\s*([\d.]+)")
CN_PAYOUT_PATTERN = re.compile(r"(庄|闲|和)区payout\s*=\s*([\d.]+)")

CN_AREA = {"庄": "BANKER", "闲": "PLAYER", "和": "TIE"}


@dataclass
class BetArea:
    area: str
    amount: Decimal


@dataclass
class ParsedInput:
    table_id: int | None = None
    debug_seed: int | None = None
    idempotent_key_template: str | None = None
    total_stake_hint: Decimal | None = None
    order_no_hint: str | None = None
    required_round_result: str | None = None
    requires_lucky_six: bool = False
    requires_banker_pair: bool = False
    requires_player_pair: bool = False
    requires_no_pair: bool = False
    lucky6_card_count: int | None = None
    bet_areas: list[BetArea] = field(default_factory=list)
    raw_fields: dict[str, str] = field(default_factory=dict)


@dataclass
class ParsedExpected:
    raw: str = ""
    round_result: str | None = None
    settle_result: str | None = None
    net_amount: Decimal | None = None
    total_payout: Decimal | None = None
    total_stake: Decimal | None = None
    win_amount: Decimal | None = None
    payout: Decimal | None = None
    order_status_text: str | None = None
    lucky_six: bool | None = None
    banker_pair: bool | None = None
    player_pair: bool | None = None
    banker_cards: int | None = None
    hit: bool | None = None
    expect_no_order: bool = False
    expect_no_outbox_freeze: bool = False
    expect_balance_unchanged: bool = False
    expect_duplicate_operation: bool = False
    expect_risk_blocked: bool = False
    expect_area_limit_exceeded: bool = False
    expect_order_status_error: bool = False
    expect_table_closed: bool = False
    expect_outbox_freeze: bool = False
    expect_casino_settle: bool = False
    expect_ledger_push: bool = False
    expect_ledger_lose: bool = False
    expect_frozen_status: bool = False
    expect_settled_status: bool = False
    expect_cancelled_status: bool = False
    expect_idempotent_same_order: bool = False
    area_payouts: dict[str, Decimal] = field(default_factory=dict)
    assignments: dict[str, str] = field(default_factory=dict)


def _decimal(value: str) -> Decimal | None:
    cleaned = re.sub(r"[^\d.\-]", "", value)
    if not cleaned:
        return None
    return Decimal(cleaned)


def _parse_bool(value: str) -> bool | None:
    v = value.strip().lower()
    if v in {"true", "1", "yes", "命中", "hit"}:
        return True
    if v in {"false", "0", "no", "未中"}:
        return False
    return None


def parse_input(raw: str | None) -> ParsedInput:
    parsed = ParsedInput()
    if not raw:
        return parsed

    for match in AREA_PATTERN.finditer(raw):
        parsed.bet_areas.append(BetArea(match.group(1), Decimal(match.group(2))))

    for match in KV_PATTERN.finditer(raw):
        key = match.group(1).strip()
        value = match.group(2).strip()
        parsed.raw_fields[key] = value
        if key == "tableId":
            parsed.table_id = int(value)
        elif key == "debugSeed":
            digits = re.sub(r"\D", "", value)
            parsed.debug_seed = int(digits) if digits else None
        elif key == "idempotentKey":
            parsed.idempotent_key_template = value
        elif key == "totalStake":
            parsed.total_stake_hint = _decimal(value)
        elif key == "orderNo":
            parsed.order_no_hint = value
        elif key == "amount" and not parsed.bet_areas:
            parsed.bet_areas.append(BetArea("BANKER", _decimal(value) or Decimal("100")))

    if "庄赢" in raw or "debugSeed庄赢" in raw or "庄7点闲5点" in raw:
        parsed.required_round_result = "BANKER"
    elif "闲赢" in raw or "闲8点庄3点" in raw:
        parsed.required_round_result = "PLAYER"
    elif "和局" in raw:
        parsed.required_round_result = "TIE"

    if "Lucky6" in raw or "LUCKY_6" in raw:
        parsed.requires_lucky_six = True
    if "2张" in raw or "2牌" in raw or "两牌" in raw:
        parsed.lucky6_card_count = 2
    if "3张" in raw or "3牌" in raw or "三牌" in raw:
        parsed.lucky6_card_count = 3
    if "庄对" in raw:
        parsed.requires_banker_pair = True
    if "闲对" in raw:
        parsed.requires_player_pair = True
    if "双对" in raw:
        parsed.requires_banker_pair = True
        parsed.requires_player_pair = True
    if "无对" in raw or "无庄对" in raw or "无闲对" in raw:
        parsed.requires_no_pair = True
    return parsed


def parse_expected(raw: str | None) -> ParsedExpected:
    expected = ParsedExpected(raw=raw or "")
    if not raw:
        return expected

    for match in PAYOUT_AREA_PATTERN.finditer(raw):
        expected.area_payouts[match.group(1).upper()] = Decimal(match.group(2))
    for match in CN_PAYOUT_PATTERN.finditer(raw):
        expected.area_payouts[CN_AREA.get(match.group(1), match.group(1))] = Decimal(match.group(2))

    for match in ASSIGN_PATTERN.finditer(raw):
        key = match.group(1).strip()
        value = re.sub(r"\(.*", "", match.group(2).strip()).strip()
        expected.assignments[key] = value
        if key.endswith(".result") or key == "result":
            expected.round_result = value
        if key == "settleResult":
            expected.settle_result = value
        elif key == "netAmount":
            expected.net_amount = _decimal(value)
        elif key == "totalPayout":
            expected.total_payout = _decimal(value)
        elif key == "totalStake":
            expected.total_stake = _decimal(value)
        elif key in {"win_amount", "winAmount"}:
            expected.win_amount = _decimal(value)
        elif key == "payout":
            expected.payout = _decimal(value)
        elif key == "status":
            expected.order_status_text = value
        elif key in {"lucky_six", "luckySix"}:
            expected.lucky_six = _parse_bool(value)
        elif key == "bankerPair":
            expected.banker_pair = _parse_bool(value)
        elif key == "playerPair":
            expected.player_pair = _parse_bool(value)
        elif key == "bankerCards":
            expected.banker_cards = int(re.sub(r"\D", "", value))
        elif key == "hit":
            expected.hit = _parse_bool(value)

    flags: list[tuple[str, str]] = [
        ("无baccarat_order", "expect_no_order"),
        ("无订单", "expect_no_order"),
        ("无Outbox FREEZE", "expect_no_outbox_freeze"),
        ("无Outbox", "expect_no_outbox_freeze"),
        ("余额不变", "expect_balance_unchanged"),
        ("DUPLICATE_OPERATION", "expect_duplicate_operation"),
        ("本局已下注", "expect_duplicate_operation"),
        ("ACCOUNT_FROZEN", "expect_risk_blocked"),
        ("AREA_LIMIT_EXCEEDED", "expect_area_limit_exceeded"),
        ("ORDER_STATUS_ERROR", "expect_order_status_error"),
        ("下注已截止", "expect_order_status_error"),
        ("TABLE_CLOSED", "expect_table_closed"),
        ("WALLET_FREEZE", "expect_outbox_freeze"),
        ("Outbox FREEZE", "expect_outbox_freeze"),
        ("CASINO_SETTLE", "expect_casino_settle"),
        ("settleType=PUSH", "expect_ledger_push"),
        ("Ledger settleType=PUSH", "expect_ledger_push"),
        ("settleType=LOSE", "expect_ledger_lose"),
        ("status=1(FROZEN", "expect_frozen_status"),
        ("FROZEN/PLAYING", "expect_frozen_status"),
        ("SETTLED", "expect_settled_status"),
        ("CANCELLED", "expect_cancelled_status"),
        ("相同orderNo", "expect_idempotent_same_order"),
        ("无重复订单", "expect_idempotent_same_order"),
    ]
    for needle, attr in flags:
        if needle in raw:
            setattr(expected, attr, True)
    return expected


def count_banker_cards(round_row: dict[str, Any] | None) -> int | None:
    if not round_row:
        return None
    cards_json = round_row.get("cards_json")
    if not cards_json:
        return None
    if isinstance(cards_json, str):
        import json

        cards_json = json.loads(cards_json)
    banker = cards_json.get("banker") if isinstance(cards_json, dict) else None
    return len(banker) if isinstance(banker, list) else None
