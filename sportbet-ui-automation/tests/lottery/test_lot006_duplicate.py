"""
彩票模块 — LOT-006 重复号码
"""

import pytest

from pages.lottery_page import LotteryPage


@pytest.mark.lottery
def test_lot006_duplicate(authenticated_page, lottery_page: LotteryPage, page):
    """用例编号：LOT-006 — 重复行应标记重复，可导入数为 2。"""
    duplicate_lines = [
        "01,05,12,18,25,33|08",
        "01,05,12,18,25,33|08",
        "02,06,13,19,26,30|09",
    ]

    lottery_page.open()
    lottery_page.open_package_dialog()
    dialog = page.get_by_role("dialog", name="包号粘贴导入")
    dialog.locator("textarea").fill("\n".join(duplicate_lines))

    assert dialog.get_by_text("重复").is_visible()
    assert "2" in (dialog.get_by_text("可导入").first.text_content() or "")
