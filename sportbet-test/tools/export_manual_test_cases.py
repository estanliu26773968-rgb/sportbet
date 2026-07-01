#!/usr/bin/env python3
"""Export manual acceptance test cases JSON to Excel."""

from __future__ import annotations

import json
from pathlib import Path

from openpyxl import Workbook
from openpyxl.styles import Alignment, Font, PatternFill
from openpyxl.utils import get_column_letter

ROOT = Path(__file__).resolve().parents[2]
JSON_PATH = ROOT / "docs" / "manual_acceptance_test_cases.json"
XLSX_PATH = ROOT / "docs" / "manual_acceptance_test_cases.xlsx"

HEADERS = [
    "用例ID",
    "模块",
    "用例名称",
    "优先级",
    "关联接口",
    "前置条件",
    "操作步骤",
    "预期结果",
    "实际结果",
    "测试结论(PASS/FAIL/阻塞)",
    "执行人",
    "执行日期",
    "缺陷ID",
    "备注",
    "标签",
]

COLUMN_WIDTHS = [14, 10, 22, 8, 36, 28, 48, 36, 24, 18, 10, 14, 10, 20, 18]


def format_list(items: list[str], numbered: bool = True) -> str:
    lines = []
    for i, item in enumerate(items, start=1):
        prefix = f"{i}. " if numbered else "- "
        lines.append(f"{prefix}{item}")
    return "\n".join(lines)


def style_header(ws, row: int = 1) -> None:
    fill = PatternFill("solid", fgColor="1F4E79")
    font = Font(color="FFFFFF", bold=True)
    for col in range(1, len(HEADERS) + 1):
        cell = ws.cell(row=row, column=col)
        cell.fill = fill
        cell.font = font
        cell.alignment = Alignment(horizontal="center", vertical="center", wrap_text=True)


def auto_filter_and_freeze(ws) -> None:
    ws.auto_filter.ref = f"A1:{get_column_letter(len(HEADERS))}1"
    ws.freeze_panes = "A2"


def write_environment_sheet(wb: Workbook, data: dict) -> None:
    ws = wb.create_sheet("测试环境", 0)
    meta = data.get("meta", {})
    env = data.get("environment", {})

    rows = [
        ["项目", "说明"],
        ["文档标题", meta.get("title", "")],
        ["版本", meta.get("version", "")],
        ["类型", "手工验收（非自动化）"],
        ["后端地址", meta.get("backendUrl", "")],
        ["前端地址", meta.get("frontendUrl", "")],
        ["Swagger", meta.get("swaggerUrl", "")],
        ["WebSocket", meta.get("websocketUrl", "")],
        ["", ""],
        ["环境前置条件", ""],
    ]
    for item in env.get("prerequisites", []):
        rows.append(["", item])

    rows.append(["", ""])
    rows.append(["建议执行顺序", ""])
    for idx, case_id in enumerate(env.get("recommendedOrder", []), start=1):
        rows.append([str(idx), case_id])

    for r_idx, row in enumerate(rows, start=1):
        for c_idx, value in enumerate(row, start=1):
            cell = ws.cell(row=r_idx, column=c_idx, value=value)
            cell.alignment = Alignment(wrap_text=True, vertical="top")
            if r_idx == 1:
                cell.font = Font(bold=True)
                cell.fill = PatternFill("solid", fgColor="D9E1F2")

    ws.column_dimensions["A"].width = 18
    ws.column_dimensions["B"].width = 80


def write_overview_sheet(wb: Workbook, cases: list[dict]) -> None:
    ws = wb.create_sheet("模块总览", 1)
    headers = ["模块", "用例数", "P0", "P1", "P2", "用例ID列表"]
    for col, header in enumerate(headers, start=1):
        ws.cell(row=1, column=col, value=header)

    style_header(ws)

    modules: dict[str, dict] = {}
    for case in cases:
        module = case.get("module", "")
        bucket = modules.setdefault(
            module,
            {"count": 0, "P0": 0, "P1": 0, "P2": 0, "ids": []},
        )
        bucket["count"] += 1
        priority = case.get("priority", "")
        if priority in bucket:
            bucket[priority] += 1
        bucket["ids"].append(case.get("id", ""))

    row = 2
    for module, info in modules.items():
        ws.cell(row=row, column=1, value=module)
        ws.cell(row=row, column=2, value=info["count"])
        ws.cell(row=row, column=3, value=info["P0"])
        ws.cell(row=row, column=4, value=info["P1"])
        ws.cell(row=row, column=5, value=info["P2"])
        ws.cell(row=row, column=6, value=", ".join(info["ids"]))
        row += 1

    for col, width in enumerate([12, 8, 8, 8, 8, 60], start=1):
        ws.column_dimensions[get_column_letter(col)].width = width
    auto_filter_and_freeze(ws)


def write_cases_sheet(wb: Workbook, cases: list[dict]) -> None:
    ws = wb.create_sheet("测试用例", 2)

    for col, header in enumerate(HEADERS, start=1):
        ws.cell(row=1, column=col, value=header)
    style_header(ws)

    wrap = Alignment(wrap_text=True, vertical="top")

    for row_idx, case in enumerate(cases, start=2):
        execution = case.get("execution", {})
        values = [
            case.get("id", ""),
            case.get("module", ""),
            case.get("name", ""),
            case.get("priority", ""),
            "\n".join(case.get("apis", [])),
            case.get("preconditions", ""),
            format_list(case.get("steps", [])),
            format_list(case.get("expectedResults", [])),
            execution.get("actualResult", ""),
            execution.get("conclusion", ""),
            execution.get("executor", ""),
            execution.get("executedAt", ""),
            execution.get("defectId", ""),
            execution.get("remark", ""),
            ", ".join(case.get("tags", [])),
        ]
        for col_idx, value in enumerate(values, start=1):
            cell = ws.cell(row=row_idx, column=col_idx, value=value)
            cell.alignment = wrap

    for col, width in enumerate(COLUMN_WIDTHS, start=1):
        ws.column_dimensions[get_column_letter(col)].width = width

    auto_filter_and_freeze(ws)


def main() -> None:
    with JSON_PATH.open("r", encoding="utf-8") as f:
        data = json.load(f)

    cases = data.get("testCases", [])
    wb = Workbook()
    wb.remove(wb.active)

    write_environment_sheet(wb, data)
    write_overview_sheet(wb, cases)
    write_cases_sheet(wb, cases)

    wb.save(XLSX_PATH)
    print(f"Exported {len(cases)} cases to {XLSX_PATH}")


if __name__ == "__main__":
    main()
