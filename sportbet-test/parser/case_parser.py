"""Parse data/cases/*.json into executable case objects."""

from __future__ import annotations

import json
import re
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any


@dataclass
class TestCase:
    id: str
    module: str
    name: str
    priority: str
    api_name: str
    precondition: str
    url: str
    method: str
    headers: str
    param_type: str
    params: str
    expected_status: str
    expected_data: str
    db_assert: str = ""
    automation: bool = True
    tags: list[str] = field(default_factory=list)

    def resolved_params(self, variables: dict[str, Any]) -> str:
        text = self.params
        for key, value in variables.items():
            text = text.replace(f"{{{{{key}}}}}", str(value))
        return text

    def resolved_url(self, variables: dict[str, Any]) -> str:
        url = self.url
        for key, value in variables.items():
            url = url.replace(f"{{{{{key}}}}}", str(value))
        return url

    def resolved_headers(self, variables: dict[str, Any]) -> dict[str, str]:
        headers: dict[str, str] = {}
        for part in self.headers.split(";"):
            part = part.strip()
            if not part or ":" not in part:
                continue
            k, v = part.split(":", 1)
            k, v = k.strip(), v.strip()
            for key, value in variables.items():
                v = v.replace(f"{{{{{key}}}}}", str(value))
            headers[k] = v
        return headers

    def parse_body(self, variables: dict[str, Any]) -> dict | None:
        if self.param_type in ("None", "") or not self.params.strip():
            return None
        if self.param_type == "Query":
            return None
        raw = self.resolved_params(variables)
        try:
            return json.loads(raw)
        except json.JSONDecodeError:
            return None

    def parse_query(self, variables: dict[str, Any]) -> dict[str, str]:
        if self.param_type != "Query":
            return {}
        params: dict[str, str] = {}
        for pair in self.resolved_params(variables).split("&"):
            if "=" in pair:
                k, v = pair.split("=", 1)
                params[k.strip()] = v.strip()
        return params


class CaseParser:
    def __init__(self, cases_path: Path) -> None:
        self.cases_path = cases_path
        self._cases: list[TestCase] = []
        self._load()

    def _load(self) -> None:
        if self.cases_path.is_dir():
            json_files = sorted(self.cases_path.glob("*.json"))
        else:
            json_files = [self.cases_path]
        for json_file in json_files:
            data = json.loads(json_file.read_text(encoding="utf-8"))
            for item in data:
                self._cases.append(
                    TestCase(
                        id=item["ID"],
                        module=item["模块"],
                        name=item["用例名称"],
                        priority=item["优先级"],
                        api_name=item["接口名称"],
                        precondition=item["前置条件"],
                        url=item["请求URL"],
                        method=item["请求类型"],
                        headers=item.get("请求头", ""),
                        param_type=item.get("请求参数类型", "JSON"),
                        params=item.get("请求参数", ""),
                        expected_status=str(item.get("预期响应状态码", "200")),
                        expected_data=item.get("预期返回数据", ""),
                        db_assert=item.get("db_assert", ""),
                        automation=bool(item.get("automation", True)),
                        tags=list(item.get("tags", [])),
                    )
                )

    @property
    def cases(self) -> list[TestCase]:
        return self._cases

    def filter(
        self,
        *,
        tags: list[str] | None = None,
        module: str | None = None,
        priority: str | None = None,
        automation_only: bool = False,
        case_id: str | None = None,
    ) -> list[TestCase]:
        result = self._cases
        if case_id:
            return [c for c in result if c.id == case_id]
        if module:
            result = [c for c in result if c.module == module]
        if priority:
            result = [c for c in result if c.priority == priority]
        if automation_only:
            result = [c for c in result if c.automation]
        if tags:
            tag_set = set(tags)
            result = [c for c in result if tag_set.intersection(c.tags)]
        return result

    def smoke_flow_ids(self) -> list[str]:
        """Ordered smoke-related case IDs for JSON-driven steps."""
        order = [
            "TC-AUTH-001", "TC-AUTH-002", "TC-WALLET-001",
            "TC-PAY-002", "TC-PAY-003", "TC-PAY-016",
            "TC-SB-004", "TC-SB-005", "TC-SB-020",
            "TC-PAY-005",
        ]
        existing = {c.id for c in self._cases}
        return [cid for cid in order if cid in existing]
