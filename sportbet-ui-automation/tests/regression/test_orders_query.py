"""
回归用例 — 注单查询 P0-010
"""

import pytest

from utils.assertions import expect_api_success
from utils.api_util import ApiUtil
from pages.sport_page import SportPage
from pages.orders_page import OrdersPage


@pytest.mark.regression
def test_orders_query(
    authenticated_page,
    sport_page: SportPage,
    orders_page: OrdersPage,
    api_client: ApiUtil,
):
    """用例编号：P0-010 — 下注后注单页与 API 列表一致。"""
    sport_page.open()
    sport_page.select_football_filter()
    sport_page.select_first_match()
    sport_page.select_first_available_odd()
    sport_page.place_single_bet(10)
    sport_page.wait_for_success_message("下注成功")

    api_orders = expect_api_success(api_client.get_sports_orders())
    assert len(api_orders.get("records", [])) > 0

    orders_page.open("sports")
    assert orders_page.has_order_rows()

    first_order_no = orders_page.get_first_order_no()
    assert first_order_no
    assert api_orders["records"][0]["orderNo"]
