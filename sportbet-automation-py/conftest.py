"""Pytest fixtures and dynamic markers."""

from __future__ import annotations

import pytest

from core.executor import CaseExecutor
from core.json_loader import TestCaseModel, load_cases


@pytest.fixture(scope="session")
def executor() -> CaseExecutor:
    return CaseExecutor()


def _apply_allure_labels(case: TestCaseModel) -> None:
    import allure

    allure.dynamic.feature(case.group_name or case.module)
    allure.dynamic.story(case.scenario)
    allure.dynamic.title(case.display_name)
    allure.dynamic.label("caseId", case.case_id)
    allure.dynamic.label("groupId", case.group_id)
    severity = "blocker" if case.priority.upper() == "P0" else "normal"
    allure.dynamic.severity(severity)


@pytest.fixture
def run_case(executor: CaseExecutor):
    def _run(case: TestCaseModel):
        _apply_allure_labels(case)
        return executor.run(case)

    return _run


def pytest_collection_modifyitems(config, items):
    for item in items:
        case_id = _extract_case_id(item)
        if not case_id:
            continue
        cases = load_cases(case_id=case_id)
        if not cases:
            continue
        priority = cases[0].priority.upper()
        if priority == "P0":
            item.add_marker(pytest.mark.P0)
        elif priority == "P1":
            item.add_marker(pytest.mark.P1)


def _extract_case_id(item) -> str | None:
    if hasattr(item, "callspec") and item.callspec and "case" in item.callspec.params:
        case = item.callspec.params["case"]
        if isinstance(case, TestCaseModel):
            return case.case_id
    name = item.name
    for token in ("BC-", "L6-", "FF-", "EX-"):
        idx = name.find(token)
        if idx >= 0:
            return name[idx : idx + 6]
    return None
