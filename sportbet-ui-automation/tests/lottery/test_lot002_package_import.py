"""
彩票模块 — LOT-002 包号导入
"""

from pathlib import Path

import pytest

from utils.assertions import expect_api_success, expect_balance_decreased
from utils.api_util import ApiUtil
from utils.config import ROOT_DIR
from utils.db_util import DbUtil
from pages.lottery_page import LotteryPage


@pytest.mark.lottery
def test_lot002_package_import(
    authenticated_page,
    lottery_page: LotteryPage,
    api_client: ApiUtil,
    db: DbUtil,
    user_id: int,
):
    """用例编号：LOT-002 — 包号 5 注导入成功。"""
    lines = Path(ROOT_DIR / "data" / "lottery-package-5.txt").read_text(encoding="utf-8").strip().split("\n")
    lines = [l for l in lines if l.strip()]

    balance_before = expect_api_success(api_client.get_balance(user_id))["availableBalance"]
    count_before = db.count_lottery_orders(user_id, 5)

    lottery_page.open()
    lottery_page.import_package_lines(lines)
    lottery_page.wait_for_success_message("包号投注完成")

    balance_after = expect_api_success(api_client.get_balance(user_id))["availableBalance"]
    expect_balance_decreased(balance_before, balance_after, len(lines) * 2)

    count_after = db.count_lottery_orders(user_id, 5)
    assert count_after - count_before == len(lines)

    orders = expect_api_success(api_client.get_lottery_orders())
    assert len(orders.get("records", [])) >= len(lines)
