"""Flow orchestration — fail-fast step execution with context."""

from __future__ import annotations

import json
import logging
from dataclasses import dataclass
from typing import Any, Callable

from common.exceptions import FlowStepError
from core.api_client import ApiClient
from core.context import ContextMemory
from engine.assert_engine import AssertEngine
from parser.case_parser import TestCase

logger = logging.getLogger("sportbet-test.flow")


@dataclass
class FlowStep:
    name: str
    action: Callable[[], Any]
    assert_fn: Callable[[Any], None] | None = None


class FlowEngine:
    """Execute ordered steps; any failure aborts the entire flow."""

    def __init__(
        self,
        api: ApiClient,
        ctx: ContextMemory,
        assert_engine: AssertEngine,
    ) -> None:
        self.api = api
        self.ctx = ctx
        self.assert_engine = assert_engine
        self._steps: list[FlowStep] = []

    def add_step(
        self,
        name: str,
        action: Callable[[], Any],
        assert_fn: Callable[[Any], None] | None = None,
    ) -> "FlowEngine":
        self._steps.append(FlowStep(name=name, action=action, assert_fn=assert_fn))
        return self

    def run(self) -> list[dict[str, Any]]:
        results: list[dict[str, Any]] = []
        for idx, step in enumerate(self._steps, 1):
            logger.info("Flow step %s/%s: %s", idx, len(self._steps), step.name)
            try:
                outcome = step.action()
                if step.assert_fn:
                    step.assert_fn(outcome)
                results.append({"step": step.name, "ok": True, "result": outcome})
            except Exception as exc:
                logger.error("Flow aborted at step '%s': %s", step.name, exc)
                results.append({"step": step.name, "ok": False, "error": str(exc)})
                raise FlowStepError(step.name, str(exc)) from exc
        return results

    def run_test_case(self, case: TestCase) -> dict[str, Any]:
        """Execute a single JSON test case with variable substitution."""
        saved_steps = list(self._steps)
        self._steps = []
        variables = self._build_variables()
        url = case.resolved_url(variables)
        headers = case.resolved_headers(variables)
        body = case.parse_body(variables)
        query = case.parse_query(variables)
        auth = "Authorization" in headers or (
            case.url.startswith("/api/") and "callback" not in case.url
        )

        def action() -> dict[str, Any]:
            resp = self.api.request(
                case.method,
                url,
                json_body=body,
                params=query or None,
                headers=headers,
                auth=auth and "Authorization" not in headers,
            )
            data = self.api.get_json(resp)
            self.assert_engine.assert_http_status(resp.status_code, case.expected_status, step=case.id)
            self.assert_engine.assert_expected_data(data, case.expected_data, step=case.id)
            if self.ctx.user_id and case.db_assert:
                self.assert_engine.assert_db_string(self.ctx.user_id, case.db_assert)
            return {"status": resp.status_code, "data": data}

        try:
            self.add_step(case.id, action)
            return self.run()[-1]
        finally:
            self._steps = saved_steps

    def _build_variables(self) -> dict[str, Any]:
        d = self.ctx.as_dict()
        mapping = {
            "userId": d.get("user_id", ""),
            "token": d.get("token", ""),
            "username": d.get("username", ""),
            "password": d.get("password", ""),
            "orderNo": d.get("order_no", ""),
            "rechargeOrderNo": d.get("recharge_order_no", ""),
            "betOrderNo": d.get("bet_order_no", ""),
            "sessionId": d.get("session_id", ""),
            "spinId": d.get("spin_id", ""),
            "agentInviteCode": d.get("agent_invite_code", ""),
            "withdrawNo": d.get("withdraw_no", ""),
            "thirdOrderNo": d.get("third_order_no", ""),
            "currentRoundNo": d.get("current_round_no", ""),
            "ledgerNo": d.get("ledger_no", ""),
            "matchId": d.get("match_id", ""),
            "oddsId": d.get("odds_id", ""),
            "cryptoAddress": d.get("crypto_address", ""),
            "txHash": d.get("tx_hash", ""),
        }
        return {k: v for k, v in mapping.items() if v != ""}
