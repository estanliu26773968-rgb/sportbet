"""Fund flow JSON-driven tests (freeze → ledger → settle)."""

from __future__ import annotations

import allure
import pytest

from core.executor import CaseExecutor
from core.json_loader import TestCaseModel, load_cases


@pytest.mark.finance
@pytest.mark.parametrize(
    "case",
    load_cases(prefix="FF-"),
    ids=lambda c: c.case_id,
)
def test_finance_case(case: TestCaseModel, executor: CaseExecutor):
    allure.dynamic.feature(case.group_name)
    allure.dynamic.story(case.scenario)
    allure.dynamic.severity("blocker" if case.priority == "P0" else "normal")
    ctx = executor.run(case)
    assert ctx.freeze_row is not None, "wallet_freeze record required"
    assert ctx.outbox_freeze_count > 0, "event_outbox WALLET_FREEZE required"
