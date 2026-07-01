"""Baccarat base play JSON-driven tests."""

from __future__ import annotations

import allure
import pytest

from core.executor import CaseExecutor
from core.json_loader import TestCaseModel, load_case_by_id, load_cases


@pytest.mark.baccarat
@pytest.mark.parametrize(
    "case",
    load_cases(prefix="BC-"),
    ids=lambda c: c.case_id,
)
def test_baccarat_case(case: TestCaseModel, executor: CaseExecutor):
    allure.dynamic.feature(case.group_name)
    allure.dynamic.story(case.scenario)
    allure.dynamic.severity("blocker" if case.priority == "P0" else "normal")
    ctx = executor.run(case)
    assert ctx.order_no, "orderNo should exist"
    assert ctx.order_row is not None


@pytest.mark.baccarat
@pytest.mark.P0
@allure.feature("百家乐基础玩法测试用例")
@allure.story("庄赢-仅庄主注派彩")
@allure.severity(allure.severity_level.BLOCKER)
def test_bc001_banker_win_example(executor: CaseExecutor):
    """BC-001 complete E2E example: bet → freeze → settle → DB/outbox assertions."""
    case = load_case_by_id("BC-001")
    ctx = executor.run(case)
    assert ctx.order_no.startswith("BB")
    assert ctx.order_row is not None
    assert int(ctx.order_row["status"]) == 2
    assert ctx.freeze_row is not None
    assert ctx.outbox_freeze_count > 0
