"""
彩票模块 — LOT-007 预览数量
"""

import pytest

from pages.lottery_page import LotteryPage


@pytest.mark.lottery
def test_lot007_preview_count(authenticated_page, lottery_page: LotteryPage, page):
    """用例编号：LOT-007 — 粘贴行数与预览可导入数一致。"""
    lines = [f"{str(i + 1).zfill(2)},05,12,18,25,33|08" for i in range(10)]

    lottery_page.open()
    lottery_page.open_package_dialog()
    dialog = page.get_by_role("dialog", name="包号粘贴导入")
    dialog.locator("textarea").fill("\n".join(lines))

    unique_count = lottery_page.get_package_preview_unique_count()
    assert unique_count == len(lines)
    assert dialog.get_by_role("button", name="导入并投注").is_enabled()
