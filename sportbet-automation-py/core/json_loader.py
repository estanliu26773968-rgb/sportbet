"""Pydantic models and JSON test case loader."""

from __future__ import annotations

import json
import os
from functools import lru_cache
from typing import Iterator

from pydantic import BaseModel, ConfigDict, Field

from config import settings


class TestCaseModel(BaseModel):
    model_config = ConfigDict(populate_by_name=True)

    case_id: str = Field(alias="用例ID")
    module: str = Field(alias="模块")
    scenario: str = Field(alias="场景")
    precondition: str = Field(alias="前置条件")
    steps: str = Field(alias="测试步骤")
    input_data: str = Field(alias="输入数据")
    expected_result: str = Field(alias="预期结果")
    priority: str = Field(alias="优先级")
    group_id: str = ""
    group_name: str = ""

    @property
    def display_name(self) -> str:
        return f"{self.case_id} [{self.priority}] {self.scenario}"


class TestGroupModel(BaseModel):
    group_id: str = Field(alias="groupId")
    group_name: str = Field(alias="groupName")
    cases: list[TestCaseModel] = Field(default_factory=list)


class TestCaseDocument(BaseModel):
    groups: list[TestGroupModel] = Field(default_factory=list)


@lru_cache(maxsize=1)
def load_document() -> TestCaseDocument:
    path = settings.TESTCASES_JSON
    with path.open("r", encoding="utf-8") as f:
        raw = json.load(f)
    doc = TestCaseDocument.model_validate(raw)
    for group in doc.groups:
        for case in group.cases:
            case.group_id = group.group_id
            case.group_name = group.group_name
    return doc


def _priority_rank(priority: str) -> int:
    if priority.upper() == "P0":
        return 0
    if priority.upper() == "P1":
        return 1
    return 2


def _prefix_from_group(group: str) -> str:
    g = group.upper()
    mapping = {
        "G01": "BC",
        "G02": "L6",
        "G03": "FF",
        "G04": "EX",
        "P0": "BC",
        "BACCARAT": "BC",
        "LUCKY6": "L6",
        "FINANCE": "FF",
        "RISK": "EX",
        "EX": "EX",
    }
    return mapping.get(g, "")


def load_cases(
    *,
    prefix: str | None = None,
    case_id: str | None = None,
    group: str | None = None,
    priority: str | None = None,
) -> list[TestCaseModel]:
    case_id = case_id or os.getenv("SPORTBET_CASE_ID", "").strip()
    group = group or os.getenv("SPORTBET_GROUP", "").strip()
    priority = priority or os.getenv("SPORTBET_PRIORITY", "").strip()

    cases: list[TestCaseModel] = []
    for group_obj in load_document().groups:
        cases.extend(group_obj.cases)

    if case_id:
        cases = [c for c in cases if c.case_id.upper() == case_id.upper()]
    if group:
        g = group.upper()
        if g.startswith("P") and g[1:].isdigit():
            cases = [c for c in cases if c.priority.upper() == g]
        else:
            prefix_hint = _prefix_from_group(g)
            cases = [
                c
                for c in cases
                if c.group_id.upper() == g
                or (c.group_name and g in c.group_name.upper())
                or (prefix_hint and c.case_id.startswith(prefix_hint))
            ]
    if priority:
        cases = [c for c in cases if c.priority.upper() == priority.upper()]
    if prefix:
        cases = [c for c in cases if c.case_id.startswith(prefix)]

    cases.sort(key=lambda c: (_priority_rank(c.priority), c.case_id))
    return cases


def load_case_by_id(case_id: str) -> TestCaseModel:
    matches = load_cases(case_id=case_id)
    if not matches:
        raise LookupError(f"Case {case_id} not found in testcases.json")
    return matches[0]


def iter_parametrize(prefix: str) -> Iterator[tuple[TestCaseModel, str]]:
    for case in load_cases(prefix=prefix):
        yield case, case.case_id
