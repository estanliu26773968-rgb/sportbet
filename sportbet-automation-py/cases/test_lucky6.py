"""Lucky6 side bet JSON-driven tests."""

from __future__ import annotations

import allure
import pytest

from core.executor import CaseExecutor
from core.json_loader import TestCaseModel, load_cases


@pytest.mark.lucky6
@pytest.mark.parametrize(
    "case",
    load_cases(prefix="L6-"),
    ids=lambda c: c.case_id,
)
def test_lucky6_case(case: TestCaseModel, executor: CaseExecutor):
    allure.dynamic.feature(case.group_name)
    allure.dynamic.story(case.scenario)
    allure.dynamic.severity("blocker" if case.priority == "P0" else "normal")
    ctx = executor.run(case)
    if ctx.round_row is not None:
        assert "lucky_six" in ctx.round_row
