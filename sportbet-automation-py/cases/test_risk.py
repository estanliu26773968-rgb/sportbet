"""Risk / exception JSON-driven tests."""

from __future__ import annotations

import allure
import pytest

from core.executor import CaseExecutor
from core.json_loader import TestCaseModel, load_cases


@pytest.mark.risk
@pytest.mark.parametrize(
    "case",
    load_cases(prefix="EX-"),
    ids=lambda c: c.case_id,
)
def test_risk_case(case: TestCaseModel, executor: CaseExecutor):
    allure.dynamic.feature(case.group_name)
    allure.dynamic.story(case.scenario)
    allure.dynamic.severity("blocker" if case.priority == "P0" else "normal")
    executor.run(case)
