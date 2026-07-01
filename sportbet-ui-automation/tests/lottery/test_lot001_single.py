"""
彩票模块 — LOT-001 单式投注
"""

import pytest

from utils.assertions import (
    expect_api_success,
    expect_balance_decreased,
    verify_ledger_for_order,
)
from utils.api_util import ApiUtil
from utils.db_util import DbUtil
from pages.lottery_page import LotteryPage


@pytest.mark.lottery
def test_lot001_single_bet(
    authenticated_page,
    lottery_page: LotteryPage,
    api_client: ApiUtil,
    db: DbUtil,
    user_id: int,
):
    """用例编号：LOT-001 — 双色球单式投注成功。"""
    balance_before = expect_api_success(api_client.get_balance(user_id))["availableBalance"]
    count_before = db.count_lottery_orders(user_id, 5)

    lottery_page.open()
    lottery_page.place_single_bet()
    lottery_page.wait_for_success_message("投注成功")

    balance_after = expect_api_success(api_client.get_balance(user_id))["availableBalance"]
    expect_balance_decreased(balance_before, balance_after, 2)

    orders = expect_api_success(api_client.get_lottery_orders())
    assert len(orders.get("records", [])) > 0

    count_after = db.count_lottery_orders(user_id, 5)
    assert count_after > count_before

    latest = orders["records"][0]
    if latest.get("orderNo"):
        verify_ledger_for_order(db, latest["orderNo"])
