"""JSON-driven case execution engine."""

from __future__ import annotations

import json
import time
from decimal import Decimal

import allure

from client.baccarat_client import BaccaratClient
from config import settings
from core.assertion import assert_db_finance, assert_lucky6_rules, assert_order_api
from core.context import CaseContext
from core.json_loader import TestCaseModel
from core.parsers import count_banker_cards, parse_expected, parse_input
from core.retry import is_retryable_bet_code, poll_value
from db.mysql_client import MySQLClient
from utils.idempotent import for_case, stable_for_case
from utils.logger import logger


class CaseExecutor:
    def run(self, case: TestCaseModel) -> CaseContext:
        case_id = case.case_id
        if case_id.startswith("EX-"):
            return self._run_risk(case)
        return self._run_bet_scenario(case)

    def _run_bet_scenario(self, case: TestCaseModel) -> CaseContext:
        parsed_input = parse_input(case.input_data)
        expected = parse_expected(case.expected_result)
        table_id = parsed_input.table_id or settings.DEFAULT_TABLE_ID
        idem_base = for_case(case.case_id, parsed_input.idempotent_key_template)

        bet_areas = [
            BaccaratClient.bet_area(area.area, area.amount)
            for area in parsed_input.bet_areas
        ] or [BaccaratClient.bet_area("BANKER", Decimal("100"))]

        with MySQLClient() as db:
            user = db.prepare_user()
            api = BaccaratClient(user.token)
            balance_before = db.available_balance(user.user_id)

            for attempt in range(1, settings.OUTCOME_RETRY_MAX + 1):
                with allure.step(f"Bet attempt {attempt}"):
                    round_info = api.get_round(table_id)
                    ctx = CaseContext(case_id=case.case_id, user=user, table_id=table_id)
                    ctx.balance_before = balance_before

                    bet_resp = api.place_bet(
                        table_id,
                        bet_areas,
                        f"{idem_base}-a{attempt}",
                        parsed_input.debug_seed,
                    )
                    code = int(bet_resp.get("code", 0))
                    message = str(bet_resp.get("message", ""))
                    ctx.bet_response = bet_resp

                    if code != 0:
                        if is_retryable_bet_code(code, message):
                            logger.info("Retryable bet error code=%s msg=%s", code, message)
                            time.sleep(settings.POLL_INTERVAL_SEC)
                            continue
                        raise AssertionError(f"Bet failed code={code}, message={message}, body={bet_resp}")

                    data = bet_resp.get("data") or {}
                    order_no = str(data.get("orderNo"))
                    ctx.order_no = order_no

                    order_row = poll_value(
                        lambda: _settled_order(db, order_no),
                        f"Order not settled in time: {order_no}",
                        settings.SETTLEMENT_WAIT_MAX_SEC,
                    )
                    ctx.order_row = order_row
                    round_id = int(order_row["round_id"])
                    ctx.round_id = round_id
                    ctx.round_row = db.find_round(round_id)

                    if not self._matches_outcome(ctx.round_row, parsed_input):
                        result = (ctx.round_row or {}).get("result")
                        allure.attach(
                            f"attempt={attempt}, result={result}",
                            name="outcome mismatch",
                            attachment_type=allure.attachment_type.TEXT,
                        )
                        user = db.prepare_user()
                        api = BaccaratClient(user.token)
                        balance_before = db.available_balance(user.user_id)
                        continue

                    ctx.order_api = api.get_order(order_no)
                    ctx.freeze_row = db.find_freeze(order_no)
                    ctx.settle_ledger = db.find_settle_ledger(order_no)
                    ctx.outbox_freeze_count = db.count_outbox_freeze(order_no)
                    ctx.outbox_settle_count = db.count_outbox_settle(order_no)
                    ctx.balance_after = db.available_balance(user.user_id)

                    assert_order_api(ctx.order_api, expected)
                    assert_db_finance(ctx, expected)

                    if case.case_id.startswith("L6-"):
                        stake = Decimal(str(order_row.get("total_stake", 0)))
                        assert_lucky6_rules(ctx, expected, stake)

                    return ctx

            raise AssertionError(
                f"Unable to reach required round outcome for {case.case_id} "
                f"after {settings.OUTCOME_RETRY_MAX} attempts"
            )

    def _run_risk(self, case: TestCaseModel) -> CaseContext:
        parsed_input = parse_input(case.input_data)
        expected = parse_expected(case.expected_result)
        table_id = parsed_input.table_id or settings.DEFAULT_TABLE_ID
        ctx = CaseContext(case_id=case.case_id, table_id=table_id)

        with MySQLClient() as db:
            if case.case_id == "EX-008" or "余额不足" in case.expected_result:
                return self._risk_insufficient_balance(db, api_table=table_id, case=case, parsed_input=parsed_input, expected=expected, ctx=ctx)
            if case.case_id == "EX-003" or expected.expect_idempotent_same_order:
                return self._risk_idempotent(db, table_id, case, parsed_input, ctx)
            if case.case_id == "EX-004" or expected.expect_duplicate_operation:
                return self._risk_duplicate_round_bet(db, table_id, case, parsed_input, ctx)
            return self._risk_generic_negative(db, table_id, case, parsed_input, expected, ctx)

    def _risk_insufficient_balance(self, db, *, api_table, case, parsed_input, expected, ctx):
        user = db.prepare_user(Decimal("10"))
        api = BaccaratClient(user.token)
        ctx.user = user
        ctx.balance_before = db.available_balance(user.user_id)
        bet_areas = self._areas(parsed_input)
        resp = api.place_bet(api_table, bet_areas, for_case(case.case_id, None), parsed_input.debug_seed)
        ctx.bet_response = resp
        assert int(resp.get("code", -1)) != 0
        order_no = (resp.get("data") or {}).get("orderNo")
        if order_no:
            assert db.find_order(str(order_no)) is None
        ctx.balance_after = db.available_balance(user.user_id)
        if expected.expect_balance_unchanged:
            assert ctx.balance_after == ctx.balance_before
        return ctx

    def _risk_idempotent(self, db, table_id, case, parsed_input, ctx):
        user = db.prepare_user()
        api = BaccaratClient(user.token)
        key = stable_for_case(case.case_id)
        bet_areas = self._areas(parsed_input)
        first = api.place_bet(table_id, bet_areas, key, parsed_input.debug_seed)
        second = api.place_bet(table_id, bet_areas, key, parsed_input.debug_seed)
        assert int(first.get("code", -1)) == 0
        assert int(second.get("code", -1)) == 0
        d1 = first.get("data") or {}
        d2 = second.get("data") or {}
        assert d2.get("orderNo") == d1.get("orderNo")
        ctx.bet_response = second
        ctx.order_no = str(d2.get("orderNo"))
        return ctx

    def _risk_duplicate_round_bet(self, db, table_id, case, parsed_input, ctx):
        user = db.prepare_user()
        api = BaccaratClient(user.token)
        bet_areas = self._areas(parsed_input)
        first = api.place_bet(table_id, bet_areas, for_case(case.case_id, "A"), parsed_input.debug_seed)
        assert int(first.get("code", -1)) == 0
        second = api.place_bet(table_id, bet_areas, for_case(case.case_id, "B"), parsed_input.debug_seed)
        assert int(second.get("code", -1)) != 0
        ctx.bet_response = second
        return ctx

    def _risk_generic_negative(self, db, table_id, case, parsed_input, expected, ctx):
        user = db.prepare_user()
        api = BaccaratClient(user.token)
        bet_areas = self._areas(parsed_input)
        resp = api.place_bet(table_id, bet_areas, for_case(case.case_id, None), parsed_input.debug_seed)
        ctx.bet_response = resp
        if expected.expect_area_limit_exceeded or expected.expect_order_status_error or expected.expect_table_closed:
            assert int(resp.get("code", -1)) != 0
        return ctx

    @staticmethod
    def _areas(parsed_input):
        if parsed_input.bet_areas:
            return [BaccaratClient.bet_area(a.area, a.amount) for a in parsed_input.bet_areas]
        return [BaccaratClient.bet_area("BANKER", Decimal("100"))]

    @staticmethod
    def _matches_outcome(round_row: dict | None, parsed_input) -> bool:
        if round_row is None:
            return False
        if parsed_input.required_round_result:
            if str(round_row.get("result", "")).upper() != parsed_input.required_round_result.upper():
                return False
        if parsed_input.requires_lucky_six and int(round_row.get("lucky_six", 0)) != 1:
            return False
        if parsed_input.requires_banker_pair and int(round_row.get("banker_pair", 0)) != 1:
            return False
        if parsed_input.requires_player_pair and int(round_row.get("player_pair", 0)) != 1:
            return False
        if parsed_input.requires_no_pair and (
            int(round_row.get("banker_pair", 0)) == 1 or int(round_row.get("player_pair", 0)) == 1
        ):
            return False
        if parsed_input.lucky6_card_count is not None:
            cards = count_banker_cards(round_row)
            if cards != parsed_input.lucky6_card_count:
                return False
        return True


def _settled_order(db: MySQLClient, order_no: str):
    row = db.find_order(order_no)
    if row and int(row.get("status", 0)) in (2, 3):
        return row
    return None
