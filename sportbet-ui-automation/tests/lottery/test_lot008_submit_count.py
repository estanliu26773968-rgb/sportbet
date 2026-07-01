"""
彩票模块 — LOT-008 提交数量
"""

import pytest

from utils.assertions import expect_api_success
from utils.api_util import ApiUtil
from utils.db_util import DbUtil
from pages.lottery_page import LotteryPage


@pytest.mark.lottery
def test_lot008_submit_count(
    authenticated_page,
    lottery_page: LotteryPage,
    api_client: ApiUtil,
    db: DbUtil,
    user_id: int,
    page,
):
    """用例编号：LOT-008 — 预览数、提交数、DB 记录数一致。"""
    lines = [f"{str(i + 10).zfill(2)},05,12,18,25,33|08" for i in range(3)]
    count_before = db.count_lottery_orders(user_id, 5)

    lottery_page.open()
    lottery_page.open_package_dialog()
    dialog = page.get_by_role("dialog", name="包号粘贴导入")
    dialog.locator("textarea").fill("\n".join(lines))
    preview_count = lottery_page.get_package_preview_unique_count()
    dialog.get_by_role("button", name="导入并投注").click()
    lottery_page.wait_for_success_message("包号投注完成")

    msg = page.locator(".el-message--success").first.text_content() or ""
    assert str(preview_count) in msg

    count_after = db.count_lottery_orders(user_id, 5)
    assert count_after - count_before == preview_count

    orders = expect_api_success(api_client.get_lottery_orders())
    assert len(orders.get("records", [])) >= preview_count
